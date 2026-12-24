package com.horizonbuilders.horizoncore.item;

import com.horizonbuilders.horizoncore.HorizonConfig;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class MaterialCompassItem extends Item {
    private static final String TAG_TARGET_BLOCK = "target_block";
    private static final String TAG_PRESET_INDEX = "preset_index";

    private static final List<String> PRESETS = List.of(
            "minecraft:diamond_ore",
            "minecraft:iron_ore",
            "minecraft:gold_ore",
            "minecraft:copper_ore",
            "minecraft:redstone_ore",
            "minecraft:lapis_ore",
            "minecraft:emerald_ore",
            "minecraft:coal_ore",
            "minecraft:ancient_debris",
            "minecraft:nether_quartz_ore",
            "minecraft:calcite",
            "minecraft:tuff",
            "minecraft:clay",
            "minecraft:terracotta",
            "minecraft:amethyst_block",
            "minecraft:budding_amethyst"
    );

    public MaterialCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(DataComponents.LODESTONE_TRACKER) || super.isFoil(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        // Sneak + right-click any block in the world to attune the compass to that exact material
        if (player.isShiftKeyDown()) {
            Level level = context.getLevel();
            BlockPos clicked = context.getClickedPos();
            Block block = level.getBlockState(clicked).getBlock();
            Identifier blockId = BuiltInRegistries.BLOCK.getKey(block);

            if (!level.isClientSide()) {
                ItemStack stack = context.getItemInHand();
                setTargetBlock(stack, blockId.toString(), -1);
                stack.remove(DataComponents.LODESTONE_TRACKER);

                level.playSound(
                        null,
                        player.blockPosition(),
                        SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.PLAYERS,
                        0.9F,
                        1.25F
                );
                player.sendOverlayMessage(
                        Component.literal("✦ Attuned to ")
                                .withStyle(ChatFormatting.LIGHT_PURPLE)
                                .append(block.getName().copy().withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                                .append(Component.literal(" — Right-click to scan").withStyle(ChatFormatting.GRAY))
                );
            }
            return InteractionResult.SUCCESS;
        }

        // Non-sneak right-click on a block falls through to trigger a normal scan
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Sneak + right-click in air cycles through curated ore & building material presets
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                int currentIdx = getPresetIndex(stack);
                int nextIdx = (currentIdx + 1) % PRESETS.size();
                String nextBlockId = PRESETS.get(nextIdx);
                setTargetBlock(stack, nextBlockId, nextIdx);
                stack.remove(DataComponents.LODESTONE_TRACKER);

                Block targetBlock = resolveBlock(nextBlockId);
                level.playSound(
                        null,
                        player.blockPosition(),
                        SoundEvents.UI_BUTTON_CLICK.value(),
                        SoundSource.PLAYERS,
                        0.6F,
                        1.3F
                );
                player.sendOverlayMessage(
                        Component.literal("✦ Preset [" + (nextIdx + 1) + "/" + PRESETS.size() + "]: ")
                                .withStyle(ChatFormatting.LIGHT_PURPLE)
                                .append(targetBlock.getName().copy().withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                );
            }
            return InteractionResult.SUCCESS;
        }

        // Regular right-click performs a balanced anti-X-ray scan in loaded chunks
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            String targetIdStr = getTargetBlockId(stack);
            Block targetBlock = resolveBlock(targetIdStr);

            int radius = HorizonConfig.COMPASS_SCAN_RADIUS.get();
            int vRange = HorizonConfig.COMPASS_VERTICAL_RANGE.get();
            int cooldown = HorizonConfig.COMPASS_COOLDOWN_TICKS.get();
            boolean matchFamilies = HorizonConfig.COMPASS_MATCH_ORE_FAMILIES.get();

            player.getCooldowns().addCooldown(stack, cooldown);

            BlockPos origin = player.blockPosition();
            BlockPos nearest = findNearestMatchingBlock(serverLevel, origin, targetBlock, targetIdStr, radius, vRange, matchFamilies);

            if (nearest != null) {
                stack.set(
                        DataComponents.LODESTONE_TRACKER,
                        new LodestoneTracker(Optional.of(GlobalPos.of(serverLevel.dimension(), nearest)), false)
                );

                int dist = (int) Math.round(Math.sqrt(origin.distSqr(nearest)));
                int dy = nearest.getY() - origin.getY();
                String heading = getCompassHeading(nearest.getX() - origin.getX(), nearest.getZ() - origin.getZ());
                String elev = dy > 2 ? (dy + " blocks above") : (dy < -2 ? ((-dy) + " blocks below") : "same elevation");
                ChatFormatting heatColor = dist <= 16 ? ChatFormatting.GREEN : (dist <= 36 ? ChatFormatting.YELLOW : ChatFormatting.AQUA);

                serverPlayer.sendOverlayMessage(
                        Component.literal("✦ ")
                                .withStyle(ChatFormatting.LIGHT_PURPLE)
                                .append(targetBlock.getName().copy().withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD))
                                .append(Component.literal(": " + dist + "m " + heading + " • " + elev).withStyle(heatColor))
                );

                serverLevel.playSound(
                        null,
                        origin,
                        SoundEvents.AMETHYST_CLUSTER_HIT,
                        SoundSource.PLAYERS,
                        0.85F,
                        dist <= 16 ? 1.55F : (dist <= 36 ? 1.25F : 0.95F)
                );

                // Spawn subtle non-X-ray directional guide particles drifting toward the target
                spawnGuideParticles(serverLevel, serverPlayer, nearest);
            } else {
                stack.remove(DataComponents.LODESTONE_TRACKER);
                serverPlayer.sendOverlayMessage(
                        Component.literal("✦ No ")
                                .withStyle(ChatFormatting.GRAY)
                                .append(targetBlock.getName().copy().withStyle(ChatFormatting.YELLOW))
                                .append(Component.literal(" detected within " + radius + " blocks").withStyle(ChatFormatting.GRAY))
                );
                serverLevel.playSound(
                        null,
                        origin,
                        SoundEvents.LODESTONE_COMPASS_LOCK,
                        SoundSource.PLAYERS,
                        0.5F,
                        0.55F
                );
            }
        }

        return InteractionResult.SUCCESS;
    }

    private static void spawnGuideParticles(ServerLevel level, ServerPlayer player, BlockPos target) {
        Vec3 eye = player.getEyePosition();
        Vec3 toTarget = Vec3.atCenterOf(target).subtract(eye);
        if (toTarget.lengthSqr() < 0.01) {
            return;
        }
        Vec3 dir = toTarget.normalize();
        for (int i = 1; i <= 5; i++) {
            double step = 0.65 + i * 0.42;
            Vec3 p = eye.add(dir.scale(step));
            level.sendParticles(
                    player,
                    ParticleTypes.END_ROD,
                    false,
                    false,
                    p.x,
                    p.y - 0.15,
                    p.z,
                    1,
                    0.03,
                    0.03,
                    0.03,
                    0.005
            );
        }
    }

    /**
     * Expanding-shell search over loaded chunks only (never triggers chunk generation).
     */
    private static BlockPos findNearestMatchingBlock(
            ServerLevel level,
            BlockPos origin,
            Block targetBlock,
            String targetIdStr,
            int maxRadius,
            int vRange,
            boolean matchFamilies
    ) {
        Block sibling = matchFamilies ? getOreFamilySibling(targetBlock) : null;
        boolean matchAnyTerracotta = matchFamilies && targetBlock == Blocks.TERRACOTTA;

        int minY = Math.max(level.getMinY(), origin.getY() - vRange);
        int maxY = Math.min(level.getMaxY() - 1, origin.getY() + vRange);

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos bestPos = null;
        double bestDistSq = Double.MAX_VALUE;

        // Expand outward in Chebyshev shells of 4 blocks so nearby deposits return almost instantly
        for (int shell = 0; shell <= maxRadius; shell += 4) {
            int rMin = shell;
            int rMax = Math.min(shell + 3, maxRadius);

            for (int dx = -rMax; dx <= rMax; dx++) {
                int absDx = Math.abs(dx);
                for (int dz = -rMax; dz <= rMax; dz++) {
                    int absDz = Math.abs(dz);
                    int cheb = Math.max(absDx, absDz);
                    if (cheb < rMin || cheb > rMax) {
                        continue;
                    }
                    if (dx * dx + dz * dz > maxRadius * maxRadius) {
                        continue;
                    }

                    int wx = origin.getX() + dx;
                    int wz = origin.getZ() + dz;
                    if (!level.hasChunk(wx >> 4, wz >> 4)) {
                        continue;
                    }

                    for (int wy = minY; wy <= maxY; wy++) {
                        cursor.set(wx, wy, wz);
                        BlockState state = level.getBlockState(cursor);
                        if (matchesTarget(state, targetBlock, sibling, matchAnyTerracotta)) {
                            double dSq = cursor.distSqr(origin);
                            if (dSq > 1.5 && dSq < bestDistSq) {
                                bestDistSq = dSq;
                                bestPos = cursor.immutable();
                            }
                        }
                    }
                }
            }

            // Once we found a match in an inner shell and checked one more shell for Euclidean closeness, stop early
            if (bestPos != null && Math.sqrt(bestDistSq) <= rMax) {
                return bestPos;
            }
        }

        return bestPos;
    }

    private static boolean matchesTarget(BlockState state, Block targetBlock, Block sibling, boolean matchAnyTerracotta) {
        Block b = state.getBlock();
        if (b == targetBlock) {
            return true;
        }
        if (sibling != null && b == sibling) {
            return true;
        }
        if (matchAnyTerracotta && state.is(BlockTags.TERRACOTTA)) {
            return true;
        }
        return false;
    }

    private static Block getOreFamilySibling(Block block) {
        if (block == Blocks.DIAMOND_ORE) return Blocks.DEEPSLATE_DIAMOND_ORE;
        if (block == Blocks.DEEPSLATE_DIAMOND_ORE) return Blocks.DIAMOND_ORE;
        if (block == Blocks.IRON_ORE) return Blocks.DEEPSLATE_IRON_ORE;
        if (block == Blocks.DEEPSLATE_IRON_ORE) return Blocks.IRON_ORE;
        if (block == Blocks.GOLD_ORE) return Blocks.DEEPSLATE_GOLD_ORE;
        if (block == Blocks.DEEPSLATE_GOLD_ORE) return Blocks.GOLD_ORE;
        if (block == Blocks.COPPER_ORE) return Blocks.DEEPSLATE_COPPER_ORE;
        if (block == Blocks.DEEPSLATE_COPPER_ORE) return Blocks.COPPER_ORE;
        if (block == Blocks.REDSTONE_ORE) return Blocks.DEEPSLATE_REDSTONE_ORE;
        if (block == Blocks.DEEPSLATE_REDSTONE_ORE) return Blocks.REDSTONE_ORE;
        if (block == Blocks.LAPIS_ORE) return Blocks.DEEPSLATE_LAPIS_ORE;
        if (block == Blocks.DEEPSLATE_LAPIS_ORE) return Blocks.LAPIS_ORE;
        if (block == Blocks.EMERALD_ORE) return Blocks.DEEPSLATE_EMERALD_ORE;
        if (block == Blocks.DEEPSLATE_EMERALD_ORE) return Blocks.EMERALD_ORE;
        if (block == Blocks.COAL_ORE) return Blocks.DEEPSLATE_COAL_ORE;
        if (block == Blocks.DEEPSLATE_COAL_ORE) return Blocks.COAL_ORE;
        return null;
    }

    private static String getCompassHeading(int dx, int dz) {
        if (dx == 0 && dz == 0) {
            return "HERE";
        }
        double angle = Math.toDegrees(Math.atan2(dz, dx));
        // Minecraft: +X = East (0 deg), +Z = South (90 deg), -X = West (180 deg), -Z = North (-90 deg)
        double normalized = (angle + 360.0) % 360.0;
        String[] dirs = {"E", "SE", "S", "SW", "W", "NW", "N", "NE"};
        int idx = (int) Math.round(normalized / 45.0) % 8;
        return dirs[idx];
    }

    private static String getTargetBlockId(ItemStack stack) {
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return data.copyTag().getStringOr(TAG_TARGET_BLOCK, PRESETS.get(0));
    }

    private static int getPresetIndex(ItemStack stack) {
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return data.copyTag().getIntOr(TAG_PRESET_INDEX, 0);
    }

    private static void setTargetBlock(ItemStack stack, String blockId, int presetIndex) {
        CustomData existing = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = existing.copyTag();
        tag.putString(TAG_TARGET_BLOCK, blockId);
        tag.putInt(TAG_PRESET_INDEX, presetIndex);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    private static Block resolveBlock(String blockId) {
        Identifier id = Identifier.tryParse(blockId);
        if (id != null && BuiltInRegistries.BLOCK.containsKey(id)) {
            return BuiltInRegistries.BLOCK.getValue(id);
        }
        return Blocks.DIAMOND_ORE;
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
        Block target = resolveBlock(getTargetBlockId(stack));
        tooltip.accept(
                Component.literal("Attuned: ")
                        .withStyle(ChatFormatting.GRAY)
                        .append(target.getName().copy().withStyle(ChatFormatting.AQUA))
        );

        LodestoneTracker tracker = stack.get(DataComponents.LODESTONE_TRACKER);
        if (tracker != null && tracker.target().isPresent()) {
            BlockPos pos = tracker.target().get().pos();
            tooltip.accept(
                    Component.literal("Locked: ")
                            .withStyle(ChatFormatting.LIGHT_PURPLE)
                            .append(Component.literal(pos.getX() + ", " + pos.getY() + ", " + pos.getZ()).withStyle(ChatFormatting.WHITE))
            );
        }

        tooltip.accept(Component.literal("Right-Click: Scan nearby chunks").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.accept(Component.literal("Sneak + Click Block: Attune to any block").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.accept(Component.literal("Sneak + Click Air: Cycle 16 presets").withStyle(ChatFormatting.DARK_GRAY));
    }
}
