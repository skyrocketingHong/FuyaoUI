# 整应用接入与页面规范

[项目说明](../README_ZH.md) · [English](AppDesign.md) · [本地制品与联调](Integration_ZH.md)

应用声明有哪些页面、业务数据是什么、操作发生时调用哪个回调。FuyaoUI 负责将这些信息组合成完整页面。通用界面从库内修改，所有使用同一入口的应用在更新依赖后获得相同行为。单独引用依赖不会替换已有 Activity 和页面。

## 页面位置

| 位置 | 默认内容和操作 |
|---|---|
| 启动 | 系统启动窗口展示本应用图标，随后进入第一项业务页。恢复时沿用原返回栈。 |
| 单一业务页 | 顶栏末端提供设置入口。经典主题通过标题栏菜单进入，不添加主底栏。 |
| 多个业务页 | 按声明顺序展示业务目的地，最后一项固定为设置。年代主题使用顶部标签，现代主题按空间切换底栏和侧栏。 |
| 设置 | 先列应用专属分组，然后依次为个性化、交互与启动、关于。只展示可用功能，保留暂时不可用的偏好。 |
| 设置 → 界面语言 | 个性化分组首项。按[宿主语言配置](Integration_ZH.md#app-language)展示跟随系统和受支持的语言。只修改当前应用。 |
| 设置 → 外观 | 显示模式、纯黑、年代字体与顶部渐进模糊。现代主题点按明暗缩略图切换，自动模式同时展示两种配色。 |
| 设置 → 设计风格 | 多风格应用按经典 Android、Holo、Material Design、Material 3 和小米风格分区，同页点选。源码、注册标识和偏好保持平级。 |
| 设置 → 主题色 | 按能力显示实时配色、色彩来源、手动色、色板及规范说明。 |
| 设置 → 导航与动效 | 多入口现代应用在此选择底栏和返回转场。单入口为“页面动效”，年代主题直接显示动画开关。 |
| 设置 → 调节液态玻璃 | 适用于已接入玻璃模块、主题支持特效且有多个业务目的地的应用。预览有独立选中项，点按和拖动不离开编辑页。 |
| 设置 → 启动屏时长 | 默认 800 ms，可选 0、300、500、800、1000、1500、2000、3000 ms。控制下次新启动的最短显示时间，0 表示不额外等待。 |
| 设置 → 关于 → 开源许可 | 从宿主读取应用图标、名称、版本、构建号和包名。应用可补充介绍、开发者、操作和许可文件。 |
| 详情 | 从列表或设置行进入。隐藏主导航，顶栏仅保留一个标题、返回和相关操作。组件示例与实现信息分区，后者直接展开。 |

## 导航与主题

默认使用 `ThemeCatalog()` 的全部 11 套主题，指定初始风格只传 `default`。一个设置只保留一个语义和提交入口，区分界面风格与输入法皮肤。返回动画可单独关闭。用当前应用的调色板绘制文本，系统和应用选择不同明暗模式时也要清晰。检查没有图标的年代操作是否有可读文字，空操作栏不能出现无内容的菜单。

可滚动面板使用 `FuyaoScrollableSheet`。普通页面、弹层和分栏分别在实际滚动区域绑定 `FuyaoScrollEdge`。背景延伸到屏幕底边，末项按手势区、底栏和输入法的实际占用避让。参数表只接收格式化文字和数值。键盘皮肤、照片和声音预览固定，列表独立滚动。媒体、导出和私密编辑单独隔离。

多入口共用一个横向分页器。点击顶部标签、底栏或侧栏与左右滑动切换同一组页面，设置也是平级页。点按可选 540 ms 滑动或 220 ms 淡化。正文与玻璃拖动逐帧跟手。玻璃拖动预览与正文共用页坐标，取消退回原页。有效点按立即轻触。正文横滑和玻璃拖动各自按实际跨格反馈，快速甩动投向下一格时只反馈一次。读屏在页面停稳后确认选中，重选、恢复位置和动画结束不补震。切换保留各页的搜索、筛选和滚动位置。打开详情才进入下一层，返回时恢复原 Tab，根页返回不会重放 Tab 访问顺序。多选时先退出选择，未保存编辑通过点击目标 Tab 确认离开。主页面内的分组筛选用点按切换，避免截走正文横滑。

Android 2 至 9 的状态栏与导航区都有不透明底色，横屏侧边与无底栏的详情页也要保护。Android 2.0 和 2.2 用浅灰状态栏，2.3 至 4.4 用黑色。Android 5 使用深主色，Android 9 随明暗模式使用深主色或暗色表面，底部延续导航表面。Android 5 和 9 提供默认色与 18 组固定配色。现代主题保留独立的渐进模糊与导航选项。

[关于页](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app/About.kt)沿用 [InstallerX-Revived dev](https://github.com/wxxsfxyzm/InstallerX-Revived/tree/f1750a1cc1381dfa7b94af03fd746a097564227b) 的布局。MD3 和 Expressive 使用可折叠大标题、流动背景卡片和分段列表。miuix 使用动态背景、随滚动淡出的应用标识与原生偏好组。关闭动效时保留信息，着色器不可用时使用主题表面。经典、Holo 和初代 Material 使用对应的标题栏、图标行和连续列表，Material 2 使用居中标识和原生列表。应用提供真实资料与操作，未配置的入口不展示。

### Material 3 设置

组件、预览、设置和业务页都使用同一个标题。常规主页面的标题和操作同排，MD3 单行基准为收起 48 dp、展开 64 dp。子页面返回按钮所在行高 56 dp，展开标题从下方连续移入这一行。长标题测量后增高，缩放过程保持同一字重和语义节点。短窗、大字号空间不足或减少动效时使用紧凑栏。分组外距和外角均为 16 dp，行间连接角 5 dp。分组标题与前置图标对齐，顶部由分组和标题各留 4 dp，标题下留 10 dp。页面使用 `surfaceContainer`，设置行使用 `surfaceBright`。整行点击、开关点击或拖动释放只提交一次，取消和状态恢复不提交。

内建页面提供图标。[目录入口](../catalog/src/main/kotlin/CatalogIcons.kt)按稳定标识选择图标。业务应用可在 `AppEntry` 和 `AppRow` 的开关、选项、复选、单选、输入、滑杆、信息和链接上提供 `materialIcon`，类型为 `ImageVector`。已有图标可以直接传入。装饰图标不单独朗读，其他主题保留原生控件。省略图标时不占空槽。低层调用可使用 `FuyaoSwitchPreference`、`FuyaoChoicePreference`、`FuyaoNavigationPreference` 和 `FuyaoListRow` 的同名参数。

## 接入方式

**新应用**使用 `FuyaoActivity`，可选玻璃版使用 `FuyaoGlassActivity`。已有 Activity 可直接在其 Compose 内容中调用 `FuyaoApp`，传入应用独立的偏好存储和 `AppSpec`。如需保留已有导航栈，在 `FuyaoTheme` 内使用 `FuyaoScreen` 并传递打开详情和返回回调。只接入风格选择时，使用 `FuyaoStyleHost` 和 `FuyaoStylePreference` 保留宿主配色与业务偏好。一个页面只有一个导航和安全区负责人。

先按[本地制品说明](Integration_ZH.md)生成 Maven 仓库，通过 Gradle 属性 `fuyaoRepository` 指向其 URI。以下单模块示例使用基础库，无需额外声明玻璃、导航或 Material 依赖。把插件和仓库配置合入项目现有的对应位置。示例文案用于说明接口，产品中应使用本地化资源。

全新示例工程使用与 Catalog 相同的 Gradle 堆大小，避免 Release 缩减阶段耗尽默认堆。已有项目保留能通过构建的配置。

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

## 保留业务导航时接入设置

宿主拥有导航图时，将通用页面注册到已有控制器。入口用当前返回栈条目绑定，预览中的旧页面不能接收下一次点击。下例依赖 `liquidglass`。单个工作区可省略 `destinations`。已有偏好事务的宿主将 `change` 替换为自己的提交回调，并在真实存储更新后提供新值。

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

独立接入可直接调用 `FuyaoSettings(store, onBack = close)`。用自定义根布局时，`Content()` 放全部设置，`Personalization()` 和 `Interaction()` 放默认分组，`Group(title, …)` 与 `Item(SettingsItem.About)` 用来调整顺序。根布局应在滚动容器外创建，避免同屏嵌套滚动。主页面和设置使用同一份存储、目录和初始值，玻璃参数、返回方向和 `LocalTabAnimation` 随保存更新。

`FuyaoNavigationHost(destinations, state = pager, …)` 负责点击、正文横滑、玻璃拖动与侧栏。给定 `intercept` 时，由宿主决定是否允许离开草稿。默认不登记整页采样，只通过 `safeToRecord` 允许已确认安全的页面。二级标签使用 `FuyaoTabs` 和 `FuyaoPager`。独立导航也可提供 `selected`、`onNavigate` 和可选的连续 `page` 坐标。

### 单一标题与滚动边缘

`FuyaoScaffold` 实测系统边缘和 `FuyaoTopAppBar`。将返回的 `padding` 传给 `FuyaoPage` 或 `FuyaoLazyPage` 的内容内距。自有列表在同一视口使用 `Modifier.FuyaoScrollEdge(padding.calculateTopPadding(), state)`。不要给外层重复添加状态栏占位。滚入后模糊覆盖至状态栏最上沿，向栏下 32 dp 内连续淡出。列表中段停住时仍有模糊，回顶归零。标题、操作和固定预览始终清晰。

`FuyaoGlassActivity` 自动提供玻璃按钮。既有入口可通过 `FuyaoGlassNavigation` 或 `LocalGlassButtonFactory` 提供 `rememberGlassButtonEffect()`。工具栏使用 `FuyaoToolbarAction`，44 dp 镜片保留 48 dp 点击区。单入口可在页面动效里开关顶部玻璃。含原图、相机、导出、敏感编辑或多个独立视口时，在相应层关闭采样。取色首页的 48 dp 小标题和取色区固定，只有结果列表滚动。

## 页面与交互

- [页面模型](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app/Model.kt)提供目录、分组表单、分页、加载、空态、错误和专用工作区。`AppEntry.id`、页面及行标识应稳定且在各自范围内唯一。目录查询、筛选、选择和回顶由库处理。详情工厂只描述页面，避免在构建时发起请求或提交数据。
- `PageBody.Form(compareStyles = true, details = …)` 为每个面板单独保存预览风格。只有样例进入局部主题。选择器、标题和常显的实现信息使用宿主主题，设计目标按面板风格更新。组件页启动屏时长使用独立值，正式设置使用应用存储。
- 单选面板的列表延伸至底边，手势安全区进末项内距。标题、分组和选项保持同一起点。滑杆标题和数值按基线对齐，轨道独享至少 48 dp 触控高度。关闭模糊或禁止采样时，裁剪滑入标题区的正文。
- 表单使用 `AppRow` 声明开关、复选、单选、选项、输入、滑杆、信息、入口和按钮。控件显示宿主传入的值，回调交给宿主校验和保存。即时设置不要求额外保存。编辑中保留无效中间值和错误提示。破坏性操作提供确认文案，未保存页面提供 `discard` 操作。
- `FuyaoPage`、`FuyaoLazyPage` 及库内可滚动的单选面板在滚动容器上调用 `scrollEndHaptic()`。惯性滚动抵达边界时按系统偏好反馈。保持在边缘、短页和恢复位置不需要额外振动。miuix 使用单层回弹。自有列表传入 `ScrollState` 或 `LazyListState` 的 `FuyaoScrollEdge` 重载已包含触边反馈。只传距离函数时由宿主处理触觉。
- MD3、miuix 目录搜索仅对前台有焦点的新无结果查询提示一次。自行管理搜索结果时，可向 `FuyaoSearchField` 传入当前查询对应的 `resultsEmpty`，加载中保持关闭。
- 先关闭输入法、弹层和选择模式，再处理页面返回。系统手势预览真实上一页，取消不改草稿。界面状态恢复与业务提交分离。关闭动效不影响保存和路由。
- `PageBody.Workspace` 用于取色、媒体等需要独立视口的内容。其参数是已测量的页面内距，应用只消费一次。`AppRow.Custom` 用于库暂时不能表达的局部内容。两者默认不采样，只有确认为普通 SDR 界面的局部内容才可设 `safeUi = true`。禁止登记 HDR、视频、相机和导出画布。
- 同一任务可切换年代、Material 和 miuix 布局。年代页面使用原版资源和连续列表。miuix 页面用 surface 作底色，分组使用 surfaceContainer，卡片外距 12 dp，标题与正文使用相同的 16 dp 内距。搜索、设置行和弹层自行处理内部边界。双栏只扣一次物理边缘，正文与输入法避让放进滚动内容。

## 外观与玻璃调节

浅深色与主题独立保存。MD3 支持标准、中等和高对比度，手动模式支持输入六位 RGB 色值。切换壁纸配色保留手选种子，明确改选预设色时清除自定义覆盖。Android 12 起，MD3 可跟随壁纸。关闭动态配色后恢复上次手动选择，未选择过时用靛蓝。18 种手动色使用各主题的实际配色。MD3 色块展示当前色板与明暗模式，图标预览展示成对的前景色与背景色。miuix 选择壁纸或预设色后才显示色板。纯黑选项只在深色模式生效。

| 色板 | 实际可选的规范 |
|---|---|
| 柔和、鲜明、表现力、中性 | 2021、2025 |
| 单色、彩虹、缤纷、保真、内容 | 2021 |
| CMF | 2026 |

默认使用 2021 规范以延续原有颜色。只有一种规范可用时显示限制原因，恢复到兼容色板时沿用已保存的偏好。各宿主升级时核对自行穷举 `Palette` 的分支。

MD3、Expressive 和 miuix 在“导航与动效”或“页面动效”中提供 miuix、Android、缩放、经典、视差滑动、交叉淡化和纵向升降。Android 14 及以上由系统手势驱动真实返回栈。缩放围绕触点高度收圆，前页压暗 50%，取消还原。松手后预留 200 ms 滑出，可跟随手势方向或指定左右。关闭动画时直接切换。专用共享元素可通过 `FuyaoNavHost` 的 `transition` 回调提供变换，返回 `null` 即使用库的转场。

普通底栏、透明底栏、液态玻璃共用一个选择入口。透明底栏单独设置模糊半径和不透明度，模糊严格限于栏内。无安全背景、窗口不合适或硬件不足时回退普通栏。关闭顶部模糊不影响整应用入口下单独设置的底栏模糊。

[玻璃调节](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app/GlassEditor.kt)提供均衡（默认）、清透、磨砂和宽幅晶透四个预设。均衡预设沿用 InstallerX-Revived dev 光效，默认尺寸取自 Locale。栏高 65 dp，指示器内缩 4 dp，左右各 16 dp，上下附加间距均为 0 dp。侧距设为 0 时按标签自动等分，每项至少 76 dp。表面不透明度为 40%，模糊半径 4 dp，底层折射宽度和强度均为 24 dp，按压指示器分别为 10 dp 和 14 dp，色散强度为 0.5。默认长按时指示器从 57 dp 增高至 79 dp，图文放大 20% 并共同折射。固定预览卡可在色彩图案和网格间淡换，标题对齐分组标题，背景铺到屏幕底边。调整底栏尺寸时保持预览高度和列表位置。19 项参数包括按压增高、图文放大、底栏高度、指示器内缩、两侧与上下间距、表面不透明度、模糊、折射宽度与强度、色彩增强、指示器不透明度、按压折射宽度与强度、高光、投影、内阴影、拉伸和色散。已保存的参数优先。与默认效果对照不会清空草稿，可以复制参数、恢复默认值，点击应用后保存并启用。离开未保存的草稿时先确认。范围、单位与默认值以[参数定义](../core/src/main/kotlin/ing/fuyaoskyrocket/ui/GlassStyle.kt)和编辑器为准。

[Catalog](../catalog/src/main/kotlin/MainActivity.kt)与[四端联调](Integration_ZH.md)分别验证整应用和渐进接入。发布前在真实设备检查主题、字号、RTL、启动时长、返回取消、透明与玻璃切换、显示模式下拉和媒体隔离。上游代码和许可见 [NOTICE](../NOTICE)。
