package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.FleshBombEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FleshBombAbility extends Ability {

    private record Planted(UUID target, float damage) {
    }

    private static final Map<UUID, Planted> PLANTED = new ConcurrentHashMap<>();

    public FleshBombAbility(String id) {
        super(id, 2.5f, "flesh");
        optimalDistance = 3.0f;
        baseDamage = 12f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 35;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        Planted planted = PLANTED.remove(entity.getUUID());
        if (planted != null) {
            Entity target = serverLevel.getEntity(planted.target());
            if (target instanceof LivingEntity living && living.isAlive() && living.distanceTo(entity) < 64) {
                FleshBombEntity.detonate(serverLevel, entity, living.position().add(0, living.getBbHeight() * 0.5, 0), planted.damage() * 1.6f);
                return;
            }
        }

        if (entity.isShiftKeyDown()) {
            LivingEntity target = AbilityUtil.getTargetEntity(entity, 4, 1.2f);
            if (target == null) {
                AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.hanged_man.no_target").withColor(HangedManUtil.FLESH_COLOR));
                return;
            }
            if (!HangedManUtil.consumeReserve(entity, 12)) return;
            PLANTED.put(entity.getUUID(), new Planted(target.getUUID(), baseDamage));
            FxHandler.play(serverLevel, "flesh_bullet_impact", target.position().add(0, target.getBbHeight() * 0.5, 0), 1.4);
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 1f, 0.5f);
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.flesh_bomb.planted").withColor(HangedManUtil.FLESH_COLOR));
            return;
        }

        if (!HangedManUtil.consumeReserve(entity, 10)) return;
        FleshBombEntity bomb = new FleshBombEntity(serverLevel, entity, baseDamage);
        bomb.setPos(entity.getEyePosition().add(entity.getLookAngle().scale(0.6)).add(0, -0.2, 0));
        bomb.shootFromRotation(entity, entity.getXRot(), entity.getYRot(), -6f, 1.3f, 1f);
        serverLevel.addFreshEntity(bomb);
        FxHandler.play(serverLevel, "flesh_shape", entity.position(), FxHandler.bodyScale(entity) * 0.6);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1f, 0.5f);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 4);
    }
}
