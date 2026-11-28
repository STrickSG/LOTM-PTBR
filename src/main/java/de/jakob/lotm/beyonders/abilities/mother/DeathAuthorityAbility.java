package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DeathAuthorityAbility extends ToggleAbility {
    public static final String ID = "death_authority_ability";
    private final Map<UUID, UUID> auras = new HashMap<>();

    public DeathAuthorityAbility(String id) {
        super(id);
        tickRate = 20;
        canBeCopied = false;
        canBeReplicated = false;
        canBeShared = false;
        cannotBeStolen = true;
        canBeUsedInArtifact = false;
        hasOptimalDistance = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 250;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        auras.put(entity.getUUID(), FxHandler.playAtFeet(serverLevel, "death_authority_aura", entity, 1.2));
        FxHandler.play(serverLevel, "death_authority_on", entity.position().add(0, 0.05, 0), 1.5);
        level.playSound(null, entity.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.4f, 0.45f);
        level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 0.6f, 0.5f);
        MotherUtil.msg(entity, "ability.lotmcraft.death_authority.on");
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        FxHandler.cancelOnEntity(serverLevel, auras.remove(entity.getUUID()));
        level.playSound(null, entity.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.6f, 1.2f);
    }
}
