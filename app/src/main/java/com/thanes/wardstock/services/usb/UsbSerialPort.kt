package com.thanes.wardstock.services.usb

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SerialPortManager private constructor(context: Context) : SerialPortGateway {
  private val appContext: Context = context.applicationContext

  private var fdS1: Int = -1
  private var fdS2: Int = -1

  private var jobReaderS1: Job? = null
  private var jobReaderS2: Job? = null

  @Volatile
  private var isConnected = false

  private val prefs: SharedPreferences =
    appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

  companion object {
    @Volatile
    private var INSTANCE: SerialPortManager? = null

    fun getInstance(context: Context): SerialPortManager {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: SerialPortManager(context.applicationContext).also { INSTANCE = it }
      }
    }

    private const val PREF_RUNNING = "running_counter"
    private const val PREF_NAME = "vending_prefs"
    private const val TAG = "SerialPortManager"
    private const val TTY_S1 = "/dev/ttyS1"
    private const val TTY_S2 = "/dev/ttyS2"
  }

  fun connect(baudRateS1: Int = 57600, baudRateS2: Int = 9600): Boolean {
    if (isConnected) return true

    synchronized(this) {
      try {
        grantPermissions()

        fdS1 = SerialPortJNI.openPort(TTY_S1, baudRateS1)
        fdS2 = SerialPortJNI.openPort(TTY_S2, baudRateS2)

        if (fdS1 < 0 || fdS2 < 0) {
          throw Exception("JNI failed to open one or more ports. S1_fd=$fdS1, S2_fd=$fdS2")
        }

        isConnected = true
        Log.i(TAG, "Serial ports connected successfully via JNI.")
        return true
      } catch (e: Exception) {
        Log.e(TAG, "Failed to connect serial ports: ${e.message}", e)
        disconnectPorts()
        return false
      }
    }
  }

  fun disconnectPorts() {
    Log.d(TAG, "Disconnecting serial ports...")
    try {
      jobReaderS1?.cancel()
      jobReaderS2?.cancel()

      if (fdS1 >= 0) SerialPortJNI.closePort(fdS1)
      if (fdS2 >= 0) SerialPortJNI.closePort(fdS2)

    } catch (e: Exception) {
      Log.e(TAG, "Error during port disconnection: ${e.message}")
    } finally {
      fdS1 = -1
      fdS2 = -1
      jobReaderS1 = null
      jobReaderS2 = null
      isConnected = false
      Log.d(TAG, "All serial port resources have been released.")
    }
  }

  private fun grantPermissions() {
    Log.d(TAG, "Attempting to grant permissions to serial ports...")
    try {
      val command = "chmod 666 $TTY_S1 $TTY_S2"
      val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
      val exitCode = process.waitFor()
      if (exitCode != 0) {
        val errorMsg = process.errorStream.bufferedReader().readText().trim()
        Log.w(TAG, "chmod command failed with exit code $exitCode. Error: $errorMsg")
      } else {
        Log.i(TAG, "Permissions granted to serial ports via 'su'.")
      }
    } catch (e: Exception) {
      Log.e(
        TAG,
        "Failed to grant permissions. This might be okay on some devices. Error: ${e.message}"
      )
    }
  }

  override fun writeSerialttyS1Raw(cmdBytes: ByteArray): Boolean {
    if (!isConnected || fdS1 < 0) {
      Log.e(TAG, "Cannot write to ttyS1: Port not connected or invalid FD.")
      return false
    }
    val bytesWritten = SerialPortJNI.writeBytes(fdS1, cmdBytes)
    return if (bytesWritten == cmdBytes.size) {
      true
    } else {
      Log.e(TAG, "JNI write to ttyS1 failed. Expected ${cmdBytes.size} but wrote $bytesWritten")
      false
    }
  }

  override fun writeSerialttyS2(command: String): Boolean {
    if (!isConnected || fdS2 < 0) {
      Log.e(TAG, "Cannot write to ttyS2: Port not connected or invalid FD.")
      return false
    }
    val cmdBytes = command.toByteArray(Charsets.US_ASCII)
    val bytesWritten = SerialPortJNI.writeBytes(fdS2, cmdBytes)
    return if (bytesWritten == cmdBytes.size) {
      true
    } else {
      Log.e(TAG, "JNI write to ttyS2 failed. Expected ${cmdBytes.size} but wrote $bytesWritten")
      false
    }
  }

  override fun startReadingSerialttyS1(onDataReceived: (ByteArray) -> Unit): Boolean {
    if (!isConnected || fdS1 < 0) {
      Log.w(TAG, "Cannot start reading ttyS1: Not connected.")
      return false
    }
    jobReaderS1?.cancel()
    jobReaderS1 = CoroutineScope(Dispatchers.IO).launch {
      val buffer = ByteArray(1024)
      while (isActive) {
        val bytesRead = SerialPortJNI.readBytes(fdS1, buffer, buffer.size)
        if (bytesRead > 0) {
          onDataReceived(buffer.copyOf(bytesRead))
        } else if (bytesRead < 0) {
          Log.e(TAG, "Read error on ttyS1, stopping reader.")
          break
        }
        delay(20)
      }
    }
    return true
  }

  override fun startReadingSerialttyS2(onDataReceived: (ByteArray) -> Unit): Boolean {
    if (!isConnected || fdS2 < 0) {
      Log.w(TAG, "Cannot start reading ttyS2: Not connected.")
      return false
    }
    jobReaderS2?.cancel()
    jobReaderS2 = CoroutineScope(Dispatchers.IO).launch {
      val buffer = ByteArray(1024)
      while (isActive) {
        val bytesRead = SerialPortJNI.readBytes(fdS2, buffer, buffer.size)
        if (bytesRead > 0) {
          onDataReceived(buffer.copyOf(bytesRead))
        } else if (bytesRead < 0) {
          Log.e(TAG, "Read error on ttyS2, stopping reader.")
          break
        }
        delay(20)
      }
    }
    return true
  }

  override fun writeSerialttyS1Ack(): Boolean {
    val ackBytes =
      byteArrayOf(0xfa.toByte(), 0xfb.toByte(), 0x42.toByte(), 0x00.toByte(), 0x43.toByte())
    return writeSerialttyS1Raw(ackBytes)
  }

  override fun createSerialttyS1Command(
    slot: Int,
    communicationNumber: Int,
    enableDropSensor: Boolean,
    enableElevator: Boolean
  ): List<Int> {
    val packetBytes = mutableListOf<Int>()
    packetBytes.add(0xFA)
    packetBytes.add(0xFB)
    packetBytes.add(0x06)
    packetBytes.add(0x05)
    packetBytes.add(communicationNumber)
    packetBytes.add(if (enableDropSensor) 0x01 else 0x00)
    packetBytes.add(if (enableElevator) 0x01 else 0x00)
    val selectionHighByte = (slot shr 8) and 0xFF
    val selectionLowByte = slot and 0xFF
    packetBytes.add(selectionHighByte)
    packetBytes.add(selectionLowByte)
    var checksum = 0
    for (byteValue in packetBytes) {
      checksum = checksum xor byteValue
    }
    packetBytes.add(checksum and 0xFF)
    return packetBytes
  }

  fun resetRunning() = saveRunning(1)
  override fun getRunning(): Int = prefs.getInt(PREF_RUNNING, 1)
  override fun saveRunning(value: Int) = prefs.edit { putInt(PREF_RUNNING, value) }
  override fun isConnected(): Boolean = isConnected
}