# 接入与验收

[项目说明](../README_ZH.md) · [English](Integration.md) · [组件源码](Components_ZH.md)

新应用接入或已有页面改动时，遵循[跨应用 Android 接入与验收规范](../skills/fuyao-app-ui/SKILL.md#android-contract)，在宿主页面逐项核对适用行为。

[整应用接入与页面位置](AppDesign_ZH.md)

## 本地消费

三个制品使用同一版本，组名为 `ing.fuyaoskyrocket.ui`，制品名分别为 `core`、`ui` 和 `liquidglass`。Gradle 仅配置了本地 `build/repository` 仓库。通过 Gradle 坐标接入，以便一并解析传递依赖、Compose BOM 和资源。单独复制一个 AAR 会缺少关联模块。UI 需要 37.2 编译平台，单独使用 core 只需 37.0，所有库的最低安装版本均为 API 26。

联调时，FuyaoUI、四个应用仓库和 AppleLikeWavesKotlin 放在同一父目录下。[联调脚本](../tools/consumers.py)固定了源码提交，也可通过 `--sources` 指定其他父目录。脚本读取 Git 快照，在独立目录应用[接入补丁](../integrations)，不复制私有配置，并核对编译和运行时的 miuix 模块版本、三个 FuyaoUI 制品、Release 构建、入口主题、最低 API 和产物。Keyboard 的构建插件会读取 Git HEAD，因此使用本地独立检出。构建元数据记录原始提交，补丁是另一项构建输入。

```sh
./gradlew :core:publishReleasePublicationToStagingRepository :ui:publishReleasePublicationToStagingRepository :liquidglass:publishReleasePublicationToStagingRepository
python3 tools/consumers.py FuyaoLocale
python3 tools/consumers.py FuyaoPhotos
python3 tools/consumers.py FuyaoColorPicker
python3 tools/consumers.py Keyboard
```

脚本打印本次 `build/consumers` 下的工作目录。核查时同时查看依赖报告和 APK 元数据。补丁应用失败、依赖未解析、最低系统变化或启动入口不符都会中止本次验证。清理时只需移除对应的生成目录。原仓库、已安装应用、原构建计数和用户数据保持不变。隔离构建可能从初始序号开始，并使用本地调试证书，不能作为生产更新分发。

| 应用 | 接入页面和控件 | 宿主保留的行为 |
|---|---|---|
| Locale | 应用、系统语言、配置和设置四页共用分页和原生底栏、玻璃栏或侧栏。11 套主题，统一搜索、列表、语言行、单选窗口、关于和导航转场。 | 保留唯一导航栈、旧主题标识、外观事务、语言顺序草稿、特权操作、磁贴和项目声明。 |
| Photos | 地图、卡片、元数据、色彩和设置共用分页。普通设置、镜头页、导入卡、导出质量和关于使用公共组件。 | 地图沿用尚未开放的说明。原图、HDR、视频、导出和编辑由宿主管理，仅登记安全的 SDR 背景与控件。全屏照片和镜头名称保留共享元素。 |
| Color | `FuyaoGlassActivity` 生成设置、外观和关于。取色首页固定 48 dp 标题，九种色彩空间共用滑动标签、结果列表和照片信息面板。 | 保留取色算法、放大镜、图像视口、广色域及折叠布局。只滚动结果，无主底栏。 |
| Keyboard | 桌面和输入法设置入口共用启动时长。首次安装、引导、设置目录、偏好、滑杆、单选、编辑窗口、预览标签和关于接入公共界面。 | 保留基于 Fragment 的业务路由、方案部署、剪贴板隐私、按键皮肤、语音和输入服务。应用导航不替换输入法系统栏。 |

使用 `FuyaoGlassNavigation` 统一提供顶部玻璃按钮和可选底栏。多页应用将同一组真实目的地交给导航和设置。单页应用只显示顶部开关。Locale 使用 `SettingsPages` 保留宿主偏好提交和失败反馈。Photos 使用同一入口注册设置子页。Keyboard 在初始化前后均能使用 `FuyaoSettings`。Color 和 Catalog 使用整应用入口。除 Locale 和 Catalog 外，三个应用提供 Material You、Material 3 Expressive 和 miuix。

编译与运行时的 miuix 接口必须匹配。Locale 使用与库一致的 UI、符号图标和模糊模块。Hilt 的 Kotlin 元数据读取器只加入 KSP。Photos 的 MaterialKolor 与运行时对齐到 6.1.0。兼容性改动限定在接入补丁内。需要测试发布优化时，Photos 和 Locale 可用 `-PfuyaoOptimizedPreview=true :app:assembleDebug` 构建保留调试包名的优化预览。普通 Release 仍使用原始应用标识。手动安装前核对包名、ABI、签名和版本码，切勿靠卸载或降级覆盖既有数据。

<a id="updates"></a>
## 依赖更新

```sh
./gradlew checkUpstream
./gradlew checkUpstream -Pgroups=miuix,compose
./gradlew --offline checkUpstream -Pgroups=miuix
python3 tools/test_upstream.py
```

检查只写生成目录。`build/upstream/report.json` 区分宿主声明和组件库锁定版本。`catalog/build/generated/updates/affected.txt` 为下次构建的 Catalog 提供受影响组件筛选。全量检查合并[宿主快照](上游版本快照.md)及已登记的库、测试和编译器坐标。可指定 `hosts` 或 `transitive` 查看宿主或传递依赖。宿主专用项只参与跟踪。断网或查询失败时保留上次结果和失败原因，选版前须重新完成相应的在线检查。

运行 `./gradlew updateUpstream -Pversions=GROUP=VERSION`，将组名和版本替换为最近一次成功检查的结果，多组用半角逗号分隔。默认只显示差异。显式添加 `-PapplyUpdate=true` 后在临时目录验证，通过后仅写回版本目录、生成索引、校验元数据和锁文件。跨主版本还须添加 `-PcrossMajor=true`。Compose 跟随 BOM，miuix 逐项检查已登记制品。合并前复核依赖和公开接口差异。Gradle 生成的新摘要记录实际取得的文件，仍需核对上游来源。

验证失败时源码保持原样。只要 `build/upstream` 中的回退记录仍存在，运行 `./gradlew rollbackUpstream` 即可恢复最近一次更新。受影响文件存在后续修改时，脚本会停止，避免覆盖。任务不会自动提交、推送或上传制品。

## 验收

[设计方案](../FuyaoUI设计与实施方案.md)和[组件映射](组件映射.csv)记录目标行为。构建、交互验收和对外发布分别判定。按应用最低系统覆盖 API 26、30、31、33 及以上，检查启动图标、日夜切换和外部请求单次处理。真机核对字体、开关拖动、焦点恢复、RTL、大字号、铰链、旋转和减少动效。各视口往返滚动，核对首尾可达性、底栏快速反向、跳转被拒、HDR 隔离和导出像素一致性。按相同设备和 ABI 对比启动、包体、内存和帧耗时后再确定正式打包范围。

在 Catalog 列表滚动后打开同一个样例，对照经典底部多选面板、Holo 上下文操作、KitKat 暗色操作栏、Lollipop 工具栏、Material 2 连续列表、Material You 分组、Expressive 分段列表和 miuix 原生偏好行。分别检查弹层和页面的边距。切换年代字体时核对英文、数字及中文缺字回退，并检查重启恢复。在支持预测性返回的系统上，先滑动一半再取消，然后重新滑动完成返回，检查草稿和列表位置。

滚动到高对比行经过状态栏时，最上沿也应能看到模糊后的背景。核对标题上下留白、按钮位置、顶部边缘和底栏外侧。检查滑动中断与缩放返回的取消和释放。

在 Catalog 中依次左右滑动组件、预览和设置，检查快速反向、取消和各页滚动位置。进入外观和关于，切换主题后核对状态栏、手势区和长标题。试用玻璃默认值、调参、对照、复位、取消和重启恢复。

预览中切换风格并修改提醒样例，确认应用风格和启动屏时长不变。检查组件页的时长选择、实现信息及风格弹层末项。返回设置后连续打开外观、主题色、调节液态玻璃和关于。玻璃预览中切换色彩和网格，核对标题、栏位和背景边界。

在组件长列表中从中段快速甩到首尾。离开边缘后再甩回，核对系统触觉开关、短页和连续顶住边界。打开设置逐行检查 MD3 图标与勾叉。切换动态配色、受限色板和七种返回动效，核对折叠标题、收起中途反向、未命中搜索提示与取消后状态。玻璃拖动跨标签时是轻触，松手后页面确认才反馈提交。

保留原应用提交。验收失败时丢弃联调副本，继续使用原依赖与导航，不清除未知偏好或用户草稿。
