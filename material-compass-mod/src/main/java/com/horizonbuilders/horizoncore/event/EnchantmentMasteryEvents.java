package com.horizonbuilders.horizoncore.event;

import com.horizonbuilders.horizoncore.HorizonCoreMod;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.player.AnvilCraftEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEnchantItemEvent;

/**
 * Handles:
 * 1. Anvil combining with the Tome of Enchantment Mastery (+1 level to all non-max enchantments, capped XP cost).
 * 2. Instant golden fanfare (sound, sparkles, title subtitle, action bar & chat callout) whenever you roll or
 *    forge a MAX-LEVEL enchantment via Enchanting Table, Anvil, or Mastery Tome!
 */
public class EnchantmentMasteryEvents {
    public record UpgradeResult(
            ItemStack upgradedStack,
            int upgradedCount,
            int xpCost,
            List<Component> newlyMaxedNames
    ) {}

    public static UpgradeResult computeUpgrade(ItemStack source) {
        if (source.isEmpty()) {
            return null;
        }
        ItemEnchantments current = EnchantmentHelper.getEnchantmentsForCrafting(source);
        if (current.isEmpty()) {
            return null;
        }

        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(current);
        int upgradedCount = 0;
        List<Component> newlyMaxed = new ArrayList<>();

        for (Object2IntMap.Entry<Holder<Enchantment>> entry : current.entrySet()) {
            Holder<Enchantment> holder = entry.getKey();
            if (holder.is(EnchantmentTags.CURSE)) {
                continue;
            }
            int level = entry.getIntValue();
            int maxLevel = holder.value().getMaxLevel();
            if (level < maxLevel) {
                int newLevel = level + 1;
                mutable.set(holder, newLevel);
                upgradedCount++;
                if (newLevel >= maxLevel) {
                    newlyMaxed.add(Enchantment.getFullname(holder, newLevel));
                }
            }
        }

        if (upgradedCount == 0) {
            return null;
        }

        ItemStack result = source.copyWithCount(1);
        EnchantmentHelper.setEnchantments(result, mutable.toImmutable());
        int xpCost = Math.min(16, Math.max(4, upgradedCount * 4));
        return new UpgradeResult(result, upgradedCount, xpCost, newlyMaxed);
    }

    @SubscribeEvent
    public void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (left.isEmpty() || !right.is(HorizonCoreMod.MASTERY_TOME.get())) {
            return;
        }

        UpgradeResult upgrade = computeUpgrade(left);
        if (upgrade == null) {
            return;
        }

        ItemStack output = upgrade.upgradedStack();
        String customName = event.getName();
        int extraCost = 0;
        if (customName != null && !customName.isBlank()) {
            if (!customName.equals(left.getHoverName().getString())) {
                output.set(DataComponents.CUSTOM_NAME, Component.literal(customName));
                extraCost = 1;
            }
        }

        event.setOutput(output);
        event.setXpCost(upgrade.xpCost() + extraCost);
        event.setMaterialCost(1);
    }

    @SubscribeEvent
    public void onAnvilCraftPost(AnvilCraftEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ItemStack output = event.getOutput();
        if (output.isEmpty()) {
            return;
        }

        ItemEnchantments outEnchants = EnchantmentHelper.getEnchantmentsForCrafting(output);
        if (outEnchants.isEmpty()) {
            return;
        }

        ItemEnchantments leftEnchants = EnchantmentHelper.getEnchantmentsForCrafting(event.getLeft());
        ItemEnchantments rightEnchants = EnchantmentHelper.getEnchantmentsForCrafting(event.getRight());

        List<Component> newlyMaxed = new ArrayList<>();
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : outEnchants.entrySet()) {
            Holder<Enchantment> holder = entry.getKey();
            if (holder.is(EnchantmentTags.CURSE)) {
                continue;
            }
            int outLevel = entry.getIntValue();
            int maxLevel = holder.value().getMaxLevel();
            if (outLevel < maxLevel) {
                continue;
            }
            int leftLevel = leftEnchants.getLevel(holder);
            int rightLevel = rightEnchants.getLevel(holder);
            // Celebrate if left item didn't already have it at MAX (applying a max book to gear OR combining/upgrading to MAX!)
            if (leftLevel < maxLevel && (outLevel > leftLevel || rightLevel >= maxLevel)) {
                newlyMaxed.add(Enchantment.getFullname(holder, outLevel));
            }
        }

        if (!newlyMaxed.isEmpty()) {
            celebrateMaxEnchants(player, newlyMaxed);
        }
    }

    @SubscribeEvent
    public void onPlayerEnchantItem(PlayerEnchantItemEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        List<Component> maxed = new ArrayList<>();
        for (EnchantmentInstance inst : event.getEnchantments()) {
            Holder<Enchantment> holder = inst.enchantment();
            if (holder.is(EnchantmentTags.CURSE)) {
                continue;
            }
            int level = inst.level();
            if (level >= holder.value().getMaxLevel()) {
                maxed.add(Enchantment.getFullname(holder, level));
            }
        }

        if (!maxed.isEmpty()) {
            celebrateMaxEnchants(player, maxed);
        }
    }

    public static void celebrateMaxEnchants(ServerPlayer player, List<Component> maxedNames) {
        if (maxedNames.isEmpty()) {
            return;
        }

        ServerLevel sl = player.level();
        sl.playSound(
                null,
                player.blockPosition(),
                SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS,
                0.85F,
                1.35F
        );
        sl.playSound(
                null,
                player.blockPosition(),
                SoundEvents.AMETHYST_CLUSTER_BREAK,
                SoundSource.PLAYERS,
                0.7F,
                1.5F
        );

        sl.sendParticles(
                ParticleTypes.TOTEM_OF_UNDYING,
                player.getX(),
                player.getY() + 1.15,
                player.getZ(),
                26,
                0.45,
                0.55,
                0.45,
                0.22
        );
        sl.sendParticles(
                ParticleTypes.ENCHANT,
                player.getX(),
                player.getY() + 1.35,
                player.getZ(),
                30,
                0.55,
                0.55,
                0.55,
                0.2
        );

        MutableComponent joined = Component.empty();
        for (int i = 0; i < maxedNames.size(); i++) {
            if (i > 0) {
                joined.append(Component.literal(", ").withStyle(ChatFormatting.YELLOW));
            }
            joined.append(maxedNames.get(i).copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }

        Component subtitle = Component.literal("★ MAX ENCHANT: ")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(joined)
                .append(Component.literal(" ★").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

        // Sleek, unobtrusive golden subtitle banner + action bar + chat note
        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 42, 12));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
        player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        player.sendOverlayMessage(subtitle);
        player.sendSystemMessage(
                Component.literal("★ ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.literal("MAX-LEVEL ENCHANTMENT: ").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                        .append(joined)
        );
    }
}
