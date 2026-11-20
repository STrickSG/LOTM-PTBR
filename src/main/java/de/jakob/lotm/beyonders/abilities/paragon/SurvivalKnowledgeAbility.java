package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.error.handler.ErrorClientFlags;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.LuckySenseAbility;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class SurvivalKnowledgeAbility extends ToggleAbility {

    public SurvivalKnowledgeAbility(String id) {
        super(id);
        tickRate = 20;
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeShared = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 8));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1f;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide && entity instanceof Player player && player.isLocalPlayer()) {
            ErrorClientFlags.observationFocusActive = true;
            entity.playSound(SoundEvents.BOOK_PAGE_TURN, 0.8f, 1.2f);
        }
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide && entity instanceof Player player && player.isLocalPlayer() && !LuckySenseAbility.showing(entity) && !superiorOn(entity)) ErrorClientFlags.observationFocusActive = false;
    }

    public static boolean isActive(LivingEntity entity) {
        return entity != null && ToggleAbility.getActiveAbilitiesForEntity(entity).stream().anyMatch(ability -> ability instanceof SurvivalKnowledgeAbility);
    }

    private static boolean superiorOn(LivingEntity entity) {
        Ability ability = LOTMCraft.abilityHandler.getById("superior_observation_focus_ability");
        return ability instanceof ToggleAbility toggle && toggle.isActiveForEntity(entity);
    }
}
