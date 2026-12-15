#!/usr/bin/env python3
"""Fix and check the string files that a Crowdin download wrote. Tasks#1986.

Crowdin exports Android XML with Android escapes: \\' for an apostrophe and \\" for a
quote. Android resources (androidMain res, Wear res) need them. Compose resources
(commonMain composeResources) do not: the Compose resource converter turns only
\\n, \\t, \\uXXXX and \\\\ back into characters, so the app shows "l\\'agence".

Default mode (the Crowdin Sync download job runs it):
  * In commonMain composeResources/values-*/*.xml, replace \\' with ' and \\" with ".
  * Fail (exit 1) when a translation file in any of the three source sets has no
    string entry while its English master has some. An empty file means the
    download lost the translations (KMP#400).

--check mode (writes nothing): fail when a commonMain file, English master included,
holds \\' or \\", or when a translation file is empty as above.

Usage: python3 scripts/i18n/crowdin_postprocess.py [--root DIR] [--check]
Keep this file ASCII only.
"""
import argparse
import re
import sys
from pathlib import Path

COMPOSE_DIR = "composeApp/src/commonMain/composeResources"
# (folder that holds values/ and values-<lang>/, file glob inside each)
SOURCE_SETS = (
    (COMPOSE_DIR, "*.xml"),
    ("composeApp/src/androidMain/res", "strings.xml"),
    ("wearApp/src/main/res", "strings.xml"),
)
# A backslash before ' or ", unless the backslash is itself escaped.
ESCAPED_QUOTE_RE = re.compile(r"(?<!\\)\\(['\"])")
ENTRY_RE = re.compile(r"<(?:string|plurals|string-array)\s")


def unescape_quotes(text):
    """Return the text with \\' and \\" turned into ' and "."""
    return ESCAPED_QUOTE_RE.sub(r"\1", text)


def count_entries(text):
    """Number of string, plurals and string-array elements in a resource file."""
    return len(ENTRY_RE.findall(text))


def read(path):
    """File text with its line endings as they are (no newline translation)."""
    with path.open(encoding="utf-8", newline="") as handle:
        return handle.read()


def empty_translations(root):
    """Return the translation files that have no entry while their master has some."""
    found = []
    for base, pattern in SOURCE_SETS:
        base_dir = root / base
        for master in sorted((base_dir / "values").glob(pattern)):
            if count_entries(read(master)) == 0:
                continue
            for lang_dir in sorted(base_dir.glob("values-*")):
                translation = lang_dir / master.name
                if translation.is_file() and count_entries(read(translation)) == 0:
                    found.append(translation)
    return found


def compose_files(root, include_master):
    """commonMain resource files: values-*/*.xml, and values/*.xml when include_master."""
    base_dir = root / COMPOSE_DIR
    files = sorted(base_dir.glob("values-*/*.xml"))
    if include_master:
        files = sorted(base_dir.glob("values/*.xml")) + files
    return files


def run(root, check):
    """Fix or check the files under root. Return the exit code."""
    failed = False
    if check:
        for path in compose_files(root, include_master=True):
            for number, line in enumerate(read(path).splitlines(), start=1):
                if ESCAPED_QUOTE_RE.search(line):
                    print(f"ESCAPED QUOTE {path.relative_to(root).as_posix()}:{number}: {line.strip()}")
                    failed = True
    else:
        changed = 0
        for path in compose_files(root, include_master=False):
            text = read(path)
            fixed = unescape_quotes(text)
            if fixed != text:
                # read() kept the line endings; newline="" writes them back unchanged.
                path.write_text(fixed, encoding="utf-8", newline="")
                changed += 1
        print(f"Removed quote escapes in {changed} Compose resource files.")
    for path in empty_translations(root):
        print(f"EMPTY {path.relative_to(root).as_posix()}: no string entries, but the English master has some")
        failed = True
    if failed:
        print("FAIL: see the lines above.")
        return 1
    print("OK")
    return 0


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parents[2],
                        help="repository root (default: this checkout)")
    parser.add_argument("--check", action="store_true", help="write nothing; fail on a problem")
    args = parser.parse_args(argv)
    # Translated lines in a message must not crash a console that is not UTF-8.
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(errors="backslashreplace")
    return run(args.root.resolve(), args.check)


if __name__ == "__main__":
    sys.exit(main())
