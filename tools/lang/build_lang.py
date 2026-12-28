"""Builds translated lang files from en_us.json and checks them.

Usage:
    python tools/lang/build_lang.py            # build + check every source in tools/lang/src
    python tools/lang/build_lang.py --check    # only check the lang files already in assets

Each tools/lang/src/<locale>.json has:
    by_key    key -> translation (wins over everything else)
    by_value  English text -> translation, for text that repeats (e.g. "Sound", credit lines)
    base      English instrument name -> translation, used for "<name> (<tag>)" sound names
              such as "Violin (Sky)"; the "(tag)" is kept as is
    keep      English values that stay in English (names, notation letters)

The output keeps en_us.json's key order. The build fails on English text that has no
translation; the check fails on missing or extra keys and on placeholders (%s, %1$s, %%)
or line breaks that differ from English.
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
LANG_DIR = ROOT / "common/src/main/resources/assets/songcraft_instruments/lang"
SRC_DIR = Path(__file__).resolve().parent / "src"
TAGGED = re.compile(r"^(.*) \(([^()]+)\)$")
PLACEHOLDER = re.compile(r"%(?:(\d+)\$)?([sd%])")


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def placeholders(text):
    """Returns (number of %s/%d arguments, number of %%, number of line breaks)."""
    args, explicit, percents = 0, set(), 0
    for m in PLACEHOLDER.finditer(text):
        if m.group(2) == "%":
            percents += 1
        elif m.group(1):
            explicit.add(int(m.group(1)))
        else:
            args += 1
    return max(args, max(explicit, default=0)), percents, text.count("\n")


def translate(key, en, src):
    if key in src.get("by_key", {}):
        return src["by_key"][key]
    if en in src.get("by_value", {}):
        return src["by_value"][en]
    if en == "" or en in src.get("keep", []):
        return en
    m = TAGGED.match(en)
    if m and m.group(1) in src.get("base", {}):
        return f"{src['base'][m.group(1)]} ({m.group(2)})"
    if en in src.get("base", {}):
        return src["base"][en]
    return None


def check(locale, english, translated, keep):
    problems = []
    for key in english.keys() - translated.keys():
        problems.append(f"missing key {key}")
    for key in translated.keys() - english.keys():
        problems.append(f"extra key {key}")
    for key, en in english.items():
        tr = translated.get(key)
        if tr is None:
            continue
        if placeholders(en) != placeholders(tr):
            problems.append(f"placeholders differ in {key}: {en!r} -> {tr!r}")
    return [f"{locale}: {p}" for p in problems]


def main():
    english = load(LANG_DIR / "en_us.json")
    problems = []
    if "--check" in sys.argv:
        for path in sorted(LANG_DIR.glob("*.json")):
            if path.name != "en_us.json":
                src_path = SRC_DIR / path.name
                keep = load(src_path).get("keep", []) if src_path.exists() else []
                problems += check(path.stem, english, load(path), keep)
    else:
        for src_path in sorted(SRC_DIR.glob("*.json")):
            locale, src = src_path.stem, load(src_path)
            out = {}
            for key, en in english.items():
                tr = translate(key, en, src)
                if tr is None:
                    problems.append(f"{locale}: no translation for {key}: {en!r}")
                else:
                    out[key] = tr
            problems += check(locale, english, out, src.get("keep", []))
            with open(LANG_DIR / f"{locale}.json", "w", encoding="utf-8", newline="\n") as f:
                json.dump(out, f, ensure_ascii=False, indent=4)
                f.write("\n")
            print(f"wrote {locale}.json ({len(out)} keys)")
    for p in problems:
        print(p)
    print("OK" if not problems else f"{len(problems)} problem(s)")
    sys.exit(1 if problems else 0)


if __name__ == "__main__":
    main()
