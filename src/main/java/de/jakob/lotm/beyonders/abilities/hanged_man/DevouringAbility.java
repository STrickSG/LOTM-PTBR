package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.hanged_man.grazing.GrazedSoul;
import de.jakob.lotm.beyonders.abilities.hanged_man.grazing.GrazingHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

public class DevouringAbility extends Ability {

    public static final int DURATION = 70;
    private static final ResourceLocation SHRINK = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "devoured_shrink");
    private static final Set<UUID> DEVOURED = ConcurrentHashMap.newKeySet();

    public DevouringAbility(String id) {
        super(id, 14f, "flesh");
        optimalDistance = 3.0f;
        baseDamage = 1.05f;
    }

    public static boolean consumeDevoured(LivingEntity entity) {
        return DEVOURED.remove(entity.getUUID());
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 60;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (HangedManUtil.data(entity).getDevouring() >= 0) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 5, 1.2f);
        if (target == null || HangedManUtil.data(target).getDevouredBy() >= 0) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.hanged_man.no_target").withColor(HangedManUtil.FLESH_COLOR));
            return;
        }
        float damage = baseDamage;
        GrazedSoul soul = HangedManUtil.isHangedMan(entity, 5) ? GrazingHandler.soulOf(target) : null;
        long start = serverLevel.getGameTime();
        bind(entity, target, start);

        UUID engulf = FxHandler.playAtFeet(serverLevel, "devour_engulf", target);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS, 1.6f, 0.35f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_TENDRIL_CLICKS, SoundSource.PLAYERS, 1.4f, 0.5f);

        AtomicReference<UUID> task = new AtomicReference<>();
        int[] elapsed = {0};
        Runnable cleanup = () -> {
            FxHandler.cancelOnEntity(serverLevel, engulf);
            unbind(entity, target);
        };
        task.set(ServerScheduler.scheduleForDuration(0, 1, DURATION, () -> {
            elapsed[0]++;
            if (!entity.isAlive() || entity.distanceToSqr(target) > 100 || HangedManUtil.data(entity).getForm() != HangedManComponent.FORM_NORMAL) {
                cleanup.run();
                ServerScheduler.cancel(task.get());
                return;
            }
            if (!target.isAlive()) {
                cleanup.run();
                ServerScheduler.cancel(task.get());
                absorb(serverLevel, entity, target, soul);
                return;
            }
            float progress = elapsed[0] / (float) DURATION;
            pull(entity, target, progress);
            if (elapsed[0] % 5 == 0) shrink(target, progress);
            if (elapsed[0] % 10 == 0) {
                DEVOURED.add(target.getUUID());
                if (soul != null) GrazingHandler.markSwallowed(target);
                boolean hurt = HangedManUtil.fleshHit(serverLevel, entity, target, damage * (0.8f + progress));
                if (target.isAlive()) {
                    DEVOURED.remove(target.getUUID());
                    GrazingHandler.consumeSwallowed(target);
                }
                if (hurt) {
                    target.invulnerableTime = 0;
                    HangedManUtil.addReserve(entity, 2.5f);
                }
                serverLevel.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8f + progress, 0.5f);
                serverLevel.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.6f + progress, 0.6f + progress * 0.4f);
            }
        }, () -> {
            cleanup.run();
            if (!target.isAlive()) {
                absorb(serverLevel, entity, target, soul);
            } else if (target.getHealth() <= target.getMaxHealth() * 0.15f) {
                DEVOURED.add(target.getUUID());
                if (soul != null) GrazingHandler.markSwallowed(target);
                target.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.CORROSION, entity), Float.MAX_VALUE);
                if (target.isAlive()) target.kill();
                absorb(serverLevel, entity, target, soul);
            } else {
                Vec3 push = target.position().subtract(entity.position()).normalize().scale(1.2);
                target.push(push.x, 0.4, push.z);
                target.hurtMarked = true;
                FxHandler.play(serverLevel, "flesh_bullet_impact", target.position().add(0, target.getBbHeight() * 0.5, 0), 2);
            }
        }, serverLevel));
    }

    private static void bind(LivingEntity devourer, LivingEntity target, long start) {
        HangedManComponent own = HangedManUtil.data(devourer);
        own.setDevour(-1, target.getId(), start);
        own.sync(devourer);
        HangedManComponent prey = HangedManUtil.data(target);
        prey.setDevour(devourer.getId(), -1, start);
        prey.sync(target);
    }

    private static void unbind(LivingEntity devourer, LivingEntity target) {
        HangedManComponent own = HangedManUtil.data(devourer);
        own.setDevour(-1, -1, 0);
        own.sync(devourer);
        HangedManComponent prey = HangedManUtil.data(target);
        prey.setDevour(-1, -1, 0);
        prey.sync(target);
        AttributeInstance scale = target.getAttribute(Attributes.SCALE);
        if (scale != null) scale.removeModifier(SHRINK);
    }

    private static void pull(LivingEntity devourer, LivingEntity target, float progress) {
        Vec3 look = devourer.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1.0E-4) flat = new Vec3(0, 0, 1);
        flat = flat.normalize();
        double reach = 2.4 - 1.7 * progress;
        Vec3 anchor = devourer.position().add(flat.scale(reach)).add(0, devourer.getBbHeight() * 0.25 * progress, 0);
        Vec3 next = target.position().lerp(anchor, 0.12 + 0.1 * progress);
        target.teleportTo(next.x, next.y, next.z);
        target.setDeltaMovement(Vec3.ZERO);
        target.hurtMarked = true;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 3, 9, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.JUMP, 3, 128, false, false));
    }

    private static void shrink(LivingEntity target, float progress) {
        AttributeInstance scale = target.getAttribute(Attributes.SCALE);
        if (scale == null) return;
        scale.removeModifier(SHRINK);
        scale.addTransientModifier(new AttributeModifier(SHRINK, -0.6 * progress, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void absorb(ServerLevel level, LivingEntity devourer, LivingEntity victim, GrazedSoul soul) {
        FxHandler.play(level, "blood_melt", victim.position(), Math.max(0.5, victim.getBbHeight() / 1.8));
        FxHandler.play(level, "devour_absorb", devourer.position(), FxHandler.bodyScale(devourer));
        level.playSound(null, devourer.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.6f, 0.4f);
        level.playSound(null, devourer.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.8f, 0.4f);
        HangedManUtil.addReserve(devourer, Math.min(30f, 10f + victim.getMaxHealth() * 0.4f));
        devourer.heal(6f);
        if (soul != null && devourer instanceof ServerPlayer player) {
            FxHandler.play(level, "soul_swallow", devourer.position(), FxHandler.bodyScale(devourer));
            GrazingHandler.addSoul(player, soul);
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 5);
    }

    @Override
    public float getNPCPriority(LivingEntity entity) {
        return NPCAI.health(entity) < 0.6f ? 2f : 1f;
    }
}
