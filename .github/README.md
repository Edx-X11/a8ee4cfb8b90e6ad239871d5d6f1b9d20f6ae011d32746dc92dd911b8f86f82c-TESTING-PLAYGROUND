# .github/

- `workflows/release.yml`: builds installers on Windows (msi, exe, zip), Linux x86_64 and aarch64 (deb, rpm,
  AppImage, tar.gz), macOS Apple silicon and Intel (dmg, zip) and FreeBSD 14 amd64 (pkg, tar.gz, in a VM), runs the
  test suites, then publishes a release: on a `v*` tag a versioned release with its CHANGELOG section, every day at
  03:17 UTC (or by hand) the `nightly` pre-release.
- `workflows/ci.yml`: compile and test on every push and pull request.
- `workflows/pages.yml`: publishes `docs/` (the download and setup page) to GitHub Pages.
