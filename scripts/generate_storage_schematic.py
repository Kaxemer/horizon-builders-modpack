#!/usr/bin/env python3
"""
Generates the Twilight Town Grand Storage Vault (.nbt Vanilla Structure schematic)
for Minecraft 26.3 (DataVersion 5023), natively loadable by Simple Schematics.

Footprint: 15 (X) x 10 (Y) x 13 (Z)
Theme: Kingdom Hearts Twilight Town sunset palette (smooth sandstone, bricks,
       stone bricks, stripped oak timber, orange/yellow terracotta, warm lanterns).
Storage Layout (100% vanilla blocks — zero 'needs a rule' warnings in Simple Schematics):
  - West Wall (x=1): 25 Barrels + 1 Chiseled Sandstone Controller Pedestal
                     (swap 1-by-1 for Storage Drawers + Drawer Controller)
  - East Wall (x=13): 12 Stacked Double Chests (24 Chests) + 1 Controller Pedestal
                      (upgrade in-place with Sophisticated Storage Tier Upgrades
                       + Sophisticated Storage Controller)
  - North Wall (z=1): Smelting bay (Blast Furnace, Furnace, Smoker + 6 Barrels),
                      Central Crafting / Future AE2 Niche (Crafting Table,
                      Smithing Table, Stonecutter, Anvil, Ender Chest, Grindstone),
                      and Right Utility Bay (9 Barrels)
  - Center Island (x=6..8, z=6..7): Quick-drop Barrels + Crafting Table counter
"""

from __future__ import annotations

import gzip
import io
import shutil
import struct
from collections import Counter
from pathlib import Path
from typing import Any

MC_26_3_DATA_VERSION = 5023

SIZE_X = 15  # 0..14 (West=0, East=14, Center=7)
SIZE_Y = 10  # 0..9  (Floor=0, Roof crown=9)
SIZE_Z = 13  # 0..12 (North rear=0, South entrance=12)

# --- Minimal, spec-exact Minecraft NBT Writer & Reader (Big-Endian) ---
TAG_END = 0
TAG_BYTE = 1
TAG_SHORT = 2
TAG_INT = 3
TAG_LONG = 4
TAG_FLOAT = 5
TAG_DOUBLE = 6
TAG_BYTE_ARRAY = 7
TAG_STRING = 8
TAG_LIST = 9
TAG_COMPOUND = 10
TAG_INT_ARRAY = 11
TAG_LONG_ARRAY = 12


def _write_str(buf: io.BytesIO, s: str) -> None:
    b = s.encode("utf-8")
    buf.write(struct.pack(">H", len(b)))
    buf.write(b)


def _write_tag_payload(buf: io.BytesIO, tag_type: int, value: Any) -> None:
    if tag_type == TAG_BYTE:
        buf.write(struct.pack(">b", value))
    elif tag_type == TAG_SHORT:
        buf.write(struct.pack(">h", value))
    elif tag_type == TAG_INT:
        buf.write(struct.pack(">i", value))
    elif tag_type == TAG_LONG:
        buf.write(struct.pack(">q", value))
    elif tag_type == TAG_FLOAT:
        buf.write(struct.pack(">f", value))
    elif tag_type == TAG_DOUBLE:
        buf.write(struct.pack(">d", value))
    elif tag_type == TAG_STRING:
        _write_str(buf, value)
    elif tag_type == TAG_LIST:
        elem_type, items = value
        buf.write(struct.pack(">Bi", elem_type, len(items)))
        for item in items:
            _write_tag_payload(buf, elem_type, item)
    elif tag_type == TAG_COMPOUND:
        for k, (t, v) in value.items():
            buf.write(struct.pack(">B", t))
            _write_str(buf, k)
            _write_tag_payload(buf, t, v)
        buf.write(struct.pack(">B", TAG_END))
    else:
        raise ValueError(f"Unsupported NBT tag type: {tag_type}")


def encode_nbt_compound(root_name: str, compound: dict[str, tuple[int, Any]]) -> bytes:
    buf = io.BytesIO()
    buf.write(struct.pack(">B", TAG_COMPOUND))
    _write_str(buf, root_name)
    _write_tag_payload(buf, TAG_COMPOUND, compound)
    return buf.getvalue()


def _read_str(buf: io.BytesIO) -> str:
    (n,) = struct.unpack(">H", buf.read(2))
    return buf.read(n).decode("utf-8")


