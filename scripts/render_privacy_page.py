#!/usr/bin/env python3
"""Publish only the policy (not the private source repository or other docs)."""
from html import escape
from pathlib import Path
import re

def inline(text):
    text = escape(text)
    text = re.sub(r"\[([^\]]+)\]\(((?:https://|mailto:)[^)]+)\)", r'<a href="\2">\1</a>', text)
    return re.sub(r"\*\*(.+?)\*\*", r"<strong>\1</strong>", text)

parts = []
in_list = False
for line in Path("PRIVACY.md").read_text(encoding="utf-8").splitlines():
    if line.startswith("- "):
        if not in_list:
            parts.append("<ul>")
            in_list = True
        parts.append("<li>" + inline(line[2:]) + "</li>")
        continue
    if in_list:
        parts.append("</ul>")
        in_list = False
    if line.startswith("# "):
        parts.append("<h1>" + inline(line[2:]) + "</h1>")
    elif line.startswith("## "):
        parts.append("<h2>" + inline(line[3:]) + "</h2>")
    elif line.strip():
        parts.append("<p>" + inline(line) + "</p>")
if in_list:
    parts.append("</ul>")
site = Path("_privacy_site")
site.mkdir(exist_ok=True)
(site / "index.html").write_text("""<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>NexDrive privacy policy</title>
<style>body{margin:0;background:#f6f7f9;color:#202936;font:17px/1.65 system-ui,sans-serif}
main{max-width:760px;padding:48px 24px;margin:auto} h1{line-height:1.15;font-size:clamp(2rem,7vw,3rem)}
h2{font-size:1.3rem;margin-top:2rem;color:#203e56} a{color:#145c94;overflow-wrap:anywhere}
li{margin:0.5rem 0} p{margin:0.8rem 0}</style></head>
<body><main>""" + "\n".join(parts) + "</main></body></html>", encoding="utf-8")
