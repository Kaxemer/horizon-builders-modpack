package com.horizonbuilders.horizoncore.item;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Shepherd's Pasture Horn — Summon farm & companion animals right at your base for a handful of feed!
 * - Sneak + Right-Click: Cycles through 10 animals (Cow, Sheep, Pig, Chicken, Rabbit, Horse, Bee, Wolf, Cat, Mooshroom).
 * - Right-Click Ground: Consumes 4x matching feed from your inventory (free in Creative) and calls the animal straight to you!
 */
public class PastureHornItem extends Item {
    private static final String TAG_ANIMAL_IDX = "pasture_animal_idx";

    public record AnimalCall(
            String name,
            EntityType<? extends Mob> entityType,
            Item exactFeed,
            TagKey<Item> tagFeed,
            int feedCount,
            String feedLabel
    ) {}

    private static final List<AnimalCall> CALLS = List.of(
            new AnimalCall("Cow", EntityTypes.COW, Items.WHEAT, null, 4, "4 Wheat"),
            new AnimalCall("Sheep", EntityTypes.SHEEP, Items.WHEAT, null, 4, "4 Wheat"),
            new AnimalCall("Pig", EntityTypes.PIG, Items.CARROT, null, 4, "4 Carrots"),
            new AnimalCall("Chicken", EntityTypes.CHICKEN, Items.WHEAT_SEEDS, null, 4, "4 Wheat Seeds"),
            new AnimalCall("Rabbit", EntityTypes.RABBIT, Items.CARROT, null, 4, "4 Carrots"),
            new AnimalCall("Horse", EntityTypes.HORSE, Items.APPLE, null, 4, "4 Apples"),
            new AnimalCall("Bee", EntityTypes.BEE, null, ItemTags.BEE_FOOD, 4, "4 Flowers"),
            new AnimalCall("Wolf", EntityTypes.WOLF, Items.BONE, null, 4, "4 Bones"),
            new AnimalCall("Cat", EntityTypes.CAT, null, ItemTags.FISHES, 4, "4 Raw Fish"),
            new AnimalCall("Mooshroom", EntityTypes.MOOSHROOM, Items.RED_MUSHROOM, null, 4, "4 Red Mushrooms")
    );

    public PastureHornItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            cycleAnimal(level, player, stack);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();

        if (player.isShiftKeyDown()) {
            cycleAnimal(level, player, stack);
            return InteractionResult.SUCCESS;
        }

        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }

        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }

        AnimalCall call = getSelectedCall(stack);
        boolean creative = sp.getAbilities().instabuild;
        if (!creative && !consumeFeed(sp, call)) {
            sp.sendOverlayMessage(
                    Component.literal("Need " + call.feedLabel() + " in inventory to summon a " + call.name() + "!")
                            .withStyle(ChatFormatting.YELLOW)
            );
            sl.playSound(null, sp.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.7F, 1.1F);
            return InteractionResult.FAIL;
        }

        Direction face = context.getClickedFace();
        BlockPos clicked = context.getClickedPos();
        BlockPos spawnPos = sl.getBlockState(clicked).getCollisionShape(sl, clicked).isEmpty()
                ? clicked
                : clicked.relative(face);

        Mob mob = call.entityType().create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (mob == null) {
            return InteractionResult.FAIL;
        }
        mob.snapTo(spawnPos.getX() + 0.5D, spawnPos.getY() + 0.1D, spawnPos.getZ() + 0.5D, sp.getYRot(), 0.0F);
        mob.setPersistenceRequired();
        sl.addFreshEntity(mob);

        sp.getCooldowns().addCooldown(stack, 15);
        sl.playSound(null, spawnPos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.25F);
        sl.playSound(null, spawnPos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.75F, 1.15F);
        sl.sendParticles(
                ParticleTypes.HAPPY_VILLAGER,
                spawnPos.getX() + 0.5D, spawnPos.getY() + 0.8D, spawnPos.getZ() + 0.5D,
                16, 0.45D, 0.45D, 0.45D, 0.05D
        );
        sp.sendOverlayMessage(
                Component.literal("✦ Summoned a friendly ")
                        .withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(call.name()).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                        .append(Component.literal(creative ? " (Creative)" : " (-" + call.feedLabel() + ")").withStyle(ChatFormatting.GRAY))
        );
        return InteractionResult.SUCCESS;
    }

    private static void cycleAnimal(Level level, Player player, ItemStack stack) {
        if (!level.isClientSide()) {
            int nextIdx = (getSelectedIndex(stack) + 1) % CALLS.size();
            setSelectedIndex(stack, nextIdx);
            AnimalCall call = CALLS.get(nextIdx);
            level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.7F, 1.3F);
            player.sendOverlayMessage(
                    Component.literal("✦ Pasture Horn [" + (nextIdx + 1) + "/" + CALLS.size() + "]: ")
                            .withStyle(ChatFormatting.GOLD)
                            .append(Component.literal(call.name()).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                            .append(Component.literal("  (Cost: " + call.feedLabel() + ")").withStyle(ChatFormatting.AQUA))
            );
        }
    }

    private static boolean matchesFeed(ItemStack stack, AnimalCall call) {
        if (stack.isEmpty()) {
            return false;
        }
        if (call.exactFeed() != null) {
            return stack.is(call.exactFeed());
        }
        return call.tagFeed() != null && stack.is(call.tagFeed());
    }

    private static boolean consumeFeed(ServerPlayer sp, AnimalCall call) {
        Inventory inv = sp.getInventory();
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (matchesFeed(s, call)) {
                total += s.getCount();
                if (total >= call.feedCount()) {
                    break;
                }
            }
        }
        if (total < call.feedCount()) {
            return false;
        }
        int left = call.feedCount();
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (matchesFeed(s, call)) {
                int take = Math.min(left, s.getCount());
                s.shrink(take);
                left -= take;
            }
        }
        return true;
    }

    public static int getSelectedIndex(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd != null) {
            int idx = cd.copyTag().getIntOr(TAG_ANIMAL_IDX, 0);
            if (idx >= 0 && idx < CALLS.size()) {
                return idx;
            }
        }
        return 0;
    }

    public static AnimalCall getSelectedCall(ItemStack stack) {
        return CALLS.get(getSelectedIndex(stack));
    }

    public static void setSelectedIndex(ItemStack stack, int idx) {
        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        root.putInt(TAG_ANIMAL_IDX, Math.max(0, Math.min(idx, CALLS.size() - 1)));
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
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
        AnimalCall call = getSelectedCall(stack);
        tooltip.accept(
                Component.literal("Selected: ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(call.name()).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                        .append(Component.literal(" (" + call.feedLabel() + ")").withStyle(ChatFormatting.AQUA))
        );
        tooltip.accept(Component.literal("Right-Click Ground: Summon friendly animal at target spot").withStyle(ChatFormatting.GOLD));
        tooltip.accept(Component.literal("Sneak + Right-Click: Cycle 10 farm & pet animals").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.accept(Component.literal("Cow, Sheep, Pig, Chicken, Rabbit, Horse, Bee, Wolf, Cat, Mooshroom").withStyle(ChatFormatting.DARK_GRAY));
    }
}
