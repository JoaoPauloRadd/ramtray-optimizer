package com.jpradd.ramtray.core

import com.jpradd.ramtray.cleanup.TempCleanReport
import com.jpradd.ramtray.win.TrimResult

data class OptimizeReport(
    val before: RamSnapshot,
    val afterImmediate: RamSnapshot,
    val afterDelayed: RamSnapshot?,
    val trimmed: List<TrimResult>,
    val temp: TempCleanReport
)
