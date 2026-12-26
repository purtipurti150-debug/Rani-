package com.example.automation

import android.content.Context
import android.content.Intent
import android.net.Uri

class YouTubeHelper(private val context: Context) {

    fun searchAndPlay(query: String): Boolean {
        val cleanSong = query
            .replace("chalao", "", ignoreCase = true)
            .replace("bajao", "", ignoreCase = true)
            .replace("play", "", ignoreCase = true)
            .replace("gana", "", ignoreCase = true)
            .replace("song", "", ignoreCase = true)
            .replace("on youtube", "", ignoreCase = true)
            .replace("youtube par", "", ignoreCase = true)
            .replace("rani", "", ignoreCase = true)
            .trim()

        val searchQuery = if (cleanSong.isNotBlank()) cleanSong else "latest trending songs"

        // Attempt 1: Native YouTube app intent
        val appIntent = Intent(Intent.ACTION_SEARCH).apply {
            setPackage("com.google.android.youtube")
            putExtra("query", searchQuery)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        return try {
            context.startActivity(appIntent)
            true
        } catch (_: Exception) {
            // Attempt 2: Web YouTube URL (only used when online mode is active)
            try {
                val webUri = Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(searchQuery))
                val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(webIntent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun openLocalMusicApp(): Boolean {
        return try {
            val musicIntent = Intent.makeMainSelectorActivity(
                Intent.ACTION_MAIN,
                Intent.CATEGORY_APP_MUSIC
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(musicIntent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
