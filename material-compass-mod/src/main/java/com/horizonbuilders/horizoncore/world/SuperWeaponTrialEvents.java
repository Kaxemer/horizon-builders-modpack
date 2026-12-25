package com.horizonbuilders.horizoncore.world;

import com.horizonbuilders.horizoncore.HorizonCoreMod;
import com.horizonbuilders.horizoncore.event.SuperWeaponEvents;
import com.horizonbuilders.horizoncore.world.SuperWeaponTrialData.TrialRelic;
import com.horizonbuilders.horizoncore.world.SuperWeaponTrialData.TrialState;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Manages the 4 unique world-limited Super Weapon Trials:
 * - Lazy arena generation when a player approaches within 110 blocks in that dimension
 * - Right-Click Altar boss summoning with custom ServerBossEvent boss bar & unique boss attack phases
 * - Strictly ONE of each Super Weapon awarded per world upon defeating its Guardian Boss
 * - /trials command showing coordinates & claim status across Overworld, Nether & The End
 */
public class SuperWeaponTrialEvents {
    private static final class ActiveTrial {
        final TrialRelic relic;
        final UUID bossId;
        final BlockPos altarPos;
        final ServerBossEvent bossBar;
        final List<UUID> minionIds = new ArrayList<>();
        int abilityTick = 0;
        int idleTicks = 0;
        boolean summonedHalfHpAdds = false;

        ActiveTrial(TrialRelic relic, UUID bossId, BlockPos altarPos, ServerBossEvent bossBar) {
            this.relic = relic;
            this.bossId = bossId;
            this.altarPos = altarPos;
            this.bossBar = bossBar;
        }
    }

