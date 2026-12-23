#!/usr/bin/env python3
"""Writes server/public/calm/manifest.tsv: the list of calm wallpapers the app reads.

    python3 tools/calm/manifest.py

The names and the ink come from tools/calm/list.tsv (id, name, light|dark: "light" means the time is written in a light colour, for a
dark picture). The size and the fingerprint (sha256) come from the pictures themselves, so the app can tell a picture that was changed
or cut short. To add a wallpaper: put id.jpg in server/public/calm/, add a line to list.tsv, run this, then deploy the site.
The rules the app checks are in CalmCatalog.java: id a-z 0-9 and "-" (up to 24), name up to 24 characters, a .jpg file under 3,000,000 bytes.
"""
import hashlib
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
CALM = os.path.join(HERE, "..", "..", "server", "public", "calm")
MAX_BYTES = 3_000_000
MAX_ENTRIES = 40
BUILT_IN = {"dawn", "lake", "dunes", "mist", "sage", "night"}


def main():
    rows = []
    seen = set()
    with open(os.path.join(HERE, "list.tsv"), encoding="utf-8") as f:
        for n, line in enumerate(f, 1):
            line = line.rstrip("\n")
            if not line.strip():
                continue
            parts = line.split("\t")
            if len(parts) != 3:
                sys.exit("list.tsv line %d: need id, name, ink separated by tabs" % n)
            pid, name, ink = parts
            if not re.fullmatch(r"[a-z0-9-]{1,24}", pid) or pid in BUILT_IN or pid in seen:
                sys.exit("list.tsv line %d: the id %r is not allowed (a-z, 0-9, '-', up to 24, not repeated, not a built-in one)" % (n, pid))
            if not (1 <= len(name) <= 24) or any(ord(c) < 32 or c in "<>" for c in name):
                sys.exit("list.tsv line %d: the name must be 1 to 24 plain characters" % n)
            if ink not in ("light", "dark"):
                sys.exit("list.tsv line %d: the ink must be light or dark" % n)
            path = os.path.join(CALM, pid + ".jpg")
            if not os.path.isfile(path):
                sys.exit("missing picture: %s" % path)
            data = open(path, "rb").read()
            if not (1 <= len(data) <= MAX_BYTES):
                sys.exit("%s.jpg is %d bytes; the app takes pictures up to %d" % (pid, len(data), MAX_BYTES))
            if data[:3] != b"\xff\xd8\xff":
                sys.exit("%s.jpg is not a JPEG" % pid)
            seen.add(pid)
            rows.append("\t".join([pid, name, pid + ".jpg", ink, hashlib.sha256(data).hexdigest(), str(len(data))]))
    if len(rows) > MAX_ENTRIES:
        sys.exit("at most %d wallpapers" % MAX_ENTRIES)
    text = "DINCALM1\n" + "\n".join(rows) + "\n"
    with open(os.path.join(CALM, "manifest.tsv"), "w", encoding="utf-8", newline="\n") as out:
        out.write(text)
    print("wrote %d wallpapers" % len(rows))


if __name__ == "__main__":
    main()
