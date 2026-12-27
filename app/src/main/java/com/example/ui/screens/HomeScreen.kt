package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.components.OrbState
import com.example.ui.components.RaniGlowingOrb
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

data class ActionCardItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val screen: Screen,
    val testTag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: RaniViewModel,
    onNavigate: (Screen) -> Unit
) {
    val context = LocalContext.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val orbState by viewModel.orbState.collectAsState()
    val speechState by viewModel.speechRecognizerHelper.speechState.collectAsState()
    val isSpeaking by viewModel.textToSpeechHelper.isSpeaking.collectAsState()
    val userSettings by viewModel.userSettings.collectAsState()
    val statusNotice by viewModel.statusNotice.collectAsState()
    val liveSpokenText by viewModel.speechRecognizerHelper.liveSpokenText.collectAsState()

    var quickInputText by remember { mutableStateOf("") }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startListening()
        } else {
            Toast.makeText(context, "आवाज़ से बात करने के लिए माइक्रोफ़ोन की अनुमति ज़रूरी है।", Toast.LENGTH_LONG).show()
        }
    }

    val handleMicClick = {
        if (orbState == OrbState.LISTENING) {
            viewModel.stopListening()
        } else if (isSpeaking) {
            viewModel.stopSpeaking()
        } else {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            if (hasPermission) {
                viewModel.startListening()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val quickActions = remember(userSettings.offlineMode) {
        listOf(
            ActionCardItem("रानी से बात करें", "ऑफ़लाइन वॉइस व स्मार्ट चैट", Icons.Default.ChatBubble, RaniNeonViolet, Screen.Chat, "action_talk"),
            ActionCardItem("ऐप्स खोलें", "फ़ोन के ऐप्स चलाएं", Icons.Default.Apps, RaniElectricCyan, Screen.AppLauncher, "action_apps"),
            ActionCardItem(
                if (userSettings.offlineMode) "ऑफ़लाइन संगीत" else "यूट्यूब संगीत",
                if (userSettings.offlineMode) "लोकल प्लेयर व मधुर धुनें" else "गाने खोजें व सुनें",
                Icons.Default.MusicNote,
                RaniHotPink,
                Screen.YouTubeMusic,
                "action_music"
            ),
            ActionCardItem("स्मार्ट होम IoT", "लाइट, एसी और उपकरण नियंत्रण", Icons.Default.Widgets, RaniElectricCyan, Screen.SmartHome, "action_smarthome"),
            ActionCardItem("कोडिंग असिस्टेंट", "ऑफ़लाइन कोड जेनरेटर", Icons.Default.Code, RaniNeonPink, Screen.CodingAssistant, "action_coding"),
            ActionCardItem("स्क्रीन टच व टूल्स", "टच, स्क्रॉल व ऐप में टाइपिंग", Icons.Default.Widgets, RaniElectricCyan, Screen.DeviceTools, "action_device"),
            ActionCardItem("टर्मक्स गाइड", "फ़ोन पर APK बनाएं", Icons.Default.Terminal, RaniNeonViolet, Screen.CodingAssistant, "action_termux"),
            ActionCardItem("मेमोरी व इतिहास", "पुरानी चैट व सेव बातें", Icons.Default.History, RaniNeonPink, Screen.History, "action_history"),
            ActionCardItem("सेटिंग्स व ब्रेन", "ऑफ़लाइन मोड व आवाज़", Icons.Default.Settings, RaniTextSecondary, Screen.Settings, "action_settings")
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(RaniNeonViolet, RaniElectricCyan, RaniNeonPink)
                                    )
                                )
                                .padding(2.dp)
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
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "रानी AI",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = RaniTextPrimary
                        )
                    }
                },
                actions = {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(RaniCardSurface)
                            .border(
                                1.dp,
                                if (userSettings.offlineMode) RaniSuccess else RaniCardBorder,
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (userSettings.offlineMode) "ऑफ़लाइन ब्रेन" else userSettings.modelName.replace("gemini-", ""),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (userSettings.offlineMode) RaniSuccess else RaniElectricCyan
                        )
                    }
                    IconButton(
                        onClick = { onNavigate(Screen.Settings) },
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "सेटिंग्स",
                            tint = RaniTextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = RaniDarkBackground
                )
            )
        },
        containerColor = RaniDarkBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            val rmsDb = (speechState as? SpeechState.Listening)?.rmsDb ?: 0f
            RaniGlowingOrb(
                state = orbState,
                rmsDb = rmsDb,
                onClick = handleMicClick
            )

            Spacer(modifier = Modifier.height(8.dp))

            val statusText = when (orbState) {
                OrbState.IDLE -> "नमस्ते! मैं रानी हूँ। ❤️"
                OrbState.LISTENING -> "मैं सुन रही हूँ... 🎙️"
                OrbState.THINKING -> "रानी सोच-समझ रही है... 🧠"
                OrbState.SPEAKING -> "रानी बोल रही है... 🔊"
            }

            Text(
                text = statusText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = RaniTextPrimary,
                textAlign = TextAlign.Center
            )

            Text(
                text = when (orbState) {
                    OrbState.IDLE -> if (userSettings.offlineMode) "ऑफ़लाइन स्मार्ट ब्रेन सक्रिय ⚡ बोलने के लिए गोले पर टैप करें या नीचे लिखें" else "बोलने के लिए गोले पर टैप करें या नीचे लिखें"
                    OrbState.LISTENING -> "कुछ भी बोलें, जैसे: 'समय क्या हुआ?', '250 का 15%', या 'AI क्या है?'"
                    OrbState.THINKING -> "रानी आपके सवाल को सोच और समझ रही है... 🧠"
                    OrbState.SPEAKING -> "रोकने के लिए गोले पर टैप करें"
                },
                fontSize = 12.sp,
                color = RaniTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )

            VoiceWaveVisualizer(
                isActive = orbState == OrbState.LISTENING || orbState == OrbState.SPEAKING,
                rmsDb = rmsDb,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            // Affection & Mood Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, RaniHotPink.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = RaniCardSurface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "❤️", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "रानी का स्नेह: 100% (हमसफ़र)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = RaniHotPink
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "बिना इंटरनेट के भी हर पल आपके साथ।",
                            fontSize = 11.sp,
                            color = RaniTextSecondary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RaniHotPink.copy(alpha = 0.2f))
                            .clickable {
                                viewModel.sendUserMessage("रानी, मुझे एक प्यारा संदेश सुनाओ।")
                                onNavigate(Screen.Chat)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "प्यारा संदेश ✨",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RaniHotPink
                        )
                    }
                }
            }

            if (liveSpokenText.isNotBlank() && (orbState == OrbState.LISTENING || orbState == OrbState.THINKING)) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(RaniDeepSurface)
                        .border(1.dp, RaniElectricCyan, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "“$liveSpokenText”",
                        fontSize = 13.sp,
                        color = RaniElectricCyan,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            AnimatedVisibility(
                visible = statusNotice != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                statusNotice?.let { notice ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(RaniDeepSurface)
                            .border(1.dp, RaniHotPink.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = notice,
                            color = RaniHotPink,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Quick Input Row (Mic + Text)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = quickInputText,
                    onValueChange = { quickInputText = it },
                    placeholder = { Text("रानी से कोई भी सवाल पूछें या कमांड दें...", fontSize = 13.sp, color = RaniTextMuted) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_text_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RaniDeepSurface,
                        unfocusedContainerColor = RaniDeepSurface,
                        focusedBorderColor = RaniNeonViolet,
                        unfocusedBorderColor = RaniCardBorder,
                        focusedTextColor = RaniTextPrimary,
                        unfocusedTextColor = RaniTextPrimary
                    ),
                    shape = RoundedCornerShape(24.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (quickInputText.isNotBlank()) {
                                val textToSend = quickInputText
                                quickInputText = ""
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                viewModel.sendUserMessage(textToSend)
                                onNavigate(Screen.Chat)
                            }
                        }
                    )
                )

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                if (orbState == OrbState.LISTENING) listOf(RaniElectricCyan, RaniNeonViolet)
                                else listOf(RaniNeonPink, RaniNeonViolet)
                            )
                        )
                        .clickable(onClick = handleMicClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (orbState == OrbState.LISTENING) Icons.Default.MicOff
                        else if (isSpeaking) Icons.Default.Stop
                        else Icons.Default.Mic,
                        contentDescription = "बोलकर पूछें",
                        tint = RaniDarkBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }

                if (quickInputText.isNotBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(RaniElectricCyan)
                            .clickable {
                                val textToSend = quickInputText
                                quickInputText = ""
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                viewModel.sendUserMessage(textToSend)
                                onNavigate(Screen.Chat)
                            },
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

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "कमांड्स और मुख्य सुविधाएं",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = RaniTextSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                userScrollEnabled = false
            ) {
                items(quickActions) { action ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, RaniCardBorder, RoundedCornerShape(16.dp))
                            .clickable { onNavigate(action.screen) }
                            .testTag(action.testTag),
                        colors = CardDefaults.cardColors(
                            containerColor = RaniCardSurface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(action.accentColor.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = action.icon,
                                    contentDescription = action.title,
                                    tint = action.accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = action.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = RaniTextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = action.subtitle,
                                fontSize = 11.sp,
                                color = RaniTextMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
