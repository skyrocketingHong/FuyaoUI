# 整应用接入与页面规范

[项目说明](../README_ZH.md) · [English](AppDesign.md) · [本地制品与联调](Integration_ZH.md)

应用声明有哪些页面、业务数据是什么、操作发生时调用哪个回调。FuyaoUI 负责将这些信息组合成完整页面。通用界面从库内修改，所有使用同一入口的应用在更新依赖后获得相同行为。单独引用依赖不会替换已有 Activity 和页面。

## 页面位置

| 位置 | 默认内容和操作 |
|---|---|
| 启动 | 系统启动窗口展示本应用图标，随后进入第一项业务页。恢复时沿用原返回栈。 |
| 单一业务页 | 顶栏末端提供设置入口。经典主题通过标题栏菜单进入，不添加主底栏。 |
| 多个业务页 | 按声明顺序展示业务目的地，最后一项固定为设置。年代主题使用顶部标签，现代主题按空间切换底栏和侧栏。 |
| 设置 | 应用专属分组在前，其次为通用分组。通用分组包括外观、受支持时的液态玻璃调节和启动屏时长。关于在最后。 |
| 设置 → 外观 | 显示模式、年代字体、动画、顶部模糊、配色、页面转场、导航和设计风格。只显示已装配主题，硬件和主题限制不清除原选择。 |
| 设置 → 调节液态玻璃 | 适用于已接入玻璃模块、主题支持特效且有多个业务目的地的应用。预览有独立选中项，点按和拖动不离开编辑页。 |
| 设置 → 启动屏时长 | 默认 800 ms，可选 0、300、500、800、1000、1500、2000、3000 ms。控制下次新启动的最短显示时间，0 表示不额外等待。 |
| 设置 → 关于 → 开源许可 | 从宿主读取应用图标、名称、版本、构建号和包名。应用可补充介绍、开发者、操作和许可文件。 |
| 详情 | 从列表或设置行进入。隐藏主导航，顶栏仅保留一个标题、返回和相关操作。技术信息可折叠。 |

## 导航与主题

多入口共用一个横向分页器。点击顶部标签、底栏或侧栏与左右滑动切换同一组页面，设置也是平级页。切换保留各页的搜索、筛选和滚动位置。打开详情才进入下一层，返回时恢复原 Tab，根页返回不会重放 Tab 访问顺序。多选时先退出选择，未保存编辑通过点击目标 Tab 确认离开。主页面内的分组筛选用点按切换，避免截走正文横滑。

Android 2 至 9 的状态栏与导航区都有不透明底色，横屏侧边与无底栏的详情页也要保护。Android 2.0 和 2.2 用浅灰状态栏，2.3 至 4.4 用黑色。Android 5 使用深主色，Android 9 随明暗模式使用深主色或暗色表面，底部延续导航表面。Android 5 和 9 提供默认色与六组配色。现代主题保留独立的渐进模糊与导航选项。

