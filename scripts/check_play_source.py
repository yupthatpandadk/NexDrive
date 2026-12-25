#!/usr/bin/env python3
"""Check tracked files for obvious private credentials, not a complete security audit."""
import re
import subprocess
from pathlib import Path

patterns = (
    rb"-----BEGIN (?:RSA |EC |OPENSSH |ENCRYPTED )?PRIVATE KEY-----",
    rb"(?<![A-Za-z0-9])sk\.eyJ[A-Za-z0-9_-]{20,}\.[A-Za-z0-9_-]{20,}",
    rb"(?<![A-Za-z0-9])gh[pousr]_[A-Za-z0-9]{30,}",
    rb"(?<![A-Za-z0-9])github_pat_[A-Za-z0-9_]{40,}",
)
private_suffixes = {".p12", ".pfx", ".jks", ".keystore", ".key"}
bad = []
for name in subprocess.check_output(["git", "ls-files", "-z"]).decode().split("\0"):
    if not name or name == "scripts/check_play_source.py":
        continue
    path = Path(name)
    if path.suffix.lower() in private_suffixes and name != "test-signing.keystore":
        bad.append(name)
        continue
    if path.name in (".env", "key.properties", "local.properties"):
        bad.append(name)
        continue
    if path.is_file() and any(re.search(p, path.read_bytes()) for p in patterns):
        bad.append(name)
if bad:
    raise SystemExit("Possible private credential in tracked file(s): " + ", ".join(sorted(set(bad))))
print("Tracked source passed obvious credential checks.")
