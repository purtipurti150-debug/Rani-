package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ai.CodingBrainStatus
import com.example.ui.ai.ComputeBackendOption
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

@Composable
fun LocalCodingBrainCard(
    status: CodingBrainStatus,
    onSelectBrain: (String) -> Unit,
    onSelectBackend: (ComputeBackendOption) -> Unit,
    onDownloadClick: () -> Unit,
    onCancelDownload: () -> Unit,
    onImportFileClick: () -> Unit,
    onLoadClick: () -> Unit,
    onUnloadClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val selected = status.selectedBrain
    val isDownloaded = status.isSelectedDownloaded
    val isLoaded = status.isSelectedLoaded

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(RaniCardSurface)
            .border(
                width = 1.dp,
                color = if (status.hasAnyLoadedBrain) RaniElectricCyan else RaniCardBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(14.dp)
            .testTag("local_coding_brain_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Memory,
                    contentDescription = "1B से 1.5B कोडिंग ब्रेन",
                    tint = if (status.hasAnyLoadedBrain) RaniElectricCyan else RaniNeonViolet,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "1B–1.5B ऑफ़लाइन कोडिंग ब्रेन 🧠",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = RaniTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val badgeText = when {
                status.isLoadingModel -> "लोड हो रहा..."
                status.hasAnyLoadedBrain -> "ब्रेन सक्रिय ⚡"
                isDownloaded -> "फ़ोन में सेव ✓"
                else -> "बिल्ट-इन मोड"
            }
            val badgeColor = when {
                status.hasAnyLoadedBrain -> RaniElectricCyan
                isDownloaded -> RaniNeonViolet
                else -> RaniTextMuted
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeColor.copy(alpha = 0.18f))
                    .border(1.dp, badgeColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badgeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Horizontal Brain Model Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            status.brains.forEach { spec ->
                val isSelected = spec.id == status.selectedBrainId
                val specDownloaded = spec.id in status.downloadedIds
                val specLoaded = spec.id == status.loadedBrainId

                Column(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                specLoaded -> RaniElectricCyan.copy(alpha = 0.16f)
                                isSelected -> RaniNeonViolet.copy(alpha = 0.22f)
                                else -> RaniDeepSurface
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = when {
                                specLoaded -> RaniElectricCyan
                                isSelected -> RaniNeonViolet
                                else -> RaniCardBorder
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectBrain(spec.id) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("brain_chip_${spec.id}"),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = spec.displayName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RaniTextPrimary
                        )
                        if (specDownloaded) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "डाउनलोड है",
                                tint = RaniElectricCyan,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Text(
                        text = "${spec.parameterCount} • ${spec.format.extension} • ~${spec.approxSizeMb} MB",
                        fontSize = 10.sp,
                        color = RaniTextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Selected Model Details & Backend Choice
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(RaniDeepSurface)
                .padding(10.dp)
        ) {
            Text(
                text = "${selected.badgeHindi} (न्यूनतम ${selected.minRamGb}GB RAM)",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = RaniElectricCyan
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = selected.descriptionHindi,
                fontSize = 11.sp,
                color = RaniTextSecondary,
                lineHeight = 15.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            // CPU vs GPU toggle row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "इंजन:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = RaniTextMuted
                )
                ComputeBackendOption.entries.forEach { option ->
                    val chosen = status.preferredBackend == option
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (chosen) RaniNeonViolet else RaniCardSurface)
                            .border(
                                1.dp,
                                if (chosen) RaniNeonViolet else RaniCardBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable(enabled = !status.isLoadingModel) {
                                onSelectBackend(option)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("backend_chip_${option.name}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.labelHindi,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (chosen) RaniDarkBackground else RaniTextPrimary
                        )
                    }
                }
            }
        }

        // Download / Import Progress Bar
        if (status.isDownloading) {
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(RaniDeepSurface)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = status.statusMessage ?: "डाउनलोड हो रहा है...",
                        fontSize = 11.sp,
                        color = RaniElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onCancelDownload,
                        modifier = Modifier.testTag("cancel_brain_download_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "डाउनलोड रद्द करें",
                            tint = RaniHotPink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { status.downloadProgress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = RaniElectricCyan,
                    trackColor = RaniCardBorder
                )
            }
        } else if (!status.statusMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "ℹ️ ${status.statusMessage}",
                fontSize = 11.sp,
                color = RaniElectricCyan
            )
        }

        status.errorMessage?.let { err ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "⚠️ $err",
                fontSize = 11.sp,
                color = RaniHotPink
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Action Buttons Row (all >= 48dp touch targets)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isDownloaded) {
                if (selected.downloadUrl.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(RaniElectricCyan)
                            .clickable(enabled = !status.isDownloading && !status.isLoadingModel) {
                                onDownloadClick()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("download_brain_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "ब्रेन डाउनलोड करें",
                                tint = RaniDarkBackground,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "डाउनलोड (~${selected.approxSizeMb} MB)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = RaniDarkBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else if (!isLoaded) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(RaniElectricCyan)
                        .clickable(enabled = !status.isLoadingModel && !status.isDownloading) {
                            onLoadClick()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("load_brain_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (status.isLoadingModel) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = RaniDarkBackground,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "लोड हो रहा...",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = RaniDarkBackground
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "ब्रेन लोड करें",
                                tint = RaniDarkBackground,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ब्रेन लोड करें ⚡",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = RaniDarkBackground
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDeleteClick,
                    enabled = !status.isLoadingModel && !status.isGenerating,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(RaniDeepSurface)
                        .border(1.dp, RaniCardBorder, RoundedCornerShape(12.dp))
                        .testTag("delete_brain_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "मॉडल फ़ाइल हटाएं",
                        tint = RaniHotPink,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(RaniHotPink.copy(alpha = 0.2f))
                        .border(1.dp, RaniHotPink, RoundedCornerShape(12.dp))
                        .clickable(enabled = !status.isGenerating) {
                            onUnloadClick()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("unload_brain_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PowerSettingsNew,
                            contentDescription = "ब्रेन अनलोड करें",
                            tint = RaniHotPink,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ब्रेन अनलोड करें (RAM खाली)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RaniHotPink
                        )
                    }
                }
            }

            // Always allow importing a .litertlm file from device storage (zero-permission SAF)
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RaniDeepSurface)
                    .border(1.dp, RaniCardBorder, RoundedCornerShape(12.dp))
                    .clickable(enabled = !status.isDownloading && !status.isLoadingModel) {
                        onImportFileClick()
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("import_brain_file_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = "मॉडल फ़ाइल चुनें",
                        tint = RaniNeonViolet,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "फ़ाइल चुनें",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaniTextPrimary
                    )
                }
            }
        }
    }
}
