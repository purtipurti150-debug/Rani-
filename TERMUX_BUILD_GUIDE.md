# 👑 RANI AI - Termux Setup & Build Guide (ZIP to APK)

This guide explains how to extract and build the **RANI AI** Android app directly on your Android phone using **Termux**.

---

## 📥 1. Where is the ZIP File?

When you export or download the project from AI Studio, it downloads to your phone's default Downloads folder:
- **Phone Path:** `/storage/emulated/0/Download/rani_ai_source.zip`
- **Termux Path:** `~/storage/downloads/rani_ai_source.zip`

---

## ⚡ 2. Quick One-Liner (Fastest Method)

Open Termux and run this single command to copy, unzip, and build:

```bash
termux-setup-storage && cp ~/storage/downloads/rani_ai_source.zip ~/ && unzip -o ~/rani_ai_source.zip -d ~/rani_ai && cd ~/rani_ai && bash build_termux.sh
```

---

## 🛠️ 3. Step-by-Step Instructions

### Step 1: Grant Storage Permission in Termux
```bash
termux-setup-storage
```
*A permission popup will appear on your phone asking for storage access. Tap **ALLOW**.*

### Step 2: Install JDK 17 & Gradle
```bash
pkg update -y && pkg upgrade -y
pkg install -y openjdk-17 unzip wget git gradle
```

### Step 3: Copy and Unzip the Project
```bash
# Check that the ZIP is in Downloads:
ls -la ~/storage/downloads/rani_ai*.zip

# Copy to Termux home directory:
cp ~/storage/downloads/rani_ai_source.zip ~/
cd ~

# Unzip into rani_ai folder:
unzip -o rani_ai_source.zip -d rani_ai

# Enter project directory:
cd rani_ai
```

### Step 4: Build the APK
```bash
# Run the automated build script:
bash build_termux.sh

# OR run Gradle directly:
gradle assembleDebug --no-daemon -Dorg.gradle.jvmargs="-Xmx1024m"
```

### Step 5: Install the APK
The script automatically copies the APK to:
```
~/storage/downloads/RaniAI.apk
```
Open your phone's **File Manager** -> **Downloads** -> tap **RaniAI.apk** -> **Install**!

---

## ❌ Common Termux Errors & Fixes

### 1. `unzip: cannot find or open rani_ai_source.zip`
- **Cause:** You ran the unzip command in your home directory before copying the ZIP file from Downloads.
- **Fix:** Run `cp ~/storage/downloads/rani_ai_source.zip ~/` first.

### 2. `Directory does not contain a Gradle build`
- **Cause:** You ran `gradle assembleDebug` from `~` (home) instead of `~/rani_ai`.
- **Fix:** Run `cd ~/rani_ai` before running gradle.

### 3. Out of Memory / Gradle Daemon Killed
- **Cause:** High memory consumption on phones with limited RAM.
- **Fix:** Build with memory limits:
  ```bash
  gradle assembleDebug --no-daemon -Dorg.gradle.jvmargs="-Xmx1024m -XX:MaxMetaspaceSize=384m"
  ```

---

## 🧠 Gemini AI Configuration in App

1. Open **RANI AI** on your phone.
2. Tap the **Settings** icon (top right).
3. Get a free API Key from: [Google AI Studio](https://aistudio.google.com/app/apikey).
4. Enter the key and tap **Test & Save Key**.
5. Select **gemini-3.8-flash** for ultra-fast, responsive chat.

---

## ☁️ Alternative: Cloud APK Build via GitHub Actions

If your phone hits RAM limits during local Gradle builds, push the unzipped folder to GitHub:
`.github/workflows/build.yml` will automatically compile `RaniAI.apk` in the cloud using JDK 21 and publish it under **Releases** and **Actions -> Artifacts**.
