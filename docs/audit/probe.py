import shutil, subprocess, sys, os
from PIL import Image

ADB = r"C:\Users\kazuu\AppData\Local\Android\Sdk\platform-tools\adb.exe"
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import tap

PNG = os.path.join(HERE, "probe.png")


def shot():
    subprocess.run([ADB, "shell", "screencap", "-p", "/sdcard/p.png"], capture_output=True)
    subprocess.run([ADB, "pull", "/sdcard/p.png", PNG], capture_output=True)
    return Image.open(PNG).convert("RGB")


def bg_of(img, box, inset=6):
    """Most common colour inside a box, ignoring the middle band (text/icon)."""
    x0, y0, x1, y1 = box
    pts = []
    for x in range(x0 + inset, x1 - inset, 3):
        pts.append(img.getpixel((x, y0 + inset)))
        pts.append(img.getpixel((x, y1 - inset)))
    best = max(set(pts), key=pts.count)
    return best


def hexc(c):
    return "#%02X%02X%02X" % c


if __name__ == "__main__":
    xml = tap.dump()
    img = shot()
    for name in sys.argv[1:]:
        box = tap.find(xml, name)
        if not box:
            print(f"{name}: NOT_FOUND")
            continue
        print(f"{name}: bg={hexc(bg_of(img, box))} box={box}")
