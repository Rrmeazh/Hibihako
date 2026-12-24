# Hibihako / 日々箱

Hibihako 是一款 Android 纪念日与倒数日应用。首页展示事件名称、日期、星期、标签，以及距离今天还有几天或已经过了几天。

## 功能

- 新增、编辑和删除纪念日，在首页按关键词查找当前标签内的事件。每个事件可设一个标签，未指定时归入「无标签」。
- 点底栏中间的图标可切换条状、方块和月历视图。月历默认打开本月，左右箭头可跨年逐月翻页，星期按所显示的年月排列。各年同月的事件仍汇集在一起，用不同颜色标记年份。点有色点的日期可筛选当天的事件，再点一次显示整月事件。
- 底栏可直接打开「历史上的今天」和日期计算。历史事件支持百度百科、Wikimedia REST API 和小小 API，同一来源当天请求成功后使用缓存。
- 日期计算可推算某天往前或往后指定天数的日期，也可计算两个日期相差的天数。在推算结果下方，可以点击按钮在此日期新增纪念日。
- 为纪念日详情设置纯色或裁剪图片背景。详情可导出为正方形图片，可设置默认导出分辨率，并选择是否显示标签和应用标识。
- 支持跟随系统、浅色和深色显示，可通过色盘或十六进制色值自选主题色，也可在 Android 12 及以上跟随系统壁纸取色。
- 在「设置 → 备份与恢复」中导出 JSON 备份，包含纪念日、标签和背景。恢复时会先校验文件，确认后替换当前数据。
- 在「关于」页打开项目链接，或检查 GitHub 上公开发布的正式版本。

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

正式版本确定后，可运行 `./gradlew -PexportRoomSchema=true assembleDebug`，将该版本的 Room schema 导出到 `app/schemas/`。

## 许可证

本项目采用 [MIT 许可证](LICENSE)。
