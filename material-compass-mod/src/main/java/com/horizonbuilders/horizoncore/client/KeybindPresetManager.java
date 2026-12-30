package com.horizonbuilders.horizoncore.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.horizonbuilders.horizoncore.HorizonConfig;
import com.horizonbuilders.horizoncore.HorizonCoreMod;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.CommandDispatcher;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;

/**
 * Applies the curated Horizon Builders conflict-free keybind preset once per presetVersion
 * (preserving all player video/audio settings and subsequent manual rebinds), syncs Kuma-managed
 * bindings (Crafting Tweaks / Inventory Essentials) when present, and provides the /horizonkeys
 * client command for live auditing and on-demand re-application.
 */
@OnlyIn(Dist.CLIENT)
public final class KeybindPresetManager {
    private static final String PRESET_FILE_NAME = "horizon-keybinds.json";
    private static final String STATE_FILE_NAME = "horizoncore-keybind-preset-state.json";
    private static final String EMBEDDED_PRESET_PATH = "/assets/horizoncore/default_keybinds.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static boolean startupChecked = false;

    private record PresetData(int version, String description, Map<String, String> keybinds, String sourceLabel) {}

    private record ApplyResult(int presetVersion, int updatedCount, int skippedMissing, int invalidCount, String sourceLabel) {}

    /**
     * Called on ClientTickEvent.Pre; executes exactly once after all mods have registered their
     * KeyMappings and Minecraft Options has loaded options.txt.
     */
    public static void checkAndApplyOnStartup() {
        if (startupChecked) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.options == null || mc.options.keyMappings == null || mc.options.keyMappings.length == 0) {
            return;
        }
        startupChecked = true;

        if (!HorizonConfig.AUTO_APPLY_KEYBIND_PRESET.get()) {
            HorizonCoreMod.LOGGER.info("[HorizonCore] Keybind preset auto-apply disabled by config.");
            return;
        }

        PresetData preset = loadPreset();
        if (preset == null || preset.keybinds().isEmpty()) {
            return;
        }

        int appliedVersion = readAppliedVersion();
        if (appliedVersion >= preset.version()) {
            return;
        }

