# 短剧滚动助手（Java Android 示例）

## 功能
- 悬浮按钮，可拖动位置。
- 点击按钮后，无障碍服务先尝试对当前窗口中可滚动的节点执行滚动操作。
- 如果没有节点接受滚动动作，则尝试从屏幕下方向上滑动一次。

## 导入
使用 Android Studio 打开项目根目录 `RedFruitScrollHelper`，等待 Gradle 同步后运行到真机。

## 使用步骤
1. 安装并打开 App。
2. 点击“打开无障碍设置”，启用“短剧滚动助手”服务。
3. 返回 App，授予悬浮窗权限。
4. 点击“启动悬浮按钮”。
5. 切换到红果短剧，遇到广告时点击“滚动”。

## 重要限制
Android AccessibilityService 的 `ACTION_SCROLL_*` 和 `dispatchGesture()` 不等价于 scrcpy 注入的
`MotionEvent.ACTION_SCROLL`（SOURCE_MOUSE）。本示例不使用隐藏 API 或系统签名权限，因此不能保证复现
scrcpy 的广告页整体滚动效果。若两种方式都无效，说明目标页面可能只响应鼠标滚轮事件，普通第三方 App
无法通过公开 API 任意注入 SOURCE_MOUSE 事件到其他应用；这通常需要系统/特权级输入注入能力。

## 生产化注意
示例为了便于本地验证使用普通 Service。若要长期后台运行，应按目标 Android 版本补充前台服务通知、
前台服务类型、启动限制处理和设备厂商的后台保活适配。
