package de.jakob.lotm.beyonders.abilities.demoness;

import net.minecraft.core.BlockPos;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorClones;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorWorld;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class MirrorMazeAbility extends Ability {

    public MirrorMazeAbility(String id) {
        super(id, 40);
        optimalDistance = 12;
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(15, 20, 25, 30, 40));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(9000f, 4500f, 2800f, 1900f, 1500f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1500;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 28, 1.5f);
        if (target == null) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_maze.no_target");
            return;
        }
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        if (DemonessUtil.outclasses(sequence, target) || MirrorWorld.isMirrorWorld(target.level())) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_maze.resisted");
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1f, 1.5f);
            return;
        }
        int panels = sequence <= 2 ? 12 : sequence <= 3 ? 10 : 8;
        double resistance = AbilityUtil.getSequenceResistanceFactor(sequence, DemonessUtil.sequenceOf(target));
        int ticks = (int) (20 * 45 * (1 - resistance * 0.6));
        MirrorClones.shatter(serverLevel, target.position().add(0, target.getBbHeight() * 0.5, 0), 1f);
        if (MirrorWorld.trapInMaze(target, ticks, panels)) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_maze.cast", target.getName(), ticks / 20);
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.worthy(entity, 24) && NPCAI.canSee(entity);
    }
}
