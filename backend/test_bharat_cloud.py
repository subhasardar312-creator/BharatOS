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
        self.assertEqual(ota["versionCode"], 27)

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


if __name__ == "__main__":
    unittest.main(verbosity=2)
