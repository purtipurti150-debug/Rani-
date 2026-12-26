package com.example.ui.ai

import com.example.data.model.UserSettings
import java.util.Locale

/**
 * 100% Offline Code Generator for RANI Coding Assistant.
 * Produces clean, runnable snippets for Kotlin, Python, Termux/Bash, Java, JavaScript, SQL, and C++
 * completely on-device without any internet connection.
 */
object OfflineCodeEngine {

    fun generateCode(
        prompt: String,
        language: String,
        settings: UserSettings
    ): String {
        val lower = prompt.lowercase(Locale.ROOT)
        val lang = language.trim()

        val snippet = when {
            lang.contains("Termux", ignoreCase = true) || lang.contains("Bash", ignoreCase = true) || lower.contains("termux") ->
                """
                ```bash
                #!/data/data/com.termux/files/usr/bin/bash
                # RANI Offline Termux Script — $prompt
                pkg update -y && pkg upgrade -y
                pkg install -y git openjdk-17 gradle unzip

                termux-setup-storage
                cd ~/rani_ai || exit 1
                gradle assembleDebug --offline

                echo "APK Built: app/build/outputs/apk/debug/app-debug.apk"
                ```
                **Offline Explanation:** Ye Termux script storage setup karke bina internet (`--offline` cached dependencies ke saath) APK compile karti hai.
                """.trimIndent()

            lang.equals("Python", ignoreCase = true) -> when {
                lower.contains("calc") || lower.contains("math") ->
                    """
                    ```python
                    # RANI Offline Python Calculator
                    def calculate(expr: str):
                        allowed = set("0123456789+-*/(). ")
                        if not set(expr).issubset(allowed):
                            raise ValueError("Invalid characters")
                        return eval(expr, {"__builtins__": None}, {})

                    if __name__ == "__main__":
                        while True:
                            q = input("Enter expression (or q): ")
                            if q.lower() == "q":
                                break
                            print("Result:", calculate(q))
                    ```
                    **Offline Explanation:** Safe math evaluator jo offline terminal mein turant run hota hai.
                    """.trimIndent()
                lower.contains("bot") || lower.contains("auto") ->
                    """
                    ```python
                    # RANI Offline Task Automation Script
                    import os
                    import time

                    def organize_folder(path: str):
                        for name in os.listdir(path):
                            full = os.path.join(path, name)
                            if os.path.isfile(full):
                                ext = os.path.splitext(name)[1].lstrip(".") or "other"
                                target_dir = os.path.join(path, ext.upper())
                                os.makedirs(target_dir, exist_ok=True)
                                os.rename(full, os.path.join(target_dir, name))
                        print(f"Organized {path} at {time.strftime('%H:%M:%S')}")

                    if __name__ == "__main__":
                        organize_folder("./downloads")
                    ```
                    **Offline Explanation:** Ye script aapke local files ko extension ke hisaab se folders mein sort karti hai.
                    """.trimIndent()
                else ->
                    """
                    ```python
                    # RANI Offline Python Solution — $prompt
                    from dataclasses import dataclass

                    @dataclass
                    class TaskItem:
                        title: str
                        done: bool = False

                    def run_task():
                        items = [TaskItem("Build Offline App"), TaskItem("Test Locally", True)]
                        for idx, item in enumerate(items, 1):
                            status = "DONE" if item.done else "PENDING"
                            print(f"{idx}. [{status}] {item.title}")

                    if __name__ == "__main__":
                        run_task()
                    ```
                    **Offline Explanation:** Clean dataclass-based Python template ready for offline execution.
                    """.trimIndent()
            }

            lang.equals("JavaScript", ignoreCase = true) ->
                """
                ```javascript
                // RANI Offline JavaScript Solution — $prompt
                const localStoreKey = "rani_offline_items";

                function saveOfflineItem(item) {
                  const list = JSON.parse(localStorage.getItem(localStoreKey) || "[]");
                  list.push({ ...item, savedAt: Date.now() });
                  localStorage.setItem(localStoreKey, JSON.stringify(list));
                  return list;
                }

                console.log(saveOfflineItem({ title: "Offline Ready", status: true }));
                ```
                **Offline Explanation:** Browser `localStorage` par based 100% offline data helper.
                """.trimIndent()

            lang.equals("SQL", ignoreCase = true) ->
                """
                ```sql
                -- RANI Offline SQL Schema & Query — $prompt
                CREATE TABLE IF NOT EXISTS user_notes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    title TEXT NOT NULL,
                    content TEXT NOT NULL,
                    created_at INTEGER DEFAULT (strftime('%s', 'now'))
                );

                INSERT INTO user_notes (title, content)
                VALUES ('Offline Mode', 'Runs locally in SQLite without internet');

                SELECT id, title, content FROM user_notes ORDER BY created_at DESC;
                ```
                **Offline Explanation:** SQLite / Room compatible offline table aur CRUD query.
                """.trimIndent()

            lang.equals("Java", ignoreCase = true) ->
                """
                ```java
                // RANI Offline Java Class — $prompt
                import java.util.ArrayList;
                import java.util.List;

                public class OfflineAssistant {
                    public static void main(String[] args) {
                        List<String> tasks = new ArrayList<>();
                        tasks.add("Initialize Offline Core");
                        tasks.add("Load Local Storage");
                        tasks.forEach(System.out::println);
                    }
                }
                ```
                **Offline Explanation:** Standard Java program jo bina kisi external dependency ke compile aur run hota hai.
                """.trimIndent()

            lang.equals("C++", ignoreCase = true) ->
                """
                ```cpp
                // RANI Offline C++ Program — $prompt
                #include <iostream>
                #include <vector>
                #include <string>

                int main() {
                    std::vector<std::string> steps = {"Offline Engine Ready", "Zero Network Mode"};
                    for (const auto& s : steps) {
                        std::cout << "-> " << s << "\n";
                    }
                    return 0;
                }
                ```
                **Offline Explanation:** Fast native C++17 code jo Termux mein `g++ main.cpp -o app && ./app` se turant run hota hai.
                """.trimIndent()

            // Kotlin default (Login, Room, Retrofit/Offline, Compose)
            lower.contains("room") || lower.contains("database") ->
                """
                ```kotlin
                // RANI Offline Room Entity & DAO
                import androidx.room.*
                import kotlinx.coroutines.flow.Flow

                @Entity(tableName = "local_notes")
                data class LocalNote(
                    @PrimaryKey(autoGenerate = true) val id: Int = 0,
                    val title: String,
                    val body: String
                )

                @Dao
                interface LocalNoteDao {
                    @Query("SELECT * FROM local_notes ORDER BY id DESC")
                    fun observeAll(): Flow<List<LocalNote>>

                    @Insert(onConflict = OnConflictStrategy.REPLACE)
                    suspend fun insert(note: LocalNote)
                }
                ```
                **Offline Explanation:** Room SQLite database setup jo saara data phone ke andar offline save rakhta hai.
                """.trimIndent()

            lower.contains("login") ->
                """
                ```kotlin
                // RANI Offline Jetpack Compose Login Screen
                @Composable
                fun OfflineLoginScreen(onLogin: (String, String) -> Unit) {
                    var username by remember { mutableStateOf("") }
                    var pin by remember { mutableStateOf("") }

                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Offline Vault Login", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(value = pin, onValueChange = { pin = it }, label = { Text("PIN") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(18.dp))
                        Button(onClick = { onLogin(username, pin) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Unlock Offline")
                        }
                    }
                }
                ```
                **Offline Explanation:** Material 3 Compose Login UI jo offline local authentication ke liye ready hai.
                """.trimIndent()

            else ->
                """
                ```kotlin
                // RANI Offline Kotlin Compose Component — $prompt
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
                                Text("Run Offline")
                            }
                        }
                    }
                }
                ```
                **Offline Explanation:** Clean Kotlin Jetpack Compose component generated locally in Offline Mode (${settings.language.title}).
                """.trimIndent()
        }

        return snippet
    }
}
