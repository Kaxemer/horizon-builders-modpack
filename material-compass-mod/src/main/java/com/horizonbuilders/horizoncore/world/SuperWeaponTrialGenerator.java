package com.horizonbuilders.horizoncore.world;

import com.horizonbuilders.horizoncore.world.SuperWeaponTrialData.TrialRelic;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Generates the 4 dimension-themed Endgame Super Weapon Trial Sanctum arenas:
 * - AETHER (Overworld): Sky Spire of the Aether (Quartz, Gold, Sea Lanterns & Colonnade)
 * - WITHER (The Nether): Obsidian Citadel of Ruin (Polished Blackstone, Nether Bricks & Soul Braziers)
 * - PEARL (The End): Void Singularity Sanctum (Floating End Stone Brick, Purpur & Amethyst Island)
 * - ORBITAL (The End): Orbital Command Spire (Floating Obsidian, Gold & End-Rod Relay Citadel)
 */
public final class SuperWeaponTrialGenerator {
    private SuperWeaponTrialGenerator() {}

    public static BlockPos buildTrialSanctum(ServerLevel level, TrialRelic relic, int cx, int targetY, int cz) {
        return switch (relic) {
            case AETHER -> buildAetherSpire(level, cx, cz);
            case WITHER -> buildWitherCitadel(level, cx, targetY, cz);
            case PEARL -> buildVoidSanctum(level, cx, targetY, cz);
            case ORBITAL -> buildOrbitalSpire(level, cx, targetY, cz);
        };
    }

    private static BlockPos buildAetherSpire(ServerLevel level, int cx, int cz) {
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz);
        int baseY = Math.max(level.getSeaLevel() + 4, Math.min(surface, 132));
        int r = 12;

        buildCircularArena(
                level, cx, baseY, cz, r, 18, true, false,
                Blocks.QUARTZ_BLOCK.defaultBlockState(),
                Blocks.SMOOTH_QUARTZ.defaultBlockState(),
                Blocks.GOLD_BLOCK.defaultBlockState(),
                Blocks.QUARTZ_PILLAR.defaultBlockState(),
                Blocks.SEA_LANTERN.defaultBlockState(),
                Blocks.STONE_BRICKS.defaultBlockState(),
                Blocks.QUARTZ_BRICKS.defaultBlockState()
        );

        // Central Aether Summoning Altar
        setBlock(level, cx, baseY, cz, Blocks.DIAMOND_BLOCK.defaultBlockState());
        BlockPos altarPos = new BlockPos(cx, baseY + 1, cz);
        setBlock(level, altarPos, Blocks.LODESTONE.defaultBlockState());
        setBlock(level, cx, baseY + 2, cz, Blocks.SEA_LANTERN.defaultBlockState());

