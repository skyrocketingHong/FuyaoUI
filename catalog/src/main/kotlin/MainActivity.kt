package ing.fuyaoskyrocket.ui.catalog

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.*
import androidx.compose.material.icons.automirrored.twotone.FactCheck
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalConfiguration
import ing.fuyaoskyrocket.ui.LocalAppearance
import ing.fuyaoskyrocket.ui.LaunchDuration
import ing.fuyaoskyrocket.ui.component.FuyaoSettingsGroup
import ing.fuyaoskyrocket.ui.AppControlFamily
import ing.fuyaoskyrocket.ui.AppUiTheme
import ing.fuyaoskyrocket.ui.R as UiR
import ing.fuyaoskyrocket.ui.app.*
import ing.fuyaoskyrocket.ui.glass.FuyaoGlassActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.FileNotFoundException

internal data class Example(val id: String, val group: String, val title: String, val path: String, val coordinates: String,
                            val check: String, val themes: Map<String, String>, val search: String)

internal val chinese: Boolean
    @Composable get() = LocalConfiguration.current.locales[0].language == "zh"

@Composable
internal fun label(en: String, zh: String) = if (chinese) zh else en

private fun readExamples(raw: String): List<Example> {
    val entries = JSONArray(raw)
    return List(entries.length()) { index ->
        val item = entries.getJSONObject(index)
        val themes = item.getJSONObject("themes")
        val coords = item.getJSONArray("coords")
        Example(item.getString("id"), item.getString("group"), item.getString("title"), item.getString("path"),
            List(coords.length()) { coords.getString(it) }.joinToString("\n"), item.getString("check"),
            themes.keys().asSequence().associateWith { themes.getString(it) }, item.toString())
    }
}

private val groupNames = mapOf(
    "主题" to "Theme", "音频" to "Audio", "基础" to "Basics", "操作" to "Actions", "输入" to "Input",
    "页面" to "Pages", "导航" to "Navigation", "玻璃" to "Glass", "设置" to "Settings",
    "弹层" to "Overlays", "反馈" to "Feedback",
)

/** The spectrum and its controls stay registered as two entries but open one page. */
private const val WavePage = "FuyaoALWave"
private const val WaveControls = "FuyaoALWaveSettings"
private const val WavePageTitleEn = "ALWave spectrum and controls"
private const val WaveControlsTitleEn = "ALWave controls"
private val waveIds = setOf(WavePage, WaveControls)

private fun Example.displayName(zh: Boolean): String = when {
    id == WavePage -> if (zh) "ALWave 胶囊频谱与调节" else WavePageTitleEn
    zh -> title
    else -> id.removePrefix("Fuyao").replace(Regex("(?<=[a-z])(?=[A-Z])"), " ")
}

/** Fold the removed duplicate into the remaining entry so its names still match. */
private fun List<Example>.mergeWaveKeywords(): List<Example> {
    val controls = firstOrNull { it.id == WaveControls } ?: return this
    return filterNot { it.id == WaveControls }.map { item ->
        if (item.id != WavePage) item else item.copy(search = listOf(
            item.search, controls.search, controls.id, controls.title, WaveControlsTitleEn,
        ).joinToString("\n"))
    }
}

/** One implementation note for both registry IDs, listing every source file once. */
private fun List<Example>.waveSource(): String =
    filter { it.id in waveIds }.map { it.path }.distinct().joinToString("\n")

