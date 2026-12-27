package com.example.ui.ai

import com.example.data.model.UserSettings
import java.util.Locale

/**
 * 100% Offline Instant Code Generator & Debugger for RANI Coding Assistant.
 * Serves as an instant zero-RAM fallback whenever a 0.6B-1.5B neural .litertlm brain
 * is not yet downloaded or loaded.
 */
object OfflineCodeEngine {

    fun generateCode(
        prompt: String,
        language: String,
        settings: UserSettings
    ): String {
        val lower = prompt.lowercase(Locale.ROOT)
        val lang = language.trim()

        return when {
            lower.contains("debug") || lower.contains("error") || lower.contains("fix") ||
                lower.contains("सुधार") || lower.contains("त्रुटि") || lower.contains("बग") ->
                generateDebugGuide(prompt, lang)

            lang.contains("Termux", ignoreCase = true) || lang.contains("Bash", ignoreCase = true) || lower.contains("termux") ->
                """
                ```bash
                #!/data/data/com.termux/files/usr/bin/bash
                # RANI ऑफ़लाइन Termux स्क्रिप्ट — $prompt
                pkg update -y && pkg upgrade -y
                pkg install -y git openjdk-17 gradle unzip aapt2

                termux-setup-storage
                cd ~/rani_ai || exit 1
                gradle assembleDebug --offline

                echo "APK तैयार है: app/build/outputs/apk/debug/app-debug.apk"
                ```
                **तुरंत ऑफ़लाइन विवरण:** यह Termux स्क्रिप्ट स्टोरेज सेट करके बिना इंटरनेट (`--offline`) के Debug APK कंपाइल करती है।
                """.trimIndent()

            lang.equals("Python", ignoreCase = true) -> when {
                lower.contains("calc") || lower.contains("math") || lower.contains("जोड़") ->
                    """
                    ```python
                    # RANI ऑफ़लाइन Python कैलकुलेटर
                    import ast
                    import operator as op

                    OPS = {ast.Add: op.add, ast.Sub: op.sub, ast.Mult: op.mul, ast.Div: op.truediv, ast.Pow: op.pow}

                    def eval_node(node):
                        if isinstance(node, ast.Constant) and isinstance(node.value, (int, float)):
                            return node.value
                        if isinstance(node, ast.BinOp) and type(node.op) in OPS:
                            return OPS[type(node.op)](eval_node(node.left), eval_node(node.right))
                        raise ValueError("अमान्य गणित अभिव्यक्ति")

                    def calculate(expr: str) -> float:
                        return float(eval_node(ast.parse(expr, mode="eval").body))

                    if __name__ == "__main__":
                        print("परिणाम:", calculate("(25 * 4) + 18 / 3"))
                    ```
                    **तुरंत ऑफ़लाइन विवरण:** `ast` आधारित सुरक्षित Python कैलकुलेटर जो बिना `eval()` जोखिम के काम करता है।
                    """.trimIndent()

                lower.contains("bot") || lower.contains("auto") || lower.contains("फ़ाइल") || lower.contains("file") ->
                    """
                    ```python
                    # RANI ऑफ़लाइन Python ऑटोमेशन स्क्रिप्ट
                    from pathlib import Path

                    def organize_folder(folder_path: str) -> int:
                        root = Path(folder_path)
                        moved = 0
                        for item in root.iterdir():
                            if item.is_file():
                                ext = item.suffix.lstrip(".").upper() or "OTHER"
                                target_dir = root / ext
                                target_dir.mkdir(exist_ok=True)
                                item.rename(target_dir / item.name)
                                moved += 1
                        return moved

                    if __name__ == "__main__":
                        count = organize_folder("./downloads")
                        print(f"{count} फ़ाइलें व्यवस्थित की गईं")
                    ```
                    **तुरंत ऑफ़लाइन विवरण:** यह स्क्रिप्ट डाउनलोड फ़ोल्डर की फ़ाइलों को अपने-आप टाइप के अनुसार अलग फ़ोल्डर में रखती है।
                    """.trimIndent()

                else ->
                    """
                    ```python
                    # RANI ऑफ़लाइन Python समाधान — $prompt
                    from dataclasses import dataclass, field
                    from typing import List

                    @dataclass
                    class CodeTask:
                        title: str
                        completed: bool = False
                        tags: List[str] = field(default_factory=list)

                    def main() -> None:
                        tasks = [
                            CodeTask("ऑफ़लाइन डेटा लोड करें", True, ["sqlite", "local"]),
                            CodeTask("परिणाम दिखाएं", False, ["cli"])
                        ]
                        for idx, task in enumerate(tasks, 1):
                            mark = "✓" if task.completed else "•"
                            print(f"{idx}. [{mark}] {task.title}")

                    if __name__ == "__main__":
                        main()
                    ```
                    **तुरंत ऑफ़लाइन विवरण:** साफ़ Dataclass Python टेम्पलेट। गहरे कस्टम लॉजिक के लिए ऊपर से 1.5B कोडिंग ब्रेन लोड करें।
                    """.trimIndent()
            }

            lang.equals("JavaScript", ignoreCase = true) ->
                """
                ```javascript
                // RANI ऑफ़लाइन JavaScript हेल्पर — $prompt
                const STORAGE_KEY = "rani_offline_items";

                export function saveOfflineItem(title, payload = {}) {
                  const items = JSON.parse(localStorage.getItem(STORAGE_KEY) || "[]");
                  const entry = { id: crypto.randomUUID(), title, payload, savedAt: Date.now() };
                  items.unshift(entry);
                  localStorage.setItem(STORAGE_KEY, JSON.stringify(items));
                  return items;
                }

                export function getOfflineItems() {
                  return JSON.parse(localStorage.getItem(STORAGE_KEY) || "[]");
                }
                ```
                **तुरंत ऑफ़लाइन विवरण:** ब्राउज़र के `localStorage` पर चलने वाला तेज़ ऑफ़लाइन डेटा मॉड्यूल।
                """.trimIndent()

            lang.equals("SQL", ignoreCase = true) ->
                """
                ```sql
                -- RANI ऑफ़लाइन SQL स्कीमा और क्वेरी — $prompt
                CREATE TABLE IF NOT EXISTS code_notes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    title TEXT NOT NULL,
                    language TEXT NOT NULL DEFAULT 'Kotlin',
                    body TEXT NOT NULL,
                    created_at INTEGER NOT NULL DEFAULT (strftime('%s', 'now'))
                );

                CREATE INDEX IF NOT EXISTS idx_code_notes_lang ON code_notes(language);

                INSERT INTO code_notes (title, language, body)
                VALUES ('ऑफ़लाइन मोड', 'Kotlin', 'बिना इंटरनेट SQLite में सुरक्षित');

                SELECT id, title, language, created_at
                FROM code_notes
                ORDER BY created_at DESC
                LIMIT 20;
                ```
                **तुरंत ऑफ़लाइन विवरण:** इंडेक्स के साथ तेज़ SQLite / Android Room क्वेरी।
                """.trimIndent()

            lang.equals("Java", ignoreCase = true) ->
                """
                ```java
                // RANI ऑफ़लाइन Java प्रोग्राम — $prompt
                import java.util.List;

                public class OfflineRunner {
                    public record Task(String name, boolean done) {}

                    public static void main(String[] args) {
                        List<Task> tasks = List.of(
                            new Task("लोकल इंजन शुरू", true),
                            new Task("डेटा प्रोसेस", false)
                        );
                        tasks.forEach(t -> System.out.println((t.done() ? "[✓] " : "[ ] ") + t.name()));
                    }
                }
                ```
                **तुरंत ऑफ़लाइन विवरण:** आधुनिक Java Record सिंटैक्स के साथ तुरंत चलने वाला क्लास उदाहरण।
                """.trimIndent()

            lang.equals("C++", ignoreCase = true) ->
                """
                ```cpp
                // RANI ऑफ़लाइन C++17 प्रोग्राम — $prompt
                #include <iostream>
                #include <string>
                #include <vector>

                int main() {
                    const std::vector<std::string> steps = {
                        "RANI ऑफ़लाइन C++ इंजन तैयार",
                        "ज़्यादा जटिल कोड के लिए 1.5B मॉडल चुनें"
                    };
                    for (const auto& step : steps) {
                        std::cout << "-> " << step << '\n';
                    }
                    return 0;
                }
                ```
                **तुरंत ऑफ़लाइन विवरण:** Termux में `g++ -std=c++17 main.cpp -o app && ./app` से चलाएं।
                """.trimIndent()

            lower.contains("room") || lower.contains("database") || lower.contains("डेटाबेस") ->
                """
                ```kotlin
                // RANI ऑफ़लाइन Room Entity, DAO और Repository
                import androidx.room.*
                import kotlinx.coroutines.flow.Flow

                @Entity(tableName = "local_notes")
                data class LocalNote(
                    @PrimaryKey(autoGenerate = true) val id: Int = 0,
                    val title: String,
                    val body: String,
                    val updatedAt: Long = System.currentTimeMillis()
                )

                @Dao
                interface LocalNoteDao {
                    @Query("SELECT * FROM local_notes ORDER BY updatedAt DESC")
                    fun observeAll(): Flow<List<LocalNote>>

                    @Insert(onConflict = OnConflictStrategy.REPLACE)
                    suspend fun upsert(note: LocalNote)

                    @Delete
                    suspend fun delete(note: LocalNote)
                }
                ```
                **तुरंत ऑफ़लाइन विवरण:** पूरा SQLite Room डेटा लेयर जो सारा डेटा फ़ोन पर सेव रखता है।
                """.trimIndent()

            lower.contains("viewmodel") || lower.contains("mvvm") || lower.contains("state") ->
                """
                ```kotlin
                // RANI ऑफ़लाइन Compose MVVM ViewModel
                import androidx.lifecycle.ViewModel
                import kotlinx.coroutines.flow.MutableStateFlow
                import kotlinx.coroutines.flow.StateFlow
                import kotlinx.coroutines.flow.asStateFlow
                import kotlinx.coroutines.flow.update

                data class ScreenUiState(
                    val query: String = "",
                    val isBusy: Boolean = false,
                    val items: List<String> = emptyList()
                )

                class FeatureViewModel : ViewModel() {
                    private val _uiState = MutableStateFlow(ScreenUiState())
                    val uiState: StateFlow<ScreenUiState> = _uiState.asStateFlow()

                    fun onQueryChange(newQuery: String) {
                        _uiState.update { it.copy(query = newQuery) }
                    }
                }
                ```
                **तुरंत ऑफ़लाइन विवरण:** यूनिडायरेक्शनल स्टेट फ्लो के साथ साफ़ Jetpack Compose `ViewModel`।
                """.trimIndent()

            lower.contains("नोट") || lower.contains("note") || lower.contains("todo") ->
                """
                ```kotlin
                // रानी ऑफ़लाइन नोट्स कार्ड (Jetpack Compose)
                @Composable
                fun OfflineNoteCard(title: String, body: String, onSave: () -> Unit) {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            Text(body, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = onSave) {
                                Text("ऑफ़लाइन सेव करें")
                            }
                        }
                    }
                }
                ```
                **तुरंत ऑफ़लाइन विवरण:** यह मटेरियल 3 Compose नोट कार्ड बिना इंटरनेट के लोकल डेटा सेव करने के लिए तैयार है।
                """.trimIndent()

            else ->
                """
                ```kotlin
                // रानी ऑफ़लाइन Kotlin Compose कॉम्पोनेंट — $prompt
                @Composable
                fun OfflineActionCard(
                    title: String = "${prompt.take(36).replace("\"", "'")}",
                    onTrigger: () -> Unit
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = title, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = onTrigger) {
                                Text("ऑफ़लाइन चलाएं")
                            }
                        }
                    }
                }
                ```
                **तुरंत ऑफ़लाइन विवरण (${settings.language.title}):** यह इंस्टेंट बिल्ट-इन टेम्पलेट है। किसी भी मनचाहे सवाल का असली AI कोडिंग जवाब पाने के लिए ऊपर **"1B–1.5B कोडिंग ब्रेन"** डाउनलोड करके लोड करें।
                """.trimIndent()
        }
    }

