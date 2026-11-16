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

    private boolean lookAtPlayers = true;

    private static final double WALK_ATTRIBUTE = 0.3;
    private @Nullable Vec3 walkTarget;
    private String arrivePose = "stand";
    private float arriveYaw = Float.NaN;
    private double walkSpeed = 0.6;
    private boolean gliding;
    private int stuckTicks;
    private double bestDistance = Double.MAX_VALUE;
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
    public boolean isSitting() { return "sit".equals(getStoryPose()); }
    public boolean isPlayerForm() { return "player".equals(getForm()); }
    public void setLookAtPlayers(boolean look) { this.lookAtPlayers = look; }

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

    private void startGliding() {
        gliding = true;
        getNavigation().stop();
        this.noPhysics = true;
        setNoGravity(true);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && walkTarget != null) walkTick();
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
            double ny = getY() + Mth.clamp(target.y - getY(), -0.1, 0.1);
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
        setPos(target.x, target.y, target.z);
        if (!Float.isNaN(arriveYaw)) {
            setYRot(arriveYaw);
            yRotO = arriveYaw;
            setYBodyRot(arriveYaw);
            setYHeadRot(arriveYaw);
        }
        setStoryPose(arrivePose);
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
        // Story NPCs always stay put, whatever the nbt says - unless they were walking somewhere.
        setNoGravity(true);
        this.noPhysics = true;
        setPersistenceRequired();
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
        return tag.toString();
    }
}
