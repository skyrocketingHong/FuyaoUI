# ALWave 胶囊频谱

[English](ALWave.md) · [接入指南](Integration_ZH.md) · [Catalog 演示](../catalog/src/main/kotlin/WaveDemo.kt)

在 Catalog 中打开“组件 → 音频 → ALWave 胶囊频谱”或“预览 → 胶囊频谱与调节”。预览保持固定，调节区和实现信息可上下滚动。离线语音片段和 60 Hz 至 7 kHz 扫频均静音运行。只有选择麦克风并点开始后才请求录音权限。拒绝后仍能使用离线演示。离开页面或进入后台时停止采集。示例不保存或上传录音。

## 接入

通过本地仓库添加 `implementation("ing.fuyaoskyrocket.ui:alwave:27.0.0")`。该模块依赖 `ui`，不依赖玻璃模块，也不声明录音权限。它已包含 AppleLikeWavesKotlin 的类，同一个应用不要再编入同名的工程或 AAR。将下面的面板放在已安装 Fuyao 主题的独立内容区域内，外部不要再套纵向滚动。

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import ing.fuyaoskyrocket.alwave.view.CapsuleSpectrumView
import ing.fuyaoskyrocket.ui.alwave.ALWaveStyle
import ing.fuyaoskyrocket.ui.alwave.FuyaoALWave
import ing.fuyaoskyrocket.ui.alwave.FuyaoALWaveSettings
import ing.fuyaoskyrocket.ui.component.FuyaoPage

@Composable
fun SpectrumPanel(
    paused: Boolean,
    attach: (CapsuleSpectrumView) -> Unit,
    detach: (CapsuleSpectrumView) -> Unit,
    onTuning: (ALWaveStyle) -> Unit,
) {
    var style by rememberSaveable { mutableStateOf(ALWaveStyle()) }
    Column {
        FuyaoALWave(style, paused = paused, bind = attach, unbind = detach)
        FuyaoPage {
            FuyaoALWaveSettings(style) { next ->
                style = next
                onTuning(next)
            }
        }
    }
}
```

`attach` 注册主线程画面接收器，`detach` 仅移除对应实例。控件接收 6 至 36 个归一化幅值，数组长度必须与 View 的 `bandCount` 一致。可由播放器提供幅值，也可以复用 `SpectrumAnalyzer` 分析 16 至 48 kHz 单声道 PCM。使用同一分析线程调用 `style.tune(analyzer)`、`pushSamples` 和 `step`。频段数或采样率改变时重建分析器，丢弃旧尺寸的帧。在主线程调用 `view.update(levels)`，完成复制后再复用数组。录音、播放、权限和生命周期由宿主管理。

`ALWaveStyle` 控制固定或自动频段、宽度、极细模式、间距、高度、最大振幅、横向扩张、输入增益、起音、噪声门限、Voice Glow 与两组弹簧参数。开关 Voice Glow 可在动态配色与主题色之间切换。暂停平滑收为圆点。设置变化可预览，不写宿主偏好。使用 `About(licenses = alWaveLicenses)` 将来源和许可放进公共目录。

## 来源和校验

[AppleLikeWavesKotlin](https://github.com/skyrocketingHong/AppleLikeWavesKotlin/tree/b86fbe352684f90484d842d272a73d78c0f9739c) 是分析器、物理和渲染代码的权威源。原生源码快照位于 [alwave/upstream](../alwave/upstream)，保留 [MIT 许可](../alwave/upstream/LICENSE)和[第三方声明](../alwave/upstream/THIRD_PARTY_NOTICES.md)。演示片段随 Catalog 提供，见[音频来源](../catalog/src/main/assets/alwave/NOTICE.txt)。

普通构建执行 `python3 tools/alwave.py` 核对摘要。同步时先核验上游六组原始参考向量的最大误差均小于 `1e-5`，然后在有对应仓库的父目录下按固定提交运行 `python3 tools/alwave.py --sync ..`。复查差异，执行 `./gradlew :alwave:testDebugUnitTest :alwave:assembleRelease :catalog:assembleRelease` 和 Keyboard 消费构建。发布到本地仓库使用 `:alwave:publishReleasePublicationToStagingRepository`。
