package com.thanes.wardstock.services.machine

import com.thanes.wardstock.services.simulator.FakeMachine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Dispense state machine against the simulated machine, on virtual time. */
@OptIn(ExperimentalCoroutinesApi::class)
class DispenseTest {

  // ---- 1 ------------------------------------------------------------------------------------

  @Test
  fun `qty 1 happy path sends the exact command sequence and one valid packet`() = runTest {
    val r = rig()

    val ok = r.dispense.sendToMachine(1, 5)

    assertTrue(ok)
    assertEquals(
      listOf(
        "# 1 1 3 1 6",
        "# 1 1 5 10 17",
        "# 1 1 1 1400 1403",
        "# 1 1 1 50 53",
        "# 1 1 1 -1 2",
        "# 1 1 6 10 18",
        "# 1 1 3 0 5"
      ),
      r.fake.ttyS2Commands
    )
    val packets = r.fake.dispensePackets
    assertEquals(1, packets.size)
    // commNo = running (1) + 1 = 2; slot 5 -> 00 05; xor of the first nine bytes.
    assertEquals(listOf(0xFA, 0xFB, 0x06, 0x05, 0x02, 0x00, 0x00, 0x00, 0x05, 0x05), packets[0].unsigned())
    assertEquals(2, r.fake.runningCounter)
    assertEquals(DispenseStep.READY, r.dispense.step.value)
  }

  // ---- 2 ------------------------------------------------------------------------------------

  @Test
  fun `qty 3 sends three packets with incrementing commNo wrapping 255 to 1`() = runTest {
    val r = rig(initialRunning = 253)

    val ok = r.dispense.sendToMachine(3, 12)

    assertTrue(ok)
    val packets = r.fake.dispensePackets.map { it.unsigned() }
    assertEquals(
      listOf(expectedPacket(254, 12), expectedPacket(255, 12), expectedPacket(1, 12)),
      packets
    )
    assertEquals(happySequence(12), r.fake.ttyS2Commands)
    assertEquals(1, r.fake.runningCounter)
  }

  // ---- 3 ------------------------------------------------------------------------------------

  @Test
  fun `every slot uses the spec floor and a valid packet`() = runTest {
    val r = rig()

    for (slot in (1..60) + listOf(61, 100)) {
      r.fake.clearLog()
      assertEquals("floor table slot $slot", specFloor(slot), MachineProtocol.floorForPosition(slot))

      assertTrue("slot $slot dispensed", r.dispense.sendToMachine(1, slot))

      assertEquals("slot $slot ttyS2", happySequence(slot), r.fake.ttyS2Commands)
      val packet = r.fake.dispensePackets.single()
      assertTrue("slot $slot checksum", packet.hasValidXor())
      assertEquals("slot $slot slot bytes", slot, ((packet[7].toInt() and 0xFF) shl 8) or (packet[8].toInt() and 0xFF))
      assertEquals("slot $slot header", listOf(0xFA, 0xFB, 0x06, 0x05), packet.unsigned().take(4))
    }
  }

  // ---- 4 ------------------------------------------------------------------------------------

  @Test
  fun `CRLF replies are accepted in the normal flow`() = runTest {
    val r = rig { replyFormat = FakeMachine.ReplyFormat.CRLF }

    val ok = r.dispense.sendToMachine(1, 5)

    assertTrue(ok)
    assertEquals(happySequence(5), r.fake.ttyS2Commands)
    // Every step was answered, so nothing was resent and no step waited for its timeout.
    assertTrue("took ${r.now}ms", r.now < 10_000)
  }

  @Test
  fun `CRLF replies are accepted in the shutdown sequence`() = runTest {
    val r = rig {
      replyFormat = FakeMachine.ReplyFormat.CRLF
      dropReplies(OPEN_DOOR)
    }

    val ok = r.dispense.sendToMachine(1, 5)

    assertFalse(ok)
    val commands = r.fake.received.filter { it.port == FakeMachine.Port.TTY_S2 }
    assertEquals(SHUTDOWN_SEQUENCE, commands.takeLast(3).map { it.text })
    // Each shutdown reply arrived in time: the gaps are the fake's reply delays, not the
    // 20 s / 7 s shutdown timeouts.
    val gaps = commands.takeLast(3).zipWithNext { a, b -> b.atMs - a.atMs }
    assertTrue("shutdown gaps $gaps", gaps.all { it < 5_000 })
    assertTrue("shutdown end ${r.now - commands.last().atMs}", r.now - commands.last().atMs < 5_000)
  }

  // ---- 5 ------------------------------------------------------------------------------------

