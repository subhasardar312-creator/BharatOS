# BHARAT OS — VAJRA AI (Hybrid Private Intelligence)
# Complete Technical Architecture, API Specification, Database Schema, Security Threat Model & Roadmap

**Project:** `BHARAT OS VAJRA AI` (`BharatOS Vajra Intelligence`)  
**Target Platform:** Android / AOSP-based Bharat OS (`minSdk 26`, `targetSdk 35`, `ARM64-v8a`)  
**Architecture Paradigm:** **Hybrid Local-First + Optional Zero-Knowledge Backup / Consent-Gated Private Cloud**  
**Minimum Hardware Target:** `4 GB` RAM (up to `16 GB+`)  
**Languages:** Bengali (`bn-IN`), Hindi (`hi-IN`), English (`en-IN`), extensible multilingual registry

---

## 1. চূড়ান্ত Data Architecture (Three-Tier Storage & Authority Model)

| Data Type | Storage Tier | Encryption & Key Protection | Authority Rule |
| :--- | :--- | :--- | :--- |
| **AI Models** (Small/Advanced LLM, Embedder, STT/TTS, Vision) | Device Local Storage (`files/vajra_models/`) | SHA-256 checksum & header verified before load | Offline-ready; downloaded only with explicit user consent |
| **Chat History** | Device Encrypted SQLite Database (`vajra_encrypted.db`) | `AndroidKeyStore` (`AES-256-GCM`) per-record envelope | **Primary Source of Truth** on device |
| **Personal Memory** (7 Categories) | Device Encrypted SQLite Database (`vajra_encrypted.db`) | `AndroidKeyStore` (`AES-256-GCM`) + version vector | Local semantic search & retention control |
| **User Preferences & AI Settings** | Local Private Prefs + Encrypted Sync Table | Android private sandbox + TLS on opt-in sync | Works with zero network |
| **Encrypted Backup Snapshots** | Optional BharatOS Server / SAF Drive | **Client-side PBKDF2-HMAC-SHA256 + AES-256-GCM** | **Zero-Knowledge:** Server NEVER possesses decryption key |
| **Cloud AI Inference Requests** | Optional Private Cloud AI API | TLS 1.2/1.3 HTTPS + Bearer HMAC/JWT Token | **Separate Consent + Data Minimization + Ephemeral Zero-Retention** |
| **Temporary Cache** | Device RAM / App Cache (`KV Cache` / embeddings) | Volatile memory + LRU low-memory eviction | Cleared on OS trim/thermal warning |

### Core Policy Separation (Backup vs Cloud Inference)
1. **Zero-Knowledge Backup Encryption (`VajraBackup` + `VajraSync`):** Client encrypts databases and settings with a user-held recovery passphrase/key derivation *before* upload. The BharatOS server stores only ciphertext + SHA-256 digests and **cannot read plaintext**.
2. **Consent-Gated Cloud AI Inference (`VajraCloud` + `VajraRouter`):** Remote inference requires the server to read the active minimal prompt to compute an answer. Therefore, Cloud AI uses a **strictly separate opt-in consent switch (`cloudOptInEnabled`, OFF by default)**, strips personal memory/phone identifiers unless explicitly attached (**Data Minimization**), applies a zero-retention policy on server logs, and marks every response cleanly as `LEFT_DEVICE=true`.

---

## 2. Multi-Layer System Architecture Diagram (Aligned with Diagram ২)

