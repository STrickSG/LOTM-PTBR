package de.jakob.lotm.beyonders.abilities.common;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public class MedicalTreatmentAbility extends SelectableAbility {
    public MedicalTreatmentAbility(String id) {
        super(id, 5f);
        canBeUsedByNPC = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 8));
    }

    @Override
    protected float getSpiritualityCost() {
        return 30;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.medical_treatment.treat"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case 0 -> treat(serverLevel, entity);
        }
    }

    private static String pathway(LivingEntity entity) {
        String pathway = BeyonderData.getPathway(entity);
        return pathway == null ? "" : pathway;
    }

    private float physical(LivingEntity entity, int sequence) {
        return switch (pathway(entity)) {
            case "mother" -> 0.25f + Math.max(0, 8 - sequence) * 0.05f;
            default -> 0.2f;
        };
    }

    private float disease(LivingEntity entity, int sequence) {
        return switch (pathway(entity)) {
            case "mother" -> Math.min(1f, 0.2f + Math.max(0, 8 - sequence) * 0.05f);
            default -> 0.2f;
        };
    }

    private void treat(ServerLevel level, LivingEntity entity) {
        if (!Wounds.enabled(level)) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.medical_treatment.disabled"));
            return;
        }
        LivingEntity looked = AbilityUtil.getTargetEntity(entity, 4, 1.5f);
        LivingEntity target = looked != null ? looked : entity;
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        float physical = physical(entity, sequence);
        float disease = disease(entity, sequence);
        AtomicBoolean interrupted = new AtomicBoolean(false);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.medical_treatment.started", target.getDisplayName()));
        ServerScheduler.scheduleForDuration(0, 20, 100, () -> {
            if (interrupted.get()) return;
            if (!entity.isAlive() || !target.isAlive() || entity.distanceTo(target) > 6) {
                interrupted.set(true);
                AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.medical_treatment.interrupted"));
                return;
            }
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 4, 0.3, 0.4, 0.3, 0);
        }, () -> {
            if (interrupted.get() || !target.isAlive()) return;
            boolean treated = Wounds.treat(target, physical, disease);
            level.playSound(null, target.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.8f, 1.2f);
            AbilityUtil.sendActionBar(entity, Component.translatable(treated ? "ability.lotmcraft.medical_treatment.done" : "ability.lotmcraft.medical_treatment.nothing", target.getDisplayName()));
        }, level);
    }
}
