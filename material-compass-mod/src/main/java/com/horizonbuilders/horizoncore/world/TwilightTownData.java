package com.horizonbuilders.horizoncore.world;

import com.horizonbuilders.horizoncore.HorizonCoreMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Per-world persistence for the Twilight Town starting hub & first-join Horizon Codex delivery.
 */
public class TwilightTownData extends SavedData {
    private boolean generated;
    private int originX;
    private int originY;
    private int originZ;
    private final Set<String> welcomedPlayers;

    public static final Codec<TwilightTownData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("generated", false).forGetter(d -> d.generated),
            Codec.INT.optionalFieldOf("origin_x", 0).forGetter(d -> d.originX),
            Codec.INT.optionalFieldOf("origin_y", 64).forGetter(d -> d.originY),
            Codec.INT.optionalFieldOf("origin_z", 0).forGetter(d -> d.originZ),
            Codec.STRING.listOf().optionalFieldOf("welcomed_players", List.of()).forGetter(d -> new ArrayList<>(d.welcomedPlayers))
    ).apply(instance, TwilightTownData::new));

    public static final SavedDataType<TwilightTownData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(HorizonCoreMod.MODID, "twilight_town"),
            TwilightTownData::new,
            CODEC
    );

    public TwilightTownData() {
        this(false, 0, 64, 0, List.of());
    }

    private TwilightTownData(boolean generated, int originX, int originY, int originZ, List<String> welcomed) {
        this.generated = generated;
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
        this.welcomedPlayers = new HashSet<>(welcomed);
    }

    public static TwilightTownData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(TYPE);
    }

    public boolean isGenerated() {
        return generated;
    }

    public BlockPos getOrigin() {
        return new BlockPos(originX, originY, originZ);
    }

    public BlockPos getSpawnPos() {
        return new BlockPos(originX, originY + 1, originZ + 5);
    }

    public void setGenerated(BlockPos origin) {
        this.generated = true;
        this.originX = origin.getX();
        this.originY = origin.getY();
        this.originZ = origin.getZ();
        this.setDirty();
    }

    public boolean hasWelcomed(UUID uuid) {
        return welcomedPlayers.contains(uuid.toString());
    }

    public void markWelcomed(UUID uuid) {
        if (welcomedPlayers.add(uuid.toString())) {
            this.setDirty();
        }
    }
}
