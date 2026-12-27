package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ChatSession
import com.example.ui.navigation.Screen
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

/**
 * ChatGPT-style side drawer for RANI AI:
 * - New Chat
 * - Scrollable Session History with delete
 * - Quick Navigation (Memory/Rules, 1B-1.5B Models & Coding, Screen Touch, Apps, Music, Smart Home, Settings/OTA)
 * - 1-tap .jsonl LoRA training dataset export
 */
@Composable
fun RaniWorkspaceDrawer(
    sessions: List<ChatSession>,
    currentSessionId: String,
    activeEngineBadge: String,
    learnedRulesCount: Int,
    onNewChat: () -> Unit,
    onSelectSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onNavigate: (Screen) -> Unit,
    onExportJsonl: () -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = RaniDeepSurface,
        modifier = Modifier
            .width(304.dp)
            .fillMaxHeight()
            .testTag("workspace_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            // App Identity Header with user photo logo
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(RaniNeonViolet, RaniElectricCyan, RaniNeonPink))
                        )
                        .padding(2.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.user_logo_photo),
                        contentDescription = "रानी AI लोगो",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "रानी AI",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaniTextPrimary
                    )
                    Text(
                        text = activeEngineBadge,
                        fontSize = 11.sp,
                        color = RaniElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Primary New Chat CTA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(listOf(RaniNeonViolet.copy(alpha = 0.28f), RaniElectricCyan.copy(alpha = 0.22f)))
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(RaniNeonViolet, RaniElectricCyan)),
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { onNewChat() }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("drawer_new_chat_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AddComment,
                    contentDescription = "नई चैट",
                    tint = RaniElectricCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "नई बातचीत शुरू करें",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = RaniTextPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "पिछली बातचीत",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = RaniTextMuted,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            )

            // Session History List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(sessions, key = { it.id }) { session ->
                    val isSelected = session.id == currentSessionId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) RaniCardSurface else RaniDeepSurface)
                            .border(
                                1.dp,
                                if (isSelected) RaniElectricCyan.copy(alpha = 0.55f) else RaniDeepSurface,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectSession(session.id) }
                            .padding(start = 10.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = null,
                            tint = if (isSelected) RaniElectricCyan else RaniTextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = session.title.ifBlank { "बातचीत" },
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) RaniTextPrimary else RaniTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (sessions.size > 1) {
                            IconButton(
                                onClick = { onDeleteSession(session.id) },
                                modifier = Modifier.testTag("delete_session_${session.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "चैट हटाएं",
                                    tint = RaniTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = RaniCardBorder)
            Spacer(modifier = Modifier.height(6.dp))

            // Quick Feature Shortcuts
            DrawerNavRow(
                icon = Icons.Default.Psychology,
                label = "मेमोरी व सीखे गए नियम ($learnedRulesCount)",
                accent = RaniNeonPink,
                tag = "drawer_nav_history",
                onClick = { onNavigate(Screen.History) }
            )
            DrawerNavRow(
                icon = Icons.Default.Code,
                label = "1B–1.5B मॉडल और कोडिंग",
                accent = RaniElectricCyan,
                tag = "drawer_nav_coding",
                onClick = { onNavigate(Screen.CodingAssistant) }
            )
            DrawerNavRow(
                icon = Icons.Default.TouchApp,
                label = "स्क्रीन टच व फ़ोन टूल्स",
                accent = RaniNeonViolet,
                tag = "drawer_nav_tools",
                onClick = { onNavigate(Screen.DeviceTools) }
            )
            DrawerNavRow(
                icon = Icons.Default.Apps,
                label = "ऐप लॉन्चर",
                accent = RaniTextSecondary,
                tag = "drawer_nav_apps",
                onClick = { onNavigate(Screen.AppLauncher) }
            )
            DrawerNavRow(
                icon = Icons.Default.LibraryMusic,
                label = "ऑफ़लाइन संगीत",
                accent = RaniTextSecondary,
                tag = "drawer_nav_music",
                onClick = { onNavigate(Screen.YouTubeMusic) }
            )
            DrawerNavRow(
                icon = Icons.Default.Home,
                label = "स्मार्ट होम IoT",
                accent = RaniTextSecondary,
                tag = "drawer_nav_smarthome",
                onClick = { onNavigate(Screen.SmartHome) }
            )
            DrawerNavRow(
                icon = Icons.Default.Settings,
                label = "सेटिंग्स, API और OTA अपडेट",
                accent = RaniElectricCyan,
                tag = "drawer_nav_settings",
                onClick = { onNavigate(Screen.Settings) }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom .jsonl Export CTA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RaniCardSurface)
                    .border(1.dp, RaniHotPink.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .clickable { onExportJsonl() }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("drawer_export_jsonl_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = ".jsonl एक्सपोर्ट करें",
                    tint = RaniNeonPink,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = ".jsonl डेटासेट एक्सपोर्ट (Colab)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = RaniTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DrawerNavRow(
    icon: ImageVector,
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = RaniTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