  @Test
  fun `ttyS2 step that never answers is resent 3 times then fails and shuts down`() = runTest {
    val r = rig { dropReplies(OPEN_DOOR) }

    val ok = r.dispense.sendToMachine(1, 5)

    assertFalse(ok)
    assertEquals(
      listOf(LOCK) + List(4) { OPEN_DOOR } + SHUTDOWN_SEQUENCE,
      r.fake.ttyS2Commands
    )
    assertTrue("failed after the 4th 7 s wait, not earlier: ${r.now}", r.now >= 4 * 7_000)
    assertTrue("no dispense packet was sent", r.fake.dispensePackets.isEmpty())
    assertEquals(DispenseStep.READY, r.dispense.step.value)
  }

  // ---- 6 ------------------------------------------------------------------------------------

  @Test
  fun `failure while locking the rack only unlocks in shutdown`() = runTest {
    val r = rig { dropReplies(LOCK) }

    val ok = r.dispense.sendToMachine(1, 5)

    assertFalse(ok)
    assertEquals(List(4) { LOCK } + UNLOCK, r.fake.ttyS2Commands)
  }

  // ---- 7 ------------------------------------------------------------------------------------

  @Test
  fun `no status after ACK fails after the status timeout without a second packet`() = runTest {
    val r = rig { neverSendStatus = true }

    val ok = r.dispense.sendToMachine(1, 5)

    assertFalse(ok)
    assertEquals(1, r.fake.dispensePackets.size)
    // Failed in WAITING_FOR_DISPENSE_STATUS: full shutdown, no "lift to 50".
    assertEquals(listOf(LOCK, OPEN_DOOR, liftTo(1400)) + SHUTDOWN_SEQUENCE, r.fake.ttyS2Commands)
    val packetAt = r.fake.received.first { it.data.size == 10 }.atMs
    val shutdownAt = r.fake.received.first { it.text == LIFT_BOTTOM }.atMs
    // ACK delay (30 ms) + the 15 s status timeout.
    assertTrue("status wait ${shutdownAt - packetAt}", shutdownAt - packetAt in 15_000..15_200)
  }

  // ---- 8 ------------------------------------------------------------------------------------

  @Test
  fun `lost VMC ACK resends the packet on the next poll and succeeds`() = runTest {
    val r = rig { dropNextVmcAcks(1) }

    val ok = r.dispense.sendToMachine(1, 5)

    assertTrue(ok)
    val packets = r.fake.dispensePackets.map { it.unsigned() }
    assertEquals(listOf(expectedPacket(2, 5), expectedPacket(2, 5)), packets)
    assertEquals(happySequence(5), r.fake.ttyS2Commands)
    assertEquals(2, r.fake.runningCounter)
  }

  // ---- 9 ------------------------------------------------------------------------------------

  @Test
  fun `failed status byte completes the sequence, returns false and does not shut down`() = runTest {
    val r = rig { queueStatusBytes(0x01) } // first item fails, second succeeds

    val ok = r.dispense.sendToMachine(2, 5)

    assertFalse(ok)
    assertEquals(2, r.fake.dispensePackets.size)
    // Normal mechanical sequence only; no extra lift-to-bottom / close / unlock from shutdown.
    assertEquals(happySequence(5), r.fake.ttyS2Commands)
    assertEquals(DispenseStep.READY, r.dispense.step.value)
  }

  // ---- 10 -----------------------------------------------------------------------------------

  @Test
  fun `concurrent sendToMachine calls run strictly one after the other`() = runTest {
    val r = rig()

    val results = listOf(
      async { r.dispense.sendToMachine(1, 5) },
      async { r.dispense.sendToMachine(1, 15) }
    ).awaitAll()

    assertEquals(listOf(true, true), results)
    assertEquals(happySequence(5) + happySequence(15), r.fake.ttyS2Commands)
    assertEquals(2, r.fake.dispensePackets.size)
  }

  // ---- 11 -----------------------------------------------------------------------------------

  @Test
  fun `a machine that keeps stalling is stopped by the overall budget and shut down`() = runTest {
    val budget = 120_000L + 30_000L * 1
    assertEquals(budget, MachineProtocol.overallTimeoutFor(1))
    // Every command's first 3 replies are lost: each step succeeds only on its 4th send, so no
    // single step fails but the whole run takes ~154 s.
    val r = rig { stallEveryCommand(3) }

    val ok = r.dispense.sendToMachine(1, 5)

    assertFalse(ok)
    assertTrue("ended at ${r.now}, before the budget", r.now >= budget)
    // Shutdown waits at most 20 s + 7 s + 5 s after the budget expires.
    assertTrue("ended at ${r.now}, long after the budget", r.now <= budget + 32_000)
    assertEquals(SHUTDOWN_SEQUENCE, r.fake.ttyS2Commands.takeLast(3))
    assertEquals(DispenseStep.READY, r.dispense.step.value)
  }

