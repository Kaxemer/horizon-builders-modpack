# Mekanism 26.3 — Complete Chemical Reactions & Processing Guide

> **In-Game Access:** This entire chemical reaction reference is also built right into your searchable **Horizon Builders Codex** (`★ Mekanism Chem` chapter — Right-Click your Codex or run `/horizoncodex`, and search any chemical name like `sulfuric`, `fissile`, `ethylene`, `hdpe`, `polonium`, `tritium`, or `brine`).

---

## 0. Pipe, Tube & Machine Mode Cheatsheet

Before wiring any chemical line, remember which Mekanism cable carries what (Shift + Right-Click pipe ends with a **Configurator** to cycle `Normal` / `Pull` / `Push` / `None`):

| Conduit | Carries |
| :--- | :--- |
| **Pressurized Tubes** | All **Chemicals**: Gases, Slurries, Infuse Types, Pigments & Radioactive Waste |
| **Mechanical Pipes** | All **Fluids**: Water, Brine, Heavy Water, Steam (fluid), Liquid Lithium, Liquid Ethylene, Liquid Sodium |
| **Universal Cables** | **Forge Energy (FE)** power |
| **Logistical Transporters** | **Items** |
| **Thermodynamic Conductors** | **Heat** (for Thermal Evaporation Plants & Resistive Heaters) |

> **Golden Rule #1 — Electrolytic Separator:** Always set the side tank you aren't consuming to **`Dump Excess`** (NOT `Dump`). If either output tank fills to 100%, the entire separator stalls!
>
> **Golden Rule #2 — Rotary Condensentrator:**
> - **`Decondensentrating`** = **Fluid → Gas** *(e.g. Water → Water Vapor, Liquid Lithium → Lithium Gas)*
> - **`Condensentrating`** = **Gas → Fluid** *(e.g. Ethylene Gas → Liquid Ethylene, Sodium Gas → Liquid Sodium)*
>
> **Golden Rule #3 — Enrich Infuser Fuel First:** Run Coal, Redstone, Diamond, Refined Obsidian, Tin, and Gold through an **Enrichment Chamber** first — Enriched items produce **80 mB** inside a Metallurgic Infuser instead of **10 mB** (**8× cheaper!**).

---

## 1. Fundamental Splits & Metallurgic Infusions

### Electrolytic Separator Splits
| Input Fluid | Output A (Left) | Output B (Right) |
| :--- | :--- | :--- |
| **Water** (`2 mB`) | **Hydrogen (`H₂`)** (`2 mB`) | **Oxygen (`O₂`)** (`1 mB`) |
| **Brine** (`10 mB`) | **Sodium (`Na`)** (`1 mB`) | **Chlorine (`Cl`)** (`1 mB`) |
| **Heavy Water** (`2 mB`) | **Deuterium** (`2 mB`) | **Oxygen (`O₂`)** (`1 mB`) |

### Metallurgic Infuser Core Alloys
| Base Item | Infuse Chemical (Enriched = 80 mB) | Result |
| :--- | :--- | :--- |
| Iron Ingot | `10 mB` Redstone | **Infused Alloy** |
| Osmium Ingot | `20 mB` Redstone | **Basic Control Circuit** |
| Iron Ingot | `10 mB` Carbon → `10 mB` Carbon again | **Enriched Iron** → **Steel Dust** *(smelt → Steel)* |
| Infused Alloy | `20 mB` Diamond | **Reinforced Alloy** |
| Reinforced Alloy | `40 mB` Refined Obsidian | **Atomic Alloy** |
| 3× Copper Ingot | `10 mB` Tin | **4× Bronze Ingot** |

---

## 2. Hydrogen Chloride (`HCl`) & 4× Ore Processing

```text
[Water] ──► Thermal Evaporation Plant #1 ──► [Brine]
                                                │
                                     Electrolytic Separator
                                        ┌───────┴───────┐
                                        ▼               ▼
                                 [Sodium (Na)]   [Chlorine (Cl)]
                                                        │
[Water] ──► Electrolytic Separator ──► [Hydrogen (H2)]  │
                                            │           │
                                            └──► Chemical Infuser ◄──┘
                                                       │
                                                       ▼
                                           [Hydrogen Chloride (HCl)]
```

