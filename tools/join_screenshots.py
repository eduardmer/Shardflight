"""Joins the four 540 x 960 quarters Paparazzi renders into 1080 x 1920 store screenshots."""
import re
import sys
from pathlib import Path

from PIL import Image

src, out = Path(sys.argv[1]), Path(sys.argv[2])
out.mkdir(parents=True, exist_ok=True)
groups = {}
for f in sorted(src.glob("*_q[0-3].png")):
    name = re.sub(r"^.*_((?:phone|tablet\d+)_\d_[a-z_]+)_q\d\.png$", r"\1", f.name)
    groups.setdefault(name, {})[int(f.stem[-1])] = f
for name, parts in sorted(groups.items()):
    tiles = [Image.open(parts[i]).convert("RGB") for i in range(4)]
    w, h = tiles[0].size
    full = Image.new("RGB", (w * 2, h * 2))
    for i, tile in enumerate(tiles):
        full.paste(tile, ((i % 2) * w, (i // 2) * h))
    full.save(out / f"shardflight-{name}.png")
    print(out / f"shardflight-{name}.png", full.size)
