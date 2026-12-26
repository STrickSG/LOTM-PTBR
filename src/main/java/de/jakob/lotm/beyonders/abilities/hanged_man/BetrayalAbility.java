package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BetrayalAbility extends Ability {

    private static final int DURATION = 20 * 8;

    public BetrayalAbility(String id) {
        super(id, 30f, "degeneration");
        optimalDistance = 12.0f;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1500;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 32, 1.5f);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.hanged_man.no_target").withColor(0xC8243A));
            return;
        }
        FxHandler.playAtFeet(serverLevel, "betrayal", target);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 2f, 0.5f);

        if (HangedManUtil.depravity(target) >= 100f) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.betrayal.body", target.getDisplayName()).withColor(0xC8243A));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, DURATION, 2));
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, DURATION, 0));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DURATION, 1));
            ServerScheduler.scheduleForDuration(0, 20, DURATION, () -> {
                if (!target.isAlive()) return;
                target.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.DEGENERATION, target), Math.max(4f, target.getMaxHealth() * 0.06f));
                target.invulnerableTime = 0;
                target.swing(InteractionHand.MAIN_HAND);
            }, serverLevel);
            return;
        }

        List<Mob> followers = serverLevel.getEntitiesOfClass(Mob.class, target.getBoundingBox().inflate(48), mob -> mob.isAlive() && HangedManUtil.isFollower(target, mob));
        double weapon = target.getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (!target.getMainHandItem().isEmpty() && weapon > 1) {
            target.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.DEGENERATION, entity), (float) weapon);
            target.invulnerableTime = 0;
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, DURATION, 1));
        }
        ServerScheduler.scheduleForDuration(0, 10, DURATION, () -> {
            if (!target.isAlive()) return;
            for (Mob follower : followers) {
                if (follower.isAlive() && follower.getTarget() != target) follower.setTarget(target);
            }
        }, () -> followers.forEach(follower -> {
            if (follower.isAlive() && follower.getTarget() == target) follower.setTarget(null);
        }), serverLevel);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.betrayal.followers", target.getDisplayName(), followers.size()).withColor(0xC8243A));
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 32);
    }
}
