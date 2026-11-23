package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.HangedManSummonEntity;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowHoundEntity;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowRavenEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ShadowShapingAbility extends SelectableAbility {

    private static final int MAX_BEASTS = 3;
    private static final Map<UUID, Deque<HangedManSummonEntity>> BEASTS = new ConcurrentHashMap<>();

    public ShadowShapingAbility(String id) {
        super(id, 6f);
        hasOptimalDistance = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 45;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.shadow_shaping.hound", "ability.lotmcraft.shadow_shaping.raven"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int seq = HangedManUtil.seq(entity);
        int lifetime = 20 * (45 + Math.max(0, 7 - seq) * 15);
        Vec3 look = entity.getLookAngle();
        Vec3 spot = entity.position().add(look.x * 2.2, 0, look.z * 2.2);
        if (selectedAbility == 1) spot = spot.add(0, 1.6, 0);
        Vec3 finalSpot = spot;

        FxHandler.play(serverLevel, "shadow_form", finalSpot.add(0, selectedAbility == 1 ? 0 : 0.6, 0), selectedAbility == 1 ? 0.7 : 1.0);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.35f, 1.6f);
        float damage = baseDamage(selectedAbility) * multiplier(entity);
        ServerScheduler.scheduleDelayed(11, () -> {
            if (!entity.isAlive()) return;
            HangedManSummonEntity beast = selectedAbility == 1
                    ? new ShadowRavenEntity(ModEntities.SHADOW_RAVEN.get(), serverLevel)
                    : new ShadowHoundEntity(ModEntities.SHADOW_HOUND.get(), serverLevel);
            beast.setup(entity, lifetime, damage);
            beast.moveTo(finalSpot.x, finalSpot.y, finalSpot.z, entity.getYRot(), 0);
            serverLevel.addFreshEntity(beast);
            track(entity, beast);
        }, serverLevel);
    }

    private static float baseDamage(int selected) {
        return selected == 1 ? 4.5f : 7f;
    }

    private static void track(LivingEntity owner, HangedManSummonEntity beast) {
        Deque<HangedManSummonEntity> list = BEASTS.computeIfAbsent(owner.getUUID(), k -> new ArrayDeque<>());
        list.removeIf(b -> !b.isAlive());
        list.addLast(beast);
        while (list.size() > MAX_BEASTS) {
            HangedManSummonEntity oldest = list.pollFirst();
            if (oldest != null && oldest.isAlive()) oldest.dissipate();
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.hasTarget(entity)) return -1;
        return AbilityUtil.distanceToGround(level, entity) > 3 ? npcFirst(entity, 1, 0) : npcPick(entity, 0, 1);
    }
}
