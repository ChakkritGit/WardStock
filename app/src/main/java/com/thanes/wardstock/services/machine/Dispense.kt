package com.thanes.wardstock.services.machine

import android.util.Log
import com.thanes.wardstock.services.machine.MachineProtocol.COMMUNICATION_TIMEOUT_MS
import com.thanes.wardstock.services.machine.MachineProtocol.DISPENSE_STATUS_TIMEOUT_MS
import com.thanes.wardstock.services.machine.MachineProtocol.DOOR_MOVEMENT_TIMEOUT_MS
import com.thanes.wardstock.services.machine.MachineProtocol.LIFT_MOVEMENT_TIMEOUT_MS
import com.thanes.wardstock.services.machine.MachineProtocol.MAX_TTY_RETRY
import androidx.annotation.VisibleForTesting
import com.thanes.wardstock.services.usb.SerialPortGateway
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.coroutines.CoroutineContext

/**
 * Where the current dispense sequence is (see [Dispense.step]). Waiting steps are the ones with an
 * armed timeout. [READY] means idle: no dispense is running.
 */
enum class DispenseStep {
  READY,
  LOCKING_RACK,
  OPENING_DOOR,
  LIFTING_UP,
  WAITING_FOR_POLL,
  WAITING_FOR_CMD_ACK,
  WAITING_FOR_DISPENSE_STATUS,
  LIFTING_TO_FIFTY,
  LIFTING_DOWN,
  CLOSING_DOOR,
  FINALIZING,

  /** Mechanical sequence finished: rack unlocked, machine is home. */
  DONE
}

/**
 * How many items of the current [Dispense.sendToMachine] call the machine has finished.
 * [itemsDone] counts every item the VMC reported a status for (dispensed or not), so
 * `itemsDone / quantity` is a plain progress fraction. Both are 0 when no dispense is running.
 */
data class DispenseProgress(val itemsDone: Int, val quantity: Int) {
  companion object {
    val IDLE = DispenseProgress(0, 0)
  }
}

/**
 * Drives one dispense at a time on the machine. Obtain it with [getInstance].
 *
 * UI observation (read-only, pure additions to the dispense logic):
 *  - [step]: current [DispenseStep]; [DispenseStep.READY] when idle. Updated on every step change.
 *  - [itemProgress]: [DispenseProgress] (items finished / quantity) of the running call, or
 *    [DispenseProgress.IDLE] when idle.
 *
 * @param ioContext context the run coroutines (serial event handling, timeouts) execute on.
 *   Production uses [Dispatchers.IO]; tests pass a test dispatcher to get virtual time.
 */
