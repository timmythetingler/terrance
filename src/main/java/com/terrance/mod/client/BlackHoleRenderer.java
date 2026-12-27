package com.terrance.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.terrance.mod.BlackHole;
import com.terrance.mod.TerranceMod;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class BlackHoleRenderer extends EntityRenderer<BlackHole> {
    private static final ResourceLocation BLACK =
            new ResourceLocation(TerranceMod.ID, "textures/entity/black.png");

    public BlackHoleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BlackHole hole, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float time = hole.tickCount + partialTick;
        // grows in, then collapses at the end
        float size = Math.max(0, Math.min(1, Math.min(time / 15F, (BlackHole.LIFETIME - time) / 10F)));
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();

        // black core
        VertexConsumer core = buffers.getBuffer(RenderType.entityCutoutNoCull(BLACK));
        double radius = 1.1 * size;
        for (int lat = 0; lat < 12; lat++) {
            for (int lon = 0; lon < 20; lon++) {
                Vec3[] q = {point(radius, lat, lon), point(radius, lat + 1, lon),
                        point(radius, lat + 1, lon + 1), point(radius, lat, lon + 1)};
                for (Vec3 p : q) {
                    core.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(255, 255, 255, 255)
                            .uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY)
                            .uv2(LightTexture.FULL_BRIGHT).normal(n, 0, 1, 0).endVertex();
                }
            }
        }

        VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
        // spinning accretion disc: yellow inside, purple outside
        for (int ring = 0; ring < 6; ring++) {
            double in = (1.3 + ring * 0.35) * size, out = in + 0.3 * size;
            float mix = ring / 5F;
            for (int i = 0; i < 40; i++) {
                double a = i * Math.PI / 20, b = (i + 1) * Math.PI / 20;
                float flicker = 0.55F + 0.45F * (float) Math.sin(a * 3 - time * (0.6 - ring * 0.06) + ring);
                Draw.quad(glow, m, disc(in, a), disc(out, a), disc(out, b), disc(in, b),
                        1.0F - 0.4F * mix, 0.85F - 0.7F * mix, 0.2F + 0.8F * mix,
                        flicker * (0.8F - 0.1F * ring));
            }
        }
        // halo rings wrapping the core
        for (int k = 0; k < 3; k++) {
            double tilt = time * 0.07 + k * Math.PI / 3;
            Vec3 last = halo(1.3 * size, 0, tilt);
            for (int i = 1; i <= 32; i++) {
                Vec3 next = halo(1.3 * size, i * Math.PI / 16, tilt);
                Draw.beam(glow, m, last, next, 0.05 * size, 0, 0.75F, 0.3F, 1.0F, 0.6F);
                last = next;
            }
        }
        super.render(hole, yaw, partialTick, pose, buffers, light);
    }

    private static Vec3 point(double r, int lat, int lon) {
        double a = Math.PI * lat / 12, b = Math.PI * lon / 10;
        return new Vec3(r * Math.sin(a) * Math.cos(b), r * Math.cos(a), r * Math.sin(a) * Math.sin(b));
    }

    private static Vec3 disc(double r, double a) {
        double x = Math.cos(a) * r, z = Math.sin(a) * r;
        return new Vec3(x, x * 0.25, z); // slightly tilted
    }

    private static Vec3 halo(double r, double a, double tilt) {
        double x = Math.cos(a) * r, y = Math.sin(a) * r;
        return new Vec3(x * Math.cos(tilt), y, x * Math.sin(tilt));
    }

    @Override
    public ResourceLocation getTextureLocation(BlackHole hole) { return BLACK; }
}
