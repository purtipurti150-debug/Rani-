# RANI AI — Your Personal AI Girlfriend & Smart Assistant ❤️⚡

RANI AI is a futuristic, intelligent virtual companion and JARVIS-inspired smart assistant for Android. Built with Jetpack Compose, Material 3, Android Speech & TTS engines, Room database, DataStore, and powered by Google Gemini.

---

## 🌟 Key Features

1. **Futuristic Holographic Interface**:
   - Breathing, audio-reactive animated glowing AI orb.
   - Dynamic states: `IDLE`, `LISTENING`, `THINKING`, `SPEAKING`.
   - Dark cyberpunk theme with neon violet, cyber pink, and electric cyan accents.

2. **Warm Female Companion Personality**:
   - Emotional, affectionate, caring, and supportive ("Main yahin hoon! ❤️ Batao, aaj main tumhari kya help karun?").
   - Switches naturally between Hinglish, Hindi (शुद्ध हिन्दी), and English.
   - 3 Persona Styles: **Sweet AI Girlfriend**, **JARVIS Assistant**, and **Code Buddy**.

3. **Android App Control & Launcher**:
   - Discover installed launchable apps on the device.
   - Favorite pinning and real-time search.
   - Voice commands: *"Rani, WhatsApp kholo"*, *"Rani, Chrome kholo"*, *"Rani, Calculator kholo"*.

4. **YouTube Music Voice Assistant**:
   - Direct integration with YouTube for official high-quality music playback.
   - Voice commands: *"Rani, Arijit Singh ka gana chalao"*, *"Play Believer on YouTube"*.
   - Trending artist and playlist chips.

5. **AI Coding & Termux Assistant**:
   - Generate, debug, and explain code in Kotlin, Python, Bash, Java, JavaScript, SQL, C++.
   - Syntax-highlighted code display with one-tap clipboard copy and local snippet saving.
   - Dedicated **Termux Build Guide** for building Android APKs directly on an Android device!

6. **Device Automation & Smart Home IoT**:
   - Instant system shortcuts: Wi-Fi, Bluetooth, Display, Battery Saver, Sound, Alarms, System Settings.
   - Smart Home IoT Bridge for controlling smart lights, thermostats, fans, and locks via voice or touch.

7. **Configurable Gemini Brain in Settings**:
   - Model selection (`gemini-3.8-flash`, `gemini-4-hydrogen`, `gemini-helium`, `gemini-4-neon`, `gemini-4-carbon`, `gemini-3.7-flash`, `gemini-3.5-flash-lite`, `gemini-3.1-pro-preview`, `gemini-2.5-flash-lite`) + live `Fetch Live` model discovery and 404 auto-fallback.
   - Custom API Key input with **Connection Test** button.
   - TTS Pitch (female voice tuning) and Speed adjustment with live voice preview.
   - Local conversation memory toggles and history wipe.

---

## 📦 What's Included in the Exported ZIP

- **Full Kotlin & Jetpack Compose Source Code** (`app/`, `gradle/`, `build.gradle.kts`, `settings.gradle.kts`)
- **Pre-built Android APK** (`public/RaniAI.apk` & `.build-outputs/app-debug.apk`) ready for instant installation
- **GitHub Actions Cloud Build Workflow** (`.github/workflows/build.yml`) — automatically compiles `RaniAI.apk` on push to `main` or `master`
- **Termux Build Script & PDF Guide** (`build_termux.sh`, `TERMUX_BUILD_GUIDE.md`, `RANI_AI_TERMUX_BUILD_GUIDE.pdf`)

---

## 📱 How to Install or Build via Termux / GitHub Actions

### Option A: Install Pre-built APK Directly
1. Unzip the exported project archive on your phone.
2. Open `public/RaniAI.apk` (or `.build-outputs/app-debug.apk`) and tap **Install**.

### Option B: Cloud Build via GitHub Actions (Recommended)
1. Push this project to GitHub (via AI Studio Export or Termux `git push`).
2. Wait 2–3 minutes for the **Build RANI AI APK** GitHub Action to complete.
3. Download **`RaniAI.apk`** directly from your repository's **Releases** or **Actions -> Artifacts** tab.

### Option C: Local Build in Termux
```bash
termux-setup-storage
pkg update -y && pkg upgrade -y
pkg install -y git curl wget unzip gradle
bash build_termux.sh
```

---

## 🤖 Master Prompt for Claude Code Generation

Use this prompt in Claude or Gemini to generate additional features or components:
```text
I am developing an Android Kotlin application named "RANI AI" using Jetpack Compose and Material 3.
The app is a futuristic AI girlfriend and smart assistant with a dark cyberpunk aesthetic (neon purple #A855F7, pink #EC4899, cyan #06B6D4).
Target SDK: 36, minSdk: 24, Compose BOM: 2024.09.00, Gradle Kotlin DSL.
Please generate clean, complete Kotlin source code (no placeholders, all imports included) compatible with standard Gradle builds and Termux compilation.
```

---

## 🔒 Security & Privacy

- **No Hardcoded API Keys**: API keys are injected via `BuildConfig.GEMINI_API_KEY` from Secrets or securely configured via the in-app Settings screen.
- **Local Persistence**: Chat messages and code snippets remain stored strictly on-device in Room SQLite.
- **Microphone Permission**: Requested only when the voice feature is activated.
