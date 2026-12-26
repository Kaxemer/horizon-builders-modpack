package com.horizonbuilders.horizoncore.item;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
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
 * Soulslike Boss Weapon item with crisp vanilla sword combat (#minecraft:swords — fully enchantable),
 * signature on-hit passive effects (Bleed, Soul Siphon, Chain Lightning, Frostmoon, Hellfire),
 * and Right-Click Weapon Arts!
 */
public class SoulslikeWeaponItem extends Item {
    private static final Map<UUID, Integer> BLEED_STACKS = new HashMap<>();
    private final SoulslikeWeaponType type;

    public SoulslikeWeaponItem(SoulslikeWeaponType type, Properties properties) {
        super(properties.sword(type.material, type.attackDamageBaseline, type.attackSpeedBaseline));
        this.type = type;
    }

    public SoulslikeWeaponType getWeaponType() {
        return type;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.postHurtEnemy(stack, target, attacker);
        if (!(attacker instanceof Player player) || player.level().isClientSide() || !(player.level() instanceof ServerLevel sl)) {
            return;
        }

        switch (type) {
            case MOONLIGHT_GREATSWORD -> {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 0));
                boolean moonlightActive = sl.isDarkOutside() || sl.dimension().equals(Level.END);
                if (moonlightActive) {
                    target.hurtServer(sl, sl.damageSources().indirectMagic(player, player), 2.5F);
                    sl.sendParticles(ParticleTypes.GLOW, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 6, 0.35, 0.3, 0.35, 0.04);
                }
            }
            case CRUCIBLE_GREATSWORD -> {
                target.igniteForSeconds(5.0F);
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 80, 0, false, false, true));
                sl.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 8, 0.35, 0.35, 0.35, 0.04);
            }
            case BLOODLUST_KATANA -> {
                int stacks = BLEED_STACKS.merge(target.getUUID(), 1, Integer::sum);
                if (stacks >= 3) {
                    BLEED_STACKS.remove(target.getUUID());
                    float bleedDmg = Math.max(4.0F, Math.min(18.0F, target.getMaxHealth() * 0.12F));
                    target.hurtServer(sl, sl.damageSources().magic(), bleedDmg);
                    player.heal(3.0F);
                    sl.sendParticles(ParticleTypes.CRIMSON_SPORE, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 24, 0.45, 0.45, 0.45, 0.12);
                    sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getY() + target.getBbHeight() * 0.7, target.getZ(), 8, 0.35, 0.3, 0.35, 0.1);
                    sl.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 0.75F);
                    player.sendOverlayMessage(
                            Component.literal("★ HEMORRHAGE! (+" + String.format("%.0f", bleedDmg) + " Bleed) ★")
                                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)
                    );
                } else {
                    sl.sendParticles(ParticleTypes.CRIMSON_SPORE, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 6, 0.25, 0.25, 0.25, 0.04);
                }
                if (BLEED_STACKS.size() > 256) {
                    BLEED_STACKS.clear();
                }
            }
            case DARKIN_SCYTHE -> {
                player.heal(1.5F);
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
                sl.sendParticles(ParticleTypes.SOUL, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 6, 0.3, 0.3, 0.3, 0.03);
            }
            case STORMBREAKER_HAMMER -> {
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
                Vec3 away = target.position().subtract(player.position());
                if (away.horizontalDistanceSqr() > 0.001D) {
                    Vec3 kb = away.normalize().scale(0.55D);
                    target.push(kb.x, 0.25D, kb.z);
                }
                if (sl.getRandom().nextFloat() < 0.25F) {
                    List<LivingEntity> nearby = findHostiles(sl, target.position(), 5.5D);
                    int chained = 0;
                    for (LivingEntity other : nearby) {
                        if (other == target || other == player) {
                            continue;
                        }
                        other.hurtServer(sl, sl.damageSources().lightningBolt(), 4.0F);
                        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, other.getX(), other.getY() + other.getBbHeight() * 0.5, other.getZ(), 10, 0.35, 0.35, 0.35, 0.08);
                        chained++;
                        if (chained >= 3) {
                            break;
                        }
                    }
                    if (chained > 0) {
                        sl.playSound(null, target.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.55F, 1.55F);
                    }
                }
            }
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide() && level instanceof ServerLevel sl) {
            int cooldown = type.cooldownTicks;
            switch (type) {
                case MOONLIGHT_GREATSWORD -> castMoonlightWave(sl, player);
                case CRUCIBLE_GREATSWORD -> {
                    castFlamePillarEruption(sl, player);
                    if (sl.dimension().equals(Level.NETHER)) {
                        cooldown = cooldown / 2;
                    }
                }
                case BLOODLUST_KATANA -> castCrimsonFlurryDash(sl, player);
                case DARKIN_SCYTHE -> castReapersWhirlwind(sl, player);
                case STORMBREAKER_HAMMER -> castCallOfTheStorm(sl, player);
            }

            player.getCooldowns().addCooldown(stack, cooldown);
            if (!player.getAbilities().instabuild) {
                stack.hurtAndBreak(2, player, hand);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Moonlight Greatsword: Wide 20-block piercing crescent arc of glowing cyan moonlight.
     */
    private void castMoonlightWave(ServerLevel sl, Player player) {
        Vec3 start = player.getEyePosition().add(0.0D, -0.2D, 0.0D);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 right = new Vec3(-look.z, 0.0D, look.x);
        if (right.lengthSqr() < 0.001D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            right = right.normalize();
        }

        Set<UUID> hitIds = new HashSet<>();
        for (int step = 2; step <= 20; step++) {
            Vec3 center = start.add(look.scale(step));
            BlockPos bp = BlockPos.containing(center);
            if (!sl.getBlockState(bp).isAir() && !sl.getBlockState(bp).canBeReplaced()) {
                sl.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 1, 0, 0, 0, 0);
                break;
            }
            // Wide horizontal crescent wave (-2.2 to +2.2 blocks wide)
            for (int w = -3; w <= 3; w++) {
                double offset = w * 0.65D;
                double curveBack = Math.abs(w) * 0.22D;
                Vec3 pt = center.add(right.scale(offset)).subtract(look.scale(curveBack));
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pt.x, pt.y, pt.z, 1, 0.06, 0.06, 0.06, 0.01);
                if (w % 2 == 0) {
                    sl.sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 1, 0.08, 0.08, 0.08, 0.01);
                }
            }

            for (LivingEntity mob : findHostiles(sl, center, 2.6D)) {
                if (mob != player && hitIds.add(mob.getUUID())) {
                    mob.hurtServer(sl, sl.damageSources().indirectMagic(player, player), 13.0F);
                    mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 1));
                    mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
                    mob.push(look.x * 0.55D, 0.25D, look.z * 0.55D);
                }
            }
        }

        sl.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.0F, 1.35F);
        sl.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.25F);
        player.sendOverlayMessage(
                Component.literal("✦ MOONLIGHT WAVE!" + (hitIds.isEmpty() ? "" : " (" + hitIds.size() + " struck!)"))
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
        );
    }

    /**
     * Crucible Greatsword: 14-block line of 7 erupting Hellfire Pillars (half cooldown in The Nether!).
     */
    private void castFlamePillarEruption(ServerLevel sl, Player player) {
        Vec3 origin = player.position();
        Vec3 flatLook = new Vec3(player.getLookAngle().x, 0.0D, player.getLookAngle().z);
        if (flatLook.lengthSqr() < 0.001D) {
            flatLook = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            flatLook = flatLook.normalize();
        }

        Set<UUID> hitIds = new HashSet<>();
        for (int p = 1; p <= 7; p++) {
            Vec3 pillarPos = origin.add(flatLook.scale(p * 2.0D));
            for (int y = 0; y <= 4; y++) {
                sl.sendParticles(ParticleTypes.FLAME, pillarPos.x, pillarPos.y + y * 0.75D, pillarPos.z, 8, 0.4D, 0.3D, 0.4D, 0.04D);
                sl.sendParticles(ParticleTypes.LAVA, pillarPos.x, pillarPos.y + y * 0.5D, pillarPos.z, 2, 0.3D, 0.2D, 0.3D, 0.02D);
            }
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pillarPos.x, pillarPos.y + 3.2D, pillarPos.z, 3, 0.3D, 0.2D, 0.3D, 0.03D);

            for (LivingEntity mob : findHostiles(sl, pillarPos.add(0.0D, 1.2D, 0.0D), 2.3D)) {
                if (mob != player && hitIds.add(mob.getUUID())) {
                    mob.igniteForSeconds(6.0F);
                    mob.hurtServer(sl, sl.damageSources().inFire(), 14.0F);
                    mob.push(flatLook.x * 0.4D, 0.65D, flatLook.z * 0.4D);
                }
            }
        }

        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0, false, false, true));
        sl.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.15F, 0.75F);
        sl.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.75F, 1.15F);
        player.sendOverlayMessage(
                Component.literal("✦ FLAME PILLAR ERUPTION!" + (sl.dimension().equals(Level.NETHER) ? " [NETHER SURGE]" : ""))
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
        );
    }

    /**
     * Bloodlust Katana: 9-block shadow-crimson flurry lunge that slices every foe along the path & builds Bleed.
     */
    private void castCrimsonFlurryDash(ServerLevel sl, Player player) {
        Vec3 start = player.position();
        Vec3 look = player.getLookAngle().normalize();

        Vec3 safeDest = start;
        Set<UUID> hitIds = new HashSet<>();
        for (int step = 1; step <= 9; step++) {
            Vec3 candidate = start.add(look.scale(step));
            BlockPos feet = BlockPos.containing(candidate);
            BlockPos head = feet.above();
            if (sl.getBlockState(feet).getCollisionShape(sl, feet).isEmpty()
                    && sl.getBlockState(head).getCollisionShape(sl, head).isEmpty()) {
                safeDest = new Vec3(candidate.x, feet.getY() + 0.05D, candidate.z);
                sl.sendParticles(ParticleTypes.CRIMSON_SPORE, candidate.x, candidate.y + 0.9D, candidate.z, 10, 0.35D, 0.35D, 0.35D, 0.08D);
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK, candidate.x, candidate.y + 1.0D, candidate.z, 1, 0.25D, 0.2D, 0.25D, 0.0D);

                for (LivingEntity mob : findHostiles(sl, candidate.add(0.0D, 0.8D, 0.0D), 2.5D)) {
                    if (mob != player && hitIds.add(mob.getUUID())) {
                        mob.hurtServer(sl, sl.damageSources().playerAttack(player), 11.0F);
                        int stacks = BLEED_STACKS.merge(mob.getUUID(), 1, Integer::sum);
                        if (stacks >= 3) {
                            BLEED_STACKS.remove(mob.getUUID());
                            float bleedDmg = Math.max(4.0F, Math.min(18.0F, mob.getMaxHealth() * 0.12F));
                            mob.hurtServer(sl, sl.damageSources().magic(), bleedDmg);
                            player.heal(3.0F);
                        }
                    }
                }
            } else {
                break;
            }
        }

        player.teleportTo(safeDest.x, safeDest.y, safeDest.z);
        player.resetFallDistance();
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 80, 1, false, false, true));

        sl.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.1F, 1.45F);
        sl.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7F, 1.55F);
        player.sendOverlayMessage(
                Component.literal("✦ CRIMSON FLURRY DASH!" + (hitIds.isEmpty() ? "" : " (" + hitIds.size() + " sliced!)"))
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)
        );
    }

    /**
     * Darkin Scythe: 6.5-block soul cyclone pulling foes inward, dealing Wither II & healing 2 HP per hit!
     */
    private void castReapersWhirlwind(ServerLevel sl, Player player) {
        Vec3 center = player.position();
        for (int i = 0; i < 36; i++) {
            double angle = (Math.PI * 2.0D * i) / 36.0D;
            double r = 2.5D + (i % 3) * 1.4D;
            double rx = center.x + Math.cos(angle) * r;
            double rz = center.z + Math.sin(angle) * r;
            sl.sendParticles(i % 2 == 0 ? ParticleTypes.SOUL : ParticleTypes.WITCH, rx, center.y + 1.0D, rz, 2, 0.15D, 0.3D, 0.15D, 0.04D);
        }
        sl.sendParticles(ParticleTypes.SWEEP_ATTACK, center.x, center.y + 1.1D, center.z, 8, 2.2D, 0.3D, 2.2D, 0.0D);

        int hits = 0;
        for (LivingEntity mob : findHostiles(sl, center, 6.5D)) {
            if (mob == player) {
                continue;
            }
            Vec3 pull = center.subtract(mob.position());
            if (pull.horizontalDistanceSqr() > 0.25D) {
                Vec3 dir = pull.normalize().scale(0.85D);
                mob.push(dir.x, 0.28D, dir.z);
            }
            mob.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
            mob.hurtServer(sl, sl.damageSources().magic(), 13.0F);
            hits++;
        }

        if (hits > 0) {
            player.heal(Math.min(12.0F, hits * 2.0F));
        }

        sl.playSound(null, player.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.9F, 0.8F);
        sl.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.1F, 0.75F);
        player.sendOverlayMessage(
                Component.literal("✦ REAPER'S WHIRLWIND!" + (hits > 0 ? " (Reaped " + hits + " souls!)" : ""))
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
        );
    }

    /**
     * Stormbreaker Hammer (Mjolnir): Calls down 3 thunderbolts along a 16-block arc with massive AOE shockwave!
     */
    private void castCallOfTheStorm(ServerLevel sl, Player player) {
        Vec3 origin = player.position();
        Vec3 flatLook = new Vec3(player.getLookAngle().x, 0.0D, player.getLookAngle().z);
        if (flatLook.lengthSqr() < 0.001D) {
            flatLook = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            flatLook = flatLook.normalize();
        }

        Set<UUID> hitIds = new HashSet<>();
        int[] distances = {5, 10, 15};
        for (int dist : distances) {
            Vec3 strikePos = origin.add(flatLook.scale(dist));
            LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(sl, EntitySpawnReason.TRIGGERED);
            if (bolt != null) {
                bolt.setPos(strikePos.x, strikePos.y, strikePos.z);
                bolt.setVisualOnly(true);
                sl.addFreshEntity(bolt);
            }
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, strikePos.x, strikePos.y + 1.0D, strikePos.z, 24, 1.4D, 1.2D, 1.4D, 0.12D);
            sl.sendParticles(ParticleTypes.EXPLOSION, strikePos.x, strikePos.y + 0.6D, strikePos.z, 2, 0.8D, 0.4D, 0.8D, 0.0D);

            for (LivingEntity mob : findHostiles(sl, strikePos, 4.2D)) {
                if (mob != player && hitIds.add(mob.getUUID())) {
                    mob.hurtServer(sl, sl.damageSources().lightningBolt(), 16.0F);
                    mob.push(flatLook.x * 0.5D, 0.72D, flatLook.z * 0.5D);
                }
            }
        }

        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 1, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 120, 0, false, false, true));
        sl.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.9F, 1.05F);
        player.sendOverlayMessage(
                Component.literal("★ CALL OF THE STORM!" + (hitIds.isEmpty() ? "" : " (" + hitIds.size() + " thunderstruck!)") + " ★")
                        .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)
        );
    }

    private static List<LivingEntity> findHostiles(ServerLevel sl, Vec3 center, double radius) {
        AABB box = new AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius
        );
        return sl.getEntitiesOfClass(
                LivingEntity.class,
                box,
                e -> e.isAlive() && e instanceof Enemy && e.position().distanceToSqr(center) <= radius * radius
        );
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay tooltipDisplay,
            Consumer<Component> tooltipAdder,
            TooltipFlag flag
    ) {
        tooltipAdder.accept(Component.literal("✦ Soulslike Boss Weapon").withStyle(ChatFormatting.GOLD));
        tooltipAdder.accept(Component.literal("Passive — " + type.passiveName + ": ").withStyle(type.accentColor, ChatFormatting.BOLD)
                .append(Component.literal(type.passiveDesc).withStyle(ChatFormatting.GRAY)));
        tooltipAdder.accept(Component.literal("Right-Click — " + type.artName + ": ").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)
                .append(Component.literal(type.artDesc).withStyle(ChatFormatting.GRAY)));
        tooltipAdder.accept(Component.literal(type.loreQuote).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
