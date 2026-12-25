package com.ljj.PocketBench.ui

import android.graphics.BitmapFactory
import android.os.Build
import android.graphics.BlendMode
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.icu.text.Transliterator
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import com.ljj.PocketBench.R
import com.ljj.PocketBench.device.DeviceMonitorController
import com.ljj.PocketBench.announcement.AnnouncementSession
import com.ljj.PocketBench.update.AppUpdateInfo
import com.ljj.PocketBench.update.AppUpdateRepository
import com.ljj.PocketBench.update.AppUpdateSession
import com.ljj.PocketBench.update.AppUpdateState
import com.ljj.PocketBench.catalog.AdaptationCatalogSpec
import com.ljj.PocketBench.catalog.CloudCatalogStore
import com.ljj.PocketBench.catalog.CloudCatalogUi
import com.ljj.PocketBench.catalog.ContributorsCatalogSpec
import com.ljj.PocketBench.catalog.DeviceCatalogSpec
import com.ljj.PocketBench.catalog.RootCatalogSpec
import com.ljj.PocketBench.catalog.rememberCloudCatalog
import com.ljj.PocketBench.resources.AppAgreementStore
import com.ljj.PocketBench.resources.ResourceNoticeStore
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.ProvideCouiBackdrop
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.checkbox.Checkbox
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiDialogMaterial
import com.itos.coui.effect.couiGlassPanel
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.layout.Footer
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.res.painterResource
import kotlin.math.abs

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import kotlinx.coroutines.Dispatchers
import java.net.URL
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.rememberCoroutineScope
import com.itos.coui.textfield.TextField as CouiTextField
import com.ljj.PocketBench.ai.AiApiKeyStore
import com.ljj.PocketBench.ai.AiChatClient
import com.ljj.PocketBench.ai.AiModelStore
import com.ljj.PocketBench.ai.AiProvider
import com.ljj.PocketBench.ai.AppKnowledgeBase
import com.ljj.PocketBench.ai.LocalScriptRiskAnalyzer
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.icons.CouiIcons
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Item
import com.itos.coui.layout.Scaffold
import com.itos.coui.navigation.CouiNavigationBarAction
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.navigation.NavigationBar
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.navigation.CouiNavigationBarDefaults
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.TopAppBar
import com.itos.coui.topappbar.TopAppBarButton
import com.itos.coui.topappbar.TopAppBarButtonGroup
import com.itos.coui.topappbar.TopAppBarSearch
import com.itos.coui.topappbar.TopAppBarSearchButton
import com.itos.coui.topappbar.rememberCouiTopAppBarSearchState
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.SingleChoiceDialog
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.dialog.Dialog
import com.itos.coui.dialog.InputDialog
import com.itos.coui.dialog.LoadingDialog
import androidx.compose.ui.platform.LocalUriHandler
import top.yukonga.miuix.kmp.basic.Card as KsuStatusCard
import top.yukonga.miuix.kmp.basic.CardDefaults as KsuCardDefaults
import top.yukonga.miuix.kmp.basic.Text as KsuCardText
import top.yukonga.miuix.kmp.basic.Icon as KsuIcon
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun PocketBenchApp(
    deviceMonitor: DeviceMonitorController,
    onOpenNotificationSettings: () -> Unit,
    onExitApp: () -> Unit,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var currentPage by rememberSaveable { mutableStateOf("home") }
    var navigationForward by remember { mutableStateOf(true) }
    var returnPage by rememberSaveable { mutableStateOf("home") }
    val context = LocalContext.current
    var startupAgreementAccepted by remember {
        mutableStateOf(AppAgreementStore.isAccepted(context))
    }
    LaunchedEffect(context, startupAgreementAccepted) {
        if (!startupAgreementAccepted) return@LaunchedEffect
        withContext(Dispatchers.IO) { CloudCatalogStore.cleanupLegacy(context) }
        AnnouncementSession.start(context)
    }
    var announcementVisible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(AnnouncementSession.startupPending, startupAgreementAccepted) {
        if (startupAgreementAccepted && AnnouncementSession.startupPending) announcementVisible = true
    }
    val updateState = AppUpdateSession.state
    var updateDialogVisible by rememberSaveable { mutableStateOf(false) }
    val currentUpdateVersionCode = remember(context) { AppUpdateRepository.currentVersionCode(context) }
    LaunchedEffect(context, startupAgreementAccepted) {
        if (startupAgreementAccepted) AppUpdateSession.checkOnLaunch(context)
    }
    LaunchedEffect(updateState, announcementVisible, AnnouncementSession.loading, startupAgreementAccepted) {
        if (startupAgreementAccepted && updateState is AppUpdateState.Available &&
            !announcementVisible && !AnnouncementSession.loading
        ) {
            updateDialogVisible = true
        }
    }
    var selectedCatalogVendor by rememberSaveable { mutableStateOf("oppo") }
    var selectedCatalogProduct by rememberSaveable { mutableStateOf("oppo-find-x10") }
    var selectedCatalogSeries by rememberSaveable { mutableStateOf("Find X 系列") }
    var selectedRootCategory by rememberSaveable { mutableStateOf("1") }
    var selectedRootResource by rememberSaveable { mutableStateOf("") }
    val pageScrollStates = remember { mutableMapOf<String, ScrollState>() }
    var catalogBackStack by rememberSaveable { mutableStateOf(listOf<String>()) }
    var globalSearchQuery by rememberSaveable { mutableStateOf("") }
    var globalSearchExpanded by rememberSaveable { mutableStateOf(false) }
    var globalSearchFocusPending by remember { mutableStateOf(false) }
    var resourceDetailReturnPage by rememberSaveable { mutableStateOf("rootResourcesCategory") }
    var resourceNoticePending by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!ResourceNoticeStore.isAccepted(context) && currentPage == "rootResources") {
            resourceNoticePending = true
            currentPage = "home"
            selectedTab = 0
        }
    }
    val uriHandler = LocalUriHandler.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val pageColors = CouiPageDefaults.themeColors()
    val tick = rememberTickHaptic()
    val bottomRenderer = remember { runCatching { CouiFloatingRenderer() }.getOrNull() }
    val catalogPages = setOf("deviceCatalog", "deviceCatalogVendor", "deviceCatalogSeries", "deviceCatalogProduct")
    val isCatalogPage = currentPage in catalogPages
    var catalogSearchQuery by rememberSaveable { mutableStateOf("") }
    var catalogSearchExpanded by rememberSaveable { mutableStateOf(false) }
    var catalogSearchFocusPending by remember { mutableStateOf(false) }
    var catalogSearchFallbackVisible by rememberSaveable { mutableStateOf(false) }
    val catalogSearchFallbackState = rememberTextFieldState()
    val catalogSearchRenderer = remember(isCatalogPage) {
        if (isCatalogPage) runCatching { CouiFloatingRenderer.standalone() }.getOrNull() else null
    }
    val catalogSearchState = if (catalogSearchRenderer != null) {
        rememberCouiTopAppBarSearchState(catalogSearchExpanded, catalogSearchRenderer)
    } else {
        null
    }
    val isSearchPage = currentPage == "search"
    val globalSearchRenderer = remember(isSearchPage) {
        if (isSearchPage) runCatching { CouiFloatingRenderer.standalone() }.getOrNull() else null
    }
    val globalSearchState = if (globalSearchRenderer != null) {
        rememberCouiTopAppBarSearchState(globalSearchExpanded, globalSearchRenderer)
    } else {
        null
    }
    val isSubPage = currentPage in setOf("search", "device", "root", "contributors", "systemWebsites", "opensource", "coloros", "harmony", "originos", "myAdaptation", "adaptationHub", "deviceCatalog", "deviceCatalogVendor", "deviceCatalogSeries", "deviceCatalogProduct", "adaptation_coloros", "adaptation_harmony", "adaptation_originos", "adaptation_xiaomi", "adaptation_honor", "adaptation_apple", "rootResourcesCategory", "rootResourcesDetail", "appVersion", "ai")

    fun tabIndexFor(page: String): Int = when (page) {
        "rootResources" -> 1
        "settings" -> 2
        else -> 0
    }

    fun navigate(page: String) {
        if (currentPage == "search" && page != "search") {
            globalSearchExpanded = false
            globalSearchFocusPending = false
        }
        if (page in catalogPages) {
            if (currentPage in catalogPages) {
                catalogBackStack = catalogBackStack + currentPage
            } else {
                catalogBackStack = emptyList()
                returnPage = currentPage
            }
        } else {
            catalogBackStack = emptyList()
            catalogSearchExpanded = false
            catalogSearchFocusPending = false
            keyboardController?.hide()
            if (page != "home" && page != "rootResources" && page != "settings") returnPage = currentPage
        }
        navigationForward = page != "home"
        currentPage = page
        selectedTab = tabIndexFor(page)
    }

    fun requestRootResources() {
        tick()
        if (ResourceNoticeStore.isAccepted(context)) {
            navigationForward = selectedTab != 1
            selectedTab = 1
            currentPage = "rootResources"
        } else {
            resourceNoticePending = true
        }
    }

    fun goBack() {
        navigationForward = false
        if (currentPage in catalogPages && catalogBackStack.isNotEmpty()) {
            currentPage = catalogBackStack.last()
            catalogBackStack = catalogBackStack.dropLast(1)
        } else if (currentPage == "rootResourcesDetail") {
            currentPage = resourceDetailReturnPage
            catalogBackStack = emptyList()
        } else if (currentPage == "search") {
            globalSearchExpanded = false
            globalSearchFocusPending = false
            currentPage = returnPage
            returnPage = "home"
            catalogBackStack = emptyList()
        } else if (currentPage == "rootResourcesCategory") {
            currentPage = "rootResources"
            catalogBackStack = emptyList()
        } else {
            currentPage = returnPage
            returnPage = "home"
            catalogBackStack = emptyList()
        }
        if (currentPage !in catalogPages) {
            catalogSearchExpanded = false
            catalogSearchFocusPending = false
            keyboardController?.hide()
        }
        selectedTab = tabIndexFor(currentPage)
    }

    BackHandler(enabled = isSubPage) { goBack() }
    BackHandler(enabled = isCatalogPage && catalogSearchExpanded) {
        catalogSearchExpanded = false
        catalogSearchFocusPending = false
        keyboardController?.hide()
    }
    BackHandler(enabled = isSearchPage && globalSearchExpanded) {
        globalSearchExpanded = false
        globalSearchFocusPending = false
        keyboardController?.hide()
    }

    ProvideCouiMenuBackdrop { windowSource ->
        Scaffold(
        modifier = Modifier.fillMaxSize().then(windowSource),
        containerColor = pageColors.background,
        topBar = {
            TopAppBar(
                title = {
                    val pageTitle = when (currentPage) {
                        "home" -> ""
                        "search" -> "搜索"
                        "device" -> "设备信息"
                        "root" -> "ROOT"
                        "contributors" -> "贡献人员"
                        "myAdaptation" -> "本机适配"
                        "systemWebsites" -> "各系统官网"
                        "opensource" -> "开源组件引用"
                            "coloros" -> "ColorOS 17 适配"
                        "harmony" -> "HarmonyOS 7 适配"
                        "originos" -> "OriginOS 7 适配"
                        "adaptationHub" -> "各厂商新系统适配名单"
                        "deviceCatalog" -> "厂商各机型信息"
                        "deviceCatalogVendor" -> "厂商机型目录"
                        "deviceCatalogSeries" -> selectedCatalogSeries
                        "deviceCatalogProduct" -> "机型详情"
                        "rootResources" -> "资源专区"
                        "rootResourcesCategory" -> "资源列表"
                        "rootResourcesDetail" -> "资源详情"
                        "adaptation_coloros" -> "ColorOS 17"
                        "adaptation_harmony" -> "HarmonyOS 7"
                        "adaptation_originos" -> "OriginOS 7"
                        "adaptation_xiaomi" -> "Xiaomi HyperOS 4"
                        "adaptation_honor" -> "MagicOS 11"
                        "adaptation_apple" -> "iOS 27"
                        "appVersion" -> "关于应用"
                        "ai" -> "AI 助手"
                        "settings" -> "设置"
                        else -> "PocketBench"
                    }
                    if (isCatalogPage && catalogSearchState != null) {
                        TopAppBarSearch(
                            modifier = Modifier.fillMaxWidth(),
                            state = catalogSearchState,
                            query = catalogSearchQuery,
                            onQueryChange = { catalogSearchQuery = it },
                            onSearch = { keyboardController?.hide() },
                            placeholder = "搜索厂商、系列、机型或入网型号",
                            focusPending = catalogSearchFocusPending,
                            onFocused = { catalogSearchFocusPending = false },
                            themeTint = Color.Transparent,
                            action = { Text(text = "取消", kind = CouiTextKind.ItemTitle) },
                            onActionClick = {
                                catalogSearchExpanded = false
                                catalogSearchFocusPending = false
                                keyboardController?.hide()
                            },
                        ) {
                            Text(text = pageTitle, kind = CouiTextKind.ItemTitle)
                        }
                    } else if (isSearchPage && globalSearchState != null) {
                        TopAppBarSearch(
                            modifier = Modifier.fillMaxWidth(),
                            state = globalSearchState,
                            query = globalSearchQuery,
                            onQueryChange = { globalSearchQuery = it },
                            onSearch = { keyboardController?.hide() },
                            placeholder = "搜索资源、厂商、机型",
                            focusPending = globalSearchFocusPending,
                            onFocused = { globalSearchFocusPending = false },
                            themeTint = Color.Transparent,
                            action = { Text(text = "取消", kind = CouiTextKind.ItemTitle) },
                            onActionClick = {
                                globalSearchExpanded = false
                                globalSearchFocusPending = false
                                keyboardController?.hide()
                            },
                        ) {
                            Text(text = pageTitle, kind = CouiTextKind.ItemTitle)
                        }
                    } else {
                        Text(text = pageTitle, kind = CouiTextKind.ItemTitle)
                    }
                },
                navigationIcon = {
                    if (isSubPage) {
                        CouiBackTopBarButton(onClick = ::goBack)
                    }
                },
                actions = {
                    if (isCatalogPage && catalogSearchState != null) {
                        TopAppBarButtonGroup {
                            TopAppBarSearchButton(
                                state = catalogSearchState,
                                onClick = {
                                    tick()
                                    catalogSearchExpanded = true
                                    catalogSearchFocusPending = true
                                },
                                contentDescription = "搜索机型",
                                themeTint = Color.Transparent,
                            )
                        }
                    } else if (isCatalogPage) {
                        TopAppBarButtonGroup {
                            TopAppBarButton(
                                onClick = {
                                    tick()
                                    catalogSearchFallbackState.setTextAndPlaceCursorAtEnd(catalogSearchQuery)
                                    catalogSearchFallbackVisible = true
                                },
                                text = true,
                                themeTint = Color.Transparent,
                            ) {
                                Text(text = "搜索", kind = CouiTextKind.ItemTitle)
                            }
                        }
                    } else if (isSearchPage && globalSearchState != null) {
                        TopAppBarButtonGroup {
                            TopAppBarSearchButton(
                                state = globalSearchState,
                                onClick = {
                                    tick()
                                    globalSearchExpanded = true
                                    globalSearchFocusPending = true
                                },
                                contentDescription = "搜索",
                                themeTint = Color.Transparent,
                            )
                        }
                    } else if (currentPage == "home" || currentPage == "settings") {
                        CouiAnnouncementTopBarButton(onClick = { announcementVisible = true })
                    }
                },
            )
        },
        bottomBar = {
            if (!isSubPage) {
                if (bottomRenderer != null) {
                    val dark = CouiTheme.isDark
                    val barMaterial = CouiNavigationBarDefaults.material(dark = dark).copy(
                        firstColor = if (dark) Color(0x80666666) else Color(0xA3666666),
                        firstBlendMode = if (dark) BlendMode.OVERLAY else BlendMode.COLOR_DODGE,
                        secondColor = if (dark) Color(0xB3262626) else Color(0x80F0F0F0),
                        lightColor = Color.White,
                        themeTint = Color.Transparent,
                    )
                    NavigationBar(
                        renderer = bottomRenderer,
                        material = barMaterial,
                        items = listOf(
                            CouiNavigationItem("首页", CouiIcons.Filled.Grid, CouiIcons.Filled.Grid),
                            CouiNavigationItem("资源专区", CouiIcons.Filled.CloudData, CouiIcons.Filled.CloudData),
                            CouiNavigationItem("设置", CouiIcons.Filled.Setting, CouiIcons.Filled.Setting),
                        ),
                        leftAction = CouiNavigationBarAction(
                            icon = CouiIcons.Outlined.Search,
                            contentDescription = "搜索",
                            onClick = {
                                globalSearchExpanded = true
                                globalSearchFocusPending = true
                                navigate("search")
                            },
                            style = CouiNavigationBarDefaults.transparentActionStyle(
                                dark = dark,
                                material = barMaterial,
                            ),
                        ),
                        rightAction = CouiNavigationBarAction(
                            icon = CouiIcons.Filled.ShieldCheck,
                            contentDescription = "ROOT",
                            onClick = {
                                navigate("root")
                            },
                            style = CouiNavigationBarDefaults.transparentActionStyle(
                                dark = dark,
                                material = barMaterial,
                            ),
                        ),
                        selectedIndex = selectedTab,
                        onSelection = {
                            if (it == 1) {
                                requestRootResources()
                            } else {
                                val previousTab = selectedTab
                                navigationForward = it > previousTab
                                selectedTab = it
                                currentPage = if (it == 0) "home" else "settings"
                            }
                        },
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Item(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                tick()
                                navigationForward = selectedTab != 0
                                selectedTab = 0
                                currentPage = "home"
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            icon = { Image(CouiIcons.Filled.Grid, contentDescription = "首页") },
                        ) {
                            Text(text = "首页", kind = CouiTextKind.ItemTitle)
                        }
                        Item(
                            modifier = Modifier.weight(1f),
                            onClick = { requestRootResources() },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            icon = { Image(CouiIcons.Filled.CloudData, contentDescription = "资源专区") },
                        ) {
                            Text(text = "资源专区", kind = CouiTextKind.ItemTitle)
                        }
                        Item(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                tick()
                                navigationForward = selectedTab < 2
                                selectedTab = 2
                                currentPage = "settings"
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            icon = { Image(CouiIcons.Filled.Setting, contentDescription = "设置") },
                        ) {
                            Text(text = "设置", kind = CouiTextKind.ItemTitle)
                        }
                    }
                }
            }
        },
    ) { contentPadding ->
        val pageBackdrop = rememberCouiBackdrop()
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .couiBackdrop(pageBackdrop)
                    .background(pageColors.background),
            ) {
                AboutPageFlowBackground(
                    active = currentPage == "appVersion",
                    dark = CouiTheme.isDark,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            ProvideCouiBackdrop(pageBackdrop) {
        AnimatedContent(
            modifier = Modifier.fillMaxSize(),
                targetState = currentPage,
                transitionSpec = {
                    val enter = if (navigationForward) {
                        slideInHorizontally(initialOffsetX = { it / 5 }, animationSpec = tween(280)) +
                            fadeIn(animationSpec = tween(220))
                    } else {
                        slideInHorizontally(initialOffsetX = { -it / 5 }, animationSpec = tween(280)) +
                            fadeIn(animationSpec = tween(220))
                    }
                    val exit = if (navigationForward) {
                        slideOutHorizontally(targetOffsetX = { -it / 8 }, animationSpec = tween(220)) +
                            fadeOut(animationSpec = tween(180))
                    } else {
                        slideOutHorizontally(targetOffsetX = { it / 8 }, animationSpec = tween(220)) +
                            fadeOut(animationSpec = tween(180))
                    }
                    enter togetherWith exit
                },
                label = "PocketBenchPageTransition",
        ) { page ->
            val scrollKey = when (page) {
                "rootResourcesCategory" -> "rootResourcesCategory:$selectedRootCategory"
                "rootResourcesDetail" -> "rootResourcesDetail:$selectedRootResource"
                "deviceCatalogVendor" -> "deviceCatalogVendor:$selectedCatalogVendor"
                "deviceCatalogSeries" -> "deviceCatalogSeries:$selectedCatalogVendor:$selectedCatalogSeries"
                "deviceCatalogProduct" -> "deviceCatalogProduct:$selectedCatalogProduct"
                else -> page
            }
            val pageScrollState = pageScrollStates.getOrPut(scrollKey) { ScrollState(0) }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(pageScrollState)
                    .padding(contentPadding)                    .consumeWindowInsets(contentPadding),
            ) {
                when (page) {
                    "search" -> GlobalSearchPage(
                        query = globalSearchQuery,
                        onOpenSearch = {
                            globalSearchExpanded = true
                            globalSearchFocusPending = true
                        },
                        onOpenResource = { id ->
                            resourceDetailReturnPage = "search"
                            selectedRootResource = id
                            navigate("rootResourcesDetail")
                        },
                        onOpenProduct = { id ->
                            selectedCatalogProduct = id
                            navigate("deviceCatalogProduct")
                        },
                    )
                    "device" -> DeviceMonitorPage(deviceMonitor)
                    "root" -> RootPage(deviceMonitor)
                    "contributors" -> ContributorsPage()
                    "systemWebsites" -> SystemWebsitesPage(onOpenOfficial = { uriHandler.openUri(it) })
                    "opensource" -> OpenSourcePage(
                        onOpenCoui = { uriHandler.openUri("https://github.com/ItosEO/COUI-Kit") },
                        onOpenSplashReference = { uriHandler.openUri("https://github.com/Nevkythera/ColorOS-SplashScreen-Evolution") },
                    )
                    "coloros" -> ColorOsAdaptationPage(onOpenOfficial = { uriHandler.openUri("https://www.coloros.com/upgrade/") })
                    "harmony" -> HarmonyAdaptationPage(onOpenOfficial = { uriHandler.openUri("https://consumer.huawei.com/cn/support/harmonyos/models-7/") })
                    "originos" -> OriginOsAdaptationPage(onOpenOfficial = { uriHandler.openUri("https://www.vivo.com.cn/originos/") })
                    "myAdaptation" -> MyAdaptationPage(
                        onOpenSystem = { navigate(it) },
                        onOpenDeviceCatalog = { navigate("deviceCatalog") },
                    )
                    "adaptationHub" -> AdaptationHubPage(
                        onOpenMyAdaptation = { navigate("myAdaptation") },
                        onOpenSystem = { navigate(it) },
                    )
                    "deviceCatalog" -> DeviceCatalogPage(query = catalogSearchQuery, onOpenVendor = { selectedCatalogVendor = it; navigate("deviceCatalogVendor") }, onOpenProduct = { selectedCatalogProduct = it; navigate("deviceCatalogProduct") })
                    "deviceCatalogVendor" -> DeviceCatalogVendorPage(vendorId = selectedCatalogVendor, query = catalogSearchQuery, onOpenSeries = { selectedCatalogSeries = it; navigate("deviceCatalogSeries") })
                    "deviceCatalogSeries" -> DeviceCatalogSeriesPage(vendorId = selectedCatalogVendor, seriesName = selectedCatalogSeries, query = catalogSearchQuery, onOpenProduct = { selectedCatalogProduct = it; navigate("deviceCatalogProduct") })
                    "deviceCatalogProduct" -> DeviceCatalogProductPage(productId = selectedCatalogProduct)
                    "rootResources" -> RootResourcesHomePage(onOpenCategory = { selectedRootCategory = it; navigate("rootResourcesCategory") })
                    "rootResourcesCategory" -> RootResourcesCategoryPage(categoryId = selectedRootCategory, onOpenResource = { id -> resourceDetailReturnPage = "rootResourcesCategory"; selectedRootResource = id; navigate("rootResourcesDetail") })
                    "rootResourcesDetail" -> RootResourcesDetailPage(resourceId = selectedRootResource)
                    "adaptation_coloros" -> ColorOsAdaptationPage(onOpenOfficial = { uriHandler.openUri("https://www.coloros.com/upgrade/") })
                    "adaptation_harmony" -> HarmonyAdaptationPage(onOpenOfficial = { uriHandler.openUri("https://consumer.huawei.com/cn/support/harmonyos/models-7/") })
                    "adaptation_originos" -> OriginOsAdaptationPage(onOpenOfficial = { uriHandler.openUri("https://www.vivo.com.cn/originos/") })
                    "adaptation_xiaomi" -> RemoteAdaptationPage(section = "xiaomi", title = "Xiaomi HyperOS 4", onOpenOfficial = { uriHandler.openUri("https://os.mi.com/") })
                    "adaptation_honor" -> RemoteAdaptationPage(section = "honor", title = "MagicOS 11", onOpenOfficial = { uriHandler.openUri("https://www.honor.com/cn/magic-os/") })
                    "adaptation_apple" -> RemoteAdaptationPage(section = "apple", title = "iOS 27", onOpenOfficial = { uriHandler.openUri("https://support.apple.com/zh-cn/guide/iphone/iphe3fa5df43/27/ios/27") })
                    "appVersion" -> AboutAppPage(
                        onOpenAuthor = { uriHandler.openUri("https://www.coolapk.com/u/36837813") },
                        onOpenRepository = { uriHandler.openUri("https://github.com/liangfangfa0-afk/PocketBench") },
                        onOpenTelegram = { uriHandler.openUri("https://t.me/LJJPocketBench") },
                    )
                    "ai" -> AiAssistantPage()
                    "settings" -> SettingsPage(
                        onOpenNotificationSettings = onOpenNotificationSettings,
                        onOpenSourceInfo = { navigate("opensource") },
                        onOpenAppVersion = { navigate("appVersion") },
                        onCheckUpdate = {
                            updateDialogVisible = true
                            AppUpdateSession.check(context)
                        },
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                    )
                    else -> HomePage(
                        deviceMonitor = deviceMonitor,
                        onOpenRoot = { navigate("root") },
                        onOpenDeviceMonitor = { deviceMonitor.refreshDeviceInfo(); navigate("device") },
                        onOpenMyAdaptation = { navigate("myAdaptation") },
                        onOpenAuthor = { uriHandler.openUri("https://www.coolapk.com/u/36837813") },
                        onOpenContributors = { navigate("contributors") },
                        onOpenSystemWebsites = { navigate("systemWebsites") },
                        onOpenAdaptationHub = { navigate("adaptationHub") },
                        onOpenDeviceCatalog = { navigate("deviceCatalog") },
                        onOpenAi = { navigate("ai") },
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
            }
        }
    }

        // 开屏动画播放期间先不挂载应用内弹窗，避免 Dialog 独立窗口盖住开屏；开屏结束后再显示。
        if (!LocalColorOsOpeningActive.current) {
        val backdrop = rememberCouiWindowBackdrop()
        val dark = CouiTheme.isDark
        val dialogMaterial = if (CouiDialogDefaults.isMaterialSupported() && backdrop != null) {
            CouiDialogDefaults.material(dark)
        } else {
            null
        }
        if (resourceNoticePending) {
            RootResourcesNoticeDialog(
                visible = true,
                dark = dark,
                material = dialogMaterial,
                backdrop = backdrop,
                onAgree = {
                    tick()
                    ResourceNoticeStore.accept(context)
                    resourceNoticePending = false
                    navigationForward = true
                    selectedTab = 1
                    currentPage = "rootResources"
                },
                onDecline = {
                    tick()
                    resourceNoticePending = false
                },
                onSkip = {
                    tick()
                    ResourceNoticeStore.accept(context)
                    resourceNoticePending = false
                    navigationForward = true
                    selectedTab = 1
                    currentPage = "rootResources"
                },
            )
        }
        if (!startupAgreementAccepted) {
            StartupAgreementDialog(
                visible = true,
                dark = dark,
                material = dialogMaterial,
                backdrop = backdrop,
                onAgree = {
                    tick()
                    AppAgreementStore.accept(context)
                    resourceNoticePending = false
                    startupAgreementAccepted = true
                },
                onExit = {
                    tick()
                    onExitApp()
                },
                onSkip = {
                    tick()
                    AppAgreementStore.accept(context)
                    resourceNoticePending = false
                    startupAgreementAccepted = true
                },
            )
        }
        InputDialog(
            state = catalogSearchFallbackState,
            visible = catalogSearchFallbackVisible,
            onDismissRequest = { catalogSearchFallbackVisible = false },
            title = "搜索机型",
            placeholder = "厂商、系列、机型或入网型号",
            clearContentDescription = "清除搜索内容",
            confirmAction = CouiDialogAction(
                text = "搜索",
                onClick = {
                    tick()
                    catalogSearchQuery = catalogSearchFallbackState.text.toString().trim()
                    catalogSearchFallbackVisible = false
                },
                enabled = catalogSearchFallbackState.text.isNotBlank(),
            ),
            dismissAction = CouiDialogAction(
                text = "取消",
                onClick = { catalogSearchFallbackVisible = false },
            ),
            material = dialogMaterial,
            backdrop = backdrop,
            themeTint = Color.Transparent,
        )
        LoadingDialog(
            visible = startupAgreementAccepted && AnnouncementSession.loading,
            message = "正在获取云端公告",
            onDismissRequest = null,
            dark = dark,
            material = dialogMaterial,
            backdrop = backdrop,
            themeTint = Color.Transparent,
        )

        Dialog(
            visible = startupAgreementAccepted && announcementVisible && !AnnouncementSession.loading,
            onDismissRequest = {},
            dark = dark,
            title = AnnouncementSession.announcement?.title ?: "PocketBench 公告",
            message = AnnouncementSession.announcement?.content ?: "云端公告暂时不可用，请稍后重试。",
            confirmAction = CouiDialogAction(
                text = "知道了",
                onClick = {
                    tick()
                    AnnouncementSession.consumeStartup()
                    announcementVisible = false
                },
            ),
            material = dialogMaterial,
            backdrop = backdrop,
            themeTint = Color.Transparent,
        )

        val updateLoading = updateState is AppUpdateState.Checking ||
            updateState is AppUpdateState.Downloading ||
            updateState is AppUpdateState.Verifying
        if (startupAgreementAccepted && updateLoading && !AnnouncementSession.loading && !announcementVisible) {
            val message = when (val current = updateState) {
                is AppUpdateState.Checking -> "正在检查云端更新"
                is AppUpdateState.Downloading ->
                    "正在下载 ${formatApkSize(current.downloaded)} / ${formatApkSize(current.total)}"
                is AppUpdateState.Verifying -> "正在校验安装包"
                else -> ""
            }
            LoadingDialog(
                visible = true,
                message = message,
                onDismissRequest = null,
                dark = dark,
                material = dialogMaterial,
                backdrop = backdrop,
                themeTint = Color.Transparent,
            )
        }

        when (val current = updateState) {
            is AppUpdateState.Available -> Dialog(
                visible = updateDialogVisible,
                onDismissRequest = {
                    updateDialogVisible = false
                    AppUpdateSession.dismiss()
                },
                dark = dark,
                title = "发现新版本 ${current.info.versionName}",
                message = updateDialogMessage(current.info),
                confirmAction = CouiDialogAction(
                    text = "下载并安装",
                    onClick = {
                        tick()
                        updateDialogVisible = false
                        AppUpdateSession.downloadAndInstall(context, current.info)
                    },
                ),
                dismissAction = CouiDialogAction(
                    text = "稍后",
                    onClick = {
                        updateDialogVisible = false
                        AppUpdateSession.dismiss()
                    },
                ),
                material = dialogMaterial,
                backdrop = backdrop,
                themeTint = Color.Transparent,
            )

            is AppUpdateState.Latest -> {
                val canReinstall = current.info.allowReinstall &&
                    current.info.versionCode == currentUpdateVersionCode
                Dialog(
                    visible = updateDialogVisible,
                    onDismissRequest = {
                        updateDialogVisible = false
                        AppUpdateSession.dismiss()
                    },
                    dark = dark,
                    title = "当前已是最新版本",
                    message = if (current.info.versionCode < currentUpdateVersionCode) {
                        "当前版本 ${current.currentVersion}\n云端清单版本 ${current.info.versionName}，低于当前版本，不会执行降级安装"
                    } else {
                        "当前版本 ${current.currentVersion}\n云端最新版本 ${current.info.versionName}"
                    },
                    confirmAction = CouiDialogAction(
                        text = if (canReinstall) "重新下载安装" else "知道了",
                        onClick = {
                            tick()
                            updateDialogVisible = false
                            if (canReinstall) {
                                AppUpdateSession.downloadAndInstall(context, current.info)
                            } else {
                                AppUpdateSession.dismiss()
                            }
                        },
                    ),
                    dismissAction = if (canReinstall) {
                        CouiDialogAction(
                            text = "取消",
                            onClick = {
                                updateDialogVisible = false
                                AppUpdateSession.dismiss()
                            },
                        )
                    } else {
                        null
                    },
                    material = dialogMaterial,
                    backdrop = backdrop,
                    themeTint = Color.Transparent,
                )
            }

            is AppUpdateState.Error -> Dialog(
                visible = updateDialogVisible,
                onDismissRequest = {
                    updateDialogVisible = false
                    AppUpdateSession.dismiss()
                },
                dark = dark,
                title = "版本更新失败",
                message = current.message,
                confirmAction = CouiDialogAction(
                    text = if (current.needsInstallPermission) "去开启" else "重试",
                    onClick = {
                        tick()
                        updateDialogVisible = false
                        if (current.needsInstallPermission) {
                            AppUpdateRepository.openInstallPermissionSettings(context)
                            AppUpdateSession.dismiss()
                        } else {
                            AppUpdateSession.check(context)
                        }
                    },
                ),
                dismissAction = CouiDialogAction(
                    text = "关闭",
                    onClick = {
                        updateDialogVisible = false
                        AppUpdateSession.dismiss()
                    },
                ),
                material = dialogMaterial,
                backdrop = backdrop,
                themeTint = Color.Transparent,
            )

            else -> Unit
        }
        }
    }
}

@Composable
private fun CouiBackTopBarButton(onClick: () -> Unit) {
    TopAppBarButtonGroup {
        TopAppBarButton(onClick = onClick, themeTint = Color.Transparent) {
            Image(
                imageVector = CouiIcons.Filled.Back,
                contentDescription = "返回",
            )
        }
    }
}

@Composable
private fun CouiAnnouncementTopBarButton(onClick: () -> Unit) {
    val tick = rememberTickHaptic()
    TopAppBarButtonGroup {
        TopAppBarButton(onClick = { tick(); onClick() }, text = true, themeTint = Color.Transparent) {
            Text(text = "公告", kind = CouiTextKind.ItemTitle)
        }
    }
}

private val PageIconBlue = Color(0xFF0A84FF)
private val PageIconGreen = Color(0xFF34C759)
private val PageIconOrange = Color(0xFFFF9500)
private val PageIconPurple = Color(0xFFAF52DE)

@Composable
private fun PageItemIcon(icon: ImageVector, tint: Color) {
    Image(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(26.dp),
        colorFilter = ColorFilter.tint(tint),
    )
}

@Composable
private fun rememberTickHaptic(): () -> Unit {
    val haptic = LocalHapticFeedback.current
    return remember(haptic) {
        { haptic.performHapticFeedback(HapticFeedbackType.SegmentTick) }
    }
}

private data class HomeShortcut(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit,
)

@Composable
private fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxWidth().padding(horizontal = CouiPageDefaults.horizontalMargin)) {
        Column(
            modifier = Modifier.fillMaxWidth().couiGlassPanel(shape = CouiPageDefaults.shape),
            content = content,
        )
    }
}

