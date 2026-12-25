package com.horizonbuilders.horizoncore.entity;

import com.horizonbuilders.horizoncore.HorizonConfig;
import com.horizonbuilders.horizoncore.HorizonCoreMod;
import com.horizonbuilders.horizoncore.item.MonkeyBallVariant;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Super Monkey Ball rideable translucent rolling sphere!
 * Features inertia-based rolling momentum, downhill slope acceleration, elastic ground & wall
 * bouncing with squash-and-stretch animation, water buoyancy, Spin Dash bursts, Golden Banana
 * Turbo mode, and high-speed Monkey Bowling mob knockback.
 */
public class MonkeyBallEntity extends Entity {
    private static final EntityDataAccessor<String> DATA_VARIANT =
            SynchedEntityData.defineId(MonkeyBallEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_SPIN_DASH_TICKS =
            SynchedEntityData.defineId(MonkeyBallEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TURBO_TICKS =
            SynchedEntityData.defineId(MonkeyBallEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_ROLL_ANGLE =
            SynchedEntityData.defineId(MonkeyBallEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_ROLL_SPEED =
            SynchedEntityData.defineId(MonkeyBallEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_SQUASH =
            SynchedEntityData.defineId(MonkeyBallEntity.class, EntityDataSerializers.FLOAT);

    private static final float BALL_RADIUS = 0.78F;

    // Client-fed input for responsive local prediction
    private Input clientInput = Input.EMPTY;
    private float prevRollAngle = 0.0F;
    private float prevSquash = 0.0F;
    private int spinDashCooldown = 0;
    private int jumpCooldown = 0;
    private int bannerTicks = 0;
    private int hudTick = 0;
    private double prevYPos = Double.NaN;
    private double peakAirY = Double.NEGATIVE_INFINITY;
    private boolean wasGrounded = true;

    public MonkeyBallEntity(EntityType<? extends MonkeyBallEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_VARIANT, MonkeyBallVariant.AIAI.id);
        builder.define(DATA_SPIN_DASH_TICKS, 0);
        builder.define(DATA_TURBO_TICKS, 0);
        builder.define(DATA_ROLL_ANGLE, 0.0F);
        builder.define(DATA_ROLL_SPEED, 0.0F);
        builder.define(DATA_SQUASH, 0.0F);
    }

    public MonkeyBallVariant getVariant() {
        return MonkeyBallVariant.byId(this.entityData.get(DATA_VARIANT));
    }

    public void setVariant(MonkeyBallVariant variant) {
        this.entityData.set(DATA_VARIANT, variant.id);
    }

    public int getSpinDashTicks() {
        return this.entityData.get(DATA_SPIN_DASH_TICKS);
    }

    public int getTurboTicks() {
        return this.entityData.get(DATA_TURBO_TICKS);
    }

    public float getRollAngle() {
        return this.entityData.get(DATA_ROLL_ANGLE);
    }

    public float getRollAngle(float partialTick) {
        return Mth.lerp(partialTick, this.prevRollAngle, getRollAngle());
    }

    public float getRollSpeed() {
        return this.entityData.get(DATA_ROLL_SPEED);
    }

    public float getSquash() {
        return this.entityData.get(DATA_SQUASH);
    }

    public float getSquash(float partialTick) {
        return Mth.lerp(partialTick, this.prevSquash, getSquash());
    }

    public void setClientInput(Input input) {
        this.clientInput = input;
    }

    public void activateBananaTurbo(Player player) {
        this.entityData.set(DATA_TURBO_TICKS, 100);
        this.entityData.set(DATA_SPIN_DASH_TICKS, Math.max(getSpinDashTicks(), 24));
        this.spinDashCooldown = 0;
        this.bannerTicks = 36;

        double rad = Math.toRadians(this.getYRot());
        double fwdX = -Math.sin(rad);
        double fwdZ = Math.cos(rad);
        double burst = getVariant().spinDashSpeed * HorizonConfig.MONKEY_BALL_SPEED_MULTIPLIER.get() * 1.15D;
        Vec3 vel = this.getDeltaMovement();
        this.setDeltaMovement(fwdX * burst, Math.max(vel.y, 0.25D), fwdZ * burst);

        this.level().playSound(
                null,
                this.blockPosition(),
                SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS,
                0.85F,
                1.65F
        );
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(
                    ParticleTypes.HAPPY_VILLAGER,
                    this.getX(),
                    this.getY() + BALL_RADIUS,
                    this.getZ(),
                    20,
                    0.65D,
                    0.55D,
                    0.65D,
                    0.12D
            );
            sl.sendParticles(
                    ParticleTypes.FIREWORK,
                    this.getX(),
                    this.getY() + BALL_RADIUS,
                    this.getZ(),
                    14,
                    0.45D,
                    0.45D,
                    0.45D,
                    0.14D
            );
        }
        if (player instanceof ServerPlayer sp) {
            sp.sendOverlayMessage(
                    Component.literal("★ BANANA TURBO! MAXIMUM ROLL SPEED! ★")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
            );
        }
    }

    @Override
    public float maxUpStep() {
        return 1.05F;
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean isPushable() {
        return true;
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
        // Avatar vehicle attachment subtracts 0.60D, so 0.78D places standing boots at Y+0.18 inside the 1.56-tall sphere
        return new Vec3(0.0D, 0.78D * scale, 0.0D);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (player.isShiftKeyDown()) {
            if (!this.level().isClientSide()) {
                returnBallToPlayer(player);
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
            returnBallToPlayer(player);
            return true;
        }
        return false;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!this.level().isClientSide()
                && passenger instanceof Player player
                && HorizonConfig.MONKEY_BALL_AUTO_RETURN_ON_DISMOUNT.get()
                && !this.isRemoved()) {
            returnBallToPlayer(player);
        }
    }

    public ItemStack createBallStack() {
        ItemStack stack = new ItemStack(HorizonCoreMod.getMonkeyBallItemForVariant(getVariant()));
        if (this.hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, this.getCustomName());
        }
        return stack;
    }

    private void returnBallToPlayer(Player player) {
        ItemStack ballStack = createBallStack();
        if (!player.getAbilities().instabuild) {
            if (!player.getInventory().add(ballStack) && this.level() instanceof ServerLevel sl) {
                this.spawnAtLocation(sl, ballStack);
            }
        }
        this.level().playSound(
                null,
                this.blockPosition(),
                SoundEvents.SLIME_SQUISH_SMALL,
                SoundSource.PLAYERS,
                0.75F,
                1.45F
        );
        this.discard();
    }

    @Override
    public void tick() {
        this.prevRollAngle = getRollAngle();
        this.prevSquash = getSquash();

        super.tick();

        if (spinDashCooldown > 0) spinDashCooldown--;
        if (jumpCooldown > 0) jumpCooldown--;
        if (bannerTicks > 0) bannerTicks--;

        if (!this.level().isClientSide()) {
            int dash = getSpinDashTicks();
            if (dash > 0) {
                this.entityData.set(DATA_SPIN_DASH_TICKS, dash - 1);
            }
            int turbo = getTurboTicks();
            if (turbo > 0) {
                this.entityData.set(DATA_TURBO_TICKS, turbo - 1);
            }
            float curSquash = getSquash();
            if (curSquash > 0.005F) {
                this.entityData.set(DATA_SQUASH, curSquash * 0.72F);
            } else if (curSquash != 0.0F) {
                this.entityData.set(DATA_SQUASH, 0.0F);
            }
        }

        LivingEntity rider = getControllingPassenger();
        MonkeyBallVariant variant = getVariant();

        if (rider instanceof Player player) {
            Input input = resolveRiderInput(player);
            boolean canDrive = this.isLocalInstanceAuthoritative() || !this.level().isClientSide();
            if (canDrive) {
                stepRollingPhysics(player, input, variant);
            }
            if (!this.level().isClientSide() && player instanceof ServerPlayer sp) {
                stepServerSystems(sp, input, variant);
            }
        } else {
            // Unoccupied ball gently rolls to a stop and floats on water
            Vec3 vel = this.getDeltaMovement();
            double waterY = findWaterSurfaceY();
            double vy = vel.y;
            if (!Double.isNaN(waterY)) {
                double targetY = waterY - 0.18D + Math.sin(this.tickCount * 0.14D) * 0.03D;
                vy = Mth.clamp((targetY - this.getY()) * 0.25D, -0.2D, 0.25D);
            } else {
                vy = Math.max(vel.y - 0.06D, -1.1D);
            }
            this.setDeltaMovement(vel.x * 0.92D, vy, vel.z * 0.92D);
            this.move(MoverType.SELF, this.getDeltaMovement());
            updateRollAnimation(this.getDeltaMovement());
        }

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

    private void stepRollingPhysics(Player rider, Input input, MonkeyBallVariant variant) {
        double speedMult = HorizonConfig.MONKEY_BALL_SPEED_MULTIPLIER.get();
        double bounceMult = HorizonConfig.MONKEY_BALL_BOUNCINESS.get();

        // Smoothly steer ball heading toward rider look yaw
        float targetYaw = rider.getYRot();
        float currentYaw = this.getYRot();
        float yawDiff = Mth.wrapDegrees(targetYaw - currentYaw);
        float steerRate = variant == MonkeyBallVariant.MEEMEE ? 0.34F : 0.26F;
        float newYaw = currentYaw + yawDiff * steerRate;
        this.setYRot(newYaw);
        this.yRotO = currentYaw;

        double rad = Math.toRadians(newYaw);
        double fwdX = -Math.sin(rad);
        double fwdZ = Math.cos(rad);
        double rightX = -fwdZ;
        double rightZ = fwdX;

        double throttle = (input.forward() ? 1.0D : 0.0D) - (input.backward() ? 0.65D : 0.0D);
        double strafe = (input.right() ? 1.0D : 0.0D) - (input.left() ? 1.0D : 0.0D);

        Vec3 vel = this.getDeltaMovement();
        double vx = vel.x;
        double vy = vel.y;
        double vz = vel.z;

        double waterY = findWaterSurfaceY();
        boolean onWater = !Double.isNaN(waterY) && this.getY() <= waterY + 0.15D;
        boolean grounded = this.onGround() || onWater;

        boolean dashing = getSpinDashTicks() > 0;
        boolean turbo = getTurboTicks() > 0;

        double baseMax = variant.maxRollSpeed * speedMult;
        double maxSpeed = baseMax;
        if (dashing) {
            maxSpeed = Math.max(maxSpeed, variant.spinDashSpeed * speedMult);
        }
        if (turbo) {
            maxSpeed *= 1.18D;
        }

        // Inertia-based rolling acceleration (Super Monkey Ball tilt feel)
        double accel = (grounded ? variant.acceleration : variant.acceleration * 0.45D) * speedMult;
        if (turbo) {
            accel *= 1.35D;
        }

        if (Math.abs(throttle) > 0.01D || Math.abs(strafe) > 0.01D) {
            double wishX = fwdX * throttle + rightX * (strafe * 0.65D);
            double wishZ = fwdZ * throttle + rightZ * (strafe * 0.65D);
            double wishLen = Math.hypot(wishX, wishZ);
            if (wishLen > 1.0D) {
                wishX /= wishLen;
                wishZ /= wishLen;
            }
            vx += wishX * accel;
            vz += wishZ * accel;
        }

        // Downhill slope momentum boost!
        if (!Double.isNaN(this.prevYPos)) {
            double dyDrop = this.prevYPos - this.getY();
            if (dyDrop > 0.04D && dyDrop < 1.5D && grounded) {
                double horiz = Math.hypot(vx, vz);
                if (horiz > 0.08D) {
                    double slopeBoost = Math.min(dyDrop * 0.16D, 0.14D) * speedMult;
                    vx += (vx / horiz) * slopeBoost;
                    vz += (vz / horiz) * slopeBoost;
                    maxSpeed *= 1.25D;
                }
            }
        }
        this.prevYPos = this.getY();

        // Spin Dash burst on Ctrl + W
        if (input.sprint() && input.forward() && spinDashCooldown == 0) {
            double burst = variant.spinDashSpeed * speedMult * (turbo ? 1.15D : 1.0D);
            vx = fwdX * burst;
            vz = fwdZ * burst;
            spinDashCooldown = 36;
        }

        // Smooth rolling friction (low drag so the ball glides with momentum!)
        double drag = grounded ? (onWater ? 0.935D : 0.955D) : 0.985D;
        if (input.backward() && !input.forward() && Math.hypot(vx, vz) > 0.1D) {
            // Active braking feels crisp when pulling back
            drag *= 0.92D;
        }
        vx *= drag;
        vz *= drag;

        double horizSpeed = Math.hypot(vx, vz);
        if (horizSpeed > maxSpeed) {
            double scale = Mth.lerp(0.25D, horizSpeed, maxSpeed) / horizSpeed;
            vx *= scale;
            vz *= scale;
        }

        // Vertical gravity, water buoyancy & Monkey Ball bounce-hop
        if (onWater) {
            double desiredY = waterY - 0.18D + Math.sin(this.tickCount * 0.2D) * 0.03D;
            if (input.jump() && jumpCooldown == 0) {
                vy = variant.jumpVelocity;
                jumpCooldown = 14;
                triggerSquash(0.32F);
            } else {
                vy = Mth.clamp((desiredY - this.getY()) * 0.35D, -0.25D, 0.35D);
            }
        } else if (this.onGround()) {
            if (input.jump() && jumpCooldown == 0) {
                vy = variant.jumpVelocity;
                jumpCooldown = 12;
                triggerSquash(0.30F);
            } else if (vy < 0.0D) {
                vy = 0.0D;
            }
        } else {
            // Crisp arcade gravity
            vy = Math.max(vy - 0.062D, -1.25D);
        }

        double preMoveVx = vx;
        double preMoveVy = vy;
        double preMoveVz = vz;

        this.setDeltaMovement(vx, vy, vz);
        this.move(MoverType.SELF, this.getDeltaMovement());

        Vec3 postVel = this.getDeltaMovement();
        double outVx = postVel.x;
        double outVy = postVel.y;
        double outVz = postVel.z;

        // Elastic ground bounce on hard landings!
        if (this.onGround() && preMoveVy < -0.32D && bounceMult > 0.05D) {
            double bounceVy = Math.min(-preMoveVy * variant.bounciness * bounceMult, 0.88D);
            if (bounceVy > 0.20D) {
                outVy = bounceVy;
                triggerSquash((float) Mth.clamp(-preMoveVy * 0.55D, 0.22D, 0.52D));
            }
        }

        // Elastic wall pinball rebound when slamming into a wall at speed!
        if (this.horizontalCollision && bounceMult > 0.05D) {
            double preHoriz = Math.hypot(preMoveVx, preMoveVz);
            if (preHoriz > 0.36D) {
                double rebound = 0.58D * Math.min(bounceMult, 1.35D);
                if (Math.abs(outVx) < Math.abs(preMoveVx) * 0.35D) {
                    outVx = -preMoveVx * rebound;
                }
                if (Math.abs(outVz) < Math.abs(preMoveVz) * 0.35D) {
                    outVz = -preMoveVz * rebound;
                }
                triggerSquash(0.36F);
            }
        }

        this.setDeltaMovement(outVx, outVy, outVz);
        updateRollAnimation(this.getDeltaMovement());
    }

    private void updateRollAnimation(Vec3 vel) {
        if (this.level().isClientSide()) {
            return;
        }
        double rad = Math.toRadians(this.getYRot());
        double fwdX = -Math.sin(rad);
        double fwdZ = Math.cos(rad);
        double forwardSpeed = vel.x * fwdX + vel.z * fwdZ;
        double horizSpeed = Math.hypot(vel.x, vel.z);

        // Convert linear distance per tick into angular rotation in degrees (angle = dist / radius * 180 / PI)
        float signedSpeed = (float) (Math.abs(forwardSpeed) > 0.01D ? Math.copySign(horizSpeed, forwardSpeed) : 0.0D);
        float deltaDeg = (float) ((signedSpeed / BALL_RADIUS) * (180.0D / Math.PI));
        if (getSpinDashTicks() > 0) {
            deltaDeg *= 1.65F;
        }
        float nextAngle = (getRollAngle() + deltaDeg) % 36000.0F;
        this.entityData.set(DATA_ROLL_ANGLE, nextAngle);
        this.entityData.set(DATA_ROLL_SPEED, (float) horizSpeed);
    }

    private void triggerSquash(float amount) {
        if (!this.level().isClientSide()) {
            this.entityData.set(DATA_SQUASH, Math.max(getSquash(), amount));
        }
    }

    private void stepServerSystems(ServerPlayer rider, Input input, MonkeyBallVariant variant) {
        Vec3 vel = this.getDeltaMovement();
        double horizSpeed = Math.hypot(vel.x, vel.z);

        // 1. Spin Dash activation audio + synced state
        if (input.sprint() && input.forward() && getSpinDashTicks() == 0 && spinDashCooldown >= 33) {
            this.entityData.set(DATA_SPIN_DASH_TICKS, 18);
            this.level().playSound(
                    null,
                    this.blockPosition(),
                    SoundEvents.WIND_CHARGE_BURST.value(),
                    SoundSource.PLAYERS,
                    0.9F,
                    1.35F
            );
        }

        // 2. Bounce sound & Mega Bounce callout
        boolean groundedNow = this.onGround() || !Double.isNaN(findWaterSurfaceY());
        if (!groundedNow) {
            if (this.getY() > peakAirY) {
                peakAirY = this.getY();
            }
        } else if (!wasGrounded) {
            double drop = peakAirY - this.getY();
            if (drop >= 1.2D) {
                this.level().playSound(
                        null,
                        this.blockPosition(),
                        SoundEvents.SLIME_JUMP,
                        SoundSource.PLAYERS,
                        (float) Mth.clamp(0.55D + drop * 0.06D, 0.55D, 1.15D),
                        (float) Mth.clamp(1.35D - drop * 0.04D, 0.85D, 1.4D)
                );
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(
                            ParticleTypes.CLOUD,
                            this.getX(),
                            this.getY() + 0.1D,
                            this.getZ(),
                            10,
                            0.5D,
                            0.08D,
                            0.5D,
                            0.06D
                    );
                }
                if (drop >= 4.5D) {
                    this.bannerTicks = 28;
                    rider.sendOverlayMessage(
                            Component.literal("★ MEGA BOUNCE! (" + Math.round(drop) + "m drop!) ★")
                                    .withStyle(variant.color, ChatFormatting.BOLD)
                    );
                }
            }
            peakAirY = this.getY();
        } else {
            peakAirY = this.getY();
        }
        wasGrounded = groundedNow;

        // 3. Wall pinball bounce sound
        if (this.horizontalCollision && horizSpeed > 0.22D && this.tickCount % 4 == 0) {
            this.level().playSound(
                    null,
                    this.blockPosition(),
                    SoundEvents.SLIME_SQUISH,
                    SoundSource.PLAYERS,
                    0.85F,
                    1.25F
            );
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(
                        ParticleTypes.CRIT,
                        this.getX(),
                        this.getY() + BALL_RADIUS,
                        this.getZ(),
                        8,
                        0.55D,
                        0.35D,
                        0.55D,
                        0.12D
                );
            }
        }

        // 4. Monkey Bowling: Ram & knock back nearby mobs at high speed!
        if (HorizonConfig.MONKEY_BALL_MOB_BOWLING.get() && (horizSpeed >= 0.44D || getSpinDashTicks() > 0 || getTurboTicks() > 0)) {
            stepMonkeyBowling(rider, variant, vel, horizSpeed);
        }

        // 5. Rolling sparkle / turbo trail particles
        if (this.level() instanceof ServerLevel sl && (horizSpeed > 0.20D || getSpinDashTicks() > 0 || getTurboTicks() > 0)) {
            double rad = Math.toRadians(this.getYRot());
            double backX = this.getX() + Math.sin(rad) * 0.72D;
            double backZ = this.getZ() - Math.cos(rad) * 0.72D;
            double py = this.getY() + 0.22D;

            if (getTurboTicks() > 0) {
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, backX, py + 0.3D, backZ, 2, 0.25D, 0.25D, 0.25D, 0.04D);
                sl.sendParticles(ParticleTypes.WAX_ON, backX, py, backZ, 2, 0.2D, 0.1D, 0.2D, 0.03D);
            } else if (getSpinDashTicks() > 0) {
                sl.sendParticles(ParticleTypes.CLOUD, backX, py, backZ, 3, 0.25D, 0.08D, 0.25D, 0.05D);
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, backX, py + 0.2D, backZ, 2, 0.25D, 0.15D, 0.25D, 0.04D);
            } else if (this.tickCount % 2 == 0) {
                sl.sendParticles(ParticleTypes.CLOUD, backX, py, backZ, 1, 0.18D, 0.04D, 0.18D, 0.01D);
            }
        }

        // 6. Action-Bar Super Monkey Ball HUD
        hudTick++;
        if (hudTick % 4 == 0 && bannerTicks <= 0) {
            int mph = (int) Math.round(horizSpeed * 20.0D * 2.237D);
            int blPerSec = (int) Math.round(horizSpeed * 20.0D);

            String status;
            ChatFormatting statusColor;
            if (getTurboTicks() > 0) {
                int sec = (getTurboTicks() + 19) / 20;
                status = " [BANANA TURBO " + sec + "s!]";
                statusColor = ChatFormatting.GOLD;
            } else if (getSpinDashTicks() > 0) {
                status = " [SPIN DASH!]";
                statusColor = ChatFormatting.YELLOW;
            } else if (spinDashCooldown == 0) {
                status = " [Ctrl+W: SPIN DASH]";
                statusColor = ChatFormatting.GREEN;
            } else {
                status = " [Recharging...]";
                statusColor = ChatFormatting.GRAY;
            }

            rider.sendOverlayMessage(
                    Component.literal("● " + variant.displayName + " ")
                            .withStyle(variant.color, ChatFormatting.BOLD)
                            .append(Component.literal(mph + " MPH (" + blPerSec + " bl/s)").withStyle(ChatFormatting.WHITE))
                            .append(Component.literal(status).withStyle(statusColor))
            );
        }
    }

