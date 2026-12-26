// Adapted from FuyaoLocale d0131de, AppLanguagePreference, SystemLocale and LocaleBadge.
// SPDX-License-Identifier: AGPL-3.0-only
package ing.fuyaoskyrocket.ui.component

import android.app.LocaleConfig
import android.app.LocaleManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.core.content.edit
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Translate
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.EmojiSupportMatch
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ing.fuyaoskyrocket.ui.AppLayout
import ing.fuyaoskyrocket.ui.AppUiTheme
import ing.fuyaoskyrocket.ui.R
import org.xmlpull.v1.XmlPullParser
import java.util.Locale

private const val LanguageFile = "fuyaoui.language"
private const val LanguageKey = "locale"
private const val ConfigKey = "ing.fuyaoskyrocket.ui.LOCALES"

/** For pre-Android 13 activities. Use the returned context only for this app's UI. */
fun Context.fuyaoLanguageContext(): Context {
    if (Build.VERSION.SDK_INT >= 33) return this
    val tag = getSharedPreferences(LanguageFile, Context.MODE_PRIVATE).getString(LanguageKey, null) ?: return this
    return createConfigurationContext(Configuration().apply { setLocale(Locale.forLanguageTag(tag)) })
}

private fun Context.declaredLanguages(): List<String> {
    if (Build.VERSION.SDK_INT >= 33) {
        val tags = LocaleConfig(this).supportedLocales ?: return emptyList()
        return List(tags.size()) { tags[it].toLanguageTag() }
    }
    // Reuse the same XML as android:localeConfig. Dependency translations never add options.
    val id = packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA).metaData?.getInt(ConfigKey) ?: 0
    if (id == 0) return emptyList()
    return resources.getXml(id).use { xml ->
        buildList {
            while (xml.next() != XmlPullParser.END_DOCUMENT) {
                if (xml.eventType == XmlPullParser.START_TAG && xml.name == "locale") {
                    xml.getAttributeValue("http://schemas.android.com/apk/res/android", "name")?.let { add(it) }
                }
            }
        }
    }
}

private fun Context.languageTag(): String? = if (Build.VERSION.SDK_INT >= 33) {
    getSystemService(LocaleManager::class.java)?.applicationLocales?.takeUnless { it.isEmpty }?.get(0)?.toLanguageTag()
} else getSharedPreferences(LanguageFile, Context.MODE_PRIVATE).getString(LanguageKey, null)

private fun Context.systemTag(): String {
    val locales = if (Build.VERSION.SDK_INT >= 33) getSystemService(LocaleManager::class.java)?.systemLocales else null
    return (locales ?: Resources.getSystem().configuration.locales)[0].toLanguageTag()
}

@Composable
internal fun rememberAppLanguages(): List<String> {
    val context = LocalContext.current
    return remember(context) {
        try { context.declaredLanguages().distinct() }
        catch (_: Resources.NotFoundException) { emptyList() }
        catch (_: org.xmlpull.v1.XmlPullParserException) { emptyList() }
        catch (_: java.io.IOException) { emptyList() }
    }
}

/** A host with a preference transaction may supply the write callback. It runs only after dismissal. */
@Composable
fun FuyaoAppLanguagePreference(
    modifier: Modifier = Modifier, showRegionFlags: Boolean = false,
    onSelected: ((String?) -> Unit)? = null,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val owner = LocalLifecycleOwner.current
    val languages = rememberAppLanguages()
    if (languages.size < 2 || (onSelected == null && Build.VERSION.SDK_INT < 33 && activity == null)) return
    var selected by remember(context) { mutableStateOf(context.languageTag()) }
    val failed = stringResource(R.string.fuyao_language_failure)
    DisposableEffect(owner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) selected = context.languageTag()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LanguagePicker(languages, selected, modifier, showRegionFlags, { selected = context.languageTag() }) { tag ->
        if (tag != null && tag !in languages) return@LanguagePicker
        if (onSelected != null) {
            onSelected(tag)
        } else {
            try {
                if (Build.VERSION.SDK_INT >= 33) {
                    val manager = checkNotNull(context.getSystemService(LocaleManager::class.java))
                    manager.applicationLocales = tag?.let(LocaleList::forLanguageTags) ?: LocaleList.getEmptyLocaleList()
                } else {
                    context.getSharedPreferences(LanguageFile, Context.MODE_PRIVATE).edit { putString(LanguageKey, tag) }
                    activity?.recreate()
                }
                selected = context.languageTag()
            } catch (_: IllegalArgumentException) {
                Toast.makeText(context, failed, Toast.LENGTH_LONG).show()
            } catch (_: SecurityException) {
                Toast.makeText(context, failed, Toast.LENGTH_LONG).show()
            } catch (_: IllegalStateException) {
                Toast.makeText(context, failed, Toast.LENGTH_LONG).show()
            }
        }
    }
}

/** State-driven overload for isolated previews and hosts with their own locale list. */
@Composable
fun FuyaoAppLanguagePreference(
    languages: List<String>, selected: String?, modifier: Modifier = Modifier,
    showRegionFlags: Boolean = false, onSelected: (String?) -> Unit,
) {
    LanguagePicker(languages, selected, modifier, showRegionFlags, {}, onSelected)
}

