<p align="center"><a href="AppDesign.md">English</a> | 简体中文</p>

# 整应用接入与页面规范

相关文档：[项目说明](../README_ZH.md)、[接入、本地发布与验收](Integration_ZH.md)

宿主应用只需声明页面结构、业务数据和事件回调，由 FuyaoUI 负责拼装界面。更新共享库后，所有接入同一入口的应用会同步获得一致行为；仅添加依赖不会替换已有的 Activity 或页面。

## 皮肤装配与状态

应用声明页面和事件。每个主题作用域通过 [SkinProvider.kt](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/SkinProvider.kt) 将控件家族关联到 [渲染接口](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/component/SkinRenderers.kt)。同一家族可以复用绘制代码，各主题仍保留自己的资源、字体和度量。普通页面与组件只消费语义角色和能力。在 [SkinCatalog.kt](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/SkinCatalog.kt) 声明新风格的能力和简介。选择器按稳定 ID 查找本地化说明，分组不改变存储键。

目录按条目 ID 建立懒加载项，首尾圆角由皮肤处理。切换皮肤后检查滚动锚点、搜索、多选、输入和待确认操作。Catalog 的两个预览面板分别保存样例状态。密码只存于内存，预览不登记为玻璃背景。实现信息常显并汇总所有成员的接口、源码、依赖和验收条件。

Mochi 通过原生滚动模糊、局部背景和 Kyant 镜片绘制顶栏。启用镜片且存在安全来源时，同窗菜单、对话框和面板可复用该图层。独立窗口、动态合并轮廓及未批准的视口使用原生底色。关闭自动整窗取色，禁止重复叠加滚动边缘效果。底栏沿用 Photos 组件。柔光预设只在选用后生效，保留均衡默认值和原有 19 项参数。

## 页面位置与内建界面

