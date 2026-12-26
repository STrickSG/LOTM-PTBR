package de.jakob.lotm.beyonders.abilities.justiciar;

import de.jakob.lotm.entity.goals.NPCAI;
import com.google.common.util.concurrent.AtomicDouble;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.HashMap;

public class ExecutionAbility extends Ability {

    public ExecutionAbility(String id) {
        super(id, 30f, "execution");
        interactionRadius = 20;
        hasOptimalDistance = false;
        canBeShared = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("justiciar", 4));
    }

    @Override
    public float getSpiritualityCost() {
        return 1200;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity caster) {
        if (level.isClientSide) return;
        ServerLevel serverLevel = (ServerLevel) level;
        LivingEntity target = AbilityUtil.getTargetEntity(caster, (int) (20 * multiplier(caster)), 1.5f);

        if (target == null) {
            if (caster instanceof ServerPlayer player) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.execution.no_target")
                        .withStyle(ChatFormatting.RED));
            }
            return;
        }

        int targetSeq = BeyonderData.getSequence(target);
        int seq = BeyonderData.getSequence(caster);

        double failChance = 0;
        if (targetSeq < seq) {
            failChance = 1;
        } else if (targetSeq == seq) {
            failChance = 0.85f;
        } else if (Math.abs(targetSeq - seq) <= 2) {
            failChance = 0.7;
        } else {
            failChance = 0.25;
        }

        if (random.nextDouble() < failChance) {
            if (caster instanceof ServerPlayer player) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.execution.verdict_failed")
                        .withStyle(ChatFormatting.RED));
            }
            return;
        }

        playGuillotineAnimation(serverLevel, target, caster);
    }

    public static void playGuillotineAnimation(ServerLevel serverLevel, LivingEntity target, LivingEntity caster) {
        final double tx = target.getX();
        final double ty = target.getY();
        final double tz = target.getZ();

        serverLevel.playSound(null, tx, ty, tz, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2f, 0.5f);
        serverLevel.playSound(null, tx, ty, tz, SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.4f, 1.8f);

        ServerScheduler.scheduleForDuration(0, 1, 40,
                () -> {
                    target.setOnGround(true);
                    Vec3 pos = target.position();
                    target.setDeltaMovement(Vec3.ZERO);
                    target.hurtMarked = true;
                    target.teleportTo(pos.x, pos.y, pos.z);
                });

        Vec3 towardsCaster = caster != null && caster != target ? caster.position().subtract(target.position()) : target.getLookAngle();
        FxHandler.play(serverLevel, "execution_guillotine", target.position(), FxHandler.bodyScale(target), FxHandler.yawTowards(towardsCaster));

        AtomicDouble bladeY = new AtomicDouble(ty + 8.0);

        ServerScheduler.scheduleForDuration(0, 1, 40,
                () -> {
                    double by = bladeY.get();
                    bladeY.addAndGet(-0.2);

                    if (by < ty + 6.0 && by > ty + 1.0) {
                        serverLevel.playSound(null, tx, by, tz,
                                SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.3f, 0.6f + (float)((ty + 8.0 - by) / 8.0) * 0.8f);
                    }
                },
                () -> {
                    serverLevel.playSound(null, tx, ty, tz,
                            SoundEvents.IRON_GOLEM_DEATH, SoundSource.PLAYERS, 1.5f, 0.6f);
                    serverLevel.playSound(null, tx, ty, tz,
                            SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.8f, 1.4f);
                    serverLevel.playSound(null, tx, ty, tz,
                            SoundEvents.WITHER_DEATH, SoundSource.PLAYERS, 0.5f, 1.6f);

                    LawAbility.SOLACE_KILLED.add(target.getUUID());
                    if (target instanceof ServerPlayer) {
                        int targetSeq = BeyonderData.getSequence(target);
                        int seq = BeyonderData.getSequence(caster);
                        if (targetSeq > seq) {
                            target.hurt(serverLevel.damageSources().magic(), Float.MAX_VALUE);
                        } else {
                            target.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.BEYONDER_GENERIC, caster), 1);
                            target.setHealth(target.getHealth() - (target.getMaxHealth() * 0.7f));
                            target.hurtMarked = true;
                        }
                    } else {
                        target.kill();
                    }
                    ServerScheduler.scheduleDelayed(1, () -> LawAbility.SOLACE_KILLED.remove(target.getUUID()));
                },
                serverLevel
        );
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 20) && (NPCAI.targetHealth(entity) < 0.5f || NPCAI.worthy(entity));
    }

    @Override
    public float getNPCPriority(LivingEntity entity) {
        return NPCAI.targetHealth(entity) < 0.3f ? 3f : 1f;
    }
}