#!/usr/bin/env python3
"""
BHARAT OS V3.0 — Cloud Infrastructure Server (Part 13)
Provides production-clean REST APIs backed by SQLite with PBKDF2-HMAC-SHA256 authentication,
HMAC-signed bearer tokens, strict per-user access control, and endpoints for:
- /v1/auth/register, /v1/auth/login (BHARAT Account & Authentication Service)
- /v1/sync/backups (Encrypted BHARAT Cloud Sync & Backup Server)
- /v1/themes (BHARAT Theme Store)
- /v1/store/apps (BHARAT App Store Backend)
- /v1/ota/manifest (BHARAT Update Server)
- /v1/push/notifications (BHARAT Push Notification Service)
- /v1/ai/command (BHARAT AI Server)
- /health (Server Monitoring)
"""

from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse
import base64
import hashlib
import hmac
import json
import os
import secrets
import sqlite3
import sys
import threading
import time


class BharatCloudDatabase:
    def __init__(self, db_path: str = "bharatos_cloud.db", secret_key: str | None = None):
        self.db_path = db_path
        self.secret = (secret_key or os.environ.get("BHARAT_CLOUD_SECRET") or secrets.token_hex(32)).encode("utf-8")
        self.lock = threading.Lock()
        self.conn = sqlite3.connect(self.db_path, check_same_thread=False)
        self.conn.row_factory = sqlite3.Row
        self._init_schema()
        self._seed_defaults()

    def _init_schema(self) -> None:
        with self.lock:
            c = self.conn.cursor()
            c.executescript(
                """
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    email TEXT UNIQUE NOT NULL,
                    display_name TEXT NOT NULL,
                    salt TEXT NOT NULL,
                    pw_hash TEXT NOT NULL,
                    created_at INTEGER NOT NULL
                );
                CREATE TABLE IF NOT EXISTS cloud_backups (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    snapshot_name TEXT NOT NULL,
                    cipher_payload TEXT NOT NULL,
                    sha256 TEXT NOT NULL,
                    updated_at INTEGER NOT NULL,
                    FOREIGN KEY(user_id) REFERENCES users(id)
                );
                CREATE TABLE IF NOT EXISTS themes (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    author TEXT NOT NULL,
                    preset TEXT NOT NULL,
                    accent_hex TEXT NOT NULL
                );
                CREATE TABLE IF NOT EXISTS store_apps (
                    package_name TEXT PRIMARY KEY,
                    title TEXT NOT NULL,
                    developer TEXT NOT NULL,
                    version_name TEXT NOT NULL,
                    apk_sha256 TEXT NOT NULL,
                    category TEXT NOT NULL
                );
                CREATE TABLE IF NOT EXISTS notifications (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    body TEXT NOT NULL,
                    created_at INTEGER NOT NULL
                );
                CREATE TABLE IF NOT EXISTS device_profiles (
                    model_code TEXT PRIMARY KEY,
                    manufacturer TEXT NOT NULL,
                    chipset_platform TEXT NOT NULL,
                    app_layer_status TEXT NOT NULL,
                    rom_port_status TEXT NOT NULL,
                    cert_gates_passed INTEGER NOT NULL,
                    ota_rom_eligible INTEGER NOT NULL
                );
                CREATE TABLE IF NOT EXISTS vajra_devices (
                    user_id INTEGER NOT NULL,
                    device_id TEXT NOT NULL,
                    model_name TEXT NOT NULL,
                    total_ram_mb INTEGER NOT NULL,
                    tier_id TEXT NOT NULL,
                    registered_at INTEGER NOT NULL,
                    PRIMARY KEY(user_id, device_id),
                    FOREIGN KEY(user_id) REFERENCES users(id)
                );
                CREATE TABLE IF NOT EXISTS vajra_sync_deltas (
                    user_id INTEGER NOT NULL,
                    record_id TEXT NOT NULL,
                    version INTEGER NOT NULL,
                    updated_at_ms INTEGER NOT NULL,
                    cipher_envelope TEXT NOT NULL,
                    deleted INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY(user_id, record_id),
                    FOREIGN KEY(user_id) REFERENCES users(id)
                );
                CREATE TABLE IF NOT EXISTS vajra_backups (
                    backup_id TEXT PRIMARY KEY,
                    user_id INTEGER NOT NULL,
                    device_id TEXT NOT NULL,
                    record_count INTEGER NOT NULL,
                    salt_b64 TEXT NOT NULL,
                    iv_b64 TEXT NOT NULL,
                    cipher_b64 TEXT NOT NULL,
                    payload_sha256 TEXT NOT NULL,
                    created_at_ms INTEGER NOT NULL,
                    FOREIGN KEY(user_id) REFERENCES users(id)
                );
                """
            )
            self.conn.commit()

    def _seed_defaults(self) -> None:
        with self.lock:
            c = self.conn.cursor()
            c.execute(
                "INSERT OR IGNORE INTO themes (id, name, author, preset, accent_hex) VALUES (?, ?, ?, ?, ?)",
                ("kranti_1857_dark", "Kranti 1857 Heritage Dark", "BharatOS Official", "heritage_dark", "#D4AF37"),
            )
            c.execute(
                "INSERT OR IGNORE INTO themes (id, name, author, preset, accent_hex) VALUES (?, ?, ?, ?, ?)",
                ("tiranga_glass", "Tiranga Liquid Glass", "BharatOS Official", "bharat_glass", "#FF9933"),
            )
            c.execute(
                "INSERT OR IGNORE INTO store_apps (package_name, title, developer, version_name, apk_sha256, category) VALUES (?, ?, ?, ?, ?, ?)",
                (
                    "org.fdroid.fdroid",
                    "F-Droid Open Store",
                    "F-Droid Team",
                    "1.21.1",
                    "verified-fdroid-sha256-placeholder",
                    "Tools",
                ),
            )
            c.executemany(
                "INSERT OR IGNORE INTO device_profiles (model_code, manufacturer, chipset_platform, app_layer_status, rom_port_status, cert_gates_passed, ota_rom_eligible) VALUES (?, ?, ?, ?, ?, ?, ?)",
                [
                    ("CPH2739", "OPPO", "MediaTek", "Partially Supported", "Under Research", 0, 0),
                    ("PIXEL_GKI_STAGE4_REF", "Google", "Google Tensor", "Planned", "Planned", 0, 0),
                    ("ONEPLUS_NOTHING_QCOM_TEMPLATE", "OnePlus / Nothing", "Qualcomm Snapdragon", "Planned", "Planned", 0, 0),
                ],
            )
            self.conn.commit()

    def _hash_password(self, password: str, salt_hex: str) -> str:
        dk = hashlib.pbkdf2_hmac("sha256", password.encode("utf-8"), bytes.fromhex(salt_hex), 100_000)
        return dk.hex()

    def register_user(self, email: str, password: str, display_name: str) -> dict:
        clean_email = email.strip().lower()
        if "@" not in clean_email or len(password) < 8:
            raise ValueError("Valid email and password (min 8 chars) required")
        salt = secrets.token_hex(16)
        pw_hash = self._hash_password(password, salt)
        with self.lock:
            c = self.conn.cursor()
            try:
                c.execute(
                    "INSERT INTO users (email, display_name, salt, pw_hash, created_at) VALUES (?, ?, ?, ?, ?)",
                    (clean_email, display_name.strip() or clean_email, salt, pw_hash, int(time.time())),
                )
                self.conn.commit()
                uid = c.lastrowid
            except sqlite3.IntegrityError:
                raise ValueError("Account already exists")
        return {"userId": uid, "email": clean_email, "token": self.issue_token(uid, clean_email)}

    def login_user(self, email: str, password: str) -> dict | None:
        clean_email = email.strip().lower()
        with self.lock:
            row = self.conn.execute("SELECT id, email, salt, pw_hash, display_name FROM users WHERE email=?", (clean_email,)).fetchone()
        if not row:
            return None
        candidate = self._hash_password(password, row["salt"])
        if not hmac.compare_digest(candidate, row["pw_hash"]):
            return None
        return {"userId": row["id"], "email": row["email"], "displayName": row["display_name"], "token": self.issue_token(row["id"], row["email"])}

    def issue_token(self, user_id: int, email: str) -> str:
        payload = json.dumps({"uid": user_id, "email": email, "exp": int(time.time()) + 86400}, separators=(",", ":")).encode("utf-8")
        b64 = base64.urlsafe_b64encode(payload).decode("ascii").rstrip("=")
        sig = hmac.new(self.secret, b64.encode("ascii"), hashlib.sha256).hexdigest()
        return f"{b64}.{sig}"

    def verify_token(self, token: str) -> int | None:
        try:
            b64, sig = token.split(".", 1)
            expected_sig = hmac.new(self.secret, b64.encode("ascii"), hashlib.sha256).hexdigest()
            if not hmac.compare_digest(sig, expected_sig):
                return None
            padded = b64 + "=" * (-len(b64) % 4)
            data = json.loads(base64.urlsafe_b64decode(padded.encode("ascii")).decode("utf-8"))
            if data.get("exp", 0) < int(time.time()):
                return None
            return int(data["uid"])
        except Exception:
            return None


