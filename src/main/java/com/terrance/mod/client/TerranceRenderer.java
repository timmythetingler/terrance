package com.terrance.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.terrance.mod.Terrance;
import com.terrance.mod.TerranceMod;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class TerranceRenderer extends MobRenderer<Terrance, TerranceModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TerranceMod.ID, "textures/entity/terrance.png");
    private static final RenderType EYES = RenderType.eyes(
            new ResourceLocation(TerranceMod.ID, "textures/entity/terrance_eyes.png"));

    public TerranceRenderer(EntityRendererProvider.Context context) {
        super(context, new TerranceModel(context.bakeLayer(TerranceModel.LAYER)), 1.4F);
        this.addLayer(new EyesLayer<Terrance, TerranceModel>(this) {
            @Override
            public RenderType renderType() { return EYES; }
        });
    }

    @Override
    protected void scale(Terrance entity, PoseStack pose, float partialTick) {
        pose.scale(2.0F, 2.0F, 2.0F);
    }

    @Override
    public boolean shouldRender(Terrance entity, Frustum frustum, double x, double y, double z) {
        return entity.getBeamTarget() != null || super.shouldRender(entity, frustum, x, y, z);
    }

    @Override
    public void render(Terrance entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        super.render(entity, yaw, partialTick, pose, buffers, light);
        LivingEntity target = entity.getBeamTarget();
        if (target == null) return;

        Vec3 origin = entity.getPosition(partialTick);
        Vec3 end = target.getPosition(partialTick).add(0, target.getBbHeight() * 0.5, 0).subtract(origin);
        float headYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
        float time = entity.tickCount + partialTick;
        double pulse = 1.0 + 0.25 * Math.sin(time * 1.3);

        VertexConsumer v = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();
        for (boolean first : new boolean[]{true, false}) {
            Vec3 eye = entity.eyePos(Vec3.ZERO, headYaw, first);
            Draw.beam(v, m, eye, end, 0.05 * pulse, time * 0.4, 1.0F, 1.0F, 0.85F, 1.0F);   // white-hot core
            Draw.beam(v, m, eye, end, 0.14 * pulse, -time * 0.3, 1.0F, 0.9F, 0.1F, 0.35F);  // yellow glow
            Draw.beam(v, m, eye, end, 0.28 * pulse, time * 0.2, 1.0F, 0.7F, 0.0F, 0.10F);   // outer haze

            // two strands corkscrewing around each beam
            Vec3 line = end.subtract(eye);
            Vec3 s = line.cross(new Vec3(0, 1, 0)).normalize();
            Vec3 t = line.cross(s).normalize();
            int steps = Math.max(8, (int) (line.length() * 4));
            for (int strand = 0; strand < 2; strand++) {
                Vec3 last = eye;
                for (int i = 1; i <= steps; i++) {
                    double f = (double) i / steps;
                    double a = f * line.length() * 3 - time * 0.9 + strand * Math.PI;
                    Vec3 p = eye.add(line.scale(f))
                            .add(s.scale(Math.cos(a) * 0.25)).add(t.scale(Math.sin(a) * 0.25));
                    Draw.beam(v, m, last, p, 0.025, 0, 1.0F, 1.0F, 0.3F, 0.7F);
                    last = p;
                }
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(Terrance entity) { return TEXTURE; }
}