| Step | Machine | Inputs | Outputs |
| :--- | :--- | :--- | :--- |
| 1 | **Thermal Evaporation Plant** *(4×4 base, up to 18 tall, heated by Solar Panels or Resistive Heater)* | `Water` | `Brine` |
| 2 | **Electrolytic Separator** | `10 mB Brine` | `1 mB Sodium` + `1 mB Chlorine` |
| 3 | **Electrolytic Separator** | `2 mB Water` | `2 mB Hydrogen` + `1 mB Oxygen` |
| 4 | **Chemical Infuser** | `1 mB Hydrogen` + `1 mB Chlorine` | `1 mB Hydrogen Chloride (HCl)` |

### 4× Ore Processing Pipeline *(3 Raw Ore → 8 Ingots)*
1. **Chemical Injection Chamber**: `3 Raw Ore` + `HCl` → **8 Shards**
2. **Purification Chamber**: `8 Shards` + `Oxygen` → **8 Clumps**
3. **Crusher**: `8 Clumps` → **8 Dirty Dust**
4. **Enrichment Chamber**: `8 Dirty Dust` → **8 Dust**
5. **Energized Smelter**: `8 Dust` → **8 Ingots**

---

## 3. Sulfuric Acid (`H₂SO₄`) & 5× Ore Slurry Processing

```text
[Sulfur Dust] ──► Chemical Oxidizer ──► [Sulfur Dioxide (SO2)]
                                               │
            [Oxygen (O2)] ─────────────► Chemical Infuser
                                               │
                                               ▼
                                      [Sulfur Trioxide (SO3)]
                                               │
[Water] ──► Rotary Condensentrator ────► Chemical Infuser
            (DECONDENSENTRATING)               │
            ──► [Water Vapor]                  ▼
                                      [Sulfuric Acid (H2SO4)]
```

**Easy Sulfur Dust Sources:**
- **Crusher**: `1 Gunpowder` → `1 Sulfur Dust` *(or `Flint` + `Gunpowder`)*
- **Pressurized Reaction Chamber (PRC)**: `1 Coal / Charcoal` + `100 mB Water` + `100 mB Oxygen` → **`1 Sulfur Dust`** + `100 mB Hydrogen` *(infinite renewable Sulfur from charcoal!)*

| Step | Machine | Inputs | Outputs |
| :--- | :--- | :--- | :--- |
| 1 | **Chemical Oxidizer** | `1 Sulfur Dust` | `100 mB Sulfur Dioxide (SO₂)` |
| 2 | **Chemical Infuser** | `2 mB SO₂` + `1 mB Oxygen` | `2 mB Sulfur Trioxide (SO₃)` |
| 3 | **Rotary Condensentrator** *(Decondensentrating)* | `1 mB Water` *(fluid)* | `1 mB Water Vapor` *(gas)* |
| 4 | **Chemical Infuser** | `1 mB SO₃` + `1 mB Water Vapor` | `1 mB Sulfuric Acid (H₂SO₄)` |

### 5× Ore Processing Pipeline *(3 Raw Ore → 10 Ingots | 1 Ore Block → 5 Ingots)*
1. **Chemical Dissolution Chamber**: `3 Raw Ore` + `200 mB Sulfuric Acid` → **2,000 mB Dirty Slurry**
2. **Chemical Washer**: `2,000 mB Dirty Slurry` + `Water` → **2,000 mB Clean Slurry**
3. **Chemical Crystallizer**: `2,000 mB Clean Slurry` → **10 Crystals**
4. Feed **10 Crystals** straight into the **4× Chain** (`Injection [+HCl]` → `Purification [+O₂]` → `Crusher` → `Enrichment` → `Smelter`) → **10 Ingots**!

---

## 4. Bio-Fuel, Ethylene Power & HDPE Plastic

```text
[Crops / Melons / Saplings] ──► Crusher ──► [Bio Fuel]
                                               │
[Water] + [Hydrogen] ──────────────────► PRC #1 (Pressurized Reaction Chamber)
                                          ┌────┴────┐
                                          ▼         ▼
                                    [Substrate]  [Ethylene Gas] ──► Gas-Burning Generator (FE!)
                                          │         │
                                          │    Rotary Condensentrator (CONDENSENTRATING)
                                          │         ▼
                                          │   [Liquid Ethylene]
                                          │         │
                                          └──► PRC #2 ◄──┘ (+ Oxygen)
                                                │
                                                ▼
                                          [HDPE Pellet] ──► Enrichment Chamber (3x) ──► [HDPE Sheet]
```

