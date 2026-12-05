#include <jni.h>
#include <cstring>
#include <oboe/Oboe.h>
#include <algorithm>
#include <array>
#include <cmath>
#include <cstdint>
#include <memory>
#include <time.h>

namespace {
struct PcmStream {
    std::shared_ptr<oboe::AudioStream> stream;
    int32_t frameBytes;
    int32_t channels;
    bool floatEncoding;
    std::array<float, 512> floatScratch;
    std::array<int16_t, 512> integerScratch;
};

PcmStream* fromHandle(jlong handle) {
    return reinterpret_cast<PcmStream*>(handle);
}

constexpr int32_t kChunkFrames = 256;
constexpr int32_t kInvalidWrite = -1;
// All JNI calls are serialized by the Media3 playback thread.
}

extern "C" {
JNIEXPORT jlong JNICALL Java_com_sosauce_chocola_core_data_audio_OboeBridge_open(
        JNIEnv*, jobject, jint api, jint rate, jint channels, jboolean floatEncoding,
        jint deviceId, jboolean exclusive) {
    if (channels < 1 || channels > 2 || rate <= 0 || (exclusive && deviceId <= 0)) return 0;
    auto state = std::make_unique<PcmStream>();
    state->channels = channels;
    state->floatEncoding = floatEncoding;
    state->frameBytes = channels * (floatEncoding ? 4 : 2);
    const auto format = floatEncoding ? oboe::AudioFormat::Float : oboe::AudioFormat::I16;
    const auto selected = api == 1 ? oboe::AudioApi::AAudio :
                          api == 2 ? oboe::AudioApi::OpenSLES : oboe::AudioApi::Unspecified;
    oboe::AudioStreamBuilder builder;
    builder.setAudioApi(selected);
    builder.setDirection(oboe::Direction::Output);
    builder.setUsage(oboe::Usage::Media);
    builder.setContentType(oboe::ContentType::Music);
    builder.setPerformanceMode(exclusive ? oboe::PerformanceMode::LowLatency : oboe::PerformanceMode::None);
    builder.setSharingMode(exclusive ? oboe::SharingMode::Exclusive : oboe::SharingMode::Shared);
    builder.setSampleRate(rate);
    builder.setChannelCount(channels);
    builder.setFormat(format);
    // Do not silently reinterpret bytes or convert the rate/channels at our boundary.
    builder.setSampleRateConversionQuality(oboe::SampleRateConversionQuality::None);
    builder.setChannelConversionAllowed(false);
    builder.setFormatConversionAllowed(false);
    if (exclusive) builder.setDeviceId(deviceId);
    if (builder.openStream(state->stream) != oboe::Result::OK || !state->stream) return 0;
    auto& stream = *state->stream;
    const bool valid =
        stream.getSampleRate() == rate && stream.getChannelCount() == channels &&
        stream.getFormat() == format &&
        (selected == oboe::AudioApi::Unspecified || stream.getAudioApi() == selected) &&
        (!exclusive || (stream.getSharingMode() == oboe::SharingMode::Exclusive &&
                        stream.getDeviceId() == deviceId));
    if (!valid) {
        stream.close();
        return 0;
    }
    // A very short native timeout keeps writes from blocking Media3's rendering loop.
    return reinterpret_cast<jlong>(state.release());
}

JNIEXPORT jboolean JNICALL Java_com_sosauce_chocola_core_data_audio_OboeBridge_start(
        JNIEnv*, jobject, jlong handle) {
    auto* p = fromHandle(handle);
    return p && p->stream->requestStart() == oboe::Result::OK;
}

JNIEXPORT jboolean JNICALL Java_com_sosauce_chocola_core_data_audio_OboeBridge_pause(
        JNIEnv*, jobject, jlong handle) {
    auto* p = fromHandle(handle);
    return p && p->stream->requestPause() == oboe::Result::OK;
}

JNIEXPORT void JNICALL Java_com_sosauce_chocola_core_data_audio_OboeBridge_close(
        JNIEnv*, jobject, jlong handle) {
    std::unique_ptr<PcmStream> p(fromHandle(handle));
    if (p) p->stream->close();
}

JNIEXPORT jint JNICALL Java_com_sosauce_chocola_core_data_audio_OboeBridge_write(
        JNIEnv* env, jobject, jlong handle, jobject data, jint offset, jint frames, jfloat gain) {
    auto* p = fromHandle(handle);
    if (!p || !data || offset < 0 || frames <= 0 || frames > kChunkFrames ||
        !std::isfinite(gain) || gain < 0 || gain > 1) return kInvalidWrite;
    auto* start = static_cast<uint8_t*>(env->GetDirectBufferAddress(data));
    const jlong capacity = env->GetDirectBufferCapacity(data);
    const jlong end = static_cast<jlong>(offset) + static_cast<jlong>(frames) * p->frameBytes;
    if (!start || end > capacity) return kInvalidWrite;
    start += offset;
    const void* writeBuffer = start;

    if (gain != 1.f) {
        const int count = frames * p->channels;
        if (p->floatEncoding) {
            for (int i = 0; i < count; ++i) {
                float value;
                __builtin_memcpy(&value, start + i * sizeof(value), sizeof(value));
                p->floatScratch[i] = value * gain;
            }
            writeBuffer = p->floatScratch.data();
        } else {
            for (int i = 0; i < count; ++i) {
                int16_t value;
                __builtin_memcpy(&value, start + i * sizeof(value), sizeof(value));
                p->integerScratch[i] = static_cast<int16_t>(std::lround(static_cast<float>(value) * gain));
            }
            writeBuffer = p->integerScratch.data();
        }
    }

    const auto result = p->stream->write(writeBuffer, frames, 1'000'000L);
    if (result) return result.value();
    if (result.error() == oboe::Result::ErrorTimeout || result.error() == oboe::Result::ErrorWouldBlock) return 0;
    return static_cast<jint>(result.error());
}

JNIEXPORT jlong JNICALL Java_com_sosauce_chocola_core_data_audio_OboeBridge_positionFrames(
        JNIEnv*, jobject, jlong handle) {
    auto* p = fromHandle(handle);
    if (!p || p->stream->getState() == oboe::StreamState::Disconnected) return -1;
    const auto timestamp = p->stream->getTimestamp(CLOCK_MONOTONIC);
    if (timestamp) return static_cast<jlong>(timestamp.value().position);
    return p->stream->getFramesRead();
}

// Values reported by the opened stream, never replaced with requested defaults.
// 0: API, 1: stream Hz, 2: exclusive sharing, 3: hardware Hz, then actual device IDs.
JNIEXPORT jintArray JNICALL Java_com_sosauce_chocola_core_data_audio_OboeBridge_outputFacts(
        JNIEnv* env, jobject, jlong handle) {
    auto* p = fromHandle(handle);
    if (!p || p->stream->getState() == oboe::StreamState::Disconnected) return nullptr;
    auto& stream = *p->stream;
    const auto api = stream.getAudioApi();
    const jint apiId = api == oboe::AudioApi::AAudio ? 1 : api == oboe::AudioApi::OpenSLES ? 2 : 0;
    const jint values[] = {
        apiId, stream.getSampleRate(),
        stream.getSharingMode() == oboe::SharingMode::Exclusive ? 1 : 0,
        stream.getHardwareSampleRate(),
    };
    const auto ids = stream.getDeviceIds();
    const auto count = static_cast<jsize>(ids.size());
    auto result = env->NewIntArray(4 + count);
    if (result) {
        env->SetIntArrayRegion(result, 0, 4, values);
        if (count > 0) env->SetIntArrayRegion(result, 4, count, ids.data());
    }
    return result;
}

JNIEXPORT jlong JNICALL Java_com_sosauce_chocola_core_data_audio_OboeBridge_bufferFrames(
        JNIEnv*, jobject, jlong handle) {
    auto* p = fromHandle(handle);
    return p ? std::max<int32_t>(0, p->stream->getBufferSizeInFrames()) : 0;
}
}
