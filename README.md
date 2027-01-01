# Horizon Builders — Minecraft 26.3 (NeoForge) Modpack

A 121-mod **Soulslike Boss Weaponry, Twilight Town Temperate Spawn, Exploration, Bosses & Dimensions, Schematics & Building, Super Monkey Ball, Kingdom Hearts Keyblades, Armor & Gear, Equivalent Exchange (Covalence/ProjectE), Grindy Tech & Magic, Cooking, Farming & Fishing, Enchanting Mastery, Villager Trading, Teams & Lootr, Armor Trims & Sonic Riders–Style Hoverboard** modpack for **Minecraft Java 26.3** (`NeoForge 26.3.0.119`), built for the **CurseForge App** and multiplayer servers.

---

## Quick Download & Install

Direct one-click downloads for **`v1.16.4`** (Minecraft **26.3** • NeoForge **`26.3.0.119`**):

1. **Full Modpack (CurseForge App)**: Download [`horizon-builders-1.16.4-mc26.3-curseforge.zip`](https://github.com/Kaxemer/horizon-builders-modpack/raw/main/releases/v1.16.4/horizon-builders-1.16.4-mc26.3-curseforge.zip) → open CurseForge App → **Minecraft** → **Create Custom Profile** → **Import** → select the `.zip`.
2. **Test Custom Mod Standalone**: Download [`horizoncore-1.12.4.jar`](https://github.com/Kaxemer/horizon-builders-modpack/raw/main/releases/v1.16.4/horizoncore-1.12.4.jar) and drop it directly into any **Minecraft 26.3 (NeoForge `26.3.0.119`)** `mods/` folder.
3. **Multiplayer Server Kit**: Download [`horizon-builders-1.16.4-mc26.3-server-kit.zip`](https://github.com/Kaxemer/horizon-builders-modpack/raw/main/releases/v1.16.4/horizon-builders-1.16.4-mc26.3-server-kit.zip) and follow [`SERVER_SETUP.md`](./SERVER_SETUP.md).
4. **Standalone Builder's QoL Datapack**: Download [`builders-qol-datapack-1.16.4-mc26.3.zip`](https://github.com/Kaxemer/horizon-builders-modpack/raw/main/releases/v1.16.4/builders-qol-datapack-1.16.4-mc26.3.zip) *(already embedded automatically inside `horizoncore-1.12.4.jar`)*.
5. **Mekanism Chemical Reactions Guide**: See [`MEKANISM_CHEMISTRY_GUIDE.md`](./MEKANISM_CHEMISTRY_GUIDE.md) *(also built right into the in-game Horizon Builders Codex under **`★ Mekanism Chem`**!)*.
6. **Conflict-Free Keybind Reference**: See [`KEYBINDS.md`](./KEYBINDS.md) for the full 120-mod keybind audit & unique keybind map (`/horizonkeys audit` & `/horizonkeys apply` in-game).

---

## Custom Mod: Horizon Pack Core (`horizoncore-1.12.4.jar`)

| Feature | What It Does |
| :--- | :--- |
| **Indestructible Twilight Town (69×69), 360° Terraforming, Live Waystone, Animals, Crops & Full 12-Stall Market** | Automatically locates a **flat, dry, sunny, snow-free Overworld meadow** well away from villages, outposts, and mob structures (never spawns in a hole or cliffside!), smoothly **terraforms a 26-block 360° rolling grass apron** with lantern-lit gateway roads, and clears pre-existing wild mobs (horses/herds) & loose flowers/dirt/items without touching Twilight Town's own tagged villagers & pen animals! Builds an expanded **`69×69` Twilight Town** shielded by an **Indestructible `73×73` Sanctuary Ward** (100% immune to TNT, Creepers, Withers, End Crystals, Orbital Strike/Super Weapons, fire, lava, mob griefing, farmland trampling & accidental survival breaking — while still letting you harvest crops, pick up Waystones/Trading Posts/Gravestones, and edit in Creative or toggle via `/twilighttown protect on\|off`; also `/twilighttown terraform`! Blocks hostile & wild natural spawns while preserving breeding, Golden Lasso & Pasture Horn!): features the soaring **38-block Station Heights Clock Tower**, **Grand 12-Stall Twilight Market Trading Hall** (**ALL 12 stands pre-populated with persistent villagers** + Emerald Pedestal for Trading Post!), **4-Pen Populated Animal Farm** (**2 Cows, 2 Sheep, 2 Pigs & 3 Chickens** + starter **Golden Animal Lasso**!), **Rich Mature Starter Crop & Berry Garden**, **Expanded Moogle Smithy Guildhouse**, **6-Bed "The Usual Spot" Inn**, **Communal Town Storage Warehouse**, **Covered Sunset Tram Common with a pre-placed live Waystone**, **Yen Sid's Max Level 30 Arcane Enchanting Pavilion**, **Grand 11×11 Sandlot Struggle Arena**, **Sunset Koi Garden**, and **4 Corner Watchtowers**! |
| **Easier Animals: Shepherd's Pasture Horn & Golden Animal Lasso** | **Shepherd's Pasture Horn** *(3 Copper + Wheat + Amethyst + Emerald)*: **Sneak + Right-Click** to choose from **10 animals** (*Cow, Sheep, Pig, Chicken, Rabbit, Horse, Bee, Wolf, Cat, Mooshroom*), then **Right-Click ground** with **4× matching feed** (*Wheat, Carrots, Seeds, Apples, Flowers, Bones, Raw Fish, Red Mushrooms*) to summon a friendly animal on the spot! **Golden Animal Lasso** *(4 String + 4 Gold + Amethyst — plus 1 free in Twilight Town's Animal Pen barrel!)*: **Right-Click any passive/tamed vanilla or modded animal** to pocket it with full NBT/wool/horse stats/collar preserved, and **Right-Click ground** anywhere to release it — travel through Waystones with a whole herd! |
| **Guaranteed Master Cleric XP Bottles** | Every Master-level (Level 5) Cleric is **guaranteed** to offer **Bottles o' Enchanting** (`3 Emeralds → 1 Bottle o' Enchanting`, 12 uses) **in addition to** End Remastered's **Evil Eye** and Nether Wart trades — enforced via both a built-in MC 26.3 TradeSet override (`cleric/level_5.json`) and a runtime event safeguard so RNG never drops your XP Bottle trade! |
| **Gaia's Terraformer Staff & `/terraundo`** | Craftable survival terraforming brush (**2 Gold + Amethyst + Iron Pickaxe + Iron Shovel + 2 Copper + 2 Sticks**) with **5 modes** (**Flatten/Level**, **Excavate/Clear**, **Raise/Mound**, **Smooth/Blend**, **Surface Paint/Turf**), adjustable **brush radius (`2`–`9`)**, offhand material picker (empty offhand = free Grass turfing!), auto-magnetized terrain drops, Sanctuary Ward & chest/machine protection, and **10-step `/terraundo`**! |
| **Horizon Builders Codex (18 Chapters + Mekanism Chemistry Guide!)** | Illustrated, **searchable in-game guide book** (`horizoncore:horizon_codex`) automatically granted to every new player on first join (and craftable anytime with **1 Book + 1 Amethyst Shard**, or `/horizoncodex`). Features **18 scrollable chapters + live keyword search**, including **5 deep-dive walkthroughs**: **Applied Energistics 2 (AE2)**, **Mekanism Guide**, **`★ Mekanism Chem`** *(complete reaction chains for HCl, Sulfuric Acid, 4×/5× Slurries, Ethylene/HDPE, Fissile Fuel `UF6`, Polonium/Plutonium/Antimatter SPS, Fusion Deuterium/Tritium/D-T & Sodium Cooling!)*, **Powah! & Covalence (ProjectE/EX)**, and **Occultism & Hephaestus Forge**, plus all **120 mods**! |
| **Conflict-Free Keybind Preset (`/horizonkeys`)** | Automatically applies the pack's pre-audited, zero-conflict keybind layout ([`config/horizon-keybinds.json`](./curseforge-pack/overrides/config/horizon-keybinds.json)) once per preset version across all 35 keybind-registering mods (including Kuma-managed mods like Crafting Tweaks & Inventory Essentials) without touching video/audio settings or overwriting later manual edits. Run `/horizonkeys audit` or `/horizonkeys apply` in-game anytime; full map in [`KEYBINDS.md`](./KEYBINDS.md). |
| **Unique Super Weapons & 4 World Trials (1 Per World!)** | **Strictly ONE of each Super Weapon exists per world** (uncraftable — earned by conquering its Trial Boss across **Overworld, Nether & The End**! Run `/trials` to track coordinates & claim status): **Sky Spire of the Aether** *(Overworld → **Aether Nova Cannon**)*, **Obsidian Citadel of Ruin** *(The Nether → **Wither Railgun Cannon**)*, **Void Singularity Sanctum** *(The End → **Hyper-Velocity Pearl & Mob Cannon**)*, and **Orbital Command Spire** *(The End → **Orbital Strike Designator** with Nuke, classic OSC 5×5 Vertical Stab Bore & No-Grief Tactical modes)*! |
| **Soulslike Boss Weapons & Lord Souls** | Defeat the **Wither, Ender Dragon, Warden, Elder Guardian, Trial Guardians, or ANY modded boss** to claim **Lord Souls** (Sneak + Right-Click spare souls for +150 XP & Regen II) and forge **5 oversized, fully enchantable Soulslike Boss Weapons** with passive perks & Right-Click Weapon Arts: **Moonlight Greatsword** (*20m piercing Moonlight Wave*), **Crucible Greatsword** (*7 erupting Hellfire Pillars, half CD in Nether*), **Bloodlust Katana** (*ultra-fast 3-hit Hemorrhage Bleed + 9m Crimson Flurry Dash*), **Darkin Scythe** (*Soul Siphon lifesteal + Reaper's Whirlwind pull cyclone*), and **Mjolnir, Stormbreaker Hammer** (*chain lightning + Call of the Storm triple thunderbolt slam*)! |
| **Prospector's Ore Lens** | Companion to the Material Compass (Spyglass + 4 Gold Ingots + 2 Amethyst Shards + 2 Glowstone Dust). **Right-Click** to pulse a resonant 24-block scan that **highlights nearby vanilla & modded ores directly through walls** with color-coded 3D glowing outlines (12s duration, auto-clears blocks the moment you mine them). Defaults to **All Ores** (`#c:ores` + modded ore IDs); **Sneak + Right-Click any block** to lock onto that exact block/ore family, or **Sneak + Right-Click air** to cycle 11 presets! |
| **Kingdom Hearts Keyblades, Glide & Dual-Wield** | 4 craftable, enchantable Keyblades with Right-Click KH Magic skills, **KH Glide / Superglide** (hold **Space** mid-air to glide smoothly with zero fall damage & light trails — **Oathkeeper** has *KH Glide*, **Ultima Weapon** has *Superglide*, and dual-wielding upgrades to *Twilight Superglide*), plus **Oathkeeper + Oblivion Dual-Wield ("Two Become One")**: passive **Synch Blade Aura** (Speed/Haste/Jump Boost I), melee **Synch Blade Twin-Slash** (+4 bonus magic dmg + ignite + Weakness), Right-Click **`★ Twilight Finale ★`** (12-block warp dash + dual cross-slashes + 3 fanning Light-Dark Firaga bolts), and **Sneak + Right-Click `★ Final Form: Keyblade Storm ★`** (5-second 4-arm orbiting Light & Dark Keyblade vortex)! |
| **Super Monkey Balls & Golden Banana** | 4 craftable translucent 3D rolling spheres straight out of **Super Monkey Ball** (**AiAi's Red**, **MeeMee's Pink**, **Baby's Sky-Blue**, and **GonGon's Green**) with running-inside-the-ball rider animation, inertia & downhill slope momentum, elastic ground & wall bouncing with squash-and-stretch, water buoyancy, zero fall damage, **Ctrl+W Spin Dash**, high-speed **Monkey Bowling** mob knockback, and craftable **Golden Bananas** for instant **`★ BANANA TURBO ★`** speed surges! |
| **Max-Level Enchantment Visualizer & Fanfare** | Automatically highlights every **MAX-LEVEL** enchantment across all gear, books, villager trades, and modded enchants in gleaming gold (**`★ Sharpness V [MAX]`**), marks over-max enchants in radiant purple (**`✦ [OVERMAX]`**), shows level progress (**`(3/5)`**) on upgradeable enchants, adds a top **`★ FULLY MAXED ★`** badge, and celebrates with golden sparkles, chime, and banner the moment you roll or forge a max-level enchant! |
| **Tome of Enchantment Mastery** | Craftable upgrade tome (Book + 4 Lapis + 2 Amethyst Shards + 2 Gold Ingots). Combine in an **Anvil** or hold an enchanted item/book in your **offhand + Right-Click** to upgrade **every non-max enchantment by +1 level (up to MAX)** for a fair capped XP cost (4 levels/enchant, max 16). |
| **Material Compass** | Long-range prospecting compass (Compass + 4 Copper + 4 Amethyst Shards). **Sneak + Right-Click any block** to attune to *any* vanilla or modded material (ores auto-pair stone & deepslate variants), **Sneak + Right-Click in air** to cycle 16 built-in presets, and **Right-Click** to scan loaded chunks (64-block radius) with an animated 32-frame needle lock, action-bar distance/heading/elevation, and subtle guide particles. |
| **Guild Trading Hall Charter (All 8 Stands Full!)** | Craftable blueprint scroll (2 Logs + Paper + 2 Bookshelves + Emerald Block + 3 Stone Bricks). **Sneak + Right-Click** ground to preview the `11×15` footprint with corner beacons; **Right-Click** to construct a mob-proof, lantern-lit **8-Stall Covered Trading Hall** facing your direction—complete with **all 8 stands pre-populated with persistent villagers**, workstations, trapdoor locks, Village Bell, chests, anvil, crafting table, and a central emerald pedestal ready for your **Trading Post**! |
| **Extreme Gear Hoverboards** | Sonic Riders–inspired 3D hoverboards in 3 tiers (**Blue Star**, **Amethyst Surge**, **Hyper Nova**) with a **custom standing surfer stance** (sideways Extreme Gear posture, synced carve banking & boost speed-tuck—no sitting pose!), an **Air Gauge**, **Ctrl + W Air Boost Dash**, water-skimming (**lava-skimming + Fire Resistance** on Hyper Nova), **Space Air Jump** with **`★ EXTREME TRICK! +AIR ★`** landings to refill Air, and auto-pack-up on **Shift** dismount. |
| **Compressed Air Cells** | Craftable copper/wind/amethyst refills (4 per craft) that restore **+65 Air** mid-ride or when held in your offhand. |
| **Builder's QoL Recipes (61)** | Automatically loaded in every world & server: craft 2 slabs back into full blocks (all vanilla woods including 26.3 **Poplar**, stones, copper, bricks, etc.), renewable/easier **Calcite**, **Tuff**, **Blackstone**, **Clay Balls**, Stonecutter **Cobble → Gravel → Sand**, reversible **Quartz / Amethyst / Wool → String**, bulk **Logs → Chests / Sticks / Hopper**, and **Rotten Flesh → Leather**. |

---

## Complete Mod List (121 Mods)

### Exploration, Worldgen & Maps
| Mod | Side | What It Does |
| :--- | :---: | :--- |
| [Terralith](https://www.curseforge.com/minecraft/mc-mods/terralith) | Both | Adds 90+ breathtaking Overworld biomes and caves using vanilla blocks (updated with 26.3 Poplar blocks and camps). |
| [Incendium](https://www.curseforge.com/minecraft/mc-mods/incendium) | Both | Stardust Labs' massive **Nether overhaul**: raises height to 192, adds 8 biomes, 9 structures (Forbidden Castle, Sanctum, Nether Reactor, etc.), custom mini-bosses, and special loot. |
| [Nullscape](https://www.curseforge.com/minecraft/mc-mods/nullscape) | Both | Stardust Labs' **End dimension overhaul**: transforms the outer End into surreal floating islands, crystal peaks, and shattered expanses (pairs cleanly with True Ending & End Remastered). |
| [Tectonic](https://www.curseforge.com/minecraft/mc-mods/tectonic) | Both | Overhauls terrain shaping with dramatic mountain ranges, wider rivers, deep oceans, and underground rivers *(pinned to `3.0.31` for full Terralith compatibility)*. |
| [Biomes O' Plenty](https://www.curseforge.com/minecraft/mc-mods/biomes-o-plenty) | Both | Adds dozens of atmospheric biomes plus new wood types, flowers, stone palettes, and decorative blocks for builders. |
| [Dungeons and Taverns](https://www.curseforge.com/minecraft/mc-mods/dungeon-and-taverns) | Both | Populates the world with cozy roadside taverns, explorer maps, and sprawling vanilla-style adventure dungeons. |
| [Towns and Towers](https://www.curseforge.com/minecraft/mc-mods/towns-and-towers) | Both | Adds richly detailed biome-specific villages, pillager outposts, and ships across Overworld biomes. |
| [Structory](https://www.curseforge.com/minecraft/mc-mods/structory) | Both | Adds atmospheric ruins, cottages, watchtowers, and small discoveries that make exploration feel alive. |
| [Waystones](https://www.curseforge.com/minecraft/mc-mods/waystones) | Both | Discoverable and craftable teleportation stones, Warp Scrolls, and Warp Stones for balanced fast travel between bases and biomes. |
| [Xaero's Minimap](https://www.curseforge.com/minecraft/mc-mods/xaeros-minimap) | Client | Clean corner minimap with waypoints, death markers, cave mode, and entity radar. |
| [Xaero's World Map](https://www.curseforge.com/minecraft/mc-mods/xaeros-world-map) | Client | Full-screen zoomable world map that integrates with waypoints, Waystones, and Open Parties & Claims. |

### Bosses & Adventure Dimensions
| Mod | Side | What It Does |
| :--- | :---: | :--- |
| [Antarchy](https://www.curseforge.com/minecraft/mc-mods/antarchy) | Both | Massive adventure expansion adding 3 fleshed-out ant-portal dimensions (Elythia, inverted-gravity Thoraxis, and Cavaryn), 50+ mobs, 8 bosses (King, Queen, Kraken, Brutalfly & more), absurd weapons, and Big Bertha. |
| [World Bosses](https://www.curseforge.com/minecraft/mc-mods/world-bosses) | Both | Summon, fight, and loot epic world bosses across every dimension with custom shrines, ritual items, raid rewards, trophies, and a final Primordial Boss. |
| [Bosses of Mass Destruction Reforged](https://www.curseforge.com/minecraft/mc-mods/bosses-of-mass-destruction-reforged) | Both | Adds 4 iconic structured boss encounters across dimensions: **Night Lich**, **Obsidilith**, **Nether Gauntlet**, and **Void Blossom** with unique arenas and loot. |
| [Mutant Monsters](https://www.curseforge.com/minecraft/mc-mods/mutant-monsters) | Both | Classic overworld mutant boss mobs (Mutant Creeper, Zombie, Skeleton, Enderman, Snow Golem & Spider Pig) with powerful drops and Chemical X brewing. |
| [The Twilight Forest](https://www.curseforge.com/minecraft/mc-mods/the-twilight-forest) | Both | Iconic progression dimension packed with labyrinths, castles, treasure, and 7+ major bosses (Naga, Lich, Hydra, Ur-Ghast, Snow Queen, Knight Phantoms, Alpha Yeti). |
| [Twilight Forest Bosses Resurrection](https://www.curseforge.com/minecraft/mc-mods/tw-resurrection) | Both | Adds boss respawn pedestals for the Naga, Lich, Hydra, Ur-Ghast, and Snow Queen so multiplayer groups can refight & farm bosses together. |
| [True Ending ~ Ender Dragon Overhaul](https://www.curseforge.com/minecraft/mc-mods/true-ending) | Both | Overhauls the Ender Dragon into an intense multi-phase endgame boss battle with new attacks and mechanics. |
| [End Remastered](https://www.curseforge.com/minecraft/mc-mods/endremastered) | Both | Replaces standard Eyes of Ender with 12 unique Eyes found across dungeons, bosses, and structures for a true adventure quest to the End. |

### Weapons, Armor & Gear
*(Also includes **Soulslike Boss Weapons + Lord Souls** and **Kingdom Hearts Keyblades — Kingdom Key, Oathkeeper, Oblivion & Ultima Weapon** — in **Horizon Pack Core** above! Crisp vanilla combat — Better Combat & Silent Gear removed.)*

| Mod | Side | What It Does |
| :--- | :---: | :--- |
| [Greater Greatswords](https://www.curseforge.com/minecraft/mc-mods/greater-greatswords) | Both | Adds **20 oversized legendary greatswords** across 4 progression tiers — each with unique styles and abilities, craftable/upgradeable and discoverable in treasure chests with crisp vanilla combat. |
| [More Gears](https://www.curseforge.com/minecraft/mc-mods/more-gears) | Both | Adds Bronze, Steel, Ruby, Echoite (Deep Dark), Titanium, and unbreakable Enderite armor, tools, weapons, bows, crossbows, Enderite Trident, and unbreakable Enderite Elytra. |
| [Immersive Armors](https://www.curseforge.com/minecraft/mc-mods/immersive-armors) | Both | Adds iconic craftable armor sets with unique abilities and perks (Steampunk, Warrior, Heavy, Robe, Slime, Divine, Prismarine, Wither, Bone, and Wooden). |
| [Armor of the Ages](https://www.curseforge.com/minecraft/mc-mods/armor-of-the-ages) | Both | Equip richly detailed 3D animated historical armor sets (Japanese Samurai, Medieval, Mayan, and more) with configurable set effects. |
| [Advanced Netherite](https://www.curseforge.com/minecraft/mc-mods/advanced-netherite) | Both | Multi-tier post-Netherite upgrades (Netherite-Iron, Gold, Emerald, and Diamond) for endgame weapons, tools, and armor with special perks. |
| [Mythic Upgrades](https://www.curseforge.com/minecraft/mc-mods/mythic-upgrades) | Both | Rare cave gems (Ruby, Sapphire, Jade, Topaz, Ametrine, Aquamarine) that upgrade Netherite gear with unique combat and utility abilities. |
| [Forbidden and Arcanus](https://www.curseforge.com/minecraft/mc-mods/forbidden-arcanus) | Both | Arcane multiblock **Hephaestus Forge** ritual crafting for mythical weapons, Draco Arcanus armor, and **Eternal Stellas** (make any tool or weapon unbreakable!). |

### Equivalent Exchange, Grindy Progression, Tech & Magic
| Mod | Side | What It Does |
| :--- | :---: | :--- |
| [Covalence (ProjectE + ProjectEX)](https://www.curseforge.com/minecraft/mc-mods/covalence) | Both | Full MC 26.3 Equivalent Exchange fork of ProjectE + Project Expansion: Philosopher's Stone, Transmutation Table/Tablet, Energy Collectors/Relays/Condensers, Dark/Red Matter & Gem Armor, Power Flowers, Team EMC Vaults, and JEI/Jade/Curios integration. |
| [Applied Energistics 2 (AE2)](https://www.curseforge.com/minecraft/mc-mods/applied-energistics-2) | Both | Endgame digital ME storage networks, crafting CPUs, full molecular autocrafting factories, and spatial storage (pairs cleanly with Mekanism). |
| [AE2 Objects](https://www.curseforge.com/minecraft/mc-mods/ae2-objects) | Both | Adds high-density Deep Storage DISK cells with **no 63-item-type limit** (continuation of *AE2 Things*). |
| [AEInfinityBooster](https://www.curseforge.com/minecraft/mc-mods/aeinfinitybooster) | Both | Adds the craftable **Infinity Range Card** and **Dimension Card** so AE2 Wireless Terminals reach across unlimited distance and dimensions. |
| [Powah! (Rearchitected)](https://www.curseforge.com/minecraft/mc-mods/powah-rearchitected) | Both | Multi-tier energy progression (Starter → Nitro) with Energizing Orb crafting, wireless Ender Gates/Cells, Player Transmitters, and massive Reactors. |
| [Occultism](https://www.curseforge.com/minecraft/mc-mods/occultism) | Both | Deep ritual magic grind: summon Foliot, Djinni, Afrit, and Marid spirits for up to 6x ore crushing, dimensional quarry miners, spirit storage, and familiars. |
| [Pufferfish's Skills](https://www.curseforge.com/minecraft/mc-mods/puffish-skills) | Both | Long-term RPG skill tree engine that lets players grind XP across activities to unlock permanent passive bonuses. |
| [Stronger Skill Tree](https://www.curseforge.com/minecraft/mc-mods/stronger-skill-tree-for-pufferfishs-skills) | Both | Pre-built progression skill trees (Melee, Ranged, Physical Strength, Health, Luck & Mobility) ready to grind out of the box with Pufferfish's Skills. |

### Cooking, Farming & Fishing
| Mod | Side | What It Does |
| :--- | :---: | :--- |
| [Aquaculture 2](https://www.curseforge.com/minecraft/mc-mods/aquaculture) | Both | Overhauls fishing with 30+ biome-specific fish (including modded biomes), customizable rods/hooks/bobbers, Tackle Box, treasure chests, and craftable **Neptunium** armor & tools. |
| [Farmer's Delight Neoforged](https://www.curseforge.com/minecraft/mc-mods/farmers-delight-neoforged) | Both | Full cozy cooking & farming overhaul: Cooking Pot, Stove, Skillet, Cutting Board, Knives, tomatoes/onions/cabbages/rice, Rich Soil, Nourishment/Comfort buffs, stackable stews, and placeable multi-serving Feasts (full JEI + AppleSkin support). |
| [Cooking for Blockheads](https://www.curseforge.com/minecraft/mc-mods/cooking-for-blockheads) | Both | Modular multiblock kitchens (Cooking Table, Fridge, Oven, Sink, Spice Rack, Counters, Milk Jar) that pull ingredients across your whole kitchen for 1-click meal crafting. |
| [Farming for Blockheads](https://www.curseforge.com/minecraft/mc-mods/farming-for-blockheads) | Both | Adds a Market merchant block where you can buy any vanilla or modded seeds & saplings (including Farmer's Delight and Biomes O' Plenty), plus Fertilized Farmland, Chicken Nests, and Feeding Troughs. |

### Villager Trading & Trading Hall
| Mod | Side | What It Does |
| :--- | :---: | :--- |
| **Horizon Pack Core** *(Bundled)* | Both | Adds **Twilight Town Temperate Spawn**, **Searchable Horizon Builders Codex**, **Prospector's Ore Lens**, **Kingdom Hearts Keyblades (Glide/Superglide & Dual-Wield)**, **Super Monkey Balls & Golden Banana**, **Max-Level Enchantment Visualizer & Mastery Tome**, **Guild Trading Hall Charter**, **Material Compass**, **Extreme Gear Hoverboards**, and 61 Builder's QoL recipes. |
| [Easy Villagers](https://www.curseforge.com/minecraft/mc-mods/easy-villagers) | Both | Pick up villagers as items in your inventory and place them in stalls or compact 1-block Trader, Auto Trader, Breeder, Iron Farm, and Zombie Converter blocks. |
| [Trade Cycling](https://www.curseforge.com/minecraft/mc-mods/trade-cycling) | Both | Adds a 1-click button right inside the villager trade UI to reroll offers without breaking and replacing workstations. |
| [Trading Post](https://www.curseforge.com/minecraft/mc-mods/trading-post) | Both | Place one Trading Post block in the center of your Trading Hall to browse, search, and trade with **every nearby villager at once**. |

### Multiplayer, Teams, Instanced Loot & Voice
| Mod | Side | What It Does |
| :--- | :---: | :--- |
| [Lootr](https://www.curseforge.com/minecraft/mc-mods/lootr) | Both | Makes every dungeon, structure, village, End City, and modded loot chest/barrel **instanced per player** so nobody on your server ever misses out on loot! |
| [Open Parties and Claims](https://www.curseforge.com/minecraft/mc-mods/open-parties-and-claims) | Both | Create and join player teams/parties, invite friends, ally with other teams, and claim/protect chunks directly on Xaero's World Map. |
| [Unified Xaero Worldmap](https://www.curseforge.com/minecraft/mc-mods/unified-xaero-worldmap) | Both | Automatically syncs explored Xaero's World Map regions (surface, caves, and dimensions) across everyone on the server. |
| [Simple Voice Chat](https://www.curseforge.com/minecraft/mc-mods/simple-voice-chat) | Both | In-game proximity voice chat with group channels, push-to-talk, and whisper/volume controls *(uses UDP port `24454`)*. |

### Tech — Mekanism Suite (26.3 Community Ports)
| Mod | Side | What It Does |
| :--- | :---: | :--- |
| [Mekanism](https://www.curseforge.com/minecraft/mc-mods/mekanism-26-2-fork) | Both | High-tech machinery, 2x–5x ore processing, Digital Miner, QIO storage, cables/pipes, Jetpacks, Free Runners, Atomic Disassembler, and MekaSuit. |
| [Mekanism: Generators](https://www.curseforge.com/minecraft/mc-mods/horizon-mekanism-generators-fork) | Both | Power generation for Mekanism: Wind Turbines, Solar Arrays, Gas-Burning Generators, Industrial Turbines, and Fission/Fusion Reactors. |
| [Mekanism: Tools](https://www.curseforge.com/minecraft/mc-mods/horizon-mekanism-tools-fork) | Both | Craftable Osmium, Bronze, Steel, Lapis, Refined Glowstone, and Refined Obsidian armor, tools, and all-in-one Paxels. |
| [Mekanism: Additions](https://www.curseforge.com/minecraft/mc-mods/horizon-mekanism-additions-fork) | Both | Vibrant colored plastic building blocks, glow panels, balloons, Obsidian TNT, and walkie-talkies. |

### Enchanting & Additional Enchantments
*(Also includes **Golden Max-Level Enchantment Tooltips & Fanfare** + **Tome of Enchantment Mastery** from **Horizon Pack Core** above.)*

| Mod | Side | What It Does |
| :--- | :---: | :--- |
| [Enchanting Infuser](https://www.curseforge.com/minecraft/mc-mods/enchanting-infuser) | Both | Craft an Enchanting Infuser (and Advanced tier) to pick the **exact** enchantments you want directly for fair XP costs—no RNG roulette—plus repair and edit enchanted gear. |
| [Easy Magic](https://www.curseforge.com/minecraft/mc-mods/easy-magic) | Both | Upgrades the vanilla Enchanting Table so items and lapis stay inside the table and lets you reroll enchantment choices for a small lapis/XP cost. |
| [Easy Anvils](https://www.curseforge.com/minecraft/mc-mods/easy-anvils) | Both | Overhauls Anvils by removing the frustrating "Too Expensive!" cap and unfair prior-work penalties, keeping items stored inside anvils, and letting you repair damaged anvils with iron blocks. |
| [Dis-Enchanting Table](https://www.curseforge.com/minecraft/mc-mods/dis-enchanting-table) | Both | Strip enchantments off looted weapons, tools, and armor onto regular books so great enchantments never go to waste. |
| [Enchantment Descriptions](https://www.curseforge.com/minecraft/mc-mods/enchantment-descriptions) | Client | Adds clear in-game tooltip descriptions for every vanilla and modded enchantment. |
| [Expanded Enchantments - Get More](https://www.curseforge.com/minecraft/mc-mods/expanded-enchantments-get-more) | Both | Adds Lifesteal, Tank Armor, Auto-Smelting, Elytra upgrades, XP boosts, Glowing Helmets, Shock effects, curses, and guaranteed boss enchantment books. |

### Building Blocks, Schematics & Survival Helpers
| Mod | Side | What It Does |
| :--- | :---: | :--- |
| [Simple Schematics](https://www.curseforge.com/minecraft/mc-mods/simple-schematics) | Both | Load Litematica (`.litematic`), WorldEdit/Sponge (`.schem`), Vanilla (`.nbt`), and legacy `.schematic` blueprints with holographic in-world preview (`Home`/`End`), Creative paste + undo, and a craftable **Survival Schematic Printer** that builds block-by-block from your chests (supports modded blocks!). |
| [Macaw's Roofs](https://www.curseforge.com/minecraft/mc-mods/macaws-roofs) | Both | True sloped roofs, attics, gutters, and steep/lower roof variants in wood, stone, terracotta, and 26.3 Poplar. |
| [Macaw's Furniture](https://www.curseforge.com/minecraft/mc-mods/macaws-furniture) | Both | Functional cabinets, desks, wardrobes, tables, chairs, kitchen counters, and bookshelves across all wood types. |
| [Macaw's Doors](https://www.curseforge.com/minecraft/mc-mods/macaws-doors) | Both | Modern, medieval, Japanese shoji, barn, glass, and sliding doors for every building style. |
| [Macaw's Windows](https://www.curseforge.com/minecraft/mc-mods/macaws-windows) | Both | Openable windows, shutters, blinds, gothic windows, and parapet trims. |
| [Macaw's Bridges](https://www.curseforge.com/minecraft/mc-mods/macaws-bridges) | Both | Rope, log, rail, stone, iron, and suspension bridges with clean stairs and railings. |
| [Macaw's Fences and Walls](https://www.curseforge.com/minecraft/mc-mods/macaws-fences-and-walls) | Both | Picket fences, hedges, horse fences, iron bars, stone pillars, and matching gates. |
| [Rechiseled](https://www.curseforge.com/minecraft/mc-mods/rechiseled) | Both | Adds a Chisel tool that transforms vanilla blocks into hundreds of decorative brick, tile, pillar, and connected-texture patterns. |
| [Chisels & Bits](https://www.curseforge.com/minecraft/mc-mods/chisels-bits) | Both | Carve and assemble micro-blocks down to 1/16th scale for ultra-detailed custom architecture and furniture. |
| [Building Wands](https://www.curseforge.com/minecraft/mc-mods/building-wands) | Both | Survival building wands for fast walls/floors/extrusions plus craftable **Blueprints** to save, replace blocks, and paste structures. |
| [Effortless Building](https://www.curseforge.com/minecraft/mc-mods/effortless-building) | Both | Survival-friendly real-time mirrors, arrays, circles, diagonal lines, undo/redo, and Randomizer Bags for textured walls. |

### Transportation & Armor Trims
*(Also includes **Super Monkey Balls & Golden Banana** + **Extreme Gear Hoverboards & Compressed Air Cells** from **Horizon Pack Core** above.)*

| Mod | Side | What It Does |
| :--- | :---: | :--- |
| [Paragliders](https://www.curseforge.com/minecraft/mc-mods/paragliders) | Both | Breath of the Wild–style Paraglider and Deku Leaf for soaring off mountains and riding campfire updrafts. |
| [Elytra Trims](https://www.curseforge.com/minecraft/mc-mods/elytra-trims) | Both | Apply armor trims, banners, dye colors, and glow ink directly onto your Elytra. |
| [Stackable Trims](https://www.curseforge.com/minecraft/mc-mods/stackable-trims) | Both | Layer multiple armor trim patterns and colors onto a single piece of armor for unique custom styles. |
| [Stackable Elytra Trims](https://www.curseforge.com/minecraft/mc-mods/stackable-elytra-trims) | Both | Lets you stack multiple trims on Elytras as well, bridging Stackable Trims and Elytra Trims. |
| [Distracting Trims](https://www.curseforge.com/minecraft/mc-mods/distracting-trims) | Both | Makes gold-trimmed armor pacify Piglins in the Nether so you can keep wearing your best gear. |
| [Armor Trim Template](https://www.curseforge.com/minecraft/mc-mods/armor-trim-template) | Both | Design and save your own custom armor trim patterns directly in-game. |

### Material Gathering & Harvesting
| Mod | Side | What It Does |
| :--- | :---: | :--- |
| [Nature's Compass](https://www.curseforge.com/minecraft/mc-mods/natures-compass) | Both | Craftable compass that searches for and points to any vanilla, Terralith, or Biomes O' Plenty biome. |
| [Explorer's Compass](https://www.curseforge.com/minecraft/mc-mods/explorers-compass) | Both | Craftable compass that locates any vanilla or modded structure (villages, temples, dungeons, taverns, etc.). |
| [Ore Vein Miner](https://www.curseforge.com/minecraft/mc-mods/ore-vein-miner) | Both | Mine entire connected ore veins at once while sneaking with a pickaxe (consumes durability fairly). |
| [FallingTree](https://www.curseforge.com/minecraft/mc-mods/falling-tree) | Both | Chop an entire tree by breaking a single log block, with fast leaf decay and support for modded trees. |

### Tombstones, Storage & Quality of Life
| Mod | Side | What It Does |
| :--- | :---: | :--- |
| [Gravestone Mod](https://www.curseforge.com/minecraft/mc-mods/gravestone-mod) | Both | Places a safe engraved gravestone storing all your items on death and gives you an Obituary paper with exact death coordinates and item list. |
| [Sophisticated Backpacks](https://www.curseforge.com/minecraft/mc-mods/sophisticated-backpacks) | Both | Upgradeable backpacks (wearable in a Curios back slot) with magnet pickup, auto-feeding, compacting, crafting, smelting, and stack upgrades. |
| [Sophisticated Storage](https://www.curseforge.com/minecraft/mc-mods/sophisticated-storage) | Both | Upgradeable chests, barrels, and shulker boxes with massive capacity, stack upgrades, and wireless storage controllers. |
| [Storage Drawers](https://www.curseforge.com/minecraft/mc-mods/storage-drawers) | Both | Clean visual bulk-storage wall drawers ideal for organizing huge stacks of cobblestone, wood, terracotta, and building palettes. |
| [Just Enough Items (JEI)](https://www.curseforge.com/minecraft/mc-mods/jei) | Both | Essential in-game item search, crafting/smelting/Mekanism recipe viewer, and bookmark sidebar. |
| [Jade](https://www.curseforge.com/minecraft/mc-mods/jade) | Both | Clean top-center HUD tooltip showing what block, crop, machine, inventory, or mob you are looking at. |
| [Mouse Tweaks](https://www.curseforge.com/minecraft/mc-mods/mouse-tweaks) | Client | Smooth mouse-drag crafting and scroll-wheel item transfers between inventories and chests. |
| [Inventory Sorter](https://www.curseforge.com/minecraft/mc-mods/inventory-sorter) | Both | **Middle-click** any inventory, chest, or modded container to sort it cleanly, plus mouse-wheel single-item transfer tweaks. |
| [Crafting Tweaks](https://www.curseforge.com/minecraft/mc-mods/crafting-tweaks) | Both | One-click buttons to rotate, balance, clear, and compress items inside crafting tables. |
| [Inventory Essentials](https://www.curseforge.com/minecraft/mc-mods/inventory-essentials) | Both | Quick inventory sorting, shift-transfer matching items, and smart mouse shortcuts. |
| [AppleSkin](https://www.curseforge.com/minecraft/mc-mods/appleskin) | Both | Displays food saturation, exhaustion, and hunger restoration previews on the HUD and item tooltips. |
| [Carry On](https://www.curseforge.com/minecraft/mc-mods/carry-on) | Both | Sneak + right-click with empty hands to pick up and relocate chests, furnaces, barrels, and small mobs without breaking them. |

### Performance & Shaders
| Mod | Side | What It Does |
| :--- | :---: | :--- |
| [Sodium](https://www.curseforge.com/minecraft/mc-mods/sodium) | Client | Modern rendering engine that dramatically increases FPS and eliminates chunk-loading stutter. |
| [Iris Shaders](https://www.curseforge.com/minecraft/mc-mods/irisshaders) | Client | High-performance shaderpack support built for Sodium (drop shaderpacks into `shaderpacks/`). |
| [Lithium](https://www.curseforge.com/minecraft/mc-mods/lithium) | Both | General-purpose game physics, mob AI, and block-ticking optimizer that speeds up both singleplayer and multiplayer servers. |
| [FerriteCore](https://www.curseforge.com/minecraft/mc-mods/ferritecore) | Both | Significantly reduces RAM usage across modded block states and models on both client and server. |
| [Entity Culling](https://www.curseforge.com/minecraft/mc-mods/entityculling) | Client | Skips rendering hidden entities and block entities behind walls for major FPS gains in busy bases. |

### Required Libraries & APIs (27)
| Library | Side | Required By |
| :--- | :---: | :--- |
| [Anthology: Time & Space API](https://www.curseforge.com/minecraft/mc-mods/anthology) | Both | Antarchy (inverted gravity & time mechanics) |
| [AntOS Computer \| Quests + Guidebook](https://www.curseforge.com/minecraft/mc-mods/antos) | Both | Antarchy (in-game computer guidebook & quests) |
| [Balm](https://www.curseforge.com/minecraft/mc-mods/balm) | Both | Waystones, Crafting Tweaks, Inventory Essentials, Cooking for Blockheads, Farming for Blockheads |
| [Bookshelf](https://www.curseforge.com/minecraft/mc-mods/bookshelf) | Both | Distracting Trims, Enchantment Descriptions |
| [Cloth Config API](https://www.curseforge.com/minecraft/mc-mods/cloth-config) | Both | FallingTree, Building Wands, Cristel Lib, Mythic Upgrades, Powah! |
| [Cristel Lib](https://www.curseforge.com/minecraft/mc-mods/cristel-lib) | Both | Towns and Towers |
| [Curios API](https://www.curseforge.com/minecraft/mc-mods/curios) | Both | Sophisticated Backpacks, Building Wands, Occultism, Covalence |
| [Fusion (Connected Textures)](https://www.curseforge.com/minecraft/mc-mods/fusion-connected-textures) | Both | Rechiseled connected block textures |
| [GeckoLib](https://www.curseforge.com/minecraft/mc-mods/geckolib) | Both | Antarchy, World Bosses, Bosses of Mass Destruction Reforged, Occultism |
| [GlitchCore](https://www.curseforge.com/minecraft/mc-mods/glitchcore) | Both | Biomes O' Plenty |
| [GuideME](https://www.curseforge.com/minecraft/mc-mods/guideme) | Both | Applied Energistics 2 (AE2), Powah! |
| [Integrated API](https://www.curseforge.com/minecraft/mc-mods/integrated-api) | Both | Antarchy (dimensions & structures) |
| [Lithostitched](https://www.curseforge.com/minecraft/mc-mods/lithostitched) | Both | Tectonic, Terralith |
| [MezzConfig](https://www.curseforge.com/minecraft/mc-mods/mezzconfig) | Both | Just Enough Items (JEI) |
| [Modonomicon](https://www.curseforge.com/minecraft/mc-mods/modonomicon) | Both | Occultism (in-game ritual guidebook) |
| [MonoLib](https://www.curseforge.com/minecraft/mc-mods/monolib) | Both | Dis-Enchanting Table |
| [Prickle](https://www.curseforge.com/minecraft/mc-mods/prickle) | Both | Distracting Trims, Enchantment Descriptions |
| [Pufferfish's Attributes](https://www.curseforge.com/minecraft/mc-mods/puffish-attributes) | Both | Stronger Skill Tree / Pufferfish's Skills |
| [Puzzles Lib](https://www.curseforge.com/minecraft/mc-mods/puzzles-lib) | Both | Mutant Monsters, Enchanting Infuser, Easy Magic, Easy Anvils, Trading Post |
| [Shogi](https://www.curseforge.com/minecraft/mc-mods/shogi) | Both | Waystones (26.3 warp rules engine) |
| [Sizeable Foliage](https://www.curseforge.com/minecraft/mc-mods/sizeable-foliage) | Both | Antarchy |
| [Sophisticated Core](https://www.curseforge.com/minecraft/mc-mods/sophisticated-core) | Both | Sophisticated Backpacks & Sophisticated Storage |
| [SuperMartijn642's Config Lib](https://www.curseforge.com/minecraft/mc-mods/supermartijn642s-config-lib) | Both | Rechiseled |
| [SuperMartijn642's Core Lib](https://www.curseforge.com/minecraft/mc-mods/supermartijn642s-core-lib) | Both | Rechiseled |
| [TerraBlender (NeoForge)](https://www.curseforge.com/minecraft/mc-mods/terrablender-neoforge) | Both | Biomes O' Plenty + Terralith biome blending |
| [Valhelsia Core](https://www.curseforge.com/minecraft/mc-mods/valhelsia-core) | Both | Forbidden and Arcanus |
| [YetAnotherConfigLib (YACL)](https://www.curseforge.com/minecraft/mc-mods/yacl) | Both | Armor of the Ages |

---

## Multiplayer Server Setup & Building From Source
- **Dedicated Server Instructions**: See [`SERVER_SETUP.md`](./SERVER_SETUP.md) for Java 25, NeoForge `26.3.0.119`, client-only mod exclusions (the 7 mods marked `Client` above), `allow-flight=true`, and Simple Voice Chat port `24454`.
- **Player Guide & Recipes**: See [`MODPACK_GUIDE.md`](./MODPACK_GUIDE.md).
- **Build From Source** (requires **Java 25**):
  ```bash
  cd material-compass-mod
  ./gradlew build
  cd ..
  python3 scripts/build_pack.py
  ```
