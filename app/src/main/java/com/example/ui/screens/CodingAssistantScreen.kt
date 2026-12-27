package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.CodeBlockView
import com.example.ui.components.LocalCodingBrainCard
import com.example.ui.theme.RaniCardBorder
import com.example.ui.theme.RaniCardSurface
import com.example.ui.theme.RaniDarkBackground
import com.example.ui.theme.RaniDeepSurface
import com.example.ui.theme.RaniElectricCyan
import com.example.ui.theme.RaniHotPink
import com.example.ui.theme.RaniNeonViolet
import com.example.ui.theme.RaniTextMuted
import com.example.ui.theme.RaniTextPrimary
import com.example.ui.theme.RaniTextSecondary
import com.example.ui.viewmodel.CodingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodingAssistantScreen(
    viewModel: CodingViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val handleBack = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onBack()
    }

    BackHandler {
        handleBack()
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBrainUri(uri)
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }

    val languages = listOf("Kotlin", "Termux/Bash", "Python", "Java", "JavaScript", "SQL", "C++")
    var selectedLanguage by remember { mutableStateOf("Kotlin") }
    var codePrompt by remember { mutableStateOf("") }

    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val brainStatus by viewModel.brainStatus.collectAsStateWithLifecycle()
    val generatedCode by viewModel.generatedCode.collectAsStateWithLifecycle()
    val activeSourceLabel by viewModel.activeSourceLabel.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

    val quickPrompts = listOf(
        "Jetpack Compose लॉगिन स्क्रीन या नोट्स कार्ड बनाएं",
        "Termux से Android APK बनाने की स्क्रिप्ट लिखें",
        "Android Room Database Entity & DAO कोड लिखें",
        "Python में फ़ाइल सॉर्ट करने वाली ऑटोमेशन स्क्रिप्ट बनाएं",
        "Kotlin MVVM ViewModel और StateFlow उदाहरण दें"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "कोडिंग ब्रेन (1B–1.5B) 💻",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaniTextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = handleBack,
                        modifier = Modifier.testTag("coding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "वापस",
                            tint = RaniTextPrimary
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
                .padding(innerPadding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = RaniDeepSurface,
                contentColor = RaniNeonViolet,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = RaniNeonViolet
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI कोड जेनरेटर", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("टर्मक्स बिल्ड गाइड", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                )
            }

            if (selectedTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    LocalCodingBrainCard(
                        status = brainStatus,
                        onSelectBrain = { viewModel.selectBrain(it) },
                        onSelectBackend = { viewModel.setPreferredBackend(it) },
                        onDownloadClick = { viewModel.downloadSelectedBrain() },
                        onCancelDownload = { viewModel.cancelDownload() },
                        onImportFileClick = {
                            filePickerLauncher.launch(arrayOf("*/*"))
                        },
                        onLoadClick = { viewModel.loadSelectedBrain() },
                        onUnloadClick = { viewModel.unloadBrain() },
                        onDeleteClick = { viewModel.deleteSelectedBrain() }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "प्रोग्रामिंग भाषा चुनें",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaniTextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        languages.forEach { lang ->
                            val isSelected = selectedLanguage == lang
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) RaniNeonViolet else RaniCardSurface)
                                    .border(
                                        1.dp,
                                        if (isSelected) RaniNeonViolet else RaniCardBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedLanguage = lang }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lang,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) RaniDarkBackground else RaniTextPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = codePrompt,
                        onValueChange = { codePrompt = it },
                        placeholder = {
                            Text(
                                "बताएं कि आपको किस काम के लिए कोड या बग फिक्स चाहिए...",
                                color = RaniTextMuted,
                                fontSize = 13.sp
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("coding_prompt_input"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RaniDeepSurface,
                            unfocusedContainerColor = RaniDeepSurface,
                            focusedBorderColor = RaniNeonViolet,
                            unfocusedBorderColor = RaniCardBorder,
                            focusedTextColor = RaniTextPrimary,
                            unfocusedTextColor = RaniTextPrimary
                        ),
                        minLines = 2,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (codePrompt.isNotBlank() && !isLoading) {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    viewModel.generateCode(codePrompt, selectedLanguage)
                                }
                            }
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isLoading && brainStatus.hasAnyLoadedBrain) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RaniHotPink.copy(alpha = 0.2f))
                                    .border(1.dp, RaniHotPink, RoundedCornerShape(12.dp))
                                    .clickable { viewModel.stopGeneration() }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("stop_code_generation_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Stop,
                                        contentDescription = "रोकें",
                                        tint = RaniHotPink,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "रोकें",
                                        color = RaniHotPink,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (brainStatus.hasAnyLoadedBrain) RaniElectricCyan else RaniNeonViolet
                                )
                                .clickable {
                                    if (isLoading) return@clickable
                                    if (codePrompt.isNotBlank()) {
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                        viewModel.generateCode(codePrompt, selectedLanguage)
                                    } else {
                                        Toast.makeText(context, "कृपया कोड का विवरण लिखें", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                                .testTag("generate_code_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = RaniDarkBackground,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (brainStatus.hasAnyLoadedBrain) "1.5B सोच रहा है..." else "तैयार हो रहा है...",
                                        color = RaniDarkBackground,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = "कोड बनाएं",
                                        tint = RaniDarkBackground,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    val btnLabel = when {
                                        brainStatus.hasAnyLoadedBrain -> "1.5B ब्रेन से कोड लिखें 🧠"
                                        userSettings.offlineMode -> "तुरंत ऑफ़लाइन कोड बनाएं ⚡"
                                        else -> "जेमिनी से कोड बनाएं"
                                    }
                                    Text(
                                        text = btnLabel,
                                        color = RaniDarkBackground,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "त्वरित उदाहरण",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaniTextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    quickPrompts.take(3).forEach { p ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RaniDeepSurface)
                                .border(1.dp, RaniCardBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    codePrompt = p
                                    viewModel.generateCode(p, selectedLanguage)
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(text = "✨ $p", fontSize = 12.sp, color = RaniTextPrimary)
                        }
                    }

                    errorMessage?.let { err ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(RaniHotPink.copy(alpha = 0.15f))
                                .border(1.dp, RaniHotPink, RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(text = "⚠️ $err", color = RaniHotPink, fontSize = 12.sp)
                        }
                    }

                    generatedCode?.takeIf { it.isNotBlank() }?.let { code ->
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "तैयार कोड ($selectedLanguage)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = RaniElectricCyan
                            )
                            activeSourceLabel?.let { src ->
                                Text(
                                    text = src,
                                    fontSize = 10.sp,
                                    color = RaniTextMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        CodeBlockView(
                            code = code,
                            language = selectedLanguage,
                            onSaveSnippet = {
                                viewModel.saveSnippet(
                                    title = codePrompt.take(40).ifBlank { "$selectedLanguage कोड" },
                                    language = selectedLanguage,
                                    code = code
                                )
                                Toast.makeText(context, "कोड मेमोरी में सेव हो गया! 💾", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }
            } else {
                TermuxGuideView()
            }
        }
    }
}

@Composable
fun TermuxGuideView() {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val steps = listOf(
        Pair("1. Termux इंस्टॉल व अपडेट करें", "pkg update && pkg upgrade -y\npkg install -y git curl wget openjdk-17 gradle"),
        Pair("2. स्टोरेज की अनुमति दें", "termux-setup-storage"),
        Pair("3. प्रोजेक्ट फ़ोल्डर में जाएं", "mkdir -p ~/projects && cd ~/projects\ngit clone <your_repo_url>\ncd <project_folder>"),
        Pair("4. Android टूल्स इंस्टॉल करें", "pkg install -y aapt apksigner dx"),
        Pair("5. Gradle से Debug APK बनाएं", "gradle assembleDebug\n# APK यहाँ बनेगा:\n# app/build/outputs/apk/debug/app-debug.apk"),
        Pair("6. फ़ोन में सीधे APK इंस्टॉल करें", "termux-open app/build/outputs/apk/debug/app-debug.apk")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(RaniElectricCyan.copy(alpha = 0.15f))
                .border(1.dp, RaniElectricCyan, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Column {
                Text(
                    text = "📱 टर्मक्स से सीधे फ़ोन पर एंड्रॉयड ऐप बनाएं!",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = RaniElectricCyan
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "नीचे दिए गए आसान कमांड्स कॉपी करके टर्मक्स में चलाएं:",
                    fontSize = 12.sp,
                    color = RaniTextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        steps.forEach { (title, command) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RaniDeepSurface)
                    .border(1.dp, RaniCardBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaniNeonViolet
                    )
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(command))
                            Toast.makeText(context, "कमांड कॉपी हो गया! 📋", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "कमांड कॉपी करें",
                            tint = RaniTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(RaniDarkBackground)
                        .padding(10.dp)
                ) {
                    Text(
                        text = command,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = RaniElectricCyan
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}
