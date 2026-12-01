package de.jakob.lotm.beyonders.abilities.hermit;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarDomeEntity;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public class StarConcealmentAbility extends Ability {

    public StarConcealmentAbility(String id) {
        super(id, 45f);
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInCharm = false;
        canBeUsedInArtifact = false;
        hasOptimalDistance = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HermitUtil.PATHWAY, 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 250;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return entity.getHealth() < entity.getMaxHealth() * 0.5f && StarRefinementAbility.stars(entity).size() >= 3;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        List<StarEntity> stars = StarRefinementAbility.take(entity, 3);
        if (stars.isEmpty()) {
            if (entity instanceof Player player) AbilityUtil.refund(player, this);
            return;
        }
        Vec3 center = entity.position();
        float radius = 6f;
        AtomicBoolean raised = new AtomicBoolean(false);
        for (int i = 0; i < stars.size(); i++) {
            double angle = Math.PI * 2 * i / stars.size();
            Vec3 apex = center.add(Math.cos(angle) * radius * 0.4, radius * 0.9, Math.sin(angle) * radius * 0.4);
            stars.get(i).launch(apex, 0.6, s -> {
                s.discard();
                if (raised.getAndSet(true)) return;
                serverLevel.addFreshEntity(new StarDomeEntity(serverLevel, center, radius, 20 * 30));
                FxHandler.play(serverLevel, "hermit_star_dome_form", center, radius / 6f);
                serverLevel.playSound(null, center.x, center.y, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.6f, 1.5f);
            });
        }
        level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.4f, 1.2f);
    }
}
