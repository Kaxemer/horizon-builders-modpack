package com.horizonbuilders.horizoncore.item;

import net.minecraft.ChatFormatting;

public enum MonkeyBallVariant {
    AIAI(
            "aiai",
            "AiAi's Monkey Ball",
            "Balanced • Crisp Rolling & All-Around Handling",
            ChatFormatting.RED,
            0.74D,
            1.24D,
            0.072D,
            0.58D,
            0.58D,
            5.0F,
            1.45D,
            0xFFFF4040
    ),
    MEEMEE(
            "meemee",
            "MeeMee's Monkey Ball",
            "Agile & High-Bounce • Super Hop & Tight Control",
            ChatFormatting.LIGHT_PURPLE,
            0.70D,
            1.18D,
            0.086D,
            0.70D,
            0.72D,
            4.0F,
            1.35D,
            0xFFFF6EC7
    ),
    BABY(
            "baby",
            "Baby's Monkey Ball",
            "Speedster • Blazing Top Speed & Turbo Spin-Dash",
            ChatFormatting.AQUA,
            0.88D,
            1.44D,
            0.080D,
            0.56D,
            0.52D,
            4.5F,
            1.40D,
            0xFF38D4FF
    ),
    GONGON(
            "gongon",
            "GonGon's Monkey Ball",
            "Heavy Smasher • Crushes Mobs on High-Speed Impact",
            ChatFormatting.GREEN,
            0.72D,
            1.30D,
            0.066D,
            0.54D,
            0.46D,
            9.0F,
            2.35D,
            0xFF3CE064
    );

    public final String id;
    public final String displayName;
    public final String specialty;
    public final ChatFormatting color;
    public final double maxRollSpeed;
    public final double spinDashSpeed;
    public final double acceleration;
    public final double jumpVelocity;
    public final double bounciness;
    public final float ramDamage;
    public final double ramKnockback;
    public final int accentRgb;

    MonkeyBallVariant(
            String id,
            String displayName,
            String specialty,
            ChatFormatting color,
            double maxRollSpeed,
            double spinDashSpeed,
            double acceleration,
            double jumpVelocity,
            double bounciness,
            float ramDamage,
            double ramKnockback,
            int accentRgb
    ) {
        this.id = id;
        this.displayName = displayName;
        this.specialty = specialty;
        this.color = color;
        this.maxRollSpeed = maxRollSpeed;
        this.spinDashSpeed = spinDashSpeed;
        this.acceleration = acceleration;
        this.jumpVelocity = jumpVelocity;
        this.bounciness = bounciness;
        this.ramDamage = ramDamage;
        this.ramKnockback = ramKnockback;
        this.accentRgb = accentRgb;
    }

    public static MonkeyBallVariant byId(String id) {
        for (MonkeyBallVariant variant : values()) {
            if (variant.id.equals(id)) {
                return variant;
            }
        }
        return AIAI;
    }
}
