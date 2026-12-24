# Horizon Builders (Minecraft 26.3 • NeoForge) — Client & Server Setup Guide

## 1. Installing on Client (CurseForge App)
1. Open the **CurseForge App** → **Minecraft**.
2. Click **Create Custom Profile** → **Import**.
3. Select `horizon-builders-1.5.0-mc26.3-curseforge.zip`.
4. CurseForge automatically installs **NeoForge 26.3.0.119**, downloads all **81 verified CurseForge mods & libraries** (including `MezzConfig` for JEI and the Farmer's Delight + Blockheads cooking suite), and unpacks our custom **`horizoncore-1.3.0.jar`** (Material Compass + Guild Trading Hall Charter + Max-Level Enchantment Visualizer & Mastery Tome + Sonic Riders Extreme Gear Hoverboards with standing stance + 61 Builder's QoL Recipes) plus pre-tuned configs.
5. Recommended RAM allocation in CurseForge profile settings: **6 GB – 8 GB** (up to 10 GB if running shaders with Iris + Chisels & Bits + Mekanism).

---

## 2. Setting Up a Multiplayer Dedicated Server

### Prerequisites
- **Java 25** (required by Minecraft 26.3 and NeoForge 26.3).
- At least **6 GB – 8 GB RAM** allocated for 2–8 players running Terralith + Tectonic + Biomes O' Plenty + Mekanism.

### Step-by-Step
1. Download the official NeoForge installer for **`26.3.0.119`** from [neoforged.net](https://neoforged.net/).
2. In your server folder, run:
   ```bash
   java -jar neoforge-26.3.0.119-installer.jar --installServer
   ```
3. Copy the `mods/` and `config/` folders from your installed CurseForge client profile into your server folder, **and remove these 7 client-only mods** from the server's `mods/` folder:
   - `sodium-*.jar`
   - `iris-*.jar`
   - `entityculling-*.jar`
   - `MouseTweaks-*.jar`
   - `xaerominimap-*.jar`
   - `xaeroworldmap-*.jar`
   - `EnchantmentDescriptions-*.jar`
   *(Keep `mezz_config-*.jar`, `fusion-*.jar`, `elytratrims-*.jar`, `stackable_elytra_trims-*.jar`, `stackable-armor-trims-*.jar`, `unified-xaero-worldmap-*.jar`, `open-parties-and-claims-*.jar`, `easy-villagers-*.jar`, `trade-cycling-*.jar`, `tradingpost-*.jar`, and `easyanvils-*.jar` on BOTH client and server!)*
4. Confirm `horizoncore-1.3.0.jar` is present in the server's `mods/` folder (also included in the server kit zip). Because all **61 Builder's QoL Recipes** are embedded inside `horizoncore-1.3.0.jar`, every server world loads them automatically.
5. Merge settings from `server.properties.recommended` (especially `allow-flight=true` so players riding **Extreme Gear Hoverboards**, **Paragliders**, or **Mekanism Jetpacks** are never kicked for flying).
6. Accept the EULA in `eula.txt` (`eula=true`) and start the server using `run.sh` (Linux/macOS) or `run.bat` (Windows).
7. **Simple Voice Chat**: Open UDP port **`24454`** on your server firewall/router (or edit `config/voicechat/voicechat-server.properties` to match your host's assigned UDP port).
8. **Teams & Chunk Claims**: Players use `/openpac-parties` (or the Xaero's World Map party/claims UI) to create teams, invite friends, ally with other teams, and protect claimed chunks!
