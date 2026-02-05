package com.jpradd.ramtray.cleanup

data class TempCleanOptions(
    val dryRun: Boolean,
    val minAgeMinutes: Long,
    val exclusions: List<String>
)
