package com.example.ui.ai

import android.content.Context
import java.io.File

enum class LocalModelFormat(val extension: String, val runtimeLabelHindi: String) {
    LITERTLM(".litertlm", "LiteRT-LM"),
    MEDIAPIPE_TASK(".task", "MediaPipe LLM"),
    GGUF(".gguf", "llama.cpp (.gguf)");

    companion object {
        fun fromFileName(name: String): LocalModelFormat = when {
            name.endsWith(".gguf", ignoreCase = true) -> GGUF
            name.endsWith(".task", ignoreCase = true) || name.endsWith(".bin", ignoreCase = true) -> MEDIAPIPE_TASK
            else -> LITERTLM
        }
    }
}

/**
 * Specification for a real on-device 0.6B - 1.5B parameter LLM model (.litertlm, .task, .gguf).
 * Weights are stored strictly in app-private storage (filesDir/coding_brains) and never inside the APK.
 */
data class LocalCodingBrainSpec(
    val id: String,
    val displayName: String,
    val parameterCount: String,
    val fileName: String,
    val downloadUrl: String,
    val approxSizeMb: Int,
    val minRamGb: Int,
    val badgeHindi: String,
    val descriptionHindi: String,
    val format: LocalModelFormat = LocalModelFormat.fromFileName(fileName),
    val isCustomImported: Boolean = false
)

object LocalCodingBrainCatalog {

    const val BRAIN_DIR_NAME = "coding_brains"

    const val CODING_SYSTEM_INSTRUCTION = """
        तुम 'रानी कोडिंग ब्रेन' हो — Android, Kotlin, Jetpack Compose, Python, Java, JavaScript, C++, SQL और Termux विशेषज्ञ।
        हमेशा साफ़, चलने योग्य (runnable) और आधुनिक कोड लिखो।
        कोड को Markdown ```language ... ``` ब्लॉक में दो और नीचे आसान हिंदी में समझाओ।
    """

    val builtInBrains: List<LocalCodingBrainSpec> = listOf(
        LocalCodingBrainSpec(
            id = "qwen2_5_1_5b_gguf_q4",
            displayName = "Qwen 2.5 1.5B (GGUF Q4)",
            parameterCount = "1.5B पैरामीटर",
            fileName = "qwen2.5-1.5b-instruct-q4_k_m.gguf",
            downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf?download=true",
            approxSizeMb = 1090,
            minRamGb = 4,
            badgeHindi = "llama.cpp • LoRA रेडी",
            descriptionHindi = "5 GB RAM के लिए आदर्श (Q4_K_M, context 2048)। Google Colab में LoRA फाइन-ट्यून करके सीधे वापस डाल सकते हैं।",
            format = LocalModelFormat.GGUF
        ),
        LocalCodingBrainSpec(
            id = "qwen2_5_coder_1_5b",
            displayName = "Qwen 2.5 Coder 1.5B",
            parameterCount = "1.5B पैरामीटर",
            fileName = "Qwen2.5-Coder-1.5B-Instruct_int4.litertlm",
            downloadUrl = "https://huggingface.co/litert-community/Qwen2.5-Coder-1.5B-Instruct/resolve/main/Qwen2.5-Coder-1.5B-Instruct_int4.litertlm?download=true",
            approxSizeMb = 1120,
            minRamGb = 4,
            badgeHindi = "सर्वश्रेष्ठ कोडिंग ब्रेन",
            descriptionHindi = "LiteRT-LM INT4 — Kotlin, Python, JS, SQL और कोड बग फिक्सिंग के लिए खास 1.5B मॉडल।",
            format = LocalModelFormat.LITERTLM
        ),
        LocalCodingBrainSpec(
            id = "qwen3_0_6b",
            displayName = "Qwen 3 (0.6B लाइट)",
            parameterCount = "0.6B पैरामीटर",
            fileName = "Qwen3-0.6B.litertlm",
            downloadUrl = "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B.litertlm?download=true",
            approxSizeMb = 610,
            minRamGb = 3,
            badgeHindi = "Vivo Y19e सुपर फ़ास्ट",
            descriptionHindi = "कम RAM वाले फोन पर सबसे तेज़ चलने वाला न्यूरल ब्रेन (हिंदी व अंग्रेज़ी चैट + कोड)।",
            format = LocalModelFormat.LITERTLM
        ),
        LocalCodingBrainSpec(
            id = "deepseek_r1_1_5b",
            displayName = "DeepSeek-R1 Qwen 1.5B",
            parameterCount = "1.5B पैरामीटर",
            fileName = "DeepSeek-R1-Distill-Qwen-1.5B_multi-prefill-seq_q8_ekv4096.litertlm",
            downloadUrl = "https://huggingface.co/litert-community/DeepSeek-R1-Distill-Qwen-1.5B/resolve/main/DeepSeek-R1-Distill-Qwen-1.5B_multi-prefill-seq_q8_ekv4096.litertlm?download=true",
            approxSizeMb = 1700,
            minRamGb = 6,
            badgeHindi = "गहरा लॉजिक व रीजनिंग",
            descriptionHindi = "सोच-समझकर स्टेप-बाय-स्टेप कोडिंग और अल्गोरिदम हल करने वाला 1.5B मॉडल (Q8)।",
            format = LocalModelFormat.LITERTLM
        ),
        LocalCodingBrainSpec(
            id = "qwen2_5_1_5b",
            displayName = "Qwen 2.5 1.5B Instruct",
            parameterCount = "1.5B पैरामीटर",
            fileName = "Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm",
            downloadUrl = "https://huggingface.co/litert-community/Qwen2.5-1.5B-Instruct/resolve/main/Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm?download=true",
            approxSizeMb = 1650,
            minRamGb = 6,
            badgeHindi = "ऑल-राउंडर 1.5B",
            descriptionHindi = "कोडिंग और सामान्य बातचीत दोनों के लिए सटीक Qwen 1.5B मॉडल (.litertlm)।",
            format = LocalModelFormat.LITERTLM
        )
    )

