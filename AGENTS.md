# Hibihako / 日々箱 维护约定

## 协作方式

- 按维护者确认的需求小步修改，尽量复用现有代码和资源。完成后说明实际改动、验证结果和待确认事项。
- Git 暂存、提交、推送、打标签和发布由维护者执行。拟提交信息时，核对上次提交以来的已暂存、未暂存和新增文件，用简洁的英文概括改动。
- README 的「功能」用短句概括用户能做什么，操作细节和维护约定留在相应文档或代码中。

## 项目结构

- 本项目是原生 Android 应用，使用 Kotlin、Jetpack Compose、Material 3、Room 和 DataStore。应用包名及命名空间为 `io.hibihako.app`，Kotlin 源文件在 `app/src/main/kotlin/app/`。
- `ui/` 包含首页、搜索框、标签管理、编辑、详情、分享、日期计算、历史上的今天和设置。用户界面文案放在 `app/src/main/res/values/strings.xml`。
- `data/AnniversaryDatabase.kt` 管理纪念日和标签，`data/AppPreferences.kt` 保存应用设置，`data/BackgroundPhotoStore.kt` 管理背景图片。
- `data/AppFonts.kt` 和 `data/AppIconStore.kt` 管理应用私有目录中的字体和图标，`data/AppShortcut.kt` 管理桌面快捷方式。
- Android SDK 和应用版本号在 `app/build.gradle.kts` 中配置。本地 SDK 路径使用 `local.properties`。

## 布局尺寸与间距

- 优先沿用 Material 3 默认尺寸。自定义尺寸、间距、圆角、描边、字号和比例按用途集中在 `ui/LayoutDimensions.kt`。组件根据实测文字和可用空间计算布局。界面尺寸用 dp，普通文字字号和行高用 sp，正方形纪念日卡片内的文字随卡片边长缩放。
- 按用途复用参数，能从已有尺寸推导的值直接计算。通用间距用 `spacingExtraSmall`、`spacingSmall`、`spacingMedium`、`spacingLarge`、`spacingExtraLarge`，依次为 4、8、12、16、24dp。`contentHorizontalPadding` 和 `cardGap` 参与首页列数计算，保持独立。

### 文字

- 输入框正文和日期计算的日期值统一用 `bodyLarge`。
- 条状卡片的名称和倒数数字用 `bodyLarge`，数字用 `SemiBold`，「今天」用 `titleMedium`。日期用 `bodySmall`，标签和倒数日辅助文字用 `labelMedium`。方块标题、日期的字号比例分别由条状名称和日期的字号按边长 180 换算。
- 单行选项和主题色号共用 `AutoSizeText`，从样式字号缩小至最小 9sp。日历整月统一缩放，正方形卡片沿用 Canvas 排版。

### 宽度

- 设置及其子页、历史上的今天、详情、修改外观和分享图片的主体左右各预留 `contentHorizontalPadding`（24dp）。用 `Modifier.contentWidth()` 撑满剩余宽度，最大为 `contentMaxWidth`（440dp），由父容器或 `wrapContentWidth()` 居中。新增纪念日和日期计算的抽屉最大宽度为主体上限加两侧页边距。
- 首页三种视图共用 `HomeLayout`，按可用宽度计算列数和 `sidePadding`，搜索框与列表左右对齐。条状和日历视图在能容纳两列各 `listCardMinWidth`（340dp）、一个 `cardGap`（12dp）及两侧页边距时切为双列。单列宽度上限为 `contentMaxWidth`，条状列表末行单张卡片靠左。
- 方块视图用两至四列。`HomeLayout` 用条状卡片的宽度下限和上限分别减去 `cardGap` 再除以二，得到计算列数用的最小边长和实际边长上限。两列和四列时，每两个方块与一张条状卡片对齐。按当前参数，宽度达到 564dp 时用三列，达到 740dp 时用四列，方块边长上限为 214dp。
- 首页顶栏和底栏背景铺满屏幕，操作区用 `homeBarWidth()` 居中，最大宽度为两张条状卡片加列间距（892dp）。其他页面共用 `ContentTopBar`，操作区居中，最大宽度为 `contentMaxWidth`，不额外添加正文的水平页边距。

