package com.horizonbuilders.horizoncore.event;

import com.horizonbuilders.horizoncore.HorizonCoreMod;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * Drops Lord Souls when players defeat Vanilla Bosses (Wither, Ender Dragon, Warden, Elder Guardian),
 * Trial Guardians, or Modded World/Dimension Bosses (Twilight Forest, Antarchy, World Bosses,
 * Bosses of Mass Destruction, Mutant Monsters, etc.).
 */
public class SoulslikeWeaponEvents {
    private static final List<String> BOSS_ID_KEYWORDS = List.of(
            "boss", "lich", "hydra", "naga", "ur_ghast", "snow_queen", "minoshroom", "alpha_yeti",
            "knight_phantom", "gauntlet", "obsidilith", "void_blossom", "mutant_", "primordial",
            "kraken", "queen", "king", "warden", "wither", "ender_dragon"
    );

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || !(entity.level() instanceof ServerLevel sl)) {
            return;
        }
        // Only drop Lord Souls when killed by a player (or player projectile/summon)
        ServerPlayer killer = null;
        if (event.getSource().getEntity() instanceof ServerPlayer sp) {
            killer = sp;
        } else if (entity.getKillCredit() instanceof ServerPlayer sp) {
            killer = sp;
        }
        if (killer == null) {
            return;
        }

        int soulCount = getLordSoulDropCount(entity);
        if (soulCount <= 0) {
            return;
        }

        ItemStack drop = new ItemStack(HorizonCoreMod.LORD_SOUL.get(), soulCount);
        entity.spawnAtLocation(sl, drop);

        sl.sendParticles(ParticleTypes.SOUL, entity.getX(), entity.getY() + 1.0D, entity.getZ(), 28, 0.7D, 0.8D, 0.7D, 0.06D);
        sl.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY() + 1.2D, entity.getZ(), 20, 0.6D, 0.7D, 0.6D, 0.06D);
        sl.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1F, 0.85F);

        killer.sendSystemMessage(
                Component.literal("★ HEIR OF FIRE DESTROYED: ")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.literal("Dropped " + soulCount + "× Lord Soul! ")
                                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                        .append(Component.literal("(Craft into Soulslike Boss Weapons!)")
                                .withStyle(ChatFormatting.GRAY))
        );
    }

    private static int getLordSoulDropCount(LivingEntity entity) {
        if (entity.getType() == EntityTypes.ENDER_DRAGON) {
            return 2;
        }
        if (entity.getType() == EntityTypes.WITHER
                || entity.getType() == EntityTypes.WARDEN
                || entity.getType() == EntityTypes.ELDER_GUARDIAN) {
            return 1;
        }
        // Trial Guardians (260-400 HP) & Modded Bosses (140+ HP hostile)
        if (entity instanceof Enemy && entity.getMaxHealth() >= 140.0F) {
            return 1;
        }
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString().toLowerCase(Locale.ROOT);
        if (!id.startsWith("minecraft:") && entity.getMaxHealth() >= 90.0F) {
            for (String kw : BOSS_ID_KEYWORDS) {
                if (id.contains(kw)) {
                    return 1;
                }
            }
        }
        return 0;
    }
}
