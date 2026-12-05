# Optional FFmpeg audio decoder build

The default APK contains no FFmpeg Java decoder, native library, or runtime download.
An enhanced build with a loadable decoder adds **设置 → 播放 → FFmpeg 解码回退**. It defaults
off; restart the app and playback service to apply a change without dropping an
active queue.

Media3's `EXTENSION_RENDERER_MODE_ON` gives Android's platform decoder priority and
considers FFmpeg if the track format is unsupported on that path. MediaCodec also
tries lower-priority platform decoders on initialization failures. This is not a
retry for every decoder error, unsupported container, or corrupted file. The
network policy, cache and playback resolver are unchanged.

## Build

Run on Linux x86_64 with an Android SDK, JDK meeting the Gradle toolchains, Git, GNU
make, curl, xz, Python 3 and GnuPG. Install NDK r29 (`29.0.14206865`), CMake 3.22.1,
platforms required by AndroidX and ByMusic, and matching Build Tools.

```bash
export ANDROID_HOME=/path/to/android-sdk
./scripts/native-audio/build-ffmpeg.sh
./gradlew -PbymusicNativeAudio=true :app:assembleRelease
```

The first script pins AndroidX Media3 1.11.1 commit
`8c6678b657ede1e7883fc164ef73ed483c7796c3` and FFmpeg release 9.0.3. It verifies
the source, builds the official Java renderer plus JNI for `arm64-v8a` and
`armeabi-v7a` (Android API 28), and packages just ALAC, FLAC, Opus and Vorbis.
The network/protocol stack, video, muxers, demuxers, encoders and other codecs
are excluded from this FFmpeg build. Containers still use Media3's extractors;
for example, APE is not supported by this change. The JNI and FFmpeg are built
from source, not a third-party prebuilt AAR. [Upstream module instructions](https://github.com/androidx/media/tree/1.11.1/libraries/decoder_ffmpeg).

The output is `build/native-audio/media3-ffmpeg.aar`. This directory is ignored
by Git. The normal app build does not require or read the AAR. If the enhanced
flag is set without the AAR, the build fails rather than silently shipping a
normal APK as enhanced.

## Verification before publishing

- Verify both APKs on actual arm32 and arm64 Android devices. Check FFmpeg off/on
  for platform-supported AAC and MP3, and with a good file the platform decoder
  cannot decode. Check seek, queue restore, Bluetooth and wired routing.
- The script checks ARM-native library names and ELF load segment alignment.
  Check final APK alignment with `zipalign -c -P 16 -v 4 <apk>`, and confirm on
  16 KB Android. Confirm the normal APK has no `libffmpegJNI.so`. Measure actual
  signed APK size and device decode performance before making claims.
- If a dependency bump occurs, update the AndroidX source pin and compatibility
  tests with the app's Media3 version; do not mix arbitrary Java/JNI versions.
- To audit codec and license options, read `build/native-audio/FFMPEG_BUILD_INFO.txt`,
  including the configure flags recorded per ABI. A third-party
  [Matinee AAR](https://github.com/linusbjorklund/matinee-ffmpeg/releases/tag/v1.11.1-1)
  is an upstream build-pattern reference only; its older FFmpeg 6.0.2 and
  AC-3/DTS/MP3 selection are not used here.

## Redistribution and relinking

AndroidX's renderer/JNI is Apache-2.0; FFmpeg is independently configured as
LGPL-2.1-or-later. The enhanced AAR carries both license texts and build info
under `assets/native-audio/ffmpeg/`. Retain notices, mention FFmpeg and link the
corresponding source beside the enhanced APK download, and comply with the
[FFmpeg license checklist](https://ffmpeg.org/legal.html).

Distribute `build/native-audio/ffmpeg-corresponding-source.tar.xz` plus
`FFMPEG_SHA256SUMS` next to the enhanced APK and link the exact ByMusic source
commit used. The source archive contains the exact FFmpeg tarball, signature and
key, original AndroidX decoder module, ABI header patch, license texts,
instructions and the source build scripts. FFmpeg's static archives are linked
into a dedicated, independently replaceable JNI shared library, not into the
app's other native libraries. To relink, replace the pinned FFmpeg tarball and
associated verification information with your audited build inputs, run the
provided script, then replace `lib/<abi>/libffmpegJNI.so` with the relinked
library for your ABI. Preserve the Media3 JNI ABI. You can rebuild ByMusic
directly from source with the resulting AAR instead, or align and sign your
repackaged APK with your own key via Android SDK Build Tools. An APK signed
with a different key cannot update the existing install in place; back up app
data before uninstalling the previous installation.
