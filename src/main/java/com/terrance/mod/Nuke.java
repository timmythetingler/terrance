package com.terrance.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Digs the crater a bit at a time, from the middle outwards, so the game doesn't freeze. */
@Mod.EventBusSubscriber(modid = TerranceMod.ID)
public class Nuke {
    private static final int RADIUS = 64;   // crater size: bigger = laggier
    private static final int DEPTH = 22;
    private static final int PER_TICK = 300;
    private static final List<Nuke> ACTIVE = new ArrayList<>();

    private final ServerLevel level;
    private final BlockPos centre;
    private final List<int[]> columns = new ArrayList<>();
    private int next;

    private Nuke(ServerLevel level, BlockPos centre) {
        this.level = level;
        this.centre = centre;
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                if (x * x + z * z <= RADIUS * RADIUS) columns.add(new int[]{x, z});
            }
        }
        columns.sort(Comparator.comparingInt(c -> c[0] * c[0] + c[1] * c[1]));
    }

    public static void start(ServerLevel level, BlockPos centre) {
        ACTIVE.add(new Nuke(level, centre));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ACTIVE.removeIf(Nuke::dig);
    }

    private boolean dig() {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int n = 0; n < PER_TICK && next < columns.size(); n++, next++) {
            int[] c = columns.get(next);
            int x = centre.getX() + c[0], z = centre.getZ() + c[1];
            if (!level.hasChunkAt(pos.set(x, centre.getY(), z))) continue;
            double part = (c[0] * c[0] + c[1] * c[1]) / (double) (RADIUS * RADIUS);
            int bottom = centre.getY() - (int) (DEPTH * (1 - part)) - 1;
            bottom = Math.max(bottom, level.getMinBuildHeight() + 5);
            for (int y = centre.getY() + 30; y >= bottom; y--) {
                pos.set(x, y, z);
                BlockState state = level.getBlockState(pos);
                if (state.isAir() || state.getDestroySpeed(level, pos) < 0) continue; // bedrock stays
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            pos.set(x, bottom - 1, z);
            if (level.random.nextInt(3) == 0 && level.getBlockState(pos).getDestroySpeed(level, pos) >= 0) {
                Block scorch = level.random.nextBoolean() ? Blocks.MAGMA_BLOCK
                        : level.random.nextBoolean() ? Blocks.BLACKSTONE : Blocks.CRYING_OBSIDIAN;
                level.setBlock(pos, scorch.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            if (next % 150 == 0) {
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, centre.getY(), z, 1, 0, 0, 0, 0);
            }
        }
        return next >= columns.size();
    }
}
