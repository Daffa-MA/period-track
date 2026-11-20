"""Tap helper for auth fields: reads the current uiautomator dump and taps the Nth EditText."""
import re
import subprocess
import sys
import time

sys.path.insert(0, 'docs/audit')
from drive import ADB, dump_xml  # noqa: E402


def edit_texts():
    xml = dump_xml()
    out = []
    for m in re.finditer(r'<node[^>]*class="android.widget.EditText"[^>]*>', xml):
        tag = m.group(0)
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
        if b:
            x0, y0, x1, y1 = map(int, b.groups())
            out.append((x0, y0, x1, y1))
    return out


def tap_field(index, text=None):
    fields = edit_texts()
    if index >= len(fields):
        raise SystemExit('field %d missing, have %d' % (index, len(fields)))
    x0, y0, x1, y1 = fields[index]
    subprocess.run([ADB, 'shell', 'input', 'tap', str((x0 + x1) // 2), str((y0 + y1) // 2)],
                   capture_output=True)
    time.sleep(0.5)
    if text is not None:
        subprocess.run([ADB, 'shell', 'input', 'text', text.replace(' ', '%s')],
                       capture_output=True)
        time.sleep(0.4)


if __name__ == '__main__':
    print(edit_texts())
