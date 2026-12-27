#!/usr/bin/env python3
"""
Generates the complete 7-Farm Sakura District Schematic Pack (.nbt Vanilla Structures
for Minecraft 26.3, DataVersion 5023), natively loadable by Simple Schematics and
100% pure Survival-buildable vanilla blocks (zero fluid placement errors).

All 7 farms share the Sakura Personal Base Estate aesthetic:
  Cherry wood, Calcite plaster, Dark Oak timber framing, Deepslate Tile curved roofs,
  Stone Bricks, and warm Lanterns.

Farms generated:
  1. sakura_farm_mob_xp_tower.nbt         (17 x 31 x 17) — Dark-room Pagoda Mob & XP Grinder (1-hit kill!)
  2. sakura_farm_cane_bamboo_cactus.nbt   (19 x 10 x 13) — Observer+Piston Sugar Cane & Bamboo + Auto Cactus
  3. sakura_farm_pumpkin_melon_wart.nbt   (19 x 12 x 13) — Zero-Clock Auto Pumpkin/Melon + Nether Wart Cellar
  4. sakura_farm_super_smelter.nbt        (21 x 10 x 11) — 16-Furnace Rail-Fed Super Smelter + XP Lock
  5. sakura_farm_villager_factory.nbt     (19 x 10 x 15) — 16-Bay Easy Villagers Iron & Emerald Factory Hall
  6. sakura_farm_honey_bonemeal.nbt       (17 x 10 x 15) — 4-Hive Auto Honey/Honeycomb + 4-Tower Bone Meal Greenhouse
  7. sakura_farm_wood_orchard.nbt         (25 x  8 x 21) — FallingTree Multi-Wood Orchard & Charcoal Mill
"""

from __future__ import annotations

import shutil
import sys
from collections import Counter
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from generate_storage_schematic import (  # noqa: E402
    MC_26_3_DATA_VERSION,
    BlockSpec,
    blk,
    decode_nbt_gzip,
    grid_to_structure_nbt,
)


# ==============================================================================
# SHARED HELPERS
# ==============================================================================

def place_double_chest_ns(grid: dict, x: int, y: int, z: int, facing: str) -> None:
    if facing == "south":
        grid[(x, y, z)] = blk("chest", facing="south", type="right", waterlogged="false")
        grid[(x + 1, y, z)] = blk("chest", facing="south", type="left", waterlogged="false")
    elif facing == "north":
        grid[(x, y, z)] = blk("chest", facing="north", type="left", waterlogged="false")
        grid[(x + 1, y, z)] = blk("chest", facing="north", type="right", waterlogged="false")
    else:
        raise ValueError(facing)


def place_double_chest_ew(grid: dict, x: int, y: int, z: int, facing: str) -> None:
    if facing == "west":
        grid[(x, y, z)] = blk("chest", facing="west", type="right", waterlogged="false")
        grid[(x, y, z + 1)] = blk("chest", facing="west", type="left", waterlogged="false")
    elif facing == "east":
        grid[(x, y, z)] = blk("chest", facing="east", type="left", waterlogged="false")
        grid[(x, y, z + 1)] = blk("chest", facing="east", type="right", waterlogged="false")
    else:
        raise ValueError(facing)


def place_door(grid: dict, x: int, y: int, z: int, facing: str, hinge: str = "left") -> None:
    grid[(x, y, z)] = blk("cherry_door", facing=facing, half="lower", hinge=hinge, open="false", powered="false")
    grid[(x, y + 1, z)] = blk("cherry_door", facing=facing, half="upper", hinge=hinge, open="false", powered="false")


