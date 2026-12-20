# Linux (x64 and arm64)

Download from [Releases](https://github.com/Edx-X11/a8ee4cfb8b90e6ad239871d5d6f1b9d20f6ae011d32746dc92dd911b8f86f82c-TESTING-PLAYGROUND/releases) the package for your distribution:

| Distribution | Install |
|---|---|
| Debian, Ubuntu, Mint, Pop!_OS | `sudo apt install ./marshintine_<version>_amd64.deb` |
| Fedora, openSUSE, RHEL | `sudo dnf install ./marshintine-<version>-1.x86_64.rpm` (openSUSE: `sudo zypper install ...`) |
| Any (no install) | `chmod +x Marshintine-<version>-x86_64.AppImage && ./Marshintine-<version>-x86_64.AppImage` |
| Any (folder) | `tar xzf Marshintine-<version>-linux-x86_64.tar.gz && Marshintine/bin/Marshintine` |

The `.deb` and `.rpm` add **Marshintine** to your applications menu (installed in `/opt/marshintine`).
The AppImage needs FUSE 2 (`sudo apt install libfuse2` on Ubuntu 22.04+), or run it with `--appimage-extract-and-run`.

Graphics: Mesa (Intel/AMD) or the NVIDIA driver with OpenGL 2.1. On Wayland the game runs through XWayland.

**Uninstall**: `sudo apt remove marshintine` / `sudo dnf remove marshintine`. Saves stay in `~/.local/share/Marshintine`.
