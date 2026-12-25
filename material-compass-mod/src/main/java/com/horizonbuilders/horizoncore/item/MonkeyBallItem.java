package com.horizonbuilders.horizoncore.item;

import com.horizonbuilders.horizoncore.HorizonCoreMod;
import com.horizonbuilders.horizoncore.entity.MonkeyBallEntity;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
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

public class MonkeyBallItem extends Item {
    private final MonkeyBallVariant variant;

    public MonkeyBallItem(MonkeyBallVariant variant, Properties properties) {
        super(properties);
        this.variant = variant;
    }

    public MonkeyBallVariant getVariant() {
        return variant;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.isPassenger()) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            MonkeyBallEntity ball = new MonkeyBallEntity(HorizonCoreMod.MONKEY_BALL_ENTITY.get(), level);
            ball.setVariant(variant);
            ball.setPos(player.getX(), player.getY() + 0.05D, player.getZ());
            ball.setYRot(player.getYRot());
            ball.setYHeadRot(player.getYRot());

            if (stack.has(DataComponents.CUSTOM_NAME)) {
                ball.setCustomName(stack.getHoverName());
            }

            level.addFreshEntity(ball);
            player.startRiding(ball);

            level.playSound(
                    null,
                    player.blockPosition(),
                    SoundEvents.SLIME_JUMP,
                    SoundSource.PLAYERS,
                    0.85F,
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
        tooltip.accept(
                Component.literal("Super Monkey Ball • ")
                        .withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(variant.displayName).withStyle(variant.color, ChatFormatting.BOLD))
        );
        tooltip.accept(
                Component.literal("✦ " + variant.specialty)
                        .withStyle(variant.color)
        );
        tooltip.accept(
                Component.literal("✦ Zero Fall Damage • Floats on Water • Downhill Momentum & Elastic Bounce")
                        .withStyle(ChatFormatting.YELLOW)
        );
        tooltip.accept(
                Component.literal("Right-Click: Hop Inside • Shift: Pack Up • Space: Bounce Hop • Ctrl+W: Spin Dash")
                        .withStyle(ChatFormatting.DARK_GRAY)
        );
    }
}
