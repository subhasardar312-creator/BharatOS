# BHARAT OS V3.0 — Cloud Infrastructure Backend (`backend/`)

Self-contained Python 3.12 + SQLite REST server implementing Part 13 of BHARAT OS V3.0:
- **Account & Auth (`/v1/auth/register`, `/v1/auth/login`)**: PBKDF2-HMAC-SHA256 (100,000 iterations) salted password hashes + HMAC-SHA256 signed bearer tokens.
- **Encrypted Cloud Sync & Backup (`/v1/sync/backups`)**: Per-user tenant-isolated encrypted `.bharatos.enc` blob storage & SHA-256 verification.
- **Theme Store (`/v1/themes`)** & **App Store Catalog (`/v1/store/apps`)**.
- **OTA Update Server (`/v1/ota/manifest`)** & **Push Queue (`/v1/push/notifications`)**.
- **AI Command Endpoint (`/v1/ai/command`)** with safety confirmation tagging.
- **VAJRA Hybrid AI Endpoints (`/v1/vajra/*`)**:
  - `POST /v1/vajra/devices/register`: Per-user device tier & RAM profile registry.
  - `POST /v1/vajra/ai/infer`: Explicit-consent-gated (`403` when denied) ephemeral cloud AI inference with zero-retention & minimization posture.
  - `POST /v1/vajra/sync/push` & `GET /v1/vajra/sync/pull`: Versioned incremental encrypted sync deltas honoring newer device edits (`CLIENT_NEWER_WINS`).
  - `POST /v1/vajra/backup/upload`, `GET /v1/vajra/backup/list`, `POST /v1/vajra/backup/delete`: Zero-knowledge AES-256-GCM snapshot storage with SHA-256 validation & strict user ownership checks.
  - `GET /v1/vajra/models/catalog`: Signed model discovery feed with runtime (`llama.cpp`/`LiteRT`/`ONNX Runtime`), license & min-RAM metadata.
- **Health Monitoring (`/health`)**: DB integrity, user/backup counters, uptime seconds.

## Run Locally & Test
```bash
# Run end-to-end automated HTTP + SQLite verification suite:
python3 -m unittest discover -s backend -p "test_*.py" -v

# Start server on port 8090:
python3 backend/bharat_cloud_server.py 8090
```