### 高度

- 含文字的行优先随内容增高。设置控件行和日期计算组合框中的日期、方向行用 `OutlinedTextFieldDefaults.MinHeight` 作为最小高度。
- 条状纪念日两排文字的行高用 `eventLineHeightScale`，方块视图标题的最小高度用 `compactTitleHeightScale`，两者均为字号的 1.5 倍。条状卡片两排内容各自垂直居中，倒数日内部按文字基线对齐。数字图形和标签胶囊按对应行高预留最小空间，文字较高或换行时卡片随内容增高。
- 顶栏和日期滚轮每行共用 `titleControlHeight()`。取 `titleLarge` 设定行高与实测行高中的较大值，上下各加 `spacingExtraSmall`，总高度至少为 `controlHeight`（48dp）。首页底栏和更新弹窗按钮固定为 `controlHeight`。

### 圆角

- 固定圆角复用 `MaterialTheme.shapes`。用 `Surface` 做卡片时显式指定形状，描边和裁剪共用同一形状。
- 「关于」页底部提示用 `extraSmall`（4dp）。日历选中日期和日期滚轮选中区域用 `medium`（12dp）。
- 普通卡片和预览框用 `large`（16dp），包括首页纪念日、日历、历史事件、设置项、标签管理、日期计算输入框和结果框。详情页整张卡片用 `extraLarge`（28dp）。
- 弹窗沿用 Material 3 默认圆角（28dp），更新弹窗的边框用 `AlertDialogDefaults.shape`。胶囊按钮沿用组件默认形状，条状卡片的标签用 `CircleShape`，Canvas 绘制标签时以高度的一半为圆角半径。
- 应用内图标和导出的自定义图标用 `appIconCornerPercent`（边长的 25%）。正方形纪念日卡片中的数字圆角矩形用 `panelCornerFraction`（数字区高度的 14%）。

### 内边距

- 条状纪念日和历史事件卡片左右用 `spacingLarge`，上下用 `rowVerticalPadding`（10dp）。详情页底部三个操作按钮也复用该垂直内边距。
- 详情页备注输入框四周用 `spacingLarge`，空白时显示「输入备注」。
- 条状卡片的数字图形和标签胶囊上下共用 `badgeVerticalPadding`（0.5dp）。水平内边距按部件区分，数字图形用 `spacingMedium`，标签胶囊用 `spacingSmall`。

### 外边距与组件间距

- 相邻组件的间距优先由父容器用 `Arrangement.spacedBy()` 统一设置，避免两侧重复留白。首页和历史列表的卡片间距用 `cardGap`，设置、标签管理和表单的常规间距用 `spacingMedium`。
- 条状纪念日、历史事件和标签管理卡片内的两行信息，以及缓存管理分段按钮内的类别与大小之间，均用 `spacingExtraSmall`（4dp）。
- 固定留白放在滚动区域外。首页三种视图用 `Modifier.padding(top = cardGap)`，滚动时仍与顶栏或搜索框保持 12dp。搜索框只在顶部另留 `spacingSmall`。
- 随列表滚动的留白用 `contentPadding`。历史列表顶部用 `cardGap`，首页事件列表和历史列表底部用 `spacingExtraLarge`。
- 设置正文和标签管理列表上下用 `spacingLarge`。有固定底部操作栏时，`SettingsLayout` 取消正文底部留白，由操作栏上下各留 `spacingMedium`。系统栏和输入法占用的空间单独处理。

## 首页与设置

