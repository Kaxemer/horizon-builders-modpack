package com.horizonbuilders.horizoncore;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class HorizonConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // --- Material Compass ---
    public static final ModConfigSpec.IntValue COMPASS_SCAN_RADIUS;
    public static final ModConfigSpec.IntValue COMPASS_VERTICAL_RANGE;
    public static final ModConfigSpec.IntValue COMPASS_COOLDOWN_TICKS;
    public static final ModConfigSpec.BooleanValue COMPASS_MATCH_ORE_FAMILIES;

    // --- Prospector's Ore Lens ---
    public static final ModConfigSpec.IntValue ORE_LENS_SCAN_RADIUS;
    public static final ModConfigSpec.IntValue ORE_LENS_MAX_HIGHLIGHTS;
    public static final ModConfigSpec.IntValue ORE_LENS_DURATION_SECONDS;
    public static final ModConfigSpec.IntValue ORE_LENS_COOLDOWN_TICKS;

    // --- Extreme Gear Hoverboards ---
    public static final ModConfigSpec.DoubleValue HOVERBOARD_SPEED_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue HOVERBOARD_AIR_DRAIN_MULTIPLIER;
    public static final ModConfigSpec.BooleanValue HOVERBOARD_ALLOW_LAVA_SKIM;
    public static final ModConfigSpec.BooleanValue HOVERBOARD_AUTO_RETURN_ON_DISMOUNT;

    // --- Super Monkey Balls ---
    public static final ModConfigSpec.DoubleValue MONKEY_BALL_SPEED_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue MONKEY_BALL_BOUNCINESS;
    public static final ModConfigSpec.BooleanValue MONKEY_BALL_MOB_BOWLING;
    public static final ModConfigSpec.BooleanValue MONKEY_BALL_AUTO_RETURN_ON_DISMOUNT;

    // --- Twilight Town Spawn & Horizon Codex ---
    public static final ModConfigSpec.BooleanValue TWILIGHT_TOWN_ENABLED;
    public static final ModConfigSpec.BooleanValue GIVE_CODEX_ON_JOIN;
    public static final ModConfigSpec.BooleanValue TWILIGHT_TOWN_SANCTUARY_WARD;
    public static final ModConfigSpec.BooleanValue TWILIGHT_TOWN_INDESTRUCTIBLE;
    public static final ModConfigSpec.IntValue TWILIGHT_TOWN_WARD_PADDING;

    // --- Endgame Super Weapons ---
    public static final ModConfigSpec.BooleanValue SUPER_WEAPONS_ALLOW_BLOCK_DESTRUCTION;
    public static final ModConfigSpec.DoubleValue SUPER_WEAPONS_COOLDOWN_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SUPER_WEAPONS_DAMAGE_MULTIPLIER;

    // --- Keybind Preset ---
    public static final ModConfigSpec.BooleanValue AUTO_APPLY_KEYBIND_PRESET;

    // --- Gaia's Terraformer Staff ---
    public static final ModConfigSpec.BooleanValue TERRAFORMER_ENABLED;
    public static final ModConfigSpec.IntValue TERRAFORMER_MAX_RADIUS;

    public static final ModConfigSpec SPEC;

    static {
        BUILDER.comment("Horizon Pack Core configuration (Material Compass, Prospector's Ore Lens, Super Weapons, Extreme Gear Hoverboards, Super Monkey Balls & Twilight Town)")
                .push("material_compass");

        COMPASS_SCAN_RADIUS = BUILDER
                .comment("Horizontal scan radius in blocks for the Material Compass (only scans loaded chunks).")
                .defineInRange("scanRadius", 64, 16, 160);

        COMPASS_VERTICAL_RANGE = BUILDER
                .comment("Vertical scan range (+/- blocks from player Y) for the Material Compass.")
                .defineInRange("verticalRange", 48, 16, 128);

        COMPASS_COOLDOWN_TICKS = BUILDER
                .comment("Cooldown between Material Compass scans in ticks (20 ticks = 1 second).")
                .defineInRange("cooldownTicks", 40, 5, 600);

        COMPASS_MATCH_ORE_FAMILIES = BUILDER
                .comment("If true, attuning to a stone ore (e.g. diamond_ore) also detects its deepslate variant and vice-versa.")
                .define("matchOreFamilies", true);

        BUILDER.pop().push("ore_lens");

        ORE_LENS_SCAN_RADIUS = BUILDER
                .comment("Spherical scan radius in blocks for the Prospector's Ore Lens highlight wave.")
                .defineInRange("scanRadius", 24, 8, 48);

        ORE_LENS_MAX_HIGHLIGHTS = BUILDER
                .comment("Maximum number of nearest ore blocks highlighted simultaneously by the Ore Lens.")
                .defineInRange("maxHighlights", 256, 32, 512);

        ORE_LENS_DURATION_SECONDS = BUILDER
                .comment("How long highlighted ore outlines remain visible through walls (in seconds).")
                .defineInRange("durationSeconds", 12, 4, 30);

        ORE_LENS_COOLDOWN_TICKS = BUILDER
                .comment("Cooldown between Prospector's Ore Lens scans in ticks (20 ticks = 1 second).")
                .defineInRange("cooldownTicks", 100, 20, 600);

        BUILDER.pop().push("hoverboards");

        HOVERBOARD_SPEED_MULTIPLIER = BUILDER
                .comment("Global multiplier applied to Extreme Gear Hoverboard cruising and boost speeds.")
                .defineInRange("speedMultiplier", 1.0, 0.5, 2.5);

        HOVERBOARD_AIR_DRAIN_MULTIPLIER = BUILDER
                .comment("Multiplier for Air Gauge consumption while hovering/boosting (0.0 = infinite Air).")
                .defineInRange("airDrainMultiplier", 1.0, 0.0, 3.0);

        HOVERBOARD_ALLOW_LAVA_SKIM = BUILDER
                .comment("Allow the Hyper Nova (Tier 3) hoverboard to skim across lava with rider fire resistance.")
                .define("allowLavaSkim", true);

        HOVERBOARD_AUTO_RETURN_ON_DISMOUNT = BUILDER
                .comment("Automatically return the hoverboard to your inventory when dismounting (preserves Air charge).")
                .define("autoReturnOnDismount", true);

        BUILDER.pop().push("monkey_balls");

        MONKEY_BALL_SPEED_MULTIPLIER = BUILDER
                .comment("Global multiplier applied to Super Monkey Ball rolling and Spin Dash speeds.")
                .defineInRange("speedMultiplier", 1.0, 0.5, 2.5);

        MONKEY_BALL_BOUNCINESS = BUILDER
                .comment("Elastic bounce multiplier on hard landings and wall rebounds (0.0 = no bounce).")
                .defineInRange("bounciness", 1.0, 0.0, 2.0);

        MONKEY_BALL_MOB_BOWLING = BUILDER
                .comment("Allow high-speed Monkey Balls to bowl into and knock back hostile/neutral mobs.")
                .define("mobBowling", true);

        MONKEY_BALL_AUTO_RETURN_ON_DISMOUNT = BUILDER
                .comment("Automatically pack your Monkey Ball back into your inventory when dismounting.")
                .define("autoReturnOnDismount", true);

        BUILDER.pop().push("twilight_town");

        TWILIGHT_TOWN_ENABLED = BUILDER
                .comment("Automatically generate the Twilight Town starting hub in a temperate (non-arctic) Overworld biome on new worlds.")
                .define("enabled", true);

        GIVE_CODEX_ON_JOIN = BUILDER
                .comment("Give every player a Horizon Builders Codex modpack guide book on their first login.")
                .define("giveCodexOnJoin", true);

        TWILIGHT_TOWN_SANCTUARY_WARD = BUILDER
                .comment("Protect Twilight Town with a Sanctuary Ward that blocks hostile mob spawns and repels hostile mobs crossing the perimeter.")
                .define("sanctuaryWard", true);

        TWILIGHT_TOWN_INDESTRUCTIBLE = BUILDER
                .comment("Make Twilight Town indestructible against explosions (TNT, Creepers, Withers, Super Weapons), fire, mob griefing, farmland trampling, and accidental survival block breaking (crops & Creative mode exempt; toggle anytime via /twilighttown protect on|off).")
                .define("indestructibleWard", true);

        TWILIGHT_TOWN_WARD_PADDING = BUILDER
                .comment("Extra buffer blocks outside Twilight Town's perimeter walls covered by the Sanctuary Ward.")
                .defineInRange("wardPadding", 2, 0, 16);

        BUILDER.pop().push("super_weapons");

        SUPER_WEAPONS_ALLOW_BLOCK_DESTRUCTION = BUILDER
                .comment("Allow destructive modes of Super Weapons (Orbital Nuke/Stab, Bunker Buster, Mob Impact) to break blocks. Set false for global No-Grief mode.")
                .define("allowBlockDestruction", true);

        SUPER_WEAPONS_COOLDOWN_MULTIPLIER = BUILDER
                .comment("Global cooldown multiplier for all Super Weapons (0.5 = half cooldown, 2.0 = double).")
                .defineInRange("cooldownMultiplier", 1.0, 0.1, 5.0);

        SUPER_WEAPONS_DAMAGE_MULTIPLIER = BUILDER
                .comment("Global damage multiplier for all Super Weapons.")
                .defineInRange("damageMultiplier", 1.0, 0.25, 3.0);

        BUILDER.pop().push("keybinds");

        AUTO_APPLY_KEYBIND_PRESET = BUILDER
                .comment("Automatically apply the Horizon Builders conflict-free keybind preset once per presetVersion (preserves video/audio settings and later manual rebinds).")
                .define("autoApplyKeybindPreset", true);

        BUILDER.pop().push("terraformer");

        TERRAFORMER_ENABLED = BUILDER
                .comment("Enable Gaia's Terraformer Staff (Flatten, Excavate, Raise, Smooth, Surface Paint) and /terraundo.")
                .define("enabled", true);

        TERRAFORMER_MAX_RADIUS = BUILDER
                .comment("Maximum horizontal brush radius in blocks allowed for Gaia's Terraformer Staff.")
                .defineInRange("maxRadius", 9, 2, 12);

        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    private HorizonConfig() {}
}
