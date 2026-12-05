# 构建与贡献 ByMusic

需要 Git、JDK 17 或 21，以及应用模块所用版本的 Android SDK（见
[`app/build.gradle.kts`](app/build.gradle.kts)）。可以用 Android Studio 安装 SDK，
也可以设置 `ANDROID_HOME` 使用命令行。

```sh
git clone https://github.com/C2CWL/ByMusic.git
cd ByMusic
./gradlew :app:assembleDebug
```

在 Android Studio 打开仓库根目录即可运行调试版。调试版与正式版安装标识不同。
正式 APK 来自 [ByMusic Releases](https://github.com/C2CWL/ByMusic/releases)；
自行签名的 APK 不能覆盖安装签名不同的正式版。

## 提交改动

1. 从本仓库最新 `main` 创建分支。
2. 参考 [AGENTS.md](AGENTS.md)，复用已有组件、主题和字符串资源，保留横屏、深色与无障碍行为。
3. 检查改动；适用时补单元测试，并在 PR 写清验证过的场景与未验证的范围。
4. 向 [C2CWL/ByMusic](https://github.com/C2CWL/ByMusic/pulls) 的 `main` 提交 PR。

保留原作者和第三方版权、许可证与资源声明。源码来源见 [README](README.md)。
