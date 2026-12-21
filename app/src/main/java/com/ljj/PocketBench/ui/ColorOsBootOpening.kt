package com.ljj.PocketBench.ui

import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.media.MediaPlayer
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Message
import android.os.Messenger
import android.os.Process
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.annotation.RawRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.checkbox.Checkbox
import com.itos.coui.icons.CouiIcons
import com.itos.coui.theme.CouiTheme
import com.ljj.PocketBench.R
import java.text.BreakIterator
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/**
 * PocketBench 开机/欢迎流程（ColorOS 17 原版开屏动效复刻，仅首次激活时展示一次）。
 *
 * 素材、时序参数与触感来源：Nevkythera/ColorOS-SplashScreen-Evolution（GPL-3.0）
 *   - c17_guide_first_startup.mp4 + c17_welcome_startup_haptic.he：开机融合
 *   - c17_guide_page_image_background.webp + c17_guide_video_background.mp4 + c17_guide_little_cloth.mp4：欢迎页
 *   - c17_anim_of_complete_page.mp4 + c17_vibration_res_of_complete_page.he：完成页
 *
 * 流程：开机融合 → 欢迎页（你好，PocketBench 已焕然一新）→ 统一用户协议 → 完成页（一切准备就绪）。
 */

val LocalColorOsOpeningActive = staticCompositionLocalOf { false }

private const val PREFS_NAME = "pocketbench_preferences"
private const val PREF_OPENING_ACTIVATED = "coloros_opening_activated"

private enum class OpeningStage(val step: Int) {
    Startup(0),
    Welcome(1),
    Agreements(2),
    Complete(3),
}

