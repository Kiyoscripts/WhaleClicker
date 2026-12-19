#!/usr/bin/env python3
"""Apply the zh->en glossary to the whale fork's sources/resources.

Longest-key-first so composite sentences win over their fragments, then a
full-width-punctuation pass (otherwise （）「」、： stay Chinese-style in an
otherwise English UI). Reports anything still Chinese so it can be fixed.
"""
import os
import re
import sys

ROOT = "/home/node/whale/build/app/src/main"
DICT = "/home/node/whale/l10n/dict.tsv"

pairs = []
conflicts = []
seen = {}
with open(DICT, encoding="utf-8") as fh:
    for ln, line in enumerate(fh, 1):
        line = line.rstrip("\n")
        if not line or "\t" not in line:
            continue
        zh, en = line.split("\t", 1)
        if not zh:
            continue
        if "\ufffd" in zh or "\ufffd" in en:      # mangled on write, skip
            print(f"  skip mangled dict line {ln}: {zh!r}")
            continue
        if zh in seen and seen[zh] != en:
            conflicts.append((zh, seen[zh], en))
        seen[zh] = en
        pairs.append((zh, en))

if conflicts:
    print("!! conflicting duplicate keys:")
    for zh, a, b in conflicts:
        print(f"   {zh!r}: {a!r} vs {b!r}")

# longest first
pairs.sort(key=lambda p: -len(p[0]))

PUNCT = {
    "\uff08": "(", "\uff09": ")", "\u300c": "'", "\u300d": "'",
    "\u3001": ", ", "\uff0c": ", ", "\u3002": ". ", "\uff1a": ": ",
    "\uff1b": "; ", "\uff01": "! ", "\uff1f": "? ", "\uff5e": "~",
    "\uff0d": "-", "\u3000": " ",
}

targets = []
for dirpath, dirnames, filenames in os.walk(ROOT):
    dirnames[:] = [d for d in dirnames if d not in ("build", ".gradle")]
    for fn in filenames:
        if fn.endswith((".java", ".xml")):
            targets.append(os.path.join(dirpath, fn))

total = 0
for path in targets:
    with open(path, encoding="utf-8") as fh:
        src = fh.read()
    orig = src
    for zh, en in pairs:
        if zh in src:
            src = src.replace(zh, en)
    for k, v in PUNCT.items():
        if k in src:
            src = src.replace(k, v)
    if src != orig:
        with open(path, "w", encoding="utf-8") as fh:
            fh.write(src)
        total += 1

print(f"\nrewrote {total} files")

CJK = re.compile(r"[\u4e00-\u9fff\u3000-\u303f\uff00-\uffef]")
left = {}
for path in targets:
    with open(path, encoding="utf-8") as fh:
        for n, line in enumerate(fh, 1):
            for m in CJK.finditer(line):
                left.setdefault(m.group(0), []).append(f"{path.replace(ROOT+'/', '')}:{n}")

if left:
    print(f"\n!! {len(left)} CJK runs still present:")
    for k, locs in sorted(left.items(), key=lambda x: -len(x[1])):
        print(f"   {k!r} x{len(locs)}  {locs[0]}")
    sys.exit(2)
print("OK: no CJK left in sources/resources")
