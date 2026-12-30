# Horizon Builders — Keybind Conflict Audit & Unique Keybind Reference

> **Modpack Version:** `v1.14.2` (`Minecraft 26.3` • `NeoForge 26.3.0.119`)  
> **Managed Automatically By:** `horizoncore-1.10.1.jar` + [`config/horizon-keybinds.json`](curseforge-pack/overrides/config/horizon-keybinds.json)

---

## How the Keybind Preset Works

- **Automatic & Non-Destructive**: On first launch (and when upgrading from `v1.14.1` or earlier), `Horizon Pack Core` applies `config/horizon-keybinds.json` **once per `presetVersion`** directly to Minecraft's registered `KeyMapping`s (and syncs Kuma-managed bindings for *Crafting Tweaks* & *Inventory Essentials*), then saves `options.txt`.
- **Never Wipes Your Settings**: Video, audio, shader, FOV, sensitivity, resource packs, and any manual keybind edits you make *after* the preset is applied are **100% preserved** (tracked in `config/horizoncore-keybind-preset-state.json`).
- **In-Game Client Commands**:
  - `/horizonkeys audit` — Scans every currently loaded `KeyMapping` and reports any active conflicts.
  - `/horizonkeys apply` — Re-applies the curated conflict-free layout on demand.
  - `/horizonkeys info` — Shows the active preset version and source file.
- **Disable Auto-Apply**: Set `autoApplyKeybindPreset = false` under `[keybinds]` in `config/horizoncore-local.toml`.

---

## 1. Before-vs-After Conflict Audit (All 120 Mods)

All **119 CurseForge mod JARs + Horizon Pack Core** were audited directly from their compiled `KeyMapping` bytecode registrations:

| Metric | Default Modpack (`v1.14.1`) | Conflict-Free Preset (`v1.14.2`) |
| :--- | :---: | :---: |
| Total mods registering keybinds | 35 mods (+ Vanilla) | 35 mods (+ Vanilla) |
| Total bound default keybinds | 185 (32 Vanilla + 153 Mod) | 137 active + 48 appropriately unbound |
| **Conflicting keybind groups** | **25 groups (112 colliding bindings)** | **0 real gameplay conflicts** |
| Broken upstream default keycodes | 1 (*Paragliders* registered `F21` / code `112`) | **0** (fixed to `Right Ctrl`) |

### Major Default Collisions Resolved

