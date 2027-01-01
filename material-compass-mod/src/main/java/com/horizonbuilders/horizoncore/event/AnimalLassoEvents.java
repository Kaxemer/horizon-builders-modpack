package com.horizonbuilders.horizoncore.event;

import com.horizonbuilders.horizoncore.item.AnimalLassoItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Intercepts Right-Click on animals while holding an empty Golden Animal Lasso so mobs with
 * custom interact handlers (Horses, Wolves, Cats, Cows, Sheep, etc.) are captured reliably on 1 click!
 */
public class AnimalLassoEvents {
    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack held = event.getItemStack();
        if (!(held.getItem() instanceof AnimalLassoItem)) {
            return;
        }
        if (!(event.getTarget() instanceof LivingEntity target)) {
            return;
        }
        if (event.getLevel().isClientSide()) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        if (event.getLevel() instanceof ServerLevel sl && event.getEntity() instanceof ServerPlayer sp) {
            boolean captured = AnimalLassoItem.tryCapture(sl, sp, held, target);
            event.setCanceled(true);
            event.setCancellationResult(captured ? InteractionResult.SUCCESS : InteractionResult.FAIL);
        }
    }
}
