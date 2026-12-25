package com.horizonbuilders.horizoncore.world;

import com.horizonbuilders.horizoncore.HorizonCoreMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Per-world persistence guaranteeing strictly ONE of each of the 4 Endgame Super Weapons
 * per world, spread across Overworld, Nether, and The End Trials.
 */
public class SuperWeaponTrialData extends SavedData {
    public enum TrialRelic {
        AETHER(
                "aether",
                "Aether Nova Cannon",
                "Sky Spire of the Aether",
                "★ Aether Sentinel, Herald of Storms ★",
                "Overworld",
                Level.OVERWORLD,
                BossEvent.BossBarColor.BLUE,
                260.0D,
                () -> HorizonCoreMod.AETHER_CANNON.get()
        ),
        WITHER(
                "wither",
                "Wither Railgun Cannon",
                "Obsidian Citadel of Ruin",
                "★ Overlord Malakor, Wither Warden ★",
                "The Nether",
                Level.NETHER,
                BossEvent.BossBarColor.RED,
                320.0D,
                () -> HorizonCoreMod.WITHER_CANNON.get()
        ),
        PEARL(
                "pearl",
                "Hyper-Velocity Pearl & Mob Cannon",
                "Void Singularity Sanctum",
                "★ Nullweaver, Sovereign of the Rift ★",
                "The End",
                Level.END,
                BossEvent.BossBarColor.PURPLE,
                300.0D,
                () -> HorizonCoreMod.PEARL_CANNON.get()
        ),
        ORBITAL(
                "orbital",
                "Orbital Strike Designator",
                "Orbital Command Spire",
                "★ Architect Prime, Orbital Sovereign ★",
                "The End",
                Level.END,
                BossEvent.BossBarColor.YELLOW,
                400.0D,
                () -> HorizonCoreMod.ORBITAL_STRIKE_CANNON.get()
        );

        public final String id;
        public final String weaponName;
        public final String trialName;
        public final String bossName;
        public final String dimensionLabel;
        public final ResourceKey<Level> dimension;
        public final BossEvent.BossBarColor barColor;
        public final double maxHealth;
        private final Supplier<Item> rewardSupplier;

        TrialRelic(
                String id,
                String weaponName,
                String trialName,
                String bossName,
                String dimensionLabel,
                ResourceKey<Level> dimension,
                BossEvent.BossBarColor barColor,
                double maxHealth,
                Supplier<Item> rewardSupplier
        ) {
            this.id = id;
            this.weaponName = weaponName;
            this.trialName = trialName;
            this.bossName = bossName;
            this.dimensionLabel = dimensionLabel;
            this.dimension = dimension;
            this.barColor = barColor;
            this.maxHealth = maxHealth;
            this.rewardSupplier = rewardSupplier;
        }

        public Item rewardItem() {
            return rewardSupplier.get();
        }

        public static TrialRelic byId(String id) {
            String low = id.toLowerCase(Locale.ROOT);
            for (TrialRelic r : values()) {
                if (r.id.equals(low)) {
                    return r;
                }
            }
            return null;
        }
    }

    public static final class TrialState {
        public boolean initialized;
        public boolean built;
        public int x;
        public int y;
        public int z;
        public boolean claimed;
        public String claimedBy;

