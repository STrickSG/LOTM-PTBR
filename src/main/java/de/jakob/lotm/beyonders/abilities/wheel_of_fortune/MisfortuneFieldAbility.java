package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.*;

import static de.jakob.lotm.events.LuckHandler.capForSequence;

public class MisfortuneFieldAbility extends ToggleAbility {
    private final Map<UUID, UUID> effects = new HashMap<>();

    public MisfortuneFieldAbility(String id) {
        super(id);
        hasOptimalDistance = false;
        canBeShared = false;
        tickRate = 20;
        //dynamicSpirituality = new LinkedList<>(List.of(20000f, 15000f, 12000f, 8000f, 5000f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 4));
    }

    @Override
    public float getSpiritualityCost() {
        return 150;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        effects.put(entity.getUUID(), EffectManager.playMovableEffect(EffectIds.MISFORTUNE_FIELD, serverLevel, entity, EffectParams.asInfinite()));
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        UUID effect = effects.remove(entity.getUUID());
        if (effect != null && level instanceof ServerLevel serverLevel) EffectManager.cancelEffect(effect, serverLevel);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        double radius = 16 * Math.max(multiplier(entity), 1);
        AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), radius).forEach(other -> {
            if (!AbilityUtil.mayTarget(entity, other)) return;
            if (spared(other, sequence)) return;
            drip(entity, other, sequence);
            other.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.UNLUCK, entity), 1f);
        });
    }

    public static void drip(LivingEntity source, LivingEntity target, int sequence) {
        int amount = Math.max(10, unluck(sequence) / 10);
        AbilityUtil.addTargetLuckWithMin(source, target, -amount, (int) (-capForSequence(sequence) * 1.5));
    }

    private static boolean spared(LivingEntity other, int sequence) {
        if (!BeyonderData.isBeyonder(other)) return false;
        String pathway = BeyonderData.getPathway(other);
        int otherSeq = BeyonderData.getSequence(other);
        if (sequence <= 2 && otherSeq == 1) return false;
        if ("wheel_of_fortune".equals(pathway) && otherSeq <= 2) return true;
        return "darkness".equals(pathway) && otherSeq + 1 < sequence;
    }

    private static int unluck(int sequence) {
        return switch (sequence) {
            case 4 -> 250;
            case 3 -> 500;
            case 2 -> 750;
            case 1 -> 1000;
            case 0 -> 1500;
            default -> 0;
        };
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 15);
    }
}