        ApplyResult result = applyPreset(mc, preset);
        writeAppliedVersion(preset.version());
        HorizonCoreMod.LOGGER.info(
                "[HorizonCore] Applied Horizon Builders conflict-free keybind preset v{} from {} ({} bindings updated, {} optional mods not present, {} invalid).",
                result.presetVersion(), result.sourceLabel(), result.updatedCount(), result.skippedMissing(), result.invalidCount()
        );
    }

    @SubscribeEvent
    public void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(
                Commands.literal("horizonkeys")
                        .executes(ctx -> runInfo(ctx.getSource()))
                        .then(Commands.literal("info").executes(ctx -> runInfo(ctx.getSource())))
                        .then(Commands.literal("apply").executes(ctx -> runApply(ctx.getSource())))
                        .then(Commands.literal("audit").executes(ctx -> runAudit(ctx.getSource())))
        );
    }

    private static int runInfo(CommandSourceStack source) {
        PresetData preset = loadPreset();
        int applied = readAppliedVersion();
        if (preset == null) {
            source.sendFailure(Component.literal("Could not load Horizon Builders keybind preset."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("=== Horizon Builders Keybind Preset ===")
                .withStyle(ChatFormatting.GOLD), false);
        source.sendSuccess(() -> Component.literal(
                "Preset v" + preset.version() + " (" + preset.keybinds().size() + " curated entries, source: " + preset.sourceLabel()
                        + ") | Applied version: v" + applied)
                .withStyle(ChatFormatting.AQUA), false);
        source.sendSuccess(() -> Component.literal(
                "Commands: /horizonkeys audit (check live conflicts) | /horizonkeys apply (re-apply conflict-free layout)")
                .withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int runApply(CommandSourceStack source) {
        Minecraft mc = Minecraft.getInstance();
        PresetData preset = loadPreset();
        if (mc == null || mc.options == null || preset == null) {
            source.sendFailure(Component.literal("Unable to load Horizon Builders keybind preset."));
            return 0;
        }
        ApplyResult result = applyPreset(mc, preset);
        writeAppliedVersion(preset.version());
        source.sendSuccess(() -> Component.literal(
                "Applied Horizon Builders conflict-free keybind preset v" + result.presetVersion()
                        + " (" + result.updatedCount() + " bindings updated, saved to options.txt).")
                .withStyle(ChatFormatting.GREEN), false);
        source.sendSuccess(() -> Component.literal(
                "Run /horizonkeys audit to verify live keybind conflicts.")
                .withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int runAudit(CommandSourceStack source) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.options == null) {
            return 0;
        }
        KeyMapping[] mappings = mc.options.keyMappings;
        List<String> realConflicts = new ArrayList<>();
        int sharedShiftCtrl = 0;

        for (int i = 0; i < mappings.length; i++) {
            KeyMapping a = mappings[i];
            if (a.isUnbound()) {
                continue;
            }
            for (int j = i + 1; j < mappings.length; j++) {
                KeyMapping b = mappings[j];
                if (b.isUnbound()) {
                    continue;
                }
                if (!contextsOverlap(a.getKeyConflictContext(), b.getKeyConflictContext())) {
                    continue;
                }
                boolean sameKey = a.getKey().equals(b.getKey());
                boolean sameMod = a.getKeyModifier() == b.getKeyModifier();
                boolean inGameOverlap = a.getKeyConflictContext().conflicts(KeyConflictContext.IN_GAME)
                        && b.getKeyConflictContext().conflicts(KeyConflictContext.IN_GAME);
                boolean noneClash = sameKey && inGameOverlap
                        && (a.getKeyModifier() == KeyModifier.NONE || b.getKeyModifier() == KeyModifier.NONE);

                if (sameKey && (sameMod || noneClash)) {
                    // Track intentional shared Sneak (Left Shift) / Sprint (Left Ctrl) hold-modifiers separately
                    int code = a.getKey().getValue();
                    if (a.getKey().getType() == InputConstants.Type.KEYBOARD
                            && (code == InputConstants.KEY_LSHIFT || code == InputConstants.KEY_LCONTROL)
                            && a.getKeyModifier() == KeyModifier.NONE
                            && b.getKeyModifier() == KeyModifier.NONE) {
                        sharedShiftCtrl++;
                        continue;
                    }
                    String keyText = a.getTranslatedKeyMessage().getString();
                    realConflicts.add(keyText + ": " + a.getDisplayName().getString()
                            + " (" + a.getName() + ") <-> " + b.getDisplayName().getString()
                            + " (" + b.getName() + ")");
                }
            }
        }

        if (realConflicts.isEmpty()) {
            final int holdPairs = sharedShiftCtrl;
            source.sendSuccess(() -> Component.literal(
                    "Horizon Keybind Audit: 0 conflicting keybind pairs across " + mappings.length
                            + " registered keys! (" + holdPairs + " intentional Shift/Ctrl hold-modifier pairs)")
                    .withStyle(ChatFormatting.GREEN), false);
        } else {
            source.sendSuccess(() -> Component.literal(
                    "Horizon Keybind Audit: Found " + realConflicts.size() + " conflicting pair(s) across "
                            + mappings.length + " registered keys:")
                    .withStyle(ChatFormatting.YELLOW), false);
            int shown = Math.min(realConflicts.size(), 15);
            for (int k = 0; k < shown; k++) {
                final String line = " • " + realConflicts.get(k);
                source.sendSuccess(() -> Component.literal(line).withStyle(ChatFormatting.GOLD), false);
            }
            if (realConflicts.size() > shown) {
                final int more = realConflicts.size() - shown;
                source.sendSuccess(() -> Component.literal(
                        " ... and " + more + " more. Run /horizonkeys apply to restore the conflict-free preset.")
                        .withStyle(ChatFormatting.GRAY), false);
            }
        }
        return 1;
    }

    private static boolean contextsOverlap(IKeyConflictContext a, IKeyConflictContext b) {
        return a.conflicts(b) || b.conflicts(a);
    }

    private static ApplyResult applyPreset(Minecraft mc, PresetData preset) {
        Map<String, KeyMapping> byName = new LinkedHashMap<>();
        for (KeyMapping km : mc.options.keyMappings) {
            byName.put(km.getName(), km);
        }

        int updated = 0;
        int missing = 0;
        int invalid = 0;

        for (Map.Entry<String, String> entry : preset.keybinds().entrySet()) {
            String keyId = entry.getKey();
            String spec = entry.getValue();
            KeyMapping km = byName.get(keyId);
            if (km == null) {
                missing++;
                continue;
            }
            try {
                ParsedBinding parsed = parseBinding(spec);
                km.setKeyModifierAndCode(parsed.modifier(), parsed.key());
                syncKumaBindingIfManaged(km, parsed.key(), parsed.modifier());
                updated++;
            } catch (Exception e) {
                invalid++;
                HorizonCoreMod.LOGGER.warn("[HorizonCore] Invalid keybind spec '{}' for '{}': {}", spec, keyId, e.getMessage());
            }
        }

        KeyMapping.resetMapping();
        mc.options.save();
        return new ApplyResult(preset.version(), updated, missing, invalid, preset.sourceLabel());
    }

    private record ParsedBinding(InputConstants.Key key, KeyModifier modifier) {}

    private static ParsedBinding parseBinding(String spec) {
        String trimmed = spec == null ? "" : spec.trim();
        if (trimmed.isEmpty() || trimmed.equalsIgnoreCase("key.keyboard.unknown") || trimmed.equalsIgnoreCase("UNKNOWN")) {
            return new ParsedBinding(InputConstants.UNKNOWN, KeyModifier.NONE);
        }

        String keyName = trimmed;
        KeyModifier modifier = KeyModifier.NONE;
        int colonIdx = trimmed.indexOf(':');
        if (colonIdx >= 0) {
            keyName = trimmed.substring(0, colonIdx).trim();
            String modStr = trimmed.substring(colonIdx + 1).trim().toUpperCase(Locale.ROOT);
            modifier = KeyModifier.valueFromString(modStr);
        }

        InputConstants.Key key = keyName.equals("key.keyboard.unknown")
                ? InputConstants.UNKNOWN
                : InputConstants.getKey(keyName);
        if (key.equals(InputConstants.UNKNOWN)) {
            modifier = KeyModifier.NONE;
        }
        return new ParsedBinding(key, modifier);
    }

    /**
     * Kuma API (used by Crafting Tweaks & Inventory Essentials) stores its own modifier metadata
     * on managed KeyMappings. Sync it via optional reflection when Kuma is loaded.
     */
    private static void syncKumaBindingIfManaged(KeyMapping km, InputConstants.Key key, KeyModifier neoModifier) {
        try {
            Class<?> kumaInterface = Class.forName("net.blay09.mods.kuma.api.KumaKeyMapping");
            if (!kumaInterface.isInstance(km)) {
                return;
            }
            Method isManaged = kumaInterface.getMethod("kuma$isManaged");
            if (!Boolean.TRUE.equals(isManaged.invoke(km))) {
                return;
            }
            Method getManaged = kumaInterface.getMethod("kuma$getManagedKeyMapping");
            Object managed = getManaged.invoke(km);
            if (managed == null) {
                return;
            }

            Class<?> kumaKeyModifiersClass = Class.forName("net.blay09.mods.kuma.api.KeyModifiers");
            Class<?> kumaKeyModifierEnum = Class.forName("net.blay09.mods.kuma.api.KeyModifier");
            Object kumaModifiers;
            if (neoModifier == KeyModifier.NONE) {
                kumaModifiers = kumaKeyModifiersClass.getMethod("none").invoke(null);
            } else {
                String enumName = switch (neoModifier) {
                    case SHIFT -> "SHIFT";
                    case CONTROL, CONTROL_OR_COMMAND -> "CONTROL";
                    case ALT -> "ALT";
                    case NONE -> null;
                };
                Object enumVal = Enum.valueOf(kumaKeyModifierEnum.asSubclass(Enum.class), enumName);
                Object arr = Array.newInstance(kumaKeyModifierEnum, 1);
                Array.set(arr, 0, enumVal);
                kumaModifiers = kumaKeyModifiersClass.getMethod("of", arr.getClass()).invoke(null, arr);
            }

            Class<?> inputBindingClass = Class.forName("net.blay09.mods.kuma.api.InputBinding");
            Object binding = inputBindingClass.getMethod("of", InputConstants.Key.class, kumaKeyModifiersClass)
                    .invoke(null, key, kumaModifiers);
            managed.getClass().getMethod("setBinding", inputBindingClass).invoke(managed, binding);

            Object storage = managed.getClass().getMethod("getStorage").invoke(managed);
            if (storage != null) {
                Class<?> managedIface = Class.forName("net.blay09.mods.kuma.api.ManagedKeyMapping");
                storage.getClass().getMethod("saveKeyMapping", managedIface).invoke(storage, managed);
            }
        } catch (ClassNotFoundException ignored) {
            // Kuma not installed — standard NeoForge KeyMapping update is sufficient.
        } catch (Exception e) {
            HorizonCoreMod.LOGGER.debug("[HorizonCore] Skipped optional Kuma keybind sync for {}: {}", km.getName(), e.getMessage());
        }
    }

    private static PresetData loadPreset() {
        Path configFile = FMLPaths.CONFIGDIR.get().resolve(PRESET_FILE_NAME);
        if (Files.isRegularFile(configFile)) {
            try {
                String json = Files.readString(configFile, StandardCharsets.UTF_8);
                return parsePresetJson(json, "config/" + PRESET_FILE_NAME);
            } catch (Exception e) {
                HorizonCoreMod.LOGGER.warn("[HorizonCore] Failed reading {}: {}. Falling back to embedded preset.", configFile, e.getMessage());
            }
        }

        try (InputStream is = KeybindPresetManager.class.getResourceAsStream(EMBEDDED_PRESET_PATH)) {
            if (is != null) {
                try (InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                    JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                    return parsePresetObject(root, "embedded horizoncore preset");
                }
            }
        } catch (Exception e) {
            HorizonCoreMod.LOGGER.warn("[HorizonCore] Failed reading embedded keybind preset: {}", e.getMessage());
        }
        return null;
    }

    private static PresetData parsePresetJson(String json, String sourceLabel) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        return parsePresetObject(root, sourceLabel);
    }

    private static PresetData parsePresetObject(JsonObject root, String sourceLabel) {
        int version = root.has("presetVersion") ? root.get("presetVersion").getAsInt() : 1;
        String desc = root.has("description") ? root.get("description").getAsString() : "";
        Map<String, String> map = new LinkedHashMap<>();
        if (root.has("keybinds") && root.get("keybinds").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("keybinds").entrySet()) {
                if (e.getValue().isJsonPrimitive()) {
                    map.put(e.getKey(), e.getValue().getAsString());
                }
            }
        }
        return new PresetData(version, desc, map, sourceLabel);
    }

    private static int readAppliedVersion() {
        Path stateFile = FMLPaths.CONFIGDIR.get().resolve(STATE_FILE_NAME);
        if (!Files.isRegularFile(stateFile)) {
            return 0;
        }
        try {
            JsonObject obj = JsonParser.parseString(Files.readString(stateFile, StandardCharsets.UTF_8)).getAsJsonObject();
            return obj.has("appliedPresetVersion") ? obj.get("appliedPresetVersion").getAsInt() : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private static void writeAppliedVersion(int version) {
        Path stateFile = FMLPaths.CONFIGDIR.get().resolve(STATE_FILE_NAME);
        JsonObject obj = new JsonObject();
        obj.addProperty("appliedPresetVersion", version);
        obj.addProperty("note", "Managed by Horizon Pack Core. Delete this file or run /horizonkeys apply to re-apply the conflict-free keybind preset.");
        try {
            Files.createDirectories(stateFile.getParent());
            Files.writeString(stateFile, GSON.toJson(obj) + "\n", StandardCharsets.UTF_8);
        } catch (IOException e) {
            HorizonCoreMod.LOGGER.warn("[HorizonCore] Could not write keybind preset state file: {}", e.getMessage());
        }
    }
}
