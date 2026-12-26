package com.horizonbuilders.horizoncore.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Soulslike Boss Relic dropped by the Wither, Ender Dragon, Warden, Elder Guardian,
 * Trial Guardians, and modded World/Dimension Bosses.
 * Used to forge the 5 Soulslike Boss Weapons, or Sneak + Right-Click to absorb for XP & healing!
 */
public class LordSoulItem extends Item {
    public LordSoulItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(
                        Component.literal("✦ Forge into a Soulslike Boss Weapon — or Sneak + Right-Click to absorb (+150 XP)!")
                                .withStyle(ChatFormatting.AQUA)
                );
            }
            return InteractionResult.PASS;
        }

        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && level instanceof ServerLevel sl) {
            player.giveExperiencePoints(150);
            player.heal(12.0F);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 1));

            sl.sendParticles(ParticleTypes.SOUL, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.5, 0.7, 0.5, 0.06);
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.1, player.getZ(), 18, 0.45, 0.6, 0.45, 0.05);
            sl.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.85F, 1.35F);

            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            player.sendOverlayMessage(
                    Component.literal("★ ABSORBED LORD SOUL (+150 XP & VITALITY) ★")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
            );
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay tooltipDisplay,
            Consumer<Component> tooltipAdder,
            TooltipFlag flag
    ) {
        tooltipAdder.accept(Component.literal("✦ Soulslike Boss Catalyst").withStyle(ChatFormatting.GOLD));
        tooltipAdder.accept(Component.literal("Drops from Wither, Ender Dragon, Warden, Elder Guardian & Bosses")
                .withStyle(ChatFormatting.GRAY));
        tooltipAdder.accept(Component.literal("Forge into: Moonlight, Crucible, Bloodlust, Darkin & Stormbreaker")
                .withStyle(ChatFormatting.AQUA));
        tooltipAdder.accept(Component.literal("Sneak + Right-Click: Absorb for +150 XP & Regeneration II")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
