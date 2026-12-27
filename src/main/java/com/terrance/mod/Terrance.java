package com.terrance.mod;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class Terrance extends Monster {
    // Which entity the lasers are locked on (-1 = none). Synced so the client can draw the beams.
    private static final EntityDataAccessor<Integer> BEAM_TARGET =
            SynchedEntityData.defineId(Terrance.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.literal("Terrance"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);

    public Terrance(EntityType<? extends Terrance> type, Level level) {
        super(type, level);
        this.setMaxUpStep(1.5F);
        this.xpReward = 100;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 400.0D)        // 4 iron golems
                .add(Attributes.MOVEMENT_SPEED, 0.3D)      // raise or lower to tune his speed
                .add(Attributes.ATTACK_DAMAGE, 15.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LaserGoal());
        this.goalSelector.addGoal(1, new BlackHoleGoal());
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, LivingEntity.class, 16.0F));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // Attacks basically anything he sees
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
                e -> !(e instanceof Terrance) && !(e instanceof ArmorStand)));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(BEAM_TARGET, -1);
    }

    public LivingEntity getBeamTarget() {
        Entity e = this.level().getEntity(this.entityData.get(BEAM_TARGET));
        return e instanceof LivingEntity living ? living : null;
    }

    /** World position of one of his eyes, matching the face texture. */
    public Vec3 eyePos(Vec3 base, float headYaw, boolean first) {
        double yaw = Math.toRadians(headYaw);
        Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        double side = first ? 0.32D : -0.53D;
        return base.add(forward.scale(0.68D)).add(right.scale(side)).add(0, 4.5D, 0);
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 4.5F;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossBar.setProgress(this.getHealth() / this.getMaxHealth());
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossBar.removePlayer(player);
    }

    private class LaserGoal extends Goal {
        private int cooldown = 40;
        private int time;

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            if (t == null || !t.isAlive()) return false;
            if (cooldown > 0) { cooldown--; return false; }
            return distanceToSqr(t) < 32 * 32 && hasLineOfSight(t);
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity t = getTarget();
            return t != null && t.isAlive() && time < 60 && distanceToSqr(t) < 40 * 40;
        }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() {
            time = 0;
            playSound(SoundEvents.BEACON_ACTIVATE, 3.0F, 1.6F);
        }

        @Override
        public void stop() {
            entityData.set(BEAM_TARGET, -1);
            cooldown = 30 + random.nextInt(40);
        }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            time++;
            getLookControl().setLookAt(t, 30.0F, 30.0F);
            ServerLevel level = (ServerLevel) level();
            DustParticleOptions yellow = new DustParticleOptions(new Vector3f(1.0F, 0.95F, 0.2F), 1.5F);

            if (time < 20) { // charging up
                for (boolean first : new boolean[]{true, false}) {
                    Vec3 eye = eyePos(position(), yHeadRot, first);
                    level.sendParticles(yellow, eye.x, eye.y, eye.z, 4, 0.25, 0.25, 0.25, 0);
                }
                return;
            }

            if (!hasLineOfSight(t)) { // hiding behind a wall blocks it
                entityData.set(BEAM_TARGET, -1);
                return;
            }
            if (time == 20) playSound(SoundEvents.WARDEN_SONIC_BOOM, 2.0F, 1.8F);
            entityData.set(BEAM_TARGET, t.getId());

            double x = t.getX(), y = t.getY(0.5), z = t.getZ();
            level.sendParticles(yellow, x, y, z, 8, 0.3, 0.4, 0.3, 0);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, x, y, z, 5, 0.3, 0.4, 0.3, 0.2);
            if (time % 10 == 0) {
                t.hurt(damageSources().mobAttack(Terrance.this), 5.0F);
                t.setSecondsOnFire(2);
            }
        }
    }

    private class BlackHoleGoal extends Goal {
        private int cooldown = 160;

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            if (t == null || !t.isAlive()) return false;
            if (cooldown > 0) { cooldown--; return false; }
            return hasLineOfSight(t);
        }

        @Override
        public boolean canContinueToUse() { return false; }

        @Override
        public void start() {
            LivingEntity t = getTarget();
            if (t == null) return;
            Vec3 from = eyePos(position(), yHeadRot, true).add(getLookAngle().scale(1.5));
            Vec3 dir = t.position().add(0, 1, 0).subtract(from);
            BlackHole hole = new BlackHole(TerranceMod.BLACK_HOLE.get(), level());
            hole.setPos(from.x, from.y, from.z);
            // travels for 40 ticks, so this lands it on the target (max 0.6 blocks per tick)
            hole.launch(Terrance.this, dir.scale(Math.min(1.0 / 40, 0.6 / Math.max(dir.length(), 0.01))));
            level().addFreshEntity(hole);
            playSound(SoundEvents.WITHER_SHOOT, 3.0F, 0.5F);
            cooldown = 200 + random.nextInt(200); // every 10-20 seconds
        }
    }
}
