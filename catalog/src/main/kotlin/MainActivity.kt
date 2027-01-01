package ing.fuyaoskyrocket.ui.catalog

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.*
import androidx.compose.material.icons.automirrored.twotone.FactCheck
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalConfiguration
import ing.fuyaoskyrocket.ui.LocalAppearance
import ing.fuyaoskyrocket.ui.R as UiR
import ing.fuyaoskyrocket.ui.app.*
import ing.fuyaoskyrocket.ui.glass.FuyaoGlassActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ing.fuyaoskyrocket.ui.FuyaoStyle
import org.json.JSONObject
import java.io.FileNotFoundException

private data class Component(
    val id: String, val title: String, val path: String, val coordinates: List<String>,
    val check: String, val targets: Map<String, String>, val search: String,
)

private data class Showcase(
    val id: String, val section: String, val title: String, val english: String,
    val group: String, val englishGroup: String, val members: List<Component>,
) {
    fun name(zh: Boolean) = if (zh) title else english
    val route = members.first().id
    val search = listOf(title, english, group, englishGroup, members.joinToString("\n") { it.search }).joinToString("\n")
    val sources = members.map { it.path }.distinct().joinToString("\n")
    val dependencies = members.flatMap { it.coordinates }.distinct().joinToString("\n")
    val checks = members.map { it.check }.distinct().joinToString("\n\n")

    fun alternatives(style: FuyaoStyle) = members.any { member ->
        val target = member.targets.getValue(style.name)
        listOf("替代", "关闭", "不适用").any { it in target }
    }
}

internal val chinese: Boolean
    @Composable get() = LocalConfiguration.current.locales[0].language == "zh"

@Composable
internal fun label(en: String, zh: String) = if (chinese) zh else en

private fun JSONObject.strings(key: String) = getJSONArray(key).let { values ->
    List(values.length()) { values.getString(it) }
}

private fun readExamples(raw: String): List<Showcase> {
    val index = JSONObject(raw)
    val entries = index.getJSONArray("components")
    val components = List(entries.length()) { i ->
        val row = entries.getJSONObject(i)
        val targets = row.getJSONObject("themes")
        val id = row.getString("id")
        val alias = id.removePrefix("Fuyao").replace(Regex("(?<=[a-z])(?=[A-Z])"), " ")
        Component(id, row.getString("title"), row.getString("path"), row.strings("coords"),
            row.getString("check"), targets.keys().asSequence().associateWith { targets.getString(it) },
            "$alias\n$row")
    }.associateBy { it.id }
    val groups = index.getJSONArray("showcases")
    return List(groups.length()) { i ->
        val group = groups.getJSONObject(i)
        Showcase(group.getString("id"), group.getString("section"), group.getString("title"),
            group.getString("en"), group.getString("group"), group.getString("groupEn"),
            group.strings("components").map { components.getValue(it) })
    }
}

