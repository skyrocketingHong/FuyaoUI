package ing.fuyaoskyrocket.ui.miuix

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.*
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

// The public preference API accepts an ImageVector. Match the stable Compose
// vector name, never a translated label. Unrecognized host artwork stays intact.
internal fun preferenceSymbol(name: String) = with(MiuixIcons.Symbol) {
    when (name.removePrefix("AutoMirrored.")) {
        "TwoTone.Translate" -> Translate
        "TwoTone.Brightness6" -> DisplayBrightness
        "TwoTone.Style" -> Theme
        "TwoTone.ColorLens", "TwoTone.Palette" -> SystemPersonalization
        "TwoTone.Animation" -> MotionPhoto
        "TwoTone.WaterDrop" -> Layers
        "TwoTone.Timer" -> Timer
        "TwoTone.Info" -> Info
        "TwoTone.Copyright", "Outlined.Article" -> Document
        "Outlined.Person" -> ContactsCircle
        "Outlined.Code", "TwoTone.Code" -> HtmlViewer
        "TwoTone.FactCheck" -> Tasks
        "TwoTone.SwapHoriz" -> SwapSmallWindows
        "TwoTone.FontDownload", "TwoTone.FormatSize" -> EditSubtitle
        "TwoTone.InvertColors" -> Wallpaper
        "TwoTone.Contrast" -> EyeProtection
        "Filled.DarkMode" -> Sleep
        "TwoTone.BlurOn" -> CinematicEffect
        "TwoTone.BlurLinear", "TwoTone.Gradient" -> Filter
        "TwoTone.Tune", "TwoTone.LinearScale" -> Tune
        "TwoTone.Compare" -> HorizontalSplit
        "TwoTone.ContentCopy" -> Copy
        "TwoTone.Check" -> Ok
        "TwoTone.Height" -> LengthConversion
        "TwoTone.Padding" -> FitToScreen
        "TwoTone.HorizontalDistribute" -> VerticalSplit
        "TwoTone.VerticalAlignBottom" -> BottomSplitScreen1
        "TwoTone.Opacity" -> DisplayBrightness
        "TwoTone.WidthWide" -> ScreenSize
        "TwoTone.LensBlur" -> ZoomRing
        "TwoTone.Tonality" -> PaperTexture
        "TwoTone.WidthNormal" -> SmallWindow
        "TwoTone.TouchApp" -> XiaomiOneFingerLink
        "TwoTone.Flare" -> Flashlight
        "TwoTone.Layers" -> Layers
        "TwoTone.Vignette" -> Thumbnail
        "TwoTone.Swipe", "TwoTone.SwipeVertical" -> FlipRight
        "TwoTone.ZoomOutMap" -> FullScreen
        "TwoTone.ZoomIn" -> ZoomRing
        "TwoTone.WebAsset" -> NotificationsStatusBar
        "TwoTone.Image" -> Image
        "TwoTone.ViewAgenda" -> Card12
        "TwoTone.HorizontalRule" -> Remove1
        "TwoTone.Label" -> Tags
        "TwoTone.Badge" -> IdCard
        "TwoTone.SmartButton" -> HomeButton
        "TwoTone.AddCircle" -> AddCircle
        "TwoTone.ToggleOn" -> ToggleControlShortcut
        "TwoTone.TextFields" -> Keyboard
        "TwoTone.Search" -> Search
        "TwoTone.SearchOff" -> SearchBoxClear
        "TwoTone.CheckBox" -> MultiSelect
        "TwoTone.RadioButtonChecked" -> SelectAll
        "TwoTone.FilterList" -> Filter
        "TwoTone.TipsAndUpdates", "TwoTone.Lightbulb" -> CoolFeatures
        "TwoTone.ArrowDropDown" -> ExpandMore1
        "TwoTone.SpaceDashboard" -> GridView
        "TwoTone.ViewStream" -> ListView
        "TwoTone.TabletAndroid" -> PadDevice
        "TwoTone.CenterFocusWeak" -> Scan
        "TwoTone.List" -> ListView
        "TwoTone.DragIndicator" -> DrawerListHandle
        "TwoTone.KeyboardArrowRight" -> ChevronForward
        "TwoTone.Refresh" -> Refresh
        "TwoTone.Explore" -> Compass
        "TwoTone.SelectAll" -> SelectAll
        "TwoTone.Dock" -> ControlCenter
        "TwoTone.ViewSidebar" -> Sidebar
        "TwoTone.Tab" -> TopNavigation
        "TwoTone.ViewCarousel" -> Slideshow
        "TwoTone.Adjust" -> Level
        "TwoTone.ArrowBack" -> Back
        "TwoTone.SettingsOverscan" -> FitToScreen
        "TwoTone.Settings" -> Settings
        "TwoTone.Category" -> ThemeCategories
        "TwoTone.Window" -> NewWindow
        "TwoTone.CheckCircle" -> Ok
        "TwoTone.EditNote" -> Edit
        "TwoTone.TableRows" -> ListView
        "TwoTone.GraphicEq" -> SoundWave
        "TwoTone.Notifications" -> Notifications
        "TwoTone.NotificationsActive" -> NotificationReminders
        "TwoTone.MusicNote" -> Music1
        "TwoTone.VolumeUp" -> VolumeUp
        "TwoTone.Event" -> Date
        "TwoTone.Place" -> Location
        "TwoTone.DataUsage" -> Waiting
        "TwoTone.MoreHoriz" -> More
        "TwoTone.Inbox" -> NoContent
        "TwoTone.ErrorOutline" -> Error1
        "TwoTone.Vibration" -> SoundVibration
        "TwoTone.Widgets" -> Widget
        else -> null
    }
}

@Composable
internal fun MiuixPreferenceIcon(icon: ImageVector, enabled: Boolean) {
    val symbol = remember(icon.name) { preferenceSymbol(icon.name) }
    val colors = MiuixTheme.colorScheme
    val tint = if (enabled) colors.onSurface else colors.disabledOnSurface
    val size = Modifier.size(24.dp)
    if (symbol != null) Icon(rememberSymbolPainter(symbol), null, size, tint = tint)
    else MiuixIcon(icon, null, size, tint)
}
