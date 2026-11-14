package de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.helper.AbilityBarHelper;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DarknessOceanEntity extends Entity {

    public static final double RADIUS = 20;
    private static final int LIFETIME = 20 * 15;

    @Nullable
    private UUID ownerUUID;
    private final Map<UUID, ArrayList<String>> jumbled = new HashMap<>();

    public DarknessOceanEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public DarknessOceanEntity(EntityType<?> type, Level level, LivingEntity owner) {
        this(type, level);
        ownerUUID = owner.getUUID();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Nullable
    private LivingEntity owner(ServerLevel level) {
        return ownerUUID != null && level.getEntity(ownerUUID) instanceof LivingEntity living ? living : null;
    }

    private boolean inside(Entity entity) {
        double dx = entity.getX() - getX(), dz = entity.getZ() - getZ();
        return dx * dx + dz * dz < RADIUS * RADIUS && Math.abs(entity.getY() - getY()) < 6;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (tickCount == 1) {
            FxHandler.play(level, "darkness_ocean", position(), 1);
            level.playSound(null, blockPosition(), SoundEvents.AMBIENT_UNDERWATER_ENTER, SoundSource.HOSTILE, 3f, 0.4f);
        }
        if (tickCount > LIFETIME) {
            discard();
            return;
        }
        LivingEntity owner = owner(level);
        AABB area = new AABB(position(), position()).inflate(RADIUS, 6, RADIUS);
        for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, area, p -> inside(p) && (owner == null || p.getOwner() != owner))) {
            FxHandler.play(level, "shadow_bolt_puff", projectile.position(), 1.5);
            projectile.discard();
        }
        if (tickCount % 10 != 0) return;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::inside)) {
            if (victim == owner || (owner != null && !AbilityUtil.mayTarget(owner, victim))) continue;
            victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, true));
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2, false, true));
            if (victim instanceof ServerPlayer player && !jumbled.containsKey(player.getUUID())) {
                ArrayList<String> original = new ArrayList<>(player.getData(ModAttachments.ABILITY_BAR_COMPONENT).getAbilities());
                jumbled.put(player.getUUID(), original);
                ArrayList<String> shuffled = new ArrayList<>(original);
                Collections.shuffle(shuffled);
                AbilityBarHelper.setAbilities(player, shuffled);
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel level) {
            jumbled.forEach((id, bar) -> {
                if (level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player) AbilityBarHelper.setAbilities(player, bar);
            });
            jumbled.clear();
        }
        super.remove(reason);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
