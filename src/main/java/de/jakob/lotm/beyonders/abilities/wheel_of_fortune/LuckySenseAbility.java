package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.beyonders.abilities.paragon.SurvivalKnowledgeAbility;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.error.handler.ErrorClientFlags;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class LuckySenseAbility extends ToggleAbility {

    private static final long MINUTE = 1200L;
    private static final Map<UUID, Long> nextRoll = new HashMap<>();
    private static final Map<UUID, Boolean> showing = new HashMap<>();
    private static final int ORE_RADIUS_CAP = 32;

    public LuckySenseAbility(String id) {
        super(id);
        canBeUsedByNPC = false;
        tickRate = 20;
    }

    public static boolean showing(LivingEntity entity) {
        return entity != null && Boolean.TRUE.equals(showing.get(entity.getUUID()));
    }

    public static int radiusFor(int sequence) {
        return 24 + Math.max(0, 7 - Math.max(0, sequence)) * 8;
    }

    public static int highlightRadius(LivingEntity entity) {
        if (!showing(entity)) return 0;
        int radius = radiusFor(BeyonderData.getSequence(entity));
        if (superiorOn(entity)) radius = Math.max(32, radius);
        return radius;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0f;
    }

    @Override
    protected boolean shouldConsumeSpirituality(LivingEntity entity) {
        return false;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!level.isClientSide) return;
        entity.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6f, 1.4f);
        roll(level, entity);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!level.isClientSide) return;
        long now = level.getGameTime();
        Long due = nextRoll.get(entity.getUUID());
        if (due == null || now >= due) roll(level, entity);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        nextRoll.remove(entity.getUUID());
        showing.remove(entity.getUUID());
        if (level.isClientSide && !superiorOn(entity) && !SurvivalKnowledgeAbility.isActive(entity)) ErrorClientFlags.observationFocusActive = false;
    }

    private void roll(Level level, LivingEntity entity) {
        int sequence = BeyonderData.getSequence(entity);
        boolean proc = sequence <= 4 || level.getRandom().nextFloat() < 0.5f;
        showing.put(entity.getUUID(), proc);
        nextRoll.put(entity.getUUID(), level.getGameTime() + MINUTE);
        if (proc || superiorOn(entity) || SurvivalKnowledgeAbility.isActive(entity)) ErrorClientFlags.observationFocusActive = true;
        else ErrorClientFlags.observationFocusActive = false;
    }

    private static boolean superiorOn(LivingEntity entity) {
        Ability ability = LOTMCraft.abilityHandler.getById("superior_observation_focus_ability");
        return ability instanceof ToggleAbility toggle && toggle.isActiveForEntity(entity);
    }

    public static int oreRadius(LivingEntity entity) {
        return Math.min(ORE_RADIUS_CAP, radiusFor(BeyonderData.getSequence(entity)));
    }
}