class MainActivity : FuyaoGlassActivity() {
    @Composable
    override fun app(): AppSpec {
        var retry by remember { mutableIntStateOf(0) }
        val data by produceState<Result<Pair<List<Showcase>, Set<String>>>?>(null, retry) {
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
        val shows = data?.getOrNull()?.first.orEmpty()
        val affected = data?.getOrNull()?.second.orEmpty()
        val byRoute = remember(shows) {
            buildMap { shows.forEach { show -> show.members.forEach { put(it.id, show) } } }
        }
        val zh = chinese
        val style = LocalAppearance.current.style
        val styleCount = FuyaoStyle.entries.size
        val search = label("Search by name or API", "搜索名称或接口")
        val updates = label("Updates", "受更新影响")
        val alternatives = label("Alternatives", "替代与关闭")
        val loading = label("Loading examples", "正在加载示例")
        val error = label("Could not read examples", "无法读取示例")
        val retryTitle = label("Retry", "重试")
        fun directory(section: String): PageBody {
            if (data == null) return PageBody.Loading(loading)
            if (data?.isFailure == true) return PageBody.Error(error, AppAction(retryTitle) { retry++ })
            val listed = shows.filter { it.section == section }
            val changed = listed.filter { show -> show.members.any { it.id in affected } }.map { it.route }.toSet()
            val limited = listed.filter { it.alternatives(style) }.map { it.route }.toSet()
            return PageBody.Directory(
                entries = listed.map { show ->
                    AppEntry(show.route, show.name(zh), if (zh) show.group else show.englishGroup,
                        keywords = show.search, materialIcon = componentIcon(show.route))
                },
                searchHint = search,
                filters = buildList {
                    if (changed.isNotEmpty() && changed.size < listed.size) add(AppFilter("updates", updates) { it.id in changed })
                    if (limited.isNotEmpty() && limited.size < listed.size) add(AppFilter("fallbacks", alternatives) { it.id in limited })
                },
            )
        }
        val source = label("Source", "源码")
        val dependencies = label("Dependencies", "依赖")
        val target = label("Design target", "设计目标")
        val manual = label("Acceptance criteria", "验收条件")
        val interfaces = label("Component APIs", "组件接口")
        return AppSpec(
            pages = listOf(
                AppPage("library", label("Components", "组件"), directory("library"), Icons.TwoTone.Widgets,
                    UiR.drawable.eclair_ic_menu_manage),
                AppPage("preview", label("Scenes", "场景"), directory("preview"), Icons.TwoTone.Preview,
                    UiR.drawable.eclair_ic_menu_view),
            ),
            about = About(label("Compare $styleCount Android design styles.", "对照体验 $styleCount 种 Android 设计风格。"),
                author = "扶摇skyrocketing", version = BuildConfig.MARKETING_VERSION,
                features = listOf(
                    AppRow.Info("components", label("Components", "组件"), label(
                        "Compare related controls on the same page.", "在同一页对照同类控件的样式和操作。")),
                    AppRow.Info("preview", label("Scenes", "场景"), label(
                        "Try navigation, glass and audio controls.", "体验页面导航、玻璃材质和音频频谱。")),
                ),
                usage = listOf(AppRow.Info("styles", label("Design style", "设计风格"), label(
                    "A preview style affects only that example. Use Settings to change the app.",
                    "预览风格只作用于当前样例。更改整个应用的风格请进入设置。"))),
                licenses = ing.fuyaoskyrocket.ui.alwave.alWaveLicenses +
                    License("ALWave", "PCM", "alwave/NOTICE.txt")),
            detail = { id ->
                byRoute[id]?.let { show ->
                    val details: (FuyaoStyle) -> List<AppRow.Info> = { preview ->
                        val targets = show.members.map { it.targets.getValue(preview.name) }.distinct()
                        listOf(
                            AppRow.Info("apis", interfaces, show.members.joinToString("\n") { it.id }, true, Icons.TwoTone.Widgets),
                            AppRow.Info("source", source, show.sources, true, Icons.TwoTone.Code),
                            AppRow.Info("deps", dependencies, show.dependencies, true, Icons.TwoTone.Layers),
                            AppRow.Info("target", target, targets.joinToString("\n"), materialIcon = Icons.TwoTone.Style),
                            AppRow.Info("manual", manual, show.checks, materialIcon = Icons.AutoMirrored.TwoTone.FactCheck),
                        )
                    }
                    // Old detail routes resolve to their canonical example, with one state per pane.
                    val body = if (show.id == "Wave") PageBody.Workspace { padding -> WaveDemo(padding, details) }
                    else PageBody.Form(listOf(AppSection("", listOf(
                        AppRow.Custom("example", safeUi = show.id !in setOf("Password", "Fields", "Reminder", "Glass")) {
                            key(show.id) { Sample(show.id) }
                        }
                    ))), compareStyles = true, details = details)
                    AppPage(show.route, show.name(zh), body)
                }
            },
            appIcons = catalogAppIcons(),
        )
    }
}
