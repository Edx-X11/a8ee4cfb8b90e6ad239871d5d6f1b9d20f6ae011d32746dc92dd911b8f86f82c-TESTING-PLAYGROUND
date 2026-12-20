# FreeBSD 14 (amd64)

LWJGL, the graphics library the game uses, supports FreeBSD on amd64.

**Package** (recommended): download `marshintine-<version>.pkg` from [Releases](https://github.com/Edx-X11/a8ee4cfb8b90e6ad239871d5d6f1b9d20f6ae011d32746dc92dd911b8f86f82c-TESTING-PLAYGROUND/releases), then

```
sudo pkg add ./marshintine-<version>.pkg      # pulls in java/openjdk21
marshintine                                    # or "Marshintine" in your desktop's Games menu
```

**Folder**: `pkg install openjdk21`, then `tar xzf Marshintine-<version>-freebsd-amd64.tar.gz` and run
`Marshintine/bin/marshintine`.

You need a running X11 or Wayland (XWayland) desktop with Mesa or the NVIDIA driver (`drm-kmod` for Intel/AMD).
GhostBSD, NomadBSD and other FreeBSD-based systems work the same way. OpenBSD and NetBSD are not supported
(no LWJGL build for them).

**Uninstall**: `sudo pkg delete marshintine`. Saves stay in `~/.local/share/Marshintine`.
