package de.jakob.lotm.story.npc;

import com.google.gson.JsonObject;
import de.jakob.lotm.story.data.StoryJson;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class StoryNpcEntity extends PathfinderMob {

    private static final EntityDataAccessor<String> FORM = SynchedEntityData.defineId(StoryNpcEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> FORM_NBT = SynchedEntityData.defineId(StoryNpcEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> SKIN = SynchedEntityData.defineId(StoryNpcEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> SLIM = SynchedEntityData.defineId(StoryNpcEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> STORY_POSE = SynchedEntityData.defineId(StoryNpcEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> NAME_THROUGH_WALLS = SynchedEntityData.defineId(StoryNpcEntity.class, EntityDataSerializers.BOOLEAN);

    private boolean lookAtPlayers = true;

    private static final double WALK_ATTRIBUTE = 0.3;
    private @Nullable Vec3 walkTarget;
    private String arrivePose = "stand";
    private float arriveYaw = Float.NaN;
    private double walkSpeed = 0.6;
    private boolean gliding;
    private @Nullable Vec3 followOffset;
    private double followSpeed = 0.6;
    private boolean settled;
    private int stuckTicks;
    private double bestDistance = Double.MAX_VALUE;
    private float keepDistance;
    private @Nullable Vec3 home;
    private String homePose = "stand";
    private float homeYaw;
    private boolean retreating;
    private static final double LEASH = 3.5;
    private long bornAt = -1;
    private @Nullable CompoundTag vanish;
    private int vanishTicks;
    private @Nullable Vec3 doorAt;
    private boolean damageAllowed;
    private final java.util.ArrayDeque<Vec3> route = new java.util.ArrayDeque<>();
    private boolean patrolLoop;
    public @Nullable Entity disguise;
    public String disguiseKey = "";

    public StoryNpcEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setInvulnerable(true);
        setNoGravity(true);
        this.noPhysics = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FORM, "player");
        builder.define(FORM_NBT, "");
        builder.define(SKIN, "");
        builder.define(SLIM, false);
        builder.define(STORY_POSE, "stand");
        builder.define(NAME_THROUGH_WALLS, true);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0f, 1.0f) {
            @Override public boolean canUse() { return lookAtPlayers && super.canUse(); }
        });
        goalSelector.addGoal(2, new RandomLookAroundGoal(this) {
            @Override public boolean canUse() { return lookAtPlayers && super.canUse(); }
        });
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                StoryNpcEntity.this.yBodyRot = StoryNpcEntity.this.getYRot();
            }
        };
    }

    public String getForm() { return entityData.get(FORM); }
    public void setForm(String form) { entityData.set(FORM, form == null || form.isBlank() ? "player" : form); }
    public String getFormNbt() { return entityData.get(FORM_NBT); }
    public void setFormNbt(String nbt) { entityData.set(FORM_NBT, nbt == null ? "" : nbt); }
    public String getSkin() { return entityData.get(SKIN); }
    public void setSkin(String skin) { entityData.set(SKIN, skin == null ? "" : skin); }
    public boolean isSlim() { return entityData.get(SLIM); }
    public void setSlim(boolean slim) { entityData.set(SLIM, slim); }
    public String getStoryPose() { return entityData.get(STORY_POSE); }
    public void setStoryPose(String pose) { entityData.set(STORY_POSE, pose == null ? "stand" : pose); }
    public boolean nameThroughWalls() { return entityData.get(NAME_THROUGH_WALLS); }
    public void setNameThroughWalls(boolean through) { entityData.set(NAME_THROUGH_WALLS, through); }
    public boolean isSitting() { return "sit".equals(getStoryPose()); }
    public boolean isPlayerForm() { return "player".equals(getForm()); }
    public void setLookAtPlayers(boolean look) { this.lookAtPlayers = look; }
    public void setKeepDistance(float distance) { this.keepDistance = Math.max(0, distance); }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (FORM.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        if (!isPlayerForm()) {
            EntityType<?> type = EntityType.byString(getForm()).orElse(null);
            if (type != null) return type.getDimensions();
        }
        return super.getDefaultDimensions(pose);
    }

    public void walkTo(Vec3 target, double speed, @Nullable String pose, @Nullable Float yaw) {
        this.followOffset = null;
        this.walkTarget = target;
        this.arrivePose = pose == null ? "stand" : pose;
        this.arriveYaw = yaw == null ? Float.NaN : yaw;
        this.walkSpeed = speed;
        this.gliding = false;
        this.stuckTicks = 0;
        this.bestDistance = Double.MAX_VALUE;
        setStoryPose("stand");
        startWalking();
    }

    public void walkRoute(java.util.List<Vec3> points, double speed, boolean loop) {
        route.clear();
        if (points.isEmpty()) return;
        route.addAll(points.subList(1, points.size()));
        patrolLoop = loop;
        walkTo(points.get(0), speed, "stand", null);
    }

    public boolean isWalking() {
        return walkTarget != null;
    }

    private void startWalking() {
        if (walkTarget == null) return;
        this.noPhysics = false;
        setNoGravity(false);
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(WALK_ATTRIBUTE);
        if (!getNavigation().moveTo(walkTarget.x, walkTarget.y, walkTarget.z, walkSpeed)) startGliding();
    }

    public void follow(@Nullable Vec3 offset, double speed) {
        this.followOffset = offset;
        this.followSpeed = speed;
        this.walkTarget = null;
        this.gliding = false;
        if (offset == null) {
            getNavigation().stop();
            setPos(getX(), groundY(getX(), getY(), getZ()), getZ());
            this.noPhysics = true;
            setNoGravity(true);
            setDeltaMovement(Vec3.ZERO);
        }
    }

    private void followTick() {
        if (tickCount % 4 != 0) return;
        Player near = level().getNearestPlayer(this, 96);
        if (near == null || near.isSpectator()) return;
        Vec3 want = near.position().add(followOffset);
        double dx = want.x - getX(), dz = want.z - getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d > 40) {
            setPos(want.x, groundY(want.x, near.getY(), want.z), want.z);
            return;
        }
        this.noPhysics = false;
        setNoGravity(false);
        var attr = getAttribute(Attributes.MOVEMENT_SPEED);
        if (attr != null) attr.setBaseValue(WALK_ATTRIBUTE);
        if (d < 1.2) {
            getNavigation().stop();
            face(near.getX() + near.getLookAngle().x * 6 - getX(), near.getZ() + near.getLookAngle().z * 6 - getZ());
            return;
        }
        double speed = followSpeed * (d > 6 ? 1.6 : d > 3 ? 1.2 : 0.9);
        if (!getNavigation().moveTo(want.x, groundY(want.x, near.getY(), want.z), want.z, speed)) {
            double step = Math.min(d, 0.35 * speed);
            double nx = getX() + dx / d * step, nz = getZ() + dz / d * step;
            setPos(nx, groundY(nx, getY(), nz), nz);
            face(dx, dz);
        }
    }

    private double groundY(double x, double y, double z) {
        net.minecraft.core.BlockPos.MutableBlockPos pos = net.minecraft.core.BlockPos.containing(x, y + 0.01, z).mutable();
        Level level = level();
        int guard = 0;
        while (guard++ < 12 && !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) pos.move(0, 1, 0);
        int up = pos.getY();
        guard = 0;
        while (guard++ < 32 && level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()
                && level.getFluidState(pos.below()).isEmpty()) {
            pos.move(0, -1, 0);
            if (pos.getY() <= level.getMinBuildHeight()) return y;
        }
        if (guard >= 32) return up;
        net.minecraft.core.BlockPos below = pos.below();
        var shape = level.getBlockState(below).getCollisionShape(level, below);
        return shape.isEmpty() ? pos.getY() : below.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
    }

    private void startGliding() {
        gliding = true;
        getNavigation().stop();
        this.noPhysics = true;
        setNoGravity(true);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (bornAt < 0) bornAt = level().getGameTime();
            if (vanish != null) {
                vanishTick();
                return;
            }
            if (tickCount % 20 == 7) checkOrders();
        }
        if (!level().isClientSide && !settled && tickCount > 1) {
            settled = true;
            if (isPlayerForm() && "stand".equals(getStoryPose()) && walkTarget == null && followOffset == null && !retreating) setPos(getX(), groundY(getX(), getY(), getZ()), getZ());
        }
        if (!level().isClientSide && tickCount % 40 == 13 && walkTarget == null && followOffset == null && !retreating && !gliding) unstrand();
        if (!level().isClientSide && followOffset != null && walkTarget == null) followTick();
        else if (!level().isClientSide && walkTarget != null) walkTick();
        else if (!level().isClientSide && keepDistance > 0 && tickCount % 2 == 0) keepDistanceTick();
    }

    private void unstrand() {
        if (!isPlayerForm() || !"stand".equals(getStoryPose())) return;
        setDeltaMovement(Vec3.ZERO);
        Level level = level();
        net.minecraft.core.BlockPos.MutableBlockPos pos = net.minecraft.core.BlockPos.containing(getX(), getY() - 0.01, getZ()).mutable();
        int air = 0;
        while (air < 400 && pos.getY() > level.getMinBuildHeight() && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getFluidState(pos).isEmpty()) {
            pos.move(0, -1, 0);
            air++;
        }
        if (air < 3 || pos.getY() <= level.getMinBuildHeight()) return;
        var shape = level.getBlockState(pos).getCollisionShape(level, pos);
        double y = shape.isEmpty() ? pos.getY() + 1 : pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
        setPos(getX(), y, getZ());
    }

    private void keepDistanceTick() {
        Player near = null;
        double best = Double.MAX_VALUE;
        for (Player p : level().players()) {
            if (p.isSpectator()) continue;
            double d = Math.sqrt(Mth.square(p.getX() - getX()) + Mth.square(p.getZ() - getZ()));
            if (d < best && Math.abs(p.getY() - getY()) < 3) {
                best = d;
                near = p;
            }
        }
        if (near != null && best < keepDistance) {
            if (!retreating) {
                retreating = true;
                if (home == null) home = position();
                homePose = getStoryPose();
                homeYaw = getYRot();
                noPhysics = true;
                setNoGravity(true);
                setStoryPose("stand");
            }
            double dx = getX() - near.getX(), dz = getZ() - near.getZ();
            double len = Math.max(1e-3, Math.sqrt(dx * dx + dz * dz));
            Vec3 next = position().add(dx / len * 0.22, 0, dz / len * 0.22);
            if (home != null && next.distanceTo(home) <= LEASH && level().noCollision(this, getBoundingBox().move(next.subtract(position())))) {
                setPos(next.x, next.y, next.z);
            }
            face(near.getX() - getX(), near.getZ() - getZ());
            return;
        }
        if (retreating && home != null && (near == null || best > keepDistance + 1.5)) {
            Vec3 to = home.subtract(position());
            double len = to.length();
            if (len < 0.15) {
                setPos(home.x, home.y, home.z);
                retreating = false;
                setStoryPose(homePose);
                face(-Mth.sin(homeYaw * Mth.DEG_TO_RAD), Mth.cos(homeYaw * Mth.DEG_TO_RAD));
                return;
            }
            Vec3 step = to.scale(Math.min(1, 0.12 / len));
            setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
            face(to.x, to.z);
        }
    }

    public boolean isVanishing() {
        return vanish != null;
    }

    public long bornAt() {
        return bornAt;
    }

    public void setBornAt(long time) {
        this.bornAt = time;
    }

    private void checkOrders() {
        var server = level().getServer();
        if (server == null) return;
        var data = de.jakob.lotm.story.engine.StorySavedData.get(server);
        for (String tag : getTags()) {
            CompoundTag order = data.npcOrder(tag);
            if (order != null && order.getLong("IssuedAt") > bornAt) {
                vanish(order);
                return;
            }
        }
    }

    public void vanish(CompoundTag order) {
        if (vanish != null) return;
        vanish = order.copy();
        vanishTicks = 0;
        walkTarget = null;
        followOffset = null;
        keepDistance = 0;
        getNavigation().stop();
    }

    private void vanishTick() {
        CompoundTag order = vanish;
        String when = order.getString("When");
        vanishTicks++;
        if (!StoryNpcVanish.NOW.equals(when)) {
            if (vanishTicks % 10 == 0 && StoryNpcVanish.unobserved(this, when,
                    order.contains("Radius") ? order.getDouble("Radius") : StoryNpcVanish.AWAY_RADIUS)) discard();
            return;
        }
        if ("door".equals(order.getString("Effect"))) {
            doorTick();
            return;
        }
        if (vanishTicks == 1) {
            int linger = StoryNpcVanish.instant(this, order);
            order.putInt("Linger", linger);
        }
        if (vanishTicks > order.getInt("Linger")) discard();
    }

    private void doorTick() {
        if (vanishTicks == 1) {
            setStoryPose("stand");
            lookAtPlayers = false;
            doorAt = StoryNpcVanish.openDoor(this);
            if (doorAt == null) {
                vanish.putString("Effect", "sparkle");
                vanishTicks = 0;
                return;
            }
            face(doorAt.x - getX(), doorAt.z - getZ());
            return;
        }
        if (doorAt == null) return;
        if (vanishTicks < StoryNpcVanish.DOOR_OPEN) {
            face(doorAt.x - getX(), doorAt.z - getZ());
            return;
        }
        Vec3 to = new Vec3(doorAt.x - getX(), 0, doorAt.z - getZ());
        double len = to.length();
        if (len < 0.2 || vanishTicks > StoryNpcVanish.DOOR_OPEN + 60) {
            StoryNpcVanish.throughDoor(this, doorAt);
            discard();
            return;
        }
        Vec3 step = to.scale(Math.min(1, 0.09 / len));
        setPos(getX() + step.x, getY(), getZ() + step.z);
        face(to.x, to.z);
    }

    private static boolean allowedDamage(net.minecraft.world.damagesource.DamageSource source) {
        return source.isCreativePlayer()
                || source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)
                || source.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD);
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (!allowedDamage(source)) return false;
        damageAllowed = true;
        try {
            return super.hurt(source, amount);
        } finally {
            damageAllowed = false;
        }
    }

    @Override
    public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
        return !allowedDamage(source);
    }

    @Override
    public void setHealth(float health) {
        // abilities that set health directly can't kill a story NPC either
        if (health < getHealth() && !damageAllowed && !level().isClientSide) return;
        super.setHealth(health);
    }

    @Override public boolean fireImmune() { return true; }
    @Override public boolean canBeAffected(net.minecraft.world.effect.MobEffectInstance effect) { return false; }
    @Override public void knockback(double strength, double x, double z) {}
    @Override public void push(double x, double y, double z) {}
    @Override public boolean canBeSeenAsEnemy() { return false; }
    @Override public boolean causeFallDamage(float distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) { return false; }
    @Override public boolean canFreeze() { return false; }

    private void face(double dx, double dz) {
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
        setYRot(yaw);
        yRotO = yaw;
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private void walkTick() {
        Vec3 target = walkTarget;
        double dx = target.x - getX(), dz = target.z - getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance < 0.7) {
            arrive();
            return;
        }
        if (distance < bestDistance - 0.05) {
            bestDistance = distance;
            stuckTicks = 0;
        } else if (++stuckTicks > 60 && !gliding) {
            startGliding();
        }
        if (gliding) {
            double step = 0.15 * walkSpeed;
            double groundY = isPlayerForm() ? groundY(getX() + dx / distance * step, getY(), getZ() + dz / distance * step) : target.y;
            double ny = getY() + Mth.clamp(groundY - getY(), -0.25, 0.25);
            setPos(getX() + dx / distance * step, ny, getZ() + dz / distance * step);
            float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
        } else if (getNavigation().isDone()) {
            if (!getNavigation().moveTo(target.x, target.y, target.z, walkSpeed)) startGliding();
        }
    }

    private void arrive() {
        Vec3 target = walkTarget;
        walkTarget = null;
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(0);
        this.noPhysics = true;
        setNoGravity(true);
        setPos(target.x, isPlayerForm() ? groundY(target.x, target.y, target.z) : target.y, target.z);
        if (!Float.isNaN(arriveYaw)) {
            setYRot(arriveYaw);
            yRotO = arriveYaw;
            setYBodyRot(arriveYaw);
            setYHeadRot(arriveYaw);
        }
        setStoryPose(arrivePose);
        home = position();
        if (!route.isEmpty()) {
            if (patrolLoop) route.addLast(target);
            Vec3 next = route.pollFirst();
            walkTo(next, walkSpeed, arrivePose, null);
        }
    }

    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity entity) {}
    @Override public boolean isPushedByFluid() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean canBeLeashed() { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Form", getForm());
        tag.putString("FormNbt", getFormNbt());
        tag.putString("Skin", getSkin());
        tag.putBoolean("Slim", isSlim());
        tag.putString("Pose", getStoryPose());
        tag.putBoolean("LookAtPlayers", lookAtPlayers);
        if (!nameThroughWalls()) tag.putBoolean("NameThroughWalls", false);
        if (keepDistance > 0) tag.putFloat("KeepDistance", keepDistance);
        tag.putLong("BornAt", bornAt);
        if (vanish != null) tag.put("Vanish", vanish);
        if (home != null && !retreating) {
            tag.putDouble("HomeX", home.x);
            tag.putDouble("HomeY", home.y);
            tag.putDouble("HomeZ", home.z);
        }
        if (!route.isEmpty()) {
            net.minecraft.nbt.ListTag r = new net.minecraft.nbt.ListTag();
            for (Vec3 v : route) {
                CompoundTag c = new CompoundTag();
                c.putDouble("X", v.x); c.putDouble("Y", v.y); c.putDouble("Z", v.z);
                r.add(c);
            }
            tag.put("Route", r);
            tag.putBoolean("Loop", patrolLoop);
        }
        if (walkTarget != null) {
            CompoundTag walk = new CompoundTag();
            walk.putDouble("X", walkTarget.x);
            walk.putDouble("Y", walkTarget.y);
            walk.putDouble("Z", walkTarget.z);
            walk.putString("Pose", arrivePose);
            walk.putFloat("Yaw", arriveYaw);
            walk.putDouble("Speed", walkSpeed);
            tag.put("WalkTo", walk);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Form")) setForm(tag.getString("Form"));
        if (tag.contains("FormNbt")) setFormNbt(tag.getString("FormNbt"));
        if (tag.contains("Skin")) setSkin(tag.getString("Skin"));
        if (tag.contains("Slim")) setSlim(tag.getBoolean("Slim"));
        if (tag.contains("Pose")) setStoryPose(tag.getString("Pose"));
        if (tag.contains("LookAtPlayers")) lookAtPlayers = tag.getBoolean("LookAtPlayers");
        if (tag.contains("NameThroughWalls")) setNameThroughWalls(tag.getBoolean("NameThroughWalls"));
        keepDistance = tag.getFloat("KeepDistance");
        // No BornAt = an NPC from before vanish orders existed: old enough for any order.
        bornAt = tag.contains("BornAt") ? tag.getLong("BornAt") : 0;
        if (tag.contains("Vanish")) {
            CompoundTag v = tag.getCompound("Vanish");
            // a door exit cut short by a reload just finishes quietly
            if (StoryNpcVanish.NOW.equals(v.getString("When"))) v.putString("Effect", "none");
            vanish = v;
        }
        if (tag.contains("HomeX")) home = new Vec3(tag.getDouble("HomeX"), tag.getDouble("HomeY"), tag.getDouble("HomeZ"));
        // Story NPCs always stay put, whatever the nbt says - unless they were walking somewhere.
        setNoGravity(true);
        this.noPhysics = true;
        setPersistenceRequired();
        route.clear();
        for (net.minecraft.nbt.Tag t : tag.getList("Route", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            route.add(new Vec3(c.getDouble("X"), c.getDouble("Y"), c.getDouble("Z")));
        }
        patrolLoop = tag.getBoolean("Loop");
        if (tag.contains("WalkTo")) {
            CompoundTag walk = tag.getCompound("WalkTo");
            float yaw = walk.getFloat("Yaw");
            walkTo(new Vec3(walk.getDouble("X"), walk.getDouble("Y"), walk.getDouble("Z")), walk.getDouble("Speed"),
                    walk.getString("Pose"), Float.isNaN(yaw) ? null : yaw);
        }
    }

    public static String npcNbt(JsonObject npc, String baseSnbt) {
        CompoundTag tag;
        try {
            tag = TagParser.parseTag(baseSnbt == null || baseSnbt.isBlank() ? "{}" : baseSnbt);
        } catch (Exception e) {
            tag = new CompoundTag();
        }
        tag.putString("Form", StoryJson.getString(npc, "form", "player"));
        if (npc.has("form_nbt")) tag.putString("FormNbt", StoryJson.getString(npc, "form_nbt", ""));
        if (npc.has("skin")) tag.putString("Skin", StoryJson.getString(npc, "skin", ""));
        if (npc.has("slim")) tag.putBoolean("Slim", StoryJson.getBool(npc, "slim", false));
        if (npc.has("pose")) tag.putString("Pose", StoryJson.getString(npc, "pose", "stand"));
        if (npc.has("look_at_players")) tag.putBoolean("LookAtPlayers", StoryJson.getBool(npc, "look_at_players", true));
        if (npc.has("keep_distance")) tag.putFloat("KeepDistance", StoryJson.getFloat(npc, "keep_distance", 0));
        if (npc.has("name_through_walls")) tag.putBoolean("NameThroughWalls", StoryJson.getBool(npc, "name_through_walls", true));
        return tag.toString();
    }
}
