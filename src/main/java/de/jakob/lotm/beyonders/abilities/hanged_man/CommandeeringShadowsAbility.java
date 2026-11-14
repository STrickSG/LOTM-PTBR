package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.RisenShadowEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class CommandeeringShadowsAbility extends Ability {

    public CommandeeringShadowsAbility(String id) {
        super(id, 18f, "shadow");
        optimalDistance = 12.0f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 140;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 24, 1.4f);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.hanged_man.no_target").withColor(HangedManUtil.SHADOW_COLOR));
            return;
        }
        if (random.nextDouble() < AbilityUtil.getSequenceFailureChance(entity, target)) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.commandeering_shadows.resisted").withColor(HangedManUtil.SHADOW_COLOR));
            return;
        }
        RisenShadowEntity shadow = new RisenShadowEntity(ModEntities.RISEN_SHADOW.get(), serverLevel);
        shadow.moveTo(target.getX(), target.getY(), target.getZ(), target.getYRot(), 0);
        shadow.bindTo(target);
        serverLevel.addFreshEntity(shadow);
        FxHandler.play(serverLevel, "shadow_grasp", target.position(), Math.max(1.0, target.getBbWidth() / 0.6 * 0.8));
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 0.8f, 1.3f);
        HangedManCurses.markShadowGrabbed(target, serverLevel.getGameTime() + 20 * 30);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 24);
    }
}
