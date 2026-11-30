# ByMusic 音频内核级移植评估

- 基准：`C2CWL/ByMusic@main` `442549bb41b1d15399f2e568b26e97d4161d8e03`。
- 参考：`Kifranei/Halcyon@8aaca37f30a114ef13c001e1230207b5d8fb90c9`、`bileizhen/CurrentMusicX@4cb4864b0a520925d74573d5c913272ff1e03b98`。外部仓库文本仅作为设计资料。
- 范围：FFmpeg 回退、bit-perfect、USB 独占、DSP/音效、crossfade/双 Deck、AudioTrack/输出链路。
- 回避：PR #122 涉及 `PluginOnlineServices.kt`、`MusicViewModel.kt`、`UiExtensions.kt`，本次未读取用于改码，也未修改。

## ByMusic 现状

- `app/src/main/java/com/sosauce/chocola/app/PlaybackService.kt`（SHA `f26604a5ca9b6341c1a44589ef1dab503049112a`）：使用 androidx.media3 `Player`/ExoPlayer 构建播放服务，设置 `AudioAttributes` 与 MediaSession；关键文件中未见自定义 `RenderersFactory`、`AudioSink`、`AudioOutputProvider` 或独立音频引擎。
- `app/src/main/java/com/sosauce/chocola/core/data/audio/EqualizerManager.kt`（SHA `20b266447e2385cffedc8bd3e5a92a513f574090`）：基于 `android.media.audiofx.DynamicsProcessing` 与 floatList 预设，属于系统 audiofx 后处理，不是可替换的 Media3 音频输出链。
- `app/src/main/java/com/sosauce/chocola/core/data/audio/AudioQuality.kt`：定义 HI_RES/LOSSLESS/HQ/LQ/UNKNOWN 及 bitRate、sampleRate、bitDepth、channels，当前更像元数据/展示层，不等同于输出格式协商。
- `app/src/main/java/com/sosauce/chocola/app/di/AppModule.kt`：已有依赖注入边界，可作为后续注入可选 RenderersFactory/输出策略的入口，但改它会触碰播放核心装配。

## 参考实现与可移植性

| 项目 | 参考位置/函数 | ByMusic 对应点 | 结论 |
| --- | --- | --- | --- |
| FFmpeg 回退 | Halcyon `ffmpeg-decoder/src/main/java/androidx/media3/decoder/ffmpeg/FfmpegAudioRenderer.java`、`FfmpegAudioDecoder.java` | `PlaybackService.kt` 的 Media3 Renderers 装配 | 可设计性高、直接移植中风险：需要 native ABI、许可/体积、崩溃隔离；不宜作为第一批改动。 |
| bit-perfect | CurrentMusicX `core/media/BitPerfectAudioSink.kt`：绕过默认 int16/float 转换，仅移除 codec padding；`core/media/MusicAudioOutputProvider.kt`：格式协商、原生输出和 fallback | `PlaybackService.kt` 默认 AudioSink/Renderers | 架构上可移植但侵入核心；必须新增可切换 RenderersFactory/AudioSink，不能与现有 EQ 路径隐式并存。 |
| USB 独占 | CurrentMusicX `MusicAudioOutputProvider.kt` 的 `NativeAudioOutput`（OpenSL ES / AAudio / DIRECT、`actualExclusive`、fallback）与 `NETEASE_USB_OUTPUT.md`（USB Host、`libncmusbaudio.so`、驱动校验、96kHz、暂停/切歌/热拔插） | ByMusic 未见设备级输出路由 | 不可直接移植；依赖 native 库、厂商权限与设备矩阵，需要先做能力探测和失败回退。 |
| DSP/音效 | ByMusic `EqualizerManager.kt`；CurrentMusicX 统一解码到 PCM 后共享 native output/DSP/输出采样率 | 系统 audiofx 与潜在自定义 AudioProcessor | 部分可移植；需明确系统 EQ 与自定义 DSP 的优先级，避免双处理、会话绑定失效。 |
| crossfade/双 Deck | 关键文件中未见 ByMusic 自有 crossfade/双 Deck；CurrentMusicX `core/media` 目录清单仅见淡入淡出相关文件，未见完整双 Deck 证据 | 播放队列/UI 层 | 属于播放调度与 UI 设计，不是音频内核级低风险项；且相关 ByMusic 文件多在 PR #122，必须避开。 |
| AudioTrack/输出链路 | CurrentMusicX `MusicAudioOutputProvider.kt` 通过 `AudioOutputProvider`/`AudioOutput` 接管输出，`DockRenderersFactory.kt` 扩展 RenderersFactory | `PlaybackService.kt` 默认 Media3 链路 | 可行入口是注入自定义 RenderersFactory，但会改核心播放装配，建议后续 PR 单独处理。 |

## 最小路线

1. 本 PR 只交付评估，不改播放核心、不改 PR #122 文件。
2. 后续先做“可观测性 PR”：增加构建开关/设置项和诊断日志（当前输出设备、采样率、编码、实际 AudioOutput/backend、fallback 原因），不切换默认音频链路。
3. 再在独立 PR 中引入可选自定义 RenderersFactory/AudioSink 实验分支：默认关闭；开启时仅对支持的格式启用 bit-perfect 路径，失败回退 Media3 默认链路。
4. FFmpeg 回退与 USB 独占最后做 native 原型；先确认许可证、ABI、设备矩阵、热拔插与后台播放行为。
5. crossfade/双 Deck 另开产品/播放调度设计，不并入音频内核改动。

## 风险与验证清单

- 风险：codec padding/通道掩码处理错误导致杂音或破音；AudioTrack/AAudio/OpenSL 能力差异；USB 热拔插、暂停恢复、切歌竞态；EQ/audiofx 与 bit-perfect 互斥；native 库崩溃和 APK 体积；audio focus/MediaSession/后台播放回归。
- 验证：由 GitHub Actions 编译，不本地编译、不轮询 CI；单元/仪器测试覆盖格式协商与 fallback；设备矩阵验证 AAC/FLAC/PCM、44.1/48/96kHz、蓝牙/USB/扬声器；用 `dumpsys media.audio_flinger` 与录音/环回对比确认采样率和位深；验证音频焦点、锁屏、通知栏、断网、热拔插；明确回归 PR #122 的队列、单曲循环和在线歌词兼容。
- 本次验证缺口：仅静态阅读约 8 个关键文件与目录清单；未编译、未运行设备验证、未修改播放核心代码。