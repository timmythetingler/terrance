package com.terrance.mod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.terrance.mod.Net;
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

/** Egg Toilet's screen effects: ram impact frame, jumpscare and super laser. */
@Mod.EventBusSubscriber(modid = TerranceMod.ID, value = Dist.CLIENT)
public class EggScreens {
    private static final ResourceLocation PICTURE =
            new ResourceLocation(TerranceMod.ID, "textures/cutscene/egg_toilet.png");
    private static int type, time = -1;

    public static void start(int which) {
        type = which;
        time = 0;
    }

    private static int length() {
        return type == Net.IMPACT ? 9 : type == Net.JUMPSCARE ? 22 : 90;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || time < 0 || mc.isPaused()) return;
        if (mc.player == null) { time = -1; return; }
        time++;
        if (type == Net.JUMPSCARE && time == 1) {
            sound(SoundEvents.GHAST_SCREAM, 0.8F);
            sound(SoundEvents.ELDER_GUARDIAN_CURSE, 1.4F);
        }
        if (type == Net.SUPER_LASER) {
            if (time == 2) sound(SoundEvents.WARDEN_SONIC_CHARGE, 0.4F); // slowed right down
            if (time == 20 || time == 36) sound(SoundEvents.WARDEN_HEARTBEAT, 0.6F);
            if (time == 52) sound(SoundEvents.WARDEN_SONIC_BOOM, 0.6F);
            if (time == 62) sound(SoundEvents.GENERIC_EXPLODE, 0.5F);
        }
        if (time > length()) time = -1;
    }

    private static void sound(SoundEvent s, float pitch) {
        Minecraft.getInstance().player.playSound(s, 1.0F, pitch);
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
        g.pose().translate(0, 0, 1100);
        RenderSystem.enableBlend();

        if (type == Net.IMPACT) {
            boolean dark = (int) t / 3 == 1;
            g.fill(0, 0, w, h, argb(0.92F, dark ? 0x000000 : 0xFFFFFF));
            lines(g, w, h, dark ? 0xFFFFFF : 0x000000, (int) t);
            picture(g, w / 2F, h / 2F, h * 0.6F);
        } else if (type == Net.JUMPSCARE) {
            g.fill(0, 0, w, h, 0xFF000000);
            float shake = (float) Math.sin(t * 8) * h * 0.02F;
            // zoomed so his face fills the screen, lunging closer
            float size = h * (2.2F + Math.min(t, 6) * 0.2F);
            picture(g, w / 2F + shake, h / 2F + size * 0.09F - shake, size);
        } else {
            superLaser(g, t, w, h);
        }
        g.pose().popPose();
    }

    private static void superLaser(GuiGraphics g, float t, int w, int h) {
        if (t >= 66) { // fade from white back to the game
            g.fill(0, 0, w, h, argb(1 - (t - 66) / 22F, 0xFFFFFF));
            return;
        }
        g.fill(0, 0, w, h, 0xFF08080C);
        float zoom = Mth.clamp(t / 36F, 0, 1);
        zoom = zoom * zoom * (3 - 2 * zoom);
        float size = h * Mth.lerp(zoom, 0.7F, 3.6F);
        float shake = t > 30 ? (float) Math.sin(t * 7) * (t - 30) * 0.08F : 0;
        // the glasses sit at about 36% down the picture; keep them in the middle as we zoom
        float eyeY = h * 0.5F;
        float centreY = eyeY + size * Mth.lerp(zoom, 0.0F, 0.16F);
        picture(g, w / 2F + shake, centreY, size);
        g.flush();
        float charge = Mth.clamp((t - 30) / 22F, 0, 1);
        float spread = size * 2.5F / 28F;
        float lensY = centreY - size * 0.16F;
        for (int side = -1; side <= 1; side += 2) {
            float x = w / 2F + size * 0.5F / 28F + side * spread + shake;
            orb(g, x, lensY, h * 0.09F * charge * (1 + 0.1F * (float) Math.sin(t * 3)));
        }
        if (t >= 52) {
            float blast = (t - 52) / 10F;
            lines(g, w, h, 0xFFFFFF, (int) t);
            orb(g, w / 2F, lensY, h * blast * 1.2F);
            g.fill(0, 0, w, h, argb((t - 58) / 8F, 0xFFFFFF));
        }
        int bar = h / 9;
        g.fill(0, 0, w, bar, 0xFF000000);
        g.fill(0, h - bar, w, h, 0xFF000000);
    }

    private static void lines(GuiGraphics g, int w, int h, int colour, int seed) {
        Random r = new Random(seed);
        for (int i = 0; i < 70; i++) {
            g.pose().pushPose();
            g.pose().translate(w / 2F, h / 2F, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(r.nextFloat() * 360));
            int from = (int) (h * (0.25F + r.nextFloat() * 0.3F)), thick = 1 + r.nextInt(3);
            g.fill(from, -thick, w, thick, 0xFF000000 | colour);
            g.pose().popPose();
        }
    }

    private static void orb(GuiGraphics g, float x, float y, float radius) {
        for (int layer = 0; layer < 3; layer++) {
            int r = (int) (radius * (1.5F - layer * 0.4F));
            int colour = argb(0.3F + layer * 0.35F, layer == 0 ? 0xA0C8FF : 0xFFFFFF);
            for (int dy = -r; dy < r; dy += 2) {
                int half = (int) Math.sqrt(Math.max(0, (double) r * r - (double) dy * dy));
                g.fill((int) x - half, (int) y + dy, (int) x + half, (int) y + dy + 2, colour);
            }
        }
    }

    private static void picture(GuiGraphics g, float x, float y, float size) {
        g.pose().pushPose();
        g.pose().translate(x - size / 2, y - size / 2, 0);
        g.pose().scale(size / 28, size / 28, 1);
        g.blit(PICTURE, 0, 0, 28, 28, 0, 0, 28, 28, 28, 28);
        g.pose().popPose();
        g.flush();
    }
}
