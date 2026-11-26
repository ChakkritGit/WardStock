package com.thanes.wardstock.services.simulator

import com.thanes.wardstock.services.usb.SerialPortGateway

/** Release builds contain no simulator: there is never a stand-in for the real machine. */
object SimulatorFactory {
  fun create(): SerialPortGateway? = null
}