@Composable
private fun GlassGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    val topSpacing = if (title.isNullOrEmpty()) CouiPageDefaults.groupSpacing else CouiPageDefaults.categoryTopSpacing
    Column(modifier.fillMaxWidth().padding(top = topSpacing)) {
        if (!title.isNullOrEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 8.dp).heightIn(min = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    kind = CouiTextKind.GroupTitle,
                    color = colors.summary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Start,
                )
            }
        }
        GlassCard(content = content)
        if (!footer.isNullOrEmpty()) {
            Footer(text = footer, color = colors.summary)
        }
    }
}

@Composable
private fun Group(
    modifier: Modifier = Modifier,
    title: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassGroup(
        modifier = modifier,
        title = title,
        footer = footer,
        content = content,
    )
}

@Composable
private fun GlassChevron() {
    CouiIcon(
        imageVector = CouiIcons.Outlined.Next,
        contentDescription = null,
        modifier = Modifier.size(24.dp),
        tint = Color.Unspecified,
    )
}

@Composable
private fun HomeBannerCarousel() {
    val context = LocalContext.current
    val banners = remember { listOf("banners/banner_02.webp", "banners/banner_01.webp", "banners/banner_03.webp") }
    var bitmaps by remember { mutableStateOf<List<ImageBitmap?>>(List(banners.size) { null }) }
    LaunchedEffect(context) {
        bitmaps = withContext(Dispatchers.IO) {
            banners.map { path ->
                runCatching {
                    context.assets.open(path).use { input ->
                        BitmapFactory.decodeStream(input)?.asImageBitmap()
                    }
                }.getOrNull()
            }
        }
    }
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { banners.size })
    val cardColor = CouiPageDefaults.themeColors().card
    Box(Modifier.fillMaxWidth().padding(horizontal = CouiPageDefaults.horizontalMargin).padding(top = 12.dp)) {
        Box(Modifier.fillMaxWidth().couiGlassPanel(shape = CouiPageDefaults.shape)) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp)
                    .aspectRatio(16f / 9f)
                    .clip(CouiShape(18.dp)),
            ) { page ->
                Box(Modifier.fillMaxSize().background(cardColor)) {
                    bitmaps.getOrNull(page)?.let { bitmap ->
                        Image(
                            bitmap = bitmap,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomePage(
    deviceMonitor: DeviceMonitorController,
    onOpenRoot: () -> Unit,
    onOpenDeviceMonitor: () -> Unit,
    onOpenMyAdaptation: () -> Unit,
    onOpenAuthor: () -> Unit,
    onOpenContributors: () -> Unit,
    onOpenSystemWebsites: () -> Unit,
    onOpenAdaptationHub: () -> Unit,
    onOpenDeviceCatalog: () -> Unit,
    onOpenAi: () -> Unit,
) {
    val tick = rememberTickHaptic()
    val rootStatusText = if (deviceMonitor.rootGranted) "已授权" else "未授权"

    val shortcuts = listOf(
        HomeShortcut("设备信息", CouiIcons.Filled.Phone, PageIconBlue) { tick(); onOpenDeviceMonitor() },
        HomeShortcut("厂商机型", CouiIcons.Filled.Grid, PageIconGreen) { tick(); onOpenDeviceCatalog() },
        HomeShortcut("适配名单", CouiIcons.Filled.AppUpdate, PageIconPurple) { tick(); onOpenAdaptationHub() },
        HomeShortcut("系统官网", CouiIcons.Filled.BookOpen, PageIconOrange) { tick(); onOpenSystemWebsites() },
    )

    HomeBannerCarousel()

    GlassGroup {
        Item(
            onClick = { tick(); onOpenAi() },
            icon = { PageItemIcon(CouiIcons.Filled.WandSpark, PageIconPurple) },
            iconSize = 26.dp,
            summary = { Text(text = "多模型服务 · 脚本检测与问答", kind = CouiTextKind.ItemSummary) },
            trailing = { GlassChevron() },
        ) {
            Text(text = "AI 助手", kind = CouiTextKind.ItemTitle)
        }
    }

    GlassGroup(title = "本机状态") {
        Item(
            icon = { PageItemIcon(CouiIcons.Filled.Phone, PageIconBlue) },
            iconSize = 26.dp,
            summary = {
                Text(
                    text = listOf(Build.MANUFACTURER, Build.MODEL).filter { it.isNotBlank() }.joinToString(" "),
                    kind = CouiTextKind.ItemSummary,
                )
            },
            trailing = { Text(text = "Android ${Build.VERSION.RELEASE}", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "当前设备", kind = CouiTextKind.ItemTitle)
        }
        Item(
            icon = { PageItemIcon(CouiIcons.Filled.Battery, PageIconGreen) },
            iconSize = 26.dp,
            summary = {
                Text(
                    text = deviceMonitor.batteryTemperature,
                    kind = CouiTextKind.ItemSummary,
                )
            },
        ) {
            Text(text = "电池温度", kind = CouiTextKind.ItemTitle)
        }
        Item(
            onClick = { tick(); onOpenRoot() },
            icon = { PageItemIcon(CouiIcons.Filled.ShieldCheck, PageIconPurple) },
            iconSize = 26.dp,
            summary = { Text(text = rootStatusText, kind = CouiTextKind.ItemSummary) },
            trailing = { GlassChevron() },
        ) {
            Text(text = "ROOT 状态", kind = CouiTextKind.ItemTitle)
        }
    }

    Text(
        text = "常用入口",
        kind = CouiTextKind.GroupFooter,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 8.dp),
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        shortcuts.forEach { shortcut ->
            GlassCard {
                Item(
                    onClick = shortcut.onClick,
                    icon = { PageItemIcon(shortcut.icon, shortcut.tint) },
                    iconSize = 26.dp,
                    trailing = { GlassChevron() },
                ) {
                    Text(text = shortcut.label, kind = CouiTextKind.ItemTitle)
                }
            }
        }
    }

    GlassGroup(title = "开发者与贡献人员") {
        Item(
            onClick = { tick(); onOpenAuthor() },
            icon = { PageItemIcon(CouiIcons.Filled.Info, PageIconBlue) },
            iconSize = 26.dp,
            summary = { Text(text = "LJJ 的酷安主页", kind = CouiTextKind.ItemSummary) },
            trailing = { GlassChevron() },
        ) {
            Text(text = "作者主页", kind = CouiTextKind.ItemTitle)
        }
        Item(
            onClick = { tick(); onOpenContributors() },
            icon = { PageItemIcon(CouiIcons.Filled.AppUpdate, PageIconGreen) },
            iconSize = 26.dp,
            summary = { Text(text = "感谢参与开发、测试与反馈的贡献者", kind = CouiTextKind.ItemSummary) },
            trailing = { GlassChevron() },
        ) {
            Text(text = "贡献人员", kind = CouiTextKind.ItemTitle)
        }
    }
}

@Composable
private fun ContributorAvatar(url: String, id: String) {
    val context = LocalContext.current
    var image by remember(url, id) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(url, id) {
        image = withContext(Dispatchers.IO) {
            fun decode(open: () -> java.io.InputStream?): ImageBitmap? = runCatching {
                open()?.use { input -> BitmapFactory.decodeStream(input)?.asImageBitmap() }
            }.getOrNull()
            val localPath = when {
                url.startsWith("avatars/") -> url
                id.isNotBlank() -> "avatars/$id.webp"
                else -> ""
            }
            val remote = if (url.startsWith("http")) {
                decode {
                    val connection = URL(url).openConnection().apply {
                        connectTimeout = 6_000
                        readTimeout = 10_000
                        setRequestProperty("User-Agent", "PocketBench/1.0")
                    }
                    connection.getInputStream()
                }
            } else {
                null
            }
            remote ?: if (localPath.isNotBlank()) {
                decode { context.assets.open(localPath) }
            } else {
                null
            }
        }
    }
    Box(
        modifier = Modifier.size(52.dp).clip(CircleShape).background(Color(0xFFE9E9EE)),
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = image
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            PageItemIcon(CouiIcons.Filled.AppUpdate, PageIconGreen)
        }
    }
}

@Composable
private fun ContributorsPage() {
    val catalog = rememberCloudCatalog(ContributorsCatalogSpec, refreshOnEnter = true)
    val data = catalog.payload?.parsed

    if (data == null) {
        Group(
            title = "贡献人员",
            footer = when {
                catalog.loading -> "正在从云端读取贡献人员…"
                catalog.error.isNotBlank() -> catalog.error
                else -> "等待云端数据"
            },
        ) {
            Item {
                Text(
                    text = if (catalog.loading) "正在加载" else "暂时无法读取贡献人员",
                    kind = CouiTextKind.ItemSummary,
                )
            }
        }
        return
    }

    val title = data.optString("title").trim().ifBlank { "贡献人员" }
    val contributors = data.optJSONArray("contributors")

    Group(title = title) {
        if (contributors == null || contributors.length() == 0) {
            Item {
                Text(text = "暂无贡献人员", kind = CouiTextKind.ItemSummary)
            }
        } else {
            for (index in 0 until contributors.length()) {
                val contributor = contributors.optJSONObject(index) ?: continue
                val name = contributor.optString("name").trim()
                val role = contributor.optString("role").trim()
                if (name.isBlank()) continue
                val id = contributor.optString("id").trim()
                val avatar = contributor.optString("avatar").trim()
                val qq = contributor.optString("qq").trim()
                Item(
                    icon = { ContributorAvatar(avatar, id) },
                    iconSize = 52.dp,
                    summary = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (qq.isNotBlank()) {
                                Text(text = "QQ $qq", kind = CouiTextKind.ItemSummary)
                            }
                            Text(text = role.ifBlank { "贡献者" }, kind = CouiTextKind.ItemSummary)
                        }
                    },
                ) {
                    Text(text = name, kind = CouiTextKind.ItemTitle)
                }
            }
        }
    }
}

@Composable
private fun GlobalSearchPage(
    query: String,
    onOpenSearch: () -> Unit,
    onOpenResource: (String) -> Unit,
    onOpenProduct: (String) -> Unit,
) {
    if (query.isBlank()) {
        Group {
            Item(onClick = onOpenSearch) {
                Text(text = "搜索资源、厂商、机型", kind = CouiTextKind.ItemTitle)
            }
        }
    } else {
        GlobalSearchResults(
            query = query,
            onOpenResource = onOpenResource,
            onOpenProduct = onOpenProduct,
        )
    }
}

private data class GlobalSearchHits(
    val resources: List<JSONObject>,
    val products: List<JSONObject>,
    val categoryNames: Map<String, String>,
)

@Composable
private fun GlobalSearchResults(
    query: String,
    onOpenResource: (String) -> Unit,
    onOpenProduct: (String) -> Unit,
) {
    val rootCatalog = rememberCloudCatalog(RootCatalogSpec)
    val deviceCatalog = rememberCloudCatalog(DeviceCatalogSpec)
    val q = query.trim()
    val emptyData = remember { JSONObject() }
    val rootData = rootCatalog.payload?.parsed ?: emptyData
    val deviceData = deviceCatalog.payload?.parsed ?: emptyData
    var hits by remember(q) { mutableStateOf<GlobalSearchHits?>(null) }
    LaunchedEffect(q, rootData, deviceData) {
        if (q.isBlank()) {
            hits = GlobalSearchHits(emptyList(), emptyList(), emptyMap())
            return@LaunchedEffect
        }
        hits = withContext(Dispatchers.Default) {
            kotlinx.coroutines.delay(120)
            val searchQuery = buildSearchQuery(q)
            val categories = rootData.optJSONArray("categories") ?: JSONArray()
            val categoryNames = (0 until categories.length()).mapNotNull { index ->
                categories.optJSONObject(index)?.let { category ->
                    category.optString("id") to category.optString("name")
                }
            }.toMap()
            val resources = rootData.optJSONArray("resources") ?: JSONArray()
            val resourceHits = (0 until resources.length())
                .mapNotNull { resources.optJSONObject(it) }
                .map { item ->
                    item to catalogMatchScore(
                        searchQuery,
                        item.optString("name"),
                        item.optString("description"),
                        categoryNames[item.optString("category_id")],
                        resourceSearchText(item),
                    )
                }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
                .map { it.first }

            val vendors = deviceData.optJSONArray("vendors") ?: JSONArray()
            val vendorNames = (0 until vendors.length()).mapNotNull { index ->
                vendors.optJSONObject(index)?.let { vendor ->
                    vendor.optString("id") to vendor.optString("name")
                }
            }.toMap()
            val products = deviceData.optJSONArray("products") ?: JSONArray()
            val productHits = (0 until products.length())
                .mapNotNull { products.optJSONObject(it) }
                .map { product ->
                    product to catalogMatchScore(
                        searchQuery,
                        product.optString("name"),
                        product.optString("model"),
                        product.optString("series"),
                        product.optString("vendor"),
                        vendorNames[product.optString("vendor")],
                        product.optString("launch"),
                        product.optString("market"),
                    )
                }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
                .map { it.first }
            GlobalSearchHits(resourceHits, productHits, categoryNames)
        }
    }

    val current = hits
    if (current == null) {
        Group(title = "搜索结果") {
            Item { Text(text = "正在搜索…", kind = CouiTextKind.ItemSummary) }
        }
        return
    }

    val categoryNames = current.categoryNames
    val resourceHits = current.resources
    val productHits = current.products

    if (resourceHits.isEmpty() && productHits.isEmpty()) {
        Group(title = "搜索结果") {
            Item {
                Text(text = "没有找到匹配内容。", kind = CouiTextKind.ItemSummary)
            }
        }
    }

    if (resourceHits.isNotEmpty()) {
        Group(title = "资源专区") {
            resourceHits.take(20).forEach { item ->
                Item(
                    onClick = { onOpenResource(item.optString("id")) },
                    summary = {
                        Text(
                            text = categoryNames[item.optString("category_id")] ?: "资源",
                            kind = CouiTextKind.ItemSummary,
                        )
                    },
                ) {
                    Text(
                        text = item.optString("name").ifBlank { "未命名资源" },
                        kind = CouiTextKind.ItemTitle,
                    )
                }
            }
        }
    }

    if (productHits.isNotEmpty()) {
        Group(title = "厂商机型") {
            productHits.take(20).forEach { product ->
                Item(
                    onClick = { onOpenProduct(product.optString("id")) },
                    summary = {
                        Text(
                            text = product.optString("model").ifBlank { product.optString("series") },
                            kind = CouiTextKind.ItemSummary,
                        )
                    },
                ) {
                    Text(
                        text = product.optString("name").ifBlank { "未命名机型" },
                        kind = CouiTextKind.ItemTitle,
                    )
                }
            }
        }
    }
}

private fun resourceSearchText(item: JSONObject): String {
    val parts = mutableListOf(item.optString("name"), item.optString("description"))
    val info = item.optJSONArray("info")
    if (info != null) {
        for (index in 0 until info.length()) {
            val field = info.optJSONObject(index) ?: continue
            parts += field.optString("label")
            parts += field.optString("value")
        }
    }
    return parts.joinToString(" ")
}

private class SearchTextFeatures(
    val normalized: String,
    val pinyinTokens: List<String>,
    val pinyin: String,
    val initials: String,
)

private object SearchPinyin {
    private class Transliterators(val hanLatin: Transliterator?, val latinAscii: Transliterator?)

    private val transliterators = ThreadLocal.withInitial {
        Transliterators(
            hanLatin = runCatching { Transliterator.getInstance("Han-Latin") }.getOrNull(),
            latinAscii = runCatching { Transliterator.getInstance("Latin-ASCII") }.getOrNull(),
        )
    }

    private val cache = java.util.concurrent.ConcurrentHashMap<String, SearchTextFeatures>()
    private val blankFeatures = SearchTextFeatures("", emptyList(), "", "")

    fun features(value: String): SearchTextFeatures {
        if (value.isEmpty()) return blankFeatures
        cache[value]?.let { return it }
        val pair = transliterators.get() ?: Transliterators(null, null)
        val hanConverted = pair.hanLatin?.let { transliterator ->
            runCatching { transliterator.transliterate(value) }.getOrDefault(value)
        } ?: value
        val raw = pair.latinAscii?.let { transliterator ->
            runCatching { transliterator.transliterate(hanConverted) }.getOrDefault(hanConverted)
        } ?: hanConverted
        val tokens = raw.lowercase()
            .replace('ü', 'v')
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotEmpty() }
        val computed = SearchTextFeatures(
            normalized = normalizeSearch(value),
            pinyinTokens = tokens,
            pinyin = tokens.joinToString(""),
            initials = tokens.joinToString("") { it.take(1) },
        )
        if (cache.size > 16000) cache.clear()
        cache.putIfAbsent(value, computed)
        return computed
    }

    fun syllables(value: String): List<String> = features(value).pinyinTokens

    fun compact(value: String): String = features(value).pinyin

    fun initials(value: String): String = features(value).initials
}

