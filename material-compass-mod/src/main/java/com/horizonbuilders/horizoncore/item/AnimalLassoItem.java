package com.horizonbuilders.horizoncore.item;

import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;

/**
 * Golden Animal Lasso — Reusable pocket transporter for passive & tamed animals (vanilla & modded!):
 * - Right-Click any passive/tamed animal to scoop it into the Lasso (preserves wool color, horse stats, saddle,
 *   collar, custom name, age, and variants!).
 * - Right-Click any block to release it cleanly — travel across Waystones, Hoverboards & dimensions with animals!
 */
public class AnimalLassoItem extends Item {
    private static final String TAG_ENTITY_ID = "captured_entity_id";
    private static final String TAG_ENTITY_NAME = "captured_entity_name";
    private static final String TAG_ENTITY_DATA = "captured_entity_data";

    public AnimalLassoItem(Properties properties) {
        super(properties);
    }

    public static boolean hasCapturedAnimal(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) {
            return false;
        }
        String id = cd.copyTag().getStringOr(TAG_ENTITY_ID, "");
        return !id.isEmpty();
    }

    public static boolean canCapture(Entity target) {
        if (!(target instanceof LivingEntity living) || !living.isAlive()) {
            return false;
        }
        if (target instanceof Player || target instanceof Enemy || target instanceof AbstractVillager) {
            return false;
        }
        if (living.getMaxHealth() > 100.0F) {
            return false;
        }
        MobCategory cat = target.getType().getCategory();
        if (cat == MobCategory.MONSTER) {
            return false;
        }
        return (target instanceof Animal)
                || cat == MobCategory.CREATURE
                || cat == MobCategory.WATER_CREATURE
                || cat == MobCategory.WATER_AMBIENT
                || cat == MobCategory.AXOLOTLS
                || cat == MobCategory.AMBIENT;
    }

    public static boolean tryCapture(ServerLevel level, ServerPlayer player, ItemStack stack, LivingEntity target) {
        if (hasCapturedAnimal(stack)) {
            player.sendOverlayMessage(
                    Component.literal("Lasso already holds an animal — Right-Click ground to release first!")
                            .withStyle(ChatFormatting.YELLOW)
            );
            return false;
        }
        if (!canCapture(target)) {
            player.sendOverlayMessage(
                    Component.literal("Golden Animal Lasso only captures friendly animals & pets!")
                            .withStyle(ChatFormatting.RED)
            );
            return false;
        }

        Identifier typeId = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        target.saveWithoutId(out);
        CompoundTag entityTag = out.buildResult();
        entityTag.remove(Entity.TAG_UUID);
        entityTag.remove(Entity.TAG_POS);
        entityTag.remove(Entity.TAG_MOTION);
        entityTag.remove(Entity.TAG_ROTATION);
        entityTag.remove(Entity.TAG_PORTAL_COOLDOWN);
        entityTag.remove(Entity.TAG_PASSENGERS);

        String displayName = target.getDisplayName().getString();

        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        root.putString(TAG_ENTITY_ID, typeId.toString());
        root.putString(TAG_ENTITY_NAME, displayName);
        root.put(TAG_ENTITY_DATA, entityTag);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);

        level.sendParticles(
                ParticleTypes.HAPPY_VILLAGER,
                target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                12, 0.35D, 0.35D, 0.35D, 0.04D
        );
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.35F);

        target.discard();

        player.sendOverlayMessage(
                Component.literal("✦ Captured ")
                        .withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(displayName).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                        .append(Component.literal(" — Right-Click ground to release!").withStyle(ChatFormatting.GRAY))
        );
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        ItemStack stack = context.getItemInHand();
        if (!hasCapturedAnimal(stack)) {
            return InteractionResult.PASS;
        }

        Level level = context.getLevel();
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }

        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) {
            return InteractionResult.PASS;
        }
        CompoundTag root = cd.copyTag();
        String idStr = root.getStringOr(TAG_ENTITY_ID, "");
        String name = root.getStringOr(TAG_ENTITY_NAME, "Animal");
        CompoundTag entityTag = root.getCompound(TAG_ENTITY_DATA).orElse(new CompoundTag());

        Identifier id = Identifier.tryParse(idStr);
        if (id == null) {
            clearCaptured(stack);
            return InteractionResult.FAIL;
        }
        Optional<EntityType<?>> optType = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
        if (optType.isEmpty()) {
            sp.sendOverlayMessage(Component.literal("Unknown animal type: " + idStr).withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }

        Entity entity = optType.get().create(sl, EntitySpawnReason.BUCKET);
        if (entity == null) {
            return InteractionResult.FAIL;
        }

        if (!entityTag.isEmpty()) {
            ValueInput input = TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), entityTag);
            entity.load(input);
        }

        Direction face = context.getClickedFace();
        BlockPos clicked = context.getClickedPos();
        BlockPos spawnPos = sl.getBlockState(clicked).getCollisionShape(sl, clicked).isEmpty()
                ? clicked
                : clicked.relative(face);

        entity.snapTo(spawnPos.getX() + 0.5D, spawnPos.getY() + 0.05D, spawnPos.getZ() + 0.5D, sp.getYRot(), 0.0F);
        entity.setDeltaMovement(0.0D, 0.0D, 0.0D);
        sl.addFreshEntity(entity);

        clearCaptured(stack);

        sl.sendParticles(
                ParticleTypes.HAPPY_VILLAGER,
                spawnPos.getX() + 0.5D, spawnPos.getY() + 0.6D, spawnPos.getZ() + 0.5D,
                14, 0.4D, 0.4D, 0.4D, 0.04D
        );
        sl.playSound(null, spawnPos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.85F, 1.25F);
        sp.sendOverlayMessage(
                Component.literal("✦ Released ")
                        .withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(name).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                        .append(Component.literal("!").withStyle(ChatFormatting.GOLD))
        );
        return InteractionResult.SUCCESS;
    }

    private static void clearCaptured(ItemStack stack) {
        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        root.remove(TAG_ENTITY_ID);
        root.remove(TAG_ENTITY_NAME);
        root.remove(TAG_ENTITY_DATA);
        if (root.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        }
        stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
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
        if (hasCapturedAnimal(stack)) {
            CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
            String name = cd != null ? cd.copyTag().getStringOr(TAG_ENTITY_NAME, "Animal") : "Animal";
            tooltip.accept(
                    Component.literal("Holding: ").withStyle(ChatFormatting.GRAY)
                            .append(Component.literal(name).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
            );
            tooltip.accept(Component.literal("Right-Click any block to release (preserves stats & variants)").withStyle(ChatFormatting.GREEN));
        } else {
            tooltip.accept(Component.literal("Empty — Right-Click any friendly animal or pet to pocket it!").withStyle(ChatFormatting.GREEN));
            tooltip.accept(Component.literal("Works on vanilla & modded animals • Reusable forever").withStyle(ChatFormatting.GRAY));
        }
    }
}
