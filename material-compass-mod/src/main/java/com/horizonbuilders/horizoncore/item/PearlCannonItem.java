package com.horizonbuilders.horizoncore.item;

import com.horizonbuilders.horizoncore.event.SuperWeaponEvents;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Hyper-Velocity Pearl & Mob Cannon — Unique World Relic (Void Singularity Sanctum, The End)!
 * - Sneak + Right-Click while aiming at ANY mob: Scans & loads that mob's data into the Pearl Matrix!
 * - Sneak + Right-Click in air / terrain: Cycles fire modes:
 *   1. Orbital Mob-Pearl Strike (Default): Aims up to 160m & rains down 8 Quantum Ender Pearls from orbit,
 *      each bursting on impact to materialize your loaded mob across the strike zone!
 *   2. Quantum Warp Shot: Supersonic 250m zero-gravity personal Ender Pearl warp (zero fall damage).
 *   3. Gravity Singularity Pearl: Opens a 3s Gravity Vortex pulling mobs inward then launching them sky-high.
 */
public class PearlCannonItem extends Item {
    private static final String TAG_MODE = "pearl_mode";
    private static final String TAG_MOB_ID = "loaded_mob_id";
    private static final String TAG_MOB_NAME = "loaded_mob_name";
    private static final String DEFAULT_MOB_ID = "minecraft:creeper";
    private static final String DEFAULT_MOB_NAME = "Creeper";
    private static final double STRIKE_RANGE = 160.0D;

    public PearlCannonItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide() && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                // Sneak + Right-Click while aiming at a mob -> Scan & imprint that mob's data into the Cannon!
                LivingEntity aimed = findAimedMob(sl, sp, 24.0D);
                if (aimed != null) {
                    Identifier typeId = BuiltInRegistries.ENTITY_TYPE.getKey(aimed.getType());
                    String idStr = typeId.toString();
                    if ("minecraft:ender_dragon".equals(idStr) || "minecraft:wither".equals(idStr)) {
                        sp.sendOverlayMessage(
                                Component.literal("✦ Boss too massive for Pearl Matrix — scan another mob!")
                                        .withStyle(ChatFormatting.RED)
                        );
                        return InteractionResult.FAIL;
                    }
                    String name = aimed.getType().getDescription().getString();
                    setLoadedMob(stack, idStr, name);
                    sl.sendParticles(ParticleTypes.REVERSE_PORTAL, aimed.getX(), aimed.getY() + 0.9D, aimed.getZ(), 32, 0.5, 0.7, 0.5, 0.08);
                    sl.playSound(null, aimed.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1F, 1.45F);
                    sl.playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.5F);
                    sp.sendOverlayMessage(
                            Component.literal("✦ MOB DATA LOADED: ")
                                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                                    .append(Component.literal(name).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                                    .append(Component.literal(" — Right-Click to launch 8-Pearl Orbital Drop!").withStyle(ChatFormatting.GRAY))
                    );
                    return InteractionResult.SUCCESS;
                }

