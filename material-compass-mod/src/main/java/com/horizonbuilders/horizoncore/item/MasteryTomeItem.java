package com.horizonbuilders.horizoncore.item;

import com.horizonbuilders.horizoncore.event.EnchantmentMasteryEvents;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Craftable Tome of Enchantment Mastery:
 * - Anvil: combine with any enchanted item or Enchanted Book to upgrade all non-max enchantments by +1 level (up to MAX).
 * - Quick-Infuse: hold Tome in one hand and an enchanted item/book in the other hand, then Right-Click!
 */
public class MasteryTomeItem extends Item {
    public MasteryTomeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack tomeStack = player.getItemInHand(hand);
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack target = player.getItemInHand(otherHand);

        if (target.isEmpty()) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(
                        Component.literal("Hold an enchanted item or book in your offhand (or combine in an Anvil)!")
                                .withStyle(ChatFormatting.YELLOW)
                );
            }
            return InteractionResult.PASS;
        }

        EnchantmentMasteryEvents.UpgradeResult preview = EnchantmentMasteryEvents.computeUpgrade(target);
        if (preview == null) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(
                        Component.literal("★ That item has no upgradeable enchantments (already MAXED or unenchanted)!")
                                .withStyle(ChatFormatting.GOLD)
                );
            }
            return InteractionResult.PASS;
        }

        int xpCost = preview.xpCost();
        boolean isCreative = player.getAbilities().instabuild;
        if (!isCreative && player.experienceLevel < xpCost) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(
                        Component.literal("Needs " + xpCost + " XP levels to upgrade " + preview.upgradedCount()
                                + " enchantment" + (preview.upgradedCount() == 1 ? "" : "s") + "!")
                                .withStyle(ChatFormatting.RED)
                );
            }
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide() && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            player.setItemInHand(otherHand, preview.upgradedStack());
            if (!isCreative) {
                player.giveExperienceLevels(-xpCost);
                tomeStack.shrink(1);
            }

            List<Component> newlyMaxed = preview.newlyMaxedNames();
            if (!newlyMaxed.isEmpty()) {
                EnchantmentMasteryEvents.celebrateMaxEnchants(sp, newlyMaxed);
            } else {
                sl.playSound(
                        null,
                        player.blockPosition(),
                        SoundEvents.ENCHANTMENT_TABLE_USE,
                        SoundSource.PLAYERS,
                        1.0F,
                        1.25F
                );
                sl.sendParticles(
                        ParticleTypes.ENCHANT,
                        player.getX(),
                        player.getY() + 1.1,
                        player.getZ(),
                        28,
                        0.45,
                        0.5,
                        0.45,
                        0.15
                );
                player.sendOverlayMessage(
                        Component.literal("✦ Upgraded " + preview.upgradedCount() + " enchantment"
                                        + (preview.upgradedCount() == 1 ? "" : "s") + " by +1 level!")
                                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                );
            }
        }

        return InteractionResult.SUCCESS;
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
                Component.literal("★ Upgrades every non-max enchantment by +1 level (up to MAX)")
                        .withStyle(ChatFormatting.GOLD)
        );
        tooltip.accept(
                Component.literal("• Anvil: ").withStyle(ChatFormatting.YELLOW)
                        .append(Component.literal("Combine with any enchanted gear or Enchanted Book").withStyle(ChatFormatting.GRAY))
        );
        tooltip.accept(
                Component.literal("• Quick-Infuse: ").withStyle(ChatFormatting.YELLOW)
                        .append(Component.literal("Hold gear/book in offhand + Right-Click").withStyle(ChatFormatting.GRAY))
        );
        tooltip.accept(
                Component.literal("Cost: 4 XP levels per upgraded enchant (capped at 16)")
                        .withStyle(ChatFormatting.DARK_GRAY)
        );
    }
}
