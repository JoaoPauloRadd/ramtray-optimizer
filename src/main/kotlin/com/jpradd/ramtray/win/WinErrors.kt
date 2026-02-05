package com.jpradd.ramtray.win

import com.sun.jna.platform.win32.Kernel32

object WinErrors {
    fun lastError(): Int = Kernel32.INSTANCE.GetLastError()
}
