package com.thanes.wardstock.ui.components.dispense

import androidx.annotation.StringRes
import com.thanes.wardstock.R
import com.thanes.wardstock.services.machine.DispenseStep
import com.thanes.wardstock.ui.designsystem.components.WsStepState

/** User-facing groups of the machine's [DispenseStep]s, in the order they happen. */
enum class DispenseStage(@StringRes val labelRes: Int) {
  LockRack(R.string.ui1_stage_lock),
  OpenDoor(R.string.ui1_stage_door),
  MoveLift(R.string.ui1_stage_lift),
  Dispensing(R.string.ui1_stage_dispense),
  ReturnLift(R.string.ui1_stage_return),
  CloseDoor(R.string.ui1_stage_close),
  Done(R.string.ui1_stage_done),
}

/** Maps a raw machine step to its user-facing stage; null while the machine is idle. */
fun DispenseStep.toStage(): DispenseStage? = when (this) {
  DispenseStep.READY -> null
  DispenseStep.LOCKING_RACK -> DispenseStage.LockRack
  DispenseStep.OPENING_DOOR -> DispenseStage.OpenDoor
  DispenseStep.LIFTING_UP -> DispenseStage.MoveLift
  DispenseStep.WAITING_FOR_POLL,
  DispenseStep.WAITING_FOR_CMD_ACK,
  DispenseStep.WAITING_FOR_DISPENSE_STATUS -> DispenseStage.Dispensing

  DispenseStep.LIFTING_TO_FIFTY,
  DispenseStep.LIFTING_DOWN -> DispenseStage.ReturnLift

  // Unlocking the rack is the last part of closing up.
  DispenseStep.CLOSING_DOOR,
  DispenseStep.FINALIZING -> DispenseStage.CloseDoor

  DispenseStep.DONE -> DispenseStage.Done
}

/**
 * State of every [DispenseStage] given the stage the machine is in ([current]; null before the
 * first step is reported, which shows the first stage as in progress). With [failed] the
 * current stage is the one that went wrong.
 */
fun dispenseStageStates(current: DispenseStage?, failed: Boolean = false): List<WsStepState> {
  val currentIndex = current?.ordinal ?: 0
  return DispenseStage.entries.map { stage ->
    when {
      stage.ordinal < currentIndex -> WsStepState.Done
      stage.ordinal > currentIndex -> WsStepState.Pending
      failed -> WsStepState.Error
      stage == DispenseStage.Done -> WsStepState.Done
      else -> WsStepState.Current
    }
  }
}
