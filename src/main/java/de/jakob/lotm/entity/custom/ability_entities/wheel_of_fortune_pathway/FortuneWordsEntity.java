package de.jakob.lotm.entity.custom.ability_entities.wheel_of_fortune_pathway;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.WordsOfMisfortuneAbility;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class FortuneWordsEntity extends Entity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(FortuneWordsEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> AFFECTED =
            SynchedEntityData.defineId(FortuneWordsEntity.class, EntityDataSerializers.INT);

    private static final double REACH = 100;
    private int placedSequence = 2;
    private int siphoned;
    private final Set<UUID> taken = new HashSet<>();
    private final Map<UUID, Integer> granted = new HashMap<>();

    public FortuneWordsEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public FortuneWordsEntity(Level level, Vec3 pos) {
        this(ModEntities.FORTUNE_WORDS.get(), level);
        this.setPos(pos);
        this.setXRot(90);
        this.setYRot(0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, Optional.empty());
        builder.define(AFFECTED, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level) || this.tickCount % 20 != 0) return;
        LivingEntity caster = getCasterEntity();
        int before = siphoned;
        for (LivingEntity other : AbilityUtil.getNearbyEntities(null, level, this.position(), REACH, false, true)) {
            if (caster != null && (other == caster || AllyUtil.areAllies(caster, other))) continue;
            if (!taken.add(other.getUUID())) continue;
            int luck = other.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
            int take = Math.max(100, Math.abs(luck) / 5);
            AbilityUtil.addTargetLuckWithMin(caster, other, -take, -20000);
            siphoned += take;
        }
        int share = siphoned > 0 ? Math.max(1, siphoned / 4) : 0;
        if (caster != null) {
            if (caster.distanceToSqr(this) <= REACH * REACH) grant(level, caster, caster, share);
            for (LivingEntity other : AbilityUtil.getNearbyEntities(caster, level, this.position(), REACH, false, true)) {
                if (AllyUtil.areAllies(caster, other)) grant(level, caster, other, share);
            }
        }
        if (caster instanceof ServerPlayer owner && owner.distanceToSqr(this) <= REACH * REACH && siphoned != before) {
            AbilityUtil.sendActionBar(owner, Component.translatable("ability.lotmcraft.words_of_misfortune.fortune_done", siphoned).withColor(0xFFc0f6fc));
        }
        if (caster instanceof ServerPlayer owner && owner.distanceToSqr(this) <= REACH * REACH) {
            WordsOfMisfortuneAbility.near(owner);
            if (placedSequence < 2) BeyonderData.digest(owner, 0.02f, true);
        }
    }

    private void grant(ServerLevel level, LivingEntity caster, LivingEntity target, int share) {
        int had = granted.getOrDefault(target.getUUID(), 0);
        boolean fresh = !granted.containsKey(target.getUUID());
        int extra = Math.max(0, share - had);
        if (!fresh && extra == 0) return;
        WordsOfMisfortuneAbility.bless(level, caster, target, extra, fresh);
        granted.put(target.getUUID(), share);
    }

    public void setCasterUUID(UUID uuid) {
        this.entityData.set(OWNER, Optional.ofNullable(uuid));
    }

    public void rememberSequence(LivingEntity caster) {
        placedSequence = BeyonderData.getSequence(caster);
    }

    public UUID getCasterUUID() {
        return this.entityData.get(OWNER).orElse(null);
    }

    public LivingEntity getCasterEntity() {
        if (level().isClientSide) return null;
        UUID casterUUID = getCasterUUID();
        if (casterUUID == null) return null;
        return ((ServerLevel) level()).getEntity(casterUUID) instanceof LivingEntity living ? living : null;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity entity) {
        return new ClientboundAddEntityPacket(this, entity);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        setCasterUUID(compound.hasUUID("owner") ? compound.getUUID("owner") : null);
        if (compound.contains("placedSequence")) placedSequence = compound.getInt("placedSequence");
        entityData.set(AFFECTED, compound.getInt("affected"));
        siphoned = compound.getInt("siphoned");
        taken.clear();
        for (Tag tag : compound.getList("taken", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) tag;
            if (entry.hasUUID("id")) taken.add(entry.getUUID("id"));
        }
        granted.clear();
        for (Tag tag : compound.getList("granted", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) tag;
            if (entry.hasUUID("id")) granted.put(entry.getUUID("id"), entry.getInt("amount"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        if (getCasterUUID() != null) compound.putUUID("owner", getCasterUUID());
        compound.putInt("placedSequence", placedSequence);
        compound.putInt("affected", entityData.get(AFFECTED));
        compound.putInt("siphoned", siphoned);
        ListTag takenList = new ListTag();
        for (UUID id : taken) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", id);
            takenList.add(entry);
        }
        compound.put("taken", takenList);
        ListTag grantedList = new ListTag();
        for (Map.Entry<UUID, Integer> entry : granted.entrySet()) {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("id", entry.getKey());
            saved.putInt("amount", entry.getValue());
            grantedList.add(saved);
        }
        compound.put("granted", grantedList);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return false;
    }
}
