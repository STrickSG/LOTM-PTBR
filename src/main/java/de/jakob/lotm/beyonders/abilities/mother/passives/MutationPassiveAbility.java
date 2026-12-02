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

    private static final String STACKS = "lotm_mutation_stacks";
    private static final String LAST_STACK = "lotm_mutation_last";
    private static final int MAX_STACKS = 5;
    private static final int STACK_INTERVAL = 10;

    public static void mutate(ServerLevel level, LivingEntity mother, LivingEntity victim) {
        if (victim == mother || !victim.isAlive()) return;
        long now = level.getGameTime();
        var data = victim.getPersistentData();
        boolean mutated = victim.hasEffect(ModEffects.MUTATED);
        if (mutated && now - data.getLong(LAST_STACK) < STACK_INTERVAL) return;

        int seq = BeyonderData.getSequence(mother);
        int victimSeq = BeyonderData.isBeyonder(victim) ? BeyonderData.getSequence(victim) : 9;
        int stacks = mutated ? Math.min(MAX_STACKS, Math.max(1, data.getInt(STACKS)) + 1) : 1;
        data.putInt(STACKS, stacks);
        data.putLong(LAST_STACK, now);

        int seconds = victimSeq > seq ? 10 : victimSeq == seq ? 5 : 2;
        int perStack = 1 + Math.max(0, 4 - seq) / 2;
        victim.addEffect(new MobEffectInstance(ModEffects.MUTATED, 20 * seconds, perStack * stacks), mother);
        float sanity = (0.03f + Math.max(0, 4 - seq) * 0.01f) * stacks;
        victim.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityWithSequenceDifference(sanity, victim, seq, victimSeq);
        FxHandler.playOnBody(level, "mutation_creation", victim);
        level.playSound(null, victim.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1f, 0.7f + stacks * 0.08f);
        if (stacks == 1) MotherUtil.msg(mother, "ability.lotmcraft.mutation_creation.mutated", victim.getDisplayName());
        else MotherUtil.msg(mother, "ability.lotmcraft.mutation_creation.deepened", victim.getDisplayName(), stacks);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }
}
