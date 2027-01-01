# FuyaoUI 主题与组件

## 先核对接入状态

从当前工程的 Gradle 设置、依赖清单、主题提供器和实际页面调用确认使用的组件。区分独立库、同级源码联调和应用内实现。设计方案中的模块名、API 和 Maven 坐标只有在实际代码或消费构建确认后才能引用。不要依据方案自动新建仓库、升级依赖或发布制品。

优先复用真实公共组件。若多个应用遇到同类问题，检查公共层的职责再修改。宿主传递数据、文案和行为。组件负责视觉、焦点、布局和真实操作反馈。主题库不得依赖应用资源类、业务目的地枚举、ViewModel、特权服务或输入法服务。

<a id="app-shell"></a>
## 整应用接入与页面位置

- 新应用继承 `FuyaoActivity` 或可选的 `FuyaoGlassActivity`，返回 `AppSpec`。已有 Activity 可调用 `FuyaoApp`，已有导航栈内优先用 `FuyaoScreen`，通过 `SettingsPages.install` 注册公共设置，按当前条目调用 `rows(entry)`。局部接入用 `FuyaoStyleHost` 与 `FuyaoStylePreference`，保留原业务栈和配色。不要让应用重复写样式监听、导航宿主、设置列表或关于页。
- 独立设置用 `FuyaoSettings`。自定义根布局时调用 `Content()`、`Personalization()`、`Interaction()`、`Group()` 或 `Item()`。保持宿主的控制器、应用外观存储和提交事务。组件演示、对照和提醒预览不进入业务设置。把受多应用影响的修复落实到公共层和真实调用处。
- 业务页声明 `AppPage`、`PageBody`、`AppSection`、`AppRow`、`AppAction`。目录、分页、表单、空态、加载、错误和确认由库绘制。宿主负责合法值、权限、草稿和结果。专用视口用 `PageBody.Workspace`，局部缺少的控件用 `AppRow.Custom`，默认不参与采样。
- 单工作区使用顶栏设置入口，多个工作区把设置放在主导航末项。业务分组之后是个性化、交互与启动，最后是关于。个性化依次放界面语言、外观、设计风格、主题色。交互与启动提供动效、适用时的导航与玻璃调节、启动屏时长。关于读取真实应用图标、名称、版本、构建号和包名，按宿主提供的资料补充开发者、介绍、操作和许可与致谢。组件详情用 `PageBody.Form(compareStyles = true, details = …)`。样例按面板独立切换，选择器和实现信息沿用宿主风格。实现信息常显，设计目标跟随预览。演示启动时长用值和回调，不能写正式偏好。
- 主页面使用同一个 `HorizontalPager`，以稳定 ID 恢复落定页，导航点击、正文横滑和玻璃拖动共享页坐标。点按使用 `LocalTabAnimation`，滑动 540 ms、淡化 220 ms，拖动逐帧跟随。触觉随有效点按和实际跨格，选中语义等落定后更新。详情才进入返回栈，返回原 Tab 和滚动位置。多选、草稿确认及专用手势优先。嵌套筛选通过点按切换，不抢主页面横滑。检查快速反向、取消、RTL 和重建。
- 关于页采用 InstallerX-Revived dev 的 MD3 流动卡片、分段列表或 Miuix 动态背景、滚动淡出与原生偏好组。经典到初代 Material 使用对应的图标行和连续列表，Material 2 使用居中标识和原生列表。保留宿主真实资料，检查减少动效和低版本回退。
- 显示模式、主题色、色板、纯黑、动画、模糊、导航和风格遵循实际能力。普通、透明与玻璃使用一个选择入口。Miuix 使用页面 surface 和分组 surfaceContainer，外距 12 dp，分组标题和正文内距 16 dp。自有 Scaffold 缺少 Miuix 的弹层宿主时，用 `WindowDropdownPreference`，复核显示模式、筛选和风格均能打开并保存。
- 以 FuyaoUI 仓库的 `docs/AppDesign_ZH.md` 和 `catalog/src/main/kotlin/MainActivity.kt` 为接入样例。核对实际依赖提供的 API，避免把 Catalog 的组件演示、测试数据或预览操作放入普通应用。

<a id="integration-boundaries"></a>
## 合并设置与公共组件