private fun normalizeSearch(value: String): String = value
    .lowercase()
    .replace('ü', 'v')
    .filter { it.isLetterOrDigit() }

private data class SearchQuerySpec(
    val normalized: String,
    val pinyin: String,
    val termSpecs: List<Pair<String, String>>,
)

private fun buildSearchQuery(query: String): SearchQuerySpec {
    val rawQuery = query.trim()
    if (rawQuery.isBlank()) return SearchQuerySpec("", "", emptyList())
    val normalizedQuery = normalizeSearch(rawQuery)
    if (normalizedQuery.isBlank()) return SearchQuerySpec("", "", emptyList())
    val terms = rawQuery
        .split(Regex("[\\s，。；;、,|/]+"))
        .map(::normalizeSearch)
        .filter { it.isNotBlank() }
        .ifEmpty { listOf(normalizedQuery) }
    return SearchQuerySpec(
        normalized = normalizedQuery,
        pinyin = SearchPinyin.compact(rawQuery),
        termSpecs = terms.map { it to SearchPinyin.compact(it) },
    )
}

private fun withinEditDistance(left: String, right: String, maxDistance: Int): Boolean {
    if (abs(left.length - right.length) > maxDistance) return false
    var previous = IntArray(right.length + 1) { it }
    var current = IntArray(right.length + 1)
    for (i in 1..left.length) {
        current[0] = i
        var rowMin = current[0]
        for (j in 1..right.length) {
            val cost = if (left[i - 1] == right[j - 1]) 0 else 1
            current[j] = minOf(previous[j] + 1, current[j - 1] + 1, previous[j - 1] + cost)
            if (current[j] < rowMin) rowMin = current[j]
        }
        if (rowMin > maxDistance) return false
        val swap = previous
        previous = current
        current = swap
    }
    return previous[right.length] <= maxDistance
}

