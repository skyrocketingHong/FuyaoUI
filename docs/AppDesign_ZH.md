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
| 设置 → 外观 | 显示模式、年代字体、动画、顶部模糊、配色、导航和设计风格。只显示已装配主题，硬件和主题限制不清除原选择。 |
| 设置 → 调节液态玻璃 | 适用于已接入玻璃模块、主题支持特效且有多个业务目的地的应用。预览有独立选中项，点按和拖动不离开编辑页。 |
| 设置 → 启动屏时长 | 默认 800 ms，可选 0、300、500、800、1000、1500、2000、3000 ms。控制下次新启动的最短显示时间，0 表示不额外等待。 |
| 设置 → 关于 → 开源许可 | 从宿主读取应用图标、名称、版本、构建号和包名。应用可补充介绍、开发者、操作和许可文件。 |
| 详情 | 从列表或设置行进入。隐藏主导航，顶栏仅保留一个标题、返回和相关操作。技术信息可折叠。 |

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
- 先关闭输入法、弹层和选择模式，再处理页面返回。系统手势预览真实上一页，取消不改草稿。界面状态恢复与业务提交分离。关闭动效不影响保存和路由。
- `PageBody.Workspace` 用于取色、媒体等需要独立视口的内容。其参数是已测量的页面内距，应用只消费一次。`AppRow.Custom` 用于库暂时不能表达的局部内容。两者默认不采样，只有确认为普通 SDR 界面的局部内容才可设 `safeUi = true`。禁止登记 HDR、视频、相机和导出画布。
- 同一任务可切换年代、Material 和 miuix 布局。年代页面使用原版资源和连续列表。miuix 页面用 surface 作底色，分组使用 surfaceContainer，卡片外距 12 dp，标题与正文使用相同的 16 dp 内距。搜索、设置行和弹层自行处理内部边界。双栏只扣一次物理边缘，正文与输入法避让放进滚动内容。

## 外观与玻璃调节

浅深色与主题独立保存。支持的主题可用壁纸色、预设色、五种色板、纯黑背景和顶部模糊半径。普通底栏、透明底栏、液态玻璃共用一个选择入口。透明底栏单独设置模糊半径和不透明度。无安全背景、窗口不合适或硬件不足时回退普通栏。关闭顶部模糊不影响整应用入口下单独设置的底栏模糊。

[玻璃调节](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app/GlassEditor.kt)提供原版、清透和磨砂预设。可调底栏高度、指示器内缩、两侧与底部间距、表面不透明度、模糊、折射宽度与强度、色彩增强、指示器不透明度、按压折射宽度与强度、高光、投影、内阴影、拉伸和色散。对照期间切回原版不会清空草稿。可以复制参数、恢复原版，点击应用后保存并启用。离开未保存的草稿时先确认。范围、单位与默认值以[参数定义](../core/src/main/kotlin/ing/fuyaoskyrocket/ui/GlassStyle.kt)和编辑器为准。

[Catalog](../catalog/src/main/kotlin/MainActivity.kt)与[四端联调](Integration_ZH.md)分别验证整应用和渐进接入。发布前在真实设备检查主题、字号、RTL、启动时长、返回取消、透明与玻璃切换、显示模式下拉和媒体隔离。上游代码和许可见 [NOTICE](../NOTICE)。