@Composable
fun ColorOsBootOpening(
    modifier: Modifier = Modifier,
    onLightSurfaceChange: (Boolean) -> Unit,
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    // 本版本首次启动激活一次开机欢迎流程；激活过之后每次进入应用都直接进主页。
    LaunchedEffect(Unit) {
        if (!preferences.getBoolean(PREF_OPENING_ACTIVATED, false)) {
            preferences.edit().putBoolean(PREF_OPENING_ACTIVATED, true).apply()
        }
    }

    // 关闭系统动画时直接跳过开屏（与旧版行为一致）。
    val animatorScale = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }
    if (animatorScale == 0f) {
        LaunchedEffect(Unit) { onFinished() }
        return
    }

    var stage by remember { mutableStateOf(OpeningStage.Startup) }
    val english = remember { Locale.getDefault().language == "en" }
    val copy = remember(english) { OpeningCopy(english) }

    LaunchedEffect(stage) {
        // 开屏阶段顶部是黑底；进入浅色开屏页后状态栏图标改为深色。
        onLightSurfaceChange(stage != OpeningStage.Startup)
    }
    BackHandler(enabled = stage == OpeningStage.Complete) {
        stage = OpeningStage.Agreements
    }

    AnimatedContent(
        targetState = stage,
        transitionSpec = { c17OpeningPageTransition(initialState, targetState) },
        label = "colorOsOpeningStage",
        modifier = modifier,
    ) { current ->
        // 引导页固定浅色 COUI 方案（与官方实现一致）：即使系统/应用是深色模式，官方控件也保持浅色配色。
        CouiTheme(darkTheme = false) {
            when (current) {
                OpeningStage.Startup -> StartupFusionScene(
                    onFinished = { if (stage == OpeningStage.Startup) stage = OpeningStage.Welcome },
                )
                OpeningStage.Welcome -> WelcomeScene(
                    onFinished = { if (stage == OpeningStage.Welcome) stage = OpeningStage.Agreements },
                )
                OpeningStage.Agreements -> AgreementsPage(
                    copy = copy,
                    onNext = { stage = OpeningStage.Complete },
                )
                OpeningStage.Complete -> CompletePage(
                    copy = copy,
                    onFinish = onFinished,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 全流程文案：欢迎 → 统一用户协议（含开屏公告的《PocketBench 用户协议》）→ 一切准备就绪
// ---------------------------------------------------------------------------
private const val STARTUP_AGREEMENT_TITLE = "PocketBench 用户协议"
private const val STARTUP_AGREEMENT_BODY = """本协议是您与 PocketBench 开发者（以下简称“开发者”）之间，关于下载、安装和使用 PocketBench（以下简称“本应用”）的约定。您点击“同意”即表示已阅读、理解并同意本协议；如不同意，请点击“退出应用”。

一、应用性质
本应用是个人开发的辅助工具，与 OPPO、ColorOS、Android、Google 等官方无隶属、授权或背书关系。机型、适配、资源和公告信息仅供参考，请以实际设备为准。

二、使用规则
请遵守法律法规，不得利用本应用从事违法、侵权、骚扰、诈骗或误导他人的行为。您通过本应用发布的通知内容由您自行负责；实况通知能否显示及样式由系统决定。如您为未成年人，请在监护人同意后使用。

三、设备与资源风险
本应用部分功能涉及 ROOT、LSPD、模块、刷机、ADB 或第三方 APK，可能导致保修失效、系统异常、无法开机或数据丢失，请先备份并自行承担相关后果。

资源专区仅提供索引和来源链接，不存储、不分发安装包。部分资源无法核实原作者和安全性，请自行核验。资源专区另有单独协议，进入时需另行同意。

四、隐私与数据
本应用不提供账号系统，不会主动收集通讯录、短信、精确位置、相册等与功能无关的信息。设备信息、ROOT 状态、通知状态主要在本机读取；应用会访问 GitHub 上的公开配置、公告和更新清单。

五、免责、协议与联系
本应用按现状提供，不保证所有设备可用、服务不中断或资源绝对安全。在法律允许的范围内，开发者不对因使用本应用、第三方资源或高权限操作造成的间接损失、数据丢失、设备损坏等承担责任；法律另有规定的除外。

开发者可能调整功能或更新协议，更新内容以应用内展示为准；如不同意，请停止使用。源码与项目地址：https://github.com/liangfangfa0-afk/PocketBench，源码使用请遵守仓库许可；侵权或协议问题可通过 GitHub Issues 或评论联系。"""

private class OpeningCopy(val english: Boolean) {
    private fun t(zh: String, en: String) = if (english) en else zh

    val next get() = t("同意", "Agree")

    val agreementsTitle get() = t("用户协议", "User agreement")
    val agreementsSummary get() = t("点按标题展开阅读，勾选同意后即可继续", "Tap a title to expand it, tick to agree and continue")
    val agreementsAcceptAll get() = t("我已阅读并同意上述全部协议", "I have read and agree to all agreements above")
    val agreements: List<OpeningAgreement>
        get() = listOf(
            OpeningAgreement(
                STARTUP_AGREEMENT_TITLE,
                t("首次打开应用时的统一协议，与开屏公告一致", "Startup agreement shown on first launch"),
                STARTUP_AGREEMENT_BODY,
            ),
            OpeningAgreement(
                t("使用条款与风险声明", "Terms of use & risk notice"),
                t("理解使用 PocketBench 的权利与义务", "Understand your rights and duties when using PocketBench"),
                t(
                    "PocketBench 是一款开源玩机辅助工具，按“现状”提供。修改系统设置、安装模块或刷入镜像前请确认来源可信，并自行承担可能造成的数据丢失或设备异常风险。",
                    "PocketBench is an open-source device utility provided \"as is\". Before changing system settings, installing modules or flashing images, make sure the source is trustworthy and accept the risk of data loss or device issues.",
                ),
            ),
            OpeningAgreement(
                t("隐私与数据处理说明", "Privacy & data notice"),
                t("了解设备数据如何读取、保存以及何时联网", "Learn what device data is read, stored and when it goes online"),
                t(
                    "PocketBench 的设备状态信息仅在本机读取和保存；只有你主动触发资源索引、公告或更新检查时才会联网访问对应地址。",
                    "Device state is read and stored only on this device. PocketBench goes online only when you explicitly load the resource index, announcements or update checks.",
                ),
            ),
            OpeningAgreement(
                t("Root 与特权访问声明", "Root & privileged access"),
                t("了解 Root、模块与系统级权限的使用边界", "Understand the boundaries of root, modules and system-level permissions"),
                t(
                    "PocketBench 的部分功能依赖 Root、LSPosed 或系统级权限。授予权限或安装模块前请确认来源可信，并自行承担可能造成的设备异常；PocketBench 不会在未经你操作的情况下修改系统分区或自动安装模块。",
                    "Some PocketBench features rely on root, LSPosed or system-level permissions. Before granting access or installing modules, make sure the source is trustworthy and accept the risk of device issues. PocketBench never modifies system partitions or installs modules without your action.",
                ),
            ),
            OpeningAgreement(
                t("开源软件与许可证声明", "Open-source licenses"),
                t("PocketBench 与第三方组件分别依照各自许可证提供", "PocketBench and third-party components are provided under their own licenses"),
                t(
                    "PocketBench 自身源码公开在 GitHub 仓库；COUI-Kit 等第三方组件遵循各自的开源许可证，完整清单可以在“关于 → 开源鸣谢”中查看。",
                    "PocketBench's own source is public on GitHub. Third-party components such as COUI-Kit follow their respective licenses; see About → Open-source credits for the full list.",
                ),
            ),
        )

    val completeTitle get() = t("一切准备就绪", "All set")
    val enterApp get() = t("进入 PocketBench", "Enter PocketBench")
}

private data class OpeningAgreement(
    val title: String,
    val summary: String,
    val body: String,
)

// ---------------------------------------------------------------------------
// 转场：CubicBezier(0.3, 0, 0.1, 1) / 350ms；与 Welcome 相关页面用横向滑入滑出，其余滑动 + 0.9 缩放
// ---------------------------------------------------------------------------
private const val OPENING_TRANSITION_MS = 350

private fun AnimatedContentTransitionScope<OpeningStage>.c17OpeningPageTransition(
    initialState: OpeningStage,
    targetState: OpeningStage,
): ContentTransform {
    // 官方 WelcomeIntro 中开机融合视频与欢迎面板属于同一页面：视频播完直接无缝露出欢迎面板。
    if (initialState == OpeningStage.Startup && targetState == OpeningStage.Welcome) {
        return EnterTransition.None togetherWith ExitTransition.None
    }
    val easing = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)
    val forward = targetState.step > initialState.step
    val welcomeInvolved = initialState == OpeningStage.Welcome || targetState == OpeningStage.Welcome
    if (welcomeInvolved) {
        val enter = slideInHorizontally(
            animationSpec = tween(OPENING_TRANSITION_MS, easing = easing),
            initialOffsetX = { width -> if (forward) width else -(width * 0.3f).toInt() },
        )
        val exit = slideOutHorizontally(
            animationSpec = tween(OPENING_TRANSITION_MS, easing = easing),
            targetOffsetX = { width -> if (forward) -(width * 0.3f).toInt() else width },
        )
        return enter togetherWith exit
    }
    // ColorOS 17 弹性页签：弹簧驱动滑动 + 0.9 缩放，带轻微回弹
    val slideSpring = spring<IntOffset>(dampingRatio = 0.82f, stiffness = 360f)
    val scaleSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 380f)
    val enter = slideInHorizontally(
        animationSpec = slideSpring,
        initialOffsetX = { width -> if (forward) width else -width },
    ) + scaleIn(
        animationSpec = scaleSpring,
        initialScale = 0.9f,
    )
    val exit = slideOutHorizontally(
        animationSpec = slideSpring,
        targetOffsetX = { width -> if (forward) -width else width },
    ) + scaleOut(
        animationSpec = scaleSpring,
        targetScale = 0.9f,
    )
    return enter togetherWith exit
}

// ---------------------------------------------------------------------------
// 原版视频触感（官方 ColorOS 17 链路，移植自 ColorOS-SplashScreen-Evolution GPL-3.0）：
//   · ColorOS 17 设备上通过系统 android.os.RichTapVibrationEffect 原生播放 .he（HE 2.0），
//     由 RichTap 引擎自己解释强度 / 频率 / Curve 包络，整段一条命令播放；
//   · 无 RichTap 的设备回退为 VibrationEffect.createWaveform 波形采样（同包络 12ms 采样）。
// 播放经绑定前台 Service 在独立 HandlerThread 上串行调度，与视频首帧对齐。
// ---------------------------------------------------------------------------
private class OpeningHapticWaveform(
    val timings: LongArray,
    val amplitudes: IntArray,
    val durationMillis: Long = timings.sum(),
)

private class OpeningHapticPattern(source: String) {
    private val root = JSONObject(source)
    val waveform: OpeningHapticWaveform

    init {
        require(root.getJSONObject("Metadata").getInt("Version") == 2)
        require(root.getJSONArray("PatternList").length() > 0)
        waveform = buildWaveform(root)
    }

    /** 与官方 RichTapPattern.fromPosition 同逻辑：裁掉已过事件，连续事件按曲线插值截断。 */
    fun fromPosition(positionMillis: Long): JSONObject? {
        val position = positionMillis.coerceAtLeast(0L)
        val source = root.getJSONArray("PatternList")
        val result = JSONArray()
        for (i in 0 until source.length()) {
            val pattern = source.getJSONObject(i)
            val absolute = pattern.getLong("AbsoluteTime")
            val skipped = (position - absolute).coerceAtLeast(0L)
            val events = pattern.getJSONArray("Pattern")
            val remainingEvents = JSONArray()
            for (j in 0 until events.length()) {
                val event = events.getJSONObject(j).getJSONObject("Event")
                val relative = event.getLong("RelativeTime")
                val remaining: JSONObject? = if (relative >= skipped) {
                    JSONObject(event.toString()).put("RelativeTime", relative - skipped)
                } else {
                    if (event.getString("Type") != "continuous") null
                    else trimContinuous(event, skipped - relative)
                }
                if (remaining != null) remainingEvents.put(JSONObject().put("Event", remaining))
            }
            if (remainingEvents.length() > 0) {
                result.put(
                    JSONObject()
                        .put("AbsoluteTime", (absolute - position).coerceAtLeast(0L))
                        .put("Pattern", remainingEvents),
                )
            }
        }
        if (result.length() == 0) return null
        return JSONObject(root.toString()).put("PatternList", result)
    }

    /** 编译为 RichTap HE 原生事件包（与官方 RichTapPattern.packet 同结构）。 */
    fun packet(position: Long, pid: Int, sequence: Int): IntArray? {
        val groups = fromPosition(position)?.getJSONArray("PatternList") ?: return null
        if (groups.length() !in 1..10) return null
        val out = ArrayList<Int>()
        out += 2
        out += 2
        out += pid
        out += sequence
        out += (groups.length() shl 16) or groups.length()
        for (index in 0 until groups.length()) {
            val group = groups.getJSONObject(index)
            val events = group.getJSONArray("Pattern")
            out += index
            out += group.getInt("AbsoluteTime")
            out += events.length()
            for (e in 0 until events.length()) addEvent(out, events.getJSONObject(e).getJSONObject("Event"))
        }
        return out.toIntArray()
    }

    private fun addEvent(out: MutableList<Int>, event: JSONObject) {
        val parameters = event.getJSONObject("Parameters")
        val continuous = event.getString("Type") == "continuous"
        val curve = if (continuous) parameters.getJSONArray("Curve") else null
        out += if (continuous) 4096 else 4097
        out += if (curve != null) 6 + 3 * curve.length() else 5
        out += event.getInt("Index")
        out += event.getInt("RelativeTime")
        out += parameters.getInt("Intensity")
        out += parameters.getInt("Frequency")
        out += if (continuous) event.getInt("Duration") else 0
        if (curve != null) {
            out += curve.length()
            for (k in 0 until curve.length()) {
                val point = curve.getJSONObject(k)
                out += point.getInt("Time")
                out += (point.getDouble("Intensity") * 100).toInt()
                out += point.getInt("Frequency")
            }
        }
    }

    private fun trimContinuous(event: JSONObject, skipped: Long): JSONObject? {
        val duration = event.getInt("Duration")
        if (skipped >= duration) return null
        val parameters = event.getJSONObject("Parameters")
        val curve = parameters.getJSONArray("Curve")
        var before: JSONObject? = null
        var after: JSONObject? = null
        for (k in 0 until curve.length()) {
            val point = curve.getJSONObject(k)
            if (point.getInt("Time") <= skipped) before = point
            if (point.getInt("Time") > skipped && after == null) after = point
        }
        val b = before ?: return null
        val a = after ?: return null
        val from = b.getInt("Time")
        val to = a.getInt("Time")
        val fraction = (skipped - from).toDouble() / (to - from)
        fun interpolated(key: String): Double {
            val x = b.getDouble(key)
            val y = a.getDouble(key)
            return x + (y - x) * fraction
        }
        val points = JSONArray()
        points.put(
            JSONObject()
                .put("Time", 0)
                .put("Intensity", interpolated("Intensity"))
                .put("Frequency", interpolated("Frequency").roundToInt()),
        )
        for (k in 0 until curve.length()) {
            val point = curve.getJSONObject(k)
            if (point.getInt("Time") > skipped) {
                points.put(JSONObject(point.toString()).put("Time", point.getInt("Time") - skipped))
            }
        }
        val newParameters = JSONObject(parameters.toString()).put("Curve", points)
        return JSONObject(event.toString())
            .put("RelativeTime", 0)
            .put("Duration", duration - skipped)
            .put("Parameters", newParameters)
    }

    fun waveformFromPosition(positionMillis: Long): OpeningHapticWaveform? {
        val trimmed = fromPosition(positionMillis) ?: return null
        return runCatching { buildWaveform(trimmed) }.getOrNull()
    }

    /** 把 HE JSON 合成为 VibrationEffect 波形（幅度 0..255，12ms 包络采样）。 */
    private fun buildWaveform(source: JSONObject): OpeningHapticWaveform {
        val events = mutableListOf<Pair<Long, JSONObject>>()
        val patternList = source.getJSONArray("PatternList")
        for (i in 0 until patternList.length()) {
            val wrapper = patternList.getJSONObject(i)
            val absolute = wrapper.getLong("AbsoluteTime")
            val patterns = wrapper.getJSONArray("Pattern")
            for (j in 0 until patterns.length()) {
                val event = patterns.getJSONObject(j).getJSONObject("Event")
                events += (absolute + event.getLong("RelativeTime")) to event
            }
        }
        events.sortBy { it.first }

        val timings = mutableListOf<Long>()
        val amplitudes = mutableListOf<Int>()
        fun append(duration: Long, amplitude: Int) {
            if (duration <= 0L) return
            if (amplitudes.lastOrNull() == amplitude) {
                timings[timings.lastIndex] += duration
            } else {
                timings += duration
                amplitudes += amplitude
            }
        }
        var position = 0L
        for ((start, event) in events) {
            if (start < position) continue
            append(start - position, 0)
            position = start
            val parameters = event.getJSONObject("Parameters")
            val peak = parameters.getDouble("Intensity") * 255.0 / 100.0
            when (event.getString("Type")) {
                "transient" -> {
                    append(TRANSIENT_MS, peak.roundToInt().coerceIn(0, 255))
                    position += TRANSIENT_MS
                }
                "continuous" -> {
                    val duration = event.getLong("Duration")
                    val curve = parameters.getJSONArray("Curve")
                    val points = (0 until curve.length()).map { index ->
                        val point = curve.getJSONObject(index)
                        point.getLong("Time") to point.getDouble("Intensity")
                    }
                    for (k in 0 until points.size - 1) {
                        val (from, low) = points[k]
                        val (to, high) = points[k + 1]
                        if (to <= from) continue
                        var sample = from
                        while (sample < to) {
                            val length = minOf(ENVELOPE_SAMPLE_MS, to - sample)
                            val fraction = (sample - from + length / 2.0) / (to - from)
                            val amplitude = (peak * (low + (high - low) * fraction)).roundToInt().coerceIn(0, 255)
                            append(length, amplitude)
                            sample += ENVELOPE_SAMPLE_MS
                        }
                    }
                    position += duration
                }
            }
        }
        val activeSegments = amplitudes.indexOfLast { it > 0 } + 1
        require(activeSegments > 0)
        return OpeningHapticWaveform(
            timings.take(activeSegments).toLongArray(),
            amplitudes.take(activeSegments).toIntArray(),
        )
    }

    private companion object {
        const val TRANSIENT_MS = 18L
        const val ENVELOPE_SAMPLE_MS = 12L
    }
}

/** 波形回退输出（无 RichTap 时使用）：单参 vibrate，保留幅度包络。 */
private class OpeningWaveformOutput(context: Context) {
    private val appContext = context.applicationContext
    private val vibrator: Vibrator? = runCatching {
        appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
    }.getOrNull()
    private val patterns = HashMap<Int, OpeningHapticPattern?>()

    fun isSupported(): Boolean = runCatching {
        feedbackEnabled() && vibrator?.hasVibrator() == true
    }.getOrDefault(false)

    fun play(@RawRes rawId: Int, positionMillis: Long) {
        runCatching {
            if (!feedbackEnabled()) return
            val device = vibrator ?: return
            if (!device.hasVibrator()) return
            val pattern = patterns.getOrPut(rawId) {
                runCatching {
                    val text = appContext.resources.openRawResource(rawId).bufferedReader().use { it.readText() }
                    OpeningHapticPattern(text)
                }.getOrNull()
            } ?: return
            val remaining = if (positionMillis <= 0L) pattern.waveform else pattern.waveformFromPosition(positionMillis)
            if (remaining == null || remaining.timings.isEmpty()) return
            val effect = if (device.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(remaining.timings, remaining.amplitudes, -1)
            } else {
                val binary = binaryEnvelope(remaining)
                VibrationEffect.createWaveform(binary.timings, binary.amplitudes, -1)
            }
            synchronized(lock) {
                device.vibrate(effect)
                activeOutput = this
            }
        }
    }

    /** 无幅度控制的马达：把强度包络编码成 4ms 时间片占空比，保留渐强渐弱。 */
    private fun binaryEnvelope(waveform: OpeningHapticWaveform): OpeningHapticWaveform {
        val timings = mutableListOf<Long>()
        val amplitudes = mutableListOf<Int>()
        waveform.timings.forEachIndexed { index, duration ->
            val amplitude = waveform.amplitudes[index]
            if (amplitude <= 0) {
                timings += duration
                amplitudes += 0
                return@forEachIndexed
            }
            var remaining = duration
            while (remaining > 0) {
                val slot = minOf(PWM_SLOT_MS, remaining)
                val on = (slot * amplitude + 127) / 255
                if (on > 0) {
                    timings += on
                    amplitudes += 255
                }
                if (slot - on > 0) {
                    timings += slot - on
                    amplitudes += 0
                }
                remaining -= slot
            }
        }
        return OpeningHapticWaveform(timings.toLongArray(), amplitudes.toIntArray())
    }

    fun stop() {
        synchronized(lock) {
            // 上一页释放时新一页可能已经起播，不能误停新的触感。
            if (activeOutput !== this) return
            activeOutput = null
            runCatching { vibrator?.cancel() }
        }
    }

    private fun feedbackEnabled(): Boolean = runCatching {
        Settings.System.getInt(appContext.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0
    }.getOrDefault(false)

    private companion object {
        const val PWM_SLOT_MS = 4L
        val lock = Any()
        var activeOutput: OpeningWaveformOutput? = null
    }
}

private object OpeningHapticProtocol {
    const val Play = 1
    const val Stop = 2
    const val Accepted = 3
    const val Unavailable = 4
    const val Prepare = 5
    const val Ready = 6
    const val Expired = 7
    const val Origin = "origin"
    const val Deadline = "deadline"
}

/**
 * 与官方 GuideHapticService 等价的前台绑定服务：在独立 HandlerThread 上把 .he 编译成
 * RichTap 原生事件包，交给系统 RichTapVibrationEffect 播放。使用单参 vibrator.vibrate(effect)，
 * 避免 ColorOS 把显式 USAGE_TOUCH 的强度包络压平成常量。
 */
class OpeningGuideHapticService : Service() {
    private lateinit var handler: Handler
    private val tracks = mutableMapOf<Int, OpeningHapticPattern>()
    private val api by lazy { RichTapPlayer() }
    private val vibrator by lazy { getSystemService(VibratorManager::class.java).defaultVibrator }
    private var playing: Int? = null

    override fun onCreate() {
        super.onCreate()
        handler = Handler(worker.looper) { message ->
            when (message.what) {
                OpeningHapticProtocol.Prepare -> prepare(message)
                OpeningHapticProtocol.Play -> play(message)
                OpeningHapticProtocol.Stop -> if (playing == message.arg1) stopTrack()
            }
            true
        }
    }

    override fun onBind(intent: Intent): IBinder = Messenger(handler).binder

    private fun prepare(message: Message) {
        val result = runCatching {
            val id = message.arg2
            require(
                id == R.raw.c17_welcome_startup_haptic ||
                    id == R.raw.c17_vibration_res_of_complete_page,
            )
            api
            tracks.getOrPut(id) {
                resources.openRawResource(id).bufferedReader().use { OpeningHapticPattern(it.readText()) }
            }
        }.onFailure { Log.w(TAG, "RichTap unavailable", it) }
        reply(message, if (result.isSuccess) OpeningHapticProtocol.Ready else OpeningHapticProtocol.Unavailable)
    }

    private fun play(message: Message) {
        val status = runCatching {
            stopTrack()
            val position = SystemClock.elapsedRealtime() - message.data.getLong(OpeningHapticProtocol.Origin)
            val remaining = tracks.getValue(message.arg2).packet(position, Process.myPid(), message.arg1)
            if (SystemClock.elapsedRealtime() >= message.data.getLong(OpeningHapticProtocol.Deadline)) {
                return@runCatching OpeningHapticProtocol.Expired
            }
            if (remaining != null &&
                Settings.System.getInt(contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0
            ) {
                playing = message.arg1
                // HE 原始强度/频率包络必须由 RichTap 自己解释；显式写 USAGE_TOUCH 会被 ColorOS
                // 按触控反馈等级压平成常量，所以这里与原生 oshin 一样走单参 vibrate(effect)。
                vibrator.vibrate(api.effect(remaining))
            }
            OpeningHapticProtocol.Accepted
        }.getOrElse {
            stopTrack()
            Log.w(TAG, "RichTap playback failed", it)
            OpeningHapticProtocol.Unavailable
        }
        reply(message, status)
    }

    private fun reply(message: Message, status: Int) {
        runCatching { message.replyTo.send(Message.obtain(null, status, message.arg1, 0)) }
            .onFailure { if (playing == message.arg1) stopTrack() }
    }

    private fun stopTrack() {
        if (playing == null) return
        playing = null
        // RichTap 引擎用全零参数命令停止正在播放的 HE 序列，同样走单参。
        runCatching { vibrator.vibrate(api.stopEffect) }
            .onFailure { runCatching { vibrator.cancel() } }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        handler.post { stopTrack() }
        super.onDestroy()
    }

    private companion object {
        const val TAG = "PocketBench-GuideHaptic"
        val worker by lazy { HandlerThread("PocketBench-RichTap").apply { start() } }
    }

    private class RichTapPlayer {
        private val type = Class.forName("android.os.RichTapVibrationEffect")
        private val int = Integer.TYPE

        init {
            val support = type.getMethod("checkIfRichTapSupport").invoke(null) as Int
            check((support ushr 8 and 0xff) >= 23) { "HE 2.0 unavailable" }
        }

        private val create = type.getMethod("createPatternHeWithParam", IntArray::class.java, int, int, int, int)
        val stopEffect = type.getMethod("createPatternHeParameter", int, int, int)
            .invoke(null, 0, 0, 0) as VibrationEffect

        fun effect(packet: IntArray): VibrationEffect =
            create.invoke(null, packet, 1, 0, 255, 0) as VibrationEffect
    }
}

/**
 * 与官方 GuideHapticRouter 等价的调度器：所有页面交接、Service 回调和回退震动都在同一个
 * looper 上串行。优先走 RichTap 原生 HE；绑定超时 1500ms、服务不可用/播放失败时回退波形。
 * 失败状态只在本进程内记忆（不持久化），下次启动仍会重新尝试 HE 路径。
 */
private class OpeningGuideHapticRouter private constructor(private val context: Context) {
    private val handler = Handler(HandlerThread("PocketBench-GuideHaptic").apply { start() }.looper)
    private val replies: Messenger = Messenger(
        Handler(handler.looper) { message ->
            val track = active
            if (track != null && track.sequence == message.arg1 && connection != null) {
                when (message.what) {
                    OpeningHapticProtocol.Ready ->
                        connection?.remote?.let { send(it, track, OpeningHapticProtocol.Play) }
                    OpeningHapticProtocol.Accepted -> handler.removeCallbacks(timeout)
                    else -> fallback(disableOnThisBuild = message.what == OpeningHapticProtocol.Unavailable)
                }
            }
            true
        },
    )
    private val output = OpeningWaveformOutput(context)
    private var disabled = false
    private var active: Track? = null
    private var sequence = 0
    private var connection: Connection? = null
    private val timeout = Runnable { fallback(disableOnThisBuild = false) }
    private val unbindIfIdle = Runnable { if (active == null) disconnect() }

    private data class Track(
        val owner: Any,
        val raw: Int,
        val origin: Long,
        val sequence: Int,
        val current: () -> Boolean,
        val deadline: Long,
    )

    fun play(owner: Any, @RawRes raw: Int, position: Long, current: () -> Boolean) {
        val now = SystemClock.elapsedRealtime()
        handler.post {
            if (!current() || !output.isSupported()) return@post
            handler.removeCallbacks(unbindIfIdle)
            stopActive()
            val track = Track(owner, raw, now - position, ++sequence, current, now + 1500)
            active = track
            if (disabled) {
                playWave(track)
                return@post
            }
            handler.postDelayed(timeout, (track.deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0))
            val bound = connection
            if (bound == null) {
                val next = Connection()
                connection = next
                val intent = Intent(context, OpeningGuideHapticService::class.java)
                val ok = runCatching {
                    context.bindService(intent, Context.BIND_AUTO_CREATE, { handler.post(it) }, next)
                }.getOrDefault(false)
                if (!ok) fallback(disableOnThisBuild = false)
            } else {
                bound.remote?.let { send(it, track, OpeningHapticProtocol.Prepare) }
            }
        }
    }

    fun stop(owner: Any) {
        handler.post {
            if (active?.owner !== owner) return@post
            stopActive()
            handler.postDelayed(unbindIfIdle, 350)
        }
    }

    private fun send(remote: Messenger, track: Track, command: Int) {
        if (!track.current()) return
        val message = Message.obtain(null, command, track.sequence, track.raw)
        message.data.putLong(OpeningHapticProtocol.Origin, track.origin)
        message.data.putLong(OpeningHapticProtocol.Deadline, track.deadline)
        message.replyTo = replies
        runCatching { remote.send(message) }.onFailure { fallback(disableOnThisBuild = true) }
    }

    private fun stopActive() {
        handler.removeCallbacks(timeout)
        active?.let { sendStop(it.sequence) }
        active = null
        output.stop()
    }

    private fun sendStop(sequence: Int) {
        runCatching { connection?.remote?.send(Message.obtain(null, OpeningHapticProtocol.Stop, sequence, 0)) }
    }

    private fun fallback(disableOnThisBuild: Boolean) {
        handler.removeCallbacks(timeout)
        if (disableOnThisBuild) disabled = true
        active?.let { sendStop(it.sequence) }
        disconnect()
        active?.let(::playWave)
    }

    private fun playWave(track: Track) {
        if (!track.current()) return
        runCatching {
            output.play(track.raw, SystemClock.elapsedRealtime() - track.origin)
            Log.d(TAG, "Waveform fallback raw=${track.raw}")
        }.onFailure { Log.w(TAG, "Cannot play guide waveform", it) }
    }

    private fun disconnect() {
        val bound = connection ?: return
        connection = null
        runCatching { context.unbindService(bound) }
    }

    private inner class Connection : ServiceConnection {
        var remote: Messenger? = null

        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            if (connection !== this) return
            val messenger = Messenger(binder)
            remote = messenger
            active?.let { send(messenger, it, OpeningHapticProtocol.Prepare) }
        }

        override fun onServiceDisconnected(name: ComponentName) {
            if (connection === this) fallback(disableOnThisBuild = true)
        }

        override fun onBindingDied(name: ComponentName) {
            if (connection === this) fallback(disableOnThisBuild = false)
        }

        override fun onNullBinding(name: ComponentName) {
            if (connection === this) fallback(disableOnThisBuild = true)
        }
    }

    companion object {
        const val TAG = "PocketBench-GuideHaptic"
        private var instance: OpeningGuideHapticRouter? = null

        @Synchronized
        fun get(context: Context): OpeningGuideHapticRouter =
            instance ?: OpeningGuideHapticRouter(context.applicationContext).also { instance = it }
    }
}

/** 点击/选择反馈：系统标准轻触震动（仅短触控件用，视频触感不走这里）。 */
private object OpeningHaptics {
    fun click(context: Context) {
        runCatching {
            val enabled = Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0
            if (!enabled) return
            val device = context.applicationContext.getSystemService(VibratorManager::class.java)?.defaultVibrator ?: return
            if (!device.hasVibrator()) return
            device.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
        }
    }
}

/**
 * 单个视频与官方触感状态机的桥接（对齐 ColorOS-SplashScreen-Evolution 的
 * BootregVideoPlayer + OnboardingAnimationHaptics + AnimationHapticPlayback）：
 * 视频第一帧真正渲染（onSurfaceTextureUpdated）时才按当前播放位置起播触感；
 * 每次循环结束先 reset（停当前触感并等下一轮首帧），在下一轮首帧重新对齐起播；
 * 全部播完 / 出错 / 页面销毁时立即停止。
 */
internal class PbHapticBridge(private val context: Context) {
    private val router by lazy { OpeningGuideHapticRouter.get(context) }
    private val owner = Any()
    private val generation = AtomicLong()
    var resId: Int = 0
    var player: MediaPlayer? = null
    private var active = false
    private var released = false
    private var awaitingFrame = true
    private var playing = false

    fun begin() {
        released = false
        active = true
        awaitingFrame = true
    }

    fun onFrame() {
        if (resId == 0 || released || !active || !awaitingFrame) return
        val currentPlayer = player ?: return
        if (!runCatching { currentPlayer.isPlaying }.getOrDefault(false)) return
        awaitingFrame = false
        playing = true
        val position = runCatching { currentPlayer.currentPosition.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
        val token = generation.incrementAndGet()
        router.play(owner, resId, position) {
            generation.get() == token && active && !released && feedbackEnabled()
        }
    }

    /** 本轮播完：停当前触感，等下一轮首帧重新对齐起播（官方 completion 里的 haptics.reset）。 */
    fun reset() {
        awaitingFrame = true
        if (playing) {
            playing = false
            stopPlayback()
        }
    }

    /** 全部播完或出错：停止且不再等待新帧。 */
    fun finish() {
        active = false
        awaitingFrame = false
        playing = false
        stopPlayback()
    }

    fun release() {
        released = true
        active = false
        awaitingFrame = false
        playing = false
        stopPlayback()
    }

    private fun stopPlayback() {
        generation.incrementAndGet()
        runCatching { router.stop(owner) }
    }

    private fun feedbackEnabled(): Boolean = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0
    }.getOrDefault(false)
}

// ---------------------------------------------------------------------------
// 阶段 0：开屏融合动画（单点分裂 → 四球绕转 → 融合成发光圆角方块 → 白屏铺满）+ 原版启动触感
// 素材与播放方式完全对齐 ColorOS-SplashScreen-Evolution 的 WelcomeIntro 启动段。
// ---------------------------------------------------------------------------
@Composable
private fun StartupFusionScene(onFinished: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        BootregVideoPlayer(
            videoResId = R.raw.c17_guide_first_startup,
            hapticResId = R.raw.c17_welcome_startup_haptic,
            scaleMode = BootregVideoScaleMode.Stretch,
            playCount = 1,
            backgroundColor = Color.Black,
            onCompleted = onFinished,
            onError = { _, _ -> onFinished() },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

// ---------------------------------------------------------------------------
// 阶段 1：欢迎页（完全按 ColorOS 官方 WelcomeIntro 的组合方式播放官方素材）：
//   · c17_guide_page_image_background.webp 浅色底图 + c17_guide_video_background.mp4 循环流动背景
//   · c17_guide_little_cloth.mp4 小布探头（左右分屏 matte 视频，由 BootregMatteVideoSandwich 合成）
//   · 面板自 0dp 滑到 72dp（540ms）→ 回弹 62dp（180ms）→ 72dp（180ms），圆角同步到 32dp
//   · 文案逐字出现后，面板 600ms 滑回、文字 400ms 淡出，48ms 后进入引导页
// 文案渲染使用 COUI 官方 Text（HomeTitle）。
// ---------------------------------------------------------------------------
@Composable
private fun WelcomeScene(onFinished: () -> Unit) {
    val firstTitle = "你好\nHello"
    val secondTitle = "PocketBench\n已焕然一新"
    var slideDownCompleted by remember { mutableStateOf(false) }
    var welcomeDollFinished by remember { mutableStateOf(false) }
    var dollFirstFrame by remember { mutableStateOf(false) }
    var dollVisible by remember { mutableStateOf(false) }
    var dollPeeked by remember { mutableStateOf(false) }
    var shownTitle by remember { mutableStateOf("") }
    var secondTitleActive by remember { mutableStateOf(false) }
    val panelOffset = remember { Animatable(0f) }
    val panelCorner = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        val slideEasing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
        coroutineScope {
            launch {
                panelCorner.animateTo(32f, tween(durationMillis = 300, easing = slideEasing))
            }
            launch {
                panelOffset.animateTo(72f, tween(durationMillis = 540, easing = slideEasing))
                panelOffset.animateTo(62f, tween(durationMillis = 180, easing = slideEasing))
                panelOffset.animateTo(72f, tween(durationMillis = 180, easing = slideEasing))
            }
        }
        slideDownCompleted = true
        // 面板落定后启动小布动画；文字必须等小布探头完成后才开始（对齐官方时序）。
        dollVisible = true
    }
    LaunchedEffect(slideDownCompleted, dollFirstFrame, welcomeDollFinished) {
        if (!slideDownCompleted) return@LaunchedEffect
        if (dollPeeked) return@LaunchedEffect
        if (welcomeDollFinished || dollFirstFrame) {
            if (dollFirstFrame) delay(300)
            dollPeeked = true
        }
    }
    // 兜底：面板落定后 1.5s 仍未等到首帧（设备解码异常），也放行文字。
    LaunchedEffect(slideDownCompleted) {
        if (!slideDownCompleted) return@LaunchedEffect
        delay(1_500)
        if (!dollPeeked) dollPeeked = true
    }
    LaunchedEffect(dollPeeked, firstTitle, secondTitle) {
        if (!dollPeeked) return@LaunchedEffect
        val secondParts = secondTitle.split('\n', limit = 2)
        val secondLead = secondParts.first() + if (secondParts.size > 1) "\n" else ""
        val characterCount = (firstTitle.length + secondTitle.length).coerceAtLeast(1)
        // 打字窗口对齐小布视频（6.07s）：留出 0.6s 探头 + 尾部停顿，文字走完时小布恰好播完。
        val intervalMillis = ((5_467L - 950L - 50L - 200L) / characterCount)
            .coerceAtLeast(22L)
        welcomeCharacterEnds(firstTitle).forEach { end ->
            shownTitle = firstTitle.take(end)
            delay(intervalMillis)
        }
        delay(950)
        shownTitle = ""
        secondTitleActive = true
        delay(50)
        welcomeCharacterEnds(secondLead).forEach { end ->
            shownTitle = secondLead.take(end)
            delay(intervalMillis)
        }
        if (secondParts.size > 1) delay(200)
        val tail = secondParts.getOrNull(1).orEmpty()
        welcomeCharacterEnds(tail).forEach { end ->
            shownTitle = secondLead + tail.take(end)
            delay(intervalMillis)
        }
        // 隐藏小布后再等面板滑回；视频结束不能阻塞页面切换。
        delay(100)
        coroutineScope {
            launch {
                panelOffset.animateTo(
                    0f,
                    tween(durationMillis = 600, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)),
                )
            }
            launch {
                titleAlpha.animateTo(
                    0f,
                    tween(durationMillis = 400, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)),
                )
            }
        }
        delay(48)
        onFinished()
    }

    val welcomeDollVisible = dollVisible && !welcomeDollFinished
    BootregMatteVideoSandwich(
        videoResId = R.raw.c17_guide_little_cloth,
        scaleMode = BootregVideoScaleMode.Stretch,
        playCount = 1,
        autoPlay = welcomeDollVisible,
        layersVisible = welcomeDollVisible,
        // The 2160x360 asset contains two 1080x360 halves: a native 360x120 dp strip.
        // Keep it outside the translated/clipped panel so the foreground can cross its edge.
        layerModifier = Modifier.requiredSize(width = 360.dp, height = 120.dp),
        onFirstFrame = { dollFirstFrame = true },
        onCompleted = { welcomeDollFinished = true },
        onError = { welcomeDollFinished = true },
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = panelOffset.value.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = panelCorner.value.dp,
                        topEnd = panelCorner.value.dp,
                    ),
                ),
        ) {
            Image(
                painter = painterResource(R.drawable.c17_guide_page_image_background),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
            BootregVideoPlayer(
                videoResId = R.raw.c17_guide_video_background,
                playCount = Int.MAX_VALUE,
                scaleMode = BootregVideoScaleMode.Stretch,
                backgroundColor = Color.Transparent,
                modifier = Modifier.fillMaxSize(),
            )
            // 欢迎页打字机：原版 ColorOS 效果（逐字出现 + 阻尼弹簧缩放 + 第二行四色渐变 + 闪烁光标）。
            WelcomeTypewriter(
                text = shownTitle,
                fullText = if (secondTitleActive) secondTitle else firstTitle,
                gradientStart = if (secondTitleActive) {
                    secondTitle.indexOf('\n').let { if (it < 0) 0 else it + 1 }
                } else {
                    -1
                },
                active = slideDownCompleted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 72.dp, start = 32.dp, end = 32.dp)
                    .graphicsLayer(alpha = titleAlpha.value),
            )
        }
    }
}

