package com.horizonbuilders.horizoncore.item;

import com.horizonbuilders.horizoncore.event.KeybladeEvents;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * Kingdom Hearts Keyblade weapon with native sword compatibility (Sharpness, Looting,
 * Sweeping Edge, Expanded Enchantments), KH Glide / Superglide, Right-Click KH Magic Abilities,
 * and Dual-Wield Oathkeeper + Oblivion ("Two Become One") synergy abilities!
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
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.postHurtEnemy(stack, target, attacker);
        if (attacker instanceof Player player
                && !player.level().isClientSide()
                && player.level() instanceof ServerLevel sl
                && KeybladeEvents.isDualWieldingOathOblivion(player)
                && KeybladeEvents.canUseTwinSlash(player)) {
            // Synch Blade Twin-Slash: extra Light + Darkness follow-up strike!
            target.hurtServer(sl, sl.damageSources().indirectMagic(player, player), 4.0F);
            target.igniteForSeconds(2.0F);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));

            sl.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 6, 0.35, 0.3, 0.35, 0.04);
            sl.sendParticles(ParticleTypes.WITCH, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 8, 0.35, 0.3, 0.35, 0.05);
            sl.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 2, 0.4, 0.2, 0.4, 0.0);
            sl.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75F, 1.55F);
            sl.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.7F, 1.35F);
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }

        // Dual-Wielding Oathkeeper + Oblivion unlocks synchronized "Two Become One" combo skills!
        if (KeybladeEvents.isDualWieldingOathOblivion(player)) {
            ItemStack mainStack = player.getMainHandItem();
            ItemStack offStack = player.getOffhandItem();
            if (player.getCooldowns().isOnCooldown(mainStack) || player.getCooldowns().isOnCooldown(offStack)) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide() && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                if (player.isShiftKeyDown()) {
                    KeybladeEvents.startKeybladeStorm(sp, 100);
                    player.getCooldowns().addCooldown(mainStack, 300);
                    player.getCooldowns().addCooldown(offStack, 300);
                } else {
                    castTwilightFinale(sl, sp);
                    player.getCooldowns().addCooldown(mainStack, 240);
                    player.getCooldowns().addCooldown(offStack, 240);
                }
                if (!player.getAbilities().instabuild) {
                    mainStack.hurtAndBreak(2, player, InteractionHand.MAIN_HAND);
                    offStack.hurtAndBreak(2, player, InteractionHand.OFF_HAND);
                }
            }
            return InteractionResult.SUCCESS;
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

    /**
     * Dual-Wield Oathkeeper + Oblivion signature combo:
     * 12-block Light+Dark Warp Dash + Twin Cross-Slashes at origin & arrival + 3 fanning Light-Dark Firaga bolts!
     */
    private void castTwilightFinale(ServerLevel sl, ServerPlayer player) {
        Vec3 start = player.position();
        Vec3 look = player.getLookAngle().normalize();

        // 1. Departure Cross-Slash
        int hits = triggerTwilightBurst(sl, player, start, 5.5D, 10.0F);

        // 2. Find farthest safe teleport spot up to 12 blocks forward
        Vec3 safeDest = start;
        for (int step = 1; step <= 12; step++) {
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

        // Twin Light & Dark warp ribbon
        for (int i = 0; i <= 10; i++) {
            double t = i / 10.0D;
            Vec3 mid = start.lerp(safeDest, t).add(0.0, 0.9, 0.0);
            sl.sendParticles(ParticleTypes.END_ROD, mid.x, mid.y, mid.z, 2, 0.25, 0.25, 0.25, 0.02);
            sl.sendParticles(ParticleTypes.PORTAL, mid.x, mid.y, mid.z, 3, 0.3, 0.3, 0.3, 0.15);
        }

        player.teleportTo(safeDest.x, safeDest.y, safeDest.z);
        player.resetFallDistance();

        // 3. Arrival Twilight Cross-Slash
        hits += triggerTwilightBurst(sl, player, safeDest, 6.0D, 14.0F);

        // 4. Fan of 3 Light-Dark Firaga bolts forward (-14 deg, 0 deg, +14 deg)
        Vec3 eye = player.getEyePosition().add(0.0, -0.15, 0.0);
        double[] yawOffsets = {-0.24D, 0.0D, 0.24D};
        for (double yawOff : yawOffsets) {
            double cos = Math.cos(yawOff);
            double sin = Math.sin(yawOff);
            Vec3 boltDir = new Vec3(
                    look.x * cos - look.z * sin,
                    look.y,
                    look.x * sin + look.z * cos
            ).normalize();

            for (int step = 1; step <= 16; step++) {
                Vec3 pt = eye.add(boltDir.scale(step));
                BlockPos bp = BlockPos.containing(pt);
                if (!sl.getBlockState(bp).isAir() && !sl.getBlockState(bp).canBeReplaced()) {
                    sl.sendParticles(ParticleTypes.EXPLOSION, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
                    break;
                }
                sl.sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 1, 0.1, 0.1, 0.1, 0.01);
                sl.sendParticles(ParticleTypes.WITCH, pt.x, pt.y, pt.z, 1, 0.12, 0.12, 0.12, 0.02);
                sl.sendParticles(ParticleTypes.FLAME, pt.x, pt.y, pt.z, 1, 0.1, 0.1, 0.1, 0.01);

                for (LivingEntity mob : findHostiles(sl, pt, 1.8D)) {
                    mob.igniteForSeconds(4.0F);
                    mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
                    mob.hurtServer(sl, sl.damageSources().indirectMagic(player, player), 10.0F);
                    hits++;
                }
            }
        }

        player.heal(4.0F);
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 2, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.HASTE, 160, 1, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 1, false, false, true));

        sl.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.95F, 1.35F);
        sl.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.9F, 1.4F);
        sl.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.9F, 1.55F);
        player.sendOverlayMessage(
                Component.literal("★ TWO BECOME ONE: TWILIGHT FINALE!" + (hits > 0 ? " (" + hits + " hits!)" : "") + " ★")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
        );
    }

    private int triggerTwilightBurst(ServerLevel sl, Player player, Vec3 center, double radius, float damage) {
        for (int i = 0; i < 24; i++) {
            double angle = (Math.PI * 2.0D * i) / 24.0D;
            double rx = center.x + Math.cos(angle) * (radius * 0.65D);
            double rz = center.z + Math.sin(angle) * (radius * 0.65D);
            sl.sendParticles(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.WITCH, rx, center.y + 0.9D, rz, 1, 0.08, 0.2, 0.08, 0.03);
        }
        sl.sendParticles(ParticleTypes.SWEEP_ATTACK, center.x, center.y + 1.0D, center.z, 6, 1.3, 0.3, 1.3, 0.0);

        int hits = 0;
        for (LivingEntity mob : findHostiles(sl, center, radius)) {
            mob.hurtServer(sl, sl.damageSources().playerAttack(player), damage);
            mob.igniteForSeconds(4.0F);
            mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 1));
            hits++;
        }
        return hits;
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
        player.resetFallDistance();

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

        if (type == KeybladeType.OATHKEEPER) {
            tooltip.accept(
                    Component.literal("✦ Aerial Ability: ")
                            .withStyle(ChatFormatting.AQUA)
                            .append(Component.literal("KH Glide").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD))
                            .append(Component.literal(" — Hold Space mid-air to glide (No Fall Damage)").withStyle(ChatFormatting.GRAY))
            );
        } else if (type == KeybladeType.ULTIMA_WEAPON) {
            tooltip.accept(
                    Component.literal("✦ Aerial Ability: ")
                            .withStyle(ChatFormatting.GOLD)
                            .append(Component.literal("KH Superglide").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
                            .append(Component.literal(" — Hold Space mid-air for high-speed glide (No Fall Damage)").withStyle(ChatFormatting.GRAY))
            );
        }

        if (type == KeybladeType.OATHKEEPER || type == KeybladeType.OBLIVION) {
            tooltip.accept(
                    Component.literal("★ Dual-Wield (Oathkeeper + Oblivion): ")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                            .append(Component.literal("Two Become One").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
            );
            tooltip.accept(
                    Component.literal("  • Passive: Synch Blade (Speed/Haste/Jump I), Twin-Slash (+4 magic hit) & Twilight Superglide")
                            .withStyle(ChatFormatting.GRAY)
            );
            tooltip.accept(
                    Component.literal("  • Right-Click: Twilight Finale (12m Twin Warp + Cross-Slash + 3x Firaga)")
                            .withStyle(ChatFormatting.AQUA)
            );
            tooltip.accept(
                    Component.literal("  • Sneak + Right-Click: Final Form Keyblade Storm (5s orbiting Light & Dark vortex)")
                            .withStyle(ChatFormatting.DARK_PURPLE)
            );
        }

        tooltip.accept(Component.literal(type.loreQuote).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
