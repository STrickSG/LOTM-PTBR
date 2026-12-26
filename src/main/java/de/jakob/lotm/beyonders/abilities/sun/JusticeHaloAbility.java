package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.sun.justice.JusticeEnforcement;
import de.jakob.lotm.beyonders.abilities.sun.justice.JusticeManager;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class JusticeHaloAbility extends ToggleAbility {
    private static final double BASE_RADIUS = 28;
    private static final double SUN_RADIUS = 100;
    private static final long REFRESH_TICKS = 40;

    private final Map<UUID, UUID> fx = new HashMap<>();

    public JusticeHaloAbility(String id) {
        super(id, "light_source", "purification", "light_strong");
        hasOptimalDistance = false;
        tickRate = 10;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 3));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    public static double radius(LivingEntity entity) {
        if (AbilityUtil.getSeqWithArt(entity, de.jakob.lotm.LOTMCraft.abilityHandler.getById("justice_halo_ability")) == 0) return SUN_RADIUS;
        return entity instanceof ServerPlayer player ? BASE_RADIUS * JusticeManager.scale(player) : BASE_RADIUS;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        refresh(serverLevel, player);
        fx.put(player.getUUID(), FxHandler.playOnEntity(serverLevel, "justice_halo", player, 9.5, radius(player) >= SUN_RADIUS ? 8 : 4));
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, player.getSoundSource(), 2f, .7f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) refresh(serverLevel, player);
    }

    private void refresh(ServerLevel level, ServerPlayer player) {
        JusticeEnforcement.startHalo(player, level, player.position(), radius(player), REFRESH_TICKS);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        JusticeEnforcement.endHalo(entity.getUUID());
        if (level instanceof ServerLevel serverLevel) {
            UUID id = fx.remove(entity.getUUID());
            if (id != null) FxHandler.cancelOnEntity(serverLevel, id);
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 12);
    }
}
