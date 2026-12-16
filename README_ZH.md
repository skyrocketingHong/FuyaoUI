<p align="center"><a href="README.md">English</a> · 简体中文</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/icon_dark_512.png" />
    <source media="(prefers-color-scheme: light)" srcset="docs/icon_light_512.png" />
    <img src="docs/icon_light_512.png" width="128" height="128" alt="FuyaoUI" />
  </picture>
</p>

<h1 align="center">FuyaoUI</h1>

FuyaoUI 是基于 Kotlin 和 Jetpack Compose 的 Android 公共组件库，最低支持 Android 8。Catalog 提供从 Eclair 到 Material 3 Expressive 和 miuix 的 11 套平级主题。[组件索引](docs/Components_ZH.md)可定位 103 类组件和行为的实现入口。[映射表](docs/组件映射.csv)记录各主题的设计目标、共享行为、回退方式和验收条件。

## 构建与体验

使用仓库自带的 Gradle Wrapper、Gradle 支持的 JDK 17 或更高版本、Python 3.12 或更高版本、Android 37.0 与 37.2 编译平台及 Build Tools 37.0.0。通过 `ANDROID_HOME` 或不入库的 `local.properties` 中的 `sdk.dir` 指定 SDK。库和 Catalog 初始版本为 27.0.0。产品版本见 [gradle.properties](gradle.properties)，依赖版本见[版本目录](gradle/libs.versions.toml)。

```sh
./gradlew :core:test :ui:test :liquidglass:test :alwave:test :core:assembleRelease :ui:assembleRelease :liquidglass:assembleRelease :alwave:assembleRelease :catalog:assembleRelease
./gradlew :core:lintRelease :ui:lintRelease :liquidglass:lintRelease :alwave:lintRelease :catalog:lintRelease
python3 -m unittest discover -s tools -p 'test_*.py'
```

构建成功后，四个模块的 AAR 位于各模块的 `build/outputs/aar` 目录，Catalog 生成本地安装包 `catalog/build/outputs/apk/release/catalog-release.apk`。缺少私有签名配置时，本地 Release 使用 Android 调试证书。需要私有签名时，将[配置样例](signing.properties.example)复制为已忽略的 `signing.properties`，填写全部四项。未签名变体使用独立包名。覆盖安装本地版本时须保持证书一致。

