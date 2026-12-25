package com.horizonbuilders.horizoncore.world;

import com.horizonbuilders.horizoncore.HorizonCoreMod;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Generates a warm, temperate Kingdom Hearts–inspired "Twilight Town" starting hub
 * at a guaranteed non-arctic, snow-free Overworld spawn location:
 * - Station Heights Clock Tower (North) with 4 glowing clock faces, spiral stairs & sunset perch chest
 * - Moogle Synthesis & Smithy Shop (North-East) with Day-1 workstations & starter barrel
 * - "The Usual Spot" Bakery & Inn (North-West) with beds, hearth & cozy interior
 * - Twilight Market Trading Hall (South-East): 8-stall themed villager arcade with striped wool canopies,
 *   workstations, 2 starter villagers, Village Bell, trade supply barrel & Central Emerald Pedestal
 * - Yen Sid's Arcane Enchanting Pavilion (South-West Plaza): full max-level (Lvl 30) Enchanting Table
 *   surrounded by 28 Bookshelves with clear air ring, Lapis/Books/XP-bottle supply barrel, Anvil & Grindstone
 * - The Sandlot Struggle Courtyard (South-West): iconic wooden sparring ring & cherry blossom park
 * - Central Plaza Fountain, welcome sign, streetlamps & 3 arched cardinal gateways
 */
public final class TwilightTownGenerator {
    private static final int RADIUS = 22;

    private static final List<String> BLOCKED_BIOME_KEYWORDS = List.of(
            "snow", "ice", "frozen", "cold", "glacier", "tundra", "arctic", "frost", "winter",
            "ocean", "river", "beach", "shore", "swamp", "mangrove", "marsh", "bog",
            "desert", "badlands", "mesa", "peaks", "peak", "cliff", "jungle", "mushroom",
            "volcan", "wasteland", "ash", "wither", "cave", "deep_dark", "canyon", "crag"
    );

    private static final List<String> PREFERRED_BIOME_KEYWORDS = List.of(
            "meadow", "sunflower_plains", "plains", "cherry", "flower_forest",
            "lavender", "orchard", "highland", "valley", "clover", "pasture", "blooming", "pastel"
    );

    private static final List<String> GOOD_BIOME_KEYWORDS = List.of(
            "forest", "birch", "savanna", "woodland", "oak", "shrubland", "steppe", "fields", "grove"
    );

    private TwilightTownGenerator() {}

    /**
     * Searches outward from (startX, startZ) using fast biome noise sampling to find a
     * guaranteed sunny/temperate, snow-free, non-ocean Overworld spot for Twilight Town.
     */
    public static BlockPos findTemperateSite(ServerLevel level, int startX, int startZ) {
        int bestX = startX;
        int bestZ = startZ;
        int bestScore = Integer.MIN_VALUE;

        // Spiral grid search: 96-block spacing out to ~2400 blocks (fast noise lookup, no chunk gen!)
        int maxRings = 25;
        int step = 96;

        for (int ring = 0; ring <= maxRings; ring++) {
            int minX = startX - ring * step;
            int maxX = startX + ring * step;
            int minZ = startZ - ring * step;
            int maxZ = startZ + ring * step;

            for (int x = minX; x <= maxX; x += step) {
                for (int z = minZ; z <= maxZ; z += step) {
                    if (ring > 0 && x != minX && x != maxX && z != minZ && z != maxZ) {
                        continue;
                    }
                    int score = scoreArea(level, x, z);
                    // Prefer closer sites slightly when scores tie
                    int distPenalty = ring * 2;
                    int total = score - distPenalty;
                    if (total > bestScore) {
                        bestScore = total;
                        bestX = x;
                        bestZ = z;
                    }
                    // Immediately accept an ideal temperate plains/meadow/cherry site!
                    if (score >= 95) {
                        return resolveSiteElevation(level, x, z);
                    }
                }
            }
            // After ring 8, accept any solid temperate forest/savanna site to keep world creation snappy
            if (ring >= 8 && bestScore >= 40) {
                break;
            }
        }

        return resolveSiteElevation(level, bestX, bestZ);
    }

    private static int scoreArea(ServerLevel level, int cx, int cz) {
        int center = scoreBiome(level, cx, cz);
        if (center < 0) {
            return center;
        }
        // Check 4 surrounding points (32 blocks away) so the town doesn't straddle water/ice
        int[][] offsets = {{32, 0}, {-32, 0}, {0, 32}, {0, -32}};
        int sum = center * 2;
        for (int[] off : offsets) {
            int s = scoreBiome(level, cx + off[0], cz + off[1]);
            if (s < -500) {
                return -500;
            }
            sum += s;
        }
        return sum / 6;
    }

    private static int scoreBiome(ServerLevel level, int x, int z) {
        Holder<Biome> holder = level.getNoiseBiome(x >> 2, 16, z >> 2);
        Biome biome = holder.value();
        BlockPos testPos = new BlockPos(x, Math.max(level.getSeaLevel() + 4, 68), z);

        if (biome.coldEnoughToSnow(testPos, level.getSeaLevel())) {
            return -1000;
        }
        float temp = biome.getBaseTemperature();
        if (temp < 0.35F || temp >= 1.55F) {
            return -1000;
        }
        if (holder.is(BiomeTags.IS_OCEAN)
                || holder.is(BiomeTags.IS_DEEP_OCEAN)
                || holder.is(BiomeTags.IS_BEACH)
                || holder.is(BiomeTags.IS_RIVER)
                || holder.is(BiomeTags.IS_BADLANDS)
                || holder.is(BiomeTags.IS_JUNGLE)
                || holder.is(BiomeTags.IS_TAIGA)
                || holder.is(BiomeTags.IS_MOUNTAIN)) {
            return -1000;
        }

        String path = holder.unwrapKey()
                .map(k -> k.identifier().getPath().toLowerCase(Locale.ROOT))
                .orElse("");

        for (String bad : BLOCKED_BIOME_KEYWORDS) {
            if (path.contains(bad)) {
                return -1000;
            }
        }
        for (String pref : PREFERRED_BIOME_KEYWORDS) {
            if (path.contains(pref)) {
                return 110;
            }
        }
        for (String good : GOOD_BIOME_KEYWORDS) {
            if (path.contains(good)) {
                return 70;
            }
        }
        // Any other mild temperate Overworld biome (e.g. Terralith/BoP temperate biomes)
        return (temp >= 0.5F && temp <= 1.0F) ? 55 : 25;
    }

