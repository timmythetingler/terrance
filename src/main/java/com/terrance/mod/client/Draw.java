package com.terrance.mod.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Glowing quads for the lasers and black hole (used with RenderType.lightning). */
final class Draw {
    static void quad(VertexConsumer v, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                     float r, float g, float bl, float alpha) {
        for (Vec3 p : new Vec3[]{a, b, c, d, d, c, b, a}) { // both sides
            v.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, bl, alpha).endVertex();
        }
    }

    static void beam(VertexConsumer v, Matrix4f m, Vec3 from, Vec3 to, double width, double spin,
                     float r, float g, float b, float alpha) {
        Vec3 dir = to.subtract(from).normalize();
        Vec3 up = Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 s = dir.cross(up).normalize();
        Vec3 t = dir.cross(s).normalize();
        for (int i = 0; i < 4; i++) {
            double angle = spin + i * Math.PI / 4;
            Vec3 off = s.scale(Math.cos(angle) * width).add(t.scale(Math.sin(angle) * width));
            quad(v, m, from.add(off), from.subtract(off), to.subtract(off), to.add(off), r, g, b, alpha);
        }
    }

    /** Flat glowing ring on the ground (or in the air). */
    static void ring(VertexConsumer v, Matrix4f m, Vec3 c, double inner, double outer,
                     float r, float g, float b, float alpha) {
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI / 20, n = (i + 1) * Math.PI / 20;
            quad(v, m, polar(c, inner, a, 0), polar(c, outer, a, 0), polar(c, outer, n, 0), polar(c, inner, n, 0),
                    r, g, b, alpha);
        }
    }

    /** Upright glowing wall in a circle, used for the shockwave. */
    static void wall(VertexConsumer v, Matrix4f m, Vec3 c, double radius, double height,
                     float r, float g, float b, float alpha) {
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI / 20, n = (i + 1) * Math.PI / 20;
            quad(v, m, polar(c, radius, a, 0), polar(c, radius, a, height), polar(c, radius, n, height),
                    polar(c, radius, n, 0), r, g, b, alpha);
        }
    }

    /** Glowing ball made of crossed rings. */
    static void orb(VertexConsumer v, Matrix4f m, Vec3 c, double radius, double spin,
                    float r, float g, float b, float alpha) {
        for (int k = 0; k < 4; k++) {
            double tilt = spin + k * Math.PI / 4;
            Vec3 last = c.add(Math.cos(tilt) * radius, 0, Math.sin(tilt) * radius);
            for (int i = 1; i <= 20; i++) {
                double a = i * Math.PI / 10;
                Vec3 next = c.add(Math.cos(a) * Math.cos(tilt) * radius, Math.sin(a) * radius,
                        Math.cos(a) * Math.sin(tilt) * radius);
                beam(v, m, last, next, radius * 0.18, 0, r, g, b, alpha);
                last = next;
            }
        }
    }

    private static Vec3 polar(Vec3 c, double radius, double angle, double up) {
        return c.add(Math.cos(angle) * radius, up, Math.sin(angle) * radius);
    }
}
