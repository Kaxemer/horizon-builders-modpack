package com.horizonbuilders.horizoncore.item;

import com.horizonbuilders.horizoncore.HorizonConfig;
import com.horizonbuilders.horizoncore.event.TerraformerEvents;
import com.horizonbuilders.horizoncore.world.TwilightTownEvents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Gaia's Terraformer Staff — Survival-friendly precision terraforming brush with 5 modes & 10-step /terraundo!
 * - Right-Click Block: Apply active terraforming brush at target block.
 * - Sneak + Right-Click Air: Cycle Brush Mode (Flatten/Level -> Excavate/Clear -> Raise/Mound -> Smooth/Blend -> Surface Paint/Turf).
 * - Sneak + Right-Click Block: Cycle Brush Radius (2 -> 3 -> 5 -> 7 -> 9).
 * - Offhand Block: Sets the fill/paint material (empty offhand uses inventory terrain blocks or turns bare soil/stone into Grass in Paint mode).
 * - /terraundo: Cleanly reverts up to 10 previous brush strokes!
 */
public class TerraformerStaffItem extends Item {
    private static final String TAG_MODE = "terra_mode";
    private static final String TAG_RADIUS_IDX = "terra_radius_idx";
    private static final int[] RADII = {2, 3, 5, 7, 9};

    public enum TerraMode {
        FLATTEN("Flatten / Level", ChatFormatting.GREEN),
        EXCAVATE("Excavate / Clear", ChatFormatting.AQUA),
        RAISE("Raise / Mound", ChatFormatting.GOLD),
        SMOOTH("Smooth / Blend", ChatFormatting.LIGHT_PURPLE),
        PAINT("Surface Paint / Turf", ChatFormatting.YELLOW);

        public final String displayName;
        public final ChatFormatting color;

        TerraMode(String displayName, ChatFormatting color) {
            this.displayName = displayName;
            this.color = color;
        }
    }

    private static final Set<Block> NATURAL_TERRAIN_FILLS = Set.of(
            Blocks.DIRT,
            Blocks.GRASS_BLOCK,
            Blocks.COARSE_DIRT,
            Blocks.ROOTED_DIRT,
            Blocks.PODZOL,
            Blocks.MYCELIUM,
            Blocks.MUD,
            Blocks.STONE,
            Blocks.COBBLESTONE,
            Blocks.DEEPSLATE,
            Blocks.COBBLED_DEEPSLATE,
            Blocks.ANDESITE,
            Blocks.DIORITE,
            Blocks.GRANITE,
            Blocks.TUFF,
            Blocks.CALCITE,
            Blocks.SAND,
            Blocks.RED_SAND,
            Blocks.SANDSTONE,
            Blocks.GRAVEL,
            Blocks.CLAY,
            Blocks.NETHERRACK,
            Blocks.BASALT,
            Blocks.BLACKSTONE,
            Blocks.END_STONE,
            Blocks.TERRACOTTA,
            Blocks.MOSS_BLOCK
    );

    private static final Set<Block> TURFABLE_SURFACE_BLOCKS = Set.of(
            Blocks.DIRT,
            Blocks.COARSE_DIRT,
            Blocks.ROOTED_DIRT,
            Blocks.MUD,
            Blocks.STONE,
            Blocks.COBBLESTONE,
            Blocks.ANDESITE,
            Blocks.DIORITE,
            Blocks.GRANITE,
            Blocks.TUFF,
            Blocks.DEEPSLATE,
            Blocks.COBBLED_DEEPSLATE,
            Blocks.GRAVEL,
            Blocks.SAND,
            Blocks.RED_SAND,
            Blocks.CLAY,
            Blocks.PODZOL
    );

