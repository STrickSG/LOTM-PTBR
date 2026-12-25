package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ChildOfOakAbility extends ToggleAbility {
    public static final String ID = "child_of_oak_ability";
    private final Map<UUID, UUID> auras = new HashMap<>();

    public ChildOfOakAbility(String id) {
        super(id);
        this.clientTicks = false;
        this.tickRate = 5;
        this.shouldBeHidden = true;
        this.canBeShared = false;
        this.hasOptimalDistance = false;
    }

    public static ChildOfOakAbility get() {
        return LOTMCraft.abilityHandler.getById(ID) instanceof ChildOfOakAbility oak ? oak : null;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 6;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        FxHandler.playOnBody(serverLevel, "child_of_oak_on", entity);
        auras.put(entity.getUUID(), FxHandler.playAtFeet(serverLevel, "child_of_oak_aura", entity, 1));
        level.playSound(null, entity.blockPosition(), SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 1.4f, 0.6f);
        level.playSound(null, entity.blockPosition(), SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.PLAYERS, 1.2f, 0.8f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        BeyonderData.addModifierWithTimeLimit(entity, "child_of_oak", 1.1f, 1500);
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1, false, false, false));
        entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 0, false, false, false));
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        FxHandler.cancelOnEntity(serverLevel, auras.remove(entity.getUUID()));
        FxHandler.playOnBody(serverLevel, "child_of_oak_off", entity);
        level.playSound(null, entity.blockPosition(), SoundEvents.WOOD_BREAK, SoundSource.PLAYERS, 1.2f, 0.8f);
    }

    public void toggle(ServerLevel level, LivingEntity entity) {
        useAbility(level, entity, true, false, false, false);
    }

    @Override
    public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
        Ability spells = LOTMCraft.abilityHandler.getById("nature_spells_ability");
        return super.canUse(entity, false, doesConsumeSpirituality, isCopied) && (spells == null || spells.hasAbility(entity, false));
    }
}
