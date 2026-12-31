# VAJRA AI — BharatOS Vajra Intelligence (Technical Architecture & Roadmap)

**Project:** `VAJRA AI` (`BharatOS Vajra Intelligence`)  
**Integrated Release:** Bharat OS `3.5.0-Kranti1857` (Build 27)  
**Primary Runtime Packages:** `com.bharatos.launcher.vajra.*` (10 modular packages)  
**Brand Emblem Resource:** [`ic_vajra_ai.webp`](../../app/src/main/res/drawable-nodpi/ic_vajra_ai.webp) (Cyan Digital Circuit Lotus inside Golden Ring)

---

## 1. Honest System & AI Integrity Principles
1. **Local-First Architecture:** All NLU planning, conversation state, routines, and encrypted memories run on the Android smartphone with **Cloud Processing DISABLED by default**.
2. **Zero Fake Weights or False Training Claims:** `VAJRA AI` does **not** claim to ship custom pre-trained billion-parameter weights inside a compact APK. Instead:
   - The APK ships **`Vajra Core NLU v1` (`DeterministicOnDeviceNlu`)**, which runs offline at sub-millisecond speed with zero model download.
   - Neural inference slots are designed for open-weight **GGUF** (`4-bit Q4_K_M` / `8-bit Q8_0`) models via external file import (`Android Storage Access Framework` or `Android/data/com.bharatos.launcher/files/vajra_models/`) with binary GGUF header verification (`0x47475546`) and NDK `llama.cpp` JNI integration path.
3. **Zero Silent Actions or Hidden Capture:**
   - Software **Microphone Privacy Kill-Switch** and **Camera/Vision Privacy Switch** immediately gate all STT intents and local bitmap inspections.
   - Sensitive telephony/system operations (**Call Dialing, SMS Dispatch, Flashlight, Bluetooth Settings, DND, Screen Lock, Alarms/Timers, Brightness Write**) require explicit UI confirmation or OS-granted permissions.

---

## 2. Ten-Module Architecture (`com.bharatos.launcher.vajra`)

| Module Package | Primary File | Core Responsibility |
| :--- | :--- | :--- |
| `vajra.core` | `VajraCore.kt` | RAM tier selection (4GB / 6–8GB / 12–16GB+), thermal/battery throttling policy, context token compressor, local latency benchmarking |
| `vajra.llm` | `VajraLLM.kt` | Open-weight Q4/Q8 GGUF model registry, binary GGUF magic/version inspector, structured JSON tool-calling planner, token chunk streamer |
| `vajra.voice` | `VajraVoice.kt` | Android `SpeechRecognizer` (`EXTRA_PREFER_OFFLINE`) + `TextToSpeech` (`bn-IN`, `hi-IN`, `en-IN`), wake phrase detector (`Hey Vajra`, `হেই বজ্র`, `हे वज्र`), mic privacy switch |
| `vajra.memory` | `VajraMemory.kt` | `AndroidKeyStore` AES-256-GCM encrypted personal memory store (Preferences, Facts, Context, Frequent Commands), keyword search, edit/delete/export/wipe |
| `vajra.vision` | `VajraVision.kt` | Permission-gated local image analysis (`BitmapFactory`), luminance/edge-contrast document detector, color tone summary, local OCR hook readiness |
| `vajra.actions` | `VajraActions.kt` | Official Android API execution: App launch, Audio volume, Brightness (`WRITE_SETTINGS`), Alarm/Timer intents, Calendar event insert, Contacts & Downloads query, Confirmation-gated Dial/SMS |
| `vajra.automation` | `VajraAutomation.kt` | Multilingual natural-language routine parser (`Compile -> Steps`), JSON persistence, confirmation-gated execution for sensitive steps |
| `vajra.security` | `VajraSecurity.kt` | Default-off cloud toggle, mic & camera privacy posture persistence, transparency audit trail (`leftDevice` badge per event) |
| `vajra.bridge` | `VajraSystemBridge.kt` | Live runtime probe distinguishing Direct Android APIs, User Confirmation Gates, `WRITE_SETTINGS` / `ACCESS_NOTIFICATION_POLICY`, vs AOSP Privileged ROM hooks |
| `vajra.ui` | `VajraUiApp.kt` | Jetpack Compose hub with all **9 Native Screens**, Dark/Light AI theme switch, `English / বাংলা / हिन्दी` localization, Accessibility labels |

---

## 3. Smartphone Hardware Compatibility & Dynamic Model Matrix

| Smartphone RAM Tier | Detection Threshold | Recommended Model Class | Max Context Tokens | Thread Cap | Runtime Notes |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Ultra-Compact** | `< 3.5 GB` (`<4GB` nominal) | Built-in `Vajra Core NLU v1` (Zero-weight) | `1024` | `2` | Neural GGUF paused cleanly to keep OS smooth |
| **Minimum Target (4 GB)** | `>= 3500 MB` | `1B–1.5B Q4_K_M` (`~1.1 GB`) | `2048` | `4` | Strict memory monitoring + aggressive context trimming |
| **Recommended (6–8 GB)** | `>= 5500 MB` | `3B Q4_K_M` / `3B Q8_0` (`2.0–3.4 GB`) | `4096` | `6` | Recommended balanced target for OPPO Reno / mid-flagships |
| **Advanced (12–16 GB+)** | `>= 10500 MB` | `7B–8B Q4_K_M` (`~4.9 GB`) | `8192` | `8` | Full context headroom when ARM64 & thermals allow |

