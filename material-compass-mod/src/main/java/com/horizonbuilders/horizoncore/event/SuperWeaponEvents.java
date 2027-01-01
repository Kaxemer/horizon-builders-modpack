package com.horizonbuilders.horizoncore.event;

import com.horizonbuilders.horizoncore.HorizonConfig;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Tick scheduler for reusable Endgame Super Weapons:
 * - Orbital Strike Cannon (2-second sky laser lock-on -> Nuke Crater, OSC Vertical Stab Bore, or Tactical No-Grief)
 * - Wither Railgun Cannon (staggered 5-skull Wither Salvo)
 * - Hyper-Velocity Pearl & Mob Cannon (supersonic zero-gravity warp pearl, launched mob projectile, gravity vortex)
 */
public class SuperWeaponEvents {
    public enum OrbitalMode {
        NUKE,
        STAB,
        TACTICAL
    }

    private static final class OrbitalStrikeTask {
        final ResourceKey<Level> dimension;
        final UUID ownerId;
        final Vec3 target;
        final OrbitalMode mode;
        final boolean bossAttack;
        int ticksRemaining;

        OrbitalStrikeTask(ResourceKey<Level> dimension, UUID ownerId, Vec3 target, OrbitalMode mode, int delayTicks, boolean bossAttack) {
            this.dimension = dimension;
            this.ownerId = ownerId;
            this.target = target;
            this.mode = mode;
            this.bossAttack = bossAttack;
            this.ticksRemaining = delayTicks;
        }
    }

    private static final class WitherSalvoTask {
        final ResourceKey<Level> dimension;
        final UUID ownerId;
        int shotsLeft;
        int tickCooldown;

        WitherSalvoTask(ResourceKey<Level> dimension, UUID ownerId, int shots) {
            this.dimension = dimension;
            this.ownerId = ownerId;
            this.shotsLeft = shots;
            this.tickCooldown = 0;
        }
    }

    private static final class WarpPearlTask {
        final ResourceKey<Level> dimension;
        final UUID ownerId;
        Vec3 pos;
        final Vec3 stepVel;
        int ticksLeft;
        final boolean vortexOnHit;

        WarpPearlTask(ResourceKey<Level> dimension, UUID ownerId, Vec3 start, Vec3 dir, double speedPerTick, int maxTicks, boolean vortexOnHit) {
            this.dimension = dimension;
            this.ownerId = ownerId;
            this.pos = start;
            this.stepVel = dir.normalize().scale(speedPerTick);
            this.ticksLeft = maxTicks;
            this.vortexOnHit = vortexOnHit;
        }
    }

    private static final class MobPearlBarrageTask {
        final ResourceKey<Level> dimension;
        final UUID ownerId;
        final Vec3 target;
        final String mobId;
        int lockTicksRemaining;
        int pearlsRemaining;
        int dropCooldown;

        MobPearlBarrageTask(ResourceKey<Level> dimension, UUID ownerId, Vec3 target, String mobId, int pearlCount) {
            this.dimension = dimension;
            this.ownerId = ownerId;
            this.target = target;
            this.mobId = mobId;
            this.lockTicksRemaining = 26;
            this.pearlsRemaining = pearlCount;
            this.dropCooldown = 0;
        }
    }

    private static final class GravityVortexTask {
        final ResourceKey<Level> dimension;
        final UUID ownerId;
        final Vec3 center;
        int ticksLeft;

        GravityVortexTask(ResourceKey<Level> dimension, UUID ownerId, Vec3 center, int durationTicks) {
            this.dimension = dimension;
            this.ownerId = ownerId;
            this.center = center;
            this.ticksLeft = durationTicks;
        }
    }

    private static final List<OrbitalStrikeTask> ORBITAL_TASKS = new ArrayList<>();
    private static final List<WitherSalvoTask> WITHER_SALVOS = new ArrayList<>();
    private static final List<WarpPearlTask> WARP_PEARLS = new ArrayList<>();
    private static final List<MobPearlBarrageTask> MOB_PEARL_BARRAGES = new ArrayList<>();
    private static final List<GravityVortexTask> VORTEX_TASKS = new ArrayList<>();

    public static void scheduleOrbitalStrike(ServerLevel level, ServerPlayer owner, Vec3 target, OrbitalMode mode) {
        ORBITAL_TASKS.add(new OrbitalStrikeTask(level.dimension(), owner.getUUID(), target, mode, 40, false));
    }

