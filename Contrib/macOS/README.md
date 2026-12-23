# GLIMPSE-CE 2.3.1 for Apple Silicon

The [Global and USA Mac downloads](https://github.com/DLoughlin/GLIMPSE-CE/releases/tag/v2.3.1)
both select a Windows `gcam.exe`. This one-time preparation step installs native
GCAM 9.1, TBB and Java 21 into a fresh copy of either full package. It requires
an ARM64 Mac. You can run the prepared package offline without a system JDK,
Homebrew or a separate GCAM installation.

## Prepare and launch

Extract one of the full 2.3.1 Mac ZIPs into a new directory. From the root
of this repository, run the following with the path to that directory.

```bash
release="/path/to/extracted/GLIMPSE-CE-2.3.1-macOS-folder"
bash Contrib/macOS/prepare-gcam.sh "$release"
```

Setup downloads the [Temurin 21 Apple Silicon JRE](https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jre_aarch64_mac_hotspot_21.0.13.1_2.tar.gz)
once per package and checks its SHA-256 before extraction. For offline
setup or to reuse the download, set `TEMURIN_ARCHIVE` to the path of that
exact tar.gz file before running the command.

Run the existing script for your edition.

```bash
# Global
"$release/run_GLIMPSE_GCAM-9.1-macOS.sh"
# USA
"$release/run_GLIMPSE_GCAM-USA-9.1-macOS.sh"
```

The launcher selects the included JRE. A relative link in `libs/java`
lets GCAM load the same JVM. Global setup also corrects the options filename
and selects TextEdit. The Windows executable remains unused. Existing native
installs are rejected. If preparation is interrupted, use a fresh extraction.

## Binary provenance and release checks

* The executable and TBB files under `gcam-9.1-arm64` are unmodified files
  from the [JGCRI GCAM 9.1 Mac ZIP](https://github.com/JGCRI/gcam-core/releases/download/gcam-v9.1/gcam-v9.1-Mac-Release-Package.zip)
  (SHA-256 `b009e58a9eafdf9b77a02440c50904a95e14f1df29ca28874e90ab90e4d0868a`).
  The three TBB files use the install names GCAM loads, with each original
  `.11.dylib` suffix shortened to `.dylib`. See the accompanying checksums,
  notices, license files and [GCAM source](https://github.com/JGCRI/gcam-core/tree/gcam-v9.1).
* The JRE comes directly from Eclipse Adoptium. See
  [Temurin 21.0.13.1+2](https://github.com/adoptium/temurin21-binaries/releases/tag/jdk-21.0.13.1%2B2)
  and the [matching source archive](https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jdk-sources_21.0.13.1_2.tar.gz).
  When distributing a prepared package, retain the runtime's legal directory,
  provide corresponding source under the applicable license terms, and
  preserve the relative symlink and executable permissions. Update the pinned
  URL and digest together when adopting a new Java security release.
* Test the original archives without changing them or running a simulation.

```bash
bash Contrib/macOS/test-package.sh /path/to/GLIMPSE-CE-2.3.1-*MacOS*.zip
```

Before publishing, test a re-extracted package. Confirm ScenarioBuilder detects
`exe/gcam`, run a reference copy through 2025 with a separate database, and
verify the 2025 regional results including state records for USA.
