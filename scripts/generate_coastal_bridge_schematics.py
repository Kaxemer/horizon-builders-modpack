#!/usr/bin/env python3
"""
Generates the 3-piece Modular Twilight Town Bridge & Coastal Harbor Kit
(.nbt Vanilla Structures for Minecraft 26.3, DataVersion 5023), natively
loadable by Simple Schematics and 100% Survival-buildable with vanilla blocks.

All three modules share the exact Twilight Town gateway cross-section:
  - 3-wide smooth_sandstone / sandstone checkerboard road (center +/- 1)
  - 1-block bricks curbs on each side (center +/- 2)
  - 1-block parapet / pillar alignment on each side (center +/- 3 -> 7 blocks wide)

Modules generated:
  1. twilight_town_viaduct_bridge.nbt (7 x 13 x 12)
     - Flat, endlessly tileable arched stone-brick viaduct at plaza level (deck y = 8)
     - 8-block stone-brick piers underneath (y = 0..7) with boat-navigable arch (3x7 open)
     - Warm Twilight Town streetlamps (z = 3, 8) + stone-brick balustrades
     - Chain end-to-end across ocean/valleys, or snap directly onto any gate!

  2. twilight_town_stair_ramp.nbt (7 x 10 x 6)
     - Clean modular stepped stairway dropping 4 blocks per segment (top y = 6 -> bottom y = 2)
     - Stackable end-to-end (forms a grand 2-block intermediate landing every 4 steps)
     - Solid stone-brick retaining substructure (y = 0..5) + stepped balustrades & top lamps

  3. twilight_town_harbor_dock.nbt (15 x 10 x 17)
     - Coastal Sunset Harbor & Aquaculture 2 Fishing Pier
     - 7-wide Twilight Town archway apron (x = 4..10, z = 0) snapping flush onto Stair Ramp
       or Viaduct Bridge (align Harbor deck y = 3 with Stair bottom landing y = 2)
     - West Harbor Master's Tackle Pavilion (4 Barrels, Double Chest, Crafting Table, Smoker, Cauldron)
     - East Twin Boat Mooring Slips (two 3-wide open-water berths with spruce finger piers & lanterns)
     - South Octagonal Aquaculture Fishing Pier with open casting ledges, benches & golden beacons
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


# ==============================================================================
# 1. MODULAR ARCHED VIADUCT BRIDGE (7 x 13 x 12)
#    Deck at y = 8; piers y = 0..7; balustrades/lamps y = 9..12
#    Centerline x = 3; seamlessly tileable along Z (period 12)
# ==============================================================================

def build_viaduct_bridge() -> tuple[tuple[int, int, int], dict[tuple[int, int, int], BlockSpec]]:
    sx, sy, sz = 7, 13, 12
    grid: dict[tuple[int, int, int], BlockSpec] = {}

    def put(x: int, y: int, z: int, spec: BlockSpec) -> None:
        assert 0 <= x < sx and 0 <= y < sy and 0 <= z < sz, (x, y, z)
        grid[(x, y, z)] = spec

    # 1. Monumental End Piers at z = 0 and z = 11 (form 2-thick piers when chained!)
    for z in (0, 11):
        # Outer full-height stone-brick pier legs (x = 0 and x = 6, y = 0..7)
        for x in (0, 6):
            for y in range(0, 7):
                mat = blk("cracked_stone_bricks") if (x + y + z) % 5 == 0 else blk("stone_bricks")
                put(x, y, z, mat)
            put(x, 7, z, blk("chiseled_stone_bricks"))

        # Waterline cutwater buttresses (x = 1 and x = 5, y = 0..3)
        # Leaves center x = 2..4 completely open (3 wide x 7 tall) for boats!
        for x, stair_face in ((1, "west"), (5, "east")):
            for y in range(0, 3):
                put(x, y, z, blk("stone_bricks"))
            put(x, 3, z, blk("stone_brick_stairs", facing=stair_face, half="bottom", shape="straight", waterlogged="false"))

        # Solid stone-brick header beam directly under the deck at y = 7
        for x in range(1, 6):
            put(x, 7, z, blk("stone_bricks"))

    # 2. Parabolic Stone-Brick Side Arches (x = 0 and x = 6, z = 1..10)
    #    Smooth step-up curve framing a wide boat-navigable arch
    arch_profile: dict[int, tuple[int, int | None, str | None]] = {
        # z: (solid_start_y, upside_down_stair_y, stair_facing)
        1: (4, 3, "north"),
        2: (6, 5, "north"),
        3: (7, 6, "north"),
        4: (7, None, None),
        5: (7, None, None),
        6: (7, None, None),
        7: (7, None, None),
        8: (7, 6, "south"),
        9: (6, 5, "south"),
        10: (4, 3, "south"),
    }
    for x in (0, 6):
        for z, (solid_y, stair_y, facing) in arch_profile.items():
            for y in range(solid_y, 8):
                if z in (5, 6) and y == 7:
                    mat = blk("chiseled_stone_bricks")
                elif (x + y + z) % 6 == 0:
                    mat = blk("cracked_stone_bricks")
                else:
                    mat = blk("stone_bricks")
                put(x, y, z, mat)
            if stair_y is not None and facing is not None:
                put(x, stair_y, z, blk("stone_brick_stairs", facing=facing, half="top", shape="straight", waterlogged="false"))
            if z in (4, 7):
                put(x, 6, z, blk("stone_brick_slab", type="top", waterlogged="false"))

    # Under-deck slab soffit (x = 1..5, z = 1..10, y = 7) for a clean vaulted ceiling
    for x in range(1, 6):
        for z in range(1, 11):
            put(x, 7, z, blk("stone_brick_slab", type="top", waterlogged="false"))

    # 3. Roadway Deck (y = 8) — exact Twilight Town 5-wide avenue + brick parapet base
    for z in range(sz):
        put(0, 8, z, blk("bricks"))
        put(6, 8, z, blk("bricks"))
        put(1, 8, z, blk("bricks"))
        put(5, 8, z, blk("bricks"))
        for x in (2, 3, 4):
            if x == 3 and z in (5, 6):
                mat = blk("chiseled_sandstone")
            else:
                mat = blk("smooth_sandstone") if (x + z) % 2 == 0 else blk("sandstone")
            put(x, 8, z, mat)

    # 4. Balustrades & Sunset Lamp Posts (x = 0 and x = 6, y = 9..12)
    for x in (0, 6):
        for z in range(sz):
            if z in (0, 11):
                # Pier pedestals (join into a clean 2-wide pedestal when tiled!)
                put(x, 9, z, blk("bricks"))
                put(x, 10, z, blk("chiseled_sandstone"))
                put(x, 11, z, blk("stone_brick_slab", type="bottom", waterlogged="false"))
            elif z in (3, 8):
                # Tall Twilight Town Streetlamps (5 blocks apart, 7 across seam)
                put(x, 9, z, blk("bricks"))
                put(x, 10, z, blk("oak_fence"))
                put(x, 11, z, blk("oak_fence"))
                put(x, 12, z, blk("lantern", hanging="false", waterlogged="false"))
            else:
                put(x, 9, z, blk("stone_brick_wall"))

    return (sx, sy, sz), grid


# ==============================================================================
# 2. MODULAR STEPPED COASTAL STAIRWAY (7 x 10 x 6)
#    Top landing: z = 0, y = 6 (align with Twilight Town plaza oy or Viaduct y = 8)
#    Bottom landing: z = 5, y = 2 (delta Y = -4 per stacked segment!)
#    Descends going South (+Z); solid stone-brick retaining base down to y = 0
# ==============================================================================

def build_stair_ramp() -> tuple[tuple[int, int, int], dict[tuple[int, int, int], BlockSpec]]:
    sx, sy, sz = 7, 10, 6
    grid: dict[tuple[int, int, int], BlockSpec] = {}

    def put(x: int, y: int, z: int, spec: BlockSpec) -> None:
        assert 0 <= x < sx and 0 <= y < sy and 0 <= z < sz, (x, y, z)
        grid[(x, y, z)] = spec

    # Surface elevation per Z slice:
    # z = 0: flat top landing at y = 6
    # z = 1..4: stairs at y = 5, 4, 3, 2 (facing=north so climbing goes -Z)
    # z = 5: flat bottom landing at y = 2
    surface_y = {0: 6, 1: 5, 2: 4, 3: 3, 4: 2, 5: 2}

    for z in range(sz):
        top_y = surface_y[z]

        # Solid stone-brick retaining walls & under-stair foundation (zero dark pockets!)
        for x in range(sx):
            fill_top = top_y if z in (0, 5) else top_y - 1
            for y in range(0, fill_top + 1):
                if x in (0, 6):
                    mat = blk("cracked_stone_bricks") if (x + y + z) % 5 == 0 else blk("stone_bricks")
                else:
                    mat = blk("stone_bricks")
                put(x, y, z, mat)

        # Roadway / Stair Treads (x = 1..5)
        if z in (0, 5):
            # Flat landings matching Twilight Town's exact 5-wide avenue
            put(0, top_y, z, blk("bricks"))
            put(6, top_y, z, blk("bricks"))
            put(1, top_y, z, blk("bricks"))
            put(5, top_y, z, blk("bricks"))
            for x in (2, 3, 4):
                mat = blk("smooth_sandstone") if (x + z) % 2 == 0 else blk("sandstone")
                put(x, top_y, z, mat)
        else:
            # Stepped stone-brick side stringer capped with brick stairs
            put(0, top_y, z, blk("bricks"))
            put(6, top_y, z, blk("bricks"))
            put(1, top_y, z, blk("brick_stairs", facing="north", half="bottom", shape="straight", waterlogged="false"))
            put(5, top_y, z, blk("brick_stairs", facing="north", half="bottom", shape="straight", waterlogged="false"))
            for x in (2, 3, 4):
                put(x, top_y, z, blk("smooth_sandstone_stairs", facing="north", half="bottom", shape="straight", waterlogged="false"))

        # Side Parapets & Lamp Posts (x = 0 and x = 6)
        for x in (0, 6):
            if z == 0:
                # Top entrance Twilight Lamp Post
                put(x, top_y + 1, z, blk("bricks"))
                put(x, top_y + 2, z, blk("oak_fence"))
                put(x, top_y + 3, z, blk("lantern", hanging="false", waterlogged="false"))
            elif z == 5:
                # Clean low bottom pedestal (meets next Stair Ramp or Harbor Archway cleanly!)
                put(x, top_y + 1, z, blk("bricks"))
                put(x, top_y + 2, z, blk("stone_brick_slab", type="bottom", waterlogged="false"))
            else:
                # Stepped stone-brick wall railing cleanly following the stair slope
                put(x, top_y + 1, z, blk("stone_brick_wall"))

    return (sx, sy, sz), grid


# ==============================================================================
# 3. SUNSET HARBOR PIER & AQUACULTURE FISHING DOCK (15 x 10 x 17)
#    Deck at y = 3; underwater timber pilings y = 0..2 (waterline = y = 2)
#    North Entrance Archway at x = 4..10, z = 0 (exact 7-wide Twilight Town seam!)
#    West Tackle Pavilion (x = 0..4, z = 2..8) | East Twin Boat Slips (x = 10..14, z = 2..10)
#    South Octagonal Aquaculture Fishing Deck (x = 4..10, z = 10..16)
# ==============================================================================

def build_harbor_dock() -> tuple[tuple[int, int, int], dict[tuple[int, int, int], BlockSpec]]:
    sx, sy, sz = 15, 10, 17
    grid: dict[tuple[int, int, int], BlockSpec] = {}

    def put(x: int, y: int, z: int, spec: BlockSpec) -> None:
        assert 0 <= x < sx and 0 <= y < sy and 0 <= z < sz, (x, y, z)
        grid[(x, y, z)] = spec

    def clear(x: int, y: int, z: int) -> None:
        grid.pop((x, y, z), None)

    def place_piling(x: int, z: int, top_y: int = 2) -> None:
        put(x, 0, z, blk("stone_bricks"))
        for y in range(1, top_y + 1):
            put(x, y, z, blk("oak_log", axis="y"))

    # ------------------------------------------------------------------
    # 1. NORTH ENTRANCE APRON & TWILIGHT HARBOR ARCHWAY (x = 4..10, z = 0..2)
    #    Matches Twilight Town 7-wide gateway / Stair Ramp / Viaduct Bridge!
    # ------------------------------------------------------------------
    for z in (0, 1, 2):
        # Solid stone-brick coastal seawall foundation at z = 0
        if z == 0:
            for x in range(4, 11):
                for y in range(0, 3):
                    put(x, y, z, blk("stone_bricks"))
        put(4, 3, z, blk("bricks"))
        put(10, 3, z, blk("bricks"))
        put(5, 3, z, blk("bricks"))
        put(9, 3, z, blk("bricks"))
        for x in (6, 7, 8):
            mat = blk("smooth_sandstone") if (x + z) % 2 == 0 else blk("sandstone")
            put(x, 3, z, mat)

    # Grand Harbor Timber & Terracotta Archway at z = 0 (x = 4..10, y = 4..8)
    for ax in (4, 10):
        put(ax, 4, 0, blk("bricks"))
        put(ax, 5, 0, blk("bricks"))
        put(ax, 6, 0, blk("bricks"))
        put(ax, 7, 0, blk("chiseled_sandstone"))
        put(ax, 8, 0, blk("lantern", hanging="false", waterlogged="false"))
    for ax in range(5, 10):
        put(ax, 7, 0, blk("stripped_oak_log", axis="x"))
        put(ax, 8, 0, blk("orange_terracotta") if ax == 7 else blk("terracotta"))
    put(5, 6, 0, blk("brick_stairs", facing="west", half="top", shape="straight", waterlogged="false"))
    put(9, 6, 0, blk("brick_stairs", facing="east", half="top", shape="straight", waterlogged="false"))
    put(7, 6, 0, blk("lantern", hanging="true", waterlogged="false"))
    put(7, 9, 0, blk("gold_block"))

    # Side walls connecting archway to promenade at z = 1
    put(4, 4, 1, blk("stone_brick_wall"))
    put(10, 4, 1, blk("stone_brick_wall"))

    # ------------------------------------------------------------------
    # 2. CENTRAL SUNSET PROMENADE BOARDWALK (x = 4..10, z = 3..9, y = 3)
    # ------------------------------------------------------------------
    for z in range(3, 10):
        for x in range(4, 11):
            if x in (4, 10):
                mat = blk("stripped_oak_log", axis="z")
            elif x == 7 and z in (5, 8):
                mat = blk("glowstone")
            elif z % 2 == 0:
                mat = blk("spruce_planks")
            else:
                mat = blk("oak_planks")
            put(x, 3, z, mat)

    # Flush warm sunset carpets over recessed glowstone lights
    put(7, 4, 5, blk("yellow_carpet"))
    put(7, 4, 8, blk("orange_carpet"))

    # Under-promenade timber pilings
    for px in (4, 10):
        for pz in (2, 6, 9):
            place_piling(px, pz, top_y=2)

    # ------------------------------------------------------------------
    # 3. WEST WING: HARBOR MASTER'S TACKLE PAVILION (x = 0..4, z = 2..8)
    #    Open-air covered dock booth for Aquaculture 2 fish, bait & loot!
    # ------------------------------------------------------------------
    for z in range(2, 9):
        for x in range(0, 4):
            if x == 0 or z in (2, 8):
                mat = blk("stripped_oak_log", axis="z" if x == 0 else "x")
            else:
                mat = blk("oak_planks") if (x + z) % 2 == 0 else blk("spruce_planks")
            put(x, 3, z, mat)

    # Corner timber pilings beneath West Pavilion
    for px in (0, 3):
        for pz in (2, 5, 8):
            place_piling(px, pz, top_y=2)

    # Four Pavilion Support Columns (x = 0, 4 at z = 2, 8)
    for cx in (0, 4):
        for cz in (2, 8):
            put(cx, 4, cz, blk("bricks"))
            put(cx, 5, cz, blk("stripped_oak_log", axis="y"))
            put(cx, 6, cz, blk("stripped_oak_log", axis="y"))

    # Low stone-brick seawall back along West edge (x = 0, z = 3..7) + North/South rails
    for z in range(3, 8):
        put(0, 4, z, blk("stone_brick_wall"))
    for x in (1, 2, 3):
        put(x, 4, 2, blk("oak_fence"))
        put(x, 4, 8, blk("oak_fence"))

    # Pitched Sunset Brick & Terracotta Canopy Roof over Tackle Pavilion (y = 7..9)
    # Slopes gently outward to West (x = 0..4, z = 2..8)
    for z in range(2, 9):
        put(0, 7, z, blk("brick_stairs", facing="east", half="bottom", shape="straight", waterlogged="false"))
        put(1, 7, z, blk("terracotta") if z % 2 == 0 else blk("orange_terracotta"))
        put(2, 8, z, blk("brick_stairs", facing="east", half="bottom", shape="straight", waterlogged="false"))
        put(3, 8, z, blk("terracotta") if z % 2 == 0 else blk("orange_terracotta"))
        put(4, 8, z, blk("brick_stairs", facing="west", half="bottom", shape="straight", waterlogged="false"))
        # Solid underside beam along x = 2..3, y = 7 at gable ends z = 2, 8
        if z in (2, 8):
            put(2, 7, z, blk("stripped_oak_log", axis="x"))
            put(3, 7, z, blk("stripped_oak_log", axis="x"))
            put(4, 7, z, blk("chiseled_sandstone"))

    # Hanging lanterns beneath the pavilion canopy (anchored under x = 1, y = 7 & x = 3, y = 8)
    put(1, 6, 5, blk("lantern", hanging="true", waterlogged="false"))
    put(3, 7, 5, blk("lantern", hanging="true", waterlogged="false"))

    # Harbor Master's Tackle & Aquaculture Workstations (x = 1, z = 3..7, facing East!)
    # Double Chest at z = 4..5 (facing=east -> z=4 is left, z=5 is right!)
    put(1, 4, 3, blk("smoker", facing="east", lit="false"))
    put(1, 4, 4, blk("chest", facing="east", type="left", waterlogged="false"))
    put(1, 4, 5, blk("chest", facing="east", type="right", waterlogged="false"))
    put(1, 4, 6, blk("crafting_table"))
    put(1, 4, 7, blk("cauldron"))

    # Overhead Tackle & Bait Barrels tucked against the back wall (x = 1, y = 5..6)
    put(1, 5, 3, blk("barrel", facing="east", open="false"))
    put(1, 5, 6, blk("barrel", facing="east", open="false"))
    put(1, 5, 7, blk("barrel", facing="east", open="false"))
    put(2, 4, 3, blk("barrel", facing="south", open="false"))

    # ------------------------------------------------------------------
    # 4. EAST WING: TWIN BOAT MOORING SLIPS (x = 11..14, z = 2..10)
    #    Two 3-wide open-water berths (z = 3..5 and z = 7..9) framed by
    #    three spruce finger piers at z = 2, z = 6, z = 10!
    # ------------------------------------------------------------------
    for pz in (2, 6, 10):
        # Finger pier extends x = 10..14 at low-profile slab/plank height (y = 3)
        for x in range(11, 15):
            if x == 14:
                put(x, 3, pz, blk("stripped_oak_log", axis="y"))
                place_piling(x, pz, top_y=2)
                # Mooring bollard + warm harbor lantern on the outer pier tips!
                put(x, 4, pz, blk("oak_fence"))
                put(x, 5, pz, blk("lantern", hanging="false", waterlogged="false"))
            else:
                put(x, 3, pz, blk("spruce_slab", type="top", waterlogged="false"))
        # Also make sure x = 10, z = 10 has a clean log post connecting to finger pier 3
        if pz == 10:
            place_piling(10, 10, top_y=2)
            put(10, 3, 10, blk("stripped_oak_log", axis="y"))

    # Easy water-level boarding step along the inner dock wall of each slip (x = 11, y = 3 bottom slab)
    # Leaves x = 12..14 (3 wide!) x 3 deep completely open to water & sky for boats!
    for bz in (4, 8):
        put(11, 3, bz, blk("spruce_slab", type="bottom", waterlogged="false"))

    # Safety railing along East edge of promenade (open at z=4,8 boat slips & z=6 middle finger pier!)
    for z in (3, 5, 7, 9):
        put(10, 4, z, blk("oak_fence"))
    put(10, 4, 2, blk("bricks"))
    put(10, 5, 2, blk("lantern", hanging="false", waterlogged="false"))
    # West edge safety fence between Tackle Pavilion (z=8) and Fishing Pier neck (z=10)
    put(4, 4, 9, blk("oak_fence"))

    # ------------------------------------------------------------------
    # 5. SOUTH WING: OCTAGONAL AQUACULTURE FISHING PIER (x = 4..10, z = 10..16)
    #    Open sky + deep water casting ledges + benches + Sunset Beacons!
    # ------------------------------------------------------------------
    # Narrow 5-wide pier neck (x = 5..9, z = 10..11)
    for z in (10, 11):
        for x in range(5, 10):
            if x in (5, 9):
                mat = blk("stripped_oak_log", axis="z")
            else:
                mat = blk("spruce_planks") if z == 10 else blk("oak_planks")
            put(x, 3, z, mat)
        put(5, 4, z, blk("oak_fence"))
        put(9, 4, z, blk("oak_fence"))
    place_piling(5, 10, top_y=2)
    place_piling(9, 10, top_y=2)

    # Widened 7 x 5 Octagonal Sunset Fishing Deck (x = 4..10, z = 12..16)
    for z in range(12, 17):
        for x in range(4, 11):
            # Chamfer the 4 outer corners for a sleek octagonal pier silhouette!
            if (x, z) in ((4, 12), (10, 12), (4, 16), (10, 16)):
                continue
            on_edge = x in (4, 10) or z in (12, 16) or (x, z) in ((5, 12), (9, 12), (5, 16), (9, 16))
            if x == 7 and z == 14:
                mat = blk("glowstone")
            elif on_edge:
                mat = blk("stripped_oak_log", axis="x" if z in (12, 16) else "z")
            else:
                mat = blk("smooth_sandstone") if (x + z) % 2 == 0 else blk("oak_planks")
            put(x, 3, z, mat)

    put(7, 4, 14, blk("yellow_carpet"))

    # Sturdy outer corner pilings under the Fishing Deck
    for px, pz in ((4, 13), (10, 13), (4, 15), (10, 15), (5, 16), (9, 16)):
        place_piling(px, pz, top_y=2)

    # Twin Tall Sunset Harbor Beacon Posts at (5, 16) & (9, 16) — visible from far out at sea!
    for bx in (5, 9):
        put(bx, 4, 16, blk("bricks"))
        put(bx, 5, 16, blk("oak_fence"))
        put(bx, 6, 16, blk("oak_fence"))
        put(bx, 7, 16, blk("chiseled_sandstone"))
        put(bx, 8, 16, blk("lantern", hanging="false", waterlogged="false"))

    # Low casting ledges along South (x = 6..8, z = 16) & East/West (z = 14) so fishing rods
    # cast straight into open ocean without catching on fences!
    for x in (6, 7, 8):
        put(x, 4, 16, blk("spruce_slab", type="bottom", waterlogged="false"))
    put(4, 4, 14, blk("spruce_slab", type="bottom", waterlogged="false"))
    put(10, 4, 14, blk("spruce_slab", type="bottom", waterlogged="false"))

    # Corner rails + tackle barrels + ocean-view benches on the fishing deck
    for fx, fz in ((4, 13), (4, 15), (10, 13), (10, 15)):
        put(fx, 4, fz, blk("oak_fence"))
    put(4, 5, 13, blk("lantern", hanging="false", waterlogged="false"))
    put(10, 5, 13, blk("lantern", hanging="false", waterlogged="false"))

    # Two ocean-facing fishing benches & bait barrels (tucked cleanly at z = 13)
    put(5, 4, 13, blk("oak_stairs", facing="north", half="bottom", shape="straight", waterlogged="false"))
    put(9, 4, 13, blk("oak_stairs", facing="north", half="bottom", shape="straight", waterlogged="false"))
    put(5, 4, 15, blk("barrel", facing="up", open="false"))
    put(9, 4, 15, blk("barrel", facing="up", open="false"))

    return (sx, sy, sz), grid


# ==============================================================================
# AUTOMATED STRUCTURAL & SEAM VALIDATION
# ==============================================================================

def validate_module(name: str, size: tuple[int, int, int], grid: dict[tuple[int, int, int], BlockSpec]) -> None:
    sx, sy, sz = size
    for (x, y, z), (bname, bprops) in grid.items():
        assert 0 <= x < sx and 0 <= y < sy and 0 <= z < sz, f"{name}: out of bounds {(x, y, z)}"
        props = dict(bprops)
        if bname == "minecraft:lantern":
            if props.get("hanging") == "true":
                assert (x, y + 1, z) in grid, f"{name}: hanging lantern at {(x, y, z)} has no block above!"
            else:
                assert (x, y - 1, z) in grid, f"{name}: standing lantern at {(x, y, z)} has no support below!"
        if bname.endswith("_carpet"):
            assert (x, y - 1, z) in grid, f"{name}: carpet at {(x, y, z)} has no support below!"
        assert "water" not in bname, f"{name}: unexpected fluid block {bname}"


def verify_cross_module_seams(
    viaduct: dict[tuple[int, int, int], BlockSpec],
    stairs: dict[tuple[int, int, int], BlockSpec],
    harbor: dict[tuple[int, int, int], BlockSpec],
) -> None:
    # 1. All 3 modules share exact 5-wide Twilight Town road (bricks at +/-2, sandstone at -1..+1)
    def road_strip(grid: dict[tuple[int, int, int], BlockSpec], cx: int, y: int, z: int) -> list[str]:
        return [grid[(cx + dx, y, z)][0] for dx in (-3, -2, -1, 0, 1, 2, 3)]

    v_north = road_strip(viaduct, 3, 8, 0)
    v_south = road_strip(viaduct, 3, 8, 11)
    s_top = road_strip(stairs, 3, 6, 0)
    s_bot = road_strip(stairs, 3, 2, 5)
    h_north = road_strip(harbor, 7, 3, 0)

    for label, strip in [
        ("Viaduct North", v_north),
        ("Viaduct South", v_south),
        ("Stair Top", s_top),
        ("Stair Bottom", s_bot),
        ("Harbor Apron", h_north),
    ]:
        assert strip[0] == "minecraft:bricks" and strip[6] == "minecraft:bricks", f"{label} pillar base mismatch: {strip}"
        assert strip[1] == "minecraft:bricks" and strip[5] == "minecraft:bricks", f"{label} curb mismatch: {strip}"
        for mid in strip[2:5]:
            assert mid in ("minecraft:smooth_sandstone", "minecraft:sandstone"), f"{label} road mismatch: {strip}"

    # 2. Boat channel clearance under Viaduct arch (x = 2..4, y = 0..6, all z)
    for x in (2, 3, 4):
        for y in range(0, 7):
            for z in range(0, 12):
                assert (x, y, z) not in viaduct, f"Viaduct boat channel blocked at {(x, y, z)}: {viaduct[(x, y, z)]}"

    # 3. Harbor twin boat slips open to sky & water (x = 12..14, z in {3..5, 7..9}, all y)
    for x in (12, 13, 14):
        for z in (3, 4, 5, 7, 8, 9):
            for y in range(0, 10):
                assert (x, y, z) not in harbor, f"Harbor boat slip blocked at {(x, y, z)}: {harbor[(x, y, z)]}"


def save_and_verify(
    repo_root: Path,
    filename: str,
    size: tuple[int, int, int],
    grid: dict[tuple[int, int, int], BlockSpec],
) -> Counter[str]:
    nbt_bytes = grid_to_structure_nbt(grid, size)

    out_paths = [
        repo_root / "schematics" / filename,
        repo_root / "curseforge-pack" / "overrides" / "schematics" / filename,
    ]
    for p in out_paths:
        p.parent.mkdir(parents=True, exist_ok=True)
    out_paths[0].write_bytes(nbt_bytes)
    shutil.copy2(out_paths[0], out_paths[1])

    # Round-trip decode verification
    _, parsed = decode_nbt_gzip(out_paths[0].read_bytes())
    assert parsed["DataVersion"] == MC_26_3_DATA_VERSION
    assert parsed["size"] == list(size)
    assert len(parsed["blocks"]) == len(grid)

    counts = Counter(bname.removeprefix("minecraft:") for bname, _ in grid.values())
    print(f"\n=== {filename} ({size[0]} x {size[1]} x {size[2]}) ===")
    print(f"Blocks: {len(grid)} | Palette entries: {len(parsed['palette'])} | Size: {len(nbt_bytes):,} bytes")
    for block_name, count in counts.most_common():
        print(f"  {block_name:28s} {count:4d}")
    return counts


def main() -> None:
    repo_root = Path(__file__).resolve().parent.parent

    v_size, v_grid = build_viaduct_bridge()
    s_size, s_grid = build_stair_ramp()
    h_size, h_grid = build_harbor_dock()

    validate_module("viaduct_bridge", v_size, v_grid)
    validate_module("stair_ramp", s_size, s_grid)
    validate_module("harbor_dock", h_size, h_grid)
    verify_cross_module_seams(v_grid, s_grid, h_grid)

    save_and_verify(repo_root, "twilight_town_viaduct_bridge.nbt", v_size, v_grid)
    save_and_verify(repo_root, "twilight_town_stair_ramp.nbt", s_size, s_grid)
    save_and_verify(repo_root, "twilight_town_harbor_dock.nbt", h_size, h_grid)

    print("\nAll 3 modular coastal/bridge schematics validated and written successfully!")


if __name__ == "__main__":
    main()
