package com.horizonbuilders.horizoncore.item;

import com.horizonbuilders.horizoncore.entity.MonkeyBallEntity;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.level.Level;

/**
 * Iconic Super Monkey Ball Golden Banana:
 * - On foot: Tasty golden snack granting Speed II & Jump Boost II.
 * - Inside a Monkey Ball: Right-click for instant BANANA TURBO speed surge!
 */
public class GoldenBananaItem extends Item {
    public static final FoodProperties BANANA_FOOD = new FoodProperties(5, 0.8F, true);

    public static final Consumable BANANA_CONSUMABLE = Consumables.defaultFood()
            .onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
                    new MobEffectInstance(MobEffects.SPEED, 300, 1),
                    new MobEffectInstance(MobEffects.JUMP_BOOST, 300, 1)
            )))
            .build();

    public GoldenBananaItem(Properties properties) {
        super(properties.food(BANANA_FOOD, BANANA_CONSUMABLE));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getVehicle() instanceof MonkeyBallEntity ball) {
            if (!level.isClientSide()) {
                ball.activateBananaTurbo(player);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            return InteractionResult.SUCCESS;
        }
        return super.use(level, player, hand);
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
                Component.literal("★ Inside a Monkey Ball: Instant BANANA TURBO Surge!")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
        );
        tooltip.accept(
                Component.literal("On Foot: Grants Speed II & Jump Boost II (15s)")
                        .withStyle(ChatFormatting.YELLOW)
        );
    }
}
