# Building, Testing and Releasing

## Build
JDK 21 to 25. `./gradlew run` (game), `./gradlew -p MarshLauncher run` (launcher). Without Gradle:
`tests/run-offline.sh` compiles with `javac` (LWJGL jars on the `dev-libs` branch).

## Tests
`tests/run-all.sh` runs every suite (34 as of v0.1.20): worldgen, saves, Marshdust, creatures, co-op loopback,
launcher, an X-ray face check, the RBIScript validator and one suite per version (`V0119...`, `V0120...`).
In CI, a failing suite prints a `::error` annotation.

## CI workflows
| Workflow | Trigger | Does |
|---|---|---|
| CI | push, pull request | runs the tests |
| Build and release | push to main (code paths), tags, nightly | builds installers on Windows, macOS arm64 and Intel, Linux x86_64 and aarch64, FreeBSD 14 |
| Setup page | docs changes | publishes the install guide to GitHub Pages |

A push that changes the version creates release `v<version>`; later pushes update its assets.

## Packaging
`packaging/package.sh` and `packaging/package.ps1`: jlink runtime + jpackage. Outputs msi, exe and zip (Windows),
dmg and zip (macOS), deb, rpm, AppImage and tar.gz (Linux), pkg and tar.gz (FreeBSD).

## Screenshots for docs
`-Dmarshintine.showcase=<script>` (`MarshintineShowcase`) loads a realm, places the camera shot by shot, captures
PNGs and quits. It runs under a virtual display with software rendering (Xvfb + Mesa), which also makes it a
check that the shaders compile on strict drivers.
