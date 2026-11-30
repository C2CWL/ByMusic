# ByMusic“双人一起听 / 共享播放”移植评估

评估日期：2026-12-01  
范围：仅评估与记录边界，不接入账号、公共后端、密钥或真实同步播放；不修改开放 PR #122。

## 结论

- 真正的双人同步播放不是“把播放进度发来发去”即可完成：它至少需要房间服务、成员鉴权、邀请与权限、有序状态/版本、服务端时钟或可验证的时钟基准、心跳与断线恢复。ByMusic 当前是本地 Kotlin / Jetpack Compose / Media3 播放器；本 PR 不引入服务端，也不改核心播放。
- `feat/interactive-shared-player` 的“共享”是 Compose 的迷你播放器 ↔ 全屏播放器共享元素过渡，不是双人共享播放，不能作为协议基础。
- 参考项目里，CurrentMusicX 已有可查的真实实现；Halcyon 的 README 未列出双人一起听，只提供凭据保护、局域网服务风险等值得借鉴的安全边界。
- 后续只有满足“不引入服务端、不改核心播放、不暴露隐私”时，才允许做离线、默认关闭的本地状态机 / UI 骨架；任何联网同步必须先有明确的服务端方案与授权。

## 基线与现有分支状态

- 评估基线：`C2CWL/ByMusic@main`，SHA `442549bb41b1d15399f2e568b26e97d4161d8e03`（提交：`chore(release): bump version to 3.8 (38) (#121)`）。
- `README.md` 声明 ByMusic 是基于 Chocola 的本地安卓音乐播放器，技术栈 Kotlin、Jetpack Compose、Media3，包名 `c2cw.bymusic`。
- 远端 `feat/interactive-shared-player` 仍在 SHA `4b7eaebd402a146efbd4a0eac4e5d535654fefe9`。提交说明为“迷你播放器与全屏封面共享过渡”：上滑时按手指进度展开、封面从底栏过渡到播放页、控件淡入；统计为 +548 / -228。该提交对应 PR #27，已 closed，且基于当时的 main `64dd15db802457672491c7c6d91c376e571ba54d`，已落后当前 3.8 主线；分支只涉及 UI 过渡文件（如 `CuteSearchbar.kt`、`Artwork.kt`），没有房间、网络、鉴权或 Media3 同步控制。
- 开放 PR #122 是 `fix(player): 修正队列越界与在线歌词兼容`，其说明明确把“账号体系、双人一起听”列为不包含项；本评估未修改它。

## 参考实现

### CurrentMusicX（owner：`bileizhen`）

- README 明确支持“网易云一起听邀请与短链接、共享队列、同步切歌与断线恢复、记录/排行/报告”；CurrentMusic 服务器房间另有密码、点歌审批和成员权限。
- README 的架构说明：站内房间/社区由后端处理，会话和业务数据存 SQLite；聊天室和听歌房可用 SSE 接收更新；后端做登录校验、限流和缓存；网易云个人操作使用服务端保存的绑定凭据，凭据不下载到本机。
- 关键代码 `app/src/main/java/io/github/currencortex/music/data/netease/listen/NeteaseListenTogetherRepository.kt` 显示其协议绑定网易云会话（要求 `MUSIC_U`、账号 uid、会话未过期），请求前缀 `/api/listen/together/`，包含：
  - `room/create`、`play/invitation/accept`、`status/get`；
  - `sync/notice`、`restore/reconnect/info`、`device/reconnect/notice`；
  - `heartbeat`（20s，携带 `roomId`、`songId`、`playStatus`、`progress`、`playlistVersion`）；
  - `sync/playlist/get`、`play/command/report`、`sync/list/command/report`、`end/v2`；
  - 播放命令类型 `PLAY/PAUSE/PROGRESS/GOTO/NEXT/PREVIOUS`，`triggerType` 区分 `MANUAL/AUTO`，并带 `clientSeq`；队列带 `anchorSongId`、`anchorPosition`、`playMode`、`displayList/randomList`、按用户的 `version`。
- 代码注释也明确：heartbeat 只做活性；`sync/playlist/get` 是恢复快照/轮询兜底，不宣称 IM 级延迟。这说明服务端推送/通知、版本和鉴权是真实同步的一部分。

### Kifranei/Halcyon

- README 未列出双人一起听；其相关边界可借鉴而非照搬：
  - 在线账号与 Last.fm 凭据用 Android Keystore 加密并排除备份；
  - 局域网 Web 音乐服务 Beta “当前版本没有访问密码”，明确提示不要在公共网络或端口映射开启；
  - MCP 服务是本机前台服务、固定端口，开关关闭即停止监听。
- 对 ByMusic 的启示：任何房间服务都不能复用“无密码局域网服务”模式；凭据必须最小权限、本机安全存储、默认关闭且不进入日志/备份。

## 最小客户端协议草案（仅设计约束，不实现）

若未来用户明确授权自建服务，客户端至少需要这些抽象：

