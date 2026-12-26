package com.horizonbuilders.horizoncore.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Horizon Builders Codex — Illustrated, searchable in-game field guide explaining
 * every custom feature and major mod in the Horizon Builders modpack.
 * Automatically granted to every player on first join and easily recraftable.
 */
public class HorizonCodexItem extends Item {
    private static volatile Runnable clientOpenHandler = () -> {};

    public static void setClientOpenHandler(Runnable handler) {
        clientOpenHandler = handler;
    }

    public HorizonCodexItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        level.playSound(
                player,
                player.blockPosition(),
                SoundEvents.BOOK_PAGE_TURN,
                SoundSource.PLAYERS,
                0.9F,
                1.05F
        );
        if (level.isClientSide()) {
            clientOpenHandler.run();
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
        tooltipAdder.accept(Component.literal("✦ Complete Modpack Field Guide (120 Mods)").withStyle(ChatFormatting.GOLD));
        tooltipAdder.accept(Component.literal("Right-Click: Open the searchable 17-chapter Horizon Codex").withStyle(ChatFormatting.AQUA));
        tooltipAdder.accept(Component.literal("Includes step-by-step AE2, Mekanism, Powah!, ProjectE & Occultism guides!").withStyle(ChatFormatting.GREEN));
        tooltipAdder.accept(Component.literal("Also covers: Soulslike Weapons, Twilight Town, Super Trials, Keyblades & Schematics").withStyle(ChatFormatting.GRAY));
        tooltipAdder.accept(Component.literal("Craft anytime: 1 Book + 1 Amethyst Shard (or /horizoncodex)").withStyle(ChatFormatting.DARK_GRAY));
    }
}
