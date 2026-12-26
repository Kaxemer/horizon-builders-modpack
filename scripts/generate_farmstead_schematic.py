#!/usr/bin/env python3
"""
Generates the Twilight Town Farmstead & Animal Pens schematic (.nbt Vanilla Structure)
for Minecraft 26.3 (DataVersion 5023), natively loadable by Simple Schematics.

Footprint: 25 (X) x 9 (Y) x 19 (Z)
Theme: Kingdom Hearts Twilight Town sunset palette (smooth sandstone, bricks,
       stone bricks, stripped oak timber, spruce planks, orange/yellow accents, warm lanterns).
100% pure Survival-buildable MC 26.3 vanilla blocks (zero fluid/farmland/rule errors):
  - 4 Spacious Mob-Proof Animal Pens with shaded shelters, Hay Bales, Water Cauldrons,
    Fence Gates & corner Jump-In Carpets:
      * North-West (7x7): Cows
      * South-West (8x7): Sheep
      * North-East Left (4x7): Pigs (with coarse dirt mud patch)
      * North-East Right (3x7): Chickens (with egg/seed barrel)
  - North-Center Twilight Harvest Barn & Feed Shed (7x6 pitched brick roof, Smoker,
    Furnace, Crafting Table, Composter, 8 Feed/Seed Barrels & Hay Loft)
  - South-East Irrigated Twilight Crop Garden:
      * 4 symmetrical 3x3 Dirt Crop Plots (36 tiles — hoe & plant Wheat, Carrots,
        Potatoes, Beetroots or Farmer's Delight crops!) around 1 central top-trapdoor
        hydration basin (pour 1 water bucket under it to hydrate all 36 tiles!)
      * 6-block Sugar Cane sand strip along the East border beside a covered trench
"""

from __future__ import annotations

import shutil
import sys
from collections import Counter
from pathlib import Path

# Reuse the spec-exact NBT encoder/decoder from generate_storage_schematic.py
sys.path.insert(0, str(Path(__file__).resolve().parent))
from generate_storage_schematic import (  # noqa: E402
    MC_26_3_DATA_VERSION,
    BlockSpec,
    blk,
    decode_nbt_gzip,
    grid_to_structure_nbt,
)

SIZE_X = 25  # 0..24
SIZE_Y = 9   # 0..8
SIZE_Z = 19  # 0..18


