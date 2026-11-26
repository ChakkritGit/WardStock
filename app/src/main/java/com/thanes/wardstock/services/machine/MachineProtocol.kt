package com.thanes.wardstock.services.machine

/**
 * Wire-level constants for the dispensing hardware.
 *
 * Two serial ports are used:
 *  - ttyS2 (9600, ASCII): mechanics (rack lock, door, lift).
 *  - ttyS1 (57600, binary): VMC board that performs the actual dispense.
 */
internal object MachineProtocol {

  // ---- Timeouts -------------------------------------------------------------------------------
  const val OVERALL_TIMEOUT_MS = 120_000L

  /** Extra overall budget per item, so a long multi-item run is not cut off mid-sequence. */
  const val PER_ITEM_TIMEOUT_MS = 30_000L

  /** Backstop for a whole run; the per-step timeouts normally end a stalled run much earlier. */
  fun overallTimeoutFor(quantity: Int): Long = OVERALL_TIMEOUT_MS + quantity * PER_ITEM_TIMEOUT_MS
  const val LIFT_MOVEMENT_TIMEOUT_MS = 20_000L
  const val DOOR_MOVEMENT_TIMEOUT_MS = 7_000L
  const val DISPENSE_STATUS_TIMEOUT_MS = 15_000L
  const val COMMUNICATION_TIMEOUT_MS = 5_000L
  const val MAX_TTY_RETRY = 3

  // ---- ttyS2 commands (ASCII, "# <a> <b> <c> <d> <checksum>") ----------------------------------
  const val CMD_LOCK_RACK = "# 1 1 3 1 6"
  const val CMD_OPEN_DOOR = "# 1 1 5 10 17"
  const val CMD_LIFT_TO_FIFTY = "# 1 1 1 50 53"
  const val CMD_LIFT_TO_BOTTOM = "# 1 1 1 -1 2"
  const val CMD_CLOSE_DOOR = "# 1 1 6 10 18"
  const val CMD_UNLOCK_RACK = "# 1 1 3 0 5"

  /** Lift command for a given floor value; the last number is the checksum (floor + 3). */
  fun liftToFloorCommand(floor: Int): String = "# 1 1 1 $floor ${floor + 3}"

  /** Maps a slot position to the lift floor value (lower position number = higher floor value). */
  fun floorForPosition(position: Int): Int = when {
    position <= 10 -> 1400
    position <= 20 -> 1210
    position <= 30 -> 1010
    position <= 40 -> 790
    position <= 50 -> 580
    position <= 60 -> 360
    else -> 20
  }

  // ---- ttyS2 replies, in normalized form (see normalizeReply) -----------------------------------
  const val REPLY_RACK_LOCKED = "&1 2 3 1 7"
  const val REPLY_DOOR_OPENED = "&1 2 5 1 9"
  const val REPLY_LIFT_ARRIVED = "&1 2 1 1 5"
  const val REPLY_DOOR_CLOSED = "&1 2 6 1 10"
  const val REPLY_RACK_UNLOCKED = "&1 2 3 0 6"

  private val WHITESPACE = Regex("\\s+")

  /**
   * Normalizes a raw ttyS2 reply so the line ending style does not matter.
   * The board answers with the fields separated by blank lines, e.g. "&1\n\n2\n\n3\n\n1\n\n7\n\n"
   * (LF-LF) and sometimes "\r\n" separators. Both become "&1 2 3 1 7".
   */
  fun normalizeReply(data: ByteArray): String =
    String(data, Charsets.US_ASCII)
      .trim()
      .split(WHITESPACE)
      .filter { it.isNotEmpty() }
      .joinToString(" ")

  // ---- ttyS1 (VMC) packets, as comma separated lowercase hex ------------------------------------
  const val VMC_POLL_REQUEST = "fa,fb,41,00,40"
  const val VMC_ACK_RESPONSE = "fa,fb,42,00,43"
  const val VMC_DISPENSE_STATUS_PREFIX = "fa,fb,04,04"

  /** In the dispense status packet, byte[5] == 0x02 means the item was dispensed successfully. */
  const val VMC_STATUS_BYTE_INDEX = 5
  const val VMC_STATUS_SUCCESS = 0x02

  fun toHex(data: ByteArray): String = data.joinToString(",") { "%02x".format(it) }
}
