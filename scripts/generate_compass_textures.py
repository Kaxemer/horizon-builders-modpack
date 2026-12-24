#!/usr/bin/env python3
"""
Generates 32 crisp 16x16 pixel-art textures (material_compass_00.png .. 31.png)
for the Prospector's Material Compass: an oxidized/polished copper compass bezel
with a dark slate face and a glowing amethyst-cyan needle rotating across 32 angles.
"""

import math
import struct
import zlib
from pathlib import Path

OUT_DIR = Path("/home/antigravity/horizon-builders-pack/assets-gen/textures/item")


def write_png(path: Path, width: int, height: int, rgba_rows: list[list[tuple[int, int, int, int]]]) -> None:
    def chunk(tag: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    raw = bytearray()
    for row in rgba_rows:
        raw.append(0)  # filter type 0
        for r, g, b, a in row:
            raw.extend((r, g, b, a))

    png = bytearray(b"\x89PNG\r\n\x1a\n")
    png.extend(chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)))
    png.extend(chunk(b"IDAT", zlib.compress(bytes(raw), 9)))
    png.extend(chunk(b"IEND", b""))
    path.write_bytes(bytes(png))


def render_frame(frame_idx: int) -> list[list[tuple[int, int, int, int]]]:
    # Frame 0 points straight down (south) in vanilla compass convention,
    # Frame 16 points straight up (north); angle progresses clockwise.
    # Vanilla compass_00 = South (down, +y), compass_08 = West (-x), compass_16 = North (-y), compass_24 = East (+x).
    angle = (frame_idx / 32.0) * 2.0 * math.pi
    dx = -math.sin(angle)
    dy = math.cos(angle)

    cx, cy = 7.5, 7.5
    grid = [[(0, 0, 0, 0) for _ in range(16)] for _ in range(16)]

    # Color palette (Copper + Amethyst + Dark Slate)
    OUTLINE = (58, 30, 20, 255)
    COPPER_DARK = (138, 71, 46, 255)
    COPPER_MID = (196, 111, 74, 255)
    COPPER_LIGHT = (232, 152, 110, 255)
    OXIDE = (82, 168, 140, 255)
    FACE_DARK = (26, 28, 38, 255)
    FACE_MID = (38, 42, 56, 255)
    FACE_RIM = (54, 58, 76, 255)
    NEEDLE_TIP = (224, 154, 255, 255)
    NEEDLE_MID = (176, 92, 240, 255)
    NEEDLE_TAIL = (108, 116, 138, 255)
    HUB = (242, 214, 146, 255)

    # 1. Draw compass body (elliptical Minecraft compass shape, slightly wider than tall)
    for y in range(16):
        for x in range(16):
            nx = (x - cx) / 6.3
            ny = (y - cy) / 5.7
            dist = math.hypot(nx, ny)
            if dist <= 1.05:
                if dist > 0.92:
                    grid[y][x] = OUTLINE
                elif dist > 0.72:
                    # Bezel with top-left highlight and bottom-right shadow
                    shade = (x - cx) + (y - cy)
                    if shade < -3.0:
                        grid[y][x] = COPPER_LIGHT
                    elif shade > 3.5:
                        grid[y][x] = COPPER_DARK
                    else:
                        grid[y][x] = COPPER_MID
                elif dist > 0.62:
                    grid[y][x] = FACE_RIM
                else:
                    grid[y][x] = FACE_MID if ((x + y) % 2 == 0 and dist < 0.45) else FACE_DARK

    # Top ring loop (classic compass handle)
    for (x, y, col) in [
        (7, 1, OUTLINE), (8, 1, OUTLINE),
        (6, 2, OUTLINE), (7, 2, COPPER_LIGHT), (8, 2, COPPER_MID), (9, 2, OUTLINE),
    ]:
        grid[y][x] = col

    # Subtle oxidized copper cardinal gems on the bezel (N/S/E/W accents)
    for (x, y) in [(7, 3), (8, 12), (2, 7), (13, 8)]:
        grid[y][x] = OXIDE

    # 2. Draw rotating amethyst needle
    # Back tail (short, muted slate)
    for step in (1.0, 1.8):
        px = int(round(cx - dx * step))
        py = int(round(cy - dy * step))
        if 0 <= px < 16 and 0 <= py < 16:
            grid[py][px] = NEEDLE_TAIL

    # Forward needle (glowing amethyst)
    for step in (1.0, 1.8, 2.6, 3.3, 3.9):
        px = int(round(cx + dx * step))
        py = int(round(cy + dy * step))
        if 0 <= px < 16 and 0 <= py < 16:
            grid[py][px] = NEEDLE_TIP if step >= 3.0 else NEEDLE_MID

    # Center pin
    grid[7][7] = HUB
    grid[7][8] = COPPER_LIGHT
    grid[8][7] = COPPER_MID

    return grid


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    for i in range(32):
        rows = render_frame(i)
        write_png(OUT_DIR / f"material_compass_{i:02d}.png", 16, 16, rows)
    print(f"Generated 32 compass textures in {OUT_DIR}")


if __name__ == "__main__":
    main()