class MainActivity : FuyaoGlassActivity() {
    @Composable
    override fun app(): AppSpec {
        var retry by remember { mutableIntStateOf(0) }
        val data by produceState<Result<Pair<List<Example>, Set<String>>>?>(null, retry) {
            value = null
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val examples = assets.open("components.json").bufferedReader().use { readExamples(it.readText()) }
                    val affected = try {
                        assets.open("affected.txt").bufferedReader().use { it.readLines().toSet() }
                    } catch (_: FileNotFoundException) { emptySet() }
                    examples to affected
                }
            }
        }
        val sample = rememberSaveable(saver = DemoState.Saver) { DemoState() }
        val items = data?.getOrNull()?.first.orEmpty()
        val listed = remember(items) { items.mergeWaveKeywords() }
        val affected = data?.getOrNull()?.second.orEmpty()
        val zh = chinese
        val style = LocalAppearance.current.style
        val showIcons = AppUiTheme.policy.controls == AppControlFamily.Material3 ||
            AppUiTheme.policy.controls == AppControlFamily.Miuix
        val library = when {
            data == null -> PageBody.Loading(label("Loading components", "正在加载组件"))
            data?.isFailure == true -> PageBody.Error(label("Could not read components", "无法读取组件"),
                AppAction(label("Retry", "重试")) { retry++ })
            else -> PageBody.Directory(
                entries = remember(listed, zh, showIcons) {
                    listed.map { item ->
                        AppEntry(item.id, item.displayName(zh),
                            if (zh) item.group else groupNames[item.group] ?: item.group,
                            keywords = item.search, materialIcon = if (showIcons) componentIcon(item.id) else null)
                    }
                },
                searchHint = label("Search components", "搜索组件"),
                filters = listOf(
                    AppFilter("updates", label("Updates", "受更新影响")) { it.id in affected },
                    AppFilter("fallbacks", label("Alternatives", "替代与关闭")) { entry ->
                        val renderer = items.first { it.id == entry.id }.themes.getValue(style.name)
                        listOf("替代", "关闭", "不适用").any { it in renderer }
                    },
                    AppFilter("pending", label("Pending QA", "待验收")) { true },
                ),
                selectable = true,
            )
        }
        val source = label("Source", "源码")
        val dependencies = label("Dependencies", "依赖")
        val target = label("Design target", "设计目标")
        val manual = label("Acceptance criteria", "验收条件")
        return AppSpec(
            pages = listOf(
                AppPage("library", label("Components", "组件"), library, Icons.TwoTone.Widgets,
                    UiR.drawable.eclair_ic_menu_manage),
                AppPage("preview", label("Preview", "预览"), previewControls(), Icons.TwoTone.Preview,
                    UiR.drawable.eclair_ic_menu_view),
            ),
            about = About(label("Explore Android components across eleven design styles.",
                "在十一种 Android 设计风格中体验组件与交互。"), author = "扶摇skyrocketing",
                version = BuildConfig.MARKETING_VERSION,
                features = listOf(
                    AppRow.Info("components", label("Components", "组件"), label(
                        "Search by name and compare a component across themes.", "按名称查找组件，在不同主题间对照效果。")),
                    AppRow.Info("preview", label("Preview", "预览"), label(
                        "Try form controls and tune the ALWave spectrum.", "试用表单控件，调节 ALWave 胶囊频谱。")),
                ),
                usage = listOf(AppRow.Info("styles", label("Design style", "设计风格"), label(
                    "A preview style affects only that example. Use Settings to change the app.",
                    "预览风格只作用于当前样例。更改整个应用的风格请进入设置。"))),
                licenses = ing.fuyaoskyrocket.ui.alwave.alWaveLicenses +
                    License("ALWave", "PCM", "alwave/NOTICE.txt")),
            detail = { id ->
                val wave = id in waveIds
                items.firstOrNull { it.id == if (wave) WavePage else id }?.let { example ->
                    val path = if (wave) items.waveSource() else example.path
                    val details: (ing.fuyaoskyrocket.ui.FuyaoStyle) -> List<AppRow.Info> = { preview ->
                        listOf(
                            AppRow.Info("source", source, path, technical = true, materialIcon = Icons.TwoTone.Code),
                            AppRow.Info("deps", dependencies, example.coordinates, technical = true, materialIcon = Icons.TwoTone.Layers),
                            AppRow.Info("target", target, example.themes.getValue(preview.name), materialIcon = Icons.TwoTone.Style),
                            AppRow.Info("manual", manual, example.check, materialIcon = Icons.AutoMirrored.TwoTone.FactCheck),
                        )
                    }
                    if (wave) {
                        AppPage(WavePage, example.displayName(zh), PageBody.Workspace { padding -> WaveDemo(padding, details) })
                    } else AppPage(id, example.displayName(zh), PageBody.Form(listOf(
                        AppSection("", listOf(AppRow.Custom("example", safeUi = true) {
                            if (id == "FuyaoSplashScreen" || id == "FuyaoLaunchChoice") {
                                var duration by rememberSaveable { mutableIntStateOf(LaunchDuration.read(appearanceStore)) }
                                FuyaoSettingsGroup("") { FuyaoLaunchChoice(duration) { duration = it } }
                            } else Sample(id, sample)
                        })),
                    ), compareStyles = true, details = details))
                }
            },
            appIcons = catalogAppIcons(),
        )
    }
}

/** A local example of an event reminder. None of these controls write preferences. */
@Composable
private fun previewControls(): PageBody.Form {
    var sound by rememberSaveable { mutableStateOf(true) }
    var vibration by rememberSaveable { mutableStateOf(true) }
    var volume by rememberSaveable { mutableFloatStateOf(.6f) }
    var selected by rememberSaveable { mutableIntStateOf(1) }
    var details by rememberSaveable { mutableStateOf(true) }
    var location by rememberSaveable { mutableStateOf(false) }
    val times = listOf(label("At the event", "活动开始时"), label("10 minutes before", "提前 10 分钟"),
        label("30 minutes before", "提前 30 分钟"))
    val summary = listOfNotNull(
        times[selected], if (location) label("Lakeside trail", "湖畔步道") else null,
        if (sound) label("Volume", "音量") + " ${(volume * 100).toInt()}%" else null,
        if (vibration) label("Vibrate", "振动") else null,
    ).joinToString(label(", ", "，"))
    return PageBody.Form(compareStyles = true, sections = listOf(
        AppSection("ALWave", listOf(
            AppRow.Link("open-wave", label("Spectrum and controls", "胶囊频谱与调节"), "FuyaoALWave",
                label("Speech, sweep or live microphone", "语音片段、扫频信号或实时麦克风"), Icons.TwoTone.GraphicEq),
        )),
        AppSection(label("Sample reminder", "提醒示例"), listOf(
            AppRow.Info("notification", if (details) label("Weekend walk", "周末徒步") else label("Upcoming event", "活动提醒"),
                summary, materialIcon = Icons.TwoTone.NotificationsActive),
        )),
        AppSection(label("Sound and vibration", "声音与振动"), buildList {
            add(AppRow.Toggle("sound", label("Sound", "提示音"), sound, materialIcon = Icons.TwoTone.MusicNote) { sound = it })
            if (sound) add(AppRow.Slider("volume", label("Volume", "音量"), volume, Icons.TwoTone.VolumeUp) { volume = it })
            add(AppRow.Toggle("vibrate", label("Vibrate", "振动"), vibration, materialIcon = Icons.TwoTone.Vibration) { vibration = it })
        }),
        AppSection(label("Show in notification", "通知内容"), listOf(
            AppRow.Check("details", label("Event name", "活动名称"), details, Icons.TwoTone.Event) { details = it },
            AppRow.Check("location", label("Location", "地点"), location, Icons.TwoTone.Place) { location = it },
        )),
        AppSection(label("Remind me", "提醒时间"), times.mapIndexed { index, title ->
            AppRow.Radio("time-$index", title, index == selected) { selected = index }
        }),
    ))
}
