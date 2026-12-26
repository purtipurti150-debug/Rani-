#!/bin/bash
# =========================================================
# RANI AI - One-Click Termux Build Script
# =========================================================
set -e

echo "🚀 [1/4] Checking Termux dependencies..."
if ! command -v gradle &> /dev/null; then
    echo "📦 Installing Gradle and OpenJDK 17..."
    pkg update -y && pkg install -y openjdk-17 gradle
fi

echo "🔍 [2/4] Verifying project root..."
if [ ! -f "settings.gradle.kts" ]; then
    echo "❌ Error: settings.gradle.kts not found!"
    echo "👉 Please run: cd ~/rani_ai (or the directory where you unzipped the project)"
    exit 1
fi

echo "⚙️ [3/4] Building APK with Gradle..."
gradle assembleDebug --no-daemon -Dorg.gradle.jvmargs="-Xmx1024m -XX:MaxMetaspaceSize=384m"

echo "📲 [4/4] Exporting APK to Downloads..."
if [ -d "$HOME/storage/downloads" ]; then
    cp app/build/outputs/apk/debug/app-debug.apk "$HOME/storage/downloads/RaniAI.apk"
    echo "✅ SUCCESS! APK saved to your phone's Downloads as 'RaniAI.apk'"
    echo "👉 Open your phone's File Manager -> Downloads -> Tap RaniAI.apk to install!"
else
    echo "⚠️ Storage not set up. APK is at: app/build/outputs/apk/debug/app-debug.apk"
    echo "👉 Run 'termux-setup-storage' to link your Downloads folder."
fi

echo "🎉 RANI AI Build Complete!"
