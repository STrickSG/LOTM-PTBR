package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.LightningStormAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Tornado;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.RingEffectManager;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

@EventBusSubscriber
public class MagnifyAbility extends SelectableAbility {

    private static final String DAMAGE_BUFF_TAG = "MAGNIFY_DAMAGE_BUFF";
    private static final String COOLDOWN_TAG    = "MAGNIFY_COOLDOWN";
    private static final String MAGNIFY_WEATHER_TAG = "MAGNIFY_WEATHER";
    private static final String EXECUTED_TAG = "MAGNIFY_EXECUTED";
    private static final String MAGNIFY_TAG = "MAGNIFY";

    private static final int    COOLDOWN_TICKS    = 100;  // 5s between uses

    private static final int    DAMAGE_BUFF_TICKS = 200;
    private static final double DAMAGE_MULTIPLIER = 2.0;

    private static final int PULL_RANGE    = 50;
    private static final double PULL_DISTANCE = 2.0;

    private static final List<Float> WOUND_PERCENT = new LinkedList<>(List.of(0.6f, 0.55f, 0.5f, 0.45f, 0.4f));

    private static final RandomSource RANDOM = RandomSource.create();

    public MagnifyAbility(String id) {
        super(id, 0);
        optimalDistance = 6.0f;
        hasDynamicCooldown = true;
        hasDynamicSpirituality = true;
        canBeShared = false;
        dynamicCooldown = new LinkedList<>(List.of(5, 7, 7, 9, 10));
        dynamicSpirituality = new LinkedList<>(List.of(6000f, 2000f, 1500f, 800f, 600f));
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[] {
                "ability.lotmcraft.magnify.damage",
                "ability.lotmcraft.magnify.grasp",
                "ability.lotmcraft.magnify.weather",
                "ability.lotmcraft.magnify.wounds",
                "ability.lotmcraft.magnify.execution",
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        long now = serverLevel.getGameTime();
        if (now < entity.getPersistentData().getLong(COOLDOWN_TAG)) {
            entity.sendSystemMessage(
                    Component.translatableWithFallback("lotmcraft.msg.magnify_ability.you_have_to_wait_between_consecutive", "You have to wait between consecutive uses.").withStyle(ChatFormatting.RED));
            if(entity instanceof ServerPlayer player) AbilityUtil.refund(player, this);
            return;
        }

        entity.getPersistentData().putLong(COOLDOWN_TAG, now + COOLDOWN_TICKS);
        entity.getPersistentData().putBoolean(MAGNIFY_TAG, true);

        switch (selectedAbility) {
            case 0 -> damage(serverLevel, entity);
            case 1 -> grasp(serverLevel, entity);
            case 2 -> weather(serverLevel, entity);
            case 3 -> wounds(serverLevel, entity);
            case 4 -> {
                if(entity instanceof ServerPlayer player) {
                    if (BeyonderData.getSpirituality(entity) >= BeyonderData.getMaxSpirituality(player)*0.75 && entity.getHealth() >= entity.getMaxHealth()*0.75) {
                        execution(serverLevel, player);
                    } else {
                        entity.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.magnify_ability.you_do_not_meet_the_requirements", "You do not meet the requirements to perform an execution (75%% HP and 75%% Spirituality).").withStyle(ChatFormatting.RED));
                        AbilityUtil.refund(player, this);
                    }
                }
            }
        }
    }

    private void execution(ServerLevel level, ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, 90, 3);
        if(target == null) {
            player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.magnify_ability.your_target_escaped_the_execution", "Your target escaped the execution").withStyle(ChatFormatting.RED));
            AbilityUtil.refund(player, this, false, true);
            return;
        }

        int playerSeq = BeyonderData.getSequence(player);
        int targetSeq = BeyonderData.isBeyonder(target) ? BeyonderData.getSequence(target) : 10;
        float damage = getDamage(targetSeq, playerSeq, target);

        startExecution(level, player, target, damage);
    }


