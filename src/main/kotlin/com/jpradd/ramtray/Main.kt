package com.jpradd.ramtray

import com.jpradd.ramtray.ui.MainWindow
import com.jpradd.ramtray.ui.TrayApp
import javax.swing.SwingUtilities

fun main() {
    SwingUtilities.invokeLater {
        val window = MainWindow()
        TrayApp(window).start()
        window.isVisible = true
    }
}