def add_sakura_hip_roof(
    grid: dict,
    x0: int,
    x1: int,
    z0: int,
    z1: int,
    base_y: int,
    tiers: int,
    ridge_lanterns: bool = True,
) -> None:
    """Adds a clean Sakura curved Deepslate Tile hipped pagoda roof with Cherry ridge beam."""
    for t in range(tiers):
        ry = base_y + t
        ax0, ax1 = x0 + t, x1 - t
        az0, az1 = z0 + t, z1 - t
        if ax0 > ax1 or az0 > az1:
            break
        for x in range(ax0, ax1 + 1):
            for z in range(az0, az1 + 1):
                on_n = z == az0
                on_s = z == az1
                on_w = x == ax0
                on_e = x == ax1
                if not (on_n or on_s or on_w or on_e):
                    if t > 0:
                        grid[(x, ry, z)] = blk("deepslate_tiles")
                    continue
                if t == 0 and (on_n or on_s) and (on_w or on_e):
                    grid[(x, ry, z)] = blk("deepslate_tiles")
                    grid[(x, ry + 1, z)] = blk("deepslate_tile_slab", type="bottom", waterlogged="false")
                elif on_n and not (on_w or on_e):
                    grid[(x, ry, z)] = blk("deepslate_tile_stairs", facing="south", half="bottom", shape="straight", waterlogged="false")
                elif on_s and not (on_w or on_e):
                    grid[(x, ry, z)] = blk("deepslate_tile_stairs", facing="north", half="bottom", shape="straight", waterlogged="false")
                elif on_w and not (on_n or on_s):
                    grid[(x, ry, z)] = blk("deepslate_tile_stairs", facing="east", half="bottom", shape="straight", waterlogged="false")
                elif on_e and not (on_n or on_s):
                    grid[(x, ry, z)] = blk("deepslate_tile_stairs", facing="west", half="bottom", shape="straight", waterlogged="false")
                else:
                    grid[(x, ry, z)] = blk("deepslate_tiles")
    # Top ridge cap
    top_y = base_y + tiers
    ax0, ax1 = x0 + tiers, x1 - tiers
    az0, az1 = z0 + tiers, z1 - tiers
    if ax0 <= ax1 and az0 <= az1:
        for x in range(ax0, ax1 + 1):
            for z in range(az0, az1 + 1):
                grid[(x, top_y - 1, z)] = blk("stripped_cherry_log", axis="x" if (ax1 - ax0) >= (az1 - az0) else "z")
                if ridge_lanterns and (x == (ax0 + ax1) // 2 and z == (az0 + az1) // 2):
                    grid[(x, top_y, z)] = blk("lantern", hanging="false", waterlogged="false")
                else:
                    grid[(x, top_y, z)] = blk("deepslate_tile_slab", type="bottom", waterlogged="false")


# ==============================================================================
# 1. SAKURA PAGODA MOB GRINDER & XP TOWER (17 x 31 x 17)
#    20.5-block drop chute -> 1-hit kill XP & loot (Gunpowder, Bones, String, Arrows)
#    Setup after printing: pour 2 water buckets at the outer end of each of the 4 canals
#    at y = 24 (x=1, x=15, z=1, z=15) — water flows 7 blocks and stops right at the drop shaft!
# ==============================================================================

def build_mob_xp_tower() -> tuple[tuple[int, int, int], dict[tuple[int, int, int], BlockSpec]]:
    sx, sy, sz = 17, 31, 17
    grid: dict[tuple[int, int, int], BlockSpec] = {}

    # 1. Ground-Level Killing & Loot Pavilion (x = 4..12, z = 4..12, y = 0..5)
    for x in range(4, 13):
        for z in range(4, 13):
            on_edge = x in (4, 12) or z in (4, 12)
            grid[(x, 0, z)] = blk("deepslate_tiles") if on_edge else (
                blk("polished_deepslate") if (x + z) % 2 == 0 else blk("stone_bricks")
            )
    # Corner Dark Oak Pavilion Columns + Lanterns + Open Archway sides for safe 360-degree access
    for cx in (4, 12):
        for cz in (4, 12):
            for y in range(1, 5):
                grid[(cx, y, cz)] = blk("dark_oak_log", axis="y")
            grid[(cx, 5, cz)] = blk("deepslate_tiles")
            grid[(cx, 6, cz)] = blk("lantern", hanging="false", waterlogged="false")
    for x in range(5, 12):
        grid[(x, 4, 4)] = blk("stripped_cherry_log", axis="x")
        grid[(x, 4, 12)] = blk("stripped_cherry_log", axis="x")
        grid[(x, 5, 4)] = blk("deepslate_tile_stairs", facing="south", half="bottom", shape="straight", waterlogged="false")
        grid[(x, 5, 12)] = blk("deepslate_tile_stairs", facing="north", half="bottom", shape="straight", waterlogged="false")
    for z in range(5, 12):
        grid[(4, 4, z)] = blk("stripped_cherry_log", axis="z")
        grid[(12, 4, z)] = blk("stripped_cherry_log", axis="z")
        grid[(4, 5, z)] = blk("deepslate_tile_stairs", facing="east", half="bottom", shape="straight", waterlogged="false")
        grid[(12, 5, z)] = blk("deepslate_tile_stairs", facing="west", half="bottom", shape="straight", waterlogged="false")
    # Pavilion Ceiling (y = 5, x = 5..11, z = 5..11, keeping center 2x2 drop chute open!)
    for x in range(5, 12):
        for z in range(5, 12):
            if 7 <= x <= 8 and 7 <= z <= 8:
                continue
            grid[(x, 5, z)] = blk("cherry_planks")
    for lx, lz in ((5, 5), (11, 5), (5, 11), (11, 11)):
        grid[(lx, 4, lz)] = blk("lantern", hanging="true", waterlogged="false")

    # 2. 2x2 Hopper Killing Floor (x = 7..8, z = 7..8) + 2 Output Double Chests!
    # Hoppers at y = 1 feed South into Double Chest at (7..8, 1, 9) and North into (7..8, 1, 6)!
    grid[(7, 1, 7)] = blk("hopper", enabled="true", facing="north")
    grid[(8, 1, 7)] = blk("hopper", enabled="true", facing="north")
    grid[(7, 1, 8)] = blk("hopper", enabled="true", facing="south")
    grid[(8, 1, 8)] = blk("hopper", enabled="true", facing="south")
    place_double_chest_ns(grid, 7, 1, 6, facing="north")
    place_double_chest_ns(grid, 7, 1, 9, facing="south")
    # Bottom slabs directly on top of hoppers (y = 2) -> safe 0.5-block melee slit at y = 2.5!
    for hx in (7, 8):
        for hz in (7, 8):
            grid[(hx, 2, hz)] = blk("deepslate_tile_slab", type="bottom", waterlogged="false")
    # Utility Crafting Table & Barrel inside killing pavilion
    grid[(5, 1, 8)] = blk("crafting_table")
    grid[(11, 1, 8)] = blk("barrel", facing="west", open="false")

    # 3. 2x2 Enclosed Drop Chute (y = 3..22, walls at x=6,9 and z=6,9)
    # Bottom row at y = 3 is white_stained_glass on North/South faces so you see mobs clearly,
    # leaving the 0.5-block gap at y = 2 open to swing at mobs' feet safely!
    for y in range(3, 23):
        for x in range(6, 10):
            for z in range(6, 10):
                if 7 <= x <= 8 and 7 <= z <= 8:
                    continue  # Open 2x2 drop shaft!
                if (x in (6, 9)) and (z in (6, 9)):
                    grid[(x, y, z)] = blk("dark_oak_log", axis="y")
                elif y == 3:
                    grid[(x, y, z)] = blk("cherry_slab", type="top", waterlogged="false")
                elif y % 5 == 0:
                    grid[(x, y, z)] = blk("stripped_cherry_log", axis="x" if z in (6, 9) else "z")
                else:
                    grid[(x, y, z)] = blk("calcite") if (x + y + z) % 2 == 0 else blk("deepslate_tiles")
    # Decorative mid-tower Pagoda skirt at y = 13 (breaks up tall shaft silhouette!)
    for x in range(5, 12):
        grid[(x, 13, 5)] = blk("deepslate_tile_stairs", facing="south", half="bottom", shape="straight", waterlogged="false")
        grid[(x, 13, 11)] = blk("deepslate_tile_stairs", facing="north", half="bottom", shape="straight", waterlogged="false")
    for z in range(6, 11):
        grid[(5, 13, z)] = blk("deepslate_tile_stairs", facing="east", half="bottom", shape="straight", waterlogged="false")
        grid[(11, 13, z)] = blk("deepslate_tile_stairs", facing="west", half="bottom", shape="straight", waterlogged="false")

    # 4. Pitch-Black Spawn Room (x = 0..16, z = 0..16, y = 23..27)
    #    Canal Floor at y = 23 (8 blocks from outer wall to shaft edge -> 2-wide water streams!)
    #    4 Corner Spawn Pads at y = 24 (6 x 6 each = 144 dark spawn tiles!)
    for x in range(0, 17):
        for z in range(0, 17):
            if 7 <= x <= 8 and 7 <= z <= 8:
                continue  # 2x2 drop chute opening!
            grid[(x, 23, z)] = blk("deepslate_tiles")
            in_canal = (7 <= x <= 8) or (7 <= z <= 8)
            on_wall = x in (0, 16) or z in (0, 16)
            if not in_canal and not on_wall:
                # 6x6 spawn pads raised 1 block above the water canals (y = 24)
                grid[(x, 24, z)] = blk("stone_bricks")

    # Open Cherry Trapdoors lining all 4 canal edges so mobs pathfind straight into the water!
    for x in range(1, 7):
        grid[(x, 24, 7)] = blk("cherry_trapdoor", facing="south", half="top", open="true", powered="false", waterlogged="false")
        grid[(x, 24, 8)] = blk("cherry_trapdoor", facing="north", half="top", open="true", powered="false", waterlogged="false")
    for x in range(9, 16):
        grid[(x, 24, 7)] = blk("cherry_trapdoor", facing="south", half="top", open="true", powered="false", waterlogged="false")
        grid[(x, 24, 8)] = blk("cherry_trapdoor", facing="north", half="top", open="true", powered="false", waterlogged="false")
    for z in range(1, 7):
        grid[(7, 24, z)] = blk("cherry_trapdoor", facing="east", half="top", open="true", powered="false", waterlogged="false")
        grid[(8, 24, z)] = blk("cherry_trapdoor", facing="west", half="top", open="true", powered="false", waterlogged="false")
    for z in range(9, 16):
        grid[(7, 24, z)] = blk("cherry_trapdoor", facing="east", half="top", open="true", powered="false", waterlogged="false")
        grid[(8, 24, z)] = blk("cherry_trapdoor", facing="west", half="top", open="true", powered="false", waterlogged="false")

    # Light-tight Outer Spawn Room Walls (y = 24..26 — 2 full blocks clear height above y=24 pads!)
    for y in range(24, 27):
        for x in range(0, 17):
            for z in (0, 16):
                grid[(x, y, z)] = blk("dark_oak_log", axis="y") if x in (0, 5, 11, 16) else blk("calcite")
        for z in range(1, 16):
            for x in (0, 16):
                grid[(x, y, z)] = blk("dark_oak_log", axis="y") if z in (5, 11) else blk("calcite")

    # Light-tight Ceiling (y = 27) + Mob-Proof Sakura Pagoda Roof (y = 27..30)
    for x in range(0, 17):
        for z in range(0, 17):
            grid[(x, 27, z)] = blk("deepslate_tiles")
    # Slabbed + Lantern-lit stepped Pagoda Crown so ZERO mobs spawn on top of the tower!
    add_sakura_hip_roof(grid, 0, 16, 0, 16, base_y=28, tiers=2, ridge_lanterns=True)
    for lx, lz in ((2, 2), (14, 2), (2, 14), (14, 14), (8, 2), (8, 14), (2, 8), (14, 8)):
        grid[(lx, 30, lz)] = blk("lantern", hanging="false", waterlogged="false")

    return (sx, sy, sz), grid


# ==============================================================================
# 2. AUTO SUGAR CANE, BAMBOO & CACTUS HARVESTER (19 x 10 x 13)
#    West Wing (x = 1..8): 6-Wide Observer+Piston Sugar Cane + 6-Wide Bamboo Auto-Harvesters
#    East Wing (x = 11..17): 6-Pillar Zero-Redstone Auto Cactus Chamber
#    Setup after printing: pour water into the 6-block recessed canal behind Sugar Cane (z=3, y=0)
#    and plant Sugar Cane, Bamboo, and Cactus on their marked Sand/Dirt slots!
# ==============================================================================

def build_cane_bamboo_cactus() -> tuple[tuple[int, int, int], dict[tuple[int, int, int], BlockSpec]]:
    sx, sy, sz = 19, 10, 13
    grid: dict[tuple[int, int, int], BlockSpec] = {}

    # Base Floor (y = 0)
    for x in range(sx):
        for z in range(sz):
            grid[(x, 0, z)] = blk("deepslate_tiles") if (x in (0, sx - 1) or z in (0, sz - 1)) else (
                blk("polished_deepslate") if (x + z) % 2 == 0 else blk("stone_bricks")
            )

    # Outer Sakura Greenhouse Walls (y = 1..5)
    for y in range(1, 6):
        for x in range(sx):
            for z in (0, sz - 1):
                if z == sz - 1 and x == 9 and y in (1, 2):
                    continue  # Front cherry door
                if x in (0, 5, 9, 13, sx - 1):
                    grid[(x, y, z)] = blk("dark_oak_log", axis="y")
                elif y == 5:
                    grid[(x, y, z)] = blk("stripped_dark_oak_log", axis="x")
                elif y in (2, 3, 4) and x not in (0, 5, 9, 13, sx - 1):
                    grid[(x, y, z)] = blk("white_stained_glass")
                else:
                    grid[(x, y, z)] = blk("calcite")
        for z in range(1, sz - 1):
            for x in (0, sx - 1):
                if z in (4, 8):
                    grid[(x, y, z)] = blk("dark_oak_log", axis="y")
                elif y == 5:
                    grid[(x, y, z)] = blk("stripped_dark_oak_log", axis="z")
                elif y in (2, 3, 4):
                    grid[(x, y, z)] = blk("white_stained_glass")
                else:
                    grid[(x, y, z)] = blk("calcite")
    place_door(grid, 9, 1, sz - 1, facing="north")

    # --- A. NORTH-WEST BANK (x = 2..7, z = 1..5): 6-WIDE AUTO SUGAR CANE HARVESTER ---
    # z = 1: Redstone backing (y=2 stone_bricks + y=3 redstone_wire)
    # z = 2: y=1 stone_bricks (water trench behind sand!), y=2 Piston (south), y=3 Observer (south)
    # z = 3: y=1 SAND (plant Sugar Cane on y=2!) | Open water trench at (2..7, 1, 2)?
    # Even cleaner: water trench at (2..7, 0, 2) directly behind Sand at (2..7, 1, 3)?
    # Wait: Sugar Cane requires water at the SAME Y level as the Sand block!
    # So: Sand at y=1, z=3 -> Water trench at y=1, z=2 (pour water buckets under Pistons!) ->
    # Pistons at y=2, z=2 (facing=south) -> Observers at y=3, z=2 (facing=south) ->
    # Solid block at y=2, z=1 + Redstone Wire at y=3, z=1!
    # Collection Hoppers at y=1, z=4 (facing=east into Double Chest at x=8..9? Facing east -> x=8, z=4..5!)
    for x in range(2, 8):
        # y = 1: Water trough at z = 2 (leave open air for player water buckets; y = 0 & z = 1 sealed!)
        grid[(x, 1, 1)] = blk("stone_bricks")
        grid[(x, 1, 3)] = blk("sand")  # Plant Sugar Cane here!
        grid[(x, 2, 2)] = blk("piston", extended="false", facing="south")
        grid[(x, 3, 2)] = blk("observer", facing="south", powered="false")
        grid[(x, 2, 1)] = blk("stone_bricks")
        e_conn = "side" if x < 7 else "none"
        w_conn = "side" if x > 2 else "none"
        grid[(x, 3, 1)] = blk("redstone_wire", east=e_conn, north="none", power="0", south="side", west=w_conn)
        # Front hopper collection strip (z = 4, y = 1) + glass retaining wall (z = 5, y = 2..4)
        grid[(x, 1, 4)] = blk("hopper", enabled="true", facing="east")
        for gy in (2, 3, 4):
            grid[(x, gy, 5)] = blk("white_stained_glass")
    # End caps on Sugar Cane bay + Double Chest at (8, 1, 4..5)
    for y in (1, 2, 3, 4):
        grid[(1, y, 2)] = blk("stone_bricks")
        grid[(1, y, 3)] = blk("stone_bricks")
        grid[(1, y, 4)] = blk("white_stained_glass")
        grid[(8, y, 2)] = blk("stone_bricks")
        grid[(8, y, 3)] = blk("stone_bricks")
    place_double_chest_ew(grid, 8, 1, 4, facing="east")

    # --- B. SOUTH-WEST BANK (x = 2..7, z = 7..11): 6-WIDE AUTO BAMBOO HARVESTER ---
    # Exact mirror facing North into the central walkway!
    # z = 11: Redstone backing (y=2 stone_bricks + y=3 redstone_wire)
    # z = 10: y=1 stone_bricks, y=2 Piston (facing=north), y=3 Observer (facing=north)
    # z = 9:  y=1 DIRT (plant Bamboo here!)
    # z = 8:  y=1 Collection Hoppers (facing=east into Double Chest at x=8, z=7..8!)
    # z = 7:  y=2..4 Glass splash guard
    for x in range(2, 8):
        grid[(x, 1, 10)] = blk("stone_bricks")
        grid[(x, 1, 9)] = blk("dirt")  # Plant Bamboo here!
        grid[(x, 2, 10)] = blk("piston", extended="false", facing="north")
        grid[(x, 3, 10)] = blk("observer", facing="north", powered="false")
        grid[(x, 2, 11)] = blk("stone_bricks")
        e_conn = "side" if x < 7 else "none"
        w_conn = "side" if x > 2 else "none"
        grid[(x, 3, 11)] = blk("redstone_wire", east=e_conn, north="side", power="0", south="none", west=w_conn)
        grid[(x, 1, 8)] = blk("hopper", enabled="true", facing="east")
        for gy in (2, 3, 4):
            grid[(x, gy, 7)] = blk("white_stained_glass")
    for y in (1, 2, 3, 4):
        grid[(1, y, 9)] = blk("stone_bricks")
        grid[(1, y, 8)] = blk("white_stained_glass")
        grid[(8, y, 9)] = blk("stone_bricks")
    place_double_chest_ew(grid, 8, 1, 7, facing="east")

    # --- C. EAST WING (x = 11..17, z = 2..10): ZERO-REDSTONE 6-PILLAR AUTO CACTUS CHAMBER ---
    # Full Hopper floor at y = 1 (x = 12..16, z = 3..9) feeding West into Double Chest at (11, 1, 5..6)!
    for z in range(3, 10):
        for x in range(12, 17):
            if x == 12:
                face = "west" if z in (5, 6) else ("south" if z < 5 else "north")
            else:
                face = "west"
            grid[(x, 1, z)] = blk("hopper", enabled="true", facing=face)
    place_double_chest_ew(grid, 11, 1, 5, facing="west")
    # 6 Sand pedestals at y = 2 (spaced 2 apart so NO solid block touches cactus base at y = 3!)
    cactus_spots = [(13, 4), (15, 4), (13, 6), (15, 6), (13, 8), (15, 8)]
    for cx, cz in cactus_spots:
        grid[(cx, 2, cz)] = blk("sand")  # Plant Cactus at y = 3!
    # Breaking Cherry Fences suspended at y = 4 directly between cactus columns (at x=14, z=4,6,8)
    # Whenever any cactus grows to height 2 (y = 4), it pops immediately into the hopper floor!
    for cz in (4, 6, 8):
        grid[(14, 4, cz)] = blk("cherry_fence")
        grid[(14, 5, cz)] = blk("stripped_cherry_log", axis="z")
    # Glass enclosure around Cactus Chamber (so popped cactus drops stay inside the hopper basin!)
    for y in (2, 3, 4):
        for x in range(11, 18):
            grid[(x, y, 2)] = blk("white_stained_glass")
            grid[(x, y, 10)] = blk("white_stained_glass")
        for z in range(3, 10):
            if z not in (5, 6):
                grid[(11, y, z)] = blk("white_stained_glass")
            grid[(17, y, z)] = blk("white_stained_glass")

    # Warm Interior Lanterns & Utility Crafting Table + Barrels along central aisle (x = 9..10)
    grid[(10, 1, 1)] = blk("crafting_table")
    grid[(11, 1, 1)] = blk("barrel", facing="south", open="false")
    grid[(10, 4, 6)] = blk("lantern", hanging="true", waterlogged="false")
    grid[(5, 4, 6)] = blk("lantern", hanging="true", waterlogged="false")
    # Ceiling planks at y = 5 over central aisle so hanging lanterns attach cleanly
    for x in range(1, sx - 1):
        for z in range(1, sz - 1):
            grid[(x, 5, z)] = blk("cherry_planks") if (x + z) % 2 == 0 else blk("stripped_cherry_log", axis="x")

    add_sakura_hip_roof(grid, 0, sx - 1, 0, sz - 1, base_y=6, tiers=3, ridge_lanterns=True)
    return (sx, sy, sz), grid


# ==============================================================================
# 3. AUTO PUMPKIN & MELON FARM + NETHER WART & MUSHROOM CELLAR (19 x 12 x 13)
#    Ground Floor (y = 5): Zero-Clock Observer-on-Stem Pumpkin (North) & Melon (South) banks!
#    Underground Cellar (y = 0..4): Pitch-shaded Soul Sand Nether Wart beds + Mushroom shelves!
#    Setup after printing: pour 1 water bucket under each Cherry Trapdoor in Pumpkin/Melon beds,
#    hoe the even-X Stem dirt tiles and plant Pumpkin/Melon seeds, and plant Nether Wart on Soul Sand!
# ==============================================================================

def build_pumpkin_melon_wart() -> tuple[tuple[int, int, int], dict[tuple[int, int, int], BlockSpec]]:
    sx, sy, sz = 19, 12, 13
    grid: dict[tuple[int, int, int], BlockSpec] = {}

    # 1. Underground Nether Wart & Mushroom Cellar (x = 1..17, z = 1..11, y = 0..4)
    for x in range(1, sx - 1):
        for z in range(1, sz - 1):
            grid[(x, 0, z)] = blk("deepslate_tiles") if (x in (1, sx - 2) or z in (1, sz - 2)) else blk("polished_deepslate")
    for y in range(1, 5):
        for x in range(1, sx - 1):
            for z in (1, sz - 2):
                grid[(x, y, z)] = blk("dark_oak_log", axis="y") if x in (1, 6, 12, sx - 2) else blk("stone_bricks")
        for z in range(2, sz - 2):
            for x in (1, sx - 2):
                grid[(x, y, z)] = blk("dark_oak_log", axis="y") if z == 6 else blk("stone_bricks")
    # Two Soul Sand Nether Wart Beds (x = 2..7, z = 3..4 & z = 8..9 -> 24 Soul Sand tiles!)
    for x in range(2, 8):
        for z in (3, 4, 8, 9):
            grid[(x, 1, z)] = blk("soul_sand")
    # Shaded Podzol Mushroom Garden Beds (x = 10..15, z = 3..4 & z = 8..9 -> 24 Podzol tiles!)
    for x in range(10, 16):
        for z in (3, 4, 8, 9):
            grid[(x, 1, z)] = blk("podzol", snowy="false")
    # Cellar Brewing Stand, Cauldron, Double Chest & Barrels
    grid[(2, 1, 6)] = blk("brewing_stand", has_bottle_0="false", has_bottle_1="false", has_bottle_2="false")
    grid[(3, 1, 6)] = blk("cauldron")
    place_double_chest_ns(grid, 5, 1, 6, facing="north")
    grid[(8, 1, 6)] = blk("barrel", facing="up", open="false")
    # Dim safe lanterns (keeps mobs out while letting mushrooms grow on Podzol at any light level!)
    grid[(2, 3, 6)] = blk("lantern", hanging="false", waterlogged="false")
    grid[(10, 3, 6)] = blk("lantern", hanging="false", waterlogged="false")
    grid[(2, 2, 6)] = blk("stone_bricks")
    grid[(10, 2, 6)] = blk("stone_bricks")

    # 2. Ground Surface Floor (y = 4) + Cellar Staircase at East end (x = 16, z = 5..8)
    for x in range(sx):
        for z in range(sz):
            grid[(x, 4, z)] = blk("deepslate_tiles") if (x in (0, sx - 1) or z in (0, sz - 1)) else (
                blk("polished_deepslate") if (x + z) % 2 == 0 else blk("stone_bricks")
            )
    # Cut cellar stairwell at x = 16, z = 5..8 descending North!
    for step_i, sz_step in enumerate((8, 7, 6, 5)):
        grid.pop((16, 4, sz_step), None)
        sy_step = 3 - step_i
        if sy_step >= 1:
            grid[(16, sy_step, sz_step)] = blk("cherry_stairs", facing="south", half="bottom", shape="straight", waterlogged="false")
    grid[(16, 1, 5)] = blk("cherry_stairs", facing="south", half="bottom", shape="straight", waterlogged="false")
    for fz in (5, 6, 7):
        grid[(15, 5, fz)] = blk("cherry_fence")

    # 3. Ground Floor Sakura Pavilion Walls (y = 5..8)
    for y in range(5, 9):
        for x in range(sx):
            for z in (0, sz - 1):
                if z == sz - 1 and x == 9 and y in (5, 6):
                    continue
                if x in (0, 5, 9, 13, sx - 1):
                    grid[(x, y, z)] = blk("dark_oak_log", axis="y")
                elif y == 8:
                    grid[(x, y, z)] = blk("stripped_dark_oak_log", axis="x")
                elif y in (6, 7):
                    grid[(x, y, z)] = blk("white_stained_glass")
                else:
                    grid[(x, y, z)] = blk("calcite")
        for z in range(1, sz - 1):
            for x in (0, sx - 1):
                if z in (4, 8):
                    grid[(x, y, z)] = blk("dark_oak_log", axis="y")
                elif y == 8:
                    grid[(x, y, z)] = blk("stripped_dark_oak_log", axis="z")
                elif y in (6, 7):
                    grid[(x, y, z)] = blk("white_stained_glass")
                else:
                    grid[(x, y, z)] = blk("calcite")
    place_door(grid, 9, 5, sz - 1, facing="north")

    # 4. ZERO-CLOCK AUTOMATIC PUMPKIN BANK (North: x = 2..12, z = 1..4)
    #    Alternating Stem (even x: 2,4,6,8,10,12) & Fruit (odd x: 3,5,7,9,11) on z = 3!
    #    Observers at (even x, y=6, z=2) watch Stems; Pistons at (odd x, y=6, z=2) push Fruits
    #    South into Hopper line at (x=2..12, y=5, z=4) -> Double Chest at (13, 5, 4..5)!
    for x in range(2, 13):
        grid[(x, 5, 1)] = blk("stone_bricks")
        grid[(x, 5, 2)] = blk("stone_bricks")
        grid[(x, 5, 3)] = blk("dirt") if x % 2 == 0 else blk("grass_block", snowy="false")
        if x % 2 == 0:
            grid[(x, 6, 2)] = blk("observer", facing="south", powered="false")
        else:
            grid[(x, 6, 2)] = blk("piston", extended="false", facing="south")
        e_c = "side" if x < 12 else "none"
        w_c = "side" if x > 2 else "none"
        grid[(x, 6, 1)] = blk("redstone_wire", east=e_c, north="none", power="0", south="side", west=w_c)
        grid[(x, 5, 4)] = blk("hopper", enabled="true", facing="east")
        grid[(x, 7, 3)] = blk("white_stained_glass")  # Keeps drops popping cleanly into hoppers!
    # Hydration trapdoor basin right beside North bank at (7, 5, 2) replaced? Keep (7, 4, 3) water under dirt!
    # Actually place 2 top-trapdoor hydration basins at (4, 5, 2) and (10, 5, 2) directly behind stems!
    for hx in (4, 10):
        grid[(hx, 5, 2)] = blk("cherry_trapdoor", facing="north", half="top", open="false", powered="false", waterlogged="false")
    place_double_chest_ew(grid, 13, 5, 4, facing="east")

    # 5. ZERO-CLOCK AUTOMATIC MELON BANK (South: x = 2..12, z = 8..11) — Exact Mirror!
    for x in range(2, 13):
        grid[(x, 5, 11)] = blk("stone_bricks")
        grid[(x, 5, 10)] = blk("stone_bricks")
        grid[(x, 5, 9)] = blk("dirt") if x % 2 == 0 else blk("grass_block", snowy="false")
        if x % 2 == 0:
            grid[(x, 6, 10)] = blk("observer", facing="north", powered="false")
        else:
            grid[(x, 6, 10)] = blk("piston", extended="false", facing="north")
        e_c = "side" if x < 12 else "none"
        w_c = "side" if x > 2 else "none"
        grid[(x, 6, 11)] = blk("redstone_wire", east=e_c, north="side", power="0", south="none", west=w_c)
        grid[(x, 5, 8)] = blk("hopper", enabled="true", facing="east")
        grid[(x, 7, 9)] = blk("white_stained_glass")
    for hx in (4, 10):
        grid[(hx, 5, 10)] = blk("cherry_trapdoor", facing="south", half="top", open="false", powered="false", waterlogged="false")
    place_double_chest_ew(grid, 13, 5, 8, facing="east")

    # Ceiling & Hanging Lanterns (y = 8 ceiling, y = 7 lanterns)
    for x in range(1, sx - 1):
        for z in range(1, sz - 1):
            grid[(x, 8, z)] = blk("cherry_planks") if (x + z) % 2 == 0 else blk("stripped_cherry_log", axis="x")
    for lx in (4, 9, 14):
        grid[(lx, 7, 6)] = blk("lantern", hanging="true", waterlogged="false")

    add_sakura_hip_roof(grid, 0, sx - 1, 0, sz - 1, base_y=9, tiers=2, ridge_lanterns=True)
    return (sx, sy, sz), grid


# ==============================================================================
# 4. 16-FURNACE SAKURA SUPER SMELTER & AUTO-FUEL ARRAY (21 x 10 x 11)
#    16 Furnaces fed by twin Powered-Rail Hopper Minecart tracks (ZERO locked hoppers!)
#    Setup after printing: place 1 Hopper Minecart on the Top Rail (Items) and 1 on the
#    Back Rail (Fuel), load the Input Double Chests on the East end, and watch stacks melt!
#    Flip the West XP-Lock Lever when you want to harvest stored Furnace XP!
# ==============================================================================

def build_super_smelter() -> tuple[tuple[int, int, int], dict[tuple[int, int, int], BlockSpec]]:
    sx, sy, sz = 21, 10, 11
    grid: dict[tuple[int, int, int], BlockSpec] = {}

    # Floor (y = 0)
    for x in range(sx):
        for z in range(sz):
            grid[(x, 0, z)] = blk("deepslate_tiles") if (x in (0, sx - 1) or z in (0, sz - 1)) else (
                blk("polished_deepslate") if (x + z) % 2 == 0 else blk("stone_bricks")
            )

    # Sakura Forge Pavilion Walls (y = 1..5)
    for y in range(1, 6):
        for x in range(sx):
            for z in (0, sz - 1):
                if z == sz - 1 and x == 10 and y in (1, 2):
                    continue
                if x in (0, 5, 10, 15, sx - 1):
                    grid[(x, y, z)] = blk("dark_oak_log", axis="y")
                elif y == 5:
                    grid[(x, y, z)] = blk("stripped_dark_oak_log", axis="x")
                elif y in (2, 3) and z == sz - 1 and x not in (0, 5, 10, 15, sx - 1):
                    grid[(x, y, z)] = blk("white_stained_glass")
                else:
                    grid[(x, y, z)] = blk("calcite")
        for z in range(1, sz - 1):
            for x in (0, sx - 1):
                if z in (3, 7):
                    grid[(x, y, z)] = blk("dark_oak_log", axis="y")
                elif y == 5:
                    grid[(x, y, z)] = blk("stripped_dark_oak_log", axis="z")
                elif y in (2, 3):
                    grid[(x, y, z)] = blk("white_stained_glass")
                else:
                    grid[(x, y, z)] = blk("calcite")
    place_door(grid, 10, 1, sz - 1, facing="north")

    # 16-Furnace Array (x = 3..18, z = 5, y = 2, facing South!)
    for x in range(3, 19):
        # Output Hopper underneath (y = 1, z = 5, pointing West toward Output Chests!)
        grid[(x, 1, 5)] = blk("hopper", enabled="true", facing="west")
        # Furnace (y = 2, z = 5, facing South!)
        grid[(x, 2, 5)] = blk("furnace", facing="south", lit="false")
        # Top Input Hopper (y = 3, z = 5, pointing Down into Furnace!)
        grid[(x, 3, 5)] = blk("hopper", enabled="true", facing="down")
        # Back Fuel Hopper (y = 2, z = 4, pointing South into back of Furnace!)
        grid[(x, 2, 4)] = blk("hopper", enabled="true", facing="south")
        # Top Item Rail (y = 4, z = 5) & Back Fuel Rail (y = 3, z = 4)
        grid[(x, 4, 5)] = blk("powered_rail", powered="false", shape="east_west", waterlogged="false")
        grid[(x, 3, 4)] = blk("powered_rail", powered="false", shape="east_west", waterlogged="false")

    # End bumper blocks for both rails at x = 2 (West bumper) & x = 19 (East loading station)
    grid[(2, 4, 5)] = blk("stone_bricks")
    grid[(2, 3, 4)] = blk("stone_bricks")
    grid[(19, 4, 5)] = blk("powered_rail", powered="false", shape="east_west", waterlogged="false")
    grid[(19, 3, 4)] = blk("powered_rail", powered="false", shape="east_west", waterlogged="false")
    # Solid supports under x = 19 loading rails (not hoppers!)
    grid[(19, 3, 5)] = blk("stone_bricks")
    grid[(19, 2, 4)] = blk("stone_bricks")

    # ZERO-LOCKING Redstone Blocks powering both rail lines cleanly!
    # Top rail (y=4, z=5) powered from ABOVE at y=5, z=5 (2 blocks from y=3 hoppers -> zero lock!)
    # Fuel rail (y=3, z=4) powered from BEHIND at y=3, z=3 (diagonal from y=2, z=4 hoppers -> zero lock!)
    for px in (6, 14):
        grid[(px, 5, 5)] = blk("redstone_block")
        grid[(px, 3, 3)] = blk("redstone_block")

    # East End Loading Station (x = 19): Hopper Minecarts glide directly under these Barrels & pull items!
    #   Top Rail (19, 4, 5) pulls Ore/Sand from Smelt Input Barrel at (19, 5, 5)
    #   Back Rail (19, 3, 4) pulls Coal/Bamboo from Fuel Input Barrel at (19, 4, 4)
    grid[(19, 5, 5)] = blk("barrel", facing="south", open="false")
    grid[(19, 4, 4)] = blk("barrel", facing="west", open="false")
    # Convenient 2-step cherry stair on East end (x = 19, z = 6..7) to reach both Input Barrels easily!
    grid[(19, 1, 7)] = blk("cherry_stairs", facing="north", half="bottom", shape="straight", waterlogged="false")
    grid[(19, 2, 6)] = blk("cherry_stairs", facing="north", half="bottom", shape="straight", waterlogged="false")
    grid[(19, 1, 6)] = blk("stone_bricks")

    # West End Output Collection Bank (x = 1..2, z = 5..6, y = 1..2)
    grid[(2, 1, 5)] = blk("hopper", enabled="true", facing="west")
    place_double_chest_ew(grid, 1, 1, 5, facing="east")
    # XP-Lock Lever on West wall beside output hopper (flip ON to lock hopper & collect Furnace XP!)
    grid[(2, 2, 6)] = blk("lever", face="wall", facing="south", powered="false")
    grid[(2, 2, 5)] = blk("chiseled_stone_bricks")

    # Front Sakura Work Counter & Staging Barrels (z = 8..9)
    grid[(3, 1, 9)] = blk("crafting_table")
    grid[(4, 1, 9)] = blk("blast_furnace", facing="north", lit="false")
    grid[(5, 1, 9)] = blk("smoker", facing="north", lit="false")
    for bx in (15, 16, 17, 18):
        grid[(bx, 1, 9)] = blk("barrel", facing="north", open="false")

    # Ceiling Beams (y = 5, keeping redstone blocks at (6,5,5) & (14,5,5) and fuel hopper at (19,5,4))
    for x in range(1, sx - 1):
        for z in range(1, sz - 1):
            if (x, 5, z) not in grid:
                grid[(x, 5, z)] = blk("cherry_planks") if (x + z) % 2 == 0 else blk("stripped_cherry_log", axis="x")
    for lx in (4, 10, 16):
        grid[(lx, 4, 8)] = blk("lantern", hanging="true", waterlogged="false")

    add_sakura_hip_roof(grid, 0, sx - 1, 0, sz - 1, base_y=6, tiers=3, ridge_lanterns=True)
    return (sx, sy, sz), grid


# ==============================================================================
# 5. EASY VILLAGERS IRON & EMERALD FACTORY HALL (19 x 10 x 15)
#    16 Pre-Plumbed Hopper Bays (8 West = Iron Farms, 8 East = Auto-Traders / Breeders / Farmers!)
#    Drop your Easy Villagers blocks directly onto the marked Hoppers — every Iron Ingot, Poppy,
#    Crop & Emerald drains automatically into Double Chests + Storage Barrels!
# ==============================================================================

def build_villager_factory() -> tuple[tuple[int, int, int], dict[tuple[int, int, int], BlockSpec]]:
    sx, sy, sz = 19, 10, 15
    grid: dict[tuple[int, int, int], BlockSpec] = {}

    # Floor (y = 0)
    for x in range(sx):
        for z in range(sz):
            if x in (0, sx - 1) or z in (0, sz - 1):
                mat = blk("deepslate_tiles")
            elif 8 <= x <= 10:
                mat = blk("cherry_planks") if (x + z) % 2 == 0 else blk("stripped_cherry_log", axis="z")
            else:
                mat = blk("polished_deepslate") if (x + z) % 2 == 0 else blk("stone_bricks")
            grid[(x, 0, z)] = mat

    # Walls (y = 1..5)
    for y in range(1, 6):
        for x in range(sx):
            for z in (0, sz - 1):
                if z == sz - 1 and x == 9 and y in (1, 2):
                    continue
                if x in (0, 5, 9, 13, sx - 1):
                    grid[(x, y, z)] = blk("dark_oak_log", axis="y")
                elif y == 5:
                    grid[(x, y, z)] = blk("stripped_dark_oak_log", axis="x")
                elif y in (2, 3) and x not in (0, 5, 9, 13, sx - 1):
                    grid[(x, y, z)] = blk("white_stained_glass_pane")
                else:
                    grid[(x, y, z)] = blk("calcite")
        for z in range(1, sz - 1):
            for x in (0, sx - 1):
                if z in (4, 7, 10):
                    grid[(x, y, z)] = blk("dark_oak_log", axis="y")
                elif y == 5:
                    grid[(x, y, z)] = blk("stripped_dark_oak_log", axis="z")
                elif y in (2, 3):
                    grid[(x, y, z)] = blk("white_stained_glass_pane")
                else:
                    grid[(x, y, z)] = blk("calcite")
    place_door(grid, 9, 1, sz - 1, facing="north")

    # WEST WING (x = 2..5, z = 2..12): 8 EASY VILLAGERS IRON FARM HOPPER BAYS!
    # Place Easy Villagers Iron Farm blocks directly on top of the 8 Hoppers at (3, 1, z) & (5, 1, z)!
    # Hoppers drain into 4 Double Chests along x = 2 and x = 6!
    for z_pair in (2, 5, 8, 11):
        # Outer bank (x = 3 -> drains West into Double Chest at x = 2)
        grid[(3, 1, z_pair)] = blk("hopper", enabled="true", facing="west")
        grid[(3, 1, z_pair + 1)] = blk("hopper", enabled="true", facing="west")
        place_double_chest_ew(grid, 2, 1, z_pair, facing="east")
        # Overhead labeling/overflow barrels at y = 4
        grid[(2, 4, z_pair)] = blk("barrel", facing="east", open="false")
        grid[(2, 4, z_pair + 1)] = blk("barrel", facing="east", open="false")

    # EAST WING (x = 13..16, z = 2..12): 8 EASY VILLAGERS AUTO-TRADER / FARMER / BREEDER BAYS!
    for z_pair in (2, 5, 8, 11):
        # Outer bank (x = 15 -> drains East into Double Chest at x = 16)
        grid[(15, 1, z_pair)] = blk("hopper", enabled="true", facing="east")
        grid[(15, 1, z_pair + 1)] = blk("hopper", enabled="true", facing="east")
        place_double_chest_ew(grid, 16, 1, z_pair, facing="west")
        grid[(16, 4, z_pair)] = blk("barrel", facing="west", open="false")
        grid[(16, 4, z_pair + 1)] = blk("barrel", facing="west", open="false")

    # North Center Master Sorting & Crafting Altar (x = 6..12, z = 1)
    grid[(6, 1, 1)] = blk("chiseled_stone_bricks")  # Swap for Storage Drawers Controller!
    grid[(7, 1, 1)] = blk("crafting_table")
    grid[(8, 1, 1)] = blk("anvil", facing="south")
    grid[(9, 1, 1)] = blk("ender_chest", facing="south", waterlogged="false")
    grid[(10, 1, 1)] = blk("lectern", facing="south", has_book="false", powered="false")
    grid[(11, 1, 1)] = blk("composter", level="0")
    grid[(12, 1, 1)] = blk("chiseled_stone_bricks")  # Swap for Sophisticated Controller!

    # Warm Carpet & Glowstone center aisle
    for lz in (4, 8, 12):
        grid[(9, 0, lz)] = blk("glowstone")
        grid[(9, 1, lz)] = blk("pink_carpet") if lz != 8 else blk("white_carpet")

    # Ceiling & Hanging Lanterns
    for x in range(1, sx - 1):
        for z in range(1, sz - 1):
            grid[(x, 5, z)] = blk("cherry_planks") if (x + z) % 2 == 0 else blk("stripped_cherry_log", axis="x")
    for lx, lz in ((5, 4), (13, 4), (5, 10), (13, 10), (9, 7)):
        grid[(lx, 4, lz)] = blk("lantern", hanging="true", waterlogged="false")

    add_sakura_hip_roof(grid, 0, sx - 1, 0, sz - 1, base_y=6, tiers=3, ridge_lanterns=True)
    return (sx, sy, sz), grid


# ==============================================================================
# 6. AUTO HONEY, HONEYCOMB & BONE MEAL GREENHOUSE (17 x 10 x 15)
#    North Wing: 4 Automated Beehives (5-signal Comparator -> Overhead Dispenser -> Hopper Chest!)
#                Load Dispensers with Shears (Honeycomb) or Glass Bottles (Honey) & bring Bees!
#    Center: Sunlit Flower & Moss Pollinator Garden
#    South Wing: 4 Auto-Composter Bone Meal Towers (Input Chest -> Composter -> Bone Meal Chest!)
# ==============================================================================

def build_honey_bonemeal_greenhouse() -> tuple[tuple[int, int, int], dict[tuple[int, int, int], BlockSpec]]:
    sx, sy, sz = 17, 10, 15
    grid: dict[tuple[int, int, int], BlockSpec] = {}

    # Floor (y = 0)
    for x in range(sx):
        for z in range(sz):
            if x in (0, sx - 1) or z in (0, sz - 1):
                mat = blk("deepslate_tiles")
            elif 2 <= x <= 14 and 6 <= z <= 9:
                mat = blk("moss_block") if (x + z) % 3 == 0 else blk("grass_block", snowy="false")
            else:
                mat = blk("polished_deepslate") if (x + z) % 2 == 0 else blk("cherry_planks")
            grid[(x, 0, z)] = mat

    # Sunlit Sakura Glass Greenhouse Walls (y = 1..5)
    for y in range(1, 6):
        for x in range(sx):
            for z in (0, sz - 1):
                if z == sz - 1 and x == 8 and y in (1, 2):
                    continue
                if x in (0, 4, 8, 12, sx - 1):
                    grid[(x, y, z)] = blk("dark_oak_log", axis="y")
                elif y == 5:
                    grid[(x, y, z)] = blk("stripped_cherry_log", axis="x")
                elif y >= 2:
                    grid[(x, y, z)] = blk("white_stained_glass")
                else:
                    grid[(x, y, z)] = blk("calcite")
        for z in range(1, sz - 1):
            for x in (0, sx - 1):
                if z in (4, 8, 11):
                    grid[(x, y, z)] = blk("dark_oak_log", axis="y")
                elif y == 5:
                    grid[(x, y, z)] = blk("stripped_cherry_log", axis="z")
                elif y >= 2:
                    grid[(x, y, z)] = blk("white_stained_glass")
                else:
                    grid[(x, y, z)] = blk("calcite")
    place_door(grid, 8, 1, sz - 1, facing="north")

    # NORTH WING: 4 AUTOMATED BEEHIVES (spaced 3 apart at x = 3, 6, 9, 12 -> ZERO crosstalk!)
    # Each Beehive at (bx, 2, 4) facing South:
    #   - Dispenser directly above at (bx, 3, 4) facing DOWN (load Shears or Glass Bottles!)
    #   - Hopper directly below at (bx, 1, 4) + front Hopper at (bx, 1, 5) draining into Collection Line!
    #   - Comparator behind hive at (bx, 2, 3) reading honey_level (1..5):
    #     5-dust path: (bx,2,2)[5] -> (bx,2,1)[4] -> (bx+1,2,1)[3] -> (bx+1,2,2)[2] -> (bx+1,3,3)[1]
    #     powers solid block (bx, 3, 3) directly behind Dispenser (bx, 3, 4)!
    #     Triggers ONLY when honey_level == 5!
    for x in range(2, 15):
        # Continuous hopper line at z = 4 and z = 5 feeding East to Double Chest at (15, 1, 4..5)
        grid[(x, 1, 4)] = blk("hopper", enabled="true", facing="east")
        grid[(x, 1, 5)] = blk("hopper", enabled="true", facing="east")
    place_double_chest_ew(grid, 15, 1, 4, facing="west")

    for bx in (3, 6, 9, 12):
        # Supporting base blocks for Comparator & 5-dust loop
        for dx in (0, 1):
            for dz in (1, 2, 3):
                grid[(bx + dx, 1, dz)] = blk("stone_bricks")
        # Beehive + Overhead Dispenser
        grid[(bx, 2, 4)] = blk("beehive", facing="south", honey_level="0")
        grid[(bx, 3, 4)] = blk("dispenser", facing="down", triggered="false")
        # Comparator reading Beehive at (bx, 2, 4) -> outputs North to (bx, 2, 2)
        grid[(bx, 2, 3)] = blk("comparator", facing="south", mode="compare", powered="false")
        # Exact 5-dust signal path (only reaches Dispenser when honey_level == 5!)
        grid[(bx, 2, 2)] = blk("redstone_wire", east="none", north="side", power="0", south="side", west="none")
        grid[(bx, 2, 1)] = blk("redstone_wire", east="side", north="none", power="0", south="side", west="none")
        grid[(bx + 1, 2, 1)] = blk("redstone_wire", east="none", north="none", power="0", south="side", west="side")
        grid[(bx + 1, 2, 2)] = blk("redstone_wire", east="none", north="side", power="0", south="up", west="none")
        grid[(bx + 1, 2, 3)] = blk("stone_bricks")
        grid[(bx + 1, 3, 3)] = blk("redstone_wire", east="none", north="side", power="0", south="none", west="side")
        grid[(bx, 3, 3)] = blk("stone_bricks")  # Powered block triggering Dispenser at (bx, 3, 4)!

    # Pollinator Flowers right in front of the Beehives (z = 6..8) — bees pollinate instantly!
    flower_types = ["pink_tulip", "cherry_sapling", "oxeye_daisy", "allium", "poppy", "cornflower"]
    for i, fx in enumerate(range(3, 14)):
        f_name = flower_types[i % len(flower_types)]
        if f_name != "cherry_sapling":
            grid[(fx, 1, 7)] = blk(f_name)
        else:
            grid[(fx, 1, 7)] = blk("pink_tulip")
        if fx % 2 == 0:
            grid[(fx, 1, 8)] = blk("pink_tulip")

    # SOUTH WING (z = 11..12): 4 AUTO-COMPOSTER BONE MEAL TOWERS!
    # West Pair (x = 2..3) & East Pair (x = 13..14):
    #   y = 4: Input Double Chest (dump excess seeds, leaves, poppies, moss!)
    #   y = 3: Hopper (down) -> y = 2: Composter -> y = 1: Hopper (down) -> Output Double Chest!
    for base_x in (2, 13):
        # Output Double Chest at y = 1, z = 12 (facing north into greenhouse)
        place_double_chest_ns(grid, base_x, 1, 12, facing="north")
        for dx in (0, 1):
            grid[(base_x + dx, 1, 11)] = blk("hopper", enabled="true", facing="south")
            grid[(base_x + dx, 2, 11)] = blk("composter", level="0")
            grid[(base_x + dx, 3, 11)] = blk("hopper", enabled="true", facing="down")
        place_double_chest_ns(grid, base_x, 4, 11, facing="north")

    # Center Greenhouse Lanterns & Crafting Table
    grid[(6, 1, 12)] = blk("crafting_table")
    grid[(10, 1, 12)] = blk("barrel", facing="north", open="false")

    # Sunlit Glass Skylight Roof (keeps Bees safely inside while bathing flowers in daylight!)
    for x in range(1, sx - 1):
        for z in range(1, sz - 1):
            if x in (4, 8, 12) or z in (4, 10):
                grid[(x, 5, z)] = blk("stripped_cherry_log", axis="x" if z in (4, 10) else "z")
            else:
                grid[(x, 5, z)] = blk("white_stained_glass")
    for lx, lz in ((4, 6), (12, 6), (8, 10)):
        grid[(lx, 4, lz)] = blk("lantern", hanging="true", waterlogged="false")

    # Trim Sakura Pagoda Eaves framing the glass skylight (tiers=2 around perimeter, glass skylight open!)
    for x in range(0, sx):
        grid[(x, 6, 0)] = blk("deepslate_tile_stairs", facing="south", half="bottom", shape="straight", waterlogged="false")
        grid[(x, 6, sz - 1)] = blk("deepslate_tile_stairs", facing="north", half="bottom", shape="straight", waterlogged="false")
    for z in range(1, sz - 1):
        grid[(0, 6, z)] = blk("deepslate_tile_stairs", facing="east", half="bottom", shape="straight", waterlogged="false")
        grid[(sx - 1, 6, z)] = blk("deepslate_tile_stairs", facing="west", half="bottom", shape="straight", waterlogged="false")
    for cx, cz in ((0, 0), (sx - 1, 0), (0, sz - 1), (sx - 1, sz - 1)):
        grid[(cx, 6, cz)] = blk("deepslate_tiles")
        grid[(cx, 7, cz)] = blk("lantern", hanging="false", waterlogged="false")

    return (sx, sy, sz), grid


# ==============================================================================
# 7. FALLINGTREE MULTI-WOOD SAKURA ORCHARD & CHARCOAL MILL (25 x 8 x 21)
#    Designed specifically for instant 1-chop harvesting with FallingTree!
#    - 4 Giant 2x2 Tree Pads (Dark Oak, Spruce, Jungle, Pale/Mega — spaced 7+ apart!)
#    - 6 Single-Tree Sapling Pads (Cherry Blossom, Oak, Birch, Acacia, Mangrove/Azalea)
#    - North-Center Sakura Lumber Mill & Charcoal Smelter Shed (8 Barrels, 2 Double Chests,
#      2 Furnaces, Crafting Table, Stonecutter, Composter)
# ==============================================================================

def build_wood_orchard() -> tuple[tuple[int, int, int], dict[tuple[int, int, int], BlockSpec]]:
    sx, sy, sz = 25, 8, 21
    grid: dict[tuple[int, int, int], BlockSpec] = {}

    # Ground Base (y = 0)
    for x in range(sx):
        for z in range(sz):
            on_rim = x in (0, sx - 1) or z in (0, sz - 1)
            if on_rim:
                mat = blk("mossy_stone_bricks") if (x + z) % 4 == 0 else blk("stone_bricks")
            elif x == 12 or z == 10:
                mat = blk("gravel") if (x + z) % 2 == 0 else blk("stone_bricks")
            elif 9 <= x <= 15 and 1 <= z <= 6:
                mat = blk("polished_deepslate") if (x + z) % 2 == 0 else blk("cherry_planks")
            else:
                mat = blk("grass_block", snowy="false")
            grid[(x, 0, z)] = mat

    # Recessed glowstone + carpet path lighting (100% mob-proof orchard!)
    for lx, lz in ((12, 8), (12, 13), (12, 17), (6, 10), (18, 10)):
        grid[(lx, 0, lz)] = blk("glowstone")
        grid[(lx, 1, lz)] = blk("pink_carpet") if lx == 12 else blk("white_carpet")

    # Perimeter Sakura Orchard Wall & Lantern Posts + South Archway Gate (x = 11..13, z = 20)
    pxs = {0, 6, 10, 14, 18, 24}
    pzs = {0, 5, 10, 15, 20}
    for x in range(sx):
        for z in (0, sz - 1):
            if z == sz - 1 and 11 <= x <= 13:
                continue
            if x in pxs:
                grid[(x, 1, z)] = blk("dark_oak_log", axis="y")
                grid[(x, 2, z)] = blk("cherry_fence")
                grid[(x, 3, z)] = blk("lantern", hanging="false", waterlogged="false")
            else:
                grid[(x, 1, z)] = blk("cherry_fence")
    for z in range(1, sz - 1):
        for x in (0, sx - 1):
            if z in pzs:
                grid[(x, 1, z)] = blk("dark_oak_log", axis="y")
                grid[(x, 2, z)] = blk("cherry_fence")
                grid[(x, 3, z)] = blk("lantern", hanging="false", waterlogged="false")
            else:
                grid[(x, 1, z)] = blk("cherry_fence")
    # South Orchard Gate Beam
    for ax in (10, 14):
        for y in range(1, 5):
            grid[(ax, y, 20)] = blk("dark_oak_log", axis="y")
        grid[(ax, 5, 20)] = blk("lantern", hanging="false", waterlogged="false")
    for ax in (11, 12, 13):
        grid[(ax, 4, 20)] = blk("stripped_cherry_log", axis="x")
        grid[(ax, 5, 20)] = blk("deepslate_tile_slab", type="bottom", waterlogged="false")
    grid[(12, 3, 20)] = blk("lantern", hanging="true", waterlogged="false")

    # 4 GIANT 2x2 TREE PADS (Dark Oak / Spruce / Jungle — 4x4 coarse_dirt collar around 2x2 dirt!)
    giant_pads = [(4, 4), (19, 4), (4, 15), (19, 15)]
    for gx, gz in giant_pads:
        for dx in range(-1, 3):
            for dz in range(-1, 3):
                is_core = (0 <= dx <= 1) and (0 <= dz <= 1)
                grid[(gx + dx, 0, gz + dz)] = blk("dirt") if is_core else blk("coarse_dirt")
        # Corner marker lantern post 2 blocks away so it never blocks 2x2 tree growth
        grid[(gx - 1, 1, gz - 1)] = blk("stone_brick_wall")
        grid[(gx - 1, 2, gz - 1)] = blk("lantern", hanging="false", waterlogged="false")

    # 6 SINGLE-TREE SAPLING PADS (Cherry, Oak, Birch, Acacia) spaced cleanly along South-Center & Wings!
    single_pads = [(9, 13), (15, 13), (9, 17), (15, 17), (4, 10), (20, 10)]
    for tx, tz in single_pads:
        grid[(tx, 0, tz)] = blk("dirt")
        for dx, dz in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            if (tx + dx, 0, tz + dz) in grid and grid[(tx + dx, 0, tz + dz)][0] == "minecraft:grass_block":
                grid[(tx + dx, 0, tz + dz)] = blk("coarse_dirt")

    # NORTH-CENTER SAKURA LUMBER MILL & CHARCOAL SHED (x = 9..15, z = 1..6)
    for y in range(1, 4):
        for x in range(9, 16):
            for z in (1, 6):
                if z == 6 and 11 <= x <= 13 and y in (1, 2):
                    continue
                if x in (9, 15):
                    grid[(x, y, z)] = blk("dark_oak_log", axis="y")
                elif y == 3 and z == 6:
                    grid[(x, y, z)] = blk("stripped_cherry_log", axis="x")
                else:
                    grid[(x, y, z)] = blk("calcite")
        for z in range(2, 6):
            for x in (9, 15):
                grid[(x, y, z)] = blk("calcite") if y != 1 else blk("stone_bricks")
    # Lumber Mill Interior: 2 Charcoal Furnaces, Crafting Table, Stonecutter, Composter, 2 Double Chests & 6 Barrels!
    grid[(10, 1, 2)] = blk("furnace", facing="south", lit="false")
    grid[(11, 1, 2)] = blk("furnace", facing="south", lit="false")
    grid[(12, 1, 2)] = blk("crafting_table")
    grid[(13, 1, 2)] = blk("stonecutter", facing="south")
    grid[(14, 1, 2)] = blk("composter", level="0")
    for bx in range(10, 15):
        grid[(bx, 3, 2)] = blk("barrel", facing="south", open="false")
    place_double_chest_ew(grid, 10, 1, 4, facing="east")
    place_double_chest_ew(grid, 14, 1, 4, facing="west")
    grid[(12, 3, 4)] = blk("lantern", hanging="true", waterlogged="false")
    # Shed Ceiling & Curved Deepslate Pagoda Roof (y = 4..7)
    for x in range(9, 16):
        for z in range(1, 7):
            grid[(x, 4, z)] = blk("cherry_planks")
    add_sakura_hip_roof(grid, 8, 16, 0, 7, base_y=5, tiers=2, ridge_lanterns=True)

    return (sx, sy, sz), grid


# ==============================================================================
# AUTOMATED VALIDATION & OUTPUT
# ==============================================================================

def validate_farm(name: str, size: tuple[int, int, int], grid: dict[tuple[int, int, int], BlockSpec]) -> None:
    sx, sy, sz = size
    for (x, y, z), (bname, bprops) in grid.items():
        assert 0 <= x < sx and 0 <= y < sy and 0 <= z < sz, f"{name}: out of bounds {(x, y, z)}"
        props = dict(bprops)
        assert "water" not in bname, f"{name}: unexpected fluid {bname}"
        if bname == "minecraft:lantern":
            if props.get("hanging") == "true":
                assert (x, y + 1, z) in grid, f"{name}: hanging lantern at {(x, y, z)} missing block above!"
            else:
                assert (x, y - 1, z) in grid, f"{name}: standing lantern at {(x, y, z)} missing support below!"
        if bname.endswith("_carpet"):
            assert (x, y - 1, z) in grid, f"{name}: carpet at {(x, y, z)} missing support below!"
        if bname == "minecraft:redstone_wire":
            assert (x, y - 1, z) in grid, f"{name}: floating redstone_wire at {(x, y, z)}!"
        if bname == "minecraft:comparator":
            assert (x, y - 1, z) in grid, f"{name}: floating comparator at {(x, y, z)}!"
        if bname == "minecraft:redstone_block":
            # Verify NO redstone_block is orthogonally adjacent to any hopper (prevents accidental hopper locking!)
            for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
                nb = grid.get((x + dx, y + dy, z + dz))
                assert not (nb and nb[0] == "minecraft:hopper"), (
                    f"{name}: redstone_block at {(x, y, z)} locks hopper at {(x+dx, y+dy, z+dz)}!"
                )


def main() -> None:
    repo_root = Path(__file__).resolve().parent.parent
    farms = [
        ("sakura_farm_mob_xp_tower.nbt", build_mob_xp_tower),
        ("sakura_farm_cane_bamboo_cactus.nbt", build_cane_bamboo_cactus),
        ("sakura_farm_pumpkin_melon_wart.nbt", build_pumpkin_melon_wart),
        ("sakura_farm_super_smelter.nbt", build_super_smelter),
        ("sakura_farm_villager_factory.nbt", build_villager_factory),
        ("sakura_farm_honey_bonemeal.nbt", build_honey_bonemeal_greenhouse),
        ("sakura_farm_wood_orchard.nbt", build_wood_orchard),
    ]

    for filename, builder in farms:
        size, grid = builder()
        validate_farm(filename, size, grid)

        nbt_bytes = grid_to_structure_nbt(grid, size)
        out_paths = [
            repo_root / "schematics" / filename,
            repo_root / "curseforge-pack" / "overrides" / "schematics" / filename,
        ]
        for p in out_paths:
            p.parent.mkdir(parents=True, exist_ok=True)
        out_paths[0].write_bytes(nbt_bytes)
        shutil.copy2(out_paths[0], out_paths[1])

        _, parsed = decode_nbt_gzip(out_paths[0].read_bytes())
        assert parsed["DataVersion"] == MC_26_3_DATA_VERSION
        assert parsed["size"] == list(size)
        assert len(parsed["blocks"]) == len(grid)

        counts = Counter(bname.removeprefix("minecraft:") for bname, _ in grid.values())
        top_items = ", ".join(f"{k}:{v}" for k, v in counts.most_common(6))
        print(f"[OK] {filename:38s} {size[0]:2d}x{size[1]:2d}x{size[2]:2d} | {len(grid):5d} blocks | {len(nbt_bytes):6,d} B | Top: {top_items}")

    print("\nAll 7 Sakura Farm schematics generated, validated, and copied to overrides!")


if __name__ == "__main__":
    main()