private data class LanguageChoice(val tag: String?, val label: String, val description: String) {
    val key get() = tag ?: "follow_system"
}

@Composable
private fun LanguagePicker(
    languages: List<String>, selected: String?, modifier: Modifier, flags: Boolean,
    refresh: () -> Unit, onSelected: (String?) -> Unit,
) {
    val systemLabel = stringResource(R.string.fuyao_language_system)
    val matched = remember(selected, languages) { matchLanguage(selected, languages) }
    val summary = remember(selected, matched, systemLabel) {
        val tag = matched ?: selected
        if (tag == null) systemLabel else nativeLanguageName(Locale.forLanguageTag(tag)).ifBlank { tag }
    }
    val focus = remember { ChoiceSheetKeyboardFocus() }
    val scope = rememberCoroutineScope()
    val input = LocalInputModeManager.current
    var visible by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<LanguageChoice?>(null) }
    Box(modifier.focusRequester(focus.trigger)) {
        FuyaoNavigationPreference(stringResource(R.string.fuyao_app_language), onOpen = {
            refresh()
            pending = null
            focus.open(input.inputMode)
            visible = true
        }, summary = summary,
            materialIcon = Icons.TwoTone.Translate)
    }
    FuyaoScrollableSheet(visible, { visible = false }, stringResource(R.string.fuyao_language_picker),
        onDismissFinished = {
            val change = pending
            pending = null
            focus.close(scope, restore = change == null)
            if (change != null) onSelected(change.tag)
        }) { padding ->
        // Only resolve the full set of display names while the sheet is composed.
        val context = LocalContext.current
        val configuration = LocalConfiguration.current
        val uiLocale = configuration.locales[0]
        val system = remember(context, configuration) { context.systemTag() }
        val resources = LocalResources.current
        val options = remember(languages, matched, system, uiLocale, systemLabel, resources) {
            // LocaleConfig ordering differs across OEMs. Put the current language
            // immediately after the system choice so both remain visible on opening.
            val ordered = languages.distinct().sortedWith(compareBy({ it != matched }, { it.lowercase(Locale.ROOT) }))
            (listOf(null) + ordered).map { tag ->
                val locale = Locale.forLanguageTag(tag ?: system)
                val name = nativeLanguageName(locale)
                val description = if (tag == null) name else locale.getDisplayName(uiLocale)
                LanguageChoice(tag, if (tag == null) systemLabel else name,
                    if (tag == null || description != name) resources.getString(R.string.fuyao_qualified_value, tag ?: system, description) else tag)
            }
        }
        val current = options.firstOrNull { it.tag == matched && (it.tag != null || selected == null) }
        val list = rememberLazyListState()
        val first = initialChoiceFocusKey(list, visible && focus.openedWithKeyboard)
        val direction = LocalLayoutDirection.current
        LazyColumn(state = list, modifier = Modifier.fillMaxWidth().selectableGroup()
            .heightIn(max = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() * .7f })
            .FuyaoScrollEdge(padding.calculateTopPadding(), list),
            contentPadding = PaddingValues(
                start = padding.calculateStartPadding(direction), end = padding.calculateEndPadding(direction),
                top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 12.dp,
            ), overscrollEffect = pageOverscrollEffect()) {
            items(options, key = { it.key }, contentType = { ChoiceSheetOptionContentType }) { option ->
                FuyaoChoiceRow(option.label, option.description, option == current, {
                    if (visible) {
                        pending = option.takeIf { it != current }
                        visible = false
                    }
                }, Modifier.fillMaxWidth().padding(horizontal = AppUiTheme.spacing.rowOuterInset)
                    .focusChoiceOnOpen(first == option.key),
                    leading = { FuyaoLocaleBadge(option.tag ?: system, true, flags) })
            }
        }
    }
}

/** Locale's original markers: language code or, on regional entries, optional regional indicators. */
@Composable
fun FuyaoLocaleBadge(
    languageTag: String, preferRegion: Boolean, showRegionFlags: Boolean, modifier: Modifier = Modifier,
) {
    val (text, flag) = remember(languageTag, preferRegion, showRegionFlags) {
        localeMarker(languageTag, preferRegion, showRegionFlags)
    }
    val type = AppUiTheme.textStyles
    val style = when {
        flag -> type.pageTitle.copy(platformStyle = PlatformTextStyle(emojiSupportMatch = EmojiSupportMatch.None))
        text.length <= 2 -> type.label.copy(fontSize = 14.sp)
        text.length == 3 -> type.label
        else -> type.label.copy(fontSize = 11.sp)
    }
    val plain = AppUiTheme.policy.continuousLists
    val frame = modifier.size(AppLayout.localeBadgeSize).clearAndSetSemantics {}
    val content: @Composable () -> Unit = {
        Box(contentAlignment = Alignment.Center) {
            FuyaoText(text, style = style, fontWeight = if (flag) FontWeight.Normal else FontWeight.Bold,
                color = if (plain) AppUiTheme.palette.foreground else AppUiTheme.palette.quietContent, maxLines = 1)
        }
    }
    if (plain) Box(frame, contentAlignment = Alignment.Center) { content() }
    else FuyaoSurface(frame, shape = RoundedCornerShape(8.dp), color = AppUiTheme.palette.quietContainer,
        contentColor = AppUiTheme.palette.quietContent, content = content)
}
