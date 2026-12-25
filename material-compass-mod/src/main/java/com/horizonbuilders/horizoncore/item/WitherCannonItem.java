package com.horizonbuilders.horizoncore.item;

import com.horizonbuilders.horizoncore.event.SuperWeaponEvents;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Wither Railgun Cannon — Reusable handheld Wither artillery!
 * - Mode 1: Blue Wither Railgun (high-velocity Dangerous Blue Wither Skull breaking obsidian & stone)
 * - Mode 2: Wither Salvo (5-skull rapid barrage spread)
 * - Mode 3: Tactical Wither Beam (48-block piercing Wither III beam with ZERO block grief)
 */
public class WitherCannonItem extends Item {
    private static final String TAG_MODE = "wither_cannon_mode";

    public WitherCannonItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                int next = (getModeIndex(stack) + 1) % 3;
                setModeIndex(stack, next);
                level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.8F, 1.15F);
                player.sendOverlayMessage(
                        Component.literal("✦ Wither Cannon Mode: ")
                                .withStyle(ChatFormatting.DARK_PURPLE)
                                .append(modeLabel(next))
                );
            }
            return InteractionResult.SUCCESS;
        }

        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide() && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            int mode = getModeIndex(stack);
            Vec3 look = sp.getLookAngle().normalize();

            if (mode == 0) {
                // Hyper-velocity Dangerous Blue Wither Skull Railgun
                SuperWeaponEvents.spawnRailgunWitherSkull(sl, sp, look, true, 3.0D);
                sp.getCooldowns().addCooldown(stack, SuperWeaponEvents.scaleCooldown(40));
                sp.sendOverlayMessage(Component.literal("☠ BLUE WITHER RAILGUN FIRED!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            } else if (mode == 1) {
                // 5-Skull Wither Salvo Barrage
                SuperWeaponEvents.scheduleWitherSalvo(sl, sp, 5);
                sp.getCooldowns().addCooldown(stack, SuperWeaponEvents.scaleCooldown(70));
                sp.sendOverlayMessage(Component.literal("☠ WITHER SALVO BARRAGE (5x)!").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
            } else {
                // Tactical No-Grief 48-Block Piercing Wither Beam
                fireTacticalWitherBeam(sl, sp, look);
                sp.getCooldowns().addCooldown(stack, SuperWeaponEvents.scaleCooldown(50));
            }
        }

        return InteractionResult.SUCCESS;
    }

    private static void fireTacticalWitherBeam(ServerLevel level, ServerPlayer player, Vec3 look) {
        Vec3 start = player.getEyePosition();
        Set<Integer> hitIds = new HashSet<>();
        float dmg = 42.0F * SuperWeaponEvents.damageScale();
        int hits = 0;

        for (double d = 1.5D; d <= 48.0D; d += 0.9D) {
            Vec3 pt = start.add(look.scale(d));
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pt.x, pt.y, pt.z, 2, 0.14, 0.14, 0.14, 0.01);
            if (((int) d) % 3 == 0) {
                level.sendParticles(ParticleTypes.SMOKE, pt.x, pt.y, pt.z, 2, 0.2, 0.2, 0.2, 0.01);
            }
            AABB box = new AABB(pt, pt).inflate(1.5D);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != player)) {
                if (hitIds.add(target.getId())) {
                    target.hurtServer(level, level.damageSources().indirectMagic(player, player), dmg);
                    target.addEffect(new MobEffectInstance(MobEffects.WITHER, 140, 2));
                    level.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + 1.0D, target.getZ(), 2, 0.3, 0.3, 0.3, 0.0);
                    hits++;
                }
            }
        }

        level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 1.3F, 0.65F);
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.85F, 1.25F);
        player.sendOverlayMessage(
                Component.literal("☠ TACTICAL WITHER BEAM!" + (hits > 0 ? " (" + hits + " pierced)" : ""))
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
        );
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
            case 1 -> Component.literal("Wither Salvo (5x Skull Barrage)").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD);
            case 2 -> Component.literal("Tactical Wither Beam (No Grief)").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
            default -> Component.literal("Blue Wither Railgun (Obsidian Breaker)").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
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
        tooltipAdder.accept(Component.literal("★ UNIQUE WORLD RELIC • Only 1 Exists Per World ★").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        tooltipAdder.accept(Component.literal("Active Mode: ").withStyle(ChatFormatting.GRAY).append(modeLabel(getModeIndex(stack))));
        tooltipAdder.accept(Component.literal("Right-Click: Fire Wither Skull Railgun / Salvo / Beam").withStyle(ChatFormatting.AQUA));
        tooltipAdder.accept(Component.literal("Sneak + Right-Click: Switch fire mode").withStyle(ChatFormatting.YELLOW));
        tooltipAdder.accept(Component.literal("Never breaks • Obsidian Citadel Trial Reward (/trials)").withStyle(ChatFormatting.DARK_GRAY));
    }
}