class Dispense private constructor(
  private val serialPortManager: SerialPortGateway,
  private val ioContext: CoroutineContext
) {
  /** Serializes whole operations (dispense, test tools). Callers wait their turn. */
  private val operationMutex = Mutex()

  /** Guards the state below; held by every serial callback and timeout handler. */
  private val stateMutex = Mutex()
  private val ttyS1WriteData = mutableListOf<Int>()
  private var currentTtyS1CommNo: Int = 0
  private var commandRetryCount: Int = 0

  private val _step = MutableStateFlow(DispenseStep.READY)

  /** Current step of the dispense sequence; [DispenseStep.READY] when idle. */
  val step: StateFlow<DispenseStep> = _step.asStateFlow()

  private val _itemProgress = MutableStateFlow(DispenseProgress.IDLE)

  /** Items finished out of the requested quantity for the running call; idle = 0 / 0. */
  val itemProgress: StateFlow<DispenseProgress> = _itemProgress.asStateFlow()

  /** Mirrors [step]; every assignment in the state machine publishes the new step. */
  private var progress: DispenseStep
    get() = _step.value
    set(value) {
      _step.value = value
    }

  companion object {
    @Volatile
    private var INSTANCE: Dispense? = null
    private const val TAG = "Dispense"

    fun getInstance(serialPortManager: SerialPortGateway): Dispense {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Dispense(serialPortManager, Dispatchers.IO).also { INSTANCE = it }
      }
    }

    /** Creates an independent instance (no singleton) for unit tests. */
    @VisibleForTesting
    internal fun createForTest(
      serialPortManager: SerialPortGateway,
      ioContext: CoroutineContext
    ): Dispense = Dispense(serialPortManager, ioContext)
  }

  /** State of one sendToMachine call. Late callbacks from a finished run check [finished]. */
  private class DispenseRun(val quantity: Int, val position: Int, ioContext: CoroutineContext) {
    val scope = CoroutineScope(ioContext + SupervisorJob())

    /** true = every item dispensed, false = any failure. Completed exactly once. */
    val result = CompletableDeferred<Boolean>()

    // Serial data is queued so it is handled in arrival order.
    val ttyS1Events = Channel<ByteArray>(Channel.UNLIMITED)
    val ttyS2Events = Channel<ByteArray>(Channel.UNLIMITED)

    val liftCommand: String =
      MachineProtocol.liftToFloorCommand(MachineProtocol.floorForPosition(position))

    @Volatile
    var finished = false
    var timeoutJob: Job? = null
    var timeoutGeneration = 0

    /** Last ttyS2 command and its timeout, kept for resending. */
    var ttyS2Command = ""
    var ttyS2Timeout = COMMUNICATION_TIMEOUT_MS

    var itemIndex = 0
    var itemsDispensed = 0
  }

  fun getConnectPort(): Boolean {
    return serialPortManager.isConnected()
  }

  // ------------------------------------------------------------------------------------------
  // Dispense sequence
  // ------------------------------------------------------------------------------------------
  //
  // lock rack -> open door -> lift to floor -> [poll -> packet -> ACK -> status] x qty
  //   -> lift to 50 -> lift to bottom -> close door -> unlock rack
  //
  // Any failure ends with the shutdown sequence (see shutdownMachine) before this returns.

  suspend fun sendToMachine(dispenseQty: Int, position: Int): Boolean =
    operationMutex.withLock { runDispense(dispenseQty, position) }

  private suspend fun runDispense(dispenseQty: Int, position: Int): Boolean {
    if (dispenseQty <= 0) {
      Log.e(TAG, "Refusing to dispense invalid quantity: $dispenseQty")
      return false
    }

    val run = DispenseRun(dispenseQty, position, ioContext)
    var success = false
    try {
      resetInternalState()
      _itemProgress.value = DispenseProgress(0, dispenseQty)
      Log.i(TAG, "Starting dispense: qty=$dispenseQty position=$position")

      val overallTimeoutMs = MachineProtocol.overallTimeoutFor(dispenseQty)
      val outcome = withTimeoutOrNull(overallTimeoutMs) {
        startSequence(run)
        run.result.await()
      }
      if (outcome == null) {
        Log.e(
          TAG,
          "Overall process timed out after ${overallTimeoutMs / 1000} seconds at step $progress."
        )
      } else {
        success = outcome
      }
    } catch (e: CancellationException) {
      Log.w(TAG, "Dispense cancelled at step $progress.")
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "An unexpected error occurred in sendToMachine at step $progress: ${e.message}", e)
    } finally {
      // Must complete even if the caller was cancelled: the machine may be left mid-sequence.
      withContext(NonCancellable) {
        val stepAtEnd = finishRun(run)
        if (!success && stepAtEnd != DispenseStep.READY && stepAtEnd != DispenseStep.DONE) {
          shutdownMachine(stepAtEnd)
        } else if (!success) {
          Log.w(TAG, "Dispense ended unsuccessfully at step $stepAtEnd; no shutdown needed.")
        }
        progress = DispenseStep.READY
        _itemProgress.value = DispenseProgress.IDLE
        Log.i(TAG, "Dispense finished: success=$success")
      }
    }
    return success
  }

  private suspend fun resetInternalState() {
    stateMutex.withLock {
      ttyS1WriteData.clear()
      currentTtyS1CommNo = 0
      commandRetryCount = 0
      progress = DispenseStep.READY
    }
    Log.d(TAG, "Internal state has been reset.")
  }

  /**
   * Stops the run: late callbacks and timeouts of it become no-ops. Returns the step the machine
   * was in when the run ended.
   */
  private suspend fun finishRun(run: DispenseRun): DispenseStep {
    val stepAtEnd = stateMutex.withLock {
      run.finished = true
      cancelTimeout(run)
      progress
    }
    run.ttyS1Events.close()
    run.ttyS2Events.close()
    run.scope.cancel()
    return stepAtEnd
  }

  private suspend fun startSequence(run: DispenseRun) {
    stateMutex.withLock {
      run.scope.launch { for (data in run.ttyS1Events) handleTtyS1(run, data) }
      run.scope.launch { for (data in run.ttyS2Events) handleTtyS2(run, data) }

      val s1Started = serialPortManager.startReadingSerialttyS1 { run.ttyS1Events.trySend(it) }
      val s2Started = serialPortManager.startReadingSerialttyS2 { run.ttyS2Events.trySend(it) }
      if (!s1Started || !s2Started) {
        Log.e(TAG, "Cannot start serial readers (ttyS1=$s1Started ttyS2=$s2Started). Aborting.")
        run.result.complete(false)
        return@withLock
      }

      enterTtyS2Step(
        run, DispenseStep.LOCKING_RACK, MachineProtocol.CMD_LOCK_RACK, COMMUNICATION_TIMEOUT_MS
      )
    }
  }

  // ---- Step helpers (call with stateMutex held) ------------------------------------------------

  private fun fail(run: DispenseRun, reason: String) {
    Log.e(TAG, "Dispense FAILED at step $progress: $reason")
    cancelTimeout(run)
    run.result.complete(false)
  }

  /** Moves to a ttyS2 step: sends [command] and waits for the reply expected for [step]. */
  private fun enterTtyS2Step(run: DispenseRun, step: DispenseStep, command: String, timeoutMs: Long) {
    Log.i(TAG, "Step -> $step: sending '$command' (timeout ${timeoutMs}ms)")
    progress = step
    commandRetryCount = 0
    run.ttyS2Command = command
    run.ttyS2Timeout = timeoutMs
    if (!serialPortManager.writeSerialttyS2(command)) {
      Log.w(TAG, "Write of '$command' to ttyS2 failed; the timeout will retry.")
    }
    armTimeout(run, timeoutMs)
  }

  private fun expectedTtyS2Reply(step: DispenseStep): String? = when (step) {
    DispenseStep.LOCKING_RACK -> MachineProtocol.REPLY_RACK_LOCKED
    DispenseStep.OPENING_DOOR -> MachineProtocol.REPLY_DOOR_OPENED
    DispenseStep.LIFTING_UP,
    DispenseStep.LIFTING_TO_FIFTY,
    DispenseStep.LIFTING_DOWN -> MachineProtocol.REPLY_LIFT_ARRIVED

    DispenseStep.CLOSING_DOOR -> MachineProtocol.REPLY_DOOR_CLOSED
    DispenseStep.FINALIZING -> MachineProtocol.REPLY_RACK_UNLOCKED
    else -> null
  }

  private fun prepareTtyS1Command(slot: Int) {
    currentTtyS1CommNo = serialPortManager.getRunning()
    currentTtyS1CommNo = if (currentTtyS1CommNo >= 255) 1 else currentTtyS1CommNo + 1

    val command = serialPortManager.createSerialttyS1Command(
      slot = slot,
      communicationNumber = currentTtyS1CommNo,
      enableDropSensor = false,
      enableElevator = false
    )

    ttyS1WriteData.clear()
    ttyS1WriteData.addAll(command)
    commandRetryCount = 0
  }

  // ---- Timeouts --------------------------------------------------------------------------------

  private fun armTimeout(run: DispenseRun, timeoutMs: Long) {
    run.timeoutJob?.cancel()
    val generation = ++run.timeoutGeneration
    run.timeoutJob = run.scope.launch {
      delay(timeoutMs)
      stateMutex.withLock {
        // A reply may have arrived while this job waited for the lock.
        if (run.finished || run.result.isCompleted || generation != run.timeoutGeneration) {
          return@withLock
        }
        run.timeoutJob = null
        try {
          onStepTimeout(run)
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.e(TAG, "Error in timeout handler: ${e.message}", e)
          fail(run, "exception in timeout handler")
        }
      }
    }
  }

  private fun cancelTimeout(run: DispenseRun) {
    run.timeoutJob?.cancel()
    run.timeoutJob = null
    run.timeoutGeneration++
  }

  private fun onStepTimeout(run: DispenseRun) {
    val step = progress
    when (step) {
      DispenseStep.LOCKING_RACK,
      DispenseStep.OPENING_DOOR,
      DispenseStep.LIFTING_UP,
      DispenseStep.LIFTING_TO_FIFTY,
      DispenseStep.LIFTING_DOWN,
      DispenseStep.CLOSING_DOOR,
      DispenseStep.FINALIZING -> {
        commandRetryCount++
        Log.e(
          TAG,
          "Timeout in $step: no ttyS2 reply '${expectedTtyS2Reply(step)}' to '${run.ttyS2Command}'"
        )
        if (commandRetryCount > MAX_TTY_RETRY) {
          fail(run, "max retries reached")
        } else {
          Log.w(TAG, "Resending '${run.ttyS2Command}' (retry $commandRetryCount/$MAX_TTY_RETRY)")
          serialPortManager.writeSerialttyS2(run.ttyS2Command)
          armTimeout(run, run.ttyS2Timeout)
        }
      }

      DispenseStep.WAITING_FOR_POLL -> {
        commandRetryCount++
        Log.e(TAG, "Timeout in $step: no poll from VMC")
        if (commandRetryCount > MAX_TTY_RETRY) {
          fail(run, "max retries reached")
        } else {
          Log.w(TAG, "Still waiting for poll (retry $commandRetryCount/$MAX_TTY_RETRY)")
          armTimeout(run, COMMUNICATION_TIMEOUT_MS)
        }
      }

      DispenseStep.WAITING_FOR_CMD_ACK -> {
        commandRetryCount++
        Log.e(TAG, "Timeout in $step: VMC did not ACK the dispense packet")
        if (commandRetryCount > MAX_TTY_RETRY) {
          fail(run, "max retries reached")
        } else {
          // The packet is resent on the next poll.
          Log.w(TAG, "Back to WAITING_FOR_POLL to resend (retry $commandRetryCount/$MAX_TTY_RETRY)")
          progress = DispenseStep.WAITING_FOR_POLL
          armTimeout(run, COMMUNICATION_TIMEOUT_MS)
        }
      }

      DispenseStep.WAITING_FOR_DISPENSE_STATUS -> {
        // Never resend here: the VMC already accepted the packet and may still dispense.
        fail(run, "no dispense status within ${DISPENSE_STATUS_TIMEOUT_MS}ms")
      }

      DispenseStep.READY, DispenseStep.DONE -> Log.w(TAG, "Unexpected timeout in step $step")
    }
  }

  // ---- ttyS1 (VMC) -----------------------------------------------------------------------------

  private suspend fun handleTtyS1(run: DispenseRun, data: ByteArray) {
    stateMutex.withLock {
      if (run.finished || run.result.isCompleted) return@withLock
      try {
        processTtyS1(run, data)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Error handling ttyS1 data: ${e.message}", e)
        fail(run, "exception handling ttyS1 data")
      }
    }
  }

  private suspend fun processTtyS1(run: DispenseRun, data: ByteArray) {
    val hex = MachineProtocol.toHex(data)
    when {
      hex == MachineProtocol.VMC_POLL_REQUEST -> {
        if (progress == DispenseStep.WAITING_FOR_POLL && ttyS1WriteData.isNotEmpty()) {
          val cmdBytes = ttyS1WriteData.map { it.toByte() }.toByteArray()
          Log.i(TAG, "Poll received. Sending dispense packet: ${MachineProtocol.toHex(cmdBytes)}")
          if (!serialPortManager.writeSerialttyS1Raw(cmdBytes)) {
            Log.w(TAG, "Write of dispense packet to ttyS1 failed; the timeout will retry.")
          }
          progress = DispenseStep.WAITING_FOR_CMD_ACK
          armTimeout(run, COMMUNICATION_TIMEOUT_MS)
        } else {
          serialPortManager.writeSerialttyS1Ack()
        }
      }

      hex == MachineProtocol.VMC_ACK_RESPONSE -> {
        if (progress == DispenseStep.WAITING_FOR_CMD_ACK) {
          Log.i(TAG, "VMC ACKed the dispense packet. Step -> WAITING_FOR_DISPENSE_STATUS")
          cancelTimeout(run)
          commandRetryCount = 0
          serialPortManager.saveRunning(currentTtyS1CommNo)
          ttyS1WriteData.clear()
          progress = DispenseStep.WAITING_FOR_DISPENSE_STATUS
          armTimeout(run, DISPENSE_STATUS_TIMEOUT_MS)
        } else {
          Log.d(TAG, "Ignoring VMC ACK in step $progress")
        }
      }

      hex.startsWith(MachineProtocol.VMC_DISPENSE_STATUS_PREFIX) -> {
        if (progress == DispenseStep.WAITING_FOR_DISPENSE_STATUS) {
          onDispenseStatus(run, data)
        } else {
          Log.w(TAG, "Ignoring dispense status in step $progress: $hex")
        }
      }

      else -> Log.d(TAG, "Ignoring unknown ttyS1 data in step $progress: $hex")
    }
  }

  private suspend fun onDispenseStatus(run: DispenseRun, data: ByteArray) {
    cancelTimeout(run)
    commandRetryCount = 0
    serialPortManager.writeSerialttyS1Ack()

    val status = data.getOrNull(MachineProtocol.VMC_STATUS_BYTE_INDEX)?.toInt()?.and(0xFF)
    if (status == MachineProtocol.VMC_STATUS_SUCCESS) {
      run.itemsDispensed++
      Log.i(TAG, "Item ${run.itemIndex + 1}/${run.quantity} dispensed successfully.")
    } else {
      Log.e(TAG, "Item ${run.itemIndex + 1}/${run.quantity} NOT dispensed. Status byte: $status")
    }
    run.itemIndex++
    _itemProgress.value = DispenseProgress(run.itemIndex, run.quantity)

    if (run.itemIndex < run.quantity) {
      delay(200)
      prepareTtyS1Command(run.position)
      progress = DispenseStep.WAITING_FOR_POLL
      Log.i(TAG, "Step -> WAITING_FOR_POLL for item ${run.itemIndex + 1}/${run.quantity}")
      armTimeout(run, COMMUNICATION_TIMEOUT_MS)
    } else {
      enterTtyS2Step(
        run,
        DispenseStep.LIFTING_TO_FIFTY,
        MachineProtocol.CMD_LIFT_TO_FIFTY,
        COMMUNICATION_TIMEOUT_MS
      )
    }
  }

  // ---- ttyS2 (mechanics) -----------------------------------------------------------------------

  private suspend fun handleTtyS2(run: DispenseRun, data: ByteArray) {
    stateMutex.withLock {
      if (run.finished || run.result.isCompleted) return@withLock
      try {
        processTtyS2(run, data)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Error handling ttyS2 data: ${e.message}", e)
        fail(run, "exception handling ttyS2 data")
      }
    }
  }

  private suspend fun processTtyS2(run: DispenseRun, data: ByteArray) {
    val reply = MachineProtocol.normalizeReply(data)
    val expected = expectedTtyS2Reply(progress)
    if (expected == null || reply != expected) {
      Log.w(
        TAG,
        "Ignoring ttyS2 reply '$reply' in step $progress (expected: ${expected ?: "none"})"
      )
      return
    }

    Log.i(TAG, "ttyS2 reply '$reply' accepted in step $progress")
    cancelTimeout(run)
    commandRetryCount = 0

    when (progress) {
      DispenseStep.LOCKING_RACK -> enterTtyS2Step(
        run, DispenseStep.OPENING_DOOR, MachineProtocol.CMD_OPEN_DOOR, DOOR_MOVEMENT_TIMEOUT_MS
      )

      DispenseStep.OPENING_DOOR -> enterTtyS2Step(
        run, DispenseStep.LIFTING_UP, run.liftCommand, LIFT_MOVEMENT_TIMEOUT_MS
      )

      DispenseStep.LIFTING_UP -> {
        prepareTtyS1Command(run.position)
        progress = DispenseStep.WAITING_FOR_POLL
        Log.i(TAG, "Step -> WAITING_FOR_POLL for item 1/${run.quantity}")
        armTimeout(run, COMMUNICATION_TIMEOUT_MS)
      }

      DispenseStep.LIFTING_TO_FIFTY -> enterTtyS2Step(
        run, DispenseStep.LIFTING_DOWN, MachineProtocol.CMD_LIFT_TO_BOTTOM, COMMUNICATION_TIMEOUT_MS
      )

      DispenseStep.LIFTING_DOWN -> enterTtyS2Step(
        run, DispenseStep.CLOSING_DOOR, MachineProtocol.CMD_CLOSE_DOOR, DOOR_MOVEMENT_TIMEOUT_MS
      )

      DispenseStep.CLOSING_DOOR -> enterTtyS2Step(
        run, DispenseStep.FINALIZING, MachineProtocol.CMD_UNLOCK_RACK, COMMUNICATION_TIMEOUT_MS
      )

      DispenseStep.FINALIZING -> {
        progress = DispenseStep.DONE
        delay(200)
        val allDispensed = run.itemsDispensed == run.quantity
        Log.i(
          TAG,
          "Mechanical sequence complete. Dispensed ${run.itemsDispensed}/${run.quantity}."
        )
        run.result.complete(allDispensed)
      }

      else -> Unit
    }
  }

  // ------------------------------------------------------------------------------------------
  // Shutdown
  // ------------------------------------------------------------------------------------------

  /**
   * Brings the machine to a safe state after a failed run. Runs to completion (it is awaited by
   * sendToMachine) so a following dispense cannot start mid-shutdown.
   *  - failed while locking the rack: only unlock.
   *  - failed later: lift to bottom -> close door -> unlock; each step continues on timeout.
   */
  private suspend fun shutdownMachine(failedStep: DispenseStep) {
    Log.e(TAG, "!!! INITIATING SHUTDOWN !!! Failed at step: $failedStep")

    withContext(NonCancellable) {
      // Unbounded so no reply is dropped; stale replies are drained before each command.
      val replies = Channel<String>(Channel.UNLIMITED)
      try {
        val listening = serialPortManager.startReadingSerialttyS2 {
          replies.trySend(MachineProtocol.normalizeReply(it))
        }
        if (!listening) {
          Log.e(TAG, "Shutdown: cannot read from ttyS2 (port not connected). Giving up.")
          return@withContext
        }

        if (failedStep == DispenseStep.LOCKING_RACK) {
          Log.w(TAG, "Shutdown: failed while locking rack. Unlocking only.")
          shutdownStep(
            "unlock rack", MachineProtocol.CMD_UNLOCK_RACK, MachineProtocol.REPLY_RACK_UNLOCKED,
            COMMUNICATION_TIMEOUT_MS, replies
          )
        } else {
          Log.w(TAG, "Shutdown sequence: lift down -> close door -> unlock rack")
          shutdownStep(
            "lift to bottom", MachineProtocol.CMD_LIFT_TO_BOTTOM, MachineProtocol.REPLY_LIFT_ARRIVED,
            LIFT_MOVEMENT_TIMEOUT_MS, replies
          )
          shutdownStep(
            "close door", MachineProtocol.CMD_CLOSE_DOOR, MachineProtocol.REPLY_DOOR_CLOSED,
            DOOR_MOVEMENT_TIMEOUT_MS, replies
          )
          shutdownStep(
            "unlock rack", MachineProtocol.CMD_UNLOCK_RACK, MachineProtocol.REPLY_RACK_UNLOCKED,
            COMMUNICATION_TIMEOUT_MS, replies
          )
        }
        Log.i(TAG, "Shutdown sequence complete.")
      } catch (e: Exception) {
        Log.e(TAG, "Exception during shutdown: ${e.message}", e)
      } finally {
        replies.close()
      }
    }
  }

  /** Sends [command], waits up to [timeoutMs] for [expected]. Returns false on timeout. */
  private suspend fun shutdownStep(
    name: String,
    command: String,
    expected: String,
    timeoutMs: Long,
    replies: Channel<String>
  ): Boolean {
    while (replies.tryReceive().isSuccess) {
      // drop stale replies from the failed run
    }
    Log.d(TAG, "Shutdown: $name -> sending '$command'")
    if (!serialPortManager.writeSerialttyS2(command)) {
      Log.e(TAG, "Shutdown: write of '$command' failed.")
    }

    val arrived = withTimeoutOrNull(timeoutMs) {
      while (true) {
        val reply = replies.receive()
        if (reply == expected) break
        Log.w(TAG, "Shutdown: ignoring ttyS2 reply '$reply' while waiting for '$expected'")
      }
      true
    } == true

    if (arrived) {
      Log.i(TAG, "Shutdown: $name done.")
    } else {
      Log.e(TAG, "Shutdown: timeout waiting for '$expected' after $name. Continuing...")
    }
    return arrived
  }

  // ------------------------------------------------------------------------------------------
  // Test tools (serialized with the dispense sequence)
  // ------------------------------------------------------------------------------------------

  suspend fun sendTestModuleStty1(position: Int): Map<String, String>? =
    operationMutex.withLock { runTestModuleStty1(position) }

  suspend fun sendTestModuleStty2(asciiCommandString: String): ByteArray? =
    operationMutex.withLock { runTestModuleStty2(asciiCommandString) }

  private suspend fun runTestModuleStty1(position: Int): Map<String, String>? {
    Log.d(TAG, "[TEST_DISPENSE] Starting test for position: $position")

    val lastKnownCommNo = serialPortManager.getRunning()
    val testCommNo = if (lastKnownCommNo >= 255) 1 else lastKnownCommNo + 1
    val commandList = serialPortManager.createSerialttyS1Command(
      slot = position,
      communicationNumber = testCommNo,
      enableDropSensor = false,
      enableElevator = false
    )
    val commandBytes = commandList.map { it.toByte() }.toByteArray()
    Log.d(
      TAG,
      "[TEST_DISPENSE] Prepared command: ${commandBytes.joinToString(" ") { "%02x".format(it) }}"
    )

    val responseChannel = Channel<ByteArray>(Channel.CONFLATED)

    val listenerJob = CoroutineScope(ioContext).launch {
      serialPortManager.startReadingSerialttyS1 { data ->
        val responseHex = MachineProtocol.toHex(data)

        when {
          responseHex == MachineProtocol.VMC_POLL_REQUEST -> {
            Log.d(TAG, "[TEST_DISPENSE] Poll received. Sending command now.")
            serialPortManager.writeSerialttyS1Raw(commandBytes)
          }

          responseHex == MachineProtocol.VMC_ACK_RESPONSE -> {
            Log.d(TAG, "[TEST_DISPENSE] ACK received!")
            serialPortManager.saveRunning(testCommNo)
            responseChannel.trySend(data)
          }

          responseHex.startsWith(MachineProtocol.VMC_DISPENSE_STATUS_PREFIX) -> {
            Log.d(TAG, "[TEST_DISPENSE] Dispense Status received!")
            serialPortManager.writeSerialttyS1Ack()
            responseChannel.trySend(data)
          }

          else -> {
          }
        }
      }
    }

    val results = mutableMapOf<String, String>()
    try {
      val ackResponse = withTimeoutOrNull(5000L) {
        responseChannel.receive()
      }

      if (ackResponse != null && MachineProtocol.toHex(ackResponse) == MachineProtocol.VMC_ACK_RESPONSE) {
        results["ACK"] = "OK"

        val statusResponse = withTimeoutOrNull(15000L) {
          responseChannel.receive()
        }

        if (statusResponse != null) {
          results["STATUS"] = MachineProtocol.toHex(statusResponse)
        } else {
          results["STATUS"] = "Timeout waiting for status"
          Log.w(TAG, "[TEST_DISPENSE] Timeout waiting for dispense status.")
        }
      } else {
        results["ACK"] = "Timeout or Invalid ACK"
        Log.e(TAG, "[TEST_DISPENSE] Failed to receive ACK.")
      }

    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "[TEST_DISPENSE] Exception during test: ${e.message}")
      return null
    } finally {
      listenerJob.cancel()
      responseChannel.close()
      Log.d(TAG, "[TEST_DISPENSE] Test finished.")
    }

    return results
  }

  private suspend fun runTestModuleStty2(asciiCommandString: String): ByteArray? {
    Log.d(TAG, "[TEST_S2] Sending command: $asciiCommandString")

    val responseChannel = Channel<ByteArray>(Channel.CONFLATED)

    serialPortManager.startReadingSerialttyS2 { data ->
      responseChannel.trySend(data)
    }

    val success = serialPortManager.writeSerialttyS2(asciiCommandString)
    if (!success) {
      Log.e(TAG, "[TEST_S2] Failed to write to serial port.")
      responseChannel.close()
      return null
    }

    val response = withTimeoutOrNull(5000L) {
      responseChannel.receive()
    }

    responseChannel.close()

    if (response != null) {
      Log.d(TAG, "[TEST_S2] Received: ${response.joinToString(" ") { "%02x".format(it) }}")
    } else {
      Log.w(TAG, "[TEST_S2] No response within 5 seconds.")
    }

    return response
  }
}