def _read_tag_payload(buf: io.BytesIO, tag_type: int) -> Any:
    if tag_type == TAG_BYTE:
        return struct.unpack(">b", buf.read(1))[0]
    if tag_type == TAG_SHORT:
        return struct.unpack(">h", buf.read(2))[0]
    if tag_type == TAG_INT:
        return struct.unpack(">i", buf.read(4))[0]
    if tag_type == TAG_LONG:
        return struct.unpack(">q", buf.read(8))[0]
    if tag_type == TAG_FLOAT:
        return struct.unpack(">f", buf.read(4))[0]
    if tag_type == TAG_DOUBLE:
        return struct.unpack(">d", buf.read(8))[0]
    if tag_type == TAG_STRING:
        return _read_str(buf)
    if tag_type == TAG_LIST:
        elem_type, length = struct.unpack(">Bi", buf.read(5))
        return [_read_tag_payload(buf, elem_type) for _ in range(length)]
    if tag_type == TAG_COMPOUND:
        out: dict[str, Any] = {}
        while True:
            (t,) = struct.unpack(">B", buf.read(1))
            if t == TAG_END:
                break
            name = _read_str(buf)
            out[name] = _read_tag_payload(buf, t)
        return out
    raise ValueError(f"Unsupported NBT tag type during decode: {tag_type}")


def decode_nbt_gzip(raw_gz: bytes) -> tuple[str, dict[str, Any]]:
    data = gzip.decompress(raw_gz)
    buf = io.BytesIO(data)
    (t,) = struct.unpack(">B", buf.read(1))
    assert t == TAG_COMPOUND, f"Root tag must be Compound, got {t}"
    root_name = _read_str(buf)
    compound = _read_tag_payload(buf, TAG_COMPOUND)
    assert buf.tell() == len(data), f"Trailing bytes after root compound: {len(data) - buf.tell()}"
    return root_name, compound


# --- Structure Builder ---
BlockSpec = tuple[str, tuple[tuple[str, str], ...]]


def blk(name: str, **props: str) -> BlockSpec:
    if not name.startswith("minecraft:"):
        name = f"minecraft:{name}"
    return (name, tuple(sorted(props.items())))


