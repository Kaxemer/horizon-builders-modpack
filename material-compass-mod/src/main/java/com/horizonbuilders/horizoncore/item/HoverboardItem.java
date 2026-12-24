package com.horizonbuilders.horizoncore.item;

import com.horizonbuilders.horizoncore.HorizonCoreMod;
import com.horizonbuilders.horizoncore.entity.HoverboardEntity;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public class HoverboardItem extends Item {
    public static final String TAG_AIR = "air";
    private final HoverboardTier tier;

    public HoverboardItem(HoverboardTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public HoverboardTier getTier() {
        return tier;
    }

    public static float getStoredAir(ItemStack stack, HoverboardTier tier) {
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return data.copyTag().getFloatOr(TAG_AIR, tier.maxAir);
    }

    public static void setStoredAir(ItemStack stack, float air, HoverboardTier tier) {
        CustomData existing = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = existing.copyTag();
        tag.putFloat(TAG_AIR, Math.max(0.0F, Math.min(tier.maxAir, air)));
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getStoredAir(stack, tier) < tier.maxAir - 0.5F;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        float pct = Math.max(0.0F, Math.min(1.0F, getStoredAir(stack, tier) / tier.maxAir));
        return Math.round(pct * 13.0F);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return switch (tier) {
            case BLUE_STAR -> 0x38E8FF;
            case AMETHYST_SURGE -> 0xD26BFF;
            case HYPER_NOVA -> 0xFFB838;
        };
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.isPassenger()) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            HoverboardEntity board = new HoverboardEntity(HorizonCoreMod.HOVERBOARD_ENTITY.get(), level);
            board.setTier(tier);
            board.setAir(getStoredAir(stack, tier));
            board.setPos(player.getX(), player.getY() + 0.15D, player.getZ());
            board.setYRot(player.getYRot());
            board.setYHeadRot(player.getYRot());

            if (stack.has(DataComponents.CUSTOM_NAME)) {
                board.setCustomName(stack.getHoverName());
            }

            level.addFreshEntity(board);
            player.startRiding(board);

            level.playSound(
                    null,
                    player.blockPosition(),
                    SoundEvents.WIND_CHARGE_BURST.value(),
                    SoundSource.PLAYERS,
                    0.75F,
                    1.35F
            );

            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }

        return InteractionResult.SUCCESS;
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
        int air = Math.round(getStoredAir(stack, tier));
        int max = Math.round(tier.maxAir);
        tooltip.accept(
                Component.literal("Extreme Gear • ")
                        .withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(tier.displayName).withStyle(tier.color, ChatFormatting.BOLD))
        );
        tooltip.accept(
                Component.literal("Air Tank: ")
                        .withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(air + " / " + max).withStyle(ChatFormatting.AQUA))
        );
        if (tier.canSkimLava) {
            tooltip.accept(Component.literal("✦ Skims Water & Lava (+Fire Immunity)").withStyle(ChatFormatting.GOLD));
        } else {
            tooltip.accept(Component.literal("✦ Skims Water & Glides Over Terrain").withStyle(ChatFormatting.AQUA));
        }
        tooltip.accept(Component.literal("Right-Click: Deploy & Ride • Shift: Pack Up").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.accept(Component.literal("Ctrl: Air Boost • Space: Jump (Land Tricks = +Air!)").withStyle(ChatFormatting.DARK_GRAY));
    }
}