```
┌──────────────────────────────────────────────────────────────────────┐
│               1. VAJRA AI USER INTERFACE (10 Native Screens)         │
│  VAJRA Home • AI Chat • Voice Assistant • Personal Memory • Auto     │
│  Model Manager • Cloud Settings • Backup/Restore • Privacy • System  │
└──────────────────────────────────┬───────────────────────────────────┘
                                   ▼
┌──────────────────────────────────────────────────────────────────────┐
│                   2. VAJRA AI ORCHESTRATOR & ROUTER                  │
│   VajraRouter (Local / Optional Cloud / Sensitive / Action / Unsupp) │
│   VajraCore (5-Tier RAM Budget) • VajraDiagnostics • Planner         │
└──────────────────┬───────────────────────────────┬───────────────────┘
                   ▼                               ▼
┌──────────────────────────────────┐  ┌────────────────────────────────┐
│       3A. LOCAL AI ENGINE        │  │      3B. OPTIONAL CLOUD        │
│ • VajraLLM (llama.cpp / LiteRT   │  │ • VajraCloud (Private AI API)  │
│   / ONNX slots + Rule NLU)       │  │ • VajraSync (Auth + Deltas)    │
│ • VajraVoice (Offline STT/TTS)   │  │ • VajraBackup (Zero-Knowledge) │
│ • VajraVision (Local OCR/Scene)  │  │ • VajraModelManager Updates    │
│ • VajraMemory & VajraAutomation  │  └──────────────┬─────────────────┘
└──────────────────┬───────────────┘                 │
                   └───────────────┬─────────────────┘
                                   ▼
┌──────────────────────────────────────────────────────────────────────┐
│               4. VAJRA SECURITY & ENCRYPTED DATA LAYER               │
│  VajraDatabase (SQLite + AES-256-GCM) • AndroidKeyStore TEE Keys     │
│  VajraSecurity (Separate Backup vs Cloud Consent • Threat Guardrails)│
└──────────────────────────────────┬───────────────────────────────────┘
                                   ▼
┌──────────────────────────────────────────────────────────────────────┐
│                   5. BHARAT OS SYSTEM BRIDGE & ACTIONS               │
│  VajraActions (Permission Registry + Confirm Gates)                  │
│  VajraSystemBridge (Stock Android APIs vs Privileged AOSP Hooks)     │
└──────────────────────────────────────────────────────────────────────┘
```

---

## 3. Multi-Model Strategy & Runtimes

| Model Role | Responsibility | Runtime Candidate | Compatibility & Licensing Check |
| :--- | :--- | :--- | :--- |
| **Small LLM** (`1B–3B Q4_K_M`) | Everyday offline conversation & JSON routing | `llama.cpp` / `LiteRT` | Apache-2.0 / Open-weight license verified before download |
| **Advanced LLM** (`7B–8B Q4/Q8`) | Deep reasoning, long summaries (`12–16GB+` / Cloud) | `llama.cpp` / Private Cloud FastAPI | Checked against thermal + battery + RAM tier |
| **Embedding Model** (`MiniLM / e5-small`) | Semantic vector retrieval over Personal Memory | `ONNX Runtime` / `LiteRT` | Compact INT8 weights; falls back to BM25/TF token vector |
| **Speech Model** (`STT`) | Offline voice transcription & wake-word spotting | Android `SpeechRecognizer` (`EXTRA_PREFER_OFFLINE`) / Whisper-tiny `ONNX` | Mic permission + Hardware Privacy Switch strictly checked |
| **TTS Model** | Natural Bengali, Hindi & English speech synthesis | Android `TextToSpeech` (`bn-IN`, `hi-IN`, `en-IN`) / Piper ONNX slot | Voice data verified offline when language pack installed |
| **Vision Model** | Screenshot, document OCR & scene analysis | `LiteRT` / Android Bitmap + ML Kit / PaddleOCR slot | Camera/Screen consent required before execution |

---

## 4. Module 01: Fifteen Independent Modules & Dependency Map

```
  VajraUI ──▶ VajraRouter ──▶ VajraCore (5-Tier RAM) & VajraDiagnostics
                ├── Local Path: VajraLLM, VajraVoice, VajraVision, VajraMemory, VajraAutomation
                ├── System Path: VajraActions ──▶ VajraSystemBridge
                └── Cloud Path (Consent-Only): VajraCloud ──▶ VajraSync / VajraBackup / VajraModelManager
  Cross-Cutting Base Layer: VajraSecurity + VajraDatabase (SQLite + AndroidKeyStore)
```

