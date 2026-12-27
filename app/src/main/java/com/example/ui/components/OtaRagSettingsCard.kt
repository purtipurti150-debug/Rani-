package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RagKnowledgeChunk
import com.example.ui.theme.RaniCardBorder
import com.example.ui.theme.RaniCardSurface
import com.example.ui.theme.RaniDarkBackground
import com.example.ui.theme.RaniDeepSurface
import com.example.ui.theme.RaniElectricCyan
import com.example.ui.theme.RaniHotPink
import com.example.ui.theme.RaniNeonViolet
import com.example.ui.theme.RaniSuccess
import com.example.ui.theme.RaniTextMuted
import com.example.ui.theme.RaniTextPrimary
import com.example.ui.theme.RaniTextSecondary

@Composable
fun OtaRagSettingsCard(
    otaUrl: String,
    otaVersion: Int,
    wifiOnly: Boolean,
    isSyncing: Boolean,
    otaStatusText: String?,
    customSystemPrompt: String,
    ragChunks: List<RagKnowledgeChunk>,
    onOtaUrlAndWifiChange: (String, Boolean) -> Unit,
    onSyncClick: (String) -> Unit,
    onSaveCustomPrompt: (String) -> Unit,
    onAddLocalRag: (title: String, content: String, keywords: String) -> Unit,
    onDeleteRag: (RagKnowledgeChunk) -> Unit
) {
    var urlInput by remember(otaUrl) { mutableStateOf(otaUrl) }
    var promptInput by remember(customSystemPrompt) { mutableStateOf(customSystemPrompt) }
    var ragTitle by remember { mutableStateOf("") }
    var ragContent by remember { mutableStateOf("") }
    var ragKeywords by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(RaniCardSurface)
            .border(1.dp, RaniCardBorder, RoundedCornerShape(14.dp))
            .padding(14.dp)
            .testTag("ota_rag_settings_card")
    ) {
        Text(
            text = "OTA अपडेट (GitHub Raw / Google Drive / HTTPS JSON)",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = RaniTextPrimary
        )
        Text(
            text = "वर्तमान सिंक वर्जन: v$otaVersion • सिस्टम प्रॉम्प्ट, RAG डेटा और मॉडल लिंक सुरक्षित रूप से अपडेट करें।",
            fontSize = 11.sp,
            color = RaniTextSecondary
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = urlInput,
            onValueChange = {
                urlInput = it
                onOtaUrlAndWifiChange(it, wifiOnly)
            },
            placeholder = { Text("https://raw.githubusercontent.com/.../manifest.json", fontSize = 11.sp, color = RaniTextMuted) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ota_manifest_url_input"),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = RaniDarkBackground,
                unfocusedContainerColor = RaniDarkBackground,
                focusedBorderColor = RaniElectricCyan,
                unfocusedBorderColor = RaniCardBorder,
                focusedTextColor = RaniTextPrimary,
                unfocusedTextColor = RaniTextPrimary
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("केवल Wi-Fi पर डाउनलोड करें", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RaniTextPrimary)
                Text("मोबाइल डेटा बचाने के लिए चालू रखें", fontSize = 10.sp, color = RaniTextMuted)
            }
            Switch(
                checked = wifiOnly,
                onCheckedChange = { onOtaUrlAndWifiChange(urlInput, it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = RaniDarkBackground,
                    checkedTrackColor = RaniElectricCyan
                )
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(RaniElectricCyan)
                .clickable(enabled = !isSyncing) { onSyncClick(urlInput) }
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("ota_sync_now_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isSyncing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = RaniDarkBackground, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("सिंक हो रहा है...", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RaniDarkBackground)
                } else {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, tint = RaniDarkBackground, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("अभी OTA अपडेट जांचें", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RaniDarkBackground)
                }
            }
        }

        otaStatusText?.let { status ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = status,
                fontSize = 11.sp,
                color = if (status.startsWith("सफल")) RaniSuccess else RaniHotPink
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text("कस्टम सिस्टम प्रॉम्प्ट (दोनों इंजनों में लागू)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RaniTextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = promptInput,
            onValueChange = { promptInput = it },
            placeholder = { Text("वैकल्पिक: अपने निर्देश जोड़ें (उदा: मेरी हर बात को प्यार से हिंदी में समझाना)", fontSize = 11.sp, color = RaniTextMuted) },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_system_prompt_input"),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = RaniDarkBackground,
                unfocusedContainerColor = RaniDarkBackground,
                focusedBorderColor = RaniNeonViolet,
                unfocusedBorderColor = RaniCardBorder,
                focusedTextColor = RaniTextPrimary,
                unfocusedTextColor = RaniTextPrimary
            )
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(RaniNeonViolet.copy(alpha = 0.22f))
                .border(1.dp, RaniNeonViolet, RoundedCornerShape(10.dp))
                .clickable { onSaveCustomPrompt(promptInput) }
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("save_system_prompt_button"),
            contentAlignment = Alignment.Center
        ) {
            Text("सिस्टम प्रॉम्प्ट सेव करें", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RaniNeonViolet)
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text("लोकल RAG ज्ञानकोष (${ragChunks.size} नोट्स)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RaniTextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = ragTitle,
            onValueChange = { ragTitle = it },
            placeholder = { Text("शीर्षक (जैसे: मेरी दुकान का पता)", fontSize = 11.sp, color = RaniTextMuted) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = RaniDarkBackground,
                unfocusedContainerColor = RaniDarkBackground,
                focusedBorderColor = RaniElectricCyan,
                unfocusedBorderColor = RaniCardBorder,
                focusedTextColor = RaniTextPrimary,
                unfocusedTextColor = RaniTextPrimary
            )
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = ragContent,
            onValueChange = { ragContent = it },
            placeholder = { Text("जानकारी लिखें जो AI जवाब देते समय पढ़े...", fontSize = 11.sp, color = RaniTextMuted) },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = RaniDarkBackground,
                unfocusedContainerColor = RaniDarkBackground,
                focusedBorderColor = RaniElectricCyan,
                unfocusedBorderColor = RaniCardBorder,
                focusedTextColor = RaniTextPrimary,
                unfocusedTextColor = RaniTextPrimary
            )
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = ragKeywords,
                onValueChange = { ragKeywords = it },
                placeholder = { Text("कीवर्ड (कॉमा से अलग)", fontSize = 11.sp, color = RaniTextMuted) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = RaniDarkBackground,
                    unfocusedContainerColor = RaniDarkBackground,
                    focusedBorderColor = RaniElectricCyan,
                    unfocusedBorderColor = RaniCardBorder,
                    focusedTextColor = RaniTextPrimary,
                    unfocusedTextColor = RaniTextPrimary
                )
            )
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RaniElectricCyan)
                    .clickable(enabled = ragTitle.isNotBlank() && ragContent.isNotBlank()) {
                        onAddLocalRag(ragTitle, ragContent, ragKeywords)
                        ragTitle = ""
                        ragContent = ""
                        ragKeywords = ""
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = "RAG जोड़ें", tint = RaniDarkBackground, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("जोड़ें", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RaniDarkBackground)
                }
            }
        }

        if (ragChunks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            ragChunks.take(10).forEach { chunk ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(RaniDeepSurface)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${chunk.title} (${chunk.source})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RaniElectricCyan)
                        Text(chunk.content, fontSize = 10.sp, color = RaniTextSecondary, maxLines = 2)
                    }
                    IconButton(onClick = { onDeleteRag(chunk) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "RAG हटाएं", tint = RaniHotPink, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
