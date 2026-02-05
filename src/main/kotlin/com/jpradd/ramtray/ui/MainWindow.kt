package com.jpradd.ramtray.ui

import com.jpradd.ramtray.core.Metrics
import com.jpradd.ramtray.core.OptimizeOptions
import com.jpradd.ramtray.core.OptimizeRamWorkflow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.swing.Swing
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.Image
import javax.swing.*

class MainWindow : JFrame("RAM Tray Optimizer") {

    // Contexto de UI (EDT/Swing) + SupervisorJob
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Swing)

    private val lblTotal = JLabel("Total: -")
    private val lblUsed = JLabel("Em uso: -")
    private val lblAvail = JLabel("Disponível: -")
    private val lblDelta = JLabel("Δ Used%: -")
    private val txtStatus = JLabel("Pronto.")

    private val txtSummary = JTextArea(10, 62).apply {
        isEditable = false
        lineWrap = true
        wrapStyleWord = true
    }

    private val chkIncludeSystem = JCheckBox("Incluir processos do sistema (exige admin/UAC)", false)
    private val chkDryRun = JCheckBox("Dry-run (não deletar temporários)", false)

    private val btnOptimize = JButton("Otimizar RAM").apply {
        addActionListener { onOptimizeClicked() }
    }

    init {
        defaultCloseOperation = HIDE_ON_CLOSE
        layout = BorderLayout(10, 10)

        // Ícone da janela (titlebar / Alt-Tab / taskbar)
        loadImageOrNull("/icons/app.png")?.let { iconImage = it }

        val top = JPanel(FlowLayout(FlowLayout.LEFT)).apply {
            add(lblTotal)
            add(lblUsed)
            add(lblAvail)
            add(lblDelta)
        }

        val opts = JPanel(FlowLayout(FlowLayout.LEFT)).apply {
            add(chkIncludeSystem)
            add(chkDryRun)
        }

        val center = JScrollPane(txtSummary)

        val bottom = JPanel(BorderLayout()).apply {
            add(btnOptimize, BorderLayout.WEST)
            add(txtStatus, BorderLayout.CENTER)
        }

        // SOUTH: opções + barra inferior
        val south = JPanel(BorderLayout()).apply {
            add(opts, BorderLayout.NORTH)
            add(bottom, BorderLayout.SOUTH)
        }

        add(top, BorderLayout.NORTH)
        add(center, BorderLayout.CENTER)
        add(south, BorderLayout.SOUTH)

        pack()
        setLocationRelativeTo(null)

        refreshMetrics()
    }

    private fun loadImageOrNull(path: String): Image? {
        val url = this::class.java.getResource(path) ?: return null
        return ImageIcon(url).image
    }

    fun showWindow() {
        isVisible = true
        toFront()
    }

    fun refreshMetrics() {
        val snap = Metrics.takeRamSnapshot()
        val ram = snap.ram
        lblTotal.text = "Total: ${UiFormat.bytesToGbString(ram.totalBytes)} GB"
        lblUsed.text = "Em uso: ${String.format("%.1f", ram.usedPercent)}%"
        lblAvail.text = "Disponível: ${UiFormat.bytesToGbString(ram.availBytes)} GB"
    }

    private fun onOptimizeClicked() {
        val opts = OptimizeOptions(
            includeSystemProcesses = chkIncludeSystem.isSelected,
            tempDryRun = chkDryRun.isSelected
        )

        if (opts.includeSystemProcesses) {
            val res = JOptionPane.showConfirmDialog(
                this,
                "Isso pode tentar otimizar processos protegidos e gerar falhas (ACCESS_DENIED).\n" +
                        "Para incluir processos do sistema, normalmente é necessário executar como Administrador.\n\n" +
                        "Deseja continuar?",
                "Confirmação",
                JOptionPane.YES_NO_OPTION
            )
            if (res != JOptionPane.YES_OPTION) return
        }

        btnOptimize.isEnabled = false
        txtStatus.text = "Executando: trim → temporários..."
        txtSummary.text = ""

        scope.launch {
            try {
                val report = withContext(Dispatchers.IO) {
                    OptimizeRamWorkflow().run(opts, takeDelayedSnapshotSeconds = 3)
                }

                val b = report.before.ram
                val a = report.afterImmediate.ram
                val deltaPct = a.usedPercent - b.usedPercent

                lblDelta.text = "Δ Used%: ${String.format("%.1f", deltaPct)}"
                txtSummary.text = UiFormat.summarize(report) +
                        "\n\nHonestidade: 'RAM em uso' pode flutuar por cache/standby do Windows; ganhos podem ser temporários.\n" +
                        "Métricas via GlobalMemoryStatusEx (Windows), não heap da JVM."

                txtStatus.text = UiFormat.completedStatus(report.before.ram, report.afterImmediate.ram)

                refreshMetrics()
            } catch (t: Throwable) {
                txtStatus.text = "Falha: ${t::class.java.simpleName}: ${t.message}"
                txtSummary.text = t.stackTraceToString()
            } finally {
                btnOptimize.isEnabled = true
            }
        }
    }
}
