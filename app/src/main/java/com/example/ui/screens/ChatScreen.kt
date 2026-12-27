package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AiRoutingMode
import com.example.data.model.ChatMessage
import com.example.data.model.ResponseLengthMode
import com.example.ui.components.FeedbackCorrectionDialog
import com.example.ui.components.LiveVoiceCallOverlay
import com.example.ui.components.MarkdownMessageText
import com.example.ui.components.RaniWorkspaceDrawer
import com.example.ui.components.VoiceWaveVisualizer
import com.example.ui.navigation.Screen
import com.example.ui.theme.RaniCardBorder
import com.example.ui.theme.RaniCardSurface
import com.example.ui.theme.RaniDarkBackground
import com.example.ui.theme.RaniDeepSurface
import com.example.ui.theme.RaniElectricCyan
import com.example.ui.theme.RaniHotPink
import com.example.ui.theme.RaniNeonPink
import com.example.ui.theme.RaniNeonViolet
import com.example.ui.theme.RaniSuccess
import com.example.ui.theme.RaniTextMuted
import com.example.ui.theme.RaniTextPrimary
import com.example.ui.theme.RaniTextSecondary
import com.example.ui.viewmodel.RaniViewModel
import com.example.voice.SpeechState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: RaniViewModel,
    onNavigate: (Screen) -> Unit = {},
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val messages by viewModel.chatMessages.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val currentSessionId by viewModel.currentSessionId.collectAsState()
    val learnedRules by viewModel.learnedRules.collectAsState()
    val userMemories by viewModel.userMemories.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val streamingDraft by viewModel.streamingDraft.collectAsState()
    val speechState by viewModel.speechRecognizerHelper.speechState.collectAsState()
    val liveSpokenText by viewModel.speechRecognizerHelper.liveSpokenText.collectAsState()
    val isSpeaking by viewModel.textToSpeechHelper.isSpeaking.collectAsState()
    val userSettings by viewModel.userSettings.collectAsState()
    val localBrainStatus by viewModel.localBrainStatus.collectAsState()
    val isLiveCallActive by viewModel.isLiveCallActive.collectAsState()
    val isCallMicMuted by viewModel.isCallMicMuted.collectAsState()
    val lastRaniCallLine by viewModel.lastRaniCallLine.collectAsState()
    val orbState by viewModel.orbState.collectAsState()
    val statusNotice by viewModel.statusNotice.collectAsState()

    var inputText by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var showModeMenu by remember { mutableStateOf(false) }
    var correctingMessage by remember { mutableStateOf<ChatMessage?>(null) }

    val listState = rememberLazyListState()

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
        }
    }

    val engineBadge = remember(userSettings.aiRoutingMode, userSettings.modelName, localBrainStatus.loadedBrainId) {
        viewModel.activeEngineBadge()
    }

    LaunchedEffect(statusNotice) {
        statusNotice?.let { note ->
            Toast.makeText(context, note, Toast.LENGTH_SHORT).show()
            viewModel.clearStatusNotice()
        }
    }

    LaunchedEffect(messages.size, isGenerating, streamingDraft.length) {
        val total = messages.size + if (isGenerating) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val starterPrompts = remember {
        listOf(
            "मुझे Python में एक छोटा गेम कोड दो",
            "WhatsApp खोलकर नमस्ते लिखो",
            "आज मेरा मन थोड़ा उदास है, मुझसे बात करो",
            "250 का 15% कितना होगा?"
        )
    }

    val dispatchSend = {
        val textToSend = inputText
        val imgToSend = selectedImageUri
        if (textToSend.isNotBlank() || imgToSend != null) {
            inputText = ""
            selectedImageUri = null
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            viewModel.sendUserMessage(textToSend, imgToSend)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                RaniWorkspaceDrawer(
                    sessions = sessions,
                    currentSessionId = currentSessionId,
                    activeEngineBadge = engineBadge,
                    learnedRulesCount = learnedRules.count { it.isActive },
                    onNewChat = {
                        viewModel.startNewSession()
                        scope.launch { drawerState.close() }
                    },
                    onSelectSession = { sid ->
                        viewModel.selectSession(sid)
                        scope.launch { drawerState.close() }
                    },
                    onDeleteSession = { sid -> viewModel.deleteSession(sid) },
                    onNavigate = { target ->
                        scope.launch { drawerState.close() }
                        onNavigate(target)
                    },
                    onExportJsonl = {
                        scope.launch {
                            drawerState.close()
                            val (shareIntent, count) = viewModel.buildJsonlShareIntent()
                            if (shareIntent != null && count > 0) {
                                Toast.makeText(context, "$count अच्छी/सुधारी गई बातचीत एक्सपोर्ट हुईं!", Toast.LENGTH_SHORT).show()
                                context.startActivity(android.content.Intent.createChooser(shareIntent, "LoRA डेटासेट शेयर करें (.jsonl)"))
                            } else {
                                Toast.makeText(context, "पहले कुछ जवाबों को 👍 या 'सुधारें' दें।", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
            }
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        navigationIcon = {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("chat_drawer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = "मेन्यू खोलें",
                                    tint = RaniTextPrimary
                                )
                            }
                        },
                        title = {
                            Box {
                                Row(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(RaniCardSurface)
                                        .border(1.dp, RaniCardBorder, RoundedCornerShape(22.dp))
                                        .clickable { showModeMenu = true }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("chat_mode_switcher"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = userSettings.aiRoutingMode.shortBadge,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when (userSettings.aiRoutingMode) {
                                            AiRoutingMode.ONLINE_ONLY -> RaniElectricCyan
                                            AiRoutingMode.LOCAL_ONLY -> RaniSuccess
                                            AiRoutingMode.AUTO_HYBRID -> RaniNeonPink
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ExpandMore,
                                        contentDescription = "मोड बदलें",
                                        tint = RaniTextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showModeMenu,
                                    onDismissRequest = { showModeMenu = false },
                                    modifier = Modifier.background(RaniDeepSurface)
                                ) {
                                    AiRoutingMode.entries.forEach { mode ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = mode.titleHindi,
                                                    color = if (mode == userSettings.aiRoutingMode) RaniElectricCyan else RaniTextPrimary,
                                                    fontSize = 13.sp
                                                )
                                            },
                                            onClick = {
                                                viewModel.setAiRoutingMode(mode)
                                                showModeMenu = false
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "🧠 मेमोरी: ${userMemories.size} | नियम: ${learnedRules.count { it.isActive }}",
                                                color = RaniNeonPink,
                                                fontSize = 12.sp
                                            )
                                        },
                                        onClick = {
                                            showModeMenu = false
                                            onNavigate(Screen.History)
                                        }
                                    )
                                }
                            }
                        },
                        actions = {
                            // Short/Fast vs Detailed/Friendly Toggle Pill
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        val next = if (userSettings.responseLengthMode == ResponseLengthMode.SHORT_FAST) {
                                            ResponseLengthMode.DETAILED_FRIENDLY
                                        } else {
                                            ResponseLengthMode.SHORT_FAST
                                        }
                                        viewModel.setResponseLengthMode(next)
                                    }
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (userSettings.responseLengthMode == ResponseLengthMode.SHORT_FAST) "छोटा" else "डिटेल",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RaniElectricCyan
                                )
                            }

                            if (isSpeaking) {
                                IconButton(
                                    onClick = { viewModel.stopSpeaking() },
                                    modifier = Modifier.testTag("stop_speaking_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Stop,
                                        contentDescription = "आवाज़ रोकें",
                                        tint = RaniHotPink
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onNavigate(Screen.Settings) },
                                modifier = Modifier.testTag("chat_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "सेटिंग्स",
                                    tint = RaniTextSecondary
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = RaniDarkBackground)
                    )
                },
                containerColor = RaniDarkBackground
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(RaniDarkBackground)
                        .padding(innerPadding)
                        .imePadding()
                ) {
                    // Subtle Voice Wave Bar while speaking / listening
                    AnimatedVisibility(visible = isSpeaking || speechState is SpeechState.Listening) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(RaniDeepSurface)
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val rmsDb = (speechState as? SpeechState.Listening)?.rmsDb ?: 0f
                            VoiceWaveVisualizer(isActive = true, rmsDb = rmsDb, barCount = 13, maxHeight = 18.dp)
                        }
                    }

                    // Main Chat Canvas
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (messages.isEmpty()) {
                            item {
                                EmptyChatHeroCard(
                                    activeEngineBadge = engineBadge,
                                    memoryCount = userMemories.size,
                                    rulesCount = learnedRules.count { it.isActive },
                                    starterPrompts = starterPrompts,
                                    onPromptClick = { viewModel.sendUserMessage(it) },
                                    onOpenModels = { onNavigate(Screen.CodingAssistant) },
                                    onOpenSettings = { onNavigate(Screen.Settings) }
                                )
                            }
                        }

                        items(messages, key = { it.id }) { msg ->
                            ChatBubble(
                                message = msg,
                                onSpeak = { viewModel.speakMessage(msg.text) },
                                onCopy = {
                                    clipboardManager.setText(AnnotatedString(msg.text))
                                    Toast.makeText(context, "कॉपी हो गया!", Toast.LENGTH_SHORT).show()
                                },
                                onLike = {
                                    viewModel.markMessageLiked(msg)
                                    Toast.makeText(context, "पसंद किया! यह .jsonl डेटासेट में सुरक्षित हुआ।", Toast.LENGTH_SHORT).show()
                                },
                                onDislike = {
                                    viewModel.markMessageDisliked(msg)
                                    Toast.makeText(context, "नोट किया गया। बेहतर नियम के लिए 'सुधारें' दबाएं।", Toast.LENGTH_SHORT).show()
                                },
                                onCorrect = { correctingMessage = msg },
                                onExecuteAction = { type, data ->
                                    when (type) {
                                        "OPEN_MODELS" -> onNavigate(Screen.CodingAssistant)
                                        "OPEN_SETTINGS" -> onNavigate(Screen.Settings)
                                        else -> viewModel.executeAction(type, data)
                                    }
                                }
                            )
                        }

                        if (isGenerating) {
                            item {
                                StreamingThinkingBubble(draftText = streamingDraft)
                            }
                        }
                    }

                    // Attached Image Preview Chip
                    selectedImageUri?.let { uri ->
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(RaniCardSurface)
                                .border(1.dp, RaniElectricCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UriThumbnail(uri = uri, sizeDp = 34)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("छवि संलग्न है", fontSize = 12.sp, color = RaniTextPrimary)
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { selectedImageUri = null },
                                modifier = Modifier.testTag("clear_attached_image_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "छवि हटाएं",
                                    tint = RaniHotPink,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // ChatGPT-style Bottom Input Dock
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(RaniDeepSurface)
                            .border(1.dp, RaniCardBorder, RoundedCornerShape(28.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Zero-permission Photo Picker Attach Button
                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("chat_attach_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AttachFile,
                                contentDescription = "छवि चुनें",
                                tint = RaniTextSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text("रानी से पूछें...", fontSize = 14.sp, color = RaniTextMuted)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input_field"),
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = RaniDeepSurface,
                                unfocusedContainerColor = RaniDeepSurface,
                                focusedBorderColor = RaniDeepSurface,
                                unfocusedBorderColor = RaniDeepSurface,
                                focusedTextColor = RaniTextPrimary,
                                unfocusedTextColor = RaniTextPrimary
                            ),
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { dispatchSend() })
                        )

                        val isListening = speechState is SpeechState.Listening
                        IconButton(
                            onClick = {
                                if (isListening) viewModel.stopListening() else viewModel.startListening()
                            },
                            modifier = Modifier.testTag("chat_mic_button")
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = "बोलकर लिखें",
                                tint = if (isListening) RaniHotPink else RaniElectricCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        if (inputText.isNotBlank() || selectedImageUri != null) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(RaniNeonViolet, RaniElectricCyan)))
                                    .clickable { dispatchSend() }
                                    .testTag("chat_send_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "भेजें",
                                    tint = RaniDarkBackground,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            // 1-Tap Live Emotional Voice Call Button
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(RaniNeonViolet, RaniNeonPink, RaniElectricCyan)))
                                    .clickable { viewModel.startLiveCall() }
                                    .testTag("chat_live_call_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = "लाइव आवाज़ कॉल शुरू करें",
                                    tint = RaniDarkBackground,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-Screen Live Emotional Voice Call Overlay
        if (isLiveCallActive) {
            val rmsDb = (speechState as? SpeechState.Listening)?.rmsDb ?: 0f
            LiveVoiceCallOverlay(
                orbState = orbState,
                rmsDb = rmsDb,
                liveSpokenText = liveSpokenText,
                lastRaniLine = lastRaniCallLine,
                activeEngineLabel = engineBadge,
                lengthMode = userSettings.responseLengthMode,
                isMicMuted = isCallMicMuted,
                onInterruptAndListen = { viewModel.interruptAndListen() },
                onToggleMute = { viewModel.toggleCallMute() },
                onToggleLengthMode = {
                    val next = if (userSettings.responseLengthMode == ResponseLengthMode.SHORT_FAST) {
                        ResponseLengthMode.DETAILED_FRIENDLY
                    } else {
                        ResponseLengthMode.SHORT_FAST
                    }
                    viewModel.setResponseLengthMode(next)
                },
                onEndCall = { viewModel.endLiveCall() }
            )
        }

        // Correction ("ऐसे नहीं, ऐसे बोलो") Dialog
        correctingMessage?.let { targetMsg ->
            FeedbackCorrectionDialog(
                originalReplyPreview = targetMsg.text,
                onDismiss = { correctingMessage = null },
                onSaveCorrection = { rule, preferred ->
                    viewModel.submitCorrectionRule(targetMsg, rule, preferred)
                    correctingMessage = null
                    Toast.makeText(context, "नियम सेव हो गया! अगली बार इसी लहजे में बोलूँगी।", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

@Composable
private fun EmptyChatHeroCard(
    activeEngineBadge: String,
    memoryCount: Int,
    rulesCount: Int,
    starterPrompts: List<String>,
    onPromptClick: (String) -> Unit,
    onOpenModels: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 22.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(74.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(RaniNeonViolet, RaniElectricCyan, RaniNeonPink)))
                .padding(3.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.user_logo_photo),
                contentDescription = "रानी लोगो",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "आज मैं आपकी क्या मदद करूँ?",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = RaniTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "$activeEngineBadge • मेमोरी: $memoryCount • नियम: $rulesCount",
            fontSize = 11.sp,
            color = RaniElectricCyan,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            QuickSetupPill(label = "मॉडल लोड करें", onClick = onOpenModels, accent = RaniElectricCyan)
            QuickSetupPill(label = "API / OTA सेटिंग्स", onClick = onOpenSettings, accent = RaniNeonViolet)
        }

        Spacer(modifier = Modifier.height(18.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            starterPrompts.forEach { prompt ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(RaniCardSurface)
                        .border(1.dp, RaniCardBorder, RoundedCornerShape(14.dp))
                        .clickable { onPromptClick(prompt) }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(text = prompt, fontSize = 13.sp, color = RaniTextPrimary)
                }
            }
        }
    }
}

@Composable
private fun QuickSetupPill(
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accent)
    }
}

@Composable
private fun StreamingThinkingBubble(draftText: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .clip(RoundedCornerShape(18.dp))
            .background(RaniCardSurface)
            .border(1.dp, Brush.linearGradient(listOf(RaniElectricCyan, RaniNeonViolet)), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = RaniElectricCyan,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (draftText.isBlank()) "सोच व समझ रही हूँ..." else "लिख रही हूँ...",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = RaniElectricCyan
            )
        }
        if (draftText.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            MarkdownMessageText(markdown = draftText)
        }
    }
}

