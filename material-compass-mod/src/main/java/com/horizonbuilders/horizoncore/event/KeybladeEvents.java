package com.horizonbuilders.horizoncore.event;

import com.horizonbuilders.horizoncore.item.KeybladeItem;
import com.horizonbuilders.horizoncore.item.KeybladeType;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Handles Kingdom Hearts Keyblade real-time movement & synergy mechanics:
 * 1. KH Glide / Superglide (hold Space mid-air while holding Oathkeeper, Ultima Weapon, or Dual-Wielding).
 * 2. Dual-Wielding Oathkeeper + Oblivion ("Two Become One"):
 *    - Passive Synch Blade Aura (Speed I, Haste I, Jump Boost I + twin Light/Dark sparkles)
 *    - Upgraded Twilight Superglide with twin Light & Darkness spiral trails
 *    - Active "Final Form: Keyblade Storm" 5-second orbiting vortex attack
 *    - Per-player ICD tracking for Synch Blade Twin-Slash melee follow-ups
 */
public class KeybladeEvents {
    public enum GlideTier {
        NONE(0.0D, 0.0D),
        OATHKEEPER_GLIDE(0.54D, -0.042D),
        ULTIMA_SUPERGLIDE(0.72D, -0.025D),
        TWILIGHT_SUPERGLIDE(0.78D, -0.018D);

        public final double horizontalSpeed;
        public final double maxSinkRate;

        GlideTier(double horizontalSpeed, double maxSinkRate) {
            this.horizontalSpeed = horizontalSpeed;
            this.maxSinkRate = maxSinkRate;
        }
    }

    private static final Map<UUID, Integer> KEYBLADE_STORM_TICKS = new HashMap<>();
    private static final Map<UUID, Long> TWIN_SLASH_LAST_TICK = new HashMap<>();

    public static boolean isDualWieldingOathOblivion(Player player) {
        KeybladeType main = getKeybladeType(player.getMainHandItem());
        KeybladeType off = getKeybladeType(player.getOffhandItem());
        return (main == KeybladeType.OATHKEEPER && off == KeybladeType.OBLIVION)
                || (main == KeybladeType.OBLIVION && off == KeybladeType.OATHKEEPER);
    }

    public static GlideTier getGlideTier(Player player) {
        if (isDualWieldingOathOblivion(player)) {
            return GlideTier.TWILIGHT_SUPERGLIDE;
        }
        KeybladeType main = getKeybladeType(player.getMainHandItem());
        KeybladeType off = getKeybladeType(player.getOffhandItem());
        if (main == KeybladeType.ULTIMA_WEAPON || off == KeybladeType.ULTIMA_WEAPON) {
            return GlideTier.ULTIMA_SUPERGLIDE;
        }
        if (main == KeybladeType.OATHKEEPER || off == KeybladeType.OATHKEEPER) {
            return GlideTier.OATHKEEPER_GLIDE;
        }
        return GlideTier.NONE;
    }

    public static KeybladeType getKeybladeType(ItemStack stack) {
        if (stack.getItem() instanceof KeybladeItem kb) {
            return kb.getKeybladeType();
        }
        return null;
    }

    public static boolean canUseTwinSlash(Player player) {
        long now = player.level().getGameTime();
        long prev = TWIN_SLASH_LAST_TICK.getOrDefault(player.getUUID(), -100L);
        if (now - prev < 10L) {
            return false;
        }
        TWIN_SLASH_LAST_TICK.put(player.getUUID(), now);
        return true;
    }

