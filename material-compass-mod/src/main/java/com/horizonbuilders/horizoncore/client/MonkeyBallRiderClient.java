package com.horizonbuilders.horizoncore.client;

import com.horizonbuilders.horizoncore.HorizonCoreMod;
import com.horizonbuilders.horizoncore.entity.MonkeyBallEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/**
 * Pure NeoForge 26.3 (zero-mixin) Super Monkey Ball hamster-ball rider animation:
 * - Keeps the player standing & running inside the transparent rolling sphere (shouldRiderSit = false).
 * - Scales the player slightly (0.76x) so full armor fits cleanly inside the 1.6-block translucent ball.
 * - Drives leg-running animation speed directly from the ball's rolling speed!
 */
@OnlyIn(Dist.CLIENT)
public class MonkeyBallRiderClient {
    public record MonkeyBallRiderData(float squash) {}

    public static final ContextKey<MonkeyBallRiderData> MONKEY_BALL_RIDER_KEY =
            new ContextKey<>(Identifier.fromNamespaceAndPath(HorizonCoreMod.MODID, "monkey_ball_rider"));

    public void onRegisterRenderStateModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T entity, AvatarRenderState state) {
                if (!(entity.getVehicle() instanceof MonkeyBallEntity ball)) {
                    return;
                }

                float partialTick = state.partialTick;
                float ballYaw = ball.getYRot(partialTick);
                float headYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
                float rollSpeed = ball.getRollSpeed();

                // Standing & running inside the rolling Monkey Ball!
                state.isPassenger = false;
                state.bodyRot = ballYaw;
                state.yRot = Mth.clamp(Mth.wrapDegrees(headYaw - ballYaw), -65.0F, 65.0F);
                state.walkAnimationSpeed = Mth.clamp(rollSpeed * 2.2F, 0.0F, 1.4F);
                state.walkAnimationPos = (entity.tickCount + partialTick) * (0.45F + rollSpeed * 1.6F);

                state.setRenderData(
                        MONKEY_BALL_RIDER_KEY,
                        new MonkeyBallRiderData(ball.getSquash())
                );
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderPlayerPre(RenderPlayerEvent.Pre<?> event) {
        MonkeyBallRiderData data = event.getRenderState().getRenderData(MONKEY_BALL_RIDER_KEY);
        if (data == null) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        // Gently scale the rider to fit comfortably inside the 1.6-block translucent sphere
        float squash = data.squash();
        float scaleXZ = 0.74F * (1.0F + squash * 0.14F);
        float scaleY = 0.74F * (1.0F - squash * 0.18F);
        poseStack.scale(scaleXZ, scaleY, scaleXZ);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderPlayerPost(RenderPlayerEvent.Post<?> event) {
        MonkeyBallRiderData data = event.getRenderState().getRenderData(MONKEY_BALL_RIDER_KEY);
        if (data != null) {
            event.getPoseStack().popPose();
        }
    }
}
