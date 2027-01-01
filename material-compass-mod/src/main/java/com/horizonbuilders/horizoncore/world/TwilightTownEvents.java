package com.horizonbuilders.horizoncore.world;

import com.horizonbuilders.horizoncore.HorizonConfig;
import com.horizonbuilders.horizoncore.HorizonCoreMod;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Automates Twilight Town temperate world-gen spawn on brand-new worlds,
 * maintains the Twilight Town Sanctuary Ward (100% mob-proof safe zone),
 * grants the Horizon Builders Codex to every new player on first login,
 * and registers /twilighttown & /horizoncodex utility commands.
 */
public class TwilightTownEvents {
    private static final int WARD_BELOW_ORIGIN = 8;
    private static final int WARD_ABOVE_ORIGIN = 52;
    private long lastWardChimeTick = -100L;

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        if (!HorizonConfig.TWILIGHT_TOWN_ENABLED.get()) {
            return;
        }
        ServerLevel overworld = event.getServer().overworld();
        if (overworld == null) {
            return;
        }
        TwilightTownData data = TwilightTownData.get(overworld);
        if (data.isGenerated()) {
            return;
        }
        // Only auto-generate on fresh worlds so established saves are never altered unexpectedly
        if (overworld.getGameTime() >= 200L) {
            return;
        }

        HorizonCoreMod.LOGGER.info("Searching for a temperate, snow-free Overworld site for Twilight Town...");
        BlockPos origin = TwilightTownGenerator.findTemperateSite(overworld, 0, 0);
        BlockPos spawnPos = TwilightTownGenerator.buildTwilightTown(overworld, origin);
        overworld.setRespawnData(new LevelData.RespawnData(GlobalPos.of(Level.OVERWORLD, spawnPos), 180.0F, 0.0F));
        data.setGenerated(origin);
        HorizonCoreMod.LOGGER.info(
                "Generated Twilight Town starting hub at ({}, {}, {}) — World Spawn set to ({}, {}, {})",
                origin.getX(), origin.getY(), origin.getZ(),
                spawnPos.getX(), spawnPos.getY(), spawnPos.getZ()
        );
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel overworld = player.level().getServer() != null ? player.level().getServer().overworld() : null;
        if (overworld == null) {
            return;
        }

        TwilightTownData data = TwilightTownData.get(overworld);
        if (data.hasWelcomed(player.getUUID())) {
            return;
        }
        data.markWelcomed(player.getUUID());

        // Deliver Horizon Builders Codex on first join
        if (HorizonConfig.GIVE_CODEX_ON_JOIN.get()) {
            giveOrDrop(player, new ItemStack(HorizonCoreMod.HORIZON_CODEX.get()));
        }

        // Safely place brand-new players right inside Twilight Town facing the Clock Tower
        if (data.isGenerated()
                && player.getRespawnConfig() == null
                && player.level().dimension().equals(Level.OVERWORLD)) {
            BlockPos spawn = data.getSpawnPos();
            player.teleportTo(
                    overworld,
                    spawn.getX() + 0.5D,
                    spawn.getY() + 0.1D,
                    spawn.getZ() + 0.5D,
                    Set.of(),
                    180.0F,
                    -8.0F,
                    true
            );
            overworld.playSound(
                    null,
                    spawn,
                    SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS,
                    0.9F,
                    1.15F
            );
            player.sendSystemMessage(
                    Component.literal("✦ Welcome to Twilight Town! ✦")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
            );
            player.sendSystemMessage(
                    Component.literal("Protected by the ")
                            .withStyle(ChatFormatting.GRAY)
                            .append(Component.literal("Sanctuary Ward").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
                            .append(Component.literal(" (mob-proof safe zone). Right-click your ").withStyle(ChatFormatting.GRAY))
                            .append(Component.literal("Horizon Builders Codex").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                            .append(Component.literal(" for guides to all 120 mods — and check the Clock Tower, Moogle Shop, Trading Hall & Arcane Study!").withStyle(ChatFormatting.GRAY))
            );
        } else if (HorizonConfig.GIVE_CODEX_ON_JOIN.get()) {
            player.sendSystemMessage(
                    Component.literal("✦ Received the ")
                            .withStyle(ChatFormatting.GOLD)
                            .append(Component.literal("Horizon Builders Codex").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                            .append(Component.literal(" — Right-click to browse & search all 120 mods!").withStyle(ChatFormatting.GRAY))
            );
        }
    }

    /**
     * Sanctuary Ward Layer 1: Blocks natural & ambient hostile mob spawn placement checks
     * anywhere inside Twilight Town (including roofs, walls & airspace).
     */
    @SubscribeEvent
    public void onSpawnPlacementCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        if (!HorizonConfig.TWILIGHT_TOWN_SANCTUARY_WARD.get()) {
            return;
        }
        if (event.getEntityType().getCategory() != MobCategory.MONSTER) {
            return;
        }
        ServerLevel level = event.getLevel().getLevel();
        if (!level.dimension().equals(Level.OVERWORLD)) {
            return;
        }
        TwilightTownData data = TwilightTownData.get(level);
        if (!data.isGenerated()) {
            return;
        }
        BlockPos pos = event.getPos();
        if (isInsideSanctuary(data.getOrigin(), pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D)) {
            event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
        }
    }

    /**
     * Sanctuary Ward Layer 2: Blocks special hostile spawns (Phantoms, Patrols, Sieges,
     * Reinforcements, Modded Monsters) that bypass standard placement checks.
     */
    @SubscribeEvent
    public void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (!HorizonConfig.TWILIGHT_TOWN_SANCTUARY_WARD.get()) {
            return;
        }
        if (event.getSpawnType() == EntitySpawnReason.COMMAND) {
            return;
        }
        if (!isHostileMob(event.getEntity())) {
            return;
        }
        ServerLevel level = event.getLevel().getLevel();
        if (!level.dimension().equals(Level.OVERWORLD)) {
            return;
        }
        TwilightTownData data = TwilightTownData.get(level);
        if (!data.isGenerated()) {
            return;
        }
        if (isInsideSanctuary(data.getOrigin(), event.getX(), event.getY(), event.getZ())) {
            event.setSpawnCancelled(true);
        }
    }

