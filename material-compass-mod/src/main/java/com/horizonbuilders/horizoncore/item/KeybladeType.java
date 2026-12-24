package com.horizonbuilders.horizoncore.item;

import net.minecraft.ChatFormatting;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ToolMaterial;

public enum KeybladeType {
    KINGDOM_KEY(
            "kingdom_key",
            new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1200, 7.5F, 3.0F, 18, ItemTags.DIAMOND_TOOL_MATERIALS),
            3.5F,
            -2.3F,
            200,
            "Curaga & Aero Guard",
            "Heals 3 hearts, clears fire, and repels nearby hostile mobs with an Aero pulse",
            ChatFormatting.GOLD,
            "\"May your heart be your guiding key.\""
    ),
    OATHKEEPER(
            "oathkeeper",
            new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 2200, 8.5F, 4.0F, 22, ItemTags.DIAMOND_TOOL_MATERIALS),
            4.0F,
            -2.2F,
            140,
            "Light Firaga & Flowmotion",
            "Fires a piercing beam of radiant light-fire (9 dmg) + grants Speed II & Haste II",
            ChatFormatting.AQUA,
            "\"A charm of light forged from an unbreakable promise.\""
    ),
    OBLIVION(
            "oblivion",
            new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2400, 9.0F, 5.0F, 20, ItemTags.NETHERITE_TOOL_MATERIALS),
            4.5F,
            -2.45F,
            160,
            "Dark Warp Strike",
            "Blinks up to 10 blocks forward into a shadow slash (10 AOE dmg + Weakness) + Absorption",
            ChatFormatting.DARK_PURPLE,
            "\"Memories of darkness sharpened into relentless power.\""
    ),
    ULTIMA_WEAPON(
            "ultima_weapon",
            new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 4096, 10.5F, 6.0F, 28, ItemTags.NETHERITE_TOOL_MATERIALS),
            6.0F,
            -2.15F,
            280,
            "★ Trinity Limit ★",
            "Unleashes a 10-block radiant shockwave (16 AOE dmg), heals 4 hearts & grants Resistance/Strength/Speed II",
            ChatFormatting.LIGHT_PURPLE,
            "\"The pinnacle of Keyblade synthesis — forged from Orichalcum+.\""
    );

    public final String id;
    public final ToolMaterial material;
    public final float attackDamageBaseline;
    public final float attackSpeedBaseline;
    public final int cooldownTicks;
    public final String abilityName;
    public final String abilityDesc;
    public final ChatFormatting accentColor;
    public final String loreQuote;

    KeybladeType(
            String id,
            ToolMaterial material,
            float attackDamageBaseline,
            float attackSpeedBaseline,
            int cooldownTicks,
            String abilityName,
            String abilityDesc,
            ChatFormatting accentColor,
            String loreQuote
    ) {
        this.id = id;
        this.material = material;
        this.attackDamageBaseline = attackDamageBaseline;
        this.attackSpeedBaseline = attackSpeedBaseline;
        this.cooldownTicks = cooldownTicks;
        this.abilityName = abilityName;
        this.abilityDesc = abilityDesc;
        this.accentColor = accentColor;
        this.loreQuote = loreQuote;
    }
}
