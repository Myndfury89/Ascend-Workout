#!/usr/bin/env python3
"""Export the 20 trial boss portraits from Matt's source SVGs.

The source SVGs are not modified and are not copied into the APK. Each density
is rendered from the SVG layers, then cleaned:

* drop rim/light fragments that sit on or just inside the outer silhouette
  contour, and tiny specks that sit in that same outer zone
* keep interior highlights such as eyes, teeth, the Thousand Hands mark, and
  interior edge light, including small traced fragments
* zero RGB on fully transparent pixels so WebP export cannot leave a fringe
* darken any near-white pixel that still touches transparency after rasterizing

The hero portrait is 300 dp, so the density buckets are 300 / 450 / 600 / 900 /
1200 px. Each bucket is rendered from the SVG at that size.

Requires rsvg-convert, cwebp, Pillow, and numpy.
"""

from __future__ import annotations

import argparse
import subprocess
import tempfile
import xml.etree.ElementTree as ET
from collections import deque
from pathlib import Path

import numpy as np
from PIL import Image

# 300 dp hero portrait buckets.
DENSITIES = (
    ("mdpi", 300),
    ("hdpi", 450),
    ("xhdpi", 600),
    ("xxhdpi", 900),
    ("xxxhdpi", 1200),
)

# Cleanup parameters, measured at 512 px and scaled to the bucket being written.
OUTER_BAND_AT_512 = 3
SPECK_ZONE_AT_512 = 8
MIN_COMPONENT_AREA_AT_512 = 10
ALPHA_MIN = 16

TRIALS = (
    ("boss_zombie", "Zombie.svg"),
    ("boss_shadow_king", "Shadow-King.svg"),
    ("boss_headless_reaper", "Headless-Reaper.svg"),
    ("boss_golem", "Golem.svg"),
    ("boss_gargoyle", "Gargoyle.svg"),
    ("boss_mimic", "Mimic.svg"),
    ("boss_banshee", "Banshee.svg"),
    ("boss_cursed_knight", "Cursed-Knight.svg"),
    ("boss_giant_centipede", "Giant-Centipede.svg"),
    ("boss_dark_mage", "Dark-Mage.svg"),
    ("boss_death_incarnate", "Death-Incarnate.svg"),
    ("boss_many_handed_god", "Many-Handed-God.svg"),
    ("boss_slime_king", "Slime-King.svg"),
    ("boss_lich_king", "Lich-King.svg"),
    ("boss_oculus", "Oculus.svg"),
    ("boss_living_colossus", "Living-Colossus.svg"),
    ("boss_cosmic_horror", "Cosmic-Horror.svg"),
    ("boss_god_of_time", "God-of-Time.svg"),
    ("boss_celestial_judge", "Celestial-Judge.svg"),
    ("boss_fallen_angel", "Fallen-Angel.svg"),
)


def local_name(tag: str) -> str:
    return tag.split("}", 1)[-1]


def extract_layer_svg(source: Path, layer: str, dest: Path) -> None:
    tree = ET.parse(source)
    root = tree.getroot()
    keep = None
    for child in list(root):
        if child.attrib.get("id") == layer:
            keep = child
        if local_name(child.tag) != "title":
            root.remove(child)
    if keep is None:
        raise SystemExit(f"{source.name} is missing layer '{layer}'")
    root.append(keep)
    tree.write(dest, encoding="utf-8", xml_declaration=True)


def render_svg(svg: Path, size: int, png: Path) -> None:
    subprocess.check_call(
        ["rsvg-convert", "-w", str(size), "-h", str(size), "-f", "png", "-o", str(png), str(svg)]
    )


def load_rgba(png: Path) -> np.ndarray:
    return np.array(Image.open(png).convert("RGBA"))


def silhouette_mask(rgba: np.ndarray) -> np.ndarray:
    return rgba[:, :, 3] >= ALPHA_MIN


def exterior_mask(silhouette: np.ndarray) -> np.ndarray:
    height, width = silhouette.shape
    exterior = np.zeros_like(silhouette, dtype=bool)
    queue: deque[tuple[int, int]] = deque()
    for x in range(width):
        for y in (0, height - 1):
            if not silhouette[y, x] and not exterior[y, x]:
                exterior[y, x] = True
                queue.append((y, x))
    for y in range(height):
        for x in (0, width - 1):
            if not silhouette[y, x] and not exterior[y, x]:
                exterior[y, x] = True
                queue.append((y, x))
    while queue:
        y, x = queue.popleft()
        for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            ny, nx = y + dy, x + dx
            if 0 <= ny < height and 0 <= nx < width and not silhouette[ny, nx] and not exterior[ny, nx]:
                exterior[ny, nx] = True
                queue.append((ny, nx))
    return exterior


def distance_from_outer_contour(silhouette: np.ndarray, exterior: np.ndarray) -> np.ndarray:
    height, width = silhouette.shape
    distance = np.full((height, width), 9999, dtype=np.int32)
    queue: deque[tuple[int, int]] = deque()
    for y in range(height):
        for x in range(width):
            if not silhouette[y, x]:
                continue
            touches_exterior = False
            for dy in (-1, 0, 1):
                for dx in (-1, 0, 1):
                    if dy == 0 and dx == 0:
                        continue
                    ny, nx = y + dy, x + dx
                    if ny < 0 or nx < 0 or ny >= height or nx >= width or exterior[ny, nx]:
                        touches_exterior = True
                        break
                if touches_exterior:
                    break
            if touches_exterior:
                distance[y, x] = 0
                queue.append((y, x))
    while queue:
        y, x = queue.popleft()
        step = distance[y, x]
        for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            ny, nx = y + dy, x + dx
            if 0 <= ny < height and 0 <= nx < width and silhouette[ny, nx] and distance[ny, nx] > step + 1:
                distance[ny, nx] = step + 1
                queue.append((ny, nx))
    return distance


