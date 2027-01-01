#!/usr/bin/env python3
"""
Builds the Horizon Builders (Minecraft 26.3 / NeoForge) CurseForge Modpack ZIP,
modlist.html, standalone Builder's QoL Datapack ZIP, and Multiplayer Server Kit ZIP.
"""

import json
import shutil
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PACK_DIR = ROOT / "curseforge-pack"
DIST_DIR = ROOT / "dist"
MOD_JAR_DIR = ROOT / "material-compass-mod" / "build" / "libs"
DATAPACK_DIR = ROOT / "builders-qol-datapack"

PACK_NAME = "Horizon Builders"
PACK_SLUG = "horizon-builders"
PACK_VERSION = "1.16.2"
PACK_AUTHOR = "Horizon Builders Team"
MC_VERSION = "26.3"
NEOFORGE_VERSION = "26.3.0.119"

# 120 verified CurseForge 26.3 NeoForge mods & libraries.
# side: "both" | "client" | "server"
MODS = [
    # --- Exploration & Worldgen ---
    {"slug": "terralith", "name": "Terralith", "category": "Exploration & Worldgen", "projectID": 513688, "fileID": 8994277, "side": "both"},
    {"slug": "incendium", "name": "Incendium", "category": "Exploration & Worldgen", "projectID": 591388, "fileID": 9147441, "side": "both"},
    {"slug": "nullscape", "name": "Nullscape", "category": "Exploration & Worldgen", "projectID": 570354, "fileID": 9001762, "side": "both"},
    {"slug": "tectonic", "name": "Tectonic", "category": "Exploration & Worldgen", "projectID": 686836, "fileID": 8995545, "side": "both", "note": "Pinned to 3.0.31 for Terralith compatibility"},
    {"slug": "lithostitched", "name": "Lithostitched", "category": "Libraries", "projectID": 936015, "fileID": 10063449, "side": "both"},
    {"slug": "biomes-o-plenty", "name": "Biomes O' Plenty", "category": "Exploration & Worldgen", "projectID": 220318, "fileID": 10265528, "side": "both"},
    {"slug": "terrablender-neoforge", "name": "TerraBlender (NeoForge)", "category": "Libraries", "projectID": 940057, "fileID": 9033892, "side": "both"},
    {"slug": "glitchcore", "name": "GlitchCore", "category": "Libraries", "projectID": 955399, "fileID": 9125343, "side": "both"},
    {"slug": "dungeon-and-taverns", "name": "Dungeons and Taverns", "category": "Exploration & Worldgen", "projectID": 853794, "fileID": 9688541, "side": "both"},
    {"slug": "towns-and-towers", "name": "Towns and Towers", "category": "Exploration & Worldgen", "projectID": 626761, "fileID": 9341836, "side": "both"},
    {"slug": "cristel-lib", "name": "Cristel Lib", "category": "Libraries", "projectID": 856996, "fileID": 8921501, "side": "both"},
    {"slug": "structory", "name": "Structory", "category": "Exploration & Worldgen", "projectID": 636540, "fileID": 8968053, "side": "both"},
    {"slug": "waystones", "name": "Waystones", "category": "Exploration & Worldgen", "projectID": 245755, "fileID": 10031503, "side": "both"},
    {"slug": "balm", "name": "Balm", "category": "Libraries", "projectID": 531761, "fileID": 10032253, "side": "both"},
    {"slug": "shogi", "name": "Shogi", "category": "Libraries", "projectID": 1475746, "fileID": 8978491, "side": "both"},
    {"slug": "xaeros-minimap", "name": "Xaero's Minimap", "category": "Exploration & Worldgen", "projectID": 263420, "fileID": 10133078, "side": "client"},
    {"slug": "xaeros-world-map", "name": "Xaero's World Map", "category": "Exploration & Worldgen", "projectID": 317780, "fileID": 10133115, "side": "client"},
    {"slug": "unified-xaero-worldmap", "name": "Unified Xaero Worldmap", "category": "Multiplayer & Teams", "projectID": 1704237, "fileID": 10271676, "side": "both"},

    # --- Bosses & Adventure ---
    {"slug": "antarchy", "name": "Antarchy", "category": "Bosses & Adventure", "projectID": 1504802, "fileID": 10555865, "side": "both"},
    {"slug": "antos", "name": "AntOS Computer | Quests + Guidebook", "category": "Libraries", "projectID": 1700593, "fileID": 10176382, "side": "both"},
    {"slug": "anthology", "name": "Anthology: Time & Space API", "category": "Libraries", "projectID": 1741821, "fileID": 10453763, "side": "both"},
    {"slug": "integrated-api", "name": "Integrated API", "category": "Libraries", "projectID": 817709, "fileID": 10047689, "side": "both"},
    {"slug": "sizeable-foliage", "name": "Sizeable Foliage", "category": "Libraries", "projectID": 1601832, "fileID": 9722107, "side": "both"},
    {"slug": "world-bosses", "name": "World Bosses", "category": "Bosses & Adventure", "projectID": 1545677, "fileID": 9984335, "side": "both"},
    {"slug": "bosses-of-mass-destruction-reforged", "name": "Bosses of Mass Destruction Reforged", "category": "Bosses & Adventure", "projectID": 1809432, "fileID": 9644043, "side": "both"},
    {"slug": "mutant-monsters", "name": "Mutant Monsters", "category": "Bosses & Adventure", "projectID": 852665, "fileID": 10073529, "side": "both"},
    {"slug": "the-twilight-forest", "name": "The Twilight Forest", "category": "Bosses & Adventure", "projectID": 227639, "fileID": 10175198, "side": "both"},
    {"slug": "tw-resurrection", "name": "Twilight Forest Bosses Resurrection", "category": "Bosses & Adventure", "projectID": 916943, "fileID": 10385594, "side": "both"},
    {"slug": "true-ending", "name": "True Ending ~ Ender Dragon Overhaul", "category": "Bosses & Adventure", "projectID": 1094533, "fileID": 9849193, "side": "both"},
    {"slug": "endremastered", "name": "End Remastered", "category": "Bosses & Adventure", "projectID": 404183, "fileID": 9183392, "side": "both"},

    # --- Weapons, Armor & Gear ---
    {"slug": "greater-greatswords", "name": "Greater Greatswords", "category": "Weapons & Armor", "projectID": 1765479, "fileID": 9656800, "side": "both"},
    {"slug": "more-gears", "name": "More Gears", "category": "Weapons & Armor", "projectID": 1180717, "fileID": 9623371, "side": "both"},
    {"slug": "immersive-armors", "name": "Immersive Armors", "category": "Weapons & Armor", "projectID": 580681, "fileID": 9866043, "side": "both"},
    {"slug": "armor-of-the-ages", "name": "Armor of the Ages", "category": "Weapons & Armor", "projectID": 975288, "fileID": 9257820, "side": "both"},
    {"slug": "yacl", "name": "YetAnotherConfigLib (YACL)", "category": "Libraries", "projectID": 667299, "fileID": 10154158, "side": "both"},
    {"slug": "advanced-netherite", "name": "Advanced Netherite", "category": "Weapons & Armor", "projectID": 495336, "fileID": 9049373, "side": "both"},
    {"slug": "mythic-upgrades", "name": "Mythic Upgrades", "category": "Weapons & Armor", "projectID": 663567, "fileID": 8999861, "side": "both"},
    {"slug": "forbidden-arcanus", "name": "Forbidden and Arcanus", "category": "Weapons & Armor", "projectID": 309858, "fileID": 10216121, "side": "both"},
    {"slug": "valhelsia-core", "name": "Valhelsia Core", "category": "Libraries", "projectID": 416935, "fileID": 10216104, "side": "both"},

    # --- Grindy Progression, Tech & Magic ---
    {"slug": "covalence", "name": "Covalence (ProjectE + ProjectEX)", "category": "Tech & Progression", "projectID": 1775439, "fileID": 10583999, "side": "both"},
    {"slug": "applied-energistics-2", "name": "Applied Energistics 2 (AE2)", "category": "Tech & Progression", "projectID": 223794, "fileID": 10145035, "side": "both"},
    {"slug": "ae2-objects", "name": "AE2 Objects", "category": "Tech & Progression", "projectID": 1673362, "fileID": 9586166, "side": "both"},
    {"slug": "aeinfinitybooster", "name": "AEInfinityBooster", "category": "Tech & Progression", "projectID": 559313, "fileID": 9483398, "side": "both"},
    {"slug": "powah-rearchitected", "name": "Powah! (Rearchitected)", "category": "Tech & Progression", "projectID": 633483, "fileID": 9561184, "side": "both"},
    {"slug": "guideme", "name": "GuideME", "category": "Libraries", "projectID": 1173950, "fileID": 9397723, "side": "both"},
    {"slug": "occultism", "name": "Occultism", "category": "Tech & Progression", "projectID": 361026, "fileID": 10302959, "side": "both"},
    {"slug": "modonomicon", "name": "Modonomicon", "category": "Libraries", "projectID": 538392, "fileID": 10120974, "side": "both"},
    {"slug": "geckolib", "name": "GeckoLib", "category": "Libraries", "projectID": 388172, "fileID": 8945638, "side": "both"},
    {"slug": "puffish-skills", "name": "Pufferfish's Skills", "category": "Tech & Progression", "projectID": 835091, "fileID": 9101391, "side": "both"},
    {"slug": "puffish-attributes", "name": "Pufferfish's Attributes", "category": "Libraries", "projectID": 991341, "fileID": 9780069, "side": "both"},
    {"slug": "stronger-skill-tree-for-pufferfishs-skills", "name": "Stronger Skill Tree (Pufferfish's Skills)", "category": "Tech & Progression", "projectID": 1262113, "fileID": 9255134, "side": "both"},

    # --- Teams, Parties, Claims & Instanced Loot ---
    {"slug": "open-parties-and-claims", "name": "Open Parties and Claims", "category": "Multiplayer & Teams", "projectID": 636608, "fileID": 9927861, "side": "both"},
    {"slug": "lootr", "name": "Lootr", "category": "Multiplayer & Teams", "projectID": 361276, "fileID": 8987243, "side": "both"},

    # --- Villager Trading ---
    {"slug": "easy-villagers", "name": "Easy Villagers", "category": "Villager Trading", "projectID": 400514, "fileID": 9289518, "side": "both"},
    {"slug": "trade-cycling", "name": "Trade Cycling", "category": "Villager Trading", "projectID": 570431, "fileID": 9155645, "side": "both"},
    {"slug": "trading-post", "name": "Trading Post", "category": "Villager Trading", "projectID": 539057, "fileID": 8963776, "side": "both"},

    # --- Cooking, Farming & Fishing ---
    {"slug": "aquaculture", "name": "Aquaculture 2", "category": "Cooking, Farming & Fishing", "projectID": 60028, "fileID": 9631135, "side": "both"},
    {"slug": "farmers-delight-neoforged", "name": "Farmer's Delight Neoforged", "category": "Cooking, Farming & Fishing", "projectID": 1782500, "fileID": 10530197, "side": "both"},
    {"slug": "cooking-for-blockheads", "name": "Cooking for Blockheads", "category": "Cooking, Farming & Fishing", "projectID": 231484, "fileID": 10031258, "side": "both"},
    {"slug": "farming-for-blockheads", "name": "Farming for Blockheads", "category": "Cooking, Farming & Fishing", "projectID": 261924, "fileID": 9406287, "side": "both"},

    # --- Tech (Mekanism 26.3 Suite) ---
    {"slug": "mekanism-26-2-fork", "name": "Mekanism (26.3 Community Fork)", "category": "Tech (Mekanism)", "projectID": 1811674, "fileID": 9675094, "side": "both"},
    {"slug": "horizon-mekanism-generators-fork", "name": "Mekanism: Generators (26.3 Fork)", "category": "Tech (Mekanism)", "projectID": 1827613, "fileID": 9786436, "side": "both"},
    {"slug": "horizon-mekanism-tools-fork", "name": "Mekanism: Tools (26.3 Fork)", "category": "Tech (Mekanism)", "projectID": 1827619, "fileID": 9786450, "side": "both"},
    {"slug": "horizon-mekanism-additions-fork", "name": "Mekanism: Additions (26.3 Fork)", "category": "Tech (Mekanism)", "projectID": 1827616, "fileID": 9786438, "side": "both"},

    # --- Transportation ---
    {"slug": "paragliders", "name": "Paragliders", "category": "Transportation", "projectID": 289240, "fileID": 9840455, "side": "both"},

    # --- Enchanting & Additional Enchantments ---
    {"slug": "enchanting-infuser", "name": "Enchanting Infuser", "category": "Enchanting", "projectID": 551151, "fileID": 9582308, "side": "both"},
    {"slug": "easy-magic", "name": "Easy Magic", "category": "Enchanting", "projectID": 456239, "fileID": 9582305, "side": "both"},
    {"slug": "easy-anvils", "name": "Easy Anvils", "category": "Enchanting", "projectID": 682567, "fileID": 9099337, "side": "both"},
    {"slug": "puzzles-lib", "name": "Puzzles Lib", "category": "Libraries", "projectID": 495476, "fileID": 9807480, "side": "both"},
    {"slug": "dis-enchanting-table", "name": "Dis-Enchanting Table", "category": "Enchanting", "projectID": 933354, "fileID": 9330960, "side": "both"},
    {"slug": "monolib", "name": "MonoLib", "category": "Libraries", "projectID": 968432, "fileID": 9329751, "side": "both"},
    {"slug": "enchantment-descriptions", "name": "Enchantment Descriptions", "category": "Enchanting", "projectID": 250419, "fileID": 8993539, "side": "client"},
    {"slug": "expanded-enchantments-get-more", "name": "Expanded Enchantments - Get More", "category": "Enchanting", "projectID": 1528553, "fileID": 10134937, "side": "both"},

    # --- Armor & Elytra Trims ---
    {"slug": "elytra-trims", "name": "Elytra Trims", "category": "Armor & Trims", "projectID": 876199, "fileID": 10422016, "side": "both"},
    {"slug": "stackable-trims", "name": "Stackable Trims", "category": "Armor & Trims", "projectID": 876181, "fileID": 9445181, "side": "both"},
    {"slug": "stackable-elytra-trims", "name": "Stackable Elytra Trims", "category": "Armor & Trims", "projectID": 1579065, "fileID": 9451845, "side": "both"},
    {"slug": "distracting-trims", "name": "Distracting Trims", "category": "Armor & Trims", "projectID": 862201, "fileID": 8993934, "side": "both"},
    {"slug": "bookshelf", "name": "Bookshelf", "category": "Libraries", "projectID": 228525, "fileID": 9011795, "side": "both"},
    {"slug": "prickle", "name": "Prickle", "category": "Libraries", "projectID": 1023259, "fileID": 8960730, "side": "both"},
    {"slug": "armor-trim-template", "name": "Armor Trim Template", "category": "Armor & Trims", "projectID": 1753643, "fileID": 9281462, "side": "both"},

    # --- Building Blocks & Helpers ---
    {"slug": "macaws-roofs", "name": "Macaw's Roofs", "category": "Building", "projectID": 352039, "fileID": 9007606, "side": "both"},
    {"slug": "macaws-furniture", "name": "Macaw's Furniture", "category": "Building", "projectID": 359540, "fileID": 9007573, "side": "both"},
    {"slug": "macaws-doors", "name": "Macaw's Doors", "category": "Building", "projectID": 378646, "fileID": 9007650, "side": "both"},
    {"slug": "macaws-windows", "name": "Macaw's Windows", "category": "Building", "projectID": 363569, "fileID": 9615420, "side": "both"},
    {"slug": "macaws-bridges", "name": "Macaw's Bridges", "category": "Building", "projectID": 351725, "fileID": 8959854, "side": "both"},
    {"slug": "macaws-fences-and-walls", "name": "Macaw's Fences and Walls", "category": "Building", "projectID": 453925, "fileID": 9007657, "side": "both"},
    {"slug": "rechiseled", "name": "Rechiseled", "category": "Building", "projectID": 558998, "fileID": 10296184, "side": "both"},
    {"slug": "supermartijn642s-core-lib", "name": "SuperMartijn642's Core Lib", "category": "Libraries", "projectID": 454372, "fileID": 10414265, "side": "both"},
    {"slug": "supermartijn642s-config-lib", "name": "SuperMartijn642's Config Lib", "category": "Libraries", "projectID": 438332, "fileID": 8888046, "side": "both"},
    {"slug": "fusion-connected-textures", "name": "Fusion (Connected Textures)", "category": "Libraries", "projectID": 854949, "fileID": 10397272, "side": "both"},
    {"slug": "chisels-bits", "name": "Chisels & Bits", "category": "Building", "projectID": 231095, "fileID": 10354108, "side": "both"},
    {"slug": "building-wands", "name": "Building Wands", "category": "Building", "projectID": 363392, "fileID": 10077990, "side": "both"},
    {"slug": "effortless-building", "name": "Effortless Building", "category": "Building", "projectID": 302113, "fileID": 9116962, "side": "both"},
    {"slug": "simple-schematics", "name": "Simple Schematics", "category": "Building", "projectID": 1715746, "fileID": 10514435, "side": "both"},

    # --- Material Gathering & Anti-X-Ray ---
    {"slug": "natures-compass", "name": "Nature's Compass", "category": "Material Gathering", "projectID": 252848, "fileID": 9064133, "side": "both"},
    {"slug": "explorers-compass", "name": "Explorer's Compass", "category": "Material Gathering", "projectID": 491794, "fileID": 9064124, "side": "both"},
    {"slug": "ore-vein-miner", "name": "Ore Vein Miner", "category": "Material Gathering", "projectID": 1357245, "fileID": 9944302, "side": "both"},
    {"slug": "falling-tree", "name": "FallingTree", "category": "Material Gathering", "projectID": 349559, "fileID": 9635113, "side": "both"},

    # --- Storage, QoL, Death Recovery & Voice ---
    {"slug": "gravestone-mod", "name": "Gravestone Mod", "category": "Storage & QoL", "projectID": 238551, "fileID": 9027231, "side": "both"},
    {"slug": "sophisticated-core", "name": "Sophisticated Core", "category": "Libraries", "projectID": 618298, "fileID": 10466885, "side": "both"},
    {"slug": "sophisticated-backpacks", "name": "Sophisticated Backpacks", "category": "Storage & QoL", "projectID": 422301, "fileID": 10466915, "side": "both"},
    {"slug": "sophisticated-storage", "name": "Sophisticated Storage", "category": "Storage & QoL", "projectID": 619320, "fileID": 10466931, "side": "both"},
    {"slug": "curios", "name": "Curios API", "category": "Libraries", "projectID": 309927, "fileID": 9822276, "side": "both"},
    {"slug": "storage-drawers", "name": "Storage Drawers", "category": "Storage & QoL", "projectID": 223852, "fileID": 9124546, "side": "both"},
    {"slug": "jei", "name": "Just Enough Items (JEI)", "category": "Storage & QoL", "projectID": 238222, "fileID": 10060882, "side": "both"},
    {"slug": "mezzconfig", "name": "MezzConfig", "category": "Libraries", "projectID": 1689768, "fileID": 10459388, "side": "both"},
    {"slug": "jade", "name": "Jade", "category": "Storage & QoL", "projectID": 324717, "fileID": 9042207, "side": "both"},
    {"slug": "mouse-tweaks", "name": "Mouse Tweaks", "category": "Storage & QoL", "projectID": 60089, "fileID": 8890228, "side": "client"},
    {"slug": "inventory-sorter", "name": "Inventory Sorter", "category": "Storage & QoL", "projectID": 240633, "fileID": 9121217, "side": "both"},
    {"slug": "crafting-tweaks", "name": "Crafting Tweaks", "category": "Storage & QoL", "projectID": 233071, "fileID": 9423838, "side": "both"},
    {"slug": "inventory-essentials", "name": "Inventory Essentials", "category": "Storage & QoL", "projectID": 368825, "fileID": 10034203, "side": "both"},
    {"slug": "appleskin", "name": "AppleSkin", "category": "Storage & QoL", "projectID": 248787, "fileID": 8907904, "side": "both"},
    {"slug": "carry-on", "name": "Carry On", "category": "Storage & QoL", "projectID": 274259, "fileID": 10506477, "side": "both"},
    {"slug": "simple-voice-chat", "name": "Simple Voice Chat", "category": "Multiplayer & Teams", "projectID": 416089, "fileID": 10251724, "side": "both"},
    {"slug": "cloth-config", "name": "Cloth Config API", "category": "Libraries", "projectID": 348521, "fileID": 10271456, "side": "both"},

    # --- Performance & Shaders ---
    {"slug": "sodium", "name": "Sodium", "category": "Performance", "projectID": 394468, "fileID": 10105304, "side": "client"},
    {"slug": "irisshaders", "name": "Iris Shaders", "category": "Performance", "projectID": 455508, "fileID": 10072781, "side": "client"},
    {"slug": "lithium", "name": "Lithium", "category": "Performance", "projectID": 360438, "fileID": 10135972, "side": "both"},
    {"slug": "ferritecore", "name": "FerriteCore", "category": "Performance", "projectID": 429235, "fileID": 7806039, "side": "both"},
    {"slug": "entityculling", "name": "Entity Culling", "category": "Performance", "projectID": 448233, "fileID": 10144429, "side": "client"},
]


