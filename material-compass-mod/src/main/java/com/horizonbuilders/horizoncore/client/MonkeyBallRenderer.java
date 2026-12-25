package com.horizonbuilders.horizoncore.client;

import com.horizonbuilders.horizoncore.HorizonCoreMod;
import com.horizonbuilders.horizoncore.entity.MonkeyBallEntity;
import com.horizonbuilders.horizoncore.item.MonkeyBallVariant;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Smooth 3D translucent UV-sphere renderer for the Super Monkey Ball entity.
 * Uses RenderTypes.entityTranslucentCull so:
 * - In 3rd person & for other players, the glossy tinted sphere with its iconic Super Monkey Ball
 *   equator seam rolls smoothly around the running player inside, squashing elastically on bounces.
 * - In 1st person (camera inside the ball), backface culling keeps the rider's view unobstructed.
 */
@OnlyIn(Dist.CLIENT)
public class MonkeyBallRenderer extends EntityRenderer<MonkeyBallEntity, MonkeyBallRenderer.MonkeyBallRenderState> {
    private static final int LAT_SEGMENTS = 14;
    private static final int LON_SEGMENTS = 24;
    private static final float SPHERE_RADIUS = 0.84F;

    private static final Identifier TEX_AIAI =
            Identifier.fromNamespaceAndPath(HorizonCoreMod.MODID, "textures/entity/monkey_ball_aiai.png");
    private static final Identifier TEX_MEEMEE =
            Identifier.fromNamespaceAndPath(HorizonCoreMod.MODID, "textures/entity/monkey_ball_meemee.png");
    private static final Identifier TEX_BABY =
            Identifier.fromNamespaceAndPath(HorizonCoreMod.MODID, "textures/entity/monkey_ball_baby.png");
    private static final Identifier TEX_GONGON =
            Identifier.fromNamespaceAndPath(HorizonCoreMod.MODID, "textures/entity/monkey_ball_gongon.png");

    public MonkeyBallRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.72F;
        this.shadowStrength = 0.55F;
    }

    @Override
    public MonkeyBallRenderState createRenderState() {
        return new MonkeyBallRenderState();
    }

    @Override
    public void extractRenderState(MonkeyBallEntity entity, MonkeyBallRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.variant = entity.getVariant();
        state.yRot = entity.getYRot(partialTicks);
        state.rollAngle = entity.getRollAngle(partialTicks);
        state.squash = entity.getSquash(partialTicks);
        state.dashing = entity.getSpinDashTicks() > 0;
        state.turbo = entity.getTurboTicks() > 0;
    }

    @Override
    public void submit(
            MonkeyBallRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState camera
    ) {
        super.submit(state, poseStack, submitNodeCollector, camera);

        Identifier texture = textureForVariant(state.variant);
        int light = state.turbo ? 0x00F000F0 : state.lightCoords;
        int tintArgb = state.turbo ? 0xFFFFF2B8 : (state.dashing ? 0xFFFFFFFF : 0xF5FFFFFF);

        poseStack.pushPose();

        // Elastic squash-and-stretch anchored at ground contact (Y = 0)
        float squash = state.squash;
        float scaleXZ = 1.0F + squash * 0.24F;
        float scaleY = 1.0F - squash * 0.28F;
        poseStack.scale(scaleXZ, scaleY, scaleXZ);

        // Center of the sphere
        poseStack.translate(0.0F, SPHERE_RADIUS, 0.0F);

        // Align rolling axis perpendicular to travel heading (yaw), then pitch-roll forward!
        poseStack.rotateDegrees(Axis.YP, 180.0F - state.yRot);
        poseStack.rotateDegrees(Axis.XP, state.rollAngle);

        submitNodeCollector.submitCustomGeometry(
                poseStack,
                RenderTypes.entityTranslucentCull(texture),
                (pose, consumer) -> emitUvSphere(pose, consumer, SPHERE_RADIUS, light, tintArgb)
        );

        poseStack.popPose();
    }

    private static void emitUvSphere(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float radius,
            int light,
            int tintArgb
    ) {
        for (int lat = 0; lat < LAT_SEGMENTS; lat++) {
            float v0 = (float) lat / LAT_SEGMENTS;
            float v1 = (float) (lat + 1) / LAT_SEGMENTS;
            float phi0 = v0 * Mth.PI;
            float phi1 = v1 * Mth.PI;

            float sinPhi0 = Mth.sin(phi0);
            float cosPhi0 = Mth.cos(phi0);
            float sinPhi1 = Mth.sin(phi1);
            float cosPhi1 = Mth.cos(phi1);

            for (int lon = 0; lon < LON_SEGMENTS; lon++) {
                float u0 = (float) lon / LON_SEGMENTS;
                float u1 = (float) (lon + 1) / LON_SEGMENTS;
                float theta0 = u0 * Mth.TWO_PI;
                float theta1 = u1 * Mth.TWO_PI;

                float sinTheta0 = Mth.sin(theta0);
                float cosTheta0 = Mth.cos(theta0);
                float sinTheta1 = Mth.sin(theta1);
                float cosTheta1 = Mth.cos(theta1);

                // Outward-facing CCW quad: (phi0, theta0) -> (phi0, theta1) -> (phi1, theta1) -> (phi1, theta0)
                addSphereVertex(pose, consumer, sinPhi0 * cosTheta0, cosPhi0, sinPhi0 * sinTheta0, radius, u0, v0, light, tintArgb);
                addSphereVertex(pose, consumer, sinPhi0 * cosTheta1, cosPhi0, sinPhi0 * sinTheta1, radius, u1, v0, light, tintArgb);
                addSphereVertex(pose, consumer, sinPhi1 * cosTheta1, cosPhi1, sinPhi1 * sinTheta1, radius, u1, v1, light, tintArgb);
                addSphereVertex(pose, consumer, sinPhi1 * cosTheta0, cosPhi1, sinPhi1 * sinTheta0, radius, u0, v1, light, tintArgb);
            }
        }
    }

    private static void addSphereVertex(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float nx,
            float ny,
            float nz,
            float radius,
            float u,
            float v,
            int light,
            int tintArgb
    ) {
        consumer.addVertex(pose, nx * radius, ny * radius, nz * radius)
                .setColor(tintArgb)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }

    private static Identifier textureForVariant(MonkeyBallVariant variant) {
        return switch (variant) {
            case AIAI -> TEX_AIAI;
            case MEEMEE -> TEX_MEEMEE;
            case BABY -> TEX_BABY;
            case GONGON -> TEX_GONGON;
        };
    }

    @OnlyIn(Dist.CLIENT)
    public static class MonkeyBallRenderState extends EntityRenderState {
        public MonkeyBallVariant variant = MonkeyBallVariant.AIAI;
        public float yRot;
        public float rollAngle;
        public float squash;
        public boolean dashing;
        public boolean turbo;
    }
}