                // Otherwise cycle fire mode
                int next = (getModeIndex(stack) + 1) % 3;
                setModeIndex(stack, next);
                sl.playSound(null, sp.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.8F, 1.35F);
                sp.sendOverlayMessage(
                        Component.literal("✦ Pearl Cannon Mode: ")
                                .withStyle(ChatFormatting.LIGHT_PURPLE)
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
                // Mode 1: Orbital Mob-Pearl Barrage (8 Quantum Pearls dropping from orbit onto target up to 160m!)
                Vec3 eye = sp.getEyePosition();
                BlockHitResult hit = sl.clip(new ClipContext(
                        eye, eye.add(look.scale(STRIKE_RANGE)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, sp
                ));
                if (hit.getType() == HitResult.Type.MISS) {
                    sp.sendOverlayMessage(
                            Component.literal("✦ Pearl Lock Failed: Aim at terrain or a target within 160 blocks!")
                                    .withStyle(ChatFormatting.RED)
                    );
                    return InteractionResult.FAIL;
                }

                Vec3 target = hit.getLocation();
                String mobId = getLoadedMobId(stack);
                String mobName = getLoadedMobName(stack);
                SuperWeaponEvents.scheduleMobPearlBarrage(sl, sp, target, mobId, 8);
                sp.getCooldowns().addCooldown(stack, SuperWeaponEvents.scaleCooldown(100));
                sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.6F);
                sl.playSound(null, sp.blockPosition(), SoundEvents.ENDER_PEARL_THROW, SoundSource.PLAYERS, 1.2F, 1.4F);

                int dist = (int) Math.round(eye.distanceTo(target));
                sp.sendOverlayMessage(
                        Component.literal("✦ ORBITAL MOB-PEARL BARRAGE LOCKED [8x ")
                                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
                                .append(Component.literal(mobName).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                                .append(Component.literal("] — " + dist + "m!").withStyle(ChatFormatting.AQUA))
                );
            } else if (mode == 1) {
                // Mode 2: Supersonic 250-block Quantum Warp Pearl
                SuperWeaponEvents.launchQuantumPearl(sl, sp, sp.getEyePosition().add(look.scale(1.0D)), look, false);
                sp.getCooldowns().addCooldown(stack, SuperWeaponEvents.scaleCooldown(25));
                sl.playSound(null, sp.blockPosition(), SoundEvents.ENDER_PEARL_THROW, SoundSource.PLAYERS, 1.2F, 1.6F);
                sl.playSound(null, sp.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.8F, 1.4F);
            } else {
                // Mode 3: Gravity Singularity Vortex Shot
                SuperWeaponEvents.launchQuantumPearl(sl, sp, sp.getEyePosition().add(look.scale(1.0D)), look, true);
                sp.getCooldowns().addCooldown(stack, SuperWeaponEvents.scaleCooldown(60));
                sl.playSound(null, sp.blockPosition(), SoundEvents.ENDER_EYE_LAUNCH, SoundSource.PLAYERS, 1.2F, 0.75F);
                sp.sendOverlayMessage(Component.literal("✦ GRAVITY SINGULARITY PEARL FIRED!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            }
        }

        return InteractionResult.SUCCESS;
    }

    private static LivingEntity findAimedMob(ServerLevel level, ServerPlayer player, double maxRange) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        LivingEntity best = null;
        double bestDist = maxRange;

        AABB search = player.getBoundingBox().expandTowards(look.scale(maxRange)).inflate(2.0D);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, search, m -> m.isAlive() && m != player && !(m instanceof Player))) {
            Vec3 toMob = e.getBoundingBox().getCenter().subtract(eye);
            double dist = toMob.length();
            if (dist > bestDist || dist < 0.5D) {
                continue;
            }
            double dot = toMob.normalize().dot(look);
            if (dot > 0.94D) {
                bestDist = dist;
                best = e;
            }
        }
        return best;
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

    private static String getLoadedMobId(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) {
            return DEFAULT_MOB_ID;
        }
        String s = cd.copyTag().getStringOr(TAG_MOB_ID, "");
        return s.isEmpty() ? DEFAULT_MOB_ID : s;
    }

    private static String getLoadedMobName(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) {
            return DEFAULT_MOB_NAME;
        }
        String s = cd.copyTag().getStringOr(TAG_MOB_NAME, "");
        return s.isEmpty() ? DEFAULT_MOB_NAME : s;
    }

    private static void setLoadedMob(ItemStack stack, String id, String name) {
        CustomData cd = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = cd.copyTag();
        tag.putString(TAG_MOB_ID, id);
        tag.putString(TAG_MOB_NAME, name);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    private static Component modeLabel(int idx) {
        return switch (idx) {
            case 1 -> Component.literal("Quantum Warp Shot (250m Instant Pearl)").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
            case 2 -> Component.literal("Gravity Vortex Shot (Singularity Pull)").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD);
            default -> Component.literal("Orbital Mob-Pearl Barrage (8x Sky Drop)").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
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
        tooltipAdder.accept(Component.literal("★ UNIQUE WORLD RELIC • Only 1 Exists Per World ★").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        tooltipAdder.accept(Component.literal("Active Mode: ").withStyle(ChatFormatting.GRAY).append(modeLabel(getModeIndex(stack))));
        tooltipAdder.accept(Component.literal("Loaded Mob Data: ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal(getLoadedMobName(stack)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        tooltipAdder.accept(Component.literal("Sneak + Right-Click a Mob: Load/Imprint its Mob Data").withStyle(ChatFormatting.YELLOW));
        tooltipAdder.accept(Component.literal("Right-Click: Fire 8-Pearl Orbital Mob Drop / 250m Warp / Vortex").withStyle(ChatFormatting.AQUA));
        tooltipAdder.accept(Component.literal("Sneak + Right-Click Air: Switch mode • Trial Reward (/trials)").withStyle(ChatFormatting.DARK_GRAY));
    }
}