        placeTrialSign(level, new BlockPos(cx, baseY + 1, cz + 3),
                "★ AETHER TRIAL ★", "Right-Click Altar", "to Summon Boss!", "Reward: Aether Nova");
        return altarPos;
    }

    private static BlockPos buildWitherCitadel(ServerLevel level, int cx, int baseY, int cz) {
        int r = 12;
        buildCircularArena(
                level, cx, baseY, cz, r, 16, true, true,
                Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(),
                Blocks.NETHER_BRICKS.defaultBlockState(),
                Blocks.CRYING_OBSIDIAN.defaultBlockState(),
                Blocks.POLISHED_BLACKSTONE.defaultBlockState(),
                Blocks.SOUL_LANTERN.defaultBlockState(),
                Blocks.BLACKSTONE.defaultBlockState(),
                Blocks.NETHER_BRICK_WALL.defaultBlockState()
        );

        // 4 Soul Fire Braziers inside the arena
        int[][] braziers = {{-6, -6}, {6, -6}, {-6, 6}, {6, 6}};
        for (int[] b : braziers) {
            setBlock(level, cx + b[0], baseY + 1, cz + b[1], Blocks.SOUL_SAND.defaultBlockState());
            setBlock(level, cx + b[0], baseY + 2, cz + b[1], Blocks.SOUL_FIRE.defaultBlockState());
        }

        setBlock(level, cx, baseY, cz, Blocks.CRYING_OBSIDIAN.defaultBlockState());
        BlockPos altarPos = new BlockPos(cx, baseY + 1, cz);
        setBlock(level, altarPos, Blocks.LODESTONE.defaultBlockState());
        setBlock(level, cx, baseY + 2, cz, Blocks.SOUL_LANTERN.defaultBlockState());

        placeTrialSign(level, new BlockPos(cx, baseY + 1, cz + 3),
                "☠ WITHER TRIAL ☠", "Right-Click Altar", "to Summon Boss!", "Reward: Wither Cannon");
        return altarPos;
    }

    private static BlockPos buildVoidSanctum(ServerLevel level, int cx, int baseY, int cz) {
        int r = 12;
        buildCircularArena(
                level, cx, baseY, cz, r, 18, false, false,
                Blocks.END_STONE_BRICKS.defaultBlockState(),
                Blocks.PURPUR_BLOCK.defaultBlockState(),
                Blocks.AMETHYST_BLOCK.defaultBlockState(),
                Blocks.PURPUR_PILLAR.defaultBlockState(),
                Blocks.END_ROD.defaultBlockState(),
                Blocks.END_STONE.defaultBlockState(),
                Blocks.END_STONE_BRICK_WALL.defaultBlockState()
        );
        buildFloatingIslandUnderside(level, cx, baseY, cz, r, Blocks.END_STONE.defaultBlockState(), Blocks.OBSIDIAN.defaultBlockState());

        setBlock(level, cx, baseY, cz, Blocks.AMETHYST_BLOCK.defaultBlockState());
        BlockPos altarPos = new BlockPos(cx, baseY + 1, cz);
        setBlock(level, altarPos, Blocks.LODESTONE.defaultBlockState());
        setBlock(level, cx, baseY + 2, cz, Blocks.AMETHYST_CLUSTER.defaultBlockState());

        placeTrialSign(level, new BlockPos(cx, baseY + 1, cz + 3),
                "✦ VOID SANCTUM ✦", "Right-Click Altar", "to Summon Boss!", "Reward: Pearl Cannon");
        return altarPos;
    }

    private static BlockPos buildOrbitalSpire(ServerLevel level, int cx, int baseY, int cz) {
        int r = 13;
        buildCircularArena(
                level, cx, baseY, cz, r, 22, false, false,
                Blocks.OBSIDIAN.defaultBlockState(),
                Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(),
                Blocks.GOLD_BLOCK.defaultBlockState(),
                Blocks.QUARTZ_PILLAR.defaultBlockState(),
                Blocks.END_ROD.defaultBlockState(),
                Blocks.OBSIDIAN.defaultBlockState(),
                Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState()
        );
        buildFloatingIslandUnderside(level, cx, baseY, cz, r, Blocks.OBSIDIAN.defaultBlockState(), Blocks.END_STONE.defaultBlockState());

        // 4 Towering Orbital Relay Dish Pylons on the cardinal edges
        int[][] pylons = {{0, -10}, {0, 10}, {-10, 0}, {10, 0}};
        for (int[] p : pylons) {
            int px = cx + p[0];
            int pz = cz + p[1];
            for (int y = 1; y <= 14; y++) {
                setBlock(level, px, baseY + y, pz,
                        y % 3 == 0 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState());
            }
            setBlock(level, px, baseY + 15, pz, Blocks.SEA_LANTERN.defaultBlockState());
            setBlock(level, px, baseY + 16, pz, Blocks.END_ROD.defaultBlockState());
            setBlock(level, px, baseY + 17, pz, Blocks.END_ROD.defaultBlockState());
        }

        setBlock(level, cx, baseY, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        BlockPos altarPos = new BlockPos(cx, baseY + 1, cz);
        setBlock(level, altarPos, Blocks.LODESTONE.defaultBlockState());
        setBlock(level, cx, baseY + 2, cz, Blocks.BEACON.defaultBlockState());

        placeTrialSign(level, new BlockPos(cx, baseY + 1, cz + 3),
                "☄ ORBITAL SPIRE ☄", "Right-Click Altar", "to Summon Boss!", "Reward: Orbital Strike");
        return altarPos;
    }

    private static void buildCircularArena(
            ServerLevel level,
            int cx,
            int baseY,
            int cz,
            int radius,
            int clearHeight,
            boolean buildFoundationDown,
            boolean capVaultCeiling,
            BlockState floorA,
            BlockState floorB,
            BlockState accent,
            BlockState pillar,
            BlockState light,
            BlockState support,
            BlockState parapet
    ) {
        int rSq = radius * radius;
        int innerSq = (radius - 1) * (radius - 1);

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int dSq = dx * dx + dz * dz;
                if (dSq > rSq) {
                    continue;
                }
                int x = cx + dx;
                int z = cz + dz;

                // Clear arena airspace
                for (int dy = 1; dy <= clearHeight; dy++) {
                    setBlock(level, x, baseY + dy, z, Blocks.AIR.defaultBlockState());
                }

                // Optional vault ceiling for Nether chambers so lava never pours in from above
                if (capVaultCeiling) {
                    setBlock(level, x, baseY + clearHeight + 1, z, floorB);
                }

                // Optional downward foundation skirt (Overworld & Nether)
                if (buildFoundationDown) {
                    for (int dy = -1; dy >= -14; dy--) {
                        BlockPos p = new BlockPos(x, baseY + dy, z);
                        if (level.getBlockState(p).isSolidRender() && dy < -3) {
                            break;
                        }
                        setBlock(level, p, support);
                    }
                }

                // Patterned ceremonial arena floor
                BlockState floor;
                if (dSq <= 9) {
                    floor = (dSq <= 2) ? accent : floorB;
                } else if (dSq >= innerSq) {
                    floor = floorB;
                } else if (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) {
                    floor = accent;
                } else {
                    floor = ((dx + dz) & 1) == 0 ? floorA : floorB;
                }
                setBlock(level, x, baseY, z, floor);

                // Safety parapet around outer ring (open at 4 cardinal entryways)
                if (dSq >= innerSq && Math.abs(dx) > 2 && Math.abs(dz) > 2) {
                    setBlock(level, x, baseY + 1, z, parapet);
                }
            }
        }

        // 8 Ceremonial Colonnade Pillars around the arena perimeter
        for (int i = 0; i < 8; i++) {
            double ang = (i / 8.0D) * Math.PI * 2.0D + (Math.PI / 8.0D);
            int px = cx + (int) Math.round(Math.cos(ang) * (radius - 2));
            int pz = cz + (int) Math.round(Math.sin(ang) * (radius - 2));
            for (int y = 1; y <= 7; y++) {
                setBlock(level, px, baseY + y, pz, y == 1 || y == 7 ? accent : pillar);
            }
            setBlock(level, px, baseY + 8, pz, light);
        }
    }

    private static void buildFloatingIslandUnderside(
            ServerLevel level,
            int cx,
            int baseY,
            int cz,
            int radius,
            BlockState core,
            BlockState tip
    ) {
        for (int depth = 1; depth <= 8; depth++) {
            int r = Math.max(1, radius - depth * 2 + 1);
            int rSq = r * r;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz <= rSq) {
                        setBlock(level, cx + dx, baseY - depth, cz + dz, depth >= 6 ? tip : core);
                    }
                }
            }
        }
    }

    private static void placeTrialSign(ServerLevel level, BlockPos pos, String l1, String l2, String l3, String l4) {
        setBlock(level, pos, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 0));
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            List<Component> lines = List.of(
                    Component.literal(l1),
                    Component.literal(l2),
                    Component.literal(l3),
                    Component.literal(l4)
            );
            sign.setText(new SignText(lines, lines, DyeColor.YELLOW, true), SignTextSlot.FRONT);
            sign.setChanged();
        }
    }

    private static void setBlock(ServerLevel level, int x, int y, int z, BlockState state) {
        level.setBlock(new BlockPos(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    private static void setBlock(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }
}
