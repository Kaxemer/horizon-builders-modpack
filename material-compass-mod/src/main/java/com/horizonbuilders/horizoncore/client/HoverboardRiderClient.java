package com.horizonbuilders.horizoncore.client;

import com.horizonbuilders.horizoncore.HorizonCoreMod;
import com.horizonbuilders.horizoncore.entity.HoverboardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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
 * Pure NeoForge 26.3 (zero-mixin) standing Sonic Riders surfer stance for players riding a HoverboardEntity:
 * - Keeps the player standing upright with boots planted on the deck (paired with HoverboardEntity#shouldRiderSit = false).
 * - Angles the body ~42 degrees sideways in an Extreme Gear snowboarder stance while the head tracks forward.
 * - Syncs body lean & carve banking with the hoverboard's pitch, turn bank, and boost speed-tuck.
 */
@OnlyIn(Dist.CLIENT)
public class HoverboardRiderClient {
    public record HoverboardRiderData(float boardYaw, float bankAngle, float pitchAngle, boolean boosting) {}

    public static final ContextKey<HoverboardRiderData> HOVERBOARD_RIDER_KEY =
            new ContextKey<>(Identifier.fromNamespaceAndPath(HorizonCoreMod.MODID, "hoverboard_rider"));

    public void onRegisterRenderStateModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T entity, AvatarRenderState state) {
                if (!(entity.getVehicle() instanceof HoverboardEntity board)) {
                    return;
                }

                float partialTick = state.partialTick;
                float boardYaw = board.getYRot(partialTick);
                float headYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
                boolean boosting = board.getBoostTicks() > 0;

                // Standing Extreme Gear stance: sideways ~42 deg body, head looking forward
                float stanceBodyYaw = boardYaw - 42.0F;
                state.isPassenger = false;
                state.bodyRot = stanceBodyYaw;
                state.yRot = Mth.clamp(Mth.wrapDegrees(headYaw - stanceBodyYaw), -75.0F, 75.0F);
                state.walkAnimationSpeed = 0.0F;
                if (boosting) {
                    state.isCrouching = true;
                }

                state.setRenderData(
                        HOVERBOARD_RIDER_KEY,
                        new HoverboardRiderData(boardYaw, board.getBankAngle(), board.getPitchAngle(), boosting)
                );
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderPlayerPre(RenderPlayerEvent.Pre<?> event) {
        HoverboardRiderData data = event.getRenderState().getRenderData(HOVERBOARD_RIDER_KEY);
        if (data == null) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();

        // Pivot around the boots planted on the hoverboard deck so the rider leans & banks in sync with the board
        float alignYaw = 180.0F - data.boardYaw();
        poseStack.rotateDegrees(Axis.YP, alignYaw);
        float forwardLean = data.boosting() ? 10.0F : 3.5F;
        poseStack.rotateDegrees(Axis.XP, -data.pitchAngle() * 0.65F + forwardLean);
        poseStack.rotateDegrees(Axis.ZP, data.bankAngle() * 0.85F);
        poseStack.rotateDegrees(Axis.YP, -alignYaw);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderPlayerPost(RenderPlayerEvent.Post<?> event) {
        HoverboardRiderData data = event.getRenderState().getRenderData(HOVERBOARD_RIDER_KEY);
        if (data != null) {
            event.getPoseStack().popPose();
        }
    }
}
