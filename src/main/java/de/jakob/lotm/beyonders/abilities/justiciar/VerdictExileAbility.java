package de.jakob.lotm.beyonders.abilities.justiciar;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

import java.util.HashMap;
import java.util.Map;

public class VerdictExileAbility extends Ability {

    public VerdictExileAbility(String id) {
        super(id, 12f, "exile");
        interactionRadius = 25;
        hasOptimalDistance = false;
        postsUsedAbilityEventManually = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("justiciar", 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 200;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        ServerLevel serverLevel = (ServerLevel) level;

        LivingEntity target = AbilityUtil.getTargetEntity(entity, (int) (25 * multiplier(entity)), 1.4f);
        if (target == null) {
            if (entity instanceof ServerPlayer sp) {
                AbilityUtil.sendActionBar(sp, Component.translatable("ability.lotmcraft.verdict_exile.no_target").withStyle(ChatFormatting.RED));
            }
            return;
        }

        Vec3 awayDir = target.position().subtract(entity.position()).multiply(1, 0, 1).normalize();
        if (awayDir.lengthSqr() == 0) {
            awayDir = entity.getLookAngle().multiply(1, 0, 1).normalize();
        }

        double tpUpDistance = 15.0 * (int) Math.max(multiplier(entity) / 2, 1);
        double tpAwayDistance = 10.0 * (int) Math.max(multiplier(entity) / 2, 1);
        double pushHorizontal = 2.0 * (int) Math.max(multiplier(entity) / 2, 1);
        double pushVertical = 1.5 * (int) Math.max(multiplier(entity) / 2, 1);

        spawnCastEffect(serverLevel, entity, target);

        Vec3 finalAwayDir = awayDir;
        ServerScheduler.scheduleDelayed(8, () -> {
            Vec3 targetPosBefore = target.position();

            target.teleportTo(
                    target.getX() + (finalAwayDir.x * tpAwayDistance),
                    target.getY() + tpUpDistance,
                    target.getZ() + (finalAwayDir.z * tpAwayDistance)
            );
            target.setDeltaMovement(finalAwayDir.x * pushHorizontal, pushVertical, finalAwayDir.z * pushHorizontal);
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, (int) (200 * multiplier(entity)), 0, false, false));

            serverLevel.playSound(null, BlockPos.containing(target.position()), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.5f, 0.5f);
            serverLevel.playSound(null, BlockPos.containing(target.position()), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1.0f, 1.4f);

            FxHandler.playBeam(serverLevel, "verdict_trail", targetPosBefore.add(0, 1, 0), target.position().add(0, 1, 0));
            FxHandler.playAtFeet(serverLevel, "verdict_ascend", target);
        }, serverLevel);

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, entity.position(), entity, this, interactionFlags, 25, 20 * 2));
    }

    private void spawnCastEffect(ServerLevel level, LivingEntity caster, LivingEntity target) {
        Vec3 origin = caster.getEyePosition();

        level.playSound(null, BlockPos.containing(origin), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 2.0f, 1.1f);
        level.playSound(null, BlockPos.containing(origin), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8f, 0.4f);

        FxHandler.play(level, "verdict_cast", origin, 1, FxHandler.facing(caster, 0));
        FxHandler.playAtFeet(level, "verdict_seal", target);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 25) && (NPCAI.shouldEscape(entity) || NPCAI.outnumbered(entity));
    }

    @Override
    public float getNPCPriority(LivingEntity entity) {
        return 3f;
    }
}