    private void stepMonkeyBowling(ServerPlayer rider, MonkeyBallVariant variant, Vec3 vel, double horizSpeed) {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        AABB hitBox = this.getBoundingBox().inflate(0.45D, 0.15D, 0.45D);
        List<LivingEntity> targets = sl.getEntitiesOfClass(LivingEntity.class, hitBox, target -> {
            if (!target.isAlive() || target == rider || this.hasPassenger(target)) {
                return false;
            }
            if (target instanceof Player) {
                return false;
            }
            if (target instanceof TamableAnimal tame && tame.isTame()) {
                return false;
            }
            return target.hurtTime == 0;
        });

        if (targets.isEmpty()) {
            return;
        }

        double speedScale = Mth.clamp(horizSpeed / variant.maxRollSpeed, 0.75D, 1.8D);
        float damage = (float) (variant.ramDamage * speedScale * (getTurboTicks() > 0 ? 1.25D : 1.0D));
        double knockback = variant.ramKnockback * speedScale;
        double dirX = horizSpeed > 0.05D ? vel.x / horizSpeed : -Math.sin(Math.toRadians(this.getYRot()));
        double dirZ = horizSpeed > 0.05D ? vel.z / horizSpeed : Math.cos(Math.toRadians(this.getYRot()));

        int hits = 0;
        for (LivingEntity target : targets) {
            if (target.hurtServer(sl, this.damageSources().playerAttack(rider), damage)) {
                target.push(dirX * knockback, 0.42D + knockback * 0.14D, dirZ * knockback);
                hits++;
                sl.sendParticles(
                        ParticleTypes.CRIT,
                        target.getX(),
                        target.getY() + target.getBbHeight() * 0.5D,
                        target.getZ(),
                        12,
                        0.35D,
                        0.35D,
                        0.35D,
                        0.15D
                );
            }
        }

        if (hits > 0) {
            triggerSquash(0.28F);
            sl.playSound(
                    null,
                    this.blockPosition(),
                    SoundEvents.PLAYER_ATTACK_KNOCKBACK,
                    SoundSource.PLAYERS,
                    0.95F,
                    1.15F
            );
            if (hits >= 2 || variant == MonkeyBallVariant.GONGON) {
                this.bannerTicks = 24;
                rider.sendOverlayMessage(
                        Component.literal("★ MONKEY BOWLING! " + (hits > 1 ? hits + "x STRIKE! ★" : "SMASH! ★"))
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                );
            }
        }
    }

    private double findWaterSurfaceY() {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int bx = Mth.floor(this.getX());
        int bz = Mth.floor(this.getZ());
        int startY = Mth.floor(this.getY() + 1.0D);
        int minY = Mth.floor(this.getY() - 0.5D);
        for (int y = startY; y >= minY; y--) {
            pos.set(bx, y, bz);
            FluidState fluid = this.level().getFluidState(pos);
            if (!fluid.isEmpty() && fluid.is(FluidTags.WATER)) {
                return y + fluid.getHeight(this.level(), pos);
            }
        }
        return Double.NaN;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        setVariant(MonkeyBallVariant.byId(input.getStringOr("Variant", MonkeyBallVariant.AIAI.id)));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putString("Variant", getVariant().id);
    }
}
