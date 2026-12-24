package com.horizonbuilders.horizoncore.client;

import com.horizonbuilders.horizoncore.HorizonCoreMod;
import com.horizonbuilders.horizoncore.entity.HoverboardEntity;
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
        modEventBus.addListener(this::registerRenderers);
        modEventBus.addListener(hoverboardRiderClient::onRegisterRenderStateModifiers);
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(new EnchantmentMasteryClient());
        NeoForge.EVENT_BUS.register(hoverboardRiderClient);
    }

    private void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(HorizonCoreMod.HOVERBOARD_ENTITY.get(), HoverboardRenderer::new);
    }

    @SubscribeEvent
    public void onClientTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && player.getVehicle() instanceof HoverboardEntity board) {
            board.setClientInput(player.input.keyPresses);
        }
    }
}
