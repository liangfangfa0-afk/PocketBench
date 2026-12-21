package com.ljj.PocketBench.ui

import android.graphics.BitmapFactory
import android.os.Build
import android.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.itos.coui.checkbox.Checkbox
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiDialogMaterial
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role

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
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.icons.CouiIcons
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Group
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
import com.ljj.PocketBench.notification.LiveUpdateController
import top.yukonga.miuix.kmp.basic.Card as KsuStatusCard
import top.yukonga.miuix.kmp.basic.CardDefaults as KsuCardDefaults
import top.yukonga.miuix.kmp.basic.Text as KsuCardText
import top.yukonga.miuix.kmp.basic.Icon as KsuIcon
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun PocketBenchApp(
    controller: LiveUpdateController,
    deviceMonitor: DeviceMonitorController,
    onStart: () -> Unit,
    onOpenPromotionSettings: () -> Unit,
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
    val isSubPage = currentPage in setOf("search", "live", "device", "root", "contributors", "systemWebsites", "opensource", "coloros", "harmony", "originos", "myAdaptation", "adaptationHub", "deviceCatalog", "deviceCatalogVendor", "deviceCatalogSeries", "deviceCatalogProduct", "adaptation_coloros", "adaptation_harmony", "adaptation_originos", "adaptation_xiaomi", "adaptation_honor", "adaptation_apple", "rootResourcesCategory", "rootResourcesDetail", "opensourceExamples")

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
                        "search" -> "搜索"
                        "live" -> "实况通知"
                        "device" -> "设备信息"
                        "root" -> "ROOT"
                        "contributors" -> "贡献人员"
                        "myAdaptation" -> "本机适配"
                        "systemWebsites" -> "各系统官网"
                        "opensource" -> "开源与组件"
                        "opensourceExamples" -> "官方依赖与示例"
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
                        "adaptation_honor" -> "荣耀 MagicOS 11"
                        "adaptation_apple" -> "Apple iOS 27"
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
                                tick()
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
                                tick()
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
                                tick()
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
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
                    "live" -> LiveUpdatePage(controller, onStart)
                    "device" -> DeviceMonitorPage(deviceMonitor)
                    "root" -> RootPage(deviceMonitor)
                    "contributors" -> ContributorsPage()
                    "systemWebsites" -> SystemWebsitesPage(onOpenOfficial = { uriHandler.openUri(it) })
                    "opensource" -> OpenSourcePage(
                        onOpenPocketBench = { uriHandler.openUri("https://github.com/liangfangfa0-afk/PocketBench") },
                        onOpenCoui = { uriHandler.openUri("https://github.com/ItosEO/COUI-Kit") },
                        onOpenCouiDocs = { uriHandler.openUri("https://github.com/ItosEO/COUI-Kit/tree/main/docs/components") },
                        onOpenExamples = { navigate("opensourceExamples") },
                        onOpenSplashReference = { uriHandler.openUri("https://github.com/Nevkythera/ColorOS-SplashScreen-Evolution") },
                    )
                    "opensourceExamples" -> OpenSourceExamplesPage()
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
                    "adaptation_honor" -> RemoteAdaptationPage(section = "honor", title = "荣耀 MagicOS 11", onOpenOfficial = { uriHandler.openUri("https://www.honor.com/cn/magic-os/") })
                    "adaptation_apple" -> RemoteAdaptationPage(section = "apple", title = "Apple iOS 27", onOpenOfficial = { uriHandler.openUri("https://support.apple.com/zh-cn/guide/iphone/iphe3fa5df43/27/ios/27") })
                    "settings" -> SettingsPage(
                        controller = controller,
                        onOpenNotificationSettings = onOpenNotificationSettings,
                        onOpenPromotionSettings = onOpenPromotionSettings,
                        onOpenSourceInfo = { navigate("opensource") },
                        onCheckUpdate = {
                            updateDialogVisible = true
                            AppUpdateSession.check(context)
                        },
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                    )
                    else -> HomePage(
                        controller = controller,
                        deviceMonitor = deviceMonitor,
                        onStart = onStart,
                        onOpenLiveUpdate = { navigate("live") },
                        onOpenDeviceMonitor = { deviceMonitor.refreshDeviceInfo(); navigate("device") },
                        onOpenMyAdaptation = { navigate("myAdaptation") },
                        onOpenAuthor = { uriHandler.openUri("https://www.coolapk.com/u/36837813") },
                        onOpenContributors = { navigate("contributors") },
                        onOpenSystemWebsites = { navigate("systemWebsites") },
                        onOpenAdaptationHub = { navigate("adaptationHub") },
                        onOpenDeviceCatalog = { navigate("deviceCatalog") },
                    )
                }
                Spacer(Modifier.height(16.dp))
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
private fun HomePage(
    controller: LiveUpdateController,
    deviceMonitor: DeviceMonitorController,
    onStart: () -> Unit,
    onOpenLiveUpdate: () -> Unit,
    onOpenDeviceMonitor: () -> Unit,
    onOpenMyAdaptation: () -> Unit,
    onOpenAuthor: () -> Unit,
    onOpenContributors: () -> Unit,
    onOpenSystemWebsites: () -> Unit,
    onOpenAdaptationHub: () -> Unit,
    onOpenDeviceCatalog: () -> Unit,
) {
    val tick = rememberTickHaptic()
    val rootStatusText = if (deviceMonitor.rootGranted) "已授权" else "未授权"

    Group(
        modifier = Modifier.clip(CouiShape(20.dp)),
        title = "本机状态",
    ) {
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
            icon = { PageItemIcon(CouiIcons.Filled.ShieldCheck, PageIconPurple) },
            iconSize = 26.dp,
            summary = { Text(text = rootStatusText, kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "ROOT 状态", kind = CouiTextKind.ItemTitle)
        }
    }

    Group(
        modifier = Modifier.clip(CouiShape(20.dp)),
        title = "开发者与贡献人员",
    ) {
        Item(
            onClick = { tick(); onOpenAuthor() },
            icon = { PageItemIcon(CouiIcons.Filled.Info, PageIconBlue) },
            iconSize = 26.dp,
            summary = { Text(text = "LJJ 的酷安主页", kind = CouiTextKind.ItemSummary) },
            trailing = { Text(text = "前往", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "作者主页", kind = CouiTextKind.ItemTitle)
        }
        Item(
            onClick = { tick(); onOpenContributors() },
            icon = { PageItemIcon(CouiIcons.Filled.AppUpdate, PageIconGreen) },
            iconSize = 26.dp,
            summary = { Text(text = "感谢参与开发、测试与反馈的贡献者", kind = CouiTextKind.ItemSummary) },
            trailing = { Text(text = "查看", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "贡献人员", kind = CouiTextKind.ItemTitle)
        }
    }

    Group(
        modifier = Modifier.clip(CouiShape(20.dp)),
        title = "实况通知",
    ) {
        Item(
            onClick = { tick(); onOpenLiveUpdate() },
            icon = { PageItemIcon(CouiIcons.Filled.Bell, PageIconBlue) },
            iconSize = 26.dp,
            trailing = {
                Switch(
                    checked = controller.isRunning,
                    onCheckedChange = { enabled ->
                        tick()
                        if (enabled) onStart() else controller.stop()
                    },
                )
            },
        ) {
            Text(text = "实况通知", kind = CouiTextKind.ItemTitle)
        }
    }

    Text(
        text = "常用入口",
        kind = CouiTextKind.GroupFooter,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 8.dp),
    )

    val shortcuts = listOf(
        HomeShortcut("设备信息", CouiIcons.Filled.Phone, PageIconBlue) { tick(); onOpenDeviceMonitor() },
        HomeShortcut("厂商机型", CouiIcons.Filled.Grid, PageIconGreen) { tick(); onOpenDeviceCatalog() },
        HomeShortcut("适配名单", CouiIcons.Filled.AppUpdate, PageIconPurple) { tick(); onOpenAdaptationHub() },
        HomeShortcut("系统官网", CouiIcons.Filled.BookOpen, PageIconOrange) { tick(); onOpenSystemWebsites() },
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        shortcuts.chunked(2).forEach { rowEntries ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                rowEntries.forEach { shortcut ->
                    Group(modifier = Modifier.weight(1f).height(108.dp).clip(CouiShape(20.dp))) {
                        Item(
                            modifier = Modifier.weight(1f),
                            onClick = shortcut.onClick,
                            contentPadding = PaddingValues(8.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                PageItemIcon(shortcut.icon, shortcut.tint)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = shortcut.label,
                                    kind = CouiTextKind.ItemTitle,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
                if (rowEntries.size == 1) {
                    Spacer(Modifier.weight(1f).height(108.dp))
                }
            }
        }
    }
}

@Composable
private fun ContributorAvatar(url: String) {
    var image by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(url) {
        if (url.isBlank()) return@LaunchedEffect
        image = withContext(Dispatchers.IO) {
            runCatching {
                val connection = URL(url).openConnection().apply {
                    connectTimeout = 6_000
                    readTimeout = 10_000
                    setRequestProperty("User-Agent", "PocketBench/1.0")
                }
                connection.getInputStream().use { input ->
                    BitmapFactory.decodeStream(input)?.asImageBitmap()
                }
            }.getOrNull()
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
    val catalog = rememberCloudCatalog(ContributorsCatalogSpec)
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
    val footer = data.optString("footer").trim()
        .ifBlank { "感谢参与 PocketBench 开发、测试、反馈与建议的每一位。" }
    val contributors = data.optJSONArray("contributors")

    Group(title = title, footer = footer) {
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
                val avatar = contributor.optString("avatar").trim()
                val qq = contributor.optString("qq").trim()
                Item(
                    icon = { ContributorAvatar(avatar) },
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

    val notes = data.optJSONArray("notes")
    if (notes != null && notes.length() > 0) {
        Group(title = "说明", footer = "贡献名单会持续整理；感谢所有帮助过 PocketBench 的人。") {
            for (index in 0 until notes.length()) {
                val note = notes.optString(index).trim()
                if (note.isBlank()) continue
                Item {
                    Text(text = note, kind = CouiTextKind.ItemSummary)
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
        Group(title = "搜索", footer = "点击顶部搜索栏，输入资源、厂商或机型关键词。") {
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

@Composable
private fun GlobalSearchResults(
    query: String,
    onOpenResource: (String) -> Unit,
    onOpenProduct: (String) -> Unit,
) {
    val rootCatalog = rememberCloudCatalog(RootCatalogSpec)
    val deviceCatalog = rememberCloudCatalog(DeviceCatalogSpec)
    val q = query.trim()
    val rootData = rootCatalog.payload?.parsed ?: JSONObject()
    val deviceData = deviceCatalog.payload?.parsed ?: JSONObject()
    val categories = rootData.optJSONArray("categories") ?: JSONArray()
    val categoryNames = (0 until categories.length()).mapNotNull { index ->
        categories.optJSONObject(index)?.let { category ->
            category.optString("id") to category.optString("name")
        }
    }.toMap()
    val resources = rootData.optJSONArray("resources") ?: JSONArray()
    val resourceHits = (0 until resources.length())
        .mapNotNull { resources.optJSONObject(it) }
        .filter { item ->
            catalogMatches(
                q,
                item.optString("name"),
                item.optString("description"),
                categoryNames[item.optString("category_id")],
                resourceSearchText(item),
            )
        }

    val vendors = deviceData.optJSONArray("vendors") ?: JSONArray()
    val vendorNames = (0 until vendors.length()).mapNotNull { index ->
        vendors.optJSONObject(index)?.let { vendor ->
            vendor.optString("id") to vendor.optString("name")
        }
    }.toMap()
    val products = deviceData.optJSONArray("products") ?: JSONArray()
    val productHits = (0 until products.length())
        .mapNotNull { products.optJSONObject(it) }
        .filter { product ->
            catalogMatches(
                q,
                product.optString("name"),
                product.optString("model"),
                product.optString("series"),
                product.optString("vendor"),
                vendorNames[product.optString("vendor")],
                product.optString("launch"),
                product.optString("market"),
            )
        }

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

private fun catalogMatches(query: String, vararg candidates: String?): Boolean {
    val rawQuery = query.trim()
    if (rawQuery.isBlank()) return true

    fun normalize(value: String): String = value
        .lowercase()
        .filter { it.isLetterOrDigit() }

    val normalizedQuery = normalize(rawQuery)
    val terms = rawQuery
        .split(Regex("[\\s，。；;、,|/]+"))
        .map(::normalize)
        .filter { it.isNotBlank() }
        .ifEmpty { listOf(normalizedQuery) }

    return candidates
        .filterNotNull()
        .map(::normalize)
        .filter { it.isNotBlank() }
        .any { candidate ->
            candidate.contains(normalizedQuery) ||
                terms.any { term -> candidate.contains(term) }
        }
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

        if (query.isNotBlank()) {
            val results = (0 until products.length()).mapNotNull { products.optJSONObject(it) }.filter { product ->
                catalogMatches(
                    query,
                    product.optString("name"),
                    product.optString("model"),
                    product.optString("series"),
                    product.optString("vendor"),
                    vendorNames[product.optString("vendor")],
                    product.optString("launch"),
                    product.optString("market"),
                )
            }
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
        Group(title = vendorName, footer = "选择系列，进入独立机型目录") {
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
                    if (!catalogMatches(
                            query,
                            seriesName,
                            vendorName,
                            vendorId,
                            *vendorProducts.flatMap { product ->
                                listOf(
                                    product.optString("series"),
                                    product.optString("name"),
                                    product.optString("model"),
                                )
                            }.toTypedArray(),
                        )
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
                catalogMatches(
                    query,
                    product.optString("name"),
                    product.optString("model"),
                    product.optString("series"),
                    vendorName,
                    vendorId,
                    product.optString("launch"),
                    product.optString("market"),
                )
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
private fun CatalogStatusGroup(
    title: String,
    action: String,
    state: CloudCatalogUi,
) {
    val payload = state.payload
    Group(
        title = title,
        footer = when {
            state.loading && payload != null -> "正在同步云端目录；当前显示 ${payload.source} 版本 ${payload.version}"
            state.loading -> "正在同步云端目录…"
            state.error.isNotBlank() && payload != null -> "${state.error}；当前显示 ${payload.source} 版本 ${payload.version}"
            state.error.isNotBlank() -> state.error
            payload != null -> "${payload.source} · 版本 ${payload.version} · 更新于 ${payload.updatedAt.ifBlank { "未知" }}"
            else -> "目录尚未就绪"
        },
    ) {
        Item(onClick = state.refresh) {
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
    Group(title = "本机") {
        Item(
            onClick = onOpenMyAdaptation,
            icon = { PageItemIcon(CouiIcons.Filled.Phone, PageIconBlue) },
            iconSize = 26.dp,
            summary = { Text(text = "读取当前机型，自动匹配厂商公开名单和推送批次", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "本机适配查询", kind = CouiTextKind.ItemTitle)
        }
    }
    Group(title = "OPPO") {
        Item(onClick = { onOpenSystem("adaptation_coloros") }, summary = { Text(text = "ColorOS 17 · 官方升级计划", kind = CouiTextKind.ItemSummary) }) { Text(text = "ColorOS 17", kind = CouiTextKind.ItemTitle) }
    }
    Group(title = "华为") {
        Item(onClick = { onOpenSystem("adaptation_harmony") }, summary = { Text(text = "HarmonyOS 7 · 正式版与公测版支持机型", kind = CouiTextKind.ItemSummary) }) { Text(text = "HarmonyOS 7", kind = CouiTextKind.ItemTitle) }
    }
    Group(title = "vivo") {
        Item(onClick = { onOpenSystem("adaptation_originos") }, summary = { Text(text = "OriginOS 7 · vivo 与 iQOO 官方升级计划", kind = CouiTextKind.ItemSummary) }) { Text(text = "OriginOS 7", kind = CouiTextKind.ItemTitle) }
    }
    Group(title = "小米") {
        Item(onClick = { onOpenSystem("adaptation_xiaomi") }, summary = { Text(text = "Xiaomi HyperOS 4 · 官方 Beta 推送计划", kind = CouiTextKind.ItemSummary) }) { Text(text = "Xiaomi HyperOS 4", kind = CouiTextKind.ItemTitle) }
    }
    Group(title = "荣耀") {
        Item(onClick = { onOpenSystem("adaptation_honor") }, summary = { Text(text = "荣耀 MagicOS 11 · 官方升级计划", kind = CouiTextKind.ItemSummary) }) { Text(text = "荣耀 MagicOS 11", kind = CouiTextKind.ItemTitle) }
    }
    Group(title = "Apple") {
        Item(onClick = { onOpenSystem("adaptation_apple") }, summary = { Text(text = "iOS 27 · Apple 官方兼容机型名单", kind = CouiTextKind.ItemSummary) }) { Text(text = "iOS 27", kind = CouiTextKind.ItemTitle) }
    }
}

@Composable
private fun LiveUpdatePage(controller: LiveUpdateController, onStart: () -> Unit) {
    val tick = rememberTickHaptic()
    var editingField by rememberSaveable { mutableStateOf("") }
    val editingValue = rememberTextFieldState()

    fun edit(field: String, value: String) {
        editingField = field
        editingValue.setTextAndPlaceCursorAtEnd(value)
    }

    Group(
        title = "实况通知",
        footer = "本页面只负责配置和控制；通知内容、状态栏展示及实况通知呈现均由 Android 系统处理。",
    ) {
        Item(
            summary = {
                Text(
                    text = if (controller.isRunning) "原生通知正在运行" else "尚未发布原生通知",
                    kind = CouiTextKind.ItemSummary,
                )
            },
            trailing = {
                Switch(
                    checked = controller.isRunning,
                    onCheckedChange = { enabled ->
                        if (enabled) onStart() else controller.stop()
                    },
                )
            },
        ) {
            Text(text = "启用实况通知", kind = CouiTextKind.ItemTitle)
        }
    }

    Group(title = "通知内容", footer = "短文本建议控制在 7 个字符以内，系统会根据设备界面决定展示方式。") {
        Item(
            onClick = { edit("title", controller.title) },
            summary = { Text(text = controller.title, kind = CouiTextKind.ItemSummary) },
            trailing = { Text(text = "编辑", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "标题", kind = CouiTextKind.ItemTitle)
        }
        Item(
            onClick = { edit("shortText", controller.shortText) },
            summary = { Text(text = controller.shortText, kind = CouiTextKind.ItemSummary) },
            trailing = { Text(text = "编辑", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "短文本", kind = CouiTextKind.ItemTitle)
        }
    }

    Group(title = "操作") {
        Item(
            onClick = { tick(); onStart() },
            summary = { Text(text = "发布或更新 Android 原生实况通知", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "启动 / 更新", kind = CouiTextKind.ItemTitle)
        }
        Item(
            onClick = { tick(); controller.stop() },
            summary = { Text(text = "取消当前 PocketBench 系统通知", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "停止实况通知", kind = CouiTextKind.ItemTitle)
        }
    }

    Group(title = "系统状态") {
        StatusItem("通知状态", if (controller.isRunning) "正在运行" else "未启动")
        StatusItem(
            "实况通知授权",
            if (Build.VERSION.SDK_INT < 36) "当前系统版本不支持" else if (controller.canPromote) "已允许" else "未允许",
        )
        StatusItem("系统提升条件", if (controller.isPromotable) "符合" else "尚未确认")
        StatusItem("系统提升结果", if (controller.isPromoted) "已提升" else "尚未提升")
        Item(
            onClick = { tick(); controller.refreshStatus() },
            summary = { Text(text = "重新读取系统返回的通知状态", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "刷新状态", kind = CouiTextKind.ItemTitle)
        }
    }

    Group(
        title = "使用说明",
        footer = "实况通知由 Android 系统负责创建和渲染；PocketBench 只提交标题和短文本，并读取系统返回的授权与提升状态。",
    ) {
        Item { Text(text = "1. 先在上方开启实况通知；首次启动时按系统提示授予通知权限。", kind = CouiTextKind.ItemSummary) }
        Item { Text(text = "2. 在通知内容中编辑标题和短文本。", kind = CouiTextKind.ItemSummary) }
        Item { Text(text = "3. 点击启动 / 更新发布或更新系统通知；点击停止实况通知取消通知。", kind = CouiTextKind.ItemSummary) }
        Item { Text(text = "4. 若系统未提升为实况通知，请到设置页检查系统授权；是否显示由 Android 版本和设备策略决定。", kind = CouiTextKind.ItemSummary) }
    }

    if (editingField.isNotEmpty()) {
        val field = editingField
        InputDialog(
            state = editingValue,
            onDismissRequest = { editingField = "" },
            confirmAction = CouiDialogAction(
                text = "保存",
                onClick = {
                    when (field) {
                        "title" -> controller.updateTitle(editingValue.text.toString())
                        "shortText" -> controller.updateShortText(editingValue.text.toString())
                    }
                    editingField = ""
                },
            ),
            dismissAction = CouiDialogAction(
                text = "取消",
                onClick = { editingField = "" },
            ),
            clearContentDescription = "清除输入",
            title = if (field == "title") "编辑通知标题" else "编辑短文本",
            placeholder = if (field == "title") "输入通知标题" else "输入短文本",
            themeTint = Color.Transparent,
        )
    }
}

@Composable
private fun DeviceMonitorPage(controller: DeviceMonitorController) {    controller.deviceInfoSections.forEach { section ->
        Group(title = section.first) {
            section.second.forEach { row -> DeviceInfoStatusItem(row.first, row.second) }
        }
    }
    Group(title = "受系统权限限制的信息", footer = "Android 会限制应用读取部分唯一标识和受保护数据；这些项目不会伪造或猜测。") {
        DeviceInfoStatusItem("IMEI / MEID", "普通应用不可读取：受 Android 电话权限与系统签名限制")
        DeviceInfoStatusItem("设备序列号", "普通应用不可读取：受 Android 隐私权限限制")
        DeviceInfoStatusItem("Wi-Fi / 蓝牙 MAC", "系统通常返回随机化地址或限制访问")
        DeviceInfoStatusItem("完整进程与内核细节", "需要 ROOT 或系统级权限")
        DeviceInfoStatusItem("GPU 具体型号", "系统未提供统一公开查询接口，当前设备可能无法读取")
    }
    Group(title = "ROOT 信息") {
        DeviceInfoStatusItem("ROOT 信息", if (controller.rootGranted) "已读取" else "未读取")
    }
    Group(title = "操作") {
        Item(onClick = controller::refreshDeviceInfo,
            summary = { Text(text = "重新读取 Android 系统公开接口提供的设备数据", kind = CouiTextKind.ItemSummary) }) {
            Text(text = "刷新设备信息", kind = CouiTextKind.ItemTitle)
        }
    }
}

@Composable
private fun DeviceInfoStatusItem(label: String, value: String) {
    Item(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(text = label, kind = CouiTextKind.ItemTitle)
            Text(text = value, kind = CouiTextKind.ItemSummary)
        }
    }
}

@Composable
private fun RootPage(controller: DeviceMonitorController) {
    val tick = rememberTickHaptic()
    Group(
        title = "ROOT",
        footer = when {
            controller.rootGranted -> "SU 已返回 UID 0，PocketBench ROOT 权限可用。"
            controller.isCheckingRoot -> "正在自动检测此前授权的 ROOT 状态…"
            else -> "首次使用请点击授权，由本机 ROOT 管理器确认。"
        },
    ) {
        if (controller.rootGranted) {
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
        } else {
            Item(
                onClick = {
                    tick()
                    controller.requestRootAuthorization()
                },
                enabled = !controller.isCheckingRoot,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
            ) {
                Text(
                    text = if (controller.isCheckingRoot) "检测中…" else "授权",
                    kind = CouiTextKind.ItemTitle,
                    color = Color(0xFF2878E8),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    Group(title = "设备信息") {
        StatusItem("机型", Build.MODEL.orEmpty().ifBlank { "系统未提供" })
        StatusItem("系统版本", Build.DISPLAY.orEmpty().ifBlank { Build.VERSION.RELEASE.orEmpty().ifBlank { "系统未提供" } })
        StatusItem("KSU 版本", controller.rootKsuVersion)
    }
}

@Composable
private fun SystemWebsitesPage(onOpenOfficial: (String) -> Unit) {
    Group(title = "OPPO") {
        Item(onClick = { onOpenOfficial("https://www.coloros.com/") }, summary = { Text(text = "ColorOS 官方网站", kind = CouiTextKind.ItemSummary) }) {
            Text(text = "ColorOS", kind = CouiTextKind.ItemTitle)
        }
    }
    Group(title = "华为") {
        Item(onClick = { onOpenOfficial("https://www.harmonyos.com/") }, summary = { Text(text = "HarmonyOS 官方网站", kind = CouiTextKind.ItemSummary) }) {
            Text(text = "HarmonyOS", kind = CouiTextKind.ItemTitle)
        }
    }
    Group(title = "vivo") {
        Item(onClick = { onOpenOfficial("https://www.vivo.com.cn/originos/") }, summary = { Text(text = "OriginOS 官方网站", kind = CouiTextKind.ItemSummary) }) {
            Text(text = "OriginOS", kind = CouiTextKind.ItemTitle)
        }
    }
    Group(title = "小米") {
        Item(onClick = { onOpenOfficial("https://os1.hyperos.mi.com/") }, summary = { Text(text = "Xiaomi HyperOS 官方网站", kind = CouiTextKind.ItemSummary) }) {
            Text(text = "Xiaomi HyperOS", kind = CouiTextKind.ItemTitle)
        }
    }
    Group(title = "荣耀") {
        Item(onClick = { onOpenOfficial("https://www.honor.com/cn/magic-os/") }, summary = { Text(text = "荣耀 MagicOS 官方网站", kind = CouiTextKind.ItemSummary) }) {
            Text(text = "荣耀 MagicOS", kind = CouiTextKind.ItemTitle)
        }
    }
    Group(title = "Apple") {
        Item(onClick = { onOpenOfficial("https://www.apple.com.cn/ios/") }, summary = { Text(text = "Apple iOS 官方网站", kind = CouiTextKind.ItemSummary) }) {
            Text(text = "iOS", kind = CouiTextKind.ItemTitle)
        }
    }
}

@Composable
private fun SettingsPage(
    controller: LiveUpdateController,
    onOpenNotificationSettings: () -> Unit,
    onOpenPromotionSettings: () -> Unit,
    onOpenSourceInfo: () -> Unit,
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

    Group(title = "版本更新") {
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

    Group(title = "开源与组件") {
        Item(
            onClick = onOpenSourceInfo,
            icon = { PageItemIcon(CouiIcons.Filled.BookOpen, PageIconOrange) },
            iconSize = 26.dp,
            summary = { Text(text = "项目源码、开源许可、COUI 依赖与官方组件示例", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "开源与组件", kind = CouiTextKind.ItemTitle)
        }
    }

    Group(title = "权限管理", footer = "权限由 Android 系统管理，点击后进入对应系统设置页面。") {
        SettingsStatusItem(
            "通知运行状态",
            if (controller.isRunning) "运行中" else "未运行",
            CouiIcons.Filled.Bell,
            PageIconBlue,
        )
        SettingsStatusItem(
            "实况通知授权",
            if (Build.VERSION.SDK_INT < 36) "当前系统版本不支持" else if (controller.canPromote) "已允许" else "未允许",
            CouiIcons.Filled.ShieldCheck,
            PageIconBlue,
        )
        Item(
            onClick = { tick(); onOpenNotificationSettings() },
            icon = { PageItemIcon(CouiIcons.Filled.Bell, PageIconBlue) },
            iconSize = 26.dp,
            summary = { Text(text = "管理通知开关和通知类别", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "通知权限设置", kind = CouiTextKind.ItemTitle)
        }
        Item(
            onClick = { tick(); onOpenPromotionSettings() },
            icon = { PageItemIcon(CouiIcons.Filled.ShieldCheck, PageIconBlue) },
            iconSize = 26.dp,
            summary = { Text(text = "在系统支持时管理实况通知授权", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "实况通知授权", kind = CouiTextKind.ItemTitle)
        }
    }

    Group(title = "外观", footer = "跟随系统会自动匹配设备当前的浅色或深色外观。") {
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

    Group(title = "常规") {
        Item(
            onClick = { tick(); controller.refreshStatus() },
            icon = { PageItemIcon(CouiIcons.Filled.AppUpdate, PageIconGreen) },
            iconSize = 26.dp,
            summary = { Text(text = "重新读取当前通知与系统授权状态", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "刷新应用状态", kind = CouiTextKind.ItemTitle)
        }
        Item(
            icon = { PageItemIcon(CouiIcons.Filled.Info, PageIconBlue) },
            iconSize = 26.dp,
            summary = { Text(text = "PocketBench $appVersion", kind = CouiTextKind.ItemSummary) },
        ) {
            Text(text = "应用版本", kind = CouiTextKind.ItemTitle)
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


@Composable
private fun OpenSourcePage(
    onOpenPocketBench: () -> Unit,
    onOpenCoui: () -> Unit,
    onOpenCouiDocs: () -> Unit,
    onOpenExamples: () -> Unit,
    onOpenSplashReference: () -> Unit,
) {
    Group(title = "项目开源") {
        Item(onClick = onOpenPocketBench) {
            Text(text = "PocketBench 源码仓库", kind = CouiTextKind.ItemTitle)
        }
    }
    Group(
        title = "开屏动效参考 · 非官方修改版",
        footer = "开屏动效素材与时序参数参考自 ColorOS-SplashScreen-Evolution（GPL-3.0）；原作者：Nevkythera。PocketBench 为独立修改版，非官方 ColorOS 组件。",
    ) {
        Item(onClick = onOpenSplashReference) {
            Text(text = "ColorOS-SplashScreen-Evolution 原项目", kind = CouiTextKind.ItemTitle)
        }
    }
    Group(title = "引用组件 · COUI-Kit") {
        Item(onClick = onOpenCoui) {
            Text(text = "COUI-Kit 官方开源仓库", kind = CouiTextKind.ItemTitle)
        }
        Item(onClick = onOpenCouiDocs) {
            Text(text = "COUI 官方组件文档", kind = CouiTextKind.ItemTitle)
        }
        Item(onClick = onOpenExamples) {
            Text(text = "官方依赖与示例", kind = CouiTextKind.ItemTitle)
        }
    }
}

@Composable
private fun OpenSourceExamplesPage() {
    Group(title = "官方依赖引用", footer = "以下版本与 PocketBench 当前 Gradle 配置保持一致。COUI-Kit 17.0.1-alpha1 通过 JitPack 分发，仓库坐标为 com.github.itoseo.coui-kit。") {
        Item {
            Text(
                text = "dependencies {\n    implementation(\"com.github.itoseo.coui-kit:coui:17.0.1-alpha1\")\n    implementation(\"com.github.itoseo.coui-kit:coui-icons:17.0.1-alpha1\")\n}",
                kind = CouiTextKind.ItemSummary,
            )
        }
    }
    Group(title = "官方示例 · Group + Item", footer = "按 COUI-Kit 官方 docs/components/group.md 与 item.md 示例结构：先读取 CouiPageDefaults.themeColors()，再组合 Group、Item 与 COUI Text。") {
        Item {
            Text(
                text = "@Composable\nfun SettingsGroupExample(\n    modifier: Modifier = Modifier,\n    groupTitle: String,\n    rowTitle: String,\n    footerText: String,\n    onRowClick: () -> Unit,\n) {\n    val colors = CouiPageDefaults.themeColors()\n    Group(\n        modifier = modifier,\n        title = groupTitle,\n        footer = footerText,\n        colors = colors,\n    ) {\n        Item(onClick = onRowClick) {\n            Text(\n                text = rowTitle,\n                kind = CouiTextKind.ItemTitle,\n                color = colors.title,\n            )\n        }\n    }\n}",
                kind = CouiTextKind.ItemSummary,
            )
        }
    }
    Group(title = "官方示例 · COUI Dialog", footer = "公告弹窗采用 COUI-Kit Dialog + CouiDialogAction API；显隐状态由宿主持有，操作回调中关闭弹窗。") {
        Item {
            Text(
                text = "Dialog(\n    visible = visible,\n    onDismissRequest = onDismissRequest,\n    title = title,\n    message = message,\n    confirmAction = CouiDialogAction(\n        text = \"知道了\",\n        onClick = { visible = false },\n    ),\n)",
                kind = CouiTextKind.ItemSummary,
            )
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
    Group(
        title = title,
        footer = "数据由应用在后台读取并缓存；接口地址仅作为内部数据源使用，不在页面中展示或提供复制。刷新只读取 JSON，不执行远程代码或系统命令。"
    ) {
        Item(
            onClick = catalog.refresh,
            trailing = { Text(text = if (catalog.loading) "更新中…" else "刷新", kind = CouiTextKind.ItemTitle) },
            summary = {
                Text(
                    text = when {
                        catalog.loading -> "正在同步云端适配目录"
                        catalog.error.isNotEmpty() && config != null -> "${catalog.error} · 当前显示 ${catalog.payload.source} 版本 $configVersion"
                        catalog.error.isNotEmpty() -> "获取失败：${catalog.error}"
                        config == null -> "尚无可用数据"
                        else -> "配置版本 $configVersion · 更新于 $updatedAt"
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
        for (versionIndex in 0 until versions.length()) {
            val version = versions.optJSONObject(versionIndex) ?: continue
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
                    sectionTitle = if (section == "xiaomi") "Xiaomi HyperOS" else "荣耀 MagicOS",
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
        Group(title = "适配结果", footer = "名单按厂商公开信息整理；实际推送以设备收到的 OTA 为准。") {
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
        val entries = (0 until categories.length()).mapNotNull { index ->
            categories.optJSONObject(index)?.let { category ->
                category.optString("id").takeIf(String::isNotBlank)?.let { id ->
                    val fallback = rootUiText(data, "entry_fallback_template", "资源入口 {id}")
                        .replace("{id}", id)
                    id to category.optString("name").ifBlank { fallback }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            entries.chunked(2).forEach { rowEntries ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    rowEntries.forEach { (id, title) ->
                        Group(modifier = Modifier.weight(1f).height(108.dp).clip(CouiShape(20.dp))) {
                            Item(
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenCategory(id) },
                                contentPadding = PaddingValues(8.dp),
                            ) {
                                Text(
                                    text = title,
                                    kind = CouiTextKind.ItemTitle,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                    if (rowEntries.size == 1) {
                        Spacer(modifier = Modifier.weight(1f).height(108.dp))
                    }
                }
            }
            Text(
                text = rootUiText(data, "home_footer", "仅提供资源信息与来源索引；所有条目以作者发布页为准。"),
                kind = CouiTextKind.GroupFooter,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun RootCatalogData(content: @Composable (JSONObject) -> Unit) {
    val state = rememberCloudCatalog(RootCatalogSpec)
    val data = state.payload?.parsed ?: JSONObject()
    CatalogStatusGroup(
        title = rootUiText(data, "catalog_title", "云端索引"),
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