- 新应用使用完整的 `ThemeCatalog()`，只用 `default` 选择启动风格。按年代在一个页面内列出全部 13 套。保留原始标识、草稿和宿主业务状态。导航图和分页状态独立于按主题替换的表面容器。跨 MD3、Miuix 和年代主题往返时，核对路由、滚动位置、草稿和返回目标。没有图案的 Holo 操作用可读文字，空操作列表不显示菜单。
- 界面语言用 `SettingsItem.Language` 或 `FuyaoAppLanguagePreference`，完整设置默认提供。只列宿主 `android:localeConfig` 声明的已交付语言。API 33 起使用 `LocaleManager.applicationLocales`。旧系统复用 `ing.fuyaoskyrocket.ui.LOCALES` 元数据和 `fuyaoLanguageContext()`。分包确保目标翻译可用。按本应用语言检查切换、重启和跟随系统，不修改系统、其他应用或输入方案。
- 宿主已有语言切换事务时，用 `Content { … }` 传入带回调的同一选择器。窗口退出后只提交一次，取消、重选和预览不写入。保留原语言标记，别名只用于展示。跟随系统及已选项应在首屏，数字地区不绘制旗帜。检查键盘焦点、日夜配色与长文本。
- 对照旧设置的存储键、读取方和生效范围。相同功能只留一个控件与提交路径，用旧值作迁移默认，不能在重组或预览时重写。应用主题与输入法皮肤分别标明作用对象。通过 `SettingsPages(motionOptions = …)` 把专用手势和动效放进同一页。关闭预测性返回不影响翻页或其他动效。
- 关于页由 FuyaoUI 统一展示应用信息、功能说明、使用说明及真实构建信息。宿主通过 `About.features` 和 `usage` 补充说明。产品版本与 APK 的完整 Build Number 由库统一展示。共享打包插件写入 versionName，versionCode 只用于安装顺序。构建信息还包括最低和目标 SDK、完整 Git 哈希和构建时间。`buildInfo` 只追加专用字段。逐包核对所属应用提交和构建时间，不用库提交或安装时间代替。`projectUrl`、`credits`、原生库、第三方库和声明进入同一可搜索的“许可与致谢”。保留原始归属和许可证，清除宿主已迁移的素材副本、废弃演示和调试流水账。
- FuyaoUI 的 docs/Integration_ZH.md 打包节与 catalog 是 Android 接入参考。debug 任务产出独立 .beta 包，名称加 Beta，构建号数字部分带 9。Beta 和正式版共用业务源码。Beta 保留可调试配置与 diagnostics 的 BETA 角标和异常报告。正式版关闭调试，禁止打入诊断组件。发布前核对两套证书、包名、应用名、ABI、内部版本码和构建号。本地默认打包签名 Beta（Gradle 的 debug 变体），仅按明确要求或正式发布流程构建 Release。Beta 推送由 CI 仅打签名 Beta，作为工作流产物保存，不创建 Release。禁止提供未签名变体。角标不能占位或拦截点击。调试报告在独立进程使用 FuyaoDialog，只含受限栈帧，显示后删除。禁止截屏，长文本可选择、滚动、复制，关闭操作始终可达。日志和固定预览不参与玻璃采样。
- 先核对宿主的数据、回调与专用渲染，再选择公共控件。参数和色值用 `FuyaoValueTable`、`FuyaoValueSheet`、`FuyaoColorSample`，表单用 `FuyaoFormField`。宿主只做取色、单位和业务校验，保留焦点、键盘类型和未提交值。跨应用复用时检查旧页面及导入是否仍有入口。
- 可选的 `alwave` 提供 `FuyaoALWave`、`ALWaveStyle` 和 `FuyaoALWaveSettings`。复用 AppleLikeWavesKotlin 的分析器、弹簧、Voice Glow 与原生 View。只保留一份算法和两份 MIT 声明。校验原始六组参考向量以及独立消费端。

<a id="material-settings"></a>
## Material 3 设置

- MD3 和 Expressive 设置使用 `surfaceContainer` 页面与 `surfaceBright` 分段行。外距和外角 16 dp，连接角 5 dp。分组标题沿图标起点对齐，前置图标 24 dp，装饰图标不重复朗读。主页面标题与操作同排，正文只消费一次实测内距。子页面标题随滚动平滑移动，同一文本保持字重与对齐。短窗、大字空间不足和减弱动效用紧凑栏。返回与箭头随 RTL 镜像。
- 在 `FuyaoSettingsGroup` 内，自定义行先用 `Modifier.FuyaoSettingsSurface()` 再加内距。内置设置行已处理背景。独立操作用 `FuyaoButton` 或 `FuyaoTonalButton`，文字按钮留给弹窗取消等轻量操作。检查行间衔接、禁用状态和大字号换行。
- 库提供内建图标。业务目录和设置行按稳定标识传 `materialIcon`。保留图标、正文、右侧控件的对齐，单选组允许无前置图标。开关拇指显示勾或叉，整行与滑块只提交一次。Miuix 用 `miuix-icons-symbol` 解析对应符号并放入原生前置槽。宿主专用矢量保留原图，实时预览优先。核对目录、筛选、多选、表单、设置和关于，年代控件保留其原生图标。
- 显示模式用真实亮暗色缩略图，自动模式同时展示两者。主题色提供 18 种手动色与实时图标。MD3 支持六位自定义颜色和三档对比度。十种色板按支持范围切换 2021、2025、2026 规范，逐项解释效果。受限时显示原因并保留原选择。动态配色关闭后恢复上次手选色。检查预览和生效的颜色一致，正文和说明对比度达标，深浅色切换与重启后再验。