/**
 * 打字机（原版 ColorOS 效果复刻）：逐字 alpha 400ms 线性出现 + 阻尼弹簧缩放 584ms；
 * 第二段第二行使用 #00A1FF → #4964FD → #C851E6 → #D64878 横向渐变；字光标 2dp 竖线闪烁。
 */
private fun welcomeGlyphScaleProgress(fraction: Float): Float {
    val frequency = 2.0 * Math.PI / 0.55
    val damping = 0.6
    val dampedFrequency = frequency * sqrt(1.0 - damping * damping)
    fun response(time: Double) = 1.0 - exp(-damping * frequency * time) *
        (cos(dampedFrequency * time) + damping * frequency / dampedFrequency * sin(dampedFrequency * time))
    return (response(fraction.toDouble()) / response(1.0)).toFloat()
}

private fun welcomeCharacterEnds(text: String): List<Int> {
    val iterator = BreakIterator.getCharacterInstance().apply { setText(text) }
    return buildList {
        iterator.first()
        var end = iterator.next()
        while (end != BreakIterator.DONE) {
            add(end)
            end = iterator.next()
        }
    }
}

@Composable
private fun WelcomeTypewriter(
    text: String,
    fullText: String,
    gradientStart: Int,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val births = remember(fullText) { mutableMapOf<Int, Long>() }
    val ends = remember(text) { welcomeCharacterEnds(text) }
    LaunchedEffect(text, fullText) {
        births.keys.retainAll(ends.toSet())
        val now = SystemClock.uptimeMillis()
        ends.forEach { births.putIfAbsent(it, now) }
    }
    var frame by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    val started = remember(active) { SystemClock.uptimeMillis() }
    LaunchedEffect(active, text) {
        if (active) {
            while (true) {
                withFrameNanos { frame = SystemClock.uptimeMillis() }
            }
        }
    }
    val ink = Color(0xFF17181A)
    val style = TextStyle(
        color = ink,
        fontSize = 40.sp,
        lineHeight = 50.sp,
        fontWeight = FontWeight.SemiBold,
    )
    BoxWithConstraints(modifier.semantics { contentDescription = text }) {
        val width = constraints.maxWidth
        val plain = measurer.measure(fullText, style, constraints = Constraints(maxWidth = width))
        val gradientBounds = if (gradientStart in fullText.indices) {
            (gradientStart until fullText.length).filter { fullText[it] != '\n' }
                .map { plain.getBoundingBox(it) }
        } else {
            emptyList()
        }
        val brush = Brush.horizontalGradient(
            listOf(Color(0xFF00A1FF), Color(0xFF4964FD), Color(0xFFC851E6), Color(0xFFD64878)),
            startX = gradientBounds.minOfOrNull { it.left } ?: 0f,
            endX = (gradientBounds.maxOfOrNull { it.right } ?: width.toFloat()).coerceAtLeast(1f),
        )
        val annotated = buildAnnotatedString {
            append(fullText)
            if (gradientStart in fullText.indices) {
                addStyle(SpanStyle(brush = brush), gradientStart, length)
            }
        }
        val layout = measurer.measure(annotated, style, constraints = Constraints(maxWidth = width))
        Canvas(Modifier.fillMaxWidth().height(with(density) { layout.size.height.toDp() })) {
            var start = 0
            ends.forEach { end ->
                if (end <= fullText.length && fullText.substring(start, end) != "\n") {
                    val boxes = (start until end).map { layout.getBoundingBox(it) }
                    val left = boxes.minOf { it.left }
                    val right = boxes.maxOf { it.right }
                    val top = boxes.minOf { it.top }
                    val bottom = boxes.maxOf { it.bottom }
                    val elapsed = (frame - (births[end] ?: frame)).coerceAtLeast(0)
                    val alpha = (elapsed / 400f).coerceIn(0f, 1f)
                    val progress = welcomeGlyphScaleProgress((elapsed / 584f).coerceIn(0f, 1f))
                    scale(0.8f + 0.2f * progress, pivot = Offset((left + right) / 2, (top + bottom) / 2)) {
                        clipRect(left, top, right, bottom) { drawText(layout, alpha = alpha) }
                    }
                }
                start = end
            }
            if (active) {
                val caret = layout.getCursorRect(text.length.coerceAtMost(fullText.length))
                val elapsed = (frame - started).coerceAtLeast(0)
                val alpha = if (elapsed < 333) {
                    elapsed / 333f
                } else {
                    val phase = ((elapsed - 333) % 900) / 450f
                    val value = if (phase <= 1f) 1f - phase else phase - 1f
                    CubicBezierEasing(0.17f, 0f, 0.83f, 1f).transform(value)
                }
                val x = caret.left + 4.dp.toPx()
                drawLine(ink.copy(alpha = alpha), Offset(x, caret.top), Offset(x, caret.bottom), 2.dp.toPx())
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 各设置页公共外框：浅色底图 + 安全区 + 24dp 左右边距
// ---------------------------------------------------------------------------
@Composable
private fun OpeningPage(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        OpeningBackground()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 22.dp),
        ) {
            content()
        }
    }
}

// ---------------------------------------------------------------------------
// 阶段 2：统一用户协议（ColorOS 官方协议页排版：半透明白色卡片 + 编号 + 展开箭头 + 统一勾选）
// 除原有 4 份声明外，还写入了开屏公告里的《PocketBench 用户协议》全文。
// ---------------------------------------------------------------------------
@Composable
private fun AgreementsPage(
    copy: OpeningCopy,
    onNext: () -> Unit,
) {
    val context = LocalContext.current
    var expanded by remember { mutableIntStateOf(-1) }
    var accepted by remember { mutableStateOf(false) }
    val ink = CouiTheme.colorScheme.onSurface
    val muted = CouiTheme.colorScheme.onSurfaceVariant
    OpeningPage {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.height(6.dp))
            PbText(
                text = copy.agreementsTitle,
                color = ink,
                fontSize = 30.sp,
                lineHeight = 37.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(10.dp))
            PbText(
                text = copy.agreementsSummary,
                color = muted,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
            Spacer(Modifier.height(18.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                copy.agreements.forEachIndexed { index, agreement ->
                    OpeningAgreementCard(
                        agreement = agreement,
                        number = index + 1,
                        expanded = expanded == index,
                        onToggle = { expanded = if (expanded == index) -1 else index },
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
            // 统一确认行：官方半透明白卡 + COUI 官方 Checkbox。
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.76f))
                    .clickable {
                        OpeningHaptics.click(context)
                        accepted = !accepted
                    }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = accepted)
                PbText(
                    text = copy.agreementsAcceptAll,
                    color = ink,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.weight(1f).padding(start = 9.dp),
                )
            }
            OpeningCapsuleButton(
                label = copy.next,
                enabled = accepted,
                onClick = onNext,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp, bottom = 10.dp),
            )
        }
    }
}

