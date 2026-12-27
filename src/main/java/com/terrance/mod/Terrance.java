package com.terrance.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.level.GameRules;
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
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Terrance extends Monster {
    public static final int NONE = 0, LASER = 1, HOLE = 2, SLAM = 3, BELLY = 4,
            METEORS = 5, STORM = 6, BLINK = 7, GRAVITY = 8, GODDESS = 9;
    private static final int[] DURATION = {0, 60, 25, 55, 80, 90, 70, 20, 60, 260};

    // synced to the client so it can draw the effects
    private static final EntityDataAccessor<Integer> ATTACK =
            SynchedEntityData.defineId(Terrance.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BEAM_TARGET =
            SynchedEntityData.defineId(Terrance.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> AIM =
            SynchedEntityData.defineId(Terrance.class, EntityDataSerializers.BLOCK_POS);

    private int attackStart;
    private boolean usedGoddess; // only once per Terrance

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
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.ATTACK_DAMAGE, 15.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    /** Fish, squid, dolphins, guardians (elders too), axolotls and turtles are left alone. */
    public static boolean canHurt(Entity e) {
        if (!(e instanceof LivingEntity) || !e.isAlive()) return false;
        if (e instanceof Terrance || e instanceof ArmorStand) return false;
        if (e instanceof WaterAnimal || e instanceof Guardian || e instanceof Axolotl || e instanceof Turtle) return false;
        return !(e instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return canHurt(target) && super.canAttack(target);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new AbilityGoal());
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
                Terrance::canHurt));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ATTACK, NONE);
        this.entityData.define(BEAM_TARGET, -1);
        this.entityData.define(AIM, BlockPos.ZERO);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ATTACK.equals(key)) attackStart = tickCount;
    }

    public int getAttack() { return entityData.get(ATTACK); }
    public float attackTime(float partialTick) { return tickCount - attackStart + partialTick; }
    public boolean isEnraged() { return getHealth() < getMaxHealth() / 2; }

    public LivingEntity getBeamTarget() {
        Entity e = level().getEntity(entityData.get(BEAM_TARGET));
        return e instanceof LivingEntity living ? living : null;
    }

    public Vec3 aim() {
        BlockPos p = entityData.get(AIM);
        return new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
    }

    /** Where meteor / lightning number i lands. Same maths on server and client. */
    public Vec3 strikePos(int i) {
        double angle = i * 2.399;
        double r = i == 0 ? 0 : 2 + (i % 4) * 1.5;
        return aim().add(Math.cos(angle) * r, 0, Math.sin(angle) * r);
    }

    public Vec3 eyePos(Vec3 base, float headYaw, boolean first) {
        double yaw = Math.toRadians(headYaw);
        Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        return base.add(forward.scale(0.8D)).add(right.scale(first ? 0.31D : -0.56D)).add(0, 4.56D, 0);
    }

    public Vec3 bellyPos(Vec3 base, float yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        return base.add(-Math.sin(yaw) * 1.0, 2.1, Math.cos(yaw) * 1.0);
    }

    /** End of the belly beam: up to 32 blocks, stopped by walls. */
    public Vec3 bellyEnd(Vec3 from) {
        Vec3 to = from.add(aim().add(0, 1, 0).subtract(from).normalize().scale(32));
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                .getLocation();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // untouchable during the cutscene (/kill still works)
        if (getAttack() == GODDESS && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("UsedGoddess", usedGoddess);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        usedGoddess = tag.getBoolean("UsedGoddess");
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 4.5F;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (isEnraged() && level() instanceof ServerLevel server && tickCount % 3 == 0) {
            server.sendParticles(dust(1.0F, 0.1F, 0.3F), getX(), getY() + 2.5, getZ(), 6, 1.0, 1.8, 1.0, 0);
            server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.2, getZ(), 2, 0.8, 0.1, 0.8, 0.02);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossBar.setProgress(getHealth() / getMaxHealth());
        if (isEnraged()) {
            bossBar.setColor(BossEvent.BossBarColor.RED);
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.34D);
        } else {
            bossBar.setColor(BossEvent.BossBarColor.PURPLE);
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.3D);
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

    private static DustParticleOptions dust(float r, float g, float b) {
        return new DustParticleOptions(new Vector3f(r, g, b), 2.0F);
    }

    private void burst(ParticleOptions type, Vec3 p, int count, double spread, double speed) {
        ((ServerLevel) level()).sendParticles(type, p.x, p.y, p.z, count, spread, spread, spread, speed);
    }

    private List<LivingEntity> victims(Vec3 centre, double range) {
        return level().getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(centre, centre).inflate(range),
                e -> canHurt(e) && e.position().distanceTo(centre) <= range);
    }

    private void hit(LivingEntity e, float damage) {
        e.hurt(damageSources().mobAttack(this), damage);
    }

    private static void fling(Entity e, Vec3 motion) {
        e.setDeltaMovement(motion);
        e.hurtMarked = true;
    }

    private class AbilityGoal extends Goal {
        private int nextUse = 60;
        private int time;
        private int last;
        private int chosen;
        private final Set<Entity> alreadyHit = new HashSet<>();

        AbilityGoal() {
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            if (t == null || !t.isAlive() || tickCount < nextUse) return false;
            double dist = distanceTo(t);
            boolean sees = hasLineOfSight(t);
            List<Integer> options = new ArrayList<>();
            options.add(METEORS);
            options.add(BLINK);
            if (dist < 30) options.add(STORM);
            if (dist < 14) { options.add(SLAM); options.add(GRAVITY); }
            if (sees && dist < 32) { options.add(LASER); options.add(HOLE); options.add(BELLY); }
            options.remove(Integer.valueOf(last));
            chosen = options.get(random.nextInt(options.size()));
            // the finisher: once, when a player gets him down to 35% health
            if (!usedGoddess && t instanceof Player && getHealth() <= getMaxHealth() * 0.35F) chosen = GODDESS;
            return true;
        }

        @Override
        public boolean canContinueToUse() { return time < DURATION[chosen]; }

        @Override
        public boolean isInterruptable() { return false; }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() {
            time = 0;
            alreadyHit.clear();
            getNavigation().stop();
            LivingEntity t = getTarget();
            if (t != null) entityData.set(AIM, t.blockPosition());
            entityData.set(ATTACK, chosen);
            if (chosen == GODDESS) {
                usedGoddess = true;
                for (ServerPlayer p : ((ServerLevel) level()).players()) {
                    if (p.distanceTo(Terrance.this) <= 900) Net.playCutscene(p);
                }
            }
            switch (chosen) {
                case LASER -> playSound(SoundEvents.BEACON_ACTIVATE, 3.0F, 1.6F);
                case BELLY -> playSound(SoundEvents.WARDEN_SONIC_CHARGE, 4.0F, 0.6F);
                case METEORS -> playSound(SoundEvents.ENDER_DRAGON_GROWL, 3.0F, 1.2F);
                case STORM, GRAVITY -> playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 3.0F, 0.6F);
                default -> {}
            }
        }

        @Override
        public void stop() {
            last = chosen;
            entityData.set(ATTACK, NONE);
            entityData.set(BEAM_TARGET, -1);
            nextUse = tickCount + (isEnraged() ? 15 + random.nextInt(20) : 40 + random.nextInt(40));
        }

        @Override
        public void tick() {
            time++;
            LivingEntity t = getTarget();
            if (t != null && chosen != BELLY) getLookControl().setLookAt(t, 30.0F, 30.0F);
            switch (chosen) {
                case LASER -> laser(t);
                case HOLE -> hole(t);
                case SLAM -> slam();
                case BELLY -> belly(t);
                case METEORS -> meteors();
                case STORM -> storm();
                case BLINK -> blink(t);
                case GRAVITY -> gravity();
                case GODDESS -> goddess();
                default -> {}
            }
        }

        private void goddess() { // the hit lands when the cutscene does
            getNavigation().stop();
            if (time != 200) return;
            ServerLevel server = (ServerLevel) level();
            Vec3 centre = aim();
            List<LivingEntity> doomed = new ArrayList<>();
            for (Entity e : server.getAllEntities()) {
                double dx = e.getX() - centre.x, dz = e.getZ() - centre.z;
                if (dx * dx + dz * dz <= 900 * 900 && canHurt(e)) doomed.add((LivingEntity) e);
            }
            for (LivingEntity e : doomed) hit(e, 1000.0F);
            // "/gamerule mobGriefing false" keeps the terrain safe
            if (server.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
                Nuke.start(server, BlockPos.containing(centre));
            }
        }

        private void laser(LivingEntity t) {
            if (t == null) return;
            getNavigation().moveTo(t, 0.6D); // keeps walking while he lasers
            if (time < 20) {
                for (boolean first : new boolean[]{true, false}) {
                    burst(dust(1.0F, 0.95F, 0.2F), eyePos(position(), yHeadRot, first), 4, 0.2, 0);
                }
                return;
            }
            if (!hasLineOfSight(t) || !canHurt(t)) {
                entityData.set(BEAM_TARGET, -1);
                return;
            }
            if (time == 20) playSound(SoundEvents.WARDEN_SONIC_BOOM, 2.0F, 1.8F);
            entityData.set(BEAM_TARGET, t.getId());
            Vec3 p = new Vec3(t.getX(), t.getY(0.5), t.getZ());
            burst(dust(1.0F, 0.95F, 0.2F), p, 8, 0.3, 0);
            burst(ParticleTypes.ELECTRIC_SPARK, p, 5, 0.3, 0.2);
            if (time % 10 == 0) {
                hit(t, 5.0F);
                t.setSecondsOnFire(2);
            }
        }

        private void hole(LivingEntity t) {
            Vec3 from = eyePos(position(), yHeadRot, true).add(getLookAngle().scale(1.5));
            burst(ParticleTypes.REVERSE_PORTAL, from, 10, 0.4, 0.05);
            if (time != 20 || t == null) return;
            Vec3 dir = t.position().add(0, 1, 0).subtract(from);
            BlackHole hole = new BlackHole(TerranceMod.BLACK_HOLE.get(), level());
            hole.setPos(from.x, from.y, from.z);
            hole.launch(Terrance.this, dir.scale(Math.min(1.0 / 40, 0.6 / Math.max(dir.length(), 0.01))));
            level().addFreshEntity(hole);
            playSound(SoundEvents.WITHER_SHOOT, 3.0F, 0.5F);
        }

        private void slam() { // jump, then a shockwave you can hop over
            if (time == 10) setDeltaMovement(0, 0.9, 0);
            if (time == 32) {
                playSound(SoundEvents.GENERIC_EXPLODE, 4.0F, 0.5F);
                burst(ParticleTypes.EXPLOSION_EMITTER, position(), 1, 0, 0);
                burst(ParticleTypes.CAMPFIRE_COSY_SMOKE, position().add(0, 0.3, 0), 60, 2.0, 0.08);
            }
            if (time < 32) return;
            double radius = (time - 32) * 0.7;
            for (LivingEntity e : victims(position(), 15)) {
                double dx = e.getX() - getX(), dz = e.getZ() - getZ();
                double flat = Math.sqrt(dx * dx + dz * dz);
                if (e.onGround() && flat <= radius + 0.5 && flat >= radius - 1.5 && alreadyHit.add(e)) {
                    hit(e, 12.0F);
                    fling(e, new Vec3(dx / (flat + 0.1), 0.9, dz / (flat + 0.1)));
                }
            }
        }

        private void belly(LivingEntity t) { // huge beam from his smile; the aim locks before it fires
            if (t != null && time < 25) entityData.set(AIM, t.blockPosition());
            float yaw = (float) (Math.toDegrees(Math.atan2(aim().z - getZ(), aim().x - getX())) - 90.0);
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = yaw;
            Vec3 from = bellyPos(position(), yaw);
            if (time < 40) {
                burst(ParticleTypes.END_ROD, from, 3, 0.7, 0.01);
                return;
            }
            if (time > 75) return;
            if (time == 40) playSound(SoundEvents.WARDEN_SONIC_BOOM, 5.0F, 0.6F);
            Vec3 end = bellyEnd(from);
            Vec3 line = end.subtract(from);
            burst(ParticleTypes.EXPLOSION, end, 2, 0.8, 0);
            if (time % 5 != 0) return;
            for (LivingEntity e : victims(position(), 36)) {
                Vec3 c = e.position().add(0, e.getBbHeight() / 2, 0);
                double f = Math.max(0, Math.min(1, c.subtract(from).dot(line) / line.lengthSqr()));
                if (c.distanceTo(from.add(line.scale(f))) < 1.3 + e.getBbWidth() / 2) hit(e, 7.0F);
            }
        }

        private void meteors() { // eight impacts, each marked on the ground first
            for (int i = 0; i < 8; i++) {
                if (time != 30 + i * 7) continue;
                Vec3 p = strikePos(i);
                burst(ParticleTypes.EXPLOSION_EMITTER, p, 1, 0, 0);
                burst(ParticleTypes.REVERSE_PORTAL, p, 60, 0.5, 0.6);
                burst(dust(0.75F, 0.2F, 1.0F), p.add(0, 1, 0), 30, 1.5, 0);
                level().playSound(null, p.x, p.y, p.z, SoundEvents.GENERIC_EXPLODE, getSoundSource(), 3.0F, 0.8F);
                for (LivingEntity e : victims(p, 3.0)) hit(e, 14.0F);
            }
        }

        private void storm() {
            for (int i = 0; i < 6; i++) {
                Vec3 p = strikePos(i);
                if (time < 30 + i * 6 && time % 3 == 0) burst(ParticleTypes.ELECTRIC_SPARK, p.add(0, 0.3, 0), 8, 0.5, 0.1);
                if (time != 30 + i * 6) continue;
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level());
                if (bolt != null) {
                    bolt.moveTo(p.x, p.y, p.z);
                    bolt.setVisualOnly(true); // we do the damage so fish stay safe
                    level().addFreshEntity(bolt);
                }
                burst(ParticleTypes.FIREWORK, p.add(0, 0.5, 0), 40, 0.2, 0.3);
                for (LivingEntity e : victims(p, 2.5)) hit(e, 10.0F);
            }
        }

        private void blink(LivingEntity t) {
            burst(ParticleTypes.REVERSE_PORTAL, position().add(0, 2.5, 0), 30, 1.0, 0.1);
            if (time != 10 || t == null) return;
            burst(ParticleTypes.FLASH, position().add(0, 2.5, 0), 1, 0, 0);
            Vec3 behind = t.position().subtract(t.getLookAngle().multiply(1, 0, 1).normalize().scale(4));
            if (randomTeleport(behind.x, behind.y, behind.z, false)) {
                playSound(SoundEvents.ENDERMAN_TELEPORT, 4.0F, 0.5F);
                burst(ParticleTypes.FLASH, position().add(0, 2.5, 0), 1, 0, 0);
                burst(ParticleTypes.END_ROD, position().add(0, 2.5, 0), 80, 0.6, 0.3);
            }
        }

        private void gravity() { // lifts everyone up, then smashes them down
            for (LivingEntity e : victims(position(), 16)) {
                if (time < 40) {
                    if (time < 30) fling(e, new Vec3(0, 0.3, 0));
                    else fling(e, Vec3.ZERO);
                    double a = time * 0.5;
                    burst(dust(0.75F, 0.2F, 1.0F), e.position().add(Math.cos(a), 0.5, Math.sin(a)), 2, 0.05, 0);
                    burst(dust(1.0F, 0.95F, 0.2F), e.position().add(-Math.cos(a), 1.2, -Math.sin(a)), 2, 0.05, 0);
                } else if (time == 40) {
                    fling(e, new Vec3(0, -2.0, 0));
                    hit(e, 8.0F);
                    burst(ParticleTypes.EXPLOSION, e.position(), 3, 0.5, 0);
                }
            }
        }
    }
}
