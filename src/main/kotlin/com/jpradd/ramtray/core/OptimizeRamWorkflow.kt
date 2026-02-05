package com.jpradd.ramtray.core

import com.jpradd.ramtray.cleanup.TempCleanOptions
import com.jpradd.ramtray.cleanup.TempCleaner
import com.jpradd.ramtray.logging.Log
import com.jpradd.ramtray.win.WinProcesses
import com.jpradd.ramtray.win.WinWorkingSet
import kotlinx.coroutines.delay

object ProcessSelection {
    fun selectTargets(options: OptimizeOptions): List<com.jpradd.ramtray.win.ProcInfo> {
        val all = WinProcesses.enumerateAll()
        val currentSession = WinProcesses.currentSessionId()
        val currentSid = if (options.useOwnerSidFilterWhenPossible) WinProcesses.currentUserSidString() else null

        return all
            .asSequence()
            .filter { it.pid > 0 && it.pid != 4 }
            .filter { proc ->
                if (options.includeSystemProcesses) true
                else {
                    val sid = WinProcesses.sessionIdOf(proc.pid)
                    sid != null && sid == currentSession
                }
            }
            .filter { proc ->
                if (!options.includeSystemProcesses && currentSid != null) {
                    val ownerSid = WinProcesses.ownerSidString(proc.pid)
                    ownerSid == null || ownerSid == currentSid
                } else true
            }
            .toList()
    }
}

class OptimizeRamWorkflow {

    suspend fun run(options: OptimizeOptions, takeDelayedSnapshotSeconds: Long? = 3): OptimizeReport {
        val before = Metrics.takeRamSnapshot()

        val targets = ProcessSelection.selectTargets(options)
        Log.info("Alvos selecionados: ${targets.size}")

        // 1) Trim (sempre primeiro)
        val trimResults = targets.map { proc ->
            val r = WinWorkingSet.trimProcess(proc.pid, proc.exeName)
            if (!r.success) {
                Log.warn("Trim falhou pid=${r.pid} exe=${r.exeName} err=${r.lastError}")
            }
            r
        }

        // 2) Temporários (sempre depois)
        val tempReport = TempCleaner.cleanUserTemp(
            TempCleanOptions(
                dryRun = options.tempDryRun,
                minAgeMinutes = options.tempMinAgeMinutes,
                exclusions = options.tempExclusions
            )
        )

        val afterImmediate = Metrics.takeRamSnapshot()

        val afterDelayed = if (takeDelayedSnapshotSeconds != null) {
            delay(takeDelayedSnapshotSeconds * 1000)
            Metrics.takeRamSnapshot()
        } else null

        return OptimizeReport(
            before = before,
            afterImmediate = afterImmediate,
            afterDelayed = afterDelayed,
            trimmed = trimResults,
            temp = tempReport
        )
    }
}