def build_storage_vault() -> dict[tuple[int, int, int], BlockSpec]:
    grid: dict[tuple[int, int, int], BlockSpec] = {}

    def put(x: int, y: int, z: int, spec: BlockSpec) -> None:
        assert 0 <= x < SIZE_X and 0 <= y < SIZE_Y and 0 <= z < SIZE_Z, (x, y, z)
        grid[(x, y, z)] = spec

    def fill(x0: int, y0: int, z0: int, x1: int, y1: int, z1: int, spec: BlockSpec) -> None:
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    put(x, y, z, spec)

    def clear(x: int, y: int, z: int) -> None:
        grid.pop((x, y, z), None)

    # ------------------------------------------------------------------
    # 1. FLOOR (y = 0) — Twilight Town warm sandstone, stone brick rim & runner
    # ------------------------------------------------------------------
    for x in range(SIZE_X):
        for z in range(SIZE_Z):
            on_rim = x in (0, SIZE_X - 1) or z in (0, SIZE_Z - 1)
            if on_rim:
                mat = blk("cracked_stone_bricks") if (x + z) % 5 == 0 else blk("stone_bricks")
            elif x in (6, 7, 8) and z >= 2:
                # Central entry runner from South archway to Rear Crafting/AE2 niche
                if x == 7 and z % 2 == 0:
                    mat = blk("chiseled_sandstone")
                elif x == 7:
                    mat = blk("smooth_sandstone")
                else:
                    mat = blk("bricks")
            elif z in (6,) and 2 <= x <= 12:
                # Cross aisle runner connecting West Drawer Controller <-> Center <-> East Storage Controller
                mat = blk("chiseled_sandstone") if x % 2 == 1 else blk("smooth_sandstone")
            elif (x + z) % 2 == 0:
                mat = blk("smooth_sandstone")
            else:
                mat = blk("sandstone")
            put(x, 0, z, mat)

    # Flush warm under-floor lighting under entrance & cross-aisles (covered by warm carpet!)
    for lx, lz in [(4, 4), (10, 4), (4, 9), (10, 9), (7, 10)]:
        put(lx, 0, lz, blk("glowstone"))
        put(lx, 1, lz, blk("orange_carpet") if lx != 7 else blk("yellow_carpet"))

    # ------------------------------------------------------------------
    # 2. EXTERIOR WALLS (y = 1..4) — Twilight Town sandstone + brick pilasters
    # ------------------------------------------------------------------
    for y in range(1, 5):
        # West (x=0) and East (x=14) exterior walls
        for z in range(SIZE_Z):
            for x in (0, SIZE_X - 1):
                if z in (0, 4, 8, 12):
                    mat = blk("chiseled_sandstone") if y == 4 else blk("bricks")
                elif y == 4 and z in (2, 3, 6, 9, 10):
                    # High clerestory stained-glass windows (leaves y=1..3 solid for storage!)
                    mat = blk("orange_stained_glass_pane") if z == 6 else blk("yellow_stained_glass_pane")
                elif y == 1:
                    mat = blk("stone_bricks")
                else:
                    mat = blk("smooth_sandstone") if (z + y) % 2 == 0 else blk("sandstone")
                put(x, y, z, mat)

        # North (z=0) and South (z=12) exterior walls
        for x in range(1, SIZE_X - 1):
            for z in (0, SIZE_Z - 1):
                if x in (5, 9):
                    mat = blk("chiseled_sandstone") if y == 4 else blk("bricks")
                elif z == 0 and y == 4 and x in (2, 3, 6, 7, 8, 11, 12):
                    mat = blk("orange_stained_glass_pane") if x == 7 else blk("yellow_stained_glass_pane")
                elif z == 12 and y in (2, 3) and x in (2, 3, 11, 12):
                    # Warm front façade windows flanking the grand archway
                    mat = blk("yellow_stained_glass_pane") if (x + y) % 2 == 0 else blk("orange_stained_glass_pane")
                elif y == 1:
                    mat = blk("stone_bricks")
                else:
                    mat = blk("smooth_sandstone") if (x + y) % 2 == 0 else blk("sandstone")
                put(x, y, z, mat)

    # Grand South Archway Entrance (z = 12, x = 6..8, y = 1..3 open)
    for x in (6, 7, 8):
        for y in (1, 2, 3):
            clear(x, y, 12)
    # Stripped oak lintel & carved arch trim over the South entrance
    for x in (5, 6, 7, 8, 9):
        put(x, 4, 12, blk("stripped_oak_log", axis="x"))
    put(6, 3, 12, blk("brick_stairs", facing="west", half="top", shape="straight", waterlogged="false"))
    put(8, 3, 12, blk("brick_stairs", facing="east", half="top", shape="straight", waterlogged="false"))
    # Hanging archway lantern + flanking exterior entry lanterns
    put(7, 3, 12, blk("lantern", hanging="true", waterlogged="false"))
    put(5, 3, 12, blk("chiseled_sandstone"))
    put(9, 3, 12, blk("chiseled_sandstone"))
    # Warm threshold step
    for x in (6, 7, 8):
        put(x, 0, 12, blk("smooth_sandstone"))

    # Interior oak corner trim columns (z = 1 & z = 11, x = 1 & x = 13)
    for cx in (1, 13):
        for cz in (1, 11):
            for y in range(1, 5):
                put(cx, y, cz, blk("stripped_oak_log", axis="y"))
    # North rear hero arch pillars (x = 5, 9, z = 1)
    for px in (5, 9):
        for y in range(1, 5):
            put(px, y, 1, blk("stripped_oak_log", axis="y"))
    # Arch beam over North Crafting/AE2 niche
    for x in (6, 7, 8):
        put(x, 4, 1, blk("stripped_oak_log", axis="x"))
    put(7, 4, 1, blk("shroomlight"))

    # ------------------------------------------------------------------
    # 3. PITCHED TWILIGHT ROOF (y = 5..9) — 100% waterproof vaulted timber + brick roof
    # ------------------------------------------------------------------
    # Gable walls at North (z=0) and South (z=12)
    for z in (0, SIZE_Z - 1):
        # y=5: x=1..13
        for x in range(1, 14):
            put(x, 5, z, blk("stripped_oak_log", axis="x") if x in (1, 5, 9, 13) else blk("smooth_sandstone"))
        # y=6: x=2..12
        for x in range(2, 13):
            if x in (6, 7, 8):
                put(x, 6, z, blk("orange_stained_glass_pane") if x == 7 else blk("yellow_stained_glass_pane"))
            elif x in (5, 9):
                put(x, 6, z, blk("stripped_oak_log", axis="y"))
            else:
                put(x, 6, z, blk("smooth_sandstone") if x % 2 == 0 else blk("sandstone"))
        # y=7: x=3..11
        for x in range(3, 12):
            if x == 7:
                put(x, 7, z, blk("orange_stained_glass_pane"))
            elif x in (6, 8):
                put(x, 7, z, blk("yellow_stained_glass_pane"))
            elif x in (5, 9):
                put(x, 7, z, blk("stripped_oak_log", axis="y"))
            else:
                put(x, 7, z, blk("smooth_sandstone"))
        # y=8: x=4..10
        for x in range(4, 11):
            put(x, 8, z, blk("terracotta") if x in (4, 10) else blk("orange_terracotta"))

    # Sloped brick roof & timber vaulted ceiling across z = 0..12
    for z in range(SIZE_Z):
        # y = 5 eaves + inner spruce cove
        put(0, 5, z, blk("brick_stairs", facing="east", half="bottom", shape="straight", waterlogged="false"))
        put(14, 5, z, blk("brick_stairs", facing="west", half="bottom", shape="straight", waterlogged="false"))
        if 1 <= z <= 11:
            put(1, 5, z, blk("spruce_planks"))
            put(13, 5, z, blk("spruce_planks"))

        # y = 6 mid-lower slope
        put(1, 6, z, blk("brick_stairs", facing="east", half="bottom", shape="straight", waterlogged="false"))
        put(13, 6, z, blk("brick_stairs", facing="west", half="bottom", shape="straight", waterlogged="false"))
        if 1 <= z <= 11:
            put(2, 6, z, blk("spruce_planks"))
            put(12, 6, z, blk("spruce_planks"))

        # y = 7 mid-upper slope
        put(2, 7, z, blk("brick_stairs", facing="east", half="bottom", shape="straight", waterlogged="false"))
        put(12, 7, z, blk("brick_stairs", facing="west", half="bottom", shape="straight", waterlogged="false"))
        if 1 <= z <= 11:
            put(3, 7, z, blk("spruce_planks"))
            put(11, 7, z, blk("spruce_planks"))

        # y = 8 upper slope + vaulted ceiling cap
        put(3, 8, z, blk("brick_stairs", facing="east", half="bottom", shape="straight", waterlogged="false"))
        put(11, 8, z, blk("brick_stairs", facing="west", half="bottom", shape="straight", waterlogged="false"))
        if 1 <= z <= 11:
            for x in range(4, 11):
                if z in (4, 8):
                    put(x, 8, z, blk("stripped_oak_log", axis="x"))
                elif x == 7:
                    put(x, 8, z, blk("stripped_oak_log", axis="z"))
                else:
                    put(x, 8, z, blk("spruce_planks"))

        # y = 9 Twilight Town sunset terracotta crown ridge (mob-proof slabs + gold finials!)
        put(4, 9, z, blk("brick_slab", type="bottom", waterlogged="false"))
        put(10, 9, z, blk("brick_slab", type="bottom", waterlogged="false"))
        for x in (5, 6, 8, 9):
            put(x, 9, z, blk("smooth_sandstone_slab", type="bottom", waterlogged="false"))
        if z in (0, 12):
            put(7, 9, z, blk("gold_block"))
        elif z in (4, 8):
            put(7, 9, z, blk("lantern", hanging="false", waterlogged="false"))
        else:
            put(7, 9, z, blk("brick_slab", type="bottom", waterlogged="false"))

    # Warm oak rafters + hanging iron-chain chandeliers along the center hall
    for cz in (4, 8):
        for x in range(2, 13):
            put(x, 6, cz, blk("stripped_oak_log", axis="x"))
    for cz in (3, 6, 9):
        put(7, 7, cz, blk("iron_chain", axis="y", waterlogged="false"))
        put(7, 6, cz, blk("iron_chain", axis="y", waterlogged="false"))
        put(7, 5, cz, blk("lantern", hanging="true", waterlogged="false"))

    # ------------------------------------------------------------------
    # 4. WEST WALL (x = 1, z = 2..10, y = 1..3) — BULK STORAGE DRAWERS BAY
    #    25 Barrels (swap 1-by-1 for Storage Drawers) + Center Drawer Controller Pedestal!
    # ------------------------------------------------------------------
    for z in range(2, 11):
        for y in range(1, 4):
            if z == 6 and y == 1:
                # Replace this 1 chiseled sandstone block with your Drawer Controller!
                put(1, y, z, blk("chiseled_sandstone"))
            elif z == 6 and y == 2:
                put(1, y, z, blk("lantern", hanging="false", waterlogged="false"))
            else:
                put(1, y, z, blk("barrel", facing="east", open="false"))

    # ------------------------------------------------------------------
    # 5. EAST WALL (x = 13, z = 2..10, y = 1..3) — SOPHISTICATED STORAGE CHEST WALL
    #    12 Stacked Double Chests (24 Chests!) + Center Storage Controller Pedestal!
    #    Shift+Right-Click chests in-place with Sophisticated Storage Tier Upgrades!
    # ------------------------------------------------------------------
    # Verified MC 26.3 ChestBlock: facing=west -> z has type=right, z+1 has type=left
    for z_pair in (2, 4, 7, 9):
        for y in range(1, 4):
            put(13, y, z_pair, blk("chest", facing="west", type="right", waterlogged="false"))
            put(13, y, z_pair + 1, blk("chest", facing="west", type="left", waterlogged="false"))

    # Center Storage Controller Pedestal at (13, 1, 6) — touches both flanking double-chest banks!
    put(13, 1, 6, blk("chiseled_sandstone"))
    put(13, 2, 6, blk("lantern", hanging="false", waterlogged="false"))
    put(13, 3, 6, blk("barrel", facing="west", open="false"))

    # ------------------------------------------------------------------
    # 6. NORTH REAR WALL (z = 1, x = 2..12, y = 1..3) — SMELTING, CRAFTING & UTILITY
    # ------------------------------------------------------------------
    # Left Smelting Bay (x = 2..4)
    put(2, 1, 1, blk("blast_furnace", facing="south", lit="false"))
    put(3, 1, 1, blk("furnace", facing="south", lit="false"))
    put(4, 1, 1, blk("smoker", facing="south", lit="false"))
    for x in (2, 3, 4):
        for y in (2, 3):
            put(x, y, 1, blk("barrel", facing="south", open="false"))

    # Center Crafting & Future AE2 Terminal Niche (x = 6..8)
    put(6, 1, 1, blk("smithing_table"))
    put(7, 1, 1, blk("crafting_table"))
    put(8, 1, 1, blk("barrel", facing="south", open="false"))
    put(6, 2, 1, blk("anvil", facing="east"))
    put(7, 2, 1, blk("ender_chest", facing="south", waterlogged="false"))
    put(8, 2, 1, blk("stonecutter", facing="south"))
    # Hanging lantern directly beneath the shroomlight crown at (7, 4, 1)
    put(7, 3, 1, blk("lantern", hanging="true", waterlogged="false"))

    # Right Utility Storage Bay (x = 10..12)
    for x in (10, 11, 12):
        for y in (1, 2, 3):
            put(x, y, 1, blk("barrel", facing="south", open="false"))

    # ------------------------------------------------------------------
    # 7. CENTER SORTING & QUICK-DROP ISLAND (x = 6..8, z = 6..7)
    # ------------------------------------------------------------------
    put(6, 1, 6, blk("barrel", facing="up", open="false"))
    put(7, 1, 6, blk("crafting_table"))
    put(8, 1, 6, blk("barrel", facing="up", open="false"))
    for x in (6, 7, 8):
        put(x, 1, 7, blk("smooth_sandstone_slab", type="bottom", waterlogged="false"))

    # ------------------------------------------------------------------
    # 8. AUTO-CONNECT GLASS PANES TO ADJACENT SOLID/PANE BLOCKS
    # ------------------------------------------------------------------
    pane_names = {"minecraft:orange_stained_glass_pane", "minecraft:yellow_stained_glass_pane"}
    non_connecting = {
        "minecraft:lantern",
        "minecraft:iron_chain",
        "minecraft:orange_carpet",
        "minecraft:yellow_carpet",
        "minecraft:anvil",
        "minecraft:grindstone",
        "minecraft:stonecutter",
        "minecraft:chest",
        "minecraft:ender_chest",
    }

    def connects(nx: int, ny: int, nz: int) -> str:
        nb = grid.get((nx, ny, nz))
        if nb is None:
            return "false"
        nname = nb[0]
        if nname in non_connecting or nname.endswith("_slab") or nname.endswith("_stairs"):
            return "false"
        return "true"

    for (x, y, z), (name, _) in list(grid.items()):
        if name in pane_names:
            grid[(x, y, z)] = blk(
                name,
                east=connects(x + 1, y, z),
                north=connects(x, y, z - 1),
                south=connects(x, y, z + 1),
                west=connects(x - 1, y, z),
                waterlogged="false",
            )

    return grid


