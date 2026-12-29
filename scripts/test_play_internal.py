import copy
import tempfile
import unittest
from pathlib import Path

import play_internal as play


class FakeApi(play.PlayApi):
    def __init__(self):
        self.calls = []
        self.tracks = {"tracks": [
            {"track": "production", "releases": [{"status": "completed", "versionCodes": ["7"]}]},
            {"track": "alpha", "releases": [{"status": "completed", "versionCodes": ["8"]}]},
            {"track": "internal", "releases": [{"status": "completed", "versionCodes": ["9"]}]},
        ]}
        self.uploaded = 11
        self.change_other_track = False
        self.fail_validation = False

    def request(self, method, path, *, body=None, file=None):
        self.calls.append((method, path))
        if (method, path) == ("POST", "/edits"):
            return {"id": "test-edit"}
        if path.endswith("/tracks"):
            return copy.deepcopy(self.tracks)
        if (method, path) == ("GET", "/edits/test-edit/bundles"):
            return {"bundles": [{"versionCode": 10}]}
        if path.endswith("/apks"):
            return {"apks": [{"versionCode": 6}]}
        if (method, path) == ("POST", "/edits/test-edit/bundles"):
            return {"versionCode": self.uploaded}
        if (method, path) == ("PUT", "/edits/test-edit/tracks/internal"):
            self.tracks["tracks"][-1] = copy.deepcopy(body)
            if self.change_other_track:
                self.tracks["tracks"][0]["releases"][0]["versionCodes"] = ["99"]
            return body
        if path.endswith(":validate") and self.fail_validation:
            raise play.PlayError("Mock validation failed")
        return {}


class PlayInternalTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.bundle = Path(self.tmp.name) / "verified.aab"
        self.bundle.write_bytes(b"test bundle")
        self.api = FakeApi()

    def tearDown(self):
        self.tmp.cleanup()

    def test_selects_version_above_all_tracks_and_artifacts(self):
        self.assertEqual(self.api.choose_version(), 11)
        self.assertIn(("DELETE", "/edits/test-edit"), self.api.calls)
        self.assertNotIn(("POST", "/edits/test-edit:commit"), self.api.calls)
        self.assertEqual(play.next_code({4, 6}, "9"), 9)
        with self.assertRaises(play.PlayError):
            play.next_code({8}, "8")

    def test_only_internal_track_is_modified(self):
        self.api.publish(self.bundle, 11, "1234567890abcdef")
        self.assertEqual([x for x in self.api.calls if x[0] == "PUT"], [
            ("PUT", "/edits/test-edit/tracks/internal"),
        ])
        self.assertIn(("POST", "/edits/test-edit:validate"), self.api.calls)
        self.assertEqual(self.api.calls[-1], ("POST", "/edits/test-edit:commit"))
        self.assertEqual(self.api.tracks["tracks"][0]["releases"][0]["versionCodes"], ["7"])
        self.assertEqual(self.api.tracks["tracks"][1]["releases"][0]["versionCodes"], ["8"])
        self.assertEqual(self.api.tracks["tracks"][2]["releases"][0]["versionCodes"], ["11"])

    def test_duplicate_version_fails_before_upload(self):
        with self.assertRaises(play.PlayError):
            self.api.publish(self.bundle, 10, "abcdef")
        self.assertNotIn(("POST", "/edits/test-edit/bundles"), self.api.calls)
        self.assertEqual(self.api.calls[-1], ("DELETE", "/edits/test-edit"))

    def test_unexpected_bundle_version_never_commits(self):
        self.api.uploaded = 12
        with self.assertRaises(play.PlayError):
            self.api.publish(self.bundle, 11, "abcdef")
        self.assertNotIn(("POST", "/edits/test-edit:commit"), self.api.calls)
        self.assertEqual(self.api.calls[-1], ("DELETE", "/edits/test-edit"))

    def test_noninternal_change_never_commits(self):
        self.api.change_other_track = True
        with self.assertRaises(play.PlayError):
            self.api.publish(self.bundle, 11, "abcdef")
        self.assertNotIn(("POST", "/edits/test-edit:commit"), self.api.calls)
        self.assertEqual(self.api.calls[-1], ("DELETE", "/edits/test-edit"))

    def test_failed_validation_never_commits(self):
        self.api.fail_validation = True
        with self.assertRaises(play.PlayError):
            self.api.publish(self.bundle, 11, "abcdef")
        self.assertNotIn(("POST", "/edits/test-edit:commit"), self.api.calls)
        self.assertEqual(self.api.calls[-1], ("DELETE", "/edits/test-edit"))

    def test_draft_internal_release_is_preserved(self):
        self.api.tracks["tracks"][-1]["releases"][0]["status"] = "draft"
        with self.assertRaises(play.PlayError):
            self.api.publish(self.bundle, 11, "abcdef")
        self.assertFalse(any(method == "PUT" for method, _ in self.api.calls))

    def test_no_upload_without_verified_bundle(self):
        with self.assertRaises(play.PlayError):
            self.api.publish(self.bundle.with_suffix(".apk"), 11, "abcdef")
        self.assertEqual(self.api.calls, [])


if __name__ == "__main__":
    unittest.main()
