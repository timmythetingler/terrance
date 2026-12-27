package com.terrance.mod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EggToilet extends Monster {
    public static final int FLY = 0, LASER = 1, RAM = 2, SUPER = 3;

    private static final EntityDataAccessor<Integer> STATE =
            SynchedEntityData.defineId(EggToilet.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BEAM_TARGET =
            SynchedEntityData.defineId(EggToilet.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.literal("Egg Toilet"), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);

    private int time;                 // ticks spent in the current move
    private int laserWait = 20;
    private int ramWait = 80;
    private int superWait = 400;      // first super laser after 20 seconds of fighting
    private int scareWait = 600;
    private Vec3 ramDirection = Vec3.ZERO;

    public EggToilet(EntityType<? extends EggToilet> type, Level level) {
        super(type, level);
        setNoGravity(true);
        xpReward = 150;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 600.0D)          // Terrance has 400
                .add(Attributes.MOVEMENT_SPEED, 0.4D)
                .add(Attributes.ATTACK_DAMAGE, 18.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(STATE, FLY);
        entityData.define(BEAM_TARGET, -1);
    }

    public int getState() { return entityData.get(STATE); }

    public LivingEntity getBeamTarget() {
        Entity e = level().getEntity(entityData.get(BEAM_TARGET));
        return e instanceof LivingEntity living ? living : null;
    }

    public Vec3 eyePos(Vec3 base, float yawDegrees, boolean first) {
        double yaw = Math.toRadians(yawDegrees);
        double side = first ? 0.18D : -0.18D;
        return base.add(-Math.sin(yaw) * 0.47 - Math.cos(yaw) * side, 1.12,
                Math.cos(yaw) * 0.47 - Math.sin(yaw) * side);
    }

    @Override
    public void travel(Vec3 input) {
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(0.9));
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    private void setState(int state) {
        entityData.set(STATE, state);
        entityData.set(BEAM_TARGET, -1);
        time = 0;
    }

    private void face(Vec3 p) {
        float yaw = (float) Math.toDegrees(Math.atan2(p.z - getZ(), p.x - getX())) - 90.0F;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossBar.setProgress(getHealth() / getMaxHealth());
        jumpscares();

        LivingEntity t = getTarget();
        if (t == null || !t.isAlive()) {
            if (getState() != FLY) setState(FLY);
            setDeltaMovement(getDeltaMovement().scale(0.8).add(0, onGround() ? 0 : -0.02, 0));
            return;
        }
        time++;
        switch (getState()) {
            case LASER -> laser(t);
            case RAM -> ram(t);
            case SUPER -> superLaser(t);
            default -> fly(t);
        }
    }

    private void hover(LivingEntity t, double speed) {
        double angle = tickCount * 0.04;
        Vec3 goal = t.position().add(Math.cos(angle) * 6, 2.0 + Math.sin(tickCount * 0.1), Math.sin(angle) * 6);
        Vec3 way = goal.subtract(position());
        if (horizontalCollision) way = way.add(0, 8, 0); // fly over walls
        setDeltaMovement(getDeltaMovement().scale(0.7).add(way.normalize().scale(speed * Math.min(1, way.length() / 3))));
    }

    private void fly(LivingEntity t) {
        face(t.position());
        hover(t, 0.16);
        laserWait--;
        ramWait--;
        superWait--;
        if (superWait <= 0 && t instanceof ServerPlayer player && hasLineOfSight(t) && distanceTo(t) < 32) {
            setState(SUPER);
            Net.send(player, Net.SUPER_LASER);
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(20))) {
                if (e != this) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 4));
            }
        } else if (ramWait <= 0 && distanceTo(t) < 24) {
            setState(RAM);
            playSound(SoundEvents.WITHER_SHOOT, 2.0F, 1.6F);
        } else if (laserWait <= 0 && hasLineOfSight(t)) {
            setState(LASER);
            playSound(SoundEvents.BEACON_ACTIVATE, 2.0F, 2.0F);
        }
    }

    private void laser(LivingEntity t) {
        face(t.position());
        hover(t, 0.08);
        if (time >= 8 && hasLineOfSight(t)) {
            entityData.set(BEAM_TARGET, t.getId());
            if (time == 8) playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 3.0F, 1.8F);
            ((ServerLevel) level()).sendParticles(ParticleTypes.END_ROD, t.getX(), t.getY(0.5), t.getZ(),
                    4, 0.2, 0.3, 0.2, 0.15);
            if (time % 10 == 0) t.hurt(damageSources().mobAttack(this), 8.0F);
        } else {
            entityData.set(BEAM_TARGET, -1);
        }
        if (time >= 30) {
            setState(FLY);
            laserWait = 15 + random.nextInt(20);
        }
    }

    private void ram(LivingEntity t) {
        if (time < 12) { // backs up and takes aim: your chance to get out of the way
            face(t.position());
            ramDirection = t.position().add(0, 0.5, 0).subtract(position()).normalize();
            setDeltaMovement(ramDirection.scale(-0.12));
            return;
        }
        setDeltaMovement(ramDirection.scale(1.2));
        ((ServerLevel) level()).sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.7, getZ(), 3, 0.3, 0.3, 0.3, 0.01);
        boolean hit = getBoundingBox().inflate(0.6).intersects(t.getBoundingBox());
        if (hit) {
            t.hurt(damageSources().mobAttack(this), 16.0F);
            t.setDeltaMovement(ramDirection.x * 3.0, 0.9, ramDirection.z * 3.0);
            t.hurtMarked = true;
            playSound(SoundEvents.GENERIC_EXPLODE, 2.0F, 1.4F);
            if (t instanceof ServerPlayer player) Net.send(player, Net.IMPACT);
        }
        if (hit || time > 32) {
            setDeltaMovement(Vec3.ZERO);
            setState(FLY);
            ramWait = 80 + random.nextInt(60);
        }
    }

    private void superLaser(LivingEntity t) { // damage lands as the screen goes white
        face(t.position());
        setDeltaMovement(Vec3.ZERO);
        if (time == 62) t.hurt(damageSources().mobAttack(this), 18.0F);
        if (time >= 80) {
            setState(FLY);
            superWait = 600 + random.nextInt(400); // every 30-50 seconds
        }
    }

    private void jumpscares() {
        if (scareWait > 0) {
            scareWait--;
            return;
        }
        if (getState() == SUPER || random.nextInt(1200) != 0) return; // rare
        for (ServerPlayer p : ((ServerLevel) level()).players()) {
            if (!p.isCreative() && !p.isSpectator() && distanceTo(p) < 12) {
                Net.send(p, Net.JUMPSCARE);
                scareWait = 1800; // at least 90 seconds apart
            }
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }
}
