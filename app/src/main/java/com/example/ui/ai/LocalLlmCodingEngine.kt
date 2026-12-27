package com.example.ui.ai

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

enum class ComputeBackendOption(val labelHindi: String) {
    CPU("CPU (स्थिर)"),
    GPU("GPU (तेज़)")
}

data class CodingBrainStatus(
    val brains: List<LocalCodingBrainSpec> = LocalCodingBrainCatalog.builtInBrains,
    val selectedBrainId: String = LocalCodingBrainCatalog.builtInBrains.first().id,
    val downloadedIds: Set<String> = emptySet(),
    val loadedBrainId: String? = null,
    val loadedBackend: ComputeBackendOption = ComputeBackendOption.CPU,
    val preferredBackend: ComputeBackendOption = ComputeBackendOption.CPU,
    val isLoadingModel: Boolean = false,
    val isGenerating: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadingBrainId: String? = null,
    val downloadProgress: Float = 0f,
    val downloadedMb: Int = 0,
    val totalMb: Int = 0,
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    val selectedBrain: LocalCodingBrainSpec
        get() = brains.firstOrNull { it.id == selectedBrainId } ?: brains.first()

    val isSelectedDownloaded: Boolean
        get() = selectedBrainId in downloadedIds

    val isSelectedLoaded: Boolean
        get() = loadedBrainId == selectedBrainId

    val hasAnyLoadedBrain: Boolean
        get() = loadedBrainId != null
}

/**
 * Manages real 0.6B - 1.5B LiteRT-LM model downloading, zero-permission SAF importing,
 * and single-thread JNI Engine + Conversation inference lifecycle.
 */
class LocalLlmCodingEngine(private val appContext: Context) {

    companion object {
        private const val TAG = "LocalLlmCodingEngine"
        private const val PREFS_NAME = "rani_coding_brain_prefs"
        private const val KEY_SELECTED_BRAIN_ID = "selected_brain_id"
        private const val KEY_PREFERRED_BACKEND = "preferred_backend"
    }

    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val engineExecutor = Executors.newSingleThreadExecutor()
    private val engineDispatcher = engineExecutor.asCoroutineDispatcher()
    private val engineScope = CoroutineScope(SupervisorJob() + engineDispatcher)
    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val engineMutex = Mutex()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private var engine: Engine? = null
    private var conversation: Conversation? = null
    private var activeDownloadJob: Job? = null

    private val _status = MutableStateFlow(CodingBrainStatus())
    val status: StateFlow<CodingBrainStatus> = _status.asStateFlow()

    init {
        val savedId = prefs.getString(KEY_SELECTED_BRAIN_ID, null)
        val savedBackend = runCatching {
            ComputeBackendOption.valueOf(
                prefs.getString(KEY_PREFERRED_BACKEND, ComputeBackendOption.CPU.name)
                    ?: ComputeBackendOption.CPU.name
            )
        }.getOrDefault(ComputeBackendOption.CPU)

        refreshCatalog(preferredSelection = savedId, preferredBackend = savedBackend)
    }

    fun refreshCatalog(
        preferredSelection: String? = _status.value.selectedBrainId,
        preferredBackend: ComputeBackendOption = _status.value.preferredBackend
    ) {
        val allBrains = LocalCodingBrainCatalog.getAllBrains(appContext)
        val downloaded = allBrains
            .filter { LocalCodingBrainCatalog.isDownloaded(appContext, it) }
            .map { it.id }
            .toSet()

        val resolvedId = when {
            preferredSelection != null && allBrains.any { it.id == preferredSelection } -> preferredSelection
            else -> allBrains.first().id
        }

        _status.update {
            it.copy(
                brains = allBrains,
                selectedBrainId = resolvedId,
                downloadedIds = downloaded,
                preferredBackend = preferredBackend
            )
        }
    }

    fun selectBrain(brainId: String) {
        prefs.edit().putString(KEY_SELECTED_BRAIN_ID, brainId).apply()
        _status.update { it.copy(selectedBrainId = brainId, errorMessage = null) }
    }

    fun setPreferredBackend(backend: ComputeBackendOption) {
        prefs.edit().putString(KEY_PREFERRED_BACKEND, backend.name).apply()
        _status.update { it.copy(preferredBackend = backend, errorMessage = null) }
    }

