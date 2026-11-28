package de.jakob.lotm.beyonders.abilities.mother.passives;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.mother.MotherUtil;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

/** Applied from {@code MotherPathwayEvents}. */
public class MutationPassiveAbility extends PassiveAbility {
    private static MutationPassiveAbility instance;

    public MutationPassiveAbility(String id) {
        super(id);
        instance = this;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 4));
    }

    public static boolean has(LivingEntity entity) {
        return instance != null && BeyonderData.isBeyonder(entity) && instance.shouldApplyTo(entity);
    }

    public static void mutate(ServerLevel level, LivingEntity mother, LivingEntity victim) {
        if (victim == mother || !victim.isAlive() || victim.hasEffect(ModEffects.MUTATED)) return;
        int seq = BeyonderData.getSequence(mother);
        int victimSeq = BeyonderData.isBeyonder(victim) ? BeyonderData.getSequence(victim) : 9;
        int seconds = victimSeq > seq ? 15 : victimSeq == seq ? 6 : 2;
        int damage = 2 + Math.max(0, 4 - seq);
        victim.addEffect(new MobEffectInstance(ModEffects.MUTATED, 20 * seconds, damage), mother);
        float sanity = 0.1f + Math.max(0, 4 - seq) * 0.03f;
        victim.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityWithSequenceDifference(sanity, victim, seq, victimSeq);
        FxHandler.playOnBody(level, "mutation_creation", victim);
        level.playSound(null, victim.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1f, 0.7f);
        MotherUtil.msg(mother, "ability.lotmcraft.mutation_creation.mutated", victim.getDisplayName());
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }
}