## 工程入口与核验

- `core` 提供 `FuyaoStyle`、`ThemeCatalog`、`Appearance`、`navigationCapabilities` 和 `Activity.FuyaoSplashScreen()`。`ui` 将 `themes/`、`rendering/` 与 `navigation/src/` 编到同一个 AAR，组件入口位于 `ing.fuyaoskyrocket.ui.component`。可选折射独立编到 `liquidglass`。
- 核对 `ThemeCatalog.styles`、`FuyaoTheme` 分发和 `FuyaoAppearancePage` 的实际调用。`FuyaoAppearanceHost` 接收宿主存储，自行管理偏好的应用直接传 `Appearance`。保留原有业务配色时传 `materialColors`。对照预览独立持有外观，不写正式偏好。
- 检查编译和运行时解析的 Miuix 版本，保持 UI、图标、弹窗和偏好接口匹配。用真实页面切至 Miuix，复核冷启动、开关、弹层返回和再次切换。保留已安装应用，核对签名、版本码和 ABI 后再考虑覆盖。
- 新增主题或组件后核对 `registry/components.json`、`registry/showcases.json`、`tools/registry.py` 和 Catalog 样例。版本取自 `gradle/libs.versions.toml` 与各模块锁文件。只有主动检查升级才运行 `checkUpstream`。先预览 `updateUpstream` 的选版差异。变更后复核清单、依赖图、Release 缩减资源和独立消费结果。
- 接入源码由各应用主仓库维护。更新后在 `tools/consumers.py` 固定通过验证的应用提交，隔离联调直接使用该快照。ALWave 上游及音频来源独立固定。
- 安装包从应用主仓库构建。按 `output-metadata.json` 选变体和 ABI，核对包名、签名和版本码。隔离目录没有正式签名配置和主计数，禁止用它交付覆盖更新。若先前用过隔离包，凭可信构建记录核对已用序号，只向前接续，不能重置计数、强制降级或卸载清数据。

## 平级主题与存储

源码在 `themes/` 下直接放置 13 个同级实现。注册和用户可见的选择器采用同一份已装配目录，按下表排序。完整选择器按经典 Android、Holo、Material Design、Material 3、小米风格和 Mochi 风格加分组标题。所有选项同层直达，分组不进入标识或存储。共享绘制机制可以独立复用。普通页面通过皮肤渲染接口和能力选择表现。设置及预览选择器按稳定 ID 显示本地化简介，核对所有已交付语言的大字号换行。目录按单个条目 ID 恢复位置。验收一个登记项只归属一个展示页，双栏的输入、滚动和选择不串联。以 FuyaoStyle 名称为存储标识，同组相邻展示，保留原枚举顺序。

