# Horizon Builders (Minecraft 26.3 • NeoForge) — Client & Server Setup Guide

## 1. Installing on Client (CurseForge App)
1. Open the **CurseForge App** → **Minecraft**.
2. Click **Create Custom Profile** → **Import**.
3. Select `horizon-builders-1.14.2-mc26.3-curseforge.zip`.
4. CurseForge automatically installs **NeoForge 26.3.0.119**, downloads all **119 verified CurseForge mods & libraries** (including Greater Greatswords, Inventory Sorter, Simple Schematics, Aquaculture 2, Antarchy, World Bosses, Bosses of Mass Destruction Reforged, Mutant Monsters, Covalence [ProjectE+EX], More Gears, Immersive Armors, Armor of the Ages, Incendium, Nullscape, AE2 + AE2 Objects + AEInfinityBooster, Powah!, Occultism, Skill Trees & Cooking), and unpacks our custom **`horizoncore-1.10.1.jar`** (Conflict-Free Keybind Preset Manager & `/horizonkeys` + 4 Unique 1-Per-World Super Weapon Trials across Overworld/Nether/End + **Soulslike Boss Weapons & Lord Soul Boss Drops** + Twilight Town Mob-Proof Sanctuary Ward Spawn with Themed 8-Stall Trading Hall & Max-Level 30 Enchanting Pavilion + Searchable 17-Chapter Horizon Builders Codex with step-by-step AE2/Mekanism/Powah/ProjectE/Occultism guides + Prospector's Ore Lens + Kingdom Hearts Keyblades with Glide/Superglide & Oathkeeper+Oblivion Dual-Wield + Super Monkey Balls & Golden Banana + Material Compass + Guild Trading Hall Charter + Max-Level Enchantment Visualizer & Mastery Tome + Sonic Riders Extreme Gear Hoverboards with standing stance + 61 Builder's QoL Recipes + Mod Compat Fixes) plus pre-tuned configs (`config/horizon-keybinds.json` for conflict-free keybinds and `config/lithium.properties` for clean Lithium + Simple Schematics startup compatibility on both client and server).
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
   *(Keep ALL other mods — including `greatergreatswords-*.jar`, `inventorysorter-*.jar`, `simpleschematics-*.jar`, `antarchy-*.jar`, `antos-*.jar`, `anthology-*.jar`, `integrated_api-*.jar`, `sizeable_foliage-*.jar`, `world-bosses-*.jar`, `bosses_of_mass_destruction-*.jar`, `mutantmonsters-*.jar`, `covalence-*.jar`, `moregears-*.jar`, `immersive_armors-*.jar`, `armoroftheages-*.jar`, `yet_another_config_lib_v3-*.jar`, `Incendium_*.jar`, `Nullscape_*.jar`, `ae2objects-*.jar`, `aeinfinitybooster-*.jar`, `mezz_config-*.jar`, `fusion-*.jar`, `elytratrims-*.jar`, `guideme-*.jar`, `modonomicon-*.jar`, `geckolib-*.jar`, and `valhelsia_core-*.jar` — on BOTH client and server!)*
4. Confirm `horizoncore-1.10.1.jar` is present in the server's `mods/` folder (also included in the server kit zip). Because all **61 Builder's QoL Recipes**, **Unique Super Weapon World Trials** (`/trials` + OP `/trials reset <relic>` + global No-Grief toggle in `config/horizoncore-local.toml` under `[super_weapons]`), **Soulslike Boss Weapons & Lord Soul Drops**, **Twilight Town Spawn & Sanctuary Ward**, **Horizon Builders Codex**, **Conflict-Free Keybind Preset Manager** (`/horizonkeys`), and built-in compatibility fixes are embedded inside `horizoncore-1.10.1.jar`, every server world loads them automatically.
5. Merge settings from `server.properties.recommended` (especially `allow-flight=true` so players using **Keyblade Glide / Superglide**, **Super Monkey Balls**, **Extreme Gear Hoverboards**, **Paragliders**, or **Mekanism Jetpacks** are never kicked for flying).
6. Accept the EULA in `eula.txt` (`eula=true`) and start the server using `run.sh` (Linux/macOS) or `run.bat` (Windows).
7. **Simple Voice Chat**: Open UDP port **`24454`** on your server firewall/router (or edit `config/voicechat/voicechat-server.properties` to match your host's assigned UDP port).
8. **Teams & Chunk Claims**: Players use `/openpac-parties` (or the Xaero's World Map party/claims UI) to create teams, invite friends, ally with other teams, and protect claimed chunks!
9. **Upgrading an Existing World**: Safe to upgrade without wiping your Overworld! On existing saves (`gameTime >= 200`), Twilight Town will NOT overwrite your base automatically — operators can run `/twilighttown build` in a fresh area whenever you want to place it, and every player gets the **Horizon Builders Codex** automatically (or via `/horizoncodex`).
