package com.horizonbuilders.horizoncore;

import com.horizonbuilders.horizoncore.entity.HoverboardEntity;
import com.horizonbuilders.horizoncore.entity.MonkeyBallEntity;
import com.horizonbuilders.horizoncore.event.AnimalLassoEvents;
import com.horizonbuilders.horizoncore.event.ClericTradeEvents;
import com.horizonbuilders.horizoncore.event.EnchantmentMasteryEvents;
import com.horizonbuilders.horizoncore.event.KeybladeEvents;
import com.horizonbuilders.horizoncore.event.SoulslikeWeaponEvents;
import com.horizonbuilders.horizoncore.event.SuperWeaponEvents;
import com.horizonbuilders.horizoncore.event.TerraformerEvents;
import com.horizonbuilders.horizoncore.item.AetherCannonItem;
import com.horizonbuilders.horizoncore.item.AirCellItem;
import com.horizonbuilders.horizoncore.item.AnimalLassoItem;
import com.horizonbuilders.horizoncore.item.GoldenBananaItem;
import com.horizonbuilders.horizoncore.item.HorizonCodexItem;
import com.horizonbuilders.horizoncore.item.HoverboardItem;
import com.horizonbuilders.horizoncore.item.HoverboardTier;
import com.horizonbuilders.horizoncore.item.KeybladeItem;
import com.horizonbuilders.horizoncore.item.KeybladeType;
import com.horizonbuilders.horizoncore.item.LordSoulItem;
import com.horizonbuilders.horizoncore.item.MasteryTomeItem;
import com.horizonbuilders.horizoncore.item.MaterialCompassItem;
import com.horizonbuilders.horizoncore.item.MonkeyBallItem;
import com.horizonbuilders.horizoncore.item.MonkeyBallVariant;
import com.horizonbuilders.horizoncore.item.OrbitalStrikeCannonItem;
import com.horizonbuilders.horizoncore.item.OreScannerItem;
import com.horizonbuilders.horizoncore.item.PaopuFruitItem;
import com.horizonbuilders.horizoncore.item.PastureHornItem;
import com.horizonbuilders.horizoncore.item.PearlCannonItem;
import com.horizonbuilders.horizoncore.item.SoulslikeWeaponItem;
import com.horizonbuilders.horizoncore.item.SoulslikeWeaponType;
import com.horizonbuilders.horizoncore.item.TerraformerStaffItem;
import com.horizonbuilders.horizoncore.item.TradingHallCharterItem;
import com.horizonbuilders.horizoncore.item.WitherCannonItem;
import com.horizonbuilders.horizoncore.world.SuperWeaponTrialEvents;
import com.horizonbuilders.horizoncore.world.TwilightTownEvents;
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

    public static final DeferredItem<HorizonCodexItem> HORIZON_CODEX = ITEMS.registerItem(
            "horizon_codex",
            HorizonCodexItem::new,
            props -> props.stacksTo(1).rarity(Rarity.RARE)
    );

    public static final DeferredItem<MaterialCompassItem> MATERIAL_COMPASS = ITEMS.registerItem(
            "material_compass",
            MaterialCompassItem::new,
            props -> props.stacksTo(1).rarity(Rarity.UNCOMMON)
    );

    public static final DeferredItem<OreScannerItem> PROSPECTOR_LENS = ITEMS.registerItem(
            "prospector_lens",
            OreScannerItem::new,
            props -> props.stacksTo(1).rarity(Rarity.RARE)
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

    // Super Monkey Ball Rolling Spheres & Golden Banana
    public static final DeferredItem<MonkeyBallItem> AIAI_MONKEY_BALL = ITEMS.registerItem(
            "aiai_monkey_ball",
            props -> new MonkeyBallItem(MonkeyBallVariant.AIAI, props),
            props -> props.stacksTo(1).rarity(Rarity.UNCOMMON)
    );

    public static final DeferredItem<MonkeyBallItem> MEEMEE_MONKEY_BALL = ITEMS.registerItem(
            "meemee_monkey_ball",
            props -> new MonkeyBallItem(MonkeyBallVariant.MEEMEE, props),
            props -> props.stacksTo(1).rarity(Rarity.UNCOMMON)
    );

    public static final DeferredItem<MonkeyBallItem> BABY_MONKEY_BALL = ITEMS.registerItem(
            "baby_monkey_ball",
            props -> new MonkeyBallItem(MonkeyBallVariant.BABY, props),
            props -> props.stacksTo(1).rarity(Rarity.RARE)
    );

    public static final DeferredItem<MonkeyBallItem> GONGON_MONKEY_BALL = ITEMS.registerItem(
            "gongon_monkey_ball",
            props -> new MonkeyBallItem(MonkeyBallVariant.GONGON, props),
            props -> props.stacksTo(1).rarity(Rarity.RARE)
    );

    public static final DeferredItem<GoldenBananaItem> GOLDEN_BANANA = ITEMS.registerItem(
            "golden_banana",
            GoldenBananaItem::new,
            props -> props.stacksTo(16).rarity(Rarity.UNCOMMON)
    );

    public static final DeferredItem<TradingHallCharterItem> TRADING_HALL_CHARTER = ITEMS.registerItem(
            "trading_hall_charter",
            TradingHallCharterItem::new,
            props -> props.stacksTo(1).rarity(Rarity.RARE)
    );

    public static final DeferredItem<TerraformerStaffItem> TERRAFORMER_STAFF = ITEMS.registerItem(
            "terraformer_staff",
            TerraformerStaffItem::new,
            props -> props.stacksTo(1).rarity(Rarity.RARE)
    );

    public static final DeferredItem<AnimalLassoItem> ANIMAL_LASSO = ITEMS.registerItem(
            "animal_lasso",
            AnimalLassoItem::new,
            props -> props.stacksTo(1).rarity(Rarity.UNCOMMON)
    );

    public static final DeferredItem<PastureHornItem> PASTURE_HORN = ITEMS.registerItem(
            "pasture_horn",
            PastureHornItem::new,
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

    // Endgame Reusable Super Weapons (Orbital Strike, Wither Railgun, Pearl & Mob Cannon, Aether Nova)
    public static final DeferredItem<OrbitalStrikeCannonItem> ORBITAL_STRIKE_CANNON = ITEMS.registerItem(
            "orbital_strike_cannon",
            OrbitalStrikeCannonItem::new,
            props -> props.stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .fireResistant()
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
    );

    public static final DeferredItem<WitherCannonItem> WITHER_CANNON = ITEMS.registerItem(
            "wither_cannon",
            WitherCannonItem::new,
            props -> props.stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .fireResistant()
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
    );

    public static final DeferredItem<PearlCannonItem> PEARL_CANNON = ITEMS.registerItem(
            "pearl_cannon",
            PearlCannonItem::new,
            props -> props.stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .fireResistant()
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
    );

    public static final DeferredItem<AetherCannonItem> AETHER_CANNON = ITEMS.registerItem(
            "aether_cannon",
            AetherCannonItem::new,
            props -> props.stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .fireResistant()
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
    );

    // Soulslike Boss Weapons & Lord Soul Catalyst (inspired by Marium's Soulslike Weaponry)
    public static final DeferredItem<LordSoulItem> LORD_SOUL = ITEMS.registerItem(
            "lord_soul",
            LordSoulItem::new,
            props -> props.stacksTo(16)
                    .rarity(Rarity.EPIC)
                    .fireResistant()
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
    );

    public static final DeferredItem<SoulslikeWeaponItem> MOONLIGHT_GREATSWORD = ITEMS.registerItem(
            "moonlight_greatsword",
            props -> new SoulslikeWeaponItem(SoulslikeWeaponType.MOONLIGHT_GREATSWORD, props),
            props -> props.rarity(Rarity.EPIC).fireResistant()
    );

    public static final DeferredItem<SoulslikeWeaponItem> CRUCIBLE_GREATSWORD = ITEMS.registerItem(
            "crucible_greatsword",
            props -> new SoulslikeWeaponItem(SoulslikeWeaponType.CRUCIBLE_GREATSWORD, props),
            props -> props.rarity(Rarity.EPIC).fireResistant()
    );

    public static final DeferredItem<SoulslikeWeaponItem> BLOODLUST_KATANA = ITEMS.registerItem(
            "bloodlust_katana",
            props -> new SoulslikeWeaponItem(SoulslikeWeaponType.BLOODLUST_KATANA, props),
            props -> props.rarity(Rarity.EPIC).fireResistant()
    );

    public static final DeferredItem<SoulslikeWeaponItem> DARKIN_SCYTHE = ITEMS.registerItem(
            "darkin_scythe",
            props -> new SoulslikeWeaponItem(SoulslikeWeaponType.DARKIN_SCYTHE, props),
            props -> props.rarity(Rarity.EPIC).fireResistant()
    );

    public static final DeferredItem<SoulslikeWeaponItem> STORMBREAKER_HAMMER = ITEMS.registerItem(
            "stormbreaker_hammer",
            props -> new SoulslikeWeaponItem(SoulslikeWeaponType.STORMBREAKER_HAMMER, props),
            props -> props.rarity(Rarity.EPIC).fireResistant()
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

    public static final DeferredHolder<EntityType<?>, EntityType<MonkeyBallEntity>> MONKEY_BALL_ENTITY =
            ENTITIES.registerEntityType(
                    "monkey_ball",
                    MonkeyBallEntity::new,
                    MobCategory.MISC,
                    builder -> builder
                            .sized(1.56F, 1.56F)
                            .eyeHeight(1.05F)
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
                        output.accept(HORIZON_CODEX.get());
                        output.accept(MATERIAL_COMPASS.get());
                        output.accept(PROSPECTOR_LENS.get());
                        output.accept(TRADING_HALL_CHARTER.get());
                        output.accept(TERRAFORMER_STAFF.get());
                        output.accept(ANIMAL_LASSO.get());
                        output.accept(PASTURE_HORN.get());
                        output.accept(MASTERY_TOME.get());
                        output.accept(ORBITAL_STRIKE_CANNON.get());
                        output.accept(WITHER_CANNON.get());
                        output.accept(PEARL_CANNON.get());
                        output.accept(AETHER_CANNON.get());
                        output.accept(LORD_SOUL.get());
                        output.accept(MOONLIGHT_GREATSWORD.get());
                        output.accept(CRUCIBLE_GREATSWORD.get());
                        output.accept(BLOODLUST_KATANA.get());
                        output.accept(DARKIN_SCYTHE.get());
                        output.accept(STORMBREAKER_HAMMER.get());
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
                        output.accept(AIAI_MONKEY_BALL.get());
                        output.accept(MEEMEE_MONKEY_BALL.get());
                        output.accept(BABY_MONKEY_BALL.get());
                        output.accept(GONGON_MONKEY_BALL.get());
                        output.accept(GOLDEN_BANANA.get());
                    })
                    .build()
    );

    public HorizonCoreMod(IEventBus modEventBus, ModContainer modContainer) {
        ITEMS.register(modEventBus);
        ENTITIES.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::onAddPackFinders);
        NeoForge.EVENT_BUS.register(new AnimalLassoEvents());
        NeoForge.EVENT_BUS.register(new ClericTradeEvents());
        NeoForge.EVENT_BUS.register(new EnchantmentMasteryEvents());
        NeoForge.EVENT_BUS.register(new KeybladeEvents());
        NeoForge.EVENT_BUS.register(new SoulslikeWeaponEvents());
        NeoForge.EVENT_BUS.register(new TwilightTownEvents());
        NeoForge.EVENT_BUS.register(new SuperWeaponEvents());
        NeoForge.EVENT_BUS.register(new SuperWeaponTrialEvents());
        NeoForge.EVENT_BUS.register(new TerraformerEvents());
        modContainer.registerConfig(ModConfig.Type.LOCAL, HorizonConfig.SPEC);
        LOGGER.info("Horizon Pack Core loaded: Expanded Twilight Town (Animals & Crops) + Full Trading Halls + Guaranteed Cleric XP Bottles + Golden Animal Lasso & Pasture Horn + Gaia's Terraformer Staff + Mekanism Chemistry Codex + Super Weapons + Soulslike Boss Weapons + Keyblades + Extreme Gear Hoverboards + Super Monkey Balls + Compat Fixes");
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

    public static Item getMonkeyBallItemForVariant(MonkeyBallVariant variant) {
        return switch (variant) {
            case AIAI -> AIAI_MONKEY_BALL.get();
            case MEEMEE -> MEEMEE_MONKEY_BALL.get();
            case BABY -> BABY_MONKEY_BALL.get();
            case GONGON -> GONGON_MONKEY_BALL.get();
        };
    }
}
