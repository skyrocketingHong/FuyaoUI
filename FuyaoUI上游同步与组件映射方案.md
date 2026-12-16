# FuyaoUI 依赖按需更新与组件映射方案

2026 年 12 月 14 日　|　设计基线，实施入口见[依赖更新](docs/Integration_ZH.md#updates)　|　[原设计与实施方案](FuyaoUI设计与实施方案.md) · [上游版本快照](docs/上游版本快照.md) · [组件映射表](docs/组件映射.csv)

**需要升级时，一次检查新版，按组件组选择更新。** 开发者可以先查看版本差异、受影响的主题和应用，再决定更新范围。日常构建沿用已验证的固定版本，不额外查询上游最新版。

本方案补充原方案的依赖管理、组件分发和 Catalog 设计。保留官方 MD3、以 Keyboard 为基准的 miuix、7 套年代资源、Material 2、Expressive 以及独立的液态玻璃底栏。当前工程已提供注册表、按需查询、隔离更新、回退和四端联调脚本。制品仅在本地生成。

## 一、当前差异与优先级

四个应用的主模块及主要构建工具共查到 **81 个不同坐标**。按“应用 × 坐标”分别计算，共 116 项。52 项与上游稳定版相同，58 项存在更新的稳定候选，3 项已位于更高的预览线，还有 3 项在现用坐标下只查到预览版。BOM 管理项使用 POM 约束值。实际生效版本需在实施时从各构建变体的解析结果确认。

| 组件组 | 当前声明或约束 | 本次核对的上游版本 | 首次处理建议 |
|---|---|---|---|
| Compose BOM | Color、Photos、Locale 为 2026.06.01，Keyboard 为 2026.12.00 | 稳定版 2026.12.00 | 在 Catalog 和四端消费样例验证同一 BOM。UI、Foundation、动画和图形按 BOM 协同处理。 |
| Material 3 | Color、Photos 由 BOM 约束为 1.4.0，Locale 显式指定 1.5.0-alpha27，Keyboard 由 BOM 约束为 1.5.0 | 稳定版 1.5.0，预览版 1.6.0-alpha02 | 先查 Expressive、搜索栏、开关拖动和导航接口。稳定版覆盖现用能力后再撤销 Locale 的显式覆盖。 |
| miuix | Locale 为 0.9.3，Keyboard 为 0.9.5-rc06 | UI 稳定版 0.9.4，预览版 0.9.5-rc06 | 分别跟踪 UI、Preference、Icons、Material、Shader、Blur 和 Glass。保留 Keyboard 已用的 RC 能力，单独验证 Locale 的图标和着色器迁移。 |
| AndroidLiquidGlass 相关依赖 | Photos 使用 Backdrop 1.0.6 和 Shapes 1.2.0 | Backdrop 2.0.2、Shapes 1.2.1 | Backdrop 跨主版本，独立验证采样、折射、坐标和图层释放。对照 Locale 的拖动与退场行为。 |
| Activity、导航与窗口 | Activity Compose 1.11.0 或 1.13.0，Navigation Compose 2.9.8，Window 1.3.0 或 1.5.1 | 1.13.0、2.10.2、1.5.1 | 覆盖返回、弹窗、分页、横屏和铰链，验证新旧 Activity 宿主差异。 |
| 工具链 | AGP 9.2.1 或 9.5.3，Kotlin 2.4.10 或 2.4.21 | AGP 9.5.3、Kotlin 2.5.0 | 单独验证 Gradle、JDK、Kotlin、Compose 编译器、KSP、Room 和编译平台的兼容组合。 |

**不能给整个 miuix 家族机械填入同一个最新版。** 本次查询中，旧 `miuix-icons-android` 的预览线止于 0.9.5-rc02，`miuix-shader-android` 稳定线为 0.9.4，而 `miuix-icons-symbol-android`、`miuix-material-android` 和 `miuix-glass-android` 只查到预览版本。新版模块的迁移涉及导入路径、可用符号和平台要求。检查应落实到每个坐标及源码使用点。

## 二、按需检查和更新依赖

### 2.1 开发者如何更新

Gradle 工具窗口和命令行共用 `checkUpstream`、`updateUpstream` 与 `rollbackUpstream`。更新默认只预览差异。开发者主动运行时才检查新版，无需常驻服务或定时任务。

| 任务 | 操作 | 结果 |
|---|---|---|
| 检查更新 `checkUpstream` | 默认检查全部已登记依赖，也可指定一个组件组 | 只读查询 Google Maven、Maven Central 和指定的 JitPack 坐标。列出当前解析值、稳定版、预览版、受影响的组件与应用，不改构建文件。 |
| 应用更新 `updateUpstream` | 选择检查结果中的组件组和目标版本，可一次选择多组 | 预览关联变更，按选择更新版本目录、BOM 约束和锁文件，运行受影响的检查并汇总差异。不自动提交或发布。 |

例如，只想更新 miuix 时，选择 miuix 组即可看到 UI、Preference、图标和特效模块的兼容组合。若某个模块需要更换坐标或提高最低 SDK，单独列出原因与受影响的应用。其他无关组件组保持原版本。

默认推荐兼容的稳定版。已使用预览版的模块同时列出后续预览版和稳定版，避免误降级。历史 Android 资源固定原始来源、SDK 修订和摘要，常规依赖更新不替换年代资源。

查询失败时显示上次成功检查时间和失败原因，现有构建不受影响。应用更新前保存本次变更基线，核验制品摘要、解析图、公开接口、最低 SDK 和受影响的 Release 构建。验证失败时可只撤回本次依赖改动，保留开发者原有修改。正式构建使用已验证的固定版本。

### 2.2 实施时的单一来源

1. **版本。** 以 FuyaoUI 的 Gradle Version Catalog 管理直接版本和别名。Compose 使用官方 BOM，确需单独覆盖的库同时记录原因、移除条件和负责人。为实际解析的依赖建立校验与锁定记录。应用版本、构建号和协议版本独立管理。
2. **映射。** [组件注册表](registry/components.json) 保存语义标识、用途、宿主线索、主题映射、入口和验收条件。[生成工具](tools/registry.py) 核对 Kotlin 符号并关联依赖别名，生成 Catalog 索引、CSV 与双语组件文档。界面代码、版本号和文字说明各有明确来源，避免并行维护多套清单。
3. **更新。** 两个任务共用一份组件组定义。检查结果关联组件注册表，应用更新时复核所选版本和本地基线，避免把过期结果写入已变动的工程。
4. **消费。** 用 Gradle 依赖报告核对每个应用实际选择的版本与原因，覆盖同级源码联调和独立制品消费。报告里的宿主业务依赖只跟踪归属，禁止把 Room、Shizuku、媒体编解码等无关依赖带进公共 UI 库。

本次快照的覆盖范围见[核对口径](docs/上游版本快照.md)。正式实施还应纳入其余插件、Gradle Wrapper、测试和示例模块、传递依赖、内部模块、字体与原生制品。内部模块按仓库提交或已发布的制品版本追踪。移植代码按来源提交、应用补丁与许可追踪。无法识别来源的条目进入待核对列表，不能记为已同步。

## 三、全组件映射方式

[组件映射表](docs/组件映射.csv) 以 UTF-8 CSV 保存，包含 **103 类组件及行为、11 套主题、1,133 个目标对应项**。每行包含分类、语义标识、用途、四个应用的现有线索、11 个平级主题列和验收要点。语义标识可以对应公共函数、资源约定或宿主接入流程。

| 分类 | 数量 | 代表内容 |
|---|---:|---|
| 主题 | 7 | 启动屏、主题容器、偏好、切换、系统栏 |
| 基础 | 7 | 文字、图标、表面、卡片、分隔、状态、徽标 |
| 操作 | 10 | 主次按钮、图标操作、工具栏、悬浮操作 |
| 输入 | 10 | 输入框、搜索、开关、选择、数值、筛选 |
| 页面 | 15 | 页面骨架、滚动、顶部渐进式模糊、分栏、列表、排序、刷新、固定预览 |
| 导航 | 10 | 标题栏、搜索模式、多选、底栏、侧栏、标签、分页、返回 |
| 玻璃 | 4 | 液态底栏、安全背景、占位避让、手势 |
| 设置 | 14 | 分类、分组、设置行、选择、说明、关于、许可、外观 |
| 弹层 | 5 | 通用对话框、确认、底部面板、菜单、提示 |
| 反馈 | 8 | 消息、进度、加载、空态、错误、触觉和动画 |

**如何读表。** 四个“现有线索”列来自本地 Kotlin 源码中的声明、调用和状态符号，便于定位，未命中标为“·”。同名符号仍需结合包名、签名和实际调用链复核。主题列记录目标实现，有原生能力时给出原生组件或已有实现名，需要组合时说明适配方式，无对应形态时写出等价操作，仅装饰效果可以明确关闭。所有列均为设计映射，不能据此推断各应用已实现或通过运行验收。

### 3.1 以行为为准建立对应

| 语义 | 年代主题 | 官方 MD3 | Keyboard 风格 miuix | 必须一致的行为 |
|---|---|---|---|---|
| [启动屏](FuyaoUI设计与实施方案.md#splash-screen) | 系统启动窗口 | 系统启动窗口 | 系统启动窗口 | 按系统版本选择兼容路径，直接交接目标首帧，保留入口参数 |
| 布尔设置 | Android 2.x 和 3.0 用复选框，Holo 用文字开关，5.0 用初代滑块 | Switch 与设置行 | SwitchPreference | 整行只有一个无障碍入口，拖动取消不写入，释放最多提交一次 |
| 刷新列表 | 显式刷新动作 | PullToRefreshBox | PullToRefresh | 同一刷新回调，保留搜索和草稿，提供非手势入口 |
| 单选设置 | 原版选择对话框 | 单选面板 | 原生下拉选择 | 保留当前值，关闭后恢复焦点 |
| 主导航 | 顶部标签，Material 2 使用底栏或侧栏 | NavigationBar 或 NavigationRail | 原生底栏或侧栏 | 主页面平级，点击和横滑共用分页状态，详情返回原页 |
| 关于 | 各年代图标行和列表 | 流动卡片和分段列表 | 动态背景和原生偏好组 | 设置末项进入，读取宿主资料，开源许可可达 |
| [顶部渐进式模糊](FuyaoUI设计与实施方案.md#top-edge) | 沿用原生栏位，不补分割线 | MD3 与 Expressive 仅模糊滚入的正文 | 优先使用顶栏原生渐进模糊，固定标签下方按需复用渐进采样 | 下沿连续淡至清晰，回顶归零，固定前景不模糊，效果不可用时不加硬分割 |
| 液态玻璃 | 顶部标签不创建底栏，Material 2 使用普通底栏 | 可选公共液态底栏 | 可选同一公共液态底栏 | 禁止采样 HDR 原图，能力不足时回退，保留用户选择 |

### 3.2 从上游变化定位到应用

从“上游坐标 → 受影响渲染器 → 语义标识 → 应用入口 → 验收用例”建立双向索引。公共组件不得导入业务页面。组件的主题选择、类型适配、样例和测试共用稳定标识。图标、字符串和导航目的地由应用传入。

| 上游或资源来源 | 重点映射 | 优先消费端与验证 |
|---|---|---|
| Android SplashScreen 与已接入的 `androidx.core:core-splashscreen` | `FuyaoSplashScreen`、日夜资源和启动后主题 | 四端检查启动窗口与业务首帧。接入时核对依赖版本及最低 SDK，保留现有版本快照的统计口径 |
| AndroidX Compose UI、Foundation、Material 与 Material 3 | 文字、形状、按钮、输入、开关、表面、反馈和窗口 | 四端。核查 BOM 约束、原生 API、焦点与中文大字号 |
| Activity、Lifecycle、Navigation、Window、Adaptive | 页面宿主、返回、分栏、分页、详情和弹层 | 四端。核查重复导航、输入与草稿、折叠屏和状态恢复 |
| miuix UI、Preference、Icons 与 Icons Symbol | 设置分组、行、选择器、图标、菜单 | Keyboard 和 Locale。核查符号导入、主题颜色和控制器行为 |
| Compose Graphics 与 miuix Blur | `FuyaoScrollEdge`、固定顶栏、标签与预览下方的独立滚动区 | Photos 核对分层模糊与透明遮罩，Keyboard 核对原生渐进模糊。关掉玻璃底栏后顶部仍能独立工作 |
| miuix Blur、Shader、Material、Glass 与 Kyant Backdrop、Shapes | 导航指示器、玻璃底栏、安全背景、占位和手势 | Locale 与 Photos 验证底栏，Keyboard 验证玻璃顶栏及独立输入法边界 |
| InstallerX-Revived dev | 玻璃、设置图标、分段行、色板、关于页和返回动效 | 固定修订见 [NOTICE](NOTICE)。核对触边调用次序、开关单次提交、规范回退和手势取消 |
| LibChecker | 模糊、搜索反馈、折叠和底栏拖动 | 检查触觉去重、中途反向、减少动效与实际选中状态 |
| Material Color Utilities | 主题色种子、调色板、对比度 | Photos。沿用用户配色，主题变化不修改导出卡片 |
| AOSP 标签、SDK 修订与字体清单 | 年代控件、选择器、原生边界、窗口与字体 | Locale 和 Catalog。逐文件核验来源与摘要，区分原版和项目定制 |

**例子。** Photos 的 Backdrop 由 1.0.6 升至 2.0.2 时，先核对背景登记、坐标变换、图层释放和着色器接口。用四条玻璃映射测试普通栏与玻璃栏切换、分页与非分页、退出时保留采样、采样撤销和 HDR 隔离。若消费端要求提高最低 API，保留原可用组合，并将新路径隔离到满足要求的实现。Color 与 Photos 的 API 26 基础包必须继续可安装。

## 四、同类项目调研与设计取舍

| 参考实现 | 借鉴内容 | FuyaoUI 的采用方式 |
|---|---|---|
| [Google Now in Android 的 Button.kt](https://github.com/android/nowinandroid/blob/main/core/designsystem/src/main/kotlin/com/google/samples/apps/nowinandroid/core/designsystem/component/Button.kt) 和 [版本目录](https://github.com/android/nowinandroid/blob/main/gradle/libs.versions.toml) | 语义按钮、文字与前置图标插槽，集中依赖别名 | 对外提供常用操作入口和必要插槽。简单布局直接使用 Compose，避免逐个复制所有上游参数。 |
| [AndroidX Material 3 Catalog](https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/integration-tests/material3-catalog/src/main/java/androidx/compose/material3/catalog/library/model/Components.kt) | 组件身份、规范、文档、源码、示例和预览关联 | 让每条映射直接打开样例与来源，提供原生、组合、替代、关闭及待验证状态。 |
| [Calf](https://github.com/MohamedRejeb/Calf) 与 [Compose Unstyled](https://github.com/composablehorizons/compose-unstyled) | 同一语义适配不同外观，分离交互与绘制 | 宿主保留业务状态，主题持有真实控件。仅在平台未提供等价行为时共用手势和无障碍机制。 |
| [miuix](https://github.com/compose-miuix-ui/miuix) | UI、Preference、图标和材质可独立组织 | 基础控件与高版本特效分离，按真实模块核对版本和最低 API。 |
| [AndroidLiquidGlass 的 LiquidBottomTabs](https://github.com/Kyant0/AndroidLiquidGlass/blob/kmp/app/src/commonMain/kotlin/com/kyant/backdrop/catalog/components/LiquidBottomTabs.kt) | 连续拖动、指示器位置、交互高光和 RTL | 以现有 Locale 导航状态为主，合入 Photos 显式安全采样机制，保留原生降级与唯一语义层。 |
| [Airbnb Showkase](https://github.com/airbnb/Showkase) | 组件、颜色、文字样例的分组发现 | Catalog 先使用现有注册表生成索引，再根据维护成本决定是否引入代码生成依赖。 |
| [Renovate Gradle 管理器](https://github.com/renovatebot/renovate/blob/main/lib/modules/manager/gradle/readme.md) | 解析 Gradle 声明，联动锁文件和依赖验证 | 按依赖族提议变更，在受控 CI 验证解析结果，不直接改动四个应用的生产版本。 |

以上为结构与交互参考，未引入这些项目的新依赖。实际迁入代码时记录固定提交、文件和许可证。

**Catalog 的建议布局。** 手机使用“组件列表 → 组件详情”，详情顶部保留主题选择和状态切换，正文展示真实控件，下方提供来源、版本和验收条件。宽屏允许左右各选一套主题，共用同一份样例数据和状态。搜索支持中文用途、稳定标识、现有入口和上游坐标。可以直接筛选“本次上游变化影响的组件”“缺少等价操作”和“未通过验收”。不把 11 套控件同时挤进一页。

## 五、落地顺序与判定标准

| 阶段 | 产出 | 验收条件 |
|---|---|---|
| 1. 核准基线 | 全模块依赖解析图、来源表、应用入口和例外清单 | 声明值、BOM 约束、最终解析值能分别追溯。对重名、别名、重载和变体做符号级复核。 |
| 2. 建立注册表 | 11 个平级主题、组件映射、Catalog 样例和自动检查 | 语义标识唯一。每个组件与主题均有明确呈现方式和用例。新增公共入口未登记、映射悬空或必需操作无替代时检查失败。 |
| 3. 验证共享模板 | 先做设置页、搜索列表和液态玻璃底栏三个样例。设置页和搜索列表覆盖顶部渐进式模糊 | 同一数据可切换 11 套主题。检查初始、滚入、中途停住、反向回顶和透明回退，另测宽窗、读屏、键盘与减少动效。 |
| 4. 演练按需更新 | 分别演练只读检查、单组选版、BOM 升级、跨主版本、断网和回退 | 检查不改工程，更新范围与选择一致，失败可恢复。普通构建不触发新版查询。 |
| 5. 分仓接入 | Locale、Photos、Color、Keyboard 的独立消费验证 | 每个应用单独完成目标构建和业务回归。运行效果由人工验收，确认后再替换原有路径。 |

正式实施时同步更新项目内 [fuyao-app-ui](skills/fuyao-app-ui/SKILL.md) 的组件选择、版本核对和新增控件流程。技能引用注册表及版本来源，避免固化会过期的“最新版本”数字。
