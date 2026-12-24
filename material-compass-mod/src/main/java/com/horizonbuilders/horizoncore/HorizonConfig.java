package com.horizonbuilders.horizoncore;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class HorizonConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // --- Material Compass ---
    public static final ModConfigSpec.IntValue COMPASS_SCAN_RADIUS;
    public static final ModConfigSpec.IntValue COMPASS_VERTICAL_RANGE;
    public static final ModConfigSpec.IntValue COMPASS_COOLDOWN_TICKS;
    public static final ModConfigSpec.BooleanValue COMPASS_MATCH_ORE_FAMILIES;

    // --- Extreme Gear Hoverboards ---
    public static final ModConfigSpec.DoubleValue HOVERBOARD_SPEED_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue HOVERBOARD_AIR_DRAIN_MULTIPLIER;
    public static final ModConfigSpec.BooleanValue HOVERBOARD_ALLOW_LAVA_SKIM;
    public static final ModConfigSpec.BooleanValue HOVERBOARD_AUTO_RETURN_ON_DISMOUNT;

    public static final ModConfigSpec SPEC;

    static {
        BUILDER.comment("Horizon Pack Core configuration (Material Compass & Extreme Gear Hoverboards)")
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

        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    private HorizonConfig() {}
}
