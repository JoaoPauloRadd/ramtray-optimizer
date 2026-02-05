package com.jpradd.ramtray.win

import com.sun.jna.Native
import com.sun.jna.platform.win32.Kernel32
import com.sun.jna.platform.win32.WinNT
import com.sun.jna.platform.win32.WinNT.HANDLE
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions

interface PsapiEx : StdCallLibrary {
    fun EmptyWorkingSet(hProcess: HANDLE): Boolean

    companion object {
        val INSTANCE: PsapiEx =
            Native.load("psapi", PsapiEx::class.java, W32APIOptions.DEFAULT_OPTIONS)
    }
}

data class TrimResult(
    val pid: Int,
    val exeName: String,
    val success: Boolean,
    val lastError: Int? = null
)

object WinWorkingSet {
    private const val DESIRED_ACCESS =
        WinNT.PROCESS_QUERY_INFORMATION or WinNT.PROCESS_SET_QUOTA

    fun trimProcess(pid: Int, exeName: String): TrimResult {
        val hProcess = Kernel32.INSTANCE.OpenProcess(DESIRED_ACCESS, false, pid)
            ?: return TrimResult(pid, exeName, success = false, lastError = WinErrors.lastError())

        try {
            val ok = PsapiEx.INSTANCE.EmptyWorkingSet(hProcess)
            return if (ok) TrimResult(pid, exeName, true)
            else TrimResult(pid, exeName, false, WinErrors.lastError())
        } finally {
            Kernel32.INSTANCE.CloseHandle(hProcess)
        }
    }
}
