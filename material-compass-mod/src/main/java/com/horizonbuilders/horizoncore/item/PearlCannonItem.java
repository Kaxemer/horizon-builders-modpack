package com.horizonbuilders.horizoncore.item;

import com.horizonbuilders.horizoncore.event.SuperWeaponEvents;
import java.util.List;
import java.util.Optional;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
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
 * Hyper-Velocity Pearl & Mob Cannon — Reusable Ender Pearl Cannon + Mob Cannon!
 * - Mode 1: Quantum Warp Shot (250-block zero-gravity supersonic pearl warp, zero fall damage)
 * - Mode 2: Mob Cannon (Right-Click a mob to load into Stasis Chamber -> Right-Click again to BLAST it
 *           at supersonic speed for a 45-dmg impact explosion! Or Right-Click empty to launch nearby mobs!)
 * - Mode 3: Gravity Vortex Shot (fires a singularity pearl that pulls mobs inward then launches them sky-high)
 */
public class PearlCannonItem extends Item {
    private static final String TAG_MODE = "pearl_mode";
    private static final String TAG_MOB_ID = "loaded_mob_id";
    private static final String TAG_MOB_NAME = "loaded_mob_name";

    public PearlCannonItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                int next = (getModeIndex(stack) + 1) % 3;
                setModeIndex(stack, next);
                level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.8F, 1.35F);
                player.sendOverlayMessage(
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
                // Mode 1: Supersonic 250-block Quantum Warp Pearl
                SuperWeaponEvents.launchQuantumPearl(sl, sp, sp.getEyePosition().add(look.scale(1.0D)), look, false);
                sp.getCooldowns().addCooldown(stack, SuperWeaponEvents.scaleCooldown(25));
                sl.playSound(null, sp.blockPosition(), SoundEvents.ENDER_PEARL_THROW, SoundSource.PLAYERS, 1.2F, 1.6F);
                sl.playSound(null, sp.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.8F, 1.4F);
            } else if (mode == 1) {
                // Mode 2: Mob Cannon (Capture & Supersonic Launch OR Mass Mob Yeet)
                handleMobCannon(sl, sp, stack, look);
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

    private void handleMobCannon(ServerLevel level, ServerPlayer player, ItemStack stack, Vec3 look) {
        String loadedId = getLoadedMobId(stack);
        if (!loadedId.isEmpty()) {
            // Fire the loaded mob from the Stasis Chamber at supersonic cannon speed!
            String mobName = getLoadedMobName(stack);
            clearLoadedMob(stack);

            Identifier id = Identifier.tryParse(loadedId);
            Optional<EntityType<?>> typeOpt = id != null ? BuiltInRegistries.ENTITY_TYPE.getOptional(id) : Optional.empty();
            if (typeOpt.isPresent()) {
                Entity created = typeOpt.get().create(level, EntitySpawnReason.TRIGGERED);
                if (created instanceof LivingEntity mob) {
                    Vec3 muzzle = player.getEyePosition().add(look.scale(1.8D));
                    mob.snapTo(muzzle.x, muzzle.y, muzzle.z, player.getYRot(), 0.0F);
                    Vec3 launchVel = look.scale(3.4D).add(0.0D, 0.25D, 0.0D);
                    mob.setDeltaMovement(launchVel);
                    level.addFreshEntity(mob);
                    SuperWeaponEvents.trackLaunchedMob(level, player, mob, launchVel);

                    level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.5F, 0.75F);
                    level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9F, 1.5F);
                    level.sendParticles(ParticleTypes.EXPLOSION, muzzle.x, muzzle.y, muzzle.z, 3, 0.3, 0.3, 0.3, 0.0);
                    player.getCooldowns().addCooldown(stack, SuperWeaponEvents.scaleCooldown(30));
                    player.sendOverlayMessage(
                            Component.literal("★ MOB CANNON FIRED: " + mobName + "! ★")
                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    );
                    return;
                }
            }
        }

        // Try to capture the living mob the player is looking at (up to 18 blocks)
        LivingEntity aimed = findAimedMob(level, player, 18.0D);
        if (aimed != null) {
            Identifier typeId = BuiltInRegistries.ENTITY_TYPE.getKey(aimed.getType());
            String name = aimed.getDisplayName().getString();
            setLoadedMob(stack, typeId.toString(), name);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, aimed.getX(), aimed.getY() + 0.8D, aimed.getZ(), 28, 0.5, 0.6, 0.5, 0.08);
            level.playSound(null, aimed.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.5F);
            aimed.discard();

            player.getCooldowns().addCooldown(stack, SuperWeaponEvents.scaleCooldown(15));
            player.sendOverlayMessage(
                    Component.literal("✦ LOADED INTO CHAMBER: ")
                            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                            .append(Component.literal(name + " — Right-Click to BLAST!").withStyle(ChatFormatting.GOLD))
            );
            return;
        }

        // Empty chamber + not aiming at a specific mob -> Shockwave Mob Yeet all mobs in a 10-block cone!
        AABB box = player.getBoundingBox().inflate(10.0D);
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != player && !(e instanceof Player));
        if (nearby.isEmpty()) {
            player.sendOverlayMessage(
                    Component.literal("✦ Aim at any mob to load it into the Mob Cannon chamber!")
                            .withStyle(ChatFormatting.GRAY)
            );
            return;
        }
        int launched = 0;
        for (LivingEntity mob : nearby) {
            Vec3 launchVel = look.scale(2.8D).add(0.0D, 0.65D, 0.0D);
            mob.setDeltaMovement(launchVel);
            SuperWeaponEvents.trackLaunchedMob(level, player, mob, launchVel);
            launched++;
        }
        level.playSound(null, player.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.5F, 0.7F);
        level.sendParticles(ParticleTypes.SONIC_BOOM, player.getX() + look.x * 2.0D, player.getEyeY() + look.y * 2.0D, player.getZ() + look.z * 2.0D, 2, 0.3, 0.3, 0.3, 0.0);
        player.getCooldowns().addCooldown(stack, SuperWeaponEvents.scaleCooldown(45));
        player.sendOverlayMessage(
                Component.literal("★ MOB CANNON SHOCKWAVE! Launched " + launched + " mobs! ★")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
        );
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
        return cd == null ? "" : cd.copyTag().getStringOr(TAG_MOB_ID, "");
    }

    private static String getLoadedMobName(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        return cd == null ? "Mob" : cd.copyTag().getStringOr(TAG_MOB_NAME, "Mob");
    }

    private static void setLoadedMob(ItemStack stack, String id, String name) {
        CustomData cd = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = cd.copyTag();
        tag.putString(TAG_MOB_ID, id);
        tag.putString(TAG_MOB_NAME, name);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    private static void clearLoadedMob(ItemStack stack) {
        CustomData cd = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = cd.copyTag();
        tag.remove(TAG_MOB_ID);
        tag.remove(TAG_MOB_NAME);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    private static Component modeLabel(int idx) {
        return switch (idx) {
            case 1 -> Component.literal("Mob Cannon (Capture & Explosive Launch)").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
            case 2 -> Component.literal("Gravity Vortex Shot (Singularity Pull)").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
            default -> Component.literal("Quantum Warp Shot (250m Instant Pearl)").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD);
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
        tooltipAdder.accept(Component.literal("★ SUPER WEAPON • Hyper-Velocity Pearl & Mob Cannon ★").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        tooltipAdder.accept(Component.literal("Active Mode: ").withStyle(ChatFormatting.GRAY).append(modeLabel(getModeIndex(stack))));
        String loaded = getLoadedMobId(stack);
        if (!loaded.isEmpty()) {
            tooltipAdder.accept(Component.literal("Chamber Loaded: ").withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(getLoadedMobName(stack)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        }
        tooltipAdder.accept(Component.literal("Right-Click: Warp 250m / Load & Blast Mobs / Gravity Vortex").withStyle(ChatFormatting.AQUA));
        tooltipAdder.accept(Component.literal("Sneak + Right-Click: Switch mode").withStyle(ChatFormatting.YELLOW));
        tooltipAdder.accept(Component.literal("Never breaks • Consumes zero Ender Pearls").withStyle(ChatFormatting.DARK_GRAY));
    }
}
