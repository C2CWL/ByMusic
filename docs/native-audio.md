# ByMusic audio-output editions

The standard APK does not package Oboe or build any native audio sources. On Android 14 and later, it can optionally ask Android for an exact-match USB mixer profile. This does not change the system's selected playback route. The app only reports that Android accepted the preference, not that playback hardware was measured.

The separate enhanced APK, built with `-PbymusicNativeAudio=true`, packages Google Oboe 1.11.0 (Apache-2.0), Android NDK 29.0.14206865, and CMake 3.22.1. The pinned Oboe license is included in the enhanced APK's license assets. The enhanced edition retains AudioTrack as its default, but also exposes Oboe Auto, AAudio, OpenSL ES, and an AAudio USB exclusive attempt. Release output filenames append `_AudioEnhanced`. For example, `./gradlew :app:assembleRelease -PbymusicNativeAudio=true` uses the regular release configuration and signing rules. Neither instructs a public release automatically.

An exclusive result means Oboe opened the requested device, sharing mode and PCM format. It does not mean the original file reaches the DAC untouched: upstream PCM processing, application volume, or decoder conversion can affect samples. On a refused / unsupported route or failed native stream, ByMusic falls back to AudioTrack rather than falsely showing exclusive playback. Older Android versions, non-stereo/mono, unusable native PCM formats, selected audio effects, and nonstandard offloaded or tunneled configurations may use the default instead. Keep external amp volume low before changing output.

## Current output diagnostics

Open Settings → Playback → Audio output while playing. Android supplies the route of the exact AudioTrack; an opened Oboe stream provides the underlying API and its own routed device IDs. The stream's sample rate is not the hardware rate. Hardware rate is shown only when the native API provides it (on supported AAudio devices); unknown values are not inferred from track tags, hardware capability lists, or mixer preferences. The row reports the current app playback output, not the physical DAC independently measured. A failed or unsupported preference shows its reason and leaves normal routing enabled.

## Device acceptance

- Build both editions; check that the normal APK contains neither `libbymusic_oboe.so` nor the Oboe prefab output. Check arm64 and armv7 in the enhanced APK.
- With speaker, Bluetooth and USB DAC, test each output choice, switching routes, unplugging and reconnecting. No route should be overridden by USB mixer preference.
- Compare advertised result and audible behavior with supported and unsupported USB formats (44.1/48 kHz, 16/24-bit), at low external volume. An unsupported profile should never appear as accepted or exclusive.
- In native modes, verify pause/resume, seek, skip, repeat, resumption, queue completion, and audio-focus loss. Test disconnect while playing and while paused, and watch that fallback handles any unconsumed PCM without a stuck seek bar.
- When combining with other audio features, keep PCM processors and simultaneous playback paths out of the exclusive selection, or report the incompatibility explicitly.

While a non-system output mode is selected, track crossfade is temporarily bypassed so the standby decoder cannot compete for the route. If ReplayGain or EQ is enabled, output falls back to the system pipeline so the requested processing stays active. The options are not reset.
