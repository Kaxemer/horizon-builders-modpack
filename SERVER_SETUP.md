# Horizon Builders (Minecraft 26.3 • NeoForge) — Client & Server Setup Guide

## 1. Installing on Client (CurseForge App)
1. Open the **CurseForge App** → **Minecraft**.
2. Click **Create Custom Profile** → **Import**.
3. Select `horizon-builders-1.16.4-mc26.3-curseforge.zip`.
4. CurseForge automatically installs **NeoForge 26.3.0.119**, downloads all **120 verified CurseForge mods & libraries** (including **Lootr**, Greater Greatswords, Inventory Sorter, Simple Schematics, Aquaculture 2, Antarchy, World Bosses, Bosses of Mass Destruction Reforged, Mutant Monsters, Covalence [ProjectE+EX], More Gears, Immersive Armors, Armor of the Ages, Incendium, Nullscape, AE2 + AE2 Objects + AEInfinityBooster, Powah!, Occultism, Skill Trees & Cooking), and unpacks our custom **`horizoncore-1.12.4.jar`** (**Indestructible & 360° Terraformed** Expanded **69×69 Twilight Town** Safe-Zone City with **Pre-Placed Tram Common Waystone**, **4-Pen Live Animal Farm**, **Mature Crop & Berry Garden**, **Full 12-Stall Populated Trading Hall**, 6-Bed Inn, Warehouse & Max-Level 30 Enchanting Pavilion + **Golden Animal Lasso & Shepherd's Pasture Horn** + **Full 8-Stall Guild Trading Hall Charter** + **Guaranteed Master Cleric Bottles o' Enchanting** + **Gaia's Terraformer Staff** with 5 brush modes & 10-step `/terraundo` + Searchable **18-Chapter Horizon Builders Codex** including the **Mekanism Chemical Reactions Guide** + Conflict-Free Keybind Preset Manager & `/horizonkeys` + 4 Unique 1-Per-World Super Weapon Trials + **Soulslike Boss Weapons & Lord Soul Boss Drops** + Prospector's Ore Lens + Kingdom Hearts Keyblades with Glide/Superglide & Dual-Wield + Super Monkey Balls + Material Compass + Max-Level Enchantment Visualizer & Mastery Tome + Sonic Riders Extreme Gear Hoverboards + 61 Builder's QoL Recipes + Mod Compat Fixes) plus pre-tuned configs (`config/horizon-keybinds.json` and `config/lithium.properties`).
5. Recommended RAM allocation in CurseForge profile settings: **8–10 GB** (up to 12 GB if running shaders with Iris + Antarchy + Chisels & Bits + Mekanism + Twilight Forest + AE2).

---

## 2. Setting Up a Multiplayer Dedicated Server

### Prerequisites
- **Java 25** (required by Minecraft 26.3 and NeoForge 26.3).
- At least **8–10 GB RAM** allocated for 2–8 players running Terralith + Incendium + Nullscape + Tectonic + Biomes O' Plenty + Antarchy + Twilight Forest + World Bosses + Mekanism + AE2.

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
   *(Keep ALL other mods — including `lootr-*.jar`, `greatergreatswords-*.jar`, `inventorysorter-*.jar`, `simpleschematics-*.jar`, `antarchy-*.jar`, `antos-*.jar`, `anthology-*.jar`, `integrated_api-*.jar`, `sizeable_foliage-*.jar`, `world-bosses-*.jar`, `bosses_of_mass_destruction-*.jar`, `mutantmonsters-*.jar`, `covalence-*.jar`, `moregears-*.jar`, `immersive_armors-*.jar`, `armoroftheages-*.jar`, `yet_another_config_lib_v3-*.jar`, `Incendium_*.jar`, `Nullscape_*.jar`, `ae2objects-*.jar`, `aeinfinitybooster-*.jar`, `mezz_config-*.jar`, `fusion-*.jar`, `elytratrims-*.jar`, `guideme-*.jar`, `modonomicon-*.jar`, `geckolib-*.jar`, and `valhelsia_core-*.jar` — on BOTH client and server!)*
4. Confirm `horizoncore-1.12.4.jar` is present in the server's `mods/` folder (also included in the server kit zip). Because all **61 Builder's QoL Recipes**, **Indestructible & 360° Terraformed Expanded 69×69 Twilight Town (Pre-Placed Waystone, Animals, Crops & Full 12-Stall Trading Hall)**, **Golden Animal Lasso & Shepherd's Pasture Horn**, **Guaranteed Master Cleric Bottles o' Enchanting**, **Gaia's Terraformer Staff & `/terraundo`**, **Unique Super Weapon World Trials** (`/trials`), **Soulslike Boss Weapons & Lord Soul Drops**, **Horizon Builders Codex (with Mekanism Chemistry Guide)**, **Conflict-Free Keybind Preset Manager** (`/horizonkeys`), and built-in compatibility fixes are embedded inside `horizoncore-1.12.4.jar`, every server world loads them automatically.
5. Merge settings from `server.properties.recommended` (especially `allow-flight=true` so players using **Keyblade Glide / Superglide**, **Super Monkey Balls**, **Extreme Gear Hoverboards**, **Paragliders**, or **Mekanism Jetpacks** are never kicked for flying).
6. Accept the EULA in `eula.txt` (`eula=true`) and start the server using `run.sh` (Linux/macOS) or `run.bat` (Windows).
7. **Simple Voice Chat**: Open UDP port **`24454`** on your server firewall/router (or edit `config/voicechat/voicechat-server.properties` to match your host's assigned UDP port).
8. **Teams & Chunk Claims**: Players use `/openpac-parties` (or the Xaero's World Map party/claims UI) to create teams, invite friends, ally with other teams, and protect claimed chunks!
9. **Upgrading an Existing World**: Safe to upgrade without wiping your Overworld! On existing saves (`gameTime >= 200`), Twilight Town will NOT overwrite your base automatically — operators can run `/twilighttown build` in a fresh area whenever you want to place it, and every player gets the **Horizon Builders Codex** automatically (or via `/horizoncodex`).