        public static final Codec<TrialState> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.BOOL.optionalFieldOf("initialized", false).forGetter(s -> s.initialized),
                Codec.BOOL.optionalFieldOf("built", false).forGetter(s -> s.built),
                Codec.INT.optionalFieldOf("x", 0).forGetter(s -> s.x),
                Codec.INT.optionalFieldOf("y", 72).forGetter(s -> s.y),
                Codec.INT.optionalFieldOf("z", 0).forGetter(s -> s.z),
                Codec.BOOL.optionalFieldOf("claimed", false).forGetter(s -> s.claimed),
                Codec.STRING.optionalFieldOf("claimed_by", "").forGetter(s -> s.claimedBy)
        ).apply(inst, TrialState::new));

        public TrialState() {
            this(false, false, 0, 72, 0, false, "");
        }

        public TrialState(boolean initialized, boolean built, int x, int y, int z, boolean claimed, String claimedBy) {
            this.initialized = initialized;
            this.built = built;
            this.x = x;
            this.y = y;
            this.z = z;
            this.claimed = claimed;
            this.claimedBy = claimedBy == null ? "" : claimedBy;
        }

        public BlockPos altarPos() {
            return new BlockPos(x, y, z);
        }
    }

    private final Map<TrialRelic, TrialState> states = new EnumMap<>(TrialRelic.class);

    public static final Codec<SuperWeaponTrialData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.unboundedMap(Codec.STRING, TrialState.CODEC)
                    .optionalFieldOf("trials", Map.of())
                    .forGetter(SuperWeaponTrialData::serializeMap)
    ).apply(inst, SuperWeaponTrialData::new));

    public static final SavedDataType<SuperWeaponTrialData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(HorizonCoreMod.MODID, "super_weapon_trials"),
            SuperWeaponTrialData::new,
            CODEC
    );

    public SuperWeaponTrialData() {
        for (TrialRelic relic : TrialRelic.values()) {
            states.put(relic, new TrialState());
        }
    }

    private SuperWeaponTrialData(Map<String, TrialState> loaded) {
        this();
        for (Map.Entry<String, TrialState> e : loaded.entrySet()) {
            TrialRelic r = TrialRelic.byId(e.getKey());
            if (r != null) {
                states.put(r, e.getValue());
            }
        }
    }

    private Map<String, TrialState> serializeMap() {
        Map<String, TrialState> out = new HashMap<>();
        for (Map.Entry<TrialRelic, TrialState> e : states.entrySet()) {
            out.put(e.getKey().id, e.getValue());
        }
        return out;
    }

    public static SuperWeaponTrialData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(TYPE);
    }

    public TrialState getState(TrialRelic relic) {
        return states.computeIfAbsent(relic, k -> new TrialState());
    }

    /**
     * Deterministically seeds unique Trial coordinates per world across Overworld, Nether & The End.
     */
    public void ensureInitialized(long worldSeed) {
        boolean changed = false;
        Random rng = new Random(worldSeed ^ 0x5A3F19C27B11L);

        // 1. Overworld: Sky Spire of the Aether (900..1350 blocks from origin)
        TrialState aether = getState(TrialRelic.AETHER);
        if (!aether.initialized) {
            double ang = rng.nextDouble() * Math.PI * 2.0D;
            double dist = 900.0D + rng.nextDouble() * 450.0D;
            aether.x = (int) Math.round(Math.cos(ang) * dist);
            aether.y = 80;
            aether.z = (int) Math.round(Math.sin(ang) * dist);
            aether.initialized = true;
            changed = true;
        }

        // 2. Nether: Obsidian Citadel of Ruin (420..760 blocks from origin, Y=72)
        TrialState wither = getState(TrialRelic.WITHER);
        if (!wither.initialized) {
            double ang = rng.nextDouble() * Math.PI * 2.0D;
            double dist = 420.0D + rng.nextDouble() * 340.0D;
            wither.x = (int) Math.round(Math.cos(ang) * dist);
            wither.y = 72;
            wither.z = (int) Math.round(Math.sin(ang) * dist);
            wither.initialized = true;
            changed = true;
        }

        // 3. The End: Void Singularity Sanctum (outer End islands 1150..1450 blocks, Y=74)
        double endBaseAngle = rng.nextDouble() * Math.PI * 2.0D;
        TrialState pearl = getState(TrialRelic.PEARL);
        if (!pearl.initialized) {
            double dist = 1150.0D + rng.nextDouble() * 300.0D;
            pearl.x = (int) Math.round(Math.cos(endBaseAngle) * dist);
            pearl.y = 74;
            pearl.z = (int) Math.round(Math.sin(endBaseAngle) * dist);
            pearl.initialized = true;
            changed = true;
        }

        // 4. The End: Orbital Command Spire (opposite quadrant, 1450..1800 blocks, Y=78)
        TrialState orbital = getState(TrialRelic.ORBITAL);
        if (!orbital.initialized) {
            double ang = endBaseAngle + Math.PI + (rng.nextDouble() - 0.5D) * 0.6D;
            double dist = 1450.0D + rng.nextDouble() * 350.0D;
            orbital.x = (int) Math.round(Math.cos(ang) * dist);
            orbital.y = 78;
            orbital.z = (int) Math.round(Math.sin(ang) * dist);
            orbital.initialized = true;
            changed = true;
        }

        if (changed) {
            this.setDirty();
        }
    }

    public void markBuilt(TrialRelic relic, BlockPos altarPos) {
        TrialState s = getState(relic);
        s.built = true;
        s.x = altarPos.getX();
        s.y = altarPos.getY();
        s.z = altarPos.getZ();
        this.setDirty();
    }

    public void markClaimed(TrialRelic relic, String playerName) {
        TrialState s = getState(relic);
        s.claimed = true;
        s.claimedBy = playerName;
        this.setDirty();
    }

    public void resetClaim(TrialRelic relic) {
        TrialState s = getState(relic);
        s.claimed = false;
        s.claimedBy = "";
        this.setDirty();
    }
}
