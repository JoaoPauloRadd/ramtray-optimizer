package com.jpradd.ramtray.cleanup

data class TempCleanReport(
    val scannedFiles: Int,
    val deletedFiles: Int,
    val deletedBytes: Long,
    val failures: List<String>
)