def drop_outer_specks(mask: np.ndarray, distance: np.ndarray, min_area: int, speck_zone: int) -> np.ndarray:
    """Drop tiny components that sit near the outer contour. Keep interior fragments."""
    height, width = mask.shape
    seen = np.zeros_like(mask, dtype=bool)
    keep = np.zeros_like(mask, dtype=bool)
    for y in range(height):
        for x in range(width):
            if not mask[y, x] or seen[y, x]:
                continue
            queue: deque[tuple[int, int]] = deque([(y, x)])
            seen[y, x] = True
            cells = [(y, x)]
            nearest = int(distance[y, x])
            while queue:
                cy, cx = queue.popleft()
                nearest = min(nearest, int(distance[cy, cx]))
                for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    ny, nx = cy + dy, cx + dx
                    if 0 <= ny < height and 0 <= nx < width and mask[ny, nx] and not seen[ny, nx]:
                        seen[ny, nx] = True
                        queue.append((ny, nx))
                        cells.append((ny, nx))
            if len(cells) >= min_area or nearest > speck_zone:
                for cy, cx in cells:
                    keep[cy, cx] = True
    return keep


def scaled_band(size: int) -> int:
    return max(1, round(OUTER_BAND_AT_512 * size / 512))


def scaled_speck_zone(size: int) -> int:
    return max(2, round(SPECK_ZONE_AT_512 * size / 512))


def scaled_min_area(size: int) -> int:
    return max(2, round(MIN_COMPONENT_AREA_AT_512 * (size / 512) ** 2))


def scrub_edge_fringe(image: Image.Image) -> Image.Image:
    """Darken near-white pixels that touch transparency, and clear empty RGB."""
    arr = np.array(image.convert("RGBA"))
    height, width = arr.shape[:2]
    alpha = arr[:, :, 3].copy()
    for y in range(height):
        for x in range(width):
            if alpha[y, x] == 0:
                arr[y, x] = 0
                continue
            red, green, blue, opacity = (int(v) for v in arr[y, x])
            if red <= 180 or green <= 180 or blue <= 180:
                continue
            touches_exterior = False
            for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                ny, nx = y + dy, x + dx
                if ny < 0 or nx < 0 or ny >= height or nx >= width or alpha[ny, nx] == 0:
                    touches_exterior = True
                    break
            if touches_exterior:
                arr[y, x] = (18, 18, 18, opacity)
    return Image.fromarray(arr, "RGBA")


def clean_portrait(source: Path, size: int) -> Image.Image:
    with tempfile.TemporaryDirectory() as tmp_name:
        tmp = Path(tmp_name)
        layers: dict[str, np.ndarray] = {}
        for layer in ("silhouette", "rim", "light"):
            svg = tmp / f"{layer}.svg"
            png = tmp / f"{layer}.png"
            extract_layer_svg(source, layer, svg)
            render_svg(svg, size, png)
            layers[layer] = load_rgba(png)

    silhouette = silhouette_mask(layers["silhouette"])
    exterior = exterior_mask(silhouette)
    distance = distance_from_outer_contour(silhouette, exterior)
    band = scaled_band(size)
    speck_zone = scaled_speck_zone(size)
    min_area = scaled_min_area(size)

    out = np.zeros_like(layers["silhouette"])
    out[silhouette] = layers["silhouette"][silhouette]
    for layer in ("rim", "light"):
        rgba = layers[layer]
        mask = (rgba[:, :, 3] >= ALPHA_MIN) & silhouette & (distance > band)
        mask = drop_outer_specks(mask, distance, min_area, speck_zone)
        out[mask] = rgba[mask]
    out[out[:, :, 3] == 0] = 0
    return scrub_edge_fringe(Image.fromarray(out, "RGBA"))


def write_webp(image: Image.Image, dest: Path) -> None:
    dest.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp_name:
        png = Path(tmp_name) / "portrait.png"
        image.save(png)
        subprocess.check_call(["cwebp", "-quiet", "-lossless", "-exact", str(png), "-o", str(dest)])


def export_all(svg_dir: Path, res_dir: Path) -> None:
    for resource, svg_name in TRIALS:
        source = svg_dir / svg_name
        if not source.is_file():
            raise SystemExit(f"missing source SVG: {source}")
        for density, size in DENSITIES:
            image = clean_portrait(source, size)
            write_webp(image, res_dir / f"drawable-{density}" / f"{resource}.webp")
            print(f"wrote {density}/{resource}.webp", flush=True)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--svg-dir", type=Path, required=True, help="Folder of source SVGs")
    parser.add_argument(
        "--res-dir",
        type=Path,
        default=Path("app/src/main/res"),
        help="Android res directory that receives the density WebPs",
    )
    args = parser.parse_args()
    export_all(args.svg_dir, args.res_dir)


if __name__ == "__main__":
    main()
