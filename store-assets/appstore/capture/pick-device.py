#!/usr/bin/env python3
"""Print the UDID of the newest simulator whose name matches a pattern.

Usage: pick-device.py '<regex>'
Reads `xcrun simctl list devices available -j`. Picks the newest iOS runtime, then the last name in
sort order, so "iPhone 17 Pro Max" wins over "iPhone 16 Pro Max".
"""
import json
import re
import subprocess
import sys


def runtime_key(runtime: str):
    # com.apple.CoreSimulator.SimRuntime.iOS-26-0 -> (26, 0)
    tail = runtime.rsplit("iOS-", 1)[-1]
    return tuple(int(p) for p in tail.split("-") if p.isdigit())


def main() -> int:
    pattern = re.compile(sys.argv[1])
    raw = subprocess.check_output(["xcrun", "simctl", "list", "devices", "available", "-j"])
    runtimes = json.loads(raw)["devices"]
    best = None
    for runtime, devices in runtimes.items():
        if ".iOS-" not in runtime:
            continue
        for device in devices:
            if not pattern.search(device["name"]):
                continue
            key = (runtime_key(runtime), device["name"])
            if best is None or key > best[0]:
                best = (key, device)
    if best is None:
        print(f"no simulator matches {sys.argv[1]!r}", file=sys.stderr)
        return 1
    print(best[1]["udid"])
    print(best[1]["name"], file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main())
