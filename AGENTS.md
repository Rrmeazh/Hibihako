# Hibihako / 日々箱 维护约定

## 协作

- 按维护者确认的需求小步修改，优先复用现有代码和资源。完成后说明实际改动、验证结果和待确认事项。
- Git 暂存、提交、推送、打标签和发布由维护者执行。拟提交信息前，核对上次提交以来的已暂存、未暂存和新增文件，用简洁的英文概括改动。
- README 的「功能」用短句说明用户能做什么。更新本文件时保留常用约束，省略逐页功能介绍和实现细节。

## 界面

- Kotlin 源码在 `app/src/main/kotlin/app/`。`data/` 管理数据与存储，`platform/` 对接系统功能，`rendering/` 负责绘制，`ui/` 负责页面和交互。单元测试在 `app/src/test/kotlin/app/` 下按相同的包路径组织。
- 页面按功能放在 `ui/screens/`，共享组件放在 `ui/components/`，共享状态放在 `ui/state/`。页面复用 `AppScaffold`、`AppTextField`、`AppTextButton` 和 `AppIconButton`。
- 优先使用 Material 3 默认样式。配色集中在 `ui/theme/HibihakoTheme.kt`，界面从 `MaterialTheme.colorScheme` 取色。自定义尺寸、间距、字号和比例集中在 `ui/layout/LayoutDimensions.kt`，能推导的值直接计算。
- 布局用 dp，字号和行高用 sp。优先复用 `MaterialTheme.typography`，根据实测文字和可用空间排版，含文字的行随内容增高。单行文字需要缩小时复用 `AutoSizeText`。
- 首页用 `HomeLayout` 统一计算列数和侧边距。其他页面正文用 `Modifier.contentWidth()` 限宽并居中，左右预留 `contentHorizontalPadding`。
- 通用间距用 `spacingExtraSmall` 到 `spacingExtraLarge`，由父容器用 `Arrangement.spacedBy()` 统一设置。`cardGap` 和 `contentHorizontalPadding` 参与首页列数计算，保持独立。
- 固定留白放在滚动区域外，随列表滚动的留白用 `contentPadding`。系统栏和输入法占用的空间单独处理。
- 固定圆角复用 `MaterialTheme.shapes`。日期选中区域用 `medium`，普通卡片和预览框用 `large`，详情卡片用 `extraLarge`。卡片显式指定形状，描边和裁剪共用同一形状。
- 卡片、预览框和更新弹窗复用 `cardBorder()`，卡片内用分隔线区分子项。描边按钮用 `primaryButtonBorder()`，颜色圆点用 `ColorSwatch`。
- 设置项复用 `SettingsItem`。名称可自然换行，所选值保持单行，宽度不足时横向滚动，色点和箭头保持固定。
- 设置开关和分段控件复用 `SettingsToggle` 和 `SettingSegments`。外部链接统一用 `Context.openLink()`。
- 方块、详情和分享共用 `rendering/card/` 下的 `AnniversaryCardLayout.kt` 和 `AnniversaryCardRenderer.kt`，按卡片边长缩放。界面将尺寸、配色、字体和本地化文字传给绘制层，绘制层保持独立于应用的 `ui/` 包和 Material 3。预览与导出共用字体、图标和名称逻辑，预览边框不写入图片。

## 多语言

- 在 `app/src/main/res/` 下同步维护 `values/strings.xml`（默认简体中文）、`values-b+zh+Hant/strings.xml`（繁体中文）和 `values-en/strings.xml`（英文）。繁体中文采用台湾常用书面语，优先选用港台通用词汇。无需翻译的名称只在默认资源中声明 `translatable="false"`。
- 界面文案和无障碍描述都用字符串资源。Compose 中用 `stringResource` 读取完整句子，避免硬编码和拼接。各语言保持资源键、占位符编号和类型一致，可按语序调整占位符位置。
- 涉及单复数时用 `plurals` 和 `pluralStringResource`，英文提供 `one` 和 `other`。界面日期复用 `dateFormatter()`。
- 各语言共用布局，按可用空间和实际文字长度排版，避免按中文字符数固定控件宽度。
- 业务判断和持久化使用稳定的 ID 或枚举值，不依赖译文。切换语言可能重建 Activity，用 `rememberSaveable` 或 ViewModel 保留必要的输入和页面状态。
- 用户输入的中文内容通过 `ui/text/` 下的共享逻辑进行离线简繁转换，保留原有用词。编辑、持久化和备份始终使用原文。
- 简繁通搜独立于显示转换开关，支持简繁混合输入。标签筛选和关联使用原始 ID。
- 转换后重名的标签仅在首页筛选菜单及已选标签、标签管理页面及删除确认弹窗、纪念日编辑时的标签下拉菜单中附加原名。卡片和导出图片只显示转换后的标签名。
- 新增语言时同步更新 `AppLanguage` 和 `res/xml/locales_config.xml`，核对 `resource_locale`、日期格式及「历史上的今天」的数据源和语言回退规则。

## 数据与兼容性

- 日期用 `LocalDate`，按 `epochDay` 存储，按日历日期计算天数。每个纪念日最多关联一个标签，删除标签时保留纪念日。
- 卡片默认样式只影响新建的纪念日。分享页的临时调整不写回原记录。
- JSON 备份与 Room 数据库独立管理版本。读取备份时跳过未知字段，缺失的可选字段用默认值。恢复前先校验并请用户确认，再用数据库事务替换记录。
- 统计和清理缓存时，跳过使用中的临时文件、锁文件和符号链接，保留已保存的字体、图标、背景、设置和数据库。
- 清理背景和字体时，只删除应用生成且确认无引用的文件，读取失败就跳过。核对和删除全程与保存、备份、恢复共用 `dataMutex`。
- 仅当正式版本间的数据库结构变化时，在 `data/database/AnniversaryDatabase.kt` 递增版本号并编写、注册手动迁移。

## 构建与验证

使用 JDK 17 和 Android SDK Platform 35，兼容 Android 8.0（API 26）及以上。

```sh
./gradlew --console=plain :app:testDebugUnitTest
./gradlew --console=plain :app:assembleDebug
adb devices -l
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

- 每次成功构建新的调试 APK 后，覆盖安装到维护者连接的设备并报告结果。连接多台设备时，先确认目标，再用 `adb -s` 指定序列号。
- 真机验证覆盖改动的入口和结果。备份、恢复和删除用独立测试数据。清除应用数据、卸载应用或覆盖维护者现有记录前，先征得维护者同意。
- 界面或文案改动需在简体中文、繁体中文和英文下检查换行、截断和控件重叠。涉及数量时核对 0、1 和多项的显示。切换语言后检查页面状态，测试结束后恢复原语言设置。
- 涉及简繁转换时，检查双向转换、简繁混合输入、重名标签、编辑时的原文和图片导出结果，确认转换不会改写原始数据。
- 外观改动按需核对预览、保存和取消，测试后恢复临时设置。改动卡片绘制时，对照方块、详情、分享预览和导出图片。
- 验证名称时，给首页和已有快捷方式设置不同的测试名称，分别核对首页顶栏、详情、分享预览和导出图片。

## 发布

- 在 `app/build.gradle.kts` 更新 `versionName`，确保 `versionCode` 大于上一正式版。沿用原签名密钥，本地密钥库放在 Git 已忽略的 `hibihako-signing/` 下。
- 由维护者推送 `vX.Y.Z` 标签触发[发布工作流](.github/workflows/release-apk.yml)。
