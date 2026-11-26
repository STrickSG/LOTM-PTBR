package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class GivingLifeAbility extends Ability {
    private static final List<Holder<MobEffect>> AILMENTS = List.of(MobEffects.WEAKNESS, MobEffects.DIG_SLOWDOWN,
            MobEffects.MOVEMENT_SLOWDOWN, MobEffects.BLINDNESS, MobEffects.DARKNESS);

    public GivingLifeAbility(String id) {
        super(id, 4);
        hasOptimalDistance = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 2, 2, 3, 3, 4));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(700f, 480f, 330f, 220f, 160f, 110f, 80f, 55f, 35f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 8));
    }

    @Override
    protected float getSpiritualityCost() {
        return 35;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 12, 1.5f, false, true);
        if (target == null) target = entity;

        int removed = 0;
        for (Holder<MobEffect> ailment : AILMENTS) {
            if (target.hasEffect(ailment)) {
                target.removeEffect(ailment);
                removed++;
            }
        }

        FxHandler.playOnBody(serverLevel, "giving_life", target);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.PLAYERS, 1.2f, 1.2f);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.5f);
        if (removed == 0) MotherUtil.msg(entity, "ability.lotmcraft.giving_life.nothing");
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return entity.hasEffect(MobEffects.WEAKNESS) || entity.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || entity.hasEffect(MobEffects.BLINDNESS);
    }

    @Override
    public float getNPCPriority(LivingEntity entity) {
        return NPCAI.inDanger(entity) ? 3f : 1.5f;
    }
}
