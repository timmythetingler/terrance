package com.terrance.mod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.terrance.mod.TerranceMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

/** The goddess cutscene, drawn over the whole screen. Times are in ticks (20 = 1 second). */
@Mod.EventBusSubscriber(modid = TerranceMod.ID, value = Dist.CLIENT)
public class Cutscene {
    private static final ResourceLocation EARTH =
            new ResourceLocation(TerranceMod.ID, "textures/cutscene/earth.png");
    private static final ResourceLocation GODDESS =
            new ResourceLocation(TerranceMod.ID, "textures/cutscene/goddess.png");
    private static final int END = 250;
    private static int time = -1;

    public static void start() { time = 0; }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || time < 0 || mc.isPaused()) return;
        if (mc.player == null) { time = -1; return; }
        time++;
        if (time == 2) sound(SoundEvents.BEACON_ACTIVATE, 0.5F);
        if (time == 30) sound(SoundEvents.ELYTRA_FLYING, 0.6F);
        if (time == 80) sound(SoundEvents.END_PORTAL_SPAWN, 0.7F);
        if (time == 120) sound(SoundEvents.WARDEN_SONIC_CHARGE, 0.5F);
        if (time == 150) sound(SoundEvents.WARDEN_SONIC_BOOM, 0.5F);
        if (time == 200) { sound(SoundEvents.GENERIC_EXPLODE, 0.4F); sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6F); }
        if (time > END) time = -1;
    }

    private static void sound(SoundEvent s, float pitch) {
        Minecraft.getInstance().player.playSound(s, 1.0F, pitch);
    }

    private static float ease(float from, float to, float t) {
        float f = Mth.clamp((t - from) / (to - from), 0, 1);
        return f * f * (3 - 2 * f);
    }

    private static int argb(float a, int rgb) {
        return (int) (Mth.clamp(a, 0, 1) * 255) << 24 | rgb;
    }

    @SubscribeEvent
    public static void draw(RenderGuiEvent.Post event) {
        if (time < 0) return;
        GuiGraphics g = event.getGuiGraphics();
        float t = time + event.getPartialTick();
        int w = event.getWindow().getGuiScaledWidth(), h = event.getWindow().getGuiScaledHeight();

        g.pose().pushPose();
        g.pose().translate(0, 0, 1000); // above the HUD
        RenderSystem.enableBlend();
        if (t < 30) {
            g.fill(0, 0, w, h, argb(ease(10, 30, t), 0xFFFFFF));
        } else if (t < 200) {
            space(g, t, w, h);
        } else if (t < 220) {
            impact(g, t, w, h);
        } else {
            g.fill(0, 0, w, h, argb(1 - ease(220, END, t), 0xFFFFFF));
        }
        // cinema bars
        int bar = (int) (h * 0.11F * Math.min(ease(0, 15, t), 1 - ease(230, END, t)));
        g.fill(0, 0, w, bar, 0xFF000000);
        g.fill(0, h - bar, w, h, 0xFF000000);
        g.setColor(1, 1, 1, 1);
        g.pose().popPose();
    }

    private static void space(GuiGraphics g, float t, int w, int h) {
        g.fill(0, 0, w, h, 0xFF05020F);
        float shake = t > 150 ? (float) Math.sin(t * 9) * 3 : 0;
        g.pose().pushPose();
        g.pose().translate(shake, -shake, 0);

        // stars stream past while the camera pulls away
        Random r = new Random(5);
        float speed = Math.max(1 - ease(30, 80, t), ease(170, 198, t));
        for (int i = 0; i < 160; i++) {
            float x = r.nextFloat() * w - w / 2F, y = r.nextFloat() * h - h / 2F;
            float len = speed * (Math.abs(x) + Math.abs(y)) * 0.12F;
            g.pose().pushPose();
            g.pose().translate(w / 2F + x, h / 2F + y, 0);
            g.pose().mulPose(Axis.ZP.rotation((float) Math.atan2(y, x)));
            g.fill(0, 0, 1 + (int) len, 1, argb(0.4F + 0.6F * r.nextFloat(), 0xFFFFFF));
            g.pose().popPose();
        }

        float out = ease(30, 90, t), dive = ease(170, 200, t);
        float earthSize = Mth.lerp(dive, Mth.lerp(out, h * 6F, h * 0.55F), h * 7F);
        float earthX = w / 2F, earthY = Mth.lerp(dive, Mth.lerp(out, h / 2F, h * 0.78F), h / 2F);

        // the goddess rises behind the Earth
        float appear = ease(80, 120, t);
        float size = h * 0.85F * (1 + dive * 2);
        float godY = h * 0.34F + (1 - appear) * h * 0.35F + (float) Math.sin(t * 0.08F) * 3 - dive * h;
        if (appear > 0) {
            for (int i = 0; i < 24; i++) { // turning rays of light
                g.pose().pushPose();
                g.pose().translate(w / 2F, godY, 0);
                g.pose().mulPose(Axis.ZP.rotationDegrees(i * 15 + t * 0.6F));
                g.fill(0, -2, w, 2, argb(0.12F * appear, i % 2 == 0 ? 0xFFE070 : 0xC070FF));
                g.pose().popPose();
            }
            image(g, GODDESS, w / 2F, godY, size, 128, appear);
        }

        image(g, EARTH, earthX, earthY, earthSize, 256, 1);

        float charge = ease(120, 150, t);
        float orbY = godY + size * 0.12F;
        if (t >= 120 && t < 170) orb(g, w / 2F, orbY, h * 0.09F * charge * (1 + 0.1F * (float) Math.sin(t * 2)));
        if (t >= 150) { // the laser
            float reach = ease(150, 162, t);
            int top = (int) Math.max(-20, orbY), bottom = (int) Mth.lerp(reach, top, earthY);
            int wide = (int) (h * 0.05F * (1 + 0.15F * Math.sin(t * 3)) * (1 + dive * 4));
            int x = (int) earthX;
            g.fill(x - wide * 3, top, x + wide * 3, bottom, argb(0.2F, 0xA040FF));
            g.fill(x - wide * 2, top, x + wide * 2, bottom, argb(0.45F, 0xFFD030));
            g.fill(x - wide, top, x + wide, bottom, 0xFFFFFFF0);
            orb(g, earthX, bottom, wide * (2 + 2 * ease(160, 170, t)));
        }
        g.pose().popPose();
        g.fill(0, 0, w, h, argb(1 - ease(30, 45, t), 0xFFFFFF));
        g.fill(0, 0, w, h, argb(ease(192, 200, t), 0xFFFFFF));
    }

    /** Black and white flashes with speed lines and an expanding mushroom of light. */
    private static void impact(GuiGraphics g, float t, int w, int h) {
        boolean dark = ((int) (t - 200) / 3) % 2 == 0;
        g.fill(0, 0, w, h, dark ? 0xFF000000 : 0xFFFFFFFF);
        int ink = dark ? 0xFFFFFF : 0x000000;
        Random r = new Random((int) t / 3);
        for (int i = 0; i < 90; i++) {
            g.pose().pushPose();
            g.pose().translate(w / 2F, h * 0.65F, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(r.nextFloat() * 360));
            int from = (int) (h * (0.12F + r.nextFloat() * 0.3F));
            int thick = 1 + r.nextInt(4);
            g.fill(from, -thick, w, thick, argb(1, ink));
            g.pose().popPose();
        }
        float grow = ease(200, 218, t);
        g.fill(0, (int) (h * 0.65F) - 2, w, (int) (h * 0.65F) + 2, argb(1, ink));
        orb(g, w / 2F, h * 0.65F, h * (0.1F + 0.18F * grow));
        orb(g, w / 2F, h * (0.65F - 0.35F * grow), h * 0.14F * grow);
    }

    private static void orb(GuiGraphics g, float x, float y, float radius) {
        disc(g, x, y, radius * 1.5F, argb(0.3F, 0xA040FF));
        disc(g, x, y, radius, argb(0.8F, 0xFFD030));
        disc(g, x, y, radius * 0.6F, 0xFFFFFFFF);
    }

    private static void disc(GuiGraphics g, float x, float y, float radius, int colour) {
        int r = (int) radius;
        for (int dy = -r; dy < r; dy += 2) {
            int half = (int) Math.sqrt(Math.max(0, r * r - dy * dy));
            g.fill((int) x - half, (int) y + dy, (int) x + half, (int) y + dy + 2, colour);
        }
    }

    private static void image(GuiGraphics g, ResourceLocation tex, float x, float y, float size, int res, float alpha) {
        g.flush();
        g.setColor(1, 1, 1, alpha);
        g.pose().pushPose();
        g.pose().translate(x - size / 2, y - size / 2, 0);
        g.pose().scale(size / res, size / res, 1);
        g.blit(tex, 0, 0, res, res, 0, 0, res, res, res, res);
        g.pose().popPose();
        g.flush();
        g.setColor(1, 1, 1, 1);
    }
}
