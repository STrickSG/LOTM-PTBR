package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.mixin.EntityAccessor;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.*;

public class EvilDetectionAbility extends ToggleAbility {

    private final HashMap<UUID, HashSet<LivingEntity>> glowingEntities = new HashMap<>();

    public EvilDetectionAbility(String id) {
        super(id);
        clientTicks = false;

        canBeUsedByNPC = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 8));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0.75f;
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if(level.isClientSide) return;
        if(!(entity instanceof ServerPlayer player)) return;

        double range = range(entity);
        List<LivingEntity> nearby = AbilityUtil.getNearbyEntities(entity, (ServerLevel) level, entity.getEyePosition(), range)
                .stream()
                .filter(AbilityUtil::isUndeadOrEvil)
                .toList();

        HashSet<LivingEntity> currentlyGlowing = glowingEntities.getOrDefault(player.getUUID(), new HashSet<>());
        currentlyGlowing.forEach(e -> {
            if(e.distanceTo(entity) > range) {
                setGlowingForPlayer(e, player, false);
            }
        });
        currentlyGlowing.removeIf(e -> e.distanceTo(entity) > range || !nearby.contains(e));

        HashSet<LivingEntity> newGlowing = new HashSet<>(currentlyGlowing);
        newGlowing.addAll(nearby);
        newGlowing.forEach(e -> {
            if(!currentlyGlowing.contains(e)) {
                setGlowingForPlayer(e, player, true);
            }
        });
        glowingEntities.put(player.getUUID(), newGlowing);
    }

    public static double range(LivingEntity entity) {
        return AbilityUtil.getSeqWithArt(entity, LOTMCraft.abilityHandler.getById("evil_detection_ability")) <= 4 ? 128 : 50;
    }

    public boolean ensureActive(Level level, LivingEntity entity) {
        if (isActiveForEntity(entity)) return false;
        onAbilityUse(level, entity);
        return true;
    }

    @Override
    public void start(Level level, LivingEntity entity) {

    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if(level.isClientSide) return;
        if(!(entity instanceof ServerPlayer player)) return;

        HashSet<LivingEntity> currentlyGlowing = glowingEntities.remove(player.getUUID());
        if(currentlyGlowing == null) return;

        currentlyGlowing.forEach(e -> setGlowingForPlayer(e, player, false));
    }

    private void setGlowingForPlayer(Entity entity, ServerPlayer player, boolean glowing) {
        EntityDataAccessor<Byte> FLAGS = EntityAccessor.getSharedFlagsId();


        byte flags = entity.getEntityData().get(FLAGS);

        if (glowing) {
            flags |= 0x40; // glowing bit
        } else {
            flags &= ~0x40; // clear glowing bit
        }

        List<SynchedEntityData.DataValue<?>> values = new ArrayList<>();
        values.add(SynchedEntityData.DataValue.create(FLAGS, flags));

        ClientboundSetEntityDataPacket packet =
                new ClientboundSetEntityDataPacket(entity.getId(), values);
        player.connection.send(packet);
    }
}
