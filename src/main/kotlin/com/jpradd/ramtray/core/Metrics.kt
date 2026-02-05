package com.jpradd.ramtray.core

import com.jpradd.ramtray.win.SystemRam
import com.jpradd.ramtray.win.WinMemory
import java.time.Instant

data class RamSnapshot(
    val at: Instant,
    val ram: SystemRam
)

object Metrics {
    fun takeRamSnapshot(): RamSnapshot = RamSnapshot(
        at = Instant.now(),
        ram = WinMemory.querySystemRam()
    )
}
