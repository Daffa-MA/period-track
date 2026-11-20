import re, subprocess, sys, os

ADB = r"C:\Users\kazuu\AppData\Local\Android\Sdk\platform-tools\adb.exe"
LOCAL = os.path.join(os.path.dirname(os.path.abspath(__file__)), "dump.xml")

def dump():
    subprocess.run([ADB, "shell", "uiautomator", "dump", "/sdcard/u.xml"],
                   capture_output=True)
    out = subprocess.run([ADB, "shell", "cat", "/sdcard/u.xml"],
                         capture_output=True)
    open(LOCAL, "wb").write(out.stdout)
    return out.stdout.decode("utf-8", "ignore")

def nodes(xml):
    for m in re.finditer(r"<node[^>]*>", xml):
        s = m.group(0)
        t = re.search(r'text="([^"]*)"', s)
        d = re.search(r'content-desc="([^"]*)"', s)
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', s)
        c = 'clickable="true"' in s
        if b:
            x0, y0, x1, y1 = map(int, b.groups())
            yield (t.group(1) if t else ""), (d.group(1) if d else ""), x0, y0, x1, y1, c

def find(xml, needle, clickable_only=False):
    best = None
    for text, desc, x0, y0, x1, y1, c in nodes(xml):
        if clickable_only and not c:
            continue
        if needle.lower() == text.lower() or needle.lower() == desc.lower():
            return x0, y0, x1, y1
        if needle.lower() in text.lower() and best is None:
            best = (x0, y0, x1, y1)
    return best

if __name__ == "__main__":
    cmd = sys.argv[1]
    xml = dump()
    if cmd == "find":
        box = find(xml, sys.argv[2], clickable_only=(len(sys.argv) > 3))
        if not box:
            print("NOT_FOUND")
            sys.exit(1)
        print((box[0] + box[2]) // 2, (box[1] + box[3]) // 2)
    elif cmd == "texts":
        n = int(sys.argv[2]) if len(sys.argv) > 2 else 5
        vals = [t for t, d, *_ in nodes(xml) if t.strip()]
        print(" | ".join(vals[:n]))
    elif cmd == "count":
        print(len([1 for t, d, *_ in nodes(xml) if t.strip()]))
