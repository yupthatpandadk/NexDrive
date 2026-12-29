#!/usr/bin/env python3
"""Publish a verified NexDrive Play AAB to the internal track, never to production."""
import argparse
import contextlib
import json
import os
from pathlib import Path
import sys
from urllib.parse import quote

PACKAGE = "com.nexdrive.app.play"
TRACK = "internal"
MAX_CODE = 2_100_000_000
BASE = "https://androidpublisher.googleapis.com/androidpublisher/v3/applications/" + PACKAGE
UPLOAD = "https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications/" + PACKAGE
SCOPE = "https://www.googleapis.com/auth/androidpublisher"


class PlayError(RuntimeError):
    pass


def version_code(value):
    # Never silently coerce decimals, strings with extra characters, or booleans.
    if isinstance(value, bool) or not str(value).isascii() or not str(value).isdigit():
        raise PlayError("Invalid Google Play versionCode.")
    if not 1 <= int(value) <= MAX_CODE:
        raise PlayError("Google Play versionCode outside its valid range.")
    return int(value)


def all_versions(tracks, bundles, apks):
    versions = [
        item["versionCode"]
        for collection in (bundles.get("bundles", []), apks.get("apks", []))
        for item in collection
    ]
    for track in tracks.get("tracks", []):
        for release in track.get("releases", []):
            versions.extend(release.get("versionCodes", []))
    return {version_code(v) for v in versions}


def next_code(versions, requested=None):
    latest = max(versions, default=0)
    if latest >= MAX_CODE:
        raise PlayError("No versionCode is available above the current Play versions.")
    code = version_code(requested) if requested else latest + 1
    if code <= latest:
        raise PlayError(f"Choose a versionCode higher than {latest}.")
    return code


def internal_track(tracks):
    matches = [t for t in tracks.get("tracks", []) if t.get("track") == TRACK]
    if len(matches) != 1:
        raise PlayError("Configure the internal test track in Play Console before enabling automatic uploads.")
    # Do not silently overwrite a manual draft, halted or staged internal release.
    if any(r.get("status") != "completed" for r in matches[0].get("releases", [])):
        raise PlayError("The internal track has a draft or unfinished release. Finish or discard it in Play Console first.")
    return matches[0]


def other_tracks(tracks):
    # Check that the edit does not touch any closed, open, production or device-form-factor track.
    return {t["track"]: t for t in tracks.get("tracks", []) if t.get("track") != TRACK}


def release_body(code, revision):
    return {
        "track": TRACK,
        "releases": [{
            "name": f"Internal {code} ({revision[:12]})",
            "status": "completed",
            "versionCodes": [str(code)],
            "releaseNotes": [
                {"language": "da-DK", "text": "Intern testversion af NexDrive. Endelig ændringsliste og offentlig udgivelse godkendes separat."},
                {"language": "en-US", "text": "Internal NexDrive test build. Public release and final release notes are approved separately."},
            ],
        }],
    }