  // ---- 12 -----------------------------------------------------------------------------------

  @Test
  fun `unrelated ttyS2 data does not cancel the pending ttyS2 timeout`() = runTest {
    val r = rig { dropReplies(LOCK) }
    backgroundScope.launch {
      delay(2_000)
      r.fake.injectTtyS2("&1\n\n2\n\n9\n\n9\n\n9\n\n".toByteArray())
      delay(2_900)
      r.fake.injectTtyS2("garbage".toByteArray())
    }

    val ok = r.dispense.sendToMachine(1, 5)

    assertFalse(ok)
    val lockTimes = r.fake.received.filter { it.text == LOCK }.map { it.atMs }
    // Initial send, then a resend every 5 s regardless of the chatter in between.
    assertEquals(listOf(0L, 5_000L, 10_000L, 15_000L), lockTimes)
  }

  @Test
  fun `unrelated data does not cancel the pending status timeout`() = runTest {
    val r = rig { neverSendStatus = true }
    backgroundScope.launch {
      // After the packet is ACKed (lock 100 + door 600 + lift 1500 + first poll + ack).
      delay(5_000)
      r.fake.injectTtyS2("&1\n\n2\n\n9\n\n9\n\n9\n\n".toByteArray())
      r.fake.injectTtyS1(byteArrayOf(0x01, 0x02, 0x03))
      delay(5_000)
      r.fake.injectTtyS2("&1 2 1 1 5".toByteArray()) // a lift reply is not the expected one here
    }

    val ok = r.dispense.sendToMachine(1, 5)

    assertFalse(ok)
    val packetAt = r.fake.received.first { it.data.size == 10 }.atMs
    val shutdownAt = r.fake.received.first { it.text == LIFT_BOTTOM }.atMs
    assertTrue("status wait ${shutdownAt - packetAt}", shutdownAt - packetAt in 15_000..15_200)
  }

  // ---- step / progress flows ----------------------------------------------------------------

  @Test
  fun `step and itemProgress flows follow the sequence and return to idle`() = runTest {
    val r = rig()
    val steps = mutableListOf<DispenseStep>()
    val progress = mutableListOf<DispenseProgress>()
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { r.dispense.step.toList(steps) }
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { r.dispense.itemProgress.toList(progress) }

    assertTrue(r.dispense.sendToMachine(2, 5))

    val expectedOrder = listOf(
      DispenseStep.READY, DispenseStep.LOCKING_RACK, DispenseStep.OPENING_DOOR, DispenseStep.LIFTING_UP,
      DispenseStep.WAITING_FOR_POLL, DispenseStep.WAITING_FOR_CMD_ACK,
      DispenseStep.WAITING_FOR_DISPENSE_STATUS, DispenseStep.LIFTING_TO_FIFTY,
      DispenseStep.LIFTING_DOWN, DispenseStep.CLOSING_DOOR, DispenseStep.FINALIZING,
      DispenseStep.DONE, DispenseStep.READY
    )
    // The steps appear in this order (the second item repeats the poll/ack/status steps).
    assertEquals(expectedOrder, steps.fold(mutableListOf<DispenseStep>()) { acc, s ->
      if (s !in acc) acc.add(s) else if (s == DispenseStep.READY && acc.last() != s) acc.add(s)
      acc
    })
    assertEquals(
      listOf(DispenseProgress.IDLE, DispenseProgress(0, 2), DispenseProgress(1, 2), DispenseProgress(2, 2), DispenseProgress.IDLE),
      progress
    )
  }

  // ---- known unsupported case ---------------------------------------------------------------

  /**
   * KNOWN UNSUPPORTED: if the board's reply reaches the app split over two serial reads, neither
   * half equals the expected reply, so the step times out. This pins the CURRENT behavior (the
   * run fails after the retries), it is not the desired behavior.
   */
  @Test
  fun `known unsupported - a reply split in two chunks is never recognised`() = runTest {
    val r = rig { splitReplies = true }

    val ok = r.dispense.sendToMachine(1, 5)

    assertFalse(ok)
    // Lock sent 4 times (initial + 3 resends), then shutdown unlock (whose reply is split too).
    assertEquals(List(4) { LOCK } + UNLOCK, r.fake.ttyS2Commands)
  }
}