- 首页顶栏左侧显示应用图标和首页应用名称，右侧依次显示当前标签和查找。应用名称、当前标签和事件名称默认使用常规字重。
- 底栏等距排列新增纪念日、日期计算、切换视图、历史上的今天和设置。首次进入默认使用方块视图，之后沿用 DataStore 保存的选择。
- 条状和方块视图按日期降序排列。日历按月汇集不同年份的事件，色点对应事件原始年份。三种视图共用标签和查找条件。查找在顶栏下方展开，按名称实时筛选当前标签内的纪念日。切换标签时保留关键词，再次点击查找时收起搜索框并清除关键词。
- 日历高度由内容决定。窄屏上方显示日历，下方显示事件，能完整显示日历和第一条事件时固定日历，否则一起滚动。宽屏两栏等宽、顶部对齐，左侧日历与右侧事件列表独立滚动。
- 日期数字和今天的圆形背景随文字行高缩放，同一月份共用适合列宽的字号。每个日期的年份色点区固定预留两行，色点整体居中。超出容量时末位显示省略标记，年份图例和事件列表仍显示全部匹配项。
- 设置页一级项目的标题和选中值保持单行。右侧选中值超出可用宽度时自动横向滚动。

## 外观设置

- 「外观设置」从上到下依次为深色模式、主题取色、应用字体、首页应用名称、应用图标。
- 「深色模式」右侧显示当前选项，点击整行通过 `SettingsChoices` 弹出「跟随系统、浅色、深色」单选菜单。分段控件默认等宽。
- `ThemeColorScreen.kt` 用三段色带和示例事件实时预览自定义配色。色带依次展示 `primary`、`primaryContainer`、`secondaryContainer`，用各自对应的文字色显示实际色号，长按复制色号。点「保存」后生效。点「跟随系统壁纸」立即生效并返回，保留上次自定义色值。
- Android 12 及以上默认跟随壁纸，设置中显示「跟随系统壁纸」。`HibihakoTheme.kt` 在壁纸颜色变化和应用回到前台时刷新系统配色。旧版 Android 使用自定义色。
- 字体和图标支持预览、保存和恢复默认值。应用界面和导出图片共用字体与应用内图标。主字体支持 TTF、OTF，Android 10 及以上可指定后备字体。
- 「字体加粗」默认关闭，适用于系统字体和自定义字体。切换后先更新示例卡片，保存后全局生效。恢复系统默认字体时同时关闭加粗。
- Compose 和卡片绘制共用自定义字体的字重处理。Android 9 及以上在已加粗的基础上保留各级字重差异，Android 8 使用常规和粗体两档。
- 修改应用内图标不影响原启动图标。桌面快捷方式使用固定 ID `hibihako-home`。已有快捷方式时默认开启更新，避免重复创建。仅改名时保留图标，恢复默认图标时同步更新已有快捷方式并保留名称。
- 「首页应用名称」只影响首页顶栏。DataStore 用 `home_title` 保存自定义名称，留空保存时移除该项，恢复「日々箱」。

## 界面配色

配色集中在 `ui/HibihakoTheme.kt`，界面从 `MaterialTheme.colorScheme` 取色。普通弹窗、底部抽屉、下拉菜单、开关、输入框、实心按钮和亮度滑杆沿用 Material 3 默认样式。以下仅列自定义配色，描边默认宽 1dp。

### 1. primary

用于交互、选中状态和重点文字。

- 描边按钮共用 `primaryButtonBorder`，使用主色边框和文字，填充透明。
- 分段胶囊共用 `selectionSegmentColors`，外框和竖分隔线使用主色，未选中的分段透明。
- 选中的分段和日期滚轮选中区域使用主色填充，文字用 `onPrimary`。
- 设置项的选中值、历史事件年份和新版本号使用主色。

### 2. primaryContainer

用于纪念日数字和日期标记，文字用 `onPrimaryContainer`。