    fun storageDir(context: Context): File {
        val dir = File(context.filesDir, BRAIN_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun getModelFile(context: Context, spec: LocalCodingBrainSpec): File {
        return File(storageDir(context), spec.fileName)
    }

    fun getTempFile(context: Context, spec: LocalCodingBrainSpec): File {
        return File(storageDir(context), "${spec.fileName}.tmp")
    }

    fun isDownloaded(context: Context, spec: LocalCodingBrainSpec): Boolean {
        val file = getModelFile(context, spec)
        return file.exists() && file.length() > 1024L * 1024L
    }

    fun getAllBrains(context: Context): List<LocalCodingBrainSpec> {
        val builtInNames = builtInBrains.map { it.fileName }.toSet()
        val dir = storageDir(context)
        val customFiles = dir.listFiles()
            ?.filter { file ->
                file.isFile &&
                    (file.name.endsWith(".litertlm", ignoreCase = true) ||
                        file.name.endsWith(".task", ignoreCase = true) ||
                        file.name.endsWith(".bin", ignoreCase = true) ||
                        file.name.endsWith(".gguf", ignoreCase = true)) &&
                    file.name !in builtInNames &&
                    file.length() > 1024L * 1024L
            }
            .orEmpty()
            .map { file ->
                val sizeMb = (file.length() / (1024L * 1024L)).toInt().coerceAtLeast(1)
                val fmt = LocalModelFormat.fromFileName(file.name)
                LocalCodingBrainSpec(
                    id = "custom_${file.name}",
                    displayName = file.nameWithoutExtension.take(28),
                    parameterCount = "कस्टम (${sizeMb} MB)",
                    fileName = file.name,
                    downloadUrl = "",
                    approxSizeMb = sizeMb,
                    minRamGb = 4,
                    badgeHindi = "इम्पोर्टेड • ${fmt.runtimeLabelHindi}",
                    descriptionHindi = "फ़ोन स्टोरेज से जोड़ा गया लोकल ${fmt.extension} मॉडल (${sizeMb} MB)।",
                    format = fmt,
                    isCustomImported = true
                )
            }
        return builtInBrains + customFiles
    }
}
