# 悬浮歌词 / 锁屏歌词评估

日期：2026-12-01  
基线：`C2CWL/ByMusic` `origin/main` = `442549bb41b1d15399f2e568b26e97d4161d8e03`（克隆时已核对）。  
约束：不本地编译、不轮询 CI、不启动手机 App、不直推 main；开放 PR #122 的三个文件未触碰。

## 结论

本轮不落地“最小可用骨架”。悬浮窗需要 `SYSTEM_ALERT_WINDOW` 特殊权限、Service 内 Compose 生命周期托管、锁屏/keyguard 可见性策略；锁屏歌词还涉及 Android 13+ 通知运行时权限与 Media3 通知自定义。当前仓库无测试目录，AGENTS.md 明确要求不要未经要求运行 Gradle/新增依赖。直接写半功能骨架会产生“开关看似生效但锁屏不显示/权限撤销后残留/ComposeView 泄漏”的假完成，因此先交付本评估与文件级改造计划。

## 已核对的关键现状

- `app/src/main/AndroidManifest.xml`：已声明 `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_MEDIA_PLAYBACK`，`PlaybackService` 为 `foregroundServiceType="mediaPlayback"`；未声明 `SYSTEM_ALERT_WINDOW`、`POST_NOTIFICATIONS`。
- `app/src/main/java/com/sosauce/chocola/core/data/datastore/DataStore.kt`：`PreferencesKeys` 已有 `LYRICS_ALIGNMENT`、`LYRICS_FONT_SIZE`、`LYRICS_SHOW_TRANSLATION`、`LYRICS_SHOW_PHONETIC`、`ART_LYRICS` 等歌词偏好；无悬浮/锁屏/通知偏好键。
- `UserPreferences.kt`：未发现 overlay / lockscreen / notification 读取写入口。
- `feature/settings/presentation/SettingsLyrics.kt:28-66`：当前只有对齐、字号、封面歌词开关，使用 `SettingsPicker/SettingsStepper/SettingsSwitch`；`SettingsScreen.kt:193` 已挂载该卡片。
- `app/PlaybackService.kt:301-306`：使用 `DefaultMediaNotificationProvider.Builder(this).build()`，仅设置 small icon；`KEEP_ALIVE` 通过 DataStore 流收集。服务内无 overlay 生命周期管理。
- `core/presentation/player/MusicViewModel.kt:80-81, 353-403`：`_musicState: MutableStateFlow<MusicState>` 持有 `lyrics` 与 `position`；歌词由本地解析或在线插件异步写入 `MusicState`。
- `feature/playing/presentation/PortraitVinylBody.kt:238-241`：现有预览用 `musicState.lyrics`、`musicState.position` 与 `LyricsPositionClock.currentLineIndex(...)` 计算当前行，可复用为 overlay 数据源思路。
- `app/build.gradle.kts`：`compileSdk/targetSdk = 37`，`minSdk = 28`，已有 Compose、Media3 session、DataStore；`AGENTS.md` 规定单一 `:app` 模块、所有文案进 string resources、不要新增依赖或跳过迁移。

## 参考实现

- `Kifranei/Halcyon`（https://github.com/Kifranei/Halcyon）：Manifest 声明 `SYSTEM_ALERT_WINDOW`；`app/src/main/java/com/ella/music/player/DesktopLyricService.kt:53` 继承 `Service`，`124` 获取 `WindowManager`，`177` 处理 `onStartCommand`，`322/339` 添加滚动/控制 view，`351-364` 为 Compose 安装 lifecycle owner 并选用 `TYPE_APPLICATION_OVERLAY`（旧版回退 `TYPE_PHONE`），`390` addView，`515` removeView。设置侧 `SettingsDesktopLyrics.kt` 通过 `Settings.ACTION_MANAGE_OVERLAY_PERMISSION` 引导授权。通知侧 `LiveLyricNotificationBridge.kt:214` 使用 `VISIBILITY_PUBLIC`。
- `bileizhen/CurrentMusicX`（https://github.com/bileizhen/CurrentMusicX）：Manifest 同时声明 `SYSTEM_ALERT_WINDOW` 与 `POST_NOTIFICATIONS`；`MainActivity.kt:133/147` 用 `Settings.canDrawOverlays` 与 `ACTION_MANAGE_OVERLAY_PERMISSION`。`feature/lyrics/desktop/DesktopLyricsHost.kt:36` 接收 `StateFlow<PlaybackLyricsState>`，`50` 用 overlay window context，`147-150` 给 `ComposeView` 设置 `ViewTreeLifecycleOwner/SavedStateRegistryOwner` 与 dispose 策略，`205-220` 使用 `TYPE_APPLICATION_OVERLAY`、`FLAG_NOT_FOCUSABLE/NOT_TOUCH_MODAL` 等参数 addView，`431` 根据屏幕/power/keyguard/设置页隐藏。通知侧 `core/media/MusicNotificationProvider.kt` 实现 Media3 `MediaNotification.Provider`，使用 `RemoteViews` 和自定义样式保留播放控制。

