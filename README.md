# Hibihako / 日々箱

Hibihako 是一款 Android 纪念日与倒数日应用。

## 功能

- 首页展示事件名称、日期、星期、标签，以及距今已过或剩余天数。
- 为每个事件设置周年、百天或自定义天数提醒，选择当天的通知时间。
- 为纪念日添加标签和备注，可同时按多个标签筛选及按名称搜索。
- 切换条状、方块和日历视图，日历用不同颜色区分年份。
- 自定义纪念日卡片的背景和样式，保存或分享为图片。
- 切换深浅模式，自定义主题色、字体、首页应用名称和应用内图标。
- 界面语言可跟随系统，也可选择简体中文、繁体中文或英文。中文内容可随界面语言转换简繁显示，编辑时保留原文。
- 创建或更新桌面快捷方式，详情页和分享图片会显示快捷方式的名称。
- 推算日期、计算相隔天数，查看「历史上的今天」。
- 选择纪念日与标签、应用设置、应用图标或字体组合，备份为 ZIP 文件或按需恢复，兼容旧版 JSON 备份。
- 查看缓存占用，按类别清理缓存。

## 构建和安装

应用支持 Android 8.0（API 26）及以上。构建需要 JDK 17 和 Android SDK Platform 35。通过 Android Studio 打开项目并配置 Android SDK 后，可在仓库根目录构建调试版。

```sh
./gradlew assembleDebug
```

调试 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。开启 USB 调试并连接设备后，可用 Android SDK Platform-Tools 中的 `adb` 安装。

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 技术栈

应用使用 Kotlin、Jetpack Compose 和 Material 3。纪念日和标签存储在 Room 数据库中，应用设置由 DataStore 保存。

## 许可证

本项目采用 [MIT 许可证](LICENSE)。

简繁转换使用了 [OpenCC 1.4.2 的字典](https://github.com/BYVoid/OpenCC/tree/ver.1.4.2/data/dictionary)，字典采用 [Apache 2.0 许可证](app/src/main/assets/opencc/LICENSE)。

「历史上的今天」中部分数据来自 Day Dream Production HK Limited（[香港紀事館](https://hongkongstory.org/today)）。原始结构化数据采用 [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) 许可，应用已调整显示格式。关于授权范围参见[资料授权说明](https://hongkongstory.org/licence)。
