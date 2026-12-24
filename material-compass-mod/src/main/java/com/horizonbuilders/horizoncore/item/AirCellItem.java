package com.horizonbuilders.horizoncore.item;

import com.horizonbuilders.horizoncore.entity.HoverboardEntity;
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

public class AirCellItem extends Item {
    public static final float AIR_REFILL_AMOUNT = 65.0F;

    public AirCellItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Refuel currently ridden hoverboard mid-ride
        if (player.getVehicle() instanceof HoverboardEntity board) {
            if (board.getAir() >= board.getTier().maxAir - 0.5F) {
                if (!level.isClientSide()) {
                    player.sendOverlayMessage(
                            Component.literal("⚡ Air Tank is already full!").withStyle(ChatFormatting.YELLOW)
                    );
                }
                return InteractionResult.PASS;
            }
            if (!level.isClientSide()) {
                board.addAir(AIR_REFILL_AMOUNT);
                level.playSound(
                        null,
                        player.blockPosition(),
                        SoundEvents.BREEZE_IDLE_AIR,
                        SoundSource.PLAYERS,
                        0.9F,
                        1.4F
                );
                player.sendOverlayMessage(
                        Component.literal("⚡ +65 Air Refilled!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                );
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            return InteractionResult.SUCCESS;
        }

        // Or refuel a hoverboard held in the other hand
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack otherStack = player.getItemInHand(otherHand);
        if (otherStack.getItem() instanceof HoverboardItem boardItem) {
            HoverboardTier tier = boardItem.getTier();
            float current = HoverboardItem.getStoredAir(otherStack, tier);
            if (current >= tier.maxAir - 0.5F) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide()) {
                HoverboardItem.setStoredAir(otherStack, current + AIR_REFILL_AMOUNT, tier);
                level.playSound(
                        null,
                        player.blockPosition(),
                        SoundEvents.BREEZE_IDLE_AIR,
                        SoundSource.PLAYERS,
                        0.9F,
                        1.4F
                );
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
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
        tooltip.accept(Component.literal("Restores +65 Air to Extreme Gear Hoverboards").withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.literal("Right-Click while riding or holding a board in offhand").withStyle(ChatFormatting.DARK_GRAY));
    }
}
