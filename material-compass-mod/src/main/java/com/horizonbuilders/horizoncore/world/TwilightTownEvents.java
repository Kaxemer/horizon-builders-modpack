package com.horizonbuilders.horizoncore.world;

import com.horizonbuilders.horizoncore.HorizonConfig;
import com.horizonbuilders.horizoncore.HorizonCoreMod;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Automates Twilight Town temperate world-gen spawn on brand-new worlds,
 * grants the Horizon Builders Codex to every new player on first login,
 * and registers /twilighttown & /horizoncodex utility commands.
 */
public class TwilightTownEvents {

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
                    Component.literal("Right-click your ")
                            .withStyle(ChatFormatting.GRAY)
                            .append(Component.literal("Horizon Builders Codex").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                            .append(Component.literal(" for a searchable guide to all 118 mods, schematics, Keyblades & recipes — and check the Clock Tower perch & Moogle Shop!").withStyle(ChatFormatting.GRAY))
            );
        } else if (HorizonConfig.GIVE_CODEX_ON_JOIN.get()) {
            player.sendSystemMessage(
                    Component.literal("✦ Received the ")
                            .withStyle(ChatFormatting.GOLD)
                            .append(Component.literal("Horizon Builders Codex").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                            .append(Component.literal(" — Right-click to browse & search all 118 mods!").withStyle(ChatFormatting.GRAY))
            );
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
                            ctx.getSource().sendSuccess(
                                    () -> Component.literal("✦ Twilight Town Plaza is at ")
                                            .withStyle(ChatFormatting.GOLD)
                                            .append(Component.literal(s.getX() + ", " + s.getY() + ", " + s.getZ()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)),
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
                                                    .append(Component.literal(" and updated World Spawn!").withStyle(ChatFormatting.GRAY)),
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

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.spawnAtLocation((ServerLevel) player.level(), stack);
        }
    }
}
