package com.jpradd.ramtray.logging

import java.time.Instant

object Log {
    fun info(msg: String) = println("${Instant.now()} [INFO] $msg")
    fun warn(msg: String) = println("${Instant.now()} [WARN] $msg")
}