| # | Module Package | Kotlin Source (`com.bharatos.launcher.vajra.*`) | Key Interfaces & Isolation |
| :- | :--- | :--- | :--- |
| 1 | `VajraCore` | `core/VajraCore.kt` | `VajraRamTier` (Nano/Lite/Standard/Advanced/Pro), Thermal/Battery policies, Token compressor |
| 2 | `VajraLLM` | `llm/VajraLLM.kt` | Quantized model spec, load/unload lifecycle, GGUF header parser, offline JSON planner |
| 3 | `VajraRouter` | `router/VajraRouter.kt` | Classifies `LOCAL_ONLY`, `OPTIONAL_CLOUD`, `SENSITIVE_ACTION`, `SYSTEM_ACTION`, `UNSUPPORTED`; offline fallback |
| 4 | `VajraMemory` | `memory/VajraMemory.kt` | 7 memory categories, semantic similarity scoring, versioning, retention policies, export/wipe |
| 5 | `VajraDatabase` | `database/VajraDatabase.kt` | Android `SQLiteOpenHelper` + migrations (v1->v2) + `AndroidKeyStore` AES-256-GCM record cipher + integrity check |
| 6 | `VajraSync` | `sync/VajraSync.kt` | Device registration, incremental versioned deltas, local-wins/timestamp conflict resolution, resume state |
| 7 | `VajraBackup` | `backup/VajraBackup.kt` | Client-side PBKDF2-HMAC + AES-256-GCM zero-knowledge snapshots, SHA-256 sealing, restore validator |
| 8 | `VajraCloud` + `VajraOnlineAI` | `cloud/VajraCloud.kt`, `cloud/VajraOnlineAi.kt` | Auth login/register, Consent-gated **Google Gemini (+Google Search Grounding)**, **ChatGPT / OpenAI (KeyStore AES-256-GCM Key Vault)**, key-free **Live Web Knowledge (Wikipedia/DuckDuckGo/Open-Meteo)**, Backup upload/list, Device/Model registry |
| 9 | `VajraVoice` | `voice/VajraVoice.kt` | Wake-word matcher (`bn`/`hi`/`en`), `SpeechRecognizer`, `TextToSpeech`, mic privacy switch |
| 10 | `VajraVision` | `vision/VajraVision.kt` | Permission-gated local pixel/scene/document/OCR inspector |
| 11 | `VajraActions` | `actions/VajraActions.kt` | Strict `ActionPermissionRegistry`, official Android Intents, confirmation-gated Call/SMS/Brightness/Alarms |
| 12 | `VajraAutomation` | `automation/VajraAutomation.kt` | Natural-language workflow builder, conditional steps, cancellation, execution history persistence |
| 13 | `VajraSecurity` | `security/VajraSecurity.kt` | Separate `cloudInferenceConsent` vs `encryptedBackupEnabled`, minimization filter, security audit log |
| 14 | `VajraModelManager` | `modelmanager/VajraModelManager.kt` | Model discovery, SHA-256 & license verification, compatibility check, install/rollback/remove |
| 15 | `VajraDiagnostics` | `diagnostics/VajraDiagnostics.kt` | First-token latency, tok/s, peak heap/RAM, load time, STT latency, backup duration, crash tracker |

---

## 5. Five-Tier Adaptive RAM Profiles (Diagram ৬ Alignment — Proposed Profiles, Not Final Device Benchmarks)

| RAM Tier | Profile | Target Model Class | Context Window | Active Modules & Concurrency Policy |
| :--- | :--- | :--- | :--- | :--- |
| **4 GB** | `NANO` | Small Quantized `1B–1.5B Q4` / Rule NLU | `2048` tokens | Sequential model loading (`1` heavy model at a time), strict heap limit, unload idle LLM |
| **6 GB** | `LITE` | Quantized `1.5B–3B Q4` | `3072` tokens | Conversational LLM + Voice + Personal Memory concurrency |
| **8 GB** | `STANDARD` | `3B Q4 / Q8` | `4096` tokens | Expanded context + Voice + Memory + Optional local Vision |
| **12 GB** | `ADVANCED` | `3B Q8 / 7B Q4` | `6144` tokens | Advanced multi-step reasoning + selected Vision OCR models |
| **16 GB+** | `PRO` | `7B–8B Q4/Q8` + Multimodal | `8192` tokens | Multi-module concurrent pipelines (LLM + Embedder + Vision) within thermal budget |

> **Honest Benchmarking Rule:** Above profiles represent engineering memory allocations. Official "4GB Verified" badges require physical execution measurements recorded via `VajraDiagnostics` on real target phones (such as 4GB test devices and `CPH2739`).

---

## 6. Encrypted SQLite Database Schema (`vajra_encrypted.db` — Version 2)

```sql
-- Every sensitive string column stores Base64(IV[12] || AES-256-GCM Ciphertext + AuthTag)
CREATE TABLE IF NOT EXISTS chat_history (
    id TEXT PRIMARY KEY,
    session_id TEXT NOT NULL,
    role TEXT NOT NULL,               -- 'user' | 'assistant' | 'system'
    cipher_payload TEXT NOT NULL,     -- Encrypted JSON {text, toolPlan, routeClass}
    created_at_ms INTEGER NOT NULL,
    version INTEGER NOT NULL DEFAULT 1,
    deleted INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS personal_memory (
    id TEXT PRIMARY KEY,
    category TEXT NOT NULL,           -- pref | fact | summary | settings | command | routine | context
    cipher_payload TEXT NOT NULL,     -- Encrypted JSON {title, content, embeddingTokens}
    retention_days INTEGER NOT NULL DEFAULT 0, -- 0 = keep until user deletes
    use_count INTEGER NOT NULL DEFAULT 1,
    updated_at_ms INTEGER NOT NULL,
    version INTEGER NOT NULL DEFAULT 1,
    dirty_sync INTEGER NOT NULL DEFAULT 1,
    deleted INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS automation_history (
    run_id TEXT PRIMARY KEY,
    routine_id TEXT NOT NULL,
    routine_name TEXT NOT NULL,
    status TEXT NOT NULL,             -- 'EXECUTED' | 'CANCELLED' | 'BLOCKED_PERMISSION'
    executed_at_ms INTEGER NOT NULL,
    details TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS sync_checkpoints (
    device_id TEXT PRIMARY KEY,
    last_sync_version INTEGER NOT NULL DEFAULT 0,
    last_backup_sha256 TEXT NOT NULL DEFAULT '',
    last_sync_at_ms INTEGER NOT NULL DEFAULT 0
);
```

