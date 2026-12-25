#!/usr/bin/env python3
"""Fail closed if a Play AAB has forbidden permissions or unaligned 64-bit ELF libraries."""
import re
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path

aab, manifest, version = sys.argv[1:]
ns = "{http://schemas.android.com/apk/res/android}"
root = ET.parse(manifest).getroot()
assert root.get("package") == "com.nexdrive.app.play", "Unexpected package ID"
assert root.get(ns + "versionCode") == version, "Incorrect versionCode"
assert int(root.find("uses-sdk").get(ns + "targetSdkVersion")) >= 36, "Old target SDK"
permissions = {p.get(ns + "name") for p in root if p.tag.startswith("uses-permission")}
for forbidden in (
    "android.permission.REQUEST_INSTALL_PACKAGES",
    "android.permission.ACCESS_BACKGROUND_LOCATION",
    "android.permission.QUERY_ALL_PACKAGES",
    "android.permission.MANAGE_EXTERNAL_STORAGE",
    "com.google.android.gms.permission.AD_ID",
    "android.permission.AD_ID",
    "android.permission.READ_CONTACTS",
    "android.permission.READ_SMS",
    "android.permission.READ_CALL_LOG",
):
    assert forbidden not in permissions, f"Unexpected Play permission: {forbidden}"
assert root.find("application").get(ns + "debuggable") != "true", "Debuggable release"

# Do not claim web domains we do not control. Android's system Share UI still delivers Maps URLs.
app = root.find("application")
assert app.get(ns + "allowBackup") == "false", "Automatic Android backup must be disabled"
assert app.get(ns + "usesCleartextTraffic") == "false", "Cleartext network traffic enabled"
nav = next(s for s in app.findall("service") if s.get(ns + "name", "").endswith(".NavService"))
assert nav.get(ns + "exported") == "false", "Navigation service exported"
assert nav.get(ns + "foregroundServiceType") == "location", "Unexpected navigation foreground service type"
main = next(a for a in app.findall("activity")
            if a.get(ns + "name", "").endswith(".MainActivity"))
def values(f, child, attr="name"):
    return {element.get(ns + attr) for element in f.findall(child)}

for component in list(app.findall("activity")) + list(app.findall("activity-alias")):
    for f in component.findall("intent-filter"):
        assert not (values(f, "data", "scheme") & {"http", "https"}), (
            "Unverified web links are not allowed in the Play edition")

filters = main.findall("intent-filter")
for scheme in ("geo", "google.navigation"):
    hits = [f for f in filters if scheme in values(f, "data", "scheme")]
    assert len(hits) == 1, f"Expected exactly one {scheme} filter on MainActivity"
    actions = values(hits[0], "action")
    categories = values(hits[0], "category")
    assert "android.intent.action.VIEW" in actions, f"Missing VIEW action for {scheme}"
    assert {"android.intent.category.DEFAULT", "android.intent.category.BROWSABLE"} <= categories, (
        f"Missing link categories for {scheme}")
    if scheme == "geo":
        assert "android.intent.action.NAVIGATE" in actions, "Missing phone Assistant navigation action"

assert any("android.intent.action.SEND" in values(f, "action") and
           "text/plain" in values(f, "data", "mimeType") for f in filters), "Missing share target"

car = next(s for s in app.findall("service") if s.get(ns + "name", "").endswith(".car.CarNavService"))
assert any("androidx.car.app.action.NAVIGATE" in values(f, "action") and
           "geo" in values(f, "data", "scheme") for f in car.findall("intent-filter")), (
    "Missing Android Auto navigation intent")


with zipfile.ZipFile(aab) as bundle, tempfile.TemporaryDirectory() as tmp:
    # Catch obsolete Android Auto installation instructions even when hidden from the UI.
    forbidden_guidance = (
        b"aaenabler",
        b"unlock developer settings, then turn on unknown sources",
        b"needs unknown sources in android auto",
        b"adb install -i com.android.vending",
    )
    for name in bundle.namelist():
        if re.search(r"/dex/classes\d*\.dex$", name):
            dex = bundle.read(name).lower()
            for guidance in forbidden_guidance:
                assert guidance not in dex, f"Obsolete Android Auto installation guidance in {name}"
    libs = [n for n in bundle.namelist() if re.search(r"/lib/(arm64-v8a|x86_64)/[^/]+\.so$", n)]
    assert any("/lib/arm64-v8a/" in n for n in libs), "No 64-bit ARM libraries in bundle"
    for i, name in enumerate(libs):
        p = Path(tmp) / f"{i}.so"
        p.write_bytes(bundle.read(name))
        output = subprocess.check_output(["readelf", "-lW", str(p)], text=True)
        loads = [line.split() for line in output.splitlines() if line.strip().startswith("LOAD ")]
        assert loads, f"No LOAD segments in {name}"
        assert all(int(row[-1], 16) >= 0x4000 for row in loads), f"16 KB ELF alignment failed: {name}"
        print("Aligned:", name)
print("Play package, version, permissions and 64-bit ELF alignment checks passed.")
