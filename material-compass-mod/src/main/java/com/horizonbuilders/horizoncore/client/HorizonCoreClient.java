package com.horizonbuilders.horizoncore.client;

import com.horizonbuilders.horizoncore.HorizonCoreMod;
import com.horizonbuilders.horizoncore.entity.HoverboardEntity;
import com.horizonbuilders.horizoncore.entity.MonkeyBallEntity;
import com.horizonbuilders.horizoncore.event.KeybladeEvents;
import com.horizonbuilders.horizoncore.item.HorizonCodexItem;
import com.horizonbuilders.horizoncore.item.OreScannerItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = HorizonCoreMod.MODID, dist = Dist.CLIENT)
public class HorizonCoreClient {
    public HorizonCoreClient(IEventBus modEventBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        HoverboardRiderClient hoverboardRiderClient = new HoverboardRiderClient();
        MonkeyBallRiderClient monkeyBallRiderClient = new MonkeyBallRiderClient();
        OreHighlightClient oreHighlightClient = new OreHighlightClient();
        OreScannerItem.setClientHighlightHandler(oreHighlightClient::startHighlight);
        HorizonCodexItem.setClientOpenHandler(HorizonCodexScreen::open);
        modEventBus.addListener(this::registerRenderers);
        modEventBus.addListener(hoverboardRiderClient::onRegisterRenderStateModifiers);
        modEventBus.addListener(monkeyBallRiderClient::onRegisterRenderStateModifiers);
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(new KeybindPresetManager());
        NeoForge.EVENT_BUS.register(new EnchantmentMasteryClient());
        NeoForge.EVENT_BUS.register(hoverboardRiderClient);
        NeoForge.EVENT_BUS.register(monkeyBallRiderClient);
        NeoForge.EVENT_BUS.register(oreHighlightClient);
    }

    private void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(HorizonCoreMod.HOVERBOARD_ENTITY.get(), HoverboardRenderer::new);
        event.registerEntityRenderer(HorizonCoreMod.MONKEY_BALL_ENTITY.get(), MonkeyBallRenderer::new);
    }

    @SubscribeEvent
    public void onClientTick(ClientTickEvent.Pre event) {
        KeybindPresetManager.checkAndApplyOnStartup();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null) {
            if (player.getVehicle() instanceof HoverboardEntity board) {
                board.setClientInput(player.input.keyPresses);
            } else if (player.getVehicle() instanceof MonkeyBallEntity ball) {
                ball.setClientInput(player.input.keyPresses);
            } else {
                KeybladeEvents.applyGlidePhysics(player, player.input.keyPresses.jump());
            }
        }
    }
}
