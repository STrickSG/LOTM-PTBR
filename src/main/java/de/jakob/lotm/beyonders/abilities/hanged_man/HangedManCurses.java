package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.EntityCleanup;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class HangedManCurses {

    public enum Kind {SHADOW, FLESH, PROFANE}

    private static final Map<UUID, Long> GRABBED_SHADOWS = EntityCleanup.track(new ConcurrentHashMap<>());
    private static final Map<UUID, Long> HEAL_BLOCKED = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> PROFANE_STACKS = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> ACTIVE = new ConcurrentHashMap<>();
    private static final Map<UUID, Runnable> CLEANUP = new ConcurrentHashMap<>();
    private static final Random RANDOM = new Random();

    private HangedManCurses() {
    }

    public static void markShadowGrabbed(LivingEntity target, long until) {
        GRABBED_SHADOWS.put(target.getUUID(), until);
    }

    public static boolean isShadowGrabbed(LivingEntity target, long now) {
        Long until = GRABBED_SHADOWS.get(target.getUUID());
        return until != null && until > now;
    }

    public static void onAbilityUsed(LivingEntity entity) {
        PROFANE_STACKS.computeIfPresent(entity.getUUID(), (id, stacks) -> Math.min(20, stacks + 1));
    }

    public static boolean isHealBlocked(LivingEntity entity, long now) {
        Long until = HEAL_BLOCKED.get(entity.getUUID());
        return until != null && until > now;
    }

    @Nullable
    public static LivingEntity bloodTarget(ServerLevel level, Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (!stack.is(ModItems.BLOOD)) continue;
            String owner = stack.getOrDefault(ModDataComponents.BLOOD_OWNER, "");
            if (owner.isEmpty()) continue;
            try {
                Entity entity = level.getEntity(UUID.fromString(owner));
                if (entity instanceof LivingEntity living && living.isAlive()) return living;
            } catch (IllegalArgumentException ignored) {
            }
        }
        return null;
    }

    public static void consumeBlood(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.is(ModItems.BLOOD)) {
                stack.consume(1, player);
                return;
            }
        }
    }

    public static void curse(ServerLevel level, LivingEntity caster, LivingEntity target, Kind kind, int durationTicks, float damage, int casterSeq) {
        end(target.getUUID());

        boolean shadow = kind != Kind.FLESH;
        FxHandler.play(level, kind == Kind.PROFANE ? "profane_words" : shadow ? "shadow_curse_cast" : "flesh_curse_cast", caster.position(), 1);
        HangedManUtil.playLine(level, shadow ? "shadow_bolt_puff" : "blood_bolt_puff",
                caster.position().add(0, caster.getBbHeight() * 0.6, 0), target.position().add(0, target.getBbHeight() * 0.6, 0),
                (int) Math.min(24, Math.max(4, caster.distanceTo(target) * 1.2)), 1);
        level.playSound(null, target.blockPosition(), shadow ? SoundEvents.SCULK_SHRIEKER_SHRIEK : SoundEvents.SLIME_SQUISH,
                SoundSource.HOSTILE, 0.6f, shadow ? 0.5f : 0.4f);
        UUID mark = FxHandler.playAtFeet(level, kind == Kind.PROFANE ? "profane_curse_mark" : shadow ? "shadow_curse_mark" : "flesh_curse_mark", target);
        if (kind != Kind.SHADOW) HEAL_BLOCKED.put(target.getUUID(), level.getGameTime() + durationTicks);
        if (kind == Kind.PROFANE) PROFANE_STACKS.put(target.getUUID(), 0);

        UUID targetId = target.getUUID();
        Runnable cleanup = () -> {
            FxHandler.cancelOnEntity(level, mark);
            HEAL_BLOCKED.remove(targetId);
            PROFANE_STACKS.remove(targetId);
        };
        UUID id = ServerScheduler.scheduleForDuration(20, 40, durationTicks, () -> {
            if (!target.isAlive() || InteractionHandler.isInteractionPossibleForEntity(new Location(target.position(), target.level()), "cleansing", casterSeq, caster)) {
                end(targetId);
                return;
            }
            tick(level, caster, target, kind, damage);
        }, () -> end(targetId), level);
        ACTIVE.put(targetId, id);
        CLEANUP.put(targetId, cleanup);
    }

    public static void end(UUID target) {
        UUID task = ACTIVE.remove(target);
        if (task != null) ServerScheduler.cancel(task);
        Runnable cleanup = CLEANUP.remove(target);
        if (cleanup != null) cleanup.run();
    }

    private static void tick(ServerLevel level, LivingEntity caster, LivingEntity target, Kind kind, float damage) {
        if (kind == Kind.PROFANE) {
            int stacks = PROFANE_STACKS.getOrDefault(target.getUUID(), 0);
            target.hurt(ModDamageTypes.source(level, ModDamageTypes.DEGENERATION, caster), damage * (1f + 0.5f * stacks));
            target.invulnerableTime = 0;
            HangedManUtil.addDepravity(level, target, 4f + stacks);
            FxHandler.playAtFeet(level, "shadow_curse_pulse", target);
            return;
        }
        if (kind == Kind.SHADOW) {
            switch (RANDOM.nextInt(3)) {
                case 0 -> {
                    target.hurt(ModDamageTypes.source(level, ModDamageTypes.CURSE, caster), damage);
                    target.invulnerableTime = 0;
                    FxHandler.playAtFeet(level, "shadow_curse_pulse", target);
                }
                case 1 -> {
                    HangedManUtil.chill(target, 50, 2);
                    HangedManUtil.degenerate(target, 60, 1);
                }
                default -> {
                    target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
                    target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0));
                }
            }
        } else {
            target.hurt(ModDamageTypes.source(level, ModDamageTypes.CURSE, caster), damage * (0.6f + RANDOM.nextFloat() * 0.6f));
            target.invulnerableTime = 0;
            FxHandler.play(level, "flesh_bullet_impact", target.position().add(0, target.getBbHeight() * 0.6, 0), 1.2);
            switch (RANDOM.nextInt(3)) {
                case 0 -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1));
                case 1 -> target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
                default -> target.addEffect(new MobEffectInstance(MobEffects.HUNGER, 80, 2));
            }
            if (caster.isAlive()) HangedManUtil.addReserve(caster, 1f);
        }
    }
}
