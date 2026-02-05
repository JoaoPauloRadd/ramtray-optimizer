package com.jpradd.ramtray.ui

import com.jpradd.ramtray.core.OptimizeReport
import com.jpradd.ramtray.win.SystemRam
import java.text.DecimalFormat
import kotlin.math.abs

object UiFormat {
    private val df1 = DecimalFormat("0.0")

    fun bytesToGbString(bytes: Long): String =
        df1.format(bytes.toDouble() / (1024.0 * 1024.0 * 1024.0))

    fun bytesToHuman(bytes: Long): String {
        val b = abs(bytes.toDouble())
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0

        return when {
            b >= gb -> "${df1.format(b / gb)} GB"
            b >= mb -> "${df1.format(b / mb)} MB"
            b >= kb -> "${df1.format(b / kb)} KB"
            else -> "${b.toLong()} B"
        }
    }

    fun completedStatus(before: SystemRam, after: SystemRam): String {
        val beforePct = before.usedPercent
        val afterPct = after.usedPercent
        val freedBytes = before.usedBytes - after.usedBytes

        // “zona morta” para não ficar mudando por ruído (ajuste como quiser)
        val thresholdBytes = 8L * 1024L * 1024L // 8 MB

        return when {
            freedBytes > thresholdBytes ->
                "Concluído: foi de ${df1.format(beforePct)}% → ${df1.format(afterPct)}% (${bytesToHuman(freedBytes)} liberados)"

            freedBytes < -thresholdBytes ->
                "Concluído: foi de ${df1.format(beforePct)}% → ${df1.format(afterPct)}% (uso aumentou ${bytesToHuman(freedBytes)} — flutuação do Windows)"

            else ->
                "Concluído: nada mais foi liberado. Já está otimizado."
        }
    }

    fun summarize(report: OptimizeReport): String {
        val b = report.before.ram
        val a = report.afterImmediate.ram
        val deltaPct = a.usedPercent - b.usedPercent
        val ok = report.trimmed.count { it.success }
        val fail = report.trimmed.size - ok
        val freedBytes = b.usedBytes - a.usedBytes

        return "Trim: ok=$ok falhas=$fail | TEMP: deletados=${report.temp.deletedFiles} (${report.temp.deletedBytes} bytes) | " +
                "ΔUsed%=${df1.format(deltaPct)} | ΔRAM=${bytesToHuman(freedBytes)}"
    }
}