@Composable
private fun OpeningAgreementCard(
    agreement: OpeningAgreement,
    number: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val context = LocalContext.current
    val ink = CouiTheme.colorScheme.onSurface
    val muted = CouiTheme.colorScheme.onSurfaceVariant
    val arrowRotation by animateFloatAsState(
        // COUI 官方 Next 图标默认朝右：收起时转 90° 朝下，展开时转 270° 朝上。
        targetValue = if (expanded) 270f else 90f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 340f),
        label = "agreementArrow",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.72f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    OpeningHaptics.click(context)
                    onToggle()
                }
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PbText(
                text = number.toString(),
                color = muted,
                fontSize = 13.sp,
                modifier = Modifier.width(24.dp),
            )
            PbText(
                text = agreement.title,
                color = ink,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            Image(
                imageVector = CouiIcons.Filled.Next,
                contentDescription = null,
                colorFilter = ColorFilter.tint(muted),
                modifier = Modifier
                    .padding(start = 10.dp)
                    .size(22.dp)
                    .graphicsLayer(rotationZ = arrowRotation),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(280), expandFrom = Alignment.Top) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(240), shrinkTowards = Alignment.Top) + fadeOut(tween(140)),
        ) {
            Column(modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 20.dp)) {
                PbText(
                    text = agreement.summary,
                    color = muted,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                )
                Spacer(Modifier.height(14.dp))
                PbText(
                    text = agreement.body,
                    color = ink,
                    fontSize = 15.sp,
                    lineHeight = 25.sp,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 阶段 3：完成页（官方完成页撒花素材 c17_anim_of_complete_page.mp4 的 matte 合成播放
//          + 图标 + 逐字标题 + 底部大箭头按钮 + 原版完成触感）
// 布局对齐 ColorOS-SplashScreen-Evolution 的 CompletePage：
//   · 官方 c17_guide_page_image_background 底图
//   · 撒花视频由 BootregMatteVideoSandwich 按官方方式合成（左右半幅彩色/遮罩）
//   · 图标居中上移 112dp，标题 24sp 半粗距底部 254dp，箭头按钮固定在底部上移 120dp
// ---------------------------------------------------------------------------
@Composable
private fun CompletePage(
    copy: OpeningCopy,
    onFinish: () -> Unit,
) {
    val ink = CouiTheme.colorScheme.onSurface
    val logoAlpha = remember { Animatable(0f) }
    val title = copy.completeTitle
    var typedTitle by remember { mutableStateOf("") }
    LaunchedEffect(title) {
        delay(300)
        title.forEachIndexed { index, _ ->
            typedTitle = title.take(index + 1)
            delay(100)
        }
    }
    LaunchedEffect(Unit) {
        delay(1_000)
        logoAlpha.animateTo(1f, tween(durationMillis = 833, easing = LinearEasing))
    }
    Box(modifier = Modifier.fillMaxSize()) {
        OpeningBackground()
        BootregMatteVideoSandwich(
            videoResId = R.raw.c17_anim_of_complete_page,
            hapticResId = R.raw.c17_vibration_res_of_complete_page,
            scaleMode = BootregVideoScaleMode.Stretch,
            playCount = 1,
            autoPlay = true,
            layersVisible = true,
            fadeInDurationMillis = 0,
            onError = { },
            modifier = Modifier.fillMaxSize(),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_pocketbench),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-112).dp)
                    .size(92.dp)
                    .graphicsLayer(alpha = logoAlpha.value),
            )
            PbText(
                text = typedTitle,
                color = ink,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 254.dp),
            )
            C17FixedArrowButton(
                contentDescription = copy.enterApp,
                onClick = onFinish,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun C17FixedArrowButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // 完成页大箭头：COUI 官方次按钮（胶囊 + 官方按压弹性形变 / 拖拽回弹 / 高光），
    // 位置对齐官方 CompletePage：底部居中并上移 120dp，160×80。
    Button(
        onClick = {
            OpeningHaptics.click(context)
            onClick()
        },
        text = "→",
        style = CouiButtonStyle.Secondary,
        modifier = modifier
            .offset(y = (-120).dp)
            .width(160.dp)
            .height(80.dp)
            .semantics { this.contentDescription = contentDescription },
    )
}

// ---------------------------------------------------------------------------
// 引导页通用视觉组件
// ---------------------------------------------------------------------------
@Composable
private fun OpeningBackground() {
    Image(
        painter = painterResource(R.drawable.c17_guide_page_image_background),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.fillMaxSize(),
    )
}

/** 底部主按钮：COUI 官方主按钮（蓝色胶囊），官方入场 200ms 淡入。 */
@Composable
private fun OpeningCapsuleButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(label, enabled) {
        alpha.snapTo(0f)
        alpha.animateTo(1f, tween(durationMillis = 200))
    }
    Button(
        onClick = {
            OpeningHaptics.click(context)
            onClick()
        },
        text = label,
        enabled = enabled,
        style = CouiButtonStyle.Primary,
        modifier = modifier
            .width(220.dp)
            .height(44.dp)
            .graphicsLayer(alpha = alpha.value),
    )
}


/** 原版风格文本：直接使用 Compose BasicText + 官方排版字号字重。 */
@Composable
private fun PbText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    lineHeight: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(
            color = color,
            fontSize = fontSize,
            lineHeight = lineHeight,
            fontWeight = fontWeight,
            textAlign = textAlign ?: TextAlign.Start,
        ),
    )
}