def build_manifest() -> dict:
    return {
        "minecraft": {
            "version": MC_VERSION,
            "modLoaders": [
                {
                    "id": f"neoforge-{NEOFORGE_VERSION}",
                    "primary": True,
                }
            ],
        },
        "manifestType": "minecraftModpack",
        "manifestVersion": 1,
        "name": PACK_NAME,
        "version": PACK_VERSION,
        "author": PACK_AUTHOR,
        "overrides": "overrides",
        "files": [
            {
                "projectID": m["projectID"],
                "fileID": m["fileID"],
                "required": True,
            }
            for m in MODS
        ],
    }


def build_modlist_html(mod_jar_name: str) -> str:
    items = []
    for m in MODS:
        url = f"https://www.curseforge.com/minecraft/mc-mods/{m['slug']}"
        items.append(f'<li><a href="{url}">{m["name"]}</a> ({m["category"]})</li>')
    items.append(
        f"<li><strong>Horizon Pack Core ({mod_jar_name})</strong> — Custom bundled mod: "
        "Expanded 69&times;69 Twilight Town Temperate Spawn (Live Animal Pens, Mature Crop &amp; Berry Garden &amp; Full 12-Stall Populated Trading Hall) + "
        "Golden Animal Lasso &amp; Shepherd's Pasture Horn (Summon &amp; Pocket-Transport Animals!) + "
        "Full 8-Stall Guild Trading Hall Charter + Guaranteed Master Cleric Bottles o' Enchanting + "
        "Gaia's Terraformer Staff (5 Brush Modes + 10-Step /terraundo) + "
        "Searchable 18-Chapter Horizon Builders Codex (incl. Mekanism Chemical Reactions Guide) + "
        "4 Endgame Super Weapons (Orbital Strike, Wither Railgun, Pearl &amp; Mob Cannon, Aether Nova) + "
        "Soulslike Boss Weapons &amp; Lord Souls + Prospector's Ore Lens + "
        "Kingdom Hearts Keyblades (Glide/Superglide &amp; Oathkeeper+Oblivion Dual-Wield) + "
        "Super Monkey Balls &amp; Golden Banana + Max-Level Enchantment Visualizer &amp; Mastery Tome + "
        "Material Compass + 3-Tier Sonic Riders Extreme Gear Hoverboards + "
        "Conflict-Free Keybind Preset Manager (/horizonkeys) + Builder's QoL Recipes</li>"
    )
    return "<ul>\n" + "\n".join(items) + "\n</ul>\n"