    public TerraformerStaffItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                TerraMode next = TerraMode.values()[(getMode(stack).ordinal() + 1) % TerraMode.values().length];
                setMode(stack, next);
                int r = getRadius(stack);
                level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.7F, 1.35F);
                player.sendOverlayMessage(
                        Component.literal("✦ Terraformer Mode: ")
                                .withStyle(ChatFormatting.GRAY)
                                .append(Component.literal(next.displayName).withStyle(next.color, ChatFormatting.BOLD))
                                .append(Component.literal("  [Radius: " + r + "]").withStyle(ChatFormatting.WHITE))
                );
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();

        // Sneak + Right-Click Block cycles brush radius cleanly
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                int maxAllowed = HorizonConfig.TERRAFORMER_MAX_RADIUS.get();
                int nextIdx = (getRadiusIndex(stack) + 1) % RADII.length;
                if (RADII[nextIdx] > maxAllowed) {
                    nextIdx = 0;
                }
                setRadiusIndex(stack, nextIdx);
                int r = getRadius(stack);
                TerraMode mode = getMode(stack);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75F, 1.25F + nextIdx * 0.08F);
                player.sendOverlayMessage(
                        Component.literal("✦ Terraformer Radius: ")
                                .withStyle(ChatFormatting.GRAY)
                                .append(Component.literal(r + " blocks (" + (r * 2 + 1) + "×" + (r * 2 + 1) + ")").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                                .append(Component.literal("  [" + mode.displayName + "]").withStyle(mode.color))
                );
            }
            return InteractionResult.SUCCESS;
        }

        if (!HorizonConfig.TERRAFORMER_ENABLED.get()) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(Component.literal("Gaia's Terraformer Staff is disabled in config.").withStyle(ChatFormatting.RED));
            }
            return InteractionResult.FAIL;
        }

        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }

        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }

        BlockPos center = context.getClickedPos();
        Direction face = context.getClickedFace();
        TerraMode mode = getMode(stack);
        int radius = getRadius(stack);

        // Protect Twilight Town Sanctuary Ward from accidental survival terraforming
        boolean creative = sp.getAbilities().instabuild;
        if (!creative && TwilightTownEvents.isIndestructibleSanctuary(sl, center)) {
            sp.sendOverlayMessage(
                    Component.literal("✦ Protected by Twilight Town's Sanctuary Ward!").withStyle(ChatFormatting.LIGHT_PURPLE)
            );
            sl.playSound(null, center, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 0.75F);
            return InteractionResult.FAIL;
        }

        List<TerraformerEvents.BlockSnapshot> undoList = new ArrayList<>();
        Map<Block, Integer> collectedDrops = new HashMap<>();
        int changed = switch (mode) {
            case FLATTEN -> applyFlatten(sl, sp, center, radius, creative, undoList, collectedDrops);
            case EXCAVATE -> applyExcavate(sl, sp, center, face, radius, creative, undoList, collectedDrops);
            case RAISE -> applyRaise(sl, sp, center, radius, creative, undoList, collectedDrops);
            case SMOOTH -> applySmooth(sl, sp, center, radius, creative, undoList, collectedDrops);
            case PAINT -> applyPaint(sl, sp, center, radius, creative, undoList, collectedDrops);
        };

        if (changed <= 0) {
            sp.sendOverlayMessage(
                    Component.literal("No blocks changed (" + mode.displayName + " • R=" + radius + ") — check offhand/inventory blocks!")
                            .withStyle(ChatFormatting.YELLOW)
            );
            return InteractionResult.PASS;
        }

        // Magnetize harvested terrain drops straight to the player's inventory (keeps servers lag-free!)
        if (!creative && !collectedDrops.isEmpty()) {
            deliverCollectedBlocks(sl, sp, collectedDrops);
        }

        TerraformerEvents.recordStroke(sp, sl, mode.displayName, undoList);
        sp.getCooldowns().addCooldown(stack, 6);

        // Tactile audio & particle ring feedback
        sl.playSound(
                null,
                center,
                mode == TerraMode.EXCAVATE ? SoundEvents.GRAVEL_BREAK : SoundEvents.ROOTED_DIRT_PLACE,
                SoundSource.BLOCKS,
                0.95F,
                0.95F + sl.getRandom().nextFloat() * 0.2F
        );
        spawnBrushRingParticles(sl, center, radius, mode);

        int undoCount = TerraformerEvents.getUndoCount(sp.getUUID());
        sp.sendOverlayMessage(
                Component.literal("✦ " + mode.displayName + ": ")
                        .withStyle(mode.color, ChatFormatting.BOLD)
                        .append(Component.literal(changed + " blocks").withStyle(ChatFormatting.WHITE))
                        .append(Component.literal("  • R=" + radius + " • /terraundo (" + undoCount + "/10)").withStyle(ChatFormatting.GRAY))
        );

        return InteractionResult.SUCCESS;
    }

    /**
     * Mode 1: FLATTEN / LEVEL
     * Shaves everything above center.getY() inside radius AND fills air/water gaps at center.getY()!
     */
    private int applyFlatten(
            ServerLevel sl,
            ServerPlayer sp,
            BlockPos center,
            int radius,
            boolean creative,
            List<TerraformerEvents.BlockSnapshot> undo,
            Map<Block, Integer> drops
    ) {
        int targetY = center.getY();
        int maxShave = Math.min(12, radius + 5);
        int changed = 0;
        int rSq = radius * radius;
        BlockState fallbackCreative = resolvePreferredFillBlock(sp, sl.getBlockState(center));

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > rSq) {
                    continue;
                }
                int x = center.getX() + dx;
                int z = center.getZ() + dz;

                // 1. Shave protruding terrain/foliage above targetY
                for (int dy = 1; dy <= maxShave; dy++) {
                    BlockPos p = new BlockPos(x, targetY + dy, z);
                    if (!canModify(sl, sp, p, creative)) {
                        continue;
                    }
                    BlockState state = sl.getBlockState(p);
                    if (state.isAir()) {
                        continue;
                    }
                    if (!isTerraformableTerrainOrFoliage(state)) {
                        continue;
                    }
                    undo.add(new TerraformerEvents.BlockSnapshot(p, state));
                    recordNaturalDrop(drops, state);
                    sl.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    changed++;
                }

                // 2. Fill gaps at targetY (and support 1 block below if hollow air/water)
                for (int fy = targetY - 1; fy <= targetY; fy++) {
                    BlockPos fp = new BlockPos(x, fy, z);
                    if (!canModify(sl, sp, fp, creative) || intersectsPlayer(sp, fp)) {
                        continue;
                    }
                    BlockState existing = sl.getBlockState(fp);
                    if (!existing.isAir() && !existing.canBeReplaced() && existing.getFluidState().isEmpty()) {
                        continue;
                    }
                    BlockState fill = consumeFillBlock(sp, creative, fallbackCreative);
                    if (fill == null) {
                        continue;
                    }
                    // If filling top layer with Dirt and sunlit open air above, keep clean Grass if creative or dirt from inv
                    undo.add(new TerraformerEvents.BlockSnapshot(fp, existing));
                    sl.setBlock(fp, fill, Block.UPDATE_ALL);
                    changed++;
                }
            }
        }
        return changed;
    }

    /**
     * Mode 2: EXCAVATE / CLEAR
     * Clears natural terrain & foliage in a clean brush dome/sphere and magnetizes all drops to inventory.
     */
    private int applyExcavate(
            ServerLevel sl,
            ServerPlayer sp,
            BlockPos center,
            Direction face,
            int radius,
            boolean creative,
            List<TerraformerEvents.BlockSnapshot> undo,
            Map<Block, Integer> drops
    ) {
        int changed = 0;
        int minDy = (face == Direction.UP) ? 0 : -Math.max(1, radius / 2);
        int maxDy = radius;
        double rSq = (radius + 0.35D) * (radius + 0.35D);

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = minDy; dy <= maxDy; dy++) {
                    double distSq = dx * dx + dz * dz + dy * dy * 1.15D;
                    if (distSq > rSq) {
                        continue;
                    }
                    BlockPos p = center.offset(dx, dy, dz);
                    if (!canModify(sl, sp, p, creative)) {
                        continue;
                    }
                    BlockState state = sl.getBlockState(p);
                    if (state.isAir() || !state.getFluidState().isEmpty()) {
                        continue;
                    }
                    if (!isTerraformableTerrainOrFoliage(state)) {
                        continue;
                    }
                    undo.add(new TerraformerEvents.BlockSnapshot(p, state));
                    recordNaturalDrop(drops, state);
                    sl.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    changed++;
                }
            }
        }
        return changed;
    }

    /**
     * Mode 3: RAISE / MOUND
     * Sculpt organic hills & dunes with smooth parabolic height falloff using offhand/inventory blocks.
     */
    private int applyRaise(
            ServerLevel sl,
            ServerPlayer sp,
            BlockPos center,
            int radius,
            boolean creative,
            List<TerraformerEvents.BlockSnapshot> undo,
            Map<Block, Integer> drops
    ) {
        int maxLift = Math.max(1, radius / 2 + 1);
        int changed = 0;
        double rPlus = radius + 0.5D;
        BlockState fallbackCreative = resolvePreferredFillBlock(sp, sl.getBlockState(center));

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > radius + 0.25D) {
                    continue;
                }
                double falloff = 1.0D - (dist / rPlus) * (dist / rPlus);
                int lift = (int) Math.round(maxLift * falloff);
                if (lift <= 0) {
                    continue;
                }
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                int surfaceY = findLocalSurfaceY(sl, x, center.getY(), z, 6);
                if (surfaceY == Integer.MIN_VALUE) {
                    continue;
                }

                for (int step = 1; step <= lift; step++) {
                    BlockPos p = new BlockPos(x, surfaceY + step, z);
                    if (!canModify(sl, sp, p, creative) || intersectsPlayer(sp, p)) {
                        continue;
                    }
                    BlockState existing = sl.getBlockState(p);
                    if (!existing.isAir() && !existing.canBeReplaced() && existing.getFluidState().isEmpty()) {
                        continue;
                    }
                    BlockState fill = consumeFillBlock(sp, creative, fallbackCreative);
                    if (fill == null) {
                        return changed;
                    }
                    undo.add(new TerraformerEvents.BlockSnapshot(p, existing));
                    sl.setBlock(p, fill, Block.UPDATE_ALL);
                    changed++;
                }
            }
        }
        return changed;
    }

    /**
     * Mode 4: SMOOTH / BLEND
     * Applies a 3x3 heightmap smoothing filter over the brush disc to blend jagged cliffs & pits naturally.
     */
    private int applySmooth(
            ServerLevel sl,
            ServerPlayer sp,
            BlockPos center,
            int radius,
            boolean creative,
            List<TerraformerEvents.BlockSnapshot> undo,
            Map<Block, Integer> drops
    ) {
        int span = radius + 1;
        int size = span * 2 + 1;
        int[][] heights = new int[size][size];

        for (int dx = -span; dx <= span; dx++) {
            for (int dz = -span; dz <= span; dz++) {
                heights[dx + span][dz + span] = findLocalSurfaceY(sl, center.getX() + dx, center.getY(), center.getZ() + dz, 8);
            }
        }

        int changed = 0;
        int rSq = radius * radius;
        BlockState fallbackCreative = resolvePreferredFillBlock(sp, sl.getBlockState(center));

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > rSq) {
                    continue;
                }
                int cur = heights[dx + span][dz + span];
                if (cur == Integer.MIN_VALUE) {
                    continue;
                }
                int sum = 0;
                int count = 0;
                for (int nx = -1; nx <= 1; nx++) {
                    for (int nz = -1; nz <= 1; nz++) {
                        int nh = heights[dx + nx + span][dz + nz + span];
                        if (nh != Integer.MIN_VALUE) {
                            sum += nh;
                            count++;
                        }
                    }
                }
                if (count < 5) {
                    continue;
                }
                int avg = Math.round((float) sum / count);
                int x = center.getX() + dx;
                int z = center.getZ() + dz;

                if (cur > avg) {
                    // Shave 1 block down
                    BlockPos p = new BlockPos(x, cur, z);
                    if (canModify(sl, sp, p, creative)) {
                        BlockState state = sl.getBlockState(p);
                        if (isTerraformableTerrainOrFoliage(state)) {
                            undo.add(new TerraformerEvents.BlockSnapshot(p, state));
                            recordNaturalDrop(drops, state);
                            sl.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                            changed++;
                        }
                    }
                } else if (cur < avg) {
                    // Raise 1 block up
                    BlockPos p = new BlockPos(x, cur + 1, z);
                    if (canModify(sl, sp, p, creative) && !intersectsPlayer(sp, p)) {
                        BlockState existing = sl.getBlockState(p);
                        if (existing.isAir() || existing.canBeReplaced() || !existing.getFluidState().isEmpty()) {
                            BlockState fill = consumeFillBlock(sp, creative, fallbackCreative);
                            if (fill != null) {
                                undo.add(new TerraformerEvents.BlockSnapshot(p, existing));
                                sl.setBlock(p, fill, Block.UPDATE_ALL);
                                changed++;
                            }
                        }
                    }
                }
            }
        }
        return changed;
    }

    /**
     * Mode 5: SURFACE PAINT / TURF
     * Replaces top exposed terrain blocks with offhand block — OR turns bare dirt/stone/gravel into lush Grass Blocks if offhand is empty!
     */
    private int applyPaint(
            ServerLevel sl,
            ServerPlayer sp,
            BlockPos center,
            int radius,
            boolean creative,
            List<TerraformerEvents.BlockSnapshot> undo,
            Map<Block, Integer> drops
    ) {
        ItemStack offhand = sp.getOffhandItem();
        boolean hasOffhandBlock = !offhand.isEmpty() && offhand.getItem() instanceof BlockItem;
        BlockState targetState = hasOffhandBlock
                ? ((BlockItem) offhand.getItem()).getBlock().defaultBlockState()
                : Blocks.GRASS_BLOCK.defaultBlockState();

        int changed = 0;
        int rSq = radius * radius;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > rSq) {
                    continue;
                }
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                int surfaceY = findLocalSurfaceY(sl, x, center.getY(), z, 5);
                if (surfaceY == Integer.MIN_VALUE) {
                    continue;
                }
                BlockPos p = new BlockPos(x, surfaceY, z);
                if (!canModify(sl, sp, p, creative)) {
                    continue;
                }
                BlockState existing = sl.getBlockState(p);
                if (existing.getBlock() == targetState.getBlock()) {
                    continue;
                }

                if (hasOffhandBlock) {
                    if (!isTerraformableTerrainOrFoliage(existing)) {
                        continue;
                    }
                    if (!creative && !consumeSpecificItem(sp, offhand.getItem())) {
                        break;
                    }
                    undo.add(new TerraformerEvents.BlockSnapshot(p, existing));
                    recordNaturalDrop(drops, existing);
                    sl.setBlock(p, targetState, Block.UPDATE_ALL);
                    changed++;
                } else {
                    // Empty offhand = Free Natural Grass Turfing for scarred dirt/stone/gravel!
                    if (!TURFABLE_SURFACE_BLOCKS.contains(existing.getBlock())) {
                        continue;
                    }
                    undo.add(new TerraformerEvents.BlockSnapshot(p, existing));
                    sl.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
                    changed++;
                }
            }
        }
        return changed;
    }

    private static int findLocalSurfaceY(ServerLevel sl, int x, int refY, int z, int verticalWindow) {
        int maxY = Math.min(sl.getMaxY() - 2, refY + verticalWindow);
        int minY = Math.max(sl.getMinY() + 1, refY - verticalWindow);
        for (int y = maxY; y >= minY; y--) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState s = sl.getBlockState(p);
            if (s.isAir() || s.canBeReplaced() || !s.getFluidState().isEmpty()
                    || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(BlockTags.FLOWERS)) {
                continue;
            }
            if (s.isSolidRender()) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    private static boolean canModify(ServerLevel sl, ServerPlayer sp, BlockPos pos, boolean creative) {
        if (pos.getY() <= sl.getMinY() || pos.getY() >= sl.getMaxY() - 1) {
            return false;
        }
        if (!sl.isLoaded(pos)) {
            return false;
        }
        if (!creative && TwilightTownEvents.isIndestructibleSanctuary(sl, pos)) {
            return false;
        }
        if (sl.getBlockEntity(pos) != null) {
            return false;
        }
        BlockState state = sl.getBlockState(pos);
        if (state.is(Blocks.BEDROCK)
                || state.is(Blocks.END_PORTAL)
                || state.is(Blocks.END_PORTAL_FRAME)
                || state.is(Blocks.NETHER_PORTAL)
                || state.is(Blocks.BARRIER)
                || state.is(Blocks.COMMAND_BLOCK)
                || state.is(Blocks.LODESTONE)) {
            return false;
        }
        return state.getDestroySpeed(sl, pos) >= 0.0F;
    }

    private static boolean isTerraformableTerrainOrFoliage(BlockState state) {
        if (NATURAL_TERRAIN_FILLS.contains(state.getBlock())) {
            return true;
        }
        return state.is(BlockTags.DIRT)
                || state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(BlockTags.BASE_STONE_NETHER)
                || state.is(BlockTags.SAND)
                || state.is(BlockTags.TERRACOTTA)
                || state.is(BlockTags.SNOW)
                || state.is(BlockTags.ICE)
                || state.is(BlockTags.LEAVES)
                || state.is(BlockTags.LOGS)
                || state.is(BlockTags.FLOWERS)
                || state.is(BlockTags.REPLACEABLE)
                || state.is(Blocks.SNOW)
                || state.is(Blocks.SNOW_BLOCK)
                || state.is(Blocks.CLAY)
                || state.is(Blocks.GRAVEL)
                || state.is(Blocks.SANDSTONE)
                || state.is(Blocks.RED_SANDSTONE)
                || state.is(Blocks.DRIPSTONE_BLOCK)
                || state.is(Blocks.SOUL_SAND)
                || state.is(Blocks.SOUL_SOIL)
                || state.is(Blocks.MAGMA_BLOCK)
                || state.is(Blocks.MOSS_CARPET);
    }

    private static boolean intersectsPlayer(ServerPlayer sp, BlockPos pos) {
        return sp.getBoundingBox().intersects(new AABB(pos));
    }

    private static BlockState resolvePreferredFillBlock(ServerPlayer sp, BlockState clickedState) {
        ItemStack offhand = sp.getOffhandItem();
        if (!offhand.isEmpty() && offhand.getItem() instanceof BlockItem bi) {
            return bi.getBlock().defaultBlockState();
        }
        if (NATURAL_TERRAIN_FILLS.contains(clickedState.getBlock())) {
            return clickedState.getBlock().defaultBlockState();
        }
        return Blocks.DIRT.defaultBlockState();
    }

    private static BlockState consumeFillBlock(ServerPlayer sp, boolean creative, BlockState creativeFallback) {
        if (creative) {
            return creativeFallback;
        }
        // 1. Prioritize offhand placeable BlockItem
        ItemStack offhand = sp.getOffhandItem();
        if (!offhand.isEmpty() && offhand.getItem() instanceof BlockItem bi) {
            Block b = bi.getBlock();
            if (consumeSpecificItem(sp, bi)) {
                return b.defaultBlockState();
            }
            return null;
        }
        // 2. Otherwise pull natural terrain blocks (Dirt, Cobble, Stone, Grass, Sand, etc.) from player inventory
        Inventory inv = sp.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof BlockItem bi && NATURAL_TERRAIN_FILLS.contains(bi.getBlock())) {
                Block b = bi.getBlock();
                s.shrink(1);
                return b.defaultBlockState();
            }
        }
        return null;
    }

    private static boolean consumeSpecificItem(ServerPlayer sp, Item item) {
        ItemStack offhand = sp.getOffhandItem();
        if (!offhand.isEmpty() && offhand.is(item)) {
            offhand.shrink(1);
            return true;
        }
        Inventory inv = sp.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.is(item)) {
                s.shrink(1);
                return true;
            }
        }
        return false;
    }

    private static void recordNaturalDrop(Map<Block, Integer> drops, BlockState state) {
        Block b = state.getBlock();
        if (state.canBeReplaced() || state.is(BlockTags.LEAVES) || state.is(BlockTags.SNOW) || state.is(BlockTags.FLOWERS)) {
            return;
        }
        // Clean silk/survival-friendly terrain drops: Grass -> Dirt, Stone -> Cobblestone, Deepslate -> Cobbled Deepslate
        Block dropBlock = b;
        if (b == Blocks.GRASS_BLOCK || b == Blocks.PODZOL || b == Blocks.MYCELIUM) {
            dropBlock = Blocks.DIRT;
        } else if (b == Blocks.STONE) {
            dropBlock = Blocks.COBBLESTONE;
        } else if (b == Blocks.DEEPSLATE) {
            dropBlock = Blocks.COBBLED_DEEPSLATE;
        }
        if (dropBlock.asItem() != Blocks.AIR.asItem()) {
            drops.merge(dropBlock, 1, Integer::sum);
        }
    }

    private static void deliverCollectedBlocks(ServerLevel sl, ServerPlayer sp, Map<Block, Integer> drops) {
        for (Map.Entry<Block, Integer> entry : drops.entrySet()) {
            Item item = entry.getKey().asItem();
            int remaining = entry.getValue();
            int maxStack = Math.max(1, item.getDefaultMaxStackSize());
            while (remaining > 0) {
                int take = Math.min(remaining, maxStack);
                ItemStack stack = new ItemStack(item, take);
                if (!sp.getInventory().add(stack) && !stack.isEmpty()) {
                    sp.spawnAtLocation(sl, stack);
                }
                remaining -= take;
            }
        }
    }

    private static void spawnBrushRingParticles(ServerLevel sl, BlockPos center, int radius, TerraMode mode) {
        int points = Math.max(16, radius * 6);
        double cx = center.getX() + 0.5D;
        double cy = center.getY() + 1.15D;
        double cz = center.getZ() + 0.5D;
        var particle = switch (mode) {
            case FLATTEN, PAINT -> ParticleTypes.HAPPY_VILLAGER;
            case EXCAVATE -> ParticleTypes.CLOUD;
            case RAISE -> ParticleTypes.COMPOSTER;
            case SMOOTH -> ParticleTypes.END_ROD;
        };
        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2.0D * i) / points;
            double px = cx + Math.cos(angle) * radius;
            double pz = cz + Math.sin(angle) * radius;
            sl.sendParticles(particle, px, cy, pz, 1, 0.05D, 0.05D, 0.05D, 0.01D);
        }
    }

    public static TerraMode getMode(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd != null) {
            int idx = cd.copyTag().getIntOr(TAG_MODE, 0);
            if (idx >= 0 && idx < TerraMode.values().length) {
                return TerraMode.values()[idx];
            }
        }
        return TerraMode.FLATTEN;
    }

    public static void setMode(ItemStack stack, TerraMode mode) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putInt(TAG_MODE, mode.ordinal());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static int getRadiusIndex(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd != null) {
            int idx = cd.copyTag().getIntOr(TAG_RADIUS_IDX, 2);
            if (idx >= 0 && idx < RADII.length) {
                return idx;
            }
        }
        return 2; // Default Radius = 5 (11x11 brush)
    }

    public static int getRadius(ItemStack stack) {
        int maxAllowed = HorizonConfig.TERRAFORMER_MAX_RADIUS.get();
        return Math.min(RADII[getRadiusIndex(stack)], maxAllowed);
    }

    public static void setRadiusIndex(ItemStack stack, int idx) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putInt(TAG_RADIUS_IDX, Math.max(0, Math.min(idx, RADII.length - 1)));
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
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
        TerraMode mode = getMode(stack);
        int radius = getRadius(stack);
        tooltip.accept(
                Component.literal("Mode: ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(mode.displayName).withStyle(mode.color, ChatFormatting.BOLD))
                        .append(Component.literal("  •  Radius: " + radius).withStyle(ChatFormatting.AQUA))
        );
        tooltip.accept(Component.literal("Right-Click Block: Apply terraforming brush").withStyle(ChatFormatting.GREEN));
        tooltip.accept(Component.literal("Sneak + Right-Click Air: Cycle mode (Flatten/Excavate/Raise/Smooth/Paint)").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.accept(Component.literal("Sneak + Right-Click Block: Cycle radius (2/3/5/7/9)").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.accept(Component.literal("Hold block in Offhand to choose fill/paint block • /terraundo (10 steps)").withStyle(ChatFormatting.DARK_GRAY));
    }
}
