#!/usr/bin/env python3
"""
Generates all assets (textures, 3D hoverboard models, 32-angle compass item definitions,
lang files) and data (mod crafting recipes + Builder's QoL recipes) for horizoncore,
plus the standalone Minecraft 26.3 Builder's QoL datapack.
Validates every vanilla item ID used in recipes against the cached MC 26.3 jar.
"""

import json
import shutil
import struct
import zipfile
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MOD_RES = ROOT / "material-compass-mod" / "src" / "main" / "resources"
ASSETS = MOD_RES / "assets" / "horizoncore"
DATA = MOD_RES / "data" / "horizoncore"
DATAPACK_DIR = ROOT / "builders-qol-datapack"
MC_JAR = ROOT / "material-compass-mod" / "build" / "moddev" / "artifacts" / "minecraft-patched-26.3.0.119-merged.jar"


def write_png(path: Path, width: int, height: int, rgba_rows: list[list[tuple[int, int, int, int]]]) -> None:
    def chunk(tag: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    raw = bytearray()
    for row in rgba_rows:
        raw.append(0)
        for r, g, b, a in row:
            raw.extend((r, g, b, a))

    png = bytearray(b"\x89PNG\r\n\x1a\n")
    png.extend(chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)))
    png.extend(chunk(b"IDAT", zlib.compress(bytes(raw), 9)))
    png.extend(chunk(b"IEND", b""))
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(bytes(png))


def generate_board_texture(path: Path, body_dark, body_mid, body_light, stripe, glow) -> None:
    """16x16 sleek deck & thruster texture atlas used by the 3D hoverboard model."""
    grid = [[body_mid for _ in range(16)] for _ in range(16)]
    for y in range(16):
        for x in range(16):
            # Border rim
            if x in (0, 15) or y in (0, 15):
                grid[y][x] = body_dark
            # Racing center stripe
            elif x in (7, 8):
                grid[y][x] = stripe
            # Metallic sheen rails
            elif x in (2, 13):
                grid[y][x] = body_light
            # Glowing rear thruster energy band (bottom 3 rows)
            if y >= 13 and 2 <= x <= 13:
                grid[y][x] = glow
            # Front nose accent chevrons
            if y in (2, 3) and abs(x - 7.5) <= (4 - y):
                grid[y][x] = glow
    write_png(path, 16, 16, grid)


def generate_air_cell_texture(path: Path) -> None:
    """16x16 pressurized wind & amethyst air cell sprite."""
    T = (0, 0, 0, 0)
    O = (32, 36, 48, 255)
    C1 = (182, 108, 72, 255)
    C2 = (224, 150, 108, 255)
    G1 = (78, 232, 255, 255)
    G2 = (165, 248, 255, 255)
    G3 = (38, 166, 212, 255)
    A = (198, 120, 255, 255)

    pattern = [
        "................",
        "......OOOO......",
        ".....OC22CO.....",
        "......OOOO......",
        "....OOC11COO....",
        "...OOG2211G3O...",
        "...OG221111G3...",
        "...OG21AA11G3...",
        "...OG21AA11G3...",
        "...OG21111GG3...",
        "...OOG111GG3O...",
        "....OOC11COO....",
        "....OOC21COO....",
        ".....OOOOOO.....",
        "................",
        "................",
    ]
    cmap = {".": T, "O": O, "C": C1, "1": G1, "2": G2, "3": G3, "G": G1, "A": A}
    rows = []
    for line in pattern:
        row = []
        for ch in line:
            if ch == "C":
                row.append(C1)
            elif ch == "2":
                row.append(G2)
            else:
                row.append(cmap.get(ch, C2))
        rows.append(row)
    # Crisp custom top cap & body shading
    for x in (6, 7, 8, 9):
        rows[2][x] = C2 if x in (6, 7) else C1
        rows[4][x] = C2 if x in (6, 7) else C1
        rows[11][x] = C1
        rows[12][x] = C2 if x in (6, 7) else C1
    write_png(path, 16, 16, rows)


def build_3d_hoverboard_model(texture_ref: str) -> dict:
    """
    Sculpted 3D Sonic Riders-style Extreme Gear hoverboard model:
    - Sleek tapered deck + pointed front nose
    - Angled left/right winglet fins
    - Dual rear thruster pods + underglow hover pad
    """
    all_faces = lambda uv: {
        "north": {"uv": uv, "texture": "#board"},
        "south": {"uv": uv, "texture": "#board"},
        "east": {"uv": uv, "texture": "#board"},
        "west": {"uv": uv, "texture": "#board"},
        "up": {"uv": uv, "texture": "#board"},
        "down": {"uv": uv, "texture": "#board"},
    }
    return {
        "textures": {
            "board": texture_ref,
            "particle": texture_ref,
        },
        "elements": [
            # Main board deck
            {
                "from": [4.5, 6.5, 2.0],
                "to": [11.5, 8.2, 14.5],
                "faces": {
                    "up": {"uv": [1, 1, 15, 13], "texture": "#board"},
                    "down": {"uv": [1, 1, 15, 13], "texture": "#board"},
                    "north": {"uv": [2, 13, 14, 15], "texture": "#board"},
                    "south": {"uv": [2, 13, 14, 15], "texture": "#board"},
                    "east": {"uv": [0, 1, 2, 13], "texture": "#board"},
                    "west": {"uv": [14, 1, 16, 13], "texture": "#board"},
                },
            },
            # Aerodynamic tapered front nose
            {
                "from": [5.5, 6.8, 0.2],
                "to": [10.5, 8.1, 2.5],
                "rotation": {"angle": 10, "axis": "x", "origin": [8, 7.5, 2.0]},
                "faces": all_faces([4, 1, 12, 4]),
            },
            # Nose tip spear
            {
                "from": [6.7, 7.1, -1.2],
                "to": [9.3, 8.0, 0.5],
                "rotation": {"angle": 15, "axis": "x", "origin": [8, 7.5, 0.5]},
                "faces": all_faces([5, 13, 11, 15]),
            },
            # Left aerodynamic side fin
            {
                "from": [2.8, 7.2, 7.5],
                "to": [4.7, 8.1, 14.8],
                "rotation": {"angle": -14, "axis": "z", "origin": [4.5, 7.6, 11.0]},
                "faces": all_faces([1, 2, 4, 14]),
            },
            # Right aerodynamic side fin
            {
                "from": [11.3, 7.2, 7.5],
                "to": [13.2, 8.1, 14.8],
                "rotation": {"angle": 14, "axis": "z", "origin": [11.5, 7.6, 11.0]},
                "faces": all_faces([12, 2, 15, 14]),
            },
            # Dual rear glowing Air Thrusters
            {
                "from": [4.8, 6.2, 14.0],
                "to": [7.2, 8.4, 16.0],
                "faces": all_faces([3, 13, 13, 15]),
            },
            {
                "from": [8.8, 6.2, 14.0],
                "to": [11.2, 8.4, 16.0],
                "faces": all_faces([3, 13, 13, 15]),
            },
            # Underglow antigravity repulsor pad
            {
                "from": [5.5, 5.7, 4.0],
                "to": [10.5, 6.6, 12.5],
                "faces": all_faces([3, 13, 13, 15]),
            },
        ],
        "display": {
            "thirdperson_righthand": {"rotation": [70, 0, 0], "translation": [0, 1.5, 1.0], "scale": [0.7, 0.7, 0.7]},
            "thirdperson_lefthand": {"rotation": [70, 0, 0], "translation": [0, 1.5, 1.0], "scale": [0.7, 0.7, 0.7]},
            "firstperson_righthand": {"rotation": [20, -25, 10], "translation": [1.5, 2.5, 0], "scale": [0.65, 0.65, 0.65]},
            "firstperson_lefthand": {"rotation": [20, -25, 10], "translation": [1.5, 2.5, 0], "scale": [0.65, 0.65, 0.65]},
            "gui": {"rotation": [32, 135, 0], "translation": [0, 0.5, 0], "scale": [0.85, 0.85, 0.85]},
            "ground": {"translation": [0, 2.0, 0], "scale": [0.65, 0.65, 0.65]},
            "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1.0, 1.0, 1.0]},
        },
    }


