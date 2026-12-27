package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.theme.RaniSuccess
import com.example.ui.theme.RaniTextMuted
import com.example.ui.theme.RaniTextPrimary
import com.example.ui.theme.RaniTextSecondary
import com.example.ui.viewmodel.CodingViewModel
import com.example.ui.viewmodel.RaniViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    raniViewModel: RaniViewModel,
    codingViewModel: CodingViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val handleBack = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onBack()
    }
    BackHandler { handleBack() }

    var selectedTab by remember { mutableIntStateOf(0) }

    val chatMessages by raniViewModel.chatMessages.collectAsState()
    val userMemories by raniViewModel.userMemories.collectAsState()
    val learnedRules by raniViewModel.learnedRules.collectAsState()
    val savedSnippets by codingViewModel.savedSnippets.collectAsState()

    var showAddMemoryDialog by remember { mutableStateOf(false) }
    var newMemoryKey by remember { mutableStateOf("") }
    var newMemoryValue by remember { mutableStateOf("") }

    var showAddRuleDialog by remember { mutableStateOf(false) }
    var newRuleText by remember { mutableStateOf("") }
    var newRuleExample by remember { mutableStateOf("") }

    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "मेमोरी, नियम और .jsonl डेटासेट",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaniTextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = handleBack, modifier = Modifier.testTag("history_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "वापस", tint = RaniTextPrimary)
                    }
                },
                actions = {
                    when (selectedTab) {
                        1 -> IconButton(onClick = { showAddMemoryDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = "नई मेमोरी जोड़ें", tint = RaniElectricCyan)
                        }
                        2 -> IconButton(onClick = { showAddRuleDialog = true }, modifier = Modifier.testTag("add_rule_button")) {
                            Icon(Icons.Default.Add, contentDescription = "नया नियम जोड़ें", tint = RaniNeonPink)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = RaniDarkBackground)
            )
        },
        containerColor = RaniDarkBackground
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = RaniDeepSurface,
                contentColor = RaniNeonViolet,
                edgePadding = 8.dp,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = RaniElectricCyan
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("चैट (${chatMessages.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("मेमोरी (${userMemories.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("सीखे गए नियम (${learnedRules.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("कोड (${savedSnippets.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                )
            }

            when (selectedTab) {
                0 -> ChatHistoryTab(chatMessages, dateFormat)
                1 -> MemoryTab(
                    userMemories = userMemories,
                    onClearAll = {
                        raniViewModel.clearAllMemories()
                        Toast.makeText(context, "सभी यादें साफ़ हो गईं!", Toast.LENGTH_SHORT).show()
                    },
                    onDelete = {
                        raniViewModel.deleteMemory(it)
                        Toast.makeText(context, "मेमोरी हटाई गई", Toast.LENGTH_SHORT).show()
                    }
                )
                2 -> LearnedRulesTab(
                    rules = learnedRules,
                    onToggleActive = { raniViewModel.toggleRuleActive(it) },
                    onDelete = { raniViewModel.deleteRule(it) },
                    onExportJsonl = {
                        scope.launch {
                            val (shareIntent, count) = raniViewModel.buildJsonlShareIntent()
                            if (shareIntent != null && count > 0) {
                                Toast.makeText(context, "$count बातचीत .jsonl फ़ाइल में एक्सपोर्ट हुईं!", Toast.LENGTH_SHORT).show()
                                context.startActivity(Intent.createChooser(shareIntent, "LoRA डेटासेट शेयर करें (.jsonl)"))
                            } else {
                                Toast.makeText(context, "पहले कुछ जवाबों को 👍 या 'सुधारें' दें।", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
                3 -> SavedCodeTab(
                    snippets = savedSnippets,
                    onDelete = {
                        codingViewModel.deleteSnippet(it)
                        Toast.makeText(context, "कोड हटाया गया", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }

    if (showAddMemoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddMemoryDialog = false },
            containerColor = RaniDeepSurface,
            title = { Text("नई मेमोरी जोड़ें", color = RaniTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newMemoryKey,
                        onValueChange = { newMemoryKey = it },
                        placeholder = { Text("विषय (जैसे: मेरा नाम)", fontSize = 12.sp, color = RaniTextMuted) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = RaniTextPrimary, unfocusedTextColor = RaniTextPrimary)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = newMemoryValue,
                        onValueChange = { newMemoryValue = it },
                        placeholder = { Text("विवरण (जैसे: मोनू मीणा)", fontSize = 12.sp, color = RaniTextMuted) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = RaniTextPrimary, unfocusedTextColor = RaniTextPrimary)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newMemoryKey.isNotBlank() && newMemoryValue.isNotBlank()) {
                            raniViewModel.saveMemory(newMemoryKey, newMemoryValue)
                            newMemoryKey = ""
                            newMemoryValue = ""
                            showAddMemoryDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RaniElectricCyan)
                ) { Text("सेव करें", color = RaniDarkBackground, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddMemoryDialog = false }) { Text("रद्द करें", color = RaniTextSecondary) }
            }
        )
    }

    if (showAddRuleDialog) {
        AlertDialog(
            onDismissRequest = { showAddRuleDialog = false },
            containerColor = RaniDeepSurface,
            title = { Text("नया लहजा / नियम जोड़ें", color = RaniTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newRuleText,
                        onValueChange = { newRuleText = it },
                        placeholder = { Text("उदा: छोटे और दोस्ताना हिंदी वाक्य बोलो", fontSize = 12.sp, color = RaniTextMuted) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = RaniTextPrimary, unfocusedTextColor = RaniTextPrimary)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = newRuleExample,
                        onValueChange = { newRuleExample = it },
                        placeholder = { Text("उदाहरण जवाब (वैकल्पिक)", fontSize = 12.sp, color = RaniTextMuted) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = RaniTextPrimary, unfocusedTextColor = RaniTextPrimary)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newRuleText.isNotBlank()) {
                            raniViewModel.addManualRule(newRuleText, newRuleExample)
                            newRuleText = ""
                            newRuleExample = ""
                            showAddRuleDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RaniNeonPink)
                ) { Text("नियम जोड़ें", color = RaniDarkBackground, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddRuleDialog = false }) { Text("रद्द करें", color = RaniTextSecondary) }
            }
        )
    }
}

@Composable
private fun ChatHistoryTab(
    messages: List<com.example.data.model.ChatMessage>,
    dateFormat: SimpleDateFormat
) {
    if (messages.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("अभी तक कोई चैट इतिहास सेव नहीं है।", color = RaniTextSecondary, fontSize = 14.sp)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages.reversed(), key = { it.id }) { msg ->
                val isUser = msg.sender == "USER"
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(RaniDeepSurface)
                        .border(1.dp, RaniCardBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = if (isUser) "आप" else "रानी AI • ${msg.engineLabel.orEmpty()}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isUser) RaniElectricCyan else RaniNeonPink
                        )
                        Text(dateFormat.format(Date(msg.timestamp)), fontSize = 10.sp, color = RaniTextMuted)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(msg.text, fontSize = 13.sp, color = RaniTextPrimary)
                }
            }
        }
    }
}

@Composable
private fun MemoryTab(
    userMemories: List<com.example.data.model.UserMemory>,
    onClearAll: () -> Unit,
    onDelete: (com.example.data.model.UserMemory) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("सेव की गई यादें (${userMemories.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RaniTextSecondary)
            if (userMemories.isNotEmpty()) {
                TextButton(onClick = onClearAll) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = RaniHotPink, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("सब मिटाएं", fontSize = 11.sp, color = RaniHotPink)
                }
            }
        }
        if (userMemories.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("अभी कोई मेमोरी सेव नहीं है।", color = RaniTextSecondary, fontSize = 13.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(userMemories, key = { it.id }) { memory ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RaniDeepSurface)
                            .border(1.dp, RaniCardBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(memory.key, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RaniTextPrimary)
                            Text(memory.value, fontSize = 12.sp, color = RaniElectricCyan)
                        }
                        IconButton(onClick = { onDelete(memory) }) {
                            Icon(Icons.Default.Delete, contentDescription = "हटाएं", tint = RaniTextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LearnedRulesTab(
    rules: List<com.example.data.model.LearnedRule>,
    onToggleActive: (com.example.data.model.LearnedRule) -> Unit,
    onDelete: (com.example.data.model.LearnedRule) -> Unit,
    onExportJsonl: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Colab LoRA Export Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(RaniCardSurface)
                .border(1.dp, RaniNeonPink.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Text(
                text = "खुद का मॉडल अपग्रेड करें (.jsonl • Google Colab LoRA)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = RaniNeonPink
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "हर 👍 और 'सुधारें' वाली बातचीत ChatML .jsonl में सेव होती है। इसे Google Colab के मुफ़्त GPU पर ले जाकर Qwen 2.5 1.5B को LoRA फाइन-ट्यून कर सकते हैं।",
                fontSize = 11.sp,
                color = RaniTextSecondary,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RaniElectricCyan)
                    .clickable { onExportJsonl() }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("export_jsonl_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Download, contentDescription = ".jsonl एक्सपोर्ट", tint = RaniDarkBackground, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(".jsonl डेटासेट एक्सपोर्ट व शेयर करें", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RaniDarkBackground)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (rules.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "अभी कोई नियम नहीं जुड़ा है। किसी भी जवाब के नीचे 'सुधारें' दबाकर रानी को सिखाएं।",
                    color = RaniTextSecondary,
                    fontSize = 13.sp
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rules, key = { it.id }) { rule ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RaniDeepSurface)
                            .border(1.dp, if (rule.isActive) RaniSuccess.copy(alpha = 0.5f) else RaniCardBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rule.ruleInstruction, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = RaniTextPrimary)
                                if (rule.preferredReply.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("उदाहरण: ${rule.preferredReply}", fontSize = 11.sp, color = RaniElectricCyan)
                                }
                            }
                            Switch(
                                checked = rule.isActive,
                                onCheckedChange = { onToggleActive(rule) },
                                colors = SwitchDefaults.colors(checkedThumbColor = RaniDarkBackground, checkedTrackColor = RaniSuccess)
                            )
                            IconButton(onClick = { onDelete(rule) }) {
                                Icon(Icons.Default.Delete, contentDescription = "नियम हटाएं", tint = RaniHotPink, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedCodeTab(
    snippets: List<com.example.data.model.CodeSnippet>,
    onDelete: (com.example.data.model.CodeSnippet) -> Unit
) {
    if (snippets.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("अभी कोई कोड स्निपेट सेव नहीं है।", color = RaniTextSecondary, fontSize = 14.sp)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(snippets, key = { it.id }) { snippet ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(RaniCardSurface)
                        .border(1.dp, RaniCardBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(snippet.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = RaniTextPrimary)
                        IconButton(onClick = { onDelete(snippet) }) {
                            Icon(Icons.Default.Delete, contentDescription = "हटाएं", tint = RaniHotPink, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    CodeBlockView(code = snippet.code, language = snippet.language)
                }
            }
        }
    }
}
