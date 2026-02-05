package com.jpradd.ramtray.win

import com.sun.jna.Native
import com.sun.jna.Structure
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions

data class SystemRam(
    val totalBytes: Long,
    val availBytes: Long
) {
    val usedBytes: Long get() = totalBytes - availBytes
    val usedPercent: Double get() =
        if (totalBytes > 0) (100.0 * usedBytes.toDouble() / totalBytes.toDouble()) else 0.0
}

interface Kernel32Ex : StdCallLibrary {
    fun GlobalMemoryStatusEx(lpBuffer: MEMORYSTATUSEX): Boolean

    @Structure.FieldOrder(
        "dwLength",
        "dwMemoryLoad",
        "ullTotalPhys",
        "ullAvailPhys",
        "ullTotalPageFile",
        "ullAvailPageFile",
        "ullTotalVirtual",
        "ullAvailVirtual",
        "ullAvailExtendedVirtual"
    )
    class MEMORYSTATUSEX : Structure() {
        @JvmField var dwLength: Int = size()
        @JvmField var dwMemoryLoad: Int = 0
        @JvmField var ullTotalPhys: Long = 0
        @JvmField var ullAvailPhys: Long = 0
        @JvmField var ullTotalPageFile: Long = 0
        @JvmField var ullAvailPageFile: Long = 0
        @JvmField var ullTotalVirtual: Long = 0
        @JvmField var ullAvailVirtual: Long = 0
        @JvmField var ullAvailExtendedVirtual: Long = 0
    }

    companion object {
        val INSTANCE: Kernel32Ex =
            Native.load("kernel32", Kernel32Ex::class.java, W32APIOptions.DEFAULT_OPTIONS)
    }
}

object WinMemory {
    fun querySystemRam(): SystemRam {
        val s = Kernel32Ex.MEMORYSTATUSEX().apply { dwLength = size() }
        val ok = Kernel32Ex.INSTANCE.GlobalMemoryStatusEx(s)
        if (!ok) throw IllegalStateException("GlobalMemoryStatusEx falhou. GetLastError=${WinErrors.lastError()}")
        return SystemRam(totalBytes = s.ullTotalPhys, availBytes = s.ullAvailPhys)
    }
}
