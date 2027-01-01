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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BeetrootBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Generates an expanded 69x69 Kingdom Hearts–inspired "Twilight Town" starting city
 * at a guaranteed non-arctic, snow-free Overworld spawn location:
 * - Grand Station Heights Clock Tower (North, 11x11, 38 blocks tall) with 5x5 glowing clock faces,
 *   spiral staircase, wide sunset overlook balcony & Welcome Perch Chest
 * - Expanded Moogle Synthesis & Smithy Guildhouse (North-East) with double Day-1 workstations & supply barrels
 * - Expanded "The Usual Spot" Twilight Inn & Bakery (North-West) with 6 multiplayer beds, hearth & pantry
 * - Grand Twilight Market Trading Hall (South-East, 23x15): 12 FULL villager stalls (6 North + 6 South),
 *   ALL 12 pre-populated with persistent villagers & distinct workstations, Village Bell, Emerald Pedestal & treasury
 * - Yen Sid's Arcane Enchanting Pavilion (South-West Plaza): Max Level 30 Enchanting Table + 28 Bookshelves
 * - Grand "The Sandlot" Struggle Arena (South-West, 11x11 ring) + bleachers + Sunset Koi Garden
 * - Town Communal Storage Warehouse (NW-North), Starter Irrigated Crop Garden (NE-North),
 *   Covered Sunset Tram Stop & Waystone Plaza (NE-East), Blossom Rest Park (NW-West),
 *   South Courtyard Stables/Paddock (SE-South), Grand Central Fountain, 4 Corner Watchtowers & 3 Arched Gateways!
 */
