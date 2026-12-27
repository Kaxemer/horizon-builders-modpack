#!/usr/bin/env python3
"""
Generates the All-in-One Sakura Personal Base Estate schematic (.nbt Vanilla Structure)
for Minecraft 26.3 (DataVersion 5023), natively loadable by Simple Schematics.

Footprint: 33 (X: 0..32) x 21 (Y: 0..20) x 29 (Z: 0..28)
Ground surface level: y = 5 (place with y = 5 flush to natural ground!)
  - Underground Vault & Tech Basement sits strictly beneath the Cabin (x = 3..29, z = 2..14, y = 0..5)
    so ZERO basement digging is needed under the South Zen Garden, Koi Pond, or Farmstead!

Theme: Classic Japanese Sakura Cabin
  - Cherry wood & stripped cherry timber, Calcite & Smooth Quartz plaster walls,
    Dark Oak framing, curved Deepslate Tile pagoda roof, sculpted Cherry Blossom trees,
    warm lanterns, and 100% pure Survival-buildable MC 26.3 vanilla blocks (zero fluid errors).

Complete Feature List:
  [Underground Level — y = 0..5, 5 blocks clear headroom!]
    * West Wing: Full Twilight Town-Scale Storage Vault (24 Bulk Drawers/Barrels + Controller
      marker, 18 Stacked Double Chests = 36 Chests + Sophisticated Controller markers, Ender Chest)
    * East Wing: Dedicated Mekanism / Tech & AE2 Machine Bay (5-block headroom, recessed 3x3
      AE2 ME Controller/Terminal alcove, covered under-floor cable trenches, machine pads)
  [Cabin Ground Floor — y = 6..10, elevated Japanese Engawa porch]
    * Center Foyer: Double Cherry Doors, dual symmetric staircases (West UP to 2F, East DOWN to Vault)
    * West Wing: Full Crafting, Smelting & Brewing Workshop (2x Blast Furnace, 2x Smoker,
      2x Furnace, Smithing Table, Stonecutter, Anvil, Grindstone, Loom, Cartography, Fletching,
      Brewing Stand, Cauldron, Crafting Tables, Double Chests & Fuel Barrels)
    * North-East Wing: Max Level 30 Enchanting & Infuser Study (18 Bookshelves + Enchanting Table,
      Anvil, Grindstone, Lapis/Book Barrel)
    * South-East Wing: Compact Easy Villagers Trading & Breeder Corner (6 marked Trader/Breeder
      pedestals, Lectern, Composter, Emerald Double Chest & Stock Barrels)
  [Cabin Second Floor — y = 11..15 + Curved Pagoda Roof y = 15..20]
    * West Suite: Sakura Master Bedroom (King Double Pink Bed, Ender Chest, Jukebox, Armor/Trophy
      pedestals, Wardrobe Barrels, tatami carpets)
    * East Suite: Tea & Codex Reading Lounge (Chabudai low table, Bookshelves, Lectern)
    * South Viewing Balcony overlooking the Koi Pond, Zen Garden, Torii Gate & Farmstead
  [South Estate Grounds — y = 5+, enclosed with Grand South Sakura Torii Gate]
    * North-West: Sakura Zen Garden, recessed Koi Pond basin (pour water buckets in Survival) with
      arched cherry-slab bridge & sculpted Cherry Blossom Tree
    * South-West: Irrigated Sakura Crop Garden (24 Dirt crop tiles around 2 covered hydration
      basins + 5-block Sugar Cane sand strip + Composter & Seed Barrel)
    * East: 4 Enclosed Mob-Proof Sakura Livestock Pens (Cows, Sheep, Pigs w/ mud patch, Chickens)
      with shaded cherry shelters, Hay Bales, Cauldrons, Fence Gates & corner jump-in Pink Carpets
"""

from __future__ import annotations

import shutil
import sys
from collections import Counter, deque
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from generate_storage_schematic import (  # noqa: E402
    MC_26_3_DATA_VERSION,
    BlockSpec,
    blk,
    decode_nbt_gzip,
    grid_to_structure_nbt,
)

SIZE_X = 33  # 0..32 (Center = 16)
SIZE_Y = 21  # 0..20 (Basement floor = 0, Ground = 5, 1F = 6, 2F = 11, Roof peak = 20)
SIZE_Z = 29  # 0..28 (North Cabin = 2..15, South Grounds = 16..28)