    private fun generateDebugGuide(prompt: String, lang: String): String {
        return when {
            lang.equals("Python", ignoreCase = true) ->
                """
                ```python
                # ऑफ़लाइन डीबग और एरर हैंडलिंग चेकलिस्ट — ${prompt.take(40)}
                import logging
                logging.basicConfig(level=logging.INFO)

                def safe_execute(fn, *args, **kwargs):
                    try:
                        return fn(*args, **kwargs)
                    except Exception as exc:
                        logging.exception("त्रुटि मिली: %s", exc)
                        return None
                ```
                **डीबग सलाह:** `traceback`/`logging` का उपयोग करें और `None` मानों की पहले जांच करें।
                """.trimIndent()

            else ->
                """
                ```kotlin
                // सुरक्षित Kotlin डीबग व Null-Check पैटर्न — ${prompt.take(40)}
                inline fun <T> runSafeOffline(tag: String = "RaniDebug", block: () -> T): Result<T> {
                    return try {
                        Result.success(block())
                    } catch (e: Throwable) {
                        android.util.Log.e(tag, "त्रुटि: ${'$'}{e.localizedMessage}", e)
                        Result.failure(e)
                    }
                }
                ```
                **डीबग सलाह:** `NullPointerException` से बचने के लिए `?.let {}` और `runCatching {}` अपनाएं। पूरे कोड का डीप विश्लेषण करने के लिए 1.5B कोडिंग ब्रेन लोड करें।
                """.trimIndent()
        }
    }
}
