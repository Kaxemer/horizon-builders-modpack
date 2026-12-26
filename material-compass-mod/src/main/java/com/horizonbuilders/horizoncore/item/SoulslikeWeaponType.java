package com.horizonbuilders.horizoncore.item;

import net.minecraft.ChatFormatting;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ToolMaterial;

/**
 * 5 Iconic Soulslike Boss Weapons forged from Lord Souls (inspired by Marium's Soulslike Weaponry).
 * All weapons use crisp vanilla sword mechanics (#minecraft:swords) and are fully enchantable.
 */
public enum SoulslikeWeaponType {
    MOONLIGHT_GREATSWORD(
            "moonlight_greatsword",
            new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2800, 9.5F, 5.0F, 24, ItemTags.NETHERITE_TOOL_MATERIALS),
            4.5F,
            -2.55F,
            120,
            "Frostmoon Edge",
            "Chills foes (Slowness I) and deals +2.5 bonus magic damage at night or in The End",
            "Moonlight Wave",
            "Fires a 20-block piercing crescent arc of arcane moonlight (13 magic dmg + Slowness II)",
            ChatFormatting.AQUA,
            "\"Ah, you were at my side all along... my guiding moonlight.\""
    ),
    CRUCIBLE_GREATSWORD(
            "crucible_greatsword",
            new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 3000, 9.5F, 5.5F, 22, ItemTags.NETHERITE_TOOL_MATERIALS),
            5.0F,
            -2.6F,
            140,
            "Hellfire Brand",
            "Ignites targets for 5s and grants brief Fire Resistance on hit",
            "Flame Pillar Eruption",
            "Erupts a 14-block line of 7 Hellfire Pillars (14 dmg + launch; half cooldown in The Nether!)",
            ChatFormatting.RED,
            "\"Tempered in abyssal flame — bane of demons and tyrants.\""
    ),
    BLOODLUST_KATANA(
            "bloodlust_katana",
            new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2400, 9.0F, 4.0F, 24, ItemTags.NETHERITE_TOOL_MATERIALS),
            4.0F,
            -2.0F,
            120,
            "Hemorrhage Bleed",
            "Ultra-fast strikes; every 3rd hit triggers HEMORRHAGE (12% max HP burst + heals 1.5 hearts!)",
            "Crimson Flurry Dash",
            "Blazing 9-block shadow-crimson lunge slicing every enemy in your path (11 dmg + Speed II)",
            ChatFormatting.DARK_RED,
            "\"A cursed blade that drinks deep with every third cut.\""
    ),
    DARKIN_SCYTHE(
            "darkin_scythe",
            new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2600, 9.0F, 4.5F, 22, ItemTags.NETHERITE_TOOL_MATERIALS),
            4.5F,
            -2.45F,
            160,
            "Soul Siphon",
            "Reaps +1.5 HP lifesteal on every strike and inflicts Wither I",
            "Reaper's Whirlwind",
            "6.5-block soul cyclone pulling enemies inward (13 dmg + Wither II + heals 2 HP per target!)",
            ChatFormatting.DARK_PURPLE,
            "\"Harvester of fallen lords; every soul strengthens its wielder.\""
    ),
    STORMBREAKER_HAMMER(
            "stormbreaker_hammer",
            new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 3200, 10.0F, 6.0F, 22, ItemTags.NETHERITE_TOOL_MATERIALS),
            5.5F,
            -2.75F,
            180,
            "Thunderstruck",
            "Crushing knockback + 25% chance to arc chain lightning (+4 magic dmg) to nearby foes",
            "Call of the Storm",
            "Calls down 3 thunderbolts along a 16-block arc (16 AOE shockwave dmg + Speed II & Strength I)",
            ChatFormatting.YELLOW,
            "\"Forged in the heart of a dying storm — answer the thunder.\""
    );

    public final String id;
    public final ToolMaterial material;
    public final float attackDamageBaseline;
    public final float attackSpeedBaseline;
    public final int cooldownTicks;
    public final String passiveName;
    public final String passiveDesc;
    public final String artName;
    public final String artDesc;
    public final ChatFormatting accentColor;
    public final String loreQuote;

    SoulslikeWeaponType(
            String id,
            ToolMaterial material,
            float attackDamageBaseline,
            float attackSpeedBaseline,
            int cooldownTicks,
            String passiveName,
            String passiveDesc,
            String artName,
            String artDesc,
            ChatFormatting accentColor,
            String loreQuote
    ) {
        this.id = id;
        this.material = material;
        this.attackDamageBaseline = attackDamageBaseline;
        this.attackSpeedBaseline = attackSpeedBaseline;
        this.cooldownTicks = cooldownTicks;
        this.passiveName = passiveName;
        this.passiveDesc = passiveDesc;
        this.artName = artName;
        this.artDesc = artDesc;
        this.accentColor = accentColor;
        this.loreQuote = loreQuote;
    }
}
