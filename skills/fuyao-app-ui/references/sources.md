# 来源、适用范围与更新

<a id="android-reference-apps"></a>
## Android 参考应用

2027 年 1 月 1 日核对 [InstallerX-Revived main](https://github.com/wxxsfxyzm/InstallerX-Revived/tree/261655663bee06422e8b4281a10e2496b2f87a5e)。Miuix OS4 参考 `ui-miuix` 的主题控制器、悬浮底栏与下拉选择，以及 `app` 的 `MiuixSettingsPage`、`InstallerMiuixComponents`、`InstallerMiuixDialogs`。上游快照对应 miuix rc08，FuyaoUI 使用已锁定的 rc06，适配宽度上限并保留宿主采样边界。

2026 年 12 月 15 日核对下列固定版本。行为验收见[触觉与动效](motion.md#android-feedback)和[MD3 设置](fuyaoui.md#material-settings)。项目内的 `NOTICE` 记录适配来源与许可。

- [InstallerX-Revived dev](https://github.com/wxxsfxyzm/InstallerX-Revived/tree/f1750a1cc1381dfa7b94af03fd746a097564227b) 的 `MiuixThemeSettingsPage`、`MiuixAdaptiveComponents` 用于确认滚动修饰符次序。MD3 的 `ThemeSettingsPage`、`BaseWidget`、`SwitchWidget`、`SegmentedColumn` 和 `ColorSwatch` 用于核对图标、分组、开关、色板和展开动效。`ScaleNavTransition.kt` 和 `NavTransitionGeometry.kt` 用于核对缩放手势、圆角与释放转场。返回动画适配 AndroidX NavHost。miuix 的触边实现以实际解析到的 `ScrollEndHaptic.kt` 为准。
- [Nagram 启动主题](https://github.com/NextAlone/Nagram/blob/dev/TMessagesProj/src/main/res/values-v31/styles.xml) 和 [动态图标](https://github.com/NextAlone/Nagram/blob/dev/TMessagesProj/src/main/res/drawable/ic_nagram_animated.xml) 供启动窗口与缓动参考。使用宿主自己的前景图和系统退出回调。
- [Nagram dev](https://github.com/NextAlone/Nagram/tree/70d10087e76351371bb50fb1c7b4a080562b1049) 的 `ViewPagerFixed` 和 `CubicBezierInterpolator` 提供手动切页时长与缓动。拖动交由原生分页器，取消不确认。
- [FlClash pre](https://github.com/concord-net/FlClash/tree/8cd5c451af22fc4293e435b0b262262211f93486) 的 `theme.dart`、`theme_preview.dart` 用于明暗分屏和配色预览。[Prism 导航](https://github.com/chen08209/prism_ui/blob/be311026e8951345a39a9152559aa924fd9dc021/lib/navigation_dock.dart) 提供释放速度预测、圆形按钮和宽幅预设的参考，`motion.dart` 提供分页淡换时长。长按外观沿用 InstallerX-Revived dev。
- [LibChecker](https://github.com/LibChecker/LibChecker/tree/7fac009f96677b9e91588f7fbfad583ccbce3f21) 的 `FloatingNavigationBar`、`ListSearchDelegate`、`PreferenceItemView`、`ThemeTransitionController` 和 `BlurCoordinatorLayout` 分别提供拖动、空搜索结果、折叠与主题切换的参考。`ProgressiveBlurEffect.kt` 提供渐进模糊层。FuyaoUI 在状态栏上沿保留强模糊样本，禁止采集整窗图像。
- [FuyaoLocale](https://github.com/skyrocketingHong/FuyaoLocale/tree/d0131de63b573cdfca9f6a005fb36079742be432) 的 `AppLanguagePreference`、`SystemLocale` 和 `LocaleBadge` 用于应用语言选择及地区标记。仅提取当前应用需要的能力，保留 AGPL-3.0-only 声明。
- [AppleLikeWavesKotlin](https://github.com/skyrocketingHong/AppleLikeWavesKotlin/tree/b86fbe352684f90484d842d272a73d78c0f9739c) 是可选音频模块的 Kotlin 源码。通过 `tools/alwave.py` 校验固定快照，保留 apple-like-waves 和 Voice Glow 两份 MIT 声明。Catalog 音频示例的来源见 `catalog/src/main/assets/alwave/NOTICE.txt`。

## Android 多主题补充核对

2026 年 12 月 14 日补充核对 FuyaoLocale、FuyaoPhotos、FuyaoKeyboard 和 FuyaoColorPicker。见 [Android 主题与组件](fuyaoui.md) 和 [来源数据](corpus.json) 的 android_review 字段。记录工作副本中的局部源码检查，未执行应用构建或设备验收。11 个平级主题、公共顶部滚动边缘和液态玻璃底栏是 FuyaoUI 的设计目标，实际接入情况以消费端为准。

[顶部渐进式模糊](android.md#top-edge) 的滚入阈值与分层遮罩取自 Photos 的 FuyaoScrollEdge 和 PageGeometry。可折叠顶栏、固定预览与滚动层分离参考 Keyboard 的 SettingsScaffold 与 KeyboardSettingsFragment。两个项目的具体参数分别保留，不共用固定高度。

## FuyaoPhotos 初始快照

- 蒸馏时间：2026-10-19，Asia/Shanghai。
- 原项目：`skyrocketingHong/FuyaoPhotos`。
- 核对时 HEAD：`f6289cf928fd2cce829b5ace403691cdc796264d`。
- 以下样本路径均以 FuyaoPhotos 仓库根目录为基准。
- 设计约定还包括本机 Git 忽略的 AGENTS 和 docs；不能只凭公开提交重建全部依据。来源是工作副本快照，不宣称所有材料都属于上述提交。
- 本轮重新通读完整页面与共享调用链，并复核标题、任务卡、原生分组和任务阶段；没有启动 App、截图或运行设备。原项目唯一已有改动为 Apple project.pbxproj，未参与设计蒸馏，也未被本轮修改。

来源仓库只用于复核，技能可独立使用。分发或迁移时保留本目录即可使用规范；需要核对最新实现时再寻找实际仓库路径。不要扫描私人照片、样本、签名配置或凭据来补充 UI 语料。

## 语料元数据

下表相当于 UI 语料的 `_meta`：每项带编号、平台、类型、文件和提炼主题；六层分类见 design-dna.md。符号用于精确检索，避免依赖会随源文件变动的旧行号。机器快照 [corpus.json](corpus.json) 记录这些文件的 SHA-256，用于识别来源漂移，哈希只证明文件一致，不证明视觉质量。

路径相对于上面的原项目根目录。前表保留首次蒸馏的来源索引；本轮完整通读与局部调用链范围以 corpus.json 的 review_pass 和 read_scope 为准。文件存在、来源哈希和静态通读都不计作运行验收。

| ID | 平台和类型 | 文件及入口 | 提炼主题 |
| --- | --- | --- | --- |
| D01 | 共用，显式约定 | `docs/design/UI_RULES_ZH.md` | 内容边界、15 项页面规则、固定与滚动模式、后续订正 |
| D02 | 共用，结构对照 | `docs/design/PHONE_PAD_ZH.md` | Phone 与 Pad 的空间关系及平台映射；原型不作运行证据 |
| D03 | 共用，维护索引 | `docs/design/UI_MAPPING_ZH.md` | 从页面职责定位平台组件 |
| D04 | 共用，最新项目约定 | `AGENTS.md` | 统一几何、原生字体、草稿、媒体专用范围 |
| D05 | Apple，最新平台约定 | `apple/AGENTS.md` | 控件、材质、字体、确认和部署范围 |
| A01 | Apple，token | `apple/Sources/DesignSystem/DesignConstants.swift`，Spacing、FontSize | 间距词汇与语义 text style；旧通用常量不等于全局硬约束 |
| A02 | Apple，页面原语 | `apple/Sources/App/PhotoPageStyle.swift`，PhotoPageIntro、photoPageForm | 唯一介绍标题、辅助字号重排、原生 Form |
| A03 | Apple，信息行 | `apple/Sources/Features/PhotoMap/Views/PhotoLibrary/PhotoInformationRow.swift` | 完整值、文本选择、水平与垂直切换 |
| A04 | Apple，几何策略 | `apple/Sources/Features/PhotoInfo/Rendering/PhotoPreviewMetrics.swift` | 主体优先、480/64/8 与检查器范围 |
| A05 | Apple，环境隔离 | `apple/Sources/DesignSystem/NativePresentationDefaults.swift` | 弹层恢复字体、控件和 tint 默认值 |
| A06 | Apple，图标操作 | `apple/Sources/DesignSystem/Components/PhotoActionStyle.swift` | 移动端玻璃、macOS bordered、命中和反馈外边距 |
| A07 | Apple，连续输入 | `apple/Sources/DesignSystem/Components/PhotoContinuousSlider.swift` | 原生连续拖动、参考刻度与 RTL |
| A08 | Apple，稳定编辑器 | `apple/Sources/Features/PhotoInfo/Views/CardAdjustmentPanel.swift` | 稳定选择拥有者、短窗菜单、固定输入槽 |
| A09 | Apple，真实进度 | `apple/Sources/DesignSystem/Components/SaveProgressLabel.swift` | 同按钮槽位、真实计数、减少动态效果与读屏 |
| A10 | Apple，桌面结构 | `apple/Sources/App/DesktopWorkspaceView.swift` | 原生分栏、工具栏、布局分支之外的状态 |
| A11 | Apple，预览模式 | `apple/Sources/DesignSystem/PhotoPreviewStage.swift`，PhotoPreviewPage、InlinePhotoPreviewPage | 固定工作区与随页滚动详情的区别 |
| A12 | Apple，主导航 | `apple/Sources/Features/PhotoMap/Views/ContentView.swift` | 唯一 TabView、sidebarAdaptable、44 pt 地图工具 |
| A13 | Apple，数值槽 | `apple/Sources/DesignSystem/Components/PhotoFormSlider.swift` | 用最大格式预留数值宽度，轨道保持稳定 |
| A14 | Apple，图形尺度 | `apple/Sources/DesignSystem/Components/PhotoPreviewActionIcon.swift` | 20 pt artwork 与 24 pt label slot 的区别 |
| N01 | Android，页面 token | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/designsystem/FuyaoDesign.kt` | 48 dp 子页栏、28 dp 顶栏图形、48 dp 命中、语义字体 |
| N02 | Android，分组原语 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/designsystem/FuyaoFormSection.kt` | 单层分区背景、8/12 dp 节奏 |
| N03 | Android，主题入口 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/theme/PhotoInfoTheme.kt` | 系统外观、动态种子、Typography 与 Shapes |
| N04 | Android，自适应策略 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/designsystem/FuyaoAdaptivePage.kt` | 宽度、字号、铰链与有界双栏 |
| N05 | Android，页面原语 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/designsystem/FuyaoPage.kt` | 介绍卡、可读正文、组间边界 |
| N06 | Android，连续输入 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/components/CardStyleSlider.kt` | 原生 Slider、单个参考标记、固定数值槽 |
| N07 | Android，选值重排 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/designsystem/SettingsChoiceRow.kt` | 窄窗与大字号重排、勾选与状态语义 |
| N08 | Android，导航与生命周期 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/EditorScreen.kt` | Rail、Navigation Compose、最后一次导航意图 |
| N09 | Android，导入反馈 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/designsystem/PhotoImportCard.kt` | 按钮状态不跳布局、主次动作、live region |
| N10 | Android，设置页面 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/SettingsScreen.kt` | 分类栏、类别滚动起点、即时偏好与草稿 |
| N11 | Android，系统偏好 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/theme/PhotoMotion.kt` | 动画设置监听与前台刷新 |
| N12 | Android，滚动边缘 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/designsystem/FuyaoScrollEdge.kt` | 真实滚入渐进保护与旧系统回退 |
| N13 | Android，布局基准 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/domain/layout/PageGeometry.kt` | 20 dp 边界及滚动边缘计算 |
| N14 | Android，媒体布局 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/domain/layout/EditorWorkspacePolicy.kt` | 媒体列与检查器的宽高、字号及 IME 策略 |
| M01 | 共用，token 权威源 | `shared/motion/tokens.json` | 离散反馈时长与专用效果参数 |
| M02 | 共用，动效契约 | `shared/motion/IMPLEMENTATION_ZH.md` | 业务与动画分离、来源许可、单层交接与取消 |

不是为了凑满文章数而复制原始源码；这里使用组件和页面作为 UI 分析单元。没有收录私人媒体，也没有打包系统字体或第三方 shader。Apple Design 和 Writing DNA 是用户本轮指定的方法来源，不在 FuyaoPhotos 文件哈希中。

## 已消解的分歧

1. **日期**：UI_RULES 顶部写 10-03，后面含 10-13 补充。按具体条款和当前明确约定判定，不能只按文件头日期。
2. **地图尺寸**：旧段落 52 pt 条和 22 pt 图形，当前规则及 ContentView 是 44 pt 条与 20 pt 图形；预览图标也为 20 pt 图形、24 pt label 槽。采用当前值，仅限相关控件。
3. **相机层级**：旧文档写辅助文字动作；当前 Apple 约定与 Android 实现相机和文件同为 secondary。共用规范保留主次动作一致，不固定 tertiary 相机。
4. **模式控件**：旧元数据表写 Android SegmentedButton，后续规范与实现采用 FuyaoPrimaryTabs。目标业务决定页内 Tab 或分段选择，不机械按旧表重写。
5. **阴影**：禁止的是围住空白视口的矩形阴影。当前独立阴影可以跟随实际 Fit 图片边缘，且不得污染 HDR 图层；不是所有图片都禁止阴影。
6. **双栏阈值**：Android 840 dp 的可读正文、导航 Rail 和部分双栏策略不是同一个语义 token。媒体工作区另有宽高、字号和最小区域约束；Apple 同样有自己的几何策略。
7. **动效时长**：旧段落中的短时范围不能替代当前共享 token，更不能推广到平台内建导航或所有动效。
8. **主题后端**：本轮 FuyaoPhotos Android 为 Material 3；可选液态底栏不代表 miuix 或 Hyperion 多后端。其他目标项目已有多后端时继续遵循其约定。

## 需要更新时

先确认权威原项目位置和相关文件差异，再读取最新明确约定及受影响组件。用现状决定修改哪条规范，并在来源表和 corpus.json 更新相应项；无需每次使用 skill 都重新扫描仓库。

若只变了某个专用工作区配方，修改专项参考，不把一次局部调整升级成全局规则。视觉反馈来源于用户或本次授权的运行检查时，标明对应证据；不要用静态文件哈希把视觉未验改成通过。

## FuyaoPhotos 初始快照中的完整页面与状态

本轮完整读至少五份相关页面，并比较入口、分类设置、配置列表、原生编辑、持续工作区和独立详情。沿用前表的组件来源，新增以下完整页面和辅助组件。corpus.json 的 review_pass 与 read_scope 区分本轮完整通读、局部调用链核对和保留的既有来源，不能把文件存在或哈希校验当成通读。

| ID | 完整样本 | 骨架与标题拥有者 |
| --- | --- | --- |
| N15 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/LensProfilesScreen.kt` | configuration_list；intro_and_source_toolbar_exception |
| N16 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/LensEditScreen.kt` | native_editor；native_toolbar_without_intro |
| N17 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/PhotoMetadataScreen.kt` | media_workspace；import_card_then_workspace |
| N18 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/features/colors/ColorsScreen.kt` | media_workspace；import_card_then_workspace |
| N19 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/map/PhotoMapScreen.kt` | map；page_specific |
| N20 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/ThemeSettingsContent.kt` | settings_content；parent_category_card |
| N21 | `android/app/src/main/java/ing/fuyaoskyrocket/photoinfo/ui/components/EditorWorkspace.kt` | workspace_component；parent_owned |
| A15 | `apple/Sources/DesignSystem/PhotoImportForm.swift` | entry；native_section_card |
| A16 | `apple/Sources/DesignSystem/PhotoImportPage.swift` | entry；native_section_card |
| A17 | `apple/Sources/Features/PhotoMap/Views/Settings/SettingsView.swift` | settings；root_card_child_source_exception |
| A18 | `apple/Sources/Features/PhotoInfo/Views/LensProfilesView.swift` | configuration_list；intro_and_source_toolbar_exception |
| A19 | `apple/Sources/Features/PhotoMap/Views/PhotoLibrary/PhotoInformationSheet.swift` | standalone_detail；native_toolbar_without_intro |
| A20 | `apple/Sources/Features/Colors/ColorsScreen.swift` | media_workspace；import_card_then_workspace |
| A21 | `apple/Sources/Features/PhotoInfo/Views/PhotoCardScreen.swift` | media_workspace；import_card_then_workspace |
| A22 | `apple/Sources/Features/PhotoInfo/Views/CardCanvas.swift` | workspace；parent_owned |
| A23 | `apple/Sources/Features/PhotoInfo/Views/MetadataScreen.swift` | media_workspace；import_card_then_workspace |
| A24 | `apple/Sources/Features/PhotoMap/Views/Settings/SettingsCategoryLabel.swift` | settings_component；parent_owned |
| A25 | `apple/Sources/DesignSystem/Components/PhotoFormMenuPickerStyle.swift` | settings_component；parent_owned |
| A26 | `apple/Sources/DesignSystem/Components/NativeFormToggleStyle.swift` | settings_component；parent_owned |
| A27 | `apple/Sources/Features/PhotoMap/Views/Settings/SettingsSidebarAbout.swift` | settings_component；parent_owned |

### 由完整页面得到的关键修订

- 采用任务卡的 Photos 根入口保留完整任务卡，移除重复标题栏。Android 由 Surface 提供卡片，Apple 通常由 Form Section 提供。
- 顶部卡、表单分组、持续工作区和独立详情是不同骨架，不能用同一个“内容优先”判断删掉所有介绍区。
- 动作与任务同区，普通偏好与事务草稿分开；原生返回不等于必须重复一份标题。
- 页面外边和卡内边各有 20 的角色；原生设置行 16 内缩只补 4，分组标题对齐组内文字；不会把每个嵌套层都补成 20。
- Android 卡内宽度640、280动作列、32列间以及Apple导入表单820、320动作列均为具体组件策略，不是统一双栏阈值。

### 显式约定、源码例外与本次纠正

FuyaoPhotos 根 AGENTS 明确 Phone 根页无重复标题顶栏，设置分类复用介绍卡。Android SettingsScreen 的紧凑分类及 LensProfilesScreen、Apple SettingsView 分类及 LensProfilesView 当前仍存在导航标题与同名介绍卡并存。这些是来源中的局部重复，不推广为设计规则。早期顶部卡片方案仅作历史记录。当前 FuyaoLocale 的常态根页采用无框 AppPageHeading，搜索、多选和详情保留各自的操作位置。新页面按实际设计语言选择标题载体。

页面顺序和字段职责属于源码事实；“识别、开始、持续三个阶段需要不同信息量”是跨页归纳。静态研究不能确认真机视觉、字体重排、读屏和性能。
