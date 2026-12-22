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
):
    assert forbidden not in permissions, f"Unexpected Play permission: {forbidden}"
assert root.find("application").get(ns + "debuggable") != "true", "Debuggable release"

with zipfile.ZipFile(aab) as bundle, tempfile.TemporaryDirectory() as tmp:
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
