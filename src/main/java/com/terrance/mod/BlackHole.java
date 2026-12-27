package com.terrance.mod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class BlackHole extends Entity {
    public static final int LIFETIME = 140;
    private static final double RANGE = 12.0D;

    private LivingEntity owner;
    private Vec3 velocity = Vec3.ZERO;

    public BlackHole(EntityType<? extends BlackHole> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void launch(LivingEntity owner, Vec3 velocity) {
        this.owner = owner;
        this.velocity = velocity;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        if (tickCount < 40) {
            setPos(position().add(velocity));
        }

        ServerLevel level = (ServerLevel) level();
        Vec3 c = position();

        // particles spiralling inwards
        for (int i = 0; i < 6; i++) {
            double angle = tickCount * 0.35 + i * Math.PI / 3;
            double r = 4.0 - ((tickCount + i * 5) % 30) * 0.12;
            level.sendParticles(ParticleTypes.REVERSE_PORTAL,
                    c.x + Math.cos(angle) * r, c.y + Math.sin(angle * 2) * 0.4, c.z + Math.sin(angle) * r,
                    2, 0.05, 0.05, 0.05, 0.02);
        }
        level.sendParticles(ParticleTypes.PORTAL, c.x, c.y, c.z, 20, 0.2, 0.2, 0.2, 2.0);
        if (tickCount % 30 == 1) playSound(SoundEvents.BEACON_AMBIENT, 4.0F, 0.5F);

        for (Entity e : level.getEntities(this, getBoundingBox().inflate(RANGE))) {
            if (e == owner || e instanceof BlackHole || e instanceof Terrance) continue;
            if (e instanceof LivingEntity && !Terrance.canHurt(e)) continue;
            if (e instanceof Player p && (p.isCreative() || p.isSpectator())) continue;
            Vec3 pull = c.subtract(e.position().add(0, e.getBbHeight() / 2, 0));
            double dist = pull.length();
            if (dist > RANGE || dist < 0.1) continue;
            double strength = 0.06 + 0.14 * (1 - dist / RANGE);
            e.setDeltaMovement(e.getDeltaMovement().scale(0.92).add(pull.normalize().scale(strength)));
            e.hurtMarked = true; // makes players actually get pulled
            e.fallDistance = 0;
            if (dist < 2.5 && tickCount % 10 == 0 && e instanceof LivingEntity living) {
                living.hurt(damageSources().indirectMagic(this, owner), 6.0F);
            }
        }

        if (tickCount >= LIFETIME) {
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y, c.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 80, 0.1, 0.1, 0.1, 0.6);
            playSound(SoundEvents.GENERIC_EXPLODE, 4.0F, 0.6F);
            discard();
        }
    }

    @Override protected void defineSynchedData() {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) { tickCount = tag.getInt("Age"); }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { tag.putInt("Age", tickCount); }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