    fun clearError() {
        _status.update { it.copy(errorMessage = null) }
    }

    fun downloadBrain(spec: LocalCodingBrainSpec) {
        if (spec.downloadUrl.isBlank()) return
        if (_status.value.isDownloading) return

        activeDownloadJob = downloadScope.launch {
            val destFile = LocalCodingBrainCatalog.getModelFile(appContext, spec)
            val tmpFile = LocalCodingBrainCatalog.getTempFile(appContext, spec)
            if (tmpFile.exists()) tmpFile.delete()

            _status.update {
                it.copy(
                    isDownloading = true,
                    downloadingBrainId = spec.id,
                    downloadProgress = 0f,
                    downloadedMb = 0,
                    totalMb = spec.approxSizeMb,
                    errorMessage = null,
                    statusMessage = "${spec.displayName} डाउनलोड शुरू हो रहा है..."
                )
            }

            try {
                val request = Request.Builder()
                    .url(spec.downloadUrl)
                    .header("User-Agent", "RaniAI-Android/1.0")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}: डाउनलोड सर्वर उपलब्ध नहीं है")
                    }
                    val body = response.body ?: throw IllegalStateException("खाली रिस्पॉन्स")
                    val totalBytes = body.contentLength().takeIf { it > 0 }
                        ?: (spec.approxSizeMb.toLong() * 1024L * 1024L)

                    body.byteStream().use { input ->
                        FileOutputStream(tmpFile).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var bytesRead: Long = 0
                            var lastUiUpdate = 0L

                            while (true) {
                                if (!coroutineActive()) {
                                    throw CancellationException("डाउनलोड रद्द किया गया")
                                }
                                val count = input.read(buffer)
                                if (count == -1) break
                                output.write(buffer, 0, count)
                                bytesRead += count

                                val now = System.currentTimeMillis()
                                if (now - lastUiUpdate > 300) {
                                    lastUiUpdate = now
                                    val progress = (bytesRead.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                    val dlMb = (bytesRead / (1024L * 1024L)).toInt()
                                    val totMb = (totalBytes / (1024L * 1024L)).toInt().coerceAtLeast(1)
                                    _status.update {
                                        it.copy(
                                            downloadProgress = progress,
                                            downloadedMb = dlMb,
                                            totalMb = totMb,
                                            statusMessage = "डाउनलोड हो रहा है: $dlMb / $totMb MB (${(progress * 100).toInt()}%)"
                                        )
                                    }
                                }
                            }
                            output.flush()
                        }
                    }
                }

                if (destFile.exists()) destFile.delete()
                if (!tmpFile.renameTo(destFile)) {
                    tmpFile.copyTo(destFile, overwrite = true)
                    tmpFile.delete()
                }

