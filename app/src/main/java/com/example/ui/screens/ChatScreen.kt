package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ChatMessage
import com.example.ui.components.VoiceWaveVisualizer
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: RaniViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

    val handleBack = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onBack()
    }

    BackHandler {
        handleBack()
    }

    val messages by viewModel.chatMessages.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val speechState by viewModel.speechRecognizerHelper.speechState.collectAsState()
    val isSpeaking by viewModel.textToSpeechHelper.isSpeaking.collectAsState()
    val userSettings by viewModel.userSettings.collectAsState()

    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickPrompts = remember {
        listOf(
            "WhatsApp खोलकर नमस्ते लिखो",
            "नीचे स्क्रॉल करो",
            "AI क्या है?",
            "250 का 15% कितना होगा?",
            "मेरे लिए कविता लिखो",
            "पढ़ाई में मन कैसे लगाएं?"
        )
    }

    LaunchedEffect(messages.size, isGenerating) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Stylish Glowing User Photo Logo inside Neon Ring
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(RaniNeonViolet, RaniElectricCyan, RaniNeonPink)
                                    )
                                )
                                .padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.user_logo_photo),
                                contentDescription = "ऐप लोगो",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "रानी AI • स्मार्ट चैट",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = RaniTextPrimary
                            )
                            Text(
                                text = when {
                                    isGenerating -> "🧠 सोच व समझ रही हूँ..."
                                    isSpeaking -> "🔊 बोल रही हूँ..."
                                    userSettings.offlineMode -> "⚡ 100% ऑफ़लाइन ब्रेन सक्रिय"
                                    else -> "☁️ जेमिनी क्लाउड मोड"
                                },
                                fontSize = 11.sp,
                                color = when {
                                    isGenerating -> RaniElectricCyan
                                    isSpeaking -> RaniNeonPink
                                    userSettings.offlineMode -> RaniSuccess
                                    else -> RaniTextSecondary
                                }
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = handleBack,
                        modifier = Modifier.testTag("chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "वापस",
                            tint = RaniTextPrimary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.setAutoSpeak(!userSettings.autoSpeakReplies) },
                        modifier = Modifier.testTag("toggle_voice_reply")
                    ) {
                        Icon(
                            imageVector = if (userSettings.autoSpeakReplies) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "आवाज़ चालू/बंद",
                            tint = if (userSettings.autoSpeakReplies) RaniElectricCyan else RaniTextMuted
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
                        onClick = {
                            viewModel.clearChatHistory()
                            Toast.makeText(context, "चैट इतिहास साफ़ हो गया! 🧹", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "चैट साफ़ करें",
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
                .background(
                    Brush.verticalGradient(
                        listOf(
                            RaniDarkBackground,
                            RaniDeepSurface.copy(alpha = 0.7f),
                            RaniDarkBackground
                        )
                    )
                )
                .padding(innerPadding)
        ) {
            // Audio wave bar when speaking or listening
            AnimatedVisibility(
                visible = isSpeaking || speechState is SpeechState.Listening,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RaniDeepSurface)
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val chatRmsDb = (speechState as? SpeechState.Listening)?.rmsDb ?: 0f
                    VoiceWaveVisualizer(isActive = true, rmsDb = chatRmsDb, barCount = 13, maxHeight = 18.dp)
                }
            }

            // Message Stream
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp, horizontal = 8.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            RaniNeonViolet.copy(alpha = 0.16f),
                                            RaniElectricCyan.copy(alpha = 0.10f)
                                        )
                                    )
                                )
                                .border(
                                    1.dp,
                                    Brush.linearGradient(listOf(RaniNeonViolet, RaniElectricCyan)),
                                    RoundedCornerShape(24.dp)
                                )
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(RaniNeonViolet, RaniElectricCyan, RaniNeonPink)
                                            )
                                        )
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
                                    text = "नमस्ते! रानी तैयार है ❤️",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RaniTextPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "अब मैं बिना इंटरनेट के भी आपके सवालों को सोच-समझकर, विश्लेषण करके हिंदी में सटीक जवाब दे सकती हूँ।",
                                    fontSize = 13.sp,
                                    color = RaniTextSecondary,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        onSpeak = { viewModel.speakMessage(msg.text) },
                        onCopy = {
                            clipboardManager.setText(AnnotatedString(msg.text))
                            Toast.makeText(context, "कॉपी हो गया! 📋", Toast.LENGTH_SHORT).show()
                        },
                        onExecuteAction = { type, data ->
                            viewModel.executeAction(type, data)
                        }
                    )
                }

                if (isGenerating) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(RaniCardSurface)
                                .border(
                                    1.dp,
                                    Brush.linearGradient(listOf(RaniElectricCyan, RaniNeonViolet)),
                                    RoundedCornerShape(18.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = RaniElectricCyan,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "रानी सोच रही है... 🧠✨",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RaniElectricCyan
                                )
                                Text(
                                    text = "आपके सवाल का मतलब और सही उत्तर तैयार किया जा रहा है",
                                    fontSize = 11.sp,
                                    color = RaniTextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Stylish Hindi Quick Suggestion Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPrompts.forEach { chipText ->
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(RaniCardSurface)
                            .border(1.dp, RaniNeonViolet.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                            .clickable { viewModel.sendUserMessage(chipText) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✨ $chipText",
                            fontSize = 12.sp,
                            color = RaniTextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Stylish Floating Input Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(RaniDeepSurface)
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(RaniNeonViolet.copy(alpha = 0.6f), RaniElectricCyan.copy(alpha = 0.6f))),
                        RoundedCornerShape(26.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isListening = speechState is SpeechState.Listening
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isListening) RaniElectricCyan else RaniCardSurface)
                        .border(1.dp, if (isListening) RaniElectricCyan else RaniCardBorder, CircleShape)
                        .clickable {
                            if (isListening) viewModel.stopListening() else viewModel.startListening()
                        }
                        .testTag("chat_mic_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "बोलकर लिखें",
                        tint = if (isListening) RaniDarkBackground else RaniElectricCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("रानी से कोई भी सवाल पूछें...", fontSize = 13.sp, color = RaniTextMuted) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field"),
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RaniDarkBackground,
                        unfocusedContainerColor = RaniDarkBackground,
                        focusedBorderColor = RaniElectricCyan.copy(alpha = 0.6f),
                        unfocusedBorderColor = RaniCardBorder,
                        focusedTextColor = RaniTextPrimary,
                        unfocusedTextColor = RaniTextPrimary
                    ),
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank()) {
                                val textToSend = inputText
                                inputText = ""
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                viewModel.sendUserMessage(textToSend)
                            }
                        }
                    )
                )

                Spacer(modifier = Modifier.width(6.dp))

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(RaniNeonViolet, RaniNeonPink, RaniElectricCyan))
                        )
                        .clickable {
                            if (inputText.isNotBlank()) {
                                val textToSend = inputText
                                inputText = ""
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                viewModel.sendUserMessage(textToSend)
                            }
                        }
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
            }
        }
    }
}

