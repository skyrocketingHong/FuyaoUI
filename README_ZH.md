<p align="center"><a href="README.md">English</a> · 简体中文</p>
<h1 align="center">FuyaoUI</h1>

FuyaoUI 是基于 Kotlin 和 Jetpack Compose 的 Android 公共组件库，最低支持 Android 8。Catalog 提供从 Eclair 到 Material 3 Expressive 和 miuix 的 11 套平级主题。[组件索引](docs/Components_ZH.md)可定位 85 类组件和行为的实现入口。[映射表](docs/组件映射.csv)记录各主题的设计目标、共享行为、回退方式和验收条件。

## 构建与体验

使用仓库自带的 Gradle Wrapper、Gradle 支持的 JDK 17 或更高版本、Python 3.12 或更高版本、Android 37.0 与 37.2 编译平台及 Build Tools 37.0.0。通过 `ANDROID_HOME` 或不入库的 `local.properties` 中的 `sdk.dir` 指定 SDK。库和 Catalog 初始版本为 27.0.0。产品版本见 [gradle.properties](gradle.properties)，依赖版本见[版本目录](gradle/libs.versions.toml)。

```sh
./gradlew :core:test :core:assembleRelease :ui:assembleRelease :liquidglass:assembleRelease :catalog:assembleRelease
./gradlew :core:lintRelease :ui:lintRelease :liquidglass:lintRelease :catalog:lintRelease
python3 tools/test_upstream.py
```

构建成功后，三个库的 AAR 位于各模块的 `build/outputs/aar` 目录，Catalog 生成本地安装包 `catalog/build/outputs/apk/release/catalog-release.apk`。缺少私有签名配置时，本地 Release 使用 Android 调试证书。需要私有签名时，将[配置样例](signing.properties.example)复制为已忽略的 `signing.properties`，填写全部四项。未签名变体使用独立包名。覆盖安装本地版本时须保持证书一致。

Catalog 支持组件搜索、编辑样例、外观选择、长列表、固定预览、双栏对照以及分页和非分页导航。Navigation Compose 在预测性返回时预览上一页，优先退出选择和搜索。对照栏的主题只在预览中生效。Catalog 默认使用年代原版字体，并在支持的环境中开启顶部渐进式模糊，已有偏好优先。年代字体可切换为系统字体，预览中原字体缺少的字形由系统补齐。启动屏条目说明真实启动主题，应用内不重复播放启动屏。

## 接入

- [core](core) 管理主题标识、偏好兼容、特效判断和启动屏入口。入口 Activity 使用 `Theme.SplashScreen`，配置应用图标、日夜底色和启动后主题。在 `super.onCreate` 前调用 `FuyaoSplashScreen()`。可参考[清单](catalog/src/main/AndroidManifest.xml)和[入口代码](catalog/src/main/kotlin/MainActivity.kt)。
- [ui](ui) 统一编译[主题](themes)、[绘制代码](rendering)和[基础导航](navigation/src)。应用负责路由、偏好、草稿与授权。通过 `ThemeCatalog` 声明当前可用主题。应用可以传入原有 `app_theme` 存储，也可以直接将不可变的 `Appearance` 交给 `FuyaoTheme`。
- 可选的 [liquidglass](navigation/liquidglass) 模块提供 `rememberGlassBar()`。该模块按固定提交收录 Photos 的 `LiquidBottomTabs` 与 `LiquidBottomTab` 源码，直接调用原组件及 Kyant Backdrop、Shapes。仅用 `FuyaoNavigationBackdrop` 登记普通界面和 SDR 背景。HDR 视口、相机、视频、导出画布、独立窗口和底栏自身不得参与采样。宿主统一测量底栏，正文通过传入的内距或 `LocalDockHeight` 避让，底部安全区只计算一次。顶部模糊和玻璃底栏分别从 API 31 和 API 33 起按硬件能力启用。固定预览与操作控件放在滚动特效层外。

```kotlin
FuyaoTheme(appearance) {
    FuyaoScaffold(topBar = { FuyaoTopAppBar(title) }) { padding ->
        FuyaoLazyPage(padding = padding) {
            item("motion") {
                FuyaoSwitchPreference(motionLabel, appearance.motion, onMotionChange)
            }
        }
    }
}
```

公共包名为 `ing.fuyaoskyrocket.ui` 和 `ing.fuyaoskyrocket.ui.component`。消费端构建、回退、许可及待验项目见[接入与验收](docs/Integration_ZH.md)。当前未配置公开 Maven 仓库。

## 维护

[registry/components.json](registry/components.json) 保存组件映射。修改后运行 `./gradlew generateComponents`。构建会检查生成的 CSV、文档、源码引用、主题覆盖和 Catalog 资源。运行 `python3 tools/assets.py` 可核对全部 2,682 个资源。需要从固定提交重新导入时，运行 `python3 tools/assets.py --from-repo ../FuyaoLocale --module ui`，也可用 `--res` 指定资源根目录。提交前核对[清单](docs/assets/manifest.json)、原始输入、转换规则及许可。

运行 `./gradlew checkUpstream` 可按需检查已登记的上游坐标。选版、隔离验证与回退见[维护说明](docs/Integration_ZH.md#updates)。日常构建使用固定版本、依赖锁和 SHA-256 校验。

## 来源与许可

详见 [NOTICE](NOTICE)、[原始许可](LICENSES)和[设计来源](FuyaoUI设计与实施方案.md)。移植自 FuyaoLocale 的代码保留 AGPL-3.0-only 条款，AOSP 资源、字体、SDK 资源和玻璃着色器保留各自的来源声明。对外发布前仍需复核制品分发条款。

本项目使用 AI 辅助编码与验证。[Vibe PR](https://github.com/fenxer/llm-things/blob/main/stickers/vibe-pr.svg)
