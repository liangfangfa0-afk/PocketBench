package com.ljj.PocketBench

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import com.itos.coui.theme.CouiTheme
import com.ljj.PocketBench.announcement.AnnouncementSession
import com.ljj.PocketBench.device.DeviceMonitorController
import com.ljj.PocketBench.ui.ColorOsBootOpening
import com.ljj.PocketBench.ui.LocalColorOsOpeningActive
import com.ljj.PocketBench.ui.PocketBenchApp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private lateinit var deviceMonitorController: DeviceMonitorController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyHighestRefreshRate()
        // 仅冷启动或任务被划掉后重新打开时重置公告；回到已有任务不重复拉取
        if (savedInstanceState == null && isTaskRoot) AnnouncementSession.resetForNewTask()
        deviceMonitorController = DeviceMonitorController(applicationContext)
        setContent { CouiThemeHost(deviceMonitorController) }
    }

    override fun onResume() {
        super.onResume()
        applyHighestRefreshRate()
        if (::deviceMonitorController.isInitialized) deviceMonitorController.checkRootAuthorization()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyHighestRefreshRate()
    }

    private fun applyHighestRefreshRate() {
        runCatching<Unit> {
            val currentDisplay = display ?: return
            val currentMode = currentDisplay.mode
            val modes = currentDisplay.supportedModes
            if (modes.isEmpty()) return
            val sameResolutionModes = modes.filter { mode ->
                mode.physicalWidth == currentMode.physicalWidth &&
                    mode.physicalHeight == currentMode.physicalHeight
            }
            val targetMode = (sameResolutionModes.ifEmpty { modes.toList() })
                .maxByOrNull { it.refreshRate } ?: return
            val params = window.attributes
            var changed = false
            if (params.preferredDisplayModeId != targetMode.modeId) {
                params.preferredDisplayModeId = targetMode.modeId
                changed = true
            }
            if (params.preferredRefreshRate != targetMode.refreshRate) {
                params.preferredRefreshRate = targetMode.refreshRate
                changed = true
            }
            if (changed) window.attributes = params
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                window.setFrameRateBoostOnTouchEnabled(true)
                window.setFrameRatePowerSavingsBalanced(false)
            }
        }
    }
}

@Composable
private fun CouiThemeHost(deviceMonitor: DeviceMonitorController) {
    val activity = androidx.compose.ui.platform.LocalContext.current as Activity
    val preferences = remember(activity) {
        activity.getSharedPreferences("pocketbench_preferences", Activity.MODE_PRIVATE)
    }
    var themeMode by remember {
        mutableStateOf(preferences.getString("theme_mode", "system") ?: "system")
    }
    val darkTheme = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }

    CouiTheme(darkTheme = darkTheme) {
        // 安卓 12+ 系统启动页会强制绘制应用图标；先以纯白整屏覆盖 2 秒，再显示应用内容或开屏动画。
        var launchWhiteCoverVisible by rememberSaveable { mutableStateOf(true) }
        LaunchedEffect(Unit) {
            delay(2_000)
            launchWhiteCoverVisible = false
        }
        // 开机欢迎流程每个安装只激活一次：激活过后再次进入直接显示主页。
        var welcomeSplashVisible by rememberSaveable {
            mutableStateOf(!preferences.getBoolean("coloros_opening_activated", false))
        }
        var welcomeLightSurface by remember { mutableStateOf(false) }
        val systemBarColor = com.itos.coui.theme.CouiTheme.colorScheme.background.toArgb()
        SideEffect {
            activity.window.statusBarColor = when {
                launchWhiteCoverVisible -> android.graphics.Color.WHITE
                welcomeSplashVisible -> if (welcomeLightSurface) android.graphics.Color.WHITE else android.graphics.Color.BLACK
                else -> systemBarColor
            }
            activity.window.navigationBarColor = if (launchWhiteCoverVisible) {
                android.graphics.Color.WHITE
            } else {
                systemBarColor
            }
            WindowCompat.getInsetsController(activity.window, activity.window.decorView).apply {
                isAppearanceLightStatusBars = when {
                    launchWhiteCoverVisible -> true
                    welcomeSplashVisible -> welcomeLightSurface
                    else -> !darkTheme
                }
                isAppearanceLightNavigationBars = if (launchWhiteCoverVisible) true else !darkTheme
            }
        }
        Box(Modifier.fillMaxSize()) {
            if (launchWhiteCoverVisible) {
                Box(Modifier.fillMaxSize().background(Color.White))
            } else {
                CompositionLocalProvider(LocalColorOsOpeningActive provides welcomeSplashVisible) {
                    PocketBenchApp(
                        deviceMonitor = deviceMonitor,
                        onExitApp = { activity.finishAndRemoveTask() },
                        themeMode = themeMode,
                        onThemeModeChange = { mode ->
                            themeMode = mode
                            preferences.edit().putString("theme_mode", mode).apply()
                        },
                        onOpenNotificationSettings = {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName)
                            activity.startActivity(intent)
                        },
                    )
                }
                if (welcomeSplashVisible) {
                    ColorOsBootOpening(
                        modifier = Modifier.align(Alignment.Center).fillMaxSize(),
                        onLightSurfaceChange = { welcomeLightSurface = it },
                        onFinished = {
                            welcomeSplashVisible = false
                            welcomeLightSurface = false
                        },
                    )
                }
            }
        }
    }
}