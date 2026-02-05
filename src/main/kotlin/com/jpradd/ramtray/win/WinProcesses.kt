package com.jpradd.ramtray.win

import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.platform.win32.*
import com.sun.jna.platform.win32.Tlhelp32.PROCESSENTRY32
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions

data class ProcInfo(
    val pid: Int,
    val exeName: String
)

private interface Advapi32Ex : StdCallLibrary {
    fun GetTokenInformation(
        TokenHandle: WinNT.HANDLE,
        TokenInformationClass: Int,
        TokenInformation: Pointer?,
        TokenInformationLength: Int,
        ReturnLength: IntByReference
    ): Boolean

    companion object {
        val INSTANCE: Advapi32Ex =
            Native.load("Advapi32", Advapi32Ex::class.java, W32APIOptions.DEFAULT_OPTIONS)
    }
}

object WinProcesses {

    fun enumerateAll(): List<ProcInfo> {
        val snapshot = Kernel32.INSTANCE.CreateToolhelp32Snapshot(
            WinDef.DWORD(Tlhelp32.TH32CS_SNAPPROCESS.toLong()),
            WinDef.DWORD(0L)
        )

        if (WinBase.INVALID_HANDLE_VALUE == snapshot) {
            throw IllegalStateException("CreateToolhelp32Snapshot falhou. GetLastError=${WinErrors.lastError()}")
        }

        try {
            val entry = PROCESSENTRY32()
            entry.dwSize = WinDef.DWORD(entry.size().toLong())

            val out = mutableListOf<ProcInfo>()
            var ok = Kernel32.INSTANCE.Process32First(snapshot, entry)
            while (ok) {
                val pid = entry.th32ProcessID.toInt()
                val name = Native.toString(entry.szExeFile)
                out.add(ProcInfo(pid, name))
                ok = Kernel32.INSTANCE.Process32Next(snapshot, entry)
            }
            return out
        } finally {
            Kernel32.INSTANCE.CloseHandle(snapshot)
        }
    }

    fun currentSessionId(): Int {
        val pid = Kernel32.INSTANCE.GetCurrentProcessId()
        val ref = IntByReference()
        val ok = Kernel32.INSTANCE.ProcessIdToSessionId(pid, ref)
        if (!ok) throw IllegalStateException("ProcessIdToSessionId falhou. GetLastError=${WinErrors.lastError()}")
        return ref.value
    }

    fun sessionIdOf(pid: Int): Int? {
        val ref = IntByReference()
        val ok = Kernel32.INSTANCE.ProcessIdToSessionId(pid, ref)
        return if (ok) ref.value else null
    }

    fun currentUserSidString(): String? {
        val hProcess = Kernel32.INSTANCE.GetCurrentProcess()
        val tokenRef = WinNT.HANDLEByReference()
        val okTok = Advapi32.INSTANCE.OpenProcessToken(hProcess, WinNT.TOKEN_QUERY, tokenRef)
        if (!okTok) return null
        return tokenRef.value.useClose { token -> tokenUserSidString(token) }
    }

    fun ownerSidString(pid: Int): String? {
        val hProcess = Kernel32.INSTANCE.OpenProcess(WinNT.PROCESS_QUERY_LIMITED_INFORMATION, false, pid) ?: return null
        try {
            val tokenRef = WinNT.HANDLEByReference()
            val okTok = Advapi32.INSTANCE.OpenProcessToken(hProcess, WinNT.TOKEN_QUERY, tokenRef)
            if (!okTok) return null
            return tokenRef.value.useClose { token -> tokenUserSidString(token) }
        } finally {
            Kernel32.INSTANCE.CloseHandle(hProcess)
        }
    }

    private fun tokenUserSidString(token: WinNT.HANDLE): String? {
        return try {
            val needed = IntByReference(0)

            Advapi32Ex.INSTANCE.GetTokenInformation(
                token,
                WinNT.TOKEN_INFORMATION_CLASS.TokenUser,
                null,
                0,
                needed
            )

            val size = needed.value
            if (size <= 0) return null

            val buffer = Memory(size.toLong())
            val ok = Advapi32Ex.INSTANCE.GetTokenInformation(
                token,
                WinNT.TOKEN_INFORMATION_CLASS.TokenUser,
                buffer,
                size,
                needed
            )
            if (!ok) return null

            val sidPtr = buffer.getPointer(0)
            if (sidPtr == Pointer.NULL) return null

            val sid = WinNT.PSID(sidPtr)
            Advapi32Util.convertSidToStringSid(sid)
        } catch (t: Throwable) {
            null
        }
    }




    private inline fun WinNT.HANDLE.useClose(block: (WinNT.HANDLE) -> String?): String? {
        try {
            return block(this)
        } finally {
            Kernel32.INSTANCE.CloseHandle(this)
        }
    }
}
