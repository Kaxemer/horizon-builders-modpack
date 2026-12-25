package com.horizonbuilders.horizoncore.client;

import com.horizonbuilders.horizoncore.item.OreScannerItem;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Client-side 3D see-through ore highlighter powered by Minecraft 26.3's native Gizmos API.
 * Renders color-coded glowing outlines + subtle translucent boxes through walls (setAlwaysOnTop),
 * pulses gently, fades out cleanly at the end of the scan, and immediately removes highlights when mined.
 */
@OnlyIn(Dist.CLIENT)
public class OreHighlightClient {
    private final List<OreScannerItem.ScannedOre> activeOres = new ArrayList<>();
    private ResourceKey<Level> activeDimension = null;
    private long expireAtMs = 0L;
    private long startedAtMs = 0L;

    public void startHighlight(Level level, List<OreScannerItem.ScannedOre> ores, int durationMillis) {
        this.activeOres.clear();
        this.activeOres.addAll(ores);
        this.activeDimension = level.dimension();
        this.startedAtMs = System.currentTimeMillis();
        this.expireAtMs = this.startedAtMs + durationMillis;
    }

    @SubscribeEvent
    public void onClientTickPost(ClientTickEvent.Post event) {
        if (activeOres.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            activeOres.clear();
            return;
        }
        if (activeDimension == null || !activeDimension.equals(mc.level.dimension())) {
            activeOres.clear();
            return;
        }

        long now = System.currentTimeMillis();
        long remaining = expireAtMs - now;
        if (remaining <= 0L) {
            activeOres.clear();
            return;
        }

        // Smooth fade-out during the final 2 seconds + gentle breathing pulse
        float fade = remaining < 2000L ? (remaining / 2000.0F) : 1.0F;
        float pulse = 0.82F + 0.18F * Mth.sin((now - startedAtMs) * 0.008F);
        int strokeAlpha = Mth.clamp(Math.round(235.0F * fade * pulse), 0, 255);
        int fillAlpha = Mth.clamp(Math.round(58.0F * fade * pulse), 0, 255);

        try (Gizmos.TemporaryCollection ignored = mc.collectPerTickGizmos()) {
            Iterator<OreScannerItem.ScannedOre> it = activeOres.iterator();
            while (it.hasNext()) {
                OreScannerItem.ScannedOre ore = it.next();
                // Immediately drop highlight if the player mined or replaced the block!
                if (mc.level.getBlockState(ore.pos()).getBlock() != ore.block()) {
                    it.remove();
                    continue;
                }
                int rgb = ore.rgb() & 0x00FFFFFF;
                int strokeArgb = (strokeAlpha << 24) | rgb;
                int fillArgb = (fillAlpha << 24) | rgb;

                Gizmos.cuboid(ore.pos(), 0.008F, GizmoStyle.strokeAndFill(strokeArgb, 2.5F, fillArgb))
                        .setAlwaysOnTop();
            }
        }
    }
}
