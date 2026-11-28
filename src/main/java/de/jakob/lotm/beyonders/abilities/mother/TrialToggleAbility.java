package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.mother.trial.DeathTrial;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TrialToggleAbility extends ToggleAbility {
    public static final String DEATH_ID = "trial_of_death_ability";
    public static final String MADNESS_ID = "trial_of_losing_control_ability";

    private final DeathTrial.Kind kind;
    private final Map<UUID, UUID> auras = new HashMap<>();

    public TrialToggleAbility(String id, DeathTrial.Kind kind) {
        super(id);
        this.kind = kind;
        this.tickRate = 20;
        this.shouldBeHidden = true;
        this.canBeCopied = false;
        this.canBeReplicated = false;
        this.canBeShared = false;
        this.canBeUsedInArtifact = false;
        this.hasOptimalDistance = false;
    }

    public DeathTrial.Kind kind() {
        return kind;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", kind == DeathTrial.Kind.DEATH ? 3 : 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 30;
    }

    @Nullable
    public static TrialToggleAbility get(String id) {
        return LOTMCraft.abilityHandler == null ? null
                : LOTMCraft.abilityHandler.getById(id) instanceof TrialToggleAbility trial ? trial : null;
    }

    @Nullable
    public static DeathTrial.Kind activeTrial(LivingEntity entity) {
        for (String id : new String[]{DEATH_ID, MADNESS_ID}) {
            TrialToggleAbility trial = get(id);
            if (trial != null && trial.isActiveForEntity(entity)) return trial.kind;
        }
        return null;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        TrialToggleAbility other = get(kind == DeathTrial.Kind.DEATH ? MADNESS_ID : DEATH_ID);
        if (other != null) other.forceCancel(serverLevel, entity);

        auras.put(entity.getUUID(), FxHandler.playAtFeet(serverLevel, kind == DeathTrial.Kind.DEATH ? "trial_aura" : "trial_aura_madness", entity, 1));
        level.playSound(null, entity.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.7f, kind == DeathTrial.Kind.DEATH ? 0.6f : 0.9f);
        MotherUtil.msg(entity, kind == DeathTrial.Kind.DEATH ? "ability.lotmcraft.life_deprivation.death_on" : "ability.lotmcraft.life_deprivation.madness_on");
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        FxHandler.cancelOnEntity(serverLevel, auras.remove(entity.getUUID()));
        level.playSound(null, entity.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.4f, 1.4f);
        MotherUtil.msg(entity, "ability.lotmcraft.life_deprivation.off");
    }

    public void toggle(ServerLevel level, LivingEntity entity) {
        useAbility(level, entity, true, false, false, false);
    }

    @Override
    public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
        Ability deprivation = LOTMCraft.abilityHandler.getById("life_deprivation_ability");
        return super.canUse(entity, false, doesConsumeSpirituality, isCopied) && (deprivation == null || deprivation.hasAbility(entity, false));
    }
}
