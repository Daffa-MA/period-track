"""Small tap driver with settle waits + retries.

The emulator drops taps that arrive while a Compose surface is still animating in,
so every action here re-dumps the hierarchy and retries once if the expected
marker is missing.
"""
import subprocess
import sys
import time
import os

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import tap  # noqa: E402

ADB = tap.ADB


def tapxy(x, y, settle=0.9):
    subprocess.run([ADB, "shell", "input", "tap", str(x), str(y)], capture_output=True)
    time.sleep(settle)


def find(text, tries=3):
    xml = ""
    for _ in range(tries):
        xml = tap.dump()
        b = tap.find(xml, text)
        if b:
            return b, xml
        time.sleep(0.9)
    return None, xml


def tap_text(text, tries=3):
    for _ in range(tries):
        b, _ = find(text)
        if b:
            tapxy((b[0] + b[2]) // 2, (b[1] + b[3]) // 2)
            return True
    return False


def texts():
    return [t for t, *_ in tap.nodes(tap.dump()) if t]


def has(text):
    return tap.find(tap.dump(), text) is not None
