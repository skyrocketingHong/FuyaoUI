package ing.fuyaoskyrocket.ui.catalog

import androidx.compose.runtime.Composable
import ing.fuyaoskyrocket.ui.AppIconOption

internal object CatalogLauncherAliases {
    const val Default = "ing.fuyaoskyrocket.ui.catalog.LauncherDefault"
    const val Rose = "ing.fuyaoskyrocket.ui.catalog.LauncherRose"
    const val Obsidian = "ing.fuyaoskyrocket.ui.catalog.LauncherObsidian"
    const val Monet = "ing.fuyaoskyrocket.ui.catalog.LauncherMonet"
    const val Classic = "ing.fuyaoskyrocket.ui.catalog.LauncherClassic"

    val all = listOf(Default, Rose, Obsidian, Monet, Classic)
}

@Composable
internal fun catalogAppIcons(): List<AppIconOption> = listOf(
    AppIconOption(
        id = "ceramic",
        aliasName = CatalogLauncherAliases.Default,
        label = label("Ceramic Deck (Default)", "陶白控件板（默认）"),
        previewRes = R.mipmap.ic_launcher,
        summary = label(
            "Matte ceramic toggle and slider module in a dark anodized housing",
            "哑光陶白开关与滑条控件面板，嵌入深灰阳极氧化腔体",
        ),
        isDefault = true,
    ),
    AppIconOption(
        id = "rose",
        aliasName = CatalogLauncherAliases.Rose,
        label = label("Rose Acrylic", "莓红晶面"),
        previewRes = R.mipmap.ic_launcher_rose,
        summary = label(
            "Signature rose-crimson modular deck with pearl toggle controls",
            "经典莓红立体控件板与珠白拨动开关",
        ),
    ),
    AppIconOption(
        id = "obsidian",
        aliasName = CatalogLauncherAliases.Obsidian,
        label = label("Obsidian Deck", "暗夜黑曜"),
        previewRes = R.mipmap.ic_launcher_obsidian,
        summary = label(
            "Dark charcoal matte control module with luminous rose switch",
            "深炭黑哑光控件面板，搭配莓红发光开关与滑条",
        ),
    ),
    AppIconOption(
        id = "monet",
        aliasName = CatalogLauncherAliases.Monet,
        label = label("Dynamic Monet", "动态莫奈"),
        previewRes = R.mipmap.ic_launcher_monet,
        summary = label(
            "Adapts control deck and housing colors to your wallpaper",
            "控件面板与腔体自动跟随系统壁纸配色",
        ),
    ),
    AppIconOption(
        id = "classic",
        aliasName = CatalogLauncherAliases.Classic,
        label = label("Classic", "经典"),
        previewRes = R.mipmap.ic_launcher_classic,
        summary = label("Original launcher artwork", "使用上一版应用图标"),
    ),
)
