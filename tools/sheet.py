"""Puts many screen pictures on one sheet, to look at them together: .venv/bin/python tools/sheet.py out.png a.png b.png …"""
import sys
from PIL import Image, ImageDraw
out, files = sys.argv[1], sys.argv[2:]
W = 330
def read(f):
    try:
        return Image.open(f).convert("RGB")
    except Exception as e:  # missing, or being written by another build just now
        print("left out", f, e)
got = [(f, i) for f in files if (i := read(f))]
files, ims = [f for f, _ in got], [i for _, i in got]
if not ims: sys.exit("No picture could be read")
ims = [i.resize((W, i.height * W // i.width)) for i in ims]
cols = min(6, len(ims)); rows = -(-len(ims) // cols); H = max(i.height for i in ims) + 22
sheet = Image.new("RGB", (cols * (W + 8), rows * H), "#888")
for k, (i, f) in enumerate(zip(ims, files)):
    x, y = k % cols * (W + 8), k // cols * H
    sheet.paste(i, (x, y + 20)); ImageDraw.Draw(sheet).text((x + 4, y + 4), f.rsplit("/", 1)[-1], fill="white")
sheet.save(out)
