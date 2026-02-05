package com.jpradd.ramtray.cleanup

import com.jpradd.ramtray.logging.Log
import java.nio.file.*
import java.nio.file.attribute.BasicFileAttributes
import java.time.Duration
import java.time.Instant
import kotlin.io.path.*

object TempCleaner {

    fun cleanUserTemp(options: TempCleanOptions): TempCleanReport {
        val tempDir = Paths.get(System.getProperty("java.io.tmpdir")).normalize()

        if (!tempDir.exists() || !tempDir.isDirectory()) {
            return TempCleanReport(0, 0, 0, listOf("Diretório TEMP inválido: $tempDir"))
        }

        val cutoff = Instant.now().minus(Duration.ofMinutes(options.minAgeMinutes))
        var scanned = 0
        var deleted = 0
        var deletedBytes = 0L
        val failures = mutableListOf<String>()

        fun isExcluded(path: Path): Boolean {
            val name = path.fileName?.toString() ?: return false
            return options.exclusions.any { glob ->
                val matcher = FileSystems.getDefault().getPathMatcher("glob:$glob")
                matcher.matches(Paths.get(name))
            }
        }

        Files.walkFileTree(tempDir, object : SimpleFileVisitor<Path>() {
            override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                scanned++

                if (isExcluded(file)) return FileVisitResult.CONTINUE

                val lastMod = attrs.lastModifiedTime().toInstant()
                if (lastMod.isAfter(cutoff)) return FileVisitResult.CONTINUE
                if (attrs.isSymbolicLink) return FileVisitResult.CONTINUE

                try {
                    val size = attrs.size()
                    if (options.dryRun) {
                        Log.info("DRY-RUN: deletaria $file ($size bytes)")
                    } else {
                        Files.deleteIfExists(file)
                        deleted++
                        deletedBytes += size
                    }
                } catch (e: Exception) {
                    failures.add("Falha ao deletar $file: ${e::class.simpleName}: ${e.message}")
                }
                return FileVisitResult.CONTINUE
            }

            override fun postVisitDirectory(dir: Path, exc: java.io.IOException?): FileVisitResult {
                if (dir != tempDir && exc == null && !options.dryRun) {
                    try { dir.deleteIfExists() } catch (_: Exception) {}
                }
                return FileVisitResult.CONTINUE
            }
        })

        return TempCleanReport(scanned, deleted, deletedBytes, failures)
    }
}
