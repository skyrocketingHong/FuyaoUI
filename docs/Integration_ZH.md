<p align="center"><a href="Integration.md">English</a> | 简体中文</p>

# 接入、本地发布与验收

相关文档：[项目说明](../README_ZH.md) · [整应用接入与页面规范](AppDesign_ZH.md) · [组件索引](Components_ZH.md)

新增消费端或改动已有页面时，请遵循[跨应用 Android 接入与验收规范](../skills/fuyao-app-ui/SKILL.md#android-contract)，并在真实宿主页面逐项核对适用行为。

## 本地 Maven 发布与四端联调

四个库模块以同一版本发布到本地 `build/repository`，坐标组为 `ing.fuyaoskyrocket.ui`，制品名分别为 `core`、`ui`、`liquidglass` 和 `alwave`。务必通过 Gradle 坐标引入，让传递依赖、Compose BOM 与资源一起解析——单独复制一个 AAR 会缺失依赖模块。

- **SDK 要求**：UI 模块需要 `compileSdk 37.2`（仅用 `core` 需 `37.0`）；所有库均声明 `minSdk 26`。

四个应用的接入代码由各自仓库维护。将 FuyaoUI、FuyaoLocale、FuyaoPhotos、FuyaoColorPicker 和 Keyboard 放在同一父目录。首次构建或更新公共库后，在 FuyaoUI 根目录生成本地制品。

```sh
./gradlew :core:publishReleasePublicationToStagingRepository :ui:publishReleasePublicationToStagingRepository :liquidglass:publishReleasePublicationToStagingRepository :alwave:publishReleasePublicationToStagingRepository
```

**供手机安装的 APK 请在应用主仓库构建。** 应用默认读取同级 `FuyaoUI/build/repository`，也可用 `-PfuyaoRepository=<仓库 URI>` 指定其他位置。Locale 和 Photos 使用各自的持久构建计数。覆盖前核对包名、签名和 ABI，确认版本码不低于当前安装。Keyboard 还需核对构建元数据中的源码提交。

以下命令只做隔离验证。可用 `--sources <目录>` 指定仓库父目录，或用 `--repository <目录>` 指定本地 Maven 仓库。

```sh
python3 tools/consumers.py FuyaoLocale
python3 tools/consumers.py FuyaoPhotos
python3 tools/consumers.py FuyaoColorPicker
python3 tools/consumers.py Keyboard
```

[联调脚本](../tools/consumers.py)直接检出或解包各应用已集成 FuyaoUI 的固定提交。更新接入代码后，将 `PINS` 中对应条目指向通过验证的应用提交。Keyboard 使用独立检出，以便元数据插件读取准确的 Git `HEAD`。ALWave 的源码和音频来源由 [tools/alwave.py](../tools/alwave.py) 独立固定。

脚本核对 miuix 编译和运行时版本、三个公共制品、Keyboard 的 `alwave` 依赖、Release 构建、启动入口、最低 API、打包语言配置和 APK。生成的 `build/consumers/` 目录不含主仓库的私有签名和历史计数，直接安装可能导致降级或签名冲突。验证后可删除该次生成的目录。

### 四个应用的接入边界

| 应用 | 接入 FuyaoUI 的范围 | 宿主保留的职责 |
| --- | --- | --- |
| **Locale** | 应用、系统语言、配置与设置四页共用分页器和原生标签、底栏或侧栏；全部 11 套主题统一搜索、列表、语言行、单选窗、关于与转场。 | 唯一导航控制器、旧主题标识、外观事务、语言顺序草稿、特权操作、磁贴与来源声明。 |
| **Photos** | 地图、卡片、元数据、色彩与设置共用分页器；设置、镜头页、导入卡、导出质量与关于使用库组件。 | 地图暂未开放占位、HDR/视频/编辑/导出归属、显式安全 SDR 采样，以及全屏照片与镜头名共享元素。 |
| **Color** | `FuyaoGlassActivity` 托管设置与关于；固定 48 dp 标题、9 种色彩空间标签、可滚结果列表和照片信息面板复用库组件。 | 取色算法、放大镜、图像视口、广色域与折叠布局；仅结果列表滚动，无主底栏。 |
| **Keyboard** | 桌面与输入法设置共用启动屏时长；首次安装、引导、设置目录、偏好、滑杆、弹窗、预览标签和关于接入库界面。 | Fragment 业务路由、Rime 方案部署、剪贴板隐私、按键皮肤、语音与输入法服务；输入法系统栏保持独立。 |

接入要点：

- `FuyaoGlassNavigation` 统一提供顶部玻璃按钮与可选底栏（多页应用把同一份目的地列表传给导航和设置；单工作区应用只展示顶部开关）。
- Locale 通过 `SettingsPages` 保留偏好提交与错误反馈；Photos 将设置路由并入现有导航图；Keyboard 在初始化前后都可嵌入 `FuyaoSettings`；Color 和 Catalog 直接使用整应用入口。四款应用与 Catalog 均支持完整 11 套主题。
- 保持 miuix 编译与运行时版本一致（Locale 同步 UI/符号/模糊模块且 Kotlin 元数据仅放 KSP；Photos 将 MaterialKolor 对齐到 `6.1.0`）。
- 如需在保留调试包名的前提下测试 Release 混淆优化，可对 Photos 或 Locale 执行 `-PfuyaoOptimizedPreview=true :app:assembleDebug`。手动安装前务必核对包名、ABI、签名和版本码，不要卸载覆盖用户数据。

## 共享控件与升级检查

- **业务控件**：状态与回调留在宿主。表单用 `FuyaoFormField`（保留键盘类型与校验），短表用 `FuyaoValueTable`，独立面板用 `FuyaoValueSheet`，原生保存弹窗内可嵌 `FuyaoSheetViewport`。标题高度与底部避让只传给列表 `contentPadding` 一次。
- **关于与动效**：绑定单一 `About` 模型（`version`、`projectUrl`、`sections`、`licenses`、`loadLibraries`），核对搜索、分组、多许可选择与滚动恢复；宿主专属手势与动效通过 `SettingsPages.motionOptions` 传入。
- **ALWave**：使用固定 Kotlin 快照构建，普通消费端无需同级音频仓库；核对 Release 包只有显式引入方才打包分析器，录音权限由使用方声明。
- **接口升级**：四个模块需保持同版本并重新编译消费端。`SettingsScope` 内部构造参数已变更，请经由 `FuyaoSettings` 或 `SettingsPages.rows(entry)` 获取；穷举枚举的 `when` 分支请补齐末尾新增的 `SettingsItem.Language` 与 `BackAnimation.Disabled`（旧项顺序不变）。

## 年代资源

公共资源位于 `ui/src/main/res`，应用直接引用 `ing.fuyaoskyrocket.ui.R`。运行 `python3 tools/assets.py` 核对清单和 2,682 份文件。原始目录、摘要、许可、命名空间调整和 XML 转换记录见[资源清单](assets/manifest.json)。`tools/import_android_theme.py` 按各年代的导入规格在 `build/theme-import` 复现上游素材，不覆盖运行时资源。历史导入基线由 `tools/assets.py` 固定，不随应用接入提交变化。

<a id="app-language"></a>
## 本应用界面语言

`FuyaoApp`、`FuyaoSettings` 与 `SettingsPages.rows(entry).Content()` 默认把“界面语言”放在个性化分组首位。自定义布局中使用 `Item(SettingsItem.Language)` 或 `FuyaoAppLanguagePreference()`（每页仅放一处）。若宿主声明的语言少于两种，该行自动隐藏；依赖库自带的翻译不会混入选项。

1. 在 `res/xml/locales_config.xml` 中声明应用交付的语言：

```xml
<locale-config xmlns:android="http://schemas.android.com/apk/res/android">
    <locale android:name="zh-CN" />
    <locale android:name="en" />
</locale-config>
```

2. 合并到 `<application>` 节点（Android 13+ 使用 `LocaleManager.applicationLocales`，Android 8 至 12L 通过元数据复用同一份 XML；选择“跟随系统”会清除本应用覆盖）：

```xml
<application xmlns:android="http://schemas.android.com/apk/res/android"
    android:localeConfig="@xml/locales_config">
    <meta-data android:name="ing.fuyaoskyrocket.ui.LOCALES"
        android:resource="@xml/locales_config" />
</application>
```

3. `FuyaoActivity` 和 `FuyaoGlassActivity` 已自动处理旧系统上下文；其他宿主需在受影响的 Activity 中覆写 `attachBaseContext`：

```kotlin
import android.content.Context
import androidx.activity.ComponentActivity
import ing.fuyaoskyrocket.ui.component.fuyaoLanguageContext

class HostActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.fuyaoLanguageContext())
    }
}
```

- Locale 使用 `Content { FuyaoAppLanguagePreference(onSelected = commit) }` 保留语言切换事务（弹窗关闭后回调，参数为 `null` 表示跟随系统）；预览直接传入 `languages`、`selected` 与本地回调。
- 系统级语言管理、其他应用的偏好及 Keyboard 输入法方案均与本设置保持独立。
- 验证首次打开、取消、重选、切换、重启与恢复跟随系统；在 MD3 和 miuix 间切换时应保持路由、当前页与滚动位置（不要把控制器放进会随主题重建的容器中）。若使用 App Bundle 分发，请在切换前确保对应语言包已下载，或关闭按语言拆包。

<a id="updates"></a>
## 依赖更新

```sh
./gradlew checkUpstream
./gradlew checkUpstream -Pgroups=miuix,compose
./gradlew --offline checkUpstream -Pgroups=miuix
python3 tools/test_upstream.py
```

- **只读检查**：`checkUpstream` 只写入生成目录——`build/upstream/report.json`（区分宿主声明与锁文件解析值）和 `catalog/build/generated/updates/affected.txt`（供 Catalog 筛选受影响组件）。全量检查汇总[宿主快照](上游版本快照.md)及已登记的库、测试和编译器坐标（`hosts` 和 `transitive` 可查看补充报告，宿主专用项仅跟踪）。离线或查询失败会记录原因与上次结果，不能作为升版依据。
- **执行更新**：使用最近一次在线检查的结果运行 `./gradlew updateUpstream -Pversions=GROUP=VERSION`（多组用半角逗号分隔）。默认仅输出差异预览；显式附加 `-PapplyUpdate=true` 后才会在临时副本中验证并只写回版本目录、生成索引、校验元数据与锁文件（跨主版本需加 `-PcrossMajor=true`）。Compose 跟随 BOM，miuix 逐项校验已登记制品；合并前务必核对依赖与公开 API 变化，并复核 Gradle 新生成摘要的上游来源。
- **安全回退**：验证失败不会改动源码。只要 `build/upstream` 中的回退记录还在，执行 `./gradlew rollbackUpstream` 即可恢复上次更新（若受影响文件已有后续手动改动，脚本会自动停止避免覆盖）。所有任务都不会自动提交、推送或上传制品。

## 真机验收清单

构建检查、真机交互验收与对外发布分开记录（目标规范见[设计与实施方案](../FuyaoUI设计与实施方案.md)与[组件映射表](组件映射.csv)）。发版前重点核对：

- **系统与基础适配**：覆盖 API 26、30、31、33+，核对启动图标、日夜切换、单次外部 Intent、文字排布、开关拖动、焦点恢复、RTL、大字号、折叠屏、横竖屏旋转与减少动效。
- **顶部边缘与滚动**：将高对比列表滚到状态栏下方，确认最顶行像素仍呈模糊背景；检查标题留白、顶栏按钮、底栏外侧、首尾项可达性、底栏快速反向、HDR 采样隔离与导出像素一致。
- **Catalog 主题对照**：滚动后打开同一组件，横向对照经典底部多选面板、Holo 上下文栏、KitKat 暗色栏、Lollipop 工具栏、Material 2 连续行、Material You 分组、Expressive 分段行及 miuix 原生偏好行；测试年代字体（拉丁字母、数字、中文回退与重启恢复）和预测性返回（半滑取消后再完整返回，确认草稿与列表位置不丢）。
- **导航、预览与玻璃**：左右滑动组件、预览和设置三页（快速反向、取消与独立滚动位置）；在预览页切风格、改提醒样例，确认不影响全局主题和启动屏时长；在玻璃调节页核对默认值、调参、对照、复位、取消、重启恢复，以及色彩/网格预览下的标题与底栏对齐。
- **触觉与交互细节**：长列表快甩至首尾并离开再回顶，检查系统触觉偏好与短页静音；核对 MD3 图标与开关勾叉、动态色、受限色板、7 种返回动效与关闭选项、折叠标题、无结果搜索提示，以及玻璃标签轻触（仅在有效点按与实际跨格时轻触，重选、复原与动画结束不补震，无障碍选中状态在落定时更新）。
- **回退保护**：保留宿主原提交；若验收不通过，直接删除联调目录并沿用原依赖，不清除未知偏好或用户草稿。