def build_farmstead() -> dict[tuple[int, int, int], BlockSpec]:
    grid: dict[tuple[int, int, int], BlockSpec] = {}

    def put(x: int, y: int, z: int, spec: BlockSpec) -> None:
        assert 0 <= x < SIZE_X and 0 <= y < SIZE_Y and 0 <= z < SIZE_Z, (x, y, z)
        grid[(x, y, z)] = spec

    def clear(x: int, y: int, z: int) -> None:
        grid.pop((x, y, z), None)

    # ------------------------------------------------------------------
    # 1. BASE TERRAIN & WALKWAYS (y = 0)
    # ------------------------------------------------------------------
    for x in range(SIZE_X):
        for z in range(SIZE_Z):
            on_rim = x in (0, SIZE_X - 1) or z in (0, SIZE_Z - 1)
            if on_rim:
                mat = blk("cracked_stone_bricks") if (x + z) % 5 == 0 else blk("stone_bricks")
            elif x in (11, 12, 13) and z >= 7:
                # Grand South-to-Barn avenue
                if x == 12 and z % 2 == 0:
                    mat = blk("chiseled_sandstone")
                elif x == 12:
                    mat = blk("smooth_sandstone")
                else:
                    mat = blk("bricks")
            elif z == 9:
                # East-West cross boulevard
                mat = blk("chiseled_sandstone") if x % 2 == 0 else blk("smooth_sandstone")
            elif x == 10 and z >= 7:
                mat = blk("smooth_sandstone")
            elif x == 14 and z >= 7:
                mat = blk("smooth_sandstone")
            elif 9 <= x <= 15 and 1 <= z <= 6:
                # Harvest Barn stone/sandstone floor
                mat = blk("smooth_sandstone") if (x + z) % 2 == 0 else blk("sandstone")
            else:
                mat = blk("grass_block", snowy="false")
            put(x, 0, z, mat)

    # Smooth threshold at South Grand Archway
    for x in (11, 12, 13):
        put(x, 0, 18, blk("smooth_sandstone"))

    # Flush glowstone + warm carpet along central boulevard for extra mob-proof light
    for lx, lz in [(12, 15), (12, 11), (12, 7), (6, 9), (18, 9)]:
        put(lx, 0, lz, blk("glowstone"))
        put(lx, 1, lz, blk("orange_carpet") if lx != 12 else blk("yellow_carpet"))

    # ------------------------------------------------------------------
    # 2. PERIMETER WALL & GRAND SOUTH ARCHWAY (Twilight Town style)
    # ------------------------------------------------------------------
    pillar_xs = {0, 6, 10, 14, 18, 24}
    pillar_zs = {0, 6, 9, 13, 18}

    for x in range(SIZE_X):
        for z in (0, SIZE_Z - 1):
            if z == 18 and 11 <= x <= 13:
                continue  # Grand South Archway opening
            if x in pillar_xs:
                put(x, 1, z, blk("bricks"))
                put(x, 2, z, blk("chiseled_sandstone"))
                put(x, 3, z, blk("lantern", hanging="false", waterlogged="false"))
            else:
                put(x, 1, z, blk("stone_brick_wall"))

    for z in range(1, SIZE_Z - 1):
        for x in (0, SIZE_X - 1):
            if z in pillar_zs:
                put(x, 1, z, blk("bricks"))
                put(x, 2, z, blk("chiseled_sandstone"))
                put(x, 3, z, blk("lantern", hanging="false", waterlogged="false"))
            else:
                put(x, 1, z, blk("stone_brick_wall"))

    # Grand South Archway (x = 10..14, z = 18)
    for ax in (10, 14):
        put(ax, 1, 18, blk("bricks"))
        put(ax, 2, 18, blk("bricks"))
        put(ax, 3, 18, blk("bricks"))
        put(ax, 4, 18, blk("chiseled_sandstone"))
        put(ax, 5, 18, blk("lantern", hanging="false", waterlogged="false"))
    for ax in (11, 12, 13):
        put(ax, 4, 18, blk("stripped_oak_log", axis="x"))
        put(ax, 5, 18, blk("orange_terracotta") if ax == 12 else blk("terracotta"))
    put(11, 3, 18, blk("brick_stairs", facing="west", half="top", shape="straight", waterlogged="false"))
    put(13, 3, 18, blk("brick_stairs", facing="east", half="top", shape="straight", waterlogged="false"))
    put(12, 3, 18, blk("lantern", hanging="true", waterlogged="false"))
    put(12, 6, 18, blk("gold_block"))

    # ------------------------------------------------------------------
    # 3. NORTH-CENTER TWILIGHT HARVEST BARN & FEED SHED (x = 9..15, z = 1..6)
    # ------------------------------------------------------------------
    for y in range(1, 4):
        for x in range(9, 16):
            for z in (1, 6):
                if z == 6 and 11 <= x <= 13 and y in (1, 2):
                    continue  # 3-wide open barn doorway
                if x in (9, 15):
                    mat = blk("chiseled_sandstone") if y == 3 else blk("bricks")
                elif z == 6 and y == 3 and 10 <= x <= 14:
                    mat = blk("stripped_oak_log", axis="x")
                elif y == 1:
                    mat = blk("stone_bricks")
                else:
                    mat = blk("smooth_sandstone") if (x + y) % 2 == 0 else blk("sandstone")
                put(x, y, z, mat)
        for z in range(2, 6):
            for x in (9, 15):
                if y == 1:
                    mat = blk("stone_bricks")
                else:
                    mat = blk("smooth_sandstone") if (z + y) % 2 == 0 else blk("sandstone")
                put(x, y, z, mat)

    # Doorway lantern & arch corners
    put(12, 2, 6, blk("lantern", hanging="true", waterlogged="false"))

    # Barn Pitched Brick Roof (y = 4..7)
    for z in range(1, 7):
        put(9, 4, z, blk("brick_stairs", facing="east", half="bottom", shape="straight", waterlogged="false"))
        put(15, 4, z, blk("brick_stairs", facing="west", half="bottom", shape="straight", waterlogged="false"))
        put(10, 5, z, blk("brick_stairs", facing="east", half="bottom", shape="straight", waterlogged="false"))
        put(14, 5, z, blk("brick_stairs", facing="west", half="bottom", shape="straight", waterlogged="false"))
        put(11, 6, z, blk("brick_stairs", facing="east", half="bottom", shape="straight", waterlogged="false"))
        put(13, 6, z, blk("brick_stairs", facing="west", half="bottom", shape="straight", waterlogged="false"))
        put(12, 6, z, blk("terracotta"))
        if z == 6:
            put(12, 7, z, blk("gold_block"))
        elif z in (1, 4):
            put(12, 7, z, blk("lantern", hanging="false", waterlogged="false"))
        else:
            put(12, 7, z, blk("brick_slab", type="bottom", waterlogged="false"))

        if 2 <= z <= 5:
            put(10, 4, z, blk("spruce_planks"))
            put(14, 4, z, blk("spruce_planks"))
            put(11, 5, z, blk("spruce_planks"))
            put(13, 5, z, blk("spruce_planks"))

    # Barn Gable Ends (z = 1 and z = 6)
    for z in (1, 6):
        for x in range(10, 15):
            put(x, 4, z, blk("stripped_oak_log", axis="x") if x in (10, 14) else blk("smooth_sandstone"))
        put(11, 5, z, blk("smooth_sandstone"))
        put(12, 5, z, blk("orange_stained_glass_pane") if z == 6 else blk("yellow_stained_glass_pane"))
        put(13, 5, z, blk("smooth_sandstone"))

    # Barn Interior: Kitchen, Feed Barrels & Hay Loft
    put(10, 1, 2, blk("smoker", facing="south", lit="false"))
    put(11, 1, 2, blk("furnace", facing="south", lit="false"))
    put(12, 1, 2, blk("crafting_table"))
    put(13, 1, 2, blk("composter", level="0"))
    put(14, 1, 2, blk("barrel", facing="south", open="false"))
    for x in range(10, 15):
        put(x, 2, 2, blk("barrel", facing="south", open="false"))
    # Side Hay Bales (West) & Harvest Barrels (East)
    put(10, 1, 3, blk("hay_block", axis="y"))
    put(10, 2, 3, blk("hay_block", axis="y"))
    put(10, 1, 4, blk("hay_block", axis="x"))
    put(14, 1, 3, blk("barrel", facing="west", open="false"))
    put(14, 2, 3, blk("barrel", facing="west", open="false"))
    # Hanging ceiling lantern in Barn
    put(12, 5, 4, blk("lantern", hanging="true", waterlogged="false"))

    # ------------------------------------------------------------------
    # 4. ANIMAL PEN 1 — COWS (North-West: x = 1..8, z = 1..8)
    # ------------------------------------------------------------------
    for x in range(1, 9):
        put(x, 1, 8, blk("oak_fence"))
    for z in range(1, 9):
        put(8, 1, z, blk("oak_fence"))
    # Gate onto South cross-avenue + jump-in carpet on corner fence
    put(4, 1, 8, blk("oak_fence_gate", facing="south", in_wall="false", open="false", powered="false"))
    put(7, 2, 8, blk("orange_carpet"))
    # Shaded timber lean-to awning along North edge (x = 1..5, z = 1..2)
    put(1, 1, 2, blk("stripped_oak_log", axis="y"))
    put(1, 2, 2, blk("stripped_oak_log", axis="y"))
    put(5, 1, 2, blk("stripped_oak_log", axis="y"))
    put(5, 2, 2, blk("stripped_oak_log", axis="y"))
    for x in range(1, 6):
        for z in (1, 2):
            put(x, 3, z, blk("spruce_slab", type="bottom", waterlogged="false"))
    put(3, 2, 1, blk("lantern", hanging="false", waterlogged="false"))  # sits on hay bale below
    put(1, 1, 1, blk("hay_block", axis="y"))
    put(2, 1, 1, blk("hay_block", axis="x"))
    put(3, 1, 1, blk("hay_block", axis="y"))
    put(4, 1, 1, blk("cauldron"))
    put(5, 1, 1, blk("barrel", facing="south", open="false"))
    # Pasture soil accents near water cauldron
    put(4, 0, 2, blk("coarse_dirt"))
    put(3, 0, 2, blk("coarse_dirt"))

    # ------------------------------------------------------------------
    # 5. ANIMAL PEN 2 — SHEEP (South-West: x = 1..9, z = 10..17)
    # ------------------------------------------------------------------
    for x in range(1, 10):
        put(x, 1, 10, blk("oak_fence"))
    for z in range(10, 18):
        put(9, 1, z, blk("oak_fence"))
    # Gate onto z=9 cross-avenue + jump-in carpet
    put(5, 1, 10, blk("oak_fence_gate", facing="north", in_wall="false", open="false", powered="false"))
    put(8, 2, 10, blk("yellow_carpet"))
    # Shaded timber lean-to along West edge (x = 1..2, z = 13..17)
    put(2, 1, 13, blk("stripped_oak_log", axis="y"))
    put(2, 2, 13, blk("stripped_oak_log", axis="y"))
    put(2, 1, 17, blk("stripped_oak_log", axis="y"))
    put(2, 2, 17, blk("stripped_oak_log", axis="y"))
    for z in range(13, 18):
        for x in (1, 2):
            put(x, 3, z, blk("spruce_slab", type="bottom", waterlogged="false"))
    put(1, 1, 17, blk("hay_block", axis="y"))
    put(1, 2, 17, blk("hay_block", axis="y"))
    put(1, 1, 16, blk("hay_block", axis="y"))
    put(1, 2, 16, blk("lantern", hanging="false", waterlogged="false"))
    put(1, 1, 15, blk("cauldron"))
    put(1, 1, 14, blk("barrel", facing="east", open="false"))

    # ------------------------------------------------------------------
    # 6. ANIMAL PEN 3 (PIGS: x=16..19, z=1..8) & PEN 4 (CHICKENS: x=21..23, z=1..8)
    # ------------------------------------------------------------------
    for x in range(15, 24):
        put(x, 1, 8, blk("oak_fence"))
    put(15, 1, 7, blk("oak_fence"))  # Seals Pig pen cleanly against Barn SE corner!
    for z in range(1, 9):
        put(20, 1, z, blk("oak_fence"))  # Divider between Pigs & Chickens

    # Gates & jump-in carpets
    put(18, 1, 8, blk("oak_fence_gate", facing="south", in_wall="false", open="false", powered="false"))
    put(16, 2, 8, blk("orange_carpet"))
    put(22, 1, 8, blk("oak_fence_gate", facing="south", in_wall="false", open="false", powered="false"))
    put(23, 2, 8, blk("yellow_carpet"))

    # Shared North shaded timber roof across Pigs & Chickens (x = 16..23, z = 1..2, y = 3)
    for px in (16, 20, 23):
        put(px, 1, 2, blk("stripped_oak_log", axis="y"))
        put(px, 2, 2, blk("stripped_oak_log", axis="y"))
    for x in range(16, 24):
        for z in (1, 2):
            put(x, 3, z, blk("spruce_slab", type="bottom", waterlogged="false"))

    # Pig Pen details (mud wallow + trough + feed barrel)
    for mx in (17, 18):
        for mz in (4, 5):
            put(mx, 0, mz, blk("coarse_dirt"))
    put(17, 1, 1, blk("hay_block", axis="y"))
    put(17, 2, 1, blk("lantern", hanging="false", waterlogged="false"))
    put(18, 1, 1, blk("cauldron"))
    put(19, 1, 1, blk("barrel", facing="south", open="false"))

    # Chicken Coop details (nesting hay bales + water + egg barrel)
    put(21, 1, 1, blk("hay_block", axis="y"))
    put(21, 2, 1, blk("lantern", hanging="false", waterlogged="false"))
    put(22, 1, 1, blk("cauldron"))
    put(23, 1, 1, blk("barrel", facing="south", open="false"))

    # ------------------------------------------------------------------
    # 7. SOUTH-EAST IRRIGATED TWILIGHT CROP GARDEN + SUGAR CANE (x = 15..23, z = 10..17)
    # ------------------------------------------------------------------
    # Dry sandstone cross-paths & garden border at y = 0
    for x in range(15, 24):
        put(x, 0, 10, blk("smooth_sandstone"))
        put(x, 0, 14, blk("smooth_sandstone"))
    for z in range(10, 18):
        put(18, 0, z, blk("smooth_sandstone"))

    # 4 Symmetrical 3x3 Dirt Crop Plots (36 farmland tiles once hoed!)
    # All 36 tiles are within 3 blocks of the single central water basin at (18, 0, 14)!
    for plot_x0 in (15, 19):
        for plot_z0 in (11, 15):
            for dx in range(3):
                for dz in range(3):
                    put(plot_x0 + dx, 0, plot_z0 + dz, blk("dirt"))

    # Central 1-block hydration trapdoor at (18, 0, 14): open -> pour 1 water bucket -> close!
    put(18, 0, 14, blk("spruce_trapdoor", facing="south", half="top", open="false", powered="false", waterlogged="false"))

    # East Sugar Cane Strip: x = 22 covered water trench (top trapdoors), x = 23 sand (6 cane slots!)
    put(22, 0, 10, blk("smooth_sandstone"))
    put(23, 0, 10, blk("smooth_sandstone"))
    put(22, 0, 17, blk("smooth_sandstone"))
    put(23, 0, 17, blk("smooth_sandstone"))
    for z in range(11, 17):
        put(22, 0, z, blk("spruce_trapdoor", facing="west", half="top", open="false", powered="false", waterlogged="false"))
        put(23, 0, z, blk("sand"))

    # Garden entrance utilities (Composter, Harvest Barrel & Lantern Posts)
    put(15, 1, 10, blk("composter", level="0"))
    put(16, 1, 10, blk("barrel", facing="north", open="false"))
    for lx, lz in [(14, 10), (22, 10), (14, 17)]:
        put(lx, 1, lz, blk("oak_fence"))
        put(lx, 2, lz, blk("lantern", hanging="false", waterlogged="false"))

    # ------------------------------------------------------------------
    # 8. AUTO-CONNECT FENCES, WALLS & GLASS PANES
    # ------------------------------------------------------------------
    pane_names = {"minecraft:orange_stained_glass_pane", "minecraft:yellow_stained_glass_pane"}
    non_solid_connect = {
        "minecraft:lantern",
        "minecraft:orange_carpet",
        "minecraft:yellow_carpet",
        "minecraft:cauldron",
        "minecraft:composter",
        "minecraft:spruce_trapdoor",
    }

    def is_full_solid(nx: int, ny: int, nz: int) -> bool:
        nb = grid.get((nx, ny, nz))
        if nb is None:
            return False
        n = nb[0]
        if n in non_solid_connect or n in pane_names:
            return False
        if n.endswith(("_slab", "_stairs", "_fence", "_fence_gate", "_wall")):
            return False
        return True

    def fence_connects(nx: int, ny: int, nz: int, dir_name: str) -> str:
        nb = grid.get((nx, ny, nz))
        if nb is None:
            return "false"
        n, props = nb
        if n == "minecraft:oak_fence" or is_full_solid(nx, ny, nz):
            return "true"
        if n == "minecraft:oak_fence_gate":
            pdict = dict(props)
            f = pdict.get("facing", "north")
            # Gate connects perpendicular to its facing axis
            if f in ("north", "south") and dir_name in ("east", "west"):
                return "true"
            if f in ("east", "west") and dir_name in ("north", "south"):
                return "true"
        return "false"

    def wall_connects(nx: int, ny: int, nz: int) -> str:
        nb = grid.get((nx, ny, nz))
        if nb is None:
            return "none"
        n = nb[0]
        if n == "minecraft:stone_brick_wall" or is_full_solid(nx, ny, nz) or n == "minecraft:oak_fence_gate":
            return "low"
        return "none"

    for (x, y, z), (name, _) in list(grid.items()):
        if name == "minecraft:oak_fence":
            grid[(x, y, z)] = blk(
                name,
                east=fence_connects(x + 1, y, z, "east"),
                north=fence_connects(x, y, z - 1, "north"),
                south=fence_connects(x, y, z + 1, "south"),
                west=fence_connects(x - 1, y, z, "west"),
                waterlogged="false",
            )
        elif name == "minecraft:stone_brick_wall":
            e = wall_connects(x + 1, y, z)
            n = wall_connects(x, y, z - 1)
            s = wall_connects(x, y, z + 1)
            w = wall_connects(x - 1, y, z)
            straight_ew = e != "none" and w != "none" and n == "none" and s == "none"
            straight_ns = n != "none" and s != "none" and e == "none" and w == "none"
            has_above = (x, y + 1, z) in grid
            up = "false" if (straight_ew or straight_ns) and not has_above else "true"
            grid[(x, y, z)] = blk(
                name, east=e, north=n, south=s, up=up, waterlogged="false", west=w
            )
        elif name in pane_names:
            def pconn(nx: int, ny: int, nz: int) -> str:
                nb = grid.get((nx, ny, nz))
                if nb is None:
                    return "false"
                return "true" if (nb[0] in pane_names or is_full_solid(nx, ny, nz)) else "false"

            grid[(x, y, z)] = blk(
                name,
                east=pconn(x + 1, y, z),
                north=pconn(x, y, z - 1),
                south=pconn(x, y, z + 1),
                west=pconn(x - 1, y, z),
                waterlogged="false",
            )

    return grid