class PlayApi:
    def __init__(self, session):
        self.session = session

    def request(self, method, path, *, body=None, file=None):
        if not path.startswith("/edits"):
            raise PlayError("Invalid API path.")
        if file is not None:
            with file.open("rb") as stream:
                response = self.session.request(method, UPLOAD + path, params={"uploadType": "media"},
                    data=stream, headers={"Content-Type": "application/octet-stream"},
                    timeout=(20, 600), allow_redirects=False)
        else:
            response = self.session.request(method, BASE + path, json=body,
                timeout=(20, 120), allow_redirects=False)
        if not 200 <= response.status_code < 300:
            # Do not print request headers, tokens, response bodies, or credential JSON.
            hints = {
                401: "Check the service-account key.",
                403: "Enable the API and grant this service account access to NexDrive's testing tracks.",
                404: "Check the app package and internal test track.",
                409: "Another Play Console edit may be active; check Play Console before retrying.",
            }
            raise PlayError(f"Google Play returned HTTP {response.status_code} for {method} {path.split('/')[-1]}. "
                            + hints.get(response.status_code, "Check Play Console for the validation details."))
        return response.json() if response.content else {}

    @contextlib.contextmanager
    def edit(self):
        created = self.request("POST", "/edits", body={})
        if not isinstance(created.get("id"), str) or not created["id"]:
            raise PlayError("Google Play did not return an edit ID.")
        path = "/edits/" + quote(created["id"], safe="")
        committed = False

        def commit():
            nonlocal committed
            self.request("POST", path + ":commit")
            committed = True

        try:
            yield path, commit
        finally:
            if not committed:
                try:
                    self.request("DELETE", path)
                except Exception:
                    # Preserve the original failure; never retry a release commit blindly.
                    print("Could not discard the temporary edit. Check Play Console before retrying.", file=sys.stderr)

    def inspect(self, path):
        tracks = self.request("GET", path + "/tracks")
        versions = all_versions(tracks, self.request("GET", path + "/bundles"), self.request("GET", path + "/apks"))
        internal_track(tracks)
        return tracks, versions

    def choose_version(self, requested=None):
        # A separate read-only edit is closed before the potentially long Android build starts.
        with self.edit() as (path, _):
            _, versions = self.inspect(path)
            return next_code(versions, requested)

    def publish(self, bundle, code, revision):
        if not bundle.is_file() or bundle.suffix.lower() != ".aab":
            raise PlayError("The verified Play AAB is missing.")
        code = version_code(code)
        with self.edit() as (path, commit):
            tracks, versions = self.inspect(path)
            # Recheck after the build to avoid racing a manual upload or another publisher.
            next_code(versions, code)
            uploaded = self.request("POST", path + "/bundles", file=bundle)
            if version_code(uploaded.get("versionCode")) != code:
                raise PlayError("The uploaded bundle has an unexpected versionCode.")
            body = release_body(code, revision)
            self.request("PUT", path + "/tracks/" + TRACK, body=body)
            after = self.request("GET", path + "/tracks")
            if other_tracks(after) != other_tracks(tracks):
                raise PlayError("Unexpected change to a non-internal track: refusing to commit.")
            current = internal_track(after)
            if len(current.get("releases", [])) != 1 or current["releases"][0].get("versionCodes") != [str(code)]:
                raise PlayError("Internal track doesn't contain exactly the expected version.")
            self.request("POST", path + ":validate")
            commit()


def authorized_api():
    raw = os.environ.get("GOOGLE_PLAY_INTERNAL_CREDENTIALS")
    if not raw:
        raise PlayError("Missing GitHub secret GOOGLE_PLAY_INTERNAL_CREDENTIALS.")
    try:
        from google.oauth2 import service_account
        from google.auth.transport.requests import AuthorizedSession
        info = json.loads(raw)
        if info.get("type") != "service_account":
            raise ValueError("Not a service account")
        credentials = service_account.Credentials.from_service_account_info(info, scopes=[SCOPE])
    except Exception:
        raise PlayError("Could not initialize the Play service account. Check the JSON secret and dependencies.") from None
    return PlayApi(AuthorizedSession(credentials))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    version = sub.add_parser("next-version")
    version.add_argument("--requested", default="")
    publish = sub.add_parser("publish")
    publish.add_argument("--bundle", type=Path, required=True)
    publish.add_argument("--version", required=True)
    publish.add_argument("--revision", required=True)
    args = parser.parse_args()
    try:
        api = authorized_api()
        if args.command == "next-version":
            print(api.choose_version(args.requested))
        else:
            api.publish(args.bundle, args.version, args.revision)
            print(f"NexDrive {args.version} committed to Google Play internal testing.")
    except PlayError as exc:
        print(str(exc), file=sys.stderr)
        return 1
    except Exception as exc:
        # Raw transport exceptions can contain signed headers or keys; emit only the type.
        print(f"Google Play operation failed ({type(exc).__name__}). Check Play Console before retrying.", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
