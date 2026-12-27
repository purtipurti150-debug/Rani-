package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.RaniCardBorder
import com.example.ui.theme.RaniDarkBackground
import com.example.ui.theme.RaniDeepSurface
import com.example.ui.theme.RaniElectricCyan
import com.example.ui.theme.RaniTextMuted
import com.example.ui.theme.RaniTextPrimary
import com.example.ui.theme.RaniTextSecondary

@Composable
fun FeedbackCorrectionDialog(
    originalReplyPreview: String,
    onDismiss: () -> Unit,
    onSaveCorrection: (ruleInstruction: String, preferredReply: String) -> Unit
) {
    var ruleText by remember { mutableStateOf("") }
    var preferredReply by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RaniDeepSurface,
        title = {
            Text(
                text = "रानी को सिखाएं (ऐसे नहीं, ऐसे बोलो) ✏️",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = RaniTextPrimary
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "पिछला जवाब: \"${originalReplyPreview.take(90)}${if (originalReplyPreview.length > 90) "..." else ""}\"",
                    fontSize = 11.sp,
                    color = RaniTextMuted
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = ruleText,
                    onValueChange = { ruleText = it },
                    label = { Text("नया नियम / लहजा (अनिवार्य)", fontSize = 12.sp) },
                    placeholder = {
                        Text("जैसे: छोटे और मीठे हिंदी वाक्य में बोलो", fontSize = 12.sp, color = RaniTextMuted)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("correction_rule_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RaniDarkBackground,
                        unfocusedContainerColor = RaniDarkBackground,
                        focusedBorderColor = RaniElectricCyan,
                        unfocusedBorderColor = RaniCardBorder,
                        focusedTextColor = RaniTextPrimary,
                        unfocusedTextColor = RaniTextPrimary
                    ),
                    minLines = 2,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = preferredReply,
                    onValueChange = { preferredReply = it },
                    label = { Text("सही जवाब का उदाहरण (वैकल्पिक, .jsonl में जुड़ेगा)", fontSize = 11.sp) },
                    placeholder = {
                        Text("ऐसे जवाब देना चाहिए था...", fontSize = 12.sp, color = RaniTextMuted)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("correction_example_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RaniDarkBackground,
                        unfocusedContainerColor = RaniDarkBackground,
                        focusedBorderColor = RaniElectricCyan,
                        unfocusedBorderColor = RaniCardBorder,
                        focusedTextColor = RaniTextPrimary,
                        unfocusedTextColor = RaniTextPrimary
                    ),
                    minLines = 2,
                    maxLines = 4
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedRule = ruleText.trim()
                    if (trimmedRule.isNotBlank()) {
                        onSaveCorrection(trimmedRule, preferredReply.trim())
                    }
                },
                enabled = ruleText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RaniElectricCyan),
                modifier = Modifier.testTag("save_correction_button")
            ) {
                Text("नियम सेव करें", color = RaniDarkBackground, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("रद्द करें", color = RaniTextSecondary)
            }
        }
    )
}
