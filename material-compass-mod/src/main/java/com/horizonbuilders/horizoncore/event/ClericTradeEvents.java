package com.horizonbuilders.horizoncore.event;

import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Guarantees every Master-level (Level 5) Cleric ALWAYS offers Bottles o' Enchanting
 * (3 Emeralds -> 1 Bottle o' Enchanting, 12 uses) IN ADDITION TO any other Master trades
 * (such as End Remastered's Evil Eye or Nether Wart), never replacing or removing them.
 *
 * Works alongside the built-in compat_fixes TradeSet override (cleric/level_5.json) so both
 * world villagers, Trading Post, Trade Cycling, and Easy Villagers Trader blocks are covered.
 */
public class ClericTradeEvents {
    private static final int MASTER_LEVEL = 5;

    @SubscribeEvent
    public void onInteractWithVillager(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getTarget() instanceof Villager villager) {
            ensureMasterClericXpBottle(villager);
        }
    }

    @SubscribeEvent
    public void onTradeWithVillager(TradeWithVillagerEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (event.getAbstractVillager() instanceof Villager villager) {
            ensureMasterClericXpBottle(villager);
        }
    }

    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Villager villager)) {
            return;
        }
        if (villager.level().isClientSide() || (villager.tickCount % 40) != 0) {
            return;
        }
        ensureMasterClericXpBottle(villager);
    }

    public static void ensureMasterClericXpBottle(Villager villager) {
        VillagerData data = villager.getVillagerData();
        if (data.level() < MASTER_LEVEL || !data.profession().is(VillagerProfession.CLERIC)) {
            return;
        }
        MerchantOffers offers = villager.getOffers();
        for (MerchantOffer offer : offers) {
            if (offer.getResult().is(Items.EXPERIENCE_BOTTLE)) {
                return;
            }
        }
        // Append the vanilla Master Cleric Bottle o' Enchanting offer without touching any existing Eye/Nether Wart trade
        offers.add(new MerchantOffer(
                new ItemCost(Items.EMERALD, 3),
                new ItemStack(Items.EXPERIENCE_BOTTLE, 1),
                12,
                30,
                0.05F
        ));
    }
}
