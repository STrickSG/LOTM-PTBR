package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class BlasphemerDieAbility extends Ability {

    private static final double RANGE = 10;

    public BlasphemerDieAbility(String id) {
        super(id, 40f, "words");
        optimalDistance = 6.0f;
        baseDamage = 27.3f;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 2000;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        float damage = baseDamage;
        Component shout = Component.translatable("ability.lotmcraft.blasphemer_die.shout").withColor(0xC8243A);
        for (ServerPlayer listener : serverLevel.players()) {
            if (listener.distanceToSqr(entity) < 48 * 48) AbilityUtil.sendChat(listener, shout);
        }
        FxHandler.play(serverLevel, "blasphemer_die", entity.position(), 1);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2f, 0.4f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.8f, 0.6f);
        ToggleAbility mythical = LOTMCraft.abilityHandler.getById("mythical_creature_form_ability") instanceof ToggleAbility toggle ? toggle : null;
        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), RANGE)) {
            if (!AbilityUtil.mayTarget(entity, target)) continue;
            FxHandler.playAtFeet(serverLevel, "soul_sink", target);
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 20 * 8, 3));
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 6, 0));
            if (mythical != null && BeyonderData.isBeyonder(target) && BeyonderData.getSequence(target) >= 4) {
                mythical.forceCancel(serverLevel, target);
            }
            if (target instanceof ServerPlayer player) {
                player.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(0.15f, player);
            }
            ServerScheduler.scheduleForDuration(0, 20, 80, () -> {
                if (!target.isAlive()) return;
                target.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.DEGENERATION, entity), damage * 0.25f + target.getMaxHealth() * 0.05f);
                target.invulnerableTime = 0;
            }, serverLevel);
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 10);
    }
}
