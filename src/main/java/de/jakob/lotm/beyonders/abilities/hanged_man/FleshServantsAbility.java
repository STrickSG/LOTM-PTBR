package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.FleshServantEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FleshServantsAbility extends Ability {

    private static final int MAX_SERVANTS = 2;

    public FleshServantsAbility(String id) {
        super(id, 12f, "flesh");
        hasOptimalDistance = false;
        baseDamage = 11.5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 90;
    }

    private static List<FleshServantEntity> servants(ServerLevel level, LivingEntity owner) {
        return level.getEntitiesOfClass(FleshServantEntity.class, owner.getBoundingBox().inflate(96), s -> s.isOwnedBy(owner) && s.isAlive());
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        List<FleshServantEntity> owned = servants(serverLevel, entity);

        if (entity.isShiftKeyDown()) {
            if (owned.isEmpty()) {
                AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.flesh_servants.none").withColor(HangedManUtil.FLESH_COLOR));
                return;
            }
            owned.forEach(FleshServantEntity::ignite);
            return;
        }

        if (!HangedManUtil.consumeReserve(entity, 25)) return;
        if (owned.size() >= MAX_SERVANTS) {
            owned.stream().min(Comparator.comparingInt(s -> -s.tickCount)).ifPresent(FleshServantEntity::dissipate);
        }
        Vec3 look = entity.getLookAngle();
        Vec3 spot = entity.position().add(look.x * 2.5, 0, look.z * 2.5);
        int lifetime = 20 * (120 + Math.max(0, 6 - HangedManUtil.seq(entity)) * 40);
        float damage = baseDamage;
        FxHandler.play(serverLevel, "flesh_servant_form", spot, 1.0);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.5f, 0.3f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.5f, 1.4f);
        ServerScheduler.scheduleDelayed(14, () -> {
            FleshServantEntity servant = new FleshServantEntity(ModEntities.FLESH_SERVANT.get(), serverLevel);
            servant.setup(entity, lifetime, damage);
            servant.moveTo(spot.x, spot.y, spot.z, entity.getYRot(), 0);
            serverLevel.addFreshEntity(servant);
        }, serverLevel);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity);
    }
}