@Composable
fun ChatBubble(
    message: ChatMessage,
    onSpeak: () -> Unit,
    onCopy: () -> Unit,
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
                .fillMaxWidth(if (isUser) 0.82f else 0.90f)
                .clip(
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isUser) 20.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 20.dp
                    )
                )
                .background(
                    if (isUser) {
                        Brush.linearGradient(
                            listOf(RaniElectricCyan.copy(alpha = 0.22f), RaniNeonViolet.copy(alpha = 0.22f))
                        )
                    } else {
                        Brush.linearGradient(listOf(RaniDeepSurface, RaniCardSurface))
                    }
                )
                .border(
                    1.dp,
                    if (isUser) {
                        Brush.linearGradient(listOf(RaniElectricCyan.copy(alpha = 0.7f), RaniNeonViolet.copy(alpha = 0.5f)))
                    } else {
                        Brush.linearGradient(listOf(RaniNeonViolet.copy(alpha = 0.6f), RaniNeonPink.copy(alpha = 0.45f)))
                    },
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isUser) 20.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 20.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column {
                // Header row with photo avatar / badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isUser) {
                            Image(
                                painter = painterResource(id = R.drawable.user_logo_photo),
                                contentDescription = "आपकी फ़ोटो",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, RaniElectricCyan, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "आप",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = RaniElectricCyan
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(RaniNeonViolet, RaniNeonPink))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Psychology,
                                    contentDescription = null,
                                    tint = RaniDarkBackground,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "रानी AI ❤️",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = RaniNeonPink
                            )
                        }
                    }

                    if (!isUser) {
                        Row {
                            IconButton(onClick = onSpeak) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "सुनें",
                                    tint = RaniTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = onCopy) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "कॉपी करें",
                                    tint = RaniTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Collapsible Thinking Trace Pill
                if (!isUser && !message.thoughtSummary.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RaniElectricCyan.copy(alpha = 0.12f))
                            .border(1.dp, RaniElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .clickable { showThought = !showThought }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = RaniElectricCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showThought) "रानी की सोच छुपाएं" else "🧠 रानी की सोच (विश्लेषण देखें)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RaniElectricCyan
                        )
                        Spacer(modifier = Modifier.width(4.dp))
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RaniDarkBackground.copy(alpha = 0.75f))
                                .border(1.dp, RaniCardBorder, RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = message.thoughtSummary,
                                fontSize = 11.sp,
                                color = RaniTextSecondary,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = message.text,
                    fontSize = 14.sp,
                    color = RaniTextPrimary,
                    lineHeight = 21.sp
                )

                if (!isUser && message.actionType != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RaniNeonViolet.copy(alpha = 0.2f))
                            .border(1.dp, RaniNeonViolet, RoundedCornerShape(10.dp))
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
                                "OFFLINE_MUSIC" -> "ऑफ़लाइन संगीत चलाएं / रोकें 🎵"
                                "YOUTUBE" -> "गाना चलाएं 🎵"
                                "OPEN_APP" -> "ऐप खोलें 📱"
                                "DEVICE" -> if (message.actionData == "ACCESSIBILITY") "एक्सेसिबिलिटी सेटिंग्स खोलें 👆" else "सेटिंग्स खोलें ⚙️"
                                else -> "कार्य पूरा करें"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RaniElectricCyan
                        )
                    }
                }
            }
        }
    }
}
