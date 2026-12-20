# macOS 11 or newer

Two builds: **Apple silicon** (`-macos-arm64.dmg`: M1, M2, M3, M4 and later) and **Intel** (`-macos-x86_64.dmg`).
Not sure? Apple menu > About This Mac: "Chip: Apple M..." means Apple silicon.

1. Download the right `.dmg` from [Releases](https://github.com/Edx-X11/a8ee4cfb8b90e6ad239871d5d6f1b9d20f6ae011d32746dc92dd911b8f86f82c-TESTING-PLAYGROUND/releases) and open it.
2. Drag **Marshintine** into **Applications**.
3. The app is not signed by Apple yet, so the first time: **right-click Marshintine > Open > Open**. (On macOS 15+,
   if it is blocked: System Settings > Privacy & Security > "Open Anyway".)
4. MarshLauncher opens; press **PLAY**.

If macOS says the app "is damaged", run once in Terminal: `xattr -dr com.apple.quarantine /Applications/Marshintine.app`.

**Uninstall**: drag Marshintine from Applications to the Bin. Saves stay in `~/Library/Application Support/Marshintine`.
