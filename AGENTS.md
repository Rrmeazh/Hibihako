# Hibihako / 日々箱 维护约定

## 协作方式

- 按维护者确认的需求小步修改，尽量复用现有代码和资源。完成后说明实际改动、验证结果和待确认事项。
- Git 暂存、提交、推送、打标签和发布由维护者执行。需要拟提交信息时，核对上次提交以来的全部改动，给出英文提交信息。

## 项目结构

- 本项目是原生 Android 应用，使用 Kotlin、Jetpack Compose、Material 3、Room 和 DataStore。应用包名及命名空间为 `io.hibihako.app`，Kotlin 源文件在 `app/src/main/kotlin/app/`。
- `ui/` 包含首页、搜索框、标签管理、编辑、详情、分享、日期计算、历史上的今天和设置。用户界面文案放在 `app/src/main/res/values/strings.xml`。
- `data/AnniversaryDatabase.kt` 管理纪念日和标签，`data/AppPreferences.kt` 保存应用设置，`data/BackgroundPhotoStore.kt` 管理背景图片。
- Android SDK、版本号和 Room schema 输出路径在 `app/build.gradle.kts` 中配置。本地 SDK 路径使用 `local.properties`。

## 首页与设置

- 首页顶栏左侧显示应用图标和「日々箱」，右侧依次显示当前标签和查找。应用名称、当前标签和事件名称均用常规字重。
- 底栏等距排列新增纪念日、日期计算、切换视图、历史上的今天和设置。默认使用条状视图，DataStore 保存上次选择的视图。
- 条状和方块视图按日期降序排列。月历按月汇集不同年份的事件，色点对应事件原始年份。三种视图共用标签和查找条件。查找在顶栏下方展开，按名称实时筛选当前标签内的纪念日。切换标签时保留关键词，再次点击查找时收起搜索框并清除关键词。
- 设置页一级项目的标题和选中值保持单行。右侧选中值超出可用宽度时自动横向滚动。

## 数据和功能约定

- 日期使用 `LocalDate`，按 `epochDay` 存储。倒数天数按日历日期计算。
- 每个纪念日最多关联一个标签。`tagId` 为 `null` 时归入「无标签」，删除自定义标签后保留关联的纪念日。「全部」和「无标签」是内置筛选项。
- 详情卡和分享图片使用正方形。导出分辨率取用户设置的默认边长和背景有效裁剪边长中的较大值。
- JSON 备份包含纪念日、标签和背景图片，备份格式版本与 Room schema 版本独立管理。恢复需先校验并显示确认，再通过数据库事务替换记录。
- 「历史上的今天」按日期和 API 来源缓存，当天请求成功后优先读取该来源的缓存。可在设置中切换百度百科、Wikimedia REST API 和小小 API。
- 「检查更新」读取 GitHub 的公开 Release 接口并比较版本。仓库的访问权限决定是否能获取公开版本。

## 构建和验证

使用 JDK 17 和 Android SDK Platform 35。应用支持 Android 8.0（API 26）及以上。

```sh
./gradlew --console=plain :app:assembleDebug
adb devices -l
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

- 每次成功构建新的调试 APK 后，把它覆盖安装到维护者连接的手机，并告知安装结果。连接多部设备时，确认目标设备后使用 `adb -s` 指定序列号。
- 真机验证应覆盖本次改动的入口和结果。备份、恢复和删除操作用独立测试数据验证。涉及清除应用数据、卸载应用或覆盖维护者的现有记录时，先征得维护者同意。

## 数据库版本和发布

- 常规构建将 Room schema 输出到 `app/build/room-schemas/`。准备正式发布时运行以下命令，将当前数据库版本的快照导出到 `app/schemas/`。

  ```sh
  ./gradlew -PexportRoomSchema=true :app:assembleDebug
  ```

- Room 数据库迁移用于正式发布版本之间的结构变更。数据库结构未变时沿用现有的数据库版本和 schema 快照。
- 发布前更新 `versionName`，并确保 `versionCode` 大于上一个正式版本。为包含发布工作流的版本提交打上 `vX.Y.Z` 标签并推送，GitHub Actions 会自动从该标签构建、签名并发布含 `Hibihako.apk` 的 Release。[发布工作流](.github/workflows/release-apk.yml)
- 本地发布密钥库放在 Git 已忽略的 `hibihako-signing/` 下。GitHub Actions 的签名配置使用 `ANDROID_KEYSTORE_BASE64` 和 `ANDROID_KEYSTORE_PASSWORD` 两个仓库 Secrets，密钥库包含一把签名密钥，密钥密码与密钥库密码相同。后续发布沿用同一签名密钥。
