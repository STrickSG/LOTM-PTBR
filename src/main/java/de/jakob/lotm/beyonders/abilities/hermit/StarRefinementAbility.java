package de.jakob.lotm.beyonders.abilities.hermit;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarEntity;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class StarRefinementAbility extends ToggleAbility {

    public static final int MAX_STARS = StarEntity.SLOTS;
    private static final float STAR_COST = 15f;

    private static final Map<UUID, Integer> PROGRESS = new ConcurrentHashMap<>();

    public StarRefinementAbility(String id) {
        super(id);
        tickRate = 5;
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInCharm = false;
        canBeUsedInArtifact = false;
        canBeShared = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HermitUtil.PATHWAY, 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return !isActiveForEntity(entity) && de.jakob.lotm.entity.goals.NPCAI.hasTarget(entity);
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        PROGRESS.put(entity.getUUID(), 0);
        level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 1.6f);
        if (stars(entity).isEmpty()) form(serverLevel, entity);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        List<StarEntity> stars = stars(entity);
        if (stars.size() >= MAX_STARS) {
            syncCount(entity, stars.size());
            return;
        }
        boolean night = level.isNight() && level.canSeeSky(entity.blockPosition().above());
        int progress = PROGRESS.merge(entity.getUUID(), night ? 10 : 5, Integer::sum);
        if (progress >= 80) {
            PROGRESS.put(entity.getUUID(), 0);
            if (HermitUtil.spend(entity, STAR_COST)) form(serverLevel, entity);
        }
        syncCount(entity, stars(entity).size());
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        for (StarEntity star : stars(entity)) {
            FxHandler.play(serverLevel, "hermit_star_fade", star.position(), 0.6);
            star.discard();
        }
        PROGRESS.remove(entity.getUUID());
        syncCount(entity, 0);
    }

    private static void form(ServerLevel level, LivingEntity entity) {
        List<StarEntity> stars = stars(entity);
        boolean[] used = new boolean[MAX_STARS];
        for (StarEntity s : stars) used[s.slot() % MAX_STARS] = true;
        int slot = 0;
        while (slot < MAX_STARS && used[slot]) slot++;
        if (slot >= MAX_STARS) return;
        StarEntity star = new StarEntity(level, entity, slot);
        level.addFreshEntity(star);
        FxHandler.play(level, "hermit_star_form", star.position(), 0.5);
        level.playSound(null, star.getX(), star.getY(), star.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.2f + slot * 0.1f);
    }

    private static void syncCount(LivingEntity entity, int count) {
        var data = HermitUtil.data(entity);
        if (data.stars() != count) {
            data.setStars(count);
            HermitUtil.sync(entity);
        }
    }

    public static List<StarEntity> stars(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return List.of();
        AABB box = entity.getBoundingBox().inflate(4);
        List<StarEntity> out = new ArrayList<>(level.getEntitiesOfClass(StarEntity.class, box,
                s -> s.isAlive() && s.isOwnedBy(entity) && s.state() == StarEntity.ORBIT));
        out.sort(Comparator.comparingInt(StarEntity::slot));
        return out;
    }

    public static List<StarEntity> take(LivingEntity entity, int count) {
        List<StarEntity> stars = stars(entity);
        if (count < 0) count = stars.size();
        if (stars.size() < count || count == 0) {
            HermitUtil.warn(entity, "lotm.hermit.not_enough_stars", count == 0 ? 1 : count, stars.size());
            return List.of();
        }
        List<StarEntity> taken = new ArrayList<>(stars.subList(stars.size() - count, stars.size()));
        syncCount(entity, stars.size() - count);
        return taken;
    }

    public static boolean refining(LivingEntity entity) {
        var ability = LOTMCraft.abilityHandler.getById("star_refinement_ability");
        return ability instanceof StarRefinementAbility refinement && refinement.isActiveForEntity(entity);
    }
}