[关于页](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app/About.kt)沿用 [InstallerX-Revived dev](https://github.com/wxxsfxyzm/InstallerX-Revived/tree/f1750a1cc1381dfa7b94af03fd746a097564227b) 的布局。MD3 和 Expressive 使用可折叠大标题、流动背景卡片和分段列表。miuix 使用动态背景、随滚动淡出的应用标识与原生偏好组。关闭动效时保留信息，着色器不可用时使用主题表面。经典、Holo 和初代 Material 使用对应的标题栏、图标行和连续列表，Material 2 使用居中标识和原生列表。应用提供真实资料与操作，未配置的入口不展示。

### Material 3 设置

设置、外观、玻璃调节、许可和关于共用可折叠标题栏。短窗、大字号空间不足或减弱动效时使用紧凑栏。分组外距 16 dp，外角 16 dp，行间连接角 5 dp。标题对齐首行图标。页面和设置行分别使用 `surfaceContainer` 和 `surfaceBright`。开关显示勾或叉，点整行、点开关与拖动释放共用一次提交。禁用、取消与程序恢复不提交。

内建页面提供图标。[目录入口](../catalog/src/main/kotlin/CatalogIcons.kt)按稳定标识选择图标。业务应用可在 `AppEntry` 和 `AppRow` 的开关、选项、复选、单选、输入、滑杆、信息和链接上提供 `materialIcon`，类型为 `ImageVector`。已有图标可以直接传入。装饰图标不单独朗读，其他主题保留原生控件。省略图标时不占空槽。低层调用可使用 `FuyaoSwitchPreference`、`FuyaoChoicePreference`、`FuyaoNavigationPreference` 和 `FuyaoListRow` 的同名参数。

## 接入方式

**新应用**使用 `FuyaoActivity`，可选玻璃版使用 `FuyaoGlassActivity`。已有 Activity 可直接在其 Compose 内容中调用 `FuyaoApp`，传入应用独立的偏好存储和 `AppSpec`。如需保留已有导航栈，在 `FuyaoTheme` 内使用 `FuyaoScreen` 并传递打开详情和返回回调。只接入风格选择时，使用 `FuyaoStyleHost` 和 `FuyaoStylePreference` 保留宿主配色与业务偏好。一个页面只有一个导航和安全区负责人。

先按[本地制品说明](Integration_ZH.md)生成 Maven 仓库，通过 Gradle 属性 `fuyaoRepository` 指向其 URI。以下单模块示例使用基础库，无需额外声明玻璃、导航或 Material 依赖。把插件和仓库配置合入项目现有的对应位置。示例文案用于说明接口，产品中应使用本地化资源。

`settings.gradle.kts`

```kotlin
pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositories {
        exclusiveContent {
            forRepository { maven { url = uri(providers.gradleProperty("fuyaoRepository").get()) } }
            filter { includeGroup("ing.fuyaoskyrocket.ui") }
        }
        google()
        mavenCentral()
    }
}
rootProject.name = "FuyaoExample"
```

`build.gradle.kts`

```kotlin
plugins {
    id("com.android.application") version "9.5.3"
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21"
}
android {
    namespace = "example.fuyao"
    compileSdk = 37
    compileSdkMinor = 2
    defaultConfig { minSdk = 26; targetSdk = 37 }
    buildFeatures.compose = true
    buildTypes { release {
        isMinifyEnabled = true
        isShrinkResources = true
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
    } }
}
dependencies { implementation("ing.fuyaoskyrocket.ui:ui:27.0.0") }
```

`src/main/res/values/styles.xml`

```xml
<resources>
    <style name="Theme.Example.Starting" parent="Theme.FuyaoUI.Starting">
        <item name="windowSplashScreenAnimatedIcon">@drawable/app_icon</item>
    </style>
</resources>
```

`src/main/AndroidManifest.xml`

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application android:theme="@style/Theme.FuyaoUI" android:label="Library"
        android:icon="@drawable/app_icon" android:enableOnBackInvokedCallback="true">
        <activity android:name=".MainActivity" android:exported="true"
            android:theme="@style/Theme.Example.Starting" android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

`src/main/kotlin/MainActivity.kt`

```kotlin
package example.fuyao

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import ing.fuyaoskyrocket.ui.app.*

class MainActivity : FuyaoActivity() {
    @Composable
    override fun app(): AppSpec {
        var enabled by rememberSaveable { mutableStateOf(true) }
        return AppSpec(
            pages = listOf(
                AppPage("home", "Library", PageBody.Directory(
                    entries = listOf(AppEntry("notes", "Notes")),
                    searchHint = "Search",
                )),
            ),
            settings = listOf(AppSection("Preferences", listOf(
                AppRow.Toggle("tips", "Show tips", enabled) { enabled = it },
            ))),
            about = About(description = "A small library app"),
            detail = { id ->
                if (id == "notes") AppPage(id, "Notes", PageBody.Form(listOf(
                    AppSection("Status", listOf(
                        AppRow.Info("tips", "Tips", if (enabled) "On" else "Off"),
                    )),
                ))) else null
            },
        )
    }
}
```

将 `@drawable/app_icon` 替换为应用自己的启动图标。基类在 `super.onCreate` 前安装一次系统启动屏，使用单调时钟判断到期时间。配置重建和恢复不额外等待。已有 Activity 直接接入时自行保留启动调用、全屏窗口、系统栏对比度和 `adjustResize`。示例中的提示偏好只在界面恢复范围内保存，生产业务设置交给宿主存储。

## 页面与交互

- [页面模型](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app/Model.kt)提供目录、分组表单、分页、加载、空态、错误和专用工作区。`AppEntry.id`、页面及行标识应稳定且在各自范围内唯一。目录查询、筛选、选择和回顶由库处理。详情工厂只描述页面，避免在构建时发起请求或提交数据。
- 表单使用 `AppRow` 声明开关、复选、单选、选项、输入、滑杆、信息、入口和按钮。控件显示宿主传入的值，回调交给宿主校验和保存。即时设置不要求额外保存。编辑中保留无效中间值和错误提示。破坏性操作提供确认文案，未保存页面提供 `discard` 操作。
- `FuyaoPage`、`FuyaoLazyPage` 及库内可滚动的单选面板在滚动容器上调用 `scrollEndHaptic()`。惯性滚动抵达边界时按系统偏好反馈。保持在边缘、短页和恢复位置不需要额外振动。miuix 使用单层回弹。已有滚动宿主只接入模糊时自行负责触觉，避免重复挂载。
- MD3、miuix 目录搜索仅对前台有焦点的新无结果查询提示一次。自行管理搜索结果时，可向 `FuyaoSearchField` 传入当前查询对应的 `resultsEmpty`，加载中保持关闭。
- 先关闭输入法、弹层和选择模式，再处理页面返回。系统手势预览真实上一页，取消不改草稿。界面状态恢复与业务提交分离。关闭动效不影响保存和路由。
- `PageBody.Workspace` 用于取色、媒体等需要独立视口的内容。其参数是已测量的页面内距，应用只消费一次。`AppRow.Custom` 用于库暂时不能表达的局部内容。两者默认不采样，只有确认为普通 SDR 界面的局部内容才可设 `safeUi = true`。禁止登记 HDR、视频、相机和导出画布。
- 同一任务可切换年代、Material 和 miuix 布局。年代页面使用原版资源和连续列表。miuix 页面用 surface 作底色，分组使用 surfaceContainer，卡片外距 12 dp，标题与正文使用相同的 16 dp 内距。搜索、设置行和弹层自行处理内部边界。双栏只扣一次物理边缘，正文与输入法避让放进滚动内容。

## 外观与玻璃调节

浅深色与主题独立保存。Android 12 起，MD3 可跟随壁纸。关闭动态配色后恢复上次手动选择，未选择过时用靛蓝。手动色块展示当前色板与明暗模式下的实际颜色。miuix 选择壁纸或预设色后才显示色板。纯黑选项只在深色模式生效。

| 色板 | 实际可选的规范 |
|---|---|
| 柔和、鲜明、表现力、中性 | 2021、2025 |
| 单色、彩虹、缤纷、保真、内容 | 2021 |
| CMF | 2026 |

默认使用 2021 规范以延续原有颜色。只有一种规范可用时显示限制原因，恢复到兼容色板时沿用已保存的偏好。各宿主升级时核对自行穷举 `Palette` 的分支。

MD3、Expressive 和 miuix 可在“设置 → 外观 → 页面转场”选择 miuix、Android、缩放或经典。默认 miuix。Android 14 及以上的预测性返回由 `NavHost` 驱动，普通返回沿用同一转场。参考项目的移动、缩放和淡出已适配 Navigation Compose。横向位移按阅读方向镜像，未额外接管系统手势。关闭动画后即时切页。

普通底栏、透明底栏、液态玻璃共用一个选择入口。透明底栏单独设置模糊半径和不透明度。无安全背景、窗口不合适或硬件不足时回退普通栏。关闭顶部模糊不影响整应用入口下单独设置的底栏模糊。

[玻璃调节](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app/GlassEditor.kt)提供 InstallerX-Revived（默认）、清透和磨砂预设。默认高 64 dp，内缩 4 dp，按最长标签自动等分，每项至少 76 dp，导航安全区上方留 12 dp。表面不透明度为 40%，模糊半径 4 dp，底层折射宽度和强度均为 24 dp，按压指示器分别为 10 dp 和 14 dp，色散强度为 0.5。可调底栏高度、指示器内缩、两侧与底部间距、表面不透明度、模糊、折射宽度与强度、色彩增强、指示器不透明度、按压折射宽度与强度、高光、投影、内阴影、拉伸和色散。已保存的参数优先。与默认效果对照不会清空草稿，可以复制参数、恢复默认值，点击应用后保存并启用。离开未保存的草稿时先确认。范围、单位与默认值以[参数定义](../core/src/main/kotlin/ing/fuyaoskyrocket/ui/GlassStyle.kt)和编辑器为准。

[Catalog](../catalog/src/main/kotlin/MainActivity.kt)与[四端联调](Integration_ZH.md)分别验证整应用和渐进接入。发布前在真实设备检查主题、字号、RTL、启动时长、返回取消、透明与玻璃切换、显示模式下拉和媒体隔离。上游代码和许可见 [NOTICE](../NOTICE)。
