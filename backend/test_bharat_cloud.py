import json
import os
import tempfile
import threading
import unittest
import urllib.error
import urllib.request

from bharat_cloud_server import create_server


class TestBharatCloudBackend(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tmp_dir = tempfile.TemporaryDirectory()
        cls.db_path = os.path.join(cls.tmp_dir.name, "test_cloud.db")
        cls.server, cls.db = create_server("127.0.0.1", 0, cls.db_path)
        cls.port = cls.server.server_address[1]
        cls.base = f"http://127.0.0.1:{cls.port}"
        cls.thread = threading.Thread(target=cls.server.serve_forever, daemon=True)
        cls.thread.start()

    @classmethod
    def tearDownClass(cls):
        cls.server.shutdown()
        cls.server.server_close()
        cls.db.conn.close()
        cls.tmp_dir.cleanup()

    def _req(self, method: str, path: str, body: dict | None = None, token: str | None = None):
        data = json.dumps(body).encode("utf-8") if body is not None else None
        headers = {"Content-Type": "application/json"}
        if token:
            headers["Authorization"] = f"Bearer {token}"
        req = urllib.request.Request(self.base + path, data=data, headers=headers, method=method)
        try:
            with urllib.request.urlopen(req, timeout=5) as resp:
                return resp.status, json.loads(resp.read().decode("utf-8"))
        except urllib.error.HTTPError as e:
            return e.code, json.loads(e.read().decode("utf-8"))

    def test_health_and_public_catalog_endpoints(self):
        code, h = self._req("GET", "/health")
        self.assertEqual(code, 200)
        self.assertEqual(h["status"], "healthy")

        code_t, themes = self._req("GET", "/v1/themes")
        self.assertEqual(code_t, 200)
        self.assertGreaterEqual(len(themes["themes"]), 2)

        code_s, apps = self._req("GET", "/v1/store/apps")
        self.assertEqual(code_s, 200)
        self.assertEqual(apps["apps"][0]["package_name"], "org.fdroid.fdroid")

        code_ota, ota = self._req("GET", "/v1/ota/manifest")
        self.assertEqual(code_ota, 200)
        self.assertEqual(ota["versionCode"], 29)

    def test_account_auth_and_per_user_backup_isolation(self):
        # Unauthenticated sync must fail with 401
        unauth_code, _ = self._req("GET", "/v1/sync/backups")
        self.assertEqual(unauth_code, 401)

        c1, r1 = self._req("POST", "/v1/auth/register", {"email": "asha@bharatos.in", "password": "StrongPassword1857!", "displayName": "Asha"})
        self.assertEqual(c1, 201)
        tok1 = r1["token"]

        c2, r2 = self._req("POST", "/v1/auth/register", {"email": "veer@bharatos.in", "password": "AnotherPassword1857!", "displayName": "Veer"})
        self.assertEqual(c2, 201)
        tok2 = r2["token"]

        # Upload encrypted backup as User 1
        up_code, up_res = self._req("POST", "/v1/sync/backups", {"snapshotName": "asha.bharatos.enc", "cipherPayload": "BASE64_AESGCM_BLOB_1"}, token=tok1)
        self.assertEqual(up_code, 201)
        self.assertEqual(len(up_res["sha256"]), 64)

        # User 1 sees her backup; User 2 must see zero backups (tenant isolation)
        _, b1 = self._req("GET", "/v1/sync/backups", token=tok1)
        _, b2 = self._req("GET", "/v1/sync/backups", token=tok2)
        self.assertEqual(len(b1["backups"]), 1)
        self.assertEqual(b1["backups"][0]["cipher_payload"], "BASE64_AESGCM_BLOB_1")
        self.assertEqual(len(b2["backups"]), 0)

        # Login with wrong password fails 401; correct succeeds 200
        bad_login, _ = self._req("POST", "/v1/auth/login", {"email": "asha@bharatos.in", "password": "wrong"})
        self.assertEqual(bad_login, 401)
        ok_login, login_res = self._req("POST", "/v1/auth/login", {"email": "asha@bharatos.in", "password": "StrongPassword1857!"})
        self.assertEqual(ok_login, 200)
        self.assertIn("token", login_res)

    def test_push_and_ai_endpoint(self):
        _, reg = self._req("POST", "/v1/auth/register", {"email": "push@bharatos.in", "password": "PushPassword1857!"})
        tok = reg["token"]
        pc, _ = self._req("POST", "/v1/push/notifications", {"title": "OTA Ready", "body": "3.4.0 available"}, token=tok)
        self.assertEqual(pc, 201)
        _, plist = self._req("GET", "/v1/push/notifications", token=tok)
        self.assertEqual(plist["notifications"][0]["title"], "OTA Ready")

        ai_code, ai_res = self._req("POST", "/v1/ai/command", {"query": "Turn on torch"})
        self.assertEqual(ai_code, 200)
        self.assertTrue(ai_res["requiresDeviceConfirmation"])

    def test_multi_device_compatibility_and_rom_ota_gating(self):
        code_dev, devs = self._req("GET", "/v1/devices/compatibility")
        self.assertEqual(code_dev, 200)
        models = {d["model_code"]: d for d in devs["devices"]}
        self.assertIn("CPH2739", models)
        self.assertEqual(models["CPH2739"]["rom_port_status"], "Under Research")
        self.assertEqual(models["CPH2739"]["ota_rom_eligible"], 0)

        # Uncertified ROM OTA distribution MUST be blocked with 403
        blocked_code, blocked_body = self._req("GET", "/v1/ota/manifest?model=CPH2739&packageType=rom")
        self.assertEqual(blocked_code, 403)
        self.assertFalse(blocked_body["updateAllowed"])

        # App Suite APK remains allowed for compatible SDK 26+ phones
        app_code, app_body = self._req("GET", "/v1/ota/manifest?model=CPH2739&packageType=app")
        self.assertEqual(app_code, 200)
        self.assertTrue(app_body["updateAllowed"])

    def test_vajra_hybrid_cloud_consent_sync_and_backup_isolation(self):
        import hashlib
        _, r1 = self._req("POST", "/v1/auth/register", {"email": "vajra1@bharatos.in", "password": "VajraStrong1857!"})
        _, r2 = self._req("POST", "/v1/auth/register", {"email": "vajra2@bharatos.in", "password": "VajraOther1857!"})
        t1, t2 = r1["token"], r2["token"]

        # Model catalog works publicly
        mc, mbody = self._req("GET", "/v1/vajra/models/catalog")
        self.assertEqual(mc, 200)
        self.assertGreaterEqual(len(mbody["catalog"]), 3)

        # Device registration works with auth
        dc, _ = self._req("POST", "/v1/vajra/devices/register", {"deviceId": "dev_cph", "modelName": "CPH2739", "totalRamMb": 8192, "tierId": "standard_8gb"}, token=t1)
        self.assertEqual(dc, 201)

        # Cloud inference MUST return 403 when consentGranted is false
        no_consent, _ = self._req("POST", "/v1/vajra/ai/infer", {"query": "Explain thermodynamics", "consentGranted": False}, token=t1)
        self.assertEqual(no_consent, 403)
        ok_inf, inf_body = self._req("POST", "/v1/vajra/ai/infer", {"query": "Explain thermodynamics", "consentGranted": True, "zeroRetention": True}, token=t1)
        self.assertEqual(ok_inf, 200)
        self.assertTrue(inf_body["zeroRetentionApplied"])

        # Zero-knowledge backup upload validates SHA-256 and enforces tenant isolation
        cipher = "OPAQUE_AES256GCM_CIPHERTEXT_USER1"
        sha = hashlib.sha256(cipher.encode("utf-8")).hexdigest()
        bad_up, _ = self._req("POST", "/v1/vajra/backup/upload", {"backupId": "bk_1", "cipherB64": cipher, "payloadSha256": "deadbeef"}, token=t1)
        self.assertEqual(bad_up, 400)
        ok_up, _ = self._req("POST", "/v1/vajra/backup/upload", {"backupId": "bk_1", "deviceId": "dev_cph", "recordCount": 4, "saltB64": "c2FsdA==", "ivB64": "aXY=", "cipherB64": cipher, "payloadSha256": sha, "createdAtMs": 1000}, token=t1)
        self.assertEqual(ok_up, 201)

        # User 2 cannot list or delete User 1 backup
        _, l2 = self._req("GET", "/v1/vajra/backup/list", token=t2)
        self.assertEqual(len(l2["backups"]), 0)
        del_unauth, _ = self._req("POST", "/v1/vajra/backup/delete", {"backupId": "bk_1"}, token=t2)
        self.assertEqual(del_unauth, 404)

        # Incremental sync delta keeps newer version
        sc, sres = self._req("POST", "/v1/vajra/sync/push", {"deltas": [{"recordId": "mem_1", "version": 3, "updatedAtMs": 3000, "cipherEnvelopeB64": "enc_v3"}]}, token=t1)
        self.assertEqual(sc, 200)
        self.assertEqual(sres["accepted"], 1)
        sc2, sres2 = self._req("POST", "/v1/vajra/sync/push", {"deltas": [{"recordId": "mem_1", "version": 1, "updatedAtMs": 1000, "cipherEnvelopeB64": "enc_v1"}]}, token=t1)
        self.assertEqual(sres2["skippedOlder"], 1)


if __name__ == "__main__":
    unittest.main(verbosity=2)
