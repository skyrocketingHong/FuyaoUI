<p align="center"><a href="ALWave.md">English</a> | 简体中文</p>

# ALWave 胶囊频谱

相关文档：[接入与验收](Integration_ZH.md) · [Catalog 演示源码](../catalog/src/main/kotlin/WaveDemo.kt)

可在 Catalog 的“组件 → 音频 → ALWave 胶囊频谱与调节”或“预览 → 胶囊频谱与调节”直接体验。顶部频谱保持固定，下方调参区和实现说明独立滚动。自带的离线语音片段与 60 Hz 至 7 kHz 扫频均静音运行，不需要任何权限；只有切换到**麦克风**并点**开始**时才请求录音权限（拒绝后离线演示仍可用）。离开页面或切到后台会立即停止采集，不保存也不上传录音。

## 接入方式

从本地 Maven 仓库添加依赖：

```kotlin
implementation("ing.fuyaoskyrocket.ui:alwave:27.0.0")
```

- 仅依赖 `ui`，不需要 `liquidglass`，库内也不声明录音权限。
- 模块已内置 `AppleLikeWavesKotlin` 类，请移除应用内重复的同名源码模块或 AAR。
- 将面板放在 `FuyaoTheme` 下固定边界的非滚动容器中，避免外层再套纵向滚动。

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

### 线程与参数约定

- **生命周期**：在 `attach` 中注册主线程画面接收器，在 `detach` 中仅解绑该实例。录音、播放、权限与生命周期全部由宿主管理。
- **频谱幅值**：提供 6 至 36 个归一化幅值，长度必须等于视图的 `bandCount`。既可由播放器直接输出，也可用 `SpectrumAnalyzer` 分析 16 至 48 kHz 单声道 PCM。
- **分析线程**：在同一条分析线程中依次调用 `style.tune(analyzer)`、`pushSamples` 和 `step`。频段数或采样率变化时重建分析器并丢弃旧帧；在主线程调用 `view.update(levels)` 完成复制后再复用数组。
- **样式参数（`ALWaveStyle`）**：控制自动或固定频段、宽度、极细模式、间距、高度、最大振幅、横向扩张、输入增益、起音响应、噪声门限、Voice Glow（关闭时跟随主题色）及两组弹簧参数。暂停时胶囊柱平滑收起为圆点。界面调整仅作预览，不自动写入宿主偏好。
- **许可声明**：传入 `About(licenses = alWaveLicenses)` 即可把来源与许可自动纳入公共开源许可目录。

## 来源与同步校验

- 分析、物理与渲染上游：[AppleLikeWavesKotlin](https://github.com/skyrocketingHong/AppleLikeWavesKotlin/tree/b86fbe352684f90484d842d272a73d78c0f9739c)。
- 未修改的源码快照位于 [alwave/upstream](../alwave/upstream)，保留 [MIT 许可](../alwave/upstream/LICENSE)与[第三方声明](../alwave/upstream/THIRD_PARTY_NOTICES.md)；Catalog 音频片段声明见 [NOTICE.txt](../catalog/src/main/assets/alwave/NOTICE.txt)。
- **摘要核对**：运行 `python3 tools/alwave.py`。
- **更新快照**：先在上游验证 6 组参考向量的最大误差低于 `1e-5`，再在父目录准备好固定提交的同级仓库，于 FuyaoUI 根目录运行 `python3 tools/alwave.py --sync ..`。核查差异后执行 `./gradlew :alwave:testDebugUnitTest :alwave:assembleRelease :catalog:assembleRelease` 及 Keyboard 联调构建；发布到本地仓库使用 `:alwave:publishReleasePublicationToStagingRepository`。