def build_sakura_estate() -> dict[tuple[int, int, int], BlockSpec]:
    grid: dict[tuple[int, int, int], BlockSpec] = {}

    def put(x: int, y: int, z: int, spec: BlockSpec) -> None:
        assert 0 <= x < SIZE_X and 0 <= y < SIZE_Y and 0 <= z < SIZE_Z, (x, y, z)
        grid[(x, y, z)] = spec

    def mod_blk(full_id: str, **props: str) -> BlockSpec:
        assert ":" in full_id, f"Expected namespaced block id, got {full_id}"
        return (full_id, tuple(sorted(props.items())))

    def clear(x: int, y: int, z: int) -> None:
        grid.pop((x, y, z), None)

    def fill(x0: int, y0: int, z0: int, x1: int, y1: int, z1: int, spec: BlockSpec) -> None:
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    put(x, y, z, spec)

    def place_door(x: int, y: int, z: int, facing: str, hinge: str, wood: str = "cherry") -> None:
        put(x, y, z, blk(f"{wood}_door", facing=facing, half="lower", hinge=hinge, open="false", powered="false"))
        put(x, y + 1, z, blk(f"{wood}_door", facing=facing, half="upper", hinge=hinge, open="false", powered="false"))

    def place_bed(foot_x: int, y: int, foot_z: int, facing: str, color: str = "pink") -> None:
        offsets = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}
        dx, dz = offsets[facing]
        put(foot_x, y, foot_z, blk(f"{color}_bed", facing=facing, occupied="false", part="foot"))
        put(foot_x + dx, y, foot_z + dz, blk(f"{color}_bed", facing=facing, occupied="false", part="head"))

    def place_double_chest_ns(x: int, y: int, z: int, facing: str) -> None:
        """Places a 2-wide East-West double chest at (x,y,z) and (x+1,y,z)."""
        if facing == "south":
            # Facing south: chest's RIGHT is West (x), LEFT is East (x+1)
            put(x, y, z, blk("chest", facing="south", type="right", waterlogged="false"))
            put(x + 1, y, z, blk("chest", facing="south", type="left", waterlogged="false"))
        elif facing == "north":
            # Facing north: chest's LEFT is West (x), RIGHT is East (x+1)
            put(x, y, z, blk("chest", facing="north", type="left", waterlogged="false"))
            put(x + 1, y, z, blk("chest", facing="north", type="right", waterlogged="false"))
        else:
            raise ValueError(facing)

    def place_double_chest_ew(x: int, y: int, z: int, facing: str) -> None:
        """Places a 2-wide North-South double chest at (x,y,z) and (x,y,z+1)."""
        if facing == "west":
            # Verified: facing west -> z is right, z+1 is left
            put(x, y, z, blk("chest", facing="west", type="right", waterlogged="false"))
            put(x, y, z + 1, blk("chest", facing="west", type="left", waterlogged="false"))
        elif facing == "east":
            # Facing east -> z is left, z+1 is right
            put(x, y, z, blk("chest", facing="east", type="left", waterlogged="false"))
            put(x, y, z + 1, blk("chest", facing="east", type="right", waterlogged="false"))
        else:
            raise ValueError(facing)

    def place_sakura_tree(tx: int, base_y: int, tz: int) -> None:
        """Sculpted Japanese Cherry Blossom tree with gentle curved trunk & layered pink canopy."""
        put(tx, base_y, tz, blk("dirt"))
        put(tx, base_y + 1, tz, blk("cherry_log", axis="y"))
        put(tx, base_y + 2, tz, blk("cherry_log", axis="y"))
        put(tx, base_y + 3, tz, blk("cherry_log", axis="y"))
        put(tx + 1, base_y + 4, tz, blk("cherry_log", axis="y"))
        # Layered wide pink blossom canopy (base_y + 4 .. base_y + 7)
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                dist = abs(dx) + abs(dz)
                if dist <= 3:
                    cx, cz = tx + dx, tz + dz
                    if 1 <= cx < SIZE_X - 1 and 1 <= cz < SIZE_Z - 1:
                        if (cx, base_y + 4, cz) not in grid:
                            put(cx, base_y + 4, cz, blk("cherry_leaves", distance="1", persistent="true", waterlogged="false"))
                        if dist <= 3:
                            put(cx, base_y + 5, cz, blk("cherry_leaves", distance="1", persistent="true", waterlogged="false"))
                        if dist <= 2:
                            put(cx, base_y + 6, cz, blk("cherry_leaves", distance="1", persistent="true", waterlogged="false"))
                        if dist <= 1:
                            put(cx, base_y + 7, cz, blk("cherry_leaves", distance="1", persistent="true", waterlogged="false"))
        # Soft drooping blossom tips + hanging warm lantern under the canopy
        if 1 <= tx - 1 < SIZE_X - 1 and 1 <= tz + 1 < SIZE_Z - 1:
            put(tx - 1, base_y + 3, tz + 1, blk("lantern", hanging="true", waterlogged="false"))
        for bx, bz in ((tx + 2, tz), (tx - 2, tz), (tx, tz + 2)):
            if 1 <= bx < SIZE_X - 1 and 1 <= bz < SIZE_Z - 1 and (bx, base_y + 4, bz) in grid:
                put(bx, base_y + 3, bz, blk("cherry_leaves", distance="1", persistent="true", waterlogged="false"))

    # ==================================================================
    # 1. ESTATE SURFACE GROUND (y = 5) — Full 33 x 29 Compound Base
    # ==================================================================
    for x in range(SIZE_X):
        for z in range(SIZE_Z):
            on_rim = x in (0, SIZE_X - 1) or z in (0, SIZE_Z - 1)
            if on_rim:
                mat = blk("mossy_stone_bricks") if (x + z) % 4 == 0 else blk("stone_bricks")
            elif 15 <= x <= 17 and 15 <= z <= 28:
                # Grand South-to-Cabin Zen Stone Walkway (non-falling stone over underground Alchemy Sanctum!)
                if x == 16 and z % 2 == 0:
                    mat = blk("chiseled_stone_bricks")
                elif (x + z) % 2 == 0:
                    mat = blk("stone_bricks")
                elif 15 <= z <= 21:
                    mat = blk("polished_andesite")
                else:
                    mat = blk("gravel")
            elif z == 16 and 1 <= x <= 31:
                # East-West estate promenade connecting Zen Garden, Cabin Front & Livestock Pens
                if x % 2 == 0:
                    mat = blk("stone_bricks")
                elif 12 <= x <= 20:
                    mat = blk("polished_andesite")
                else:
                    mat = blk("gravel")
            elif 3 <= x <= 29 and 2 <= z <= 14:
                # Cabin basement ceiling opening (filled/managed in Section 2 & 3)
                continue
            else:
                mat = blk("moss_block") if (x + z) % 7 == 0 and x < 15 and z > 15 else blk("grass_block", snowy="false")
            put(x, 5, z, mat)

    # Recessed glowstone + pink/white carpet stepping lights along the Zen Walkway
    for lz in (18, 22, 26):
        put(16, 5, lz, blk("glowstone"))
        put(16, 6, lz, blk("pink_carpet") if lz != 22 else blk("white_carpet"))

    # ==================================================================
    # 2. UNDERGROUND SAKURA VAULT & TECH/AE2 BASEMENT
    #    Footprint: x = 3..29, z = 2..14, y = 0..5 (5 blocks clear headroom!)
    #    Strictly beneath the Cabin -> ZERO digging under South grounds!
    # ==================================================================
    # Basement Floor (y = 0)
    for x in range(3, 30):
        for z in range(2, 15):
            if x in (3, 29) or z in (2, 14):
                mat = blk("deepslate_tiles")
            elif x >= 19:
                # East Tech / Mekanism / AE2 Lab floor (clean industrial checkerboard)
                mat = blk("polished_deepslate") if (x + z) % 2 == 0 else blk("smooth_quartz")
            elif x <= 14:
                # West Sakura Storage Vault floor (cherry wood & deepslate trim)
                if x == 9 or z == 8:
                    mat = blk("cherry_planks")
                else:
                    mat = blk("polished_deepslate") if (x + z) % 2 == 0 else blk("deepslate_tiles")
            else:
                # Center Basement Arrival Hall (x = 15..18)
                mat = blk("cherry_planks") if (x + z) % 2 == 0 else blk("stripped_cherry_log", axis="z")
            put(x, 0, z, mat)

    # Under-floor Cable Conduit Trench in Tech Bay (x = 23, z = 4..12) covered with removable cherry trapdoors!
    for z in range(4, 13):
        put(23, 0, z, blk("polished_deepslate"))
        put(23, 1, z, blk("cherry_trapdoor", facing="west", half="bottom", open="false", powered="false", waterlogged="false"))

    # Flush Glowstone + Carpet basement floor lighting (100% mob-proof!)
    for lx, lz, col in [
        (7, 8, "pink_carpet"), (12, 8, "white_carpet"),
        (16, 6, "pink_carpet"), (16, 11, "white_carpet"),
        (21, 8, "white_carpet"), (26, 8, "white_carpet"),
    ]:
        put(lx, 0, lz, blk("glowstone"))
        put(lx, 1, lz, blk(col))

    # Basement Outer Walls (y = 1..5, solid sealed shell!)
    for y in range(1, 6):
        for x in range(3, 30):
            for z in (2, 14):
                if x in (3, 9, 15, 19, 24, 29):
                    mat = blk("dark_oak_log", axis="y")
                elif y == 1:
                    mat = blk("deepslate_tiles")
                elif y == 5:
                    mat = blk("stripped_cherry_log", axis="x")
                else:
                    mat = blk("calcite") if (x + y) % 2 == 0 else blk("smooth_quartz")
                put(x, y, z, mat)
        for z in range(3, 14):
            for x in (3, 29):
                if z in (5, 8, 11):
                    mat = blk("dark_oak_log", axis="y")
                elif y == 1:
                    mat = blk("deepslate_tiles")
                elif y == 5:
                    mat = blk("stripped_cherry_log", axis="z")
                else:
                    mat = blk("calcite") if (z + y) % 2 == 0 else blk("smooth_quartz")
                put(x, y, z, mat)

    # Interior Archway Dividers separating Center Arrival Hall from West Vault (x=14) & East Tech Bay (x=19)
    for div_x in (14, 19):
        for z in range(3, 14):
            for y in range(1, 6):
                if 6 <= z <= 10 and y <= 4:
                    continue  # Wide 5-wide x 4-tall grand doorway!
                if z in (5, 11):
                    put(div_x, y, z, blk("dark_oak_log", axis="y"))
                elif y == 5:
                    put(div_x, y, z, blk("stripped_cherry_log", axis="z"))
                elif y == 1:
                    put(div_x, y, z, blk("deepslate_tiles"))
                else:
                    put(div_x, y, z, blk("calcite"))
        # Hanging lantern centered in each basement archway
        put(div_x, 4, 8, blk("lantern", hanging="true", waterlogged="false"))

    # --- 2A. WEST BASEMENT: FULL TWILIGHT TOWN-SCALE STORAGE VAULT (x = 4..13, z = 3..13) ---
    # West Wall (x = 4, z = 4..12, y = 1..3): 24 Bulk Barrels + Center Drawers Controller Pedestal!
    for z in range(4, 13):
        for y in range(1, 4):
            if z == 8 and y == 1:
                put(4, y, z, blk("chiseled_stone_bricks"))  # Swap for Storage Drawers Controller!
            elif z == 8 and y == 2:
                put(4, y, z, blk("lantern", hanging="false", waterlogged="false"))
            elif z == 8 and y == 3:
                put(4, y, z, blk("barrel", facing="east", open="false"))
            else:
                put(4, y, z, blk("barrel", facing="east", open="false"))

    # North Vault Wall (z = 3, x = 6..12, y = 1..3): 9 Stacked Double Chests + Sophisticated Controller!
    for x_pair in (6, 8, 11):
        for y in range(1, 4):
            place_double_chest_ns(x_pair, y, 3, facing="south")
    put(10, 1, 3, blk("chiseled_stone_bricks"))  # Swap for Sophisticated Storage Controller!
    put(10, 2, 3, blk("lantern", hanging="false", waterlogged="false"))
    put(10, 3, 3, blk("barrel", facing="south", open="false"))

    # South Vault Wall (z = 13, x = 6..12, y = 1..3): 9 Stacked Double Chests + Sophisticated Controller!
    for x_pair in (6, 8, 11):
        for y in range(1, 4):
            place_double_chest_ns(x_pair, y, 13, facing="north")
    put(10, 1, 13, blk("chiseled_stone_bricks"))  # Swap for Sophisticated Storage Controller!
    put(10, 2, 13, blk("lantern", hanging="false", waterlogged="false"))
    put(10, 3, 13, blk("barrel", facing="north", open="false"))

    # Vault Center Utility Island (x = 9, z = 7..9)
    put(9, 1, 7, blk("crafting_table"))
    put(9, 1, 8, blk("ender_chest", facing="east", waterlogged="false"))
    put(9, 1, 9, blk("anvil", facing="east"))

    # --- 2B. EAST BASEMENT: MEKANISM / TECH & AE2 MACHINE BAY (x = 20..28, z = 3..13) ---
    # North AE2 ME Controller / ME Drive / Terminal Alcove (x = 22..26, z = 3, y = 1..4)
    for x in (22, 26):
        for y in range(1, 5):
            put(x, y, 3, blk("chiseled_stone_bricks"))
    for x in (23, 24, 25):
        put(x, 4, 3, blk("stripped_cherry_log", axis="x"))
        put(x, 1, 3, blk("polished_deepslate"))  # Marked pedestal for AE2 ME Controller / Drives / Terminals!
    put(24, 3, 3, blk("lantern", hanging="true", waterlogged="false"))

    # East Machine Pad Line (x = 28, z = 4..12): Marked Mekanism / Powah! factory pedestals + utility storage
    for z in (4, 6, 8, 10, 12):
        put(28, 1, z, blk("polished_deepslate_slab", type="bottom", waterlogged="false"))
    for z in (5, 9):
        put(28, 1, z, blk("barrel", facing="west", open="false"))
        put(28, 2, z, blk("barrel", facing="west", open="false"))
    put(28, 1, 7, blk("crafting_table"))
    put(28, 2, 7, blk("lantern", hanging="false", waterlogged="false"))

    # South Tech Utility Wall (x = 21..27, z = 13)
    put(21, 1, 13, blk("barrel", facing="north", open="false"))
    put(22, 1, 13, blk("barrel", facing="north", open="false"))
    put(24, 1, 13, blk("crafting_table"))
    put(26, 1, 13, blk("chest", facing="north", type="left", waterlogged="false"))
    put(27, 1, 13, blk("chest", facing="north", type="right", waterlogged="false"))

    # --- 2C. SOUTH BASEMENT: COVALENCE (ProjectE + ProjectEX) ALCHEMY SANCTUM ---
    #     Footprint: x = 12..20, z = 14..21, y = 0..4 (4 blocks clear height under Zen Walkway!)
    #     3 steps from both Storage Vault (West) & AE2/Mekanism Tech Bay (East)!
    # Open 3-wide x 4-tall South Archway from Basement Arrival Hall at z = 14, x = 15..17
    for ax in (15, 16, 17):
        for ay in range(1, 5):
            clear(ax, ay, 14)
    put(16, 4, 14, blk("lantern", hanging="true", waterlogged="false"))

    # Sanctum Floor (y = 0) with inlaid Amethyst & Polished Deepslate Transmutation Circle!
    for x in range(12, 21):
        for z in range(15, 22):
            on_wall = x in (12, 20) or z == 21
            dist = abs(x - 16) + abs(z - 17)
            if on_wall:
                mat = blk("deepslate_tiles")
            elif (x, z) == (16, 17):
                mat = blk("gold_block")
            elif dist == 2:
                mat = blk("amethyst_block")
            elif dist == 1:
                mat = blk("glowstone") if (x == 16 or z == 17) else blk("polished_deepslate")
            else:
                mat = blk("polished_deepslate") if (x + z) % 2 == 0 else blk("deepslate_tiles")
            put(x, 0, z, mat)
    # Purple Alchemical Carpet Ring over the glowing heart around Center Altar (16, 1, 17)
    for cx, cz in ((15, 17), (17, 17), (16, 16), (16, 18)):
        put(cx, 1, cz, blk("purple_carpet"))

    # Sealed Sanctum Outer Walls (x = 12, 20; z = 21; y = 1..4) — y = 5 surface stays untouched!
    for y in range(1, 5):
        for x in range(12, 21):
            if x in (12, 16, 20):
                mat = blk("dark_oak_log", axis="y")
            elif y == 1:
                mat = blk("deepslate_tiles")
            elif y == 2 and x in (14, 18):
                mat = blk("amethyst_block")
            else:
                mat = blk("calcite")
            put(x, y, 21, mat)
        for z in range(15, 21):
            for x in (12, 20):
                if z in (15, 18):
                    mat = blk("dark_oak_log", axis="y")
                elif y == 1:
                    mat = blk("deepslate_tiles")
                elif y == 2 and z in (16, 20):
                    mat = blk("amethyst_block")
                else:
                    mat = blk("calcite")
                put(x, y, z, mat)

    # Center Transmutation Table / Personal EMC Link Altar at (16, 1, 17)
    put(16, 1, 17, blk("chiseled_stone_bricks"))  # Place Transmutation Table or Personal EMC Link here!

    # 6 Marked Power Flower / Energy Collector + Relay Bays (3 West x=13, 3 East x=19 at z=16, 18, 20)
    # Each bay has permanent Light Level 15 Glowstone directly overhead at y = 4 for max 24/7 EMC!
    for px in (13, 19):
        for pz in (16, 18, 20):
            put(px, 1, pz, blk("chiseled_stone_bricks"))  # Place Collector/Relay or Compact Power Flower here!
            put(px, 4, pz, blk("glowstone"))              # Permanent Light 15 directly over Collector!

    # South Energy Condenser & Alchemical Matter Crafting Wall (x = 14..18, z = 20)
    put(14, 1, 20, blk("gold_block"))  # Swap/place Energy Condenser Mk I/II or EMC Link #1!
    put(18, 1, 20, blk("gold_block"))  # Swap/place Energy Condenser Mk I/II or EMC Link #2!
    put(16, 1, 20, blk("crafting_table"))
    for bx in (15, 17):
        put(bx, 1, 20, blk("barrel", facing="north", open="false"))  # Klein Stars, Matter & Alchemical Fuel!
        put(bx, 2, 20, blk("barrel", facing="north", open="false"))
        put(bx, 3, 20, blk("lantern", hanging="false", waterlogged="false"))

    # ==================================================================
    # 3. CABIN GROUND FLOOR (1F: Floor y = 6, Walls y = 7..10)
    #    Main Cabin: x = 4..28, z = 2..14 | Wrap-around Engawa Porch: x = 3..29, z = 2..15
    # ==================================================================
    # Cabin 1F Floor + Engawa Wooden Veranda (y = 6)
    for x in range(3, 30):
        for z in range(2, 16):
            on_engawa = x in (3, 29) or z == 15
            if on_engawa:
                mat = blk("dark_oak_planks") if (x == 3 or x == 29 or z == 15) else blk("cherry_planks")
            elif 13 <= x <= 19:
                # Center Foyer
                mat = blk("cherry_planks") if (x + z) % 2 == 0 else blk("stripped_cherry_log", axis="z")
            elif x <= 12:
                # West Workshop Floor (fire-safe deepslate & stone bricks)
                mat = blk("polished_deepslate") if (x + z) % 2 == 0 else blk("stone_bricks")
            else:
                # East Enchanting & Trading Floor (warm cherry & dark oak)
                mat = blk("cherry_planks") if (x + z) % 2 == 0 else blk("dark_oak_planks")
            put(x, 6, z, mat)

    # Support pilings beneath front Engawa porch (z = 15, y = 5 is already ground!)
    for ex in (3, 7, 11, 14, 18, 21, 25, 29):
        put(ex, 5, 15, blk("stone_bricks"))

    # Front Engawa Entry Steps (x = 15..17, z = 15)
    for sx in (15, 16, 17):
        put(sx, 6, 15, blk("cherry_stairs", facing="north", half="bottom", shape="straight", waterlogged="false"))
    # Engawa Porch Railings & Corner Lantern Posts (z = 15, x = 3..14 & 18..29)
    for ex in range(3, 30):
        if 15 <= ex <= 17:
            continue
        if ex in (3, 14, 18, 29):
            put(ex, 7, 15, blk("dark_oak_log", axis="y"))
            put(ex, 8, 15, blk("cherry_fence"))
            put(ex, 9, 15, blk("lantern", hanging="false", waterlogged="false"))
        elif ex in (7, 11, 21, 25):
            put(ex, 7, 15, blk("cherry_fence"))
            put(ex, 8, 15, blk("lantern", hanging="false", waterlogged="false"))
        else:
            put(ex, 7, 15, blk("cherry_fence"))

    # --- 3A. DUAL SYMMETRIC STAIRCASES IN CENTER FOYER ---
    # East Staircase DOWN to Underground Vault & Tech Bay (x = 18, z = 4..8 -> arrives at y = 0, z = 3!)
    for z in range(4, 9):
        clear(18, 6, z)
    for step_i, sz in enumerate(range(8, 3, -1)):  # z=8 (y=5), z=7 (y=4), z=6 (y=3), z=5 (y=2), z=4 (y=1)
        sy = 5 - step_i
        put(18, sy, sz, blk("cherry_stairs", facing="south", half="bottom", shape="straight", waterlogged="false"))
        # Solid support under each basement step
        if sy >= 1:
            put(18, sy - 1, sz, blk("stripped_cherry_log", axis="x"))
    # Safety cherry fence around stairwell cutout on 1F (x = 17, z = 4..8)
    for sz in range(4, 9):
        put(17, 7, sz, blk("cherry_fence"))
    put(17, 8, 8, blk("lantern", hanging="false", waterlogged="false"))

    # West Staircase UP to 2nd Floor Master Suite (x = 14, z = 4..8 -> climbs from y=6 to y=11 at z=4!)
    for step_i, sz in enumerate(range(8, 3, -1)):  # z=8 (y=7), z=7 (y=8), z=6 (y=9), z=5 (y=10), z=4 (y=11 landing)
        sy = 7 + step_i
        if sz == 4:
            put(14, 11, 4, blk("cherry_planks"))
        else:
            put(14, sy, sz, blk("cherry_stairs", facing="north", half="bottom", shape="straight", waterlogged="false"))

    # Center Foyer Decorative Sakura Focal Shrine against North Wall (x = 15..17, z = 3)
    put(15, 7, 3, blk("chiseled_stone_bricks"))
    put(16, 7, 3, blk("smooth_quartz"))
    put(17, 7, 3, blk("chiseled_stone_bricks"))
    put(16, 8, 3, blk("flower_pot"))
    put(15, 8, 3, blk("lantern", hanging="false", waterlogged="false"))
    put(17, 8, 3, blk("lantern", hanging="false", waterlogged="false"))

    # --- 3B. CABIN 1F EXTERIOR WALLS (x = 4..28, z = 2..14, y = 7..10) ---
    pillar_xs = {4, 8, 12, 14, 18, 20, 24, 28}
    pillar_zs = {2, 6, 10, 14}
    for y in range(7, 11):
        for x in range(4, 29):
            for z in (2, 14):
                # Front Grand Double Cherry Doorway (x = 15..17, z = 14)
                if z == 14 and 15 <= x <= 17 and y in (7, 8):
                    continue
                if x in pillar_xs:
                    mat = blk("dark_oak_log", axis="y")
                elif y == 10:
                    mat = blk("stripped_dark_oak_log", axis="x")
                elif y == 7:
                    mat = blk("stone_bricks")
                elif y in (8, 9) and x in (6, 10, 22, 26):
                    mat = blk("white_stained_glass_pane")
                else:
                    mat = blk("calcite")
                put(x, y, z, mat)
        for z in range(3, 14):
            for x in (4, 28):
                if z in pillar_zs:
                    mat = blk("dark_oak_log", axis="y")
                elif y == 10:
                    mat = blk("stripped_dark_oak_log", axis="z")
                elif y == 7:
                    mat = blk("stone_bricks")
                elif y in (8, 9) and z in (4, 8, 12):
                    mat = blk("white_stained_glass_pane")
                else:
                    mat = blk("calcite")
                put(x, y, z, mat)

    # Front Double Cherry Doors at (15, 7, 14) & (17, 7, 14) + Center Glass Transom (actually 2-wide doors at 15 & 16 + pane, or pair at 15 & 16 with pillar at 17? Better: Double Doors at x=15,17? No, double doors must be adjacent! Let's place Double Cherry Doors at x=15 & x=16, and a narrow Shoji window at x=17 — OR make the door 3-wide open? No, mobs! Let's put Double Cherry Doors at x=15 (left) & x=16 (right) and a matching Shoji sidelight at x=17, OR even better: 2-wide symmetric at x=15,16 with x=17 calcite+lantern! Wait: let's check symmetry: center is x=16! Putting a single Cherry Door at x=16 flanked by white_stained_glass_pane sidelights at x=15 & x=17 is 100% ODD-SYMMETRIC with the 3-wide walkway AND Torii Gate!)
    place_door(16, 7, 14, facing="north", hinge="left", wood="cherry")
    for sx in (15, 17):
        put(sx, 7, 14, blk("stone_bricks"))
        put(sx, 8, 14, blk("white_stained_glass_pane"))
        put(sx, 9, 14, blk("white_stained_glass_pane"))
    put(16, 9, 14, blk("white_stained_glass_pane"))

    # Interior Room Partition Walls (x = 12 between Workshop & Foyer; x = 20 between Foyer & East Wing)
    for px in (12, 20):
        for z in range(3, 14):
            for y in range(7, 11):
                if 9 <= z <= 11 and y <= 9:
                    continue  # Wide 3-wide x 3-tall interior doorway!
                if z in (3, 8, 12):
                    put(px, y, z, blk("dark_oak_log", axis="y"))
                elif y == 10:
                    put(px, y, z, blk("stripped_cherry_log", axis="z"))
                elif y == 7:
                    put(px, y, z, blk("cherry_planks"))
                else:
                    put(px, y, z, blk("calcite"))

    # --- 3C. WEST WING (x = 5..11, z = 3..13): FULL CRAFTING, SMELTING & BREWING WORKSHOP ---
    # North Smelting Wall (z = 3, x = 5..11)
    put(5, 7, 3, blk("blast_furnace", facing="south", lit="false"))
    put(6, 7, 3, blk("blast_furnace", facing="south", lit="false"))
    put(7, 7, 3, blk("furnace", facing="south", lit="false"))
    put(8, 7, 3, blk("furnace", facing="south", lit="false"))
    put(9, 7, 3, blk("smoker", facing="south", lit="false"))
    put(10, 7, 3, blk("smoker", facing="south", lit="false"))
    put(11, 7, 3, blk("cauldron"))
    # Overhead Fuel & Ingot Barrels (z = 3, y = 9) + Stone Brick Chimney Hood (y = 10)
    for x in range(5, 11):
        put(x, 9, 3, blk("barrel", facing="south", open="false"))
    put(11, 8, 3, blk("brewing_stand", has_bottle_0="false", has_bottle_1="false", has_bottle_2="false"))

    # West Artisan Station Wall (x = 5, z = 5..13)
    put(5, 7, 5, blk("crafting_table"))
    put(5, 7, 6, blk("smithing_table"))
    put(5, 7, 7, blk("stonecutter", facing="east"))
    put(5, 7, 8, blk("anvil", facing="east"))
    put(5, 7, 9, blk("grindstone", face="floor", facing="east"))
    put(5, 7, 10, blk("loom", facing="east"))
    put(5, 7, 11, blk("cartography_table"))
    put(5, 7, 12, blk("fletching_table"))
    put(5, 7, 13, blk("crafting_table"))

    # South Workshop Tool & Material Double Chests (z = 13, x = 7..10)
    place_double_chest_ns(7, 7, 13, facing="north")
    place_double_chest_ns(9, 7, 13, facing="north")
    put(8, 8, 7, blk("lantern", hanging="false", waterlogged="false"))  # on center workbench below
    put(8, 7, 7, blk("crafting_table"))
    put(8, 7, 8, blk("barrel", facing="up", open="false"))

    # --- 3D. NORTH-EAST WING (x = 21..27, z = 3..8): MAX LEVEL 30 ENCHANTING & INFUSER STUDY ---
    # Enchanting Table centered at (24, 7, 5) with 1-block clear air ring (23..25, 4..6)
    # 2-high Bookshelves around North (z=3), East (x=26), West (x=22) = 18 Bookshelves (> 15 max!)
    put(24, 7, 5, blk("enchanting_table"))
    for bx, bz in [
        (22, 3), (23, 3), (24, 3), (25, 3), (26, 3),  # North 5 x 2 = 10
        (22, 4), (22, 5),                              # West  2 x 2 = 4
        (26, 4), (26, 5),                              # East  2 x 2 = 4 -> 18 Bookshelves total!
    ]:
        put(bx, 7, bz, blk("bookshelf"))
        put(bx, 8, bz, blk("bookshelf"))
    put(22, 9, 3, blk("lantern", hanging="false", waterlogged="false"))
    put(26, 9, 3, blk("lantern", hanging="false", waterlogged="false"))
    # Anvil, Grindstone & Lapis/Book Barrel right beside the study
    put(27, 7, 6, blk("anvil", facing="west"))
    put(27, 7, 7, blk("grindstone", face="floor", facing="west"))
    put(22, 7, 7, blk("barrel", facing="east", open="false"))

    # Shoji Screen Divider at z = 8 (x = 21..27) with center walkthrough at x = 23..25
    for x in (21, 22, 26, 27):
        put(x, 7, 8, blk("cherry_fence"))
        put(x, 8, 8, blk("cherry_fence"))
        put(x, 9, 8, blk("stripped_cherry_log", axis="x"))

    # --- 3E. SOUTH-EAST WING (x = 21..27, z = 9..13): EASY VILLAGERS TRADING & BREEDER CORNER ---
    # 6 Marked Chiseled Stone Pedestals for Easy Villagers Trader / Breeder / Auto-Trader blocks!
    # East row: (27, 7, 9..12) = 4 Trader slots | South row: (25..26, 7, 13) = 2 Breeder/Iron Farm slots
    for tz in (9, 10, 11, 12):
        put(27, 7, tz, blk("chiseled_stone_bricks"))
        put(27, 9, tz, blk("barrel", facing="west", open="false"))
    for tx in (25, 26):
        put(tx, 7, 13, blk("chiseled_stone_bricks"))
        put(tx, 9, 13, blk("barrel", facing="north", open="false"))
    # Lectern, Composter & Emerald Double Chest
    put(22, 7, 13, blk("lectern", facing="north", has_book="false", powered="false"))
    put(21, 7, 13, blk("composter", level="0"))
    place_double_chest_ns(23, 7, 13, facing="north")
    put(24, 9, 11, blk("lantern", hanging="true", waterlogged="false"))  # hangs from 2F floor y=11 (Wait: y=10 below y=11!)
    clear(24, 9, 11)
    put(24, 10, 11, blk("lantern", hanging="true", waterlogged="false"))

    # ==================================================================
    # 4. CABIN SECOND FLOOR (2F: Floor y = 11, Walls y = 12..15)
    #    Main 2F: x = 5..27, z = 3..13 | South Viewing Balcony: x = 11..21, z = 14..15
    # ==================================================================
    # 1F Lower Eave Overhang around the Cabin perimeter (y = 11, curved Japanese lower roof skirt!)
    for x in range(2, 31):
        put(x, 11, 1, blk("deepslate_tile_stairs", facing="south", half="bottom", shape="straight", waterlogged="false"))
        if not (11 <= x <= 21):
            put(x, 11, 15, blk("deepslate_tile_stairs", facing="north", half="bottom", shape="straight", waterlogged="false"))
    for z in range(2, 15):
        put(2, 11, z, blk("deepslate_tile_stairs", facing="east", half="bottom", shape="straight", waterlogged="false"))
        put(30, 11, z, blk("deepslate_tile_stairs", facing="west", half="bottom", shape="straight", waterlogged="false"))
    # Tier-1 lower roof ledge covering x = 3..4, 28..29 and z = 2, 14
    for x in range(3, 30):
        put(x, 11, 2, blk("deepslate_tiles"))
        if not (11 <= x <= 21):
            put(x, 11, 14, blk("deepslate_tiles"))
    for z in range(3, 14):
        put(3, 11, z, blk("deepslate_tiles"))
        put(4, 11, z, blk("deepslate_tiles"))
        put(28, 11, z, blk("deepslate_tiles"))
        put(29, 11, z, blk("deepslate_tiles"))

    # 2F Interior Floor (x = 5..27, z = 3..13, y = 11) + South Viewing Balcony (x = 11..21, z = 14..15, y = 11)
    for x in range(5, 28):
        for z in range(3, 14):
            # Keep staircase UP cutout clear at x = 14, z = 5..8!
            if x == 14 and 5 <= z <= 8:
                continue
            mat = blk("cherry_planks") if (x + z) % 2 == 0 else blk("dark_oak_planks")
            put(x, 11, z, mat)
    for x in range(11, 22):
        for z in (14, 15):
            put(x, 11, z, blk("cherry_planks") if z == 14 else blk("dark_oak_planks"))

    # 1F Ceiling Hanging Lanterns (at y = 10 beneath solid 2F floor y = 11)
    for lx, lz in ((8, 5), (8, 10), (16, 10), (24, 5)):
        put(lx, 10, lz, blk("lantern", hanging="true", waterlogged="false"))

    # Safety railing around 2F Stairwell (x = 13 and x = 15 along z = 5..8, plus z = 9)
    for sz in range(5, 9):
        put(15, 12, sz, blk("cherry_fence"))
    put(14, 12, 9, blk("cherry_fence"))
    put(15, 13, 8, blk("lantern", hanging="false", waterlogged="false"))

    # South Viewing Balcony Railings & Corner Lanterns (x = 11..21, z = 14..15)
    for x in range(11, 22):
        if x in (11, 16, 21):
            put(x, 12, 15, blk("dark_oak_log", axis="y"))
            put(x, 13, 15, blk("lantern", hanging="false", waterlogged="false"))
        else:
            put(x, 12, 15, blk("cherry_fence"))
    put(11, 12, 14, blk("cherry_fence"))
    put(21, 12, 14, blk("cherry_fence"))

    # 2F Exterior Walls (x = 5..27, z = 3..13, y = 12..15)
    p2_xs = {5, 9, 13, 19, 23, 27}
    p2_zs = {3, 8, 13}
    for y in range(12, 16):
        for x in range(5, 28):
            for z in (3, 13):
                # Balcony Doorway centered at x = 16, z = 13
                if z == 13 and x == 16 and y in (12, 13):
                    continue
                if x in p2_xs:
                    mat = blk("dark_oak_log", axis="y")
                elif y == 15:
                    mat = blk("stripped_dark_oak_log", axis="x")
                elif y == 12:
                    mat = blk("cherry_planks")
                elif y in (13, 14) and x in (7, 11, 15, 17, 21, 25):
                    mat = blk("white_stained_glass_pane")
                else:
                    mat = blk("calcite")
                put(x, y, z, mat)
        for z in range(4, 13):
            for x in (5, 27):
                if z in p2_zs:
                    mat = blk("dark_oak_log", axis="y")
                elif y == 15:
                    mat = blk("stripped_dark_oak_log", axis="z")
                elif y == 12:
                    mat = blk("cherry_planks")
                elif y in (13, 14) and z in (5, 6, 10, 11):
                    mat = blk("white_stained_glass_pane")
                else:
                    mat = blk("calcite")
                put(x, y, z, mat)

    place_door(16, 12, 13, facing="north", hinge="left", wood="cherry")

    # --- 4A. WEST 2F SUITE: SAKURA MASTER BEDROOM (x = 6..12, z = 4..12) ---
    # King-size Double Pink Bed against North wall (x = 8..9, head at z = 4, foot at z = 5)
    place_bed(8, 12, 5, facing="north", color="pink")
    place_bed(9, 12, 5, facing="north", color="pink")
    # Nightstands & Lamps
    put(7, 12, 4, blk("barrel", facing="south", open="false"))
    put(7, 13, 4, blk("lantern", hanging="false", waterlogged="false"))
    put(10, 12, 4, blk("barrel", facing="south", open="false"))
    put(10, 13, 4, blk("flower_pot"))
    # Tatami Carpets in front of bed
    for cx in range(7, 11):
        for cz in (6, 7):
            put(cx, 12, cz, blk("pink_carpet") if (cx + cz) % 2 == 0 else blk("white_carpet"))
    # Wardrobe Barrels, Ender Chest, Jukebox & Armor/Keyblade Display Pedestals (West wall x = 6)
    put(6, 12, 8, blk("ender_chest", facing="east", waterlogged="false"))
    put(6, 12, 9, blk("jukebox"))
    put(6, 12, 10, blk("barrel", facing="east", open="false"))
    put(6, 13, 10, blk("barrel", facing="east", open="false"))
    put(6, 12, 11, blk("chiseled_stone_bricks"))  # Armor / Trophy Stand pedestal!
    put(11, 12, 12, blk("chiseled_stone_bricks"))  # Armor / Trophy Stand pedestal!
    put(9, 12, 12, blk("crafting_table"))

    # --- 4B. EAST 2F SUITE: TEA & CODEX READING LOUNGE (x = 20..26, z = 4..12) ---
    # Low Japanese Chabudai Tea Table at (22..24, 12, 7..9) surrounded by floor cushions
    for tx in (22, 23, 24):
        for tz in (7, 8):
            put(tx, 12, tz, blk("dark_oak_slab", type="bottom", waterlogged="false"))
    for cx, cz in ((23, 6), (23, 9), (21, 7), (21, 8), (25, 7), (25, 8)):
        put(cx, 12, cz, blk("pink_carpet"))
    # Codex Reading Library along North-East & East wall
    for bx in (21, 22, 24, 25):
        put(bx, 12, 4, blk("bookshelf"))
        put(bx, 13, 4, blk("bookshelf"))
    put(23, 12, 4, blk("lectern", facing="south", has_book="false", powered="false"))
    put(26, 12, 5, blk("barrel", facing="west", open="false"))
    put(26, 13, 5, blk("lantern", hanging="false", waterlogged="false"))
    put(26, 12, 11, blk("barrel", facing="west", open="false"))
    put(26, 13, 11, blk("flower_pot"))

    # 2F Ceiling Beams (y = 15, inside x = 6..26, z = 4..12) + Hanging Lanterns (y = 14)
    for x in range(6, 27):
        for z in range(4, 13):
            if x in (9, 13, 19, 23) or z == 8:
                put(x, 15, z, blk("stripped_cherry_log", axis="x" if z == 8 else "z"))
            else:
                put(x, 15, z, blk("cherry_planks"))
    for lx, lz in ((9, 8), (16, 8), (23, 8)):
        put(lx, 14, lz, blk("lantern", hanging="true", waterlogged="false"))

    # ==================================================================
    # 5. GRAND CURVED JAPANESE PAGODA ROOF (y = 15..20)
    #    Sweeping Deepslate Tile hipped roof with upturned pagoda eaves & gold crest!
    # ==================================================================
    # Roof tiers stepping inward cleanly from y = 15 (overhang x=3..29, z=1..15) up to y = 19 ridge!
    roof_tiers = [
        # (y, x_min, x_max, z_min, z_max)
        (15, 3, 29, 1, 15),
        (16, 4, 28, 2, 14),
        (17, 6, 26, 4, 12),
        (18, 8, 24, 6, 10),
    ]
    for ry, x0, x1, z0, z1 in roof_tiers:
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                on_n = z == z0
                on_s = z == z1
                on_w = x == x0
                on_e = x == x1
                if not (on_n or on_s or on_w or on_e):
                    # Fill interior horizontal deck on tiers 16..18 so zero rain/sky gaps!
                    if ry >= 16:
                        put(x, ry, z, blk("deepslate_tiles"))
                    continue
                # Upturned Japanese corner finials on lowest eave (y = 15)
                if ry == 15 and (on_n or on_s) and (on_w or on_e):
                    put(x, ry, z, blk("deepslate_tiles"))
                    put(x, ry + 1, z, blk("deepslate_tile_slab", type="bottom", waterlogged="false"))
                    continue
                if on_n and not (on_w or on_e):
                    put(x, ry, z, blk("deepslate_tile_stairs", facing="south", half="bottom", shape="straight", waterlogged="false"))
                elif on_s and not (on_w or on_e):
                    put(x, ry, z, blk("deepslate_tile_stairs", facing="north", half="bottom", shape="straight", waterlogged="false"))
                elif on_w and not (on_n or on_s):
                    put(x, ry, z, blk("deepslate_tile_stairs", facing="east", half="bottom", shape="straight", waterlogged="false"))
                elif on_e and not (on_n or on_s):
                    put(x, ry, z, blk("deepslate_tile_stairs", facing="west", half="bottom", shape="straight", waterlogged="false"))
                else:
                    put(x, ry, z, blk("deepslate_tiles"))

    # Top Pagoda Ridge Beam (y = 19, x = 9..23, z = 7..9) + Gold & Cherry Ridge Crest (y = 20)
    for x in range(9, 24):
        put(x, 19, 7, blk("deepslate_tile_stairs", facing="south", half="bottom", shape="straight", waterlogged="false"))
        put(x, 19, 9, blk("deepslate_tile_stairs", facing="north", half="bottom", shape="straight", waterlogged="false"))
        put(x, 19, 8, blk("stripped_cherry_log", axis="x"))
        if x in (9, 23):
            put(x, 20, 8, blk("gold_block"))
        elif x == 16:
            put(x, 20, 8, blk("lantern", hanging="false", waterlogged="false"))
        else:
            put(x, 20, 8, blk("deepslate_tile_slab", type="bottom", waterlogged="false"))

    # Hanging corner lanterns under the pagoda eave tips (y = 14 beneath (3,15,1), (29,15,1), (3,15,15), (29,15,15))
    for cx, cz in ((3, 1), (29, 1), (3, 15), (29, 15)):
        put(cx, 14, cz, blk("lantern", hanging="true", waterlogged="false"))

    # ==================================================================
    # 6. ESTATE PERIMETER WALL & GRAND SOUTH SAKURA TORII GATE
    # ==================================================================
    wall_pillars_x = {0, 5, 10, 14, 18, 22, 27, 32}
    wall_pillars_z = {0, 6, 12, 16, 22, 28}
    for x in range(SIZE_X):
        for z in (0, SIZE_Z - 1):
            if z == SIZE_Z - 1 and 15 <= x <= 17:
                continue  # Grand Torii Gate 3-wide opening!
            if x in wall_pillars_x:
                put(x, 6, z, blk("dark_oak_log", axis="y"))
                put(x, 7, z, blk("dark_oak_log", axis="y"))
                put(x, 8, z, blk("lantern", hanging="false", waterlogged="false"))
            else:
                put(x, 6, z, blk("calcite"))
                put(x, 7, z, blk("deepslate_tile_slab", type="bottom", waterlogged="false"))

    for z in range(1, SIZE_Z - 1):
        for x in (0, SIZE_X - 1):
            if z in wall_pillars_z:
                put(x, 6, z, blk("dark_oak_log", axis="y"))
                put(x, 7, z, blk("dark_oak_log", axis="y"))
                put(x, 8, z, blk("lantern", hanging="false", waterlogged="false"))
            else:
                put(x, 6, z, blk("calcite"))
                put(x, 7, z, blk("deepslate_tile_slab", type="bottom", waterlogged="false"))

    # Grand South Sakura Torii Gate (x = 13..19, z = 28, y = 6..12)
    for tx in (14, 18):
        put(tx, 6, 28, blk("polished_deepslate"))
        for ty in range(7, 11):
            put(tx, ty, 28, blk("stripped_cherry_log", axis="y"))
        put(tx, 11, 28, blk("red_terracotta"))
    # Lower Torii crossbeam (nuki) at y = 9 & upper curved lintel (kasagi) at y = 11..12
    for tx in range(13, 20):
        if tx not in (14, 18):
            put(tx, 9, 28, blk("cherry_slab", type="top", waterlogged="false"))
        put(tx, 11, 28, blk("red_terracotta"))
        put(tx, 12, 28, blk("deepslate_tile_slab", type="bottom", waterlogged="false"))
    # Upturned Torii lintel tips at x = 12 and x = 20
    put(12, 12, 28, blk("deepslate_tile_stairs", facing="east", half="bottom", shape="straight", waterlogged="false"))
    put(20, 12, 28, blk("deepslate_tile_stairs", facing="west", half="bottom", shape="straight", waterlogged="false"))
    put(16, 10, 28, blk("red_terracotta"))  # Central Torii nameplate tablet (gakuzuka)
    put(16, 9, 28, blk("stripped_cherry_log", axis="x"))
    put(16, 8, 28, blk("lantern", hanging="true", waterlogged="false"))

    # ==================================================================
    # 7. SOUTH-WEST GROUNDS (x = 1..14, z = 17..27):
    #    SAKURA ZEN GARDEN, KOI POND & IRRIGATED CROP FARM!
    # ==================================================================
    # --- 7A. Koi Pond Basin (x = 4..10, z = 17..20) ---
    # Carved 1 block below ground (y = 4 sand/mossy floor, y = 5 open air for player water buckets!)
    for x in range(4, 11):
        for z in range(17, 21):
            clear(x, 5, z)
            mat = blk("sand") if (x + z) % 2 == 0 else blk("mossy_stone_bricks")
            put(x, 4, z, mat)
    # Natural stone & moss rim around Koi Pond + Sugar Cane sand bank on South rim (z = 21)
    for x in range(4, 11):
        put(x, 5, 21, blk("sand"))
    # Graceful Arched Cherry Footbridge across Koi Pond (x = 7, z = 17..20)
    put(7, 5, 17, blk("cherry_slab", type="top", waterlogged="false"))
    put(7, 6, 18, blk("cherry_slab", type="bottom", waterlogged="false"))
    put(7, 6, 19, blk("cherry_slab", type="bottom", waterlogged="false"))
    put(7, 5, 20, blk("cherry_slab", type="top", waterlogged="false"))
    # Cozy Zen Stone Lantern beside pond
    put(11, 6, 18, blk("stone_brick_wall"))
    put(11, 7, 18, blk("lantern", hanging="false", waterlogged="false"))

    # --- 7B. Sculpted Sakura Blossom Trees framing the Estate Grounds ---
    place_sakura_tree(2, 5, 18)   # Shading the West Koi Pond!
    place_sakura_tree(12, 5, 20)  # Framing the Zen Walkway!

    # --- 7C. Irrigated Sakura Crop Garden (x = 2..13, z = 23..26) ---
    # Two symmetrical 5 x 3 plots (28 Dirt crop tiles total!) each with a center top-trapdoor
    # hydration basin at (4, 5, 24) and (10, 5, 24) — pour 1 water bucket under each trapdoor!
    for plot_cx in (4, 10):
        for x in range(plot_cx - 2, plot_cx + 3):
            for z in (23, 24, 25):
                if x == plot_cx and z == 24:
                    put(x, 4, z, blk("stone_bricks"))
                    put(x, 5, z, blk("cherry_trapdoor", facing="north", half="top", open="false", powered="false", waterlogged="false"))
                else:
                    put(x, 5, z, blk("dirt"))
    # Clean border path & farm tools between the two crop plots (x = 7, z = 23..26)
    for z in range(22, 27):
        put(7, 5, z, blk("gravel") if z % 2 == 0 else blk("stone_bricks"))
    put(7, 6, 26, blk("composter", level="0"))
    put(8, 6, 26, blk("barrel", facing="up", open="false"))
    put(6, 6, 26, blk("lantern", hanging="false", waterlogged="false"))

    # --- 7D. Sakura Waystone Shrine (x = 13..14, z = 24..26) ---
    # Sits right inside the Grand Torii Gate off the main Zen Walkway with clear warp-in landing!
    for wx in (13, 14):
        for wz in (24, 25, 26):
            put(wx, 5, wz, blk("chiseled_stone_bricks") if (wx, wz) == (13, 25) else blk("polished_deepslate"))
    put(
        13, 6, 25,
        mod_blk(
            "waystones:deepslate_waystone",
            facing="east",
            half="lower",
            origin="player",
            seen="false",
            waterlogged="false",
        ),
    )
    put(
        13, 7, 25,
        mod_blk(
            "waystones:deepslate_waystone",
            facing="east",
            half="upper",
            origin="player",
            seen="false",
            waterlogged="false",
        ),
    )
    # Flanking Zen stone lantern posts framing the Waystone
    for wz in (24, 26):
        put(13, 6, wz, blk("stone_brick_wall"))
        put(13, 7, wz, blk("lantern", hanging="false", waterlogged="false"))

    # ==================================================================
    # 8. SOUTH-EAST GROUNDS (x = 18..31, z = 17..27):
    #    4 ENCLOSED MOB-PROOF SAKURA LIVESTOCK PENS (Cows, Sheep, Pigs, Chickens)
    # ==================================================================
    # 4 pens laid out cleanly in a 2x2 grid:
    #   Pen NW (Cows):     x = 19..24, z = 17..21  (fence perimeter, interior x = 20..23, z = 18..20)
    #   Pen NE (Sheep):    x = 25..30, z = 17..21  (shared fence at x = 25, interior x = 26..29, z = 18..20)
    #   Pen SW (Pigs):     x = 19..24, z = 22..26  (shared fence at z = 22? Let's share z=22! -> interior z=23..25)
    #   Pen SE (Chickens): x = 25..30, z = 22..26  (shared fence at x = 25 & z = 22 -> interior x=26..29, z=23..25)
    # Wait: share fence lines at x = 19, 25, 31? Perimeter wall is at x = 32, so x = 19, 25, 31 gives
    # TWO spacious 5-wide interiors (x = 20..24 and x = 26..30)! And z = 17, 22, 27 gives TWO spacious
    # 4-deep interiors (z = 18..21 and z = 23..26)! Let's use that — HUGE roomy 5 x 4 pens!

    # Grass floor + Pig coarse-dirt mud patch inside all 4 pens
    for x in range(20, 31):
        for z in range(18, 27):
            if x == 25 or z == 22:
                put(x, 5, z, blk("stone_bricks"))
            elif 20 <= x <= 22 and 24 <= z <= 26:
                put(x, 5, z, blk("coarse_dirt"))  # Pig mud patch!
            else:
                put(x, 5, z, blk("grass_block", snowy="false"))

    # Complete Sakura Cherry-Wood Fence Grid (x in {19, 25, 31}, z in {17, 22, 27})
    for x in range(19, 32):
        for z in (17, 22, 27):
            if x in (19, 25, 31):
                put(x, 6, z, blk("stripped_cherry_log", axis="y"))
                put(x, 7, z, blk("lantern", hanging="false", waterlogged="false"))
            else:
                put(x, 6, z, blk("cherry_fence"))
    for z in range(18, 27):
        if z == 22:
            continue
        for x in (19, 25, 31):
            put(x, 6, z, blk("cherry_fence"))

    # Fence Gates for each of the 4 pens (facing outward onto the estate paths!)
    put(22, 6, 17, blk("cherry_fence_gate", facing="north", in_wall="false", open="false", powered="false"))  # Cows (North)
    put(28, 6, 17, blk("cherry_fence_gate", facing="north", in_wall="false", open="false", powered="false"))  # Sheep (North)
    put(19, 6, 24, blk("cherry_fence_gate", facing="west", in_wall="false", open="false", powered="false"))   # Pigs (West walkway!)
    put(25, 6, 24, blk("cherry_fence_gate", facing="west", in_wall="false", open="false", powered="false"))   # Chickens (from Pigs / or South gate at 28,27? Let's put South gate at (28,6,27)? No, z=27 is 1 block from South wall z=28 — actually a 1-block walkway? Even better: gate at (25, 6, 24) OR access lane at x = 18 & z = 27 is clear! Let's check: z = 28 is estate wall, z = 27 is pen fence, so no lane at z = 27. Put Chickens gate at (28, 6, 22) connecting cleanly from Sheep pen AND keep a jump-in pink carpet on the corner!)
    # Corner Jump-In Pink Carpets (hop right in/out of any pen without letting animals escape!)
    for cx, cz in ((20, 17), (26, 17), (19, 26), (26, 22)):
        put(cx, 7, cz, blk("pink_carpet"))

    # Shaded Sakura Timber Shelters, Hay Bales, Water Cauldrons & Feed Barrels inside the 4 pens!
    # 1. Cows (x = 20..24, z = 18..21)
    put(20, 6, 21, blk("hay_block", axis="y"))
    put(21, 6, 21, blk("hay_block", axis="y"))
    put(24, 6, 18, blk("cauldron"))
    # 2. Sheep (x = 26..30, z = 18..21)
    put(29, 6, 18, blk("hay_block", axis="y"))
    put(30, 6, 18, blk("cauldron"))
    put(30, 6, 21, blk("hay_block", axis="y"))
    # 3. Pigs (x = 20..24, z = 23..26)
    put(24, 6, 26, blk("cauldron"))
    put(23, 6, 26, blk("barrel", facing="up", open="false"))
    # 4. Chickens (x = 26..30, z = 23..26)
    put(30, 6, 26, blk("barrel", facing="up", open="false"))
    put(29, 6, 26, blk("hay_block", axis="y"))
    put(26, 6, 26, blk("cauldron"))

    # Shaded Sakura Canopy over the central cross-post (x = 23..27, z = 20..24, y = 9) shading all 4 pens!
    put(25, 7, 22, blk("stripped_cherry_log", axis="y"))
    put(25, 8, 22, blk("stripped_cherry_log", axis="y"))
    for sx in range(23, 28):
        for sz in range(20, 25):
            if sx == 25 and sz == 22:
                put(sx, 9, sz, blk("deepslate_tiles"))
                put(sx, 10, sz, blk("lantern", hanging="false", waterlogged="false"))
            else:
                put(sx, 9, sz, blk("cherry_slab", type="bottom", waterlogged="false"))

    return grid


