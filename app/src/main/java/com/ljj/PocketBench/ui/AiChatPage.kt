package com.ljj.PocketBench.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.chip.Chip
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.SingleChoiceDialog
import com.itos.coui.effect.CouiGlassPanelDefaults
import com.itos.coui.effect.couiGlassPanel
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Item
import com.itos.coui.layout.rememberCouiImeInsets
import com.itos.coui.messageinput.CouiMessageInputAction
import com.itos.coui.messageinput.MessageInputBar
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.textfield.TextField as CouiTextField
import com.itos.coui.theme.CouiTheme
import com.ljj.PocketBench.ai.AiApiKeyStore
import com.ljj.PocketBench.ai.AiChatClient
import com.ljj.PocketBench.ai.AiChatHistoryMessage
import com.ljj.PocketBench.ai.AiModelStore
import com.ljj.PocketBench.ai.AiProvider
import com.ljj.PocketBench.ai.AppKnowledgeBase
import com.ljj.PocketBench.ai.LocalScriptRiskAnalyzer
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class AiChatImageAttachment(
    val base64: String,
    val mimeType: String,
    val bitmap: ImageBitmap,
)

private data class AiChatMessage(
    val id: Long,
    val fromUser: Boolean,
    val text: String,
    val image: AiChatImageAttachment? = null,
    val isError: Boolean = false,
)

