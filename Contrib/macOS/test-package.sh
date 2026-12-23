#!/bin/bash
set -euo pipefail
[[ $# -ge 2 ]] || { echo "Usage: $0 NATIVE_GCAM_9.1_DIR MAC_ZIP [...]" >&2; exit 1; }
prepare="$(dirname "$0")/prepare-gcam.sh"
native=$1
shift
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT

for zip in "$@"; do
    stage=$(mktemp -d "$tmp/package with spaces.XXXXXX")
    unzip -qj "$zip" '*/options_G*.txt' '*/run_GLIMPSE_*-macOS.sh' -d "$stage"
    model="$stage/GCAM-Model/gcam-core-master-9.1"
    mkdir -p "$model/exe" "$model/libs"
    unzip -qj "$zip" '*/GCAM-Model/gcam-core-master-9.1/exe/gcam.exe' -d "$model/exe"
    mkdir -p "$stage/windows/exe"
    cp "$model/exe/gcam.exe" "$stage/windows/exe/gcam"
    ln -s "$(cd "$native" && pwd)/libs" "$stage/windows/libs"
    # A Windows binary must fail before any native files are installed.
    if bash "$prepare" "$stage" "$stage/windows" 2>"$tmp/error"; then exit 1; fi
    grep -q 'Mach-O' "$tmp/error"
    [[ ! -e "$model/exe/gcam" && ! -e "$model/libs/tbb" ]]
    bash "$prepare" "$stage" "$native"
    launcher=("$stage"/run_GLIMPSE_*-macOS.sh)
    options=("$stage"/options_GCAM*.txt)
    cmp "$native/exe/gcam" "$model/exe/gcam"
    [[ -x "${launcher[0]}" && -x "$model/exe/gcam" ]]
    grep -Fq 'OPTIONS_FILE="$SCRIPT_DIR/'"${options[0]##*/}"'"' "${launcher[0]}"
    grep -Fxq 'gCamExecutable = gcam' "${options[0]}"
    grep -Fxq 'textEditor = /System/Applications/TextEdit.app/Contents/MacOS/TextEdit' "${options[0]}"
    for lib in libtbb.12.dylib libtbbmalloc.2.dylib libtbbmalloc_proxy.2.dylib; do
        cmp "$native/libs/tbb/lib/$lib" "$model/libs/tbb/lib/$lib"
    done
    [[ ! -e "$model/libs/java" ]]
    if bash "$prepare" "$stage" "$native" 2>/dev/null; then exit 1; fi
    echo "PASS $zip"
done
