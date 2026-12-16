package ing.fuyaoskyrocket.ui.catalog

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import ing.fuyaoskyrocket.alwave.core.SpectrumAnalyzer
import ing.fuyaoskyrocket.alwave.view.CapsuleSpectrumView
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R as UiR
import ing.fuyaoskyrocket.ui.alwave.*
import ing.fuyaoskyrocket.ui.app.AppRow
import ing.fuyaoskyrocket.ui.component.*
import kotlinx.coroutines.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

private enum class Source { Speech, Sweep, Microphone }

@Composable
internal fun WaveDemo(padding: PaddingValues, details: (FuyaoStyle) -> List<AppRow.Info>) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var style by rememberSaveable { mutableStateOf(ALWaveStyle()) }
    val currentStyle by rememberUpdatedState(style)
    val host = LocalAppearance.current
    var preview by rememberSaveable { mutableStateOf(host.style) }
    var source by rememberSaveable { mutableStateOf(Source.Speech) }
    var playing by rememberSaveable { mutableStateOf(true) }
    var recording by remember { mutableStateOf(false) }
    var denied by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var view by remember { mutableStateOf<CapsuleSpectrumView?>(null) }
    val microphone = source == Source.Microphone
    val running = if (microphone) recording else playing
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        denied = !allowed
        recording = allowed && source == Source.Microphone && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) recording = false
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val samples = remember(context) { WaveSamples(context.applicationContext) }
    LaunchedEffect(view, source, running, lifecycle) {
        val target = view ?: return@LaunchedEffect
        if (!running) return@LaunchedEffect
        val input = source
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                samples.drive(input, target) { currentStyle }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
                recording = false
                playing = false
            }
        }
    }
    val toggle: () -> Unit = {
        failed = false
        denied = false
        when {
            !microphone -> playing = !playing
            recording -> recording = false
            context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED -> recording = true
            else -> permission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    val sourceNames = listOf(label("Speech sample", "语音片段"), label("Frequency sweep", "扫频信号"),
        label("Microphone", "麦克风"))
    val title = sourceNames[source.ordinal]
    val control = when {
        microphone && recording -> label("Stop", "停止")
        microphone -> label("Start", "开始")
        running -> label("Pause", "暂停")
        else -> label("Resume", "继续")
    }
    val direction = LocalLayoutDirection.current
    BoxWithConstraints(Modifier.fillMaxSize().padding(
        start = padding.calculateStartPadding(direction), end = padding.calculateEndPadding(direction),
        top = padding.calculateTopPadding()), contentAlignment = Alignment.TopCenter) {
        val compact = maxHeight < 420.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        Column(Modifier.widthIn(max = AppLayout.readableContentMaxWidth).fillMaxSize()) {
            FuyaoTheme(host.copy(style = preview)) {
                FuyaoCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        FuyaoText(title, Modifier.weight(1f).padding(start = 8.dp), style = AppUiTheme.textStyles.itemTitle)
                        FuyaoTextButton(control, toggle)
                        FuyaoIconButton({ style = ALWaveStyle() }, enabled = style != ALWaveStyle()) {
                            FuyaoIcon(Icons.TwoTone.RestartAlt, stringResource(ing.fuyaoskyrocket.ui.alwave.R.string.wave_reset))
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(if (compact) 56.dp else 168.dp).padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center) {
                        FuyaoALWave(style, paused = !running, description = title,
                            bind = { view = it }, unbind = { if (view === it) view = null })
                    }
                }
            }
            // The preview stays in place while the source controls and implementation notes scroll.
            FuyaoPage(Modifier.weight(1f), padding = PaddingValues(top = 8.dp,
                bottom = padding.calculateBottomPadding() + 16.dp)) {
                FuyaoSettingsGroup(label("Preview", "预览")) {
                    FuyaoChoicePreference(label("Signal", "信号来源"), source,
                        Source.entries.map { AppPreferenceOption(it, sourceNames[it.ordinal]) },
                        { next, _ ->
                            if (next != source) {
                                recording = false
                                denied = false
                                failed = false
                                view?.reset()
                                source = next
                                playing = next != Source.Microphone
                            }
                        }, materialIcon = Icons.TwoTone.GraphicEq)
                    FuyaoChoicePreference(stringResource(UiR.string.fuyao_preview_style), preview,
                        ThemeCatalog().styleChoices(), { next, _ -> preview = next }, materialIcon = Icons.TwoTone.Style)
                    val note = when {
                        denied -> label("Microphone permission was declined. You can still use the samples.",
                            "未获麦克风权限，仍可使用离线片段。")
                        failed -> label("Audio unavailable. Try again or choose another signal.",
                            "无法读取音频，请重试或选择其他信号。")
                        microphone -> label("Start to visualize audio in memory. Nothing is saved or sent.",
                            "点开始后才会采集声音，仅在内存中分析，不保存或上传。")
                        source == Source.Sweep -> label("A silent test sweep from 60 Hz to 7 kHz.",
                            "从 60 Hz 到 7 kHz 的静音扫频测试。")
                        else -> label("A 6.8 s speech excerpt, analyzed locally with sound off.",
                            "循环分析 6.8 秒的本地语音片段，不播放声音。")
                    }
                    FuyaoText(note, Modifier.fillMaxWidth().padding(16.dp), color = AppUiTheme.palette.muted,
                        style = AppUiTheme.textStyles.metadata)
                }
                FuyaoALWaveSettings(style) { style = it }
                FuyaoSettingsGroup(label("Implementation", "实现信息")) {
                    details(preview).forEach { item ->
                        if (item.technical) FuyaoInfoRow(item.title, item.value)
                        else FuyaoPreference(item.title, summary = item.value)
                    }
                }
            }
        }
    }
}