    private void damage(ServerLevel level, LivingEntity entity) {
        long until = level.getGameTime() + DAMAGE_BUFF_TICKS;
        entity.getPersistentData().putLong(DAMAGE_BUFF_TAG, until);
        AtomicBoolean stop = new AtomicBoolean(false);
        entity.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.magnify_ability.your_damage_have_been_magnified", "Your damage have been magnified.").withStyle(ChatFormatting.DARK_GRAY));

        ServerScheduler.scheduleUntil(level, () -> {
            if(level.getGameTime() >= until) {
                stop.set(true);
            }
            if(BeyonderData.getSpirituality(entity) <= 0) stop.set(true);
            BeyonderData.reduceSpirituality(entity, this.dynamicSpirituality.get(BeyonderData.getSequence(entity))/20);
        },5, () -> {
            entity.getPersistentData().remove(MAGNIFY_TAG);
            entity.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.magnify_ability.your_damage_magnification_has_faded", "Your damage magnification has faded.").withStyle(ChatFormatting.DARK_GRAY));
        }, stop);

        level.sendParticles(ParticleTypes.CRIT,
                entity.getX(), entity.getY() + 1.2, entity.getZ(),
                30, 0.6, 0.6, 0.6, 0.1);
    }

    private void grasp(ServerLevel level, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, PULL_RANGE, 4);
        if (target == null) {

            AbilityUtil.sendActionBar(entity,
                    Component.translatableWithFallback("lotmcraft.msg.magnify_ability.no_entities_within_grasp", "No entities within grasp.").withColor(0xAA77FF));
            if(entity instanceof ServerPlayer player) AbilityUtil.refund(player, this, true, true);
            return;
        }
        if(cantMagnify(entity, target)) return;

        Vec3 look = entity.getLookAngle();
        Vec3 lookH = new Vec3(look.x, 0, look.z);
        if (lookH.lengthSqr() < 0.01) lookH = new Vec3(0, 0, 1);
        lookH = lookH.normalize();

        Vec3 dest = entity.position().add(lookH.scale(PULL_DISTANCE));
        target.teleportTo(dest.x, entity.getY(), dest.z);
        freezeInPlace(target);
        target.hurtMarked = true;

