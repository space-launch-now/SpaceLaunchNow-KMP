#!/usr/bin/env python3
"""Print a size report for an iOS .ipa as Markdown (Tasks#2272).

Usage: python3 -I scripts/ios-size-report.py <path-to.ipa> [--top N]

Reads the .ipa as a zip and the Mach-O headers inside it. It needs no Xcode tool and
no signing key, so it also runs on a laptop with an .ipa from a past run.

Why the layout is what it is: the App Store download holds the .app folder, not the
Symbols folder of the .ipa. Apple encrypts the code of each executable, and encrypted
code does not compress. So the raw size of the .app, not the zip size, is the number
to compare with the store size.
"""
import collections
import os
import struct
import sys
import zipfile

MH_MAGIC_64 = 0xFEEDFACF
LC_SEGMENT_64 = 0x19
LC_ENCRYPTION_INFO_64 = 0x2C
LC_SYMTAB = 0x2
MIN_SECTION = 500_000  # list only sections above this many bytes
SYMBOLS = "Symbols folder (not in the download)"
SIGNATURES = "Signatures"
OTHER = "other"
NOT_IN_APP = (SYMBOLS, SIGNATURES, OTHER)  # parts that are not in the app folder


def mb(n):
    return f"{n / 1e6:.1f}"


def classify(path):
    """Name the part of the bundle a zip entry belongs to."""
    if path.startswith("Symbols/"):
        return SYMBOLS
    if path.startswith("Signatures/"):
        return SIGNATURES
    app = next((p for p in path.split("/") if p.endswith(".app")), None)
    if not app:
        return OTHER
    rest = path.split(app + "/", 1)[1]
    if rest.startswith("PlugIns/"):
        ext = rest.split("/")[1]
        name = ext.removesuffix(".appex")
        # The executable has the extension's name; everything else is resources.
        if rest.split("/", 2)[2:] == [name]:
            return f"{name} executable"
        return f"{name} resources"
    if rest.startswith("Frameworks/"):
        return "Frameworks folder"
    if rest.startswith("compose-resources/"):
        return "compose-resources (app)"
    if "/" not in rest and "." not in rest:
        return "app executable"
    if rest.endswith(".bundle") or ".bundle/" in rest:
        top = rest.split("/")[0]
        return top if top.startswith("GoogleMaps") else "other resource bundles (SwiftPM)"
    if rest.endswith("Assets.car"):
        return "Assets.car"
    return "rest of the app folder"


def parse_macho(data):
    """Return a dict of segment sizes for a 64-bit Mach-O, or None."""
    if len(data) < 32:
        return None
    (magic,) = struct.unpack("<I", data[:4])
    if magic != MH_MAGIC_64:
        return None
    ncmds = struct.unpack("<I", data[16:20])[0]
    off, segs, secs, crypt, nsyms = 32, {}, [], None, 0
    for _ in range(ncmds):
        cmd, size = struct.unpack("<II", data[off : off + 8])
        if cmd == LC_SEGMENT_64:
            name = data[off + 8 : off + 24].rstrip(b"\0").decode()
            fsize = struct.unpack("<Q", data[off + 48 : off + 56])[0]
            nsects = struct.unpack("<I", data[off + 64 : off + 68])[0]
            segs[name] = fsize
            so = off + 72
            for _ in range(nsects):
                sect = data[so : so + 16].rstrip(b"\0").decode()
                seg = data[so + 16 : so + 32].rstrip(b"\0").decode()
                ssize = struct.unpack("<Q", data[so + 40 : so + 48])[0]
                if ssize >= MIN_SECTION:
                    secs.append((f"{seg},{sect}", ssize))
                so += 80
        elif cmd == LC_ENCRYPTION_INFO_64:
            crypt = struct.unpack("<III", data[off + 8 : off + 20])
        elif cmd == LC_SYMTAB:
            nsyms = struct.unpack("<I", data[off + 12 : off + 16])[0]
        off += size
    return {"segments": segs, "sections": secs, "crypt": crypt, "nsyms": nsyms}


