package com.ljj.PocketBench.ui

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES30
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.Surface
import android.view.TextureView
import android.view.View
import androidx.annotation.RawRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max
import kotlin.math.min

/*
 * ColorOS 官方开屏动画素材的播放组件，移植自 Nevkythera/ColorOS-SplashScreen-Evolution
 * （GPL-3.0）：
 *  - BootregVideoPlayer：单层 H.264 TextureView 播放器（保留末帧、触感按视频帧同步）；
 *  - BootregMatteVideoSandwich：左右分屏彩色/遮罩（matte）视频的 GLES 合成播放器；
 * 触感桥接改为 PocketBench 的 PbHapticBridge（同一套官方 .he → RichTap 链路）。
 */

/** How a decoded boot animation frame is fitted into its host. */
internal enum class BootregVideoScaleMode {
    Fit,
    Crop,
    Stretch,
}

/**
 * Local H.264 player for single-layer ColorOS assets (ported from ColorOS-SplashScreen-Evolution
 * BootregVideoPlayer, GPL-3.0). Retains the final frame; pairs with PbHapticBridge for .he haptics.
 */
@Composable
internal fun BootregVideoPlayer(
    @RawRes videoResId: Int,
    modifier: Modifier = Modifier,
    scaleMode: BootregVideoScaleMode = BootregVideoScaleMode.Crop,
    playCount: Int = 1,
    autoPlay: Boolean = true,
    visible: Boolean = true,
    backgroundColor: Color = Color.Black,
    @RawRes hapticResId: Int? = null,
    onFirstFrame: () -> Unit = {},
    onCompleted: () -> Unit = {},
    onError: (what: Int, extra: Int) -> Unit = { _, _ -> },
) {
    require(playCount > 0) { "playCount must be positive" }

    val context = LocalContext.current
    val currentFirstFrame by rememberUpdatedState(onFirstFrame)
    val currentCompleted by rememberUpdatedState(onCompleted)
    val currentError by rememberUpdatedState(onError)
    val textureView = remember(context, videoResId) {
        TextureView(context).apply {
            isOpaque = false
            alpha = 0f
        }
    }
    val controller = remember(context, textureView, videoResId, playCount, hapticResId) {
        BootregVideoController(
            context = context,
            textureView = textureView,
            videoResId = videoResId,
            playCount = playCount,
            hapticResId = hapticResId,
            onFirstFrame = { currentFirstFrame() },
            onCompleted = { currentCompleted() },
            onError = { what, extra -> currentError(what, extra) },
        )
    }

    DisposableEffect(controller) {
        controller.setHapticsAllowed(autoPlay && visible)
        controller.setVisible(visible)
        controller.setPlaybackAllowed(autoPlay && visible)
        onDispose { controller.release() }
    }
    SideEffect {
        controller.setHapticsAllowed(autoPlay && visible)
        controller.setVisible(visible)
        controller.setPlaybackAllowed(autoPlay && visible)
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .background(backgroundColor),
    ) {
        AndroidView(
            factory = { textureView },
            modifier = Modifier.fillMaxSize(),
            update = { controller.setScaleMode(scaleMode) },
        )
    }
}