        level.sendParticles(ParticleTypes.CLOUD,
                target.getX(), target.getY() + 0.5, target.getZ(),
                16, 0.4, 0.4, 0.4, 0.1);
        if(entity instanceof ServerPlayer player) AbilityUtil.refund(player, this, true, false);
    }

    private void weather(ServerLevel level, LivingEntity entity) {
        RingEffectManager.createRingForAll(entity.position(), 3.2f, 22,
                0.12f, 0.0f, 0.18f, 1.0f, 0.10f, 0.85f, level);
        ParticleUtil.spawnSphereParticles(level, ModParticles.BLACK.get(),
                entity.position().add(0, 1, 0), 1.25f, 18);

        if (level.isRaining() || level.isThundering()) {
            entity.getPersistentData().putBoolean(MAGNIFY_WEATHER_TAG, true);
            try {
                new LightningStormAbility("magnify_weather_temp").onAbilityUse(level, entity);
            } finally {
                entity.getPersistentData().remove(MAGNIFY_WEATHER_TAG);
            }

            entity.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.magnify_ability.the_storm_have_been_magnified_into", "The storm have been magnified into a terrifying lightning storm.").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        Vec3 targetPos = AbilityUtil.getTargetLocation(entity, 25, 2, true);
        new Tornado().spawnCalamity(
                level,
                targetPos,
                (float) BeyonderData.getMultiplier(entity),
                BeyonderData.isGriefingEnabled(entity),
                entity
        );

        entity.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.magnify_ability.winds_have_been_magnified_into_a", "Winds have been magnified into a tornado.").withStyle(ChatFormatting.DARK_GRAY));

    }


    private void wounds(ServerLevel level, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 5, 3);
        if (target == null) return;
        if(cantMagnify(entity, target)) return;

        float lostHp = target.getMaxHealth() - target.getHealth();
        if (lostHp <= 0.1f) return;

        float damage = lostHp * WOUND_PERCENT.get(BeyonderData.getSequence(entity));
        target.setHealth(target.getHealth()-damage);
        target.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.magnify_ability.you_feel_your_injuries_worsen", "You feel your injuries worsen.").withStyle(ChatFormatting.DARK_GRAY));
        entity.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.magnify_ability.you_magnified_s_s_injuries", "You magnified %s's injuries.", target.getDisplayName().getString()).withStyle(ChatFormatting.DARK_GRAY));
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                12, 0.3, 0.3, 0.3, 0.1);
        if(entity instanceof ServerPlayer player) AbilityUtil.refund(player, this, true, false);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 4);
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (!(attacker instanceof LivingEntity entity)) return;

        long until = entity.getPersistentData().getLong(DAMAGE_BUFF_TAG);
        if (until <= 0) return;
        if (entity.level().getGameTime() >= until) return;

        event.setAmount(event.getAmount() * (float) DAMAGE_MULTIPLIER);
    }
    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent event) {
        Entity entity = event.getEntity();
        if(!(event instanceof EntityTeleportEvent.EnderPearl) && !(event instanceof EntityTeleportEvent.ChorusFruit))  return;
        if(entity.getPersistentData().contains(EXECUTED_TAG)) event.setCanceled(true);
    }

    public static boolean cantMagnify(LivingEntity entity, LivingEntity target) {
        if(!BeyonderData.isBeyonder(target)) return false;
        double chance = RANDOM.nextDouble();
        return (!(chance < BlackEmperorEloquenceAbility.calculateMultiplier(BeyonderData.getSequence(entity), BeyonderData.getSequence(target))));
    }

    private void freezeInPlace(LivingEntity target) {
        if (target instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setTarget(null);
            mob.setDeltaMovement(Vec3.ZERO);
            mob.hurtMarked = true;

            AtomicBoolean cancelled = new AtomicBoolean(false);
            int[] ticks = {60};
            Vec3 lockPos = target.position();

            ServerScheduler.scheduleUntil((ServerLevel) target.level(), () -> {
                ticks[0]--;
                if (ticks[0] <= 0 || !target.isAlive() || target.isRemoved()) {
                    cancelled.set(true);
                    return;
                }
                if (mob.position().distanceToSqr(lockPos) > 0.01) {
                    mob.teleportTo(lockPos.x, lockPos.y, lockPos.z);
                    mob.setDeltaMovement(Vec3.ZERO);
                    mob.hurtMarked = true;
                }
            }, 1, null, cancelled);

        } else {
            Vec3 lockPos = target.position();
            float lockYaw = target.getYRot();
            float lockPitch = target.getXRot();

            AtomicBoolean cancelled = new AtomicBoolean(false);
            int[] ticks = {60};

            ServerScheduler.scheduleUntil((ServerLevel) target.level(), () -> {
                ticks[0]--;
                if (ticks[0] <= 0 || !target.isAlive()) {
                    cancelled.set(true);
                    return;
                }
                target.teleportTo(lockPos.x, lockPos.y, lockPos.z);
                target.setYRot(lockYaw);
                target.setXRot(lockPitch);
                target.hurtMarked = true;
            }, 1, null, cancelled);
        }
    }

    private static float getDamage(int targetSeq, int playerSeq, LivingEntity target) {
        int seqGap = targetSeq - playerSeq;
        float percent;

        if (seqGap >= 2) {
            percent = 1.20f;
        } else if (seqGap == 1) {
            percent = 0.80f;
        } else if (seqGap == 0) {
            percent = 0.60f;
        } else if (seqGap == -1) {
            percent = 0.40f;
        } else {
            percent = 0.20f - (0.10f * (playerSeq - targetSeq));
            if (percent < 0.0f) percent = 0.0f;
        }
        if (playerSeq == 0 && targetSeq > 0) percent = 1.30f;
        if(targetSeq <= 0 && playerSeq > 0) percent = 0.0f;
        if(targetSeq <= 2 && playerSeq > 2) percent = 0.0f;
        return target.getMaxHealth() * percent;
    }

    private void startExecution(ServerLevel level, ServerPlayer player,
                                LivingEntity target, float damage) {
        freezeInPlace(target);
        target.getPersistentData().putUUID(EXECUTED_TAG, target.getUUID());
        RingEffectManager.createRingForAll(target.position(), 2.9f, 22,
                0.12f, 0.0f, 0.18f, 1.0f, 0.10f, 0.85f, level);
        ParticleUtil.spawnSphereParticles(level, ModParticles.BLACK.get(),
                target.position().add(0, 1, 0), 1.2f, 18);

        if (target instanceof ServerPlayer targetPlayer) {
            targetPlayer.addEffect(new MobEffectInstance(
                    MobEffects.DARKNESS, 40, 0, false, false, false));
        }

        level.playSound(null,
                target.getX(), target.getY(), target.getZ(),
                SoundEvents.BEACON_POWER_SELECT,
                SoundSource.PLAYERS, 1.0f, 0.5f);

        AtomicBoolean boomCancelled = new AtomicBoolean(false);
        Vec3 executionPos = target.position();
        int[] boomDelay = { 40 };

        ServerScheduler.scheduleUntil(level, () -> {
            boomDelay[0]--;
            if (boomDelay[0] > 0) return;

            if (!target.isAlive() || target.isRemoved()) {
                boomCancelled.set(true);
                return;
            }

            level.playSound(null,
                    target.getX(), target.getY(), target.getZ(),
                    SoundEvents.GENERIC_EXPLODE,
                    SoundSource.PLAYERS, 1.0f, 0.6f);
            List<LivingEntity> entities = AbilityUtil.getNearbyEntities(player, level, executionPos, 2).stream().filter(e -> e.getPersistentData().contains(EXECUTED_TAG)).toList();
            if(target.hurt(ModDamageTypes.source(level, ModDamageTypes.BEYONDER_GENERIC, player), 1) && entities.contains(target)) {
                float newHealth = target.getHealth() - damage;
                if (newHealth <= 0) {
                    target.setHealth(0);
                    target.die(ModDamageTypes.source(level, ModDamageTypes.BEYONDER_GENERIC, player));
                } else {
                    target.setHealth(newHealth);
                }
                BeyonderData.setSpirituality(player, BeyonderData.getMaxSpirituality(player)*0.25f);

                AbilityUtil.sendActionBar(player,
                        Component.translatableWithFallback("lotmcraft.msg.magnify_ability.execution_magnified", "Execution magnified.").withColor(0xAA77FF));
                player.getData(ModAttachments.COOLDOWN_COMPONENT.get()).setCooldown(this.getId(), 1200);
                player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.magnify_ability.after_performing_an_execution_you_can", "After performing an execution you can not use magnify for 1 minute").withStyle(ChatFormatting.GRAY));

            } else {
                player.sendSystemMessage(
                        Component.translatableWithFallback("lotmcraft.msg.magnify_ability.target_escaped", "Target escaped.").withStyle(ChatFormatting.RED));

                BeyonderData.setSpirituality(player, BeyonderData.getMaxSpirituality(player)*0.60f);

                AbilityUtil.sendActionBar(player,
                        Component.translatableWithFallback("lotmcraft.msg.magnify_ability.execution_magnified", "Execution magnified.").withColor(0xAA77FF));
                player.getData(ModAttachments.COOLDOWN_COMPONENT.get()).setCooldown(this.getId(), 1200);
                player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.magnify_ability.after_failing_an_execution_you_can", "After failing an execution you can not use magnify for 1 minute").withStyle(ChatFormatting.GRAY));
            }
            target.getPersistentData().remove(EXECUTED_TAG);
            if (target instanceof ServerPlayer targetPlayer) {
                targetPlayer.removeEffect(MobEffects.DARKNESS);
            }


            boomCancelled.set(true);
        }, 1, null, boomCancelled);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.hasTarget(entity)) return -1;
        if (NPCAI.within(entity, 5) && NPCAI.targetHealth(entity) < 0.35f && npcHasSub(entity, 4)) return 4;
        if (NPCAI.distance(entity) > 10 && NPCAI.canSee(entity) && NPCAI.chance(entity, 0.4f) && npcHasSub(entity, 1)) return 1;
        if (NPCAI.attack(entity, 25) && NPCAI.chance(entity, 0.5f) && npcHasSub(entity, 3)) return 3;
        return NPCAI.within(entity, 12) ? npcFirst(entity, 0) : -1;
    }
}