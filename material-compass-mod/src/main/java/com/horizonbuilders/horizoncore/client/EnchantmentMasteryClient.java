package com.horizonbuilders.horizoncore.client;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Client-side Max-Level Enchantment Visualizer:
 * - Highlights MAX-LEVEL enchantments in bright gold: ★ Sharpness V [MAX]
 * - Highlights OVER-MAX enchantments in radiant light purple: ✦ Sharpness VI [OVERMAX]
 * - Shows crisp level progress on non-max enchantments: Sharpness III (3/5)
 * - Adds a golden mastery summary badge when an item or Enchanted Book has max-level enchants.
 *
 * Runs at EventPriority.LOW so Enchantment Descriptions matches vanilla names cleanly first!
 */
public class EnchantmentMasteryClient {

    private record EnchantMeta(Holder<Enchantment> holder, int level, int maxLevel, boolean curse) {}

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) {
            return;
        }

        ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        if (enchants.isEmpty()) {
            return;
        }

        Map<String, EnchantMeta> byExactName = new HashMap<>();
        int totalNonCurse = 0;
        int maxedNonCurse = 0;

        for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchants.entrySet()) {
            Holder<Enchantment> holder = entry.getKey();
            int level = entry.getIntValue();
            int maxLevel = holder.value().getMaxLevel();
            boolean curse = holder.is(EnchantmentTags.CURSE);
            String exactName = Enchantment.getFullname(holder, level).getString();
            byExactName.put(exactName, new EnchantMeta(holder, level, maxLevel, curse));

            if (!curse) {
                totalNonCurse++;
                if (level >= maxLevel) {
                    maxedNonCurse++;
                }
            }
        }

        if (totalNonCurse == 0) {
            return;
        }

        List<Component> tooltip = event.getToolTip();
        int lastMatchedIndex = -1;

        for (int i = 0; i < tooltip.size(); i++) {
            String raw = tooltip.get(i).getString();
            EnchantMeta meta = byExactName.get(raw);
            if (meta == null) {
                continue;
            }
            lastMatchedIndex = i;
            if (meta.curse()) {
                continue;
            }

            if (meta.level() > meta.maxLevel()) {
                MutableComponent styled = Component.literal("✦ ")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
                        .append(Component.literal(raw).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
                        .append(Component.literal(" [OVERMAX]").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                tooltip.set(i, styled);
            } else if (meta.level() == meta.maxLevel()) {
                MutableComponent styled = Component.literal("★ ")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.literal(raw).withStyle(ChatFormatting.GOLD))
                        .append(Component.literal(" [MAX]").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
                tooltip.set(i, styled);
            } else {
                MutableComponent styled = tooltip.get(i).copy()
                        .append(Component.literal(" (" + meta.level() + "/" + meta.maxLevel() + ")")
                                .withStyle(ChatFormatting.DARK_GRAY));
                tooltip.set(i, styled);
            }
        }

        // Insert a clean golden summary line directly above the first enchantment or at bottom of tooltip
        if (lastMatchedIndex >= 0) {
            Component summary;
            if (maxedNonCurse == totalNonCurse) {
                String label = stack.is(Items.ENCHANTED_BOOK)
                        ? "★ MAX-LEVEL BOOK (" + maxedNonCurse + "/" + totalNonCurse + ") ★"
                        : "★ FULLY MAXED (" + maxedNonCurse + "/" + totalNonCurse + ") ★";
                summary = Component.literal(label).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
            } else if (maxedNonCurse > 0) {
                summary = Component.literal("✦ Maxed Enchants: ")
                        .withStyle(ChatFormatting.YELLOW)
                        .append(Component.literal(maxedNonCurse + "/" + totalNonCurse)
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            } else {
                summary = Component.literal("◇ Upgradeable Enchants (0/" + totalNonCurse + " MAX)")
                        .withStyle(ChatFormatting.DARK_GRAY);
            }

            // Place summary cleanly at index 1 (right under the item name) so it's visible instantly without scrolling!
            int insertIdx = Math.min(1, tooltip.size());
            tooltip.add(insertIdx, summary);
        }
    }
}
