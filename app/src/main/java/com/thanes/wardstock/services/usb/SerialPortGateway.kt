package com.thanes.wardstock.services.usb

/**
 * The part of the serial layer the dispense state machine ([com.thanes.wardstock.services.machine.Dispense])
 * depends on. [SerialPortManager] is the real implementation (JNI to /dev/ttyS1 and /dev/ttyS2); debug
 * builds and unit tests substitute a simulated machine.
 *
 *  - ttyS1 (57600, binary): VMC board that performs the actual dispense.
 *  - ttyS2 (9600, ASCII): mechanics (rack lock, door, lift).
 */
interface SerialPortGateway {

  fun isConnected(): Boolean

  /** Writes raw bytes to ttyS1. Returns false if the port is not usable or the write was short. */
  fun writeSerialttyS1Raw(cmdBytes: ByteArray): Boolean

  /** Writes an ASCII command to ttyS2. Returns false if the port is not usable or the write was short. */
  fun writeSerialttyS2(command: String): Boolean

  /** Starts (or restarts, replacing the previous callback) reading ttyS1. */
  fun startReadingSerialttyS1(onDataReceived: (ByteArray) -> Unit): Boolean

  /** Starts (or restarts, replacing the previous callback) reading ttyS2. */
  fun startReadingSerialttyS2(onDataReceived: (ByteArray) -> Unit): Boolean

  /** Sends the VMC acknowledge packet `fa fb 42 00 43` on ttyS1. */
  fun writeSerialttyS1Ack(): Boolean

  /** Builds a dispense packet for ttyS1: `fa fb 06 05 <commNo> <drop> <lift> <slotHi> <slotLo> <xor>`. */
  fun createSerialttyS1Command(
    slot: Int,
    communicationNumber: Int,
    enableDropSensor: Boolean,
    enableElevator: Boolean
  ): List<Int>

  /** Last acknowledged VMC communication number (1..255). */
  fun getRunning(): Int

  fun saveRunning(value: Int)
}