    public static void scheduleBossOrbitalStrike(ServerLevel level, Vec3 target) {
        ORBITAL_TASKS.add(new OrbitalStrikeTask(level.dimension(), null, target, OrbitalMode.TACTICAL, 32, true));
    }

    public static void scheduleWitherSalvo(ServerLevel level, ServerPlayer owner, int shots) {
        WITHER_SALVOS.add(new WitherSalvoTask(level.dimension(), owner.getUUID(), shots));
    }

    public static void launchQuantumPearl(ServerLevel level, ServerPlayer owner, Vec3 start, Vec3 dir, boolean vortexOnHit) {
        // 16 blocks/tick * 16 ticks = 256-block supersonic zero-gravity warp range!
        WARP_PEARLS.add(new WarpPearlTask(level.dimension(), owner.getUUID(), start, dir, 16.0D, 16, vortexOnHit));
    }

    public static void scheduleMobPearlBarrage(ServerLevel level, ServerPlayer owner, Vec3 target, String mobId, int pearlCount) {
        MOB_PEARL_BARRAGES.add(new MobPearlBarrageTask(level.dimension(), owner.getUUID(), target, mobId, pearlCount));
    }

    public static boolean canDestroyBlocks() {
        return HorizonConfig.SUPER_WEAPONS_ALLOW_BLOCK_DESTRUCTION.get();
    }

    public static float damageScale() {
        return HorizonConfig.SUPER_WEAPONS_DAMAGE_MULTIPLIER.get().floatValue();
    }

    public static int scaleCooldown(int baseTicks) {
        return Math.max(5, Math.round(baseTicks * HorizonConfig.SUPER_WEAPONS_COOLDOWN_MULTIPLIER.get().floatValue()));
    }

    public static boolean isBreakableForSuperWeapon(ServerLevel level, BlockPos pos) {
        if (com.horizonbuilders.horizoncore.world.TwilightTownEvents.isIndestructibleSanctuary(level, pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        if (state.is(Blocks.BEDROCK)
                || state.is(Blocks.END_PORTAL)
                || state.is(Blocks.END_PORTAL_FRAME)
                || state.is(Blocks.NETHER_PORTAL)
                || state.is(Blocks.BARRIER)
                || state.is(Blocks.COMMAND_BLOCK)) {
            return false;
        }
        return state.getDestroySpeed(level, pos) >= 0.0F;
    }

    @SubscribeEvent
    public void onServerTickPost(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        tickOrbitalStrikes(server);
        tickWitherSalvos(server);
        tickWarpPearls(server);
        tickMobPearlBarrages(server);
        tickGravityVortices(server);
    }

    private void tickOrbitalStrikes(MinecraftServer server) {
        Iterator<OrbitalStrikeTask> it = ORBITAL_TASKS.iterator();
        while (it.hasNext()) {
            OrbitalStrikeTask task = it.next();
            ServerLevel level = server.getLevel(task.dimension);
            if (level == null) {
                it.remove();
                continue;
            }
            task.ticksRemaining--;

            double tx = task.target.x;
            double ty = task.target.y;
            double tz = task.target.z;

            if (task.ticksRemaining > 0) {
                // Intensifying sky-to-ground orbital targeting laser & shrinking ring
                float progress = 1.0F - (task.ticksRemaining / 40.0F);
                double ringRadius = Math.max(0.8D, (1.0D - progress) * 8.0D);
                int beamStep = task.ticksRemaining < 12 ? 1 : 2;
                for (int dy = 0; dy <= 88; dy += beamStep) {
                    level.sendParticles(ParticleTypes.END_ROD, tx, ty + dy, tz, 1, 0.08, 0.08, 0.08, 0.0);
                    if (task.ticksRemaining < 15 && dy % 3 == 0) {
                        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, tx, ty + dy, tz, 2, 0.35, 0.1, 0.35, 0.01);
                    }
                }
                for (int a = 0; a < 16; a++) {
                    double ang = (a / 16.0D) * Math.PI * 2.0D + progress * 4.0D;
                    double rx = tx + Math.cos(ang) * ringRadius;
                    double rz = tz + Math.sin(ang) * ringRadius;
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, rx, ty + 0.4D, rz, 1, 0.0, 0.05, 0.0, 0.02);
                }
                if (task.ticksRemaining % 8 == 0) {
                    level.playSound(null, BlockPos.containing(task.target),
                            SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS,
                            1.8F, 0.8F + progress * 1.2F);
                }
                continue;
            }

            // DETONATION!
            it.remove();
            ServerPlayer owner = task.ownerId != null ? server.getPlayerList().getPlayer(task.ownerId) : null;
            detonateOrbitalStrike(level, owner, task.target, task.mode, task.bossAttack);
        }
    }