private fun singleFieldMatchScore(
    normalizedQuery: String,
    pinyinQuery: String,
    candidate: String,
    allowFuzzy: Boolean,
): Int {
    val features = SearchPinyin.features(candidate)
    val normalizedCandidate = features.normalized
    if (normalizedCandidate.isBlank()) return 0
    var score = when {
        normalizedCandidate == normalizedQuery -> 120
        normalizedCandidate.startsWith(normalizedQuery) -> 100
        normalizedCandidate.contains(normalizedQuery) -> 80
        else -> 0
    }
    val pinyinTokens = features.pinyinTokens
    val pinyinCandidate = features.pinyin
    if (pinyinQuery.isNotBlank() && pinyinCandidate.isNotBlank()) {
        when {
            pinyinCandidate == pinyinQuery -> score = maxOf(score, 105)
            pinyinCandidate.startsWith(pinyinQuery) -> score = maxOf(score, 85)
            pinyinQuery.length >= 2 && pinyinTokens.any { it == pinyinQuery } -> score = maxOf(score, 88)
            pinyinQuery.length >= 3 && pinyinCandidate.contains(pinyinQuery) -> score = maxOf(score, 62)
        }
    }
    val asciiQuery = normalizedQuery.all { it.code < 128 }
    if (asciiQuery && normalizedQuery.length in 2..8) {
        val initials = features.initials
        when {
            initials == normalizedQuery -> score = maxOf(score, 92)
            initials.startsWith(normalizedQuery) -> score = maxOf(score, 70)
        }
    }
    if (score == 0 && allowFuzzy && normalizedQuery.length >= 4) {
        val tokens = normalizedCandidate
            .split(Regex("[^a-z0-9\\u4e00-\\u9fff]+"))
            .filter { it.isNotBlank() }
        if (tokens.any { it.length >= 3 && withinEditDistance(normalizedQuery, it, 1) }) {
            score = 45
        } else if (asciiQuery && pinyinQuery.length >= 4 && pinyinCandidate.isNotBlank() &&
            withinEditDistance(pinyinQuery, pinyinCandidate, 1)
        ) {
            score = 40
        }
    }
    return score
}

private fun catalogMatchScore(query: SearchQuerySpec, vararg candidates: String?): Int {
    if (query.normalized.isBlank()) return 1
    var best = 0
    for (candidate in candidates) {
        if (candidate.isNullOrBlank()) continue
        var score = singleFieldMatchScore(
            query.normalized,
            query.pinyin,
            candidate,
            allowFuzzy = query.termSpecs.size == 1,
        )
        if (query.termSpecs.size > 1) {
            val termScores = query.termSpecs.map { (term, termPinyin) ->
                singleFieldMatchScore(term, termPinyin, candidate, allowFuzzy = false)
            }
            score = if (termScores.all { it > 0 }) maxOf(score, termScores.min()) else 0
        }
        if (score > best) best = score
    }
    return best
}

private fun catalogMatches(query: String, vararg candidates: String?): Boolean {
    if (query.isBlank()) return true
    return catalogMatchScore(buildSearchQuery(query), *candidates) > 0
}

@Composable
private fun DeviceCatalogPage(
    query: String,
    onOpenVendor: (String) -> Unit,
    onOpenProduct: (String) -> Unit,
) {
    DeviceCatalogCloudData { data ->
        val vendors = data.optJSONArray("vendors") ?: JSONArray()
        val products = data.optJSONArray("products") ?: JSONArray()
        val vendorNames = (0 until vendors.length()).mapNotNull { index ->
            vendors.optJSONObject(index)?.let { it.optString("id") to it.optString("name") }
        }.toMap()
        val searchSpec = buildSearchQuery(query)

        if (query.isNotBlank()) {
            val results = (0 until products.length())
                .mapNotNull { products.optJSONObject(it) }
                .map { product ->
                    product to catalogMatchScore(
                        searchSpec,
                        product.optString("name"),
                        product.optString("model"),
                        product.optString("series"),
                        product.optString("vendor"),
                        vendorNames[product.optString("vendor")],
                        product.optString("launch"),
                        product.optString("market"),
                    )
                }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
                .map { it.first }
            Group(title = "搜索结果") {
                if (results.isEmpty()) {
                    Item { Text(text = "没有找到匹配的已收录机型", kind = CouiTextKind.ItemSummary) }
                } else {
                    results.forEach { product ->
                        Item(
                            onClick = { onOpenProduct(product.optString("id")) },
                            summary = {
                                Text(
                                    text = product.optString("model"),
                                    kind = CouiTextKind.ItemSummary,
                                )
                            },
                        ) {
                            Text(text = product.optString("name"), kind = CouiTextKind.ItemTitle)
                        }
                    }
                }
            }
        }

        for (index in 0 until vendors.length()) {
            val vendor = vendors.optJSONObject(index) ?: continue
            val vendorId = vendor.optString("id")
            if (vendorId.isBlank()) continue
            val vendorName = vendor.optString("name").ifBlank { "未命名厂商" }
            Group {
                Item(onClick = { onOpenVendor(vendorId) }) {
                    Text(text = vendorName, kind = CouiTextKind.ItemTitle)
                }
            }
        }
    }
}