                refreshCatalog(preferredSelection = spec.id)
                _status.update {
                    it.copy(
                        isDownloading = false,
                        downloadingBrainId = null,
                        downloadProgress = 1f,
                        statusMessage = "${spec.displayName} सफलतापूर्वक सेव हो गया! अब 'ब्रेन लोड करें' दबाएं।"
                    )
                }
            } catch (e: CancellationException) {
                tmpFile.delete()
                _status.update {
                    it.copy(
                        isDownloading = false,
                        downloadingBrainId = null,
                        downloadProgress = 0f,
                        statusMessage = "डाउनलोड रोका गया।"
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Download error", e)
                tmpFile.delete()
                _status.update {
                    it.copy(
                        isDownloading = false,
                        downloadingBrainId = null,
                        downloadProgress = 0f,
                        statusMessage = null,
                        errorMessage = "डाउनलोड त्रुटि: ${e.localizedMessage ?: "इंटरनेट जांचें"}"
                    )
                }
            }
        }
    }

    private fun CoroutineScope.coroutineActive(): Boolean = this.coroutineContext[Job]?.isActive == true

    fun cancelDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
    }

    fun importBrainFromUri(uri: Uri) {
        downloadScope.launch {
            var tmpFile: File? = null
            try {
                val fileName = resolveFileName(uri) ?: "custom_coding_brain_${System.currentTimeMillis()}.litertlm"
                val safeName = if (fileName.endsWith(".litertlm", true) || fileName.endsWith(".task", true)) {
                    fileName
                } else {
                    "$fileName.litertlm"
                }

                val dir = LocalCodingBrainCatalog.storageDir(appContext)
                val destFile = File(dir, safeName)
                tmpFile = File(dir, "$safeName.tmp")

                _status.update {
                    it.copy(
                        isDownloading = true,
                        downloadProgress = 0f,
                        errorMessage = null,
                        statusMessage = "$safeName ऐप मेमोरी में कॉपी हो रहा है..."
                    )
                }

                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buf = ByteArray(64 * 1024)
                        var copied = 0L
                        var lastTick = 0L
                        while (true) {
                            val r = input.read(buf)
                            if (r == -1) break
                            output.write(buf, 0, r)
                            copied += r
                            val now = System.currentTimeMillis()
                            if (now - lastTick > 350) {
                                lastTick = now
                                val mb = (copied / (1024L * 1024L)).toInt()
                                _status.update {
                                    it.copy(
                                        downloadedMb = mb,
                                        statusMessage = "कॉपी हो रहा है: $mb MB..."
                                    )
                                }
                            }
                        }
                        output.flush()
                    }
                } ?: throw IllegalStateException("फ़ाइल खोली नहीं जा सकी")

                if (destFile.exists()) destFile.delete()
                if (!tmpFile.renameTo(destFile)) {
                    tmpFile.copyTo(destFile, overwrite = true)
                    tmpFile.delete()
                }

                val updatedBrains = LocalCodingBrainCatalog.getAllBrains(appContext)
                val importedSpec = updatedBrains.firstOrNull { it.fileName == safeName }
                refreshCatalog(preferredSelection = importedSpec?.id)

                _status.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 1f,
                        statusMessage = "$safeName जुड़ गया! अब इसे लोड करके ऑफ़लाइन चलाएं।"
                    )
                }
            } catch (e: Exception) {
                tmpFile?.delete()
                _status.update {
                    it.copy(
                        isDownloading = false,
                        errorMessage = "मॉडल इम्पोर्ट त्रुटि: ${e.localizedMessage ?: "अमान्य फ़ाइल"}"
                    )
                }
            }
        }
    }

    private fun resolveFileName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    fun deleteBrain(spec: LocalCodingBrainSpec) {
        engineScope.launch {
            engineMutex.withLock {
                if (_status.value.loadedBrainId == spec.id) {
                    releaseInternalLocked()
                }
                LocalCodingBrainCatalog.getModelFile(appContext, spec).delete()
                LocalCodingBrainCatalog.getTempFile(appContext, spec).delete()
                refreshCatalog()
                _status.update {
                    it.copy(statusMessage = "${spec.displayName} स्टोरेज से हटा दिया गया।")
                }
            }
        }
    }

    fun loadBrain(spec: LocalCodingBrainSpec, backendOption: ComputeBackendOption = _status.value.preferredBackend) {
        engineScope.launch {
            engineMutex.withLock {
                val modelFile = LocalCodingBrainCatalog.getModelFile(appContext, spec)
                if (!modelFile.exists() || modelFile.length() < 1024L * 1024L) {
                    _status.update {
                        it.copy(errorMessage = "पहले ${spec.displayName} मॉडल डाउनलोड या इम्पोर्ट करें।")
                    }
                    return@withLock
                }

                if (_status.value.loadedBrainId == spec.id &&
                    _status.value.loadedBackend == backendOption &&
                    engine != null
                ) {
                    _status.update { it.copy(statusMessage = "${spec.displayName} पहले से मेमोरी में तैयार है।") }
                    return@withLock
                }

                _status.update {
                    it.copy(
                        isLoadingModel = true,
                        errorMessage = null,
                        statusMessage = "${spec.displayName} को RAM में लोड किया जा रहा है..."
                    )
                }

                releaseInternalLocked()

                var actualBackendUsed = backendOption
                var loadedOk = false
                var lastErr: Throwable? = null

                val candidates = if (backendOption == ComputeBackendOption.GPU) {
                    listOf(ComputeBackendOption.GPU, ComputeBackendOption.CPU)
                } else {
                    listOf(ComputeBackendOption.CPU)
                }

                for (candidate in candidates) {
                    try {
                        val sdkBackend = when (candidate) {
                            ComputeBackendOption.GPU -> Backend.GPU()
                            ComputeBackendOption.CPU -> Backend.CPU()
                        }
                        val config = EngineConfig(
                            modelPath = modelFile.absolutePath,
                            backend = sdkBackend,
                            cacheDir = appContext.cacheDir.path
                        )
                        val newEngine = Engine(config).also { it.initialize() }
                        val newConversation = newEngine.createConversation(
                            ConversationConfig(
                                systemInstruction = Contents.of(LocalCodingBrainCatalog.CODING_SYSTEM_INSTRUCTION),
                                samplerConfig = SamplerConfig(
                                    topK = 20,
                                    topP = 0.90,
                                    temperature = 0.35
                                )
                            )
                        )
                        engine = newEngine
                        conversation = newConversation
                        actualBackendUsed = candidate
                        loadedOk = true
                        break
                    } catch (t: Throwable) {
                        Log.w(TAG, "Failed initializing on $candidate: ${t.message}", t)
                        lastErr = t
                        releaseInternalLocked()
                    }
                }

                if (loadedOk) {
                    _status.update {
                        it.copy(
                            loadedBrainId = spec.id,
                            loadedBackend = actualBackendUsed,
                            isLoadingModel = false,
                            statusMessage = "${spec.displayName} (${actualBackendUsed.labelHindi}) पूरी तरह सक्रिय है!"
                        )
                    }
                } else {
                    _status.update {
                        it.copy(
                            loadedBrainId = null,
                            isLoadingModel = false,
                            statusMessage = null,
                            errorMessage = "मॉडल लोड नहीं हो सका (${lastErr?.localizedMessage ?: "कम RAM"}). Vivo Y19e के लिए Qwen 3 (0.6B) या Qwen 2.5 Coder INT4 आज़माएं।"
                        )
                    }
                }
            }
        }
    }

    fun unloadBrain() {
        engineScope.launch {
            engineMutex.withLock {
                releaseInternalLocked()
                _status.update {
                    it.copy(statusMessage = "ब्रेन RAM से अनलोड किया गया (मेमोरी मुक्त)।")
                }
            }
        }
    }

    suspend fun generateCodeStreaming(
        prompt: String,
        language: String,
        onChunk: (String) -> Unit
    ): Result<String> = withContext(engineDispatcher) {
        val activeConv = conversation
            ?: return@withContext Result.failure(IllegalStateException("कोई लोकल न्यूरल ब्रेन लोड नहीं है।"))

        _status.update { it.copy(isGenerating = true, errorMessage = null) }
        val builder = StringBuilder()

        try {
            val formattedPrompt = """
                भाषा / टारगेट: $language
                अनुरोध: $prompt

                साफ़, सही और चलने वाला $language कोड दें, फिर आसान हिंदी में समझाएं।
            """.trimIndent()

            activeConv.sendMessageAsync(formattedPrompt).collect { chunk ->
                val textChunk = chunk.toString()
                if (textChunk.isNotEmpty()) {
                    builder.append(textChunk)
                    onChunk(builder.toString())
                }
            }
            Result.success(builder.toString())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Inference error", e)
            Result.failure(Exception("कोडिंग ब्रेन त्रुटि: ${e.localizedMessage ?: "अज्ञात समस्या"}"))
        } finally {
            _status.update { it.copy(isGenerating = false) }
        }
    }

    fun stopGeneration() {
        engineScope.launch {
            runCatching { conversation?.cancelProcess() }
            _status.update { it.copy(isGenerating = false) }
        }
    }

    private suspend fun releaseInternalLocked() {
        var waitCycles = 0
        while (_status.value.isGenerating && waitCycles < 30) {
            runCatching { conversation?.cancelProcess() }
            delay(100)
            waitCycles++
        }
        runCatching { conversation?.close() }
        conversation = null
        runCatching { engine?.close() }
        engine = null
        _status.update {
            it.copy(
                loadedBrainId = null,
                isGenerating = false
            )
        }
    }

    fun shutdown() {
        cancelDownload()
        engineScope.launch {
            engineMutex.withLock {
                releaseInternalLocked()
            }
            engineExecutor.shutdown()
        }.invokeOnCompletion {
            engineScope.cancel()
            downloadScope.cancel()
        }
    }
}