def build_underground_vault() -> tuple[tuple[int, int, int], dict[tuple[int, int, int], BlockSpec]]:
    """
    Underground Twilight Town Grand Storage Vault (15x8x17).
    Designed so y=6 sits FLUSH with Twilight Town's plaza floor (origin.Y):
      - y=0..5 (z=0..12): Underground 15x6x13 vault (y=0 = origin.Y - 6, 100% inside Sanctuary Ward!)
      - y=6..7 (z=12..16, x=5..9 ONLY): Compact 5x5 Twilight Town stairway railing & lantern bollards;
        all other blocks at y=6..7 are omitted so Twilight Town's plaza above the vault is untouched!
      - Interior room spaces include explicit minecraft:air so Creative paste carves cleanly.
    """
    sx, sy, sz = 15, 8, 17
    grid: dict[tuple[int, int, int], BlockSpec] = {}

    def put(x: int, y: int, z: int, spec: BlockSpec) -> None:
        assert 0 <= x < sx and 0 <= y < sy and 0 <= z < sz, (x, y, z)
        grid[(x, y, z)] = spec

    air = blk("air")

    # Pre-fill the underground vault box (z=0..12, y=0..5) with air so Creative paste carves out stone
    for x in range(sx):
        for y in range(6):
            for z in range(13):
                put(x, y, z, air)

    # 1. FLOOR (y = 0, z = 0..12) — Twilight Town warm sandstone, stone brick rim & cross runners
    for x in range(sx):
        for z in range(13):
            on_rim = x in (0, sx - 1) or z in (0, 12)
            if on_rim:
                mat = blk("cracked_stone_bricks") if (x + z) % 5 == 0 else blk("stone_bricks")
            elif x in (6, 7, 8) and z >= 2:
                if x == 7 and z % 2 == 0:
                    mat = blk("chiseled_sandstone")
                elif x == 7:
                    mat = blk("smooth_sandstone")
                else:
                    mat = blk("bricks")
            elif z == 6 and 2 <= x <= 12:
                mat = blk("chiseled_sandstone") if x % 2 == 1 else blk("smooth_sandstone")
            elif (x + z) % 2 == 0:
                mat = blk("smooth_sandstone")
            else:
                mat = blk("sandstone")
            put(x, 0, z, mat)

    # Flush warm glowstone + carpet lighting in floor aisles
    for lx, lz in [(4, 3), (10, 3), (4, 9), (10, 9)]:
        put(lx, 0, lz, blk("glowstone"))
        put(lx, 1, lz, blk("orange_carpet"))

    # 2. UNDERGROUND ENCLOSURE WALLS (y = 1..5, z = 0..12)
    for y in range(1, 5):
        # West (x=0) & East (x=14)
        for z in range(13):
            for x in (0, sx - 1):
                if z in (0, 4, 8, 12):
                    mat = blk("chiseled_sandstone") if y == 4 else blk("bricks")
                elif y == 1:
                    mat = blk("stone_bricks")
                else:
                    mat = blk("smooth_sandstone") if (z + y) % 2 == 0 else blk("sandstone")
                put(x, y, z, mat)

        # North (z=0) & South (z=12)
        for x in range(1, sx - 1):
            for z in (0, 12):
                if x in (5, 9):
                    mat = blk("chiseled_sandstone") if y == 4 else blk("bricks")
                elif y == 1:
                    mat = blk("stone_bricks")
                else:
                    mat = blk("smooth_sandstone") if (x + y) % 2 == 0 else blk("sandstone")
                put(x, y, z, mat)

    # Interior oak framing pillars
    for cx in (1, 13):
        for cz in (1, 11):
            for y in range(1, 5):
                put(cx, y, cz, blk("stripped_oak_log", axis="y"))
    for px in (5, 9):
        for y in range(1, 5):
            put(px, y, 1, blk("stripped_oak_log", axis="y"))
            put(px, y, 11, blk("stripped_oak_log", axis="y"))
    for x in (6, 7, 8):
        put(x, 4, 1, blk("stripped_oak_log", axis="x"))
    put(7, 4, 1, blk("shroomlight"))

    # 3. UNDERGROUND CEILING (y = 5, z = 0..12) — Coffered oak beams, spruce planks & recessed shroomlights
    for x in range(sx):
        for z in range(13):
            if x in (0, sx - 1) or z in (0, 12):
                put(x, 5, z, blk("stone_bricks"))
            elif x in (5, 9):
                put(x, 5, z, blk("stripped_oak_log", axis="z"))
            elif z in (4, 8):
                put(x, 5, z, blk("stripped_oak_log", axis="x"))
            elif (x, z) in {(3, 2), (11, 2), (3, 6), (11, 6), (3, 10), (11, 10), (7, 3), (7, 6), (7, 9)}:
                put(x, 5, z, blk("shroomlight"))
            else:
                put(x, 5, z, blk("spruce_planks"))

    # Warm hanging lanterns under center shroomlights (y = 4, leaving 3-block clearance below!)
    for cz in (3, 6, 9):
        put(7, 4, cz, blk("lantern", hanging="true", waterlogged="false"))

    # 4. WEST WALL (x = 1, z = 2..10, y = 1..3) — BULK STORAGE DRAWERS BAY (25 Barrels + Controller Pedestal)
    for z in range(2, 11):
        for y in range(1, 4):
            if z == 6 and y == 1:
                put(1, y, z, blk("chiseled_sandstone"))
            elif z == 6 and y == 2:
                put(1, y, z, blk("lantern", hanging="false", waterlogged="false"))
            else:
                put(1, y, z, blk("barrel", facing="east", open="false"))

    # 5. EAST WALL (x = 13, z = 2..10, y = 1..3) — SOPHISTICATED CHEST WALL (12 Double Chests + Pedestal)
    for z_pair in (2, 4, 7, 9):
        for y in range(1, 4):
            put(13, y, z_pair, blk("chest", facing="west", type="right", waterlogged="false"))
            put(13, y, z_pair + 1, blk("chest", facing="west", type="left", waterlogged="false"))
    put(13, 1, 6, blk("chiseled_sandstone"))
    put(13, 2, 6, blk("lantern", hanging="false", waterlogged="false"))
    put(13, 3, 6, blk("barrel", facing="west", open="false"))

    # 6. NORTH REAR WALL (z = 1, x = 2..12, y = 1..3) — SMELTING, CRAFTING / FUTURE AE2 & UTILITY
    put(2, 1, 1, blk("blast_furnace", facing="south", lit="false"))
    put(3, 1, 1, blk("furnace", facing="south", lit="false"))
    put(4, 1, 1, blk("smoker", facing="south", lit="false"))
    for x in (2, 3, 4):
        for y in (2, 3):
            put(x, y, 1, blk("barrel", facing="south", open="false"))

    put(6, 1, 1, blk("smithing_table"))
    put(7, 1, 1, blk("crafting_table"))
    put(8, 1, 1, blk("barrel", facing="south", open="false"))
    put(6, 2, 1, blk("anvil", facing="east"))
    put(7, 2, 1, blk("ender_chest", facing="south", waterlogged="false"))
    put(8, 2, 1, blk("stonecutter", facing="south"))
    put(7, 3, 1, blk("lantern", hanging="true", waterlogged="false"))

    for x in (10, 11, 12):
        for y in (1, 2, 3):
            put(x, y, 1, blk("barrel", facing="south", open="false"))

    # 7. CENTER SORTING ISLAND (x = 6..8, z = 5..6) — shifted 1 block North for roomy stair landing
    put(6, 1, 5, blk("barrel", facing="up", open="false"))
    put(7, 1, 5, blk("crafting_table"))
    put(8, 1, 5, blk("barrel", facing="up", open="false"))
    for x in (6, 7, 8):
        put(x, 1, 6, blk("smooth_sandstone_slab", type="bottom", waterlogged="false"))

    # 8. BUILT-IN TWILIGHT GRAND STAIRCASE (x = 5..9, z = 11..16, climbs y = 1 -> y = 6 plaza!)
    # Open the South vault archway & staircase ceiling cleanly
    for x in (6, 7, 8):
        # Clear stair flight steps with 3+ blocks of headroom at every step
        # z=11: stair at y=1, air y=2..4 (ceiling y=5 stays intact!)
        put(x, 1, 11, blk("smooth_sandstone_stairs", facing="south", half="bottom", shape="straight", waterlogged="false"))
        for y in (2, 3, 4):
            put(x, y, 11, air)

        # z=12: stair at y=2, solid below, air y=3..5
        put(x, 1, 12, blk("stone_bricks"))
        put(x, 2, 12, blk("smooth_sandstone_stairs", facing="south", half="bottom", shape="straight", waterlogged="false"))
        for y in (3, 4, 5):
            put(x, y, 12, air)

        # z=13..16: stair flight extending South up to plaza level (y=6)
        for step_idx, z in enumerate((13, 14, 15, 16), start=3):
            # step_idx = 3, 4, 5, 6
            for y in range(0, step_idx):
                put(x, y, z, blk("stone_bricks"))
            put(x, step_idx, z, blk("smooth_sandstone_stairs", facing="south", half="bottom", shape="straight", waterlogged="false"))
            for y in range(step_idx + 1, sy):
                put(x, y, z, air)

    # Stairwell side retaining walls (x = 5 and x = 9, z = 13..16, y = 0..6)
    for z in range(13, 17):
        for x in (5, 9):
            for y in range(0, 7):
                if y == 6:
                    mat = blk("chiseled_sandstone") if z == 16 else blk("stone_bricks")
                elif y == 5 and z == 14:
                    mat = blk("shroomlight")
                elif z in (13, 16):
                    mat = blk("bricks")
                else:
                    mat = blk("smooth_sandstone") if (y + z) % 2 == 0 else blk("sandstone")
                put(x, y, z, mat)

    # Plaza-level safety curb & Twilight railing around the 3x4 open stairwell (z = 12..16)
    # North edge of opening at z = 12, y = 6..7 (so players walking on the plaza never fall in!)
    for x in range(5, 10):
        put(x, 6, 12, blk("chiseled_sandstone") if x in (5, 9) else blk("stone_bricks"))
    # Low stone brick wall railings at y = 7 along North (z=12) and West/East sides (x=5, 9, z=13..15)
    for x in (6, 7, 8):
        put(x, 7, 12, blk("stone_brick_wall", east="low", north="none", south="none", up="false", waterlogged="false", west="low"))
    for z in (13, 14, 15):
        put(5, 7, z, blk("stone_brick_wall", east="none", north="low", south="low", up="false", waterlogged="false", west="none"))
        put(9, 7, z, blk("stone_brick_wall", east="none", north="low", south="low", up="false", waterlogged="false", west="none"))
    # Four warm Twilight lantern bollards at the corners of the stairwell (y = 7)
    for bx in (5, 9):
        for bz in (12, 16):
            put(bx, 7, bz, blk("lantern", hanging="false", waterlogged="false"))

    return (sx, sy, sz), grid