- 条状视图的倒数日箭头和「今天」胶囊，以及方块视图、详情页和分享图片中的数字图形，默认用此色填充，无边框。
- 日历的今天标记和日期计算结果框用此色填充，无边框。
- 日历年份色点以此色的色相为基准，按年份旋转黄金角生成。

### 3. secondaryContainer

自定义标签和日历选中日期用此色填充，无边框，文字用 `onSecondaryContainer`。

### 4. outline

设置页主题色圆点和 HEX 输入框内的颜色圆点统一用 `outline` 描边。

### 5. outlineVariant

用于卡片外框及分隔线，由 65% 不透明度的 `primary` 叠加在 `surface` 上生成。

- 纪念日卡片、日历、历史事件条目、标签管理条目、设置项、日期计算输入区域及更新弹窗使用此色描边，默认填充 `surface`。
- 「修改外观」和「分享图片」的预览框使用此色描边，内部展示纪念日实际背景。预览边框不写入导出图片。
- 同一卡片内的子项用分隔线区分，原则上不单独描边。

### 6. 中性色

页面、容器和普通文字使用独立的单色调色板，避免随主题取色偏色。

- 页面和顶栏用 `background`，底栏用 `surfaceContainer`。
- 卡片和纪念日默认背景用 `surface`，浅色模式取中性色板的 `surfaceContainerLowest`，深色模式用 `#171717`。
- 各视图、详情页、分享预览和导出图片共用 `anniversaryTagColors`。标签均为无边框实心胶囊，「无标签」用 `surfaceContainerHighest` 填充，文字用 `onSurfaceVariant`，不随纪念日背景变化。
- 纪念日使用自定义背景时，数字区域用 16% 不透明度的黑色或白色填充。
- 自定义控件禁用时，描边和选中分段的填充共用 `disabledButtonColor`（12% 的 `onSurface`），透明区域保持透明。文字和图标统一用 `disabledContentColor`（38% 的 `onSurface`），包括所有分段的文字、设置行标题、右侧值和箭头。
- 「关于」页底部提示的背景用 `inverseSurface`，文字用 `inverseOnSurface`。

### 7. error

用于删除操作的文字和图标，以及加载、保存等操作失败时的页面内提示。

## 纪念日外观与分享

- 新建纪念日时复制「详情页默认设置」中的数字图标、标签可见性和应用标识可见性。修改默认值不影响已有纪念日。
- 开启「展示应用图标与名称」时，详情页、分享预览和导出图片共用 `AnniversaryCardPreview.kt` 中的名称逻辑。优先读取桌面快捷方式名称，未创建或名称为空时显示「Hibihako」。过长的名称用省略号截断。
- 方块视图、详情页和分享图片共用 `AnniversaryCardLayout.kt` 和 `AnniversaryCardRenderer.kt`，按正方形边长排版。方块视图使用 `Compact`，沿用数字图标，始终显示标签，使用中性背景并隐藏应用标识。详情和分享使用 `Standard`，由 `CardMode` 按 `LayoutDimensions.kt` 中的边距、文字、标签、数字和数字区间距五个系数从 `Compact` 换算。
- 「修改外观」和「分享图片」的正方形预览图与下方设置卡片等宽，最大宽度为 `contentMaxWidth`。预览图、分辨率、错误提示和设置卡片之间用 `spacingMedium`。高度不足时正文一起滚动，底部操作按钮固定。
- 「从应用主题取色」显示并取用当前主题主色 `primary` 的实际色号，以和其他部件区别开来，保存后不随主题变化。「恢复默认背景」清除自定义背景，恢复随深浅模式变化的中性色。
- 分享页沿用当前纪念日的外观，临时调整仅用于本次分享或保存。导出边长取默认分辨率和背景有效裁剪边长中的较大值，预览边框不写入图片。

## 数据和功能约定

