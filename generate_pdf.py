import sys
import os

class PDFWriter:
    def __init__(self):
        self.objects = []
        
    def add(self, data):
        if isinstance(data, str):
            data = data.encode('latin1')
        self.objects.append(data)
        return len(self.objects)

def escape_pdf(text):
    return text.replace('\\', '\\\\').replace('(', '\\(').replace(')', '\\)')

def build_pdf():
    # Page dimensions: A4 is 595 x 842 points
    # Margin: 45 left/right, 50 top/bottom
    
    pages = []
    
    # We will build page content streams
    # Helper to create styled pages
    def create_page_stream(draw_ops):
        return "\n".join(draw_ops)
        
    # Let's define the content for 3 comprehensive pages:
    # Page 1: Overview, Architecture, Downloading & Moving ZIP to Termux
    # Page 2: Step-by-Step Termux Commands & Building APK
    # Page 3: Troubleshooting, Android SDK in Termux, Gemini Setup & Claude Prompt
    
    # --- PAGE 1 ---
    p1 = []
    # Background subtle border / header bar
    p1.append("0.05 0.08 0.15 rg") # dark cyberpunk navy
    p1.append("0 770 595 72 re f")
    p1.append("0.0 0.85 0.95 rg") # cyan accent line
    p1.append("0 766 595 4 re f")
    
    # Header text
    p1.append("BT")
    p1.append("/F2 22 Tf") # Helvetica-Bold
    p1.append("1 1 1 rg") # White
    p1.append("50 805 Td (RANI AI - COMPLETE TERMUX BUILD & SETUP GUIDE) Tj")
    p1.append("ET")
    
    p1.append("BT")
    p1.append("/F1 11 Tf") # Helvetica
    p1.append("0.0 0.9 1 rg")
    p1.append("50 782 Td (Version 2.0 | From ZIP to Running Android APK | JARVIS-Style AI Companion) Tj")
    p1.append("ET")
    
    # Section 1
    y = 735
    def add_section(ops, title, y_pos):
        ops.append("0.1 0.15 0.25 rg")
        ops.append(f"45 {y_pos - 4} 505 22 re f")
        ops.append("0.0 0.85 0.95 rg")
        ops.append(f"45 {y_pos - 4} 4 22 re f")
        ops.append("BT")
        ops.append("/F2 13 Tf")
        ops.append("1 1 1 rg")
        ops.append(f"55 {y_pos+2} Td ({escape_pdf(title)}) Tj")
        ops.append("ET")
        return y_pos - 26

    def add_paragraph(ops, text, y_pos, size=10, bold=False, color=(0.15, 0.15, 0.15)):
        ops.append("BT")
        ops.append(f"/F{2 if bold else 1} {size} Tf")
        ops.append(f"{color[0]} {color[1]} {color[2]} rg")
        ops.append(f"50 {y_pos} Td ({escape_pdf(text)}) Tj")
        ops.append("ET")
        return y_pos - (size + 5)

    def add_code_box(ops, lines, y_pos):
        box_h = len(lines) * 14 + 14
        ops.append("0.92 0.94 0.97 rg")
        ops.append(f"50 {y_pos - box_h + 10} 495 {box_h} re f")
        ops.append("0.7 0.75 0.82 RG 1 w")
        ops.append(f"50 {y_pos - box_h + 10} 495 {box_h} re s")
        cur_y = y_pos
        for line in lines:
            ops.append("BT")
            ops.append("/F4 9.5 Tf") # Courier-Bold
            ops.append("0.05 0.2 0.4 rg")
            ops.append(f"60 {cur_y - 2} Td ({escape_pdf(line)}) Tj")
            ops.append("ET")
            cur_y -= 14
        return y_pos - box_h - 6

    # Page 1 Content
    y = add_section(p1, "1. ABOUT RANI AI PROJECT", y)
    y = add_paragraph(p1, "RANI AI is an advanced futuristic Android assistant that combines a JARVIS-like automated AI", y)
    y = add_paragraph(p1, "with an affectionate female companion personality. Key features include:", y)
    y = add_paragraph(p1, "- Real-time Speech-to-Text (STT) and sweet Text-to-Speech (TTS) vocal voice.", y, bold=True)
    y = add_paragraph(p1, "- 4-State Glowing Orb visualizer (Idle, Listening, Thinking, Speaking) with dynamic ripple rings.", y)
    y = add_paragraph(p1, "- Voice-activated App Launcher with fuzzy string matching (e.g. 'Open WhatsApp', 'Open YouTube').", y)
    y = add_paragraph(p1, "- YouTube music player automation via Android Intent fallback.", y)
    y = add_paragraph(p1, "- Room Database long-term memory: Remembers habits, personal preferences, and notes forever.", y)
    y = add_paragraph(p1, "- Multi-language Coding Assistant and Termux development environment setup.", y)
    y = add_paragraph(p1, "- Google Gemini AI Brain with custom API key support and model switcher.", y)
    
    y -= 10
    y = add_section(p1, "2. WHERE IS THE ZIP FILE ON YOUR PHONE?", y)
    y = add_paragraph(p1, "When you download the project from AI Studio, the browser saves it to your phone's storage:", y)
    y = add_paragraph(p1, "Location: /storage/emulated/0/Download/rani_ai_source.zip (or rani_ai_project.zip)", y, bold=True, color=(0.7, 0.1, 0.2))
    y = add_paragraph(p1, "Termux cannot see this file until you grant it Storage Permission!", y, color=(0.8, 0.3, 0.0), bold=True)
    
    y -= 10
    y = add_section(p1, "3. STEP 1 - GRANT STORAGE PERMISSION IN TERMUX", y)
    y = add_paragraph(p1, "Open Termux app and run the following command:", y)
    y = add_code_box(p1, ["termux-setup-storage"], y)
    y = add_paragraph(p1, "A popup will appear asking: 'Allow Termux to access photos and media?'. Tap ALLOW.", y, bold=True)
    y = add_paragraph(p1, "This creates ~/storage/ which links directly to your phone's Internal Storage & Downloads folder.", y)

    y -= 10
    y = add_section(p1, "4. STEP 2 - VERIFY AND COPY THE ZIP FILE", y)
    y = add_paragraph(p1, "Now check if your ZIP file is in Termux's download shortcut:", y)
    y = add_code_box(p1, [
        "ls -la ~/storage/downloads/rani_ai*.zip",
        "# Output should show: rani_ai_source.zip or rani_ai_project.zip"
    ], y)
    y = add_paragraph(p1, "Copy the ZIP file into your Termux home directory:", y)
    y = add_code_box(p1, ["cp ~/storage/downloads/rani_ai_source.zip ~/", "cd ~"], y)
    
    # Page 1 Footer
    p1.append("BT /F1 9 Tf 0.5 0.5 0.5 rg 240 25 Td (Page 1 of 3 - Termux Setup Guide) Tj ET")
    pages.append(create_page_stream(p1))
    
    # --- PAGE 2 ---
    p2 = []
    # Header bar
    p2.append("0.05 0.08 0.15 rg 0 785 595 57 re f")
    p2.append("0.0 0.85 0.95 rg 0 781 595 4 re f")
    p2.append("BT /F2 16 Tf 1 1 1 rg 50 805 Td (RANI AI - STEP-BY-STEP BUILD INSTRUCTIONS IN TERMUX) Tj ET")
    
    y = 750
    y = add_section(p2, "5. STEP 3 - INSTALL REQUIRED PACKAGES IN TERMUX", y)
    y = add_paragraph(p2, "Run this single line to update Termux packages and install JDK 17, Unzip, and tools:", y)
    y = add_code_box(p2, [
        "pkg update -y && pkg upgrade -y",
        "pkg install -y openjdk-17 unzip wget git gradle"
    ], y)
    y = add_paragraph(p2, "Verify Java installation:", y)
    y = add_code_box(p2, [
        "java -version",
        "# Should show: openjdk version \"17.0.x\""
    ], y)
    
    y -= 8
    y = add_section(p2, "6. STEP 4 - UNZIP THE PROJECT SOURCE CODE", y)
    y = add_paragraph(p2, "Extract the zip into a new folder named 'rani_ai':", y)
    y = add_code_box(p2, [
        "cd ~",
        "unzip -o rani_ai_source.zip -d rani_ai",
        "cd rani_ai"
    ], y)
    y = add_paragraph(p2, "Check the folder contents. You must see settings.gradle.kts and app folder:", y)
    y = add_code_box(p2, [
        "ls -la",
        "# You will see: app/  build.gradle.kts  settings.gradle.kts  gradle.properties"
    ], y)
    
    y -= 8
    y = add_section(p2, "7. STEP 5 - COMPILE & BUILD THE DEBUG APK", y)
    y = add_paragraph(p2, "Inside ~/rani_ai directory, run Gradle to build the APK:", y)
    y = add_code_box(p2, [
        "# Option A: Standard Gradle build command",
        "gradle assembleDebug",
        "",
        "# Or Option B: If memory is low on phone (reduces RAM usage)",
        "gradle assembleDebug --no-daemon -Dorg.gradle.jvmargs=\"-Xmx1024m\""
    ], y)
    y = add_paragraph(p2, "When the build finishes, it will say: BUILD SUCCESSFUL!", y, bold=True, color=(0.1, 0.6, 0.2))

    y -= 8
    y = add_section(p2, "8. STEP 6 - COPY APK TO PHONE STORAGE & INSTALL", y)
    y = add_paragraph(p2, "Once built, copy the generated APK directly into your phone's Downloads folder:", y)
    y = add_code_box(p2, [
        "cp app/build/outputs/apk/debug/app-debug.apk ~/storage/downloads/RaniAI.apk",
        "echo \"Done! APK saved to Downloads folder as RaniAI.apk\""
    ], y)
    y = add_paragraph(p2, "Now open your phone's File Manager -> Downloads -> Tap 'RaniAI.apk' -> Install!", y, bold=True)
    
    p2.append("BT /F1 9 Tf 0.5 0.5 0.5 rg 240 25 Td (Page 2 of 3 - Termux Setup Guide) Tj ET")
    pages.append(create_page_stream(p2))

    # --- PAGE 3 ---
    p3 = []
    p3.append("0.05 0.08 0.15 rg 0 785 595 57 re f")
    p3.append("0.0 0.85 0.95 rg 0 781 595 4 re f")
    p3.append("BT /F2 16 Tf 1 1 1 rg 50 805 Td (RANI AI - TROUBLESHOOTING & GEMINI CONFIGURATION) Tj ET")

    y = 750
    y = add_section(p3, "9. COMMON TERMUX ERRORS & SOLUTIONS", y)
    
    y = add_paragraph(p3, "Error 1: unzip: cannot find or open rani_ai_source.zip", y, bold=True, color=(0.8, 0.1, 0.1))
    y = add_paragraph(p3, "Cause: You are in ~ (home) and the file is in ~/storage/downloads.", y)
    y = add_paragraph(p3, "Fix: Run 'cp ~/storage/downloads/rani_ai*.zip ~/' first, then unzip.", y)
    
    y -= 4
    y = add_paragraph(p3, "Error 2: Directory does not contain a Gradle build", y, bold=True, color=(0.8, 0.1, 0.1))
    y = add_paragraph(p3, "Cause: You ran 'gradle assembleDebug' from ~ instead of inside the project folder.", y)
    y = add_paragraph(p3, "Fix: Run 'cd ~/rani_ai' first, then run 'gradle assembleDebug'.", y)

    y -= 4
    y = add_paragraph(p3, "Error 3: Out of Memory / Gradle Killed", y, bold=True, color=(0.8, 0.1, 0.1))
    y = add_paragraph(p3, "Fix: Add 'org.gradle.jvmargs=-Xmx1024m -XX:MaxMetaspaceSize=384m' in gradle.properties.", y)

    y -= 8
    y = add_section(p3, "10. GEMINI AI BRAIN SETUP (SETTINGS SECTION)", y)
    y = add_paragraph(p3, "RANI AI uses Google Gemini as its primary intelligence engine.", y)
    y = add_paragraph(p3, "1. Open RANI AI app on your phone.", y)
    y = add_paragraph(p3, "2. Tap the Settings icon in the top-right corner.", y)
    y = add_paragraph(p3, "3. Get your free API Key from: https://aistudio.google.com/app/apikey", y, bold=True)
    y = add_paragraph(p3, "4. Paste your key in 'Gemini API Key' field and tap 'Test & Save Key'.", y)
    y = add_paragraph(p3, "5. Select your preferred model (gemini-3.8-flash, gemini-4-hydrogen, gemini-helium) or tap Fetch Live.", y)
    
    y -= 8
    y = add_section(p3, "11. CLAUDE CODE GENERATION MASTER PROMPT", y)
    y = add_paragraph(p3, "In Settings screen, tap 'Copy Claude Master Prompt' to copy the complete system prompt", y)
    y = add_paragraph(p3, "to feed directly into Claude, ChatGPT, or any other LLM for instant full-stack code generation.", y)

    y -= 8
    y = add_section(p3, "12. ALL-IN-ONE TERMUX ONE-LINER COMMAND", y)
    y = add_paragraph(p3, "If you want to do everything in one single command in Termux, paste this:", y)
    y = add_code_box(p3, [
        "termux-setup-storage && cp ~/storage/downloads/rani_ai_source.zip ~/",
        "unzip -o ~/rani_ai_source.zip -d ~/rani_ai && cd ~/rani_ai",
        "gradle assembleDebug && cp app/build/outputs/apk/debug/app-debug.apk ~/storage/downloads/RaniAI.apk"
    ], y)

    p3.append("BT /F1 9 Tf 0.5 0.5 0.5 rg 240 25 Td (Page 3 of 3 - Termux Setup Guide) Tj ET")
    pages.append(create_page_stream(p3))

    # Compile into valid PDF 1.4 binary
    objects = []
    def add_obj_raw(content_bytes):
        objects.append(content_bytes)
        return len(objects)

    # Obj 1: Catalog
    # Obj 2: Pages
    # Obj 3: Font Helv
    # Obj 4: Font HelvBold
    # Obj 5: Font Courier
    # Obj 6: Font CourierBold
    # For each page:
    # Obj 7: Stream
    # Obj 8: Page
    
    # We will compute dynamically
    # 1: Catalog (pages ref = 2)
    # 2: Pages
    # 3: F1, 4: F2, 5: F3, 6: F4
    f1_id = 3
    f2_id = 4
    f3_id = 5
    f4_id = 6
    
    page_obj_ids = []
    stream_objs = []
    
    # First 6 objects:
    # 1: Catalog placeholder
    # 2: Pages placeholder
    # 3: F1
    # 4: F2
    # 5: F3
    # 6: F4
    
    # We start with empty slots
    cur_id = 7
    page_pairs = []
    for p_content in pages:
        s_bytes = p_content.encode('latin1')
        stream_id = cur_id
        page_id = cur_id + 1
        page_pairs.append((stream_id, page_id, s_bytes))
        page_obj_ids.append(page_id)
        cur_id += 2

    # Now assemble all objects
    all_objs = []
    
    # Obj 1: Catalog
    all_objs.append(b"<< /Type /Catalog /Pages 2 0 R >>")
    
    # Obj 2: Pages
    kids_str = " ".join(f"{pid} 0 R" for pid in page_obj_ids)
    all_objs.append(f"<< /Type /Pages /Kids [{kids_str}] /Count {len(page_obj_ids)} >>".encode('latin1'))
    
    # Fonts
    all_objs.append(b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>")
    all_objs.append(b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>")
    all_objs.append(b"<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>")
    all_objs.append(b"<< /Type /Font /Subtype /Type1 /BaseFont /Courier-Bold >>")
    
    # For each page
    for stream_id, page_id, s_bytes in page_pairs:
        # Stream obj
        s_obj = f"<< /Length {len(s_bytes)} >>\nstream\n".encode('latin1') + s_bytes + b"\nendstream"
        all_objs.append(s_obj)
        
        # Page obj
        p_obj = f"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 {f1_id} 0 R /F2 {f2_id} 0 R /F3 {f3_id} 0 R /F4 {f4_id} 0 R >> >> /Contents {stream_id} 0 R >>".encode('latin1')
        all_objs.append(p_obj)
        
    # Build xref & file
    out = [b"%PDF-1.4\n"]
    offsets = []
    curr_offset = len(out[0])
    
    for i, obj in enumerate(all_objs):
        offsets.append(curr_offset)
        hdr = f"{i+1} 0 obj\n".encode('latin1')
        ftr = b"\nendobj\n"
        out.append(hdr + obj + ftr)
        curr_offset += len(hdr) + len(obj) + len(ftr)
        
    xref_offset = curr_offset
    out.append(f"xref\n0 {len(all_objs)+1}\n0000000000 65535 f \n".encode('latin1'))
    for off in offsets:
        out.append(f"{off:010d} 00000 n \n".encode('latin1'))
        
    out.append(f"trailer\n<< /Size {len(all_objs)+1} /Root 1 0 R >>\nstartxref\n{xref_offset}\n%%EOF\n".encode('latin1'))
    
    pdf_bytes = b"".join(out)
    return pdf_bytes

if __name__ == '__main__':
    data = build_pdf()
    with open('RANI_AI_TERMUX_BUILD_GUIDE.pdf', 'wb') as f:
        f.write(data)
    print(f"Generated RANI_AI_TERMUX_BUILD_GUIDE.pdf: {len(data)} bytes")