private class BootregVideoController(
    context: Context,
    private val textureView: TextureView,
    @RawRes private val videoResId: Int,
    private val playCount: Int,
    @RawRes hapticResId: Int?,
    private val onFirstFrame: () -> Unit,
    private val onCompleted: () -> Unit,
    private val onError: (what: Int, extra: Int) -> Unit,
) : TextureView.SurfaceTextureListener, View.OnLayoutChangeListener {
    private val appContext = context.applicationContext
    private val haptics = hapticResId?.let { OfficialAnimationHaptics(appContext, it) }
    private var seeking = false
    private var hapticFailed = false
    private var mediaPlayer: MediaPlayer? = null
    private var surface: Surface? = null
    private var prepared = false
    private var playbackAllowed = false
    private var completed = false
    private var firstFrameReported = false
    private var completedPlayCount = 0
    private var layerVisible = true
    private var videoWidth = 0
    private var videoHeight = 0
    private var scaleMode = BootregVideoScaleMode.Crop

    init {
        textureView.surfaceTextureListener = this
        textureView.addOnLayoutChangeListener(this)
        textureView.surfaceTexture?.takeIf { textureView.isAvailable }?.let(::openPlayer)
    }

    fun setScaleMode(value: BootregVideoScaleMode) {
        if (scaleMode == value) return
        scaleMode = value
        updateTransform()
    }

    fun setPlaybackAllowed(allowed: Boolean) {
        playbackAllowed = allowed
        if (!allowed) haptics?.reset()
        val player = mediaPlayer ?: return
        if (!prepared || completed) return
        runCatching {
            if (allowed) {
                player.start()
            } else if (player.isPlaying) {
                player.pause()
            }
        }
    }

    fun setHapticsAllowed(allowed: Boolean) {
        haptics?.setAllowed(allowed && !hapticFailed)
    }

    fun setVisible(visible: Boolean) {
        layerVisible = visible
        if (visible) {
            textureView.visibility = View.VISIBLE
            textureView.alpha = if (firstFrameReported) 1f else 0f
        } else {
            // Hide synchronously without tearing down MediaPlayer. AnimatedContent keeps the old
            // page briefly, so releasing here can block the UI thread and leave a stale frame.
            textureView.alpha = 0f
            textureView.visibility = View.INVISIBLE
        }
    }

    private fun openPlayer(surfaceTexture: SurfaceTexture) {
        if (mediaPlayer != null) return
        val outputSurface = Surface(surfaceTexture)
        surface = outputSurface
        val player = MediaPlayer()
        mediaPlayer = player
        haptics?.attach(player)
        try {
            appContext.resources.openRawResourceFd(videoResId).use { descriptor ->
                player.setDataSource(
                    descriptor.fileDescriptor,
                    descriptor.startOffset,
                    descriptor.length,
                )
            }
            player.setSurface(outputSurface)
            player.setVolume(0f, 0f)
            player.isLooping = playCount == Int.MAX_VALUE
            player.setOnPreparedListener {
                prepared = true
                if (playbackAllowed) it.start()
            }
            player.setOnVideoSizeChangedListener { _, width, height ->
                videoWidth = width
                videoHeight = height
                surfaceTexture.setDefaultBufferSize(width, height)
                updateTransform()
            }
            player.setOnInfoListener { _, what, _ ->
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                    textureView.visibility = if (layerVisible) View.VISIBLE else View.INVISIBLE
                    textureView.alpha = if (layerVisible) 1f else 0f
                    if (!firstFrameReported) {
                        firstFrameReported = true
                        onFirstFrame()
                    }
                }
                false
            }
            player.setOnCompletionListener {
                haptics?.reset()
                completedPlayCount++
                if (completedPlayCount < playCount) {
                    seeking = true
                    it.seekTo(0)
                    if (playbackAllowed) it.start()
                } else {
                    completed = true
                    onCompleted()
                }
            }
            player.setOnSeekCompleteListener { seeking = false }
            player.setOnErrorListener { _, what, extra ->
                hapticFailed = true
                haptics?.setAllowed(false)
                onError(what, extra)
                true
            }
            player.prepareAsync()
        } catch (throwable: Throwable) {
            hapticFailed = true
            haptics?.setAllowed(false)
            release()
            onError(MediaPlayer.MEDIA_ERROR_UNKNOWN, 0)
        }
    }

    private fun updateTransform() {
        val viewWidth = textureView.width.toFloat()
        val viewHeight = textureView.height.toFloat()
        if (viewWidth <= 0f || viewHeight <= 0f || videoWidth <= 0 || videoHeight <= 0) return

        val transform = Matrix()
        if (scaleMode != BootregVideoScaleMode.Stretch) {
            val widthRatio = viewWidth / videoWidth.toFloat()
            val heightRatio = viewHeight / videoHeight.toFloat()
            val uniformRatio = when (scaleMode) {
                BootregVideoScaleMode.Fit -> min(widthRatio, heightRatio)
                BootregVideoScaleMode.Crop -> max(widthRatio, heightRatio)
                BootregVideoScaleMode.Stretch -> error("Handled above")
            }
            val scaleX = uniformRatio / widthRatio
            val scaleY = uniformRatio / heightRatio
            transform.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
        }
        textureView.setTransform(transform)
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        openPlayer(surface)
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        updateTransform()
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        releasePlayer()
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
        val currentPlayer = mediaPlayer ?: return
        if (prepared && playbackAllowed && layerVisible && !completed && !seeking && textureView.alpha > 0f) {
            haptics?.onFrame { currentPlayer.currentPosition.toLong() }
        }
    }

    override fun onLayoutChange(
        view: View,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        oldLeft: Int,
        oldTop: Int,
        oldRight: Int,
        oldBottom: Int,
    ) {
        updateTransform()
    }

    fun release() {
        haptics?.release()
        textureView.removeOnLayoutChangeListener(this)
        if (textureView.surfaceTextureListener === this) {
            textureView.surfaceTextureListener = null
        }
        releasePlayer()
    }

    private fun releasePlayer() {
        haptics?.reset()
        seeking = false
        prepared = false
        textureView.alpha = 0f
        textureView.visibility = View.INVISIBLE
        mediaPlayer?.runCatching {
            setSurface(null)
            reset()
            release()
        }
        mediaPlayer = null
        haptics?.attach(null)
        surface?.release()
        surface = null
    }
}


/** Colour/matte output modes, using the right-half red channel as alpha and premultiplied RGB. */
internal enum class BootregMatteOutput {
    PremultipliedForeground,
    OpaqueColor,
    AlphaMask,
}

/**
 * Shared-decoder video layers below and above [content], with configurable fade-in and a retained final frame.
 * [layerModifier] sizes the top-centered video strip independently of the full content area.
 */
