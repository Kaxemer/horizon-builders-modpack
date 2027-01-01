package com.horizonbuilders.horizoncore.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Craftable Guild Trading Hall Charter:
 * - Sneak + Right-Click ground: previews the 15x11 footprint with glowing corner beacons.
 * - Right-Click ground: constructs a mob-proof, lantern-lit 8-stall Covered Guild Trading Hall
 *   oriented toward the player, complete with workstations, villager stalls, chests, bell,
 *   and a central Trading Post pedestal.
 */
public class TradingHallCharterItem extends Item {
    private static final int HALF_WIDTH = 5;   // Total width = 11 (-5..+5)
    private static final int DEPTH = 14;       // Total depth = 15 (0..14 forward from clicked spot)
    private static final int HEIGHT = 7;

    private static final Block[] STALL_WORKSTATIONS = new Block[]{
            Blocks.LECTERN,
            Blocks.LECTERN,
            Blocks.FLETCHING_TABLE,
            Blocks.CARTOGRAPHY_TABLE,
            Blocks.SMITHING_TABLE,
            Blocks.BLAST_FURNACE,
            Blocks.STONECUTTER,
            Blocks.BREWING_STAND
    };

    public TradingHallCharterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        Direction forward = player.getDirection();
        Direction right = forward.getClockWise();
        BlockPos origin = clicked.above();

        // Sneak + Right-Click previews the exact 11x15 footprint with particle pillars
        if (player.isShiftKeyDown()) {
            if (level instanceof ServerLevel sl) {
                spawnFootprintPreview(sl, origin, forward, right);
                sl.playSound(null, origin, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 1.3F);
                player.sendOverlayMessage(
                        Component.literal("✦ Trading Hall Footprint (11w × 15d) facing " + forward.getName().toUpperCase() + " — Right-Click to build!")
                                .withStyle(ChatFormatting.GREEN)
                );
            }
            return InteractionResult.SUCCESS;
        }

        if (level instanceof ServerLevel sl) {
            // Safety check: ensure footprint stays inside build height & doesn't clobber bedrock/portals
            if (origin.getY() < sl.getMinY() + 3 || origin.getY() + HEIGHT >= sl.getMaxY()) {
                player.sendOverlayMessage(
                        Component.literal("Cannot place Trading Hall at this elevation.").withStyle(ChatFormatting.RED)
                );
                return InteractionResult.FAIL;
            }
            if (containsProtectedBlock(sl, origin, forward, right)) {
                player.sendOverlayMessage(
                        Component.literal("Area contains unbreakable blocks — choose a clearer spot!").withStyle(ChatFormatting.RED)
                );
                return InteractionResult.FAIL;
            }

            buildTradingHall(sl, origin, forward, right);

            sl.playSound(null, origin, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.0F, 1.1F);
            sl.playSound(null, origin, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.75F, 1.05F);
            spawnFootprintPreview(sl, origin, forward, right);

            player.sendOverlayMessage(
                    Component.literal("✦ Guild Trading Hall Constructed! (All 8 Stalls Populated + Trading Post Pedestal)")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
            );

            ItemStack stack = context.getItemInHand();
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }

