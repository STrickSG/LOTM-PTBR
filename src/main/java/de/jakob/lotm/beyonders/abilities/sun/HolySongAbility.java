package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.goals.NPCAI;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.*;

public class HolySongAbility extends SelectableAbility {

    public static final int COURAGE = 0, RECOVER = 1;

    public HolySongAbility(String id) {
        super(id, 1, "purification", "light_weak", "morale_boost");
        hasOptimalDistance = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3600f, 1200f, 600f, 300f, 234f, 114f, 72f, 47f, 12f, 11f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        Map<String, Integer> reqs = new HashMap<>();
        reqs.put("sun", 9);
        return reqs;
    }

    @Override
    protected float getSpiritualityCost() {
        return 11;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.holy_song.courage", "ability.lotmcraft.holy_song.recover"};
    }

    private static HolySongToggleAbility song(int type) {
        return HolySongToggleAbility.get(type == COURAGE);
    }

    @Override
    protected boolean shouldConsumeSpirituality(LivingEntity entity) {
        HolySongToggleAbility song = song(getCastSubAbilityIndex(entity));
        if (song != null && song.isActiveForEntity(entity)) return false;
        return super.shouldConsumeSpirituality(entity);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        HolySongToggleAbility song = song(selectedAbility);
        if (song != null) song.toggle(serverLevel, entity);
    }

    public static boolean isSinging(LivingEntity entity) {
        return HolySongToggleAbility.isSinging(entity);
    }

    public static float regenMultiplier(LivingEntity entity) {
        return HolySongToggleAbility.regenMultiplier(entity);
    }

    public static void stopSong(ServerLevel level, LivingEntity entity) {
        HolySongToggleAbility song = HolySongToggleAbility.playing(entity);
        if (song != null) song.forceCancel(level, entity);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.hasTarget(entity)) return -1;
        HolySongToggleAbility playing = HolySongToggleAbility.playing(entity);
        boolean wantsRecovery = entity.hasEffect(ModEffects.LOOSING_CONTROL) || NPCAI.health(entity) < 0.6f;
        int choice = wantsRecovery && npcHasSub(entity, RECOVER) ? RECOVER : npcFirst(entity, COURAGE);
        // Never pick the song already playing: that would toggle it off
        return playing != null && playing.isCourage() == (choice == COURAGE) ? -1 : choice;
    }
}
