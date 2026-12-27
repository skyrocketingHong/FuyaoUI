[English](./CHANGELOG.md) | 简体中文

# 更新日志

格式基于 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.0.0/)。

## 27.2.1（2026-12-27）

### 修复

- 应用自有设置与公共设置共用标题平移动画，支持多级页面和带参数的入口。只有实际打开子页时才配对选项标题。
- 包含共享元素的页面也按所选样式返回。取消手势保留当前页面和草稿，单独关闭返回动效仍保留前进和分页动效。
- 统一面板切换、展开收起、多选和进度反馈。应用构建时检查独立实现的动画和页面转场。
- 正式 APK 按目标版本的第二段确定构建号字母。补丁版纠正历史字母时保留构建序号。正式标签打包前核对上次发布的 APK 清单和摘要。

[完整更新日志](https://github.com/skyrocketingHong/FuyaoUI/blob/v27.2.1/CHANGELOG_ZH.md)

## 27.2（2026-12-27）

### 新增

- 删除单个条目时，可选择燃烧、焰羽、方块爆散或贴纸撕离，也可以关闭动效。提供三种配色，相邻条目联动和热浪扭曲可分别开关。
- 列表按稳定标识确认删除，撤销后停止动效。拖动排序时整行跟手移动，相邻行提前让位。

### 优化

- 列表标题与详情页标题衔接，应用图标从选项移入预览。宽屏对照和关联设置可连续展开、收起。
- Mochi 普通底栏和侧栏的选中背景随分页移动，下拉菜单从触发按钮展开。

### 兼容性

- 接入时请将 FuyaoUI 制品统一升级至 `27.2.0`。燃烧、焰羽和热浪需要 Android 13 及硬件加速。较早系统仍可使用方块爆散和贴纸撕离。

[完整更新日志](https://github.com/skyrocketingHong/FuyaoUI/blob/v27.2.0/CHANGELOG_ZH.md)

## 27.1.1（2026-12-27）

### 新增

- 新增 Mochi 设计风格。12 套风格均在名称下显示简介，设置和示例共用 9 种语言的说明。
- 玻璃底栏新增可选的“柔光”预设。Mochi 可切换顶栏镜片材质，同一窗口的菜单、弹窗和面板可复用页面允许采样的背景。

### 优化

- Catalog 将 105 个组件与交互示例整理为 22 个组件页和 11 个场景页。原有接口名仍可搜索。双栏预览分别保存状态，密码示例只在内存中保留输入。
- 公共组件与各皮肤的绘制实现分离。目录使用稳定的条目标识，切换风格时保留浏览位置和多选状态。
- 顶栏镜片使用渐进模糊处理后的正文，减少滚动文字在按钮内产生的重影。底栏为按压放大后的长标签预留空间。

### 兼容性

- 最低版本仍为 Android 8.0。升级到 `27.1.1` 时请同步所有 FuyaoUI 制品，并为枚举穷举分支补上 `FuyaoStyle.MOCHI`、`ThemeFamily.MOCHI` 和 `AppControlFamily.Mochi`。Mochi 使用局部背景与原生模糊，折射由 Kyant 提供。

[完整更新日志](https://github.com/skyrocketingHong/FuyaoUI/blob/v27.1.1/CHANGELOG_ZH.md)

## 27.1（2026-12-25）

Catalog 新增四款分层启动图标，并在切换前提供图标与启动屏预览确认；启动别名可绑定各自的启动主题。库制品版本更新至 `27.1.0`，最低运行要求仍为 Android 8.0（API 26）。

### 新增

- **分层启动图标**：Catalog 在默认的陶白控件板之外新增「莓红晶面」「暗夜黑曜」「动态莫奈」与「经典」四款图标；`ing.fuyaoskyrocket.ui.apk` 插件为 Beta 构建生成圆角 Beta 铭牌与分层启动动画资源，正式版资源不打包铭牌。
- **图标与启动屏预览确认**：在共享图标设置页选择图标时，先弹出确认弹窗，展示浅色与深色下的自适应图标和可重播的分层启动动画后再提交。取消不写入任何状态；切换失败时回滚已修改的别名，并在适用时恢复原来的启动主题。动画与重播均遵循系统减少动效设置。
- **按图标绑定启动主题**：新增公开接口 `AppIconSwitcher.splashTheme(context, option)`，读取启动别名上的 `ing.fuyaoskyrocket.ui.SPLASH_THEME` 元数据。`FuyaoSplashScreen()` 在启动前对齐当前启动图标对应的启动主题；`AppIconSwitcher.apply` 在 Android 12 及以上先写入目标启动主题再切换别名，失败时回滚。

### 变更

- **按当前主题组装应用描述**：`FuyaoApp` 改为在当前主题环境内求值宿主的 `AppSpec`，使应用描述构建页面时能读取当前主题与外观状态，并从该结果读取 `appIcons`。
- **本地默认构建类型**：日常本地构建默认产出可调试的签名 Beta 包（包名后缀 `.beta`，名称带 `Beta`）；正式 Release 包仅在明确要求或正式版本标签流程中构建。

### 修复

- **冷缓存依赖校验完整性**：补全 `gradle/verification-metadata.xml` 在全新 CI 和消费端发布任务中需要核验的记录，包括父 POM、BOM 元数据、Maven Central 上的 Compose 插件 marker POM 以及 Linux 平台的 `aapt2` 包。

### 兼容性与限制

- 最低运行要求仍为 Android 8.0（API 26）。库制品（`core`、`ui`、`liquidglass`、`alwave` 与 `diagnostics`）版本均为 `27.1.0`，仍仅发布到本地 Maven 暂存仓库（`build/repository`）；构建需 `compileSdk 37.2`（仅使用 `core` 时为 `37.0`）。
- 既有 `AppIconOption` 标识与公开方法签名保持兼容。在 Android 12（API 31）及以上切换声明了 `ing.fuyaoskyrocket.ui.SPLASH_THEME` 元数据的别名时，`AppIconSwitcher.apply` 需要传入 `Activity` 以更新启动主题；未声明该元数据的别名保持原启动主题，不要求 `Activity`。
- 正式版与 Beta 仍为相互独立的包名并使用不同证书签名。本地构建 Release 时优先使用 `signing.properties` 指定的证书，缺失时回退到本机开发证书，仅限测试用途。

## 27（2026-12-24）

> Fuyao UI Catalog 采用正式签名证书。此前安装过开发证书签名的本地包时，请先记录偏好设置，再卸载旧包并安装正式版 APK。独立的 Beta 包保留调试功能。

Fuyao UI 首次发布（库制品版本 `27.0.0`，Catalog 演示应用版本 `27`），支持 Android 8.0（API 26）及以上。

### 新增

- **11 套平级主题**：内置 Android 2.0 Eclair、2.2 Froyo、2.3 Gingerbread、3.0 Honeycomb、4.0 Ice Cream Sandwich (Holo)、4.4 KitKat (Holo)、5.0 Material Design、9 Material Design 2、12 Material You、16 Material 3 Expressive 与 Miuix，支持同页直选、稳定主题标识、偏好持久化、年代原版字体以及 2,682 项经校验的复古资源。
- **模块化组件库结构**：在本地 Maven 坐标组 `ing.fuyaoskyrocket.ui` 下发布 `core`、`ui`、`liquidglass`、`alwave` 与 `diagnostics`（版本 `27.0.0`），配套提供 `ing.fuyaoskyrocket.ui.apk` Gradle 打包插件。
- **统一应用骨架与公共设置**：提供 `FuyaoActivity`、`FuyaoGlassActivity`、`FuyaoApp`、`AppSpec` 及按需嵌入接口（`SettingsPages`、`FuyaoSettings`、`FuyaoScreen`、`FuyaoScaffold`、`FuyaoGlassNavigation`），统一处理分页/非分页导航、顶部安全区单次消费和折叠标题。
- **外观、语言与动效偏好**：支持浅色/深色/跟随系统、纯黑背景、20 种主题色、10 套色板、3 档对比度、2021/2025/2026 色彩规范与自定义种子色；支持按应用独立生效的应用内语言选择（兼容 `locales_config.xml` 与 Android 13+ `LocaleManager`）、7 种预测性返回转场及关闭选项、启动屏时长调节，以及原生 Miuix 图标符号与动效。
- **公共关于页、许可与业务控件**：提供统一的关于页（特性、使用说明、含产品版本/提交哈希/本地化构建时间的构建信息、可检索致谢与开源许可），以及表单输入（`FuyaoFormField`）、参数表（`FuyaoValueTable`）和弹层组件（`FuyaoValueSheet`、`FuyaoSheetViewport`）。
- **顶部渐进式模糊**：在 Android 13 及以上提供延伸至状态栏边缘、跟随滚动位移的顶部渐进模糊（Android 12 提供分层回退），列表滚动中持续生效、回到顶部自动清除，不使用分割线、硬阴影或纯色遮罩。
- **可选液态玻璃导航**：提供独立 `liquidglass` 模块（API 33+，仅采样显式登记的安全 SDR 层），支持独立开关的顶栏玻璃按钮、固定工作区纯表面玻璃返回按钮、带触觉反馈的液态玻璃底栏及 19 项参数实时玻璃编辑器。
- **ALWave 胶囊频谱**：提供独立 `alwave` 模块，封装 Kotlin `CapsuleSpectrumView`、`FuyaoALWave` 面板与 `FuyaoALWaveSettings` 调参控件，库本身不声明录音权限。
- **交互式 Catalog 演示应用**：配套发布 Catalog 应用（`ing.fuyaoskyrocket.ui.catalog`，版本 `27`），收录全部 11 套主题下的 103 类组件行为（共 1,133 项映射），支持搜索、筛选、可编辑样例、局部主题对照，以及内置离线语音/扫频与可选麦克风输入的 ALWave 频谱演示。
- **统一 APK 打包、调试诊断与 CI**：提供 签名 Release 和 Beta 两种构建类型，输出四架构分包（`arm64-v8a`、`armeabi-v7a`、`x86`、`x86_64`）与通用包、按次递增构建编号、仅调试版启用的角标与防截屏可滚动异常报告（`diagnostics`），以及支持 `vY.M.P` 标签触发的 GitHub Actions 校验与发布流水线。
- **注册表与维护工具**：提供单一来源组件注册表生成与校验（`registry/components.json`）、年代资源清单核对（`tools/assets.py`）、ALWave 上游校验（`tools/alwave.py`）、四端应用隔离验证（`tools/consumers.py`）以及只读检查与隔离验证的上游依赖更新任务（`checkUpstream`、`updateUpstream`、`rollbackUpstream`）。

### 兼容性与限制

- 运行最低要求为 Android 8.0（API 26）；构建工具链使用 Android SDK `37.2`（`core` 模块为 `37.0`）、Build Tools `37.0.0`、Kotlin `2.4.21`、AGP `9.5.3`、Compose BOM `2026.12.00`、Miuix `0.9.5-rc06` 与 JDK 17 及以上。
- RenderEffect 顶部渐进式模糊与液态玻璃导航需要 Android 13（API 33）及以上；Android 12 使用分层模糊回退，其余系统自动使用无特效基础导航。玻璃采样严格限定在显式登记的 SDR 层，不采样 HDR 原图、视频或导出画布。
- 库制品当前发布到本地 Maven 仓库（`build/repository`），暂未配置公开 Maven 仓库。
- 本地默认打包签名 Release。推送到 `main`、`beta`、`beta/**` 或推送 `vY.M.P-beta…` 标签时，GitHub Actions 仅打包可调试的签名 Beta，产物保存在 Actions，不创建 Release。只有正式版本标签 `vY.M.P` 进入发布流程。
- 各模块涉及多项开源许可（`AGPL-3.0-only`、`GPL-3.0-only`、`Apache-2.0`、`MIT` 及 AOSP 声明），对外分发制品前请查阅 `NOTICE` 与 `LICENSES/`。
