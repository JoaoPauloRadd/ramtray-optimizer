package com.jpradd.ramtray.ui

import java.awt.*
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import javax.swing.SwingUtilities

class TrayApp(private val window: MainWindow) {

    fun start() {
        if (!SystemTray.isSupported()) {
            window.showWindow()
            return
        }

        val tray = SystemTray.getSystemTray()

        val menu = PopupMenu()

        val itemShow = MenuItem("Abrir").apply {
            addActionListener { SwingUtilities.invokeLater { window.showWindow() } }
        }
        val itemRefresh = MenuItem("Atualizar métricas").apply {
            addActionListener { SwingUtilities.invokeLater { window.refreshMetrics() } }
        }
        val itemExit = MenuItem("Sair").apply {
            addActionListener { System.exit(0) }
        }

        menu.add(itemShow)
        menu.add(itemRefresh)
        menu.addSeparator()
        menu.add(itemExit)

        val trayIcon = TrayIcon(loadTrayImage(), "RAM Tray Optimizer", menu).apply {
            isImageAutoSize = true
            addActionListener { SwingUtilities.invokeLater { window.showWindow() } }
        }

        tray.add(trayIcon)
    }

    /**
     * Carrega um PNG do classpath (resources) e faz fallback se falhar.
     * Ideal: usar um PNG 16x16 ou 32x32 em /icons/app.png
     */
    private fun loadTrayImage(): Image {
        // tenta resource
        val resource = TrayApp::class.java.getResource("/icons/app_16x16.png")
        if (resource != null) {
            try {
                val img = ImageIO.read(resource)
                if (img != null) {
                    return img
                }
            } catch (_: Throwable) {
                // cai pro fallback abaixo
            }
        }

        // fallback seguro: desenha um ícone simples, sempre válido
        return generateFallbackIcon()
    }

    private fun generateFallbackIcon(): Image {
        val size = 16
        val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()

        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

            // fundo transparente já é padrão; desenha um círculo e um "R"
            g.color = Color(0, 0, 0, 180)
            g.fillOval(1, 1, size - 2, size - 2)

            g.color = Color.WHITE
            g.font = Font("Dialog", Font.BOLD, 11)
            val fm = g.fontMetrics
            val text = "R"
            val x = (size - fm.stringWidth(text)) / 2
            val y = (size - fm.height) / 2 + fm.ascent
            g.drawString(text, x, y)
        } finally {
            g.dispose()
        }

        return img
    }
}
