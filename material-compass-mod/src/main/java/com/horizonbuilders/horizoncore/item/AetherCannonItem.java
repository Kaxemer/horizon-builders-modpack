package com.horizonbuilders.horizoncore.item;

import com.horizonbuilders.horizoncore.event.SuperWeaponEvents;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Aether Nova Cannon — Reusable handheld Plasma Beam & Mountain-Tunneling Super Weapon!
 * - Mode 1: Hyper Plasma Beam (80-block piercing golden-cyan railgun + radiant nova detonation)
 * - Mode 2: Bunker Buster Wave (blasts a massive 5-wide, 28-deep tunnel straight through mountains!)
 * - Mode 3: Tactical Nova (same 80-block piercing beam + lightning + 65 AOE dmg with ZERO block grief)
 */
public class AetherCannonItem extends Item {
    private static final String TAG_MODE = "aether_cannon_mode";

    public AetherCannonItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                int next = (getModeIndex(stack) + 1) % 3;
                setModeIndex(stack, next);
                level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.8F, 1.4F);
                player.sendOverlayMessage(
                        Component.literal("✦ Aether Nova Mode: ")
                                .withStyle(ChatFormatting.AQUA)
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
            if (mode == 1) {
                fireBunkerBuster(sl, sp);
                sp.getCooldowns().addCooldown(stack, SuperWeaponEvents.scaleCooldown(90));
            } else {
                firePlasmaBeam(sl, sp, mode == 0);
                sp.getCooldowns().addCooldown(stack, SuperWeaponEvents.scaleCooldown(80));
            }
        }

        return InteractionResult.SUCCESS;
    }

    private static void firePlasmaBeam(ServerLevel level, ServerPlayer player, boolean destructiveNova) {
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        double maxDist = 80.0D;

        BlockHitResult clip = level.clip(new ClipContext(
                start, start.add(look.scale(maxDist)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player
        ));
        double beamLen = clip.getType() != HitResult.Type.MISS
                ? Math.min(maxDist, start.distanceTo(clip.getLocation()))
                : maxDist;

        Set<Integer> hitIds = new HashSet<>();
        float beamDmg = (destructiveNova ? 55.0F : 65.0F) * SuperWeaponEvents.damageScale();
        int pierced = 0;

        for (double d = 1.5D; d <= beamLen; d += 0.85D) {
            Vec3 pt = start.add(look.scale(d));
            level.sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 2, 0.12, 0.12, 0.12, 0.01);
            if (((int) d) % 4 == 0) {
                level.sendParticles(ParticleTypes.SONIC_BOOM, pt.x, pt.y, pt.z, 1, 0.0, 0.0, 0.0, 0.0);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pt.x, pt.y, pt.z, 4, 0.35, 0.35, 0.35, 0.06);
            }
            AABB box = new AABB(pt, pt).inflate(1.8D);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != player)) {
                if (hitIds.add(target.getId())) {
                    target.hurtServer(level, level.damageSources().indirectMagic(player, player), beamDmg);
                    target.setRemainingFireTicks(100);
                    pierced++;
                }
            }
        }

        Vec3 impact = start.add(look.scale(beamLen));
        boolean allowBoom = destructiveNova && SuperWeaponEvents.canDestroyBlocks();
        level.explode(player, impact.x, impact.y, impact.z, allowBoom ? 6.5F : 4.5F, false,
                allowBoom ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);

        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.snapTo(impact.x, impact.y, impact.z, 0.0F, 0.0F);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }

        SuperWeaponEvents.damageAndLaunchEntities(level, player, impact, 11.0D, 45.0F * SuperWeaponEvents.damageScale(), 1.8D, 0.85D);
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.2F, 1.15F);
        level.playSound(null, BlockPos.containing(impact), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.5F, 0.75F);

        player.sendOverlayMessage(
                Component.literal("⚡ AETHER NOVA BEAM FIRED!" + (pierced > 0 ? " (" + pierced + " enemies vaporized)" : ""))
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
        );
    }

    private static void fireBunkerBuster(ServerLevel level, ServerPlayer player) {
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        boolean destroy = SuperWeaponEvents.canDestroyBlocks();
        int broken = 0;

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (double d = 3.0D; d <= 28.0D; d += 1.2D) {
            Vec3 center = start.add(look.scale(d));
            level.sendParticles(ParticleTypes.SONIC_BOOM, center.x, center.y, center.z, 1, 0.0, 0.0, 0.0, 0.0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z, 6, 1.2, 1.2, 1.2, 0.05);

            if (destroy) {
                BlockPos cPos = BlockPos.containing(center);
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dy = -2; dy <= 2; dy++) {
                        for (int dz = -2; dz <= 2; dz++) {
                            if (dx * dx + dy * dy + dz * dz > 6) {
                                continue;
                            }
                            cursor.set(cPos.getX() + dx, cPos.getY() + dy, cPos.getZ() + dz);
                            if (SuperWeaponEvents.isBreakableForSuperWeapon(level, cursor)) {
                                level.setBlock(cursor, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                                broken++;
                            }
                        }
                    }
                }
            }
            SuperWeaponEvents.damageAndLaunchEntities(level, player, center, 3.5D, 50.0F * SuperWeaponEvents.damageScale(), 1.2D, 0.5D);
        }

        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.0F, 0.65F);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0F, 0.7F);
        player.sendOverlayMessage(
                Component.literal("⚡ BUNKER BUSTER WAVE!" + (destroy ? " (" + broken + " blocks bored)" : " (Block destruction disabled in config)"))
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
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
            case 1 -> Component.literal("Bunker Buster Wave (Mountain Tunnel)").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
            case 2 -> Component.literal("Tactical Nova (No Block Grief)").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
            default -> Component.literal("Hyper Plasma Beam (80m Railgun + Nova)").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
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
        tooltipAdder.accept(Component.literal("★ UNIQUE WORLD RELIC • Only 1 Exists Per World ★").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        tooltipAdder.accept(Component.literal("Active Mode: ").withStyle(ChatFormatting.GRAY).append(modeLabel(getModeIndex(stack))));
        tooltipAdder.accept(Component.literal("Right-Click: Fire 80m Plasma Beam / Mountain Tunnel / Nova").withStyle(ChatFormatting.AQUA));
        tooltipAdder.accept(Component.literal("Sneak + Right-Click: Switch mode").withStyle(ChatFormatting.YELLOW));
        tooltipAdder.accept(Component.literal("Never breaks • Sky Spire of the Aether Trial Reward (/trials)").withStyle(ChatFormatting.DARK_GRAY));
    }
}
