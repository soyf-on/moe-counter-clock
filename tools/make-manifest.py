#!/usr/bin/env python3
"""Rebuild themes.json and linux/themes.sha256 from a Moe-Counter checkout (needs Pillow).

Usage: tools/make-manifest.py <Moe-Counter folder> <commit>

The manifests only describe the pictures (names, sizes, checksums). The pictures themselves are not
part of this project: both apps download them from Moe-Counter at that exact commit.
"""
import hashlib, json, os, sys
from PIL import Image

SKIP = {"moebooru-h", "gelbooru-h"}       # explicit versions
NO_NUMBERS = {"capoo-1", "food"}          # pictures without readable digits: the time is also shown as text

src, commit = sys.argv[1:]
root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
base = os.path.join(src, "assets", "theme")
themes, sums = [], []
for name in sorted(os.listdir(base)):
    if name in SKIP:
        continue
    parts, animated = {}, False
    for f in sorted(os.listdir(f"{base}/{name}")):
        path = f"{base}/{name}/{f}"
        sha = hashlib.sha256(open(path, "rb").read()).hexdigest()
        with Image.open(path) as im:
            parts[os.path.splitext(f)[0]] = {"f": f, "w": im.width, "h": im.height, "sha256": sha}
            animated |= getattr(im, "n_frames", 1) > 1
        sums.append(f"{sha}  assets/theme/{name}/{f}")
    assert all(str(n) in parts for n in range(10)), f"{name}: a digit is missing"
    themes.append({"name": name, "h": max(p["h"] for p in parts.values()), "animated": animated,
                   "noNumbers": name in NO_NUMBERS, "parts": parts})
url = f"https://codeload.github.com/journey-ad/Moe-Counter/tar.gz/{commit}"
with open(f"{root}/themes.json", "w") as f:
    json.dump({"source": url, "themes": themes}, f, separators=(",", ":"))
    f.write("\n")
with open(f"{root}/linux/themes.sha256", "w") as f:
    f.write("\n".join(sums) + "\n")
print(len(themes), "themes,", len(sums), "files")