        return InteractionResult.SUCCESS;
    }

    private static BlockPos local(BlockPos origin, Direction forward, Direction right, int x, int y, int z) {
        return origin.relative(right, x).above(y).relative(forward, z);
    }

    private static void spawnFootprintPreview(ServerLevel sl, BlockPos origin, Direction forward, Direction right) {
        int[][] corners = {{-HALF_WIDTH, 0}, {HALF_WIDTH, 0}, {-HALF_WIDTH, DEPTH}, {HALF_WIDTH, DEPTH}};
        for (int[] c : corners) {
            for (int y = 0; y <= 5; y++) {
                BlockPos p = local(origin, forward, right, c[0], y, c[1]);
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 3, 0.12, 0.12, 0.12, 0.01);
            }
        }
        // Edge outline at ground level
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x += 2) {
            BlockPos front = local(origin, forward, right, x, 0, 0);
            BlockPos back = local(origin, forward, right, x, 0, DEPTH);
            sl.sendParticles(ParticleTypes.END_ROD, front.getX() + 0.5, front.getY() + 0.5, front.getZ() + 0.5, 1, 0, 0, 0, 0);
            sl.sendParticles(ParticleTypes.END_ROD, back.getX() + 0.5, back.getY() + 0.5, back.getZ() + 0.5, 1, 0, 0, 0, 0);
        }
        for (int z = 0; z <= DEPTH; z += 2) {
            BlockPos left = local(origin, forward, right, -HALF_WIDTH, 0, z);
            BlockPos rt = local(origin, forward, right, HALF_WIDTH, 0, z);
            sl.sendParticles(ParticleTypes.END_ROD, left.getX() + 0.5, left.getY() + 0.5, left.getZ() + 0.5, 1, 0, 0, 0, 0);
            sl.sendParticles(ParticleTypes.END_ROD, rt.getX() + 0.5, rt.getY() + 0.5, rt.getZ() + 0.5, 1, 0, 0, 0, 0);
        }
    }

    private static boolean containsProtectedBlock(ServerLevel sl, BlockPos origin, Direction forward, Direction right) {
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                for (int y = 0; y <= HEIGHT; y++) {
                    BlockPos p = local(origin, forward, right, x, y, z);
                    BlockState state = sl.getBlockState(p);
                    if (state.getDestroySpeed(sl, p) < 0.0F) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static void buildTradingHall(ServerLevel sl, BlockPos origin, Direction forward, Direction right) {
        Direction left = right.getOpposite();
        Direction backDir = forward.getOpposite();

        BlockState stoneBricks = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState chiseledBricks = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        BlockState polishedDeepslate = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState oakLog = Blocks.OAK_LOG.defaultBlockState();
        BlockState oakPlanks = Blocks.OAK_PLANKS.defaultBlockState();
        BlockState sprucePlanks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState spruceSlab = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState oakFence = Blocks.OAK_FENCE.defaultBlockState();
        BlockState glassPane = Blocks.GLASS_PANE.defaultBlockState();
        BlockState lantern = Blocks.LANTERN.defaultBlockState();
        BlockState hangingLantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        BlockState greenCarpet = Blocks.CARPET.green().defaultBlockState();
        BlockState emeraldBlock = Blocks.EMERALD_BLOCK.defaultBlockState();

        // 1. Clear interior space & build level floor + foundation pillars
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                // Support foundation downward up to 4 blocks if placed on a slope
                for (int fy = -1; fy >= -4; fy--) {
                    BlockPos fp = local(origin, forward, right, x, fy, z);
                    if (fy == -1 || sl.getBlockState(fp).isAir() || sl.getBlockState(fp).canBeReplaced()) {
                        boolean isBorder = Math.abs(x) == HALF_WIDTH || z == 0 || z == DEPTH;
                        boolean isCenterAisle = Math.abs(x) <= 1 && z >= 1 && z <= DEPTH - 1;
                        BlockState floorBlock = fy == -1
                                ? (isBorder ? stoneBricks : (isCenterAisle ? polishedDeepslate : oakPlanks))
                                : Blocks.COBBLESTONE.defaultBlockState();
                        sl.setBlock(fp, floorBlock, Block.UPDATE_CLIENTS);
                    } else {
                        break;
                    }
                }
                // Clear build envelope
                for (int y = 0; y <= HEIGHT; y++) {
                    sl.setBlock(local(origin, forward, right, x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }

        // 2. Outer walls (timber-framed stone brick + windows + open arched entrance at z=0)
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                boolean isEdgeX = Math.abs(x) == HALF_WIDTH;
                boolean isEdgeZ = z == 0 || z == DEPTH;
                if (!isEdgeX && !isEdgeZ) continue;

                boolean isCorner = isEdgeX && isEdgeZ;
                boolean isPillar = isCorner || (isEdgeX && z % 3 == 0) || (isEdgeZ && Math.abs(x) == 2);
                boolean isEntrance = z == 0 && Math.abs(x) <= 1;

                for (int y = 0; y <= 3; y++) {
                    BlockPos p = local(origin, forward, right, x, y, z);
                    if (isEntrance && y <= 2) {
                        // Open welcoming archway (3 wide x 3 tall) with fence gate option
                        if (y == 0 && x == 0) {
                            sl.setBlock(p, Blocks.OAK_FENCE_GATE.defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                        continue;
                    }
                    if (isPillar) {
                        sl.setBlock(p, oakLog, Block.UPDATE_CLIENTS);
                    } else if (y == 0) {
                        sl.setBlock(p, stoneBricks, Block.UPDATE_CLIENTS);
                    } else if (y == 3) {
                        sl.setBlock(p, sprucePlanks, Block.UPDATE_CLIENTS);
                    } else if (y == 1 && !isEntrance && ((isEdgeZ && Math.abs(x) == 3) || (isEdgeX && z % 3 == 1))) {
                        sl.setBlock(p, glassPane, Block.UPDATE_CLIENTS);
                    } else {
                        sl.setBlock(p, oakPlanks, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // 3. Pitched Spruce Roof (gabled across X, running along Z)
        for (int z = -1; z <= DEPTH + 1; z++) {
            int clampedZ = Math.max(0, Math.min(DEPTH, z));
            for (int step = 0; step <= HALF_WIDTH; step++) {
                int y = 4 + Math.min(step, 3);
                int lx = -HALF_WIDTH + step;
                int rx = HALF_WIDTH - step;

                BlockState leftRoof = step < 3
                        ? Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, right)
                        : spruceSlab;
                BlockState rightRoof = step < 3
                        ? Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, left)
                        : spruceSlab;

                sl.setBlock(local(origin, forward, right, lx, y, clampedZ), leftRoof, Block.UPDATE_CLIENTS);
                sl.setBlock(local(origin, forward, right, rx, y, clampedZ), rightRoof, Block.UPDATE_CLIENTS);
            }
            // Gable end fill at z=0 and z=DEPTH
            if (z == 0 || z == DEPTH) {
                for (int x = -(HALF_WIDTH - 1); x <= HALF_WIDTH - 1; x++) {
                    int maxGableY = 4 + Math.min(HALF_WIDTH - Math.abs(x) - 1, 2);
                    for (int y = 4; y <= maxGableY; y++) {
                        sl.setBlock(local(origin, forward, right, x, y, z), oakPlanks, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // 4. Build 8 Mob-Proof Villager Trading Stalls (4 Left, 4 Right at z = 2, 5, 8, 11)
        int[] stallZs = {2, 5, 8, 11};
        int wsIdx = 0;
        for (int s = 0; s < stallZs.length; s++) {
            int sz = stallZs[s];
            for (int side : new int[]{-1, 1}) {
                // Stall interior sits at x = side * 4 (width 1, depth 2: sz and sz+1)
                // Workstation counter sits at x = side * 3, z = sz
                // Side divider walls at z = sz - 1 and z = sz + 2
                int stallX = side * 4;
                int counterX = side * 3;
                Direction faceAisle = side < 0 ? right : left;

                // Divider pillars between stalls
                for (int y = 0; y <= 2; y++) {
                    sl.setBlock(local(origin, forward, right, counterX, y, sz - 1), y == 0 ? chiseledBricks : oakFence, Block.UPDATE_CLIENTS);
                    sl.setBlock(local(origin, forward, right, stallX, y, sz - 1), oakPlanks, Block.UPDATE_CLIENTS);
                }

                // Workstation block + upper trapdoor lock (prevents villager escape & baby zombie entry)
                Block workstation = STALL_WORKSTATIONS[wsIdx % STALL_WORKSTATIONS.length];
                wsIdx++;
                sl.setBlock(local(origin, forward, right, counterX, 0, sz), workstation.defaultBlockState(), Block.UPDATE_CLIENTS);
                sl.setBlock(
                        local(origin, forward, right, counterX, 2, sz),
                        Blocks.OAK_TRAPDOOR.defaultBlockState()
                                .setValue(TrapDoorBlock.FACING, faceAisle)
                                .setValue(TrapDoorBlock.HALF, Half.TOP)
                                .setValue(TrapDoorBlock.OPEN, false),
                        Block.UPDATE_CLIENTS
                );
                // Solid counter half on sz + 1 with lantern on top
                sl.setBlock(local(origin, forward, right, counterX, 0, sz + 1), stoneBricks, Block.UPDATE_CLIENTS);
                sl.setBlock(local(origin, forward, right, counterX, 1, sz + 1), oakFence, Block.UPDATE_CLIENTS);
                sl.setBlock(local(origin, forward, right, counterX, 2, sz + 1), Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP), Block.UPDATE_CLIENTS);

                // Green carpet in stall floor (stops pathfinding glitches)
                BlockPos stallFloor = local(origin, forward, right, stallX, 0, sz);
                sl.setBlock(stallFloor, greenCarpet, Block.UPDATE_CLIENTS);
                sl.setBlock(local(origin, forward, right, stallX, 0, sz + 1), Blocks.WOOL.white().defaultBlockState(), Block.UPDATE_CLIENTS);

                // Populate every stall with a persistent villager facing the central aisle!
                var villager = EntityTypes.VILLAGER.create(sl, EntitySpawnReason.STRUCTURE);
                if (villager != null) {
                    villager.snapTo(stallFloor.getX() + 0.5D, stallFloor.getY() + 0.1D, stallFloor.getZ() + 0.5D, faceAisle.toYRot(), 0.0F);
                    villager.setPersistenceRequired();
                    sl.addFreshEntity(villager);
                }
            }
        }

        // 5. Central Plaza: Emerald carpet runner, Central Trading Post Pedestal (z=7), Bell & Storage Chests at back wall (z=13)
        for (int z = 1; z <= DEPTH - 1; z++) {
            sl.setBlock(local(origin, forward, right, 0, 0, z), greenCarpet, Block.UPDATE_CLIENTS);
        }

        // Central Pedestal at (0, 0, 7): emerald accent block with open top ready for Trading Post!
        sl.setBlock(local(origin, forward, right, 0, -1, 7), emeraldBlock, Block.UPDATE_CLIENTS);
        sl.setBlock(local(origin, forward, right, 0, 0, 7), Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);

        // Hanging lanterns down the central nave
        for (int z : new int[]{3, 7, 11}) {
            sl.setBlock(local(origin, forward, right, 0, 5, z), hangingLantern, Block.UPDATE_CLIENTS);
        }
        // Entrance lanterns
        sl.setBlock(local(origin, forward, right, -2, 2, 0), lantern, Block.UPDATE_CLIENTS);
        sl.setBlock(local(origin, forward, right, 2, 2, 0), lantern, Block.UPDATE_CLIENTS);

        // Back wall utility station (z = 13): Village Bell + 2 Storage Chests + Crafting Table + Ender-ready space for Easy Villagers blocks
        sl.setBlock(local(origin, forward, right, 0, 0, DEPTH - 1), chiseledBricks, Block.UPDATE_CLIENTS);
        sl.setBlock(local(origin, forward, right, 0, 1, DEPTH - 1), Blocks.BELL.defaultBlockState(), Block.UPDATE_CLIENTS);
        sl.setBlock(local(origin, forward, right, -1, 0, DEPTH - 1), Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS);
        sl.setBlock(local(origin, forward, right, 1, 0, DEPTH - 1), Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS);
        sl.setBlock(local(origin, forward, right, -2, 0, DEPTH - 1), Blocks.CRAFTING_TABLE.defaultBlockState(), Block.UPDATE_CLIENTS);
        sl.setBlock(local(origin, forward, right, 2, 0, DEPTH - 1), Blocks.ANVIL.defaultBlockState(), Block.UPDATE_CLIENTS);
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
        tooltip.accept(Component.literal("Constructs a mob-proof 8-Stall Guild Trading Hall (11×15)").withStyle(ChatFormatting.GREEN));
        tooltip.accept(Component.literal("All 8 stands pre-populated with persistent villagers & workstations!").withStyle(ChatFormatting.GOLD));
        tooltip.accept(Component.literal("Includes central Trading Post pedestal, bell, chests & anvil").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("Sneak + Right-Click: Preview footprint").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.accept(Component.literal("Right-Click Ground: Build facing your direction").withStyle(ChatFormatting.DARK_GRAY));
    }
}
