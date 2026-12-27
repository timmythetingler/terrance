package com.terrance.mod;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(TerranceMod.ID)
public class TerranceMod {
    public static final String ID = "terrance";

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ID);

    public static final RegistryObject<EntityType<Terrance>> TERRANCE = ENTITIES.register("terrance",
            () -> EntityType.Builder.of(Terrance::new, MobCategory.MONSTER)
                    .sized(2.2F, 5.1F).clientTrackingRange(10).build("terrance"));

    public static final RegistryObject<EntityType<BlackHole>> BLACK_HOLE = ENTITIES.register("black_hole",
            () -> EntityType.Builder.<BlackHole>of(BlackHole::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(8).updateInterval(1).build("black_hole"));

    public static final RegistryObject<Item> SPAWN_EGG = ITEMS.register("terrance_spawn_egg",
            () -> new ForgeSpawnEggItem(TERRANCE, 0xA855D6, 0xEAEA4A, new Item.Properties()));

    public static final RegistryObject<EntityType<EggToilet>> EGG_TOILET = ENTITIES.register("egg_toilet",
            () -> EntityType.Builder.of(EggToilet::new, MobCategory.MONSTER)
                    .sized(1.2F, 1.6F).clientTrackingRange(10).updateInterval(1).build("egg_toilet"));

    // white tint so the custom icon shows its own colours
    public static final RegistryObject<Item> EGG_TOILET_EGG = ITEMS.register("egg_toilet_spawn_egg",
            () -> new ForgeSpawnEggItem(EGG_TOILET, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));

    public TerranceMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener(this::attributes);
        bus.addListener(this::creativeTab);
        Net.register();
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(TERRANCE.get(), Terrance.createAttributes().build());
        event.put(EGG_TOILET.get(), EggToilet.createAttributes().build());
    }

    private void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(SPAWN_EGG);
            event.accept(EGG_TOILET_EGG);
        }
    }
}
