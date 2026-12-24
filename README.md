# Horizon Builders — Minecraft 26.3 (NeoForge) Modpack

A 67-mod **Exploration, Building, Mekanism Tech, Teams, Armor Trims & Sonic Riders–Style Hoverboard** modpack for **Minecraft Java 26.3** (`NeoForge 26.3.0.119`), built for the **CurseForge App** and multiplayer servers.

## Quick Download & Install (Testing)
Direct one-click downloads for **`v1.0.0`** (Minecraft **26.3** • NeoForge **`26.3.0.119`**):

1. **Full Modpack (CurseForge App)**: Download [`horizon-builders-1.0.0-mc26.3-curseforge.zip`](https://github.com/Kaxemer/horizon-builders-modpack/raw/main/releases/v1.0.0/horizon-builders-1.0.0-mc26.3-curseforge.zip) → open CurseForge App → **Minecraft** → **Create Custom Profile** → **Import** → select the `.zip`.
2. **Test Custom Mod Standalone**: Download [`horizoncore-1.0.0.jar`](https://github.com/Kaxemer/horizon-builders-modpack/raw/main/releases/v1.0.0/horizoncore-1.0.0.jar) and drop it directly into any **Minecraft 26.3 (NeoForge `26.3.0.119`)** `mods/` folder.
3. **Multiplayer Server Kit**: Download [`horizon-builders-1.0.0-mc26.3-server-kit.zip`](https://github.com/Kaxemer/horizon-builders-modpack/raw/main/releases/v1.0.0/horizon-builders-1.0.0-mc26.3-server-kit.zip) and follow [`SERVER_SETUP.md`](./SERVER_SETUP.md).
4. **Standalone Builder's QoL Datapack**: Download [`builders-qol-datapack-1.0.0-mc26.3.zip`](https://github.com/Kaxemer/horizon-builders-modpack/raw/main/releases/v1.0.0/builders-qol-datapack-1.0.0-mc26.3.zip) *(already embedded automatically inside `horizoncore-1.0.0.jar`)*.

---

## Custom Mod Highlights (`horizoncore`)

### Material Compass *(Anti-X-Ray Ore & Building Block Finder)*
- **Craft**: 1 Compass + 4 Copper Ingots + 4 Amethyst Shards.
- **Sneak + Right-Click any block** in the world to attune to that exact vanilla or modded material (stone/deepslate ore variants pair automatically).
- **Sneak + Right-Click in air** to cycle **16 built-in presets** (all vanilla ores, Ancient Debris, Nether Quartz, Calcite, Tuff, Clay, Terracotta, Amethyst, Budding Amethyst).
- **Right-Click** to scan loaded chunks (64-block horizontal radius, configurable): animated 32-frame needle locks onto the nearest vein + action-bar distance/heading/elevation + directional guide particles.

### Sonic Riders–Style Extreme Gear Hoverboards (3 Tiers)
- **Blue Star** *(Starter)* — 100 Air, fast glide, **water-skimming**, cyan slipstream trail.
- **Amethyst Surge** *(Mid-Game)* — 150 Air, faster cruise, bigger jumps & trick bonuses, violet electric trail.
- **Hyper Nova** *(Endgame)* — 220 Air, blazing speed, **water & lava skimming + rider Fire Resistance**, solar flame trail.
- **Compressed Air Cell** — Refills **+65 Air** mid-ride (or with board in offhand).
- **Controls**: Right-click board to deploy & mount • **WASD** to ride & carve (dynamic 3D banking!) • **Ctrl + W** for **Air Boost Dash** • **Space** to **Air Jump** (land jumps cleanly to trigger **`★ EXTREME TRICK! +AIR ★`**!) • **Shift** to dismount and auto-pack the board back into your inventory.

### 61 Builder's QoL Recipes
- 2 vertical slabs → 1 full block for all vanilla wood (including 26.3 **Poplar**), stone, deepslate, tuff, brick, sandstone, prismarine, copper, quartz, purpur, and blackstone slabs.
- Renewable/easier **Calcite**, **Tuff**, **Blackstone**, **Clay Balls**, Stonecutter **Cobble → Gravel → Sand**, reversible **Quartz / Amethyst / Wool → String**, bulk **Logs → Chests / Sticks / Hopper**, and **Rotten Flesh → Leather**.

---

## Building From Source
Requires **Java 25** (for Minecraft 26.3 / NeoForge `26.3.0.119`):
```bash
cd material-compass-mod
./gradlew build
cd ..
python3 scripts/build_pack.py
```

See [`MODPACK_GUIDE.md`](./MODPACK_GUIDE.md) for the full 67-mod breakdown and [`SERVER_SETUP.md`](./SERVER_SETUP.md) for dedicated server instructions.
