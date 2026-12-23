# Preparing native GCAM for GLIMPSE-CE 2.3.1 on macOS

The [Global and USA Mac archives](https://github.com/DLoughlin/GLIMPSE-CE/releases/tag/v2.3.1)
contain a Windows `gcam.exe`. ScenarioBuilder can open even when GCAM cannot
start. Use this one-time step on a **freshly extracted** full Mac package.
Keep your existing installation and scenarios separate.

You need a full JDK 21 or newer and the [GCAM 9.1 Mac distribution](https://github.com/JGCRI/gcam-core/releases)
for your processor. The second argument below is the native distribution
directory containing `exe/gcam` and `libs/tbb/lib`. Run from this repository.

```bash
release="/path/to/extracted/GLIMPSE-CE-2.3.1-macOS-folder"
bash Contrib/macOS/prepare-gcam.sh "$release" "/path/to/gcam-v9.1"
```

The script checks the binary architecture, installs GCAM and the three TBB
libraries, and selects `gcam` in the package options. For Global it also
renames `options_GAM-9.1.txt` to match the launcher and selects TextEdit.
The original Windows executable is left unused. Model inputs, solver settings,
scenario files and databases are unchanged. Existing native installs are
rejected. If preparation fails partway through, start with a fresh extraction.

Start the existing script for **your** edition. If Java detection fails, set
`JAVA_HOME` to the JDK home containing `bin/java` and `lib/server/libjvm.dylib`.

```bash
# Global
"$release/run_GLIMPSE_GCAM-9.1-macOS.sh"
# USA
"$release/run_GLIMPSE_GCAM-USA-9.1-macOS.sh"
```

On launch, the script links GCAM to the selected JVM inside the writable
package. For a release build, stage on the target architecture and archive
**before** launching, so the archive contains no local JDK link.
Test an extracted copy. Confirm the startup check finds `exe/gcam`, run
a copy of the reference scenario through 2025 with a separate output database,
and check the saved results for 2025, including state results for USA.

## Packaging check

On macOS, pass a native GCAM installation and one or both original ZIPs.
This tests preparation on temporary copies of the launcher and options
without running a simulation or changing the ZIPs.

```bash
bash Contrib/macOS/test-package.sh "/path/to/gcam-v9.1" /path/to/GLIMPSE-CE-2.3.1-*MacOS*.zip
```