    private final Map<TrialRelic, ActiveTrial> activeTrials = new EnumMap<>(TrialRelic.class);
    private int scanTickCounter = 0;

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        activeTrials.clear();
        ServerLevel overworld = event.getServer().overworld();
        if (overworld != null) {
            SuperWeaponTrialData data = SuperWeaponTrialData.get(overworld);
            data.ensureInitialized(overworld.getSeed());
            HorizonCoreMod.LOGGER.info("Initialized 4 unique Super Weapon Trials across Overworld, Nether & The End.");
        }
    }

    @SubscribeEvent
    public void onServerTickPost(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ServerLevel overworld = server.overworld();
        if (overworld == null) {
            return;
        }
        SuperWeaponTrialData data = SuperWeaponTrialData.get(overworld);
        data.ensureInitialized(overworld.getSeed());

        // 1. Lazily construct Trial Sanctums when any player approaches within 110 blocks in that dimension
        if (++scanTickCounter >= 20) {
            scanTickCounter = 0;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                for (TrialRelic relic : TrialRelic.values()) {
                    if (!player.level().dimension().equals(relic.dimension)) {
                        continue;
                    }
                    TrialState state = data.getState(relic);
                    if (state.built) {
                        continue;
                    }
                    double dx = player.getX() - state.x;
                    double dz = player.getZ() - state.z;
                    if (dx * dx + dz * dz <= 110.0D * 110.0D) {
                        ServerLevel dimLevel = (ServerLevel) player.level();
                        BlockPos altarPos = SuperWeaponTrialGenerator.buildTrialSanctum(dimLevel, relic, state.x, state.y, state.z);
                        data.markBuilt(relic, altarPos);
                        dimLevel.playSound(null, altarPos, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.0F, 1.2F);
                        player.sendSystemMessage(
                                Component.literal("✦ Discovered ")
                                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                                        .append(Component.literal(relic.trialName).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                                        .append(Component.literal(" at (" + altarPos.getX() + ", " + altarPos.getY() + ", " + altarPos.getZ() + ")! Right-click the central Altar to summon the Trial Guardian!").withStyle(ChatFormatting.GRAY))
                        );
                    }
                }
            }
        }

        // 2. Tick active Boss Fights (BossBar updates, phase abilities, and abandon reset)
        List<TrialRelic> toCleanup = new ArrayList<>();
        for (ActiveTrial trial : activeTrials.values()) {
            ServerLevel dimLevel = server.getLevel(trial.relic.dimension);
            if (dimLevel == null) {
                toCleanup.add(trial.relic);
                continue;
            }
            Entity rawBoss = dimLevel.getEntity(trial.bossId);
            if (!(rawBoss instanceof Mob boss) || !boss.isAlive()) {
                toCleanup.add(trial.relic);
                continue;
            }

            // Update Boss Bar & visible players
            float pct = Math.max(0.0F, Math.min(1.0F, boss.getHealth() / boss.getMaxHealth()));
            trial.bossBar.setProgress(pct);

            ServerPlayer nearest = null;
            double bestDistSq = 72.0D * 72.0D;
            for (ServerPlayer sp : dimLevel.players()) {
                double dSq = sp.distanceToSqr(boss);
                if (dSq <= 56.0D * 56.0D) {
                    trial.bossBar.addPlayer(sp);
                } else {
                    trial.bossBar.removePlayer(sp);
                }
                if (!sp.isSpectator() && !sp.isCreative() && dSq < bestDistSq) {
                    bestDistSq = dSq;
                    nearest = sp;
                }
            }

            if (nearest == null) {
                trial.idleTicks++;
                if (trial.idleTicks >= 300) {
                    // All challengers left or died — cleanly reset trial so it can be retried!
                    boss.discard();
                    for (UUID mid : trial.minionIds) {
                        Entity m = dimLevel.getEntity(mid);
                        if (m != null) {
                            m.discard();
                        }
                    }
                    toCleanup.add(trial.relic);
                }
                continue;
            }

            trial.idleTicks = 0;
            if (boss.getTarget() == null) {
                boss.setTarget(nearest);
            }

            // Boss aura particles
            if (boss.tickCount % 4 == 0) {
                dimLevel.sendParticles(
                        trial.relic == TrialRelic.WITHER ? ParticleTypes.SOUL_FIRE_FLAME
                                : (trial.relic == TrialRelic.PEARL ? ParticleTypes.PORTAL : ParticleTypes.END_ROD),
                        boss.getX(), boss.getY() + 1.2D, boss.getZ(), 3, 0.45, 0.6, 0.45, 0.02
                );
            }

            // Half-HP reinforcement wave
            if (!trial.summonedHalfHpAdds && pct <= 0.5F) {
                trial.summonedHalfHpAdds = true;
                summonReinforcements(dimLevel, trial, boss, nearest);
            }

            // Signature Boss Phase Attacks every ~4 seconds
            if (++trial.abilityTick >= 80) {
                trial.abilityTick = 0;
                performBossSignatureAttack(dimLevel, trial, boss, nearest);
            }
        }

        for (TrialRelic r : toCleanup) {
            ActiveTrial removed = activeTrials.remove(r);
            if (removed != null) {
                removed.bossBar.removeAllPlayers();
                removed.bossBar.setVisible(false);
            }
        }
    }

    @SubscribeEvent
    public void onRightClickAltar(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = (ServerLevel) event.getLevel();
        BlockPos clicked = event.getPos();
        if (!level.getBlockState(clicked).is(Blocks.LODESTONE)) {
            return;
        }

        ServerLevel overworld = level.getServer().overworld();
        if (overworld == null) {
            return;
        }
        SuperWeaponTrialData data = SuperWeaponTrialData.get(overworld);

        for (TrialRelic relic : TrialRelic.values()) {
            if (!level.dimension().equals(relic.dimension)) {
                continue;
            }
            TrialState state = data.getState(relic);
            if (!state.built || !state.altarPos().equals(clicked)) {
                continue;
            }

            event.setCanceled(true);

            if (state.claimed) {
                player.sendSystemMessage(
                        Component.literal("✦ The world's ONLY ")
                                .withStyle(ChatFormatting.GRAY)
                                .append(Component.literal(relic.weaponName).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                                .append(Component.literal(" has already been claimed by " + state.claimedBy + "!").withStyle(ChatFormatting.GRAY))
                );
                return;
            }

            if (activeTrials.containsKey(relic)) {
                player.sendOverlayMessage(
                        Component.literal("⚔ " + relic.bossName + " is already active! Defeat it to claim the Relic!")
                                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                );
                return;
            }

            startTrialBoss(level, relic, clicked, player);
            return;
        }
    }

    private void startTrialBoss(ServerLevel level, TrialRelic relic, BlockPos altarPos, ServerPlayer challenger) {
        var boss = EntityTypes.WITHER_SKELETON.create(level, EntitySpawnReason.EVENT);
        if (boss == null) {
            return;
        }
        boss.snapTo(altarPos.getX() + 0.5D, altarPos.getY() + 2.0D, altarPos.getZ() + 0.5D, 0.0F, 0.0F);
        boss.setPersistenceRequired();
        boss.setCustomName(Component.literal(relic.bossName).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        boss.setCustomNameVisible(true);

        setAttr(boss, Attributes.MAX_HEALTH, relic.maxHealth);
        boss.setHealth((float) relic.maxHealth);
        setAttr(boss, Attributes.ATTACK_DAMAGE, relic == TrialRelic.ORBITAL ? 14.0D : 11.0D);
        setAttr(boss, Attributes.ARMOR, 12.0D);
        setAttr(boss, Attributes.KNOCKBACK_RESISTANCE, 0.75D);
        setAttr(boss, Attributes.MOVEMENT_SPEED, 0.30D);
        setAttr(boss, Attributes.FOLLOW_RANGE, 48.0D);

        equipBossGear(boss, relic);
        boss.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 600, 0, false, false));
        boss.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 600, 0, false, false));
        boss.setTarget(challenger);
        level.addFreshEntity(boss);

        ServerBossEvent bossBar = new ServerBossEvent(
                UUID.randomUUID(),
                Component.literal(relic.bossName),
                relic.barColor,
                BossEvent.BossBarOverlay.NOTCHED_10
        );
        bossBar.setProgress(1.0F);
        bossBar.addPlayer(challenger);

        activeTrials.put(relic, new ActiveTrial(relic, boss.getUUID(), altarPos, bossBar));

        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.snapTo(altarPos.getX() + 0.5D, altarPos.getY() + 1.0D, altarPos.getZ() + 0.5D, 0.0F, 0.0F);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        level.playSound(null, altarPos, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.5F, 0.9F);
        challenger.sendSystemMessage(
                Component.literal("⚔ TRIAL INITIATED: ")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                        .append(Component.literal(relic.bossName).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                        .append(Component.literal(" has awakened! Defeat it to claim the world's ONLY " + relic.weaponName + "!").withStyle(ChatFormatting.YELLOW))
        );
    }

    private static void equipBossGear(Mob boss, TrialRelic relic) {
        switch (relic) {
            case AETHER -> {
                boss.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
                boss.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                boss.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
                boss.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
                boss.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(HorizonCoreMod.AETHER_CANNON.get()));
            }
            case WITHER -> {
                boss.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
                boss.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
                boss.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
                boss.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
                boss.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(HorizonCoreMod.WITHER_CANNON.get()));
            }
            case PEARL -> {
                boss.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                boss.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
                boss.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
                boss.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
                boss.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(HorizonCoreMod.PEARL_CANNON.get()));
            }
            case ORBITAL -> {
                boss.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
                boss.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
                boss.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
                boss.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
                boss.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(HorizonCoreMod.ORBITAL_STRIKE_CANNON.get()));
            }
        }
        // Zero drop chance on equipped display weapon so the reward is cleanly awarded ONCE via LivingDeathEvent
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            boss.setDropChance(slot, 0.0F);
        }
    }

    private void performBossSignatureAttack(ServerLevel level, ActiveTrial trial, Mob boss, ServerPlayer target) {
        Vec3 bossPos = boss.position();
        Vec3 targetPos = target.position();
        switch (trial.relic) {
            case AETHER -> {
                // Lightning strike at player + Aether wind shockwave
                LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
                if (bolt != null) {
                    bolt.snapTo(targetPos.x, targetPos.y, targetPos.z, 0.0F, 0.0F);
                    bolt.setVisualOnly(true);
                    level.addFreshEntity(bolt);
                }
                level.sendParticles(ParticleTypes.SONIC_BOOM, targetPos.x, targetPos.y + 1.0D, targetPos.z, 1, 0.0, 0.0, 0.0, 0.0);
                level.playSound(null, target.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.2F, 1.4F);
                target.hurtServer(level, level.damageSources().magic(), 8.0F);
                Vec3 push = targetPos.subtract(bossPos).normalize().scale(0.85D);
                target.push(push.x, 0.45D, push.z);
            }
            case WITHER -> {
                // Non-griefing Wither energy burst + Wither II
                Vec3 dir = target.getEyePosition().subtract(boss.getEyePosition()).normalize();
                for (double d = 1.0D; d <= 18.0D; d += 1.2D) {
                    Vec3 pt = boss.getEyePosition().add(dir.scale(d));
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pt.x, pt.y, pt.z, 3, 0.25, 0.25, 0.25, 0.02);
                }
                level.playSound(null, boss.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 1.4F, 0.75F);
                if (boss.distanceTo(target) <= 22.0F) {
                    target.hurtServer(level, level.damageSources().wither(), 9.0F);
                    target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                }
            }
            case PEARL -> {
                // Shadow blink behind player + Rift gravity yank!
                Vec3 behind = targetPos.subtract(target.getLookAngle().scale(3.0D));
                boss.snapTo(behind.x, targetPos.y + 0.2D, behind.z, boss.getYRot(), 0.0F);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, behind.x, behind.y + 1.0D, behind.z, 35, 0.6, 0.8, 0.6, 0.1);
                level.playSound(null, boss.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.3F, 0.85F);
                Vec3 pull = boss.position().subtract(targetPos).normalize().scale(0.75D);
                target.push(pull.x, 0.35D, pull.z);
                target.hurtServer(level, level.damageSources().magic(), 7.0F);
            }
            case ORBITAL -> {
                // Telegraphed Tactical (No-Grief) Mini-Orbital Strike at the player's current spot!
                SuperWeaponEvents.scheduleBossOrbitalStrike(level, targetPos);
                target.sendOverlayMessage(
                        Component.literal("☄ ARCHITECT PRIME LOCKED AN ORBITAL STRIKE ON YOU — MOVE! ☄")
                                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                );
            }
        }
    }

    private void summonReinforcements(ServerLevel level, ActiveTrial trial, Mob boss, ServerPlayer target) {
        level.playSound(null, boss.blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.4F, 0.9F);
        target.sendOverlayMessage(
                Component.literal("⚔ " + trial.relic.bossName + " ENRAGES — GUARDIANS SUMMONED! ⚔")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
        );
        for (int i = 0; i < 2; i++) {
            double ox = (i == 0 ? -3.0D : 3.0D);
            Mob add = switch (trial.relic) {
                case AETHER -> EntityTypes.VEX.create(level, EntitySpawnReason.REINFORCEMENT);
                case WITHER -> EntityTypes.BLAZE.create(level, EntitySpawnReason.REINFORCEMENT);
                case PEARL -> EntityTypes.ENDERMITE.create(level, EntitySpawnReason.REINFORCEMENT);
                case ORBITAL -> EntityTypes.BREEZE.create(level, EntitySpawnReason.REINFORCEMENT);
            };
            if (add != null) {
                add.snapTo(boss.getX() + ox, boss.getY() + 1.0D, boss.getZ(), 0.0F, 0.0F);
                add.setTarget(target);
                level.addFreshEntity(add);
                trial.minionIds.add(add.getUUID());
            }
        }
    }

    @SubscribeEvent
    public void onBossDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        UUID deadId = event.getEntity().getUUID();
        TrialRelic conquered = null;
        for (ActiveTrial t : activeTrials.values()) {
            if (t.bossId.equals(deadId)) {
                conquered = t.relic;
                break;
            }
        }
        if (conquered == null) {
            return;
        }

        ActiveTrial trial = activeTrials.remove(conquered);
        ServerLevel level = (ServerLevel) event.getEntity().level();
        MinecraftServer server = level.getServer();
        ServerLevel overworld = server.overworld();
        if (overworld == null) {
            return;
        }

        // Clean up Boss Bar & any leftover minions
        trial.bossBar.removeAllPlayers();
        trial.bossBar.setVisible(false);
        for (UUID mid : trial.minionIds) {
            Entity m = level.getEntity(mid);
            if (m != null && m.isAlive()) {
                m.discard();
            }
        }

        // Identify victor (killer or nearest player)
        ServerPlayer victor = null;
        if (event.getSource().getEntity() instanceof ServerPlayer killer) {
            victor = killer;
        } else {
            double best = Double.MAX_VALUE;
            for (ServerPlayer sp : level.players()) {
                double d = sp.distanceToSqr(event.getEntity());
                if (d < best) {
                    best = d;
                    victor = sp;
                }
            }
        }

        String victorName = victor != null ? victor.getName().getString() : "A Champion";
        SuperWeaponTrialData data = SuperWeaponTrialData.get(overworld);
        if (data.getState(conquered).claimed) {
            return; // Extra safety guard: NEVER award a second copy!
        }
        data.markClaimed(conquered, victorName);

        // Award the world's ONE AND ONLY Super Weapon!
        ItemStack reward = new ItemStack(conquered.rewardItem());
        if (victor != null) {
            if (!victor.getInventory().add(reward)) {
                victor.spawnAtLocation(level, reward);
            }
        } else {
            event.getEntity().spawnAtLocation(level, reward);
        }

        // Epic server-wide celebration!
        Vec3 pos = event.getEntity().position();
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, pos.x, pos.y + 1.5D, pos.z, 90, 1.5, 1.5, 1.5, 0.35);
        level.playSound(null, event.getEntity().blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.5F, 1.0F);

        Component broadcast = Component.literal("★ WORLD RELIC CLAIMED! ")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(victorName).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" conquered the " + conquered.trialName + " and claimed the world's ONLY ").withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(conquered.weaponName).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
                .append(Component.literal("! ★").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        server.getPlayerList().broadcastSystemMessage(broadcast, false);
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("trials")
                        .executes(ctx -> {
                            ServerLevel overworld = ctx.getSource().getServer().overworld();
                            SuperWeaponTrialData data = SuperWeaponTrialData.get(overworld);
                            data.ensureInitialized(overworld.getSeed());

                            ctx.getSource().sendSuccess(() -> Component.literal("═══ ★ SUPER WEAPON WORLD TRIALS (1 PER WORLD) ★ ═══")
                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);

                            for (TrialRelic r : TrialRelic.values()) {
                                TrialState s = data.getState(r);
                                Component status = s.claimed
                                        ? Component.literal("[CLAIMED by " + s.claimedBy + "]").withStyle(ChatFormatting.RED)
                                        : Component.literal("[UNCLAIMED]").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
                                ctx.getSource().sendSuccess(() -> Component.literal("• ")
                                        .withStyle(ChatFormatting.GOLD)
                                        .append(Component.literal(r.weaponName).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
                                        .append(Component.literal(" (" + r.dimensionLabel + ") ").withStyle(ChatFormatting.AQUA))
                                        .append(Component.literal("[" + s.x + ", " + s.y + ", " + s.z + "] ").withStyle(ChatFormatting.WHITE))
                                        .append(status), false);
                            }
                            return 1;
                        })
                        .then(Commands.literal("reset")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("relic", StringArgumentType.word())
                                        .executes(ctx -> {
                                            String id = StringArgumentType.getString(ctx, "relic");
                                            TrialRelic relic = TrialRelic.byId(id);
                                            if (relic == null) {
                                                ctx.getSource().sendFailure(Component.literal("Unknown relic. Use: aether, wither, pearl, or orbital."));
                                                return 0;
                                            }
                                            ServerLevel overworld = ctx.getSource().getServer().overworld();
                                            SuperWeaponTrialData.get(overworld).resetClaim(relic);
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.literal("✦ Reset Trial claim status for " + relic.weaponName + ".")
                                                            .withStyle(ChatFormatting.GOLD),
                                                    true
                                            );
                                            return 1;
                                        })))
        );
    }

    private static void setAttr(Mob mob, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, double val) {
        AttributeInstance inst = mob.getAttribute(attr);
        if (inst != null) {
            inst.setBaseValue(val);
        }
    }
}
