"""Helpers for driving the auth screens: find EditText bounds in order, type, tap."""
import re, subprocess, time
from drive import ADB, texts, has, find

DUMP = "/sdcard/auth.xml"

def dump():
    subprocess.run([ADB, "shell", "uiautomator", "dump", DUMP], capture_output=True)
    out = subprocess.run([ADB, "shell", "cat", DUMP], capture_output=True, text=True).stdout
    return out

def edits():
    xml = dump()
    out = []
    for m in re.finditer(r'class="android.widget.EditText"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
        x1,y1,x2,y2 = map(int, m.groups())
        out.append(((x1+x2)//2, (y1+y2)//2))
    if not out:  # bounds attribute may come before class
        for m in re.finditer(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"[^>]*class="android.widget.EditText"', xml):
            x1,y1,x2,y2 = map(int, m.groups())
            out.append(((x1+x2)//2, (y1+y2)//2))
    return out

def type_into(index, text):
    pts = edits()
    if index >= len(pts):
        raise RuntimeError(f"only {len(pts)} fields, wanted {index}")
    x, y = pts[index]
    subprocess.run([ADB, "shell", "input", "tap", str(x), str(y)], capture_output=True)
    time.sleep(0.4)
    # adb input text: spaces must be %s, and some chars need escaping
    escaped = text.replace(" ", "%s").replace("@", "\@")
    subprocess.run([ADB, "shell", "input", "text", escaped], capture_output=True)
    time.sleep(0.3)

def tap_xy(x, y, wait=0.8):
    subprocess.run([ADB, "shell", "input", "tap", str(x), str(y)], capture_output=True)
    time.sleep(wait)

def clear_type(index, text):
    """Tap field, select-all, delete, then type. Needed because Compose fields keep stale text."""
    pts = edits()
    x, y = pts[index]
    subprocess.run([ADB, "shell", "input", "tap", str(x), str(y)], capture_output=True)
    time.sleep(0.3)
    subprocess.run([ADB, "shell", "input", "keycombination", "113", "29"], capture_output=True)
    time.sleep(0.25)
    subprocess.run([ADB, "shell", "input", "keyevent", "67"], capture_output=True)
    time.sleep(0.25)
    type_into(index, text)