private const val Rate = 16000
private const val Block = Rate / 50

/** One finite public-domain clip, no file access or networking for live input. */
private class WaveSamples(private val context: Context) {
    private val speech by lazy {
        val bytes = context.assets.open("alwave/jfk.pcm").use { it.readBytes() }
        require(bytes.isNotEmpty() && bytes.size % (Block * 2) == 0)
        val pcm = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        ShortArray(pcm.remaining()).also { pcm.get(it) }
    }
    private val sweep by lazy {
        val ratio = 7000.0 / 60.0
        ShortArray(Rate * 4) { i ->
            val phase = 2 * PI * 60 * 4 / ln(ratio) * (ratio.pow(i.toDouble() / (Rate * 4)) - 1.0)
            (11000 * sin(phase)).toInt().toShort()
        }
    }
    private var speechIndex = 0
    private var sweepIndex = 0

    suspend fun drive(input: Source, target: CapsuleSpectrumView, style: () -> ALWaveStyle) {
        val initial = target.bandCount
        withContext(Dispatchers.IO) {
            val clip = when (input) {
                Source.Speech -> speech
                Source.Sweep -> sweep
                Source.Microphone -> null
            }
            val buffer = ShortArray(Block)
            val recorder = if (clip == null) openMicrophone() else null
            var analyzer = SpectrumAnalyzer(initial, Rate)
            var levels = FloatArray(initial)
            var deadline = SystemClock.elapsedRealtime()
            try {
                recorder?.startRecording()
                if (recorder != null) check(recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING)
                while (isActive) {
                    if (recorder != null) {
                        var used = 0
                        while (used < Block) {
                            ensureActive()
                            val n = recorder.read(buffer, used, Block - used, AudioRecord.READ_NON_BLOCKING)
                            check(n >= 0)
                            if (n == 0) delay(4) else used += n
                        }
                    } else {
                        val offset = if (input == Source.Speech) speechIndex else sweepIndex
                        checkNotNull(clip).copyInto(buffer, 0, offset, offset + Block)
                        val next = (offset + Block) % clip.size
                        if (input == Source.Speech) speechIndex = next else sweepIndex = next
                    }
                    style().tune(analyzer)
                    analyzer.pushSamples(buffer)
                    analyzer.step(Block.toDouble() / Rate, levels)
                    // The native View copies one buffer. Frames never enter Compose snapshot state.
                    val bands = withContext(Dispatchers.Main.immediate) {
                        if (target.bandCount == levels.size && target.isAttachedToWindow && !target.isPaused) {
                            target.update(levels)
                        }
                        target.bandCount
                    }
                    if (bands != levels.size) {
                        analyzer.reset()
                        analyzer = SpectrumAnalyzer(bands, Rate)
                        levels = FloatArray(bands)
                    }
                    if (clip != null) {
                        val now = SystemClock.elapsedRealtime()
                        deadline = maxOf(deadline + 20L, now)
                        delay(deadline - now)
                    }
                }
            } finally {
                recorder?.release()
                buffer.fill(0)
                analyzer.reset()
            }
        }
    }

    private fun openMicrophone(): AudioRecord {
        check(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
        val format = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minimum = AudioRecord.getMinBufferSize(Rate, format, encoding)
        check(minimum > 0)
        return AudioRecord(MediaRecorder.AudioSource.MIC, Rate, format, encoding, maxOf(minimum, Block * 8))
    }
}