def zip_dir(src: Path, dst_zip: Path) -> None:
    with zipfile.ZipFile(dst_zip, "w", zipfile.ZIP_DEFLATED) as zf:
        for path in sorted(src.rglob("*")):
            if path.is_file():
                zf.write(path, path.relative_to(src))


def main() -> None:
    DIST_DIR.mkdir(parents=True, exist_ok=True)
    overrides_mods = PACK_DIR / "overrides" / "mods"
    overrides_mods.mkdir(parents=True, exist_ok=True)

    # Clean old jars in overrides/mods before copying the fresh build
    for old in overrides_mods.glob("*.jar"):
        old.unlink()

    jars = [p for p in MOD_JAR_DIR.glob("horizoncore-*.jar") if not p.name.endswith(("-sources.jar", "-javadoc.jar"))]
    if not jars:
        raise FileNotFoundError(f"No compiled horizoncore-*.jar found in {MOD_JAR_DIR}")
    mod_jar = sorted(jars)[-1]
    shutil.copy2(mod_jar, overrides_mods / mod_jar.name)
    print(f"Bundled custom mod: {mod_jar.name} ({mod_jar.stat().st_size:,} bytes)")

    # Write manifest.json and modlist.html
    manifest = build_manifest()
    (PACK_DIR / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    (PACK_DIR / "modlist.html").write_text(build_modlist_html(mod_jar.name), encoding="utf-8")

    # Package CurseForge Client Modpack ZIP
    cf_zip = DIST_DIR / f"{PACK_SLUG}-{PACK_VERSION}-mc{MC_VERSION}-curseforge.zip"
    zip_dir(PACK_DIR, cf_zip)
    print(f"Created CurseForge client pack: {cf_zip} ({cf_zip.stat().st_size:,} bytes) with {len(MODS)} CF mods + 1 custom mod")

    # Package standalone Builder's QoL Datapack ZIP
    if DATAPACK_DIR.exists():
        dp_zip = DIST_DIR / f"builders-qol-datapack-{PACK_VERSION}-mc{MC_VERSION}.zip"
        zip_dir(DATAPACK_DIR, dp_zip)
        print(f"Created standalone datapack: {dp_zip} ({dp_zip.stat().st_size:,} bytes)")

    # Build Server Pack Kit (configs, custom mod, server-only exclusion list, setup guide)
    server_dir = ROOT / "server-pack"
    if server_dir.exists():
        shutil.rmtree(server_dir)
    (server_dir / "mods").mkdir(parents=True, exist_ok=True)
    shutil.copy2(mod_jar, server_dir / "mods" / mod_jar.name)
    if (PACK_DIR / "overrides" / "config").exists():
        shutil.copytree(PACK_DIR / "overrides" / "config", server_dir / "config")

    server_mods = [m for m in MODS if m["side"] != "client"]
    client_only_mods = [m for m in MODS if m["side"] == "client"]

    (server_dir / "server-manifest.json").write_text(
        json.dumps(
            {
                "minecraft": MC_VERSION,
                "neoforge": NEOFORGE_VERSION,
                "server_mod_count": len(server_mods) + 1,
                "server_mods": server_mods,
                "client_only_excluded": client_only_mods,
                "bundled_custom_mods": [mod_jar.name],
            },
            indent=2,
        )
        + "\n",
        encoding="utf-8",
    )

    (server_dir / "server.properties.recommended").write_text(
        "\n".join(
            [
                "# Recommended server.properties settings for Horizon Builders (MC 26.3 NeoForge)",
                "motd=Horizon Builders - Exploration, Building, Mekanism & Extreme Gear (MC 26.3)",
                "difficulty=normal",
                "view-distance=12",
                "simulation-distance=8",
                "allow-flight=true",
                "max-tick-time=120000",
                "spawn-protection=0",
                "enable-command-block=false",
                "sync-chunk-writes=true",
            ]
        )
        + "\n",
        encoding="utf-8",
    )

    for doc_name in ("SERVER_SETUP.md", "MODPACK_GUIDE.md", "MEKANISM_CHEMISTRY_GUIDE.md", "KEYBINDS.md"):
        src_doc = ROOT / doc_name
        if src_doc.exists():
            shutil.copy2(src_doc, server_dir / doc_name)

    server_zip = DIST_DIR / f"{PACK_SLUG}-{PACK_VERSION}-mc{MC_VERSION}-server-kit.zip"
    zip_dir(server_dir, server_zip)
    print(f"Created server kit: {server_zip} ({server_zip.stat().st_size:,} bytes)")


if __name__ == "__main__":
    main()
