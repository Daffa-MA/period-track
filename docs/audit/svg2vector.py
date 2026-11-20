"""Convert Iconoir SVGs (24x24, stroke based) to Android vector drawables."""
import os
import re
import sys
import xml.etree.ElementTree as ET

SRC = "docs/audit/iconoir-src"
OUT = r"D:/period/app/src/main/res/drawable"

HEADER = """<?xml version="1.0" encoding="utf-8"?>
<!-- Iconoir (MIT). Generated from iconoir@7.7.0/icons/regular/{name}.svg -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
"""


def num(v, default=0.0):
    try:
        return float(v)
    except (TypeError, ValueError):
        return default


def circle_to_path(cx, cy, r):
    return (f"M{cx - r},{cy}a{r},{r} 0 1,0 {2 * r},0"
            f"a{r},{r} 0 1,0 {-2 * r},0Z")


def ellipse_to_path(cx, cy, rx, ry):
    return (f"M{cx - rx},{cy}a{rx},{ry} 0 1,0 {2 * rx},0"
            f"a{rx},{ry} 0 1,0 {-2 * rx},0Z")


def rect_to_path(x, y, w, h, rx):
    if rx <= 0:
        return f"M{x},{y}h{w}v{h}h{-w}Z"
    return (f"M{x + rx},{y}H{x + w - rx}A{rx},{rx} 0 0 1 {x + w},{y + rx}"
            f"V{y + h - rx}A{rx},{rx} 0 0 1 {x + w - rx},{y + h}H{x + rx}"
            f"A{rx},{rx} 0 0 1 {x},{y + h - rx}V{y + rx}"
            f"A{rx},{rx} 0 0 1 {x + rx},{y}Z")


def convert(svg_path, name):
    tree = ET.parse(svg_path)
    root = tree.getroot()
    paths = []
    for el in root.iter():
        tag = el.tag.split("}")[-1]
        a = el.attrib
        if tag == "path" and a.get("d"):
            paths.append(a["d"])
        elif tag == "circle":
            paths.append(circle_to_path(num(a.get("cx")), num(a.get("cy")), num(a.get("r"))))
        elif tag == "ellipse":
            paths.append(ellipse_to_path(num(a.get("cx")), num(a.get("cy")),
                                         num(a.get("rx")), num(a.get("ry"))))
        elif tag == "line":
            paths.append(f"M{a['x1']},{a['y1']}L{a['x2']},{a['y2']}")
        elif tag in ("polyline", "polygon"):
            pts = [p for p in re.split(r"[\s,]+", a["points"].strip()) if p]
            d = "M" + " L".join(f"{pts[i]},{pts[i + 1]}" for i in range(0, len(pts), 2))
            paths.append(d + ("Z" if tag == "polygon" else ""))
        elif tag == "rect":
            paths.append(rect_to_path(num(a.get("x")), num(a.get("y")),
                                      num(a.get("width")), num(a.get("height")),
                                      num(a.get("rx"))))
    if not paths:
        raise SystemExit(f"no geometry in {svg_path}")

    body = ""
    for d in paths:
        d = d.replace('"', "")
        body += (f'    <path\n        android:pathData="{d}"\n'
                 '        android:strokeColor="#FF000000"\n'
                 '        android:strokeWidth="1.5"\n'
                 '        android:strokeLineCap="round"\n'
                 '        android:strokeLineJoin="round"\n'
                 '        android:fillColor="@android:color/transparent" />\n')
    xml = HEADER.format(name=name) + body + "</vector>\n"
    out = os.path.join(OUT, f"ic_{name.replace('-', '_')}.xml")
    open(out, "w", encoding="utf-8").write(xml)
    return out


if __name__ == "__main__":
    names = sys.argv[1:] or [f[:-4] for f in os.listdir(SRC) if f.endswith(".svg")]
    for n in names:
        print("wrote", convert(os.path.join(SRC, n + ".svg"), n))
