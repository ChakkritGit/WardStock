package com.thanes.wardstock.services.machine

import com.thanes.wardstock.services.simulator.FakeMachine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope

/**
 * A [Dispense] wired to a [FakeMachine], both running on the virtual time of the surrounding
 * runTest. Expected command strings in the tests are written out literally (not taken from
 * [MachineProtocol]) so an accidental change of a hardware command fails a test.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class Rig(
  val fake: FakeMachine,
  val dispense: Dispense,
  private val scheduler: TestCoroutineScheduler
) {
  /** Virtual milliseconds since the test started. */
  val now: Long get() = scheduler.currentTime
}

@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.rig(initialRunning: Int = 1, configure: FakeMachine.() -> Unit = {}): Rig {
  val fake = FakeMachine(backgroundScope, clock = { testScheduler.currentTime }, initialRunning = initialRunning)
  fake.configure()
  val dispense = Dispense.createForTest(fake, StandardTestDispatcher(testScheduler))
  return Rig(fake, dispense, testScheduler)
}

// Literal hardware commands (see the dispensing spec).
internal const val LOCK = "# 1 1 3 1 6"
internal const val OPEN_DOOR = "# 1 1 5 10 17"
internal const val LIFT_50 = "# 1 1 1 50 53"
internal const val LIFT_BOTTOM = "# 1 1 1 -1 2"
internal const val CLOSE_DOOR = "# 1 1 6 10 18"
internal const val UNLOCK = "# 1 1 3 0 5"

/** Lift floor per slot, straight from the spec table. */
internal fun specFloor(slot: Int): Int = when (slot) {
  in 1..10 -> 1400
  in 11..20 -> 1210
  in 21..30 -> 1010
  in 31..40 -> 790
  in 41..50 -> 580
  in 51..60 -> 360
  else -> 20
}

internal fun liftTo(floor: Int) = "# 1 1 1 $floor ${floor + 3}"

/** The ttyS2 commands of one fully successful single-slot run (any quantity). */
internal fun happySequence(slot: Int) =
  listOf(LOCK, OPEN_DOOR, liftTo(specFloor(slot)), LIFT_50, LIFT_BOTTOM, CLOSE_DOOR, UNLOCK)

internal val SHUTDOWN_SEQUENCE = listOf(LIFT_BOTTOM, CLOSE_DOOR, UNLOCK)

/** Expected dispense packet bytes: fa fb 06 05 <commNo> 00 00 <slotHi> <slotLo> <xor>. */
internal fun expectedPacket(commNo: Int, slot: Int): List<Int> {
  val body = listOf(0xFA, 0xFB, 0x06, 0x05, commNo, 0x00, 0x00, (slot shr 8) and 0xFF, slot and 0xFF)
  return body + body.reduce { a, b -> a xor b }
}

internal fun ByteArray.unsigned(): List<Int> = map { it.toInt() and 0xFF }

internal fun ByteArray.hasValidXor(): Boolean =
  size >= 2 && dropLast(1).fold(0) { a, b -> a xor (b.toInt() and 0xFF) } == (last().toInt() and 0xFF)