    private static BlockPos resolveSiteElevation(ServerLevel level, int cx, int cz) {
        // Sample surface heights across the plaza footprint and take the median
        int[] samples = new int[25];
        int idx = 0;
        for (int dx = -12; dx <= 12; dx += 6) {
            for (int dz = -12; dz <= 12; dz += 6) {
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx + dx, cz + dz);
                samples[idx++] = y;
            }
        }
        Arrays.sort(samples);
        int medianY = samples[samples.length / 2];
        int baseY = Math.max(level.getSeaLevel() + 2, Math.min(medianY, 130));
        return new BlockPos(cx, baseY, cz);
    }

    /**
     * Constructs Twilight Town centered at origin (cx, baseY, cz) and returns the plaza spawn pos.
     */
    public static BlockPos buildTwilightTown(ServerLevel level, BlockPos origin) {
        int ox = origin.getX();
        int oy = origin.getY();
        int oz = origin.getZ();

        // 1. Clear airspace & lay solid terraced foundation + paved plaza floor
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                boolean rim = Math.abs(dx) == RADIUS || Math.abs(dz) == RADIUS;

                // Clear trees, hills, snow layers, and overhangs above plaza
                for (int dy = 1; dy <= 34; dy++) {
                    setBlock(level, ox + dx, oy + dy, oz + dz, Blocks.AIR.defaultBlockState());
                }

                // Foundation skirt downward so town sits cleanly like a European stone terrace
                for (int dy = -1; dy >= -18; dy--) {
                    BlockPos p = new BlockPos(ox + dx, oy + dy, oz + dz);
                    BlockState existing = level.getBlockState(p);
                    if (existing.isSolidRender() && dy < -3) {
                        break;
                    }
                    BlockState fill = rim
                            ? ((dx + dz + dy) % 3 == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState()
                            : (dy >= -2 ? Blocks.COBBLESTONE : Blocks.DIRT).defaultBlockState();
                    setBlock(level, ox + dx, oy + dy, oz + dz, fill);
                }

                // Plaza & street floor tiling
                setBlock(level, ox + dx, oy, oz + dz, pickPlazaFloor(dx, dz));
            }
        }

        // 2. Perimeter stone-brick courtyard wall + 3 cardinal arched gateways (South, East, West)
        buildPerimeterWallsAndGateways(level, ox, oy, oz);

        // 3. Central Plaza Fountain & Welcome Signpost
        buildCentralFountain(level, ox, oy, oz);
        placeSign(
                level,
                new BlockPos(ox + 2, oy + 1, oz + 5),
                0,
                "✦ TWILIGHT TOWN ✦",
                "Clock Tower -> N",
                "Market->SE Ench->SW",
                "Open your Codex!"
        );

        // 4. Iconic Station Heights Clock Tower (North: dx [-4..4], dz [-19..-11])
        buildClockTower(level, ox, oy, oz - 15);

        // 5. Moogle Synthesis & Smithy Shop (North-East: dx [12..18], dz [-14..-6])
        buildMoogleSmithy(level, ox + 15, oy, oz - 10);

        // 6. "The Usual Spot" Twilight Bakery & Inn (North-West: dx [-18..-12], dz [-14..-6])
        buildUsualSpotInn(level, ox - 15, oy, oz - 10);

        // 7. Twilight Market Trading Hall (South-East: dx [5..19], dz [6..18] — 8-stall themed arcade!)
        buildTwilightMarketTradingHall(level, ox + 12, oy, oz + 12);

        // 8. Yen Sid's Arcane Enchanting Pavilion (South-West Plaza: dx [-11..-5], dz [4..10] — Max Lvl 30!)
        buildEnchantingPavilion(level, ox - 8, oy, oz + 7);

        // 9. The Sandlot Struggle Courtyard & Blossom Park (South-West: dx [-18..-12], dz [12..18])
        buildSandlotCourtyard(level, ox - 15, oy, oz + 15);

        // 10. Streetlamps, Cherry Blossom Planters & Outer Stair Ramps
        buildStreetlampsAndGreenery(level, ox, oy, oz);
        buildOuterAccessStairs(level, ox, oy, oz);

        return new BlockPos(ox, oy + 1, oz + 5);
    }

    private static BlockState pickPlazaFloor(int dx, int dz) {
        int adx = Math.abs(dx);
        int adz = Math.abs(dz);
        // Main cardinal avenues in warm smooth sandstone bordered by bricks
        if (adx <= 1 || adz <= 1) {
            return ((dx + dz) & 1) == 0
                    ? Blocks.SMOOTH_SANDSTONE.defaultBlockState()
                    : Blocks.SANDSTONE.defaultBlockState();
        }
        if (adx == 2 || adz == 2) {
            return Blocks.BRICKS.defaultBlockState();
        }
        // Central diamond plaza around the fountain
        if (adx + adz <= 8) {
            return ((dx + dz) & 1) == 0
                    ? Blocks.SMOOTH_SANDSTONE.defaultBlockState()
                    : Blocks.STONE_BRICKS.defaultBlockState();
        }
        // Perimeter border & warm cobblestone courtyard
        if (adx == RADIUS || adz == RADIUS) {
            return Blocks.STONE_BRICKS.defaultBlockState();
        }
        return ((dx * 3 + dz * 5) & 3) == 0
                ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                : Blocks.STONE_BRICKS.defaultBlockState();
    }

    private static void buildPerimeterWallsAndGateways(ServerLevel level, int ox, int oy, int oz) {
        for (int i = -RADIUS; i <= RADIUS; i++) {
            // South wall (z = +RADIUS), open gateway for i in [-2..2]
            if (Math.abs(i) > 2) {
                setBlock(level, ox + i, oy + 1, oz + RADIUS, Blocks.STONE_BRICK_WALL.defaultBlockState());
                if (Math.abs(i) % 5 == 0) {
                    setBlock(level, ox + i, oy + 1, oz + RADIUS, Blocks.STONE_BRICKS.defaultBlockState());
                    setBlock(level, ox + i, oy + 2, oz + RADIUS, Blocks.LANTERN.defaultBlockState());
                }
            }
            // North wall (z = -RADIUS), solid behind Clock Tower
            setBlock(level, ox + i, oy + 1, oz - RADIUS, Blocks.STONE_BRICK_WALL.defaultBlockState());
            if (Math.abs(i) % 5 == 0) {
                setBlock(level, ox + i, oy + 1, oz - RADIUS, Blocks.STONE_BRICKS.defaultBlockState());
                setBlock(level, ox + i, oy + 2, oz - RADIUS, Blocks.LANTERN.defaultBlockState());
            }
            // East & West walls (x = +/-RADIUS), open gateways for i in [-2..2]
            if (Math.abs(i) > 2) {
                setBlock(level, ox + RADIUS, oy + 1, oz + i, Blocks.STONE_BRICK_WALL.defaultBlockState());
                setBlock(level, ox - RADIUS, oy + 1, oz + i, Blocks.STONE_BRICK_WALL.defaultBlockState());
                if (Math.abs(i) % 5 == 0) {
                    setBlock(level, ox + RADIUS, oy + 1, oz + i, Blocks.STONE_BRICKS.defaultBlockState());
                    setBlock(level, ox + RADIUS, oy + 2, oz + i, Blocks.LANTERN.defaultBlockState());
                    setBlock(level, ox - RADIUS, oy + 1, oz + i, Blocks.STONE_BRICKS.defaultBlockState());
                    setBlock(level, ox - RADIUS, oy + 2, oz + i, Blocks.LANTERN.defaultBlockState());
                }
            }
        }

        // Grand South Archway Gateway (x in [-3..3], z = +RADIUS)
        for (int side : new int[]{-3, 3}) {
            for (int y = 1; y <= 5; y++) {
                setBlock(level, ox + side, oy + y, oz + RADIUS,
                        y == 5 ? Blocks.CHISELED_SANDSTONE.defaultBlockState() : Blocks.BRICKS.defaultBlockState());
            }
            setBlock(level, ox + side, oy + 6, oz + RADIUS, Blocks.LANTERN.defaultBlockState());
        }
        for (int x = -3; x <= 3; x++) {
            setBlock(level, ox + x, oy + 5, oz + RADIUS, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
            setBlock(level, ox + x, oy + 6, oz + RADIUS, Blocks.TERRACOTTA.defaultBlockState());
        }
        setBlock(level, ox, oy + 4, oz + RADIUS, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        setBlock(level, ox, oy + 7, oz + RADIUS, Blocks.GOLD_BLOCK.defaultBlockState());

        // East & West smaller gateways
        for (int side : new int[]{-RADIUS, RADIUS}) {
            for (int zSide : new int[]{-3, 3}) {
                for (int y = 1; y <= 4; y++) {
                    setBlock(level, ox + side, oy + y, oz + zSide, Blocks.BRICKS.defaultBlockState());
                }
                setBlock(level, ox + side, oy + 5, oz + zSide, Blocks.LANTERN.defaultBlockState());
            }
            for (int z = -2; z <= 2; z++) {
                setBlock(level, ox + side, oy + 4, oz + z, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
            }
            setBlock(level, ox + side, oy + 3, oz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
    }

    private static void buildCentralFountain(ServerLevel level, int ox, int oy, int oz) {
        int fz = oz;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean border = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                if (corner) {
                    setBlock(level, ox + dx, oy + 1, fz + dz, Blocks.CHISELED_SANDSTONE.defaultBlockState());
                    setBlock(level, ox + dx, oy + 2, fz + dz, Blocks.POTTED_POPPY.defaultBlockState());
                } else if (border) {
                    setBlock(level, ox + dx, oy + 1, fz + dz, Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState());
                } else {
                    setBlock(level, ox + dx, oy, fz + dz, Blocks.PRISMARINE_BRICKS.defaultBlockState());
                    setBlock(level, ox + dx, oy + 1, fz + dz, Blocks.WATER.defaultBlockState());
                }
            }
        }
        // Center pillar with glowing golden lantern cap
        setBlock(level, ox, oy + 1, fz, Blocks.CHISELED_SANDSTONE.defaultBlockState());
        setBlock(level, ox, oy + 2, fz, Blocks.SANDSTONE_WALL.defaultBlockState());
        setBlock(level, ox, oy + 3, fz, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        setBlock(level, ox, oy + 4, fz, Blocks.GOLD_BLOCK.defaultBlockState());
        setBlock(level, ox, oy + 5, fz, Blocks.LIGHTNING_ROD.waxed().unaffected().defaultBlockState());
    }

    /**
     * Iconic Station Heights Clock Tower (9x9 footprint, 31 blocks tall) with climbable spiral stairs,
     * sunset lookout balcony, welcome chest, 4 glowing clock faces, and terracotta spire!
     */
    private static void buildClockTower(ServerLevel level, int cx, int baseY, int cz) {
        int half = 4;
        // Ground archway hall + sandstone/brick shaft (y = 1..17)
        for (int y = 1; y <= 17; y++) {
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    boolean wall = Math.abs(dx) == half || Math.abs(dz) == half;
                    boolean corner = Math.abs(dx) == half && Math.abs(dz) == half;
                    if (!wall) {
                        continue;
                    }
                    // South entrance archway (y = 1..4, dx in [-1..1])
                    if (dz == half && Math.abs(dx) <= 1 && y <= 4) {
                        continue;
                    }
                    // Arched windows on shaft (y = 8..10 and y = 13..15)
                    if (((y >= 8 && y <= 10) || (y >= 13 && y <= 15))
                            && ((Math.abs(dx) <= 1 && Math.abs(dz) == half) || (Math.abs(dz) <= 1 && Math.abs(dx) == half))) {
                        setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.STAINED_GLASS_PANE.pick(DyeColor.ORANGE).defaultBlockState());
                        continue;
                    }
                    BlockState mat;
                    if (corner) {
                        mat = Blocks.STRIPPED_OAK_LOG.defaultBlockState();
                    } else if (y == 6 || y == 12 || y == 17) {
                        mat = Blocks.CHISELED_SANDSTONE.defaultBlockState();
                    } else if (y <= 5) {
                        mat = Blocks.BRICKS.defaultBlockState();
                    } else {
                        mat = ((dx + dz + y) % 4 == 0 ? Blocks.SANDSTONE : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
                    }
                    setBlock(level, cx + dx, baseY + y, cz + dz, mat);
                }
            }
        }

        // Ground Hall interior floor, bell & lanterns
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                setBlock(level, cx + dx, baseY, cz + dz,
                        ((dx + dz) & 1) == 0 ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : Blocks.BRICKS.defaultBlockState());
            }
        }
        setBlock(level, cx, baseY + 4, cz + 3, Blocks.BELL.defaultBlockState());
        setBlock(level, cx - 2, baseY + 4, cz + 4, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        setBlock(level, cx + 2, baseY + 4, cz + 4, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // Sunset Overlook Balcony at y = 17 wrapping around the tower (radius 5)
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                boolean outer = Math.abs(dx) == 5 || Math.abs(dz) == 5;
                if (outer) {
                    setBlock(level, cx + dx, baseY + 17, cz + dz, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                    setBlock(level, cx + dx, baseY + 18, cz + dz, Blocks.OAK_FENCE.defaultBlockState());
                    if (Math.abs(dx) == 5 && Math.abs(dz) == 5) {
                        setBlock(level, cx + dx, baseY + 19, cz + dz, Blocks.LANTERN.defaultBlockState());
                    }
                } else if (Math.abs(dx) <= 3 && Math.abs(dz) <= 3) {
                    // Balcony floor inside tower (leave stairwell opening in center)
                    if (Math.abs(dx) >= 2 || Math.abs(dz) >= 2) {
                        setBlock(level, cx + dx, baseY + 17, cz + dz, Blocks.OAK_PLANKS.defaultBlockState());
                    }
                }
            }
        }
        // Doorway opening from stairwell onto South Sunset Balcony (Sea-Salt Ice Cream perch!)
        setBlock(level, cx, baseY + 18, cz + 4, Blocks.AIR.defaultBlockState());
        setBlock(level, cx, baseY + 19, cz + 4, Blocks.AIR.defaultBlockState());
        // Cozy sunset bench & Welcome Perch Chest on the south balcony
        setBlock(level, cx - 2, baseY + 18, cz + 5, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        setBlock(level, cx - 1, baseY + 18, cz + 5, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        BlockPos chestPos = new BlockPos(cx + 2, baseY + 18, cz + 5);
        setBlock(level, chestPos.getX(), chestPos.getY(), chestPos.getZ(),
                Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(HorizonCoreMod.HORIZON_CODEX.get(), 1));
            chest.setItem(1, new ItemStack(HorizonCoreMod.PAOPU_FRUIT.get(), 1));
            chest.setItem(2, new ItemStack(HorizonCoreMod.GOLDEN_BANANA.get(), 2));
            chest.setItem(3, new ItemStack(Items.SWEET_BERRIES, 6));
            chest.setItem(4, new ItemStack(Items.COOKED_BEEF, 6));
            chest.setItem(5, new ItemStack(Items.TORCH, 16));
            chest.setChanged();
        }

        // Interior climbable spiral staircase from y = 1 to y = 17 around central oak column
        int[][] ringPath = {
                {-2, -2}, {-1, -2}, {0, -2}, {1, -2}, {2, -2},
                {2, -1}, {2, 0}, {2, 1}, {2, 2},
                {1, 2}, {0, 2}, {-1, 2}, {-2, 2},
                {-2, 1}, {-2, 0}, {-2, -1}
        };
        for (int y = 1; y <= 17; y++) {
            setBlock(level, cx, baseY + y, cz, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
            if (y % 5 == 0) {
                setBlock(level, cx, baseY + y, cz - 1, Blocks.LANTERN.defaultBlockState());
            }
            int idx = (y - 1) % ringPath.length;
            int[] p1 = ringPath[idx];
            int[] p2 = ringPath[(idx + 1) % ringPath.length];
            setBlock(level, cx + p1[0], baseY + y, cz + p1[1], Blocks.OAK_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.BOTTOM));
            setBlock(level, cx + p2[0], baseY + y, cz + p2[1], Blocks.OAK_PLANKS.defaultBlockState());
        }

        // Clock Face Chamber (y = 18..24, 9x9 with glowing 3x3 clock dials on all 4 sides!)
        for (int y = 18; y <= 24; y++) {
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    boolean wall = Math.abs(dx) == half || Math.abs(dz) == half;
                    boolean corner = Math.abs(dx) == half && Math.abs(dz) == half;
                    if (!wall) {
                        continue;
                    }
                    // Keep south balcony doorway clear at y=18..19, dx=0
                    if (dz == half && dx == 0 && (y == 18 || y == 19)) {
                        continue;
                    }
                    if (corner) {
                        setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.BRICKS.defaultBlockState());
                        continue;
                    }
                    // 3x3 Glowing Clock Face centered at y = 21 on all 4 faces!
                    boolean inFaceY = y >= 20 && y <= 22;
                    boolean onNSFace = Math.abs(dz) == half && Math.abs(dx) <= 1;
                    boolean onEWFace = Math.abs(dx) == half && Math.abs(dz) <= 1;
                    if (inFaceY && (onNSFace || onEWFace)) {
                        int u = onNSFace ? dx : dz;
                        int v = y - 21;
                        if (u == 0 && v == 0) {
                            setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
                        } else if ((u == 0 && v == 1) || (u == 1 && v == 0)) {
                            // Clock hands pointing to twilight hour!
                            setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                        } else {
                            setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
                        }
                        continue;
                    }
                    // Gold trim framing the clock dial
                    boolean inTrimY = y == 19 || y == 23;
                    if (inTrimY && ((Math.abs(dz) == half && Math.abs(dx) <= 2) || (Math.abs(dx) == half && Math.abs(dz) <= 2))) {
                        setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.GOLD_BLOCK.defaultBlockState());
                        continue;
                    }
                    setBlock(level, cx + dx, baseY + y, cz + dz,
                            y == 24 ? Blocks.TERRACOTTA.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                }
            }
        }

        // Steep Terracotta & Brick Spire Roof (y = 25..30)
        for (int step = 0; step <= 4; step++) {
            int r = 4 - step;
            int y = baseY + 25 + step;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) == r || Math.abs(dz) == r || r == 0) {
                        BlockState roof = (step % 2 == 0)
                                ? Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE).defaultBlockState()
                                : Blocks.BRICKS.defaultBlockState();
                        setBlock(level, cx + dx, y, cz + dz, roof);
                    }
                }
            }
        }
        setBlock(level, cx, baseY + 30, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        setBlock(level, cx, baseY + 31, cz, Blocks.LIGHTNING_ROD.waxed().unaffected().defaultBlockState());
    }

    /**
     * Moogle Synthesis & Smithy Shop (East side of plaza) — starter crafting stations & supply barrel.
     */
    private static void buildMoogleSmithy(ServerLevel level, int cx, int baseY, int cz) {
        buildCozyShopShell(level, cx, baseY, cz, Direction.WEST,
                Blocks.WOOL.pick(DyeColor.ORANGE), Blocks.WOOL.pick(DyeColor.WHITE));

        // Interior workstations along back (East) & side walls
        setBlock(level, cx + 2, baseY + 1, cz - 2, Blocks.CRAFTING_TABLE.defaultBlockState());
        setBlock(level, cx + 2, baseY + 1, cz - 1, Blocks.FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        setBlock(level, cx + 2, baseY + 1, cz, Blocks.BLAST_FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        setBlock(level, cx + 2, baseY + 1, cz + 1, Blocks.SMITHING_TABLE.defaultBlockState());
        setBlock(level, cx + 2, baseY + 1, cz + 2, Blocks.STONECUTTER.defaultBlockState());
        setBlock(level, cx, baseY + 1, cz - 3, Blocks.ANVIL.defaultBlockState());
        setBlock(level, cx + 1, baseY + 1, cz - 3, Blocks.GRINDSTONE.defaultBlockState());
        setBlock(level, cx, baseY + 1, cz + 3, Blocks.LOOM.defaultBlockState());

        // Starter supply barrel
        BlockPos barrelPos = new BlockPos(cx + 1, baseY + 1, cz + 3);
        setBlock(level, barrelPos.getX(), barrelPos.getY(), barrelPos.getZ(),
                Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        if (level.getBlockEntity(barrelPos) instanceof BarrelBlockEntity barrel) {
            barrel.setItem(0, new ItemStack(HorizonCoreMod.HORIZON_CODEX.get(), 1));
            barrel.setItem(1, new ItemStack(Items.STONE_PICKAXE, 1));
            barrel.setItem(2, new ItemStack(Items.STONE_AXE, 1));
            barrel.setItem(3, new ItemStack(Items.BREAD, 12));
            barrel.setItem(4, new ItemStack(Items.TORCH, 24));
            barrel.setItem(5, new ItemStack(Items.COMPASS, 1));
            barrel.setItem(6, new ItemStack(Items.SPYGLASS, 1));
            barrel.setChanged();
        }

        placeSign(
                level,
                new BlockPos(cx - 4, baseY + 1, cz + 2),
                4,
                "★ MOOGLE SHOP ★",
                "Synthesis & Smithy",
                "Starter Barrel",
                "Inside!"
        );
    }

    /**
     * "The Usual Spot" Bakery & Inn (West side of plaza) — beds to set spawn, cozy hearth & food barrel.
     */
    private static void buildUsualSpotInn(ServerLevel level, int cx, int baseY, int cz) {
        buildCozyShopShell(level, cx, baseY, cz, Direction.EAST,
                Blocks.WOOL.pick(DyeColor.YELLOW), Blocks.WOOL.pick(DyeColor.WHITE));

        // Two beds along the north wall so players can sleep/set respawn on Night 1
        placeBed(level, cx - 2, baseY + 1, cz - 3, Direction.SOUTH, Blocks.BED.pick(DyeColor.ORANGE));
        placeBed(level, cx, baseY + 1, cz - 3, Direction.SOUTH, Blocks.BED.pick(DyeColor.RED));

        // Cozy hearth & kitchen along West back wall
        setBlock(level, cx - 2, baseY + 1, cz, Blocks.SMOKER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        setBlock(level, cx - 2, baseY + 1, cz + 1, Blocks.CAMPFIRE.defaultBlockState());
        setBlock(level, cx - 2, baseY + 1, cz + 2, Blocks.BOOKSHELF.defaultBlockState());
        setBlock(level, cx - 2, baseY + 2, cz + 2, Blocks.BOOKSHELF.defaultBlockState());
        setBlock(level, cx - 1, baseY + 1, cz + 3, Blocks.LECTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));

        // Cozy bakery barrel
        BlockPos barrelPos = new BlockPos(cx + 1, baseY + 1, cz + 3);
        setBlock(level, barrelPos.getX(), barrelPos.getY(), barrelPos.getZ(),
                Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        if (level.getBlockEntity(barrelPos) instanceof BarrelBlockEntity barrel) {
            barrel.setItem(0, new ItemStack(Items.APPLE, 8));
            barrel.setItem(1, new ItemStack(Items.PUMPKIN_PIE, 4));
            barrel.setItem(2, new ItemStack(Items.COOKIE, 12));
            barrel.setItem(3, new ItemStack(Items.COAL, 16));
            barrel.setChanged();
        }

        placeSign(
                level,
                new BlockPos(cx + 4, baseY + 1, cz + 2),
                12,
                "★ USUAL SPOT ★",
                "Twilight Inn",
                "Rest & Set Spawn",
                "Beds Inside!"
        );
    }

    /**
     * Builds a warm 7x9 Mediterranean/Twilight Town timber-framed shop shell with pitched brick roof & market awning.
     */
    private static void buildCozyShopShell(
            ServerLevel level,
            int cx,
            int baseY,
            int cz,
            Direction frontFacing,
            Block awningA,
            Block awningB
    ) {
        int halfX = 3;
        int halfZ = 4;

        // Warm oak plank floor
        for (int dx = -halfX; dx <= halfX; dx++) {
            for (int dz = -halfZ; dz <= halfZ; dz++) {
                setBlock(level, cx + dx, baseY, cz + dz, Blocks.OAK_PLANKS.defaultBlockState());
            }
        }

        // Walls (y = 1..4)
        for (int y = 1; y <= 4; y++) {
            for (int dx = -halfX; dx <= halfX; dx++) {
                for (int dz = -halfZ; dz <= halfZ; dz++) {
                    boolean wall = Math.abs(dx) == halfX || Math.abs(dz) == halfZ;
                    boolean corner = Math.abs(dx) == halfX && Math.abs(dz) == halfZ;
                    if (!wall) {
                        continue;
                    }
                    // Wide open double doorway facing the plaza (y = 1..3, dz in [-1..0])
                    boolean isFront = (frontFacing == Direction.WEST && dx == -halfX)
                            || (frontFacing == Direction.EAST && dx == halfX);
                    if (isFront && (dz == -1 || dz == 0) && y <= 3) {
                        continue;
                    }
                    // Windows at y = 2..3
                    if ((y == 2 || y == 3)
                            && ((isFront && Math.abs(dz) == 2)
                                    || (!isFront && Math.abs(dz) == halfZ && Math.abs(dx) <= 1))) {
                        setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.GLASS_PANE.defaultBlockState());
                        continue;
                    }
                    BlockState mat;
                    if (corner) {
                        mat = Blocks.STRIPPED_OAK_LOG.defaultBlockState();
                    } else if (y == 1) {
                        mat = Blocks.BRICKS.defaultBlockState();
                    } else if (y == 4) {
                        mat = Blocks.OAK_PLANKS.defaultBlockState();
                    } else {
                        mat = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
                    }
                    setBlock(level, cx + dx, baseY + y, cz + dz, mat);
                }
            }
        }

        // Ceiling & warm pitched terracotta/brick roof (y = 5..8)
        for (int step = 0; step <= 3; step++) {
            int rx = halfX + 1 - step;
            int y = baseY + 5 + step;
            for (int dz = -halfZ - 1; dz <= halfZ + 1; dz++) {
                if (rx > 0) {
                    setBlock(level, cx - rx, y, cz + dz,
                            Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST).setValue(StairBlock.HALF, Half.BOTTOM));
                    setBlock(level, cx + rx, y, cz + dz,
                            Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST).setValue(StairBlock.HALF, Half.BOTTOM));
                } else {
                    setBlock(level, cx, y, cz + dz, Blocks.TERRACOTTA.defaultBlockState());
                }
                // Fill gable ends
                if (Math.abs(dz) == halfZ) {
                    for (int fx = -(rx - 1); fx <= rx - 1; fx++) {
                        setBlock(level, cx + fx, y, cz + dz, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                    }
                }
            }
        }

        // Striped market awning facing the plaza
        int awningX = frontFacing == Direction.WEST ? cx - halfX - 1 : cx + halfX + 1;
        for (int dz = -2; dz <= 2; dz++) {
            Block wool = (dz & 1) == 0 ? awningA : awningB;
            setBlock(level, awningX, baseY + 4, cz + dz, wool.defaultBlockState());
        }
        // Hanging lanterns inside & outside doorway
        setBlock(level, cx, baseY + 4, cz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        setBlock(level, awningX, baseY + 3, cz - 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        setBlock(level, awningX, baseY + 3, cz + 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /**
     * Twilight Market Trading Hall (South-East quadrant, 15x13 covered Kingdom Hearts–themed market arcade):
     * - Warm brick & smooth sandstone facade, stripped oak columns, pitched brick/terracotta roof with stained-glass skylight
     * - West double-arch entrance with striped orange/gold/white wool market awning & Village Bell
     * - 8 mob-proof enclosed villager stalls (4 North + 4 South) with workstations, top trapdoors & striped canopies
     * - 2 persistent starter villagers already ready to trade + 6 open stalls for Easy Villagers
     * - Central Emerald Pedestal marked for a Trading Post + East-end trade treasury barrel & chests
     */
    private static void buildTwilightMarketTradingHall(ServerLevel level, int cx, int baseY, int cz) {
        int halfX = 7;
        int halfZ = 6;

        // 1. Warm tiled arcade floor (smooth sandstone promenade + brick stall trim + oak plank cubicles)
        for (int dx = -halfX; dx <= halfX; dx++) {
            for (int dz = -halfZ; dz <= halfZ; dz++) {
                BlockState floor;
                if (Math.abs(dz) >= 4) {
                    floor = Blocks.OAK_PLANKS.defaultBlockState();
                } else if (Math.abs(dz) <= 1 && Math.abs(dx) <= 5) {
                    floor = ((dx + dz) & 1) == 0
                            ? Blocks.SMOOTH_SANDSTONE.defaultBlockState()
                            : Blocks.SANDSTONE.defaultBlockState();
                } else {
                    floor = Blocks.STONE_BRICKS.defaultBlockState();
                }
                setBlock(level, cx + dx, baseY, cz + dz, floor);
            }
        }

        // 2. Exterior walls (y = 1..5) with wide arched West entrance facing the main South Avenue
        for (int y = 1; y <= 5; y++) {
            for (int dx = -halfX; dx <= halfX; dx++) {
                for (int dz = -halfZ; dz <= halfZ; dz++) {
                    boolean wall = Math.abs(dx) == halfX || Math.abs(dz) == halfZ;
                    boolean corner = Math.abs(dx) == halfX && Math.abs(dz) == halfZ;
                    if (!wall) {
                        continue;
                    }
                    // Wide arched West entrance (dx == -halfX, dz in [-1..1], y in [1..3])
                    if (dx == -halfX && Math.abs(dz) <= 1 && y <= 3) {
                        continue;
                    }
                    // Stained-glass sunset rose window on the East apse wall (dx == +halfX, dz in [-1..1], y in [2..4])
                    if (dx == halfX && Math.abs(dz) <= 1 && y >= 2 && y <= 4) {
                        setBlock(level, cx + dx, baseY + y, cz + dz,
                                Blocks.STAINED_GLASS_PANE.pick(y == 3 ? DyeColor.YELLOW : DyeColor.ORANGE).defaultBlockState());
                        continue;
                    }
                    // Upper clerestory windows along North & South exterior walls (y == 4)
                    if (Math.abs(dz) == halfZ && y == 4 && Math.abs(dx) <= 5 && (dx % 2 == 0)) {
                        setBlock(level, cx + dx, baseY + y, cz + dz,
                                Blocks.STAINED_GLASS_PANE.pick(DyeColor.ORANGE).defaultBlockState());
                        continue;
                    }
                    BlockState mat;
                    if (corner || (Math.abs(dz) == halfZ && (dx == -3 || dx == 1 || dx == 4))) {
                        mat = Blocks.STRIPPED_OAK_LOG.defaultBlockState();
                    } else if (y == 1) {
                        mat = Blocks.BRICKS.defaultBlockState();
                    } else if (y == 5) {
                        mat = Blocks.TERRACOTTA.defaultBlockState();
                    } else {
                        mat = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
                    }
                    setBlock(level, cx + dx, baseY + y, cz + dz, mat);
                }
            }
        }

        // 3. Pitched brick-stair & orange-terracotta arcade roof with glowing skylight ridge (y = 6..10)
        for (int step = 0; step <= 4; step++) {
            int rz = halfZ + 1 - step;
            int y = baseY + 6 + step;
            for (int dx = -halfX - 1; dx <= halfX + 1; dx++) {
                if (rz > 2) {
                    setBlock(level, cx + dx, y, cz - rz,
                            Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH).setValue(StairBlock.HALF, Half.BOTTOM));
                    setBlock(level, cx + dx, y, cz + rz,
                            Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH).setValue(StairBlock.HALF, Half.BOTTOM));
                } else if (rz == 2) {
                    setBlock(level, cx + dx, y, cz - 2, Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE).defaultBlockState());
                    setBlock(level, cx + dx, y, cz + 2, Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE).defaultBlockState());
                    // Flat skylight cap spanning dz in [-1..1] at top ridge
                    for (int dz = -1; dz <= 1; dz++) {
                        boolean isRib = (dx == -halfX || dx == halfX || dx == -2 || dx == 2);
                        BlockState top = isRib
                                ? Blocks.STRIPPED_OAK_LOG.defaultBlockState()
                                : (dz == 0
                                        ? Blocks.STAINED_GLASS.pick(DyeColor.ORANGE).defaultBlockState()
                                        : Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE).defaultBlockState());
                        setBlock(level, cx + dx, y, cz + dz, top);
                    }
                }
                // Fill West & East gable ends cleanly
                if (Math.abs(dx) == halfX && rz > 2) {
                    for (int fz = -(rz - 1); fz <= rz - 1; fz++) {
                        setBlock(level, cx + dx, y, cz + fz, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                    }
                }
            }
        }

        // 4. West Entrance Striped Market Awning, Lanterns & Village Bell
        int awningX = cx - halfX - 1;
        for (int dz = -2; dz <= 2; dz++) {
            DyeColor col = (dz & 1) == 0 ? DyeColor.ORANGE : DyeColor.WHITE;
            setBlock(level, awningX, baseY + 4, cz + dz, Blocks.WOOL.pick(col).defaultBlockState());
        }
        setBlock(level, awningX, baseY + 3, cz - 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        setBlock(level, awningX, baseY + 3, cz + 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        setBlock(level, cx - halfX + 1, baseY + 4, cz, Blocks.BELL.defaultBlockState());

        // 5. Eight Mob-Proof Enclosed Villager Stalls (4 North + 4 South)
        int[] stallOffsetsX = {-4, -2, 0, 2};
        BlockState[] northStations = {
                Blocks.LECTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH),
                Blocks.LECTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH),
                Blocks.FLETCHING_TABLE.defaultBlockState(),
                Blocks.CARTOGRAPHY_TABLE.defaultBlockState()
        };
        BlockState[] southStations = {
                Blocks.BLAST_FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH),
                Blocks.SMITHING_TABLE.defaultBlockState(),
                Blocks.STONECUTTER.defaultBlockState(),
                Blocks.BREWING_STAND.defaultBlockState()
        };

        // Dividers between stalls (x = -5, -3, -1, +1, +3) on both North (dz = -5..-4) and South (dz = +4..+5)
        for (int divX : new int[]{-5, -3, -1, 1, 3}) {
            for (int y = 1; y <= 3; y++) {
                BlockState divBlock = (y == 1) ? Blocks.BRICKS.defaultBlockState()
                        : (divX == -5 || divX == 3 ? Blocks.STRIPPED_OAK_LOG.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                setBlock(level, cx + divX, baseY + y, cz - 5, divBlock);
                setBlock(level, cx + divX, baseY + y, cz - 4, divBlock);
                setBlock(level, cx + divX, baseY + y, cz + 4, divBlock);
                setBlock(level, cx + divX, baseY + y, cz + 5, divBlock);
            }
            // Overhead oak beam across stalls for warm market arcade framing
            setBlock(level, cx + divX, baseY + 4, cz - 5, Blocks.OAK_PLANKS.defaultBlockState());
            setBlock(level, cx + divX, baseY + 4, cz - 4, Blocks.OAK_PLANKS.defaultBlockState());
            setBlock(level, cx + divX, baseY + 4, cz + 4, Blocks.OAK_PLANKS.defaultBlockState());
            setBlock(level, cx + divX, baseY + 4, cz + 5, Blocks.OAK_PLANKS.defaultBlockState());
        }

        // Populate each of the 8 stalls with workstation, top trapdoor lock, striped wool canopy & solid ceiling
        for (int i = 0; i < 4; i++) {
            int sx = cx + stallOffsetsX[i];
            DyeColor nCanopy = (i % 2 == 0) ? DyeColor.ORANGE : DyeColor.WHITE;
            DyeColor sCanopy = (i % 2 == 0) ? DyeColor.YELLOW : DyeColor.WHITE;

            // North stall cubicle at (sx, baseY+1..2, cz-5), workstation at cz-4
            setBlock(level, sx, baseY + 1, cz - 5, Blocks.AIR.defaultBlockState());
            setBlock(level, sx, baseY + 2, cz - 5, Blocks.AIR.defaultBlockState());
            setBlock(level, sx, baseY + 3, cz - 5, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            setBlock(level, sx, baseY + 4, cz - 5, Blocks.OAK_PLANKS.defaultBlockState());
            setBlock(level, sx, baseY + 1, cz - 4, northStations[i]);
            setBlock(level, sx, baseY + 2, cz - 4, Blocks.OAK_TRAPDOOR.defaultBlockState()
                    .setValue(TrapDoorBlock.FACING, Direction.SOUTH)
                    .setValue(TrapDoorBlock.HALF, Half.TOP)
                    .setValue(TrapDoorBlock.OPEN, false));
            setBlock(level, sx, baseY + 3, cz - 4, Blocks.WOOL.pick(nCanopy).defaultBlockState());
            setBlock(level, sx, baseY + 4, cz - 4, Blocks.OAK_PLANKS.defaultBlockState());

            // South stall cubicle at (sx, baseY+1..2, cz+5), workstation at cz+4
            setBlock(level, sx, baseY + 1, cz + 5, Blocks.AIR.defaultBlockState());
            setBlock(level, sx, baseY + 2, cz + 5, Blocks.AIR.defaultBlockState());
            setBlock(level, sx, baseY + 3, cz + 5, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            setBlock(level, sx, baseY + 4, cz + 5, Blocks.OAK_PLANKS.defaultBlockState());
            setBlock(level, sx, baseY + 1, cz + 4, southStations[i]);
            setBlock(level, sx, baseY + 2, cz + 4, Blocks.OAK_TRAPDOOR.defaultBlockState()
                    .setValue(TrapDoorBlock.FACING, Direction.NORTH)
                    .setValue(TrapDoorBlock.HALF, Half.TOP)
                    .setValue(TrapDoorBlock.OPEN, false));
            setBlock(level, sx, baseY + 3, cz + 4, Blocks.WOOL.pick(sCanopy).defaultBlockState());
            setBlock(level, sx, baseY + 4, cz + 4, Blocks.OAK_PLANKS.defaultBlockState());
        }

        // Spawn 2 persistent starter villagers in the first North & South stalls (6 stalls open for Easy Villagers!)
        spawnStallVillager(level, cx + stallOffsetsX[0] + 0.5D, baseY + 1.0D, cz - 5 + 0.5D, 0.0F);
        spawnStallVillager(level, cx + stallOffsetsX[0] + 0.5D, baseY + 1.0D, cz + 5 + 0.5D, 180.0F);

        // 6. Central Emerald Pedestal (ready for a Trading Post block!) + Hanging Lanterns
        setBlock(level, cx - 1, baseY, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        setBlock(level, cx - 1, baseY + 1, cz, Blocks.EMERALD_BLOCK.defaultBlockState());
        placeSign(
                level,
                new BlockPos(cx - 2, baseY + 1, cz),
                4,
                "★ TRADING POST ★",
                "Place Trading Post",
                "on Emerald Block",
                "to trade all 8!"
        );
        setBlock(level, cx - 3, baseY + 5, cz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        setBlock(level, cx + 1, baseY + 5, cz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        setBlock(level, cx + 4, baseY + 5, cz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // 7. East-End Trade Treasury (2 Chests + Emerald Starter Supply Barrel)
        setBlock(level, cx + 6, baseY + 1, cz - 2, Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        setBlock(level, cx + 6, baseY + 1, cz + 2, Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        BlockPos tradeBarrelPos = new BlockPos(cx + 6, baseY + 1, cz);
        setBlock(level, tradeBarrelPos.getX(), tradeBarrelPos.getY(), tradeBarrelPos.getZ(),
                Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.WEST));
        if (level.getBlockEntity(tradeBarrelPos) instanceof BarrelBlockEntity barrel) {
            barrel.setItem(0, new ItemStack(Items.EMERALD, 8));
            barrel.setItem(1, new ItemStack(Items.PAPER, 16));
            barrel.setItem(2, new ItemStack(Items.BOOK, 3));
            barrel.setItem(3, new ItemStack(Items.NAME_TAG, 1));
            barrel.setItem(4, new ItemStack(Items.GOLD_INGOT, 4));
            barrel.setChanged();
        }

        // Entrance Sign facing the South Avenue
        placeSign(
                level,
                new BlockPos(cx - halfX - 1, baseY + 1, cz - 3),
                4,
                "★ TWILIGHT MARKET ★",
                "8-Stall Trading Hall",
                "2 Traders + 6 Open",
                "Emerald Pedestal!"
        );
    }

    private static void spawnStallVillager(ServerLevel level, double x, double y, double z, float yaw) {
        var villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.STRUCTURE);
        if (villager != null) {
            villager.snapTo(x, y, z, yaw, 0.0F);
            villager.setPersistenceRequired();
            level.addFreshEntity(villager);
        }
    }

    /**
     * Yen Sid's Arcane Enchanting Pavilion (South-West Plaza, 7x7 open-arch Twilight gazebo):
     * - Centerpiece Max-Level (Lvl 30) Enchanting Table surrounded by 28 Bookshelves (2 layers of 14)
     *   with a strictly clear 3x3 air gap so every bookshelf links in Vanilla & Enchanting Infuser!
     * - Flush floor Froglights & Amethyst rune inlay, purple stained-glass walls, stepped brick/amethyst spire
     * - Arcane Supply Barrel (Lapis, Books, XP Bottles & Amethyst), Anvil, Grindstone & Lectern built in!
     */
    private static void buildEnchantingPavilion(ServerLevel level, int cx, int baseY, int cz) {
        int half = 3;

        // 1. Mystical Rune Floor (flush lighting so nothing ever blocks the 3x3 enchanting air gap!)
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                BlockState floor;
                if (dx == 0 && dz == 0) {
                    floor = Blocks.GOLD_BLOCK.defaultBlockState();
                } else if (Math.abs(dx) == 1 && Math.abs(dz) == 1) {
                    floor = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
                } else if (Math.abs(dx) + Math.abs(dz) == 1) {
                    floor = Blocks.AMETHYST_BLOCK.defaultBlockState();
                } else if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) {
                    floor = Blocks.DARK_OAK_PLANKS.defaultBlockState();
                } else {
                    floor = ((dx + dz) & 1) == 0
                            ? Blocks.SMOOTH_SANDSTONE.defaultBlockState()
                            : Blocks.BRICKS.defaultBlockState();
                }
                setBlock(level, cx + dx, baseY, cz + dz, floor);
            }
        }

        // 2. Center Max-Level Enchanting Table & Strictly Clear 3x3 Air Ring (y = 1..2)
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setBlock(level, cx + dx, baseY + 1, cz + dz, Blocks.AIR.defaultBlockState());
                setBlock(level, cx + dx, baseY + 2, cz + dz, Blocks.AIR.defaultBlockState());
            }
        }
        setBlock(level, cx, baseY + 1, cz, Blocks.ENCHANTING_TABLE.defaultBlockState());

        // 3. Two-Tier 28-Bookshelf Ring (|dx|==2 || |dz|==2), open at East (+2,0) & North (0,-2) doorways
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean onRing = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                if (!onRing) {
                    continue;
                }
                boolean doorway = (dx == 2 && dz == 0) || (dx == 0 && dz == -2);
                if (doorway) {
                    setBlock(level, cx + dx, baseY + 1, cz + dz, Blocks.AIR.defaultBlockState());
                    setBlock(level, cx + dx, baseY + 2, cz + dz, Blocks.AIR.defaultBlockState());
                } else {
                    setBlock(level, cx + dx, baseY + 1, cz + dz, Blocks.BOOKSHELF.defaultBlockState());
                    setBlock(level, cx + dx, baseY + 2, cz + dz, Blocks.BOOKSHELF.defaultBlockState());
                }
            }
        }

        // 4. Open-Arch Pavilion Frame (y = 1..4) with South & West Stained Glass + East & North Archways
        for (int y = 1; y <= 4; y++) {
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    boolean edge = Math.abs(dx) == half || Math.abs(dz) == half;
                    boolean corner = Math.abs(dx) == half && Math.abs(dz) == half;
                    if (!edge) {
                        continue;
                    }
                    if (corner) {
                        setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
                        continue;
                    }
                    if (y == 4) {
                        boolean centerKeystone = (dx == 0 || dz == 0);
                        setBlock(level, cx + dx, baseY + y, cz + dz,
                                centerKeystone ? Blocks.CHISELED_SANDSTONE.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState());
                        continue;
                    }
                    // Open East (dx == +3) and North (dz == -3) archways + utility station cutouts
                    if (dx == half || dz == -half) {
                        continue;
                    }
                    // South (dz == +3) and West (dx == -3) warm brick & purple stained-glass walls
                    int u = (dz == half) ? dx : dz;
                    if (y == 1) {
                        setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.BRICKS.defaultBlockState());
                    } else if (Math.abs(u) <= 1) {
                        setBlock(level, cx + dx, baseY + y, cz + dz,
                                Blocks.STAINED_GLASS_PANE.pick(DyeColor.PURPLE).defaultBlockState());
                    } else {
                        setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                    }
                }
            }
        }

        // 5. Built-In Enchanting Utilities flanking the East & North arches (outside the bookshelf ring!)
        BlockPos lapisBarrelPos = new BlockPos(cx + half, baseY + 1, cz - 2);
        setBlock(level, lapisBarrelPos.getX(), lapisBarrelPos.getY(), lapisBarrelPos.getZ(),
                Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.EAST));
        if (level.getBlockEntity(lapisBarrelPos) instanceof BarrelBlockEntity barrel) {
            barrel.setItem(0, new ItemStack(Items.LAPIS_LAZULI, 32));
            barrel.setItem(1, new ItemStack(Items.BOOK, 6));
            barrel.setItem(2, new ItemStack(Items.EXPERIENCE_BOTTLE, 12));
            barrel.setItem(3, new ItemStack(Items.AMETHYST_SHARD, 4));
            barrel.setChanged();
        }
        setBlock(level, cx + half, baseY + 1, cz + 2, Blocks.ANVIL.defaultBlockState());
        setBlock(level, cx - 2, baseY + 1, cz - half, Blocks.GRINDSTONE.defaultBlockState());
        setBlock(level, cx + 2, baseY + 1, cz - half,
                Blocks.LECTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));

        // 6. Stepped Brick, Purple Terracotta & Amethyst Gazebo Roof (y = 5..10)
        // Eaves at y = 5 (r = 4 stairs + r = 3 soffit)
        for (int i = -4; i <= 4; i++) {
            setBlock(level, cx + i, baseY + 5, cz - 4,
                    Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH).setValue(StairBlock.HALF, Half.BOTTOM));
            setBlock(level, cx + i, baseY + 5, cz + 4,
                    Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH).setValue(StairBlock.HALF, Half.BOTTOM));
            setBlock(level, cx - 4, baseY + 5, cz + i,
                    Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST).setValue(StairBlock.HALF, Half.BOTTOM));
            setBlock(level, cx + 4, baseY + 5, cz + i,
                    Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST).setValue(StairBlock.HALF, Half.BOTTOM));
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) == 3 || Math.abs(dz) == 3) {
                    setBlock(level, cx + dx, baseY + 5, cz + dz, Blocks.OAK_PLANKS.defaultBlockState());
                }
            }
        }
        // Tier y = 6 (r = 3)
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) == 3 || Math.abs(dz) == 3) {
                    BlockState mat = ((dx + dz) & 1) == 0
                            ? Blocks.DYED_TERRACOTTA.pick(DyeColor.PURPLE).defaultBlockState()
                            : Blocks.BRICKS.defaultBlockState();
                    setBlock(level, cx + dx, baseY + 6, cz + dz, mat);
                }
            }
        }
        // Tier y = 7 (r = 2)
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
                    boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                    setBlock(level, cx + dx, baseY + 7, cz + dz,
                            corner ? Blocks.AMETHYST_BLOCK.defaultBlockState()
                                    : Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE).defaultBlockState());
                }
            }
        }
        // Skylight Cap y = 8 (r = 1) + Amethyst & Gold Finial (y = 9..10)
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setBlock(level, cx + dx, baseY + 8, cz + dz,
                        (dx == 0 && dz == 0)
                                ? Blocks.GOLD_BLOCK.defaultBlockState()
                                : Blocks.STAINED_GLASS.pick(DyeColor.PURPLE).defaultBlockState());
            }
        }
        setBlock(level, cx, baseY + 9, cz, Blocks.AMETHYST_BLOCK.defaultBlockState());
        setBlock(level, cx, baseY + 10, cz, Blocks.LIGHTNING_ROD.waxed().unaffected().defaultBlockState());

        // Warm hanging lanterns under East & North eaves
        BlockState hangingLantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        setBlock(level, cx + 4, baseY + 4, cz - 2, hangingLantern);
        setBlock(level, cx + 4, baseY + 4, cz + 2, hangingLantern);
        setBlock(level, cx - 2, baseY + 4, cz - 4, hangingLantern);
        setBlock(level, cx + 2, baseY + 4, cz - 4, hangingLantern);

        // Entrance Sign facing the South Avenue
        placeSign(
                level,
                new BlockPos(cx + 4, baseY + 1, cz - 1),
                12,
                "★ ARCANE STUDY ★",
                "Max Lvl 30 Table",
                "28 Bookshelves",
                "Lapis Barrel Here!"
        );
    }

    /**
     * Iconic Kingdom Hearts "The Sandlot" Struggle Courtyard & Blossom Park (South-West quadrant).
     */
    private static void buildSandlotCourtyard(ServerLevel level, int cx, int baseY, int cz) {
        // Raised 7x7 warm oak-and-brick Struggle Sparring Ring
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean rim = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                BlockState floor = rim
                        ? Blocks.BRICKS.defaultBlockState()
                        : (((dx + dz) & 1) == 0 ? Blocks.OAK_PLANKS.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                setBlock(level, cx + dx, baseY + 1, cz + dz, floor);
                if (corner) {
                    setBlock(level, cx + dx, baseY + 2, cz + dz, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
                    setBlock(level, cx + dx, baseY + 3, cz + dz, Blocks.OAK_FENCE.defaultBlockState());
                    setBlock(level, cx + dx, baseY + 4, cz + dz, Blocks.LANTERN.defaultBlockState());
                }
            }
        }
        // Center gold emblem in the ring + entry steps on North & East sides
        setBlock(level, cx, baseY + 1, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        setBlock(level, cx, baseY + 1, cz - 4, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        setBlock(level, cx + 4, baseY + 1, cz, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));

        // Wooden spectator benches along South & West edges
        for (int i = -2; i <= 2; i++) {
            setBlock(level, cx + i, baseY + 1, cz + 5, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
            setBlock(level, cx - 5, baseY + 1, cz + i, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
        }

        placeSign(
                level,
                new BlockPos(cx + 4, baseY + 1, cz - 3),
                12,
                "★ THE SANDLOT ★",
                "Struggle Arena",
                "Twilight Town",
                "Practice & Duel!"
        );
    }

    private static void buildStreetlampsAndGreenery(ServerLevel level, int ox, int oy, int oz) {
        // Warm streetlamps framing the central avenues (zero building overlap!)
        int[][] lampCoords = {{-6, -4}, {6, -4}, {-4, 14}, {-4, 19}, {-14, 4}};
        for (int[] lc : lampCoords) {
            int lx = ox + lc[0];
            int lz = oz + lc[1];
            setBlock(level, lx, oy + 1, lz, Blocks.STONE_BRICK_WALL.defaultBlockState());
            setBlock(level, lx, oy + 2, lz, Blocks.OAK_FENCE.defaultBlockState());
            setBlock(level, lx, oy + 3, lz, Blocks.OAK_FENCE.defaultBlockState());
            setBlock(level, lx, oy + 4, lz, Blocks.LANTERN.defaultBlockState());
        }

        // 4 warm sunset cherry-blossom accent trees framing the Clock Tower & Sandlot Park
        int[][] treeCoords = {{-8, -18}, {8, -18}, {-19, 6}, {-8, 18}};
        for (int[] tc : treeCoords) {
            int tx = ox + tc[0];
            int tz = oz + tc[1];
            setBlock(level, tx, oy, tz, Blocks.GRASS_BLOCK.defaultBlockState());
            setBlock(level, tx - 1, oy + 1, tz, Blocks.OAK_TRAPDOOR.defaultBlockState());
            setBlock(level, tx + 1, oy + 1, tz, Blocks.OAK_TRAPDOOR.defaultBlockState());
            for (int y = 1; y <= 3; y++) {
                setBlock(level, tx, oy + y, tz, Blocks.CHERRY_LOG.defaultBlockState());
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    setBlock(level, tx + dx, oy + 4, tz + dz, Blocks.CHERRY_LEAVES.defaultBlockState());
                    if (Math.abs(dx) + Math.abs(dz) <= 1) {
                        setBlock(level, tx + dx, oy + 5, tz + dz, Blocks.CHERRY_LEAVES.defaultBlockState());
                    }
                }
            }
        }
    }

    private static void buildOuterAccessStairs(ServerLevel level, int ox, int oy, int oz) {
        // Stepped stone paths extending outward 6 blocks from South, East & West gateways to meet natural terrain
        for (int step = 1; step <= 6; step++) {
            // South gateway ramp
            int sz = oz + RADIUS + step;
            for (int dx = -1; dx <= 1; dx++) {
                int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ox + dx, sz) - 1;
                int targetY = Math.max(groundY, oy - step);
                if (targetY < oy) {
                    for (int y = targetY; y >= targetY - 4; y--) {
                        setBlock(level, ox + dx, y, sz, Blocks.COBBLESTONE.defaultBlockState());
                    }
                    setBlock(level, ox + dx, targetY + 1, sz, Blocks.AIR.defaultBlockState());
                    setBlock(level, ox + dx, targetY + 2, sz, Blocks.AIR.defaultBlockState());
                }
            }
            // East & West ramps
            for (int dir : new int[]{-1, 1}) {
                int sx = ox + dir * (RADIUS + step);
                for (int dz = -1; dz <= 1; dz++) {
                    int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, oz + dz) - 1;
                    int targetY = Math.max(groundY, oy - step);
                    if (targetY < oy) {
                        for (int y = targetY; y >= targetY - 4; y--) {
                            setBlock(level, sx, y, oz + dz, Blocks.COBBLESTONE.defaultBlockState());
                        }
                        setBlock(level, sx, targetY + 1, oz + dz, Blocks.AIR.defaultBlockState());
                        setBlock(level, sx, targetY + 2, oz + dz, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
    }

    private static void placeBed(ServerLevel level, int x, int y, int z, Direction facing, Block bedBlock) {
        BlockPos footPos = new BlockPos(x, y, z);
        BlockPos headPos = footPos.relative(facing);
        setBlock(level, footPos.getX(), footPos.getY(), footPos.getZ(),
                bedBlock.defaultBlockState().setValue(BedBlock.FACING, facing).setValue(BedBlock.PART, BedPart.FOOT));
        setBlock(level, headPos.getX(), headPos.getY(), headPos.getZ(),
                bedBlock.defaultBlockState().setValue(BedBlock.FACING, facing).setValue(BedBlock.PART, BedPart.HEAD));
    }

    private static void placeSign(
            ServerLevel level,
            BlockPos pos,
            int rotation,
            String line1,
            String line2,
            String line3,
            String line4
    ) {
        setBlock(level, pos.getX(), pos.getY(), pos.getZ(),
                Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rotation));
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            List<Component> lines = List.of(
                    Component.literal(line1),
                    Component.literal(line2),
                    Component.literal(line3),
                    Component.literal(line4)
            );
            SignText text = new SignText(lines, lines, DyeColor.BLACK, true);
            sign.setText(text, SignTextSlot.FRONT);
            sign.setChanged();
        }
    }

    private static void setBlock(ServerLevel level, int x, int y, int z, BlockState state) {
        level.setBlock(new BlockPos(x, y, z), state, Block.UPDATE_CLIENTS);
    }
}
