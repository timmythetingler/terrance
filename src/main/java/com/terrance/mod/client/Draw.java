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
}
