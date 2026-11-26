package com.thanes.wardstock.services.simulator

import com.thanes.wardstock.services.usb.SerialPortGateway
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Debug builds: a [FakeMachine] stands in when the real serial ports cannot be opened. */
object SimulatorFactory {
  fun create(): SerialPortGateway? =
    FakeMachine(CoroutineScope(SupervisorJob() + Dispatchers.Default))
}
