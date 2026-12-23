#!/bin/bash
# Stage GCAM 9.1 in a fresh GLIMPSE-CE 2.3.1 macOS release directory.
set -euo pipefail

fail() { echo "$*" >&2; exit 1; }
[[ $# == 2 ]] || fail "Usage: $0 GLIMPSE_RELEASE_DIR NATIVE_GCAM_9.1_DIR"
root=$(cd "$1" && pwd -P)
native=$(cd "$2" && pwd -P)
model="$root/GCAM-Model/gcam-core-master-9.1"
arch=$(uname -m)

[[ -d "$model/exe" && -d "$model/libs" ]] || fail "Missing bundled GCAM 9.1"
[[ -f "$model/exe/gcam.exe" ]] || fail "Expected a fresh 2.3.1 Mac package"
for path in "$model/exe/gcam" "$model/libs/tbb" "$model/libs/java"; do
    [[ ! -e "$path" && ! -L "$path" ]] || fail "Refusing to replace $path"
done

if [[ -f "$root/options_GCAM-USA-9.1.txt" ]]; then
    edition=GCAM-USA
    source_options="$root/options_GCAM-USA-9.1.txt"
else
    edition=GCAM
    source_options="$root/options_GAM-9.1.txt"
    [[ ! -e "$root/options_GCAM-9.1.txt" ]] || fail "Global options already exist"
fi
options="$root/options_$edition-9.1.txt"
launcher="$root/run_GLIMPSE_$edition-9.1-macOS.sh"
grep -Fxq 'gCamExecutable = gcam.exe' "$source_options" || fail "Unexpected GCAM options"
grep -Fxq 'optionsFilename = $glimpseDir$/'"${options##*/}" "$source_options" || fail "Unexpected options filename"
grep -Fxq 'OPTIONS_FILE="$SCRIPT_DIR/'"${options##*/}"'"' "$launcher" || fail "Unexpected launcher"
grep -Fxq 'cd "$SCRIPT_DIR"' "$launcher" || fail "Missing launcher working directory"

# Copy the actual files under the install names referenced by dyld.
libs=(libtbb.12.dylib libtbbmalloc.2.dylib libtbbmalloc_proxy.2.dylib)
check_native() {
    local file=$1
    [[ -f "$file" ]] && file -bL "$file" | grep -q "Mach-O.*$arch" ||
        fail "Expected a native $arch Mach-O file at $file"
}
check_native "$native/exe/gcam"
for lib in "${libs[@]}"; do
    check_native "$native/libs/tbb/lib/$lib"
done

# Resolve Java on the destination Mac, never package the build host's JVM link.
tmp=$(mktemp -d)
trap 'rm -f "$tmp/jvm" "$tmp/launcher" "$tmp/options"; rmdir "$tmp"' EXIT
cat > "$tmp/jvm" <<'JVM'

# Use the JDK chosen above for GCAM's embedded JVM as well as ScenarioBuilder.
JVM="$JAVA_HOME/lib/server/libjvm.dylib"
if [[ ! -f "$JVM" ]]; then
    echo "Cannot find $JVM. Set JAVA_HOME to a full JDK 21+." >&2
    exit 1
fi
GCAM_JAVA="$SCRIPT_DIR/GCAM-Model/gcam-core-master-9.1/libs/java/lib"
mkdir -p "$GCAM_JAVA"
if [[ ! -e "$GCAM_JAVA/libjvm.dylib" || -L "$GCAM_JAVA/libjvm.dylib" ]]; then
    ln -sfn "$JVM" "$GCAM_JAVA/libjvm.dylib"
fi
JVM
sed '/^cd "$SCRIPT_DIR"$/r '"$tmp/jvm" "$launcher" > "$tmp/launcher"
grep -Fq 'GCAM_JAVA=' "$tmp/launcher" || fail "Could not configure the JVM"
bash -n "$tmp/launcher"
sed -E -e 's/^gCamExecutable = gcam\.exe$/gCamExecutable = gcam/' \
    -e 's#^(textEditor|xmlEditor) = C:/Windows/notepad\.exe$#\1 = /System/Applications/TextEdit.app/Contents/MacOS/TextEdit#' \
    "$source_options" > "$tmp/options"

mkdir -p "$model/libs/tbb/lib"
for lib in "${libs[@]}"; do
    install -m 755 "$native/libs/tbb/lib/$lib" "$model/libs/tbb/lib/$lib"
done
install -m 755 "$native/exe/gcam" "$model/exe/gcam"
install -m 755 "$tmp/launcher" "$launcher"
install -m 644 "$tmp/options" "$options"
if [[ "$source_options" != "$options" ]]; then
    rm "$source_options"
fi
echo "Prepared $edition for $arch. Start with $launcher"
