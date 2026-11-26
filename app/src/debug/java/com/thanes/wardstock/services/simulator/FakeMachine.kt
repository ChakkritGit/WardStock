package com.thanes.wardstock.services.simulator

import android.util.Log
import com.thanes.wardstock.services.usb.SerialPortGateway
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Debug-only simulation of the dispensing hardware, used by unit tests and by the debug app when
 * no real serial ports exist (emulator). It is a [SerialPortGateway], so the real
 * [com.thanes.wardstock.services.machine.Dispense] state machine runs against it unchanged.
 *
 * All timing uses `delay` on [scope], so a test scheduler gives virtual time.
 *
 * ttyS1 (VMC): while a reader is registered it sends the poll `fa fb 41 00 40` every
 * [pollIntervalMs]. A dispense packet is validated (header, length, XOR); a valid one is answered
 * with the ACK `fa fb 42 00 43` after [vmcAckDelayMs] and, [dispenseDelayMs] later, with the status
 * `fa fb 04 04 <commNo> <result> <slotHi> <slotLo> <xor>` (result 0x02 = success).
 *
 * ttyS2 (mechanics): `# a b c d sum` commands are checksum-validated (a+b+c+d == sum) and answered
 * with `&1 2 c result sum` (c=3 echoes d as result, everything else result 1), fields separated by
 * [replyFormat]. Lock/unlock, door and lift commands answer after [lockDelayMs], [doorDelayMs]
 * and [liftDelayMs].
 *
 * Every byte the app writes is kept in order in [received] for assertions.
 */