- 日期使用 `LocalDate`，按 `epochDay` 存储。倒数天数按日历日期计算。新增和编辑纪念日的表单直接显示 `DateWheels`，日期计算通过 `DateField` 打开弹窗，三者共用 `DateSelectionDialog.kt` 中的日期滚轮。滚轮停稳后才能保存或确认。
- 每个纪念日最多关联一个标签。`tagId` 为 `null` 时归入「无标签」，删除自定义标签后保留关联的纪念日。「全部」和「无标签」是内置筛选项。
- JSON 备份包含纪念日、标签、详情样式和背景图片，备份格式版本与 Room 数据库版本独立管理。读取时跳过未知字段，缺失的可选字段使用默认值。恢复需先校验并显示确认，再通过数据库事务替换记录。
- 「历史上的今天」按日期和 API 来源缓存，当天请求成功后优先读取该来源的缓存。可在设置中切换百度百科、Wikimedia REST API 和小小 API。
- 「缓存管理」分为「分享图片」「历史上的今天」「其他缓存」。字体预览和备份恢复临时文件计入「其他缓存」。`data/AppCache.kt` 在启动时仅清理分享图片和这两类遗留文件。统计和清理时跳过使用中的临时文件、锁文件和符号链接，保留已保存的字体、图标、背景、设置和数据库。
- 启动时另行核对数据库中的背景图片引用和 DataStore 中的主字体、后备字体，只删除应用生成且已无引用的文件。读取失败时跳过对应清理。核对和删除全程与保存、备份、恢复共用 `dataMutex`。
- 启动时默认在后台检查一次 GitHub 最新公开 Release，按 `versionName` 比较版本。自动检查仅在首页提示未忽略的新版，失败时保持静默。「关于」里的手动检查不受自动检查开关和忽略记录影响。
- 两种检查共用新版弹窗和最新发布页链接。手动检查发现新版时只显示等宽的「取消」「去下载」，其他结果用 `Surface` 在「关于」页底部居中显示，宽度随文字调整，最大为 `contentMaxWidth`。提示上滑淡入后停留 2 秒，再下滑淡出。

## 构建和验证

使用 JDK 17 和 Android SDK Platform 35。应用支持 Android 8.0（API 26）及以上。

```sh
./gradlew --console=plain :app:assembleDebug
adb devices -l
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

- 每次成功构建新的调试 APK 后，把它覆盖安装到维护者连接的手机，并告知安装结果。连接多部设备时，确认目标设备后使用 `adb -s` 指定序列号。
- 真机验证应覆盖本次改动的入口和结果。备份、恢复和删除操作用独立测试数据验证。涉及清除应用数据、卸载应用或覆盖维护者的现有记录时，先征得维护者同意。
- 验证外观时，按改动范围核对预览、保存和取消的效果。测试后恢复临时切换的设置。涉及卡片绘制时，对照方块视图、详情页、分享预览和导出图片。
- 验证名称显示时，给首页和已有快捷方式设置不同的测试名称，分别核对首页顶栏、详情页、分享预览及导出图片。

## 数据库版本和发布

- Room 已关闭 schema 快照导出。正式版本之间的数据库结构发生变化时，在 `data/AnniversaryDatabase.kt` 中递增数据库版本，编写并注册手动迁移。结构未变时沿用现有数据库版本。
- 发布前更新 `versionName`，并确保 `versionCode` 大于上一个正式版本。为包含发布工作流的版本提交打上 `vX.Y.Z` 标签并推送，GitHub Actions 会自动从该标签构建、签名并发布含 `Hibihako.apk` 的 Release。[发布工作流](.github/workflows/release-apk.yml)
- 本地发布密钥库放在 Git 已忽略的 `hibihako-signing/` 下。GitHub Actions 的签名配置使用 `ANDROID_KEYSTORE_BASE64` 和 `ANDROID_KEYSTORE_PASSWORD` 两个仓库 Secrets，密钥库包含一把签名密钥，密钥密码与密钥库密码相同。后续发布沿用同一签名密钥。