    public static void startKeybladeStorm(ServerPlayer player, int durationTicks) {
        KEYBLADE_STORM_TICKS.put(player.getUUID(), durationTicks);
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, durationTicks + 20, 1, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, durationTicks + 20, 1, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, durationTicks + 20, 1, false, false, true));

        ServerLevel sl = (ServerLevel) player.level();
        sl.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.45F);
        sl.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.5F);
        player.sendOverlayMessage(
                Component.literal("★ FINAL FORM: KEYBLADE STORM! (5s) ★")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
        );
    }

    /**
     * Applies smooth Kingdom Hearts Glide physics on both client and server.
     * Returns true if the player is actively gliding this tick.
     */
    public static boolean applyGlidePhysics(Player player, boolean holdingJump) {
        GlideTier tier = getGlideTier(player);
        if (tier == GlideTier.NONE || !holdingJump) {
            return false;
        }
        if (player.onGround()
                || player.isInWater()
                || player.isInLava()
                || player.isFallFlying()
                || player.onClimbable()
                || player.isPassenger()
                || player.getAbilities().flying) {
            return false;
        }

        Vec3 vel = player.getDeltaMovement();
        // Let upward jump crest naturally before catching the glide air stream
        if (vel.y > 0.04D) {
            return false;
        }

        double rad = Math.toRadians(player.getYRot());
        double fwdX = -Math.sin(rad);
        double fwdZ = Math.cos(rad);

        double targetVx = fwdX * tier.horizontalSpeed;
        double targetVz = fwdZ * tier.horizontalSpeed;
        double newVx = Mth.lerp(0.24D, vel.x, targetVx);
        double newVz = Mth.lerp(0.24D, vel.z, targetVz);
        double newVy = vel.y < tier.maxSinkRate
                ? Mth.lerp(0.38D, vel.y, tier.maxSinkRate)
                : tier.maxSinkRate;

        player.setDeltaMovement(newVx, newVy, newVz);
        player.resetFallDistance();
        return true;
    }

    @SubscribeEvent
    public void onPlayerTickPost(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !(player instanceof ServerPlayer sp)) {
            return;
        }
        ServerLevel sl = (ServerLevel) sp.level();

        // 1. Server-side Keyblade Glide (reads native MC 26.3 synced client jump input)
        boolean holdingJump = sp.getLastClientInput().jump();
        GlideTier glideTier = getGlideTier(sp);
        if (applyGlidePhysics(sp, holdingJump)) {
            spawnGlideTrail(sl, sp, glideTier);
            if (sp.tickCount % 18 == 0) {
                sl.playSound(
                        null,
                        sp.blockPosition(),
                        SoundEvents.BREEZE_IDLE_AIR,
                        SoundSource.PLAYERS,
                        0.45F,
                        glideTier == GlideTier.TWILIGHT_SUPERGLIDE ? 1.55F : 1.35F
                );
            }
        }

        // 2. Passive Dual-Wield "Two Become One" Synch Blade Aura (Oathkeeper + Oblivion)
        if (isDualWieldingOathOblivion(sp)) {
            if (sp.tickCount % 20 == 0) {
                sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 35, 0, true, false, true));
                sp.addEffect(new MobEffectInstance(MobEffects.HASTE, 35, 0, true, false, true));
                sp.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 35, 0, true, false, true));
            }
            if (sp.tickCount % 5 == 0) {
                double angle = (sp.tickCount * 0.25D);
                double ox = Math.cos(angle) * 0.85D;
                double oz = Math.sin(angle) * 0.85D;
                sl.sendParticles(ParticleTypes.END_ROD, sp.getX() + ox, sp.getY() + 1.15D, sp.getZ() + oz, 1, 0, 0, 0, 0.005);
                sl.sendParticles(ParticleTypes.WITCH, sp.getX() - ox, sp.getY() + 1.15D, sp.getZ() - oz, 1, 0, 0, 0, 0.01);
            }
        }

        // 3. Active Final Form: Keyblade Storm orbiting damage rings
        Integer remaining = KEYBLADE_STORM_TICKS.get(sp.getUUID());
        if (remaining != null) {
            if (remaining <= 0 || !sp.isAlive() || !isDualWieldingOathOblivion(sp)) {
                KEYBLADE_STORM_TICKS.remove(sp.getUUID());
            } else {
                KEYBLADE_STORM_TICKS.put(sp.getUUID(), remaining - 1);
                stepKeybladeStorm(sl, sp, remaining);
            }
        }

        // Periodic cleanup of disconnected/stale UUIDs
        if (sp.tickCount % 600 == 0 && TWIN_SLASH_LAST_TICK.size() > 64) {
            long cutoff = sl.getGameTime() - 200L;
            Iterator<Map.Entry<UUID, Long>> it = TWIN_SLASH_LAST_TICK.entrySet().iterator();
            while (it.hasNext()) {
                if (it.next().getValue() < cutoff) {
                    it.remove();
                }
            }
        }
    }

    private static void spawnGlideTrail(ServerLevel sl, ServerPlayer sp, GlideTier tier) {
        double rad = Math.toRadians(sp.getYRot());
        double rightX = Math.cos(rad);
        double rightZ = Math.sin(rad);
        double backX = sp.getX() + Math.sin(rad) * 0.45D;
        double backZ = sp.getZ() - Math.cos(rad) * 0.45D;
        double py = sp.getY() + 0.85D;

        switch (tier) {
            case OATHKEEPER_GLIDE -> {
                sl.sendParticles(ParticleTypes.END_ROD, backX, py, backZ, 2, 0.25D, 0.12D, 0.25D, 0.01D);
                if (sp.tickCount % 2 == 0) {
                    sl.sendParticles(ParticleTypes.CLOUD, backX, py - 0.25D, backZ, 1, 0.2D, 0.05D, 0.2D, 0.01D);
                }
            }
            case ULTIMA_SUPERGLIDE -> {
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, backX, py, backZ, 2, 0.3D, 0.12D, 0.3D, 0.02D);
                sl.sendParticles(ParticleTypes.END_ROD, backX, py + 0.1D, backZ, 2, 0.25D, 0.1D, 0.25D, 0.01D);
            }
            case TWILIGHT_SUPERGLIDE -> {
                // Twin Light (right wing) + Darkness (left wing) ribbons!
                sl.sendParticles(ParticleTypes.END_ROD, backX + rightX * 0.55D, py, backZ + rightZ * 0.55D, 2, 0.1D, 0.08D, 0.1D, 0.01D);
                sl.sendParticles(ParticleTypes.FLAME, backX + rightX * 0.55D, py - 0.1D, backZ + rightZ * 0.55D, 1, 0.08D, 0.05D, 0.08D, 0.01D);
                sl.sendParticles(ParticleTypes.WITCH, backX - rightX * 0.55D, py, backZ - rightZ * 0.55D, 2, 0.12D, 0.08D, 0.12D, 0.02D);
                sl.sendParticles(ParticleTypes.PORTAL, backX - rightX * 0.55D, py - 0.1D, backZ - rightZ * 0.55D, 2, 0.12D, 0.08D, 0.12D, 0.08D);
            }
            case NONE -> {}
        }
    }

    private static void stepKeybladeStorm(ServerLevel sl, ServerPlayer sp, int remaining) {
        // Orbiting Light + Dark blades ring visual every 2 ticks
        if (remaining % 2 == 0) {
            double baseAngle = (100 - remaining) * 0.42D;
            for (int arm = 0; arm < 4; arm++) {
                double a = baseAngle + arm * (Math.PI / 2.0D);
                double r = 4.0D;
                double px = sp.getX() + Math.cos(a) * r;
                double pz = sp.getZ() + Math.sin(a) * r;
                double py = sp.getY() + 1.0D + Math.sin(baseAngle * 2.0D + arm) * 0.4D;
                if (arm % 2 == 0) {
                    sl.sendParticles(ParticleTypes.END_ROD, px, py, pz, 2, 0.12, 0.12, 0.12, 0.02);
                    sl.sendParticles(ParticleTypes.FLAME, px, py, pz, 1, 0.08, 0.08, 0.08, 0.01);
                } else {
                    sl.sendParticles(ParticleTypes.WITCH, px, py, pz, 2, 0.15, 0.15, 0.15, 0.03);
                    sl.sendParticles(ParticleTypes.PORTAL, px, py, pz, 2, 0.15, 0.15, 0.15, 0.12);
                }
            }
        }

        // Pulse AOE damage every 10 ticks (0.5s)
        if (remaining % 10 == 0) {
            AABB box = AABB.ofSize(sp.position(), 15.0D, 6.0D, 15.0D);
            List<LivingEntity> hostiles = sl.getEntitiesOfClass(
                    LivingEntity.class,
                    box,
                    e -> e.isAlive() && e instanceof Enemy && e.position().distanceToSqr(sp.position()) <= 56.25D
            );
            for (LivingEntity mob : hostiles) {
                mob.hurtServer(sl, sl.damageSources().indirectMagic(sp, sp), 6.0F);
                mob.igniteForSeconds(2.0F);
                mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1));
                Vec3 away = mob.position().subtract(sp.position());
                Vec3 push = away.horizontalDistanceSqr() > 0.001 ? away.normalize().scale(0.65D) : new Vec3(0.5, 0, 0);
                mob.push(push.x, 0.25D, push.z);
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK, mob.getX(), mob.getY() + mob.getBbHeight() * 0.5D, mob.getZ(), 1, 0, 0, 0, 0);
            }
            if (!hostiles.isEmpty()) {
                sl.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 1.3F);
                sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 1.6F);
            }
        }
    }
}