class FakeMachine(
  private val scope: CoroutineScope,
  private val clock: () -> Long = System::currentTimeMillis,
  initialRunning: Int = 1
) : SerialPortGateway {

  enum class Port { TTY_S1, TTY_S2 }

  /** How the fields of a ttyS2 reply are separated. */
  enum class ReplyFormat(val separator: String) {
    /** `&1\n\n2\n\n3\n\n1\n\n7\n\n`, as the real board normally answers. */
    LF_LF("\n\n"),

    /** `&1\r\n2\r\n3\r\n1\r\n7\r\n`. */
    CRLF("\r\n")
  }

  /** One write by the app. [valid] is false for malformed packets/commands (no reply is sent). */
  class Received(val port: Port, val data: ByteArray, val atMs: Long, val valid: Boolean) {
    val text: String get() = String(data, Charsets.US_ASCII)
    val hex: String get() = data.joinToString(",") { "%02x".format(it) }
    override fun toString() = "$port@$atMs ${if (port == Port.TTY_S2) text else hex}"
  }

  // ---- Timing / behaviour knobs (all safe to change while running) ------------------------------
  @Volatile var pollIntervalMs = 200L
  @Volatile var vmcAckDelayMs = 30L
  @Volatile var dispenseDelayMs = 1_500L
  @Volatile var lockDelayMs = 100L
  @Volatile var doorDelayMs = 600L
  @Volatile var liftDelayMs = 1_500L
  @Volatile var replyFormat = ReplyFormat.LF_LF

  /** In-memory replacement for the SharedPreferences running counter. */
  @Volatile var runningCounter: Int = initialRunning

  @Volatile var connected = true

  // ---- Fault injection ---------------------------------------------------------------------------

  /** VMC stops sending polls (false) / resumes (true). */
  @Volatile var pollingEnabled = true

  /** VMC ACKs the dispense packet but never sends the dispense status. */
  @Volatile var neverSendStatus = false

  /**
   * Known unsupported case: every ttyS2 reply is delivered as two chunks [chunkGapMs] apart.
   * [com.thanes.wardstock.services.machine.Dispense] treats each callback as one whole reply, so a
   * split reply is never recognised (see DispenseFaultTest).
   */
  @Volatile var splitReplies = false
  @Volatile var chunkGapMs = 50L

  private val dropReplyCounts = ConcurrentHashMap<String, Int>()
  private val stallCounts = ConcurrentHashMap<String, Int>()
  @Volatile private var stallDropsPerCommand = 0
  private val statusBytes = ConcurrentLinkedQueue<Int>()
  @Volatile private var dropVmcAcks = 0

  /** Drops the reply to [command] (exactly as written by the app) the next [times] times. */
  fun dropReplies(command: String, times: Int = Int.MAX_VALUE) {
    dropReplyCounts[command] = times
  }

  /** Drops the first [dropsPerCommand] replies of every distinct command (a machine that keeps stalling). */
  fun stallEveryCommand(dropsPerCommand: Int) {
    stallDropsPerCommand = dropsPerCommand
    stallCounts.clear()
  }

  /**
   * Dispense status result bytes (byte[5]) for the next statuses, consumed in order; 0x02 once the
   * queue is empty. 0x01 is a failed dispense.
   */
  fun queueStatusBytes(vararg values: Int) {
    values.forEach { statusBytes.add(it) }
  }

  /**
   * The next [count] valid dispense packets are received but get neither ACK nor dispense (the app
   * sees a lost ACK and resends on the next poll).
   */
  fun dropNextVmcAcks(count: Int) {
    dropVmcAcks = count
  }

  /** Pushes raw bytes to the ttyS2 reader (unrelated chatter, garbage). */
  fun injectTtyS2(data: ByteArray) = deliverS2(data)

  /** Pushes raw bytes to the ttyS1 reader. */
  fun injectTtyS1(data: ByteArray) = deliverS1(data)

  // ---- Recording ---------------------------------------------------------------------------------
  private val log = CopyOnWriteArrayList<Received>()

  /** Everything the app wrote on both ports, in order. */
  val received: List<Received> get() = log.toList()

  /** ttyS2 commands as written (valid and invalid), in order. */
  val ttyS2Commands: List<String> get() = log.filter { it.port == Port.TTY_S2 }.map { it.text }

  /** ttyS1 writes that were a well formed dispense packet, in order. */
  val dispensePackets: List<ByteArray>
    get() = log.filter { it.port == Port.TTY_S1 && it.valid && it.data.isDispensePacket() }.map { it.data }

  /** Number of ACK packets (`fa fb 42 00 43`) the app wrote on ttyS1 (answers to polls and statuses). */
  val appAckCount: Int get() = log.count { it.port == Port.TTY_S1 && it.data.contentEquals(ACK) }

  fun clearLog() = log.clear()

  // ---- SerialPortGateway -------------------------------------------------------------------------
  @Volatile private var s1Callback: ((ByteArray) -> Unit)? = null
  @Volatile private var s2Callback: ((ByteArray) -> Unit)? = null
  private val pendingS2 = ConcurrentLinkedQueue<ByteArray>()
  private var pollStarted = false

  override fun isConnected(): Boolean = connected

  override fun startReadingSerialttyS1(onDataReceived: (ByteArray) -> Unit): Boolean {
    if (!connected) return false
    s1Callback = onDataReceived
    synchronized(this) {
      if (!pollStarted) {
        pollStarted = true
        scope.launch {
          while (isActive) {
            delay(pollIntervalMs)
            if (pollingEnabled) deliverS1(POLL)
          }
        }
      }
    }
    return true
  }

  override fun startReadingSerialttyS2(onDataReceived: (ByteArray) -> Unit): Boolean {
    if (!connected) return false
    s2Callback = onDataReceived
    if (pendingS2.isNotEmpty()) {
      scope.launch {
        while (true) deliverS2(pendingS2.poll() ?: break)
      }
    }
    return true
  }

  override fun writeSerialttyS1Ack(): Boolean = writeSerialttyS1Raw(ACK.copyOf())

  override fun writeSerialttyS1Raw(cmdBytes: ByteArray): Boolean {
    if (!connected) return false
    val data = cmdBytes.copyOf()
    when {
      data.contentEquals(ACK) -> record(Port.TTY_S1, data, true)
      data.isDispensePacket() -> {
        record(Port.TTY_S1, data, true)
        onDispensePacket(data)
      }

      else -> {
        Log.w(TAG, "Rejecting malformed ttyS1 packet: ${data.joinToString(",") { "%02x".format(it) }}")
        record(Port.TTY_S1, data, false)
      }
    }
    return true
  }

  override fun writeSerialttyS2(command: String): Boolean {
    if (!connected) return false
    val data = command.toByteArray(Charsets.US_ASCII)
    val parsed = parseTtyS2Command(command)
    record(Port.TTY_S2, data, parsed != null)
    if (parsed == null) {
      Log.w(TAG, "Rejecting malformed ttyS2 command: '$command'")
      return true
    }
    if (shouldDropReply(command)) {
      Log.w(TAG, "Fault injection: dropping reply to '$command'")
      return true
    }

    val c = parsed.c
    val result = if (c == 3) parsed.d else 1
    val reply = listOf("&1", "2", "$c", "$result", "${1 + 2 + c + result}")
      .joinToString("") { it + replyFormat.separator }.toByteArray(Charsets.US_ASCII)
    val delayMs = when (c) {
      1 -> liftDelayMs
      5, 6 -> doorDelayMs
      else -> lockDelayMs
    }
    scope.launch {
      delay(delayMs)
      if (splitReplies) {
        val cut = reply.size / 2
        deliverS2(reply.copyOfRange(0, cut))
        delay(chunkGapMs)
        deliverS2(reply.copyOfRange(cut, reply.size))
      } else {
        deliverS2(reply)
      }
    }
    return true
  }

  override fun createSerialttyS1Command(
    slot: Int,
    communicationNumber: Int,
    enableDropSensor: Boolean,
    enableElevator: Boolean
  ): List<Int> {
    val packet = mutableListOf(
      0xFA, 0xFB, 0x06, 0x05, communicationNumber,
      if (enableDropSensor) 1 else 0, if (enableElevator) 1 else 0,
      (slot shr 8) and 0xFF, slot and 0xFF
    )
    packet.add(packet.fold(0) { acc, b -> acc xor b } and 0xFF)
    return packet
  }

  override fun getRunning(): Int = runningCounter

  override fun saveRunning(value: Int) {
    runningCounter = value
  }

  // ---- Internals ---------------------------------------------------------------------------------

  private fun record(port: Port, data: ByteArray, valid: Boolean) {
    log.add(Received(port, data, clock(), valid))
  }

  private fun deliverS1(data: ByteArray) {
    s1Callback?.invoke(data.copyOf())
  }

  private fun deliverS2(data: ByteArray) {
    val callback = s2Callback
    if (callback == null) pendingS2.add(data) else callback(data.copyOf())
  }

  private fun shouldDropReply(command: String): Boolean {
    while (true) {
      val left = dropReplyCounts[command] ?: break
      if (left <= 0) break
      val next = if (left == Int.MAX_VALUE) left else left - 1
      if (dropReplyCounts.replace(command, left, next)) return true
    }
    if (stallDropsPerCommand > 0) {
      val seen = stallCounts.merge(command, 1, Int::plus) ?: 1
      if (seen <= stallDropsPerCommand) return true
    }
    return false
  }

  private fun onDispensePacket(packet: ByteArray) {
    if (dropVmcAcks > 0) {
      dropVmcAcks--
      Log.w(TAG, "Fault injection: VMC ignores this dispense packet (no ACK, no dispense)")
      return
    }
    val commNo = packet[4]
    val slotHi = packet[7]
    val slotLo = packet[8]
    scope.launch {
      delay(vmcAckDelayMs)
      deliverS1(ACK)
      if (neverSendStatus) return@launch
      delay(dispenseDelayMs)
      val result = statusBytes.poll() ?: STATUS_SUCCESS
      val status = byteArrayOf(
        0xFA.toByte(), 0xFB.toByte(), 0x04, 0x04, commNo, result.toByte(), slotHi, slotLo
      )
      deliverS1(status + xor(status))
    }
  }

  private fun xor(data: ByteArray): Byte = data.fold(0) { acc, b -> acc xor b.toInt() }.toByte()

  /** header fa fb, command 06, payload length 05, total 4 + 5 + 1 bytes, XOR checksum. */
  private fun ByteArray.isDispensePacket(): Boolean =
    size == 10 &&
      this[0] == 0xFA.toByte() && this[1] == 0xFB.toByte() &&
      this[2] == 0x06.toByte() && this[3] == 0x05.toByte() &&
      xor(copyOf(size - 1)) == this[size - 1]

  private data class TtyS2Command(val a: Int, val b: Int, val c: Int, val d: Int, val sum: Int)

  private fun parseTtyS2Command(command: String): TtyS2Command? {
    val m = TTYS2_COMMAND.matchEntire(command.trim()) ?: return null
    val v = m.groupValues.drop(1).map { it.toInt() }
    val cmd = TtyS2Command(v[0], v[1], v[2], v[3], v[4])
    return if (cmd.a + cmd.b + cmd.c + cmd.d == cmd.sum) cmd else null
  }

  companion object {
    private const val TAG = "FakeMachine"
    private const val STATUS_SUCCESS = 0x02
    private val POLL = byteArrayOf(0xFA.toByte(), 0xFB.toByte(), 0x41, 0x00, 0x40)
    private val ACK = byteArrayOf(0xFA.toByte(), 0xFB.toByte(), 0x42, 0x00, 0x43)
    private val TTYS2_COMMAND = Regex("#\\s+(-?\\d+)\\s+(-?\\d+)\\s+(-?\\d+)\\s+(-?\\d+)\\s+(-?\\d+)")
  }
}
