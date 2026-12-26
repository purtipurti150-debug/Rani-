package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Send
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
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CodeBlockView
import com.example.ui.theme.RaniCardBorder
import com.example.ui.theme.RaniCardSurface
import com.example.ui.theme.RaniDarkBackground
import com.example.ui.theme.RaniDeepSurface
import com.example.ui.theme.RaniElectricCyan
import com.example.ui.theme.RaniHotPink
import com.example.ui.theme.RaniNeonPink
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

    var selectedTab by remember { mutableIntStateOf(0) }

    val languages = listOf("Kotlin", "Termux/Bash", "Python", "Java", "JavaScript", "SQL", "C++")
    var selectedLanguage by remember { mutableStateOf("Kotlin") }
    var codePrompt by remember { mutableStateOf("") }

    val userSettings by viewModel.userSettings.collectAsState()
    val generatedCode by viewModel.generatedCode.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    val quickPrompts = listOf(
        "Jetpack Compose Login Screen with animation",
        "Termux script to setup Android SDK and build APK",
        "Android Room Database Entity & DAO setup",
        "Python automation script for Telegram bot",
        "Retrofit API client with Coroutines & Moshi",
        "Termux package update and git clone commands"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Coding & Termux Assistant 💻",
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
                            contentDescription = "Back",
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
                            Text("AI Code Generator", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                            Text("Termux Build Guide", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                )
            }

            if (selectedTab == 0) {
                // Tab 1: AI Code Generator
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    // Language Selector Chips
                    Text(
                        text = "SELECT LANGUAGE",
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
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) RaniNeonViolet else RaniCardSurface)
                                    .border(
                                        1.dp,
                                        if (isSelected) RaniNeonViolet else RaniCardBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedLanguage = lang }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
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

                    // Input Field
                    OutlinedTextField(
                        value = codePrompt,
                        onValueChange = { codePrompt = it },
                        placeholder = { Text("Describe what code you want RANI to write...", color = RaniTextMuted, fontSize = 13.sp) },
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
                                if (codePrompt.isNotBlank()) {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    viewModel.generateCode(codePrompt, selectedLanguage)
                                }
                            }
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Generate Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(RaniNeonViolet)
                                .clickable {
                                    if (codePrompt.isNotBlank()) {
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                        viewModel.generateCode(codePrompt, selectedLanguage)
                                    } else {
                                        Toast.makeText(context, "Please enter a code prompt", Toast.LENGTH_SHORT).show()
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
                                    Text("Generating...", color = RaniDarkBackground, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                } else {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RaniDarkBackground, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (userSettings.offlineMode) "Generate Offline ⚡" else "Generate with Gemini",
                                        color = RaniDarkBackground,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }

                    // Quick Prompt Suggestions
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "QUICK SUGGESTIONS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaniTextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    quickPrompts.take(3).forEach { p ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RaniDeepSurface)
                                .border(1.dp, RaniCardBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    codePrompt = p
                                    viewModel.generateCode(p, selectedLanguage)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(text = "✨ $p", fontSize = 12.sp, color = RaniTextPrimary)
                        }
                    }

                    // Error Message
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

                    // Output Code Block
                    generatedCode?.let { code ->
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "GENERATED CODE ($selectedLanguage)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RaniElectricCyan
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        CodeBlockView(
                            code = code,
                            language = selectedLanguage,
                            onSaveSnippet = {
                                viewModel.saveSnippet(
                                    title = codePrompt.take(40),
                                    language = selectedLanguage,
                                    code = code
                                )
                                Toast.makeText(context, "Snippet saved to memory! 💾", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }
            } else {
                // Tab 2: Termux Android Build Guide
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
        Pair("1. Install Termux & Update Repositories", "pkg update && pkg upgrade -y\npkg install -y git curl wget openjdk-17 gradle"),
        Pair("2. Grant Storage Access to Termux", "termux-setup-storage"),
        Pair("3. Clone or Create your Android Project", "mkdir -p ~/projects && cd ~/projects\ngit clone <your_repo_url>\ncd <project_folder>"),
        Pair("4. Install Android Command Line Tools in Termux", "pkg install -y aapt apksigner dx\n# Or use prebuilt Termux Android SDK"),
        Pair("5. Build Debug APK using Gradle", "gradle assembleDebug\n# The APK will be generated at:\n# app/build/outputs/apk/debug/app-debug.apk"),
        Pair("6. Install APK Directly to Phone from Termux", "termux-open app/build/outputs/apk/debug/app-debug.apk")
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
                    text = "📱 Build Android Apps Directly in Termux!",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = RaniElectricCyan
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Aap Claude ya Gemini se code generate karke Termux mein directly build kar sakte hain. Ye steps follow karein:",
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
                            Toast.makeText(context, "Command copied! 📋", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy command",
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
