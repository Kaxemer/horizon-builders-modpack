package com.horizonbuilders.horizoncore.entity;

import com.horizonbuilders.horizoncore.HorizonConfig;
import com.horizonbuilders.horizoncore.HorizonCoreMod;
import com.horizonbuilders.horizoncore.item.HoverboardItem;
import com.horizonbuilders.horizoncore.item.HoverboardTier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class HoverboardEntity extends Entity {
    private static final EntityDataAccessor<String> DATA_TIER =
            SynchedEntityData.defineId(HoverboardEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> DATA_AIR =
            SynchedEntityData.defineId(HoverboardEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_BOOST_TICKS =
            SynchedEntityData.defineId(HoverboardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_BANK_ANGLE =
            SynchedEntityData.defineId(HoverboardEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PITCH_ANGLE =
            SynchedEntityData.defineId(HoverboardEntity.class, EntityDataSerializers.FLOAT);

    private static final double TARGET_HOVER_HEIGHT = 0.58D;
    private static final double MAX_HOVER_SCAN = 2.2D;

    // Client-fed input for zero-latency local prediction
    private Input clientInput = Input.EMPTY;
    private int boostCooldown = 0;
    private int jumpCooldown = 0;
    private int airborneTicks = 0;
    private double peakAirY = Double.NEGATIVE_INFINITY;
    private double lastTrickBannerTicks = 0;
    private int hudTick = 0;
    private boolean wasHovering = true;

    public HoverboardEntity(EntityType<? extends HoverboardEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_TIER, HoverboardTier.BLUE_STAR.id);
        builder.define(DATA_AIR, HoverboardTier.BLUE_STAR.maxAir);
        builder.define(DATA_BOOST_TICKS, 0);
        builder.define(DATA_BANK_ANGLE, 0.0F);
        builder.define(DATA_PITCH_ANGLE, 0.0F);
    }

    public HoverboardTier getTier() {
        return HoverboardTier.byId(this.entityData.get(DATA_TIER));
    }

    public void setTier(HoverboardTier tier) {
        this.entityData.set(DATA_TIER, tier.id);
    }

    public float getAir() {
        return this.entityData.get(DATA_AIR);
    }

    public void setAir(float air) {
        float max = getTier().maxAir;
        this.entityData.set(DATA_AIR, Mth.clamp(air, 0.0F, max));
    }

    public void addAir(float delta) {
        setAir(getAir() + delta);
    }

    public int getBoostTicks() {
        return this.entityData.get(DATA_BOOST_TICKS);
    }

    public float getBankAngle() {
        return this.entityData.get(DATA_BANK_ANGLE);
    }

    public float getPitchAngle() {
        return this.entityData.get(DATA_PITCH_ANGLE);
    }

    public void setClientInput(Input input) {
        this.clientInput = input;
    }

    @Override
    public float maxUpStep() {
        return 1.15F;
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return getTier().canSkimLava && HorizonConfig.HOVERBOARD_ALLOW_LAVA_SKIM.get();
    }

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        Entity first = this.getFirstPassenger();
        return first instanceof LivingEntity living ? living : null;
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        // Avatar vehicle attachment subtracts 0.60D, so 0.85D places standing boots flush on top of the 0.25D board deck
        return new Vec3(0.0D, 0.85D * scale, 0.0D);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (player.isShiftKeyDown()) {
            if (!this.level().isClientSide()) {
                returnBoardToPlayer(player);
            }
            return InteractionResult.SUCCESS;
        }
        if (!this.level().isClientSide() && this.getPassengers().isEmpty()) {
            player.startRiding(this);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (this.isRemoved()) {
            return false;
        }
        if (source.getEntity() instanceof Player player && !this.hasPassenger(player)) {
            returnBoardToPlayer(player);
            return true;
        }
        return false;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!this.level().isClientSide()
                && passenger instanceof Player player
                && HorizonConfig.HOVERBOARD_AUTO_RETURN_ON_DISMOUNT.get()
                && !this.isRemoved()) {
            returnBoardToPlayer(player);
        }
    }

    public ItemStack createBoardStack() {
        HoverboardTier tier = getTier();
        ItemStack stack = new ItemStack(HorizonCoreMod.getBoardItemForTier(tier));
        HoverboardItem.setStoredAir(stack, getAir(), tier);
        if (this.hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, this.getCustomName());
        }
        return stack;
    }

    private void returnBoardToPlayer(Player player) {
        ItemStack boardStack = createBoardStack();
        if (!player.getAbilities().instabuild) {
            if (!player.getInventory().add(boardStack) && this.level() instanceof ServerLevel sl) {
                this.spawnAtLocation(sl, boardStack);
            }
        }
        this.level().playSound(
                null,
                this.blockPosition(),
                SoundEvents.ARMOR_EQUIP_IRON.value(),
                SoundSource.PLAYERS,
                0.7F,
                1.4F
        );
        this.discard();
    }

    @Override
    public void tick() {
        super.tick();

        if (boostCooldown > 0) boostCooldown--;
        if (jumpCooldown > 0) jumpCooldown--;
        if (lastTrickBannerTicks > 0) lastTrickBannerTicks--;

        int activeBoost = this.entityData.get(DATA_BOOST_TICKS);
        if (activeBoost > 0 && !this.level().isClientSide()) {
            this.entityData.set(DATA_BOOST_TICKS, activeBoost - 1);
        }

        LivingEntity rider = getControllingPassenger();
        HoverboardTier tier = getTier();

        // Update lava immunity for rider on Hyper Nova
        if (!this.level().isClientSide()
                && rider instanceof ServerPlayer sp
                && tier.canSkimLava
                && HorizonConfig.HOVERBOARD_ALLOW_LAVA_SKIM.get()) {
            if (isOverLava()) {
                sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 30, 0, true, false, false));
                sp.clearFire();
            }
        }

        if (rider instanceof Player player) {
            Input input = resolveRiderInput(player);
            boolean canDrive = this.isLocalInstanceAuthoritative() || !this.level().isClientSide();

            if (canDrive) {
                stepHoverPhysics(player, input, tier);
            }

            // Server-side Air Gauge, Boost activation, Trick detection, Particles & HUD
            if (!this.level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
                stepServerSystems(serverPlayer, input, tier);
            }
        } else {
            // Unoccupied idle hover-down
            Vec3 vel = this.getDeltaMovement();
            double surfaceY = findHoverSurfaceY(tier);
            double vy = vel.y;
            if (!Double.isNaN(surfaceY)) {
                double targetY = surfaceY + 0.25D + Math.sin(this.tickCount * 0.12D) * 0.04D;
                vy = Mth.clamp((targetY - this.getY()) * 0.25D, -0.2D, 0.2D);
            } else {
                vy = Math.max(vel.y - 0.05D, -0.6D);
            }
            this.setDeltaMovement(vel.x * 0.85D, vy, vel.z * 0.85D);
            this.move(MoverType.SELF, this.getDeltaMovement());
        }

        // Prevent fall damage for board & rider
        this.resetFallDistance();
        if (rider != null) {
            rider.resetFallDistance();
        }
    }

    private Input resolveRiderInput(Player player) {
        if (this.level().isClientSide()) {
            return this.clientInput;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            return serverPlayer.getLastClientInput();
        }
        return Input.EMPTY;
    }

    private void stepHoverPhysics(Player rider, Input input, HoverboardTier tier) {
        double speedMult = HorizonConfig.HOVERBOARD_SPEED_MULTIPLIER.get();
        float air = getAir();
        boolean hasAir = air > 0.5F || HorizonConfig.HOVERBOARD_AIR_DRAIN_MULTIPLIER.get() <= 0.001D;

        // Smoothly align board heading with rider look yaw
        float targetYaw = rider.getYRot();
        float currentYaw = this.getYRot();
        float yawDiff = Mth.wrapDegrees(targetYaw - currentYaw);
        float newYaw = currentYaw + yawDiff * 0.28F;
        this.setYRot(newYaw);
        this.yRotO = currentYaw;

        // Compute directional vectors from board yaw
        double rad = Math.toRadians(newYaw);
        double fwdX = -Math.sin(rad);
        double fwdZ = Math.cos(rad);
        double rightX = -fwdZ;
        double rightZ = fwdX;

        double throttle = (input.forward() ? 1.0D : 0.0D) - (input.backward() ? 0.55D : 0.0D);
        double strafe = (input.right() ? 1.0D : 0.0D) - (input.left() ? 1.0D : 0.0D);

        Vec3 vel = this.getDeltaMovement();
        double vx = vel.x;
        double vy = vel.y;
        double vz = vel.z;

        // Hover surface detection (solid ground, water, and lava for Hyper Nova)
        double surfaceY = findHoverSurfaceY(tier);
        boolean nearSurface = !Double.isNaN(surfaceY) && (this.getY() - surfaceY) <= 1.25D;

        // Effective max horizontal speed (slower limp mode if Air is completely depleted!)
        boolean boosting = getBoostTicks() > 0;
        double maxSpeed = (boosting ? tier.boostSpeed : tier.maxCruiseSpeed) * speedMult;
        if (!hasAir) {
            maxSpeed *= 0.42D;
        }

        // Acceleration + carving drift
        double accel = nearSurface ? (boosting ? 0.24D : 0.11D) : 0.045D;
        if (Math.abs(throttle) > 0.01D || Math.abs(strafe) > 0.01D) {
            double wishX = fwdX * throttle + rightX * (strafe * 0.52D);
            double wishZ = fwdZ * throttle + rightZ * (strafe * 0.52D);
            double wishLen = Math.hypot(wishX, wishZ);
            if (wishLen > 1.0D) {
                wishX /= wishLen;
                wishZ /= wishLen;
            }
            vx += wishX * accel * speedMult;
            vz += wishZ * accel * speedMult;
        }

        // Trigger instant velocity burst when pressing Sprint (Ctrl) with sufficient Air
        if (input.sprint() && input.forward() && boostCooldown == 0 && air >= tier.boostAirCost) {
            double burst = tier.boostSpeed * speedMult;
            vx = fwdX * burst;
            vz = fwdZ * burst;
            boostCooldown = 26;
        }

        // Smooth air drag & speed cap
        double drag = nearSurface ? 0.90D : 0.965D;
        vx *= drag;
        vz *= drag;
        double horizSpeed = Math.hypot(vx, vz);
        if (horizSpeed > maxSpeed) {
            double scale = maxSpeed / horizSpeed;
            vx *= scale;
            vz *= scale;
        }

        // Vertical hover spring + Sonic Riders Air Jump
        if (nearSurface) {
            double bob = Math.sin(this.tickCount * 0.22D) * 0.035D;
            double desiredY = surfaceY + TARGET_HOVER_HEIGHT + bob;
            double error = desiredY - this.getY();

            if (input.jump() && jumpCooldown == 0 && hasAir) {
                vy = tier.jumpVelocity;
                jumpCooldown = 12;
                nearSurface = false;
            } else {
                // Spring-damped hovering over terrain/water/lava
                vy = vy * 0.55D + error * 0.32D;
                vy = Mth.clamp(vy, -0.35D, 0.45D);
            }
        } else {
            // Smooth low-gravity Extreme Gear glide arc
            double gravity = input.jump() && vy < 0 ? 0.038D : 0.058D;
            vy = Math.max(vy - gravity, -0.78D);
        }

        // Update visual banking and pitch tilt for the 3D hoverboard renderer
        if (!this.level().isClientSide()) {
            float targetBank = (float) Mth.clamp(strafe * 22.0D + yawDiff * 0.85D, -32.0D, 32.0D);
            float targetPitch = (float) Mth.clamp(vy * 36.0D + (boosting ? 10.0D : 0.0D), -22.0D, 28.0D);
            float curBank = getBankAngle();
            float curPitch = getPitchAngle();
            this.entityData.set(DATA_BANK_ANGLE, Mth.lerp(0.25F, curBank, targetBank));
            this.entityData.set(DATA_PITCH_ANGLE, Mth.lerp(0.25F, curPitch, targetPitch));
        }

        this.setDeltaMovement(vx, vy, vz);
        this.move(MoverType.SELF, this.getDeltaMovement());
    }

    private void stepServerSystems(ServerPlayer rider, Input input, HoverboardTier tier) {
        double drainMult = HorizonConfig.HOVERBOARD_AIR_DRAIN_MULTIPLIER.get();
        double surfaceY = findHoverSurfaceY(tier);
        boolean hovering = !Double.isNaN(surfaceY) && (this.getY() - surfaceY) <= 1.35D;

        Vec3 vel = this.getDeltaMovement();
        double horizSpeed = Math.hypot(vel.x, vel.z);

        // 1. Air Boost trigger (Sprint + Forward)
        if (input.sprint() && input.forward() && getBoostTicks() == 0 && boostCooldown <= 2) {
            float cost = (float) (tier.boostAirCost * drainMult);
            if (getAir() >= cost) {
                addAir(-cost);
                this.entityData.set(DATA_BOOST_TICKS, 18);
                boostCooldown = 26;
                this.level().playSound(
                        null,
                        this.blockPosition(),
                        SoundEvents.WIND_CHARGE_BURST.value(),
                        SoundSource.PLAYERS,
                        0.95F,
                        tier == HoverboardTier.HYPER_NOVA ? 0.9F : 1.25F
                );
            }
        }

        // 2. Cruise drain vs idle ambient wind recovery
        if (horizSpeed > 0.14D) {
            addAir((float) (-tier.cruiseAirDrainPerTick * drainMult));
        } else {
            // Gently recharge ambient Air when parked/gliding slow
            addAir(0.18F);
        }

        // 3. Sonic Riders Air-Trick Detection!
        if (!hovering) {
            airborneTicks++;
            if (this.getY() > peakAirY) {
                peakAirY = this.getY();
            }
            if (airborneTicks == 2 && vel.y > 0.25D) {
                this.level().playSound(
                        null,
                        this.blockPosition(),
                        SoundEvents.BREEZE_JUMP,
                        SoundSource.PLAYERS,
                        0.7F,
                        1.35F
                );
            }
        } else {
            if (!wasHovering && airborneTicks >= 10) {
                double dropHeight = peakAirY - this.getY();
                if (dropHeight >= 1.35D) {
                    float bonus = tier.trickAirRefill * (float) Mth.clamp(dropHeight / 2.2D, 0.85D, 2.0D);
                    addAir(bonus);
                    lastTrickBannerTicks = 32;

                    this.level().playSound(
                            null,
                            this.blockPosition(),
                            SoundEvents.PLAYER_LEVELUP,
                            SoundSource.PLAYERS,
                            0.65F,
                            1.65F
                    );
                    if (this.level() instanceof ServerLevel sl) {
                        sl.sendParticles(
                                ParticleTypes.FIREWORK,
                                this.getX(),
                                this.getY() + 0.3D,
                                this.getZ(),
                                18,
                                0.55D,
                                0.25D,
                                0.55D,
                                0.12D
                        );
                    }
                    rider.sendOverlayMessage(
                            Component.literal("★ EXTREME TRICK! +" + Math.round(bonus) + " AIR ★")
                                    .withStyle(tier.color, ChatFormatting.BOLD)
                    );
                }
            }
            airborneTicks = 0;
            peakAirY = this.getY();
        }
        wasHovering = hovering;

        // 4. Slipstream Trail Particles
        if (this.level() instanceof ServerLevel sl && (horizSpeed > 0.08D || getBoostTicks() > 0)) {
            double rad = Math.toRadians(this.getYRot());
            double backX = this.getX() + Math.sin(rad) * 0.65D;
            double backZ = this.getZ() - Math.cos(rad) * 0.65D;
            double py = this.getY() + 0.14D;

            ParticleOptions trail = switch (tier) {
                case BLUE_STAR -> ParticleTypes.SOUL_FIRE_FLAME;
                case AMETHYST_SURGE -> ParticleTypes.ELECTRIC_SPARK;
                case HYPER_NOVA -> ParticleTypes.FLAME;
            };
            int count = getBoostTicks() > 0 ? 5 : 2;
            sl.sendParticles(trail, backX, py, backZ, count, 0.14D, 0.04D, 0.14D, 0.02D);
            if (getBoostTicks() > 0) {
                sl.sendParticles(ParticleTypes.CLOUD, backX, py, backZ, 2, 0.18D, 0.05D, 0.18D, 0.04D);
            }
        }

        // 5. Action-Bar Sonic Riders Air Gauge & Speedometer (every 4 ticks unless trick banner is active)
        hudTick++;
        if (hudTick % 4 == 0 && lastTrickBannerTicks <= 0) {
            float air = getAir();
            float maxAir = tier.maxAir;
            int pct = Math.round((air / maxAir) * 100.0F);
            int filled = Mth.clamp(Math.round((air / maxAir) * 10.0F), 0, 10);
            String bar = "■".repeat(filled) + "□".repeat(10 - filled);
            int blocksPerSec = (int) Math.round(horizSpeed * 20.0D);

            String boostStatus = getBoostTicks() > 0
                    ? " [BOOSTING!]"
                    : (air >= tier.boostAirCost ? " [Ctrl: BOOST]" : " [LOW AIR]");
            ChatFormatting barColor = pct > 40 ? ChatFormatting.AQUA : (pct > 15 ? ChatFormatting.YELLOW : ChatFormatting.RED);

            rider.sendOverlayMessage(
                    Component.literal("⚡ " + tier.displayName + " ")
                            .withStyle(tier.color, ChatFormatting.BOLD)
                            .append(Component.literal("[" + bar + "] " + pct + "% AIR").withStyle(barColor))
                            .append(Component.literal(" • " + blocksPerSec + " bl/s").withStyle(ChatFormatting.WHITE))
                            .append(Component.literal(boostStatus).withStyle(getBoostTicks() > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY))
            );
        }
    }

    /**
     * Finds the highest solid block or skimmable fluid surface beneath the hoverboard.
     */
    private double findHoverSurfaceY(HoverboardTier tier) {
        double bestY = Double.NaN;
        boolean allowLava = tier.canSkimLava && HorizonConfig.HOVERBOARD_ALLOW_LAVA_SKIM.get();

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int bx = Mth.floor(this.getX());
        int bz = Mth.floor(this.getZ());
        int startY = Mth.floor(this.getY() + 0.45D);
        int minY = Mth.floor(this.getY() - MAX_HOVER_SCAN);

        for (int y = startY; y >= minY; y--) {
            pos.set(bx, y, bz);
            FluidState fluid = this.level().getFluidState(pos);
            if (!fluid.isEmpty()) {
                boolean isWater = fluid.is(FluidTags.WATER);
                boolean isLava = fluid.is(FluidTags.LAVA);
                if (isWater || (isLava && allowLava)) {
                    double fluidTop = y + fluid.getHeight(this.level(), pos);
                    if (fluidTop <= this.getY() + 0.55D) {
                        bestY = fluidTop;
                        break;
                    }
                }
            }

            BlockState state = this.level().getBlockState(pos);
            if (!state.isAir() && !state.getCollisionShape(this.level(), pos).isEmpty()) {
                double maxLocalY = state.getCollisionShape(this.level(), pos).max(net.minecraft.core.Direction.Axis.Y);
                double blockTop = y + maxLocalY;
                if (blockTop <= this.getY() + 0.6D) {
                    bestY = blockTop;
                    break;
                }
            }
        }
        return bestY;
    }

    private boolean isOverLava() {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int bx = Mth.floor(this.getX());
        int bz = Mth.floor(this.getZ());
        int startY = Mth.floor(this.getY());
        for (int y = startY; y >= startY - 2; y--) {
            pos.set(bx, y, bz);
            if (this.level().getFluidState(pos).is(FluidTags.LAVA)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        setTier(HoverboardTier.byId(input.getStringOr("Tier", HoverboardTier.BLUE_STAR.id)));
        setAir(input.getFloatOr("Air", getTier().maxAir));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putString("Tier", getTier().id);
        output.putFloat("Air", getAir());
    }
}