    private void detonateOrbitalStrike(ServerLevel level, ServerPlayer owner, Vec3 target, OrbitalMode mode, boolean bossAttack) {
        double tx = target.x;
        double ty = target.y;
        double tz = target.z;
        boolean destroy = !bossAttack && canDestroyBlocks() && mode != OrbitalMode.TACTICAL;
        float dmgMult = damageScale();

        // Blinding sky-to-ground plasma lance & thunderbolt
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.snapTo(tx, ty, tz, 0.0F, 0.0F);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        level.playSound(null, BlockPos.containing(target), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.0F, 0.55F);
        level.playSound(null, BlockPos.containing(target), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 3.5F, 0.45F);

        for (int dy = 0; dy <= 95; dy += 2) {
            level.sendParticles(ParticleTypes.SONIC_BOOM, tx, ty + dy, tz, 1, 0.0, 0.0, 0.0, 0.0);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, tx, ty + dy, tz, 1, 0.4, 0.4, 0.4, 0.0);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, tx, ty + dy, tz, 6, 0.9, 0.5, 0.9, 0.05);
        }

        if (bossAttack) {
            // Fair dodgeable mini-orbital strike called by Architect Prime (zero arena grief)
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, tx, ty + 2.0D, tz, 4, 2.0, 1.0, 2.0, 0.0);
            damageAndLaunchEntities(level, null, target, 5.5D, 14.0F, 1.0D, 0.55D);
            return;
        }

        if (mode == OrbitalMode.NUKE) {
            // Giant Orbital Crater + Ring Shockwave Explosions
            if (destroy) {
                level.explode(owner, tx, ty + 1.0D, tz, 9.0F, false, Level.ExplosionInteraction.TNT);
                for (int i = 0; i < 6; i++) {
                    double ang = (i / 6.0D) * Math.PI * 2.0D;
                    double rx = tx + Math.cos(ang) * 5.5D;
                    double rz = tz + Math.sin(ang) * 5.5D;
                    level.explode(owner, rx, ty - 1.5D, rz, 6.0F, false, Level.ExplosionInteraction.TNT);
                }
            } else {
                level.explode(owner, tx, ty + 1.0D, tz, 6.0F, false, Level.ExplosionInteraction.NONE);
            }
            // Mushroom plume cloud
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, tx, ty + 6.0D, tz, 12, 4.5, 3.0, 4.5, 0.0);
            level.sendParticles(ParticleTypes.FLAME, tx, ty + 3.0D, tz, 120, 5.5, 2.5, 5.5, 0.22);

            damageAndLaunchEntities(level, owner, target, 15.0D, 80.0F * dmgMult, 2.2D, 1.1D);
        } else if (mode == OrbitalMode.STAB) {
            // Classic OSC "Stab Shot": Precision 5x5 vertical bore drilling 48 blocks straight down!
            BlockPos center = BlockPos.containing(tx, ty, tz);
            if (destroy) {
                int minY = Math.max(level.getMinY() + 2, center.getY() - 48);
                BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
                for (int y = center.getY() + 3; y >= minY; y--) {
                    for (int dx = -2; dx <= 2; dx++) {
                        for (int dz = -2; dz <= 2; dz++) {
                            if (dx * dx + dz * dz > 5) {
                                continue;
                            }
                            cursor.set(center.getX() + dx, y, center.getZ() + dz);
                            if (isBreakableForSuperWeapon(level, cursor)) {
                                level.setBlock(cursor, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                            }
                        }
                    }
                    if (y % 6 == 0) {
                        level.sendParticles(ParticleTypes.SONIC_BOOM, tx, y, tz, 1, 0.0, 0.0, 0.0, 0.0);
                    }
                }
            }
            level.explode(owner, tx, ty, tz, 4.0F, false, Level.ExplosionInteraction.NONE);
            // Massive vertical piercing damage along the entire bore shaft
            AABB shaftBox = new AABB(tx - 4.5D, ty - 50.0D, tz - 4.5D, tx + 4.5D, ty + 16.0D, tz + 4.5D);
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, shaftBox, e -> e.isAlive() && e != owner)) {
                entity.hurtServer(level, owner != null ? level.damageSources().indirectMagic(owner, owner) : level.damageSources().magic(), 120.0F * dmgMult);
                entity.setRemainingFireTicks(120);
            }
        } else {
            // Tactical Strike: Zero block grief, colossal 13-block boss-melting shockwave!
            level.explode(owner, tx, ty + 1.0D, tz, 5.0F, false, Level.ExplosionInteraction.NONE);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, tx, ty + 2.0D, tz, 8, 3.5, 1.5, 3.5, 0.0);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, tx, ty + 1.5D, tz, 90, 4.5, 1.5, 4.5, 0.18);
            damageAndLaunchEntities(level, owner, target, 13.0D, 90.0F * dmgMult, 1.8D, 0.9D);
        }
    }

    private void tickWitherSalvos(MinecraftServer server) {
        Iterator<WitherSalvoTask> it = WITHER_SALVOS.iterator();
        while (it.hasNext()) {
            WitherSalvoTask task = it.next();
            ServerLevel level = server.getLevel(task.dimension);
            ServerPlayer owner = server.getPlayerList().getPlayer(task.ownerId);
            if (level == null || owner == null || !owner.isAlive() || task.shotsLeft <= 0) {
                it.remove();
                continue;
            }
            if (task.tickCooldown > 0) {
                task.tickCooldown--;
                continue;
            }
            int shotIdx = 5 - task.shotsLeft;
            double spread = (shotIdx - 2) * 0.06D;
            Vec3 look = owner.getLookAngle();
            Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
            Vec3 dir = look.add(right.scale(spread)).normalize();
            boolean blue = (shotIdx == 2); // Center skull is a high-power Blue Wither Skull!
            spawnRailgunWitherSkull(level, owner, dir, blue, 2.4D);

            task.shotsLeft--;
            task.tickCooldown = 2;
            if (task.shotsLeft <= 0) {
                it.remove();
            }
        }
    }

    public static void spawnRailgunWitherSkull(
            ServerLevel level,
            ServerPlayer owner,
            Vec3 dir,
            boolean dangerousBlue,
            double speed
    ) {
        Vec3 eye = owner.getEyePosition().add(dir.scale(1.2D));
        WitherSkull skull = new WitherSkull(level, owner, dir.scale(0.1D));
        skull.setPos(eye.x, eye.y, eye.z);
        skull.setDangerous(dangerousBlue);
        skull.setDeltaMovement(dir.scale(speed));
        level.addFreshEntity(skull);

        level.playSound(null, owner.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 1.1F, dangerousBlue ? 0.75F : 1.05F);
        level.sendParticles(
                dangerousBlue ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.LARGE_SMOKE,
                eye.x, eye.y, eye.z, 10, 0.25, 0.25, 0.25, 0.05
        );
    }

    private void tickWarpPearls(MinecraftServer server) {
        Iterator<WarpPearlTask> it = WARP_PEARLS.iterator();
        while (it.hasNext()) {
            WarpPearlTask task = it.next();
            ServerLevel level = server.getLevel(task.dimension);
            ServerPlayer owner = server.getPlayerList().getPlayer(task.ownerId);
            if (level == null || owner == null || !owner.isAlive()) {
                it.remove();
                continue;
            }

            Vec3 next = task.pos.add(task.stepVel);
            BlockHitResult hit = level.clip(new ClipContext(
                    task.pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner
            ));

            // Draw quantum beam rings along this tick's supersonic path
            Vec3 end = hit.getType() != HitResult.Type.MISS ? hit.getLocation() : next;
            for (int s = 0; s <= 4; s++) {
                Vec3 pt = task.pos.lerp(end, s / 4.0D);
                level.sendParticles(ParticleTypes.PORTAL, pt.x, pt.y, pt.z, 4, 0.15, 0.15, 0.15, 0.02);
                level.sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 1, 0.05, 0.05, 0.05, 0.0);
            }

            task.ticksLeft--;
            if (hit.getType() != HitResult.Type.MISS || task.ticksLeft <= 0) {
                it.remove();
                if (task.vortexOnHit) {
                    VORTEX_TASKS.add(new GravityVortexTask(task.dimension, task.ownerId, end, 60));
                    level.playSound(null, BlockPos.containing(end), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.0F, 1.5F);
                } else {
                    Vec3 land = hit.getType() != HitResult.Type.MISS
                            ? hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i()).scale(0.85D))
                            : end;
                    owner.teleportTo(level, land.x, land.y, land.z, Set.of(), owner.getYRot(), owner.getXRot(), false);
                    owner.resetFallDistance();
                    level.playSound(null, BlockPos.containing(land), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.2F, 1.2F);
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, land.x, land.y + 1.0D, land.z, 45, 0.7, 0.9, 0.7, 0.12);
                    int dist = (int) Math.round(owner.position().distanceTo(task.pos));
                    owner.sendOverlayMessage(
                            Component.literal("✦ QUANTUM PEARL WARP! (" + Math.max(dist, 1) + "m)")
                                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
                    );
                }
                continue;
            }
            task.pos = next;
        }
    }

    private void tickMobPearlBarrages(MinecraftServer server) {
        Iterator<MobPearlBarrageTask> it = MOB_PEARL_BARRAGES.iterator();
        while (it.hasNext()) {
            MobPearlBarrageTask task = it.next();
            ServerLevel level = server.getLevel(task.dimension);
            if (level == null) {
                it.remove();
                continue;
            }
            double tx = task.target.x;
            double ty = task.target.y;
            double tz = task.target.z;

            // Phase 1: 1.3s Purple/Cyan Orbital Pearl Lock-On Laser
            if (task.lockTicksRemaining > 0) {
                task.lockTicksRemaining--;
                float progress = 1.0F - (task.lockTicksRemaining / 26.0F);
                double ringR = Math.max(1.2D, (1.0D - progress) * 7.0D);
                for (int dy = 0; dy <= 70; dy += 2) {
                    level.sendParticles(ParticleTypes.PORTAL, tx, ty + dy, tz, 2, 0.25, 0.2, 0.25, 0.04);
                    if (dy % 4 == 0) {
                        level.sendParticles(ParticleTypes.END_ROD, tx, ty + dy, tz, 1, 0.08, 0.08, 0.08, 0.0);
                    }
                }
                for (int a = 0; a < 14; a++) {
                    double ang = (a / 14.0D) * Math.PI * 2.0D + progress * 3.5D;
                    level.sendParticles(ParticleTypes.WITCH, tx + Math.cos(ang) * ringR, ty + 0.5D, tz + Math.sin(ang) * ringR, 1, 0.0, 0.05, 0.0, 0.01);
                }
                if (task.lockTicksRemaining % 7 == 0) {
                    level.playSound(null, BlockPos.containing(task.target),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 0.9F + progress * 0.9F);
                }
                continue;
            }

            // Phase 2: Rain down 8 Quantum Ender Pearls from orbit (1 every 2 ticks) materializing the loaded mob!
            if (task.dropCooldown > 0) {
                task.dropCooldown--;
                continue;
            }
            if (task.pearlsRemaining <= 0) {
                it.remove();
                continue;
            }

            int idx = 8 - task.pearlsRemaining;
            double ang = (idx / 8.0D) * Math.PI * 2.0D;
            double dist = (idx == 0) ? 0.0D : (3.2D + (idx % 2) * 2.2D);
            double px = tx + Math.cos(ang) * dist;
            double pz = tz + Math.sin(ang) * dist;
            double py = ty + 0.4D;

            // Vertical orbital pearl descent trail straight from the sky!
            for (int dy = 0; dy <= 52; dy += 2) {
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, px, py + dy, pz, 2, 0.12, 0.15, 0.12, 0.02);
                if (dy % 6 == 0) {
                    level.sendParticles(ParticleTypes.END_ROD, px, py + dy, pz, 1, 0.05, 0.05, 0.05, 0.0);
                }
            }
            level.sendParticles(ParticleTypes.PORTAL, px, py + 0.8D, pz, 35, 0.6, 0.7, 0.6, 0.14);
            level.sendParticles(ParticleTypes.EXPLOSION, px, py + 0.6D, pz, 1, 0.2, 0.2, 0.2, 0.0);
            level.playSound(null, BlockPos.containing(px, py, pz), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.3F, 1.15F + (idx * 0.06F));

            // Materialize the loaded mob right at the pearl's orbital impact!
            Identifier id = Identifier.tryParse(task.mobId);
            Optional<EntityType<?>> typeOpt = id != null ? BuiltInRegistries.ENTITY_TYPE.getOptional(id) : Optional.empty();
            if (typeOpt.isPresent()) {
                Entity spawned = typeOpt.get().create(level, EntitySpawnReason.TRIGGERED);
                if (spawned != null) {
                    spawned.snapTo(px, py + 0.2D, pz, (float) Math.toDegrees(ang), 0.0F);
                    level.addFreshEntity(spawned);
                }
            }

            task.pearlsRemaining--;
            task.dropCooldown = 2;
            if (task.pearlsRemaining <= 0) {
                it.remove();
            }
        }
    }

    private void tickGravityVortices(MinecraftServer server) {
        Iterator<GravityVortexTask> it = VORTEX_TASKS.iterator();
        while (it.hasNext()) {
            GravityVortexTask task = it.next();
            ServerLevel level = server.getLevel(task.dimension);
            if (level == null) {
                it.remove();
                continue;
            }
            task.ticksLeft--;
            ServerPlayer owner = server.getPlayerList().getPlayer(task.ownerId);
            Vec3 c = task.center;

            // Swirling singularity visuals
            double angle = task.ticksLeft * 0.45D;
            for (int arm = 0; arm < 3; arm++) {
                double a = angle + arm * (Math.PI * 2.0D / 3.0D);
                double r = 1.5D + (task.ticksLeft % 10) * 0.3D;
                level.sendParticles(ParticleTypes.WITCH, c.x + Math.cos(a) * r, c.y + 1.0D, c.z + Math.sin(a) * r, 2, 0.1, 0.1, 0.1, 0.01);
            }
            level.sendParticles(ParticleTypes.PORTAL, c.x, c.y + 1.0D, c.z, 8, 0.8, 0.8, 0.8, 0.15);

            AABB pullBox = new AABB(c, c).inflate(11.0D);
            List<LivingEntity> mobs = level.getEntitiesOfClass(LivingEntity.class, pullBox, e -> e.isAlive() && e != owner);
            if (task.ticksLeft > 0) {
                for (LivingEntity mob : mobs) {
                    Vec3 pull = c.add(0, 1.2D, 0).subtract(mob.position());
                    double len = pull.length();
                    if (len > 0.4D) {
                        Vec3 v = pull.scale(0.32D / len);
                        mob.setDeltaMovement(v.x, v.y + 0.08D, v.z);
                    }
                    if (task.ticksLeft % 10 == 0) {
                        mob.hurtServer(level, owner != null ? level.damageSources().indirectMagic(owner, owner) : level.damageSources().magic(), 5.0F * damageScale());
                    }
                }
            } else {
                // Final collapse blast launching all trapped mobs sky-high!
                it.remove();
                level.playSound(null, BlockPos.containing(c), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0F, 1.2F);
                level.sendParticles(ParticleTypes.SONIC_BOOM, c.x, c.y + 1.0D, c.z, 3, 1.0, 1.0, 1.0, 0.0);
                for (LivingEntity mob : mobs) {
                    mob.hurtServer(level, owner != null ? level.damageSources().indirectMagic(owner, owner) : level.damageSources().magic(), 28.0F * damageScale());
                    mob.push(0.0D, 1.65D, 0.0D);
                }
            }
        }
    }

    public static void damageAndLaunchEntities(
            ServerLevel level,
            ServerPlayer owner,
            Vec3 center,
            double radius,
            float damage,
            double horizontalKnockback,
            double verticalLift
    ) {
        AABB box = new AABB(center, center).inflate(radius);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != owner)) {
            double dist = entity.position().distanceTo(center);
            if (dist > radius) {
                continue;
            }
            float falloff = (float) Math.max(0.35D, 1.0D - (dist / (radius * 1.25D)));
            entity.hurtServer(
                    level,
                    owner != null ? level.damageSources().indirectMagic(owner, owner) : level.damageSources().magic(),
                    damage * falloff
            );
            Vec3 away = entity.position().subtract(center);
            double len = Math.max(0.1D, away.horizontalDistance());
            entity.push((away.x / len) * horizontalKnockback * falloff, verticalLift * falloff, (away.z / len) * horizontalKnockback * falloff);
            entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
        }
    }
}