## 文件级改造计划（后续独立 PR）

1. `core/data/datastore/DataStore.kt`：增加 `FLOATING_LYRICS_ENABLED`、`LOCKSCREEN_LYRICS_ENABLED`（以及必要时位置/透明度）typed keys；`UserPreferences.kt` 增加 Flow/read/write。
2. `app/src/main/res/values/strings.xml`：新增开关标题、说明、权限提示文案；不改 generated 文件。
3. `feature/settings/presentation/SettingsLyrics.kt`：新增两个 `SettingsSwitch`；开启前检查 `Settings.canDrawOverlays` / `POST_NOTIFICATIONS`，用 `rememberLauncherForActivityResult` 跳系统设置或请求权限；拒绝时回退开关并给出字符串提示。
4. 新增共享歌词投送层（建议 `core/data/lyrics` 或 `core/presentation/player` 的 `LyricsDeliveryRepository`）：由 `MusicViewModel` 在解析成功后写入当前行文本、时间戳、歌曲 id；`PlaybackService`/overlay 只订阅 flow，避免 ViewModel 与 Service 互相持有。
5. 新增 `feature/lyrics/presentation/FloatingLyricsOverlay.kt` + 控制器：复用现有 `LyricsPositionClock`/主题色；`TYPE_APPLICATION_OVERLAY` + `FLAG_NOT_FOCUSABLE/NOT_TOUCH_MODAL`，显式 `addView/removeView`；用自定义 `LifecycleOwner`、`SavedStateRegistryOwner`、`setViewCompositionStrategy(DisposeOnViewTreeLifecycleDestroyed)`；监听 display/keyguard/screen off 并幂等重建。
6. `app/PlaybackService.kt`：在既有 mediaPlayback 前台服务内挂接 controller，收集设置与歌词 flow；`onDestroy` 或权限撤销时移除 view；不要新增第二个前台服务。
7. 锁屏通知：用自定义 `MediaNotification.Provider` 替代 `DefaultMediaNotificationProvider`，保持 Media3 actions/channel 兼容，补充歌词行与 `VISIBILITY_PUBLIC`；尊重系统“隐藏敏感通知”设置。
8. `app/di/AppModule.kt`：仅注册新增的共享仓库/控制器依赖，保持 Koin 模块组合不变。

## 主要风险

- `SYSTEM_ALERT_WINDOW` 是特殊权限：需系统设置页授权，OEM/Play 政策可能限制；Android 10+ 只能用 `TYPE_APPLICATION_OVERLAY`，不应回退 `TYPE_PHONE`。
- `POST_NOTIFICATIONS`：target 37 下 Android 13+ 必须运行时申请；用户拒绝后锁屏歌词无法生效。
- 安全锁屏/keyguard 与系统隐私策略可能隐藏 overlay 或通知内容；不能承诺“所有锁屏均显示”。
- Service 内 Compose overlay 若缺少 lifecycle/savedState owner 或 removeView 竞态，会泄漏/崩溃；横竖屏、折叠屏、多显示、息屏唤醒都需要处理。
- Media3 默认通知实现随版本变化；自定义 provider 必须保留 actions、channel、媒体会话兼容性，且不能绕过通知隐私。
- 当前仓库无自动化测试，且本轮禁止编译与 CI 轮询；静态 diff 无法替代真机验证。

## 验证清单（实施 PR 时需要）

- 静态：确认 diff 不含 PR #122 的三个文件；`git diff --check`；所有新增文案走 string resources。
- CI/本地（由维护者决定执行）：`./gradlew :app:assembleDebug :app:lintDebug`；不在此任务中触发或轮询。
- 真机矩阵：Android 13/14/15/16；overlay 权限允许/拒绝/运行中撤销；通知权限允许/拒绝；安全锁屏/非安全锁屏；通知隐私隐藏/公开；前台/后台/杀进程后恢复；切歌/暂停/拖动/在线歌词到达；横竖屏、折叠/外接显示、息屏亮屏；长文本、翻译/音标开启；服务停止后无残留 window、无生命周期泄漏。
