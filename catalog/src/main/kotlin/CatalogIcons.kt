package ing.fuyaoskyrocket.ui.catalog

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.ArrowBack
import androidx.compose.material.icons.automirrored.twotone.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.twotone.Label
import androidx.compose.material.icons.automirrored.twotone.ViewSidebar
import androidx.compose.material.icons.automirrored.twotone.List
import androidx.compose.material.icons.twotone.*
import androidx.compose.ui.graphics.vector.ImageVector

/** Use the semantic component ID. A translated title is never an icon or state key. */
internal fun componentIcon(id: String): ImageVector = when (id.removePrefix("Fuyao")) {
    "SplashScreen", "LaunchChoice" -> Icons.TwoTone.Timer
    "Theme", "AppearanceHost", "AppearancePage" -> Icons.TwoTone.ColorLens
    "ThemeReveal", "Motion" -> Icons.TwoTone.Animation
    "SystemBars", "TopAppBar" -> Icons.TwoTone.WebAsset
    "StyleHost", "StylePreference" -> Icons.TwoTone.Style
    "Text", "PageHeading", "SectionHeading" -> Icons.TwoTone.FormatSize
    "Icon" -> Icons.TwoTone.Image
    "Surface", "NavigationBackdrop" -> Icons.TwoTone.Layers
    "Card" -> Icons.TwoTone.ViewAgenda
    "Divider" -> Icons.TwoTone.HorizontalRule
    "StatusLabel" -> Icons.AutoMirrored.TwoTone.Label
    "Badge" -> Icons.TwoTone.Badge
    "Button", "TonalButton", "OutlinedButton", "TextButton" -> Icons.TwoTone.SmartButton
    "IconButton", "TonalIconButton", "OutlinedIconButton", "ToolbarAction" -> Icons.TwoTone.TouchApp
    "FloatingAction" -> Icons.TwoTone.AddCircle
    "IconToggle", "Switch", "SwitchPreference" -> Icons.TwoTone.ToggleOn
    "TextField", "TextPreference" -> Icons.TwoTone.TextFields
    "SearchField", "SearchTopBar" -> Icons.TwoTone.Search
    "SearchClear" -> Icons.TwoTone.SearchOff
    "Checkbox" -> Icons.TwoTone.CheckBox
    "RadioButton", "ChoiceRow", "ChoicePreference" -> Icons.TwoTone.RadioButtonChecked
    "Slider", "SliderPreference" -> Icons.TwoTone.LinearScale
    "FilterChip" -> Icons.TwoTone.FilterList
    "AssistChip" -> Icons.TwoTone.TipsAndUpdates
    "DropdownButton", "DropdownMenu" -> Icons.TwoTone.ArrowDropDown
    "Scaffold", "Screen", "App" -> Icons.TwoTone.SpaceDashboard
    "Page", "LazyPage" -> Icons.TwoTone.ViewStream
    "AdaptiveLayout" -> Icons.TwoTone.TabletAndroid
    "FixedPreview" -> Icons.TwoTone.CenterFocusWeak
    "ListRow" -> Icons.AutoMirrored.TwoTone.List
    "ReorderRow" -> Icons.TwoTone.DragIndicator
    "RowAffordance", "NavigationPreference" -> Icons.AutoMirrored.TwoTone.KeyboardArrowRight
    "ScrollBar" -> Icons.TwoTone.SwipeVertical
    "Refresh" -> Icons.TwoTone.Refresh
    "ScrollEdge" -> Icons.TwoTone.BlurOn
    "NavHost", "NavigationHost" -> Icons.TwoTone.Explore
    "SelectionBar" -> Icons.TwoTone.SelectAll
    "NavigationBar" -> Icons.TwoTone.Dock
    "NavigationRail" -> Icons.AutoMirrored.TwoTone.ViewSidebar
    "Tabs" -> Icons.TwoTone.Tab
    "Pager" -> Icons.TwoTone.ViewCarousel
    "NavigationIndicator" -> Icons.TwoTone.Adjust
    "BackHandler" -> Icons.AutoMirrored.TwoTone.ArrowBack
    "GlassNavigation", "LiquidGlassBar" -> Icons.TwoTone.WaterDrop
    "DockGeometry" -> Icons.TwoTone.SettingsOverscan
    "DockGesture" -> Icons.TwoTone.Swipe
    "Settings", "SettingsPage" -> Icons.TwoTone.Settings
    "SettingsGroup" -> Icons.TwoTone.Category
    "Preference" -> Icons.TwoTone.Tune
    "InfoRow", "AboutPage" -> Icons.TwoTone.Info
    "LicensePage" -> Icons.TwoTone.Copyright
    "Dialog" -> Icons.TwoTone.Window
    "ConfirmDialog" -> Icons.TwoTone.CheckCircle
    "AppLanguagePreference", "LocaleBadge" -> Icons.TwoTone.Translate
    "FormField" -> Icons.TwoTone.EditNote
    "ValueTable" -> Icons.TwoTone.TableRows
    "ALWave", "ALWaveSettings" -> Icons.TwoTone.GraphicEq
    "ColorSample" -> Icons.TwoTone.Palette
    "BottomSheet", "SheetViewport", "ScrollableSheet", "ValueSheet" -> Icons.TwoTone.VerticalAlignBottom
    "Tooltip" -> Icons.TwoTone.Lightbulb
    "Snackbar" -> Icons.TwoTone.Notifications
    "CircularProgress", "Loading" -> Icons.TwoTone.DataUsage
    "LinearProgress" -> Icons.TwoTone.MoreHoriz
    "EmptyState" -> Icons.TwoTone.Inbox
    "ErrorState" -> Icons.TwoTone.ErrorOutline
    "Haptics" -> Icons.TwoTone.Vibration
    else -> Icons.TwoTone.Widgets
}
