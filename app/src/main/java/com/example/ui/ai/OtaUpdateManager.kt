package com.example.ui.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.model.RagKnowledgeChunk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class OtaManifest(
    val version: Int,
    val systemPrompt: String? = null,
    val ragChunks: List<RagKnowledgeChunk> = emptyList(),
    val modelName: String? = null,
    val modelDownloadUrl: String? = null,
    val modelSizeMb: Int = 0
)

/**
 * Safe OTA Updater for GitHub Raw JSON manifests, custom HTTPS endpoints,
 * and Google Drive share links. Strictly respects Wi-Fi-only preference and keeps old data intact on failure.
 */
object OtaUpdateManager {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun isNetworkConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun isWifiConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    /**
     * Converts Google Drive share links or GitHub blob links into direct downloadable URLs.
     */
    fun normalizeDownloadUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        // Google Drive /file/d/{ID}/view
        val driveMatch = Regex("""drive\.google\.com/file/d/([a-zA-Z0-9_-]+)""").find(trimmed)
        if (driveMatch != null) {
            val fileId = driveMatch.groupValues[1]
            return "https://drive.google.com/uc?export=download&id=$fileId"
        }
        // GitHub blob -> raw
        if (trimmed.contains("github.com/") && trimmed.contains("/blob/")) {
            return trimmed
                .replace("https://github.com/", "https://raw.githubusercontent.com/")
                .replace("/blob/", "/")
        }
        return trimmed
    }

    suspend fun fetchManifest(
        context: Context,
        rawUrl: String,
        wifiOnly: Boolean
    ): Result<OtaManifest> = withContext(Dispatchers.IO) {
        if (!isNetworkConnected(context)) {
            return@withContext Result.failure(Exception("इंटरनेट उपलब्ध नहीं है।"))
        }
        if (wifiOnly && !isWifiConnected(context)) {
            return@withContext Result.failure(
                Exception("Wi-Fi-only सुरक्षा चालू है। कृपया Wi-Fi से जुड़ें या मोबाइल डेटा अनुमति चालू करें।")
            )
        }
        val cleanUrl = normalizeDownloadUrl(rawUrl)
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(Exception("सुरक्षा के लिए केवल HTTPS लिंक (GitHub / Google Drive) मान्य हैं।"))
        }

        try {
            val request = Request.Builder()
                .url(cleanUrl)
                .header("User-Agent", "RaniAI-OTA/2.0")
                .build()

            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception("अपडेट सर्वर त्रुटि: HTTP ${resp.code}"))
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext Result.failure(Exception("खाली मेनिफेस्ट फ़ाइल प्राप्त हुई।"))
                }
                parseManifestJson(body, sourceTag = if (rawUrl.contains("drive.google.com")) "DRIVE" else "OTA")
            }
        } catch (e: Exception) {
            Result.failure(Exception("OTA सिंक असफल: ${e.localizedMessage ?: "लिंक जांचें"}"))
        }
    }

    internal fun parseManifestJson(jsonStr: String, sourceTag: String = "OTA"): Result<OtaManifest> {
        return try {
            val obj = JSONObject(jsonStr)
            val version = obj.optInt("version", 1)
            val prompt = obj.optString("system_prompt").takeIf { it.isNotBlank() }
                ?: obj.optString("systemPrompt").takeIf { it.isNotBlank() }

            val chunks = mutableListOf<RagKnowledgeChunk>()
            val ragArr: JSONArray? = obj.optJSONArray("rag_chunks") ?: obj.optJSONArray("ragChunks")
            if (ragArr != null) {
                for (i in 0 until ragArr.length()) {
                    val item = ragArr.optJSONObject(i) ?: continue
                    val title = item.optString("title").trim()
                    val content = item.optString("content").trim()
                    val keywords = item.optString("keywords").trim()
                    if (title.isNotBlank() && content.isNotBlank()) {
                        chunks.add(
                            RagKnowledgeChunk(
                                title = title,
                                content = content,
                                keywords = keywords,
                                source = sourceTag,
                                version = version
                            )
                        )
                    }
                }
            }

            val modelObj = obj.optJSONObject("model")
            Result.success(
                OtaManifest(
                    version = version,
                    systemPrompt = prompt,
                    ragChunks = chunks,
                    modelName = modelObj?.optString("name")?.takeIf { it.isNotBlank() },
                    modelDownloadUrl = modelObj?.optString("url")?.takeIf { it.isNotBlank() }
                        ?.let { normalizeDownloadUrl(it) },
                    modelSizeMb = modelObj?.optInt("size_mb", 0) ?: 0
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception("JSON प्रारूप अमान्य है: ${e.localizedMessage}"))
        }
    }
}
