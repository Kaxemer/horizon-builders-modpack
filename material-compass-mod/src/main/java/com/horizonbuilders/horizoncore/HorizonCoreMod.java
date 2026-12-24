package com.horizonbuilders.horizoncore;

import com.horizonbuilders.horizoncore.entity.HoverboardEntity;
import com.horizonbuilders.horizoncore.event.EnchantmentMasteryEvents;
import com.horizonbuilders.horizoncore.item.AirCellItem;
import com.horizonbuilders.horizoncore.item.HoverboardItem;
import com.horizonbuilders.horizoncore.item.HoverboardTier;
import com.horizonbuilders.horizoncore.item.KeybladeItem;
import com.horizonbuilders.horizoncore.item.KeybladeType;
import com.horizonbuilders.horizoncore.item.MasteryTomeItem;
import com.horizonbuilders.horizoncore.item.MaterialCompassItem;
import com.horizonbuilders.horizoncore.item.PaopuFruitItem;
import com.horizonbuilders.horizoncore.item.TradingHallCharterItem;
import com.mojang.logging.LogUtils;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

@Mod(HorizonCoreMod.MODID)
public class HorizonCoreMod {
    public static final String MODID = "horizoncore";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredItem<MaterialCompassItem> MATERIAL_COMPASS = ITEMS.registerItem(
            "material_compass",
            MaterialCompassItem::new,
            props -> props.stacksTo(1).rarity(Rarity.UNCOMMON)
    );

    public static final DeferredItem<HoverboardItem> BLUE_STAR_BOARD = ITEMS.registerItem(
            "blue_star_board",
            props -> new HoverboardItem(HoverboardTier.BLUE_STAR, props),
            props -> props.stacksTo(1).rarity(Rarity.UNCOMMON)
    );

    public static final DeferredItem<HoverboardItem> AMETHYST_SURGE_BOARD = ITEMS.registerItem(
            "amethyst_surge_board",
            props -> new HoverboardItem(HoverboardTier.AMETHYST_SURGE, props),
            props -> props.stacksTo(1).rarity(Rarity.RARE)
    );

    public static final DeferredItem<HoverboardItem> HYPER_NOVA_BOARD = ITEMS.registerItem(
            "hyper_nova_board",
            props -> new HoverboardItem(HoverboardTier.HYPER_NOVA, props),
            props -> props.stacksTo(1).rarity(Rarity.EPIC).fireResistant()
    );

    public static final DeferredItem<AirCellItem> AIR_CELL = ITEMS.registerItem(
            "air_cell",
            AirCellItem::new,
            props -> props.stacksTo(16).rarity(Rarity.COMMON)
    );

    public static final DeferredItem<TradingHallCharterItem> TRADING_HALL_CHARTER = ITEMS.registerItem(
            "trading_hall_charter",
            TradingHallCharterItem::new,
            props -> props.stacksTo(1).rarity(Rarity.RARE)
    );

    public static final DeferredItem<MasteryTomeItem> MASTERY_TOME = ITEMS.registerItem(
            "mastery_tome",
            MasteryTomeItem::new,
            props -> props.stacksTo(16)
                    .rarity(Rarity.RARE)
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
    );

    // Kingdom Hearts Keyblade & Synthesis Suite
    public static final DeferredItem<KeybladeItem> KINGDOM_KEY = ITEMS.registerItem(
            "kingdom_key",
            props -> new KeybladeItem(KeybladeType.KINGDOM_KEY, props),
            props -> props.rarity(Rarity.UNCOMMON)
    );

    public static final DeferredItem<KeybladeItem> OATHKEEPER = ITEMS.registerItem(
            "oathkeeper",
            props -> new KeybladeItem(KeybladeType.OATHKEEPER, props),
            props -> props.rarity(Rarity.RARE)
    );

    public static final DeferredItem<KeybladeItem> OBLIVION = ITEMS.registerItem(
            "oblivion",
            props -> new KeybladeItem(KeybladeType.OBLIVION, props),
            props -> props.rarity(Rarity.RARE).fireResistant()
    );

    public static final DeferredItem<KeybladeItem> ULTIMA_WEAPON = ITEMS.registerItem(
            "ultima_weapon",
            props -> new KeybladeItem(KeybladeType.ULTIMA_WEAPON, props),
            props -> props.rarity(Rarity.EPIC)
                    .fireResistant()
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
    );

    public static final DeferredItem<Item> ORICHALCUM_PLUS = ITEMS.registerItem(
            "orichalcum_plus",
            Item::new,
            props -> props.stacksTo(16)
                    .rarity(Rarity.EPIC)
                    .fireResistant()
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
    );

    public static final DeferredItem<PaopuFruitItem> PAOPU_FRUIT = ITEMS.registerItem(
            "paopu_fruit",
            PaopuFruitItem::new,
            props -> props.stacksTo(16).rarity(Rarity.RARE)
    );

    public static final DeferredHolder<EntityType<?>, EntityType<HoverboardEntity>> HOVERBOARD_ENTITY =
            ENTITIES.registerEntityType(
                    "hoverboard",
                    HoverboardEntity::new,
                    MobCategory.MISC,
                    builder -> builder
                            .sized(1.05F, 0.48F)
                            .eyeHeight(0.32F)
                            .clientTrackingRange(10)
                            .updateInterval(2)
            );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> HORIZON_TAB = CREATIVE_TABS.register(
            "horizon_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.horizoncore"))
                    .withTabsBefore(CreativeModeTabs.TOOLS_AND_UTILITIES)
                    .icon(() -> MATERIAL_COMPASS.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(MATERIAL_COMPASS.get());
                        output.accept(TRADING_HALL_CHARTER.get());
                        output.accept(MASTERY_TOME.get());
                        output.accept(KINGDOM_KEY.get());
                        output.accept(OATHKEEPER.get());
                        output.accept(OBLIVION.get());
                        output.accept(ULTIMA_WEAPON.get());
                        output.accept(ORICHALCUM_PLUS.get());
                        output.accept(PAOPU_FRUIT.get());
                        output.accept(BLUE_STAR_BOARD.get());
                        output.accept(AMETHYST_SURGE_BOARD.get());
                        output.accept(HYPER_NOVA_BOARD.get());
                        output.accept(AIR_CELL.get());
                    })
                    .build()
    );

    public HorizonCoreMod(IEventBus modEventBus, ModContainer modContainer) {
        ITEMS.register(modEventBus);
        ENTITIES.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::onAddPackFinders);
        NeoForge.EVENT_BUS.register(new EnchantmentMasteryEvents());
        modContainer.registerConfig(ModConfig.Type.LOCAL, HorizonConfig.SPEC);
        LOGGER.info("Horizon Pack Core loaded: Material Compass + Trading Hall Charter + Enchantment Mastery + Keyblades + Extreme Gear Hoverboards + Compat Fixes");
    }

    private void onAddPackFinders(AddPackFindersEvent event) {
        event.addPackFinders(
                Identifier.fromNamespaceAndPath(MODID, "datapacks/compat_fixes"),
                PackType.SERVER_DATA,
                Component.literal("Horizon Builders Compatibility Fixes"),
                PackSource.BUILT_IN,
                true,
                Pack.Position.TOP
        );
    }

    public static Item getBoardItemForTier(HoverboardTier tier) {
        return switch (tier) {
            case BLUE_STAR -> BLUE_STAR_BOARD.get();
            case AMETHYST_SURGE -> AMETHYST_SURGE_BOARD.get();
            case HYPER_NOVA -> HYPER_NOVA_BOARD.get();
        };
    }
}