def main() -> None:
    root_dir = Path(__file__).resolve().parent.parent
    filename = "twilight_town_farmstead.nbt"
    out_main = root_dir / "schematics" / filename
    out_override = root_dir / "curseforge-pack" / "overrides" / "schematics" / filename

    grid = build_farmstead()
    gz_bytes = grid_to_structure_nbt(grid, (SIZE_X, SIZE_Y, SIZE_Z))

    out_main.parent.mkdir(parents=True, exist_ok=True)
    out_override.parent.mkdir(parents=True, exist_ok=True)
    out_main.write_bytes(gz_bytes)
    shutil.copy2(out_main, out_override)

    # Round-trip decode & structural verification
    root_name, parsed = decode_nbt_gzip(out_main.read_bytes())
    assert root_name == ""
    assert parsed["DataVersion"] == MC_26_3_DATA_VERSION
    assert parsed["size"] == [SIZE_X, SIZE_Y, SIZE_Z]
    assert len(parsed["blocks"]) == len(grid)

    pos_to_state = {tuple(b["pos"]): parsed["palette"][b["state"]] for b in parsed["blocks"]}
    for (x, y, z), st in pos_to_state.items():
        name = st["Name"]
        props = st.get("Properties", {})
        if name == "minecraft:lantern":
            if props.get("hanging") == "true":
                assert (x, y + 1, z) in pos_to_state, f"Floating hanging lantern at {(x,y,z)}"
            else:
                assert (x, y - 1, z) in pos_to_state, f"Floating standing lantern at {(x,y,z)}"
        elif name.endswith("_carpet") or name in ("minecraft:cauldron", "minecraft:composter", "minecraft:oak_fence_gate"):
            assert (x, y - 1, z) in pos_to_state, f"Unsupported {name} at {(x,y,z)}"

    counts = Counter(st["Name"].removeprefix("minecraft:") for st in pos_to_state.values())
    print(f"Generated: {out_main} ({len(gz_bytes):,} bytes gzipped)")
    print(f"Copied to: {out_override}")
    print(f"Dimensions: {SIZE_X}x{SIZE_Y}x{SIZE_Z} | Non-air blocks: {len(grid)} | Palette states: {len(parsed['palette'])}")
    print("Material list:")
    for item, cnt in counts.most_common():
        print(f"  {cnt:4d}x {item}")


if __name__ == "__main__":
    main()