1. **身份与房间**：`CreateRoom`、`Invite(roomId, inviteToken)`、`Accept(roomId)`、`RoomState(participants, creatorId, acl, roomType)`。邀请令牌应短时、单次或可撤销。
2. **权威状态**：服务端维护 `roomId -> {queue, playback, version, memberState}`；客户端只提交命令，不自行宣布最终状态。
3. **播放命令**：`PlaybackCommand{commandType, targetSongId, formerSongId, positionMs, playStatus, triggerType, clientSeq}`。`clientSeq` 用于幂等；服务端返回 `serverSeq/serverTimeMs/actorId`。
4. **队列命令**：`QueueCommand{displayList, randomList, playMode, anchorSongId, anchorPosition, clientSeq, versions}`；服务端合并冲突并下发快照。
5. **状态订阅与恢复**：订阅事件流（WS/SSE，TLS）；冷启动或重连用 `sinceSeq/version` 拉快照，校验 `roomId` 与成员身份后再接管播放。
6. **心跳与离开**：定时心跳上报活性，`Leave/End` 明确释放房间；超时、踢出、房间变更、账号失效都要进入可恢复状态机。
7. **时钟对齐**：客户端不得直接用对端本地 `positionMs` 作为绝对时间。以服务端接收时刻、`serverSeq` 和 RTT 估算偏移，大偏差降级为“等待服务端校正”，避免频繁 seek 抖动。

## 服务端必备能力

- HTTPS/WSS、账号或匿名受限令牌、房间 ACL、邀请校验、成员权限、设备恢复校验。
- 有序事件与单调递增 `serverSeq`、队列版本、命令幂等、冲突合并不变量。
- 服务端时间戳、心跳/在线状态、断线重连与快照恢复。
- 限流、输入校验、审计日志脱敏、错误码、可关闭的房间生命周期。
- 数据面边界：内容版权、音源可达性与账号权益由合法授权决定；本项目不搭公共服务、不代管用户密钥、不索要 Cookie/密码。Halcyon 和 CurrentMusicX 的凭据/房间能力都依赖各自服务与用户授权，不能直接拷贝为 ByMusic 的公开后端。

## 允许的本地骨架门槛

仅当同时满足以下条件，可做后续代码：

- 不新增网络权限、后台服务、账号系统、_invite link handler_ 或远端配置；
- 不修改 Media3 播放内核，不接管 play/pause/seek/queue 的唯一真相源；
- 只做 Compose + ViewModel 的离线状态机：`Idle/Created/Waiting/Ready/Error`，默认关闭并用 feature flag 隔离；
- UI 文案明确“本地演示/未连接”，不展示他人昵称头像、位置、听歌记录或设备标识；
- 不持久化凭据、不写诊断日志中的房间/用户标识；PR 说明中列出验证缺口。

## 风险

- **协议与合规**：网易云/QQ 音乐等 unofficial 协议可能变更或违反服务条款；不能把 CurrentMusicX 的恢复路径当作稳定 API。
- **同步真实性**：轮询只能做恢复兜底；没有服务端有序事件时，双方会互相覆盖进度、队列和播放模式。
- **时钟与体验**：设备时钟偏差、蓝牙延迟、Doze、后台冻结会导致反复 seek 或歌词错位。
- **安全隐私**：房间 ID/邀请链接可枚举、令牌泄漏、日志泄露、头像昵称暴露、凭据备份都需显式防护。
- **代码冲突**：`feat/interactive-shared-player` 已落后主线且仅为 UI 过渡；PR #122 改动播放器队列/歌词兼容，后续实现应重新基于当前 main，不复用旧分支。

## 验证清单

本次文档 PR：

- [x] 分支从 `main@442549bb` 新建，未直推 main。
- [x] 只新增本文；未改代码、未碰 PR #122、未搭服务端、未索取密钥。
- [x] 未本地编译、未轮询 CI、未启动手机 App。
- [x] 推送后核对远端分支 SHA 与 PR 状态。

未来实现前必须补齐：

- [ ] 明确服务端部署、鉴权模型、隐私说明和用户授权范围。
- [ ] 两端真实设备测试：创建/接受邀请、成员权限、队列冲突、同步切歌、暂停/恢复、断网重连、结束报告。
- [ ] 时钟漂移、RTT、Doze/后台冻结、蓝牙延迟下的偏差测试。
- [ ] 令牌失效、房间过期、非法 roomId、限流、恶意大队列等负例测试。
- [ ] 日志/备份脱敏检查与第三方/版权合规检查。

## 证据来源

- `C2CWL/ByMusic@442549bb`：`README.md`、commit 摘要、分支列表。
- `C2CWL/ByMusic` PR #27（closed）与开放 PR #122 说明。
- `Kifranei/Halcyon@main`：`README.md`。
- `bileizhen/CurrentMusicX@main`：`README.md` 与 `app/src/main/java/io/github/currencortex/music/data/netease/listen/NeteaseListenTogetherRepository.kt`。