def grid_to_structure_nbt(
    grid: dict[tuple[int, int, int], BlockSpec],
    size: tuple[int, int, int] = (SIZE_X, SIZE_Y, SIZE_Z),
) -> bytes:
    palette_map: dict[BlockSpec, int] = {}
    palette_list: list[dict[str, tuple[int, Any]]] = []

    def palette_index(spec: BlockSpec) -> int:
        idx = palette_map.get(spec)
        if idx is not None:
            return idx
        idx = len(palette_list)
        palette_map[spec] = idx
        name, props = spec
        entry: dict[str, tuple[int, Any]] = {"Name": (TAG_STRING, name)}
        if props:
            entry["Properties"] = (
                TAG_COMPOUND,
                {k: (TAG_STRING, v) for k, v in props},
            )
        palette_list.append(entry)
        return idx

    blocks_list: list[dict[str, tuple[int, Any]]] = []
    # Sort deterministically by Y (bottom-up for clean Survival building!), then Z, then X
    for (x, y, z) in sorted(grid.keys(), key=lambda p: (p[1], p[2], p[0])):
        state_idx = palette_index(grid[(x, y, z)])
        blocks_list.append(
            {
                "pos": (TAG_LIST, (TAG_INT, [x, y, z])),
                "state": (TAG_INT, state_idx),
            }
        )

    root: dict[str, tuple[int, Any]] = {
        "DataVersion": (TAG_INT, MC_26_3_DATA_VERSION),
        "size": (TAG_LIST, (TAG_INT, list(size))),
        "palette": (TAG_LIST, (TAG_COMPOUND, palette_list)),
        "blocks": (TAG_LIST, (TAG_COMPOUND, blocks_list)),
        "entities": (TAG_LIST, (TAG_COMPOUND, [])),
    }

    raw_nbt = encode_nbt_compound("", root)
    return gzip.compress(raw_nbt, compresslevel=9)


