package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.automation.YouTubeHelper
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun YouTubeMusicScreen(
    viewModel: RaniViewModel,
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

    val userSettings by viewModel.userSettings.collectAsState()
    val isOfflinePlaying by viewModel.offlineAudioPlayer.isPlaying.collectAsState()
    val currentTrackTitle by viewModel.offlineAudioPlayer.currentTrackTitle.collectAsState()
    val youTubeHelper = remember { YouTubeHelper(context) }
    var songQuery by remember { mutableStateOf("") }

    val popularTracks = listOf(
        "अरिजीत सिंह रोमांटिक गाने",
        "लो-फ़ाई हिंदी सुकून धुन",
        "डीप फ़ोकस 432Hz",
        "वर्कआउट मोटिवेशन हिंदी",
        "नियॉन वेव संगीत"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (userSettings.offlineMode) "ऑफ़लाइन संगीत और धुनें 🎵" else "संगीत प्लेयर 🎵",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaniTextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = handleBack,
                        modifier = Modifier.testTag("youtube_back_button")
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(RaniHotPink.copy(alpha = 0.2f), RaniNeonViolet.copy(alpha = 0.2f))
                        )
                    )
                    .border(1.dp, RaniHotPink.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (isOfflinePlaying) RaniSuccess else RaniHotPink),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = RaniDarkBackground,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isOfflinePlaying) "अभी बज रहा है: ${currentTrackTitle ?: "सुकून धुन"}" else "100% ऑफ़लाइन संगीत इंजन",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = RaniTextPrimary
                        )
                        Text(
                            text = if (userSettings.offlineMode) "बिना इंटरनेट के इन-बिल्ट मधुर धुनें सुनें या फ़ोन का लोकल म्यूज़िक ऐप खोलें।" else "यूट्यूब पर गाने खोजें या ऑफ़लाइन धुनें चलाएं।",
                            fontSize = 11.sp,
                            color = RaniTextSecondary
                        )
                    }
                }
            }

            if (isOfflinePlaying) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(RaniHotPink.copy(alpha = 0.2f))
                        .border(1.dp, RaniHotPink, RoundedCornerShape(12.dp))
                        .clickable { viewModel.offlineAudioPlayer.stop() }
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Stop, contentDescription = "संगीत रोकें", tint = RaniHotPink, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ऑफ़लाइन संगीत बंद करें", color = RaniHotPink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "इन-बिल्ट ऑफ़लाइन फ़ोकस व लो-फ़ाई धुनें",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = RaniTextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))

            viewModel.offlineAudioPlayer.tracks.forEach { track ->
                val active = isOfflinePlaying && currentTrackTitle == track.title
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .defaultMinSize(minHeight = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) RaniElectricCyan.copy(alpha = 0.16f) else RaniCardSurface)
                        .border(1.dp, if (active) RaniElectricCyan else RaniCardBorder, RoundedCornerShape(14.dp))
                        .clickable {
                            if (active) viewModel.offlineAudioPlayer.stop()
                            else viewModel.offlineAudioPlayer.playTrack(track)
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = RaniTextPrimary)
                        Text(track.subtitle, fontSize = 11.sp, color = RaniTextSecondary)
                    }
                    Icon(
                        imageVector = if (active) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = if (active) "रोकें ${track.title}" else "चलाएं ${track.title}",
                        tint = if (active) RaniHotPink else RaniElectricCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RaniDeepSurface)
                    .border(1.dp, RaniNeonViolet, RoundedCornerShape(12.dp))
                    .clickable { youTubeHelper.openLocalMusicApp() }
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = RaniNeonViolet, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("फ़ोन का लोकल म्यूज़िक ऐप खोलें 📱", color = RaniNeonViolet, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            if (!userSettings.offlineMode) {
                Spacer(modifier = Modifier.height(18.dp))
                OutlinedTextField(
                    value = songQuery,
                    onValueChange = { songQuery = it },
                    placeholder = { Text("गाना या गायक का नाम लिखें...", color = RaniTextMuted, fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = "खोजें", tint = RaniHotPink)
                    },
                    trailingIcon = {
                        if (songQuery.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    youTubeHelper.searchAndPlay(songQuery)
                                }
                            ) {
                                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "चलाएं", tint = RaniHotPink)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("music_search_field"),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RaniDeepSurface,
                        unfocusedContainerColor = RaniDeepSurface,
                        focusedBorderColor = RaniHotPink,
                        unfocusedBorderColor = RaniCardBorder,
                        focusedTextColor = RaniTextPrimary,
                        unfocusedTextColor = RaniTextPrimary
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (songQuery.isNotBlank()) {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                youTubeHelper.searchAndPlay(songQuery)
                            }
                        }
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    popularTracks.forEach { track ->
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(RaniCardSurface)
                                .border(1.dp, RaniCardBorder, RoundedCornerShape(20.dp))
                                .clickable {
                                    songQuery = track
                                    youTubeHelper.searchAndPlay(track)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = RaniNeonPink, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = track, fontSize = 12.sp, color = RaniTextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
