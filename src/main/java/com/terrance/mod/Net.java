package com.terrance.mod;

import com.terrance.mod.client.Cutscene;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** Tells a player's game to play the goddess cutscene. */
public class Net {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(TerranceMod.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public static class Play {}

    public static void register() {
        CHANNEL.registerMessage(0, Play.class, (Play msg, FriendlyByteBuf buf) -> {}, buf -> new Play(), Net::handle);
    }

    private static void handle(Play msg, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Cutscene.start()));
        context.get().setPacketHandled(true);
    }

    public static void playCutscene(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Play());
    }
}