@Composable
internal fun AiChatPage(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val tick = rememberTickHaptic()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val draft = rememberTextFieldState()
    val listState = rememberLazyListState()

    var providerName by rememberSaveable { mutableStateOf(AiProvider.DEEPSEEK.name) }
    val selectedProvider = AiProvider.entries.firstOrNull { it.name == providerName } ?: AiProvider.DEEPSEEK
    var providerDialogVisible by rememberSaveable { mutableStateOf(false) }
    val providerOptions = remember {
        AiProvider.entries.map { provider ->
            CouiSingleChoiceItem(value = provider.name, text = provider.displayName)
        }
    }

    var selectedModel by rememberSaveable(selectedProvider.name) {
        mutableStateOf(selectedProvider.defaultModel)
    }
    var keyConfigured by remember { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var modelEditorVisible by remember { mutableStateOf(false) }
    var modelInput by remember { mutableStateOf("") }
    var keyEditorVisible by remember { mutableStateOf(false) }
    var keyInput by remember { mutableStateOf("") }
    var keyNotice by remember { mutableStateOf("") }

    var messages by remember { mutableStateOf(listOf<AiChatMessage>()) }
    var isLoading by remember { mutableStateOf(false) }
    var nextMessageId by remember { mutableStateOf(1L) }
    var scriptMode by rememberSaveable { mutableStateOf(false) }
    var attachmentPanelVisible by remember { mutableStateOf(false) }
    var pendingImage by remember { mutableStateOf<AiChatImageAttachment?>(null) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    var cameraFile by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(selectedProvider) {
        modelEditorVisible = false
        modelInput = ""
        keyEditorVisible = false
        keyInput = ""
        keyNotice = ""
        selectedModel = selectedProvider.defaultModel
        keyConfigured = withContext(Dispatchers.IO) {
            runCatching { AiApiKeyStore.hasKey(context, selectedProvider) }.getOrDefault(false)
        }
        selectedModel = withContext(Dispatchers.IO) {
            runCatching { AiModelStore.load(context, selectedProvider) }
                .getOrDefault(selectedProvider.defaultModel)
        }
    }

    fun appendAssistantMessage(text: String, isError: Boolean = false) {
        messages = messages + AiChatMessage(
            id = nextMessageId++,
            fromUser = false,
            text = text,
            isError = isError,
        )
    }

    fun appendLocalNotice(text: String) {
        appendAssistantMessage(text, isError = true)
    }

    val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = cameraUri
        val file = cameraFile
        cameraUri = null
        cameraFile = null
        if (success && uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { loadAiImageAttachment(context, uri) }
                loaded.onSuccess {
                    pendingImage = it
                    scriptMode = false
                }.onFailure {
                    appendAssistantMessage(it.message ?: "图片读取失败", isError = true)
                }
                runCatching { file?.delete() }
            }
        } else {
            runCatching { file?.delete() }
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { loadAiImageAttachment(context, uri) }
                loaded.onSuccess {
                    pendingImage = it
                    scriptMode = false
                }.onFailure {
                    appendAssistantMessage(it.message ?: "图片读取失败", isError = true)
                }
            }
        }
    }

    fun launchCamera() {
        if (isLoading) return
        tick()
        attachmentPanelVisible = false
        val dir = File(context.cacheDir, "ai_camera").apply { mkdirs() }
        val file = File(dir, "photo_${System.currentTimeMillis()}.jpg")
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
        if (uri == null) {
            appendLocalNotice("无法准备拍照文件，请检查系统相机和存储状态")
            return
        }
        cameraFile = file
        cameraUri = uri
        runCatching { takePictureLauncher.launch(uri) }.onFailure {
            cameraUri = null
            cameraFile = null
            runCatching { file.delete() }
            appendLocalNotice("无法启动系统相机")
        }
    }

    fun launchGallery() {
        if (isLoading) return
        tick()
        attachmentPanelVisible = false
        runCatching {
            pickImageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }.onFailure {
            appendLocalNotice("无法打开相册选择器")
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

    fun saveKey() {
        val raw = keyInput.trim()
        if (raw.isBlank() || isLoading) return
        if (raw.length > AiApiKeyStore.MAX_KEY_LENGTH) {
            keyNotice = "API Key 过长"
            return
        }
        tick()
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching { AiApiKeyStore.saveKey(context, selectedProvider, raw) }.isSuccess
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
            val removed = withContext(Dispatchers.IO) {
                runCatching { AiApiKeyStore.clearKey(context, selectedProvider) }.getOrDefault(false)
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

    fun clearChat() {
        if (isLoading) return
        tick()
        messages = emptyList()
        pendingImage = null
        attachmentPanelVisible = false
        scriptMode = false
    }

    fun submitDraft() {
        if (isLoading) return
        val text = draft.text.toString().trim()
        val image = pendingImage
        if (text.isBlank() && image == null) return
        if (text.length > AiChatClient.MAX_INPUT_CHARS) {
            appendLocalNotice("输入内容过长（最多 ${AiChatClient.MAX_INPUT_CHARS} 字符）")
            return
        }
        tick()
        draft.edit { replace(0, length, "") }
        pendingImage = null
        attachmentPanelVisible = false
        val provider = selectedProvider
        val model = selectedModel
        val checkScript = scriptMode && image == null
        val isFirstTurn = messages.isEmpty()
        val historyMessages = messages
        messages = messages + AiChatMessage(
            id = nextMessageId++,
            fromUser = true,
            text = text,
            image = image,
        )
        isLoading = true
        focusManager.clearFocus()
        keyboard?.hide()

        scope.launch {
            val localResult = withContext(Dispatchers.IO) {
                runCatching {
                    when {
                        checkScript -> LocalScriptRiskAnalyzer.analyze(text)
                        isFirstTurn && image == null -> AppKnowledgeBase.findAnswer(context, text)?.format()
                        else -> null
                    }
                }.getOrNull()
            }
            if (!localResult.isNullOrBlank()) {
                appendAssistantMessage(localResult)
                isLoading = false
                return@launch
            }

            val history = historyMessages.filter { !it.isError }.mapNotNull { message ->
                when {
                    message.fromUser -> AiChatHistoryMessage(
                        role = "user",
                        text = message.text,
                        imageBase64 = message.image?.base64,
                        imageMimeType = message.image?.mimeType ?: "image/jpeg",
                    )
                    message.text.isNotBlank() -> AiChatHistoryMessage(role = "assistant", text = message.text)
                    else -> null
                }
            }
            val key = withContext(Dispatchers.IO) {
                runCatching { AiApiKeyStore.loadKey(context, provider) }.getOrNull()
            }
            if (key.isNullOrBlank()) {
                appendAssistantMessage(
                    "还没有配置 ${provider.displayName} 的 API 密钥。点击上方模型栏进入“模型与密钥设置”，配置后就能继续对话。",
                    isError = true,
                )
                isLoading = false
                return@launch
            }

            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    AiChatClient.complete(
                        provider = provider,
                        apiKey = key,
                        input = text,
                        scriptCheck = checkScript,
                        model = model,
                        history = history,
                        imageBase64 = image?.base64,
                        imageMimeType = image?.mimeType ?: "image/jpeg",
                    )
                }.getOrElse { Result.failure(IllegalStateException("请求失败，请检查网络或服务配置")) }
            }
            outcome.onSuccess { appendAssistantMessage(it) }
                .onFailure { appendAssistantMessage(it.message ?: "请求失败", isError = true) }
            isLoading = false
        }
    }

    BackHandler(enabled = showSettings) { showSettings = false }

    AnimatedContent(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(rememberCouiImeInsets()),
        targetState = showSettings,
        transitionSpec = {
            val opening = targetState
            val enter = if (opening) {
                slideInHorizontally(animationSpec = tween(260), initialOffsetX = { it / 5 }) +
                    fadeIn(animationSpec = tween(200))
            } else {
                slideInHorizontally(animationSpec = tween(260), initialOffsetX = { -it / 5 }) +
                    fadeIn(animationSpec = tween(200))
            }
            val exit = if (opening) {
                slideOutHorizontally(animationSpec = tween(220), targetOffsetX = { -it / 6 }) +
                    fadeOut(animationSpec = tween(160))
            } else {
                slideOutHorizontally(animationSpec = tween(220), targetOffsetX = { it / 6 }) +
                    fadeOut(animationSpec = tween(160))
            }
            enter togetherWith exit
        },
        label = "AiChatSettingsTransition",
    ) { settingsOpen ->
        if (settingsOpen) {
            AiSettingsContent(
                modifier = Modifier.fillMaxSize(),
                selectedProvider = selectedProvider,
                selectedModel = selectedModel,
                providerOptionsCount = AiProvider.entries.size,
                keyConfigured = keyConfigured,
                isLoading = isLoading,
                onBack = { tick(); showSettings = false },
                onOpenProviderDialog = { if (!isLoading) { tick(); providerDialogVisible = true } },
                modelEditorVisible = modelEditorVisible,
                onToggleModelEditor = {
                    if (!isLoading) {
                        tick()
                        val open = !modelEditorVisible
                        modelEditorVisible = open
                        modelInput = if (open) selectedModel else ""
                    }
                },
                modelInput = modelInput,
                onModelInputChange = { value ->
                    if (value.length <= AiModelStore.MAX_MODEL_LENGTH) modelInput = value
                },
                onSaveModel = ::saveModel,
                onResetModel = { tick(); modelInput = selectedProvider.defaultModel },
                keyEditorVisible = keyEditorVisible,
                onToggleKeyEditor = {
                    if (!isLoading) {
                        tick()
                        keyEditorVisible = !keyEditorVisible
                        keyInput = ""
                        keyNotice = ""
                    }
                },
                keyInput = keyInput,
                onKeyInputChange = { value ->
                    if (value.length <= AiApiKeyStore.MAX_KEY_LENGTH) keyInput = value
                },
                keyNotice = keyNotice,
                onSaveKey = ::saveKey,
                onDeleteKey = ::deleteKey,
            )
        } else {
            AiConversationContent(
                modifier = Modifier.fillMaxSize(),
                listState = listState,
                messages = messages,
                isLoading = isLoading,
                selectedProvider = selectedProvider,
                selectedModel = selectedModel,
                keyConfigured = keyConfigured,
                scriptMode = scriptMode,
                attachmentPanelVisible = attachmentPanelVisible,
                pendingImage = pendingImage,
                draft = draft,
                onOpenSettings = { tick(); attachmentPanelVisible = false; showSettings = true },
                onToggleScriptMode = {
                    tick()
                    val turningOn = !scriptMode
                    scriptMode = turningOn
                    if (turningOn) pendingImage = null
                    attachmentPanelVisible = false
                },
                onCamera = ::launchCamera,
                onGallery = ::launchGallery,
                onToggleAttachmentPanel = {
                    if (!isLoading) {
                        tick()
                        attachmentPanelVisible = !attachmentPanelVisible
                    }
                },
                onRemoveImage = {
                    tick()
                    pendingImage = null
                },
                onSubmit = ::submitDraft,
                onClearChat = ::clearChat,
                onAskApp = {
                    tick()
                    draft.edit { replace(0, length, "介绍一下 PocketBench") }
                },
            )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiConversationContent(
    modifier: Modifier,
    listState: LazyListState,
    messages: List<AiChatMessage>,
    isLoading: Boolean,
    selectedProvider: AiProvider,
    selectedModel: String,
    keyConfigured: Boolean,
    scriptMode: Boolean,
    attachmentPanelVisible: Boolean,
    pendingImage: AiChatImageAttachment?,
    draft: TextFieldState,
    onOpenSettings: () -> Unit,
    onToggleScriptMode: () -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onToggleAttachmentPanel: () -> Unit,
    onRemoveImage: () -> Unit,
    onSubmit: () -> Unit,
    onClearChat: () -> Unit,
    onAskApp: () -> Unit,
) {
    val cameraIcon = rememberVectorPainter(CouiIcons.Outlined.Camera)
    val moreIcon = rememberVectorPainter(CouiIcons.Outlined.AddCircle)
    val sendIcon = rememberVectorPainter(CouiIcons.Filled.Send)
    val hasDraft = draft.text.isNotBlank() || pendingImage != null

    LaunchedEffect(messages.size, isLoading) {
        val lastIndex = messages.size + if (isLoading) 1 else 0 - 1
        if (lastIndex >= 0) listState.animateScrollToItem(lastIndex)
    }
    var lastPendingImage by remember { mutableStateOf<AiChatImageAttachment?>(null) }
    LaunchedEffect(pendingImage) {
        if (pendingImage != null) lastPendingImage = pendingImage
    }

    Column(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlassCard {
                Item(
                    onClick = onOpenSettings,
                    icon = { PageItemIcon(CouiIcons.Filled.WandSpark, PageIconPurple) },
                    iconSize = 24.dp,
                    summary = {
                        Text(
                            text = "${selectedProvider.displayName} · $selectedModel",
                            kind = CouiTextKind.ItemSummary,
                        )
                    },
                    trailing = { GlassChevron() },
                ) {
                    Text(text = "当前模型", kind = CouiTextKind.ItemTitle)
                }
            }
            if (!keyConfigured || scriptMode) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!keyConfigured) {
                        Chip(onClick = onOpenSettings) {
                            Text(text = "未配置密钥 · 去配置", kind = CouiTextKind.Chip)
                        }
                    }
                    if (scriptMode) {
                        Chip(onClick = onToggleScriptMode) {
                            Text(text = "脚本检测中 ×", kind = CouiTextKind.Chip)
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (messages.isEmpty() && !isLoading) {
                item(key = "welcome") {
                    AiWelcomeState(
                        modifier = Modifier.animateItem(),
                        onAskApp = onAskApp,
                        onCamera = onCamera,
                        onScript = onToggleScriptMode,
                    )
                }
            }
            items(messages, key = { it.id }) { message ->
                AiMessageBubble(message = message, modifier = Modifier.animateItem())
            }
            if (isLoading) {
                item(key = "typing") {
                    AiTypingBubble(modifier = Modifier.animateItem())
                }
            }
        }

        AnimatedVisibility(
            visible = attachmentPanelVisible,
            enter = expandVertically(animationSpec = tween(240), expandFrom = Alignment.Bottom) +
                fadeIn(animationSpec = tween(180)),
            exit = shrinkVertically(animationSpec = tween(200), shrinkTowards = Alignment.Bottom) +
                fadeOut(animationSpec = tween(140)),
        ) {
            AiAttachmentPanel(
                messagesEmpty = messages.isEmpty(),
                isLoading = isLoading,
                scriptMode = scriptMode,
                onCamera = onCamera,
                onGallery = onGallery,
                onScriptMode = onToggleScriptMode,
                onSettings = onOpenSettings,
                onClear = onClearChat,
            )
        }

        AnimatedVisibility(
            visible = pendingImage != null,
            enter = expandVertically(animationSpec = tween(240), expandFrom = Alignment.Bottom) +
                fadeIn(animationSpec = tween(180)),
            exit = shrinkVertically(animationSpec = tween(200), shrinkTowards = Alignment.Bottom) +
                fadeOut(animationSpec = tween(140)),
        ) {
            val preview = pendingImage ?: lastPendingImage
            if (preview != null) {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .couiGlassPanel(shape = CouiShape(18.dp, 2.4f))
                                .padding(3.dp),
                        ) {
                            Image(
                                bitmap = preview.bitmap,
                                contentDescription = "待发送的图片",
                                modifier = Modifier.fillMaxSize().clip(CouiShape(15.dp, 2.2f)),
                                contentScale = ContentScale.Crop,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "已添加图片", kind = CouiTextKind.ItemTitle)
                            Text(text = "发送时会随问题一起交给模型", kind = CouiTextKind.ItemSummary)
                        }
                        Button(
                            onClick = onRemoveImage,
                            enabled = !isLoading,
                            style = CouiButtonStyle.Secondary,
                        ) {
                            Text(text = "移除", kind = CouiTextKind.Button, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }

        MessageInputBar(
            modifier = Modifier.fillMaxWidth(),
            state = draft,
            onSubmit = onSubmit,
            enabled = !isLoading,
            placeholder = when {
                scriptMode -> "粘贴需要检测的脚本…"
                pendingImage != null -> "问问我这张图片…"
                else -> "发消息或输入问题…"
            },
            leadingAction = CouiMessageInputAction(
                icon = cameraIcon,
                contentDescription = "拍照",
                onClick = onCamera,
                enabled = !isLoading,
            ),
            trailingAction = CouiMessageInputAction(
                icon = moreIcon,
                contentDescription = "更多功能",
                onClick = onToggleAttachmentPanel,
                enabled = !isLoading,
            ),
            primaryAction = if (hasDraft) {
                CouiMessageInputAction(
                    icon = sendIcon,
                    contentDescription = "发送",
                    onClick = onSubmit,
                    enabled = !isLoading && hasDraft,
                )
            } else {
                null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiWelcomeState(
    modifier: Modifier = Modifier,
    onAskApp: () -> Unit,
    onCamera: () -> Unit,
    onScript: () -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    GlassCard(modifier = modifier.padding(top = 12.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(80.dp).couiGlassPanel(shape = CouiShape(40.dp, 2.6f)),
                contentAlignment = Alignment.Center,
            ) {
                CouiIcon(
                    imageVector = CouiIcons.Filled.AI,
                    contentDescription = null,
                    modifier = Modifier.size(38.dp),
                    tint = PageIconPurple,
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "有什么可以帮你？",
                kind = CouiTextKind.ItemTitle,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "可以提问、拍照问图，也可以让我检测一段脚本。",
                kind = CouiTextKind.ItemSummary,
                color = colors.summary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(18.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Chip(onClick = onAskApp) {
                    Text(text = "介绍一下应用", kind = CouiTextKind.Chip)
                }
                Chip(onClick = onCamera) {
                    Text(text = "拍照问图", kind = CouiTextKind.Chip)
                }
                Chip(onClick = onScript) {
                    Text(text = "检测脚本", kind = CouiTextKind.Chip)
                }
            }
        }
    }
}

@Composable
private fun AiMessageBubble(
    message: AiChatMessage,
    modifier: Modifier = Modifier,
) {
    val isUser = message.fromUser
    val bubbleMaterial = CouiGlassPanelDefaults.material(
        dark = CouiTheme.isDark,
        themeTint = when {
            message.isError -> Color(0xFFFF453A)
            isUser -> PageIconBlue
            else -> Color.Transparent
        },
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!isUser) {
            AiAvatar(isUser = false)
            Spacer(Modifier.width(8.dp))
        }
        Column(
            modifier = Modifier.widthIn(max = 300.dp),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        ) {
            message.image?.let { image ->
                Box(
                    modifier = Modifier
                        .widthIn(max = 232.dp)
                        .couiGlassPanel(shape = CouiShape(22.dp, 2.6f))
                        .padding(5.dp),
                ) {
                    Image(
                        bitmap = image.bitmap,
                        contentDescription = "聊天图片",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 250.dp)
                            .clip(CouiShape(17.dp, 2f)),
                        contentScale = ContentScale.Fit,
                    )
                }
                if (message.text.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                }
            }
            if (message.text.isNotBlank()) {
                Box(
                    modifier = Modifier.couiGlassPanel(
                        shape = CouiShape(20.dp, 2.6f),
                        material = bubbleMaterial,
                    ),
                ) {
                    Text(
                        text = message.text,
                        kind = CouiTextKind.ItemSummary,
                        color = if (message.isError) Color(0xFFFF6B6B) else Color.Unspecified,
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp),
                    )
                }
            }
        }
        if (isUser) {
            Spacer(Modifier.width(8.dp))
            AiAvatar(isUser = true)
        }
    }
}

@Composable
private fun AiAvatar(isUser: Boolean) {
    Box(
        modifier = Modifier.size(34.dp).couiGlassPanel(shape = CouiShape(17.dp, 2.2f)),
        contentAlignment = Alignment.Center,
    ) {
        CouiIcon(
            imageVector = if (isUser) CouiIcons.Filled.UserCircle else CouiIcons.Filled.AI,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = if (isUser) PageIconBlue else PageIconPurple,
        )
    }
}

@Composable
private fun AiTypingBubble(modifier: Modifier = Modifier) {
    val colors = CouiPageDefaults.themeColors()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        AiAvatar(isUser = false)
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.couiGlassPanel(shape = CouiShape(20.dp, 2.6f))) {
            Text(
                text = "正在思考…",
                kind = CouiTextKind.ItemSummary,
                color = colors.summary,
                modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp),
            )
        }
    }
}

@Composable
private fun AiAttachmentPanel(
    messagesEmpty: Boolean,
    isLoading: Boolean,
    scriptMode: Boolean,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onScriptMode: () -> Unit,
    onSettings: () -> Unit,
    onClear: () -> Unit,
) {
    GlassGroup(
        title = "扩展功能",
        footer = "图片会先在本机压缩，再直接发送给当前服务商，不会上传到 PocketBench 服务器。",
    ) {
        Item(
            onClick = onCamera,
            enabled = !isLoading,
            icon = { PageItemIcon(CouiIcons.Filled.Camera, PageIconBlue) },
            iconSize = 24.dp,
        ) {
            Text(text = "拍照", kind = CouiTextKind.ItemTitle)
        }
        Item(
            onClick = onGallery,
            enabled = !isLoading,
            icon = { PageItemIcon(CouiIcons.Filled.Photo, PageIconGreen) },
            iconSize = 24.dp,
            summary = {
                Text(text = "调用系统照片选择器，无需存储权限", kind = CouiTextKind.ItemSummary)
            },
        ) {
            Text(text = "从相册选择", kind = CouiTextKind.ItemTitle)
        }
        Item(
            onClick = onScriptMode,
            enabled = !isLoading,
            icon = { PageItemIcon(CouiIcons.Filled.Scan, PageIconPurple) },
            iconSize = 24.dp,
        ) {
            Text(text = if (scriptMode) "关闭脚本检测模式" else "脚本检测模式", kind = CouiTextKind.ItemTitle)
        }
        Item(
            onClick = onSettings,
            enabled = !isLoading,
            icon = { PageItemIcon(CouiIcons.Filled.Setting, PageIconOrange) },
            iconSize = 24.dp,
        ) {
            Text(text = "模型与密钥设置", kind = CouiTextKind.ItemTitle)
        }
        Item(
            onClick = onClear,
            enabled = !isLoading && !messagesEmpty,
            icon = { PageItemIcon(CouiIcons.Filled.Delete, Color(0xFFFF453A)) },
            iconSize = 24.dp,
        ) {
            Text(text = "清空聊天记录", kind = CouiTextKind.ItemTitle)
        }
    }
}

@Composable
private fun AiSettingsContent(
    modifier: Modifier,
    selectedProvider: AiProvider,
    selectedModel: String,
    providerOptionsCount: Int,
    keyConfigured: Boolean,
    isLoading: Boolean,
    onBack: () -> Unit,
    onOpenProviderDialog: () -> Unit,
    modelEditorVisible: Boolean,
    onToggleModelEditor: () -> Unit,
    modelInput: String,
    onModelInputChange: (String) -> Unit,
    onSaveModel: () -> Unit,
    onResetModel: () -> Unit,
    keyEditorVisible: Boolean,
    onToggleKeyEditor: () -> Unit,
    keyInput: String,
    onKeyInputChange: (String) -> Unit,
    keyNotice: String,
    onSaveKey: () -> Unit,
    onDeleteKey: () -> Unit,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
    ) {
        GlassGroup {
            Item(
                onClick = onBack,
                icon = { PageItemIcon(CouiIcons.Filled.Back, PageIconBlue) },
                iconSize = 24.dp,
                trailing = { GlassChevron() },
            ) {
                Text(text = "返回聊天", kind = CouiTextKind.ItemTitle)
            }
        }

        GlassGroup(
            title = "模型服务",
            footer = "共 $providerOptionsCount 家服务商；API Key 使用 Android Keystore 加密，仅保存在本机。",
        ) {
            Item(
                onClick = onOpenProviderDialog,
                enabled = !isLoading,
                icon = { PageItemIcon(CouiIcons.Filled.WandSpark, PageIconPurple) },
                iconSize = 26.dp,
                summary = { Text(text = "选择服务商并配置对应密钥", kind = CouiTextKind.ItemSummary) },
                trailing = { Text(text = selectedProvider.displayName, kind = CouiTextKind.ItemSummary) },
            ) {
                Text(text = "服务提供商", kind = CouiTextKind.ItemTitle)
            }
            Item(
                onClick = onToggleModelEditor,
                enabled = !isLoading,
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
                onClick = onToggleKeyEditor,
                enabled = !isLoading,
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
                        onValueChange = onKeyInputChange,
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
                            onClick = onSaveKey,
                            enabled = keyInput.isNotBlank() && !isLoading,
                            style = CouiButtonStyle.Primary,
                        ) {
                            Text(text = "保存密钥", kind = CouiTextKind.Button, textAlign = TextAlign.Center)
                        }
                        if (keyConfigured) {
                            Button(
                                modifier = Modifier.weight(1f),
                                onClick = onDeleteKey,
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
                        onValueChange = onModelInputChange,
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
                            onClick = onSaveModel,
                            enabled = modelInput.isNotBlank() && !isLoading,
                            style = CouiButtonStyle.Primary,
                        ) {
                            Text(text = "保存模型", kind = CouiTextKind.Button, textAlign = TextAlign.Center)
                        }
                        Button(
                            modifier = Modifier.weight(1f),
                            onClick = onResetModel,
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
    }
}

private fun loadAiImageAttachment(context: Context, uri: Uri): Result<AiChatImageAttachment> = runCatching {
    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > 30 * 1024 * 1024) error("图片文件过大")
            output.write(buffer, 0, read)
        }
        output.toByteArray()
    } ?: error("无法读取所选图片")
    if (bytes.isEmpty()) error("图片内容为空")

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) error("无法解析这张图片")
    var sampleSize = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > 2560) sampleSize *= 2
    val decoded = BitmapFactory.decodeByteArray(
        bytes,
        0,
        bytes.size,
        BitmapFactory.Options().apply { inSampleSize = sampleSize },
    ) ?: error("无法解析这张图片")

    val matrix = Matrix()
    runCatching {
        val orientation = ExifInterface(ByteArrayInputStream(bytes))
            .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
        }
    }
    val oriented = if (!matrix.isIdentity) {
        Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    } else {
        decoded
    }
    val maxDimension = 1280
    val scale = minOf(1f, maxDimension.toFloat() / maxOf(oriented.width, oriented.height).toFloat())
    val scaled = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            oriented,
            (oriented.width * scale).roundToInt().coerceAtLeast(1),
            (oriented.height * scale).roundToInt().coerceAtLeast(1),
            true,
        )
    } else {
        oriented
    }
    val compressed = ByteArrayOutputStream()
    if (!scaled.compress(Bitmap.CompressFormat.JPEG, 82, compressed)) error("图片压缩失败")
    val outputBytes = compressed.toByteArray()
    if (outputBytes.isEmpty()) error("图片压缩失败")
    val preview = BitmapFactory.decodeByteArray(outputBytes, 0, outputBytes.size)?.asImageBitmap()
        ?: scaled.asImageBitmap()
    AiChatImageAttachment(
        base64 = Base64.encodeToString(outputBytes, Base64.NO_WRAP),
        mimeType = "image/jpeg",
        bitmap = preview,
    )
}