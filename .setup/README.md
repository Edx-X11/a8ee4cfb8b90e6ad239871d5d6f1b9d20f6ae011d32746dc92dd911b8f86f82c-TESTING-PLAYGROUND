# .setup

Gets a new Windows PC or laptop ready to run Marshintine.

- Double-click **Setup Marshintine.cmd**, or run `powershell -ExecutionPolicy Bypass -File .setup\setup.ps1` from the
  game folder (add `-Launch` to open MarshLauncher afterwards, `-NoPin` to skip the OneDrive pin).
- It finds a Java 21-25 JDK or installs Temurin 21 (winget, or the Adoptium zip into `%USERPROFILE%\.jdks`), sets
  `JAVA_HOME`, downloads LWJGL 3.3.6 (+ FlatLaf for the launcher) from Maven Central with SHA-1 checks into the Gradle
  cache, and pins a OneDrive game folder to "Always keep on this device".
- Running it again is safe: it skips anything already there and never changes the game's own files.