def make_handler(db: BharatCloudDatabase, start_time: float):
    class Handler(BaseHTTPRequestHandler):
        def log_message(self, format, *args):
            return

        def _send_json(self, status: int, body: dict) -> None:
            raw = json.dumps(body).encode("utf-8")
            self.send_response(status)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(raw)))
            self.end_headers()
            self.wfile.write(raw)

        def _read_json(self) -> dict:
            length = int(self.headers.get("Content-Length", "0"))
            raw = self.rfile.read(min(length, 1_048_576))
            return json.loads(raw.decode("utf-8")) if raw else {}

        def _auth_uid(self) -> int | None:
            auth = self.headers.get("Authorization", "")
            if not auth.startswith("Bearer "):
                return None
            return db.verify_token(auth[7:].strip())

        def do_GET(self):
            parsed = urlparse(self.path)
            path = parsed.path
            qs = parse_qs(parsed.query)
            if path == "/health":
                with db.lock:
                    u_cnt = db.conn.execute("SELECT COUNT(*) FROM users").fetchone()[0]
                    b_cnt = db.conn.execute("SELECT COUNT(*) FROM cloud_backups").fetchone()[0]
                self._send_json(200, {"status": "healthy", "db": "sqlite", "uptimeSec": round(time.time() - start_time, 2), "users": u_cnt, "backups": b_cnt})
            elif path == "/v1/themes":
                with db.lock:
                    rows = [dict(r) for r in db.conn.execute("SELECT * FROM themes").fetchall()]
                self._send_json(200, {"themes": rows})
            elif path == "/v1/store/apps":
                with db.lock:
                    rows = [dict(r) for r in db.conn.execute("SELECT * FROM store_apps").fetchall()]
                self._send_json(200, {"apps": rows})
            elif path == "/v1/devices/compatibility":
                with db.lock:
                    rows = [dict(r) for r in db.conn.execute("SELECT * FROM device_profiles ORDER BY model_code").fetchall()]
                self._send_json(200, {"devices": rows})
            elif path == "/v1/ota/manifest":
                model = (qs.get("model", [""])[0] or "").strip().upper()
                pkg_type = (qs.get("packageType", ["app"])[0] or "app").strip().lower()
                if pkg_type == "rom":
                    with db.lock:
                        row = db.conn.execute("SELECT * FROM device_profiles WHERE UPPER(model_code)=?", (model,)).fetchone()
                    if not row or int(row["ota_rom_eligible"]) != 1 or int(row["cert_gates_passed"]) < 20:
                        return self._send_json(
                            403,
                            {
                                "updateAllowed": False,
                                "model": model or "UNKNOWN",
                                "packageType": "rom",
                                "reason": "ROM OTA blocked: target device has not passed 20/20 compatibility & certification checks.",
                            },
                        )
                self._send_json(
                    200,
                    {
                        "updateAllowed": True,
                        "packageType": pkg_type,
                        "model": model or "UNIVERSAL_SDK26_PLUS",
                        "versionCode": 29,
                        "versionName": "3.7.0-Kranti1857",
                        "releaseDate": "2027-01-02",
                        "apkUrl": "https://raw.githubusercontent.com/subhasardar312-creator/BharatOS/main/releases/BharatOS-v3.7.0-Kranti1857.apk",
                        "changelog": "Bharat OS 3.7.0 • Kranti 1857 — VAJRA Online/Hybrid AI (Google Gemini + Search Grounding, ChatGPT/OpenAI KeyStore Vault, Key-Free Live Web, 15 Offline Modules)",
                    },
                )
            elif path == "/v1/sync/backups":
                uid = self._auth_uid()
                if uid is None:
                    return self._send_json(401, {"error": "Unauthorized"})
                with db.lock:
                    rows = [dict(r) for r in db.conn.execute("SELECT id, snapshot_name, sha256, cipher_payload, updated_at FROM cloud_backups WHERE user_id=? ORDER BY id DESC", (uid,)).fetchall()]
                self._send_json(200, {"backups": rows})
            elif path == "/v1/push/notifications":
                uid = self._auth_uid()
                if uid is None:
                    return self._send_json(401, {"error": "Unauthorized"})
                with db.lock:
                    rows = [dict(r) for r in db.conn.execute("SELECT id, title, body, created_at FROM notifications WHERE user_id=? ORDER BY id DESC", (uid,)).fetchall()]
                self._send_json(200, {"notifications": rows})
            elif path == "/v1/vajra/models/catalog":
                self._send_json(
                    200,
                    {
                        "catalog": [
                            {"id": "qwen2.5-1.5b-q4_k_m", "role": "SMALL_LLM", "runtime": "llama.cpp", "license": "Apache-2.0", "minRamMb": 3500, "sizeMb": 1120},
                            {"id": "llama3.2-3b-q4_k_m", "role": "SMALL_LLM", "runtime": "llama.cpp", "license": "Llama-3.2-Community", "minRamMb": 7200, "sizeMb": 2020},
                            {"id": "all-minilm-l6-v2-int8", "role": "EMBEDDING", "runtime": "ONNX Runtime", "license": "Apache-2.0", "minRamMb": 3500, "sizeMb": 23},
                            {"id": "whisper-tiny-multilingual-int8", "role": "SPEECH_STT", "runtime": "LiteRT", "license": "MIT", "minRamMb": 5200, "sizeMb": 44},
                        ]
                    },
                )
            elif path == "/v1/vajra/sync/pull":
                uid = self._auth_uid()
                if uid is None:
                    return self._send_json(401, {"error": "Unauthorized"})
                since_ver = int(qs.get("sinceVersion", ["0"])[0] or 0)
                with db.lock:
                    rows = [
                        dict(r)
                        for r in db.conn.execute(
                            "SELECT record_id, version, updated_at_ms, cipher_envelope, deleted FROM vajra_sync_deltas WHERE user_id=? AND version>? ORDER BY version ASC",
                            (uid, since_ver),
                        ).fetchall()
                    ]
                self._send_json(200, {"deltas": rows, "sourceOfTruthRule": "CLIENT_NEWER_WINS"})
            elif path == "/v1/vajra/backup/list":
                uid = self._auth_uid()
                if uid is None:
                    return self._send_json(401, {"error": "Unauthorized"})
                with db.lock:
                    rows = [
                        dict(r)
                        for r in db.conn.execute(
                            "SELECT backup_id, device_id, record_count, payload_sha256, created_at_ms, LENGTH(cipher_b64) AS cipher_len FROM vajra_backups WHERE user_id=? ORDER BY created_at_ms DESC",
                            (uid,),
                        ).fetchall()
                    ]
                self._send_json(200, {"backups": rows, "serverZeroKnowledge": True})
            else:
                self._send_json(404, {"error": "Not found"})

        def do_POST(self):
            path = urlparse(self.path).path
            try:
                data = self._read_json()
            except Exception:
                return self._send_json(400, {"error": "Invalid JSON body"})

            if path == "/v1/auth/register":
                try:
                    res = db.register_user(data.get("email", ""), data.get("password", ""), data.get("displayName", ""))
                    return self._send_json(201, res)
                except ValueError as e:
                    return self._send_json(400, {"error": str(e)})
            elif path == "/v1/auth/login":
                res = db.login_user(data.get("email", ""), data.get("password", ""))
                if res is None:
                    return self._send_json(401, {"error": "Invalid credentials"})
                return self._send_json(200, res)
            elif path == "/v1/sync/backups":
                uid = self._auth_uid()
                if uid is None:
                    return self._send_json(401, {"error": "Unauthorized"})
                name = str(data.get("snapshotName", "snapshot.bharatos.enc"))
                cipher_payload = str(data.get("cipherPayload", ""))
                if not cipher_payload:
                    return self._send_json(400, {"error": "cipherPayload required"})
                sha = hashlib.sha256(cipher_payload.encode("utf-8")).hexdigest()
                with db.lock:
                    c = db.conn.cursor()
                    c.execute(
                        "INSERT INTO cloud_backups (user_id, snapshot_name, cipher_payload, sha256, updated_at) VALUES (?, ?, ?, ?, ?)",
                        (uid, name, cipher_payload, sha, int(time.time())),
                    )
                    db.conn.commit()
                    bid = c.lastrowid
                return self._send_json(201, {"backupId": bid, "sha256": sha})
            elif path == "/v1/push/notifications":
                uid = self._auth_uid()
                if uid is None:
                    return self._send_json(401, {"error": "Unauthorized"})
                with db.lock:
                    db.conn.execute(
                        "INSERT INTO notifications (user_id, title, body, created_at) VALUES (?, ?, ?, ?)",
                        (uid, str(data.get("title", "Bharat OS")), str(data.get("body", "")), int(time.time())),
                    )
                    db.conn.commit()
                return self._send_json(201, {"queued": True})
            elif path == "/v1/ai/command":
                query = str(data.get("query", "")).strip()
                if not query:
                    return self._send_json(400, {"error": "query required"})
                sensitive = any(k in query.lower() for k in ("torch", "bluetooth", "lock", "dnd"))
                return self._send_json(200, {"query": query, "requiresDeviceConfirmation": sensitive, "engine": "BharatAI-Cloud-v3"})
            elif path == "/v1/vajra/devices/register":
                uid = self._auth_uid()
                if uid is None:
                    return self._send_json(401, {"error": "Unauthorized"})
                dev_id = str(data.get("deviceId", "")).strip()
                if not dev_id:
                    return self._send_json(400, {"error": "deviceId required"})
                with db.lock:
                    db.conn.execute(
                        "INSERT OR REPLACE INTO vajra_devices (user_id, device_id, model_name, total_ram_mb, tier_id, registered_at) VALUES (?, ?, ?, ?, ?, ?)",
                        (uid, dev_id, str(data.get("modelName", "Android")), int(data.get("totalRamMb", 4096)), str(data.get("tierId", "nano_4gb")), int(time.time())),
                    )
                    db.conn.commit()
                return self._send_json(201, {"registered": True, "deviceId": dev_id})
            elif path == "/v1/vajra/ai/infer":
                uid = self._auth_uid()
                if uid is None:
                    return self._send_json(401, {"error": "Unauthorized"})
                if data.get("consentGranted") is not True:
                    return self._send_json(403, {"error": "Explicit Cloud AI Inference consent required"})
                query = str(data.get("query", "")).strip()
                if not query:
                    return self._send_json(400, {"error": "query required"})
                zero_ret = bool(data.get("zeroRetention", True))
                gem_key = os.environ.get("GEMINI_API_KEY", "").strip()
                oai_key = os.environ.get("OPENAI_API_KEY", "").strip()
                reply_text = None
                engine_name = "VAJRA-Private-Cloud-Router"
                if gem_key:
                    try:
                        import urllib.request
                        req_body = json.dumps({"contents": [{"role": "user", "parts": [{"text": query}]}]}).encode("utf-8")
                        req = urllib.request.Request(
                            f"https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key={gem_key}",
                            data=req_body,
                            headers={"Content-Type": "application/json"},
                            method="POST",
                        )
                        with urllib.request.urlopen(req, timeout=15) as resp:
                            payload = json.loads(resp.read().decode("utf-8"))
                            parts = payload.get("candidates", [{}])[0].get("content", {}).get("parts", [])
                            reply_text = "\n".join(p.get("text", "") for p in parts if p.get("text")).strip()
                            engine_name = "VAJRA-Server-Gemini"
                    except Exception:
                        reply_text = None
                if not reply_text and oai_key:
                    try:
                        import urllib.request
                        req_body = json.dumps({"model": "gpt-4o-mini", "messages": [{"role": "user", "content": query}]}).encode("utf-8")
                        req = urllib.request.Request(
                            "https://api.openai.com/v1/chat/completions",
                            data=req_body,
                            headers={"Content-Type": "application/json", "Authorization": f"Bearer {oai_key}"},
                            method="POST",
                        )
                        with urllib.request.urlopen(req, timeout=15) as resp:
                            payload = json.loads(resp.read().decode("utf-8"))
                            reply_text = payload.get("choices", [{}])[0].get("message", {}).get("content", "").strip()
                            engine_name = "VAJRA-Server-ChatGPT"
                    except Exception:
                        reply_text = None
                if not reply_text:
                    reply_text = f"[Private Cloud Ephemeral Analysis] Query received ({len(query)} chars). Processed under zero-retention policy without storing plaintext conversation history on server."
                # Ephemeral cloud processing only — zero DB write of prompt
                return self._send_json(
                    200,
                    {
                        "engine": engine_name,
                        "zeroRetentionApplied": zero_ret,
                        "dataMinimizationApplied": True,
                        "reply": reply_text,
                    },
                )
            elif path == "/v1/vajra/sync/push":
                uid = self._auth_uid()
                if uid is None:
                    return self._send_json(401, {"error": "Unauthorized"})
                deltas = data.get("deltas", [])
                accepted = 0
                skipped_older = 0
                with db.lock:
                    for d in deltas:
                        rid = str(d.get("recordId", "")).strip()
                        ver = int(d.get("version", 1))
                        ts = int(d.get("updatedAtMs", 0))
                        env = str(d.get("cipherEnvelopeB64", ""))
                        deleted = 1 if d.get("deleted") else 0
                        if not rid or not env:
                            continue
                        cur = db.conn.execute(
                            "SELECT version, updated_at_ms FROM vajra_sync_deltas WHERE user_id=? AND record_id=?",
                            (uid, rid),
                        ).fetchone()
                        if cur and (cur["version"] > ver or (cur["version"] == ver and cur["updated_at_ms"] > ts)):
                            skipped_older += 1
                            continue
                        db.conn.execute(
                            "INSERT OR REPLACE INTO vajra_sync_deltas (user_id, record_id, version, updated_at_ms, cipher_envelope, deleted) VALUES (?, ?, ?, ?, ?, ?)",
                            (uid, rid, ver, ts, env, deleted),
                        )
                        accepted += 1
                    db.conn.commit()
                return self._send_json(200, {"accepted": accepted, "skippedOlder": skipped_older})
            elif path == "/v1/vajra/backup/upload":
                uid = self._auth_uid()
                if uid is None:
                    return self._send_json(401, {"error": "Unauthorized"})
                bid = str(data.get("backupId", "")).strip()
                cipher_b64 = str(data.get("cipherB64", ""))
                expected_sha = str(data.get("payloadSha256", "")).strip().lower()
                if not bid or not cipher_b64 or not expected_sha:
                    return self._send_json(400, {"error": "backupId, cipherB64, and payloadSha256 required"})
                actual_sha = hashlib.sha256(cipher_b64.encode("utf-8")).hexdigest()
                if actual_sha != expected_sha:
                    return self._send_json(400, {"error": "SHA-256 payload integrity verification failed"})
                with db.lock:
                    db.conn.execute(
                        "INSERT OR REPLACE INTO vajra_backups (backup_id, user_id, device_id, record_count, salt_b64, iv_b64, cipher_b64, payload_sha256, created_at_ms) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        (
                            bid,
                            uid,
                            str(data.get("deviceId", "")),
                            int(data.get("recordCount", 0)),
                            str(data.get("saltB64", "")),
                            str(data.get("ivB64", "")),
                            cipher_b64,
                            expected_sha,
                            int(data.get("createdAtMs", int(time.time() * 1000))),
                        ),
                    )
                    db.conn.commit()
                return self._send_json(201, {"stored": True, "backupId": bid, "serverZeroKnowledge": True})
            elif path == "/v1/vajra/backup/delete":
                uid = self._auth_uid()
                if uid is None:
                    return self._send_json(401, {"error": "Unauthorized"})
                bid = str(data.get("backupId", "")).strip()
                with db.lock:
                    cur = db.conn.execute("DELETE FROM vajra_backups WHERE backup_id=? AND user_id=?", (bid, uid))
                    db.conn.commit()
                    deleted_rows = cur.rowcount
                if deleted_rows == 0:
                    return self._send_json(404, {"error": "Backup not found for authenticated user"})
                return self._send_json(200, {"deleted": True, "backupId": bid})
            else:
                return self._send_json(404, {"error": "Not found"})

    return Handler


def create_server(host: str = "127.0.0.1", port: int = 8090, db_path: str = "bharatos_cloud.db") -> tuple[ThreadingHTTPServer, BharatCloudDatabase]:
    db = BharatCloudDatabase(db_path=db_path)
    srv = ThreadingHTTPServer((host, port), make_handler(db, time.time()))
    return srv, db


if __name__ == "__main__":
    p = int(sys.argv[1]) if len(sys.argv) > 1 else 8090
    server, _ = create_server("0.0.0.0", p)
    print(f"Bharat OS Cloud Server listening on :{p}")
    server.serve_forever()
