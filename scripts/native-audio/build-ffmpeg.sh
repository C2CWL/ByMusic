#!/usr/bin/env bash
# Source-only provisioning for the optional ByMusic enhanced audio build.
set -euo pipefail
export LC_ALL=C

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
out="$root/build/native-audio"
media_commit=8c6678b657ede1e7883fc164ef73ed483c7796c3 # Media3 1.11.1
ffmpeg_version=9.0.3
ffmpeg_sha=ca9648b3add91f598ae8fecdddc18d8e58adc210efff22fd14a3ed39664aa7da
ffmpeg_signer=FCF986EA15E6E293A5644F10B4322F04D67658D8
ndk_version=29.0.14206865
cmake_version=3.22.1
api=28
abis=(arm64-v8a armeabi-v7a)
decoders=(alac flac opus vorbis)

die() { printf 'ERROR: %s\n' "$*" >&2; exit 1; }
[[ "$(uname -sm)" == 'Linux x86_64' ]] || die 'Use a Linux x86_64 SDK host.'
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
[[ -n "$sdk" ]] || die 'Set ANDROID_HOME to the Android SDK.'
sdk="$(cd "$sdk" && pwd)"
toolchain="$sdk/ndk/$ndk_version/toolchains/llvm/prebuilt/linux-x86_64/bin"
[[ -x "$toolchain/clang" && -x "$sdk/cmake/$cmake_version/bin/cmake" ]] ||
    die "Install NDK $ndk_version and CMake $cmake_version with sdkmanager."
for exe in curl git make tar xz python3 sha256sum unzip java gpg; do
    command -v "$exe" >/dev/null || die "Install $exe."
done
jobs="${JOBS:-$(nproc)}"
[[ "$jobs" =~ ^[1-9][0-9]*$ ]] || die 'JOBS must be a positive integer.'

umask 022
mkdir -p "$out"
work="$(mktemp -d "$out/ffmpeg-work.XXXXXXXX")"
trap 'rm -rf -- "$work"' EXIT
media="$work/media"
source_tar="$work/ffmpeg-$ffmpeg_version.tar.xz"
manifest="$work/BUILD_INFO.txt"

git init -q "$media"
git -C "$media" fetch -q --depth=1 https://github.com/androidx/media.git "$media_commit"
git -C "$media" -c advice.detachedHead=false checkout -q --detach FETCH_HEAD
[[ "$(git -C "$media" rev-parse HEAD)" == "$media_commit" ]] || die 'Unexpected Media3 revision.'

curl --fail --silent --show-error --location --retry 2 --proto '=https' \
    "https://ffmpeg.org/releases/ffmpeg-$ffmpeg_version.tar.xz" -o "$source_tar"
printf '%s  %s\n' "$ffmpeg_sha" "$source_tar" | sha256sum --check --status ||
    die "FFmpeg $ffmpeg_version source checksum mismatch."
curl --fail --silent --show-error --location --retry 2 --proto '=https' \
    "https://ffmpeg.org/releases/ffmpeg-$ffmpeg_version.tar.xz.asc" -o "$source_tar.asc"
curl --fail --silent --show-error --location --retry 2 --proto '=https' \
    https://ffmpeg.org/ffmpeg-devel.asc -o "$work/ffmpeg-key.asc"
mkdir -m 700 "$work/gnupg"
gpg --homedir "$work/gnupg" --batch --dearmor -o "$work/ffmpeg-key.gpg" "$work/ffmpeg-key.asc"
# Require just the vendor's pinned primary key; a downloaded key bundle may
# not authorize other signers.
pubkeys="$(gpg --homedir "$work/gnupg" --batch --with-colons --show-keys "$work/ffmpeg-key.asc" |
    awk -F: '$1=="pub" { primary=1; next } primary && $1=="fpr" { print $10; primary=0 }')"