@Composable
fun ChatBubble(
    message: ChatMessage,
    onSpeak: () -> Unit,
    onCopy: () -> Unit,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onCorrect: () -> Unit,
    onExecuteAction: (String, String?) -> Unit
) {
    val isUser = message.sender == "USER"
    var showThought by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(if (isUser) 0.84f else 0.95f)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .background(if (isUser) RaniCardSurface else RaniDeepSurface)
                .border(
                    1.dp,
                    if (isUser) RaniElectricCyan.copy(alpha = 0.45f) else RaniCardBorder,
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column {
                // Header: Sender & Real Engine Label
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isUser) "आप" else "रानी AI",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isUser) RaniElectricCyan else RaniNeonPink
                    )
                    if (!isUser && !message.engineLabel.isNullOrBlank()) {
                        Text(
                            text = message.engineLabel,
                            fontSize = 10.sp,
                            color = RaniTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Attached Image Thumbnail (for user messages)
                if (isUser && !message.imageUri.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    UriThumbnail(uri = Uri.parse(message.imageUri), sizeDp = 120)
                }

                // Collapsible Thinking Trace
                if (!isUser && !message.thoughtSummary.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RaniElectricCyan.copy(alpha = 0.1f))
                            .border(1.dp, RaniElectricCyan.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .clickable { showThought = !showThought }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Psychology, contentDescription = null, tint = RaniElectricCyan, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showThought) "विश्लेषण छुपाएं" else "विश्लेषण देखें",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RaniElectricCyan
                        )
                        Icon(
                            imageVector = if (showThought) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = RaniElectricCyan,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    AnimatedVisibility(
                        visible = showThought,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Text(
                            text = message.thoughtSummary,
                            fontSize = 11.sp,
                            color = RaniTextSecondary,
                            lineHeight = 16.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RaniDarkBackground)
                                .padding(8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (isUser) {
                    Text(
                        text = message.text,
                        fontSize = 14.sp,
                        color = RaniTextPrimary,
                        lineHeight = 20.sp
                    )
                } else {
                    MarkdownMessageText(markdown = message.text)
                }

                // Action Button (OPEN_MODELS / OPEN_SETTINGS / YOUTUBE / etc.)
                if (!isUser && message.actionType != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(RaniNeonViolet.copy(alpha = 0.2f))
                            .border(1.dp, RaniNeonViolet, RoundedCornerShape(12.dp))
                            .clickable { onExecuteAction(message.actionType, message.actionData) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (message.actionType) {
                                "YOUTUBE", "OFFLINE_MUSIC" -> Icons.Default.PlayArrow
                                else -> Icons.AutoMirrored.Filled.Launch
                            },
                            contentDescription = "कार्य चलाएं",
                            tint = RaniElectricCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (message.actionType) {
                                "OPEN_MODELS" -> "लोकल मॉडल चुनें / लोड करें"
                                "OPEN_SETTINGS" -> "API सेटिंग्स खोलें"
                                "OFFLINE_MUSIC" -> "ऑफ़लाइन संगीत चलाएं / रोकें"
                                "YOUTUBE" -> "यूट्यूब पर चलाएं"
                                "OPEN_APP" -> "ऐप खोलें"
                                "DEVICE" -> if (message.actionData == "ACCESSIBILITY") "एक्सेसिबिलिटी खोलें" else "सेटिंग्स खोलें"
                                else -> "पूरा करें"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RaniElectricCyan
                        )
                    }
                }

                // AI Response Feedback Row (Copy | Speak | Like | Dislike | सुधारें) — all 48dp touch targets
                if (!isUser) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onCopy, modifier = Modifier.testTag("msg_copy_${message.id}")) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "कॉपी करें", tint = RaniTextSecondary, modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = onSpeak, modifier = Modifier.testTag("msg_speak_${message.id}")) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "सुनें", tint = RaniTextSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onLike, modifier = Modifier.testTag("msg_like_${message.id}")) {
                            val liked = message.feedbackState == ChatMessage.FEEDBACK_LIKED
                            Icon(
                                imageVector = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                contentDescription = "पसंद आया",
                                tint = if (liked) RaniSuccess else RaniTextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        IconButton(onClick = onDislike, modifier = Modifier.testTag("msg_dislike_${message.id}")) {
                            val disliked = message.feedbackState == ChatMessage.FEEDBACK_DISLIKED
                            Icon(
                                imageVector = if (disliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                                contentDescription = "पसंद नहीं आया",
                                tint = if (disliked) RaniHotPink else RaniTextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onCorrect() }
                                .padding(horizontal = 8.dp)
                                .testTag("msg_correct_${message.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val corrected = message.feedbackState == ChatMessage.FEEDBACK_CORRECTED
                            Icon(
                                imageVector = Icons.Default.EditNote,
                                contentDescription = "सुधारें",
                                tint = if (corrected) RaniElectricCyan else RaniNeonPink,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (corrected) "सुधारा गया" else "सुधारें",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (corrected) RaniElectricCyan else RaniNeonPink
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UriThumbnail(uri: Uri, sizeDp: Int) {
    val context = LocalContext.current
    var bitmap by remember(uri) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uri) {
        bitmap = withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                }
            } catch (_: Exception) {
                null
            }
        }
    }
    bitmap?.let { img ->
        Image(
            bitmap = img,
            contentDescription = "संलग्न छवि",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, RaniCardBorder, RoundedCornerShape(10.dp))
        )
    }
}
