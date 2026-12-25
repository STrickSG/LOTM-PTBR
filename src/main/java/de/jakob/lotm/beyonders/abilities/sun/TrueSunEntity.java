package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.util.BeyonderData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class TrueSunEntity extends Entity {

    public static final int CREATED = 0, TRUE = 1, VISUAL = 2, DOMAIN = 3;
    public static final int DOMAIN_RISE = 30, DOMAIN_SET = 30;
    public static final int FORM_TICKS = 100;
    private static final int CREATED_LIFETIME = 20 * 60 * 60;

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(TrueSunEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(TrueSunEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(TrueSunEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(TrueSunEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> PROGRESS = SynchedEntityData.defineId(TrueSunEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(TrueSunEntity.class, EntityDataSerializers.INT);

    public static final int CHARGING = 0, IMPLODING = 1, EXPLODING = 2;
    public static final int IMPLODE_TICKS = 50, EXPLODE_TICKS = 120;
    public static final float BLAST_RADIUS = 420;
    private int stageAge;

    private UUID owner;
    private int ownerSeq = 0;

    public TrueSunEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    public static TrueSunEntity create(EntityType<?> type, Level level, LivingEntity owner, int kind) {
        TrueSunEntity sun = new TrueSunEntity(type, level);
        sun.owner = owner.getUUID();
        sun.ownerSeq = BeyonderData.getSequence(owner);
        sun.entityData.set(KIND, kind);
        return sun;
    }

    public int kind() { return entityData.get(KIND); }
    public int life() { return entityData.get(LIFE); }
    public void setLife(int ticks) { entityData.set(LIFE, ticks); }
    public int age() { return entityData.get(AGE); }
    public UUID owner() { return owner; }
    public float scale() { return entityData.get(SCALE); }
    public void setScale(float scale) {
        entityData.set(SCALE, scale);
        lastDriven = tickCount;
    }

    private int lastDriven;
    public int stage() { return entityData.get(STAGE); }
    public float progress() { return entityData.get(PROGRESS); }
    public void setProgress(float progress) { entityData.set(PROGRESS, progress); }

    public void setStage(int stage) {
        entityData.set(STAGE, stage);
        entityData.set(PROGRESS, 0f);
        stageAge = 0;
    }

    public SolarRadiance.Tier tier() {
        return kind() == TRUE ? SolarRadiance.Tier.SUN : SolarRadiance.Tier.ENVOY;
    }

    public float formation(float partialTick) {
        return kind() == TRUE ? Math.min(1f, (age() + partialTick) / FORM_TICKS) : 1f;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, CREATED);
        builder.define(AGE, 0);
        builder.define(SCALE, 1f);
        builder.define(STAGE, CHARGING);
        builder.define(PROGRESS, 0f);
        builder.define(LIFE, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        int age = age() + 1;
        entityData.set(AGE, age);
        if (kind() == DOMAIN) {
            tickDomain(level, age);
            return;
        }
        if (kind() == VISUAL) {
            if (stage() == CHARGING && tickCount - lastDriven > 100) {
                discard();
                return;
            }
            keepLoaded(level);
            if (stage() != CHARGING) {
                stageAge++;
                int length = stage() == IMPLODING ? IMPLODE_TICKS : EXPLODE_TICKS;
                setProgress(Math.min(1f, stageAge / (float) length));
                if (stage() == EXPLODING) blast(level);
                if (stage() == EXPLODING && stageAge >= EXPLODE_TICKS) {
                    killAll(level, null);
                    discard();
                }
            }
            return;
        }
        if (kind() == CREATED && age >= CREATED_LIFETIME) {
            discard();
            return;
        }
        if (age < FORM_TICKS && kind() == TRUE) return;
        if (age % SolarRadiance.PULSE_TICKS == 0) {
            LivingEntity caster = owner == null ? null : level.getEntity(owner) instanceof LivingEntity l ? l : null;
            SolarRadiance.pulse(level, caster, position(), tier(), ownerSeq, 1f, true);
        }
        if (kind() == TRUE && age % 100 == 0 && !level.isDay()) {
            level.setDayTime(level.getDayTime() - level.getDayTime() % 24000 + 24000 + 1000);
        }
    }

    /**
     * The domain sun carries the domain's ambient light effect (ground ring, rising motes, sunbeams). It is anchored to
     * this entity, so blocks changing under the domain (its light blocks, players building) never cut it short, and it
     * is re-sent every two seconds: players that already show it skip the duplicate, players that came into range or
     * lost it pick it up again.
     */
    private void tickDomain(ServerLevel level, int age) {
        int life = life();
        if (age >= life) {
            discard();
            return;
        }
        if (age == 1) {
            de.jakob.lotm.util.helper.FxHandler.playAtFeet(level, "unshadowed_domain_rise", this, 1.0);
        }
        if (age % 40 == 2 && age < life - DOMAIN_SET) {
            de.jakob.lotm.util.helper.FxHandler.keepAtFeet(level, "unshadowed_domain_loop", this, 1.0);
        }
        if (age == life - DOMAIN_SET) {
            // block-anchored on purpose: it has to outlive this entity; the ability keeps the anchor block untouched
            de.jakob.lotm.util.helper.FxHandler.play(level, "unshadowed_domain_end", position(), 1.0);
            level.playSound(null, getX(), getY(), getZ(), net.minecraft.sounds.SoundEvents.BEACON_DEACTIVATE,
                    net.minecraft.sounds.SoundSource.PLAYERS, 2.5f, 0.7f);
        }
    }

    private long forcedChunk = Long.MIN_VALUE;

    /**
     * A supernova must run its course even when nobody is near it any more (the Sun dies at its heart and respawns
     * elsewhere), so it keeps its own chunk force-loaded and releases it when it is removed.
     */
    private void keepLoaded(ServerLevel level) {
        long chunk = net.minecraft.world.level.ChunkPos.asLong(blockPosition());
        if (chunk == forcedChunk) return;
        releaseChunk(level);
        level.setChunkForced(chunkPosition().x, chunkPosition().z, true);
        forcedChunk = chunk;
    }

    private void releaseChunk(ServerLevel level) {
        if (forcedChunk == Long.MIN_VALUE) return;
        level.setChunkForced(net.minecraft.world.level.ChunkPos.getX(forcedChunk), net.minecraft.world.level.ChunkPos.getZ(forcedChunk), false);
        forcedChunk = Long.MIN_VALUE;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel level) releaseChunk(level);
        super.remove(reason);
    }

    private static final int MAX_KILLS_PER_TICK = 48;
    private List<LivingEntity> doomed;
    private int doomedAt;

    private void blast(ServerLevel level) {
        Vec3 centre = position();
        if (doomed == null) {
            doomed = new ArrayList<>();
            for (Entity e : level.getAllEntities()) {
                if (e instanceof LivingEntity l && l.isAlive()) doomed.add(l);
            }
            doomed.sort(Comparator.comparingDouble(l -> l.distanceToSqr(centre)));
        }
        double front = BLAST_RADIUS * (1 - Math.pow(1 - progress(), 3));
        double frontSq = front * front;
        int remaining = doomed.size() - doomedAt;
        int pace = (remaining + Math.max(1, EXPLODE_TICKS - stageAge) - 1) / Math.max(1, EXPLODE_TICKS - stageAge);
        int killed = 0;
        while (doomedAt < doomed.size() && killed < MAX_KILLS_PER_TICK) {
            LivingEntity l = doomed.get(doomedAt);
            if (l.isAlive() && l.level() == level) {
                if (killed >= pace && l.distanceToSqr(centre) > frontSq) break;
                kill(level, l);
                killed++;
            }
            doomedAt++;
        }
    }

    private static boolean survives(LivingEntity l) {
        if (!BeyonderData.isBeyonder(l) || BeyonderData.getSequence(l) != 0) return false;
        String pathway = BeyonderData.getPathway(l);
        return "moon".equals(pathway) || "mother".equals(pathway) || "twilight_giant".equals(pathway) || "tyrant".equals(pathway);
    }

    private static void kill(ServerLevel level, LivingEntity l) {
        if (survives(l)) return;
        if (BeyonderData.isBeyonder(l) && "darkness".equals(BeyonderData.getPathway(l))) FinalDeath.mark(l, 20);
        l.invulnerableTime = 0;
        l.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
    }

    public static void killAll(ServerLevel level, java.util.function.Predicate<LivingEntity> filter) {
        List<LivingEntity> doomed = new ArrayList<>();
        for (Entity e : level.getAllEntities()) {
            if (e instanceof LivingEntity l && l.isAlive() && (filter == null || filter.test(l))) doomed.add(l);
        }
        for (LivingEntity l : doomed) kill(level, l);
    }

    public static List<TrueSunEntity> of(ServerLevel level, UUID owner, boolean onlyTrue) {
        List<TrueSunEntity> out = new ArrayList<>();
        level.getEntities(EntityTypeTest.forClass(TrueSunEntity.class),
                s -> owner.equals(s.owner) && (!onlyTrue || s.kind() == TRUE), out);
        return out;
    }

    public static boolean nearTrueSun(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return false;
        for (TrueSunEntity sun : level.getEntitiesOfClass(TrueSunEntity.class, entity.getBoundingBox().inflate(SolarRadiance.Tier.SUN.radius))) {
            if (sun.kind() == DOMAIN) continue;
            if (sun.position().distanceTo(entity.position()) <= sun.tier().radius) return true;
        }
        for (Player p : level.players()) {
            if (SunCombat.has(p, SunCombat.State.SUN_EMBODIMENT) && p.distanceTo(entity) <= SolarRadiance.Tier.EMBODIMENT.radius) return true;
        }
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("owner")) owner = tag.getUUID("owner");
        ownerSeq = tag.getInt("ownerSeq");
        entityData.set(KIND, tag.getInt("kind"));
        entityData.set(AGE, tag.getInt("age"));
        entityData.set(LIFE, tag.getInt("life"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (owner != null) tag.putUUID("owner", owner);
        tag.putInt("ownerSeq", ownerSeq);
        tag.putInt("kind", kind());
        tag.putInt("age", age());
        tag.putInt("life", life());
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(kind() == VISUAL && stage() == EXPLODING ? BLAST_RADIUS : 120);
    }
}
