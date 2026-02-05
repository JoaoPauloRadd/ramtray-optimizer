# RAM Tray Optimizer (Windows 10/11)

A small **tray app** for Windows (10/11) built with **Kotlin (JVM)** that performs a single action: **Optimize RAM**.

> Honest note: Windows uses cache/standby memory and “RAM in use” can fluctuate. The gain may be temporary, but the app shows **before/after** metrics so you can see the change.

---

## What it does (fixed order)

1. **Working Set Trim (Windows)**
   - Trims the working set of eligible processes (default: current user processes only).
   - Optional attempt to include system processes (may require elevation/UAC; some protected processes may fail with `ACCESS_DENIED`).

2. **Safe temporary cleanup**
   - Removes temporary files only from safe locations using conservative rules.
   - Supports **dry-run** (simulate without deleting) and ignores files in use.

---

## Windows APIs & methodology

- **System RAM metrics**
  - `GlobalMemoryStatusEx` to get `Total` and `Available`
  - Displayed formula: `usedPercent = 100 * (total - available) / total`

- **Process enumeration**
  - `CreateToolhelp32Snapshot`, `Process32First`, `Process32Next`

- **Process access / permissions**
  - `OpenProcess` with appropriate rights (e.g., `PROCESS_QUERY_LIMITED_INFORMATION`, `PROCESS_SET_QUOTA`)

- **Working Set Trim**
  - `EmptyWorkingSet` (psapi) / (when applicable) working set APIs adjustments

- **Tokens/SID (user filtering)**
  - `OpenProcessToken`, `GetTokenInformation (TokenUser)` to identify the current user processes

Implemented via **JNA** (no JNI).

---

## Installation (recommended)

1. Go to GitHub **Releases**
2. Download the latest **`.msi`**
3. Run the installer and finish the wizard
4. After installing, the app appears in the Start Menu and runs as a tray app

---

## How to use

- Open the app (tray icon)
- Click **“Optimize RAM”**
- Check the **before/after** metrics (percentage and freed memory) in the window

---

## Development (optional)

Requirements:
- JDK 17+
- Windows 10/11
- WiX Toolset 3.x

Run in IntelliJ:
- Import as a Gradle project
- Run `com.jpradd.ramtray.MainKt`

Build (MSI):
```powershell
.\gradlew.bat clean installDist
mkdir .\build\installer -Force

jpackage `
  --type msi `
  --dest "build\installer" `
  --name "RAM Tray Optimizer" `
  --app-version "1.0.2" `
  --input "build\install\ramtray\lib" `
  --main-jar "ramtray-1.0-SNAPSHOT.jar" `
  --main-class "com.jpradd.ramtray.MainKt" `
  --icon "installer\app.ico" `
  --win-menu `
  --win-shortcut `
  --win-dir-chooser
