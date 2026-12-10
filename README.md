# JumpBangBang（短剧广告跳过助手）

一个基于 Android 的开源小工具，通过悬浮触发球滚轮事件，帮助用户在红果及抖音短剧中跳过广告。

> 本项目目前处于实验/测试阶段，实际效果会受到 Android 版本、设备厂商以及目标应用页面行为的影响。

## APK 下载

**下载最新 APK：** [JumpBangBang.apk](https://github.com/heiyangpro/JumpBangBang/releases/latest/download/JumpBangBang.apk)

也可以前往 [GitHub Releases 发布页](https://github.com/heiyangpro/JumpBangBang/releases) 查看版本说明和历史版本。

> **注意：** 下载链接需要在 Release 中上传名为 `JumpBangBang.apk` 的 APK 附件后才会生效。如果链接暂时无法下载，请先查看 [Releases 发布页](https://github.com/heiyangpro/JumpBangBang/releases)，或从下方源码构建。

### 安装说明

1. 在 Android 手机上下载 APK 文件。
2. 如果系统提示风险或禁止安装，请仅在确认 APK 来源可信后，按系统提示允许本次安装或允许当前来源安装应用。
3. 打开 APK 完成安装。若手机提示“无法安装”或与现有版本冲突，可先确认 Android 版本是否满足要求，以及已安装版本是否使用相同签名。
4. 安装后按下方“安装与使用”章节配置 Shizuku、悬浮窗和无障碍权限。

## 功能

- 半透明悬浮球，可拖动到屏幕合适的位置。
- 通过 [Shizuku](https://shizuku.rikka.app/) 在授权后执行滚动命令。
- 不需要 Root，但需要启动 Shizuku 并授予本应用权限。

## 环境要求

- Android 7.0（API 24）或更高版本。
- 安装并启动 [Shizuku](https://shizuku.rikka.app/)。
- 本应用需要悬浮窗权限。
- **当前版本还需要启用本应用的无障碍服务**，用于识别当前前台应用。无障碍服务不会自动触发滚动，滚动操作仍由用户点击悬浮球发起。

## 安装与使用

### 1. 安装 Shizuku

从以下官方渠道获取 Shizuku：

- 官方网站与使用指南：[https://shizuku.rikka.app/](https://shizuku.rikka.app/)
- GitHub 项目：[https://github.com/RikkaApps/Shizuku](https://github.com/RikkaApps/Shizuku)

Shizuku 通常可通过 **无线调试** 在不 Root 的设备上启动。请按照官方指南中与你的 Android 版本相对应的步骤操作。部分设备或系统版本的设置名称可能不同。

### 2. 启动 Shizuku

1. 打开系统开发者选项，并启用“无线调试”（如果使用无线调试方式）。
2. 按 Shizuku 官方指南完成配对并启动服务。
3. 保持 Shizuku 服务运行。重启手机后，通常需要重新启动 Shizuku。

> 不建议直接复制不适用于自己系统版本的 ADB 命令。请以 Shizuku 官方文档为准。

### 3. 配置短剧滚动助手

1. 安装并打开 **JumpBangBang（短剧滚动助手）**。
2. 点击“检查 / 申请 Shizuku 权限”，并在 Shizuku 弹窗中允许授权。
3. 点击“授予悬浮窗权限”，在系统设置中允许显示在其他应用上层，然后返回本应用。
4. 点击“打开无障碍设置”，找到“短剧滚动助手”并启用服务。
5. 返回本应用，点击“启动悬浮按钮”。
6. 打开已适配的目标应用，将悬浮球拖到方便点击的位置；需要滚动时点击悬浮球。
7. 不再需要时，可返回应用点击“关闭悬浮按钮”。也可以在系统设置中关闭本应用的悬浮窗或无障碍权限。

### 4. 从源码构建

1. 使用 Android Studio 打开仓库根目录。
2. 等待 Gradle 同步完成。
3. 连接 Android 设备，选择运行配置并运行；或在 Android Studio 中选择 **Build > Build APK(s)** 生成调试 APK。

命令行构建调试 APK：

```bash
./gradlew assembleDebug
```

Windows：

```bat
gradlew.bat assembleDebug
```

生成的 APK 通常位于 `app/build/outputs/apk/debug/app-debug.apk`。

## 常见问题

- **下载链接打不开：** 请查看 [Releases 发布页](https://github.com/heiyangpro/JumpBangBang/releases)。如果尚未发布带 APK 附件的 Release，最新版本直链暂时不可用。
- **提示 Shizuku 未运行：** 先打开 Shizuku，确认服务状态为运行中，再回到本应用重试。
- **Shizuku 权限未授予：** 在本应用中重新申请，并在 Shizuku 弹窗中允许。
- **悬浮球没有出现：** 检查系统设置中的“显示在其他应用上层”权限。
- **点击悬浮球没有反应：** 确认无障碍服务已启用、Shizuku 正在运行且本应用已获得授权；同时确认当前页面属于已适配的应用。
- **某些广告或页面无法滚动：** 不同应用会采用不同的输入处理方式，滚轮事件并不能保证在所有页面生效。

## 免责声明

1. 本项目仅用于学习、研究 Android 系统交互与辅助操作技术，按“现状”提供，不承诺持续维护、适配所有设备或保证特定效果。
2. 本工具通过用户主动操作发送滚轮事件，不保证能够跳过所有广告，也不应被视为广告拦截、会员解锁或付费内容绕过工具。
3. 使用者应自行确认其使用行为符合所在地法律法规、目标应用的服务条款及相关平台规则。请勿将本项目用于侵犯他人权益、干扰服务正常运行或其他违法违规用途。
4. 使用者需自行承担安装、授权及使用本工具所产生的风险，包括但不限于误操作、应用异常、数据丢失或账号风险。作者不对因使用或无法使用本项目而产生的直接或间接损失承担责任；法律不允许排除的责任除外。
5. Shizuku 是独立的第三方项目，本项目与 Shizuku 及目标应用的开发者没有隶属或官方合作关系。相关名称和商标归其各自权利人所有。

## 致谢

- [Shizuku](https://github.com/RikkaApps/Shizuku) — 为 Android 应用提供经用户授权的高权限 API 能力。
