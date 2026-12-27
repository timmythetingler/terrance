package com.terrance.mod.client;

import com.terrance.mod.TerranceMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TerranceMod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(TerranceModel.LAYER, TerranceModel::create);
        event.registerLayerDefinition(EggToiletModel.LAYER, EggToiletModel::create);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(TerranceMod.TERRANCE.get(), TerranceRenderer::new);
        event.registerEntityRenderer(TerranceMod.BLACK_HOLE.get(), BlackHoleRenderer::new);
        event.registerEntityRenderer(TerranceMod.EGG_TOILET.get(), EggToiletRenderer::new);
    }
}
