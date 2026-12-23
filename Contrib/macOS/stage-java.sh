#!/bin/bash
# Fetch the unmodified Eclipse Temurin JRE, or use an offline archive.
set -euo pipefail
dest=${1:?Supply a new staging directory}
url='https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jre_aarch64_mac_hotspot_21.0.13.1_2.tar.gz'
sha256='848feb1906c7de79de4f8391636042193fbd46eff86e26299506c4656f62c260'
mkdir "$dest"
if [[ -n "${TEMURIN_ARCHIVE:-}" ]]; then
    archive=$TEMURIN_ARCHIVE
else
    archive="$dest/temurin.tar.gz"
    curl --fail --location --show-error --proto '=https' --output "$archive" "$url"
fi
actual=$(shasum -a 256 < "$archive")
[[ ${actual%% *} == "$sha256" ]] || { echo "Temurin SHA-256 mismatch" >&2; exit 1; }
mkdir "$dest/runtime"
tar -xzf "$archive" --strip-components 1 -C "$dest/runtime"
[[ -x "$dest/runtime/Contents/Home/bin/java" && -f "$dest/runtime/Contents/Home/lib/server/libjvm.dylib" ]]
