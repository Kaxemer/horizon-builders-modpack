package com.horizonbuilders.horizoncore.event;

import com.horizonbuilders.horizoncore.HorizonConfig;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Per-player 10-step Undo history and /terraundo command for Gaia's Terraformer Staff.
 */
public class TerraformerEvents {
    private static final int MAX_UNDO_STEPS = 10;

    public record BlockSnapshot(BlockPos pos, BlockState previousState) {}

    public record UndoStroke(ResourceKey<Level> dimension, String modeLabel, List<BlockSnapshot> snapshots) {}

    private static final Map<UUID, Deque<UndoStroke>> UNDO_HISTORY = new HashMap<>();

    public static void recordStroke(ServerPlayer player, ServerLevel level, String modeLabel, List<BlockSnapshot> snapshots) {
        if (snapshots.isEmpty()) {
            return;
        }
        Deque<UndoStroke> stack = UNDO_HISTORY.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>());
        stack.push(new UndoStroke(level.dimension(), modeLabel, List.copyOf(snapshots)));
        while (stack.size() > MAX_UNDO_STEPS) {
            stack.removeLast();
        }
    }

    public static int getUndoCount(UUID playerId) {
        Deque<UndoStroke> stack = UNDO_HISTORY.get(playerId);
        return stack == null ? 0 : stack.size();
    }

    public static boolean undoLastStroke(ServerPlayer player) {
        Deque<UndoStroke> stack = UNDO_HISTORY.get(player.getUUID());
        if (stack == null || stack.isEmpty()) {
            player.sendOverlayMessage(
                    Component.literal("No Terraforming strokes to undo!").withStyle(ChatFormatting.YELLOW)
            );
            return false;
        }

        UndoStroke stroke = stack.peek();
        if (!player.level().dimension().equals(stroke.dimension())) {
            player.sendOverlayMessage(
                    Component.literal("Return to the dimension where you terraformed to undo that stroke!").withStyle(ChatFormatting.RED)
            );
            return false;
        }

        stack.pop();
        ServerLevel level = player.level();
        int restored = 0;
        BlockPos lastPos = player.blockPosition();

        // Restore in reverse order so gravity blocks / stacked layers settle cleanly
        List<BlockSnapshot> list = stroke.snapshots();
        for (int i = list.size() - 1; i >= 0; i--) {
            BlockSnapshot snap = list.get(i);
            if (!level.isLoaded(snap.pos())) {
                continue;
            }
            // Never clobber a chest/machine placed after the stroke
            if (level.getBlockEntity(snap.pos()) != null) {
                continue;
            }
            level.setBlock(snap.pos(), snap.previousState(), Block.UPDATE_ALL);
            restored++;
            lastPos = snap.pos();
        }

        level.playSound(null, lastPos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.15F);
        level.sendParticles(
                ParticleTypes.HAPPY_VILLAGER,
                lastPos.getX() + 0.5D, lastPos.getY() + 1.0D, lastPos.getZ() + 0.5D,
                16, 1.8D, 0.8D, 1.8D, 0.05D
        );

        int remaining = stack.size();
        player.sendOverlayMessage(
                Component.literal("↶ Undid " + stroke.modeLabel() + " (" + restored + " blocks restored • " + remaining + " undo left)")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
        );
        return true;
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("terraundo").executes(ctx -> {
                    if (!HorizonConfig.TERRAFORMER_ENABLED.get()) {
                        ctx.getSource().sendFailure(Component.literal("Gaia's Terraformer Staff is disabled in horizoncore-local.toml."));
                        return 0;
                    }
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    return undoLastStroke(player) ? 1 : 0;
                })
        );
    }
}