[[ "$pubkeys" == "$ffmpeg_signer" ]] || die 'Unexpected FFmpeg signing key.'
status="$(gpg --homedir "$work/gnupg" --no-autostart --no-default-keyring \
    --keyring "$work/ffmpeg-key.gpg" --trust-model always --batch --status-fd 1 \
    --verify "$source_tar.asc" "$source_tar")" || die 'FFmpeg source signature failed verification.'
grep -F "[GNUPG:] VALIDSIG $ffmpeg_signer " <<< "$status" > /dev/null ||
    die 'FFmpeg signature did not match the pinned key.'

jni="$media/libraries/decoder_ffmpeg/src/main/jni"
mkdir -p "$jni/ffmpeg"
tar -xJf "$source_tar" --strip-components=1 -C "$jni/ffmpeg"

# Retain the exact upstream patch alongside the FFmpeg source for rebuilds.
patch="$root/scripts/native-audio/media3-ffmpeg-abi-headers.patch"
git -C "$media" apply --check "$patch"
git -C "$media" apply "$patch"

{
    printf 'Media3 1.11.1 commit: %s\n' "$media_commit"
    printf 'FFmpeg release: %s\nFFmpeg source SHA-256: %s\n' "$ffmpeg_version" "$ffmpeg_sha"
    printf 'Android NDK: %s\nCMake: %s\nAndroid API: %s\n' "$ndk_version" "$cmake_version" "$api"
    printf 'FFmpeg license configuration: LGPL version 2.1 or later\n'
} >"$manifest"

build_ffmpeg() (
    abi="$1"
    shift
    build="$work/$abi"
    installed="$jni/ffmpeg/android-libs/$abi"
    mkdir -p "$build" "$installed"
    cd "$build"
    options=(
        --target-os=android --enable-cross-compile
        --enable-static --disable-shared --enable-pic --disable-symver
        --disable-autodetect --disable-everything --disable-network
        --disable-programs --disable-doc --disable-avdevice --disable-avformat
        --disable-swscale --disable-avfilter --enable-swresample
        --disable-gpl --disable-nonfree --disable-version3
        --disable-v4l2-m2m --disable-vulkan
        --prefix="$installed" --libdir="$installed"
        --nm="$toolchain/llvm-nm" --ar="$toolchain/llvm-ar"
        --ranlib="$toolchain/llvm-ranlib" --strip="$toolchain/llvm-strip"
    )
    for codec in "${decoders[@]}"; do options+=("--enable-decoder=$codec"); done
    "$jni/ffmpeg/configure" "${options[@]}" "$@"
    grep -Fx '#define FFMPEG_LICENSE "LGPL version 2.1 or later"' config.h >/dev/null ||
        die "$abi: FFmpeg is not configured as LGPL version 2.1 or later."
    expected="$(printf '%s_decoder\n' "${decoders[@]}" | sort | xargs)"
    found="$(sed -n 's/^ *\&ff_\([^, ]*\),$/\1/p' libavcodec/codec_list.c | sort | xargs)"
    [[ "$found" == "$expected" ]] || die "$abi: decoder manifest mismatch: $found"
    {
        printf '\n%s configure flags:\n' "$abi"
        sed -n 's/^#define FFMPEG_CONFIGURATION "\(.*\)"$/\1/p' config.h
    } >>"$manifest"
    make -j"$jobs"
    make install-libs install-headers
)

build_ffmpeg arm64-v8a --arch=aarch64 --cpu=armv8-a \
    --cross-prefix="$toolchain/aarch64-linux-android$api-"
build_ffmpeg armeabi-v7a --arch=arm --cpu=armv7-a \
    --cross-prefix="$toolchain/armv7a-linux-androideabi$api-" \
    --extra-cflags='-march=armv7-a -mfloat-abi=softfp' --extra-ldflags='-Wl,--fix-cortex-a8'