---

## 7. Private Cloud Backend & Android Sync REST APIs (`backend/` FastAPI / HTTP Reference)

| Endpoint | Method | Auth Required | Purpose |
| :--- | :--- | :--- | :--- |
| `/health` | `GET` | Public | Server liveness, DB engine, uptime & service posture |
| `/v1/auth/register` | `POST` | Public | Register account (`PBKDF2-HMAC-SHA256`, returns Bearer token) |
| `/v1/auth/login` | `POST` | Public | Authenticate user & issue signed session token |
| `/v1/vajra/devices/register` | `POST` | Bearer | Register phone `deviceId`, model, RAM tier & app version |
| `/v1/vajra/ai/infer` | `POST` | Bearer | **Consent-Gated** cloud AI reasoning with data-minimization check & zero-retention response header |
| `/v1/vajra/sync/push` | `POST` | Bearer | Push incremental encrypted memory deltas with client version vectors (never overwrites newer device revisions) |
| `/v1/vajra/sync/pull` | `GET` | Bearer | Pull server-stored encrypted deltas newer than `sinceVersion` |
| `/v1/vajra/backup/upload` | `POST` | Bearer | Upload client-side encrypted `.vajra.enc` snapshot + SHA-256 verification (zero plaintext key sent!) |
| `/v1/vajra/backup/list` | `GET` | Bearer | List user-owned encrypted backups with timestamps & versions |
| `/v1/vajra/backup/delete` | `POST` | Bearer | Delete user-selected encrypted backup permanently from server |
| `/v1/vajra/models/catalog` | `GET` | Public | Signed open-weight GGUF/LiteRT/ONNX catalog with license, SHA-256, & min-RAM metadata |

---

## 8. Security Threat Model

| Threat Vector | Mitigation Implemented in Architecture |
| :--- | :--- |
| **Hardcoded Encryption Keys** | Forbidden in source/config; local DB AES-256-GCM key lives in hardware `AndroidKeyStore` (`bharatos_vajra_db_key`). Client-side backup key derives purely from user passphrase via `PBKDF2WithHmacSHA256`. |
| **Malicious / Curious Cloud Server** | Server stores only Base64 AES-GCM ciphertext blobs for backups (`VajraBackup`), verifiable via SHA-256 without holding decryption keys. |
| **Silent PII Leakage to Cloud LLM** | `VajraRouter` defaults to `LOCAL_ONLY` and strips email/phone/contact patterns when `VajraSecurityEngine` runs cloud minimization. Consent must be explicitly granted (`cloudInferenceConsent = true`). |
| **Stale Backup Overwriting Newer Device Data** | `VajraSync` enforces `Local Source-of-Truth` conflict resolution: newer `version` or newer `updatedAtMs` local edits win automatically over older server records. |
| **Unauthorized Microphone / Camera / Telephony** | Hard software Kill-Switches + Android runtime permissions + Action Confirmation UI Gate for Dial/SMS/DND/Brightness/Torch/Alarms. |
| **Tampered Model Binary Installation** | `VajraModelManager` checks `.gguf` binary magic (`GGUF` v1–v4) and SHA-256 checksums before marking any model verified or runnable. |

---

## 9. Source Folder Alignment inside `BharatOSLauncher`

Existing app modules live seamlessly inside `app/src/main/java/com/bharatos/launcher/vajra/`:
- `core/`, `llm/`, `router/`, `memory/`, `database/`, `sync/`, `backup/`, `cloud/`, `voice/`, `vision/`, `actions/`, `automation/`, `security/`, `modelmanager/`, `diagnostics/`, `bridge/`, `ui/`
- Standalone Python cloud server & test suite live under `backend/` (`bharat_cloud_server.py`, `test_bharat_cloud.py`).
- Full specification & multi-stage roadmap live under `documentation/vajra_ai/`.
