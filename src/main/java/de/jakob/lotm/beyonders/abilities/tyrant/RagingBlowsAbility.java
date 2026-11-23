package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.VectorUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class RagingBlowsAbility extends Ability {
    private static final int CHARGE_TICKS = 60;
    private static final int DEFAULT_BLOWS = 9;
    private static final int MIN_BLOWS = 3;
    private static final int RAGE_PER_BLOW = 10;
    private static final float CHARGE_BONUS = 1.5f;

    public RagingBlowsAbility(String id) {
        super(id, 1.2f);
        optimalDistance = 2.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 1, 2, 2, 3, 3, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(800f, 700f, 600f, 400f, 300f, 200f, 100f, 50f, 25f));

        baseDamage = 5f;
        isHoldable(CHARGE_TICKS);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 8));
    }

    @Override
    public float getSpiritualityCost() {
        return 14;
    }

    @Override
    public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
        if (entity instanceof Player && !entity.level().isClientSide && RageHandler.hasRage(entity) && RageHandler.get(entity) < RageHandler.RAGING_BLOW_MIN) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.raging_blows.no_rage").withColor(0xFFb33a1e));
            return false;
        }
        return super.canUse(entity, hasToHaveAbility, doesConsumeSpirituality, isCopied);
    }

    @Override
    public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (RageHandler.hasRage(entity) && RageHandler.get(entity) < RageHandler.RAGING_BLOW_MIN) {
            if (ticks % 10 == 0) AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.raging_blows.no_rage").withColor(0xFFb33a1e));
            return;
        }
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 6, 1, false, false, false));
        if (ticks % 10 == 0 && ticks < holdTime) {
            level.playSound(null, entity.blockPosition(), SoundEvents.RAVAGER_STEP, entity.getSoundSource(), 0.8f, 0.6f + ticks / (float) holdTime * 0.8f);
        }
        if (ticks == holdTime) {
            level.playSound(null, entity.blockPosition(), SoundEvents.RAVAGER_ROAR, entity.getSoundSource(), 1.0f, 1.2f);
            FxHandler.playAtFeet(level, "mighty_blow", entity);
        }
    }

    @Override
    public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (RageHandler.hasRage(entity) && RageHandler.get(entity) < RageHandler.RAGING_BLOW_MIN) return;
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        float cost = dynamicSpirituality.get(Math.max(0, Math.min(sequence, dynamicSpirituality.size() - 1)));
        if (entity instanceof Player player && !player.isCreative()) {
            if (BeyonderData.getSpirituality(entity) < cost) return;
            BeyonderData.reduceSpirituality(entity, cost);
        }
        float charge = Math.min(ticks, holdTime) / (float) Math.max(1, holdTime);
        int blows = DEFAULT_BLOWS;
        float damage = baseDamage * (float) multiplier(entity) * (1f + charge * CHARGE_BONUS);
        if (RageHandler.hasRage(entity)) {
            int rage = RageHandler.consume(entity);
            blows = MIN_BLOWS + rage / RAGE_PER_BLOW;
            damage *= 1f + rage / (float) RageHandler.MAX;
        }
        RageHandler.suppress(entity, 6 * blows + 10);
        AbilityCooldownComponent cooldowns = entity.getData(ModAttachments.COOLDOWN_COMPONENT);
        cooldowns.setCooldown(getId(), getCooldown(sequence));
        AbilityCooldownComponent.syncToClient(entity);
        unleash(level, entity, blows, damage);
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide || entity instanceof Player) return;
        unleash((ServerLevel) level, entity, DEFAULT_BLOWS, baseDamage);
    }

    private void unleash(ServerLevel level, LivingEntity entity, int blows, float damage) {
        ServerScheduler.scheduleForDuration(0, 6, 6 * blows, () -> {
            Vec3 pos = VectorUtil.getRelativePosition(entity.getEyePosition(), entity.getLookAngle().normalize(), random.nextDouble(1, 2), random.nextDouble(-1.5, 1.5), random.nextDouble(-.5, .5));
            FxHandler.play(level, "raging_blow", pos, 0.9 + random.nextDouble() * 0.3, FxHandler.facing(entity, random.nextFloat() * 30 - 15));

            level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_STRONG, entity.getSoundSource(), 1.2f, 0.7f + random.nextFloat() * 0.2f);
            level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), entity.getSoundSource(), .5f, 1.5f);

            AbilityUtil.damageNearbyEntities(level, entity, 2.75f, ModDamageTypes.IMPACT, damage, pos, true, false);
        }, null, level, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level)));
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 3.5);
    }
}
