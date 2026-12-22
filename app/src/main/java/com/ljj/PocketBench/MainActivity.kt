package com.ljj.PocketBench

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import com.itos.coui.theme.CouiTheme
import com.ljj.PocketBench.announcement.AnnouncementSession
import com.ljj.PocketBench.device.DeviceMonitorController
import com.ljj.PocketBench.ui.ColorOsBootOpening
import com.ljj.PocketBench.ui.LocalColorOsOpeningActive
import com.ljj.PocketBench.ui.PocketBenchApp

class MainActivity : ComponentActivity() {
    private lateinit var deviceMonitorController: DeviceMonitorController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 仅冷启动或任务被划掉后重新打开时重置公告；回到已有任务不重复拉取
        if (savedInstanceState == null && isTaskRoot) AnnouncementSession.resetForNewTask()
        deviceMonitorController = DeviceMonitorController(applicationContext)
        setContent { CouiThemeHost(deviceMonitorController) }
    }

    override fun onResume() {
        super.onResume()
        if (::deviceMonitorController.isInitialized) deviceMonitorController.checkRootAuthorization()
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
        // 开机欢迎流程每个安装只激活一次：激活过后再次进入直接显示主页。
        var welcomeSplashVisible by rememberSaveable {
            mutableStateOf(!preferences.getBoolean("coloros_opening_activated", false))
        }
        var welcomeLightSurface by remember { mutableStateOf(false) }
        val systemBarColor = com.itos.coui.theme.CouiTheme.colorScheme.background.toArgb()
        SideEffect {
            activity.window.statusBarColor = if (welcomeSplashVisible) {
                if (welcomeLightSurface) android.graphics.Color.WHITE else android.graphics.Color.BLACK
            } else {
                systemBarColor
            }
            activity.window.navigationBarColor = systemBarColor
            WindowCompat.getInsetsController(activity.window, activity.window.decorView).apply {
                isAppearanceLightStatusBars = if (welcomeSplashVisible) welcomeLightSurface else !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
        Box(Modifier.fillMaxSize()) {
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