@Composable
internal fun BootregMatteVideoSandwich(
    @RawRes videoResId: Int,
    modifier: Modifier = Modifier,
    scaleMode: BootregVideoScaleMode = BootregVideoScaleMode.Crop,
    playCount: Int = 1,
    autoPlay: Boolean = true,
    layersVisible: Boolean = true,
    fadeInDurationMillis: Int = 0,
    layerModifier: Modifier = Modifier.fillMaxSize(),
    /**
     * 前景（matte）层在屏幕底部留出的比例。完成页用它把撒花发射点从视频底边
     * 抬到标题下方：0.22f 表示源视频 y=0 映射到距底部 22% 处。
     */
    foregroundBottomInset: Float = 0f,
    /** 前景层的垂直压缩系数，与 [foregroundBottomInset] 一起把余下动画压进可见区域。 */
    foregroundVerticalScale: Float = 1f,
    @RawRes hapticResId: Int? = null,
    onFirstFrame: () -> Unit = {},
    onCompleted: () -> Unit = {},
    onError: (Throwable) -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    require(playCount > 0) { "playCount must be positive" }
    require(fadeInDurationMillis >= 0) { "fadeInDurationMillis must not be negative" }
    require(foregroundBottomInset in 0f..1f) { "foregroundBottomInset must be in 0..1" }
    require(foregroundVerticalScale > 0f && foregroundVerticalScale.isFinite()) {
        "foregroundVerticalScale must be positive and finite"
    }

    val context = LocalContext.current
    val currentFirstFrame by rememberUpdatedState(onFirstFrame)
    val currentCompleted by rememberUpdatedState(onCompleted)
    val currentError by rememberUpdatedState(onError)
    var layersReady by remember(context, videoResId, playCount) {
        mutableStateOf(false)
    }
    val controller = remember(
        context,
        videoResId,
        playCount,
        hapticResId,
        foregroundBottomInset,
        foregroundVerticalScale,
    ) {
        BootregMatteSceneController(
            context = context,
            videoResId = videoResId,
            playCount = playCount,
            hapticResId = hapticResId,
            foregroundBottomInset = foregroundBottomInset,
            foregroundVerticalScale = foregroundVerticalScale,
        )
    }
    val layerAlpha by animateFloatAsState(
        targetValue = if (layersReady && layersVisible) 1f else 0f,
        animationSpec = tween(durationMillis = fadeInDurationMillis),
        label = "bootregMatteLayersAlpha",
    )

    DisposableEffect(controller) {
        controller.updateCallbacks(
            onFirstFrame = {
                layersReady = true
                currentFirstFrame()
            },
            onCompleted = { currentCompleted() },
            onError = { currentError(it) },
        )
        controller.setHapticsAllowed(autoPlay && layersVisible)
        controller.setPlaybackAllowed(autoPlay)
        onDispose { controller.release() }
    }
    SideEffect {
        controller.updateCallbacks(
            onFirstFrame = {
                layersReady = true
                currentFirstFrame()
            },
            onCompleted = { currentCompleted() },
            onError = { currentError(it) },
        )
        controller.setScaleMode(scaleMode)
        controller.setHapticsAllowed(autoPlay && layersVisible)
        controller.setPlaybackAllowed(autoPlay)
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { controller.normalView },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .then(layerModifier)
                .alpha(layerAlpha),
        )
        content()
        AndroidView(
            factory = { controller.foregroundView },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .then(layerModifier)
                .alpha(layerAlpha),
        )
    }
}

