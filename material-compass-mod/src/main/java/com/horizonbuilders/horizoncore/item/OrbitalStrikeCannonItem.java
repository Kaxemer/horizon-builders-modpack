package com.horizonbuilders.horizoncore.item;

import com.horizonbuilders.horizoncore.event.SuperWeaponEvents;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Orbital Strike Designator — Reusable handheld Orbital Strike Cannon!
 * Aim up to 160 blocks away and Right-Click to paint a sky-to-ground orbital laser strike:
 * - Mode 1: Nuke Strike (massive crater + shockwave + thunder)
 * - Mode 2: Stab Strike (classic OSC 5x5 vertical bore 48 blocks straight down + 120 boss dmg)
 * - Mode 3: Tactical Strike (zero block grief + 90 AOE boss-melting shockwave)
 */
public class OrbitalStrikeCannonItem extends Item {
    private static final String TAG_MODE = "osc_mode";
    private static final double RANGE = 160.0D;

    public OrbitalStrikeCannonItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                int next = (getModeIndex(stack) + 1) % 3;
                setModeIndex(stack, next);
                level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.8F, 1.3F);
                player.sendOverlayMessage(
                        Component.literal("✦ Orbital Strike Mode: ")
                                .withStyle(ChatFormatting.GOLD)
                                .append(modeLabel(next))
                );
            }
            return InteractionResult.SUCCESS;
        }

        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide() && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            Vec3 eye = sp.getEyePosition();
            Vec3 end = eye.add(sp.getLookAngle().scale(RANGE));
            BlockHitResult hit = sl.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, sp));
            if (hit.getType() == HitResult.Type.MISS) {
                sp.sendOverlayMessage(
                        Component.literal("✦ Orbital Lock Failed: Aim at terrain or a target within 160 blocks!")
                                .withStyle(ChatFormatting.RED)
                );
                return InteractionResult.FAIL;
            }

            Vec3 target = hit.getLocation();
            int modeIdx = getModeIndex(stack);
            SuperWeaponEvents.OrbitalMode mode = switch (modeIdx) {
                case 1 -> SuperWeaponEvents.OrbitalMode.STAB;
                case 2 -> SuperWeaponEvents.OrbitalMode.TACTICAL;
                default -> SuperWeaponEvents.OrbitalMode.NUKE;
            };

            SuperWeaponEvents.scheduleOrbitalStrike(sl, sp, target, mode);
            sp.getCooldowns().addCooldown(stack, SuperWeaponEvents.scaleCooldown(160));
            sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2F, 1.4F);

            int dist = (int) Math.round(eye.distanceTo(target));
            sp.sendOverlayMessage(
                    Component.literal("☄ ORBITAL STRIKE LOCKED [")
                            .withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                            .append(modeLabel(modeIdx))
                            .append(Component.literal("] — " + dist + "m • Impact in 2.0s!").withStyle(ChatFormatting.GOLD))
            );
        }

        return InteractionResult.SUCCESS;
    }

    private static int getModeIndex(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        return cd == null ? 0 : Math.floorMod(cd.copyTag().getIntOr(TAG_MODE, 0), 3);
    }

    private static void setModeIndex(ItemStack stack, int idx) {
        CustomData cd = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = cd.copyTag();
        tag.putInt(TAG_MODE, idx);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    private static Component modeLabel(int idx) {
        return switch (idx) {
            case 1 -> Component.literal("Stab Bore (5x5 Vertical Shaft)").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
            case 2 -> Component.literal("Tactical Strike (No Block Grief)").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
            default -> Component.literal("Nuke Strike (Orbital Crater)").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        };
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay tooltipDisplay,
            Consumer<Component> tooltipAdder,
            TooltipFlag flag
    ) {
        tooltipAdder.accept(Component.literal("★ UNIQUE WORLD RELIC • Only 1 Exists Per World ★").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        tooltipAdder.accept(Component.literal("Active Mode: ").withStyle(ChatFormatting.GRAY).append(modeLabel(getModeIndex(stack))));
        tooltipAdder.accept(Component.literal("Right-Click: Paint orbital laser target (up to 160m)").withStyle(ChatFormatting.AQUA));
        tooltipAdder.accept(Component.literal("Sneak + Right-Click: Switch Nuke / Stab Bore / No-Grief").withStyle(ChatFormatting.YELLOW));
        tooltipAdder.accept(Component.literal("Never breaks • Orbital Command Spire Trial Reward (/trials)").withStyle(ChatFormatting.DARK_GRAY));
    }
}