@Composable
private fun DeviceCatalogVendorPage(
    vendorId: String,
    query: String,
    onOpenSeries: (String) -> Unit,
) {
    DeviceCatalogCloudData { data ->
        val vendors = data.optJSONArray("vendors") ?: JSONArray()
        val products = data.optJSONArray("products") ?: JSONArray()
        var vendorName = "厂商"
        var vendorSeries = JSONArray()
        for (index in 0 until vendors.length()) {
            val item = vendors.optJSONObject(index) ?: continue
            if (item.optString("id") == vendorId) {
                vendorName = item.optString("name").ifBlank { "厂商" }
                vendorSeries = item.optJSONArray("series") ?: JSONArray()
                break
            }
        }
        val vendorProducts = (0 until products.length())
            .mapNotNull { products.optJSONObject(it) }
            .filter { it.optString("vendor") == vendorId }
        val searchSpec = buildSearchQuery(query)
        val vendorProductSearchFields = vendorProducts.flatMap { product ->
            listOf(
                product.optString("series"),
                product.optString("name"),
                product.optString("model"),
            )
        }.toTypedArray()
        Group(title = vendorName) {
            val seriesNames = (0 until vendorSeries.length())
                .map { vendorSeries.optString(it).trim() }
                .filter { it.isNotBlank() }
            if (seriesNames.isEmpty()) {
                Item { Text(text = "该厂商系列资料待补充。", kind = CouiTextKind.ItemSummary) }
            } else {
                for (seriesName in seriesNames) {
                    val seriesKey = seriesName.removeSuffix(" 系列").trim()
                    val count = vendorProducts.count { product ->
                        val productSeries = product.optString("series").trim()
                        productSeries.equals(seriesKey, true) ||
                            (productSeries.startsWith(seriesKey, true) &&
                                productSeries.getOrNull(seriesKey.length)?.let {
                                    it.isDigit() || it.isWhitespace() || it == '-'
                                } == true)
                    }
                    if (catalogMatchScore(
                            searchSpec,
                            seriesName,
                            vendorName,
                            vendorId,
                            *vendorProductSearchFields,
                        ) <= 0
                    ) continue
                    Item(
                        onClick = { onOpenSeries(seriesName) },
                        summary = {
                            Text(
                                text = if (count > 0) "$count 款机型" else "机型资料持续补充中",
                                kind = CouiTextKind.ItemSummary,
                            )
                        },
                    ) {
                        Text(text = seriesName, kind = CouiTextKind.ItemTitle)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceCatalogSeriesPage(
    vendorId: String,
    seriesName: String,
    query: String,
    onOpenProduct: (String) -> Unit,
) {
    DeviceCatalogCloudData { data ->
        val vendors = data.optJSONArray("vendors") ?: JSONArray()
        val products = data.optJSONArray("products") ?: JSONArray()
        val vendorName = (0 until vendors.length())
            .mapNotNull { vendors.optJSONObject(it) }
            .firstOrNull { it.optString("id") == vendorId }
            ?.optString("name")
            .orEmpty()
        val seriesKey = seriesName.removeSuffix(" 系列").trim()
        val searchSpec = buildSearchQuery(query)
        val seriesProducts = (0 until products.length())
            .mapNotNull { products.optJSONObject(it) }
            .filter { product ->
                val productSeries = product.optString("series").trim()
                product.optString("vendor") == vendorId &&
                    (productSeries.equals(seriesKey, true) ||
                        (productSeries.startsWith(seriesKey, true) &&
                            productSeries.getOrNull(seriesKey.length)?.let {
                                it.isDigit() || it.isWhitespace() || it == '-'
                            } == true))
            }
            .filter { product ->
                catalogMatchScore(
                    searchSpec,
                    product.optString("name"),
                    product.optString("model"),
                    product.optString("series"),
                    vendorName,
                    vendorId,
                    product.optString("launch"),
                    product.optString("market"),
                ) > 0
            }
        Group(title = "$vendorName · $seriesName", footer = "共 ${seriesProducts.size} 款已收录机型") {
            if (seriesProducts.isEmpty()) {
                Item {
                    Text(
                        text = if (query.isBlank()) "该系列机型资料正在整理，后续通过云端更新。" else "当前系列没有匹配的机型。",
                        kind = CouiTextKind.ItemSummary,
                    )
                }
            } else {
                for (product in seriesProducts) {
                    val id = product.optString("id")
                    val name = product.optString("name").ifBlank { "未命名机型" }
                    val model = product.optString("model")
                    val detailCount = (product.optJSONArray("specs") ?: JSONArray()).length()
                    Item(
                        onClick = { onOpenProduct(id) },
                        summary = {
                            Text(
                                text = listOf(model, if (detailCount > 0) "$detailCount 项参数" else "参数待补充")
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · "),
                                kind = CouiTextKind.ItemSummary,
                            )
                        },
                    ) {
                        Text(text = name, kind = CouiTextKind.ItemTitle)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceCatalogProductPage(productId: String) {
    val uri = LocalUriHandler.current
    DeviceCatalogCloudData { data ->
        val products = data.optJSONArray("products") ?: JSONArray()
        val product = (0 until products.length())
            .mapNotNull { products.optJSONObject(it) }
            .firstOrNull { it.optString("id") == productId }

        if (product == null) {
            Group(title = "机型详情") {
                Item { Text(text = "云端暂未收录该机型。", kind = CouiTextKind.ItemSummary) }
            }
        } else {
            val name = product.optString("name")
            val model = product.optString("model")
            val price = product.optString("price")
            val colors = product.optJSONArray("colors") ?: JSONArray()
            val storage = product.optJSONArray("storage") ?: JSONArray()
            val specs = product.optJSONArray("specs") ?: JSONArray()
            Group(
                title = name,
                footer = listOf(product.optString("market"), product.optString("sourceLabel"))
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
            ) {
                Item { Text(text = "入网型号：${model.ifBlank { "待补充" }}", kind = CouiTextKind.ItemSummary) }
                if (product.optString("launch").isNotBlank() && product.optString("launch") != "待补充") {
                    Item { Text(text = "上市时间：${product.optString("launch")}", kind = CouiTextKind.ItemSummary) }
                }
                Item {
                    Text(
                        text = "官方售价：${price.ifBlank { "待补充" }}",
                        kind = CouiTextKind.ItemTitle,
                    )
                }
                if (colors.length() > 0) {
                    Item {
                        Text(
                            text = "配色：${(0 until colors.length()).joinToString("、") { colors.optString(it) }}",
                            kind = CouiTextKind.ItemSummary,
                        )
                    }
                }
                if (storage.length() > 0) {
                    Item {
                        Text(
                            text = "存储版本：${(0 until storage.length()).joinToString("、") { storage.optString(it) }}",
                            kind = CouiTextKind.ItemSummary,
                        )
                    }
                }
                if (specs.length() == 0) {
                    Item {
                        Text(
                            text = "该机型的详细参数正在整理，后续将通过云端资料更新。",
                            kind = CouiTextKind.ItemSummary,
                        )
                    }
                }
            }

            for (index in 0 until specs.length()) {
                val row = specs.optJSONArray(index) ?: continue
                val label = row.optString(0).ifBlank { "其他参数" }
                val value = row.optString(1).ifBlank { "官方暂未公布" }
                Group(title = label) {
                    Item { Text(text = value, kind = CouiTextKind.ItemSummary) }
                }
            }

            val official = product.optString("official")
            val store = product.optString("store")
            if (official.isNotBlank() || store.isNotBlank()) {
                Group(title = "官方来源", footer = "参数以中国大陆官方页面为准；如官网后续更新，以官网最新信息为准。") {
                    if (official.isNotBlank()) {
                        Item(onClick = { uri.openUri(official) }) {
                            Text(text = "品牌中国官网完整参数页", kind = CouiTextKind.ItemTitle)
                        }
                    }
                    if (store.isNotBlank()) {
                        Item(onClick = { uri.openUri(store) }) {
                            Text(text = "中国大陆官方商城", kind = CouiTextKind.ItemTitle)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun formatUpdatedTime(raw: String): String {
    val text = raw.trim()
    if (text.isBlank()) return "未知"
    val match = Regex("""(\d{4})-(\d{1,2})-(\d{1,2})(?:[ T](\d{1,2}):(\d{2}))?""").find(text) ?: return text
    val date = "${match.groupValues[1]}年${match.groupValues[2].toInt()}月${match.groupValues[3].toInt()}日"
    val hour = match.groupValues[4].toIntOrNull()
    val minute = match.groupValues[5]
    return if (hour != null && minute.isNotBlank()) {
        "$date ${hour.toString().padStart(2, '0')}:$minute"
    } else {
        date
    }
}

@Composable
private fun CatalogStatusGroup(
    title: String,
    action: String,
    state: CloudCatalogUi,
) {
    val payload = state.payload
    GlassGroup(
        title = title.takeIf { it.isNotBlank() },
        footer = when {
            state.loading && payload != null -> "正在同步云端目录；当前版本 ${payload.version}"
            state.loading -> "正在同步云端目录…"
            payload != null -> "版本 ${payload.version}\n更新于 ${formatUpdatedTime(payload.updatedAt)}"
            state.error.isNotBlank() -> state.error
            else -> "目录尚未就绪"
        },
    ) {
        Item(
            onClick = state.refresh,
            trailing = { GlassChevron() },
        ) {
            Text(text = if (state.loading) "正在更新…" else action, kind = CouiTextKind.ItemTitle)
        }
    }
}

@Composable
private fun DeviceCatalogCloudData(content: @Composable (JSONObject) -> Unit) {
    val state = rememberCloudCatalog(DeviceCatalogSpec)
    CatalogStatusGroup(title = "云端资料库", action = "刷新云端资料", state = state)
    val parsed = state.payload?.parsed
    if (parsed != null) {
        content(parsed)
    } else {
        Group(title = "暂无资料") {
            Item { Text(text = state.error.ifBlank { "正在读取内置机型资料…" }, kind = CouiTextKind.ItemSummary) }
        }
    }
}

@Composable
private fun AdaptationHubPage(
    onOpenMyAdaptation: () -> Unit,
    onOpenSystem: (String) -> Unit,
) {
    GlassGroup(title = "本机") {
        Item(
            onClick = onOpenMyAdaptation,
            icon = { PageItemIcon(CouiIcons.Filled.Phone, PageIconBlue) },
            iconSize = 26.dp,
            summary = { Text(text = "读取当前机型，自动匹配厂商公开名单和推送批次", kind = CouiTextKind.ItemSummary) },
            trailing = { GlassChevron() },
        ) {
            Text(text = "本机适配查询", kind = CouiTextKind.ItemTitle)
        }
    }
    val brands = listOf(
        Triple("OPPO", "ColorOS 官方适配计划", "adaptation_coloros"),
        Triple("HUAWEI", "HarmonyOS 官方适配计划", "adaptation_harmony"),
        Triple("vivo", "OriginOS 官方适配计划", "adaptation_originos"),
        Triple("Xiaomi", "Xiaomi HyperOS 官方适配计划", "adaptation_xiaomi"),
        Triple("HONOR", "MagicOS 官方适配计划", "adaptation_honor"),
        Triple("Apple", "iOS 官方适配计划", "adaptation_apple"),
    )
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = CouiPageDefaults.horizontalMargin).padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        brands.forEach { (brand, plan, route) ->
            Column(Modifier.fillMaxWidth().couiGlassPanel(shape = CouiPageDefaults.shape)) {
                Item(
                    onClick = { onOpenSystem(route) },
                    summary = { Text(text = plan, kind = CouiTextKind.ItemSummary) },
                    trailing = { GlassChevron() },
                ) {
                    Text(text = brand, kind = CouiTextKind.ItemTitle)
                }
            }
        }
    }
}

@Composable
private fun DeviceMonitorPage(controller: DeviceMonitorController) {
    controller.deviceInfoSections.forEach { section ->
        Group(title = section.first) {
            section.second.forEach { row -> DeviceInfoStatusItem(row.first, row.second) }
        }
    }
    Group(title = "操作") {
        Item(
            onClick = controller::refreshDeviceInfo,
            summary = { Text(text = "重新读取 Android 系统公开接口提供的设备数据", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "刷新设备信息", kind = CouiTextKind.ItemTitle)
        }
    }
}

@Composable
private fun DeviceInfoStatusItem(label: String, value: String) {
    Item(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, kind = CouiTextKind.ItemTitle, modifier = Modifier.weight(1f))
            Text(
                text = value,
                kind = CouiTextKind.ItemSummary,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1.35f),
            )
        }
    }
}

@Composable
private fun AiAssistantPage() {
    val context = LocalContext.current
    val tick = rememberTickHaptic()
    val scope = rememberCoroutineScope()
    var providerName by rememberSaveable { mutableStateOf(AiProvider.DEEPSEEK.name) }
    val selectedProvider = AiProvider.entries.firstOrNull { it.name == providerName } ?: AiProvider.DEEPSEEK
    var providerDialogVisible by rememberSaveable { mutableStateOf(false) }
    val providerOptions = remember {
        AiProvider.entries.map { provider ->
            CouiSingleChoiceItem(value = provider.name, text = provider.displayName)
        }
    }
    var keyConfigured by remember { mutableStateOf(false) }
    var keyEditorVisible by remember { mutableStateOf(false) }
    var keyInput by remember { mutableStateOf("") }
    var keyNotice by remember { mutableStateOf("") }
    var selectedModel by rememberSaveable(selectedProvider.name) {
        mutableStateOf(selectedProvider.defaultModel)
    }
    var modelEditorVisible by remember { mutableStateOf(false) }
    var modelInput by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(selectedProvider) {
        keyEditorVisible = false
        keyInput = ""
        keyNotice = ""
        modelEditorVisible = false
        modelInput = ""
        selectedModel = selectedProvider.defaultModel
        keyConfigured = withContext(Dispatchers.IO) {
            runCatching { AiApiKeyStore.hasKey(context, selectedProvider) }.getOrDefault(false)
        }
        selectedModel = withContext(Dispatchers.IO) {
            runCatching { AiModelStore.load(context, selectedProvider) }
                .getOrDefault(selectedProvider.defaultModel)
        }
    }

    fun saveKey() {
        val raw = keyInput.trim()
        if (raw.isBlank() || isLoading) return
        if (raw.length > AiApiKeyStore.MAX_KEY_LENGTH) {
            keyNotice = "API Key 过长"
            return
        }
        tick()
        scope.launch {
            val saved = try {
                withContext(Dispatchers.IO) {
                    runCatching { AiApiKeyStore.saveKey(context, selectedProvider, raw) }.isSuccess
                }
            } catch (_: Exception) {
                false
            }
            if (saved) {
                keyInput = ""
                keyEditorVisible = false
                keyConfigured = true
                keyNotice = "密钥已加密保存"
            } else {
                keyNotice = "密钥保存失败，请检查存储空间后重试"
            }
        }
    }

    fun deleteKey() {
        if (isLoading) return
        tick()
        scope.launch {
            val removed = try {
                withContext(Dispatchers.IO) { AiApiKeyStore.clearKey(context, selectedProvider) }
            } catch (_: Exception) {
                false
            }
            if (removed) {
                keyInput = ""
                keyEditorVisible = false
                keyConfigured = false
                keyNotice = "已删除当前服务商的密钥"
            } else {
                keyNotice = "删除失败，请重试"
            }
        }
    }

    fun saveModel() {
        val raw = modelInput.trim()
        if (raw.isBlank() || isLoading) return
        if (raw.length > AiModelStore.MAX_MODEL_LENGTH || raw.any { it.isISOControl() }) return
        tick()
        selectedModel = raw
        modelEditorVisible = false
        modelInput = ""
        scope.launch {
            withContext(Dispatchers.IO) {
                runCatching { AiModelStore.save(context, selectedProvider, raw) }
            }
        }
    }

    fun submit(scriptCheck: Boolean) {
        val text = prompt.trim()
        if (text.isBlank() || isLoading) return
        if (text.length > AiChatClient.MAX_INPUT_CHARS) {
            error = "输入内容过长（最多 ${AiChatClient.MAX_INPUT_CHARS} 字符）"
            result = ""
            return
        }
        tick()
        val provider = selectedProvider
        val model = selectedModel
        isLoading = true
        error = ""
        result = ""
        scope.launch {
            val localResult = try {
                withContext(Dispatchers.IO) {
                    if (scriptCheck) {
                        LocalScriptRiskAnalyzer.analyze(text)
                    } else {
                        AppKnowledgeBase.findAnswer(context, text)?.format()
                    }
                }
            } catch (_: Exception) {
                null
            }
            if (localResult != null) {
                result = localResult
                isLoading = false
                return@launch
            }
            val outcome = try {
                withContext(Dispatchers.IO) {
                    val key = runCatching { AiApiKeyStore.loadKey(context, provider) }.getOrNull()
                    if (key.isNullOrBlank()) {
                        val message = if (scriptCheck) {
                            "本地规则未覆盖该脚本，且未配置 ${provider.displayName} API 密钥；请先配置密钥后使用模型补充分析"
                        } else {
                            "本地信息库没有找到相关内容，且未配置 ${provider.displayName} API 密钥；请先配置密钥后再提问"
                        }
                        Result.failure(IllegalStateException(message))
                    } else {
                        runCatching { AiChatClient.complete(provider, key, text, scriptCheck, model) }
                            .getOrElse { Result.failure(IllegalStateException("请求失败，请检查网络或服务配置")) }
                    }
                }
            } catch (_: Exception) {
                Result.failure(IllegalStateException("请求失败，请检查网络或服务配置"))
            } finally {
                isLoading = false
            }
            outcome.onSuccess { result = it }.onFailure { error = it.message ?: "请求失败" }
        }
    }

    GlassGroup(title = "模型服务") {
        Item(
            onClick = {
                if (!isLoading) {
                    tick()
                    providerDialogVisible = true
                }
            },
            icon = { PageItemIcon(CouiIcons.Filled.WandSpark, PageIconPurple) },
            iconSize = 26.dp,
            summary = { Text(text = "${AiProvider.entries.size} 家服务商可选 · 密钥仅存本机", kind = CouiTextKind.ItemSummary) },
            trailing = { Text(text = selectedProvider.displayName, kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "服务提供商", kind = CouiTextKind.ItemTitle)
        }
        Item(
            onClick = {
                if (!isLoading) {
                    tick()
                    val open = !modelEditorVisible
                    modelEditorVisible = open
                    modelInput = if (open) selectedModel else ""
                }
            },
            icon = { PageItemIcon(CouiIcons.Filled.AI, PageIconPurple) },
            iconSize = 26.dp,
            summary = { Text(text = "当前模型：$selectedModel", kind = CouiTextKind.ItemSummary) },
            trailing = {
                Text(
                    text = if (modelEditorVisible) "收起" else "修改",
                    kind = CouiTextKind.ItemSummary,
                )
            },
        ) {
            Text(text = "模型名称", kind = CouiTextKind.ItemTitle)
        }
        Item(
            onClick = {
                if (!isLoading) {
                    tick()
                    keyEditorVisible = !keyEditorVisible
                    keyInput = ""
                    keyNotice = ""
                }
            },
            icon = { PageItemIcon(CouiIcons.Filled.ShieldCheck, PageIconBlue) },
            iconSize = 26.dp,
            summary = {
                Text(
                    text = if (keyConfigured) "已配置 · Keystore 加密存储" else "未配置",
                    kind = CouiTextKind.ItemSummary,
                )
            },
            trailing = {
                Text(
                    text = if (keyEditorVisible) "收起" else if (keyConfigured) "修改" else "配置",
                    kind = CouiTextKind.ItemSummary,
                )
            },
        ) {
            Text(text = "API 密钥", kind = CouiTextKind.ItemTitle)
        }
    }

    if (keyEditorVisible) {
        GlassGroup(title = "${selectedProvider.displayName} API 密钥") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CouiTextField(
                    value = keyInput,
                    onValueChange = { value ->
                        if (value.length <= AiApiKeyStore.MAX_KEY_LENGTH) keyInput = value
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading,
                    minLines = 1,
                    maxLines = 1,
                    dark = CouiTheme.isDark,
                    placeholder = "输入 ${selectedProvider.displayName} API Key",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = ::saveKey,
                        enabled = keyInput.isNotBlank() && !isLoading,
                        style = CouiButtonStyle.Primary,
                    ) {
                        Text(text = "保存密钥", kind = CouiTextKind.Button, textAlign = TextAlign.Center)
                    }
                    if (keyConfigured) {
                        Button(
                            modifier = Modifier.weight(1f),
                            onClick = ::deleteKey,
                            enabled = !isLoading,
                            style = CouiButtonStyle.Secondary,
                        ) {
                            Text(text = "删除密钥", kind = CouiTextKind.Button, textAlign = TextAlign.Center)
                        }
                    }
                }
                if (keyNotice.isNotBlank()) {
                    Text(text = keyNotice, kind = CouiTextKind.ItemSummary)
                }
                Text(
                    text = "密钥只保存在本机，使用 Android Keystore 加密；仅用于直连 ${selectedProvider.displayName} 接口。",
                    kind = CouiTextKind.ItemSummary,
                )
            }
        }
    }

    if (modelEditorVisible) {
        GlassGroup(title = "${selectedProvider.displayName} 模型名称") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CouiTextField(
                    value = modelInput,
                    onValueChange = { value ->
                        if (value.length <= AiModelStore.MAX_MODEL_LENGTH) modelInput = value
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading,
                    minLines = 1,
                    maxLines = 2,
                    dark = CouiTheme.isDark,
                    placeholder = selectedProvider.defaultModel,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = ::saveModel,
                        enabled = modelInput.isNotBlank() && !isLoading,
                        style = CouiButtonStyle.Primary,
                    ) {
                        Text(text = "保存模型", kind = CouiTextKind.Button, textAlign = TextAlign.Center)
                    }
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            tick()
                            modelInput = selectedProvider.defaultModel
                        },
                        enabled = !isLoading,
                        style = CouiButtonStyle.Secondary,
                    ) {
                        Text(text = "恢复默认", kind = CouiTextKind.Button, textAlign = TextAlign.Center)
                    }
                }
                Text(
                    text = "填写 ${selectedProvider.displayName} 支持的模型 ID；具体名称以服务商官方文档为准。",
                    kind = CouiTextKind.ItemSummary,
                )
            }
        }
    }

    GlassGroup(title = "输入") {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CouiTextField(
                value = prompt,
                onValueChange = { value ->
                    if (value.length <= AiChatClient.MAX_INPUT_CHARS) prompt = value
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading,
                minLines = 4,
                maxLines = 10,
                dark = CouiTheme.isDark,
                placeholder = "输入问题，或粘贴需要检测的脚本…",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = { submit(false) },
                    enabled = !isLoading && prompt.isNotBlank(),
                    style = CouiButtonStyle.Primary,
                ) {
                    Text(
                        text = if (isLoading) "请求中…" else "发送",
                        kind = CouiTextKind.Button,
                        textAlign = TextAlign.Center,
                    )
                }
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = { submit(true) },
                    enabled = !isLoading && prompt.isNotBlank(),
                    style = CouiButtonStyle.Secondary,
                ) {
                    Text(text = "检测脚本", kind = CouiTextKind.Button, textAlign = TextAlign.Center)
                }
            }
            if (!keyConfigured) {
                Text(
                    text = "应用信息可直接提问，本地信息库会优先回答；开放问答与规则未覆盖的脚本分析需要先配置 ${selectedProvider.displayName} API 密钥。",
                    kind = CouiTextKind.ItemSummary,
                )
            }
        }
    }

    GlassGroup(title = "AI 回复") {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val displayText = when {
                isLoading -> "正在处理…"
                error.isNotBlank() -> error
                result.isNotBlank() -> result
                else -> "发送问题后会在这里显示回复；应用信息优先由本地信息库回答，脚本检测优先使用本地高危规则。"
            }
            Text(text = displayText, kind = CouiTextKind.ItemSummary)
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    tick()
                    prompt = ""
                    result = ""
                    error = ""
                },
                enabled = !isLoading && (prompt.isNotBlank() || result.isNotBlank() || error.isNotBlank()),
                style = CouiButtonStyle.Secondary,
            ) {
                Text(text = "删除聊天记录", kind = CouiTextKind.Button, textAlign = TextAlign.Center)
            }
        }
    }

    SingleChoiceDialog(
        visible = providerDialogVisible,
        title = "选择服务商",
        items = providerOptions,
        selectedValue = selectedProvider.name,
        onItemSelected = { value ->
            tick()
            providerName = AiProvider.entries.firstOrNull { it.name == value }?.name ?: AiProvider.DEEPSEEK.name
            providerDialogVisible = false
        },
        onDismissRequest = { providerDialogVisible = false },
        themeTint = Color.Transparent,
    )
}

@Composable
private fun RootPage(controller: DeviceMonitorController) {
    val tick = rememberTickHaptic()
    GlassGroup {
        if (controller.rootGranted) {
            Box(Modifier.fillMaxWidth().padding(12.dp)) {
                MiuixTheme {
                    KsuStatusCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp),
                        colors = KsuCardDefaults.defaultColors(color = Color(0xFFDFFAE4)),
                        onClick = {},
                        showIndication = true,
                        pressFeedbackType = PressFeedbackType.Tilt,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                        ) {
                            KsuCardText(
                                text = "工作中",
                                fontSize = 22.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                color = Color(0xFF176B35),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .offset(18.dp, 22.dp),
                                contentAlignment = androidx.compose.ui.Alignment.BottomEnd,
                            ) {
                                KsuIcon(
                                    modifier = Modifier.size(88.dp),
                                    imageVector = CouiIcons.Filled.ShieldCheck,
                                    tint = Color(0xFF36D167),
                                    contentDescription = null,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                Button(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    onClick = {
                        tick()
                        controller.requestRootAuthorization()
                    },
                    enabled = !controller.isCheckingRoot,
                    style = CouiButtonStyle.Primary,
                ) {
                    Text(
                        text = if (controller.isCheckingRoot) "检测中…" else "授权",
                        kind = CouiTextKind.Button,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    Group(title = "设备信息") {
        StatusItem("设备型号", Build.MODEL.orEmpty().ifBlank { "系统未提供" })
        StatusItem("系统版本", Build.DISPLAY.orEmpty().ifBlank { Build.VERSION.RELEASE.orEmpty().ifBlank { "系统未提供" } })
        StatusItem("Android 版本", Build.VERSION.RELEASE.orEmpty().ifBlank { "系统未提供" })
        StatusItem("安卓安全补丁", Build.VERSION.SECURITY_PATCH.orEmpty().ifBlank { "系统未提供" })
        StatusItem("管理器版本", controller.rootKsuVersion)
    }
}

@Composable
private fun SystemWebsitesPage(onOpenOfficial: (String) -> Unit) {
    val websites = listOf(
        Triple("OPPO", "ColorOS 官方网站", "https://www.coloros.com/"),
        Triple("HUAWEI", "HarmonyOS 官方网站", "https://www.harmonyos.com/"),
        Triple("vivo", "OriginOS 官方网站", "https://www.vivo.com.cn/originos/"),
        Triple("Xiaomi", "Xiaomi HyperOS 官方网站", "https://os1.hyperos.mi.com/"),
        Triple("HONOR", "MagicOS 官方网站", "https://www.honor.com/cn/magic-os/"),
        Triple("Apple", "iOS 官方网站", "https://www.apple.com.cn/ios/"),
    )
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = CouiPageDefaults.horizontalMargin).padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        websites.forEach { (brand, summary, url) ->
            Column(Modifier.fillMaxWidth().couiGlassPanel(shape = CouiPageDefaults.shape)) {
                Item(
                    onClick = { onOpenOfficial(url) },
                    summary = { Text(text = summary, kind = CouiTextKind.ItemSummary) },
                    trailing = { GlassChevron() },
                ) {
                    Text(text = brand, kind = CouiTextKind.ItemTitle)
                }
            }
        }
    }
}

@Composable
private fun SettingsPage(
    onOpenNotificationSettings: () -> Unit,
    onOpenSourceInfo: () -> Unit,
    onOpenAppVersion: () -> Unit,
    onCheckUpdate: () -> Unit,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
) {
    var themeDialogVisible by rememberSaveable { mutableStateOf(false) }
    val tick = rememberTickHaptic()
    val themeOptions = remember {
        listOf(
            CouiSingleChoiceItem(value = "system", text = "跟随系统"),
            CouiSingleChoiceItem(value = "light", text = "浅色模式"),
            CouiSingleChoiceItem(value = "dark", text = "深色模式"),
        )
    }
    val context = LocalContext.current
    val appVersion = remember(context) { AppUpdateRepository.currentVersionName(context) }
    val updateState = AppUpdateSession.state
    var updatePackageDialogVisible by rememberSaveable { mutableStateOf(false) }
    var updatePackageRefresh by remember { mutableIntStateOf(0) }
    val cachedUpdatePackage = remember(context, updateState, updatePackageRefresh) {
        AppUpdateRepository.cachedUpdatePackage(context)
    }
    val packageBackdrop = rememberCouiWindowBackdrop()
    val packageDark = CouiTheme.isDark
    val packageMaterial = if (CouiDialogDefaults.isMaterialSupported() && packageBackdrop != null) {
        CouiDialogDefaults.material(packageDark)
    } else {
        null
    }

    Group {
        Item(
            onClick = {
                tick()
                onCheckUpdate()
            },
            icon = { PageItemIcon(CouiIcons.Filled.AppUpdate, PageIconBlue) },
            iconSize = 26.dp,
            summary = { Text(text = "当前版本 $appVersion", kind = CouiTextKind.ItemSummary) },
            trailing = {
                Text(
                    text = if (updateState is AppUpdateState.Checking) "检查中…" else "检查更新",
                    kind = CouiTextKind.ItemSummary,
                )
            },
        ) {
            Text(text = "版本更新", kind = CouiTextKind.ItemTitle)
        }
        cachedUpdatePackage?.let { cached ->
            Item(
                onClick = {
                    tick()
                    updatePackageDialogVisible = true
                },
                icon = { PageItemIcon(CouiIcons.Filled.CloudData, PageIconGreen) },
                iconSize = 26.dp,
                summary = {
                    Text(
                        text = "已下载 ${formatApkSize(cached.size)}，占用应用缓存",
                        kind = CouiTextKind.ItemSummary,
                    )
                },
                trailing = {
                    Text(text = "管理", kind = CouiTextKind.ItemSummary)
                },
            ) {
                Text(text = "安装包管理", kind = CouiTextKind.ItemTitle)
            }
        }
    }

    if (updatePackageDialogVisible && cachedUpdatePackage != null) {
        Dialog(
            visible = true,
            onDismissRequest = { updatePackageDialogVisible = false },
            dark = packageDark,
            title = "安装包管理",
            message = "已下载的安装包会保留在应用缓存中。\n可选择重新下载，或直接删除当前安装包。",
            confirmAction = CouiDialogAction(
                text = "重新下载",
                onClick = {
                    tick()
                    updatePackageDialogVisible = false
                    AppUpdateSession.redownload(context)
                },
            ),
            dismissAction = CouiDialogAction(
                text = "删除安装包",
                onClick = {
                    tick()
                    updatePackageDialogVisible = false
                    AppUpdateRepository.deleteCachedUpdatePackages(context)
                    updatePackageRefresh++
                },
            ),
            material = packageMaterial,
            backdrop = packageBackdrop,
            themeTint = Color.Transparent,
        )
    }

    Group {
        Item(
            onClick = onOpenSourceInfo,
            icon = { PageItemIcon(CouiIcons.Filled.BookOpen, PageIconOrange) },
            iconSize = 26.dp,
            trailing = { GlassChevron() },
        ) {
            Text(text = "开源组件引用", kind = CouiTextKind.ItemTitle)
        }
    }

    Group(title = "安卓授权管理") {
        Item(
            onClick = { tick(); onOpenNotificationSettings() },
            icon = { PageItemIcon(CouiIcons.Filled.Bell, PageIconBlue) },
            iconSize = 26.dp,
            summary = { Text(text = "管理通知开关和通知类别", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "通知权限设置", kind = CouiTextKind.ItemTitle)
        }
        Item(
            onClick = {
                tick()
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                )
                runCatching { context.startActivity(intent) }.onFailure {
                    runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
                }
            },
            icon = { PageItemIcon(CouiIcons.Filled.ShieldCheck, PageIconBlue) },
            iconSize = 26.dp,
            summary = { Text(text = "允许安装来自当前应用来源的应用", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "安装未知来源权限", kind = CouiTextKind.ItemTitle)
        }
    }

    Group {
        Item(
            onClick = { tick(); themeDialogVisible = true },
            icon = { PageItemIcon(CouiIcons.Filled.DarkLight, PageIconPurple) },
            iconSize = 26.dp,
            trailing = {
                Text(
                    text = when (themeMode) {
                        "light" -> "浅色模式"
                        "dark" -> "深色模式"
                        else -> "跟随系统"
                    },
                    kind = CouiTextKind.ItemSummary,
                )
            },
        ) {
            Text(text = "主题模式", kind = CouiTextKind.ItemTitle)
        }
    }
    SingleChoiceDialog(
        visible = themeDialogVisible,
        title = "选择外观",
        items = themeOptions,
        selectedValue = themeMode,
        onItemSelected = { mode ->
            tick()
            onThemeModeChange(mode)
            themeDialogVisible = false
        },
        onDismissRequest = { themeDialogVisible = false },
        themeTint = Color.Transparent,
    )

    Group {
        Item(
            onClick = { tick(); onOpenAppVersion() },
            icon = { PageItemIcon(CouiIcons.Filled.Info, PageIconBlue) },
            iconSize = 26.dp,
            trailing = { GlassChevron() },
        ) {
            Text(text = "关于应用", kind = CouiTextKind.ItemTitle)
        }
    }
}

@Composable
private fun AboutAppPage(
    onOpenAuthor: () -> Unit,
    onOpenRepository: () -> Unit,
    onOpenTelegram: () -> Unit,
) {
    val context = LocalContext.current
    val tick = rememberTickHaptic()
    val appVersion = remember(context) { AppUpdateRepository.currentVersionName(context) }

    Box(
        modifier = Modifier.fillMaxWidth().padding(top = 44.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(144.dp).couiGlassPanel(shape = CouiShape(72.dp, 3f)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier.size(104.dp).clip(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_pocketbench),
                    contentDescription = "PocketBench 图标",
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
    Spacer(Modifier.height(20.dp))
    Text(
        text = "版本 $appVersion",
        kind = CouiTextKind.ItemTitle,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(28.dp))
    GlassCard {
        Item(
            onClick = { tick(); onOpenAuthor() },
            trailing = { GlassChevron() },
        ) {
            Text(text = "查看作者的酷安主页", kind = CouiTextKind.ItemTitle)
        }
        Item(
            onClick = { tick(); onOpenRepository() },
            trailing = { GlassChevron() },
        ) {
            Text(text = "查看我们的GitHub源码", kind = CouiTextKind.ItemTitle)
        }
        Item(
            onClick = { tick(); onOpenTelegram() },
            trailing = { GlassChevron() },
        ) {
            Text(text = "加入我们的Telegram频道", kind = CouiTextKind.ItemTitle)
        }
    }
}

private fun updateDialogMessage(info: AppUpdateInfo): String = buildString {
    append(info.changelog.trim())
    append("\n\n安装包：")
    append(formatApkSize(info.apkSize))
}

private fun formatApkSize(bytes: Long): String {
    val kb = 1024.0
    val mb = kb * 1024.0
    return when {
        bytes >= mb -> String.format("%.1f MB", bytes / mb)
        bytes >= kb -> String.format("%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}


private val ReferencedCouiComponents = listOf(
    "COUI · Scaffold",
    "COUI · TopAppBar",
    "COUI · TopAppBarButtonGroup",
    "COUI · TopAppBarButton",
    "COUI · TopAppBarSearch",
    "COUI · TopAppBarSearchButton",
    "COUI · NavigationBar",
    "COUI · CouiNavigationItem",
    "COUI · CouiNavigationBarAction",
    "COUI · CouiNavigationBarDefaults",
    "COUI · Item",
    "COUI · Footer",
    "COUI · Text",
    "COUI · CouiTextKind",
    "COUI · Icon",
    "COUI · CouiIcons",
    "COUI · Button",
    "COUI · CouiButtonStyle",
    "COUI · TextField",
    "COUI · Switch",
    "COUI · Checkbox",
    "COUI · Dialog",
    "COUI · CouiDialogAction",
    "COUI · CouiDialogDefaults",
    "COUI · CouiDialogMaterial",
    "COUI · CouiDialogActionStyle",
    "COUI · InputDialog",
    "COUI · LoadingDialog",
    "COUI · SingleChoiceDialog",
    "COUI · CouiSingleChoiceItem",
    "COUI · couiGlassPanel",
    "COUI · CouiFloatingRenderer",
    "COUI · CouiBackdrop",
    "COUI · couiBackdrop",
    "COUI · ProvideCouiBackdrop",
    "COUI · rememberCouiBackdrop",
    "COUI · ProvideCouiMenuBackdrop",
    "COUI · rememberCouiWindowBackdrop",
    "COUI · CouiShape",
    "COUI · CouiTheme",
    "COUI · CouiPageDefaults",
    "COUI · rememberCouiTopAppBarSearchState",
)

@Composable
private fun OpenSourcePage(
    onOpenCoui: () -> Unit,
    onOpenSplashReference: () -> Unit,
) {
    Group {
        Item(
            onClick = onOpenSplashReference,
            summary = {
                Text(
                    text = "ColorOS-SplashScreen-Evolution · GPL-3.0 · Nevkythera",
                    kind = CouiTextKind.ItemSummary,
                )
            },
        ) {
            Text(text = "ColorOS-SplashScreen", kind = CouiTextKind.ItemTitle)
        }
    }
    Group {
        Item(onClick = onOpenCoui) {
            Text(text = "COUI-Kit 官方仓库", kind = CouiTextKind.ItemTitle)
        }
    }
    val colors = CouiPageDefaults.themeColors()
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = CouiPageDefaults.categoryTopSpacing),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 8.dp).heightIn(min = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "引用组件",
                kind = CouiTextKind.GroupTitle,
                color = colors.summary,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Start,
            )
        }
    }
    ReferencedCouiComponents.forEach { component ->
        Group {
            Item {
                Text(text = component, kind = CouiTextKind.ItemTitle)
            }
        }
    }
}

@Composable
private fun OriginOsAdaptationPage(onOpenOfficial: () -> Unit) {
    RemoteAdaptationPage(section = "originos", title = "OriginOS 7 官方适配计划", onOpenOfficial = onOpenOfficial)
}

@Composable
private fun RemoteAdaptationPage(
    section: String,
    title: String,
    onOpenOfficial: () -> Unit,
) {
    val catalog = rememberCloudCatalog(AdaptationCatalogSpec)
    val config = catalog.payload?.parsed
    val updatedAt = config?.optString("updated_at").orEmpty()
    val configVersion = config?.optString("config_version").orEmpty()
    Group(title = title) {
        Item(
            onClick = catalog.refresh,
            trailing = { Text(text = if (catalog.loading) "更新中…" else "刷新", kind = CouiTextKind.ItemTitle) },
            summary = {
                Text(
                    text = when {
                        catalog.loading -> "正在同步云端适配目录"
                        catalog.error.isNotEmpty() && config != null -> "${catalog.error} · 当前版本 $configVersion"
                        catalog.error.isNotEmpty() -> "获取失败：${catalog.error}"
                        config == null -> "尚无可用数据"
                        else -> "配置版本 $configVersion · 更新于 ${formatUpdatedTime(updatedAt)}"
                    },
                    kind = CouiTextKind.ItemSummary
                )
            }
        ) { Text(text = "云端数据", kind = CouiTextKind.ItemTitle) }
    }

    if (config == null) {
        Group(title = "暂无可用数据") {
            Item {
                Text(
                    text = catalog.error.ifBlank {
                        "点击上方“刷新”重新读取；如果仍为空，请检查网络连接。"
                    },
                    kind = CouiTextKind.ItemSummary,
                )
            }
        }
        return
    }

    if (section == "coloros") {
        val versions = config.optJSONArray("coloros") ?: JSONArray()
        val sortedVersions = (0 until versions.length())
            .mapNotNull { versions.optJSONObject(it) }
            .sortedByDescending { version ->
                Regex("\\d+").find(version.optString("version"))?.value?.toIntOrNull() ?: 0
            }
        for (version in sortedVersions) {
            val versionName = version.optString("version")
            val region = version.optString("region")
            Group(title = versionName, footer = region) {
                val schedule = version.optJSONArray("schedule") ?: JSONArray()
                for (batchIndex in 0 until schedule.length()) {
                    val batch = schedule.optJSONObject(batchIndex) ?: continue
                    val models = batch.optJSONArray("models") ?: JSONArray()
                    val names = (0 until models.length()).mapNotNull { models.optString(it).takeIf(String::isNotBlank) }
                    Group(title = batch.optString("period")) {
                        names.forEach { model ->
                            Item { Text(text = model, kind = CouiTextKind.ItemSummary) }
                        }
                    }
                }
                val actual = version.optJSONArray("actual") ?: JSONArray()
                if (actual.length() > 0) {
                    Group(title = "实际已开启推送") {
                        for (actualIndex in 0 until actual.length()) {
                            val batch = actual.optJSONObject(actualIndex) ?: continue
                            val models = batch.optJSONArray("models") ?: JSONArray()
                            Group(title = batch.optString("period")) {
                                for (modelIndex in 0 until models.length()) {
                                    val model = models.optString(modelIndex)
                                    if (model.isNotBlank()) Item { Text(text = model, kind = CouiTextKind.ItemSummary) }
                                }
                            }
                        }
                    }
                }
                val notes = version.optJSONArray("notes") ?: JSONArray()
                for (noteIndex in 0 until notes.length()) {
                    Item { Text(text = notes.optString(noteIndex), kind = CouiTextKind.ItemSummary) }
                }
            }
        }
    } else if (section == "originos") {
        val originos = config.optJSONObject("originos") ?: JSONObject()
        val schedule = originos.optJSONArray("schedule") ?: JSONArray()
        Group(title = originos.optString("version"), footer = originos.optString("region")) {
            for (periodIndex in 0 until schedule.length()) {
                val period = schedule.optJSONObject(periodIndex) ?: continue
                Group(title = period.optString("period")) {
                    val brands = period.optJSONArray("brands") ?: JSONArray()
                    for (brandIndex in 0 until brands.length()) {
                        val brand = brands.optJSONObject(brandIndex) ?: continue
                        Group(title = brand.optString("name")) {
                            val models = brand.optJSONArray("models") ?: JSONArray()
                            for (modelIndex in 0 until models.length()) {
                                val model = models.optString(modelIndex)
                                if (model.isNotBlank()) Item { Text(text = model, kind = CouiTextKind.ItemSummary) }
                            }
                        }
                    }
                }
            }
        }
        val notes = originos.optJSONArray("notes") ?: JSONArray()
        for (noteIndex in 0 until notes.length()) {
            Item { Text(text = notes.optString(noteIndex), kind = CouiTextKind.ItemSummary) }
        }
    } else if (section == "xiaomi" || section == "honor") {
        val vendor = config.optJSONObject(section) ?: JSONObject()
        Group(title = vendor.optString("version"), footer = vendor.optString("region")) {
            val schedule = vendor.optJSONArray("schedule") ?: JSONArray()
            for (index in 0 until schedule.length()) {
                val entry = schedule.optJSONObject(index) ?: continue
                Group(title = entry.optString("period")) {
                    val category = entry.optString("category")
                    if (category.isNotBlank()) Item { Text(text = category, kind = CouiTextKind.ItemTitle) }
                    val models = entry.optJSONArray("models") ?: JSONArray()
                    for (modelIndex in 0 until models.length()) {
                        val model = models.optString(modelIndex)
                        if (model.isNotBlank()) Item { Text(text = model, kind = CouiTextKind.ItemSummary) }
                    }
                }
            }
        }
        val notes = vendor.optJSONArray("notes") ?: JSONArray()
        for (index in 0 until notes.length()) Item { Text(text = notes.optString(index), kind = CouiTextKind.ItemSummary) }
    } else if (section == "apple") {
        val apple = config.optJSONObject("apple") ?: JSONObject()
        Group(title = apple.optString("version"), footer = apple.optString("region")) {
            val categories = apple.optJSONArray("categories") ?: JSONArray()
            for (index in 0 until categories.length()) {
                val category = categories.optJSONObject(index) ?: continue
                Group(title = category.optString("name")) {
                    val models = category.optJSONArray("models") ?: JSONArray()
                    for (modelIndex in 0 until models.length()) {
                        val model = models.optString(modelIndex)
                        if (model.isNotBlank()) Item { Text(text = model, kind = CouiTextKind.ItemSummary) }
                    }
                }
            }
        }
        val notes = apple.optJSONArray("notes") ?: JSONArray()
        for (index in 0 until notes.length()) Item { Text(text = notes.optString(index), kind = CouiTextKind.ItemSummary) }
    } else {
        val harmony = config.optJSONObject("harmony") ?: JSONObject()
        Group(title = "HarmonyOS 官方时间信息", footer = harmony.optString("region")) {
            val timeline = harmony.optJSONArray("timeline") ?: JSONArray()
            for (index in 0 until timeline.length()) {
                val entry = timeline.optJSONObject(index) ?: continue
                Item(summary = { Text(text = entry.optString("status"), kind = CouiTextKind.ItemSummary) }) {
                    Text(text = "${entry.optString("period")} · ${entry.optString("version")}", kind = CouiTextKind.ItemTitle)
                }
            }
        }
        val versions = harmony.optJSONArray("versions") ?: JSONArray()
        for (versionIndex in 0 until versions.length()) {
            val version = versions.optJSONObject(versionIndex) ?: continue
            Group(title = version.optString("version"), footer = version.optString("source")) {
                val categories = version.optJSONArray("categories") ?: JSONArray()
                for (categoryIndex in 0 until categories.length()) {
                    val category = categories.optJSONObject(categoryIndex) ?: continue
                    val models = category.optJSONArray("models") ?: JSONArray()
                    val names = (0 until models.length()).mapNotNull { models.optString(it).takeIf(String::isNotBlank) }
                    Group(title = category.optString("name")) {
                        names.forEach { model ->
                            Item { Text(text = model, kind = CouiTextKind.ItemSummary) }
                        }
                    }
                }
                val notes = version.optJSONArray("notes") ?: JSONArray()
                for (noteIndex in 0 until notes.length()) {
                    Item { Text(text = notes.optString(noteIndex), kind = CouiTextKind.ItemSummary) }
                }
            }
        }
    }

    Group(title = "官方原始资料") {
        Item(onClick = onOpenOfficial, summary = { Text(text = "打开厂商官方页面核对名单和最新推送安排", kind = CouiTextKind.ItemSummary) }) {
            Text(text = "查看官方升级信息", kind = CouiTextKind.ItemTitle)
        }
    }
}

private data class AdaptationMatch(
    val sectionTitle: String,
    val version: String,
    val region: String,
    val period: String,
    val status: String,
    val route: String,
)

private fun normalizeModelName(value: String): String =
    value.lowercase().filter { it.isLetterOrDigit() }

private fun modelNameVariants(value: String): List<String> {
    if (value.isBlank()) return emptyList()
    val variants = linkedSetOf<String>()
    fun add(candidate: String) {
        val trimmed = candidate.trim()
        if (trimmed.isNotBlank()) variants += trimmed
    }
    add(value)
    for (prefix in listOf("OPPO", "vivo", "Xiaomi", "荣耀", "HUAWEI", "Apple")) {
        add(value.removePrefix(prefix).trim())
    }
    add(value.replace(" 5G", "").trim())
    add(value.substringBefore("（").substringBefore("(").trim())
    return variants.toList()
}

private fun modelMatches(
    candidate: String,
    productName: String,
    deviceModel: String,
): Boolean {
    val normalizedCandidate = normalizeModelName(candidate)
    if (normalizedCandidate.isBlank()) return false
    if (normalizeModelName(deviceModel) == normalizedCandidate) return true
    return modelNameVariants(productName).any { normalizeModelName(it) == normalizedCandidate }
}

private fun findBatchMatch(
    batches: JSONArray?,
    productName: String,
    deviceModel: String,
): Pair<String, String>? {
    if (batches == null) return null
    for (index in 0 until batches.length()) {
        val batch = batches.optJSONObject(index) ?: continue
        val models = batch.optJSONArray("models") ?: continue
        for (modelIndex in 0 until models.length()) {
            val model = models.optString(modelIndex)
            if (modelMatches(model, productName, deviceModel)) {
                return batch.optString("period") to model
            }
        }
    }
    return null
}

private fun adaptationSectionForVendor(vendor: String): String = when (vendor) {
    "oppo", "oneplus", "realme" -> "coloros"
    "huawei" -> "harmony"
    "honor" -> "honor"
    "xiaomi", "redmi" -> "xiaomi"
    "vivo", "iqoo" -> "originos"
    "apple" -> "apple"
    else -> ""
}

private fun vendorForManufacturer(manufacturer: String): String {
    val value = manufacturer.lowercase()
    return when {
        value.contains("oneplus") || value.contains("一加") -> "oneplus"
        value.contains("realme") || value.contains("真我") -> "realme"
        value.contains("oppo") -> "oppo"
        value.contains("huawei") || value.contains("华为") -> "huawei"
        value.contains("honor") || value.contains("荣耀") -> "honor"
        value.contains("redmi") || value.contains("红米") -> "redmi"
        value.contains("xiaomi") || value.contains("小米") -> "xiaomi"
        value.contains("iqoo") -> "iqoo"
        value.contains("vivo") -> "vivo"
        value.contains("apple") || value.contains("iphone") -> "apple"
        else -> ""
    }
}

private fun adaptationMatches(
    config: JSONObject,
    vendor: String,
    productName: String,
    deviceModel: String,
): List<AdaptationMatch> {
    val section = adaptationSectionForVendor(vendor)
    if (section.isBlank()) return emptyList()

    return when (section) {
        "coloros" -> {
            val versions = config.optJSONArray("coloros") ?: JSONArray()
            (0 until versions.length()).mapNotNull { index ->
                val version = versions.optJSONObject(index) ?: return@mapNotNull null
                val versionName = version.optString("version")
                val region = version.optString("region")
                val actual = findBatchMatch(version.optJSONArray("actual"), productName, deviceModel)
                val scheduled = findBatchMatch(version.optJSONArray("schedule"), productName, deviceModel)
                val matched = actual ?: scheduled
                AdaptationMatch(
                    sectionTitle = "ColorOS",
                    version = versionName,
                    region = region,
                    period = matched?.first ?: "公开名单未列出该机型",
                    status = when {
                        actual != null -> "已推送"
                        scheduled != null -> "计划"
                        else -> "未列入"
                    },
                    route = "adaptation_coloros",
                )
            }
        }
        "harmony" -> {
            val harmony = config.optJSONObject("harmony") ?: JSONObject()
            val versions = harmony.optJSONArray("versions") ?: JSONArray()
            (0 until versions.length()).mapNotNull { index ->
                val version = versions.optJSONObject(index) ?: return@mapNotNull null
                var period: String? = null
                val categories = version.optJSONArray("categories") ?: JSONArray()
                for (categoryIndex in 0 until categories.length()) {
                    val category = categories.optJSONObject(categoryIndex) ?: continue
                    if (findBatchMatch(JSONArray().put(JSONObject().put("period", category.optString("name")).put("models", category.optJSONArray("models"))), productName, deviceModel) != null) {
                        period = category.optString("name")
                        break
                    }
                }
                AdaptationMatch(
                    sectionTitle = "HarmonyOS",
                    version = version.optString("version"),
                    region = harmony.optString("region"),
                    period = period ?: "公开支持名单未列出该机型",
                    status = if (period != null) "支持" else "未列入",
                    route = "adaptation_harmony",
                )
            }
        }
        "originos" -> {
            val originos = config.optJSONObject("originos") ?: JSONObject()
            var period: String? = null
            val schedule = originos.optJSONArray("schedule") ?: JSONArray()
            for (periodIndex in 0 until schedule.length()) {
                val entry = schedule.optJSONObject(periodIndex) ?: continue
                val brands = entry.optJSONArray("brands") ?: JSONArray()
                for (brandIndex in 0 until brands.length()) {
                    val brand = brands.optJSONObject(brandIndex) ?: continue
                    val models = brand.optJSONArray("models") ?: continue
                    for (modelIndex in 0 until models.length()) {
                        val model = models.optString(modelIndex)
                        if (modelMatches(model, productName, deviceModel)) {
                            period = entry.optString("period")
                            break
                        }
                    }
                    if (period != null) break
                }
                if (period != null) break
            }
            listOf(
                AdaptationMatch(
                    sectionTitle = "OriginOS",
                    version = originos.optString("version").ifBlank { "OriginOS 7" },
                    region = originos.optString("region"),
                    period = period ?: "公开升级名单未列出该机型",
                    status = if (period != null) "计划" else "未列入",
                    route = "adaptation_originos",
                ),
            )
        }
        "xiaomi", "honor" -> {
            val vendorData = config.optJSONObject(section) ?: JSONObject()
            var period: String? = null
            val schedule = vendorData.optJSONArray("schedule") ?: JSONArray()
            for (index in 0 until schedule.length()) {
                val entry = schedule.optJSONObject(index) ?: continue
                val models = entry.optJSONArray("models") ?: continue
                for (modelIndex in 0 until models.length()) {
                    val model = models.optString(modelIndex)
                    if (modelMatches(model, productName, deviceModel)) {
                        period = entry.optString("period")
                        break
                    }
                }
                if (period != null) break
            }
            listOf(
                AdaptationMatch(
                    sectionTitle = if (section == "xiaomi") "Xiaomi HyperOS" else "MagicOS",
                    version = vendorData.optString("version"),
                    region = vendorData.optString("region"),
                    period = period ?: "公开名单未列出该机型",
                    status = if (period != null) if (section == "xiaomi") "Beta 计划" else "计划" else "未列入",
                    route = "adaptation_$section",
                ),
            )
        }
        "apple" -> {
            val apple = config.optJSONObject("apple") ?: JSONObject()
            var period: String? = null
            val categories = apple.optJSONArray("categories") ?: JSONArray()
            for (index in 0 until categories.length()) {
                val category = categories.optJSONObject(index) ?: continue
                val models = category.optJSONArray("models") ?: continue
                for (modelIndex in 0 until models.length()) {
                    val model = models.optString(modelIndex)
                    if (modelMatches(model, productName, deviceModel)) {
                        period = category.optString("name")
                        break
                    }
                }
                if (period != null) break
            }
            listOf(
                AdaptationMatch(
                    sectionTitle = "iOS",
                    version = apple.optString("version"),
                    region = apple.optString("region"),
                    period = period ?: "兼容名单未列出该机型",
                    status = if (period != null) "兼容" else "未列入",
                    route = "adaptation_apple",
                ),
            )
        }
        else -> emptyList()
    }
}

@Composable
private fun MyAdaptationPage(
    onOpenSystem: (String) -> Unit,
    onOpenDeviceCatalog: () -> Unit,
) {
    val tick = rememberTickHaptic()
    val deviceState = rememberCloudCatalog(DeviceCatalogSpec)
    val adaptationState = rememberCloudCatalog(AdaptationCatalogSpec)
    val products = deviceState.payload?.parsed?.optJSONArray("products") ?: JSONArray()
    val allProducts = (0 until products.length()).mapNotNull { products.optJSONObject(it) }
    val product = allProducts.firstOrNull { it.optString("model").equals(Build.MODEL, ignoreCase = true) }
        ?: allProducts.firstOrNull { normalizeModelName(it.optString("name")) == normalizeModelName(Build.MODEL) }
    val productName = product?.optString("name").orEmpty()
    val vendor = product?.optString("vendor").orEmpty().ifBlank { vendorForManufacturer(Build.MANUFACTURER) }
    val config = adaptationState.payload?.parsed
    val matches: List<AdaptationMatch> = if (config != null) {
        adaptationMatches(config, vendor, productName, Build.MODEL)
    } else {
        emptyList()
    }

    Group(
        title = "本机信息",
        footer = when {
            adaptationState.loading -> "正在读取适配目录…"
            adaptationState.error.isNotBlank() -> adaptationState.error
            product == null -> "机型目录未收录当前入网型号，仍会按厂商尝试匹配名单。"
            else -> "已匹配机型目录：${product.optString("name")}"
        },
    ) {
        Item(
            icon = { PageItemIcon(CouiIcons.Filled.Phone, PageIconBlue) },
            iconSize = 26.dp,
            summary = { Text(text = listOf(Build.MANUFACTURER, Build.MODEL).filter { it.isNotBlank() }.joinToString(" "), kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "当前设备", kind = CouiTextKind.ItemTitle)
        }
        Item(
            icon = { PageItemIcon(CouiIcons.Filled.Info, PageIconGreen) },
            iconSize = 26.dp,
            summary = { Text(text = "Android ${Build.VERSION.RELEASE} · ${Build.VERSION.SDK_INT}", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "系统版本", kind = CouiTextKind.ItemTitle)
        }
    }

    if (config == null) {
        Group(title = "适配结果", footer = adaptationState.error.ifBlank { "正在读取云端适配目录。" }) {
            Item { Text(text = "暂时没有可用的适配数据，稍后点刷新或进入完整名单查看。", kind = CouiTextKind.ItemSummary) }
        }
    } else if (matches.isEmpty()) {
        Group(title = "适配结果", footer = "当前厂商没有对应的适配名单，或机型目录尚未覆盖该品牌。") {
            Item { Text(text = "未找到该厂商的公开适配名单。", kind = CouiTextKind.ItemSummary) }
        }
    } else {
        Group(title = "适配结果") {
            matches.forEach { match ->
                Item(
                    onClick = { tick(); onOpenSystem(match.route) },
                    summary = { Text(text = match.period, kind = CouiTextKind.ItemSummary) },
                    trailing = { Text(text = match.status, kind = CouiTextKind.ItemSummary) },
                ) {
                    Text(text = "${match.sectionTitle} ${match.version}", kind = CouiTextKind.ItemTitle)
                }
            }
        }
    }

    Group(title = "操作") {
        Item(
            onClick = { tick(); onOpenSystem("adaptationHub") },
            icon = { PageItemIcon(CouiIcons.Filled.AppUpdate, PageIconPurple) },
            iconSize = 26.dp,
            summary = { Text(text = "查看各厂商完整升级名单", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "完整适配名单", kind = CouiTextKind.ItemTitle)
        }
        Item(
            onClick = { tick(); onOpenDeviceCatalog() },
            icon = { PageItemIcon(CouiIcons.Filled.Grid, PageIconGreen) },
            iconSize = 26.dp,
            summary = { Text(text = "如果自动匹配不准，可以按厂商、系列、入网型号查找", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "手动选择机型", kind = CouiTextKind.ItemTitle)
        }
    }
}

@Composable
private fun ColorOsAdaptationPage(onOpenOfficial: () -> Unit) {
    RemoteAdaptationPage(section = "coloros", title = "ColorOS 官方适配计划", onOpenOfficial = onOpenOfficial)
}

@Composable
private fun HarmonyAdaptationPage(onOpenOfficial: () -> Unit) {
    RemoteAdaptationPage(section = "harmony", title = "HarmonyOS 官方适配计划", onOpenOfficial = onOpenOfficial)
}

@Composable
private fun StatusItem(label: String, value: String) {
    Item(
        trailing = { Text(text = value, kind = CouiTextKind.ItemSummary) },
    ) {
        Text(text = label, kind = CouiTextKind.ItemTitle)
    }
}

@Composable
private fun SettingsStatusItem(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
) {
    Item(
        icon = { PageItemIcon(icon, tint) },
        iconSize = 26.dp,
        trailing = { Text(text = value, kind = CouiTextKind.ItemSummary) },
    ) {
        Text(text = label, kind = CouiTextKind.ItemTitle)
    }
}

@Composable
private fun RootResourcesHomePage(
    onOpenCategory: (String) -> Unit,
) {
    RootCatalogData { data ->
        val categories = data.optJSONArray("categories") ?: JSONArray()
        val orderedIds = listOf("1", "2", "3", "5", "40") + (6..15).map { it.toString() }
        val entries = (0 until categories.length())
            .mapNotNull { index ->
                categories.optJSONObject(index)?.let { category ->
                    val id = category.optString("id").trim()
                    if (id !in orderedIds) return@let null
                    val title = when (id) {
                        "1" -> "ROOT 管理器"
                        "2" -> "KSU 模块"
                        "3" -> "LSPosed 模块"
                        "5" -> "临时 ROOT 提权工具"
                        "40" -> "使用须知"
                        else -> "待添加资源 ${id.toInt() - 5}"
                    }
                    id to title
                }
            }
            .sortedBy { (id, _) -> orderedIds.indexOf(id) }

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = CouiPageDefaults.horizontalMargin),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            entries.forEach { (id, title) ->
                val (icon, tint) = when (id) {
                    "1" -> CouiIcons.Filled.ShieldCheck to PageIconBlue
                    "2" -> CouiIcons.Filled.GridSliders to PageIconGreen
                    "3" -> CouiIcons.Filled.WandSpark to PageIconPurple
                    "5" -> CouiIcons.Filled.ShieldFlash to PageIconOrange
                    "40" -> CouiIcons.Filled.BookOpen to PageIconBlue
                    else -> CouiIcons.Filled.AddCircle to PageIconGreen
                }
                Column(Modifier.fillMaxWidth().couiGlassPanel(shape = CouiPageDefaults.shape)) {
                    Item(
                        onClick = { onOpenCategory(id) },
                        icon = { PageItemIcon(icon, tint) },
                        iconSize = 26.dp,
                        trailing = { GlassChevron() },
                    ) {
                        Text(text = title, kind = CouiTextKind.ItemTitle)
                    }
                }
            }
            Text(
                text = rootUiText(data, "home_footer", "仅提供资源信息与来源索引；所有条目以作者发布页为准。"),
                kind = CouiTextKind.GroupFooter,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun RootCatalogData(content: @Composable (JSONObject) -> Unit) {
    val state = rememberCloudCatalog(RootCatalogSpec)
    val data = state.payload?.parsed ?: JSONObject()
    CatalogStatusGroup(
        title = "",
        action = rootUiText(data, "catalog_action", "刷新资源索引"),
        state = state,
    )
    content(data)
}

private fun rootUiText(data: JSONObject, key: String, fallback: String): String =
    data.optJSONObject("ui")?.optString(key)?.trim()?.takeIf { it.isNotBlank() } ?: fallback

private fun rootUiList(data: JSONObject, key: String, fallback: List<String>): List<String> {
    val array = data.optJSONObject("ui")?.optJSONArray(key) ?: return fallback
    val values = buildList {
        for (index in 0 until array.length()) {
            val value = array.optString(index).trim()
            if (value.isNotBlank()) add(value)
        }
    }
    return values.ifEmpty { fallback }
}

private fun rootUiLegacyFields(data: JSONObject): List<Pair<String, String>> {
    val fallback = listOf(
        "版本" to "version",
        "文件大小" to "size",
        "适用内核" to "kernel",
        "Android 版本" to "android",
        "SHA-256" to "sha256",
        "签名指纹" to "signature",
    )
    val array = data.optJSONObject("ui")?.optJSONArray("legacy_fields") ?: return fallback
    val fields = buildList {
        for (index in 0 until array.length()) {
            val field = array.optJSONObject(index) ?: continue
            val label = field.optString("label").trim()
            val key = field.optString("key").trim()
            if (label.isNotBlank() && key.isNotBlank()) add(label to key)
        }
    }
    return fields.ifEmpty { fallback }
}

private fun rootResourceSummary(item: JSONObject, data: JSONObject): String {
    val info = item.optJSONArray("info")
    if (info != null) {
        val preferred = rootUiList(
            data,
            "summary_fields",
            listOf("版本", "作者", "提供者", "适用系统", "适用内核"),
        )
        val values = buildList {
            for (label in preferred) {
                for (index in 0 until info.length()) {
                    val field = info.optJSONObject(index) ?: continue
                    if (field.optString("label") == label && field.optString("value").isNotBlank()) {
                        add("${field.optString("label")} ${field.optString("value")}")
                        break
                    }
                }
            }
        }
        if (values.isNotEmpty()) return values.joinToString(" · ")
    }
    val description = item.optString("description").replace('\n', ' ').trim()
    val fallback = rootUiText(data, "summary_fallback", "查看说明与官方入口")
    return description.take(72).let { if (description.length > 72) "$it…" else it }
        .ifBlank { fallback }
}

@Composable
private fun RootResourcesCategoryPage(
    categoryId: String,
    onOpenResource: (String) -> Unit,
) {
    val tick = rememberTickHaptic()
    RootCatalogData { data ->
        val categories = data.optJSONArray("categories") ?: JSONArray()
        val category = (0 until categories.length()).mapNotNull { categories.optJSONObject(it) }
            .firstOrNull { it.optString("id") == categoryId }
        val resources = data.optJSONArray("resources") ?: JSONArray()
        val entries = (0 until resources.length()).mapNotNull { resources.optJSONObject(it) }
            .filter { it.optString("category_id") == categoryId }
        val categoryFallback = rootUiText(data, "category_fallback_template", "分类 {id}")
            .replace("{id}", categoryId)
        val categoryTitle = category?.optString("name").orEmpty().ifBlank { categoryFallback }
        if (entries.isEmpty()) {
            Group(
                title = categoryTitle,
                footer = rootUiText(data, "empty_category_footer", "共 0 项索引记录"),
            ) {
                Item {
                    Text(
                        text = rootUiText(data, "empty_category_text", "该分类暂时没有资源条目。"),
                        kind = CouiTextKind.ItemSummary,
                    )
                }
            }
        } else {
            val footerTemplate = rootUiText(
                data,
                "category_footer_template",
                "共 {count} 项索引 · 仅提供说明与官方入口，不在应用内下载或执行模块。",
            )
            Group(
                title = categoryTitle,
                footer = footerTemplate.replace("{count}", entries.size.toString()),
            ) {
                entries.forEach { item ->
                    Item(
                        onClick = { tick(); onOpenResource(item.optString("id")) },
                        icon = { PageItemIcon(CouiIcons.Filled.CloudData, PageIconBlue) },
                        iconSize = 26.dp,
                        summary = { Text(text = rootResourceSummary(item, data), kind = CouiTextKind.ItemSummary) },
                    ) {
                        Text(
                            text = item.optString("name").ifBlank { rootUiText(data, "unnamed_resource_fallback", "未命名资源") },
                            kind = CouiTextKind.ItemTitle,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RootResourcesDetailPage(resourceId: String) {
    val uri = LocalUriHandler.current
    RootCatalogData { data ->
        val resources = data.optJSONArray("resources") ?: JSONArray()
        val item = (0 until resources.length()).mapNotNull { resources.optJSONObject(it) }
            .firstOrNull { it.optString("id") == resourceId }
        if (item == null) {
            Group(title = rootUiText(data, "detail_title", "资源详情")) {
                Item {
                    Text(
                        text = rootUiText(data, "missing_resource_text", "该条目不存在或已从云端目录移除。"),
                        kind = CouiTextKind.ItemSummary,
                    )
                }
            }
        } else {
            Group {
                Item {
                    Text(
                        text = item.optString("name").ifBlank {
                            rootUiText(data, "detail_name_fallback", "资源详情")
                        },
                        kind = CouiTextKind.ItemTitle,
                    )
                }
                val info = item.optJSONArray("info")
                if (info != null) {
                    for (index in 0 until info.length()) {
                        val field = info.optJSONObject(index) ?: continue
                        val label = field.optString("label")
                        val value = field.optString("value")
                        if (label.isNotBlank() && value.isNotBlank()) Item {
                            Text(text = "$label：$value", kind = CouiTextKind.ItemSummary)
                        }
                    }
                } else {
                    rootUiLegacyFields(data).forEach { (label, key) ->
                        val value = item.optString(key)
                        if (value.isNotBlank()) Item {
                            Text(text = "$label：$value", kind = CouiTextKind.ItemSummary)
                        }
                    }
                }
                val description = item.optString("description")
                if (description.isNotBlank()) Item { Text(text = description, kind = CouiTextKind.ItemSummary) }
            }

            val links = buildList {
                val releaseUrl = item.optString("official_url")
                if (releaseUrl.startsWith("https://")) {
                    add(rootUiText(data, "release_link_label", "作者 GitHub Release") to releaseUrl)
                }
                val cloudLinks = item.optJSONArray("links")
                if (cloudLinks != null) {
                    for (index in 0 until cloudLinks.length()) {
                        val link = cloudLinks.optJSONObject(index) ?: continue
                        val url = link.optString("url")
                        if (url.startsWith("https://")) {
                            add(
                                link.optString("label").removePrefix("打开").trim()
                                    .ifBlank { rootUiText(data, "default_link_label", "官方链接") } to url,
                            )
                        }
                    }
                }
                if (isEmpty()) {
                    val repositoryUrl = item.optString("github_url")
                    val telegramUrl = item.optString("telegram_url")
                    if (repositoryUrl.startsWith("https://")) {
                        add(rootUiText(data, "repository_link_label", "GitHub 仓库") to repositoryUrl)
                    }
                    if (telegramUrl.startsWith("https://")) {
                        add(rootUiText(data, "telegram_link_label", "Telegram 频道") to telegramUrl)
                    }
                }
            }.distinctBy { it.second }

            links.forEach { (label, url) ->
                Group {
                    Item(onClick = { uri.openUri(url) }) {
                        Text(
                            text = "${rootUiText(data, "link_prefix", "前往")}$label",
                            kind = CouiTextKind.ItemTitle,
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun RootResourcesNoticeDialog(
    visible: Boolean,
    dark: Boolean,
    material: CouiDialogMaterial?,
    backdrop: CouiBackdrop?,
    onAgree: () -> Unit,
    onDecline: () -> Unit,
    onSkip: () -> Unit,
) {
    val state = rememberCloudCatalog(RootCatalogSpec)
    val data = state.payload?.parsed ?: JSONObject()
    val notice = data.optJSONObject("notice")
    val enabled = notice?.optBoolean("enabled", true) ?: true
    if (!enabled) {
        LaunchedEffect(Unit) { onSkip() }
        return
    }
    val title = notice?.optString("title")?.trim().orEmpty().ifBlank { "资源专区使用须知" }
    val content = notice?.optString("content")?.trim().orEmpty().ifBlank {
        "使用前请阅读并确认相关说明；勾选“我已同意”后进入资源专区。"
    }
    var checked by remember { mutableStateOf(false) }
    Dialog(
        visible = visible,
        onDismissRequest = onDecline,
        dark = dark,
        title = null,
        message = null,
        confirmAction = CouiDialogAction(
            text = "同意并进入",
            onClick = { if (checked) onAgree() },
            enabled = checked,
            style = CouiDialogActionStyle.Primary,
        ),
        dismissAction = CouiDialogAction(
            text = "不同意",
            onClick = onDecline,
        ),
        material = material,
        backdrop = backdrop,
        themeTint = Color.Transparent,
    ) {
        Text(
            text = title,
            kind = CouiTextKind.SheetTitle,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding, vertical = 8.dp),
        )
        Text(
            text = content,
            kind = CouiTextKind.ItemSummary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding)
                .padding(top = 8.dp)
                .clip(CouiShape(12.dp))
                .toggleable(
                    value = checked,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Checkbox,
                    onValueChange = { checked = it },
                )
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "我已同意",
                kind = CouiTextKind.ItemTitle,
                modifier = Modifier.weight(1f),
            )
            Checkbox(checked = checked)
        }
    }
}

@Composable
private fun StartupAgreementDialog(
    visible: Boolean,
    dark: Boolean,
    material: CouiDialogMaterial?,
    backdrop: CouiBackdrop?,
    onAgree: () -> Unit,
    onExit: () -> Unit,
    onSkip: () -> Unit,
) {
    val state = rememberCloudCatalog(RootCatalogSpec)
    val data = state.payload?.parsed ?: JSONObject()
    val agreement = data.optJSONObject("startup_agreement")
    val enabled = agreement?.optBoolean("enabled", true) ?: true
    if (!enabled) {
        LaunchedEffect(Unit) { onSkip() }
        return
    }
    val title = agreement?.optString("title")?.trim().orEmpty().ifBlank { "资源统一协议" }
    val content = agreement?.optString("content")?.trim().orEmpty().ifBlank {
        "首次使用请阅读并同意相关服务条款。"
    }
    Dialog(
        visible = visible,
        onDismissRequest = onExit,
        dark = dark,
        title = title,
        message = content,
        confirmAction = CouiDialogAction(
            text = "同意",
            onClick = onAgree,
            style = CouiDialogActionStyle.Primary,
        ),
        dismissAction = CouiDialogAction(
            text = "退出应用",
            onClick = onExit,
        ),
        material = material,
        backdrop = backdrop,
        themeTint = Color.Transparent,
    )
}
