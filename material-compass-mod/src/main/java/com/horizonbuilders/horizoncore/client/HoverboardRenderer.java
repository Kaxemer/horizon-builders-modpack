package com.horizonbuilders.horizoncore.client;

import com.horizonbuilders.horizoncore.HorizonCoreMod;
import com.horizonbuilders.horizoncore.entity.HoverboardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class HoverboardRenderer extends EntityRenderer<HoverboardEntity, HoverboardRenderer.HoverboardRenderState> {
    private final ItemModelResolver itemModelResolver;

    public HoverboardRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemModelResolver = context.getItemModelResolver();
        this.shadowRadius = 0.55F;
        this.shadowStrength = 0.5F;
    }

    @Override
    public HoverboardRenderState createRenderState() {
        return new HoverboardRenderState();
    }

    @Override
    public void extractRenderState(HoverboardEntity entity, HoverboardRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.yRot = entity.getYRot(partialTicks);
        state.bankAngle = entity.getBankAngle();
        state.pitchAngle = entity.getPitchAngle();
        state.boosting = entity.getBoostTicks() > 0;

        ItemStack boardVisual = new ItemStack(HorizonCoreMod.getBoardItemForTier(entity.getTier()));
        this.itemModelResolver.updateForNonLiving(state.boardItem, boardVisual, ItemDisplayContext.FIXED, entity);
    }

    @Override
    public void submit(
            HoverboardRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState camera
    ) {
        super.submit(state, poseStack, submitNodeCollector, camera);

        if (!state.boardItem.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.0F, 0.24F, 0.0F);
            // Align model forward (+Z / -Z) with entity yaw
            poseStack.rotateDegrees(Axis.YP, 180.0F - state.yRot);
            // Pitch nose up on jumps/boosts and bank into turns like Sonic Riders
            poseStack.rotateDegrees(Axis.XP, -state.pitchAngle);
            poseStack.rotateDegrees(Axis.ZP, state.bankAngle);
            float scale = state.boosting ? 1.45F : 1.35F;
            poseStack.scale(scale, scale, scale);

            state.boardItem.submit(
                    poseStack,
                    submitNodeCollector,
                    state.lightCoords,
                    OverlayTexture.NO_OVERLAY,
                    state.outlineColor
            );
            poseStack.popPose();
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class HoverboardRenderState extends EntityRenderState {
        public final ItemStackRenderState boardItem = new ItemStackRenderState();
        public float yRot;
        public float bankAngle;
        public float pitchAngle;
        public boolean boosting;
    }
}
