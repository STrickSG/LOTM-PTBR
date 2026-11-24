package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.custom.ability_entities.TendrilEntity;
import de.jakob.lotm.entity.custom.ability_entities.mother_pathway.CoffinEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class MaternalEmbraceAbility extends Ability {
    private static final int CLOSE_TICKS = 16;

    public MaternalEmbraceAbility(String id) {
        super(id, 20);
        optimalDistance = 10.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(5, 8, 10, 15));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(10000f, 4500f, 3300f, 2500f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 3));
    }

    @Override
    public float getSpiritualityCost() {
        return 1600;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        LivingEntity target = AbilityUtil.getTargetEntity(entity, baseDistance, 2);
        if (target == null) {
            MotherUtil.warn(entity, "ability.lotmcraft.maternal_embrace.no_target");
            if (entity instanceof net.minecraft.world.entity.player.Player player) AbilityUtil.refund(player, this);
            return;
        }

        int casterSeq = AbilityUtil.getSeqWithArt(entity, this);
        int targetSeq = BeyonderData.getSequence(target);
        if (AbilityUtil.isTargetSignificantlyStronger(casterSeq, targetSeq)
                || (BeyonderData.isBeyonder(entity) && BeyonderData.isBeyonder(target) && targetSeq < casterSeq)) {
            FxHandler.playOnBody(serverLevel, "claim_fail", target);
            MotherUtil.warn(entity, "ability.lotmcraft.maternal_embrace.too_strong");
            return;
        }

        int held = "death".equals(BeyonderData.getPathway(target)) ? 20 * 15 : 20 * (5 + Math.max(0, 3 - casterSeq));
        int duration = CLOSE_TICKS + held;
        Vec3 at = target.position().add(0, 1, 0);

        CoffinEntity coffin = new CoffinEntity(serverLevel, at);
        coffin.setYRot(target.getYRot());
        serverLevel.addFreshEntity(coffin);
        FxHandler.play(serverLevel, "maternal_embrace", target.position().add(0, 0.05, 0), 1);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1.6f, 0.6f);
        ServerScheduler.scheduleDelayed(14, () -> serverLevel.playSound(null, target.blockPosition(), SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.PLAYERS, 1.6f, 0.5f), serverLevel);

        List<TendrilEntity> straps = new ArrayList<>();
        Vec3 along = Vec3.directionFromRotation(0, target.getYRot());
        Vec3 across = new Vec3(-along.z, 0, along.x);
        for (int i = 0; i < 4; i++) {
            double offset = (i - 1.5) * 0.55;
            double side = i % 2 == 0 ? 1.4 : -1.4;
            Vec3 root = target.position().add(along.scale(offset)).add(across.scale(side));
            Vec3 lid = target.position().add(along.scale(offset)).add(across.scale(-side * 0.35)).add(0, 0.72, 0);
            straps.add(TendrilEntity.spawn(serverLevel, TendrilEntity.Kind.VINE, root, null, lid, 10 + i * 2, duration + 30, 12, 0, .07f));
        }

        TransformationComponent component = target.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        component.setTransformedAndSync(true, target);
        component.setTransformationIndexAndSync(TransformationComponent.TransformationType.COFFIN, target);

        AbilityUtil.sealAllTargetAbilities(entity, target, "maternal_embrace", duration);
        target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration, 20, false, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 20, false, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, duration, 20, false, false, false));

        ServerScheduler.scheduleForDuration(0, 1, duration, () -> {
            if (target.isAlive()) target.setPos(coffin.getX(), coffin.getY(), coffin.getZ());
        }, null, serverLevel, () -> AbilityUtil.getTimeInArea(target, new Location(coffin.position(), serverLevel)));

        ServerScheduler.scheduleDelayed(duration, () -> {
            component.setTransformedAndSync(false, target);
            component.setTransformationIndexAndSync(0, target);
            straps.forEach(TendrilEntity::release);
            FxHandler.play(serverLevel, "maternal_embrace_release", coffin.position().subtract(0, 0.9, 0), 1);
            serverLevel.playSound(null, coffin.blockPosition(), SoundEvents.WOOD_BREAK, SoundSource.PLAYERS, 1.6f, 0.7f);
            coffin.discard();
            if (target.isAlive()) target.setPos(coffin.getX(), coffin.getY() - 0.9, coffin.getZ());
        }, serverLevel, () -> AbilityUtil.getTimeInArea(target, new Location(coffin.position(), serverLevel)));
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.shouldEscape(entity) && NPCAI.attack(entity, 20);
    }

    @Override
    public float getNPCPriority(LivingEntity entity) {
        return 3f;
    }
}
