# FuyaoUI 设计与实施方案

2026 年 12 月 14 日　|　Android · Kotlin · Jetpack Compose　|　设计基线，实施状态见[接入与验收](docs/Integration_ZH.md)

**四个应用共用一套组件接口，11 套主题在工程、组件目录和用户选择器中平级。液态玻璃底栏由 FuyaoUI 统一维护，应用决定页面、导航目标和可采样内容。** 先用 FuyaoLocale 验证 11 套主题与旧偏好兼容性，再用 Fuyao Photos 验证 HDR 隔离和底栏交互。库和消费端均通过验收后，才清理原实现。

[主题与资源](#themes) · [组件与工程](#architecture) · [启动屏](#splash-screen) · [顶部渐进式模糊](#top-edge) · [液态玻璃底栏](#dock) · [应用迁移](#migration) · [验收与回退](#acceptance) · [配套 Skill](skills/fuyao-app-ui/SKILL.md)

<a id="themes"></a>
## 一、主题目录和原版细节

### 1.1 统一入口

在“外观”中提供“设计风格”“显示模式”“字体”和“视觉效果”。“设计风格”直接列出全部已接入的主题，每项可预览、单选并立即生效。按 Android 版本升序排列，miuix 单列在末尾，所有项处于同一层。列表可用非交互分隔标题帮助浏览，选择任一主题都不经过二级家族菜单。Catalog 使用同样的排序和名称。

设计风格、深浅模式和特效分别保存。应用继续使用自己的偏好存储，切换风格只改变当前应用。可用的颜色、字体、模糊和玻璃选项由所选主题及设备能力决定。暂时不可用时保留原选择，返回支持的环境后恢复。

### 1.2 十一个平级主题

下表的目录名是建议的源码路径，稳定标识来自 FuyaoLocale。Android 版本用于说明设计来源，不约束应用的最低系统版本。

| 设计风格 | 平级目录 | 保留的稳定标识 | 重点保留与优化 |
|---|---|---|---|
| Android 2.0 Eclair | `themes/eclair` | `ECLAIR` | 立体按钮、Droid Sans、上图下文的 TabWidget、橙色焦点、底部批量操作。按九宫格内容区校准菜单与按钮内距。 |
| Android 2.2 Froyo | `themes/froyo` | `FROYO` | 保留独立下拉按钮状态和横向进度帧。只共用经过原版比对的相同资源，检查禁用与聚焦分支。 |
| Android 2.3 Gingerbread | `themes/gingerbread` | `GINGERBREAD` | 逐项核对版本资源映射、字体、输入框和列表选择器。保留项目指定的橙色活动标签反馈。 |
| Android 3.0 Honeycomb | `themes/honeycomb` | `HOLO_HONEYCOMB` | 以官方 SDK 3.0 revision 2 为依据，独立维护平板尺寸、标题栏、分类和窗口。布尔设置沿用复选框。 |
| Android 4.0 Ice Cream Sandwich | `themes/icecreamsandwich` | `HOLO_ICS` | 分开维护 Holo Light 与 Dark。保留蓝色指示、Action Bar、上下文操作栏及本地化文字开关。测量与绘制共用轨道和滑块边界。 |
| Android 4.4 KitKat | `themes/kitkat` | `HOLO_KITKAT` | 保留 4.4 独立资源、Roboto、白色指示和灰阶强调。项目定制只在绘制时生效，保留原始位图。 |
| Android 5.0 Material Design | `themes/lollipop` | `MATERIAL_LOLLIPOP` | 依据 5.0.0_r1 核对 Toolbar、小圆角、层级阴影、切换控件和水波纹的进入、释放及取消。 |
| Android 9 Material Design 2 | `themes/material2` | `MATERIAL_ROUNDED` | 使用 Compose Material 2 的控件、形状和弹层。关闭过程保留窗口，重开时取消过期回调。 |
| Android 12 Material You | `themes/material3` | `MATERIAL_YOU` | 以 Google 官方 Material 3 的颜色、字体、形状、控件和自适应导航为准。Android 12 以下提供静态配色。 |
| Android 16 Material 3 Expressive | `themes/expressive` | `MATERIAL3_EXPRESSIVE` | 使用官方 Expressive 主题、MotionScheme 和可用的形变、加载与导航组件。单独验证其依赖及动效降级。 |
| miuix | `themes/miuix` | `MIUIX` | 以 Fuyao Keyboard 设置页为基准，使用原生标题栏、SmallTitle、Card、Preference、连续圆角及滚动回弹。 |

旧安装继续读取 `app_theme/style`。保留 `last_variant.*` 的读写兼容性，现有 Froyo 或 KitKat 用户升级后仍看到原选择。家族只用于旧数据兼容和内部实现复用。检测到未知标识或当前安装缺少对应实现时，以应用默认主题临时显示，未经用户重新选择不覆盖原值。

### 1.3 原始资源和代码基线

本地 FuyaoLocale 的七套年代主题共用绘制、交互与窗口机制。按 Git 跟踪的资源文件名前缀统计，共 2,682 个相关文件。六个相关源码目录合计 73 个 Kotlin 文件，另有公共组件分发代码。下表记录迁移前可重复核对的基线。

| 资源 | 原版基线 | 现有文件 | 已按清单核对 SHA-256 |
|---|---|---:|---:|
| Eclair | `android-2.0_r1` | 218 | 218 |
| Froyo | `android-2.2_r1` | 18 | 18 |
| Gingerbread | `android-2.3.7_r1` | 319 | 319 |
| Honeycomb | SDK Platform API 11 revision 2 | 347 | 347 |
| Ice Cream Sandwich | `android-4.0.4_r2.1` | 507 | 482 |
| KitKat | `android-4.4_r1` | 683 | 683 |
| Lollipop | `android-5.0.0_r1` | 589 | 588 |
| 初代 Material 项目配色 | `material_classic_profile.xml` | 1 | 0 |
| **合计** | | **2,682** | **2,655** |

已核对的 2,655 个文件均与清单一致。其余 27 个文件包括 25 个 Holo 适配文件、`lollipop_theme.xml` 和项目配色。迁移时分别记录原始输入、转换规则、输出摘要和许可。Holo 的 XML 改写清单有 21 项，其中 2 项与文件清单重叠，应按目标路径去重。原版资源与项目适配分别标注，避免把自行生成的摘要当作上游出处。

资源导入工具应接受目标模块和资源根目录，取消对 `app/src/main/res` 的固定依赖。各主题使用独立资源前缀和库内 `R`，按实际密度、方向、夜间模式和宽度限定符解析。九宫格保留边缘与透明区，控件按原生内距布局。资源别名用运行期读取，避免编译期把资源桩值内联为 0。保留 AOSP、SDK、字体及第三方来源声明。

<a id="architecture"></a>
## 二、组件职责与工程结构

### 2.1 目录和依赖

`FuyaoUI` 作为独立 Android 组件库设计。以下是职责划分。实际 Gradle 模块为 `core`、`ui`、`liquidglass` 和 `catalog`。主题平级指源码位置、注册和选择方式一致。Gradle 模块按依赖和发布边界拆分，无须为每套主题重复一份构建逻辑。

```text
FuyaoUI/
├── core/                    主题标识、能力、语义角色、布局与交互契约
├── ui/                      应用调用的公共组件与页面模板
├── themes/
│   ├── eclair/
│   ├── froyo/
│   ├── gingerbread/
│   ├── honeycomb/
│   ├── icecreamsandwich/
│   ├── kitkat/
│   ├── lollipop/
│   ├── material2/
│   ├── material3/
│   ├── expressive/
│   └── miuix/
├── rendering/               Drawable、九宫格、窗口、字体和共用测量机制
├── navigation/              顶部标签、普通底栏、侧栏、可见性和尺寸回传
│   └── liquidglass/         可选液态玻璃渲染、采样和手势
├── catalog/                 可交互的组件展示与验收应用
├── tools/                   资源导入、完整性和组件边界检查
├── skills/fuyao-app-ui/     跨项目开发技能
└── docs/                    接入、来源、设计及验收记录
```

```mermaid
flowchart TB
    App["四个应用的页面、状态与导航"] --> UI["FuyaoUI 公共组件"]
    UI --> Theme["当前主题及原生控件"]
    UI --> Nav["导航布局与底栏占位"]
    Theme --> Render["共用测量、绘制与资源解析"]
    Nav --> Normal["顶部标签、普通底栏或侧栏"]
    Nav --> Glass["可选液态玻璃底栏"]
    Safe["应用登记的安全背景层"] --> Glass
```

`core` 定义数据与行为，主题实现依赖它。`ui` 通过应用已装配的主题调用组件，业务层只传数据、操作和内容槽。`rendering` 提供共用绘制能力，不包含页面名称、应用偏好和主题选择逻辑。Eclair、Froyo、Gingerbread 可以共用选择器绘制，Honeycomb、Ice Cream Sandwich、KitKat 可以共用布局测量，仍由各自主题指定实际资源和尺寸。

### 2.2 统一调用方式

实际符号和组合行为见[组件索引](docs/Components_ZH.md)。公共组件按真实使用场景提取，普通 Compose 布局直接使用平台能力。

| 公共入口 | 应用提供 | FuyaoUI 负责 |
|---|---|---|
| `FuyaoSplashScreen` | 启动 Activity、应用图标、日夜底色与启动后主题 | 统一系统启动屏配置和首帧交接规则 |
| `FuyaoTheme` | 稳定主题标识、显示模式、字体与动效偏好 | 选择实现、提供颜色和文字角色，处理能力回退 |
| `FuyaoScaffold` | 页面标题、返回、搜索、多选、操作与正文 | 适配当前主题的栏位、边界、宽窄布局和安全区 |
| `FuyaoScrollEdge` | 顶部覆盖范围、实际滚入距离和可采样的滚动正文 | 顶部渐进式模糊、清晰前景和无硬分割的透明回退 |
| `FuyaoSettingsGroup`、`FuyaoSwitchPreference` | 文案、当前值、可用性、变更回调 | 分组、整行操作、复选框或开关、唯一读屏入口 |
| `FuyaoDialog`、`FuyaoChoicePreference` | 选项、当前值、确认与取消 | 主题原生弹层、焦点恢复、关闭时序 |
| `FuyaoNavigationHost` | 稳定目的地、选中项、导航请求、可选分页进度 | 顶部标签、底栏或侧栏，指示器、触控与占位 |
| `FuyaoLiquidGlassBar` | 由导航宿主传入的项目、能力、背景图层和交互状态 | 折射、指示器、拖动预览、降级和无障碍 |

例如，同一个“启用动画”设置在 Android 2.x 和 Honeycomb 中显示复选框，在 Holo 中显示原版文字开关，在 Lollipop 中使用初代滑块，在 MD3 和 miuix 中使用各自的原生控件。宿主始终只提供一个布尔值和一次提交回调。禁用、取消和拖动中途均不写入。

### 2.3 迁移时同步修正的细节

1. **解除业务耦合。** 把 Locale 的四个导航目的地、选中数量、设置语言动作和双击回顶逻辑改为参数或回调。字体与动效偏好由宿主注入。组件库不得访问应用的 ViewModel、数据库或权限服务。
2. **恢复真实控件状态。** 现有年代控件默认窗口始终聚焦。改为跟随窗口真实焦点，验证弹窗、分屏、失焦、键盘导航与重新聚焦。保留原版选择器顺序和禁用语义。
3. **处理大字号和窗口变化。** Holo 标题栏和标签以原版高度为下限，按真实文字测量增高。长标签允许滚动并使选中项可见。顶部合并状态栏与桌面窗口标题栏，横向保护刘海，避免重复内缩。
4. **管理资源和动画生命周期。** 每个控件独立持有可变 Drawable，主题或配置变化后重新解析受影响的资源。卸载时清理回调和帧任务。关闭动画时保留进度、选中态和操作结果。

<a id="top-edge"></a>
### 2.4 顶部渐进式模糊

正文向上滚入标题栏或状态栏下方时，越靠近顶部越模糊，向下逐渐恢复清晰。顶栏下沿与正文自然衔接，不出现横线、硬阴影、突变色带或矩形裁切边。尚无内容滚入时不显示模糊，停在列表中段时保持当前效果，滚回起点时完全消失。标题、图标、搜索框和固定标签始终清晰。

| 场景 | 处理方式 |
|---|---|
| 无固定顶栏的滚动页面 | 以状态栏和桌面窗口标题栏的实际并集确定保护区，保留首项自然留白，不添加空顶栏。 |
| 固定或可折叠顶栏 | 以当前实测下沿确定保护区，滚动视口延伸至栏后，正文只避让一次。栏高、字号及窗口变化时同步更新。 |
| 照片或键盘预览固定在上方 | 以预览下方的列表为独立视口，只模糊滑入固定操作栏或标签下方的正文。预览、取色器和原生 HDR 图层不参与采样。 |
| 双栏、详情与弹窗 | 各滚动区域独立计算，左栏滚动不改变右栏。弹窗不采样其背后的主窗口。 |

**视觉过渡。** 同时控制滚入过程和空间分布。内容越过初始留白后，按实际滚入距离连续增强，反向滚动直接跟手。沿高度方向，模糊强度从顶部向正文平滑降至零，下沿与原始画面连续。遮罩只改变模糊层的覆盖强度，不绘制白色、黑色或主题色渐变。采样范围需覆盖模糊核的外沿，避免在可见过渡带内提前裁断。

**实现与回退。** MD3 和 Expressive 参考 Photos 的分层模糊与透明遮罩，miuix 优先复用 Keyboard 的原生渐进效果。每个边缘只有一个绘制入口。顶部效果独立于液态玻璃底栏，关闭底栏不影响顶部。年代主题及 Material 2 保留各自的原生栏位，不额外绘制分隔。设备能力不足、效果关闭或无安全采样源时透明回退，不用实色条或阴影代替。滚动期间不改变正文布局和输入命中区。

<a id="splash-screen"></a>
### 2.5 启动屏（Splash Screen）

四个应用共用一套启动规则，各自展示应用图标与日夜模式对应的纯色背景。启动屏由 Android 启动窗口呈现，首帧直接进入实际目标页。11 套主题共用这一流程，主题差异从应用首帧开始体现。沿用系统退出动效，不增加固定停留时间、宣传文字、进度条或第二层 Compose 启动画面。

**接入方式。** 以 [Android 官方启动屏迁移指南](https://developer.android.com/develop/ui/views/launch/splash-screen/migrate) 为依据。Android 12 及以上使用系统 SplashScreen，Android 8 至 11 通过 AndroidX Core SplashScreen 兼容，旧系统使用静态图标。宿主在清单中为实际入口配置启动主题，指定图标、背景和 `postSplashScreenTheme`，在 `super.onCreate()` 前调用 `installSplashScreen()`。保留原有 Activity 和返回栈，不新增跳转页。

**首帧交接。** 启动窗口使用系统能直接读取的日夜资源。进入应用后恢复已保存的外观，协调窗口底色、系统栏图标和首屏背景，避免闪白、闪黑或内容跳位。首帧可绘制即退出。网络、授权、文件导入、词库部署和模型加载由目标页展示进度、错误与重试。热启动、主题切换和配置重建不主动重播启动屏。

| 应用 | 接入与验收重点 |
|---|---|
| Fuyao Color | `MainActivity` 直接进入取色工作区，保留空态的相册和相机入口，不等待选图。 |
| Fuyao Locale | 复用现有 `windowSplashScreenBackground` 配色。由快捷磁贴打开时保留目标应用，避免先闪现首页或重复请求授权。 |
| Fuyao Photos | 桌面启动与外部分享共用 `MainActivity`。保留原始 Intent 和 URI 访问权限，冷启动与 `onNewIntent` 各自只处理一次新请求。 |
| Fuyao Keyboard | 桌面入口和系统输入法设置入口保持分离。首次配置与引导在业务页完成，进入 `SetupActivity` 时不额外展示品牌页。唤起输入法服务不展示应用启动屏。 |

<a id="dock"></a>
## 三、液态玻璃底栏纳入 FuyaoUI

### 3.1 直接调用原版底栏

液态玻璃是底部导航的一种可选呈现方式。11 套设计风格之外不再增加“液态玻璃主题”。应用只接入一个导航宿主，不另外放置第二条底栏。

| 现有来源 | 移入 FuyaoUI 的能力 | 留在应用的职责 |
|---|---|---|
| Locale 的 `AppChromeHost`、`BottomDockFormState`、`AppEffectCapabilities` | 底栏可见性、进入退出、形态切换、能力判断、尺寸回传 | 当前路由、多选是否占用底部、偏好持久化 |
| Locale 的 `LiquidGlassNavigationBar` 与 `DampedDragAnimation`、`InteractiveHighlight`、`Lens`、`InnerShadow`、`Vibrancy`、`CombinedBackdrop` | 胶囊、指示器、折射、高光、指针阻尼、分页联动、键盘和读屏 | 目的地、实际跳转、双击回顶回调、页面滚动状态 |
| Photos 的 `NavigationBackdrop`、`GlassNavigationSurface`、`LiquidBottomTabs` | 安全采样源登记与撤销、背景顺序、无分页导航、字号和宽度适配 | 识别 HDR 视口、全屏预览、未保存编辑、真实导出和保存状态 |

FuyaoUI 直接调用 Photos 的 `LiquidBottomTabs` 和 `LiquidBottomTab`，原组件负责底栏形状、折射、高光、拖动和选中反馈。Kyant 发布的 Backdrop 制品不含示例底栏，故按 [NOTICE](NOTICE) 固定原组件源码和依赖。Locale 保留自己的原有调用。共享层只协调导航状态、布局、登记图层和回退。原生 miuix 顶栏与输入法系统窗口仍各自维护。

### 3.2 决定显示哪种导航

按下表顺序判断。布局、特效设置页和实际绘制读取同一份能力结果，避免出现开关可用但底栏无法渲染的情况。

| 条件 | 实际呈现 | 行为 |
|---|---|---|
| 页面没有顶级导航，或进入详情、全屏、多选接管底部 | 不显示主底栏 | 立即撤销交互，退场完成后清除采样与占位 |
| 当前主题采用顶部标签 | 对应年代的原生顶部标签 | 不建立底栏采样层，底栏占位为零 |
| 宽窗采用侧边导航 | 当前主题的原生侧栏 | 侧栏不加液态玻璃，保留当前目的地 |
| Material 2 或主题未声明玻璃能力 | 普通导航 | 延续 Locale 对 Material 2 的现有策略 |
| MD3、Expressive 或 miuix 允许玻璃，但用户关闭、字号过大、宽度不足、设备不支持或安全背景不可用 | 当前主题的普通底栏 | 保留用户偏好和当前选中项。若仅折射不可用，普通模糊按独立能力决定 |
| 支持玻璃的紧凑顶级页，用户开启，能力与布局均满足 | 液态玻璃底栏 | 按真实导航状态选择，允许触控、键盘和读屏操作 |

“液态玻璃底栏”和“背景模糊”独立保存。关闭独立模糊时仍可使用受支持的折射。玻璃效果首次验证采用 API 33 及以上、RenderEffect 和运行时着色器可用的保守条件。字号缩放 1.4 是 Photos 的现有参考点，最终以当前标签实际测量、最小触控区和可读性决定回退。

### 3.3 状态、几何与交互

**导航由应用提交。** 每个目的地提供稳定标识、标签、图标与可用状态。已确认的路由决定选中语义。分页应用可额外提供连续页坐标，非分页应用只需提供当前项。拖动只改变预览，松手后最多发出一次有效请求。手势取消、目的地被移除或宿主拒绝跳转时回到实际选中项。转场期间的请求由宿主按已有生命周期策略处理。

**底栏只测量一次。** 保留一个内容树和一个覆盖层。初始视觉基准为 64 dp 胶囊和 4 dp 指示器内缩。圆角按胶囊实际高度的一半计算，内层按实际内缩同步收敛。宽度按可用区域、字号和标签数量测量。触控目标以 48 dp 为下限。实测底栏高度、底部间隔和系统避让由同一个宿主计算，列表末项、Snackbar、悬浮按钮和编辑器读取相应占位。已包含导航栏安全区的高度不再重复相加。

**退出与重入。** 普通栏切玻璃栏时，旧栏退出前保持原形态和采样。退出开始即撤销触控、键盘焦点和读屏入口。快速反向时从当前显示位置继续，只接收最后一个有效目标。拖动按实际布局方向计算，RTL 只镜像一次。减少动态效果时关闭额外弹性、倾斜高光和形变，保留即时选中反馈。

**背景只采集明确登记的安全图层。** Photos 的原生 HDR 照片、视频、相机及导出画布不参与采样。仅允许登记普通界面和 SDR 背景，按层级绘制，离开页面及时移除。底栏不采样自身，绘制副本没有点击、拖动、焦点或语义。弹窗、菜单和独立窗口不沿用主窗口的背景。底栏不得改变导出像素或文件内容。

### 3.4 兼容性与依赖隔离

Color 与 Photos 目前的最低系统为 API 26，Locale 为 API 33，Keyboard 为 API 37。四个应用均保持现有最低系统。MD3 采用官方依赖，miuix 优先验证 Keyboard 当前使用的 `0.9.5-rc06`。该版本的 UI 与 Preference AAR 最低 API 为 24，编译要求为 API 37、次版本 2。Glass AAR 传递依赖最低 API 33 的 Blur。提升编译平台和提高最低安装版本是两项独立决定。

基础导航不得传递引入 API 33 专用库。先验证可供 API 26 应用链接的绘制路径，将受限平台调用放入有版本保护的实现。若所选依赖要求最低 API 33，只让满足条件的消费端引用它。Color 与 Photos 继续提供基础导航，Photos 在共享实现通过同等能力验收前保留现有安全路径。禁止仅靠运行时判断绕过清单合并限制。未达到兼容目标的实现不作为正式替代。

<a id="migration"></a>
## 四、四个应用的接入方案

四个应用都支持在官方 MD3 和 Keyboard 风格的 miuix 之间切换。完整目录提供 11 套平级实现，Catalog 与 Locale 作为全量验收入口。其他应用先验证全量试构建的包体、依赖和可达页面，正式打包范围按实测结果决定。选择器仅展示当前构建确实可用的主题。

| 应用 | 入口与迁移重点 | 必须保留 |
|---|---|---|
| Fuyao Locale | 原“设置 > 外观”直接展示平级主题。首先验证所有旧标识、顶部标签与玻璃底栏 | 原主题和偏好、唯一导航栈、语言草稿、特权服务及当前滚动位置 |
| Fuyao Photos | Android 端现有主题页增加风格选择，迁移五项主导航、设置分组、媒体工作区外围控件 | HDR 直接显示、照片卡片和元数据草稿、色彩及导出结果、现有主题色设置。Apple 端保持独立 |
| Fuyao Color | 从现有操作菜单进入外观设置，先迁移工具栏、结果面板、信息弹层及关于页 | 图片边缘取色、放大镜、广色域、横屏和折叠屏布局。单工作区不增加无用途的主底栏 |
| Fuyao Keyboard | 在应用设置中提供“界面风格”，与“键盘外观”分开。先接引导、设置和管理页 | 输入服务、皮肤、候选栏、语音和触觉设置。输入法系统底栏不接入应用导航组件 |

新安装建议 Color、Photos 和 Locale 默认使用 MD3，Keyboard 默认使用 miuix。存量安装优先恢复已选主题及配色。切换时保留搜索、选择、焦点、滚动和未提交编辑，不重复请求权限，不重新部署输入方案。

### 4.1 仓库与版本

建议建立独立 FuyaoUI 仓库，开发时允许 Gradle 同级源码联调，正式消费使用固定版本的 Maven 制品。未提供可独立取得的制品或等价的可复现源码来源前，保留应用现有构建路径。联调覆盖、干净检出和正式构建应分别验证，不使用机器绝对路径、动态版本或隐式本地缓存。

Locale、Color 和 Photos 的根许可证为 AGPL 系列，Keyboard 为 LGPL 系列。迁入前按文件核对著作权、上游声明和授权范围，保留各自 NOTICE、字体及资源许可。新库的最终许可和制品发布渠道单独确定。组件库版本与应用营销版本、构建号、主题存储标识分别管理。

### 4.2 实施顺序

| 阶段 | 工作范围 | 进入下一阶段的依据 |
|---|---|---|
| P0 | 固定四个应用基线，整理来源、许可、构建兼容性与 27 个待补记录 | 新库可独立构建，来源表可追溯，低版本客户端可消费基础模块 |
| P1 | 建立平级主题目录、主题解析、公共外观入口和 Catalog，接入系统启动屏 | Catalog 启动后直接进入首帧，11 个唯一标识及排序通过检查，旧偏好可恢复，未知值不被覆盖 |
| P2 | 移植七套年代资源、Drawable 和窗口机制，逐个完善控件 | 资源差异逐项可解释，明暗模式、字体、焦点、弹窗与大字号有可复查样例 |
| P3 | 接入 Material 2、官方 MD3、Expressive 与 Keyboard 风格的 miuix | 同一份设置、列表和详情样例可切换主题，控件保持原生行为 |
| P4 | 统一顶部渐进式模糊、底栏、分页预览、背景登记及能力回退 | Catalog 覆盖滚动列表、固定预览、双栏、分页与非分页，验证各导航形态下顶部独立生效 |
| P5 | 依次接入 Locale、Photos、Color、Keyboard，逐一核对启动主题与入口 | 每个应用分别通过构建、启动入口与业务回归，保留可回退版本后再接下一个 |
| P6 | 收敛重复实现、核对文档和 Skill、验证独立消费 | 公开接口与示例一致，独立检出可复现，保留来源和验收记录 |

<a id="acceptance"></a>
## 五、验收与回退

### 5.1 Catalog 和消费端验收

Catalog 应使用真实公共组件展示同一组页面，覆盖入口、长列表、设置、搜索、多选、输入、弹窗、空态、加载、错误和保存。允许两套主题并排比较。默认预览只读取当前主题，预览窗口不写入应用的正式偏好。

| 验收对象 | 自动或静态验证 | 人工验收 |
|---|---|---|
| 启动屏 | 核对各变体合并清单、启动图标与日夜资源、安装顺序、启动后主题和 Intent 分发 | 在 API 26、30、31 及较新系统中按各应用最低版本测试冷、温、热启动。检查图标裁切、重复展示、闪色、错误落页和加载失败时的重试入口 |
| 主题与资源 | 校验 11 个标识、旧值恢复、分支覆盖、资源摘要与 Release 裁剪后引用 | 对照原版资料检查字体、图标、九宫格、弹窗、明暗和按压状态 |
| 布局与交互 | 检查安全区、单次提交、RTL、焦点、动效关闭与手势取消 | 手机竖横屏、分屏、折叠屏、桌面窗口、大字号、键盘和读屏 |
| 顶部渐进式模糊 | 检查滚入起点和过渡下沿强度为零、反向滚动连续、无双重采样或重复内缩 | 浅深色下用高对比文字缓慢滚入、快速回顶。无横线、色带、跳变和残影，固定控件清晰可用 |
| 底栏 | 检查快速切换、入退场、无障碍节点唯一性、点击与拖动命中、禁用状态和占位 | 检查底栏不闪跳、末项可达、手势可反向、低端设备正确回退 |
| 媒体隔离 | 核对采样来源和释放路径，同一输入与导出参数下比较结果 | HDR 照片、动态照片、全屏预览、切图和退出时无重复画面 |
| 应用迁移 | 受影响模块定向测试、Release 构建、依赖树、最低 SDK、干净检出 | 主题切换与重启恢复，草稿不丢失，不意外触发业务写入 |
| 成本与发布 | 同设备条件、同 ABI、同构建类型对比包体、启动、滚动和内存 | 根据实际增量确定各应用打包范围，未测项单列 |

每个消费端保留上一份可构建版本、偏好兼容读写和既有业务数据。出现启动异常、资源缺失、编辑状态丢失、重复导航或 HDR 污染时，停止后续接入，回退受影响的库依赖或导航适配。回退不清空用户数据，不改写历史发布版本。

### 5.2 开发技能和证据

项目内的 [fuyao-app-ui](skills/fuyao-app-ui/SKILL.md) 记录各平台的设计判断。[Android 主题规则](skills/fuyao-app-ui/references/fuyaoui.md) 说明 11 套主题的组件差异，[液态玻璃底栏](skills/fuyao-app-ui/references/liquid-glass.md) 记录实际接入和检查顺序。公共组件每次变更时同步核实技能中的名称、适用范围、样例和验收状态。

| 核对来源 | 本地提交 | 复查入口 |
|---|---|---|
| [FuyaoLocale](https://github.com/skyrocketingHong/FuyaoLocale) | `0073d28` | `docs/android-themes/`、`docs/holo-ics/`、`tools/import_android_theme.py`、`ui/designsystem/` |
| [FuyaoPhotos](https://github.com/skyrocketingHong/FuyaoPhotos) | `5b4733e` | Android 的 `ui/components/NavigationBackdrop.kt`、`GlassNavigationSurface.kt`、`liquid/` 和 `ui/EditorScreen.kt` |
| [FuyaoColorPicker](https://github.com/skyrocketingHong/FuyaoColorPicker) | `da57177` | `FuyaoColorTheme.kt`、`ui/screen/ColorPickerScreen.kt` |
| [FuyaoKeyboard](https://github.com/skyrocketingHong/FuyaoKeyboard) | `5b001bff` | `ui/compose/FuyaoKeyboardTheme.kt`、`SettingsScaffold.kt`、`ui/main/MainFragment.kt` |
| [Material 3](https://developer.android.com/develop/ui/compose/designsystems/material3) 与 [miuix](https://github.com/compose-miuix-ui/miuix) | 以消费端实际解析版本为准 | 官方设计规范、发布版本源码、AAR 清单与编译平台声明 |

以上提交为方案制定时的来源。当前联调以 [tools/consumers.py](tools/consumers.py) 固定的版本为准。库、Catalog 和四端试构建均有独立入口。正式迁移与旧实现清理须等待设备验收。
