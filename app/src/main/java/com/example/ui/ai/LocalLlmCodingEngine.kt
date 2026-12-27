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
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import dev.ffmpegkit.llama.LlamaModel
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
    val loadedFormat: LocalModelFormat? = null,
    val loadedBackend: ComputeBackendOption = ComputeBackendOption.CPU,
    val preferredBackend: ComputeBackendOption = ComputeBackendOption.CPU,
    val maxContextTokens: Int = 2048,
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

    val loadedBrainDisplayName: String?
        get() = loadedBrainId?.let { id -> brains.firstOrNull { it.id == id }?.displayName }
}

/**
 * Unified On-Device LLM Runtime supporting ALL three real neural formats:
 * 1) LiteRT-LM (.litertlm)
 * 2) MediaPipe GenAI LlmInference (.task / .bin)
 * 3) Prebuilt llama.cpp AAR via dev.ffmpegkit-maintained:llama-android (.gguf)
 *
 * Enforces RAM safety (default maxContextTokens = 2048 for 5 GB RAM devices) and single-thread JNI safety.
 */
class LocalLlmCodingEngine(private val appContext: Context) {

    companion object {
        private const val TAG = "UnifiedLocalLlmEngine"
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

    // Runtime handles (at most ONE active at a time to protect 5 GB RAM)
    private var litertEngine: Engine? = null
    private var litertConversation: Conversation? = null
    private var mediaPipeLlm: LlmInference? = null
    private var llamaModel: LlamaModel? = null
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

    fun downloadBrain(spec: LocalCodingBrainSpec, wifiCheckPassed: Boolean = true) {
        if (!wifiCheckPassed) {
            _status.update {
                it.copy(errorMessage = "Wi-Fi-only सुरक्षा चालू है। कृपया Wi-Fi से जुड़ें या सेटिंग्स में मोबाइल डेटा की इजाज़त दें।")
            }
            return
        }
        if (spec.downloadUrl.isBlank() || _status.value.isDownloading) return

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
                    .header("User-Agent", "RaniAI-Android/2.0")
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
                            var bytesRead = 0L
                            var lastUiUpdate = 0L

                            while (true) {
                                if (this.coroutineContext[Job]?.isActive != true) {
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

                // Atomic swap to protect existing working model file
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
                        statusMessage = "${spec.displayName} सुरक्षित सेव हो गया! अब 'ब्रेन लोड करें' दबाएं।"
                    )
                }
            } catch (_: CancellationException) {
                tmpFile.delete()
                _status.update {
                    it.copy(
                        isDownloading = false,
                        downloadingBrainId = null,
                        downloadProgress = 0f,
                        statusMessage = "डाउनलोड रोका गया (पुराना डेटा सुरक्षित है)।"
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

    fun cancelDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
    }

    fun importBrainFromUri(uri: Uri) {
        downloadScope.launch {
            var tmpFile: File? = null
            try {
                val rawName = resolveFileName(uri) ?: "custom_model_${System.currentTimeMillis()}.gguf"
                val safeName = if (rawName.endsWith(".litertlm", true) ||
                    rawName.endsWith(".task", true) ||
                    rawName.endsWith(".bin", true) ||
                    rawName.endsWith(".gguf", true)
                ) {
                    rawName
                } else {
                    "$rawName.gguf"
                }

                val dir = LocalCodingBrainCatalog.storageDir(appContext)
                val destFile = File(dir, safeName)
                tmpFile = File(dir, "$safeName.tmp")

                _status.update {
                    it.copy(
                        isDownloading = true,
                        downloadProgress = 0f,
                        errorMessage = null,
                        statusMessage = "$safeName ऐप मेमोरी में सुरक्षित कॉपी हो रहा है..."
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
                        statusMessage = "$safeName (${LocalModelFormat.fromFileName(safeName).runtimeLabelHindi}) जुड़ गया! अब लोड करके ऑफ़लाइन चलाएं।"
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

    fun loadBrain(
        spec: LocalCodingBrainSpec,
        backendOption: ComputeBackendOption = _status.value.preferredBackend,
        maxContextTokens: Int = 2048
    ) {
        engineScope.launch {
            engineMutex.withLock {
                val modelFile = LocalCodingBrainCatalog.getModelFile(appContext, spec)
                if (!modelFile.exists() || modelFile.length() < 1024L * 1024L) {
                    _status.update {
                        it.copy(errorMessage = "पहले ${spec.displayName} मॉडल डाउनलोड या फ़ोन से इम्पोर्ट करें।")
                    }
                    return@withLock
                }

                val safeContext = maxContextTokens.coerceIn(512, 2048)

                if (_status.value.loadedBrainId == spec.id &&
                    _status.value.loadedBackend == backendOption &&
                    hasActiveNativeHandle()
                ) {
                    _status.update { it.copy(statusMessage = "${spec.displayName} पहले से मेमोरी में तैयार है।") }
                    return@withLock
                }

                _status.update {
                    it.copy(
                        isLoadingModel = true,
                        errorMessage = null,
                        maxContextTokens = safeContext,
                        statusMessage = "${spec.displayName} (${spec.format.runtimeLabelHindi}, ctx $safeContext) RAM में लोड हो रहा है..."
                    )
                }

                releaseInternalLocked()

                try {
                    val actualBackend = when (spec.format) {
                        LocalModelFormat.LITERTLM -> initLiteRtLmLocked(modelFile, backendOption)
                        LocalModelFormat.MEDIAPIPE_TASK -> initMediaPipeLocked(modelFile, safeContext)
                        LocalModelFormat.GGUF -> initLlamaCppLocked(modelFile, safeContext)
                    }

                    _status.update {
                        it.copy(
                            loadedBrainId = spec.id,
                            loadedFormat = spec.format,
                            loadedBackend = actualBackend,
                            isLoadingModel = false,
                            maxContextTokens = safeContext,
                            statusMessage = "${spec.displayName} (${spec.format.runtimeLabelHindi}) सक्रिय है!"
                        )
                    }
                } catch (t: Throwable) {
                    Log.e(TAG, "Failed loading ${spec.fileName}", t)
                    releaseInternalLocked()
                    _status.update {
                        it.copy(
                            loadedBrainId = null,
                            loadedFormat = null,
                            isLoadingModel = false,
                            statusMessage = null,
                            errorMessage = "मॉडल लोड नहीं हो सका: ${t.localizedMessage ?: "RAM कम पड़ सकती है"}। 5 GB RAM के लिए Qwen3 0.6B या Qwen2.5 1.5B Q4 आज़माएं।"
                        )
                    }
                }
            }
        }
    }

    private fun initLiteRtLmLocked(
        modelFile: File,
        requested: ComputeBackendOption
    ): ComputeBackendOption {
        val candidates = if (requested == ComputeBackendOption.GPU) {
            listOf(ComputeBackendOption.GPU, ComputeBackendOption.CPU)
        } else {
            listOf(ComputeBackendOption.CPU)
        }
        var lastError: Throwable? = null
        for (candidate in candidates) {
            try {
                val sdkBackend = if (candidate == ComputeBackendOption.GPU) Backend.GPU() else Backend.CPU()
                val config = EngineConfig(
                    modelPath = modelFile.absolutePath,
                    backend = sdkBackend,
                    cacheDir = appContext.cacheDir.path
                )
                val newEngine = Engine(config).also { it.initialize() }
                val newConv = newEngine.createConversation(
                    ConversationConfig(
                        systemInstruction = Contents.of(LocalCodingBrainCatalog.CODING_SYSTEM_INSTRUCTION),
                        samplerConfig = SamplerConfig(topK = 24, topP = 0.90, temperature = 0.45)
                    )
                )
                litertEngine = newEngine
                litertConversation = newConv
                return candidate
            } catch (t: Throwable) {
                lastError = t
                runCatching { litertConversation?.close() }
                litertConversation = null
                runCatching { litertEngine?.close() }
                litertEngine = null
            }
        }
        throw lastError ?: IllegalStateException("LiteRT-LM आरंभ नहीं हो सका")
    }

    private fun initMediaPipeLocked(modelFile: File, safeContext: Int): ComputeBackendOption {
        val options = LlmInference.LlmInferenceOptions.builder()
            .setModelPath(modelFile.absolutePath)
            .setMaxTokens(safeContext)
            .build()
        mediaPipeLlm = LlmInference.createFromOptions(appContext, options)
        return ComputeBackendOption.CPU
    }

    private suspend fun initLlamaCppLocked(modelFile: File, safeContext: Int): ComputeBackendOption {
        val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
        llamaModel = Llama.loadModel(
            modelPath = modelFile.absolutePath,
            config = LlamaConfig(
                contextSize = safeContext,
                threads = threads
            )
        )
        return ComputeBackendOption.CPU
    }

    private fun hasActiveNativeHandle(): Boolean =
        litertEngine != null || mediaPipeLlm != null || llamaModel != null

    fun unloadBrain() {
        engineScope.launch {
            engineMutex.withLock {
                releaseInternalLocked()
                _status.update {
                    it.copy(statusMessage = "लोकल मॉडल RAM से अनलोड हो गया (मेमोरी मुक्त)।")
                }
            }
        }
    }

    /**
     * Generates a chat or coding reply using the currently loaded on-device LLM runtime
     * (.litertlm, .task, or .gguf) with the exact unified Dynamic System Prompt.
     */
    suspend fun generateWithSystemPrompt(
        systemPrompt: String,
        userPrompt: String,
        maxNewTokens: Int = 512,
        onChunk: (String) -> Unit = {}
    ): Result<String> = withContext(engineDispatcher) {
        if (!hasActiveNativeHandle()) {
            return@withContext Result.failure(IllegalStateException("कोई लोकल LLM मॉडल लोड नहीं है।"))
        }

        _status.update { it.copy(isGenerating = true, errorMessage = null) }
        try {
            val activeLiteRt = litertEngine
            val activeMediaPipe = mediaPipeLlm
            val activeLlama = llamaModel

            when {
                activeLiteRt != null -> {
                    val freshConv = activeLiteRt.createConversation(
                        ConversationConfig(
                            systemInstruction = Contents.of(systemPrompt),
                            samplerConfig = SamplerConfig(topK = 24, topP = 0.90, temperature = 0.55)
                        )
                    )
                    litertConversation?.let { runCatching { it.close() } }
                    litertConversation = freshConv

                    val builder = StringBuilder()
                    freshConv.sendMessageAsync(userPrompt).collect { chunk ->
                        val textChunk = chunk.toString()
                        if (textChunk.isNotEmpty()) {
                            builder.append(textChunk)
                            onChunk(builder.toString())
                        }
                    }
                    Result.success(builder.toString())
                }

                activeMediaPipe != null -> {
                    val combined = "$systemPrompt\n\nयूज़र: $userPrompt\nरानी:"
                    val reply = activeMediaPipe.generateResponse(combined).orEmpty()
                    onChunk(reply)
                    Result.success(reply)
                }

                activeLlama != null -> {
                    val completion = Llama.complete(
                        model = activeLlama,
                        prompt = userPrompt,
                        systemPrompt = systemPrompt,
                        maxTokens = maxNewTokens.coerceIn(64, 1024)
                    )
                    val reply = completion.text
                    onChunk(reply)
                    Result.success(reply)
                }

                else -> Result.failure(IllegalStateException("कोई सक्रिय रनटाइम उपलब्ध नहीं है।"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Local inference error", e)
            Result.failure(Exception("लोकल LLM त्रुटि: ${e.localizedMessage ?: "अज्ञात समस्या"}"))
        } finally {
            _status.update { it.copy(isGenerating = false) }
        }
    }

    suspend fun generateCodeStreaming(
        prompt: String,
        language: String,
        onChunk: (String) -> Unit
    ): Result<String> {
        val formattedPrompt = """
            भाषा / टारगेट: $language
            अनुरोध: $prompt

            साफ़, सही और चलने वाला $language कोड दें, फिर आसान हिंदी में समझाएं।
        """.trimIndent()
        return generateWithSystemPrompt(
            systemPrompt = LocalCodingBrainCatalog.CODING_SYSTEM_INSTRUCTION,
            userPrompt = formattedPrompt,
            maxNewTokens = 768,
            onChunk = onChunk
        )
    }

    fun stopGeneration() {
        engineScope.launch {
            runCatching { litertConversation?.cancelProcess() }
            _status.update { it.copy(isGenerating = false) }
        }
    }

    private suspend fun releaseInternalLocked() {
        var waitCycles = 0
        while (_status.value.isGenerating && waitCycles < 30) {
            runCatching { litertConversation?.cancelProcess() }
            delay(100)
            waitCycles++
        }
        runCatching { litertConversation?.close() }
        litertConversation = null
        runCatching { litertEngine?.close() }
        litertEngine = null
        runCatching { mediaPipeLlm?.close() }
        mediaPipeLlm = null
        llamaModel?.let { model ->
            runCatching { Llama.releaseModel(model) }
        }
        llamaModel = null
        _status.update {
            it.copy(
                loadedBrainId = null,
                loadedFormat = null,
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