    /**
     * Sanctuary Ward Layer 3: Every 5 ticks (4x/sec), repels any hostile mob that walks through
     * a gateway, climbs a wall, swoops in from the sky, or teleports into Twilight Town.
     */
    @SubscribeEvent
    public void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel overworld)) {
            return;
        }
        if (!overworld.dimension().equals(Level.OVERWORLD)) {
            return;
        }
        if (!HorizonConfig.TWILIGHT_TOWN_SANCTUARY_WARD.get()) {
            return;
        }
        if ((overworld.getGameTime() % 5L) != 0L) {
            return;
        }
        TwilightTownData data = TwilightTownData.get(overworld);
        if (!data.isGenerated()) {
            return;
        }
        BlockPos origin = data.getOrigin();
        if (!overworld.isLoaded(origin)) {
            return;
        }

        int halfExtent = getWardHalfExtent();
        AABB wardBox = getSanctuaryBox(origin, halfExtent);
        List<Mob> intruders = overworld.getEntitiesOfClass(Mob.class, wardBox, TwilightTownEvents::isHostileMob);
        if (intruders.isEmpty()) {
            return;
        }

        double cx = origin.getX() + 0.5D;
        double cz = origin.getZ() + 0.5D;
        double boundary = halfExtent + 0.5D;
        boolean chimed = false;

        for (Mob mob : intruders) {
            // Immediately defuse aggression & Creeper fuse so nothing can attack or explode inside town
            mob.setTarget(null);
            mob.getNavigation().stop();
            if (mob instanceof Creeper creeper) {
                creeper.setSwellDir(-1);
            }

            double dx = mob.getX() - cx;
            double dz = mob.getZ() - cz;
            double absX = Math.abs(dx);
            double absZ = Math.abs(dz);

            // Push outward along the nearest cardinal exit edge of Twilight Town
            double outX;
            double outZ;
            if (absX >= absZ && absX > 0.01D) {
                outX = dx >= 0.0D ? 1.0D : -1.0D;
                outZ = 0.0D;
            } else {
                outX = 0.0D;
                outZ = dz >= 0.0D ? 1.0D : -1.0D;
            }

            double penetration = boundary - Math.max(absX, absZ);

            // Golden-cyan Twilight Sanctuary shimmer at the mob's position
            overworld.sendParticles(
                    ParticleTypes.END_ROD,
                    mob.getX(), mob.getY() + mob.getBbHeight() * 0.5D, mob.getZ(),
                    6, 0.35D, 0.45D, 0.35D, 0.04D
            );
            overworld.sendParticles(
                    ParticleTypes.ENCHANT,
                    mob.getX(), mob.getY() + mob.getBbHeight() * 0.6D, mob.getZ(),
                    8, 0.4D, 0.4D, 0.4D, 0.1D
            );

            if (penetration <= 4.5D) {
                // Smooth visible ward bounce right at the gateways / perimeter wall
                mob.setDeltaMovement(0.0D, Math.max(mob.getDeltaMovement().y, 0.0D), 0.0D);
                mob.push(outX * 0.95D, 0.28D, outZ * 0.95D);
                if (penetration > 1.0D) {
                    double targetX = outX != 0.0D ? cx + outX * (boundary + 2.0D) : mob.getX();
                    double targetZ = outZ != 0.0D ? cz + outZ * (boundary + 2.0D) : mob.getZ();
                    int groundY = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(targetX), (int) Math.floor(targetZ));
                    double targetY = mob.isNoGravity() ? Math.max(mob.getY(), origin.getY() + 14.0D) : Math.max(groundY + 0.1D, origin.getY() - 2.0D);
                    mob.teleportTo(targetX, targetY, targetZ);
                }
            } else {
                // Deep intruder (e.g., Enderman teleport or Phantom swoop): gently banish outside nearest edge
                double exitDist = boundary + 3.5D;
                double targetX = outX != 0.0D ? cx + outX * exitDist : mob.getX();
                double targetZ = outZ != 0.0D ? cz + outZ * exitDist : mob.getZ();
                int groundY = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(targetX), (int) Math.floor(targetZ));
                double targetY = mob.isNoGravity() ? Math.max(mob.getY(), origin.getY() + 16.0D) : Math.max(groundY + 0.1D, origin.getY() - 2.0D);
                mob.teleportTo(targetX, targetY, targetZ);
                mob.setDeltaMovement(0.0D, 0.0D, 0.0D);
                mob.push(outX * 0.6D, 0.2D, outZ * 0.6D);
                overworld.sendParticles(
                        ParticleTypes.END_ROD,
                        targetX, targetY + 0.8D, targetZ,
                        8, 0.4D, 0.5D, 0.4D, 0.05D
                );
            }

            if (!chimed && overworld.getGameTime() - lastWardChimeTick >= 20L) {
                lastWardChimeTick = overworld.getGameTime();
                chimed = true;
                overworld.playSound(
                        null,
                        mob.blockPosition(),
                        SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.BLOCKS,
                        0.45F,
                        1.45F
                );
            }
        }
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("twilighttown")
                        .then(Commands.literal("locate").executes(ctx -> {
                            ServerLevel overworld = ctx.getSource().getServer().overworld();
                            TwilightTownData data = TwilightTownData.get(overworld);
                            if (!data.isGenerated()) {
                                ctx.getSource().sendFailure(Component.literal("Twilight Town has not been generated in this world yet. Operators can run /twilighttown build."));
                                return 0;
                            }
                            BlockPos s = data.getSpawnPos();
                            boolean wardOn = HorizonConfig.TWILIGHT_TOWN_SANCTUARY_WARD.get();
                            ctx.getSource().sendSuccess(
                                    () -> Component.literal("✦ Twilight Town Plaza is at ")
                                            .withStyle(ChatFormatting.GOLD)
                                            .append(Component.literal(s.getX() + ", " + s.getY() + ", " + s.getZ()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                                            .append(Component.literal(" • Sanctuary Ward: ").withStyle(ChatFormatting.GRAY))
                                            .append(Component.literal(wardOn ? "ACTIVE" : "DISABLED")
                                                    .withStyle(wardOn ? ChatFormatting.GREEN : ChatFormatting.RED, ChatFormatting.BOLD)),
                                    false
                            );
                            return 1;
                        }))
                        .then(Commands.literal("ward").executes(ctx -> {
                            ServerLevel overworld = ctx.getSource().getServer().overworld();
                            TwilightTownData data = TwilightTownData.get(overworld);
                            boolean wardOn = HorizonConfig.TWILIGHT_TOWN_SANCTUARY_WARD.get();
                            int half = getWardHalfExtent();
                            int span = half * 2 + 1;
                            if (!data.isGenerated()) {
                                ctx.getSource().sendSuccess(
                                        () -> Component.literal("✦ Twilight Town Sanctuary Ward is ")
                                                .withStyle(ChatFormatting.GOLD)
                                                .append(Component.literal(wardOn ? "ENABLED" : "DISABLED").withStyle(wardOn ? ChatFormatting.GREEN : ChatFormatting.RED, ChatFormatting.BOLD))
                                                .append(Component.literal(" (waiting for Twilight Town generation).").withStyle(ChatFormatting.GRAY)),
                                        false
                                );
                                return 1;
                            }
                            BlockPos o = data.getOrigin();
                            ctx.getSource().sendSuccess(
                                    () -> Component.literal("✦ Twilight Town Sanctuary Ward: ")
                                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                                            .append(Component.literal(wardOn ? "ACTIVE" : "DISABLED").withStyle(wardOn ? ChatFormatting.GREEN : ChatFormatting.RED, ChatFormatting.BOLD))
                                            .append(Component.literal(" (" + span + "×" + span + " safe zone centered at "
                                                    + o.getX() + ", " + o.getY() + ", " + o.getZ()
                                                    + "; blocks hostile spawns & repels intruders — configurable in horizoncore-local.toml).")
                                                    .withStyle(ChatFormatting.GRAY)),
                                    false
                            );
                            return 1;
                        }))
                        .then(Commands.literal("build")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .executes(ctx -> {
                                    ServerLevel overworld = ctx.getSource().getServer().overworld();
                                    BlockPos near = BlockPos.containing(ctx.getSource().getPosition());
                                    BlockPos origin = TwilightTownGenerator.findTemperateSite(overworld, near.getX(), near.getZ());
                                    BlockPos spawnPos = TwilightTownGenerator.buildTwilightTown(overworld, origin);
                                    overworld.setRespawnData(new LevelData.RespawnData(GlobalPos.of(Level.OVERWORLD, spawnPos), 180.0F, 0.0F));
                                    TwilightTownData.get(overworld).setGenerated(origin);
                                    ctx.getSource().sendSuccess(
                                            () -> Component.literal("✦ Built Twilight Town at ")
                                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                                                    .append(Component.literal(spawnPos.getX() + ", " + spawnPos.getY() + ", " + spawnPos.getZ()).withStyle(ChatFormatting.AQUA))
                                                    .append(Component.literal(" with Sanctuary Ward active and updated World Spawn!").withStyle(ChatFormatting.GRAY)),
                                            true
                                    );
                                    return 1;
                                }))
        );

        event.getDispatcher().register(
                Commands.literal("horizoncodex").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    giveOrDrop(player, new ItemStack(HorizonCoreMod.HORIZON_CODEX.get()));
                    player.sendSystemMessage(
                            Component.literal("✦ Granted a fresh ")
                                    .withStyle(ChatFormatting.GOLD)
                                    .append(Component.literal("Horizon Builders Codex").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                                    .append(Component.literal("!").withStyle(ChatFormatting.GOLD))
                    );
                    return 1;
                })
        );
    }

    private static boolean isHostileMob(Mob mob) {
        return mob != null
                && mob.isAlive()
                && ((mob instanceof Enemy) || mob.getType().getCategory() == MobCategory.MONSTER);
    }

    private static int getWardHalfExtent() {
        return TwilightTownGenerator.RADIUS + HorizonConfig.TWILIGHT_TOWN_WARD_PADDING.get();
    }

    public static boolean isInsideActiveSanctuary(ServerLevel level, BlockPos pos) {
        if (!HorizonConfig.TWILIGHT_TOWN_SANCTUARY_WARD.get() || !level.dimension().equals(Level.OVERWORLD)) {
            return false;
        }
        TwilightTownData data = TwilightTownData.get(level);
        if (!data.isGenerated()) {
            return false;
        }
        return isInsideSanctuary(data.getOrigin(), pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
    }

    private static boolean isInsideSanctuary(BlockPos origin, double x, double y, double z) {
        int halfExtent = getWardHalfExtent();
        double cx = origin.getX() + 0.5D;
        double cz = origin.getZ() + 0.5D;
        return Math.abs(x - cx) <= halfExtent + 0.5D
                && Math.abs(z - cz) <= halfExtent + 0.5D
                && y >= origin.getY() - WARD_BELOW_ORIGIN
                && y <= origin.getY() + WARD_ABOVE_ORIGIN;
    }

    private static AABB getSanctuaryBox(BlockPos origin, int halfExtent) {
        double cx = origin.getX() + 0.5D;
        double cz = origin.getZ() + 0.5D;
        double r = halfExtent + 0.5D;
        return new AABB(
                cx - r, origin.getY() - WARD_BELOW_ORIGIN, cz - r,
                cx + r, origin.getY() + WARD_ABOVE_ORIGIN, cz + r
        );
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.spawnAtLocation((ServerLevel) player.level(), stack);
        }
    }
}