private class BootregMatteOutputView(
    context: Context,
    opaque: Boolean,
    private val onAvailable: (SurfaceTexture) -> Unit,
    private val onDestroyed: (SurfaceTexture) -> Unit,
    private val onUpdated: () -> Unit = {},
) : TextureView(context), TextureView.SurfaceTextureListener, View.OnLayoutChangeListener {
    private var sourceWidth = 0
    private var sourceHeight = 0
    private var scaleMode = BootregVideoScaleMode.Crop

    init {
        isOpaque = opaque
        alpha = 0f
        surfaceTextureListener = this
        addOnLayoutChangeListener(this)
    }

    fun setVideoGeometry(width: Int, height: Int) {
        sourceWidth = width
        sourceHeight = height
        updateTransform()
    }

    fun setScaleMode(value: BootregVideoScaleMode) {
        if (scaleMode == value) return
        scaleMode = value
        updateTransform()
    }

    private fun updateTransform() {
        val viewWidth = width.toFloat()
        val viewHeight = height.toFloat()
        if (viewWidth <= 0f || viewHeight <= 0f || sourceWidth <= 0 || sourceHeight <= 0) return
        val transform = Matrix()
        if (scaleMode != BootregVideoScaleMode.Stretch) {
            val widthRatio = viewWidth / sourceWidth.toFloat()
            val heightRatio = viewHeight / sourceHeight.toFloat()
            val uniformRatio = when (scaleMode) {
                BootregVideoScaleMode.Fit -> min(widthRatio, heightRatio)
                BootregVideoScaleMode.Crop -> max(widthRatio, heightRatio)
                BootregVideoScaleMode.Stretch -> error("Handled above")
            }
            transform.setScale(
                uniformRatio / widthRatio,
                uniformRatio / heightRatio,
                viewWidth / 2f,
                viewHeight / 2f,
            )
        }
        setTransform(transform)
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        onAvailable(surface)
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        updateTransform()
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        alpha = 0f
        onDestroyed(surface)
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = onUpdated()

    override fun onLayoutChange(
        view: View,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        oldLeft: Int,
        oldTop: Int,
        oldRight: Int,
        oldBottom: Int,
    ) {
        updateTransform()
    }

    fun releaseListener() {
        removeOnLayoutChangeListener(this)
        if (surfaceTextureListener === this) surfaceTextureListener = null
    }
}

private class BootregMatteSceneController(
    context: Context,
    @RawRes private val videoResId: Int,
    private val playCount: Int,
    @RawRes hapticResId: Int?,
    private val foregroundBottomInset: Float,
    private val foregroundVerticalScale: Float,
) {
    private val appContext = context.applicationContext
    private val haptics = hapticResId?.let { OfficialAnimationHaptics(appContext, it) }
    private var seeking = false
    private var hapticFailed = false
    private var normalSurfaceTexture: SurfaceTexture? = null
    private var foregroundSurfaceTexture: SurfaceTexture? = null
    private var renderer: BootregMatteRenderer? = null
    private var player: MediaPlayer? = null
    private var decoderSurface: Surface? = null
    private var prepared = false
    private var playbackAllowed = false
    private var completed = false
    private var completedPlayCount = 0
    private var scaleMode = BootregVideoScaleMode.Crop
    private var pipelineReleasePending = false
    private var onFirstFrame: () -> Unit = {}
    private var onCompleted: () -> Unit = {}
    private var onError: (Throwable) -> Unit = {}
    private var released = false

    val normalView = BootregMatteOutputView(
        context = context,
        opaque = true,
        onAvailable = {
            normalSurfaceTexture = it
            maybeStartPipeline()
        },
        onDestroyed = {
            if (normalSurfaceTexture === it) normalSurfaceTexture = null
            releasePipeline()
        },
        onUpdated = ::onHapticFrame,
    )
    val foregroundView = BootregMatteOutputView(
        context = context,
        opaque = false,
        onAvailable = {
            foregroundSurfaceTexture = it
            maybeStartPipeline()
        },
        onDestroyed = {
            if (foregroundSurfaceTexture === it) foregroundSurfaceTexture = null
            releasePipeline()
        },
    )

    fun updateCallbacks(
        onFirstFrame: () -> Unit,
        onCompleted: () -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        this.onFirstFrame = onFirstFrame
        this.onCompleted = onCompleted
        this.onError = onError
    }

    fun setScaleMode(value: BootregVideoScaleMode) {
        scaleMode = value
        normalView.setScaleMode(value)
        foregroundView.setScaleMode(value)
    }

    fun setPlaybackAllowed(allowed: Boolean) {
        if (playbackAllowed == allowed) return
        playbackAllowed = allowed
        if (!allowed) haptics?.reset()
        val currentPlayer = player ?: return
        if (!prepared || completed) return
        runCatching {
            if (allowed) currentPlayer.start()
            else if (currentPlayer.isPlaying) currentPlayer.pause()
        }.onFailure(::reportError)
    }

    fun setHapticsAllowed(allowed: Boolean) {
        haptics?.setAllowed(allowed && !hapticFailed)
    }

    private fun onHapticFrame() {
        val track = haptics ?: return
        val currentPlayer = player ?: return
        if (prepared && playbackAllowed && !completed && !seeking && normalView.alpha > 0f) {
            track.onFrame { currentPlayer.currentPosition.toLong() }
        }
    }

    private fun maybeStartPipeline() {
        if (released || renderer != null || pipelineReleasePending) return
        val normal = normalSurfaceTexture ?: return
        val foreground = foregroundSurfaceTexture ?: return
        val newRenderer = BootregMatteRenderer(
            outputTargets = listOf(
                BootregMatteTarget(normal, BootregMatteOutput.OpaqueColor),
                BootregMatteTarget(foreground, BootregMatteOutput.PremultipliedForeground),
            ),
            output = BootregMatteOutput.PremultipliedForeground,
            foregroundBottomInset = foregroundBottomInset,
            foregroundVerticalScale = foregroundVerticalScale,
            onDecoderSurfaceReady = ::openPlayer,
            onFirstFrame = {
                // Publish both layers together only after both eglSwapBuffers calls succeeded.
                normalView.alpha = 1f
                foregroundView.alpha = 1f
                onFirstFrame()
            },
            onError = {
                renderer = null
                releasePlayer()
                reportError(it)
            },
        )
        renderer = newRenderer
        newRenderer.start()
    }

    private fun openPlayer(surface: Surface) {
        if (released || player != null || renderer == null) {
            surface.release()
            return
        }
        decoderSurface = surface
        val newPlayer = MediaPlayer()
        player = newPlayer
        haptics?.attach(newPlayer)
        try {
            appContext.resources.openRawResourceFd(videoResId).use { descriptor ->
                newPlayer.setDataSource(
                    descriptor.fileDescriptor,
                    descriptor.startOffset,
                    descriptor.length,
                )
            }
            newPlayer.setSurface(surface)
            newPlayer.setVolume(0f, 0f)
            newPlayer.isLooping = playCount == Int.MAX_VALUE
            newPlayer.setOnPreparedListener {
                prepared = true
                if (playbackAllowed) it.start()
            }
            newPlayer.setOnVideoSizeChangedListener { _, width, height ->
                val layerWidth = width / 2
                normalView.setVideoGeometry(layerWidth, height)
                foregroundView.setVideoGeometry(layerWidth, height)
            }
            newPlayer.setOnCompletionListener {
                haptics?.reset()
                completedPlayCount++
                if (completedPlayCount < playCount) {
                    seeking = true
                    it.seekTo(0, MediaPlayer.SEEK_CLOSEST)
                    if (playbackAllowed) it.start()
                } else {
                    completed = true
                    onCompleted()
                }
            }
            newPlayer.setOnSeekCompleteListener { seeking = false }
            newPlayer.setOnErrorListener { _, what, extra ->
                reportError(IllegalStateException("MediaPlayer error what=$what extra=$extra"))
                true
            }
            newPlayer.prepareAsync()
        } catch (throwable: Throwable) {
            releasePlayer()
            reportError(throwable)
        }
    }

    private fun reportError(throwable: Throwable) {
        hapticFailed = true
        haptics?.setAllowed(false)
        if (!released) onError(throwable)
    }

    private fun releasePipeline() {
        releasePlayer()
        val oldRenderer = renderer
        renderer = null
        if (oldRenderer != null) {
            pipelineReleasePending = true
            oldRenderer.release {
                pipelineReleasePending = false
                if (!released) maybeStartPipeline()
            }
        }
        normalView.alpha = 0f
        foregroundView.alpha = 0f
    }

    private fun releasePlayer() {
        haptics?.reset()
        seeking = false
        prepared = false
        player?.runCatching {
            setSurface(null)
            reset()
            release()
        }
        player = null
        haptics?.attach(null)
        decoderSurface?.release()
        decoderSurface = null
    }

    fun release() {
        if (released) return
        released = true
        haptics?.release()
        normalView.releaseListener()
        foregroundView.releaseListener()
        releasePipeline()
    }
}

private data class BootregMatteTarget(
    val surfaceTexture: SurfaceTexture,
    val output: BootregMatteOutput,
)

private data class BootregMatteEglTarget(
    val descriptor: BootregMatteTarget,
    val window: Surface,
    val eglSurface: EGLSurface,
)

private class BootregMatteRenderer(
    private val outputTargets: List<BootregMatteTarget>,
    output: BootregMatteOutput,
    private val foregroundBottomInset: Float = 0f,
    private val foregroundVerticalScale: Float = 1f,
    private val onDecoderSurfaceReady: (Surface) -> Unit,
    private val onFirstFrame: () -> Unit,
    private val onError: (Throwable) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val renderThread = HandlerThread("BootregMatteRenderer")
    private lateinit var renderHandler: Handler
    private val released = AtomicBoolean(false)
    private val cleanupComplete = AtomicBoolean(false)
    private val releaseCallbacks = ConcurrentLinkedQueue<() -> Unit>()
    private var output = output
    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private val eglTargets = mutableListOf<BootregMatteEglTarget>()
    private var decoderTexture: SurfaceTexture? = null
    private var decoderSurface: Surface? = null
    private var externalTextureId = 0
    private var vertexArrayId = 0
    private var vertexBufferId = 0
    private var program = 0
    private var textureLocation = -1
    private var textureMatrixLocation = -1
    private var outputModeLocation = -1
    private var foregroundBottomInsetLocation = -1
    private var foregroundVerticalScaleLocation = -1
    private var firstFrameRendered = false
    private val textureMatrix = FloatArray(16)
    private val vertices: FloatBuffer = ByteBuffer
        .allocateDirect(VERTICES.size * Float.SIZE_BYTES)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(VERTICES)
            position(0)
        }

    fun start() {
        renderThread.start()
        renderHandler = Handler(renderThread.looper)
        renderHandler.post {
            runCatching(::initialize)
                .onFailure(::fail)
        }
    }

    fun setOutput(value: BootregMatteOutput) {
        output = value
        if (::renderHandler.isInitialized) {
            renderHandler.post { if (!released.get()) renderFrame(updateImage = false) }
        }
    }

    private fun initialize() {
        check(!released.get()) { "Renderer released before initialization" }
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        check(display != EGL14.EGL_NO_DISPLAY) { "Unable to obtain EGL display" }
        val versions = IntArray(2)
        check(EGL14.eglInitialize(display, versions, 0, versions, 1)) {
            "eglInitialize failed: 0x${EGL14.eglGetError().toString(16)}"
        }

        val configs = arrayOfNulls<EGLConfig>(1)
        val configCount = IntArray(1)
        val configAttributes = intArrayOf(
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
            EGL14.EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT_KHR,
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_NONE,
        )
        check(
            EGL14.eglChooseConfig(
                display,
                configAttributes,
                0,
                configs,
                0,
                1,
                configCount,
                0,
            ) && configCount[0] > 0,
        ) { "No RGBA8888 GLES3 window config" }
        val config = checkNotNull(configs[0])
        context = EGL14.eglCreateContext(
            display,
            config,
            EGL14.EGL_NO_CONTEXT,
            intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE),
            0,
        )
        check(context != EGL14.EGL_NO_CONTEXT) {
            "eglCreateContext failed: 0x${EGL14.eglGetError().toString(16)}"
        }

        check(outputTargets.isNotEmpty()) { "At least one matte-video output is required" }
        outputTargets.forEach { target ->
            val outputWindow = Surface(target.surfaceTexture)
            val outputSurface = EGL14.eglCreateWindowSurface(
                display,
                config,
                outputWindow,
                intArrayOf(EGL14.EGL_NONE),
                0,
            )
            if (outputSurface == EGL14.EGL_NO_SURFACE) {
                outputWindow.release()
                error("eglCreateWindowSurface failed: 0x${EGL14.eglGetError().toString(16)}")
            }
            eglTargets += BootregMatteEglTarget(target, outputWindow, outputSurface)
        }
        val firstTarget = eglTargets.first()
        check(
            EGL14.eglMakeCurrent(
                display,
                firstTarget.eglSurface,
                firstTarget.eglSurface,
                context,
            ),
        ) {
            "eglMakeCurrent failed: 0x${EGL14.eglGetError().toString(16)}"
        }

        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        textureLocation = GLES30.glGetUniformLocation(program, "uTexture")
        textureMatrixLocation = GLES30.glGetUniformLocation(program, "uTextureMatrix")
        outputModeLocation = GLES30.glGetUniformLocation(program, "uOutputMode")
        foregroundBottomInsetLocation = GLES30.glGetUniformLocation(program, "uForegroundBottomInset")
        foregroundVerticalScaleLocation = GLES30.glGetUniformLocation(program, "uForegroundVerticalScale")

        // GLES 3 removed client-side vertex arrays. Keep the quad in an actual VBO/VAO instead
        // of relying on the FloatBuffer overload accepted by older GLES 2 drivers.
        val vertexArrays = IntArray(1)
        GLES30.glGenVertexArrays(1, vertexArrays, 0)
        vertexArrayId = vertexArrays[0]
        GLES30.glBindVertexArray(vertexArrayId)
        val vertexBuffers = IntArray(1)
        GLES30.glGenBuffers(1, vertexBuffers, 0)
        vertexBufferId = vertexBuffers[0]
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vertexBufferId)
        vertices.position(0)
        GLES30.glBufferData(
            GLES30.GL_ARRAY_BUFFER,
            VERTICES.size * Float.SIZE_BYTES,
            vertices,
            GLES30.GL_STATIC_DRAW,
        )
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, STRIDE_BYTES, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(
            1,
            2,
            GLES30.GL_FLOAT,
            false,
            STRIDE_BYTES,
            2 * Float.SIZE_BYTES,
        )
        GLES30.glBindVertexArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)

        val textures = IntArray(1)
        GLES30.glGenTextures(1, textures, 0)
        externalTextureId = textures[0]
        GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, externalTextureId)
        GLES30.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES30.GL_TEXTURE_MIN_FILTER,
            GLES30.GL_LINEAR,
        )
        GLES30.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES30.GL_TEXTURE_MAG_FILTER,
            GLES30.GL_LINEAR,
        )
        GLES30.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES30.GL_TEXTURE_WRAP_S,
            GLES30.GL_CLAMP_TO_EDGE,
        )
        GLES30.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES30.GL_TEXTURE_WRAP_T,
            GLES30.GL_CLAMP_TO_EDGE,
        )

        val inputTexture = SurfaceTexture(externalTextureId)
        decoderTexture = inputTexture
        inputTexture.setOnFrameAvailableListener(
            {
                if (!released.get()) {
                    runCatching { renderFrame(updateImage = true) }
                        .onFailure(::fail)
                }
            },
            renderHandler,
        )
        val inputSurface = Surface(inputTexture)
        decoderSurface = inputSurface
        mainHandler.post {
            if (released.get()) {
                inputSurface.release()
            } else {
                onDecoderSurfaceReady(inputSurface)
            }
        }
    }

    private fun renderFrame(updateImage: Boolean) {
        if (released.get() || display == EGL14.EGL_NO_DISPLAY) return
        val inputTexture = decoderTexture ?: return
        val firstTarget = eglTargets.firstOrNull() ?: return
        check(
            EGL14.eglMakeCurrent(
                display,
                firstTarget.eglSurface,
                firstTarget.eglSurface,
                context,
            ),
        ) { "eglMakeCurrent failed while updating the decoder texture" }
        if (updateImage) {
            inputTexture.updateTexImage()
            inputTexture.getTransformMatrix(textureMatrix)
        } else if (!firstFrameRendered) {
            return
        }

        eglTargets.forEach { target ->
            check(
                EGL14.eglMakeCurrent(
                    display,
                    target.eglSurface,
                    target.eglSurface,
                    context,
                ),
            ) { "eglMakeCurrent failed while rendering an output layer" }
            val width = IntArray(1)
            val height = IntArray(1)
            EGL14.eglQuerySurface(display, target.eglSurface, EGL14.EGL_WIDTH, width, 0)
            EGL14.eglQuerySurface(display, target.eglSurface, EGL14.EGL_HEIGHT, height, 0)
            GLES30.glViewport(0, 0, width[0], height[0])
            GLES30.glDisable(GLES30.GL_BLEND)
            GLES30.glClearColor(0f, 0f, 0f, 0f)
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
            GLES30.glUseProgram(program)
            GLES30.glBindVertexArray(vertexArrayId)
            GLES30.glUniformMatrix4fv(textureMatrixLocation, 1, false, textureMatrix, 0)
            GLES30.glUniform1i(
                outputModeLocation,
                if (eglTargets.size == 1) output.ordinal else target.descriptor.output.ordinal,
            )
            GLES30.glUniform1f(foregroundBottomInsetLocation, foregroundBottomInset)
            GLES30.glUniform1f(foregroundVerticalScaleLocation, foregroundVerticalScale)
            GLES30.glUniform1i(textureLocation, 0)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, externalTextureId)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
            GLES30.glBindVertexArray(0)
            EGLExt.eglPresentationTimeANDROID(
                display,
                target.eglSurface,
                inputTexture.timestamp,
            )
            check(EGL14.eglSwapBuffers(display, target.eglSurface)) {
                "eglSwapBuffers failed: 0x${EGL14.eglGetError().toString(16)}"
            }
        }

        if (!firstFrameRendered) {
            firstFrameRendered = true
            mainHandler.post { if (!released.get()) onFirstFrame() }
        }
    }

    fun release(onReleased: () -> Unit = {}) {
        releaseCallbacks.add(onReleased)
        if (!released.compareAndSet(false, true)) {
            if (cleanupComplete.get()) dispatchReleaseCallbacks()
            return
        }
        if (::renderHandler.isInitialized) {
            renderHandler.post {
                releaseGl()
                renderThread.quitSafely()
                dispatchReleaseCallbacks()
            }
        } else if (renderThread.isAlive) {
            renderThread.quitSafely()
            dispatchReleaseCallbacks()
        } else {
            dispatchReleaseCallbacks()
        }
    }

    private fun releaseGl() {
        decoderTexture?.setOnFrameAvailableListener(null)
        decoderTexture?.release()
        decoderTexture = null
        // MediaPlayer/BootregMatteTextureView owns the corresponding Surface after hand-off.
        decoderSurface = null

        if (display != EGL14.EGL_NO_DISPLAY) {
            val cleanupTarget = eglTargets.firstOrNull()
            if (cleanupTarget != null && context != EGL14.EGL_NO_CONTEXT) {
                EGL14.eglMakeCurrent(
                    display,
                    cleanupTarget.eglSurface,
                    cleanupTarget.eglSurface,
                    context,
                )
                if (program != 0) GLES30.glDeleteProgram(program)
                if (externalTextureId != 0) {
                    GLES30.glDeleteTextures(1, intArrayOf(externalTextureId), 0)
                }
                if (vertexBufferId != 0) {
                    GLES30.glDeleteBuffers(1, intArrayOf(vertexBufferId), 0)
                }
                if (vertexArrayId != 0) {
                    GLES30.glDeleteVertexArrays(1, intArrayOf(vertexArrayId), 0)
                }
            }
            EGL14.eglMakeCurrent(
                display,
                EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_CONTEXT,
            )
            eglTargets.forEach { target ->
                if (target.eglSurface != EGL14.EGL_NO_SURFACE) {
                    EGL14.eglDestroySurface(display, target.eglSurface)
                }
                target.window.release()
            }
            eglTargets.clear()
            if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
            EGL14.eglTerminate(display)
        } else {
            eglTargets.forEach { it.window.release() }
            eglTargets.clear()
        }
        context = EGL14.EGL_NO_CONTEXT
        display = EGL14.EGL_NO_DISPLAY
        program = 0
        externalTextureId = 0
        vertexBufferId = 0
        vertexArrayId = 0
    }

    private fun fail(throwable: Throwable) {
        if (!released.compareAndSet(false, true)) return
        mainHandler.post { onError(throwable) }
        if (Looper.myLooper() == renderThread.looper) {
            releaseGl()
            renderThread.quitSafely()
            dispatchReleaseCallbacks()
        } else if (::renderHandler.isInitialized) {
            renderHandler.post {
                releaseGl()
                renderThread.quitSafely()
                dispatchReleaseCallbacks()
            }
        } else if (renderThread.isAlive) {
            renderThread.quitSafely()
            dispatchReleaseCallbacks()
        } else {
            dispatchReleaseCallbacks()
        }
    }

    private fun dispatchReleaseCallbacks() {
        cleanupComplete.set(true)
        mainHandler.post {
            while (true) {
                val callback = releaseCallbacks.poll() ?: break
                callback()
            }
        }
    }

    private fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vertex = compileShader(GLES30.GL_VERTEX_SHADER, vertexSource)
        val fragment = compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSource)
        val result = GLES30.glCreateProgram()
        GLES30.glAttachShader(result, vertex)
        GLES30.glAttachShader(result, fragment)
        GLES30.glLinkProgram(result)
        val status = IntArray(1)
        GLES30.glGetProgramiv(result, GLES30.GL_LINK_STATUS, status, 0)
        GLES30.glDeleteShader(vertex)
        GLES30.glDeleteShader(fragment)
        if (status[0] == 0) {
            val log = GLES30.glGetProgramInfoLog(result)
            GLES30.glDeleteProgram(result)
            error("Unable to link matte-video shader: $log")
        }
        return result
    }

    private fun compileShader(type: Int, source: String): Int {
        // ColorOS 的 GLES 驱动严格要求 #version 指令位于源码绝对首行。
        // Kotlin raw string 的前导换行会把 #version 推到第 2 行，触发
        // "P0005: #version must be on the first line in a program"，导致两个 matte 视频
        // （小布 / 撒花）都编译失败。这里统一去掉前导空白再交给驱动。
        val shaderSource = source.trimStart()
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, shaderSource)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES30.glGetShaderInfoLog(shader)
            GLES30.glDeleteShader(shader)
            error("Unable to compile matte-video shader: $log")
        }
        return shader
    }

    private companion object {
        const val EGL_OPENGL_ES3_BIT_KHR = 0x40
        const val STRIDE_BYTES = 4 * Float.SIZE_BYTES
        val VERTICES = floatArrayOf(
            -1f, -1f, 0f, 0f,
            1f, -1f, 1f, 0f,
            -1f, 1f, 0f, 1f,
            1f, 1f, 1f, 1f,
        )
        const val VERTEX_SHADER = """
            #version 300 es
            layout(location = 0) in vec2 aPosition;
            layout(location = 1) in vec2 aTextureCoordinate;
            out vec2 vTextureCoordinate;
            void main() {
                gl_Position = vec4(aPosition, 0.0, 1.0);
                vTextureCoordinate = aTextureCoordinate;
            }
        """
        const val FRAGMENT_SHADER = """
            #version 300 es
            #extension GL_OES_EGL_image_external_essl3 : require
            precision highp float;
            uniform samplerExternalOES uTexture;
            uniform mat4 uTextureMatrix;
            // 0=premultiplied foreground, 1=opaque left colour, 2=visible alpha mask.
            uniform int uOutputMode;
            // 前景 matte 单独变换：把源视频底边的发射点抬到标题下方，只影响 alpha 层，
            // 左半的颜色背景与图标保持原始构图。
            uniform float uForegroundBottomInset;
            uniform float uForegroundVerticalScale;
            in vec2 vTextureCoordinate;
            out vec4 outColor;

            vec2 transformedCoordinate(vec2 coordinate) {
                return (uTextureMatrix * vec4(coordinate, 0.0, 1.0)).xy;
            }

            void main() {
                vec2 leftUv = transformedCoordinate(
                    vec2(vTextureCoordinate.x * 0.5, vTextureCoordinate.y)
                );
                float foregroundY = (vTextureCoordinate.y - uForegroundBottomInset) /
                    uForegroundVerticalScale;
                vec2 rightUv = transformedCoordinate(
                    vec2(
                        vTextureCoordinate.x * 0.5 + 0.5,
                        clamp(foregroundY, 0.0, 1.0)
                    )
                );
                vec3 color = texture(uTexture, leftUv).rgb;
                float alpha = texture(uTexture, rightUv).r;

                if (uOutputMode == 1) {
                    outColor = vec4(color, 1.0);
                } else if (uOutputMode == 2) {
                    outColor = vec4(vec3(alpha), 1.0);
                } else if (alpha > 0.9) {
                    outColor = vec4(color, 1.0);
                } else {
                    outColor = vec4(color * alpha, alpha);
                }
            }
        """
    }
}


/**
 * 官方 OnboardingAnimationHaptics 的等价桥接：把官方播放器的 setAllowed / onFrame / reset / release
 * 映射到 PocketBench 的 PbHapticBridge（.he → RichTap / 波形回退）。
 */
internal class OfficialAnimationHaptics(context: Context, @RawRes patternResId: Int) {
    private val bridge = PbHapticBridge(context.applicationContext).apply { resId = patternResId }
    private var allowed = false
    private var released = false

    fun attach(player: MediaPlayer?) {
        bridge.player = player
    }

    fun setAllowed(value: Boolean) {
        val next = value && !released
        if (allowed == next) return
        allowed = next
        if (allowed) bridge.begin() else bridge.finish()
    }

    fun onFrame(positionMillis: () -> Long) {
        if (released || !allowed) return
        bridge.onFrame()
    }

    fun reset() = bridge.reset()

    fun release() {
        if (released) return
        released = true
        allowed = false
        bridge.release()
    }
}