### Thermal, Battery & Low-Memory Safeguards (`VajraThermalAndBatteryPolicy`)
- **Thermal Severity >= 3 (`SEVERE`/`CRITICAL`):** Forces `DEFER_HEAVY_LLM`, caps threads to `1`, falls back to zero-latency deterministic planner.
- **Unplugged Low Battery (`< 15%` and not charging):** Suspends heavy neural decoding to preserve standby battery life.
- **Battery Saver ON / Moderate Thermal (`2`) / Free RAM `< 650 MB`:** Halves active worker threads (`THROTTLE_THREADS`) and shrinks KV cache budget (`<= 256 MB`).

---

## 4. Nine-Screen Native Interface (`VajraUiApp`)
1. **AI Home (`HOME`)**: VAJRA cyan-lotus gold-ring emblem, device RAM/thermal posture card, quick Voice/Vision/Memory/Automation tiles, one-tap system prompts.
2. **Voice Assistant (`VOICE`)**: Pulsing Lotus orb, Mic Privacy Kill-Switch toggle, Wake Word toggle (`Hey Vajra` / `হেই বজ্র` / `हे वज्र`), live STT/TTS language selector.
3. **AI Chat (`CHAT`)**: Typewriter token streaming preview, collapsible `"Tool JSON Plan"` inspection under every response, confirmation cards for Dial/SMS/DND/Torch/Lock/Brightness/Alarm, local Vision image card.
4. **AI Memory (`MEMORY`)**: AES-256-GCM encrypted list, keyword search filter, inline Add/Edit/Delete, Export JSON via Android Share Sheet, Wipe All.
5. **AI Settings (`SETTINGS`)**: Dark/Light AI theme toggle, `English / বাংলা / हिन्दी` selector, thermal policy inspection, default-OFF cloud toggle with explicit warning badge.
6. **AI Permissions (`PERMISSIONS`)**: Live status checks for Microphone, Camera, Call Phone, SMS, Contacts, Calendar, Media Images, Write Settings, DND Policy, plus App-vs-ROM capability table.
7. **Automation Center (`AUTOMATION`)**: Natural-language routine builder, built-in Night DND / Morning Brief presets, enable/disable switches, one-tap execution with confirmation dialog on sensitive routines.
8. **Model Manager (`MODELS`)**: Dynamic tier badge, Open-Weight GGUF catalog, Android Document Picker (`Import .gguf`) with binary magic verification (`GGUF v1–v4`), folder scanner, live on-device latency/tok-s benchmark button.
9. **Privacy Dashboard (`PRIVACY`)**: Zero-leakage hardware vault indicator, independent Mic/Camera kill-switches, Cloud Off guarantee, chronological audit log, one-tap complete data wipe.

---

## 5. Android App-Layer vs AOSP Privileged ROM Boundaries
- **Works on ALL Stock Android Phones (SDK 26–35) Today:** Launcher app opening, audio stream volume, Alarm/Timer/Calendar intents, contacts/files query, encrypted KeyStore storage, TTS/STT voice, local image heuristics, SAF `.gguf` inspection.
- **Requires Explicit User Grant Once:** System display brightness (`ACTION_MANAGE_WRITE_SETTINGS`), Do Not Disturb (`ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS`), runtime Mic/Camera/Contacts permissions.
- **Requires System/Privileged AOSP Signature (`aosp-rom/`):** Silent Wi-Fi/Bluetooth toggling on Android 10+ (gracefully redirects to `Settings.Panel` on stock phones without lying) and background force-stop of third-party apps.

---

## 6. Phased Development Roadmap
- **Phase A (Completed — v3.5.0 Build 27 APK):** All 10 modular packages (`VajraCore`..`VajraSystemBridge`), 9 Jetpack Compose screens, AndroidKeyStore AES-256-GCM memory encryption, deterministic multilingual JSON planner, SAF GGUF header verification, confirmation-gated telephony/SMS/system controls, unit & integration tests.
- **Phase B (Native JNI LLM Backend):** Link prebuilt ARM64 NDK `llama.cpp` / `ggml` shared library (`libvajra_llama_jni.so`) under `app/src/main/cpp/` with mmap zero-copy loading of user-imported `.gguf` files.
- **Phase C (Full Offline ASR/OCR Packs):** Bundle Vosk/Whisper-tiny offline STT and on-device PaddleOCR/ML Kit Latin+Indic offline script packs as downloadable optional Bharat Store modules.
- **Phase D (AOSP System Service Integration):** Bind `VajraSystemBridge` directly to `BharatSystemService` inside `aosp-rom/` via AIDL with `signature|privileged` SELinux domain.