public final class TwilightTownGenerator {
    public static final int RADIUS = 34;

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
                    int distPenalty = ring * 2;
                    int total = score - distPenalty;
                    if (total > bestScore) {
                        bestScore = total;
                        bestX = x;
                        bestZ = z;
                    }
                    if (score >= 95) {
                        return resolveSiteElevation(level, x, z);
                    }
                }
            }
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
        // Sample 4 points 40 blocks out so the expanded 69x69 city sits cleanly on temperate land
        int[][] offsets = {{40, 0}, {-40, 0}, {0, 40}, {0, -40}};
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
        return (temp >= 0.5F && temp <= 1.0F) ? 55 : 25;
    }

    private static BlockPos resolveSiteElevation(ServerLevel level, int cx, int cz) {
        int[] samples = new int[25];
        int idx = 0;
        for (int dx = -24; dx <= 24; dx += 12) {
            for (int dz = -24; dz <= 24; dz += 12) {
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
     * Constructs the expanded 69x69 Twilight Town centered at origin (cx, baseY, cz) and returns the plaza spawn pos.
     */
    public static BlockPos buildTwilightTown(ServerLevel level, BlockPos origin) {
        int ox = origin.getX();
        int oy = origin.getY();
        int oz = origin.getZ();

        // 1. Clear airspace & lay solid terraced stone foundation + paved plaza floor
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                boolean rim = Math.abs(dx) == RADIUS || Math.abs(dz) == RADIUS;

                // Clear trees, hills, snow layers, and overhangs up to y + 44 (fits 38-tall Clock Tower cleanly)
                for (int dy = 1; dy <= 44; dy++) {
                    setBlock(level, ox + dx, oy + dy, oz + dz, Blocks.AIR.defaultBlockState());
                }

                // Foundation skirt downward so town sits cleanly like a Mediterranean stone terrace
                for (int dy = -1; dy >= -22; dy--) {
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

                setBlock(level, ox + dx, oy, oz + dz, pickPlazaFloor(dx, dz));
            }
        }

        // 2. Perimeter stone-brick courtyard wall, 4 corner watchtowers & 3 grand arched gateways
        buildPerimeterWallsAndGateways(level, ox, oy, oz);
        buildCornerWatchtowers(level, ox, oy, oz);

        // 3. Grand Central Plaza Fountain & Welcome Signpost
        buildCentralFountain(level, ox, oy, oz);
        placeSign(
                level,
                new BlockPos(ox + 3, oy + 1, oz + 7),
                0,
                "✦ TWILIGHT TOWN ✦",
                "Clock Tower -> N",
                "Market(12)->SE",
                "Ench & Arena->SW"
        );

        // 4. Grand Station Heights Clock Tower (North: dx [-5..5], dz [-29..-19], 38 blocks tall!)
        buildClockTower(level, ox, oy, oz - 24);

        // 5. North-East District: Expanded Moogle Smithy Guildhouse + Starter Crop Garden + Tram/Waystone Stop
        buildMoogleSmithy(level, ox + 17, oy, oz - 13);
        buildStarterCropGarden(level, ox + 23, oy, oz - 26);
        buildTramWaystonePlaza(level, ox + 28, oy, oz - 12);

        // 6. North-West District: Expanded "The Usual Spot" 6-Bed Inn + Town Storage Warehouse + Blossom Park
        buildUsualSpotInn(level, ox - 17, oy, oz - 13);
        buildTownWarehouse(level, ox - 23, oy, oz - 26);
        buildBlossomRestPark(level, ox - 28, oy, oz - 12);

        // 7. South-East District: Grand 12-Stall Twilight Market Trading Hall (ALL 12 FULL!) + Courtyard Stables
        buildTwilightMarketTradingHall(level, ox + 17, oy, oz + 16);
        buildCourtyardStables(level, ox + 18, oy, oz + 28);

        // 8. South-West District: Yen Sid's Arcane Enchanting Pavilion + Grand 11x11 Sandlot Arena + Sunset Koi Garden
        buildEnchantingPavilion(level, ox - 11, oy, oz + 10);
        buildSandlotCourtyard(level, ox - 23, oy, oz + 23);
        buildSunsetKoiGarden(level, ox - 10, oy, oz + 24);

        // 9. Streetlamps, Cherry Blossom Planters & Outer Access Stair Ramps
        buildStreetlampsAndGreenery(level, ox, oy, oz);
        buildOuterAccessStairs(level, ox, oy, oz);

        return new BlockPos(ox, oy + 1, oz + 7);
    }

    private static BlockState pickPlazaFloor(int dx, int dz) {
        int adx = Math.abs(dx);
        int adz = Math.abs(dz);
        // Wide 5-block cardinal avenues in warm smooth sandstone bordered by brick curbs
        if (adx <= 2 || adz <= 2) {
            return ((dx + dz) & 1) == 0
                    ? Blocks.SMOOTH_SANDSTONE.defaultBlockState()
                    : Blocks.SANDSTONE.defaultBlockState();
        }
        if (adx == 3 || adz == 3) {
            return Blocks.BRICKS.defaultBlockState();
        }
        // Grand Central Octagonal Plaza around the fountain
        if (adx <= 9 && adz <= 9 && adx + adz <= 12) {
            return ((dx + dz) & 1) == 0
                    ? Blocks.SMOOTH_SANDSTONE.defaultBlockState()
                    : Blocks.STONE_BRICKS.defaultBlockState();
        }
        // Perimeter border & warm stone-brick boulevard tiling
        if (adx == RADIUS || adz == RADIUS || adx == RADIUS - 1 || adz == RADIUS - 1) {
            return Blocks.STONE_BRICKS.defaultBlockState();
        }
        return ((dx * 3 + dz * 5) & 3) == 0
                ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                : Blocks.STONE_BRICKS.defaultBlockState();
    }

    private static void buildPerimeterWallsAndGateways(ServerLevel level, int ox, int oy, int oz) {
        for (int i = -RADIUS; i <= RADIUS; i++) {
            // South wall (z = +RADIUS), wide 5-block gateway for i in [-2..2]
            if (Math.abs(i) > 2) {
                setBlock(level, ox + i, oy + 1, oz + RADIUS, Blocks.STONE_BRICK_WALL.defaultBlockState());
                if (Math.abs(i) % 6 == 0) {
                    setBlock(level, ox + i, oy + 1, oz + RADIUS, Blocks.STONE_BRICKS.defaultBlockState());
                    setBlock(level, ox + i, oy + 2, oz + RADIUS, Blocks.LANTERN.defaultBlockState());
                }
            }
            // North wall (z = -RADIUS), solid scenic wall behind Clock Tower
            setBlock(level, ox + i, oy + 1, oz - RADIUS, Blocks.STONE_BRICK_WALL.defaultBlockState());
            if (Math.abs(i) % 6 == 0) {
                setBlock(level, ox + i, oy + 1, oz - RADIUS, Blocks.STONE_BRICKS.defaultBlockState());
                setBlock(level, ox + i, oy + 2, oz - RADIUS, Blocks.LANTERN.defaultBlockState());
            }
            // East & West walls (x = +/-RADIUS), wide 5-block gateways for i in [-2..2]
            if (Math.abs(i) > 2) {
                setBlock(level, ox + RADIUS, oy + 1, oz + i, Blocks.STONE_BRICK_WALL.defaultBlockState());
                setBlock(level, ox - RADIUS, oy + 1, oz + i, Blocks.STONE_BRICK_WALL.defaultBlockState());
                if (Math.abs(i) % 6 == 0) {
                    setBlock(level, ox + RADIUS, oy + 1, oz + i, Blocks.STONE_BRICKS.defaultBlockState());
                    setBlock(level, ox + RADIUS, oy + 2, oz + i, Blocks.LANTERN.defaultBlockState());
                    setBlock(level, ox - RADIUS, oy + 1, oz + i, Blocks.STONE_BRICKS.defaultBlockState());
                    setBlock(level, ox - RADIUS, oy + 2, oz + i, Blocks.LANTERN.defaultBlockState());
                }
            }
        }

        // Grand South Archway Gateway (x in [-4..4], z = +RADIUS)
        for (int side : new int[]{-3, 3}) {
            for (int y = 1; y <= 6; y++) {
                setBlock(level, ox + side, oy + y, oz + RADIUS,
                        y == 6 ? Blocks.CHISELED_SANDSTONE.defaultBlockState() : Blocks.BRICKS.defaultBlockState());
            }
            setBlock(level, ox + side, oy + 7, oz + RADIUS, Blocks.LANTERN.defaultBlockState());
        }
        for (int x = -3; x <= 3; x++) {
            setBlock(level, ox + x, oy + 6, oz + RADIUS, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
            setBlock(level, ox + x, oy + 7, oz + RADIUS, Blocks.TERRACOTTA.defaultBlockState());
        }
        setBlock(level, ox, oy + 5, oz + RADIUS, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        setBlock(level, ox, oy + 8, oz + RADIUS, Blocks.GOLD_BLOCK.defaultBlockState());

        // Grand East & West Arched Gateways
        for (int side : new int[]{-RADIUS, RADIUS}) {
            for (int zSide : new int[]{-3, 3}) {
                for (int y = 1; y <= 5; y++) {
                    setBlock(level, ox + side, oy + y, oz + zSide, Blocks.BRICKS.defaultBlockState());
                }
                setBlock(level, ox + side, oy + 6, oz + zSide, Blocks.LANTERN.defaultBlockState());
            }
            for (int z = -3; z <= 3; z++) {
                setBlock(level, ox + side, oy + 5, oz + z, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
                setBlock(level, ox + side, oy + 6, oz + z, Blocks.TERRACOTTA.defaultBlockState());
            }
            setBlock(level, ox + side, oy + 4, oz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            setBlock(level, ox + side, oy + 7, oz, Blocks.GOLD_BLOCK.defaultBlockState());
        }
    }

    /**
     * Builds 4 warm Twilight Town brick & sandstone corner watchtowers at (+/-33, +/-33).
     */
    private static void buildCornerWatchtowers(ServerLevel level, int ox, int oy, int oz) {
        int c = RADIUS - 1; // 33 -> spans [32..34]
        int[][] corners = {{-c, -c}, {c, -c}, {-c, c}, {c, c}};
        for (int[] corner : corners) {
            int cx = ox + corner[0];
            int cz = oz + corner[1];
            for (int y = 1; y <= 6; y++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        boolean edge = Math.abs(dx) == 1 || Math.abs(dz) == 1;
                        boolean isCorner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                        if (y == 6) {
                            setBlock(level, cx + dx, oy + y, cz + dz,
                                    isCorner ? Blocks.CHISELED_SANDSTONE.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                        } else if (edge) {
                            BlockState mat = isCorner
                                    ? Blocks.STRIPPED_OAK_LOG.defaultBlockState()
                                    : (y <= 2 ? Blocks.BRICKS.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                            setBlock(level, cx + dx, oy + y, cz + dz, mat);
                        } else {
                            setBlock(level, cx + dx, oy + y, cz + dz, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
            // Crenellations & roof cap with golden lantern finial
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (Math.abs(dx) == 1 && Math.abs(dz) == 1) {
                        setBlock(level, cx + dx, oy + 7, cz + dz, Blocks.BRICKS.defaultBlockState());
                        setBlock(level, cx + dx, oy + 8, cz + dz, Blocks.LANTERN.defaultBlockState());
                    } else if (Math.abs(dx) == 1 || Math.abs(dz) == 1) {
                        setBlock(level, cx + dx, oy + 7, cz + dz, Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE).defaultBlockState());
                    } else {
                        setBlock(level, cx, oy + 7, cz, Blocks.GOLD_BLOCK.defaultBlockState());
                        setBlock(level, cx, oy + 8, cz, Blocks.LIGHTNING_ROD.waxed().unaffected().defaultBlockState());
                    }
                }
            }
        }
    }

    /**
     * Grand 7x7 Central Plaza Fountain with prismarine basin, warm sandstone rim, corner planters & glowing spire.
     */
    private static void buildCentralFountain(ServerLevel level, int ox, int oy, int oz) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int adx = Math.abs(dx);
                int adz = Math.abs(dz);
                boolean border = adx == 3 || adz == 3;
                boolean corner = adx == 3 && adz == 3;
                if (corner) {
                    setBlock(level, ox + dx, oy + 1, oz + dz, Blocks.CHISELED_SANDSTONE.defaultBlockState());
                    setBlock(level, ox + dx, oy + 2, oz + dz, Blocks.POTTED_POPPY.defaultBlockState());
                } else if (border) {
                    setBlock(level, ox + dx, oy + 1, oz + dz,
                            (dx == 0 || dz == 0)
                                    ? Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState()
                                    : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                } else {
                    setBlock(level, ox + dx, oy, oz + dz,
                            ((dx + dz) & 1) == 0 ? Blocks.PRISMARINE_BRICKS.defaultBlockState() : Blocks.OCHRE_FROGLIGHT.defaultBlockState());
                    setBlock(level, ox + dx, oy + 1, oz + dz, Blocks.WATER.defaultBlockState());
                }
            }
        }
        // Ornate center fountain spire
        setBlock(level, ox, oy + 1, oz, Blocks.CHISELED_SANDSTONE.defaultBlockState());
        setBlock(level, ox, oy + 2, oz, Blocks.CHISELED_SANDSTONE.defaultBlockState());
        setBlock(level, ox, oy + 3, oz, Blocks.SANDSTONE_WALL.defaultBlockState());
        setBlock(level, ox, oy + 4, oz, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        setBlock(level, ox, oy + 5, oz, Blocks.GOLD_BLOCK.defaultBlockState());
        setBlock(level, ox, oy + 6, oz, Blocks.LIGHTNING_ROD.waxed().unaffected().defaultBlockState());
        // Flowing water collar from y+2
        setBlock(level, ox - 1, oy + 2, oz, Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState());
        setBlock(level, ox + 1, oy + 2, oz, Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState());
        setBlock(level, ox, oy + 2, oz - 1, Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState());
        setBlock(level, ox, oy + 2, oz + 1, Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState());
    }

    /**
     * Grand Station Heights Clock Tower (11x11 footprint, 38 blocks tall) with climbable spiral stairs,
     * wide sunset lookout balcony, welcome perch chest, 5x5 glowing clock faces on all 4 sides, and terracotta spire!
     */
    private static void buildClockTower(ServerLevel level, int cx, int baseY, int cz) {
        int half = 5;
        // Ground archway hall + sandstone/brick shaft (y = 1..20)
        for (int y = 1; y <= 20; y++) {
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    boolean wall = Math.abs(dx) == half || Math.abs(dz) == half;
                    boolean corner = Math.abs(dx) == half && Math.abs(dz) == half;
                    if (!wall) {
                        continue;
                    }
                    // Grand South entrance archway (y = 1..5, dx in [-2..2]) + East/West side archways (y = 1..4, dz in [-1..1])
                    if (dz == half && Math.abs(dx) <= 2 && y <= 5) {
                        continue;
                    }
                    if (Math.abs(dx) == half && Math.abs(dz) <= 1 && y <= 4) {
                        continue;
                    }
                    // Arched sunset windows on shaft (y = 9..12 and y = 15..18)
                    if (((y >= 9 && y <= 12) || (y >= 15 && y <= 18))
                            && ((Math.abs(dx) <= 1 && Math.abs(dz) == half) || (Math.abs(dz) <= 1 && Math.abs(dx) == half))) {
                        setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.STAINED_GLASS_PANE.pick(DyeColor.ORANGE).defaultBlockState());
                        continue;
                    }
                    BlockState mat;
                    if (corner) {
                        mat = Blocks.STRIPPED_OAK_LOG.defaultBlockState();
                    } else if (y == 7 || y == 14 || y == 20) {
                        mat = Blocks.CHISELED_SANDSTONE.defaultBlockState();
                    } else if (y <= 6) {
                        mat = Blocks.BRICKS.defaultBlockState();
                    } else {
                        mat = ((dx + dz + y) % 4 == 0 ? Blocks.SANDSTONE : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
                    }
                    setBlock(level, cx + dx, baseY + y, cz + dz, mat);
                }
            }
        }

        // Ground Hall interior floor, bell & hanging lanterns
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                setBlock(level, cx + dx, baseY, cz + dz,
                        ((dx + dz) & 1) == 0 ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : Blocks.BRICKS.defaultBlockState());
            }
        }
        setBlock(level, cx, baseY + 5, cz + 4, Blocks.BELL.defaultBlockState());
        setBlock(level, cx - 3, baseY + 5, cz + 5, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        setBlock(level, cx + 3, baseY + 5, cz + 5, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // Wide Sunset Overlook Balcony at y = 20 wrapping around the tower (radius 6)
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                boolean outer = Math.abs(dx) == 6 || Math.abs(dz) == 6;
                if (outer) {
                    setBlock(level, cx + dx, baseY + 20, cz + dz, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                    setBlock(level, cx + dx, baseY + 21, cz + dz, Blocks.OAK_FENCE.defaultBlockState());
                    if (Math.abs(dx) == 6 && Math.abs(dz) == 6) {
                        setBlock(level, cx + dx, baseY + 22, cz + dz, Blocks.LANTERN.defaultBlockState());
                    }
                } else if (Math.abs(dx) <= 4 && Math.abs(dz) <= 4) {
                    if (Math.abs(dx) >= 3 || Math.abs(dz) >= 3) {
                        setBlock(level, cx + dx, baseY + 20, cz + dz, Blocks.OAK_PLANKS.defaultBlockState());
                    }
                }
            }
        }
        // Doorway opening from stairwell onto South Sunset Balcony (Sea-Salt Ice Cream perch!)
        setBlock(level, cx, baseY + 21, cz + 5, Blocks.AIR.defaultBlockState());
        setBlock(level, cx, baseY + 22, cz + 5, Blocks.AIR.defaultBlockState());
        // Sunset benches & Welcome Perch Chest on the south balcony
        setBlock(level, cx - 3, baseY + 21, cz + 6, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        setBlock(level, cx - 2, baseY + 21, cz + 6, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        setBlock(level, cx - 1, baseY + 21, cz + 6, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        BlockPos chestPos = new BlockPos(cx + 3, baseY + 21, cz + 6);
        setBlock(level, chestPos.getX(), chestPos.getY(), chestPos.getZ(),
                Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(HorizonCoreMod.HORIZON_CODEX.get(), 1));
            chest.setItem(1, new ItemStack(HorizonCoreMod.PAOPU_FRUIT.get(), 2));
            chest.setItem(2, new ItemStack(HorizonCoreMod.GOLDEN_BANANA.get(), 4));
            chest.setItem(3, new ItemStack(Items.SWEET_BERRIES, 12));
            chest.setItem(4, new ItemStack(Items.COOKED_BEEF, 12));
            chest.setItem(5, new ItemStack(Items.TORCH, 32));
            chest.setItem(6, new ItemStack(Items.SPYGLASS, 2));
            chest.setChanged();
        }

        // Interior climbable spiral staircase from y = 1 to y = 20 around central oak column
        int[][] ringPath = {
                {-2, -2}, {-1, -2}, {0, -2}, {1, -2}, {2, -2},
                {2, -1}, {2, 0}, {2, 1}, {2, 2},
                {1, 2}, {0, 2}, {-1, 2}, {-2, 2},
                {-2, 1}, {-2, 0}, {-2, -1}
        };
        for (int y = 1; y <= 20; y++) {
            setBlock(level, cx, baseY + y, cz, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
            if (y % 5 == 0) {
                setBlock(level, cx, baseY + y, cz - 1, Blocks.LANTERN.defaultBlockState());
            }
            int idx = (y - 1) % ringPath.length;
            int[] p1 = ringPath[idx];
            int[] p2 = ringPath[(idx + 1) % ringPath.length];
            setBlock(level, cx + p1[0], baseY + y, cz + p1[1],
                    Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            setBlock(level, cx + p2[0], baseY + y, cz + p2[1], Blocks.OAK_PLANKS.defaultBlockState());
        }

        // Grand Clock Face Chamber (y = 21..29, 11x11 with glowing 5x5 clock dials on all 4 sides!)
        for (int y = 21; y <= 29; y++) {
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    boolean wall = Math.abs(dx) == half || Math.abs(dz) == half;
                    boolean corner = Math.abs(dx) == half && Math.abs(dz) == half;
                    if (!wall) {
                        continue;
                    }
                    if (dz == half && dx == 0 && (y == 21 || y == 22)) {
                        continue;
                    }
                    if (corner) {
                        setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.BRICKS.defaultBlockState());
                        continue;
                    }
                    // 5x5 Glowing Clock Face centered at y = 25 on all 4 faces!
                    boolean inFaceY = y >= 23 && y <= 27;
                    boolean onNSFace = Math.abs(dz) == half && Math.abs(dx) <= 2;
                    boolean onEWFace = Math.abs(dx) == half && Math.abs(dz) <= 2;
                    if (inFaceY && (onNSFace || onEWFace)) {
                        int u = onNSFace ? dx : dz;
                        int v = y - 25;
                        boolean dialCorner = Math.abs(u) == 2 && Math.abs(v) == 2;
                        if (dialCorner) {
                            setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.GOLD_BLOCK.defaultBlockState());
                        } else if (u == 0 && v == 0) {
                            setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
                        } else if ((u == 0 && (v == 1 || v == 2)) || ((u == 1 || u == 2) && v == 0)) {
                            // Clock hands pointing to the twilight hour!
                            setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                        } else {
                            setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
                        }
                        continue;
                    }
                    // Gold trim framing the clock dial
                    boolean inTrimY = y == 22 || y == 28;
                    if (inTrimY && ((Math.abs(dz) == half && Math.abs(dx) <= 3) || (Math.abs(dx) == half && Math.abs(dz) <= 3))) {
                        setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.GOLD_BLOCK.defaultBlockState());
                        continue;
                    }
                    setBlock(level, cx + dx, baseY + y, cz + dz,
                            y == 29 ? Blocks.TERRACOTTA.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                }
            }
        }

        // Soaring Steep Terracotta & Brick Spire Roof (y = 30..36) + Gold Finial (y = 37..38)
        for (int step = 0; step <= 5; step++) {
            int r = 5 - step;
            int y = baseY + 30 + step;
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
        setBlock(level, cx, baseY + 36, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        setBlock(level, cx, baseY + 37, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        setBlock(level, cx, baseY + 38, cz, Blocks.LIGHTNING_ROD.waxed().unaffected().defaultBlockState());
    }

    /**
     * Expanded Moogle Synthesis & Smithy Guildhouse (11x11, North-East) — full multiplayer Day-1 workshop!
     */
    private static void buildMoogleSmithy(ServerLevel level, int cx, int baseY, int cz) {
        buildExpandedShopShell(level, cx, baseY, cz, Direction.WEST,
                Blocks.WOOL.pick(DyeColor.ORANGE), Blocks.WOOL.pick(DyeColor.WHITE));

        // Back (East) workstation wall (dx = +4)
        setBlock(level, cx + 4, baseY + 1, cz - 3, Blocks.CRAFTING_TABLE.defaultBlockState());
        setBlock(level, cx + 4, baseY + 1, cz - 2, Blocks.FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        setBlock(level, cx + 4, baseY + 1, cz - 1, Blocks.FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        setBlock(level, cx + 4, baseY + 1, cz, Blocks.BLAST_FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        setBlock(level, cx + 4, baseY + 1, cz + 1, Blocks.BLAST_FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        setBlock(level, cx + 4, baseY + 1, cz + 2, Blocks.SMOKER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        setBlock(level, cx + 4, baseY + 1, cz + 3, Blocks.CRAFTING_TABLE.defaultBlockState());

        // North wall utilities (dz = -4)
        setBlock(level, cx - 2, baseY + 1, cz - 4, Blocks.ANVIL.defaultBlockState());
        setBlock(level, cx - 1, baseY + 1, cz - 4, Blocks.ANVIL.defaultBlockState());
        setBlock(level, cx, baseY + 1, cz - 4, Blocks.SMITHING_TABLE.defaultBlockState());
        setBlock(level, cx + 1, baseY + 1, cz - 4, Blocks.STONECUTTER.defaultBlockState());
        setBlock(level, cx + 2, baseY + 1, cz - 4, Blocks.GRINDSTONE.defaultBlockState());

        // South wall utilities & starter supply barrels (dz = +4)
        setBlock(level, cx - 2, baseY + 1, cz + 4, Blocks.LOOM.defaultBlockState());
        setBlock(level, cx - 1, baseY + 1, cz + 4, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
        setBlock(level, cx, baseY + 1, cz + 4, Blocks.FLETCHING_TABLE.defaultBlockState());

        BlockPos barrel1 = new BlockPos(cx + 1, baseY + 1, cz + 4);
        setBlock(level, barrel1.getX(), barrel1.getY(), barrel1.getZ(),
                Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        if (level.getBlockEntity(barrel1) instanceof BarrelBlockEntity barrel) {
            barrel.setItem(0, new ItemStack(HorizonCoreMod.HORIZON_CODEX.get(), 2));
            barrel.setItem(1, new ItemStack(Items.STONE_PICKAXE, 2));
            barrel.setItem(2, new ItemStack(Items.STONE_AXE, 2));
            barrel.setItem(3, new ItemStack(Items.STONE_SHOVEL, 2));
            barrel.setItem(4, new ItemStack(Items.BREAD, 24));
            barrel.setItem(5, new ItemStack(Items.TORCH, 48));
            barrel.setItem(6, new ItemStack(Items.COMPASS, 2));
            barrel.setItem(7, new ItemStack(Items.SPYGLASS, 2));
            barrel.setChanged();
        }

        BlockPos barrel2 = new BlockPos(cx + 2, baseY + 1, cz + 4);
        setBlock(level, barrel2.getX(), barrel2.getY(), barrel2.getZ(),
                Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        if (level.getBlockEntity(barrel2) instanceof BarrelBlockEntity barrel) {
            barrel.setItem(0, new ItemStack(Items.COAL, 32));
            barrel.setItem(1, new ItemStack(Items.OAK_PLANKS, 32));
            barrel.setItem(2, new ItemStack(Items.COBBLESTONE, 32));
            barrel.setItem(3, new ItemStack(Items.IRON_INGOT, 8));
            barrel.setItem(4, new ItemStack(Items.COPPER_INGOT, 16));
            barrel.setChanged();
        }

        placeSign(
                level,
                new BlockPos(cx - 6, baseY + 1, cz + 3),
                4,
                "★ MOOGLE GUILD ★",
                "Synthesis & Smithy",
                "2x Starter Barrels",
                "Full Workstations!"
        );
    }

    /**
     * Expanded "The Usual Spot" Twilight Inn & Bakery (11x11, North-West) — 6 colorful multiplayer beds & cozy hearth!
     */
    private static void buildUsualSpotInn(ServerLevel level, int cx, int baseY, int cz) {
        buildExpandedShopShell(level, cx, baseY, cz, Direction.EAST,
                Blocks.WOOL.pick(DyeColor.YELLOW), Blocks.WOOL.pick(DyeColor.WHITE));

        // 6 cozy beds along the North & South-West alcoves so a whole server crew can set spawn on Night 1!
        placeBed(level, cx - 3, baseY + 1, cz - 4, Direction.SOUTH, Blocks.BED.pick(DyeColor.ORANGE));
        placeBed(level, cx - 1, baseY + 1, cz - 4, Direction.SOUTH, Blocks.BED.pick(DyeColor.RED));
        placeBed(level, cx + 1, baseY + 1, cz - 4, Direction.SOUTH, Blocks.BED.pick(DyeColor.YELLOW));
        placeBed(level, cx + 3, baseY + 1, cz - 4, Direction.SOUTH, Blocks.BED.pick(DyeColor.WHITE));
        placeBed(level, cx - 3, baseY + 1, cz + 4, Direction.NORTH, Blocks.BED.pick(DyeColor.CYAN));
        placeBed(level, cx - 1, baseY + 1, cz + 4, Direction.NORTH, Blocks.BED.pick(DyeColor.PURPLE));

        // Cozy bakery hearth along West wall
        setBlock(level, cx - 4, baseY + 1, cz - 2, Blocks.SMOKER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        setBlock(level, cx - 4, baseY + 1, cz - 1, Blocks.SMOKER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        setBlock(level, cx - 4, baseY + 1, cz, Blocks.CAMPFIRE.defaultBlockState());
        setBlock(level, cx - 4, baseY + 1, cz + 1, Blocks.CRAFTING_TABLE.defaultBlockState());
        setBlock(level, cx - 4, baseY + 1, cz + 2, Blocks.BOOKSHELF.defaultBlockState());
        setBlock(level, cx - 4, baseY + 2, cz + 2, Blocks.BOOKSHELF.defaultBlockState());
        setBlock(level, cx + 1, baseY + 1, cz + 4, Blocks.LECTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));

        // Bakery Pantry Barrels
        BlockPos barrel1 = new BlockPos(cx + 2, baseY + 1, cz + 4);
        setBlock(level, barrel1.getX(), barrel1.getY(), barrel1.getZ(),
                Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        if (level.getBlockEntity(barrel1) instanceof BarrelBlockEntity barrel) {
            barrel.setItem(0, new ItemStack(Items.APPLE, 16));
            barrel.setItem(1, new ItemStack(Items.PUMPKIN_PIE, 8));
            barrel.setItem(2, new ItemStack(Items.COOKIE, 24));
            barrel.setItem(3, new ItemStack(Items.BREAD, 16));
            barrel.setItem(4, new ItemStack(Items.COAL, 24));
            barrel.setChanged();
        }
        BlockPos barrel2 = new BlockPos(cx + 3, baseY + 1, cz + 4);
        setBlock(level, barrel2.getX(), barrel2.getY(), barrel2.getZ(),
                Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        if (level.getBlockEntity(barrel2) instanceof BarrelBlockEntity barrel) {
            barrel.setItem(0, new ItemStack(Items.COOKED_BEEF, 16));
            barrel.setItem(1, new ItemStack(Items.BAKED_POTATO, 16));
            barrel.setItem(2, new ItemStack(Items.GOLDEN_CARROT, 6));
            barrel.setItem(3, new ItemStack(Items.CAKE, 1));
            barrel.setChanged();
        }

        placeSign(
                level,
                new BlockPos(cx + 6, baseY + 1, cz + 3),
                12,
                "★ USUAL SPOT ★",
                "Twilight Inn",
                "6 Beds Inside!",
                "Set Your Spawn!"
        );
    }

    /**
     * Builds an expanded 11x11 Mediterranean/Twilight Town timber-framed guildhouse shell with pitched brick roof & awning.
     */
    private static void buildExpandedShopShell(
            ServerLevel level,
            int cx,
            int baseY,
            int cz,
            Direction frontFacing,
            Block awningA,
            Block awningB
    ) {
        int halfX = 5;
        int halfZ = 5;

        // Warm oak & smooth sandstone bordered interior floor
        for (int dx = -halfX; dx <= halfX; dx++) {
            for (int dz = -halfZ; dz <= halfZ; dz++) {
                boolean innerTrim = Math.abs(dx) == halfX - 1 || Math.abs(dz) == halfZ - 1;
                setBlock(level, cx + dx, baseY, cz + dz,
                        innerTrim ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState());
            }
        }

        // Exterior walls (y = 1..5)
        for (int y = 1; y <= 5; y++) {
            for (int dx = -halfX; dx <= halfX; dx++) {
                for (int dz = -halfZ; dz <= halfZ; dz++) {
                    boolean wall = Math.abs(dx) == halfX || Math.abs(dz) == halfZ;
                    boolean corner = Math.abs(dx) == halfX && Math.abs(dz) == halfZ;
                    if (!wall) {
                        continue;
                    }
                    boolean isFront = (frontFacing == Direction.WEST && dx == -halfX)
                            || (frontFacing == Direction.EAST && dx == halfX);
                    // Wide 3-block open archway facing plaza (dz in [-1..1], y in [1..3])
                    if (isFront && Math.abs(dz) <= 1 && y <= 3) {
                        continue;
                    }
                    // Warm windows at y = 2..3
                    if ((y == 2 || y == 3)
                            && ((isFront && Math.abs(dz) == 3)
                                    || (!isFront && Math.abs(dz) == halfZ && (Math.abs(dx) == 2 || dx == 0)))) {
                        setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.GLASS_PANE.defaultBlockState());
                        continue;
                    }
                    BlockState mat;
                    if (corner) {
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

        // Pitched terracotta & brick roof (y = 6..10)
        for (int step = 0; step <= 4; step++) {
            int rx = halfX + 1 - step;
            int y = baseY + 6 + step;
            for (int dz = -halfZ - 1; dz <= halfZ + 1; dz++) {
                if (rx > 2) {
                    setBlock(level, cx - rx, y, cz + dz,
                            Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST).setValue(StairBlock.HALF, Half.BOTTOM));
                    setBlock(level, cx + rx, y, cz + dz,
                            Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST).setValue(StairBlock.HALF, Half.BOTTOM));
                } else if (rx == 2) {
                    for (int fx = -2; fx <= 2; fx++) {
                        setBlock(level, cx + fx, y, cz + dz,
                                Math.abs(fx) == 2
                                        ? Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE).defaultBlockState()
                                        : Blocks.TERRACOTTA.defaultBlockState());
                    }
                }
                if (Math.abs(dz) == halfZ && rx > 2) {
                    for (int fx = -(rx - 1); fx <= rx - 1; fx++) {
                        setBlock(level, cx + fx, y, cz + dz, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                    }
                }
            }
        }

        // Striped market awning facing the plaza
        int awningX = frontFacing == Direction.WEST ? cx - halfX - 1 : cx + halfX + 1;
        for (int dz = -3; dz <= 3; dz++) {
            Block wool = (dz & 1) == 0 ? awningA : awningB;
            setBlock(level, awningX, baseY + 4, cz + dz, wool.defaultBlockState());
        }
        // Hanging lanterns inside & outside doorway
        BlockState hang = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        setBlock(level, cx, baseY + 5, cz, hang);
        setBlock(level, cx - 2, baseY + 5, cz - 2, hang);
        setBlock(level, cx + 2, baseY + 5, cz + 2, hang);
        setBlock(level, awningX, baseY + 3, cz - 3, hang);
        setBlock(level, awningX, baseY + 3, cz + 3, hang);
    }

    /**
     * Town Communal Storage Warehouse (NW-North: 13x9) — 12 double chests & 8 barrels ready for server teams!
     */
    private static void buildTownWarehouse(ServerLevel level, int cx, int baseY, int cz) {
        int halfX = 6;
        int halfZ = 4;
        for (int dx = -halfX; dx <= halfX; dx++) {
            for (int dz = -halfZ; dz <= halfZ; dz++) {
                setBlock(level, cx + dx, baseY, cz + dz, Blocks.OAK_PLANKS.defaultBlockState());
            }
        }
        for (int y = 1; y <= 4; y++) {
            for (int dx = -halfX; dx <= halfX; dx++) {
                for (int dz = -halfZ; dz <= halfZ; dz++) {
                    boolean wall = Math.abs(dx) == halfX || Math.abs(dz) == halfZ;
                    boolean corner = Math.abs(dx) == halfX && Math.abs(dz) == halfZ;
                    if (!wall) {
                        continue;
                    }
                    // South double doorway facing Inn & Plaza
                    if (dz == halfZ && Math.abs(dx) <= 1 && y <= 3) {
                        continue;
                    }
                    if ((y == 2 || y == 3) && Math.abs(dz) == halfZ && Math.abs(dx) == 4) {
                        setBlock(level, cx + dx, baseY + y, cz + dz, Blocks.GLASS_PANE.defaultBlockState());
                        continue;
                    }
                    BlockState mat = corner
                            ? Blocks.STRIPPED_OAK_LOG.defaultBlockState()
                            : (y == 1 ? Blocks.BRICKS.defaultBlockState()
                                    : (y == 4 ? Blocks.TERRACOTTA.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState()));
                    setBlock(level, cx + dx, baseY + y, cz + dz, mat);
                }
            }
        }
        // Flat timber-and-brick terrace roof with skylight
        for (int dx = -halfX; dx <= halfX; dx++) {
            for (int dz = -halfZ; dz <= halfZ; dz++) {
                boolean rim = Math.abs(dx) == halfX || Math.abs(dz) == halfZ;
                BlockState roof = rim
                        ? Blocks.BRICKS.defaultBlockState()
                        : (dz == 0 && Math.abs(dx) <= 3
                                ? Blocks.STAINED_GLASS.pick(DyeColor.ORANGE).defaultBlockState()
                                : Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE).defaultBlockState());
                setBlock(level, cx + dx, baseY + 5, cz + dz, roof);
            }
        }
        // Storage chests & barrels lining North, West & East walls
        for (int dx : new int[]{-4, -3, -1, 0, 2, 3}) {
            setBlock(level, cx + dx, baseY + 1, cz - 3, Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
            setBlock(level, cx + dx, baseY + 2, cz - 3, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.SOUTH));
        }
        for (int dz : new int[]{-1, 0, 1, 2}) {
            setBlock(level, cx - 5, baseY + 1, cz + dz, Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
            setBlock(level, cx + 5, baseY + 1, cz + dz, Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        }
        setBlock(level, cx, baseY + 1, cz, Blocks.CRAFTING_TABLE.defaultBlockState());
        BlockState hang = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        setBlock(level, cx - 3, baseY + 4, cz, hang);
        setBlock(level, cx + 3, baseY + 4, cz, hang);

        placeSign(
                level,
                new BlockPos(cx + 2, baseY + 1, cz + halfZ + 1),
                0,
                "★ TOWN STORAGE ★",
                "Communal Chests",
                "& Barrels Ready",
                "For Your Crew!"
        );
    }

    /**
     * Rich Irrigated Starter Crop & Berry Garden (NE-North: 13x9) — mature ready-to-harvest Wheat, Carrots,
     * Potatoes, Beetroots, Sugar Cane, Pumpkins, Melons, Sweet Berries & stocked Harvest Barrel!
     */
    private static void buildStarterCropGarden(ServerLevel level, int cx, int baseY, int cz) {
        int halfX = 6;
        int halfZ = 4;
        BlockState wetFarm = Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7);
        BlockState matureWheat = Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7);
        BlockState matureCarrots = Blocks.CARROTS.defaultBlockState().setValue(CropBlock.AGE, 7);
        BlockState maturePotatoes = Blocks.POTATOES.defaultBlockState().setValue(CropBlock.AGE, 7);
        BlockState matureBeetroots = Blocks.BEETROOTS.defaultBlockState().setValue(BeetrootBlock.AGE, 3);
        BlockState matureBerries = Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3);

        for (int dx = -halfX; dx <= halfX; dx++) {
            for (int dz = -halfZ; dz <= halfZ; dz++) {
                boolean border = Math.abs(dx) == halfX || Math.abs(dz) == halfZ;
                if (border) {
                    setBlock(level, cx + dx, baseY, cz + dz, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                    boolean entrance = (dz == halfZ && Math.abs(dx) <= 1) || (dx == -halfX && Math.abs(dz) <= 1);
                    if (!entrance) {
                        setBlock(level, cx + dx, baseY + 1, cz + dz, Blocks.OAK_FENCE.defaultBlockState());
                    }
                    if (Math.abs(dx) == halfX && Math.abs(dz) == halfZ) {
                        setBlock(level, cx + dx, baseY + 1, cz + dz, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
                        setBlock(level, cx + dx, baseY + 2, cz + dz, Blocks.LANTERN.defaultBlockState());
                    }
                } else if (dz == 0 && Math.abs(dx) <= 4) {
                    // Central irrigation canal
                    setBlock(level, cx + dx, baseY, cz + dz, Blocks.WATER.defaultBlockState());
                    if (dx == 0) {
                        setBlock(level, cx, baseY + 1, cz, Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                    }
                } else if (Math.abs(dx) <= 4 && Math.abs(dz) <= 3) {
                    // 4 quadrants of mature starter crops!
                    if (dx == 4 && Math.abs(dz) == 1) {
                        // Sugar cane stalks along east end of the water canal
                        setBlock(level, cx + dx, baseY, cz + dz, Blocks.GRASS_BLOCK.defaultBlockState());
                        setBlock(level, cx + dx, baseY + 1, cz + dz, Blocks.SUGAR_CANE.defaultBlockState());
                        setBlock(level, cx + dx, baseY + 2, cz + dz, Blocks.SUGAR_CANE.defaultBlockState());
                    } else {
                        setBlock(level, cx + dx, baseY, cz + dz, wetFarm);
                        BlockState crop;
                        if (dz < 0) {
                            crop = (dx <= 0 ? matureWheat : matureCarrots);
                        } else {
                            crop = (dx <= 0 ? maturePotatoes : matureBeetroots);
                        }
                        setBlock(level, cx + dx, baseY + 1, cz + dz, crop);
                    }
                } else {
                    setBlock(level, cx + dx, baseY, cz + dz, Blocks.GRASS_BLOCK.defaultBlockState());
                }
            }
        }
        // Pumpkins, Melons & Mature Sweet Berry Bushes along the West & East garden beds
        setBlock(level, cx - 5, baseY + 1, cz - 3, Blocks.PUMPKIN.defaultBlockState());
        setBlock(level, cx - 5, baseY + 1, cz - 2, Blocks.MELON.defaultBlockState());
        setBlock(level, cx - 5, baseY + 1, cz + 2, Blocks.MELON.defaultBlockState());
        setBlock(level, cx - 5, baseY + 1, cz + 3, Blocks.PUMPKIN.defaultBlockState());
        setBlock(level, cx + 5, baseY + 1, cz - 3, matureBerries);
        setBlock(level, cx + 5, baseY + 1, cz - 1, matureBerries);
        setBlock(level, cx + 5, baseY + 1, cz + 1, matureBerries);
        setBlock(level, cx + 5, baseY + 1, cz + 3, matureBerries);
        setBlock(level, cx + 5, baseY + 1, cz - 2, Blocks.COMPOSTER.defaultBlockState());

        BlockPos harvestBarrel = new BlockPos(cx + 5, baseY + 1, cz + 2);
        setBlock(level, harvestBarrel.getX(), harvestBarrel.getY(), harvestBarrel.getZ(),
                Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        if (level.getBlockEntity(harvestBarrel) instanceof BarrelBlockEntity barrel) {
            barrel.setItem(0, new ItemStack(Items.BONE_MEAL, 32));
            barrel.setItem(1, new ItemStack(Items.WHEAT_SEEDS, 16));
            barrel.setItem(2, new ItemStack(Items.BEETROOT_SEEDS, 12));
            barrel.setItem(3, new ItemStack(Items.PUMPKIN_SEEDS, 8));
            barrel.setItem(4, new ItemStack(Items.MELON_SEEDS, 8));
            barrel.setItem(5, new ItemStack(Items.CARROT, 12));
            barrel.setItem(6, new ItemStack(Items.POTATO, 12));
            barrel.setItem(7, new ItemStack(Items.SUGAR_CANE, 8));
            barrel.setItem(8, new ItemStack(Items.SWEET_BERRIES, 12));
            barrel.setItem(9, new ItemStack(Items.IRON_HOE, 1));
            barrel.setChanged();
        }
        placeSign(
                level,
                new BlockPos(cx - 2, baseY + 1, cz + halfZ + 1),
                0,
                "★ CROP GARDEN ★",
                "Wheat, Carrots,",
                "Potatoes, Beets,",
                "Melons & Berries!"
        );
    }

    /**
     * Covered Sunset Tram Stop & Waystone Plaza (NE-East: 7x9) with decorative rail track & Waystone Pedestal!
     */
    private static void buildTramWaystonePlaza(ServerLevel level, int cx, int baseY, int cz) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                boolean rim = Math.abs(dx) == 3 || Math.abs(dz) == 4;
                setBlock(level, cx + dx, baseY, cz + dz,
                        rim ? Blocks.BRICKS.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
            }
        }
        // Decorative Twilight Tram rails along the east edge
        for (int dz = -4; dz <= 4; dz++) {
            setBlock(level, cx + 2, baseY + 1, cz + dz, Blocks.RAIL.defaultBlockState());
        }
        // Open pergola pillars & awning roof
        for (int px : new int[]{-3, 1}) {
            for (int pz : new int[]{-4, 4}) {
                for (int y = 1; y <= 4; y++) {
                    setBlock(level, cx + px, baseY + y, cz + pz, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
                }
            }
        }
        for (int dx = -3; dx <= 1; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                DyeColor c = (dz & 1) == 0 ? DyeColor.ORANGE : DyeColor.WHITE;
                setBlock(level, cx + dx, baseY + 5, cz + dz,
                        Math.abs(dz) == 4 ? Blocks.TERRACOTTA.defaultBlockState() : Blocks.WOOL.pick(c).defaultBlockState());
            }
        }
        BlockState hang = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        setBlock(level, cx - 1, baseY + 4, cz - 2, hang);
        setBlock(level, cx - 1, baseY + 4, cz + 2, hang);

        // Central Waystone Pedestal ready for your server's Waystone!
        setBlock(level, cx - 1, baseY + 1, cz, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        setBlock(level, cx - 1, baseY, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        placeSign(
                level,
                new BlockPos(cx - 2, baseY + 1, cz),
                4,
                "★ TRAM COMMON ★",
                "Waystone Pedestal",
                "Place a Waystone",
                "for Fast Travel!"
        );
    }

    /**
     * Blossom Rest Park (NW-West: 7x9) — cherry blossom tree, water pond, flowers & benches.
     */
    private static void buildBlossomRestPark(ServerLevel level, int cx, int baseY, int cz) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                boolean rim = Math.abs(dx) == 3 || Math.abs(dz) == 4;
                setBlock(level, cx + dx, baseY, cz + dz,
                        rim ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
            }
        }
        // Small reflective lily pond
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = 1; dz <= 2; dz++) {
                setBlock(level, cx + dx, baseY, cz + dz, Blocks.WATER.defaultBlockState());
            }
        }
        // Cherry blossom tree in center-north
        plantMiniCherryTree(level, cx, baseY, cz - 2);
        // Flowers & bench
        setBlock(level, cx - 2, baseY + 1, cz + 1, Blocks.POPPY.defaultBlockState());
        setBlock(level, cx + 2, baseY + 1, cz - 1, Blocks.DANDELION.defaultBlockState());
        setBlock(level, cx + 2, baseY + 1, cz + 2, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
        setBlock(level, cx + 2, baseY + 1, cz + 3, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
    }

    /**
     * Grand Twilight Market Trading Hall (South-East quadrant, 23x15 covered Kingdom Hearts–themed market arcade):
     * - Warm brick & smooth sandstone facade, stripped oak columns, pitched brick/terracotta roof with stained-glass skylight
     * - West triple-wide arched entrance with striped orange/white wool market awning & Village Bell
     * - 12 mob-proof enclosed villager stalls (6 North + 6 South) covering ALL major professions:
     *   North: 2 Librarians, Cleric (guaranteed XP bottles!), Fletcher, Cartographer, Farmer
     *   South: Armorer, Toolsmith, Weaponsmith, Stone Mason, Butcher, Shepherd
     * - ALL 12 STALLS POPULATED WITH PERSISTENT VILLAGERS ready to trade from Minute 1!
     * - Central Emerald Pedestal marked for a Trading Post + East-end trade treasury barrel, chests, crafting & anvil!
     */
    private static void buildTwilightMarketTradingHall(ServerLevel level, int cx, int baseY, int cz) {
        int halfX = 11;
        int halfZ = 7;

        // 1. Warm tiled arcade floor (smooth sandstone grand promenade + stone brick trim + oak plank cubicles)
        for (int dx = -halfX; dx <= halfX; dx++) {
            for (int dz = -halfZ; dz <= halfZ; dz++) {
                BlockState floor;
                if (Math.abs(dz) >= 5) {
                    floor = Blocks.OAK_PLANKS.defaultBlockState();
                } else if (Math.abs(dz) <= 2 && Math.abs(dx) <= 8) {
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
                    // Wide arched West entrance (dx == -halfX, dz in [-2..2], y in [1..3])
                    if (dx == -halfX && Math.abs(dz) <= 2 && y <= 3) {
                        continue;
                    }
                    // Stained-glass sunset rose window on the East apse wall (dx == +halfX, dz in [-2..2], y in [2..4])
                    if (dx == halfX && Math.abs(dz) <= 2 && y >= 2 && y <= 4) {
                        setBlock(level, cx + dx, baseY + y, cz + dz,
                                Blocks.STAINED_GLASS_PANE.pick(y == 3 ? DyeColor.YELLOW : DyeColor.ORANGE).defaultBlockState());
                        continue;
                    }
                    // Upper clerestory windows along North & South exterior walls (y == 4)
                    if (Math.abs(dz) == halfZ && y == 4 && Math.abs(dx) <= 9 && (dx % 2 == 0)) {
                        setBlock(level, cx + dx, baseY + y, cz + dz,
                                Blocks.STAINED_GLASS_PANE.pick(DyeColor.ORANGE).defaultBlockState());
                        continue;
                    }
                    BlockState mat;
                    if (corner || (Math.abs(dz) == halfZ && (dx == -7 || dx == -3 || dx == 1 || dx == 5))) {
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

        // 3. Pitched brick-stair & orange-terracotta vaulted arcade roof with glowing skylight ridge (y = 6..11)
        for (int step = 0; step <= 5; step++) {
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
                    for (int dz = -1; dz <= 1; dz++) {
                        boolean isRib = (dx == -halfX || dx == halfX || dx == -5 || dx == 0 || dx == 5);
                        BlockState top = isRib
                                ? Blocks.STRIPPED_OAK_LOG.defaultBlockState()
                                : (dz == 0
                                        ? Blocks.STAINED_GLASS.pick(DyeColor.ORANGE).defaultBlockState()
                                        : Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE).defaultBlockState());
                        setBlock(level, cx + dx, y, cz + dz, top);
                    }
                }
                if (Math.abs(dx) == halfX && rz > 2) {
                    for (int fz = -(rz - 1); fz <= rz - 1; fz++) {
                        setBlock(level, cx + dx, y, cz + fz, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                    }
                }
            }
        }

        // 4. West Entrance Striped Market Awning, Lanterns & Village Bell
        int awningX = cx - halfX - 1;
        for (int dz = -3; dz <= 3; dz++) {
            DyeColor col = (dz & 1) == 0 ? DyeColor.ORANGE : DyeColor.WHITE;
            setBlock(level, awningX, baseY + 4, cz + dz, Blocks.WOOL.pick(col).defaultBlockState());
        }
        setBlock(level, awningX, baseY + 3, cz - 3, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        setBlock(level, awningX, baseY + 3, cz + 3, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        setBlock(level, cx - halfX + 1, baseY + 4, cz, Blocks.BELL.defaultBlockState());

        // 5. Twelve Mob-Proof Enclosed Villager Stalls (6 North + 6 South — ALL 12 FULL!)
        int[] stallOffsetsX = {-6, -4, -2, 0, 2, 4};
        BlockState[] northStations = {
                Blocks.LECTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH),
                Blocks.LECTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH),
                Blocks.BREWING_STAND.defaultBlockState(),
                Blocks.FLETCHING_TABLE.defaultBlockState(),
                Blocks.CARTOGRAPHY_TABLE.defaultBlockState(),
                Blocks.COMPOSTER.defaultBlockState()
        };
        BlockState[] southStations = {
                Blocks.BLAST_FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH),
                Blocks.SMITHING_TABLE.defaultBlockState(),
                Blocks.GRINDSTONE.defaultBlockState(),
                Blocks.STONECUTTER.defaultBlockState(),
                Blocks.SMOKER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH),
                Blocks.LOOM.defaultBlockState()
        };

        // Dividers between stalls (x = -7, -5, -3, -1, +1, +3, +5) on both North (dz = -6..-5) and South (dz = +5..+6)
        for (int divX : new int[]{-7, -5, -3, -1, 1, 3, 5}) {
            for (int y = 1; y <= 3; y++) {
                BlockState divBlock = (y == 1) ? Blocks.BRICKS.defaultBlockState()
                        : (divX == -7 || divX == 5 ? Blocks.STRIPPED_OAK_LOG.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                setBlock(level, cx + divX, baseY + y, cz - 6, divBlock);
                setBlock(level, cx + divX, baseY + y, cz - 5, divBlock);
                setBlock(level, cx + divX, baseY + y, cz + 5, divBlock);
                setBlock(level, cx + divX, baseY + y, cz + 6, divBlock);
            }
            setBlock(level, cx + divX, baseY + 4, cz - 6, Blocks.OAK_PLANKS.defaultBlockState());
            setBlock(level, cx + divX, baseY + 4, cz - 5, Blocks.OAK_PLANKS.defaultBlockState());
            setBlock(level, cx + divX, baseY + 4, cz + 5, Blocks.OAK_PLANKS.defaultBlockState());
            setBlock(level, cx + divX, baseY + 4, cz + 6, Blocks.OAK_PLANKS.defaultBlockState());
        }

        // Populate EVERY SINGLE ONE of the 12 stalls with workstation, top trapdoor lock, striped wool canopy & persistent villager!
        for (int i = 0; i < stallOffsetsX.length; i++) {
            int sx = cx + stallOffsetsX[i];
            DyeColor nCanopy = (i % 2 == 0) ? DyeColor.ORANGE : DyeColor.WHITE;
            DyeColor sCanopy = (i % 2 == 0) ? DyeColor.YELLOW : DyeColor.WHITE;

            // North stall cubicle at (sx, baseY+1..2, cz-6), workstation at cz-5
            setBlock(level, sx, baseY + 1, cz - 6, Blocks.AIR.defaultBlockState());
            setBlock(level, sx, baseY + 2, cz - 6, Blocks.AIR.defaultBlockState());
            setBlock(level, sx, baseY + 3, cz - 6, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            setBlock(level, sx, baseY + 4, cz - 6, Blocks.OAK_PLANKS.defaultBlockState());
            setBlock(level, sx, baseY + 1, cz - 5, northStations[i]);
            setBlock(level, sx, baseY + 2, cz - 5, Blocks.OAK_TRAPDOOR.defaultBlockState()
                    .setValue(TrapDoorBlock.FACING, Direction.SOUTH)
                    .setValue(TrapDoorBlock.HALF, Half.TOP)
                    .setValue(TrapDoorBlock.OPEN, false));
            setBlock(level, sx, baseY + 3, cz - 5, Blocks.WOOL.pick(nCanopy).defaultBlockState());
            setBlock(level, sx, baseY + 4, cz - 5, Blocks.OAK_PLANKS.defaultBlockState());
            spawnStallVillager(level, sx + 0.5D, baseY + 1.0D, cz - 6 + 0.5D, 0.0F);

            // South stall cubicle at (sx, baseY+1..2, cz+6), workstation at cz+5
            setBlock(level, sx, baseY + 1, cz + 6, Blocks.AIR.defaultBlockState());
            setBlock(level, sx, baseY + 2, cz + 6, Blocks.AIR.defaultBlockState());
            setBlock(level, sx, baseY + 3, cz + 6, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            setBlock(level, sx, baseY + 4, cz + 6, Blocks.OAK_PLANKS.defaultBlockState());
            setBlock(level, sx, baseY + 1, cz + 5, southStations[i]);
            setBlock(level, sx, baseY + 2, cz + 5, Blocks.OAK_TRAPDOOR.defaultBlockState()
                    .setValue(TrapDoorBlock.FACING, Direction.NORTH)
                    .setValue(TrapDoorBlock.HALF, Half.TOP)
                    .setValue(TrapDoorBlock.OPEN, false));
            setBlock(level, sx, baseY + 3, cz + 5, Blocks.WOOL.pick(sCanopy).defaultBlockState());
            setBlock(level, sx, baseY + 4, cz + 5, Blocks.OAK_PLANKS.defaultBlockState());
            spawnStallVillager(level, sx + 0.5D, baseY + 1.0D, cz + 6 + 0.5D, 180.0F);
        }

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
                "to trade all 12!"
        );
        BlockState hang = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        for (int lx : new int[]{-6, -2, 2, 6}) {
            setBlock(level, cx + lx, baseY + 5, cz, hang);
        }

        // 7. East-End Trade Treasury (Chests + Crafting Table + Anvil + Emerald Starter Supply Barrel)
        setBlock(level, cx + 10, baseY + 1, cz - 3, Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        setBlock(level, cx + 10, baseY + 1, cz - 2, Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        setBlock(level, cx + 10, baseY + 1, cz + 2, Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        setBlock(level, cx + 10, baseY + 1, cz + 3, Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        setBlock(level, cx + 9, baseY + 1, cz - 4, Blocks.CRAFTING_TABLE.defaultBlockState());
        setBlock(level, cx + 9, baseY + 1, cz + 4, Blocks.ANVIL.defaultBlockState());

        BlockPos tradeBarrelPos = new BlockPos(cx + 10, baseY + 1, cz);
        setBlock(level, tradeBarrelPos.getX(), tradeBarrelPos.getY(), tradeBarrelPos.getZ(),
                Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.WEST));
        if (level.getBlockEntity(tradeBarrelPos) instanceof BarrelBlockEntity barrel) {
            barrel.setItem(0, new ItemStack(Items.EMERALD, 16));
            barrel.setItem(1, new ItemStack(Items.PAPER, 32));
            barrel.setItem(2, new ItemStack(Items.BOOK, 6));
            barrel.setItem(3, new ItemStack(Items.NAME_TAG, 2));
            barrel.setItem(4, new ItemStack(Items.GOLD_INGOT, 8));
            barrel.setItem(5, new ItemStack(Items.GLASS_BOTTLE, 12));
            barrel.setChanged();
        }

        // Entrance Sign facing the South Avenue
        placeSign(
                level,
                new BlockPos(cx - halfX - 1, baseY + 1, cz - 4),
                4,
                "★ TWILIGHT MARKET ★",
                "12-Stall Hall",
                "ALL 12 FULL!",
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
     * South-East Courtyard 4-Pen Animal Farm & Stables (SE-South: 21x5) — populated with breeding pairs of
     * Cows, Sheep, Pigs & Chickens (all persistent!) + Pasture Supply Barrel with feed, Leads & a Golden Animal Lasso!
     */
    private static void buildCourtyardStables(ServerLevel level, int cx, int baseY, int cz) {
        int halfX = 10;
        int halfZ = 2;
        for (int dx = -halfX; dx <= halfX; dx++) {
            for (int dz = -halfZ; dz <= halfZ; dz++) {
                boolean border = Math.abs(dx) == halfX || Math.abs(dz) == halfZ;
                setBlock(level, cx + dx, baseY, cz + dz,
                        border ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
                if (border) {
                    boolean gate = (dz == -halfZ && (dx == -7 || dx == -2 || dx == 2 || dx == 7));
                    if (gate) {
                        setBlock(level, cx + dx, baseY + 1, cz + dz, Blocks.OAK_FENCE_GATE.defaultBlockState());
                    } else if (Math.abs(dx) == halfX && Math.abs(dz) == halfZ) {
                        setBlock(level, cx + dx, baseY + 1, cz + dz, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
                        setBlock(level, cx + dx, baseY + 2, cz + dz, Blocks.LANTERN.defaultBlockState());
                    } else {
                        setBlock(level, cx + dx, baseY + 1, cz + dz, Blocks.OAK_FENCE.defaultBlockState());
                    }
                }
            }
        }
        // 3 interior dividers creating 4 spacious animal pens: [-9..-6], [-4..-1], [+1..+4], [+6..+9]
        for (int divX : new int[]{-5, 0, 5}) {
            for (int dz = -halfZ + 1; dz <= halfZ - 1; dz++) {
                setBlock(level, cx + divX, baseY + 1, cz + dz, Blocks.OAK_FENCE.defaultBlockState());
            }
            setBlock(level, cx + divX, baseY + 1, cz - halfZ, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
            setBlock(level, cx + divX, baseY + 2, cz - halfZ, Blocks.LANTERN.defaultBlockState());
        }
        // Flush hay bedding & water troughs inside each pen (flush at baseY so animals can never hop over fences!)
        setBlock(level, cx - 9, baseY, cz + 1, Blocks.HAY_BLOCK.defaultBlockState());
        setBlock(level, cx - 4, baseY, cz + 1, Blocks.HAY_BLOCK.defaultBlockState());
        setBlock(level, cx + 4, baseY, cz + 1, Blocks.HAY_BLOCK.defaultBlockState());
        setBlock(level, cx + 9, baseY, cz + 1, Blocks.HAY_BLOCK.defaultBlockState());
        setBlock(level, cx - 6, baseY, cz + 1, Blocks.WATER.defaultBlockState());
        setBlock(level, cx - 1, baseY, cz + 1, Blocks.WATER.defaultBlockState());
        setBlock(level, cx + 1, baseY, cz + 1, Blocks.WATER.defaultBlockState());
        setBlock(level, cx + 6, baseY, cz + 1, Blocks.WATER.defaultBlockState());

        // Spawn persistent breeding pairs in all 4 pens (safe inside Twilight Town's Sanctuary Ward!)
        // Pen 1: 2 Cows | Pen 2: 2 Sheep | Pen 3: 2 Pigs | Pen 4: 3 Chickens
        spawnPenAnimal(level, EntityTypes.COW, cx - 8 + 0.5D, baseY + 1.0D, cz + 0.5D);
        spawnPenAnimal(level, EntityTypes.COW, cx - 7 + 0.5D, baseY + 1.0D, cz + 0.5D);
        spawnPenAnimal(level, EntityTypes.SHEEP, cx - 3 + 0.5D, baseY + 1.0D, cz + 0.5D);
        spawnPenAnimal(level, EntityTypes.SHEEP, cx - 2 + 0.5D, baseY + 1.0D, cz + 0.5D);
        spawnPenAnimal(level, EntityTypes.PIG, cx + 2 + 0.5D, baseY + 1.0D, cz + 0.5D);
        spawnPenAnimal(level, EntityTypes.PIG, cx + 3 + 0.5D, baseY + 1.0D, cz + 0.5D);
        spawnPenAnimal(level, EntityTypes.CHICKEN, cx + 7 + 0.5D, baseY + 1.0D, cz + 0.5D);
        spawnPenAnimal(level, EntityTypes.CHICKEN, cx + 8 + 0.5D, baseY + 1.0D, cz + 0.5D);
        spawnPenAnimal(level, EntityTypes.CHICKEN, cx + 8 + 0.5D, baseY + 1.0D, cz - 1 + 0.5D);

        // Pasture Supply Barrel right outside the pens (feed, leads & starter Golden Animal Lasso!)
        BlockPos pastureBarrel = new BlockPos(cx + 1, baseY + 1, cz - halfZ - 1);
        setBlock(level, pastureBarrel.getX(), pastureBarrel.getY(), pastureBarrel.getZ(),
                Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        if (level.getBlockEntity(pastureBarrel) instanceof BarrelBlockEntity barrel) {
            barrel.setItem(0, new ItemStack(HorizonCoreMod.ANIMAL_LASSO.get(), 1));
            barrel.setItem(1, new ItemStack(Items.WHEAT, 32));
            barrel.setItem(2, new ItemStack(Items.CARROT, 24));
            barrel.setItem(3, new ItemStack(Items.WHEAT_SEEDS, 32));
            barrel.setItem(4, new ItemStack(Items.LEAD, 4));
            barrel.setChanged();
        }

        placeSign(
                level,
                new BlockPos(cx - 1, baseY + 1, cz - halfZ - 1),
                8,
                "★ ANIMAL PENS ★",
                "Cows, Sheep,",
                "Pigs & Chickens!",
                "Lasso in Barrel!"
        );
    }

    private static void spawnPenAnimal(ServerLevel level, EntityType<? extends Mob> type, double x, double y, double z) {
        Mob animal = type.create(level, EntitySpawnReason.STRUCTURE);
        if (animal != null) {
            animal.snapTo(x, y, z, 180.0F, 0.0F);
            animal.setPersistenceRequired();
            level.addFreshEntity(animal);
        }
    }

    /**
     * Yen Sid's Arcane Enchanting Pavilion (South-West Plaza, 7x7 open-arch Twilight gazebo):
     * - Centerpiece Max-Level (Lvl 30) Enchanting Table surrounded by 28 Bookshelves (2 layers of 14)
     *   with a strictly clear 3x3 air gap so every bookshelf links in Vanilla & Enchanting Infuser!
     * - Arcane Supply Barrel (Lapis, Books, XP Bottles & Amethyst), Anvil, Grindstone, Lectern & Brewing Stand!
     */
    private static void buildEnchantingPavilion(ServerLevel level, int cx, int baseY, int cz) {
        int half = 3;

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

        // Center Max-Level Enchanting Table & Strictly Clear 3x3 Air Ring (y = 1..2)
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setBlock(level, cx + dx, baseY + 1, cz + dz, Blocks.AIR.defaultBlockState());
                setBlock(level, cx + dx, baseY + 2, cz + dz, Blocks.AIR.defaultBlockState());
            }
        }
        setBlock(level, cx, baseY + 1, cz, Blocks.ENCHANTING_TABLE.defaultBlockState());

        // Two-Tier 28-Bookshelf Ring (|dx|==2 || |dz|==2), open at East (+2,0) & North (0,-2) doorways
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

        // Open-Arch Pavilion Frame (y = 1..4)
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
                    if (dx == half || dz == -half) {
                        continue;
                    }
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

        // Built-In Enchanting & Alchemy Utilities flanking the East & North arches
        BlockPos lapisBarrelPos = new BlockPos(cx + half, baseY + 1, cz - 2);
        setBlock(level, lapisBarrelPos.getX(), lapisBarrelPos.getY(), lapisBarrelPos.getZ(),
                Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.EAST));
        if (level.getBlockEntity(lapisBarrelPos) instanceof BarrelBlockEntity barrel) {
            barrel.setItem(0, new ItemStack(Items.LAPIS_LAZULI, 64));
            barrel.setItem(1, new ItemStack(Items.BOOK, 12));
            barrel.setItem(2, new ItemStack(Items.EXPERIENCE_BOTTLE, 24));
            barrel.setItem(3, new ItemStack(Items.AMETHYST_SHARD, 8));
            barrel.setChanged();
        }
        setBlock(level, cx + half, baseY + 1, cz + 2, Blocks.ANVIL.defaultBlockState());
        setBlock(level, cx - 2, baseY + 1, cz - half, Blocks.GRINDSTONE.defaultBlockState());
        setBlock(level, cx + 2, baseY + 1, cz - half,
                Blocks.LECTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        setBlock(level, cx + half, baseY + 2, cz - 2, Blocks.BREWING_STAND.defaultBlockState());

        // Stepped Brick, Purple Terracotta & Amethyst Gazebo Roof (y = 5..10)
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
                    BlockState mat = ((dx + dz) & 1) == 0
                            ? Blocks.DYED_TERRACOTTA.pick(DyeColor.PURPLE).defaultBlockState()
                            : Blocks.BRICKS.defaultBlockState();
                    setBlock(level, cx + dx, baseY + 6, cz + dz, mat);
                }
            }
        }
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

        BlockState hangingLantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        setBlock(level, cx + 4, baseY + 4, cz - 2, hangingLantern);
        setBlock(level, cx + 4, baseY + 4, cz + 2, hangingLantern);
        setBlock(level, cx - 2, baseY + 4, cz - 4, hangingLantern);
        setBlock(level, cx + 2, baseY + 4, cz - 4, hangingLantern);

        placeSign(
                level,
                new BlockPos(cx + 4, baseY + 1, cz - 1),
                12,
                "★ ARCANE STUDY ★",
                "Max Lvl 30 Table",
                "28 Bookshelves",
                "Lapis & XP Barrel!"
        );
    }

    /**
     * Grand "The Sandlot" Struggle Arena (South-West: 11x11 raised sparring ring + bleachers!).
     */
    private static void buildSandlotCourtyard(ServerLevel level, int cx, int baseY, int cz) {
        int half = 5;
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                boolean rim = Math.abs(dx) == half || Math.abs(dz) == half;
                boolean corner = Math.abs(dx) == half && Math.abs(dz) == half;
                boolean innerRing = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
                BlockState floor;
                if (rim) {
                    floor = Blocks.BRICKS.defaultBlockState();
                } else if (innerRing) {
                    floor = (dx == 0 && dz == 0)
                            ? Blocks.GOLD_BLOCK.defaultBlockState()
                            : Blocks.CHISELED_SANDSTONE.defaultBlockState();
                } else {
                    floor = (((dx + dz) & 1) == 0 ? Blocks.OAK_PLANKS : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
                }
                setBlock(level, cx + dx, baseY + 1, cz + dz, floor);
                if (corner) {
                    setBlock(level, cx + dx, baseY + 2, cz + dz, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
                    setBlock(level, cx + dx, baseY + 3, cz + dz, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
                    setBlock(level, cx + dx, baseY + 4, cz + dz, Blocks.OAK_FENCE.defaultBlockState());
                    setBlock(level, cx + dx, baseY + 5, cz + dz, Blocks.LANTERN.defaultBlockState());
                }
            }
        }
        // Wide entry stairs on North & East sides
        for (int i = -1; i <= 1; i++) {
            setBlock(level, cx + i, baseY + 1, cz - half - 1, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
            setBlock(level, cx + half + 1, baseY + 1, cz + i, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
        }

        // Spectator bleachers along South & West sides
        for (int i = -4; i <= 4; i++) {
            setBlock(level, cx + i, baseY + 1, cz + half + 2, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
            setBlock(level, cx - half - 2, baseY + 1, cz + i, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
        }

        placeSign(
                level,
                new BlockPos(cx + half + 1, baseY + 1, cz - 3),
                12,
                "★ THE SANDLOT ★",
                "Grand Struggle",
                "Sparring Arena",
                "Practice & Duel!"
        );
    }

    /**
     * Sunset Koi Garden & Cherry Park (SW-South: 9x11) between the Arcane Pavilion, Sandlot & South Avenue.
     */
    private static void buildSunsetKoiGarden(ServerLevel level, int cx, int baseY, int cz) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                boolean rim = Math.abs(dx) == 4 || Math.abs(dz) == 5;
                setBlock(level, cx + dx, baseY, cz + dz,
                        rim ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
            }
        }
        // Central glowing prismarine koi pool (3x5)
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                setBlock(level, cx + dx, baseY - 1, cz + dz,
                        (dx == 0 && dz == 0) ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : Blocks.PRISMARINE_BRICKS.defaultBlockState());
                setBlock(level, cx + dx, baseY, cz + dz, Blocks.WATER.defaultBlockState());
            }
        }
        // Flanking mini cherry trees & flower accents
        plantMiniCherryTree(level, cx - 3, baseY, cz - 4);
        plantMiniCherryTree(level, cx + 3, baseY, cz + 4);
        setBlock(level, cx + 3, baseY + 1, cz - 3, Blocks.POPPY.defaultBlockState());
        setBlock(level, cx - 3, baseY + 1, cz + 3, Blocks.DANDELION.defaultBlockState());
        setBlock(level, cx + 3, baseY + 1, cz, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
        setBlock(level, cx - 3, baseY + 1, cz, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
    }

    private static void buildStreetlampsAndGreenery(ServerLevel level, int ox, int oy, int oz) {
        // Warm streetlamps framing the grand avenues & plazas (zero building overlap!)
        int[][] lampCoords = {
                {-4, -8}, {4, -8}, {-4, -18}, {4, -18},
                {-8, -4}, {8, -4}, {-18, -4}, {18, -4}, {-28, -4}, {28, -4},
                {-8, 4}, {8, 4}, {-18, 4}, {18, 4}, {-28, 4}, {28, 4},
                {-4, 14}, {4, 14}, {-4, 24}, {4, 24}, {-4, 30}, {4, 30}
        };
        for (int[] lc : lampCoords) {
            int lx = ox + lc[0];
            int lz = oz + lc[1];
            setBlock(level, lx, oy + 1, lz, Blocks.STONE_BRICK_WALL.defaultBlockState());
            setBlock(level, lx, oy + 2, lz, Blocks.OAK_FENCE.defaultBlockState());
            setBlock(level, lx, oy + 3, lz, Blocks.OAK_FENCE.defaultBlockState());
            setBlock(level, lx, oy + 4, lz, Blocks.LANTERN.defaultBlockState());
        }

        // Cherry blossom trees framing the Grand Clock Tower & avenues
        int[][] treeCoords = {{-10, -24}, {10, -24}, {-10, -14}, {10, -14}, {-23, 8}, {31, 16}};
        for (int[] tc : treeCoords) {
            plantMiniCherryTree(level, ox + tc[0], oy, oz + tc[1]);
        }
    }

    private static void plantMiniCherryTree(ServerLevel level, int tx, int oy, int tz) {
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

    private static void buildOuterAccessStairs(ServerLevel level, int ox, int oy, int oz) {
        // Stepped stone paths extending outward 8 blocks from South, East & West gateways to meet natural terrain
        for (int step = 1; step <= 8; step++) {
            int sz = oz + RADIUS + step;
            for (int dx = -2; dx <= 2; dx++) {
                int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ox + dx, sz) - 1;
                int targetY = Math.max(groundY, oy - step);
                if (targetY < oy) {
                    for (int y = targetY; y >= targetY - 5; y--) {
                        setBlock(level, ox + dx, y, sz, Blocks.COBBLESTONE.defaultBlockState());
                    }
                    setBlock(level, ox + dx, targetY + 1, sz, Blocks.AIR.defaultBlockState());
                    setBlock(level, ox + dx, targetY + 2, sz, Blocks.AIR.defaultBlockState());
                }
            }
            for (int dir : new int[]{-1, 1}) {
                int sx = ox + dir * (RADIUS + step);
                for (int dz = -2; dz <= 2; dz++) {
                    int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, oz + dz) - 1;
                    int targetY = Math.max(groundY, oy - step);
                    if (targetY < oy) {
                        for (int y = targetY; y >= targetY - 5; y--) {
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
