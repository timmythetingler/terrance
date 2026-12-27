package com.terrance.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.terrance.mod.EggToilet;
import com.terrance.mod.TerranceMod;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class EggToiletRenderer extends MobRenderer<EggToilet, EggToiletModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TerranceMod.ID, "textures/entity/egg_toilet.png");

    public EggToiletRenderer(EntityRendererProvider.Context context) {
        super(context, new EggToiletModel(context.bakeLayer(EggToiletModel.LAYER)), 0.7F);
    }

    @Override
    public boolean shouldRender(EggToilet egg, Frustum frustum, double x, double y, double z) {
        return egg.getBeamTarget() != null || super.shouldRender(egg, frustum, x, y, z);
    }

    @Override
    public void render(EggToilet egg, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        super.render(egg, yaw, partialTick, pose, buffers, light);
        LivingEntity target = egg.getBeamTarget();
        if (target == null) return;
        Vec3 origin = egg.getPosition(partialTick);
        Vec3 end = target.getPosition(partialTick).add(0, target.getBbHeight() * 0.6, 0).subtract(origin);
        float time = egg.tickCount + partialTick;
        VertexConsumer v = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();
        for (boolean first : new boolean[]{true, false}) {
            Vec3 eye = egg.eyePos(Vec3.ZERO, egg.yBodyRot, first);
            Draw.beam(v, m, eye, end, 0.05, time * 0.5, 1.0F, 1.0F, 1.0F, 1.0F);
            Draw.beam(v, m, eye, end, 0.13, -time * 0.4, 0.8F, 0.9F, 1.0F, 0.4F);
            Draw.orb(v, m, eye, 0.14, time * 0.6, 1.0F, 1.0F, 1.0F, 0.7F);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(EggToilet egg) { return TEXTURE; }
}