| Key | Before (Default Collisions) | After (Clean Unique Ownership) |
| :---: | :--- | :--- |
| **`V`** | **9 mods**: Simple Voice Chat, Simple Schematics, Covalence Charge, Easy Villagers Pick Up, Mekanism Head, Occultism Ender Satchel, Twilight Forest Swap Hotbar, Antarchy Inversion, Building Wands Mode | **Simple Voice Chat Menu** (`V`) |
| **`C`** | **8 mods**: Trade Cycling, Easy Villagers Cycle Trades *(duplicate)*, Sophisticated Backpacks Block Interaction, Covalence Extra Function, Twilight Forest Display Maps, Building Wands Clear, Chisels & Bits F3+C, Vanilla Creative Save Hotbar | **Trade Cycling: Cycle Trades** (`C`) |
| **`G`** | **8 mods**: Simple Schematics Tool, Curios, Open Parties Party Screen, GuideME, Covalence Guide, Covalence Mode, Mekanism Chest Mode, Building Wands Pin | **Covalence: Change Mode** (`G` *In-Game*) + **GuideME** (`G` *GUI*) |
| **`K`** | **7 mods**: Pufferfish's Skills, Covalence Transmutation Tablet, Iris Toggle Shaders, Expanded Enchantments Settings, Crafting Tweaks Compress Stack, Antarchy Command Ants, Building Wands Fill Circle | **Pufferfish's Skills: Open Skill Tree** (`K`) |
| **`N`** | **7 mods**: Mekanism Item Mode, AntOS, Simple Voice Chat Disable, Rechiseled Chisel, Occultism Storage Accessor, Antarchy Ant Wave, Building Wands Cycle Palette | **Xaero's Minimap: New Waypoint** (`N`) |
| **`R`** | **7 mods**: JEI Show Recipe, Chisels & Bits Tool Menu, Covalence Fire Projectile, Iris Reload Shaders, Antarchy Mount Flight, Antarchy Portal Gun Reset *(self-conflict!)*, Building Wands Rotate | **Covalence: Fire Projectile** (`R` *In-Game*) + **JEI: Show Recipe** (`R` *GUI*) |
| **`B`** | **6 mods**: Sophisticated Backpacks, Xaero's Minimap New Waypoint, Mekanism Feet Mode, Occultism Satchel, Antarchy Kneel, Building Wands Blueprint | **Sophisticated Backpacks: Open Backpack** (`B`) |
| **`H`** | **5 mods**: Covalence Hub, Mekanism HUD, Simple Voice Chat Hide Icons, Antarchy Royal Mount Beam, Building Wands Action | **Covalence: Open Hub** (`H`) |
| **`Z`** | **5 mods**: Xaero's Minimap Enlarge, Effortless Building Undo, Chisels & Bits Zoom, Twilight Forest Zoom, Building Wands Inc Sel Block | **Xaero's Minimap: Enlarge Minimap** (`Z`) |
| **`Middle Click`** | **5 mods**: Vanilla Pick Block (*In-Game*), Antarchy Portal Gun Zoom (*In-Game*), Inventory Sorter (*GUI*), Inventory Essentials Sort (*GUI duplicate*), Sophisticated Core Sort (*GUI*) | **Vanilla Pick Block** (*In-Game*) + **Inventory Sorter** (*GUI*) + **Sophisticated Core** (`Alt+Middle-Click` *GUI*) |
| **`U`** | **4 mods**: JEI Show Uses, Xaero's Minimap Waypoints, Mekanism Additions Voice, Building Wands Undo | **Sophisticated Backpacks: Block Interaction** (`U` *In-Game*) + **JEI: Show Uses** (`U` *GUI*) |
| **`M` / `J` / `X` / `Y` / `]`** | **3 mods each** | **Xaero World Map** (`M`), **Xaero Waypoints** (`J`), **Covalence Boots** (`X`), **Xaero Minimap Settings** (`Y`), **Sophisticated Core Transfer Inv** (`]` *GUI*) |
| **`[` / `I` / `P` / `Up` / `Down` / `Left Alt` / `Num+`** | **2 mods each** | Each assigned to a single unique owner (and `Left Alt` cleared completely so Alt-modifiers never pop up Effortless Building's radial menu!) |

---

## 2. Complete Unique Keybind Reference

### Maps, Waypoints & Parties
| Key | Mod | Action |
| :---: | :--- | :--- |
| **`M`** | Xaero's World Map | Open World Map |
| **`Numpad Enter`** | Xaero's World Map | Open World Map Settings |
| **`Right Shift`** | Xaero's World Map | Quick Manual Confirmation |
| **`N`** | Xaero's Minimap | New Waypoint |
| **`J`** | Xaero's Minimap | Open Waypoint Screen |
| **`Z`** | Xaero's Minimap | Enlarge Minimap |
| **`Y`** | Xaero's Minimap | Minimap Settings |
| **`Numpad +`** | Xaero's Minimap | Quick Waypoint |
| **`'`** *(Apostrophe)* | Open Parties & Claims | Open Parties and Claims Menu |
| **`;`** *(Semicolon)* | Open Parties & Claims | Open Party Screen |

### Backpacks, Inventory, Trading & Voice
| Key | Mod | Action |
| :---: | :--- | :--- |
| **`B`** | Sophisticated Backpacks | Open Equipped Backpack |
| **`U`** *(In-Game)* | Sophisticated Backpacks | Backpack Block Interaction |
| **`0`** | Curios API | Open/Close Curios Inventory |
| **`C`** | Trade Cycling | Cycle Villager Trades |
| **`Numpad .`** | Easy Villagers | Pick Up Villager |
| **`V`** | Simple Voice Chat | Voice Chat Menu |
| **`F6`** | Simple Voice Chat | Mute Microphone |
| **`F7`** | Simple Voice Chat | Disable Voice Chat |
| **`F10`** | Simple Voice Chat | Hide Voice Chat Icons |

### Building & Schematics
| Key | Mod | Action |
| :---: | :--- | :--- |
| **`Home`** | Simple Schematics | Schematics Browser / Settings |
| **`End`** | Simple Schematics | Cycle Preview Tool (Move/Rotate/Mirror) |
| **`Up` / `Down`** | Simple Schematics | Preview Tool Step + / - |
| **`Left` / `Right`** | Simple Schematics | Previous / Next Inspection Issue |
| **`` ` ``** *(Grave Accent)* | Effortless Building | Open Radial Menu (hold) |
| **`Insert`** | Effortless Building | Open Modifier Settings |
| **`-`** *(Minus)* | Effortless Building | Undo |
| **`Delete`** | Effortless Building | Redo |
| **`,`** *(Comma)* | Building Wands | Open Wand Menu *(all wand settings in 1 GUI!)* |
| **`.`** *(Period)* | Building Wands | Cycle Wand Mode |
| **`Numpad *`** | Building Wands | Wand Rotate |
| **`Numpad -`** | Building Wands | Wand Undo |
| **`Numpad 9`** | Chisels & Bits | Open Tool Menu *(when holding C&B tool)* |
| **`Numpad /`** | Rechiseled | Open Chisel |

### Tech, Magic, Progression & Utilities
| Key | Mod | Action |
| :---: | :--- | :--- |
| **`H`** | Covalence | Open Covalence Hub |
| **`O`** *(In-Game)* | Covalence (ProjectE) | Open Transmutation Tablet |
| **`G`** *(In-Game)* | Covalence (ProjectE) | Change Mode |
| **`R`** *(In-Game)* | Covalence (ProjectE) | Fire Projectile |
| **`X`** *(In-Game)* | Covalence (ProjectE) | Gem Boots Effects |
| **`Backspace`** *(In-Game)* | Covalence (ProjectE) | Gem Helmet Effects |
| **`Page Up`** *(In-Game)* | Covalence (ProjectE) | Charge Tool |
| **`Page Down`** *(In-Game)* | Covalence (ProjectE) | Extra Function |
| **`\`** *(Backslash)* | Mekanism | Module Tweaker *(all MekaSuit/Meka-Tool modules)* |
| **`=`** *(In-Game)* | Mekanism | Item Mode Switch |
| **`Numpad 6`** | Mekanism | Chest / Jetpack Mode Switch |
| **`Numpad 7`** | Mekanism | Feet / Free Runners Mode Switch |
| **`Numpad 8`** | Mekanism | Show MekaSuit HUD |
| **`K`** | Pufferfish's Skills | Open Skill Tree |
| **`F12`** | AntOS (Antarchy) | Open AntOS Computer / Quests & Guidebook |
| **`Scroll Lock`** | Occultism | Open Satchel |
| **`I`** | Iris Shaders | Shaderpack Selection Screen |
| **`F8`** | Iris Shaders | Toggle Shaders |
| **`F9`** | Iris Shaders | Reload Shaders |
| **`Pause`** | Expanded Enchantments | Toggle Magnetic |
| **`Right Ctrl`** | Paragliders | Paraglider Stamina Wheel Settings *(fixes broken default `F21`)* |
| **`Numpad 0`–`5`** | Jade | Config (`0`), Overlay (`1`), Fluid (`2`), Recipes (`3`), Uses (`4`), Narrate (`5`) |

### GUI-Only Keybinds (Zero Conflict With In-Game Keys)
| Key | Mod | Action |
| :---: | :--- | :--- |
| **`R` / `U` / `A`** | JEI | Show Recipe / Show Uses / Bookmark Ingredient |
| **`Ctrl+F` / `Ctrl+O`** | JEI | Focus Search / Toggle JEI Overlay |
| **`Backspace` / `PgUp` / `PgDn`** | JEI | Previous Recipe / Page Up / Page Down |
| **`G`** | GuideME | Open AE2 / Powah Guide for Hovered Item |
| **`Alt+G`** | Covalence | Look Up Hovered Item in Covalence Guide |
| **`W`** | AntOS | Look Up Hovered Item in AntOS Archive |
| **`Middle-Click`** | Inventory Sorter | Sort Inventory / Chest / Container |
| **`Alt+Middle-Click`** | Sophisticated Core | Sort Sophisticated Backpack / Storage *(also has GUI button)* |
| **`[` / `]`** | Sophisticated Core | Transfer to Storage / Transfer to Inventory |
| **`=` / `Ctrl+=` / `Shift+=`** | Crafting Tweaks | Compress Stack / Compress One / Compress All |
| **`Tab` / `Ctrl+Tab`** | Crafting Tweaks | Refill Last Stack / Refill Last |
| **`Shift+N`** | Mekanism | Show Item Description in Tooltips |

### Intentionally Shared Hold-Modifiers
These bindings are **intentionally designed** to share Vanilla **Sneak (`Left Shift`)** and **Sprint (`Left Ctrl`)**:
- **`Left Shift` (Hold)**: Vanilla Sneak · Carry On (`Carry` empty-handed) · Jade (`Show Details`) · AE2 (`Mouse-Wheel Modifier`) · Mekanism (`Show Details` in GUI) · JEI (`Pause Recipe Cycling` in GUI) · Inventory Essentials (`Transfer on Hover` in GUI) · Antarchy (`Brutalfly Elytra Flap`) · Ore Vein Miner & FallingTree.
- **`Left Ctrl` (Hold)**: Vanilla Sprint · Mekanism (`Boost`) · AE2 (`Place Parts on Opposite Side`) · Antarchy (`Mount Special / Charge`) · Horizon Pack Core (`Hoverboard Air Boost` & `Monkey Ball Spin Dash`).

---

## 3. Appropriately Unbound Keys

The following keys are unbound by default in the preset to eliminate clutter and conflicts (any can be rebound in **Options → Controls** anytime):

- **Vanilla Creative-Only (2)**: `Save Hotbar Activator` (`C`), `Load Hotbar Activator` (`X`).
- **Exact Duplicates / Redundant (3)**: `Easy Villagers: Cycle Trades` *(use Trade Cycling `C`)*, `Inventory Essentials: Sort Inventory` *(use Inventory Sorter Middle-Click)*, `Mekanism Additions: Walkie-Talkie Voice` *(use Simple Voice Chat)*.
- **Debug-Only (1)**: `Chisels & Bits: Reset Client Caches`.
- **GUI-Menu Accessible Sub-Toggles (22)**:
  - **Building Wands (17)**: All micro-toggles (`Orientation`, `Invert`, `Fill Circle`, `Palette Menu/Mode/Cycle`, `Action`, `Blueprint`, `Clear`, `Pin`, `M+/M-/N+/N-`, `Stair/Slab`, `Diagonal Spread`, `Inc Selection`) are 1-click buttons inside **Wand Menu (`,`)**.
  - **Mekanism (2)**: `Head Mode` & `Legs Mode` are inside **Module Tweaker (`\`)** *(while `Chest Mode` for Jetpacks & `Feet Mode` for Free Runners remain directly bound on `Numpad 6`/`7`)*.
  - **Sophisticated Backpacks (2)**: `Toggle Upgrade 1/2` *(Slots 3–5 were already unbound; all upgrades toggle inside the `B` Backpack UI)*.
  - **Expanded Enchantments (1)**: `Open Settings` *(accessible via Mods → Config)*.
- **Late-Game / Item-Specific Niche Abilities (20)**:
  - **Antarchy (9)**: Late-game mount, Royal/Radi-ant armor, and Portal Gun keys *(bind when crafted/tamed; `Open AntOS` stays bound to `F12`)*.
  - **Chisels & Bits (4)**: `Monocle Zoom`, `Measuring Tape Reset`, `Undo`, `Redo` *(Tool Menu stays bound to `Numpad 9`)*.
  - **The Twilight Forest (3)**: Traveller's Gear `Zoom`, `Swap Hotbar`, `Display Map Cycle`.
  - **Occultism & Modonomicon (3)**: `Ender Satchel`, `Storage Accessor` *(both right-clickable in hotbar; primary Satchel stays bound to `Scroll Lock`)*, `Open Associated Book Page`.
