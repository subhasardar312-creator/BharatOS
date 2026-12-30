# BHARAT OS V3.0 — Cloud Infrastructure Backend (`backend/`)

Self-contained Python 3.12 + SQLite REST server implementing Part 13 of BHARAT OS V3.0:
- **Account & Auth (`/v1/auth/register`, `/v1/auth/login`)**: PBKDF2-HMAC-SHA256 (100,000 iterations) salted password hashes + HMAC-SHA256 signed bearer tokens.
- **Encrypted Cloud Sync & Backup (`/v1/sync/backups`)**: Per-user tenant-isolated encrypted `.bharatos.enc` blob storage & SHA-256 verification.
- **Theme Store (`/v1/themes`)** & **App Store Catalog (`/v1/store/apps`)**.
- **OTA Update Server (`/v1/ota/manifest`)** & **Push Queue (`/v1/push/notifications`)**.
- **AI Command Endpoint (`/v1/ai/command`)** with safety confirmation tagging.
- **Health Monitoring (`/health`)**: DB integrity, user/backup counters, uptime seconds.

## Run Locally & Test
```bash
# Run end-to-end automated HTTP + SQLite verification suite:
python3 -m unittest discover -s backend -p "test_*.py" -v

# Start server on port 8090:
python3 backend/bharat_cloud_server.py 8090
```