| Step | Machine | Inputs | Outputs |
| :--- | :--- | :--- | :--- |
| 1 | **Crusher** | Melon Slices (`4`), Potatoes (`4`), Apples (`5`), Wheat (`5`), Saplings (`2`) | **Bio Fuel** |
| 2 | **Pressurized Reaction Chamber #1** | `2 Bio Fuel` + `10 mB Water` + `100 mB Hydrogen` | **`1 Substrate`** + **`100 mB Ethylene Gas`** |
| 3a *(Power)* | **Gas-Burning Generator** | `Ethylene Gas` | Massive steady **FE**! |
| 3b *(Plastic)* | **Rotary Condensentrator** *(Condensentrating)* | `Ethylene Gas` | **Liquid Ethylene** |
| 4 | **Pressurized Reaction Chamber #2** | `1 Substrate` + `50 mB Liquid Ethylene` + `10 mB Oxygen` | **1 HDPE Pellet** |
| 5 | **Enrichment Chamber** | `3 HDPE Pellets` | **1 HDPE Sheet** |

---

## 5. Fissile Fuel Chain (`UF₆` → Fission Reactor)

```text
[Uranium] ──► Enrichment Chamber ──► [Yellow Cake] ──► Chemical Oxidizer ──► [Uranium Oxide (UO2)]
                                                                                     │
[Fluorite] + [Sulfuric Acid] ──► Chemical Dissolution Chamber ──► [Hydrofluoric Acid (HF)]
                                                                                     │
                                                                    Chemical Infuser ◄┘
                                                                          │
                                                                          ▼
                                                            [Uranium Hexafluoride (UF6)]
                                                                          │
                                                                 Isotopic Centrifuge
                                                                          │
                                                                          ▼
                                                                   [Fissile Fuel]
```

| Step | Machine | Inputs | Outputs |
| :--- | :--- | :--- | :--- |
| 1 | **Enrichment Chamber** | `2 Uranium Ingots` *(or 1 Raw Uranium / Uranium Dust)* | `1 Yellow Cake Uranium` *(or 2 from 1 Raw/Ore)* |
| 2 | **Chemical Oxidizer** | `1 Yellow Cake Uranium` | `250 mB Uranium Oxide (UO₂)` |
| 3 | **Chemical Dissolution Chamber** | `1 Fluorite` + `200 mB Sulfuric Acid` | `200 mB Hydrofluoric Acid (HF)` |
| 4 | **Chemical Infuser** | `1 mB Uranium Oxide` + `1 mB Hydrofluoric Acid` | `2 mB Uranium Hexafluoride (UF₆)` |
| 5 | **Isotopic Centrifuge** | `1 mB Uranium Hexafluoride (UF₆)` | **`1 mB Fissile Fuel`** |

> **Fission Safety Tip:** Always fill the Fission Reactor's coolant buffer completely with **Water** (via Electric Pumps / Cooking for Blockheads Sink) or **Liquid Sodium** *before* clicking **Activate**, and keep Burn Rate low (`1–4 mB/t`) until your Turbine & Steam loop are confirmed stable!

---

## 6. Nuclear Waste → Polonium, Plutonium & Antimatter (SPS)

> **RADIATION WARNING:** Never break a Pressurized Tube, machine, or **Radioactive Waste Barrel** containing Nuclear Waste, Polonium, Plutonium, or Spent Nuclear Waste — it leaks radiation across chunks! Pipe Spent Nuclear Waste into Radioactive Waste Barrels and let it decay safely.

