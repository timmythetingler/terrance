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
import net.minecraft.client.renderer.texture.OverlayTexture;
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

    private static final RenderType ANGRY_EYES = RenderType.eyes(
            new ResourceLocation(TerranceMod.ID, "textures/entity/terrance_eyes_angry.png"));

    public TerranceRenderer(EntityRendererProvider.Context context) {
        super(context, new TerranceModel(context.bakeLayer(TerranceModel.LAYER)), 1.4F);
        this.addLayer(new EyesLayer<Terrance, TerranceModel>(this) {
            @Override
            public RenderType renderType() { return EYES; }

            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, Terrance entity,
                               float a, float b, float c, float d, float e, float f) {
                this.getParentModel().renderToBuffer(pose,
                        buffers.getBuffer(entity.isEnraged() ? ANGRY_EYES : EYES), 15728640,
                        OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            }
        });
    }

    @Override
    protected void scale(Terrance entity, PoseStack pose, float partialTick) {
        pose.scale(2.0F, 2.0F, 2.0F);
    }

    @Override
    public boolean shouldRender(Terrance entity, Frustum frustum, double x, double y, double z) {
        return entity.getAttack() != Terrance.NONE || super.shouldRender(entity, frustum, x, y, z);
    }

    @Override
    public void render(Terrance entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        super.render(entity, yaw, partialTick, pose, buffers, light);
        if (entity.getAttack() == Terrance.NONE) return;
        effects(entity, partialTick, pose, buffers);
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

    private void effects(Terrance entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        float t = entity.attackTime(partialTick);
        Vec3 origin = entity.getPosition(partialTick);
        Vec3 feet = Vec3.ZERO.add(0, 0.1, 0);
        VertexConsumer v = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();

        switch (entity.getAttack()) {
            case Terrance.HOLE -> {
                if (t > 20) return;
                float yaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
                Vec3 p = entity.eyePos(Vec3.ZERO, yaw, true).add(entity.getViewVector(partialTick).scale(1.5));
                Draw.orb(v, m, p, 0.2 + t * 0.04, t * 0.4, 0.7F, 0.2F, 1.0F, 0.6F);
            }
            case Terrance.SLAM -> {
                if (t < 32) {
                    Draw.ring(v, m, feet, 2.5 - t * 0.04, 2.9 - t * 0.04, 1.0F, 0.9F, 0.2F, 0.7F);
                    return;
                }
                double r = (t - 32) * 0.7;
                float fade = Math.max(0, 1 - (t - 32) / 22F);
                Draw.wall(v, m, feet, r, 1.2 * fade + 0.2, 0.75F, 0.2F, 1.0F, 0.7F * fade);
                Draw.wall(v, m, feet, Math.max(0, r - 0.8), 0.7 * fade, 1.0F, 0.9F, 0.2F, 0.7F * fade);
                Draw.ring(v, m, feet, Math.max(0, r - 2), r, 0.6F, 0.1F, 0.9F, 0.5F * fade);
            }
            case Terrance.BELLY -> {
                float yaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
                Vec3 from = entity.bellyPos(Vec3.ZERO, yaw);
                if (t < 40) {
                    Draw.orb(v, m, from, 0.2 + t * 0.022, t * 0.3, 1.0F, 0.9F, 0.3F, 0.6F);
                    Vec3 to = entity.bellyEnd(entity.bellyPos(origin, yaw)).subtract(origin);
                    Draw.beam(v, m, from, to, 0.03, 0, 1.0F, 0.1F, 0.4F, 0.6F); // warning line
                    for (int i = 0; i < 12; i++) { // energy being sucked in
                        double a = i * 2.4, k = 1 - ((t / 14 + i / 12.0) % 1);
                        Vec3 dir = new Vec3(Math.cos(a), Math.sin(a * 1.7), Math.sin(a));
                        Draw.beam(v, m, from.add(dir.scale(3 * k)), from.add(dir.scale(3 * k + 0.7)),
                                0.04, 0, 0.8F, 0.3F, 1.0F, 0.8F);
                    }
                } else if (t < 76) {
                    Vec3 to = entity.bellyEnd(entity.bellyPos(origin, yaw)).subtract(origin);
                    double w = Math.min(1, (76 - t) / 8.0) * (1 + 0.15 * Math.sin(t * 2));
                    Draw.beam(v, m, from, to, 0.35 * w, t * 0.5, 1.0F, 1.0F, 0.9F, 1.0F);
                    Draw.beam(v, m, from, to, 0.8 * w, -t * 0.4, 1.0F, 0.85F, 0.1F, 0.4F);
                    Draw.beam(v, m, from, to, 1.3 * w, t * 0.2, 0.7F, 0.15F, 1.0F, 0.2F);
                    Draw.orb(v, m, from, 1.0 * w, t, 1.0F, 0.9F, 0.4F, 0.5F);
                    Draw.orb(v, m, to, 1.6 * w, -t * 0.6, 0.8F, 0.2F, 1.0F, 0.5F);
                }
            }
            case Terrance.METEORS -> {
                for (int i = 0; i < 8; i++) {
                    float left = 30 + i * 7 - t;
                    if (left < 0 || left > 30) continue;
                    Vec3 hit = entity.strikePos(i).subtract(origin).add(0, 0.1, 0);
                    Draw.ring(v, m, hit, 2.7, 3.0, 1.0F, 0.1F, 0.4F, 0.7F);
                    Draw.ring(v, m, hit, 0, 3.0 * (1 - left / 30), 0.6F, 0.1F, 0.9F, 0.3F);
                    if (left > 20) continue;
                    Vec3 sky = new Vec3(0.3, 0.9, 0.2);
                    Vec3 rock = hit.add(sky.scale(left));
                    Draw.orb(v, m, rock, 0.7, t * 0.5, 0.8F, 0.25F, 1.0F, 0.8F);
                    Draw.beam(v, m, rock, rock.add(sky.scale(3)), 0.4, t, 1.0F, 0.6F, 0.1F, 0.4F);
                    Draw.beam(v, m, rock, rock.add(sky.scale(6)), 0.18, -t, 0.7F, 0.2F, 1.0F, 0.6F);
                }
            }
            case Terrance.STORM -> {
                for (int i = 0; i < 6; i++) {
                    if (t > 30 + i * 6) continue;
                    Vec3 hit = entity.strikePos(i).subtract(origin).add(0, 0.1, 0);
                    Draw.ring(v, m, hit, 2.2, 2.5, 0.3F, 0.8F, 1.0F, 0.7F);
                    Draw.wall(v, m, hit, 0.4, 8, 0.4F, 0.6F, 1.0F, 0.15F);
                }
            }
            case Terrance.BLINK -> Draw.orb(v, m, new Vec3(0, 2.6, 0), Math.abs(10 - t) * 0.3, t * 0.6,
                    0.6F, 0.2F, 1.0F, 0.6F);
            case Terrance.GRAVITY -> {
                float fade = Math.max(0, Math.min(1, (50 - t) / 10F));
                for (int i = 0; i < 4; i++) {
                    double rise = (t / 20 + i / 4.0) % 1;
                    Draw.ring(v, m, feet.add(0, rise * 7, 0), 15.6, 16, 0.75F, 0.2F, 1.0F, 0.5F * fade);
                    Draw.ring(v, m, feet.add(0, rise * 7, 0), 2.2 + rise, 2.5 + rise, 1.0F, 0.9F, 0.2F, 0.6F * fade);
                }
            }
            default -> {}
        }
    }

    @Override
    public ResourceLocation getTextureLocation(Terrance entity) { return TEXTURE; }
}