export ANDROID_HOME="$sdk"
(
    cd "$media"
    ./gradlew --no-daemon --console=plain \
        --init-script "$root/scripts/native-audio/media3-ffmpeg.init.gradle" \
        :lib-decoder-ffmpeg:assembleRelease :lib-decoder-ffmpeg:copyByMusicFfmpegAar
)
mapfile -t aars < <(find "$media/bymusic-ffmpeg-staging" -name '*.aar' -type f)
[[ "${#aars[@]}" == 1 ]] || die 'Expected one Media3 FFmpeg release AAR.'
unzip -q "${aars[0]}" -d "$work/aar"
unzip -Z1 "$work/aar/classes.jar" | grep -Fx 'androidx/media3/decoder/ffmpeg/FfmpegAudioRenderer.class' >/dev/null ||
    die 'AAR is missing the FFmpeg Java renderer.'
for abi in "${abis[@]}"; do
    so="$work/aar/jni/$abi/libffmpegJNI.so"
    [[ -f "$so" ]] || die "Missing native decoder for $abi."
    alignment="$("$toolchain/llvm-readelf" --program-headers --wide "$so" | awk '$1=="LOAD" {print $NF}' | sort -u | xargs)"
    [[ "$alignment" == '0x4000' ]] || die "$abi: ELF load alignment is $alignment, expected 0x4000."
    printf '\n%s libffmpegJNI.so: %s bytes, load alignment %s\n' "$abi" "$(stat -c %s "$so")" "$alignment" >>"$manifest"
done
[[ "$(find "$work/aar/jni" -name 'libffmpegJNI.so' | wc -l)" == "${#abis[@]}" ]] ||
    die 'AAR unexpectedly contains decoders for more ABIs.'

# AAR carries notices. Source/relinking bundle is kept separately from the APK.
mkdir -p "$work/notices" "$work/source"
cp "$manifest" "$work/notices/BUILD_INFO.txt"
cp "$media/LICENSE" "$work/notices/AndroidX-Apache-2.0.txt"
cp "$jni/ffmpeg/COPYING.LGPLv2.1" "$work/notices/FFmpeg-LGPL-2.1.txt"
python3 - "${aars[0]}" "$work/media3-ffmpeg.aar" "$work/notices" <<'PY'
from pathlib import Path
import sys
import zipfile

with zipfile.ZipFile(sys.argv[1]) as original, zipfile.ZipFile(sys.argv[2], "w") as result:
    for member in original.infolist():
        result.writestr(member, original.read(member))
    for notice in sorted(Path(sys.argv[3]).iterdir()):
        info = zipfile.ZipInfo(f"assets/native-audio/ffmpeg/{notice.name}")
        result.writestr(info, notice.read_bytes(), compress_type=zipfile.ZIP_DEFLATED)
PY

cp "$source_tar" "$source_tar.asc" "$work/ffmpeg-key.asc" "$work/source/"
git -C "$media" archive --format=tar.gz --prefix=media3/ "$media_commit" libraries/decoder_ffmpeg > "$work/source/media3-decoder-ffmpeg.tar.gz"
mkdir -p "$work/source/scripts/native-audio"
cp "$root/scripts/native-audio/"{build-ffmpeg.sh,media3-ffmpeg.init.gradle,media3-ffmpeg-abi-headers.patch} "$work/source/scripts/native-audio/"
mkdir -p "$work/source/docs"
cp "$root/docs/optional-ffmpeg-decoder.md" "$work/source/docs/"
cp "$manifest" "$work/source/"
cp -r "$work/notices" "$work/source/"
tar -cJf "$work/ffmpeg-corresponding-source.tar.xz" -C "$work/source" .

mv "$work/ffmpeg-corresponding-source.tar.xz" "$out/"
mv "$manifest" "$out/FFMPEG_BUILD_INFO.txt"
mv "$work/media3-ffmpeg.aar" "$out/"
(cd "$out" && sha256sum media3-ffmpeg.aar ffmpeg-corresponding-source.tar.xz > FFMPEG_SHA256SUMS)
printf 'Prepared FFmpeg AAR and corresponding sources in %s\n' "$out"