| Target | Machine | Inputs | Outputs |
| :--- | :--- | :--- | :--- |
| **Polonium Gas** | **Solar Neutron Activator** *(needs open sky, Overworld/End)* | `10 mB Nuclear Waste` | `1 mB Polonium` |
| **Plutonium Gas** | **Isotopic Centrifuge** | `10 mB Nuclear Waste` | `1 mB Plutonium` |
| **Polonium Pellet** *(MekaSuit!)* | **Pressurized Reaction Chamber** | `1 Fluorite Dust` + `1,000 mB Water` + `1,000 mB Polonium` | **`1 Polonium Pellet`** + `1,000 mB Spent Nuclear Waste` |
| **Plutonium Pellet** | **Pressurized Reaction Chamber** | `1 Fluorite Dust` + `1,000 mB Water` + `1,000 mB Plutonium` | **`1 Plutonium Pellet`** + `1,000 mB Spent Nuclear Waste` |
| **Reprocessed Fissile Fuel** | **Pressurized Reaction Chamber** | `1 Plutonium Pellet` + `200 mB Sulfuric Acid` *(via Chemical Oxidizer/PRC)* | Recycles Plutonium back into Fissile Fuel! |
| **Antimatter Gas** | **Supercritical Phase Shifter (SPS)** | `1,000 mB Polonium` + `400 MFE` | `1 mB Antimatter` |
| **Antimatter Pellet** | **Chemical Crystallizer** | `1,000 mB Antimatter` | **`1 Antimatter Pellet`** *(for Antiprotonic Nucleosynthesizer)* |

---

## 7. Fusion Reactor Fuel (Deuterium, Tritium & D-T Fuel)

Clean, infinite endgame power with **zero radioactive waste**!

```text
[Water Source] ──► Electric Pump (+ Filter Upgrade) ──► [Heavy Water] ──► Electrolytic Separator ──► [Deuterium]
                                                                                                         │
[Brine] ──► Thermal Evap Plant #2 ──► [Liquid Lithium] ──► Rotary Condensentrator (Decond.)              │
                                                                 │                                       │
                                                           [Lithium Gas]                                 │
                                                                 │                                       │
                                                      Solar Neutron Activator                            │
                                                                 ▼                                       │
                                                             [Tritium] ──────────► Chemical Infuser ◄────┘
                                                                                          │
                                                                                          ▼
                                                                                      [D-T Fuel]
```

| Step | Machine | Inputs | Outputs |
| :--- | :--- | :--- | :--- |
| 1 *(Deuterium)* | **Electric Pump** *(with **Filter Upgrade**)* over Water | Infinite Water Source | `Heavy Water` |
| 2 *(Deuterium)* | **Electrolytic Separator** | `2 mB Heavy Water` | **`2 mB Deuterium`** + `1 mB Oxygen` |
| 3 *(Tritium)* | **Thermal Evaporation Plant #2** | `Brine` | `Liquid Lithium` |
| 4 *(Tritium)* | **Rotary Condensentrator** *(Decondensentrating)* | `Liquid Lithium` | `Lithium Gas` |
| 5 *(Tritium)* | **Solar Neutron Activator** *(sunlight!)* | `1 mB Lithium Gas` | **`1 mB Tritium`** |
| 6 *(Ignition)* | **Chemical Infuser** | `1 mB Deuterium` + `1 mB Tritium` | **`2 mB D-T Fuel`** |

**How to Ignite the Fusion Reactor:**
1. Fill a **Hohlraum** with `1,000 mB D-T Fuel` (in a Chemical Infuser or Chemical Tank) and place it inside the **Fusion Reactor Controller**.
2. Charge a **Laser Amplifier** to **400+ MFE** aimed directly at the reactor's **Laser Focus Matrix** (set redstone detection to `High` so it holds the charge until you pull a lever).
3. Pipe **Deuterium** and **Tritium** continuously into separate Fusion Reactor Ports (or inject **D-T Fuel** directly for maximum power!).
4. Flip the lever to fire the laser → **Ignition!**

---

## 8. Closed-Loop Sodium Fission Cooling *(High Burn Rates)*

For running a Fission Reactor at high burn rates safely:
1. **Electrolytic Separator** (`Brine`) → `Sodium Gas`
2. **Rotary Condensentrator** (*Condensentrating*) → `Liquid Sodium`
3. Pipe `Liquid Sodium` into the **Fission Reactor Coolant Input Port** → outputs **`Superheated Sodium`**
4. Pipe `Superheated Sodium` + `Water` into a **Thermoelectric Boiler** → outputs **`Steam`** (send to Industrial Turbine!) + **`Cooled Sodium`** (loop straight back into the Fission Reactor Coolant Input Port!)