Catalog 支持组件搜索、编辑样例、外观选择、长列表、固定预览、双栏对照以及分页和非分页导航。组件、预览和设置是平级主页面，点按或左右滑动即可切换。有效点按和拖动跨格时有系统轻触反馈。多语言应用在设置中共用[界面语言选择器](docs/Integration_ZH.md#app-language)。详情页通过 Navigation Compose 预览真实返回目标，优先退出选择和搜索。预览页用活动提醒示例展示真实控件。组件详情可单独换风格，实现信息直接展开，不写入应用偏好。Catalog 默认使用年代原版字体，并在支持的环境中开启顶部渐进式模糊，已有偏好优先。年代字体可切换为系统字体，预览中原字体缺少的字形由系统补齐。设置页可调系统启动屏时长。玻璃调节页采用 Locale 的尺寸和 InstallerX-Revived 的光效，支持固定预览、对照和复制参数。

MD3 设置页使用分段列表、语义图标和带勾叉的开关。设置按个性化、交互与启动分组。可直接预览显示模式，选择 18 种手动色、10 种色板、适用的颜色规范和 7 种返回转场，也可单独关闭返回动画。MD3 还可输入十六进制颜色并调节对比度。快速滚动到列表首尾时，公共页面沿用系统触觉设置。可在[页面规范](docs/AppDesign_ZH.md)查看接入与适用范围。

Catalog 和四个接入应用都提供 11 套风格。设置按用途合并旧选项，“关于”汇集应用介绍、构建信息、来源及致谢。“开源许可”可检索原生库、其他依赖和本地声明。图片参数表、色值、参考色样本及表单使用公共组件。

## 接入

新应用引用 `ing.fuyaoskyrocket.ui:ui:27.0.0`，继承 `FuyaoActivity`。需要顶部玻璃按钮或液态玻璃底栏时改用 `ing.fuyaoskyrocket.ui:liquidglass:27.0.0` 和 `FuyaoGlassActivity`，无需重复声明基础依赖。两种入口都由应用返回 `AppSpec`。库生成导航、设置、外观、关于和许可页面，负责安全区、标题、分组、返回和显示状态。业务数据、权限和操作由应用管理。仅在公共组件无法表达业务时使用专用内容槽。

[整应用示例与页面规范](docs/AppDesign_ZH.md)提供单工作区、嵌入设置和既有导航栈示例。多入口可参考 [Catalog](catalog/src/main/kotlin/MainActivity.kt)。保留宿主导航时，用 `SettingsPages` 注册公共页面，或用 `FuyaoSettings` 嵌入整页、分组或单行。业务界面使用 `FuyaoScreen` 或 `FuyaoScaffold`。主页面与子页面各保留一个连续收起的标题，顶部只避让一次。取色首页等固定工作区使用 `PageBody.Workspace(compactTitle = true)`。

- [core](core) 管理稳定主题标识、偏好、导航能力、启动屏和玻璃参数。
- [ui](ui) 编译[应用入口](ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app)、[主题](themes)、[绘制代码](rendering)和[基础导航](navigation/src)。Android 13 及以上复用 LibChecker 渐进模糊，Android 12 使用分层回退。
- [liquidglass](navigation/liquidglass) 调用 Photos 的 `LiquidBottomTabs` 和 `LiquidBottomTab` 及 Kyant Backdrop、Shapes。已有应用可在导航图外放置 `FuyaoGlassNavigation`，同时接入顶部按钮和底栏。玻璃效果从 API 33 起按能力启用。只登记安全的 SDR 界面。HDR 视口、相机、视频、导出画布、独立窗口和底栏自身不得参与采样。
- [alwave](alwave) 提供 [Kotlin 胶囊频谱和调节 UI](docs/ALWave_ZH.md)。Catalog 的“组件 → 音频”和“预览”都能打开演示。离线片段与扫频不需要录音权限，只有选择麦克风并点开始后才请求。

本地 Maven 制品生成、四端联调与回退见[接入与验收](docs/Integration_ZH.md)。当前未配置公开 Maven 仓库。

## 维护

[registry/components.json](registry/components.json) 保存组件映射。修改后运行 `./gradlew generateComponents`。构建会检查生成的 CSV、文档、源码引用、主题覆盖和 Catalog 资源。运行 `python3 tools/assets.py` 可核对全部 2,682 个资源。需要从固定提交重新导入时，运行 `python3 tools/assets.py --from-repo ../FuyaoLocale --module ui`，也可用 `--res` 指定资源根目录。提交前核对[清单](docs/assets/manifest.json)、原始输入、转换规则及许可。

运行 `./gradlew checkUpstream` 可按需检查已登记的上游坐标。选版、隔离验证与回退见[维护说明](docs/Integration_ZH.md#updates)。日常构建使用固定版本、依赖锁和 SHA-256 校验。

## 来源与许可

详见 [NOTICE](NOTICE)、[原始许可](LICENSES)和[设计来源](FuyaoUI设计与实施方案.md)。移植自 FuyaoLocale 的代码保留 AGPL-3.0-only 条款，AOSP 资源、字体、SDK 资源和玻璃着色器保留各自的来源声明。LibChecker 的渐进模糊和交互反馈沿用 Apache-2.0。InstallerX Revived 的设置、配色、动效、关于页和玻璃光效按文件保留 GPL-3.0-only 或 Apache-2.0。对外发布前仍需复核制品分发条款。

本项目使用 AI 辅助编码与验证。[Vibe PR](https://github.com/fenxer/llm-things/blob/main/stickers/vibe-pr.svg)
