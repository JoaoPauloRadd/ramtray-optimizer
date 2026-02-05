package com.jpradd.ramtray.core

data class OptimizeOptions(
    val includeSystemProcesses: Boolean = false,
    val useOwnerSidFilterWhenPossible: Boolean = true,
    val confirmIfManyProcesses: Boolean = true,
    val manyProcessThreshold: Int = 30,

    val tempDryRun: Boolean = false,
    val tempMinAgeMinutes: Long = 30,
    val tempExclusions: List<String> = listOf("*.log", "*.tmp.lock")
)