def write_and_validate(
    filename: str,
    size: tuple[int, int, int],
    grid: dict[tuple[int, int, int], BlockSpec],
) -> None:
    root_dir = Path(__file__).resolve().parent.parent
    out_main = root_dir / "schematics" / filename
    out_override = root_dir / "curseforge-pack" / "overrides" / "schematics" / filename

    gz_bytes = grid_to_structure_nbt(grid, size)
    out_main.parent.mkdir(parents=True, exist_ok=True)
    out_override.parent.mkdir(parents=True, exist_ok=True)
    out_main.write_bytes(gz_bytes)
    shutil.copy2(out_main, out_override)

    # Round-trip decode & verify every single block & invariant
    root_name, parsed = decode_nbt_gzip(out_main.read_bytes())
    assert root_name == ""
    assert parsed["DataVersion"] == MC_26_3_DATA_VERSION
    assert parsed["size"] == list(size)
    assert len(parsed["blocks"]) == len(grid)

    pos_to_state = {tuple(b["pos"]): parsed["palette"][b["state"]] for b in parsed["blocks"]}
    transparent_over_chest = {"minecraft:air", "minecraft:chest", "minecraft:lantern", "minecraft:iron_chain"}

    def is_solid(p: tuple[int, int, int]) -> bool:
        s = pos_to_state.get(p)
        return s is not None and s["Name"] != "minecraft:air"

    for (x, y, z), st in pos_to_state.items():
        name = st["Name"]
        props = st.get("Properties", {})
        if name == "minecraft:chest":
            assert props["facing"] == "west"
            if props["type"] == "right":
                partner = pos_to_state.get((x, y, z + 1))
                assert partner and partner["Name"] == "minecraft:chest" and partner["Properties"]["type"] == "left"
            elif props["type"] == "left":
                partner = pos_to_state.get((x, y, z - 1))
                assert partner and partner["Name"] == "minecraft:chest" and partner["Properties"]["type"] == "right"
            above = pos_to_state.get((x, y + 1, z))
            assert above is None or above["Name"] in transparent_over_chest, f"Blocked chest at {(x,y,z)} by {above}"
        elif name == "minecraft:ender_chest":
            above = pos_to_state.get((x, y + 1, z))
            assert above is None or above["Name"] in transparent_over_chest, f"Blocked ender chest at {(x,y,z)}"
        elif name == "minecraft:lantern":
            if props.get("hanging") == "true":
                assert is_solid((x, y + 1, z)), f"Floating hanging lantern at {(x,y,z)}"
            else:
                assert is_solid((x, y - 1, z)), f"Floating standing lantern at {(x,y,z)}"
        elif name.endswith("_carpet") or name in ("minecraft:anvil", "minecraft:stonecutter"):
            assert is_solid((x, y - 1, z)), f"Unsupported {name} at {(x,y,z)}"

    counts = Counter(
        st["Name"].removeprefix("minecraft:")
        for st in pos_to_state.values()
        if st["Name"] != "minecraft:air"
    )
    non_air = sum(counts.values())
    print(f"\n=== {filename} ===")
    print(f"Path: {out_main} ({len(gz_bytes):,} bytes gzipped)")
    print(f"Dimensions: {size[0]}x{size[1]}x{size[2]} | Non-air blocks: {non_air} | Palette states: {len(parsed['palette'])}")
    print("Material list:")
    for item, cnt in counts.most_common():
        print(f"  {cnt:4d}x {item}")


def main() -> None:
    write_and_validate("twilight_town_storage_vault.nbt", (SIZE_X, SIZE_Y, SIZE_Z), build_storage_vault())
    ug_size, ug_grid = build_underground_vault()
    write_and_validate("twilight_town_underground_vault.nbt", ug_size, ug_grid)


if __name__ == "__main__":
    main()
