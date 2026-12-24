package com.horizonbuilders.horizoncore.item;

import net.minecraft.ChatFormatting;

public enum HoverboardTier {
    BLUE_STAR(
            "blue_star",
            "Blue Star",
            ChatFormatting.AQUA,
            0.58D,
            1.15D,
            0.56D,
            100.0F,
            0.035F,
            18.0F,
            26.0F,
            false
    ),
    AMETHYST_SURGE(
            "amethyst_surge",
            "Amethyst Surge",
            ChatFormatting.LIGHT_PURPLE,
            0.74D,
            1.36D,
            0.68D,
            150.0F,
            0.030F,
            16.0F,
            36.0F,
            false
    ),
    HYPER_NOVA(
            "hyper_nova",
            "Hyper Nova",
            ChatFormatting.GOLD,
            0.90D,
            1.62D,
            0.78D,
            220.0F,
            0.025F,
            15.0F,
            48.0F,
            true
    );

    public final String id;
    public final String displayName;
    public final ChatFormatting color;
    public final double maxCruiseSpeed;
    public final double boostSpeed;
    public final double jumpVelocity;
    public final float maxAir;
    public final float cruiseAirDrainPerTick;
    public final float boostAirCost;
    public final float trickAirRefill;
    public final boolean canSkimLava;

    HoverboardTier(
            String id,
            String displayName,
            ChatFormatting color,
            double maxCruiseSpeed,
            double boostSpeed,
            double jumpVelocity,
            float maxAir,
            float cruiseAirDrainPerTick,
            float boostAirCost,
            float trickAirRefill,
            boolean canSkimLava
    ) {
        this.id = id;
        this.displayName = displayName;
        this.color = color;
        this.maxCruiseSpeed = maxCruiseSpeed;
        this.boostSpeed = boostSpeed;
        this.jumpVelocity = jumpVelocity;
        this.maxAir = maxAir;
        this.cruiseAirDrainPerTick = cruiseAirDrainPerTick;
        this.boostAirCost = boostAirCost;
        this.trickAirRefill = trickAirRefill;
        this.canSkimLava = canSkimLava;
    }

    public static HoverboardTier byId(String id) {
        for (HoverboardTier tier : values()) {
            if (tier.id.equals(id)) {
                return tier;
            }
        }
        return BLUE_STAR;
    }
}
