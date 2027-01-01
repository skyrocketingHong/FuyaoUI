<p align="center"><a href="README.md">English</a> | 简体中文</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/icon_dark_512.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/icon_light_512.png">
    <img src="docs/icon_light_512.png" width="128" height="128" alt="Fuyao UI 应用图标">
  </picture>
</p>

<h1 align="center">Fuyao UI</h1>

<p align="center">面向 Android 8 及以上的 Kotlin / Jetpack Compose 公共组件库，涵盖从 Eclair 到 Material 3 Expressive、Miuix、Miuix OS4 与 Mochi 的 13 套平级主题。</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&amp;logoColor=white" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/version-27.2.1-blue" alt="版本 27.2.1">
  <a href="NOTICE"><img src="https://img.shields.io/badge/licenses-see%20NOTICE-lightgrey" alt="许可见 NOTICE"></a>
</p>

Fuyao UI 为扶摇系列 Android 应用提供统一组件层、整应用骨架、设置与关于页、顶部渐进式模糊、可选液态玻璃导航和音频频谱控件。配套的 **Catalog** 演示应用支持检索、试玩和双栏对比全部 13 套主题与 107 类组件行为。

## 主要特性

- **13 套平级主题**：包含 Android 2.0 Eclair、2.2 Froyo、2.3 Gingerbread、3.0 Honeycomb、4.0 Ice Cream Sandwich、4.4 KitKat、5.0 Material Design、9 Material Design 2、12 Material You、16 Material 3 Expressive、Miuix、Miuix OS4 和 Mochi，同页直选、主题标识稳定，并保留对应年代的原版资源与字体。
- **[Miuix OS4](themes/miuixos4)** 沿用 [InstallerX Revived](https://github.com/wxxsfxyzm/InstallerX-Revived/tree/261655663bee06422e8b4281a10e2496b2f87a5e) 的悬浮导航与玻璃弹层。Android 13 及以上支持这些效果，旧系统自动使用原生 Miuix 控件。
- **统一应用骨架与公共页面**：内置分页与非分页导航、完整设置页（外观、应用内语言切换、主题色与色板、7 种返回转场、启动屏时长）、关于页、可检索的许可与致谢页、参数表和表单控件。
- **顶部渐进式模糊与液态玻璃**：Android 13+ 使用基于 LibChecker 的顶部渐进模糊（Android 12 提供分层回退）；`liquidglass` 模块提供顶部玻璃按钮、液态玻璃底栏及 19 项参数的实时玻璃调节页（API 33+，仅采样显式登记的安全 SDR 层）。
- **ALWave 胶囊频谱**：独立 `alwave` 模块提供 Kotlin 胶囊频谱视图与调参界面，库本身不声明录音权限。
- **交互式 Catalog**：“组件”收录 22 组控件，“场景”收录 11 个完整示例。107 个[原始标识](docs/Components_ZH.md)均可在所属目录检索。双栏对比时，每侧的风格和样例状态独立，设置页保持应用风格。

## 环境要求与快速开始

- **工具链**：仓库自带 Gradle Wrapper、Gradle 支持的 JDK 17 及以上、Python 3.12 及以上、Android SDK 编译平台 `37.0` 与 `37.2`、Build Tools `37.0.0`。
- 通过 `ANDROID_HOME` 或不入库的 `local.properties`（`sdk.dir`）指定 SDK。库与 Catalog 版本见 [gradle.properties](gradle.properties) 和 [gradle/libs.versions.toml](gradle/libs.versions.toml)。

构建、测试并检查全部模块与 Catalog 安装包：

```sh
./gradlew :core:test :mochi:test :ui:test :liquidglass:test :alwave:test :core:assembleRelease :ui:assembleRelease :liquidglass:assembleRelease :alwave:assembleRelease :catalog:assembleDebug
./gradlew :core:lintRelease :ui:lintRelease :liquidglass:lintRelease :alwave:lintRelease :catalog:lintRelease
python3 -m unittest discover -s tools -p 'test_*.py'
```

构建产物：

- 库模块的 AAR 位于各模块的 `build/outputs/aar/` 目录
- Catalog 安装包位于 `catalog/build/outputs/apk/debug/`

未配置私钥时，本地 Release 默认使用 Android 调试证书签名。如需私有签名，可将 [signing.properties.example](signing.properties.example) 复制为已忽略的 `signing.properties` 并填写全部四项。覆盖安装本地版本时需保持证书一致。

按 `output-metadata.json` 选择 ABI。签名、两个签名渠道、Fuyao UI Catalog 及独立 Beta 包、GitHub Release 见[打包说明](docs/Integration_ZH.md#packaging)。

## 快速接入

制品目前发布到本地 `build/repository`（坐标组 `ing.fuyaoskyrocket.ui`，版本 `27.2.1`，未配置公开 Maven 仓库）：

- **常规应用**：引用 `ing.fuyaoskyrocket.ui:ui:27.2.1`，继承 `FuyaoActivity`。
- **液态玻璃顶栏或底栏**：改用 `ing.fuyaoskyrocket.ui:liquidglass:27.2.1`，继承 `FuyaoGlassActivity`（已包含基础依赖，无需重复声明 `ui`）。
- **音频频谱**：按需添加 `ing.fuyaoskyrocket.ui:alwave:27.2.1`（依赖 `ui`，详见 [docs/ALWave_ZH.md](docs/ALWave_ZH.md)）。

应用只需返回描述页面、设置和回调的 `AppSpec`，由库统一处理导航、安全区、标题、偏好、关于、许可和预测性返回，业务数据、权限与操作仍归应用管理。已有导航栈的应用也可以按需嵌入 `SettingsPages`、`FuyaoSettings`、`FuyaoScreen`、`FuyaoScaffold` 或 `FuyaoGlassNavigation`。

完整接入示例与页面规则见[整应用接入与页面规范](docs/AppDesign_ZH.md)；本地 Maven 发布、四端联调、应用内语言配置及验收清单见[接入与验收](docs/Integration_ZH.md)。

## 仓库结构

| 路径 | 说明 |
| --- | --- |
| `core/` | 稳定主题标识、偏好契约、导航能力、启动屏时长与玻璃参数定义 |
| `ui/` | 应用入口（`FuyaoActivity`、`FuyaoApp`）、公共组件、顶部渐进模糊与基础导航 |
| `navigation/liquidglass/` | 基于 Kyant Backdrop 与 Shapes 的可选顶部玻璃按钮与液态玻璃底栏（API 33+，显式 SDR 采样） |
| `alwave/` | Kotlin 胶囊音频频谱视图、分析器快照与调参界面 |
| `mochi/` | [Mochi Compose 0.7.0](https://github.com/feice11/mochi-compose/tree/v0.7.0) 的 Android 兼容构建，复用现有 MaterialKolor，排除独立授权的玻璃引擎 |
| `themes/` | 13 套平级主题实现（`eclair` 至 `expressive`、`miuix`、`miuixos4` 与 `mochi`） |
| `rendering/` | 公共 Drawable、九宫格、年代窗口、字体与测量工具 |
| `catalog/` | 组件、场景和设置，支持局部换肤与双栏对照 |
| `registry/` | `components.json` 定义接口与验收条件，[showcases.json](registry/showcases.json) 指定唯一展示页 |
| `apk/`、`diagnostics/` | 共享 APK 打包插件、仅调试版启用的角标和异常报告 |
| `tools/` | 注册表校验、资源核对、ALWave 同步、四端联调与上游版本检查脚本 |
| `skills/fuyao-app-ui/` | 跨应用 Android 与 Apple 界面设计及接入规范技能 |
| `docs/` | 接入文档、生成的组件索引、组件映射 CSV 与来源清单 |

## 日常维护

- **组件注册表**：修改 [registry/components.json](registry/components.json) 或展示分组后运行 `./gradlew generateComponents` 重新生成 CSV 和双语组件索引（构建中由 `:verifyComponents` 校验）。
- **年代资源核对**：运行 `python3 tools/assets.py` 对照 [docs/assets/manifest.json](docs/assets/manifest.json) 校验全部 2,682 个资源（需从固定提交重导时加 `--from-repo ../FuyaoLocale --module ui`，可选 `--res` 指定目录）。
- **上游依赖检查**：运行 `./gradlew checkUpstream` 按需查询已登记坐标；选版、隔离验证与回退见[依赖更新](docs/Integration_ZH.md#updates)。日常构建保持固定版本、锁文件与 SHA-256 校验。

## 相关文档

- [整应用接入与页面规范](docs/AppDesign_ZH.md)：页面位置、零依赖示例、Material 3 设置规范与液态玻璃调参
- [接入与验收](docs/Integration_ZH.md)：本地 Maven 制品、四端联调、[应用内语言配置](docs/Integration_ZH.md#app-language)、[依赖更新](docs/Integration_ZH.md#updates)与真机验收清单
- [ALWave 胶囊频谱](docs/ALWave_ZH.md)：频谱控件接入、线程约定与上游同步
- [组件索引](docs/Components_ZH.md)与[组件映射表](docs/组件映射.csv)：107 类组件及行为的源码入口与 13 套主题映射
- [更新日志](CHANGELOG_ZH.md)：版本历史与净变更说明

## 来源与许可

详见 [NOTICE](NOTICE)、[LICENSES/](LICENSES)与[资源清单](docs/assets/manifest.json)。移植自 FuyaoLocale 的代码保留 `AGPL-3.0-only`；AOSP 资源、字体、SDK 资源与玻璃着色器保留各自原始声明；LibChecker 渐进模糊与交互反馈保留 `Apache-2.0`；InstallerX-Revived 的设置、配色、动效、关于页和玻璃光效按对应源文件保留 `GPL-3.0-only` 或 `Apache-2.0`。对外分发构建制品前请复核全部适用许可条款。

## AI 辅助开发

本项目在开发与验证过程中使用生成式 AI 协助编码。

[![Vibe PR](https://raw.githubusercontent.com/fenxer/llm-things/main/stickers/vibe-pr.svg)](https://github.com/fenxer/llm-things/blob/main/stickers/vibe-pr.svg)
