# HyperDanmaku

让澎湃 OS 的弹幕通知完整显示的 LSPosed 模块，基于 libxposed API 102。

澎湃 OS 在游戏中会以弹幕形式显示消息，但官方把文字限制在竖屏 11 字、横屏 31 字，发送者名字也算在内，稍长的消息就只剩省略号。HyperDanmaku 去掉了这个限制，并改善了长弹幕的滚动方式。

## 功能

| 设置 | 默认 | 说明 |
|---|---|---|
| 完整显示 | 开 | 取消官方的字数限制；点开弹幕后的小窗改为滚动显示文字 |
| 限制字数 | 关 | 自行设置横屏和竖屏上限（10–200 字），超出部分显示为省略号 |
| 匀速滚动 | 开 | 长弹幕不再加速；弹幕较多时依次排队，避免重叠和丢失 |
| 扩展应用 | 无 | 为官方名单以外的应用开启弹幕，自动忽略常驻通知和分组摘要 |

设置修改后立即生效，不用重启。设置页使用 [miuix](https://github.com/compose-miuix-ui/miuix) 组件。

## 使用要求

- 带有系统弹幕通知（`com.xiaomi.barrage`）的澎湃 OS，Android 13 及以上
- 支持 libxposed API 102 的 LSPosed

目前只在以下环境测试过：

| 项目 | 版本 |
|---|---|
| 机型 | Xiaomi 17 Pro Max |
| 系统 | OS4.0.10.0.XPBCNXM（Android 17） |
| 系统弹幕应用 | 3.0.0.260609 |
| LSPosed | 2.2.3 (7982) |

模块依赖系统弹幕应用的内部实现，其他版本可能无法正常工作。

## 使用方法

1. 从 [Releases](https://github.com/chuan2033/HyperDanmaku/releases) 下载并安装 HyperDanmaku。
2. 在 LSPosed 中启用模块，确认作用域已勾选 `com.xiaomi.barrage`。
3. 强制停止 `com.xiaomi.barrage`，或重启手机。
4. 打开 HyperDanmaku，确认顶部显示“模块已激活”。
5. 在系统的游戏设置中开启弹幕通知，然后进入游戏。

之后更新模块支持热重载，一般不需要重启。

## 常见问题

**显示“模块未激活”**

在 LSPosed 中启用模块后，重新打开设置页。

**模块已激活，但弹幕仍然不完整**

确认“完整显示”已打开、“限制字数”已关闭，然后强制停止 `com.xiaomi.barrage` 再试。如果仍然无效，请在 LSPosed 日志中搜索 `HyperDanmaku`；出现 `Failed to install hooks` 通常表示系统弹幕应用的版本不受支持。

**点开弹幕后，小窗没滚完就关闭了**

小窗沿用官方的 3 秒自动关闭，较长的消息可能滚不完。

## 构建

需要 JDK 21 和 Android SDK（Platform 37.2、Build Tools 37.0.0）。

```bash
./gradlew :app:assembleRelease
```

APK 位于 `app/build/outputs/apk/release/app-release.apk`。release 版本默认使用本机的调试签名，公开发布前请换成自己的签名。

运行单元测试：

```bash
./gradlew :app:testDebugUnitTest
```

## 致谢

- [libxposed](https://github.com/libxposed/api)
- [miuix](https://github.com/compose-miuix-ui/miuix)

本项目与小米公司无关。
