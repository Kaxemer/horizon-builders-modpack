package com.horizonbuilders.horizoncore.item;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

/**
 * Iconic Kingdom Hearts Paopu Fruit — Destiny Islands star-shaped fruit used both as a
 * powerful golden snack and as a synthesis ingredient for the Oathkeeper Keyblade.
 */
public class PaopuFruitItem extends Item {
    public static final FoodProperties PAOPU_FOOD = new FoodProperties(6, 1.2F, true);

    public static final Consumable PAOPU_CONSUMABLE = Consumables.defaultFood()
            .onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
                    new MobEffectInstance(MobEffects.REGENERATION, 300, 1),
                    new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1),
                    new MobEffectInstance(MobEffects.LUCK, 2400, 1)
            )))
            .build();

    public PaopuFruitItem(Properties properties) {
        super(properties.food(PAOPU_FOOD, PAOPU_CONSUMABLE));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(
            ItemStack stack,
            Item.TooltipContext context,
            TooltipDisplay display,
            Consumer<Component> tooltip,
            TooltipFlag flag
    ) {
        tooltip.accept(
                Component.literal("★ Grants Regeneration II, Absorption II & Luck II")
                        .withStyle(ChatFormatting.GOLD)
        );
        tooltip.accept(
                Component.literal("Also used to forge the Oathkeeper Keyblade")
                        .withStyle(ChatFormatting.AQUA)
        );
        tooltip.accept(
                Component.literal("\"If two people share one, their destinies become intertwined.\"")
                        .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)
        );
    }
}
