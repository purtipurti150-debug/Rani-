package com.example.ui.ai

import android.content.Context
import java.io.File

/**
 * Specification for a real on-device 0.6B - 1.5B parameter LiteRT-LM coding model (.litertlm).
 * Weights are stored exclusively in app-private storage (filesDir/coding_brains) and never inside the APK.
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
    val isCustomImported: Boolean = false
)

object LocalCodingBrainCatalog {

    const val BRAIN_DIR_NAME = "coding_brains"

    const val CODING_SYSTEM_INSTRUCTION = """
        आप 'रानी कोडिंग ब्रेन' (RANI Coding Brain) हैं — Android, Kotlin, Jetpack Compose, Python, Java, JavaScript, C++, SQL और Termux विशेषज्ञ।
        हमेशा साफ़, चलने योग्य (runnable) और आधुनिक कोड लिखें।
        कोड को Markdown ```language ... ``` ब्लॉक में दें और नीचे संक्षिप्त व आसान हिंदी में समझाएं।
    """

    val builtInBrains: List<LocalCodingBrainSpec> = listOf(
        LocalCodingBrainSpec(
            id = "qwen2_5_coder_1_5b",
            displayName = "Qwen 2.5 Coder 1.5B",
            parameterCount = "1.5B पैरामीटर",
            fileName = "Qwen2.5-Coder-1.5B-Instruct_int4.litertlm",
            downloadUrl = "https://huggingface.co/litert-community/Qwen2.5-Coder-1.5B-Instruct/resolve/main/Qwen2.5-Coder-1.5B-Instruct_int4.litertlm?download=true",
            approxSizeMb = 1120,
            minRamGb = 4,
            badgeHindi = "सर्वश्रेष्ठ कोडिंग ब्रेन",
            descriptionHindi = "1.5 बिलियन पैरामीटर (INT4) — Kotlin, Python, JS, SQL और कोड बग फिक्सिंग के लिए खास मॉडल।"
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
            descriptionHindi = "सोच-समझकर स्टेप-बाय-स्टेप कोडिंग और अल्गोरिदम हल करने वाला 1.5B मॉडल (Q8)।"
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
            descriptionHindi = "कोडिंग + सामान्य सवाल दोनों के लिए तेज और सटीक Qwen 1.5B मॉडल।"
        ),
        LocalCodingBrainSpec(
            id = "qwen3_0_6b",
            displayName = "Qwen 3 (0.6B लाइट)",
            parameterCount = "0.6B पैरामीटर",
            fileName = "Qwen3-0.6B.litertlm",
            downloadUrl = "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B.litertlm?download=true",
            approxSizeMb = 610,
            minRamGb = 3,
            badgeHindi = "Vivo Y19e (4GB RAM) फ़ास्ट",
            descriptionHindi = "कम RAM व कम स्टोरेज वाले फोन पर बिजली की रफ़्तार से चलने वाला मिनी न्यूरल ब्रेन।"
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
        return file.exists() && file.length() > 1024L * 1024L // At least 1 MB real weights
    }

    fun getAllBrains(context: Context): List<LocalCodingBrainSpec> {
        val builtInNames = builtInBrains.map { it.fileName }.toSet()
        val dir = storageDir(context)
        val customFiles = dir.listFiles()
            ?.filter { file ->
                file.isFile &&
                    (file.name.endsWith(".litertlm", ignoreCase = true) ||
                        file.name.endsWith(".task", ignoreCase = true)) &&
                    file.name !in builtInNames &&
                    file.length() > 1024L * 1024L
            }
            .orEmpty()
            .map { file ->
                val sizeMb = (file.length() / (1024L * 1024L)).toInt().coerceAtLeast(1)
                LocalCodingBrainSpec(
                    id = "custom_${file.name}",
                    displayName = file.nameWithoutExtension.take(28),
                    parameterCount = "कस्टम ब्रेन (~${sizeMb} MB)",
                    fileName = file.name,
                    downloadUrl = "",
                    approxSizeMb = sizeMb,
                    minRamGb = 4,
                    badgeHindi = "इम्पोर्टेड मॉडल",
                    descriptionHindi = "फ़ोन स्टोरेज से जोड़ा गया लोकल .litertlm मॉडल (${sizeMb} MB)।",
                    isCustomImported = true
                )
            }
        return builtInBrains + customFiles
    }
}
