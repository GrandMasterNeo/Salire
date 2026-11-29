"""Derive the Android density variants from the approved transparent PNG using Pillow."""
from pathlib import Path

from PIL import Image

root = Path(__file__).resolve().parent.parent
res = root / "standalone/gauguin-app/src/main/res"
master = Image.open(root / "assets/source/salire-icon-master.png")
if master.size != (1254, 1254) or master.mode != "RGBA":
    raise ValueError("Expected the approved 1254px transparent icon master")

# Remove the transparent perimeter with a square crop. Keep clearance beyond
# the luminous frame and preserve its anti-aliased pixels and aspect ratio.
artwork = master.crop((157, 157, 1097, 1097))
for density, scale in {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}.items():
    for resource, filename, size in (
        ("drawable", "salire_artwork.png", 64),
        ("mipmap", "salire_launcher.png", 48),
    ):
        directory = res / f"{resource}-{density}"
        directory.mkdir(exist_ok=True)
        side = int(size * scale)
        artwork.resize((side, side), Image.Resampling.LANCZOS).save(directory / filename, optimize=True)