| 目录 | 稳定标识 | 选型与复核 |
|---|---|---|
| `eclair` | `ECLAIR` | Android 2.0，图文标签、橙色焦点、经典菜单、复选框与原始九宫格。 |
| `froyo` | `FROYO` | Android 2.2，独立下拉状态和横向进度帧，只共用已比对一致的经典资源。 |
| `gingerbread` | `GINGERBREAD` | Android 2.3，版本化资源映射和 Droid Sans。保留已选定的活动标签反馈。 |
| `honeycomb` | `HOLO_HONEYCOMB` | Android 3.0，SDK API 11 revision 2，独立平板度量、顶部标签和复选框。 |
| `icecreamsandwich` | `HOLO_ICS` | Android 4.0 Ice Cream Sandwich，亮暗原图、Holo Action Bar、上下文栏和文字开关。 |
| `kitkat` | `HOLO_KITKAT` | Android 4.4，独立 Roboto 和资源。灰阶强调与白色指示为项目适配，保留原文件。 |
| `lollipop` | `MATERIAL_LOLLIPOP` | Android 5.0，初代 Toolbar、层级阴影、水波纹、滑块和窗口。 |
| `material2` | `MATERIAL_ROUNDED` | Material 2，原生单选行、分级配色与弹层行为。 |
| `material3` | `MATERIAL_YOU` | 官方 Compose Material 3，原生颜色、字体、形状、动态取色及对应前景。 |
| `expressive` | `MATERIAL3_EXPRESSIVE` | 官方 Expressive 主题与 MotionScheme，核实实际可用的形变和导航组件。 |
| `miuix` | `MIUIX` | 参考 Keyboard 应用设置，使用原生 MiuixTheme、SmallTitle、Card 和 Preference。 |
| `miuixos4` | `MIUIX_OS4` | 与 Miuix 共用配色、分组和 Symbol。按 [OS4 规则](liquid-glass.md#miuix-os4) 核对悬浮导航、同窗弹层与旧系统回退。 |
| `mochi` | `MOCHI` | MochiHostTheme、MochiListSection、MochiListRow 和原生控件。核对 MaterialKolor 配色链接、长文本与单次提交，关闭玻璃后复测底栏与侧栏。 |

读取既有 `app_theme/style` 和 `last_variant.*` 时保留有效旧值及历史选择。缺失或未知值临时回退，初始化不改写原值。旧家族只为兼容使用。主题身份、深浅模式、字体和特效偏好互相独立。应用独立持久化，切换不触发另一个应用变化。

<a id="era-layout"></a>
## 年代页面验收

按年代核对操作位置、原版图标、列表组织、菜单和状态反馈。Android 5 和 9 按默认色与 18 组固定色阶核对栏位、深浅色对比及色块选中标记，保留其他主题的壁纸与色板偏好。Android 2.x 在标题下显示图文标签，批量操作置底。Honeycomb 使用复选框，ICS 与 KitKat 使用文字开关和上下文栏，KitKat 浅色正文保持暗色操作栏。Lollipop 使用 Toolbar 和水波纹列表。Material 2 保留连续设置行，Material You 使用分组卡片，Expressive 使用原生分段列表，Miuix 采用 SmallTitle、Card 和带文字槽的 BasicComponent，箭头使用 Symbol.Next。

<a id="system-font"></a>
## 系统字体切换

沿用宿主的外观存储。使用 `ThemeCatalog` 时核对 `system_font_for_retro`、`Appearance.systemFont` 与 `FuyaoTheme` 的数据流。切换后检查实际文字样式，不能只更新开关、预览或存储。开启时采用设备默认字族，关闭时按年代恢复 Droid Sans 或 Roboto。原版缺少中文字形时保留系统回退，技术参数保留等宽显示。

现代主题使用各自原生字体。支持年代主题的应用允许在现代主题下预设年代字体，并说明生效范围。用中英文、数字和不同字重对照，避免仅凭中文缺字回退判断切换无效。Catalog 未设置时展示年代原版字体，存量应用优先恢复已保存的选择。

## 组件适配方法

1. 从页面动作反推公共语义。例子是同一布尔设置在 Android 2.x 与 3.0 使用复选框，Holo 使用文字开关，Material 各代和 Miuix 调用相应原生控件。整行点击、键盘和读屏只提交一次。拖动时保持连续位置，取消回到已提交值。
2. 连续列表用原版选择器与分隔线。MD3 使用 MaterialTheme 对应角色和官方组件默认行为，避免无依据的全局字号、字重和固定栏高。Miuix 的分组以 Keyboard 的 12 dp 外距和原生 16 dp 行内距为参考，复核实际库版本，避免重复内缩。照片导入卡和 20 dp 版式只用于匹配的页面。
3. 先判断顶级导航和窗口布局，再选择对应年代的顶部标签、侧栏或底栏。[顶部渐进式模糊](android.md#top-edge) 随各视口的实际滚入位置变化，与[液态玻璃底栏](liquid-glass.md)分别判断。入口、列表、设置、媒体和编辑器的页面配方见 [Android 页面](android.md)。
4. 业务页面不得判断主题来复制两套控件树。现有主题选择器和主题演示页可以展示风格身份。内容、滚动、搜索、草稿、选择与提交状态保留在稳定宿主中，外观变化不得重建业务流程。
5. 旧系统先评估最低 SDK 和传递依赖，再决定视觉降级。Compose BOM、Kotlin、AGP、Activity 和编译平台分别核对。不要通过抬高产品最低 SDK 或忽略清单约束解决特效依赖问题。

## 年代资源迁移

- 核对版本标签或 SDK 修订、源路径、许可、原始与转换后摘要、目标限定符和实际消费控件。记录变换，保留字体与 XML 归属。按目标路径去重，区分源文件、导入产物和项目风格定制。
- 调整导入器与清单后再生成。使用各模块实际资源命名空间，资源 ID 按运行期解析。验证深浅模式、横竖屏、密度和宽窗，不把同名占位资源认作真实引用。
- 每个绘制位置独立持有 Drawable。按原始选择器顺序传递启用、按压、焦点、选中、勾选和窗口焦点。九宫格先读原生内距再计算正文和触控区域。滑块文字、轨道和拖动使用同一套测量边界。
- 保留原版字体与系统字体选择，验证中文缺字、字重和大字号。状态栏与窗口标题栏按并集合并，顶部和横向安全区由同一宿主消费。退场时释放动画和回调。
- 迁移先验证资源摘要、主题恢复、控件分发和 Release 最终引用，再替换消费端。没有实机证据时，将像素对照、厂商字体和触摸结果留给人工验收。
