import unittest
from validate_google_config import PACKAGE, validate_config, has_android_certificate


class GoogleConfigTest(unittest.TestCase):
    def config(self, oauth):
        return {"project_info": {"project_number": "123"}, "client": [{
            "client_info": {"android_client_info": {"package_name": PACKAGE}},
            "oauth_client": oauth,
        }]}

    def android(self):
        return {"client_type": 1, "android_info": {"package_name": PACKAGE, "certificate_hash": "ABCDEF"}}

    def web(self):
        return {"client_type": 3, "client_id": "123-example.apps.googleusercontent.com"}

    def test_valid_configuration(self):
        value = self.config([self.android(), self.web()])
        self.assertEqual(value, validate_config(value, "abcdef"))

    def test_missing_web_client_is_rejected(self):
        with self.assertRaisesRegex(ValueError, "Falta o Client ID OAuth Web"):
            validate_config(self.config([self.android()]), "abcdef")

    def test_certificate_metadata_detects_match_and_mismatch(self):
        value = self.config([self.android(), self.web()])
        self.assertTrue(has_android_certificate(value, "abcdef"))
        self.assertFalse(has_android_certificate(value, "000000"))

    def test_stale_certificate_metadata_does_not_block_valid_firebase_config(self):
        value = self.config([self.web()])
        self.assertEqual(validate_config(value, "abcdef"), value)
        self.assertFalse(has_android_certificate(value, "abcdef"))

    def test_wrong_package_is_rejected(self):
        value = self.config([self.android(), self.web()])
        value["client"][0]["client_info"]["android_client_info"]["package_name"] = "example.wrong"
        with self.assertRaisesRegex(ValueError, "pacote"):
            validate_config(value, "abcdef")

    def test_web_override_uses_same_project_and_preserves_original(self):
        value = self.config([self.android()])
        updated = validate_config(value, "abcdef", "123-example.apps.googleusercontent.com")
        self.assertEqual(len(value["client"][0]["oauth_client"]), 1)
        self.assertEqual(updated["client"][0]["oauth_client"][-1], self.web())

    def test_web_override_from_another_project_is_rejected(self):
        with self.assertRaisesRegex(ValueError, "mesmo projeto"):
            validate_config(self.config([self.android()]), "abcdef", "456-other.apps.googleusercontent.com")



if __name__ == "__main__":
    unittest.main()
