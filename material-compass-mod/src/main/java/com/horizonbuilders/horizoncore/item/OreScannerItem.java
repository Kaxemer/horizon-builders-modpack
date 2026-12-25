package com.horizonbuilders.horizoncore.item;

import com.horizonbuilders.horizoncore.HorizonConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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

/**
 * Prospector's Ore Lens — Companion to the Material Compass that pulses a resonant wave
 * and highlights nearby ores directly through stone & deepslate walls with color-coded 3D outlines!
 * - Default mode: Highlights ALL nearby ores (vanilla + modded via #c:ores & ore IDs).
 * - Sneak + Right-Click any block: Attunes lens to highlight ONLY that exact block / ore family.
 * - Sneak + Right-Click in air: Cycles between All Ores and curated ore filters.
 */
public class OreScannerItem extends Item {
    public static final String MODE_ALL_ORES = "all_ores";
    private static final String TAG_FILTER = "ore_filter";
    private static final String TAG_PRESET_INDEX = "preset_index";

    public static final TagKey<Block> C_ORES_TAG =
            TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));

    private static final List<String> PRESETS = List.of(
            MODE_ALL_ORES,
            "minecraft:diamond_ore",
            "minecraft:ancient_debris",
            "minecraft:emerald_ore",
            "minecraft:gold_ore",
            "minecraft:iron_ore",
            "minecraft:redstone_ore",
            "minecraft:lapis_ore",
            "minecraft:copper_ore",
            "minecraft:coal_ore",
            "minecraft:nether_quartz_ore"
    );

    public record ScannedOre(BlockPos pos, Block block, int rgb) {}

    @FunctionalInterface
    public interface ClientHighlightHandler {
        void onScan(Level level, List<ScannedOre> ores, int durationMillis);
    }

    private static volatile ClientHighlightHandler clientHandler = (level, ores, durationMillis) -> {};

    public static void setClientHighlightHandler(ClientHighlightHandler handler) {
        clientHandler = handler;
    }

    public OreScannerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        // Sneak + Right-Click any block to lock the lens onto that specific block / ore family
        if (player.isShiftKeyDown()) {
            Level level = context.getLevel();
            Block block = level.getBlockState(context.getClickedPos()).getBlock();
            Identifier blockId = BuiltInRegistries.BLOCK.getKey(block);

            if (!level.isClientSide()) {
                ItemStack stack = context.getItemInHand();
                setFilter(stack, blockId.toString(), -1);
                level.playSound(
                        null,
                        player.blockPosition(),
                        SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.PLAYERS,
                        0.9F,
                        1.4F
                );
                player.sendOverlayMessage(
                        Component.literal("✦ Ore Lens Filter: ")
                                .withStyle(ChatFormatting.AQUA)
                                .append(block.getName().copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                                .append(Component.literal(" — Right-click to highlight").withStyle(ChatFormatting.GRAY))
                );
            }
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Sneak + Right-Click in air cycles between All Ores & curated ore presets
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                int currentIdx = getPresetIndex(stack);
                int nextIdx = (currentIdx + 1) % PRESETS.size();
                String nextFilter = PRESETS.get(nextIdx);
                setFilter(stack, nextFilter, nextIdx);

                level.playSound(
                        null,
                        player.blockPosition(),
                        SoundEvents.UI_BUTTON_CLICK.value(),
                        SoundSource.PLAYERS,
                        0.65F,
                        1.35F
                );
                Component label = MODE_ALL_ORES.equals(nextFilter)
                        ? Component.literal("All Ores (Vanilla + Modded)").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                        : resolveBlock(nextFilter).getName().copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
                player.sendOverlayMessage(
                        Component.literal("✦ Ore Lens Mode [" + (nextIdx + 1) + "/" + PRESETS.size() + "]: ")
                                .withStyle(ChatFormatting.LIGHT_PURPLE)
                                .append(label)
                );
            }
            return InteractionResult.SUCCESS;
        }

        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }

        String filter = getFilter(stack);
        int radius = HorizonConfig.ORE_LENS_SCAN_RADIUS.get();
        int maxHighlights = HorizonConfig.ORE_LENS_MAX_HIGHLIGHTS.get();
        int durationSec = HorizonConfig.ORE_LENS_DURATION_SECONDS.get();
        int cooldown = HorizonConfig.ORE_LENS_COOLDOWN_TICKS.get();

        List<ScannedOre> found = scanNearbyOres(level, player.blockPosition(), filter, radius, maxHighlights);

        if (level.isClientSide()) {
            clientHandler.onScan(level, found, durationSec * 1000);
        } else if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            player.getCooldowns().addCooldown(stack, cooldown);

            if (!found.isEmpty()) {
                int nearestDist = (int) Math.round(Math.sqrt(player.blockPosition().distSqr(found.getFirst().pos())));
                String breakdown = summarizeTopOres(found);
                sl.playSound(
                        null,
                        player.blockPosition(),
                        SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.PLAYERS,
                        1.0F,
                        1.35F
                );
                sl.playSound(
                        null,
                        player.blockPosition(),
                        SoundEvents.BEACON_ACTIVATE,
                        SoundSource.PLAYERS,
                        0.45F,
                        1.65F
                );
                sp.sendOverlayMessage(
                        Component.literal("✦ Highlighted " + found.size() + " ores (" + durationSec + "s)")
                                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                                .append(Component.literal(" • nearest " + nearestDist + "m").withStyle(ChatFormatting.WHITE))
                                .append(Component.literal(" [" + breakdown + "]").withStyle(ChatFormatting.GOLD))
                );
            } else {
                sl.playSound(
                        null,
                        player.blockPosition(),
                        SoundEvents.LODESTONE_COMPASS_LOCK,
                        SoundSource.PLAYERS,
                        0.55F,
                        0.6F
                );
                String targetLabel = MODE_ALL_ORES.equals(filter) ? "ores" : resolveBlock(filter).getName().getString();
                sp.sendOverlayMessage(
                        Component.literal("✦ No " + targetLabel + " found within " + radius + " blocks")
                                .withStyle(ChatFormatting.GRAY)
                );
            }
        }

        return InteractionResult.SUCCESS;
    }

    public static List<ScannedOre> scanNearbyOres(
            Level level,
            BlockPos origin,
            String filter,
            int radius,
            int maxHighlights
    ) {
        boolean allOres = MODE_ALL_ORES.equals(filter);
        Block targetBlock = allOres ? Blocks.AIR : resolveBlock(filter);
        Block sibling = allOres ? null : getOreFamilySibling(targetBlock);

        int minY = Math.max(level.getMinY(), origin.getY() - radius);
        int maxY = Math.min(level.getMaxY() - 1, origin.getY() + radius);
        int rSq = radius * radius;

        List<ScannedOre> matches = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int dx = -radius; dx <= radius; dx++) {
            int cx = origin.getX() + dx;
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > rSq) {
                    continue;
                }
                int cz = origin.getZ() + dz;
                if (!level.hasChunk(cx >> 4, cz >> 4)) {
                    continue;
                }
                for (int cy = minY; cy <= maxY; cy++) {
                    int dy = cy - origin.getY();
                    if (dx * dx + dy * dy + dz * dz > rSq) {
                        continue;
                    }
                    cursor.set(cx, cy, cz);
                    BlockState state = level.getBlockState(cursor);
                    if (state.isAir()) {
                        continue;
                    }
                    Block b = state.getBlock();
                    if (allOres) {
                        if (isAnyOre(state, b)) {
                            matches.add(new ScannedOre(cursor.immutable(), b, colorForOre(b)));
                        }
                    } else if (b == targetBlock || (sibling != null && b == sibling)) {
                        matches.add(new ScannedOre(cursor.immutable(), b, colorForOre(b)));
                    }
                }
            }
        }

        matches.sort(Comparator.comparingDouble(o -> origin.distSqr(o.pos())));
        if (matches.size() > maxHighlights) {
            return new ArrayList<>(matches.subList(0, maxHighlights));
        }
        return matches;
    }

    public static boolean isAnyOre(BlockState state, Block block) {
        if (state.is(C_ORES_TAG)) {
            return true;
        }
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        String path = id.getPath();
        return path.endsWith("_ore")
                || path.contains("_ore_")
                || path.equals("ancient_debris")
                || path.equals("budding_amethyst");
    }

    public static int colorForOre(Block block) {
        String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
        if (path.contains("diamond")) return 0x38F5FF;
        if (path.contains("ancient_debris") || path.contains("netherite") || path.contains("enderite")) return 0xFF5428;
        if (path.contains("emerald")) return 0x30FF68;
        if (path.contains("gold") || path.contains("topaz")) return 0xFFD438;
        if (path.contains("redstone") || path.contains("ruby") || path.contains("cinnabar")) return 0xFF3442;
        if (path.contains("lapis") || path.contains("sapphire") || path.contains("aquamarine") || path.contains("cobalt")) return 0x3B82FF;
        if (path.contains("iron") || path.contains("steel") || path.contains("titanium") || path.contains("silver")) return 0xECE0D0;
        if (path.contains("copper") || path.contains("bronze")) return 0xF08438;
        if (path.contains("coal") || path.contains("fluorite")) return 0xB8C2CC;
        if (path.contains("quartz") || path.contains("amethyst") || path.contains("ametrine") || path.contains("echo")) return 0xD89CFF;
        if (path.contains("uranium") || path.contains("jade") || path.contains("peridot")) return 0x7CFF38;
        if (path.contains("osmium") || path.contains("tin") || path.contains("lead")) return 0x5CE0FF;
        return 0xF05CFF;
    }

    private static String summarizeTopOres(List<ScannedOre> ores) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (ScannedOre ore : ores) {
            String name = ore.block().getName().getString()
                    .replace("Deepslate ", "")
                    .replace("Nether ", "")
                    .replace(" Ore", "");
            counts.merge(name, 1, Integer::sum);
        }
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(counts.entrySet());
        sorted.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        StringBuilder sb = new StringBuilder();
        int limit = Math.min(3, sorted.size());
        for (int i = 0; i < limit; i++) {
            if (i > 0) sb.append(", ");
            sb.append(sorted.get(i).getKey()).append(" ×").append(sorted.get(i).getValue());
        }
        if (sorted.size() > 3) {
            sb.append(" +").append(sorted.size() - 3).append(" more");
        }
        return sb.toString();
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

    private static Block resolveBlock(String idStr) {
        Identifier parsed = Identifier.tryParse(idStr);
        if (parsed != null && BuiltInRegistries.BLOCK.containsKey(parsed)) {
            return BuiltInRegistries.BLOCK.getValue(parsed);
        }
        return Blocks.DIAMOND_ORE;
    }

    public static String getFilter(ItemStack stack) {
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return data.copyTag().getStringOr(TAG_FILTER, MODE_ALL_ORES);
    }

    private static int getPresetIndex(ItemStack stack) {
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return data.copyTag().getIntOr(TAG_PRESET_INDEX, 0);
    }

    private static void setFilter(ItemStack stack, String filter, int presetIdx) {
        CustomData existing = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = existing.copyTag();
        tag.putString(TAG_FILTER, filter);
        tag.putInt(TAG_PRESET_INDEX, presetIdx);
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
        String filter = getFilter(stack);
        Component modeLabel = MODE_ALL_ORES.equals(filter)
                ? Component.literal("All Ores (Vanilla + Modded)").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                : resolveBlock(filter).getName().copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);

        tooltip.accept(
                Component.literal("Filter: ").withStyle(ChatFormatting.GRAY).append(modeLabel)
        );
        tooltip.accept(
                Component.literal("✦ Right-Click: Pulse X-Ray Ore Highlights Through Walls")
                        .withStyle(ChatFormatting.LIGHT_PURPLE)
        );
        tooltip.accept(
                Component.literal("Sneak + Right-Click Block: Lock to Specific Ore/Block")
                        .withStyle(ChatFormatting.DARK_GRAY)
        );
        tooltip.accept(
                Component.literal("Sneak + Right-Click Air: Cycle All Ores / Ore Presets")
                        .withStyle(ChatFormatting.DARK_GRAY)
        );
    }
}