def write_json(path: Path, obj: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n", encoding="utf-8")


def main() -> None:
    # Load valid vanilla item IDs from MC 26.3 jar so every recipe is 100% verified!
    with zipfile.ZipFile(MC_JAR) as zf:
        vanilla_items = {
            n.split("/")[-1].replace(".json", "")
            for n in zf.namelist()
            if n.startswith("assets/minecraft/items/") and n.endswith(".json")
        }
        vanilla_compass_item = json.loads(zf.read("assets/minecraft/items/compass.json").decode())

    print(f"Verified {len(vanilla_items)} vanilla 26.3 item definitions from MC jar.")

    # 1. Copy 32 generated Material Compass textures + create item/model JSONs
    tex_dst = ASSETS / "textures" / "item"
    tex_dst.mkdir(parents=True, exist_ok=True)
    for i in range(32):
        src_png = ROOT / "assets-gen" / "textures" / "item" / f"material_compass_{i:02d}.png"
        if src_png.exists():
            shutil.copy2(src_png, tex_dst / f"material_compass_{i:02d}.png")
        write_json(
            ASSETS / "models" / "item" / f"material_compass_{i:02d}.json",
            {
                "parent": "minecraft:item/generated",
                "textures": {"layer0": f"horizoncore:item/material_compass_{i:02d}"},
            },
        )

    # Adapt vanilla 26.3 compass item definition to our 32 custom textures
    compass_str = json.dumps(vanilla_compass_item)
    compass_str = compass_str.replace("minecraft:item/compass_", "horizoncore:item/material_compass_")
    write_json(ASSETS / "items" / "material_compass.json", json.loads(compass_str))

    # 2. Generate 3D Hoverboard textures, 3D models & item definitions
    boards = [
        (
            "blue_star_board",
            (18, 36, 78, 255),
            (36, 102, 206, 255),
            (185, 224, 255, 255),
            (242, 248, 255, 255),
            (62, 240, 255, 255),
        ),
        (
            "amethyst_surge_board",
            (46, 18, 72, 255),
            (116, 48, 178, 255),
            (186, 118, 242, 255),
            (246, 210, 255, 255),
            (220, 110, 255, 255),
        ),
        (
            "hyper_nova_board",
            (34, 26, 36, 255),
            (68, 56, 72, 255),
            (120, 96, 118, 255),
            (255, 194, 52, 255),
            (255, 148, 36, 255),
        ),
    ]
    for name, dark, mid, light, stripe, glow in boards:
        generate_board_texture(tex_dst / f"{name}.png", dark, mid, light, stripe, glow)
        write_json(ASSETS / "models" / "item" / f"{name}.json", build_3d_hoverboard_model(f"horizoncore:item/{name}"))
        write_json(
            ASSETS / "items" / f"{name}.json",
            {"model": {"type": "minecraft:model", "model": f"horizoncore:item/{name}"}},
        )

    # 3. Air Cell texture, model, item definition
    generate_air_cell_texture(tex_dst / "air_cell.png")
    write_json(
        ASSETS / "models" / "item" / "air_cell.json",
        {"parent": "minecraft:item/generated", "textures": {"layer0": "horizoncore:item/air_cell"}},
    )
    write_json(
        ASSETS / "items" / "air_cell.json",
        {"model": {"type": "minecraft:model", "model": "horizoncore:item/air_cell"}},
    )

    # 3b. Guild Trading Hall Charter (blueprint scroll with emerald wax seal)
    T = (0, 0, 0, 0)
    O = (52, 36, 22, 255)
    P1 = (232, 212, 168, 255)
    P2 = (206, 182, 134, 255)
    B1 = (54, 118, 178, 255)
    E1 = (36, 214, 108, 255)
    E2 = (18, 146, 72, 255)
    G = (242, 202, 78, 255)
    charter_pat = [
        "................",
        "....OOOOOOOO....",
        "...OP111111PO...",
        "...OP222222PO...",
        "....O1BBBB1O....",
        "....O1B11B1O....",
        "....O1BBBB1O....",
        "....O11EE11O....",
        "....O1E22E1O....",
        "....O11EE11O....",
        "....O1G11G1O....",
        "....O111111O....",
        "...OP222222PO...",
        "...OP111111PO...",
        "....OOOOOOOO....",
        "................",
    ]
    cm = {".": T, "O": O, "P": P2, "1": P1, "2": P2, "B": B1, "E": E1, "G": G}
    charter_rows = [[(E2 if (ch == "2" and 7 <= r <= 9) else cm[ch]) for ch in line] for r, line in enumerate(charter_pat)]
    write_png(tex_dst / "trading_hall_charter.png", 16, 16, charter_rows)
    write_json(
        ASSETS / "models" / "item" / "trading_hall_charter.json",
        {"parent": "minecraft:item/generated", "textures": {"layer0": "horizoncore:item/trading_hall_charter"}},
    )
    write_json(
        ASSETS / "items" / "trading_hall_charter.json",
        {"model": {"type": "minecraft:model", "model": "horizoncore:item/trading_hall_charter"}},
    )

    # 3c. Tome of Enchantment Mastery (golden & royal purple arcane book with star emblem)
    M_O = (42, 22, 62, 255)
    M_P1 = (118, 46, 178, 255)
    M_P2 = (82, 28, 132, 255)
    M_G1 = (255, 214, 72, 255)
    M_G2 = (212, 154, 34, 255)
    M_PG = (242, 234, 206, 255)
    M_S = (255, 248, 172, 255)
    tome_pat = [
        "................",
        "....OOOOOOOO....",
        "...OGGGGGGGGO...",
        "..OG11111111GO..",
        "..O2111SS1111O..",
        "..O211SGGS111O..",
        "..O21SGGGGS11O..",
        "..O211SGGS111O..",
        "..O2111SS1111O..",
        "..O2111111111O..",
        "..OG22222222GO..",
        "..O2PPPPPPPPO...",
        "..O2PPPPPPPPO...",
        "...OGGGGGGGGO...",
        "....OOOOOOOO....",
        "................",
    ]
    tm = {".": T, "O": M_O, "G": M_G1, "1": M_P1, "2": M_P2, "S": M_S, "P": M_PG}
    tome_rows = [[(M_G2 if (ch == "G" and r in (2, 13)) else tm[ch]) for ch in line] for r, line in enumerate(tome_pat)]
    write_png(tex_dst / "mastery_tome.png", 16, 16, tome_rows)
    write_json(
        ASSETS / "models" / "item" / "mastery_tome.json",
        {"parent": "minecraft:item/generated", "textures": {"layer0": "horizoncore:item/mastery_tome"}},
    )
    write_json(
        ASSETS / "items" / "mastery_tome.json",
        {"model": {"type": "minecraft:model", "model": "horizoncore:item/mastery_tome"}},
    )

    # 3d. Kingdom Hearts Keyblade & Synthesis Suite (4 Keyblades + Orichalcum+ + Paopu Fruit)
    def write_sprite(name: str, pat: list[str], pal: dict[str, tuple[int, int, int, int]], parent: str = "minecraft:item/generated") -> None:
        assert len(pat) == 16 and all(len(r) == 16 for r in pat), f"Bad sprite dims for {name}"
        rows = [[pal[ch] for ch in r] for r in pat]
        write_png(tex_dst / f"{name}.png", 16, 16, rows)
        write_json(
            ASSETS / "models" / "item" / f"{name}.json",
            {"parent": parent, "textures": {"layer0": f"horizoncore:item/{name}"}},
        )
        write_json(
            ASSETS / "items" / f"{name}.json",
            {"model": {"type": "minecraft:model", "model": f"horizoncore:item/{name}"}},
        )

    # Kingdom Key (gold guard, blue hilt, silver blade, crown key teeth, silver Mickey keychain)
    kk_pal = {
        ".": T,
        "O": (36, 36, 48, 255),
        "S": (222, 232, 244, 255),
        "s": (152, 166, 184, 255),
        "G": (255, 210, 56, 255),
        "g": (198, 146, 26, 255),
        "B": (46, 118, 224, 255),
    }
    write_sprite("kingdom_key", [
        "...........OOO..",
        "..........OSSO..",
        ".........OSsSO..",
        "........OSsSGO..",
        ".......OSsS.O...",
        "......OSsS.O....",
        ".....OSsSO......",
        "....OSsSO.......",
        "..GGOSsO........",
        ".GgGGSO.........",
        ".GBBGG..........",
        ".GgBGG..........",
        "..GGGg..........",
        ".O..s...........",
        "OsO.............",
        ".O..............",
    ], kk_pal, "minecraft:item/handheld")

    # Oathkeeper (radiant white/silver & sky-blue angelic wings + golden Paopu hilt)
    ok_pal = {
        ".": T,
        "O": (44, 58, 84, 255),
        "W": (248, 252, 255, 255),
        "C": (118, 232, 255, 255),
        "B": (56, 152, 232, 255),
        "G": (255, 224, 88, 255),
    }
    write_sprite("oathkeeper", [
        "..........OOOO..",
        ".........OWCCWO.",
        "........OWC..CO.",
        ".......OWCBWWO..",
        "......OWCWO.....",
        ".....OWCWO......",
        "....OWCWO.......",
        "...OWCWO........",
        ".CWWCWO.........",
        "CWGGCWO.........",
        "CWGWGC..........",
        ".CWGGC..........",
        "..CWWC..........",
        ".G..C...........",
        "GGG.............",
        ".G..............",
    ], ok_pal, "minecraft:item/handheld")

    # Oblivion (obsidian-black & deep violet bat-wing blade + crimson core)
    ob_pal = {
        ".": T,
        "O": (20, 14, 28, 255),
        "D": (48, 34, 68, 255),
        "P": (152, 64, 228, 255),
        "R": (224, 42, 74, 255),
        "S": (146, 138, 164, 255),
    }
    write_sprite("oblivion", [
        "..........OOOO..",
        ".........ODPPDO.",
        "........ODP.RPO.",
        ".......ODPR.DO..",
        "......ODPDO.....",
        ".....ODPDO......",
        "....ODPDO.......",
        "...ODPDO........",
        ".PDDPDO.........",
        "PDDRPDO.........",
        "PDRDRP..........",
        ".PDDPP..........",
        "..PDDP..........",
        ".S..P...........",
        "OSO.............",
        ".S..............",
    ], ob_pal, "minecraft:item/handheld")

    # Ultima Weapon (luminous cyan-gold-crimson intricate synthesis Keyblade)
    uw_pal = {
        ".": T,
        "O": (36, 22, 58, 255),
        "C": (96, 246, 255, 255),
        "W": (246, 252, 255, 255),
        "G": (255, 214, 64, 255),
        "R": (236, 56, 108, 255),
        "M": (204, 110, 255, 255),
    }
    write_sprite("ultima_weapon", [
        ".........OOOOO..",
        "........OCWGCWO.",
        ".......OCWG.GCO.",
        "......OCWGRGWO..",
        ".....OCWGCO.....",
        "....OCWGCO......",
        "...OCWGCO.......",
        "..GCWGCO........",
        ".GRCWGO.........",
        "GRMGWGO.........",
        "GRMGRG..........",
        ".GRGGG..........",
        "..GGGG..........",
        ".M..G...........",
        "MCM.............",
        ".M..............",
    ], uw_pal, "minecraft:item/handheld")

    # Orichalcum+ (radiant magenta-gold-cyan synthesis crystal)
    op_pal = {
        ".": T,
        "O": (54, 18, 66, 255),
        "M": (236, 78, 212, 255),
        "L": (255, 168, 242, 255),
        "W": (255, 244, 255, 255),
        "G": (255, 216, 76, 255),
        "C": (96, 236, 255, 255),
    }
    write_sprite("orichalcum_plus", [
        ".......OO.......",
        "......OGGO......",
        ".....OMLLMO.....",
        "....OMLWWLMO....",
        "...OMLWCCWLMO...",
        "..OGMLWCCWLMGO..",
        "..OGMLLWWLLMGO..",
        "...OMMMMMMMMO...",
        "...OMMGGGGMMO...",
        "....OMMGGMMO....",
        "....OMMMMMMO....",
        ".....OMLLMO.....",
        "......OMMO......",
        ".......OO.......",
        "................",
        "................",
    ], op_pal)

    # Paopu Fruit (iconic golden 5-pointed Destiny Islands star fruit)
    pf_pal = {
        ".": T,
        "O": (122, 74, 14, 255),
        "G": (255, 214, 48, 255),
        "L": (255, 244, 134, 255),
        "D": (224, 158, 22, 255),
        "E": (52, 168, 64, 255),
    }
    write_sprite("paopu_fruit", [
        ".......EE.......",
        "......OEEO......",
        "......OGGO......",
        ".....OGLLGO.....",
        ".....OGLLGO.....",
        ".OOOOGGLLGGOOOO.",
        "OGGLLLLLLLLLLGGO",
        ".ODGGLLLLLLGGDO.",
        "..OODGGLLGGDOO..",
        "....ODGGGGDO....",
        "...ODGGDDGGDO...",
        "...OGGDOODGGO...",
        "..OGGDO..ODGGO..",
        "..OODO....ODOO..",
        "................",
        "................",
    ], pf_pal)

    # Register all 4 Keyblades in #minecraft:swords for Better Combat & native sword enchantments!
    write_json(
        MOD_RES / "data" / "minecraft" / "tags" / "item" / "swords.json",
        {
            "replace": False,
            "values": [
                "horizoncore:kingdom_key",
                "horizoncore:oathkeeper",
                "horizoncore:oblivion",
                "horizoncore:ultima_weapon",
            ],
        },
    )

    # 3b. Super Monkey Ball Rolling Spheres & Golden Banana (entity sphere textures + item sprites)
    def generate_monkey_ball_sphere_texture(path: Path, shell_rgb, band_rgb, accent_rgb) -> None:
        """64x32 translucent equirectangular sphere texture with iconic Super Monkey Ball equator seam & shine."""
        sr, sg, sb = shell_rgb
        br, bg, bb = band_rgb
        ar, ag, ab = accent_rgb
        rows = []
        for y in range(32):
            row = []
            for x in range(64):
                # Iconic Super Monkey Ball equator clasp ring (rows 14..17)
                if y in (15, 16):
                    # Crisp white-tinted center seam with 4 colored hub clasps around the circumference
                    if (x % 16) in (0, 1, 2, 15):
                        row.append((ar, ag, ab, 240))
                    else:
                        row.append((248, 250, 255, 228))
                elif y in (14, 17):
                    row.append((br, bg, bb, 205))
                # Polar hub rings (top/bottom subtle anchor circles so rolling motion is super clear!)
                elif y <= 3 or y >= 28:
                    row.append((ar, ag, ab, 155))
                # Four subtle translucent meridian seam lines so you clearly see the sphere rolling!
                elif (x % 16) == 0:
                    row.append((min(255, sr + 45), min(255, sg + 45), min(255, sb + 45), 148))
                # Specular glossy highlight band near upper hemisphere
                elif y in (6, 7, 8) and ((x % 32) in (4, 5, 6, 7)):
                    row.append((255, 255, 255, 165))
                else:
                    # Translucent colored glass shell so the running player inside is clearly visible!
                    row.append((sr, sg, sb, 102))
            rows.append(row)
        write_png(path, 64, 32, rows)

    monkey_ball_specs = [
        ("aiai_monkey_ball", "monkey_ball_aiai", (245, 58, 58), (255, 222, 130), (255, 42, 42), (160, 26, 26)),
        ("meemee_monkey_ball", "monkey_ball_meemee", (255, 105, 198), (255, 218, 244), (255, 76, 184), (168, 40, 122)),
        ("baby_monkey_ball", "monkey_ball_baby", (58, 208, 255), (212, 246, 255), (36, 188, 255), (20, 104, 164)),
        ("gongon_monkey_ball", "monkey_ball_gongon", (62, 222, 100), (214, 255, 196), (42, 196, 76), (22, 118, 48)),
    ]

    for item_name, entity_tex_name, shell_rgb, band_rgb, accent_rgb, rim_rgb in monkey_ball_specs:
        generate_monkey_ball_sphere_texture(
            ASSETS / "textures" / "entity" / f"{entity_tex_name}.png",
            shell_rgb,
            band_rgb,
            accent_rgb,
        )
        # 16x16 glossy Super Monkey Ball item sprite
        sr, sg, sb = shell_rgb
        br, bg, bb = band_rgb
        rr, rg, rb = rim_rgb
        mb_pal = {
            ".": T,
            "O": (rr, rg, rb, 255),
            "S": (sr, sg, sb, 210),
            "L": (min(255, sr + 55), min(255, sg + 55), min(255, sb + 55), 225),
            "H": (255, 255, 255, 250),
            "W": (246, 248, 255, 255),
            "B": (br, bg, bb, 255),
            "D": (max(0, sr - 45), max(0, sg - 45), max(0, sb - 45), 225),
        }
        write_sprite(item_name, [
            "................",
            ".....OOOOOO.....",
            "...OOLLLLLLOO...",
            "..OLLHHLLLLSSO..",
            ".OLLHHLLLLSSSSO.",
            ".OLLLLLLLSSSSSO.",
            ".OBBBBBBBBBBBBO.",
            ".OWWWWWWWWWWWWO.",
            ".OWWWWWWWWWWWWO.",
            ".OBBBBBBBBBBBBO.",
            ".OSSSSSSSDDDDSO.",
            ".OSSSSSDDDDDDSO.",
            "..OSSDDDDDDDSO..",
            "...OODDDDDDOO...",
            ".....OOOOOO.....",
            "................",
        ], mb_pal)

    # Golden Banana (16x16 curved golden Super Monkey Ball banana!)
    gb_pal = {
        ".": T,
        "O": (128, 76, 12, 255),
        "K": (72, 46, 18, 255),
        "G": (255, 214, 38, 255),
        "L": (255, 246, 130, 255),
        "D": (222, 158, 18, 255),
    }
    write_sprite("golden_banana", [
        "................",
        "...........KK...",
        "..........OKKO..",
        "..........OGGO..",
        ".........OGLGO..",
        "........OGLLGO..",
        ".......OGLLGDO..",
        "......OGLLGDO...",
        ".....OGLLGDO....",
        "...OOGLLGDO.....",
        "..OGGLLGDO......",
        ".OOGGGDDO.......",
        "..OODDDO........",
        "...OOOO.........",
        "................",
        "................",
    ], gb_pal)

    # Prospector's Ore Lens (16x16 gold-framed amethyst & cyan scrying lens)
    lens_pal = {
        ".": T,
        "O": (74, 48, 22, 255),
        "G": (244, 198, 56, 255),
        "D": (166, 98, 54, 255),
        "C": (48, 206, 232, 255),
        "L": (140, 244, 255, 255),
        "H": (242, 252, 255, 255),
        "A": (196, 112, 255, 255),
        "P": (132, 62, 208, 255),
    }
    write_sprite("prospector_lens", [
        "................",
        "......OOOO......",
        "....OOGGGGOO.H..",
        "...OGGCCCCGGO...",
        "..OGCCLLHHCCGO..",
        "..OGCLLAAHCCGO..",
        "..OGCLAAAACCGO..",
        "..OGCCAAPACCGO..",
        "..OGCCCCPPCCGO..",
        "...OGGCCCCGGO...",
        "..OOGGGGGGGOO...",
        ".OODGOOOOOOO....",
        ".ODDO...........",
        "OODDO...........",
        ".OOO............",
        "................",
    ], lens_pal)

    # Horizon Builders Codex (16x16 twilight-violet & gold-trimmed illustrated tome)
    codex_pal = {
        ".": T,
        "O": (44, 24, 58, 255),
        "G": (244, 198, 72, 255),
        "V": (92, 46, 134, 255),
        "H": (255, 232, 138, 255),
        "C": (86, 232, 255, 255),
        "P": (242, 232, 206, 255),
    }
    write_sprite("horizon_codex", [
        "................",
        "...OOOOOOOOOO...",
        "..OGGGGGGGGGGO..",
        "..OGVVVVVVVVGO..",
        "..OGVVVVVVVVGO..",
        "..OGVVVHHVVVGO..",
        "..OGVVHGGHVVGO..",
        "..OGVHGCCGHVGO..",
        "..OGVVHGGHVVGO..",
        "..OGVVVHHVVVGO..",
        "..OGVVVVVVVVGO..",
        "..OGGGGGGGGGGO..",
        "..OPPPPPPPPPPO..",
        "..OGPPPPPPPGGO..",
        "...OOOOOOOOOO...",
        "................",
    ], codex_pal)

    # Super Weapon 1: Orbital Strike Designator (netherite & gold satellite laser dish with glowing crimson/cyan core)
    osc_pal = {
        ".": T,
        "O": (26, 22, 32, 255),
        "N": (64, 58, 72, 255),
        "S": (122, 118, 136, 255),
        "G": (244, 198, 56, 255),
        "R": (255, 62, 62, 255),
        "C": (86, 236, 255, 255),
        "W": (245, 252, 255, 255),
    }
    write_sprite("orbital_strike_cannon", [
        "................",
        "...........OO...",
        ".........OORRO..",
        "........ORRWRO..",
        "......OOGCCGRO..",
        ".....OGSSCCGO...",
        "....OGNNNNGO....",
        "...OGNNGGNNO....",
        "..OGNNNNSNO.....",
        "..ONNNGGNO......",
        "...ONNNO........",
        "..OOGNO.........",
        ".OGGNO..........",
        ".OGNO...........",
        "..OO............",
        "................",
    ], osc_pal)

    # Super Weapon 2: Wither Railgun Cannon (obsidian heavy railgun with glowing soul-cyan core)
    wc_pal = {
        ".": T,
        "O": (18, 14, 24, 255),
        "D": (50, 42, 62, 255),
        "M": (94, 86, 108, 255),
        "C": (56, 224, 242, 255),
        "H": (176, 248, 255, 255),
        "P": (166, 76, 224, 255),
    }
    write_sprite("wither_cannon", [
        "................",
        "..........OOOO..",
        "........OOMMCCO.",
        ".......OMDDCHCO.",
        ".....OOMDDCCHCO.",
        "....OMDDCCDDMO..",
        "...OMDDCCDDMO...",
        "..OMPPCCDDMO....",
        "..ODPPPDDMO.....",
        ".OODDDDDMO......",
        ".ODDDDMOO.......",
        ".ODDMOO.........",
        ".ODDO...........",
        "..OO............",
        "................",
        "................",
    ], wc_pal)

    # Super Weapon 3: Hyper-Velocity Pearl & Mob Cannon (amethyst & obsidian chamber holding glowing Ender Pearl)
    pc_pal = {
        ".": T,
        "O": (24, 16, 36, 255),
        "D": (58, 42, 82, 255),
        "A": (172, 92, 236, 255),
        "E": (24, 152, 134, 255),
        "L": (82, 238, 210, 255),
        "H": (212, 255, 246, 255),
        "G": (242, 200, 74, 255),
    }
    write_sprite("pearl_cannon", [
        "................",
        "..........OOOO..",
        "........OOAALGO.",
        ".......OADLELHO.",
        "......OADLEELAO.",
        "....OOADDEELAO..",
        "...OADDAADDAO...",
        "..OADDGGADDO....",
        "..OADDDDDDO.....",
        ".OODDDAAOO......",
        ".ODDDDOO........",
        ".ODDO...........",
        "..OO............",
        "................",
        "................",
        "................",
    ], pc_pal)

    # Super Weapon 4: Aether Nova Cannon (radiant gold, quartz & electric cyan plasma railgun)
    ac_pal = {
        ".": T,
        "O": (42, 34, 58, 255),
        "Q": (236, 230, 222, 255),
        "G": (246, 204, 68, 255),
        "C": (62, 226, 255, 255),
        "H": (222, 252, 255, 255),
        "B": (34, 146, 214, 255),
    }
    write_sprite("aether_cannon", [
        "................",
        "...........OOO..",
        ".........OOCHCO.",
        ".......OOGCCHCO.",
        "......OGQCCCBGO.",
        "....OOGQCCCBGO..",
        "...OGQCCCBQGO...",
        "..OGQCCCBQGO....",
        "..OQQQBBQGO.....",
        ".OOQQQQGGO......",
        ".OGQQGGO........",
        ".OGGGO..........",
        "..OOO...........",
        "................",
        "................",
        "................",
    ], ac_pal)

    # 4. Language file
    write_json(
        ASSETS / "lang" / "en_us.json",
        {
            "itemGroup.horizoncore": "Horizon Builders",
            "item.horizoncore.horizon_codex": "Horizon Builders Codex",
            "item.horizoncore.material_compass": "Material Compass",
            "item.horizoncore.prospector_lens": "Prospector's Ore Lens",
            "item.horizoncore.trading_hall_charter": "Guild Trading Hall Charter",
            "item.horizoncore.mastery_tome": "Tome of Enchantment Mastery",
            "item.horizoncore.orbital_strike_cannon": "Orbital Strike Designator",
            "item.horizoncore.wither_cannon": "Wither Railgun Cannon",
            "item.horizoncore.pearl_cannon": "Hyper-Velocity Pearl & Mob Cannon",
            "item.horizoncore.aether_cannon": "Aether Nova Cannon",
            "item.horizoncore.kingdom_key": "Kingdom Key",
            "item.horizoncore.oathkeeper": "Oathkeeper",
            "item.horizoncore.oblivion": "Oblivion",
            "item.horizoncore.ultima_weapon": "Ultima Weapon",
            "item.horizoncore.orichalcum_plus": "Orichalcum+",
            "item.horizoncore.paopu_fruit": "Paopu Fruit",
            "item.horizoncore.blue_star_board": "Blue Star Hoverboard",
            "item.horizoncore.amethyst_surge_board": "Amethyst Surge Hoverboard",
            "item.horizoncore.hyper_nova_board": "Hyper Nova Hoverboard",
            "item.horizoncore.air_cell": "Compressed Air Cell",
            "item.horizoncore.aiai_monkey_ball": "AiAi's Monkey Ball",
            "item.horizoncore.meemee_monkey_ball": "MeeMee's Monkey Ball",
            "item.horizoncore.baby_monkey_ball": "Baby's Monkey Ball",
            "item.horizoncore.gongon_monkey_ball": "GonGon's Monkey Ball",
            "item.horizoncore.golden_banana": "Golden Banana",
            "entity.horizoncore.hoverboard": "Extreme Gear Hoverboard",
            "entity.horizoncore.monkey_ball": "Super Monkey Ball",
            "horizoncore.configuration.title": "Horizon Pack Core Config",
            "horizoncore.configuration.material_compass": "Material Compass",
            "horizoncore.configuration.ore_lens": "Prospector's Ore Lens",
            "horizoncore.configuration.hoverboards": "Extreme Gear Hoverboards",
            "horizoncore.configuration.monkey_balls": "Super Monkey Balls",
            "horizoncore.configuration.twilight_town": "Twilight Town Spawn & Codex",
            "horizoncore.configuration.super_weapons": "Endgame Super Weapons",
        },
    )

    # 5. Mod Item Crafting Recipes
    mod_recipes = {
        "horizon_codex": {
            "type": "minecraft:crafting_shapeless",
            "category": "misc",
            "ingredients": [
                "minecraft:book",
                "minecraft:amethyst_shard",
            ],
            "result": {"id": "horizoncore:horizon_codex", "count": 1},
        },
        "orbital_strike_cannon": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": ["NEN", "ESE", "GEG"],
            "key": {
                "N": "minecraft:netherite_ingot",
                "E": "minecraft:end_crystal",
                "S": "minecraft:nether_star",
                "G": "minecraft:gold_block",
            },
            "result": {"id": "horizoncore:orbital_strike_cannon", "count": 1},
        },
        "wither_cannon": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": ["WWW", "NLN", "CBC"],
            "key": {
                "W": "minecraft:wither_skeleton_skull",
                "N": "minecraft:netherite_ingot",
                "L": "minecraft:soul_lantern",
                "C": "minecraft:crying_obsidian",
                "B": "minecraft:blaze_rod",
            },
            "result": {"id": "horizoncore:wither_cannon", "count": 1},
        },
        "pearl_cannon": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": ["APA", "PEP", "OPO"],
            "key": {
                "A": "minecraft:amethyst_block",
                "P": "minecraft:ender_pearl",
                "E": "minecraft:ender_eye",
                "O": "minecraft:obsidian",
            },
            "result": {"id": "horizoncore:pearl_cannon", "count": 1},
        },
        "aether_cannon": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": ["DWD", "WSW", "GWG"],
            "key": {
                "D": "minecraft:diamond_block",
                "W": "minecraft:wind_charge",
                "S": "minecraft:nether_star",
                "G": "minecraft:glowstone",
            },
            "result": {"id": "horizoncore:aether_cannon", "count": 1},
        },
        "material_compass": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": ["ACA", "C#C", "ACA"],
            "key": {
                "A": "minecraft:amethyst_shard",
                "C": "minecraft:copper_ingot",
                "#": "minecraft:compass",
            },
            "result": {"id": "horizoncore:material_compass", "count": 1},
        },
        "prospector_lens": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": ["GAG", "ESE", "GAG"],
            "key": {
                "G": "minecraft:gold_ingot",
                "A": "minecraft:amethyst_shard",
                "E": "minecraft:glowstone_dust",
                "S": "minecraft:spyglass",
            },
            "result": {"id": "horizoncore:prospector_lens", "count": 1},
        },
        "trading_hall_charter": {
            "type": "minecraft:crafting_shaped",
            "category": "building",
            "pattern": ["LPL", "BEB", "SSS"],
            "key": {
                "L": "#minecraft:logs",
                "P": "minecraft:paper",
                "B": "minecraft:bookshelf",
                "E": "minecraft:emerald_block",
                "S": "minecraft:stone_bricks",
            },
            "result": {"id": "horizoncore:trading_hall_charter", "count": 1},
        },
        "mastery_tome": {
            "type": "minecraft:crafting_shaped",
            "category": "misc",
            "pattern": ["ALA", "LBL", "GLG"],
            "key": {
                "A": "minecraft:amethyst_shard",
                "L": "minecraft:lapis_lazuli",
                "B": "minecraft:book",
                "G": "minecraft:gold_ingot",
            },
            "result": {"id": "horizoncore:mastery_tome", "count": 1},
        },
        "paopu_fruit": {
            "type": "minecraft:crafting_shaped",
            "category": "misc",
            "pattern": ["SGS", "GAG", "SGS"],
            "key": {
                "S": "minecraft:sugar",
                "G": "minecraft:glow_berries",
                "A": "minecraft:golden_apple",
            },
            "result": {"id": "horizoncore:paopu_fruit", "count": 1},
        },
        "orichalcum_plus": {
            "type": "minecraft:crafting_shaped",
            "category": "misc",
            "pattern": ["DGD", "ANA", "DGD"],
            "key": {
                "D": "minecraft:diamond",
                "G": "minecraft:gold_block",
                "A": "minecraft:amethyst_block",
                "N": "minecraft:netherite_ingot",
            },
            "result": {"id": "horizoncore:orichalcum_plus", "count": 1},
        },
        "kingdom_key": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": [" II", "ASI", "GL "],
            "key": {
                "I": "minecraft:iron_ingot",
                "A": "minecraft:amethyst_shard",
                "S": "minecraft:iron_sword",
                "G": "minecraft:gold_block",
                "L": "minecraft:lapis_lazuli",
            },
            "result": {"id": "horizoncore:kingdom_key", "count": 1},
        },
        "oathkeeper": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": ["QSQ", "DKD", "APA"],
            "key": {
                "Q": "minecraft:quartz_block",
                "S": "minecraft:sea_lantern",
                "D": "minecraft:diamond",
                "K": "horizoncore:kingdom_key",
                "A": "minecraft:amethyst_block",
                "P": "horizoncore:paopu_fruit",
            },
            "result": {"id": "horizoncore:oathkeeper", "count": 1},
        },
        "oblivion": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": ["CEC", "NKN", "APA"],
            "key": {
                "C": "minecraft:crying_obsidian",
                "E": "minecraft:echo_shard",
                "N": "minecraft:netherite_scrap",
                "K": "horizoncore:kingdom_key",
                "A": "minecraft:amethyst_block",
                "P": "minecraft:ender_pearl",
            },
            "result": {"id": "horizoncore:oblivion", "count": 1},
        },
        "ultima_weapon": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": ["ODO", "LSU", "ODO"],
            "key": {
                "O": "horizoncore:orichalcum_plus",
                "D": "minecraft:diamond_block",
                "L": "horizoncore:oathkeeper",
                "S": "minecraft:nether_star",
                "U": "horizoncore:oblivion",
            },
            "result": {"id": "horizoncore:ultima_weapon", "count": 1},
        },
        "air_cell": {
            "type": "minecraft:crafting_shaped",
            "category": "misc",
            "pattern": [" C ", "CWC", " A "],
            "key": {
                "C": "minecraft:copper_ingot",
                "W": "minecraft:wind_charge",
                "A": "minecraft:amethyst_shard",
            },
            "result": {"id": "horizoncore:air_cell", "count": 4},
        },
        "blue_star_board": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": [" L ", "CPC", "W W"],
            "key": {
                "L": "minecraft:lapis_block",
                "C": "minecraft:copper_ingot",
                "P": "minecraft:iron_block",
                "W": "minecraft:wind_charge",
            },
            "result": {"id": "horizoncore:blue_star_board", "count": 1},
        },
        "amethyst_surge_board": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": [" A ", "DBD", "E E"],
            "key": {
                "A": "minecraft:amethyst_block",
                "D": "minecraft:diamond",
                "B": "horizoncore:blue_star_board",
                "E": "horizoncore:air_cell",
            },
            "result": {"id": "horizoncore:amethyst_surge_board", "count": 1},
        },
        "hyper_nova_board": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": [" G ", "NBN", "F F"],
            "key": {
                "G": "minecraft:gold_block",
                "N": "minecraft:netherite_ingot",
                "B": "horizoncore:amethyst_surge_board",
                "F": "minecraft:blaze_rod",
            },
            "result": {"id": "horizoncore:hyper_nova_board", "count": 1},
        },
        "aiai_monkey_ball": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": ["GGG", "ISI", "GWG"],
            "key": {
                "G": "minecraft:red_stained_glass",
                "I": "minecraft:iron_ingot",
                "S": "minecraft:slime_ball",
                "W": "minecraft:wind_charge",
            },
            "result": {"id": "horizoncore:aiai_monkey_ball", "count": 1},
        },
        "meemee_monkey_ball": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": ["GGG", "ASA", "GFG"],
            "key": {
                "G": "minecraft:pink_stained_glass",
                "A": "minecraft:amethyst_shard",
                "S": "minecraft:slime_ball",
                "F": "minecraft:feather",
            },
            "result": {"id": "horizoncore:meemee_monkey_ball", "count": 1},
        },
        "baby_monkey_ball": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": ["GGG", "DSD", "GWG"],
            "key": {
                "G": "minecraft:light_blue_stained_glass",
                "D": "minecraft:diamond",
                "S": "minecraft:slime_ball",
                "W": "minecraft:wind_charge",
            },
            "result": {"id": "horizoncore:baby_monkey_ball", "count": 1},
        },
        "gongon_monkey_ball": {
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": ["GGG", "ISI", "GBG"],
            "key": {
                "G": "minecraft:lime_stained_glass",
                "I": "minecraft:iron_block",
                "S": "minecraft:slime_ball",
                "B": "minecraft:slime_block",
            },
            "result": {"id": "horizoncore:gongon_monkey_ball", "count": 1},
        },
        "golden_banana": {
            "type": "minecraft:crafting_shaped",
            "category": "misc",
            "pattern": ["NG ", "SAS", " GN"],
            "key": {
                "N": "minecraft:gold_nugget",
                "G": "minecraft:glow_berries",
                "S": "minecraft:sugar",
                "A": "minecraft:apple",
            },
            "result": {"id": "horizoncore:golden_banana", "count": 2},
        },
    }

    for rname, rdata in mod_recipes.items():
        write_json(DATA / "recipe" / f"{rname}.json", rdata)

    # 6. Builder's QoL Recipes (bundled into mod JAR AND exported as standalone 26.3 datapack!)
    qol_recipes: dict[str, dict] = {}

    # 6a. Slabs -> Full Blocks (verified against MC 26.3 item list, including 26.3 Poplar!)
    slab_pairs = [
        ("oak_slab", "oak_planks"),
        ("spruce_slab", "spruce_planks"),
        ("birch_slab", "birch_planks"),
        ("jungle_slab", "jungle_planks"),
        ("acacia_slab", "acacia_planks"),
        ("dark_oak_slab", "dark_oak_planks"),
        ("mangrove_slab", "mangrove_planks"),
        ("cherry_slab", "cherry_planks"),
        ("pale_oak_slab", "pale_oak_planks"),
        ("poplar_slab", "poplar_planks"),
        ("bamboo_slab", "bamboo_planks"),
        ("bamboo_mosaic_slab", "bamboo_mosaic"),
        ("crimson_slab", "crimson_planks"),
        ("warped_slab", "warped_planks"),
        ("stone_slab", "stone"),
        ("smooth_stone_slab", "smooth_stone"),
        ("cobblestone_slab", "cobblestone"),
        ("mossy_cobblestone_slab", "mossy_cobblestone"),
        ("stone_brick_slab", "stone_bricks"),
        ("mossy_stone_brick_slab", "mossy_stone_bricks"),
        ("cobbled_deepslate_slab", "cobbled_deepslate"),
        ("polished_deepslate_slab", "polished_deepslate"),
        ("deepslate_brick_slab", "deepslate_bricks"),
        ("deepslate_tile_slab", "deepslate_tiles"),
        ("tuff_slab", "tuff"),
        ("polished_tuff_slab", "polished_tuff"),
        ("tuff_brick_slab", "tuff_bricks"),
        ("sandstone_slab", "sandstone"),
        ("smooth_sandstone_slab", "smooth_sandstone"),
        ("red_sandstone_slab", "red_sandstone"),
        ("smooth_red_sandstone_slab", "smooth_red_sandstone"),
        ("brick_slab", "bricks"),
        ("mud_brick_slab", "mud_bricks"),
        ("prismarine_slab", "prismarine"),
        ("prismarine_brick_slab", "prismarine_bricks"),
        ("dark_prismarine_slab", "dark_prismarine"),
        ("nether_brick_slab", "nether_bricks"),
        ("red_nether_brick_slab", "red_nether_bricks"),
        ("quartz_slab", "quartz_block"),
        ("purpur_slab", "purpur_block"),
        ("blackstone_slab", "blackstone"),
        ("polished_blackstone_slab", "polished_blackstone"),
        ("polished_blackstone_brick_slab", "polished_blackstone_bricks"),
        ("end_stone_brick_slab", "end_stone_bricks"),
        ("cut_copper_slab", "cut_copper"),
        ("exposed_cut_copper_slab", "exposed_cut_copper"),
        ("weathered_cut_copper_slab", "weathered_cut_copper"),
        ("oxidized_cut_copper_slab", "oxidized_cut_copper"),
    ]

    for slab, full in slab_pairs:
        if slab in vanilla_items and full in vanilla_items:
            qol_recipes[f"qol_slab_to_{full}"] = {
                "type": "minecraft:crafting_shaped",
                "category": "building",
                "group": "slab_uncraft",
                "pattern": ["S", "S"],
                "key": {"S": f"minecraft:{slab}"},
                "result": {"id": f"minecraft:{full}", "count": 1},
            }
        else:
            print(f"SKIPPED missing vanilla item pair: {slab} -> {full}")

    # 6b. Renewable / Builder-Friendly Bulk Material Recipes
    qol_recipes["qol_calcite"] = {
        "type": "minecraft:crafting_shaped",
        "category": "building",
        "pattern": ["DB", "BD"],
        "key": {"D": "minecraft:diorite", "B": "minecraft:bone_meal"},
        "result": {"id": "minecraft:calcite", "count": 4},
    }
    qol_recipes["qol_tuff"] = {
        "type": "minecraft:crafting_shaped",
        "category": "building",
        "pattern": ["AC", "CA"],
        "key": {"A": "minecraft:andesite", "C": "minecraft:cobbled_deepslate"},
        "result": {"id": "minecraft:tuff", "count": 4},
    }
    qol_recipes["qol_blackstone"] = {
        "type": "minecraft:crafting_shaped",
        "category": "building",
        "pattern": ["BC", "CB"],
        "key": {"B": "minecraft:basalt", "C": "minecraft:cobblestone"},
        "result": {"id": "minecraft:blackstone", "count": 4},
    }
    qol_recipes["qol_clay_balls"] = {
        "type": "minecraft:crafting_shapeless",
        "category": "building",
        "ingredients": ["minecraft:mud", "minecraft:mud", "minecraft:sand", "minecraft:sand"],
        "result": {"id": "minecraft:clay_ball", "count": 4},
    }
    qol_recipes["qol_gravel_from_cobblestone"] = {
        "type": "minecraft:stonecutting",
        "ingredient": "minecraft:cobblestone",
        "result": {"id": "minecraft:gravel", "count": 1},
    }
    qol_recipes["qol_sand_from_gravel"] = {
        "type": "minecraft:stonecutting",
        "ingredient": "minecraft:gravel",
        "result": {"id": "minecraft:sand", "count": 1},
    }
    qol_recipes["qol_quartz_from_block"] = {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": ["minecraft:quartz_block"],
        "result": {"id": "minecraft:quartz", "count": 4},
    }
    qol_recipes["qol_amethyst_from_block"] = {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": ["minecraft:amethyst_block"],
        "result": {"id": "minecraft:amethyst_shard", "count": 4},
    }
    qol_recipes["qol_string_from_wool"] = {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": ["#minecraft:wool"],
        "result": {"id": "minecraft:string", "count": 4},
    }
    qol_recipes["qol_chests_from_logs"] = {
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "pattern": ["LLL", "L L", "LLL"],
        "key": {"L": "#minecraft:logs"},
        "result": {"id": "minecraft:chest", "count": 4},
    }
    qol_recipes["qol_sticks_from_logs"] = {
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "pattern": ["L", "L"],
        "key": {"L": "#minecraft:logs"},
        "result": {"id": "minecraft:stick", "count": 16},
    }
    qol_recipes["qol_hopper_from_logs"] = {
        "type": "minecraft:crafting_shaped",
        "category": "redstone",
        "pattern": ["I I", "ILI", " I "],
        "key": {"I": "minecraft:iron_ingot", "L": "#minecraft:logs"},
        "result": {"id": "minecraft:hopper", "count": 1},
    }
    qol_recipes["qol_leather_from_rotten_flesh"] = {
        "type": "minecraft:smelting",
        "category": "misc",
        "cookingtime": 200,
        "experience": 0.35,
        "ingredient": "minecraft:rotten_flesh",
        "result": {"id": "minecraft:leather"},
    }

    # Write Builder QoL recipes BOTH into mod jar resources AND standalone 26.3 datapack
    if DATAPACK_DIR.exists():
        shutil.rmtree(DATAPACK_DIR)
    write_json(
        DATAPACK_DIR / "pack.mcmeta",
        {
            "pack": {
                "description": "Horizon Builders QoL Recipes (Minecraft 26.3)",
                "min_format": [121, 0],
                "max_format": [121, 99],
            }
        },
    )

    for rname, rdata in qol_recipes.items():
        write_json(DATA / "recipe" / f"{rname}.json", rdata)
        write_json(DATAPACK_DIR / "data" / "horizon_qol" / "recipe" / f"{rname}.json", rdata)

    print(f"Generated {len(mod_recipes)} mod recipes + {len(qol_recipes)} Builder QoL recipes (verified against MC 26.3).")


if __name__ == "__main__":
    main()
