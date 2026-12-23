#!/bin/bash
set -euo pipefail
[[ $# -ge 1 ]] || { echo "Usage: $0 MAC_ZIP [...]" >&2; exit 1; }
here=$(cd "$(dirname "$0")" && pwd -P)
native="$here/gcam-9.1-arm64"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT

for zip in "$@"; do
    stage=$(mktemp -d "$tmp/package with spaces.XXXXXX")
    unzip -qj "$zip" '*/options_G*.txt' '*/run_GLIMPSE_*-macOS.sh' -d "$stage"
    model="$stage/GCAM-Model/gcam-core-master-9.1"
    mkdir -p "$model/exe" "$model/libs"
    unzip -qj "$zip" '*/GCAM-Model/gcam-core-master-9.1/exe/gcam.exe' -d "$model/exe"
    # Refuse a bad archive before writing to the model.
    echo corrupted > "$tmp/bad.tar.gz"
    if TEMURIN_ARCHIVE="$tmp/bad.tar.gz" bash "$here/prepare-gcam.sh" "$stage" 2>"$tmp/error"; then
        exit 1
    fi
    grep -q 'SHA-256 mismatch' "$tmp/error"
    [[ ! -e "$model/exe/gcam" && ! -e "$model/libs/tbb" && ! -e "$model/libs/java" ]]
    bash "$here/prepare-gcam.sh" "$stage"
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
    [[ -f "$model/libs/java/lib/libjvm.dylib" ]]
    [[ -f "$model/libs/java/runtime/Contents/Home/legal/java.base/LICENSE" ]]
    "$model/libs/java/runtime/Contents/Home/bin/java" -version
    if bash "$here/prepare-gcam.sh" "$stage" 2>/dev/null; then exit 1; fi
    echo "PASS $zip"
done
