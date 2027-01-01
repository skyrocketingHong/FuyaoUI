<p align="center"><a href="Integration.md">English</a> | 简体中文</p>

# 接入、本地发布与验收

相关文档：[项目说明](../README_ZH.md) · [整应用接入与页面规范](AppDesign_ZH.md) · [组件索引](Components_ZH.md)

新增消费端或改动已有页面时，请遵循[跨应用 Android 接入与验收规范](../skills/fuyao-app-ui/SKILL.md#android-contract)，并在真实宿主页面逐项核对适用行为。

## 本地 Maven 发布与四端联调

五个界面库模块以同一版本发布到本地 `build/repository`，坐标组为 `ing.fuyaoskyrocket.ui`，制品名分别为 `core`、`ui`、`mochi`、`liquidglass` 和 `alwave`。务必通过 Gradle 坐标引入，让传递依赖、Compose BOM 与资源一起解析——单独复制一个 AAR 会缺失依赖模块。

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

脚本核对 miuix 编译和运行时版本、公共制品的实际解析版本、宿主动效、预测性返回清单、Keyboard 的 `alwave` 依赖、Release 构建、启动入口、最低 API、打包语言配置和 APK。生成的 `build/consumers/` 目录不含主仓库的私有签名和历史计数，直接安装可能导致降级或签名冲突。验证后可删除该次生成的目录。

### 设置页转场

在同一个 `FuyaoNavHost` 中用 `fuyaoPage` 注册字符串或类型化路由，并将 `SettingsPages` 安装到该导航图。`FuyaoNavigationPreference`、`FuyaoListRow` 和 `AppRow.Link` 会关联点击后同步压入的条目。多操作行可用 `NavigationTitleSource` 包住当前行，调用其提供的打开回调，在标题文字上使用 `Modifier.linkTitle()`。双栏的次要标题用 `UnlinkedTitle` 隔离。外链、弹窗、同页选择和未获准的跳转不登记新条目。

返回样式只控制返回。自定义 `transition` 只用于前进时的共享元素。预览上一页时保留草稿和列表位置，不触发授权、保存或重新导入。用 `rememberTabSelection`、`DisclosureContent`、`MotionPanel` 和 `animateListRow` 处理通用界面动效。`lintFuyaoMotion` 随构建检查应用源码和动画资源。条件式返回保护及系统启动图标仍由应用负责。

设置选项只在主标题文字上绑定过渡。页面切换时必须保留可见来源，直到导航图确认新栈条目。缺少真实标题或没有成功配对时，正文正常淡入。Beta 可通过 `FuyaoTitle` 日志核对配对、边界和进度，不记录标题内容或路由参数。

在生成本地制品后，运行 `./gradlew -p tools/title-tests testDebugUnitTest`。使用独立制品目录时，追加 `-PfuyaoRepository=<仓库 URI>`。该工程只在 JVM 上测试，核对实际点击后的起点、四分之一、二分之一、四分之三和终点坐标，并检查手势取消和预览关闭。真机仍需检查字形可见性、遮挡和 GPU 效果。

### Mochi 接入与回退

`:ui` 在本地发布时自动生成同版本的 `:mochi` 运行时依赖。宿主继续依赖 `ui` 或 `liquidglass`，无需另加官方 AAR。联调未发布的源码时，在上述命令追加 `-PfuyaoStagingRepository=<独立目录的文件 URI>`，宿主用 `-PfuyaoRepository` 指向同一目录。核对编译与运行时实际解析的版本，旧版宿主仍需在联调副本中对齐依赖版本。验证后可删除独立目录。

升级前补齐 `FuyaoStyle.MOCHI`、`ThemeFamily.MOCHI` 和 `AppControlFamily.Mochi` 的穷举分支。宿主若有自有枚举，按名称取交集后构建 `ThemeCatalog`。切换失败或回退旧版时，暂用默认主题，保留 `style` 和 `last_variant.MOCHI`。

[兼容模块](../mochi/build.gradle.kts) 从校验过的 0.7.0 源码包编译，原 AAR 仅提供资源和混淆规则。适配 MaterialKolor 6 的类路径、Compose 的 nativePaint 和宿主行数限制。构建排除[上游声明](../LICENSES/Mochi-THIRD-PARTY-NOTICES.md)中单独授权的液态玻璃实现。局部材质使用 Mochi 背景与模糊，折射由 Kyant 提供。更新上游版本前需复核声明、源码布局和配色测试。

### 四个应用的接入边界

| 应用 | 接入 FuyaoUI 的范围 | 宿主保留的职责 |
| --- | --- | --- |
| **Locale** | 应用、系统语言、配置与设置四页共用分页器和原生标签、底栏或侧栏；全部 13 套主题统一搜索、列表、语言行、单选窗、关于与转场。 | 唯一导航控制器、旧主题标识、外观事务、语言顺序草稿、特权操作、磁贴与来源声明。 |
| **Photos** | 地图、卡片、元数据、色彩与设置共用分页器；设置、镜头页、导入卡、导出质量与关于使用库组件。 | 地图暂未开放占位、HDR/视频/编辑/导出归属、显式安全 SDR 采样，以及全屏照片与镜头名共享元素。 |
| **Color** | `FuyaoGlassActivity` 托管设置与关于；固定 48 dp 标题、9 种色彩空间标签、可滚结果列表和照片信息面板复用库组件。 | 取色算法、放大镜、图像视口、广色域与折叠布局；仅结果列表滚动，无主底栏。 |
| **Keyboard** | 桌面与输入法设置共用启动屏时长；首次安装、引导、设置目录、偏好、滑杆、弹窗、预览标签和关于接入库界面。 | 类型化 Compose 业务路由、Rime 方案部署、剪贴板隐私、按键皮肤、语音与输入法服务；输入法系统栏保持独立。 |

接入要点：

- `FuyaoGlassNavigation` 统一提供顶部玻璃按钮与可选底栏（多页应用把同一份目的地列表传给导航和设置；各应用均单独提供顶部开关，单工作区不展示底栏设置）。
- Locale 通过 `SettingsPages` 保留偏好提交与错误反馈；Photos 将设置路由并入现有导航图；Keyboard 首次安装可嵌入 `FuyaoSettings`，初始化完成后用 `SettingsPages` 与业务页共用同一导航图；Color 和 Catalog 直接使用整应用入口。Catalog 提供 13 套主题。选择器仅展示应用与库共同支持的风格。
- 新增的 `FuyaoStyle.MIUIX_OS4` 与 `MIUIX` 共用 `ThemeFamily.MIUIX`。使用穷举 `when` 的宿主需补齐新分支，存储继续使用名称。
- `ui` 将 OS4 渲染器限定在 API 33 及以上，并在[库清单](../ui/src/main/AndroidManifest.xml)中仅为 `miuix-blur` 声明合并例外。升级时复核 Glass 和 Blur 的最低版本、API 调用、宿主清单与 Android 8 的回退测试。
- 保持 miuix 编译与运行时版本一致（Locale 同步 UI/符号/模糊模块且 Kotlin 元数据仅放 KSP；Photos 通过公共主题使用 MaterialKolor）。
- Photos 和 Locale 使用 `:app:assembleDebug` 构建可调试的独立 Beta 包。手动安装前核对包名、ABI、签名和版本码，禁止卸载清数据或强制降级。

## 共享控件与升级检查

- **业务控件**：状态与回调留在宿主。表单用 `FuyaoFormField`（保留键盘类型与校验），短表用 `FuyaoValueTable`，独立面板用 `FuyaoValueSheet`，原生保存弹窗内可嵌 `FuyaoSheetViewport`。标题高度与底部避让只传给列表 `contentPadding` 一次。
- **关于与动效**：绑定单一 `About` 模型（`version`、`projectUrl`、`features`、`usage`、`buildInfo`、`credits`、`sections`、`licenses`、`loadLibraries`），核对搜索、分组、多许可选择与滚动恢复；宿主专属手势与动效通过 `SettingsPages.motionOptions` 传入。
- APK 插件写入产品版本、应用仓库的提交哈希和构建时间。关于页从安装包读取其余字段，按应用语言和本地时区显示时间。使用源码归档时可通过 `-PbuildCommitHash` 传入已核验的完整哈希，缺失时隐藏该行。`-PbuildTimestamp` 接受 Unix 时间戳，单位为毫秒。
- **ALWave**：使用固定 Kotlin 快照构建，普通消费端无需同级音频仓库；核对 Release 包只有显式引入方才打包分析器，录音权限由使用方声明。
- **接口升级**：四个模块需保持同版本并重新编译消费端。`SettingsScope` 内部构造参数已变更，请经由 `FuyaoSettings` 或 `SettingsPages.rows(entry)` 获取；穷举枚举的 `when` 分支请补齐末尾新增的 `SettingsItem.Language` 与 `BackAnimation.Disabled`（旧项顺序不变）。

## 年代资源

公共资源位于 `ui/src/main/res`，应用直接引用 `ing.fuyaoskyrocket.ui.R`。运行 `python3 tools/assets.py` 核对清单和 2,682 份文件。原始目录、摘要、许可、命名空间调整和 XML 转换记录见[资源清单](assets/manifest.json)。`tools/import_android_theme.py` 按各年代的导入规格在 `build/theme-import` 复现上游素材，不覆盖运行时资源。历史导入基线由 `tools/assets.py` 固定，不随应用接入提交变化。

<a id="packaging"></a>
## 打包与发布

本地发布 `core` 时会同时生成共享打包插件和 `diagnostics` 调试库。复制本地仓库时保留整个 `build/repository`。应用通过 `ing.fuyaoskyrocket.ui.apk` 插件生成四种 ABI 和一个全架构包。按对应目录的 `output-metadata.json` 选包，同一轮构建中的架构和变体共用一次编号。已有历史编号时，保留各主仓库的 `.build-counter`。在全新机器上可用 `-PfuyaoBuildFloor=<最小序号>` 接续已用序号，不能回拨计数。

| 类型 | 包名后缀 | 签名与用途 |
|---|---|---|
| release | 无 | 发布证书，正式版 |
| debug | .beta | 独立开发证书，应用名加 Beta |

本地默认打包签名 Beta（Gradle 的 debug 变体），仅按明确要求或正式发布流程构建 Release。推送到 `main`、`beta`、`beta/**` 或推送 `vY.M.P-beta…` 标签时，GitHub Actions 仅打包可调试的签名 Beta，产物保存在 Actions，不创建 Release。只有正式版本标签 `vY.M.P` 进入发布流程。 通过 `./gradlew :catalog:assembleDebug` 生成 Beta 包，再用 `python3 tools/android_ci.py check FuyaoUI . beta` 验签。需设置 `ANDROID_HOME`。缺少正式签名配置时的本机开发证书回退只供测试。

### 新应用接入与换版

以 [Catalog](../catalog/build.gradle.kts) 为参考，向 `fuyaoApk.productVersion` 传完整 SemVer。Gradle 根目录的 [build-baseline.properties](../build-baseline.properties) 记录上次正式版本、构建号、累计计数和版本码。若已有跨平台配置，用 `fuyaoApk.baselineFile` 指定同样的四项。不要把本机迁移起点当作正式发布证明。

插件加锁预约一次序号。上次正式序号为 r，第 k 批 n=r+k−1，Beta 使用原 Train 拼接 9 和 n。升版后单独运行 `assembleRelease` 或 `bundleRelease` 复用最后一批预约。两渠道一起构建时共同预约新一批。正式版字母按目标版本的 M 计算，0 对应 A，1 对应 B，25 对应 Z，26 对应 AA。同年禁止倒退。补丁版用 n（至少 r+1），即使纠正历史字母也保留序号。升功能版或换年时使用本周期批次数，换年数字加一、字母回到 A。未升产品版本的本地 Release 试包用 n+1。源版本和 Train 不从应用名称反推。

APK 的 `versionName` 保存完整 Build Number。FuyaoUI 公共“关于”页读取它与插件提供的产品版本，展示为“产品版本 (构建号)”。`versionCode` 只供 Android 比较安装顺序，低五位与构建号数字部分一致，包含 Beta 标记。以上次正式版本码整除 100000 为基数，Beta 和同版试包取下一档，升版正式包再进一档。同一包名的版本码须递增。n 超过 9999 或版本码超过 2100000000 时中止，先规划迁移。

确认正式发布后，按同一份回执更新 `LAST_VERSION`、`LAST_BUILD`、`LAST_COUNTER`、`LAST_CODE`。累计计数取该次预约值，即原累计基线加 n−r+1。保留 `.build-counter`，不因重试回拨。

发布前在 FuyaoUI 根目录运行 `python3 tools/android_ci.py baseline FuyaoUI . --tag vY.M.P`，将标签替换为实际目标。核对其他宿主时将仓库名与路径替换为对应的 GitHub 项目名和仓库根目录。命令通过已登录的 GitHub CLI 核对最近正式 Release 的标签源码、两渠道全部附件和摘要。基线不一致或版本倒退时停止发布。确认发布后，去掉 `--tag vY.M.P` 并加 `--write` 同步四项，复查差异后提交。保留历史构建号、Apple 计数和本机预约。

### GitHub Actions

手动构建默认选择 Beta，也可选 Release 或两者。仅签名步骤接触该渠道所需的密钥。正式标签校验版本后发布签名正式版、Beta 和 SHA256SUMS。Keyboard 另须核对草稿、提交、原生组件及摘要。

为每个应用仓库分别配置下面两套身份。不要提交密钥文件，也不要在构建日志输出凭据。

| GitHub 配置 | 正式版 | Beta |
|---|---|---|
| Secret，Base64 密钥库 | RELEASE_KEYSTORE_BASE64 | DEBUG_KEYSTORE_BASE64 |
| Secret，密钥库密码 | RELEASE_STORE_PASSWORD | DEBUG_STORE_PASSWORD |
| Secret，别名 | RELEASE_KEY_ALIAS | DEBUG_KEY_ALIAS |
| Secret，私钥密码 | RELEASE_KEY_PASSWORD | DEBUG_KEY_PASSWORD |
| Variable，证书 SHA-256 | RELEASE_CERT_SHA256 | DEBUG_CERT_SHA256 |

CI 在编译结束后按包分别签名，并检查真实清单、证书、ABI、调试组件和 16 KB 对齐。证书缺失、指纹不符或两套身份相同时停止交付。工作流按发布基线和运行号预约，仓库变量 `ANDROID_BUILD_BASE` 加运行号提供额外的序号下限。首次配置或更换工作流时，按已发布和本地已分配的最高序号设定该变量，检查覆盖安装兼容性。

<a id="app-language"></a>
## 本应用界面语言

`FuyaoApp`、`FuyaoSettings` 与 `SettingsPages.rows(entry).Content()` 默认把“界面语言”放在个性化分组首位。自定义布局中使用 `Item(SettingsItem.Language)` 或 `FuyaoAppLanguagePreference()`（每页仅放一处）。若宿主声明的语言少于两种，该行自动隐藏；依赖库自带的翻译不会混入选项。

使用 `FuyaoAppLanguagePreference(showRegionFlags = true)` 显示地区旗帜。对于没有地区的语言，徽标使用 ICU 推荐的地区，保存时沿用原标签。业务语言列表可在 `FuyaoChoicePreference` 的 `optionLeading` 中调用 `FuyaoLocaleBadge`。选项和当前值共用标记，关闭选择面板后再提交。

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

- **只读检查**：`checkUpstream` 只写入生成目录——`build/upstream/report.json`（区分宿主声明与锁文件解析值）和 `catalog/build/generated/updates/affected.txt`（供 Catalog 筛选受影响组件）。全量检查汇总[宿主依赖记录](../registry/host-dependencies.json)及已登记的库、测试和编译器坐标（`hosts` 和 `transitive` 可查看补充报告，宿主专用项仅跟踪）。离线或查询失败会记录原因与上次结果，不能作为升版依据。
- **执行更新**：使用最近一次在线检查的结果运行 `./gradlew updateUpstream -Pversions=GROUP=VERSION`（多组用半角逗号分隔）。默认仅输出差异预览；显式附加 `-PapplyUpdate=true` 后才会在临时副本中验证并只写回版本目录、生成索引、校验元数据与锁文件（跨主版本需加 `-PcrossMajor=true`）。Compose 跟随 BOM，miuix 逐项校验已登记制品；合并前务必核对依赖与公开 API 变化，并复核 Gradle 新生成摘要的上游来源。
- **安全回退**：验证失败不会改动源码。只要 `build/upstream` 中的回退记录还在，执行 `./gradlew rollbackUpstream` 即可恢复上次更新（若受影响文件已有后续手动改动，脚本会自动停止避免覆盖）。所有任务都不会自动提交、推送或上传制品。

## 真机验收清单

构建检查、真机交互验收与对外发布分开记录（目标规范见[页面规范](AppDesign_ZH.md)与[组件映射表](组件映射.csv)）。发版前重点核对：

- **系统与基础适配**：覆盖 API 26、30、31、33+，核对启动图标、日夜切换、单次外部 Intent、文字排布、开关拖动、焦点恢复、RTL、大字号、折叠屏、横竖屏旋转与减少动效。
- **顶部边缘与滚动**：将高对比列表滚到状态栏下方，确认最顶行像素仍呈模糊背景；检查标题留白、顶栏按钮、底栏外侧、首尾项可达性、底栏快速反向、HDR 采样隔离与导出像素一致。
- **Catalog 主题对照**：滚动后打开同一组件，横向对照经典底部多选面板、Holo 上下文栏、KitKat 暗色栏、Lollipop 工具栏、Material 2 连续行、Material You 分组、Expressive 分段行及 miuix 原生偏好行；测试年代字体（拉丁字母、数字、中文回退与重启恢复）和预测性返回（半滑取消后再完整返回，确认草稿与列表位置不丢）。
- **导航、预览与玻璃**：左右滑动组件、场景和设置三页（快速反向、取消与独立滚动位置）；在场景页切换风格、修改提醒示例，确认不影响全局主题和启动屏时长；在玻璃调节页核对默认值、调参、对照、复位、取消、重启恢复，以及色彩/网格预览下的标题与底栏对齐。
- **触觉与交互细节**：长列表快甩至首尾并离开再回顶，检查系统触觉偏好与短页静音；核对 MD3 图标与开关勾叉、动态色、受限色板、7 种返回动效与关闭选项、折叠标题、无结果搜索提示，以及玻璃标签轻触（仅在有效点按与实际跨格时轻触，重选、复原与动画结束不补震，无障碍选中状态在落定时更新）。
- **回退保护**：保留宿主原提交；若验收不通过，直接删除联调目录并沿用原依赖，不清除未知偏好或用户草稿。

## 单项删除和排序

在列表外调用 `rememberDeleteEffects(rows.map { it.id })`，将 `Modifier.deleteViewport(effects)` 挂到滚动视口，将 `Modifier.deleteRow(effects, row.id)` 放在行背景和裁切之前。确认单项删除后先调用 `effects.capture(row.id)`，随即执行原业务操作。可传入 `category` 和 `brand` 颜色。固定配色默认读取宿主的 `@color/fuyao_delete_brand`。撤销或失败时可调用 `effects.cancel(row.id)`。稳定 ID 消失才播放，恢复后自动取消。筛选结果和临时加载态不能代替真实数据。批量和滑动操作保留原流程。

关闭预览时，将 `deleteViewport` 留在照片和空态共用的容器上。确认当前会话和照片后，调用 `effects.capturePreview(id, boundsInWindow) { snapshot }`，只提供当前可见预览的独立 SDR 副本。不要读取 HDR 原片、视频、私密界面或导出画布。随后立即关闭会话。标识从真实集合消失后只播放一次，切换工作区或重新导入时调用 `cancel(id)`。这一路径不会移动列表邻项，也不会播报删除文件。

原生网格在绑定行中用 `privateContent = true` 禁止 Compose 录制，核实当前绑定后用 `captureView(id, child, privateContent)` 指定该行是否允许截图，滚动回调传入实际像素增量。私密内容始终传 `true`。每个视口最多同时播放三个完整效果。燃烧、焰羽与热浪要求 Android 13 及硬件加速。系统关闭动画时直接移除。

稳定键排序行放入 `FuyaoReorderGroup`。在 Catalog 的列表页验证反向拖动、取消、单步移动、无障碍操作和撤销。

需要跨多行拖动时，给 `FuyaoReorderGroup` 传入页面滚动状态和内容内距，将返回的修饰符挂到滚动页面。为 `FuyaoReorderRow` 设置稳定键、摘要和前置手柄。手柄单独处理拖动和辅助功能操作，行正文可处理点按和长按。松手时只提交一次相对移动，取消时顺序保持不变。