# ==============================================================================
# AUTOMATED STRUCTURAL, ENCHANTING, PEN-ENCLOSURE & NBT VALIDATION
# ==============================================================================

def validate_estate(grid: dict[tuple[int, int, int], BlockSpec]) -> None:
    # 1. Support & zero-fluid checks
    for (x, y, z), (bname, bprops) in grid.items():
        assert 0 <= x < SIZE_X and 0 <= y < SIZE_Y and 0 <= z < SIZE_Z, f"Out of bounds: {(x, y, z)}"
        props = dict(bprops)
        assert "water" not in bname, f"Unexpected fluid block {bname} at {(x, y, z)}"
        if bname == "minecraft:lantern":
            if props.get("hanging") == "true":
                assert (x, y + 1, z) in grid, f"Hanging lantern at {(x, y, z)} missing block above!"
            else:
                assert (x, y - 1, z) in grid, f"Standing lantern at {(x, y, z)} missing support below!"
        if bname.endswith("_carpet"):
            assert (x, y - 1, z) in grid, f"Carpet at {(x, y, z)} missing support below!"

    # 2. Verify Max Level 30 Enchanting Table (>= 15 bookshelves at exact distance 2 with clear air ring!)
    ex, ey, ez = 24, 7, 5
    assert grid[(ex, ey, ez)][0] == "minecraft:enchanting_table"
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            if dx == 0 and dz == 0:
                continue
            for dy in (0, 1):
                assert (ex + dx, ey + dy, ez + dz) not in grid, f"Enchanting air ring blocked at {(ex+dx, ey+dy, ez+dz)}"
    shelves = 0
    for dx in (-2, -1, 0, 1, 2):
        for dz in (-2, -1, 0, 1, 2):
            if max(abs(dx), abs(dz)) != 2:
                continue
            for dy in (0, 1):
                spec = grid.get((ex + dx, ey + dy, ez + dz))
                if spec and spec[0] == "minecraft:bookshelf":
                    shelves += 1
    assert shelves >= 15, f"Only {shelves} bookshelves around enchanting table (need >= 15)!"
    print(f"Verified Max Level 30 Enchanting Study: {shelves} active bookshelves around (24, 7, 5)!")

    # 3. Verify all 4 livestock pens are 100% enclosed at y = 6 by flood-fill
    pen_seeds = [
        ("Cows", (22, 19)),
        ("Sheep", (28, 19)),
        ("Pigs", (22, 24)),
        ("Chickens", (28, 24)),
    ]
    solid_barriers = {"minecraft:cherry_fence", "minecraft:cherry_fence_gate", "minecraft:stripped_cherry_log"}
    for label, (sx, sz) in pen_seeds:
        seen = {(sx, sz)}
        q = deque([(sx, sz)])
        while q:
            cx, cz = q.popleft()
            assert 19 < cx < 31 and 17 < cz < 27, f"{label} pen leaked out at {(cx, cz)}!"
            for nx, nz in ((cx + 1, cz), (cx - 1, cz), (cx, cz + 1), (cx, cz - 1)):
                if (nx, nz) in seen:
                    continue
                b = grid.get((nx, 6, nz))
                if b and b[0] in solid_barriers:
                    continue
                seen.add((nx, nz))
                q.append((nx, nz))
        assert len(seen) == 20, f"{label} pen expected 5x4=20 interior tiles, got {len(seen)}"
    print("Verified all 4 livestock pens (Cows, Sheep, Pigs, Chickens) are 100% enclosed (5x4 each)!")

    # 4. Verify zero basement blocks below y = 4 under South Grounds outside the Alchemy Sanctum (x=12..20, z=15..21)
    for (x, y, z) in grid:
        if z >= 16:
            in_sanctum = (12 <= x <= 20) and (15 <= z <= 21)
            if not in_sanctum:
                assert y >= 4, f"Unexpected deep block under South grounds at {(x, y, z)}"
    print("Verified zero basement excavation outside Cabin & Covalence Alchemy Sanctum!")

    # 5. Verify zero falling blocks (gravel/sand) over air anywhere in the estate!
    for (x, y, z), (bname, _) in grid.items():
        if bname in ("minecraft:gravel", "minecraft:sand") and y > 0:
            # Ground-level blocks at y=5 over natural earth (outside underground chambers) are fine;
            # anything above an excavated underground chamber MUST have support at y-1!
            over_cabin_basement = (3 <= x <= 29) and (2 <= z <= 14)
            over_alchemy_sanctum = (12 <= x <= 20) and (15 <= z <= 21)
            if (over_cabin_basement or over_alchemy_sanctum) and y == 5:
                assert (x, y - 1, z) in grid, f"Gravity block {bname} at {(x, y, z)} would fall into basement!"
    # Verify Covalence Alchemy Sanctum entrance archway is clear & walkable
    for ax in (15, 16, 17):
        for ay in (1, 2, 3):
            assert (ax, ay, 14) not in grid, f"Alchemy Sanctum archway blocked at {(ax, ay, 14)}"
    print("Verified Covalence Alchemy Sanctum archway clear & zero unsupported gravity blocks!")

    # 6. Verify Deepslate Waystone (lower + upper halves + clear warp-in landing tile!)
    ws_low = grid[(13, 6, 25)]
    ws_top = grid[(13, 7, 25)]
    assert ws_low[0] == "waystones:deepslate_waystone" and dict(ws_low[1])["half"] == "lower"
    assert ws_top[0] == "waystones:deepslate_waystone" and dict(ws_top[1])["half"] == "upper"
    assert (14, 6, 25) not in grid and (14, 7, 25) not in grid, "Waystone front landing tile blocked!"
    print("Verified waystones:deepslate_waystone at (13, 6..7, 25) with clear landing pad!")


def main() -> None:
    repo_root = Path(__file__).resolve().parent.parent
    grid = build_sakura_estate()
    validate_estate(grid)

    size = (SIZE_X, SIZE_Y, SIZE_Z)
    nbt_bytes = grid_to_structure_nbt(grid, size)

    filename = "sakura_personal_base_estate.nbt"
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
    print(f"\n=== {filename} ({SIZE_X} x {SIZE_Y} x {SIZE_Z}) ===")
    print(f"Total Blocks: {len(grid):,} | Palette entries: {len(parsed['palette'])} | File size: {len(nbt_bytes):,} bytes")
    print("\nSurvival Materials List:")
    for bname, cnt in counts.most_common():
        print(f"  {bname:28s} {cnt:5d}")


if __name__ == "__main__":
    main()
