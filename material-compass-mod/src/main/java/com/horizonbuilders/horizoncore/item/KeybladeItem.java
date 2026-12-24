package com.horizonbuilders.horizoncore.item;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Kingdom Hearts Keyblade weapon with native sword compatibility (Better Combat, Sharpness, Looting,
 * Sweeping Edge, Expanded Enchantments) and Right-Click KH Magic Abilities!
 */
public class KeybladeItem extends Item {
    private final KeybladeType type;

    public KeybladeItem(KeybladeType type, Properties properties) {
        super(properties.sword(type.material, type.attackDamageBaseline, type.attackSpeedBaseline));
        this.type = type;
    }

    public KeybladeType getKeybladeType() {
        return type;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide() && level instanceof ServerLevel sl) {
            switch (type) {
                case KINGDOM_KEY -> castCuragaAero(sl, player);
                case OATHKEEPER -> castLightFiraga(sl, player);
                case OBLIVION -> castDarkWarpStrike(sl, player);
                case ULTIMA_WEAPON -> castTrinityLimit(sl, player);
            }

            player.getCooldowns().addCooldown(stack, type.cooldownTicks);
            if (!player.getAbilities().instabuild) {
                stack.hurtAndBreak(2, player, hand);
            }
        }

        return InteractionResult.SUCCESS;
    }

    private void castCuragaAero(ServerLevel sl, Player player) {
        player.heal(6.0F);
        player.clearFire();

        // Swirling green & gold Curaga + Aero wind ring
        for (int i = 0; i < 24; i++) {
            double angle = (Math.PI * 2.0 * i) / 24.0;
            double rx = player.getX() + Math.cos(angle) * 2.2;
            double rz = player.getZ() + Math.sin(angle) * 2.2;
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, rx, player.getY() + 0.9, rz, 1, 0.05, 0.2, 0.05, 0.02);
            sl.sendParticles(ParticleTypes.CLOUD, rx, player.getY() + 0.5, rz, 1, 0.0, 0.05, 0.0, 0.04);
        }

        List<LivingEntity> hostiles = findHostiles(sl, player.position(), 5.0D);
        for (LivingEntity mob : hostiles) {
            Vec3 away = mob.position().subtract(player.position());
            Vec3 push = away.horizontalDistanceSqr() > 0.001 ? away.normalize().scale(1.15D) : new Vec3(0.8, 0.0, 0.0);
            mob.push(push.x, 0.35D, push.z);
            mob.hurtServer(sl, sl.damageSources().playerAttack(player), 4.0F);
        }

        sl.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1F, 1.35F);
        sl.playSound(null, player.blockPosition(), SoundEvents.BREEZE_IDLE_AIR, SoundSource.PLAYERS, 0.85F, 1.2F);
        player.sendOverlayMessage(
                Component.literal("✦ CURAGA & AERO GUARD!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
        );
    }

    private void castLightFiraga(ServerLevel sl, Player player) {
        Vec3 start = player.getEyePosition().add(0.0, -0.15, 0.0);
        Vec3 look = player.getLookAngle().normalize();
        int hits = 0;

        for (int step = 1; step <= 16; step++) {
            Vec3 pt = start.add(look.scale(step));
            BlockPos bp = BlockPos.containing(pt);
            if (!sl.getBlockState(bp).isAir() && !sl.getBlockState(bp).canBeReplaced()) {
                sl.sendParticles(ParticleTypes.EXPLOSION, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
                sl.sendParticles(ParticleTypes.FLAME, pt.x, pt.y, pt.z, 12, 0.35, 0.35, 0.35, 0.08);
                break;
            }
            sl.sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 2, 0.12, 0.12, 0.12, 0.01);
            sl.sendParticles(ParticleTypes.FLAME, pt.x, pt.y, pt.z, 2, 0.15, 0.15, 0.15, 0.02);

            for (LivingEntity mob : findHostiles(sl, pt, 1.85D)) {
                mob.igniteForSeconds(4.0F);
                mob.hurtServer(sl, sl.damageSources().indirectMagic(player, player), 9.0F);
                hits++;
            }
        }

        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 1, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.HASTE, 160, 1, false, false, true));
        sl.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.9F, 1.35F);
        sl.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.8F, 1.6F);
        player.sendOverlayMessage(
                Component.literal("✦ LIGHT FIRAGA!" + (hits > 0 ? " (" + hits + " hit!)" : ""))
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
        );
    }

    private void castDarkWarpStrike(ServerLevel sl, Player player) {
        Vec3 start = player.position();
        Vec3 look = player.getLookAngle().normalize();

        // Find farthest safe teleport spot up to 10 blocks forward
        Vec3 safeDest = start;
        for (int step = 1; step <= 10; step++) {
            Vec3 candidate = start.add(look.scale(step));
            BlockPos feet = BlockPos.containing(candidate);
            BlockPos head = feet.above();
            if (sl.getBlockState(feet).getCollisionShape(sl, feet).isEmpty()
                    && sl.getBlockState(head).getCollisionShape(sl, head).isEmpty()) {
                safeDest = new Vec3(candidate.x, feet.getY() + 0.05, candidate.z);
            } else {
                break;
            }
        }

        // Shadow trail from origin to destination
        sl.sendParticles(ParticleTypes.PORTAL, start.x, start.y + 1.0, start.z, 24, 0.4, 0.6, 0.4, 0.25);
        player.teleportTo(safeDest.x, safeDest.y, safeDest.z);
        player.fallDistance = 0.0F;

        sl.sendParticles(ParticleTypes.WITCH, safeDest.x, safeDest.y + 0.9, safeDest.z, 32, 0.9, 0.4, 0.9, 0.05);
        sl.sendParticles(ParticleTypes.SWEEP_ATTACK, safeDest.x, safeDest.y + 1.0, safeDest.z, 5, 1.1, 0.3, 1.1, 0.0);

        int hits = 0;
        for (LivingEntity mob : findHostiles(sl, safeDest, 4.5D)) {
            mob.hurtServer(sl, sl.damageSources().playerAttack(player), 10.0F);
            mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
            hits++;
        }

        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, 0, false, false, true));
        sl.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.95F, 1.25F);
        sl.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.85F);
        player.sendOverlayMessage(
                Component.literal("✦ DARK WARP STRIKE!" + (hits > 0 ? " (" + hits + " slashed!)" : ""))
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
        );
    }

    private void castTrinityLimit(ServerLevel sl, Player player) {
        player.heal(8.0F);
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 1, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 1, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1, false, false, true));

        // Expanding radiant KH light ring
        for (int ring = 2; ring <= 8; ring += 2) {
            for (int i = 0; i < 28; i++) {
                double angle = (Math.PI * 2.0 * i) / 28.0;
                double rx = player.getX() + Math.cos(angle) * ring;
                double rz = player.getZ() + Math.sin(angle) * ring;
                sl.sendParticles(ParticleTypes.END_ROD, rx, player.getY() + 0.8, rz, 1, 0.05, 0.25, 0.05, 0.04);
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, rx, player.getY() + 1.1, rz, 1, 0.1, 0.2, 0.1, 0.08);
            }
        }

        int hits = 0;
        for (LivingEntity mob : findHostiles(sl, player.position(), 10.0D)) {
            mob.hurtServer(sl, sl.damageSources().indirectMagic(player, player), 16.0F);
            Vec3 away = mob.position().subtract(player.position());
            Vec3 push = away.horizontalDistanceSqr() > 0.001 ? away.normalize().scale(1.35D) : new Vec3(0.9, 0.0, 0.0);
            mob.push(push.x, 0.45D, push.z);
            hits++;
        }

        sl.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.1F, 1.4F);
        sl.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.9F, 1.25F);
        player.sendOverlayMessage(
                Component.literal("★ TRINITY LIMIT!" + (hits > 0 ? " (" + hits + " struck!)" : "") + " ★")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
        );
    }

    private static List<LivingEntity> findHostiles(ServerLevel sl, Vec3 center, double radius) {
        AABB box = AABB.ofSize(center, radius * 2.0, radius * 1.5, radius * 2.0);
        return sl.getEntitiesOfClass(
                LivingEntity.class,
                box,
                e -> e.isAlive() && e instanceof Enemy && e.position().distanceToSqr(center) <= radius * radius
        );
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
                Component.literal("Right-Click Skill: ").withStyle(ChatFormatting.YELLOW)
                        .append(Component.literal(type.abilityName).withStyle(type.accentColor, ChatFormatting.BOLD))
                        .append(Component.literal(" (" + (type.cooldownTicks / 20) + "s CD)").withStyle(ChatFormatting.DARK_GRAY))
        );
        tooltip.accept(Component.literal("  " + type.abilityDesc).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal(type.loreQuote).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
