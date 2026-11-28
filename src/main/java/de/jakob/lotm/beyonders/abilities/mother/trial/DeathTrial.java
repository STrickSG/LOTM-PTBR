package de.jakob.lotm.beyonders.abilities.mother.trial;

import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.MurphysLawAbility;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.DeathTrialPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DeathTrial {

    public enum Kind {
        DEATH, LOSING_CONTROL, AUTHORITY;

        public static Kind byId(int id) {
            return values()[Math.max(0, Math.min(values().length - 1, id))];
        }
    }

    public static final int ROLL_TICKS = 34;
    public static final int RECOVERY_TICKS = 30;

    private static final float[] LIFE_TAKEN = {0f, 1f, 0.8f, 0.6f, 0.4f, 0.2f, 0f};
    private static final Map<UUID, Long> BUSY_UNTIL = new ConcurrentHashMap<>();
    private static final Random RANDOM = new Random();

    private DeathTrial() {
    }

    public static boolean isOnTrial(LivingEntity target) {
        Long until = BUSY_UNTIL.get(target.getUUID());
        return until != null && until > target.level().getGameTime();
    }

    public static boolean start(ServerLevel level, LivingEntity caster, LivingEntity target, Kind kind, int casterSeq) {
        if (target == caster || !target.isAlive() || target.isRemoved() || isOnTrial(target)) return false;
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) return false;
        // Only Death Authority can put a true god on trial.
        if (kind != Kind.AUTHORITY && BeyonderData.isBeyonder(target) && BeyonderData.getSequence(target) <= 0) return false;

        long now = level.getGameTime();
        BUSY_UNTIL.put(target.getUUID(), now + ROLL_TICKS + RECOVERY_TICKS);
        BUSY_UNTIL.values().removeIf(until -> until < now - 200);

        boolean destabilized = de.jakob.lotm.beyonders.abilities.demoness.common.Catastrophe.isDestabilized(target);
        int firstRoll = 1 + RANDOM.nextInt(6);
        int roll = MurphysLawAbility.applies(target) ? 6 : destabilized ? Math.min(firstRoll, 1 + RANDOM.nextInt(6)) : firstRoll;
        boolean shielded = !destabilized && isShielded(target, kind, casterSeq);
        float potency = destabilized ? 1f : potency(target, casterSeq);

        DeathTrialPacket packet = new DeathTrialPacket(target.getId(), target.getDisplayName().getString(), kind.ordinal(), roll + (shielded ? 10 : 0), ROLL_TICKS);
        if (caster instanceof ServerPlayer casterPlayer) PacketHandler.sendToPlayer(casterPlayer, packet);
        if (target instanceof ServerPlayer targetPlayer && targetPlayer != caster) PacketHandler.sendToPlayer(targetPlayer, packet);

        for (int i = 0; i < 5; i++) {
            int delay = i * 6;
            ServerScheduler.scheduleDelayed(delay, () -> {
                if (target.isAlive())
                    level.playSound(null, target.blockPosition(), SoundEvents.BONE_BLOCK_HIT, SoundSource.HOSTILE, 0.9f, 1.4f + RANDOM.nextFloat() * 0.4f);
            }, level);
        }
        if (caster instanceof ServerPlayer viewer) FxHandler.playAtHeadFor(viewer, kind == Kind.LOSING_CONTROL ? "trial_mark_madness" : "trial_mark", target);

        ServerScheduler.scheduleDelayed(ROLL_TICKS, () -> resolve(level, caster, target, kind, roll, shielded, potency), level,
                () -> AbilityUtil.getTimeInArea(target, new Location(target.position(), level)));
        return true;
    }

    private static boolean isShielded(LivingEntity target, Kind kind, int casterSeq) {
        if (!BeyonderData.isBeyonder(target)) return false;
        int targetSeq = BeyonderData.getSequence(target);
        return kind == Kind.AUTHORITY ? targetSeq <= 0 : targetSeq < casterSeq || AbilityUtil.isTargetSignificantlyStronger(casterSeq, targetSeq);
    }

    private static float potency(LivingEntity target, int casterSeq) {
        if (!BeyonderData.isBeyonder(target)) return 1f;
        int gap = BeyonderData.getSequence(target) - casterSeq;
        if (gap >= 0) return 1f;
        return gap == -1 ? 0.5f : gap == -2 ? 0.25f : 0.1f;
    }

    private static void resolve(ServerLevel level, LivingEntity caster, LivingEntity target, Kind kind, int roll, boolean shielded, float potency) {
        if (!target.isAlive() || target.isRemoved() || target.level() != level) return;

        if (kind == Kind.LOSING_CONTROL) {
            resolveSanity(level, caster, target, roll, shielded, potency);
            return;
        }

        boolean dies = kind == Kind.AUTHORITY ? roll < 6 : roll == 1;
        if (dies && !shielded) {
            kill(level, caster, target);
            return;
        }

        float taken = (dies ? 0.8f : (kind == Kind.AUTHORITY ? 0f : LIFE_TAKEN[roll])) * potency;
        if (taken <= 0) {
            spared(level, target);
            return;
        }

        DamageSource source = ModDamageTypes.source(level, ModDamageTypes.TRIAL_OF_DEATH, caster);
        target.setHealth(Math.max(1f, target.getHealth() * (1f - taken)));
        level.broadcastDamageEvent(target, source);
        FxHandler.playOnBody(level, "trial_wither", target);
        level.playSound(null, target.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.2f, 0.6f + (roll * 0.08f));
    }

    private static void kill(ServerLevel level, LivingEntity caster, LivingEntity target) {
        DamageSource source = ModDamageTypes.source(level, ModDamageTypes.TRIAL_OF_DEATH, caster);
        FxHandler.playOnBody(level, "trial_reap", target);
        level.playSound(null, target.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.4f, 0.5f);
        level.playSound(null, target.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.6f, 0.4f);
        level.broadcastDamageEvent(target, source);
        target.setHealth(0f);
        target.die(source);
    }

    private static void spared(ServerLevel level, LivingEntity target) {
        FxHandler.playOnBody(level, "trial_spared", target);
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.2f, 1.3f);
    }

    private static void resolveSanity(ServerLevel level, LivingEntity caster, LivingEntity target, int roll, boolean shielded, float potency) {
        if (roll == 6) {
            spared(level, target);
            return;
        }
        float taken = (roll == 1 && shielded ? 0.8f : LIFE_TAKEN[roll]) * potency;
        SanityComponent sanity = target.getData(ModAttachments.SANITY_COMPONENT);
        sanity.setSanityAndSync(sanity.getSanity() * (1f - taken), target);
        if (roll <= 3) {
            int amplifier = roll == 1 && !shielded ? 4 : 3 - roll + 1;
            target.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, 20 * (12 - roll * 2), amplifier, false, true, true), caster);
        }
        FxHandler.playAtHead(level, "trial_madness", target);
        level.playSound(null, target.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.6f, 0.5f);
        if (roll == 1 && !shielded)
            level.playSound(null, target.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 0.8f, 0.7f);
    }
}
