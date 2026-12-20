# Windows 10 / 11

1. Download `Marshintine-<version>.msi` (or the `.exe`) from [Releases](https://github.com/Edx-X11/a8ee4cfb8b90e6ad239871d5d6f1b9d20f6ae011d32746dc92dd911b8f86f82c-TESTING-PLAYGROUND/releases).
2. Run it. Windows SmartScreen may say "Windows protected your PC" because the installer is not code-signed yet:
   click **More info > Run anyway**.
3. Accept the licence, choose a folder (it installs for your user, no admin needed) and finish.
4. Start **Marshintine** from the Start menu or the desktop shortcut. MarshLauncher opens; press **PLAY**.

**Portable**: unzip `Marshintine-<version>-windows-x64.zip` anywhere and run `Marshintine.exe`. Put an empty
`portable.txt` in its `game` folder to keep saves next to it (for a USB stick).

**Uninstall**: Settings > Apps > Marshintine > Uninstall. Saves stay in `%APPDATA%\Marshintine`.

**From source on a new PC**: run `.setup\Setup Marshintine.cmd`; it installs Java 21 and the libraries.