def short(name):
    """Path of a file inside the .app folder."""
    return name.split(".app/", 1)[-1]


def sum_by_part(files):
    raw, comp = collections.Counter(), collections.Counter()
    for i in files:
        key = classify(i.filename)
        raw[key] += i.file_size
        comp[key] += i.compress_size
    return raw, comp


def scan_executables(z, files):
    """Yield (zip entry, Mach-O info) for each executable of 100 KB or more."""
    for i in files:
        if i.file_size < 100_000 or classify(i.filename) in (SYMBOLS, SIGNATURES):
            continue
        head = z.open(i).read(1 << 20)  # headers sit in the first megabyte
        try:
            info = parse_macho(head)
        except (struct.error, UnicodeDecodeError):
            info = None  # a damaged header must not end the report
        if info:
            yield i, info


def print_summary(ipa, files, raw, comp, payload):
    print("## iOS size report")
    print()
    print(f"- File: `{os.path.basename(ipa)}`, zip size {mb(sum(i.compress_size for i in files))} MB")
    print(f"- **App folder, uncompressed: {mb(payload)} MB.** Compare this with the App Store size.")
    print(f"- Symbols folder: {mb(raw[SYMBOLS])} MB raw, {mb(comp[SYMBOLS])} MB zipped. "
          "It is not in the download.")


def print_parts(raw, comp, payload):
    print()
    print("### By part")
    print()
    print("| Part | MB raw | MB zipped | Share of app folder |")
    print("|---|---:|---:|---:|")
    for k, v in sorted(raw.items(), key=lambda x: -x[1]):
        if k not in NOT_IN_APP:
            print(f"| {k} | {mb(v)} | {mb(comp[k])} | {100 * v / payload:.1f}% |")


def print_executables(executables):
    print()
    print("### Executables (Mach-O)")
    print()
    print("| File | MB | __TEXT | __DATA* | __LINKEDIT | Code encrypted |")
    print("|---|---:|---:|---:|---:|---|")
    for i, info in executables:
        s = info["segments"]
        data = sum(v for k, v in s.items() if k.startswith("__DATA"))
        crypt = info["crypt"]
        enc = "yes" if crypt and crypt[2] else ("no (the store encrypts it)" if crypt else "n/a")
        print(f"| {short(i.filename)} | {mb(i.file_size)} | {mb(s.get('__TEXT', 0))} | "
              f"{mb(data)} | {mb(s.get('__LINKEDIT', 0))} | {enc} |")
    print()
    for i, info in executables:
        if info["sections"]:
            parts = ", ".join(f"`{n}` {mb(sz)}" for n, sz in sorted(info["sections"], key=lambda x: -x[1]))
            print(f"- `{short(i.filename)}` sections over {MIN_SECTION // 1000} KB: {parts}; "
                  f"{info['nsyms']} symbols left")


def print_largest(files, top_n):
    print()
    print(f"### {top_n} largest files in the app folder")
    print()
    print("| File | MB raw | MB zipped |")
    print("|---|---:|---:|")
    app_files = [i for i in files if classify(i.filename) not in NOT_IN_APP]
    for i in sorted(app_files, key=lambda i: -i.file_size)[:top_n]:
        print(f"| {short(i.filename)} | {mb(i.file_size)} | {mb(i.compress_size)} |")


def main(argv):
    if len(argv) < 2:
        print(__doc__)
        return 2
    top_n = int(argv[argv.index("--top") + 1]) if "--top" in argv else 15
    ipa = argv[1]
    z = zipfile.ZipFile(ipa)
    files = [i for i in z.infolist() if not i.is_dir()]
    raw, comp = sum_by_part(files)
    payload = sum(v for k, v in raw.items() if k not in NOT_IN_APP)

    print_summary(ipa, files, raw, comp, payload)
    print_parts(raw, comp, payload)
    print_executables(list(scan_executables(z, files)))
    print_largest(files, top_n)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