| 位置 | 默认内容与行为 |
| --- | --- |
| **启动** | 系统启动窗口展示本应用图标；冷启动进入首个业务页，进程恢复保留原返回栈。 |
| **单一业务页** | 设置位于顶栏末端（年代主题位于标题栏菜单），不显示主底栏。 |
| **多个业务页** | 按声明顺序排列业务目的地，最后固定为设置；年代主题用顶部标签，现代主题随宽度切换底栏或侧栏。 |
| **设置** | 依次展示应用专属分组、**个性化**、**交互与启动**、**关于**；暂时不可用的选项保留已存偏好。 |
| **设置 → 界面语言** | 个性化分组首项，列出**跟随系统**与[宿主声明的语言](Integration_ZH.md#app-language)，仅作用于当前应用。 |
| **设置 → 外观** | 显示模式（点击缩略图切换，自动模式同时预览明暗）、纯黑、年代字体与顶部渐进模糊。 |
| **设置 → 设计风格** | 所有已装主题平铺在同一页，按经典 Android、Holo、Material Design、Material 3 和小米风格分组，标识、源码与偏好保持平级。 |
| **设置 → 主题色** | 按主题能力提供实时色块、壁纸或手动色源、色板和颜色规范说明。 |
| **设置 → 导航与动效** | 多入口现代应用配置底栏样式与返回转场（单入口称“页面动效”，年代主题提供动画总开关与删除动效）。 |
| **设置 → 调节液态玻璃** | 接入 `liquidglass`、当前主题支持且含多个业务页时可用；预览区拥有独立选中项，操作不跳出编辑页。 |
| **设置 → 启动屏时长** | 默认 `800 ms`（可选 `0`、`300`、`500`、`800`、`1000`、`1500`、`2000`、`3000 ms`），控制下次冷启动或温启动新窗口的最短停留时间，`0` 表示不额外等待。 |
| **设置 → 关于 → 许可与致谢** | 公共页展示应用信息、功能说明、使用说明和构建信息。构建信息依次显示APK 保存的完整构建号、最低和目标 SDK、完整 Git 哈希及构建时间。宿主只通过 `buildInfo` 追加专用字段。项目来源、`credits`、原生库及许可文件集中在可搜索目录。 |
| **详情页** | 从列表或设置行进入，隐藏主导航，仅保留单个标题、返回和相关操作；组件样例与常展开的实现说明分区展示。 |

## 导航、主题与 Material 3 设置

### 分页导航、年代主题与关于页

- **Miuix OS4** 与原有 Miuix 在小米风格分组内并列。Android 13 起，标准和透明模式使用悬浮底栏，宽窗使用独立侧栏。禁用目的地或底栏按钮空间不足时使用普通 Miuix 导航。液态玻璃模式沿用 Photos 底栏。顶栏沿用单标题和共享按钮，仅用已授权的正文图层绘制镜片。同窗弹窗、面板和下拉选项可复用该图层，无来源时使用实色。嵌套预览与独立窗口使用原生窗口控件。
- **Mochi** 使用 `MochiHostTheme`、连续曲率圆角、原生分组列表与开关。默认使用 Mochi 青绿色，支持系统壁纸色、预设种子、六种调色板、对比度和深色纯黑。暂不支持的调色板仅在显示时回退到 Tonal。用固定标题、收起标题、关闭玻璃、双栏与局部预览核对状态和触觉反馈。
- **主题默认项**：默认通过 `ThemeCatalog()` 暴露全部 13 套主题（仅改初始风格时传 `default`）。每个偏好只保留单一控件和提交路径；界面主题与输入法皮肤分开；支持单独关闭返回动效；验证系统与应用相反明暗模式下的可读性；无图标年代操作需配文字，空操作栏不显示空菜单。
- **弹层与安全区**：可滚面板使用 `FuyaoScrollableSheet`，并将 `FuyaoScrollEdge` 绑定到实际滚动视口。背景铺至屏幕边缘，手势区、底栏和输入法留白放在滚动内容内部。键盘、照片与频谱预览固定在上方，媒体、导出和私密编辑默认排除在采样之外。
- **横向分页器**：主页面（含设置）共用一个横向分页器，点按切换可选 `540 ms` 滑动或 `220 ms` 淡化，正文横滑与玻璃拖动逐帧跟手且共用页坐标，取消即回退原页。有效点按即时轻触，横滑或玻璃拖动每次实际跨格轻触一次（含快速甩入下一格），重选、复原与动画结束保持静音，无障碍选中态在页面停稳后更新。各页独立记住搜索、筛选和滚动位置；详情返回原 Tab，根页返回不重放 Tab 历史。离页前先退多选，未保存草稿点击目标 Tab 确认离开，页内分组筛选仅响应点按以免抢走正文横滑。
- **Android 2 至 9 系统栏**：状态栏和导航区保留不透明底色（含横屏侧栏和无底栏详情页）：2.0/2.2 用浅灰状态栏，2.3 至 4.4 用黑色，5.0 用深主色，9 随明暗用深主色或暗色表面并延续导航区。Android 5 与 9 提供默认色加 18 组固定配色；现代主题保留独立的模糊与导航设置。
- **关于页**：[About.kt](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app/About.kt) 适配自 [InstallerX-Revived dev](https://github.com/wxxsfxyzm/InstallerX-Revived/tree/f1750a1cc1381dfa7b94af03fd746a097564227b)。MD3 和 Expressive 采用可折叠大标题、流动卡片和分段列表；Miuix 采用动态背景、随滚动淡出的标识与原生偏好组（减少动效时保留信息，不支持着色器时回退主题表面）。经典/Holo/Lollipop 使用各年代标题栏与连续列表，Material 2 使用居中标识与原生列表。仅传入真实宿主资料，未配置项不显示。

### Material 3 设置尺寸与图标

- 每个主页面与子页面保持单一语义标题和稳定字重：单行 MD3 根页基准为收起 `48 dp`、展开 `64 dp`（操作按钮同排），子页面标题连续移入 `56 dp` 返回行。长标题自动测高，短窗口、大字号或减少动效自动切为紧凑栏。
- 设置分组采用 `16 dp` 外边距与外圆角、`5 dp` 行间连接角；分组标题与前置图标对齐（上方 `4 dp + 4 dp`，下方 `10 dp`）。页面底色用 `surfaceContainer`，设置行用 `surfaceBright`。整行点击、开关点击或拖动松手只提交一次，取消和状态恢复不提交。
- 内建页面自带图标（[CatalogIcons.kt](../catalog/src/main/kotlin/CatalogIcons.kt)）。宿主可在 `AppEntry`、各类 `AppRow` 或低层控件（`FuyaoSwitchPreference`、`FuyaoChoicePreference`、`FuyaoNavigationPreference`、`FuyaoListRow`）传入可选 `materialIcon: ImageVector`。装饰图标不单独朗读，其他主题沿用原生控件，未传图标不占空位。

- Miuix 使用 `miuix-icons-symbol`，在原生控件的前置槽显示对应符号。保留宿主专用图标和实时预览。慢速下拉时标题先展开，短页回弹按实际位移更新顶部模糊。
- 所有语言的界面文案禁用 U+00B7。补充信息用括注，独立字段分行，状态用短句。共享打包插件在构建时运行 `lintFuyaoCopy`。

## 新应用最小接入示例

新应用继承 `FuyaoActivity`（需要玻璃效果用 `FuyaoGlassActivity`）；已有 Activity 可在 Compose 中直接调用 `FuyaoApp` 传入偏好存储和 `AppSpec`；保留已有路由图时可在 `FuyaoTheme` 内使用 `FuyaoScreen`；仅需风格切换时使用 `FuyaoStyleHost` 与 `FuyaoStylePreference`。同一页面始终只有一个导航与安全区负责人。

先按[接入与验收](Integration_ZH.md)发布本地 Maven 仓库并通过 `-PfuyaoRepository=<uri>` 传入路径。下方单模块示例只需 `ing.fuyaoskyrocket.ui:ui:27.2.1`（正式产品请替换示例文案为本地化资源；新工程沿用 Catalog 的 3 GB Gradle 堆内存以通过 Release 混淆缩减）：

`gradle.properties`

```properties
org.gradle.jvmargs=-Xmx3072m -Dfile.encoding=UTF-8
android.useAndroidX=true
```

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
dependencies { implementation("ing.fuyaoskyrocket.ui:ui:27.2.1") }
```

`src/main/res/values/styles.xml`

```xml
<resources>
    <style name="Theme.Example.Starting" parent="Theme.FuyaoUI.Starting">
        <item name="windowSplashScreenAnimatedIcon">@drawable/ic_launcher_foreground</item>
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

桌面图标与启动前景图分别配置。启动主题使用透明前景图，Android 13 及以上请求温启动图标。独立入口在 `super.onCreate` 前调用 `FuyaoSplashScreen(store, savedInstanceState)`。`FuyaoActivity` 在 `super.onCreate` 前安装一次系统启动屏并使用单调时钟计时，横竖屏重建或恢复时不额外等待；自行调用 Compose 的已有 Activity 需保留启动屏、全屏安全区、系统栏对比度和 `adjustResize` 配置，并将业务设置持久化到宿主存储。

## 在既有导航图中嵌入设置

可将公共设置页直接注册到宿主 `NavController`，并用当前返回栈条目绑定列表项，避免预组合中的旧页面误收点击（示例使用 `liquidglass`，单工作区省略 `destinations`）：

```kotlin
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.navigation.compose.rememberNavController
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.app.*
import ing.fuyaoskyrocket.ui.component.FuyaoSettingsPage
import ing.fuyaoskyrocket.ui.glass.FuyaoGlassNavigation

@Composable
fun Preferences(store: SharedPreferences, catalog: ThemeCatalog, destinations: List<Destination>) {
    FuyaoAppearanceHost(store, catalog, Appearance(blur = true)) { value, change ->
        FuyaoGlassNavigation { bar ->
            val nav = rememberNavController()
            val pages = SettingsPages(nav, store, catalog, value, change, destinations, bar)
            FuyaoNavHost(nav, "preferences") {
                pages.install(this)
                fuyaoPage("preferences") { entry ->
                    FuyaoSettingsPage("Settings") { pages.rows(entry).Content() }
                }
            }
        }
    }
}
```

- 独立设置页可直接调用 `FuyaoSettings(store, onBack = close)`；自定义设置首页可在滚动容器外按需组合 `Content()`、`Personalization()`、`Interaction()`、`Group(title, …)` 或 `Item(SettingsItem.About)`。页面和设置共用同一份存储、目录和默认值，以同步玻璃参数、返回方向和 `LocalTabAnimation`。
- `FuyaoNavigationHost(destinations, state = pager, …)` 统一处理点按、横滑、玻璃拖动与侧栏；用 `intercept` 保护未保存草稿，用 `safeToRecord` 显式放行可采样页面（整页采样默认关闭）。二级标签使用 `FuyaoTabs` 与 `FuyaoPager`。

### 单一标题与顶部滚动边缘

- `FuyaoScaffold` 统一测量系统边栏和 `FuyaoTopAppBar`，把返回的 `padding` 传给 `FuyaoPage` 或 `FuyaoLazyPage` 即可（自有列表在同一视口加 `Modifier.FuyaoScrollEdge(padding.calculateTopPadding(), state)`，不要重复留状态栏间距）。
- 顶部模糊向上延伸至状态栏最顶行像素，在顶栏下方 `32 dp` 内渐隐，停在列表中段时保持生效、回顶归零；标题、顶栏操作和固定预览始终清晰。
- 玻璃按钮由 `FuyaoGlassActivity`、`FuyaoGlassNavigation` 或 `LocalGlassButtonFactory`（`rememberGlassButtonEffect()`）提供；`FuyaoToolbarAction` 为 `44 dp` 镜片保留 `48 dp` 触控区。支持的主题默认开启顶部玻璃。动效设置中的“顶部液态玻璃按钮”单独控制 `Appearance.toolbarGlass`，切换底栏、模糊或动画不会联动。固定键盘预览使用收缩标题。私密视口只使用主题底色绘制按钮。禁止采样 HDR 原图、相机、视频、导出画布、私密编辑区或多个独立视口。

## 页面模型与交互规则

- **页面类型**：[Model.kt](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app/Model.kt) 提供目录、分组表单、分页、加载、空态、错误与独立工作区（`Workspace`）。页面、行和目录项 ID 需保持稳定唯一；详情工厂只负责声明界面，不要在构造时触发网络请求或数据提交。
- **双栏风格对比**：`PageBody.Form(compareStyles = true, details = …)` 为每个面板独立保存预览风格，仅样例本身进入局部主题，选择器、标题与常展开实现信息保持宿主风格。
- **弹层、滑杆与表单**：单选列表延伸至底边并把手势区放进末项内距；滑杆文字按基线对齐，轨道独享至少 `48 dp` 触控高度；无模糊时裁掉滚入标题区的文字。`AppRow` 把校验和持久化交给宿主，编辑时保留非法中间值与提示，破坏性操作和脏页面配确认弹窗与 `discard`。
- **触觉与搜索**：`FuyaoPage`、`FuyaoLazyPage`、可滚单选面板及带滚动状态的 `FuyaoScrollEdge` 均在快甩抵边时调用 `scrollEndHaptic()`（按系统触觉偏好执行，抵边按住、短页和恢复位置不额外震动，Miuix 使用单层回弹）。MD3 与 Miuix 目录搜索对前台聚焦的新空结果仅提示一次（自管结果时把 `resultsEmpty` 传给 `FuyaoSearchField`，加载中保持关闭）。
- **返回与工作区**：离页前先收起输入法、弹层与多选；预测性返回预览真实上一页，取消保留草稿。`PageBody.Workspace` 和 `AppRow.Custom` 默认不采样，仅确认为安全 SDR 控件时可设 `safeUi = true`。
- **主题布局差异**：年代主题用原版资源与连续列表；Miuix 页面底色用 `surface`、分组用 `surfaceContainer`、`12 dp` 外距及 `16 dp` 标题/行内距；双栏布局只扣除一次物理边缘。

## 外观、返回动效与液态玻璃调节

- **配色与对比度**：深浅模式与设计风格独立保存，纯黑仅在深色模式生效。MD3 支持 6 位 RGB 十六进制种子、标准/中等/高对比度、18 种手动色和 Android 12+ 壁纸动态色（关闭动态色恢复上次手动色，首次默认靛蓝；点选预设清除自定义覆盖）。Miuix 在选定壁纸或预设后展示色板。

| 色板 | 支持的颜色规范 |
| --- | --- |
| 柔和、鲜明、表现力、中性 | 2021、2025 |
| 单色、彩虹、缤纷、保真、内容 | 2021 |
| CMF | 2026 |

初始规范保持 `2021` 以延续既有配色；仅支持单一规范的色板会说明原因，并在切回兼容色板时恢复已保存偏好（宿主代码若穷举 `Palette` 请同步检查分支）。

- **返回转场**：MD3、Expressive、Miuix 与 Mochi 提供 **Miuix**、**Android**、**缩放**、**经典**、**视差滑动**、**交叉淡化**、**纵向升降**以及关闭选项。Android 14+ 驱动真实返回栈；**缩放**围绕触点高度收圆、前页压暗 50%、取消还原、松手按 `200 ms` 滑出。照片、镜头名称和应用图标使用 `Modifier.mediaAnchor`，仅在前进时由 `transition` 选择 `mediaEnter()`。所有返回都由库驱动。缩放时标题与页面整体移动，避免浮到圆角裁剪之外。
- **底栏模式**：单一入口切换普通、透明（独立模糊与不透明度，模糊严格裁在栏内）和液态玻璃；空间不足、缺少安全层或硬件不支持时自动回退普通栏，关闭顶部模糊不影响单独配置的底栏模糊。
- **玻璃编辑器**：[GlassEditor.kt](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app/GlassEditor.kt) 内置**均衡**（默认：InstallerX-Revived dev 光效 + Locale 尺寸）、**清透**、**磨砂**、**宽幅晶透**和**柔光**五个预设。均衡默认值：`65 dp` 胶囊高、`4 dp` 内缩、`16 dp` 两侧边距（设为 `0` 时按最宽标签均分，每项至少 `76 dp`）、`0 dp` 附加纵距、`40%` 表面不透明度、`4 dp` 模糊、`24 dp` 底层折射宽度与强度、`10 dp`/`14 dp` 按压指示器折射与 `0.5` 色散，长按时镜片由 `57 dp` 增高至 `79 dp` 并放大图文 `20%`。支持调节全部 **19 项参数**（[GlassStyle.kt](../core/src/main/kotlin/ing/fuyaoskyrocket/ui/GlassStyle.kt)），固定预览卡可在色彩与网格间切换而不晃动列表，支持与默认对照、复制参数、重置与应用（离开未保存草稿前弹出确认）。

完整多页示例、四端联调与许可详情分别见 [Catalog](../catalog/src/main/kotlin/MainActivity.kt)、[接入与验收](Integration_ZH.md)及 [NOTICE](../NOTICE)。
