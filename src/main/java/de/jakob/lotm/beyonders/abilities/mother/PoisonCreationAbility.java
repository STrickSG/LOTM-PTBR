package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.combat.TargetLock;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.ability_entities.TendrilEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.VectorUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

public class PoisonCreationAbility extends SelectableAbility {
    private static final int BLACK_POISON_SEQ = 5;
    private static final int CLOUD_TICKS = 20 * 6;
    private static final int SPREAD_TICKS = 30;
    private static final int THREAD_FADE = 8;

    public PoisonCreationAbility(String id) {
        super(id, 3, "poison");
        optimalDistance = 10.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 2, 3, 4));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3500f, 1330f, 670f, 330f, 260f, 130f, 80f));

        baseDamage = 5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 80;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.poison_creation.area", "ability.lotmcraft.poison_creation.threads"};
    }

    private static boolean isBlack(int seq) {
        return seq <= BLACK_POISON_SEQ;
    }

    private static int poisonAmplifier(int seq) {
        return seq >= 6 ? 1 : seq >= 4 ? 2 : seq >= 2 ? 3 : 4;
    }

    private static double cloudRadius(int seq) {
        return seq >= 6 ? 8 : seq == 5 ? 10 : seq == 4 ? 12 : seq == 3 ? 14 : seq == 2 ? 16 : seq == 1 ? 18 : 22;
    }

    private void afflict(LivingEntity caster, LivingEntity target, int seq, int ticks) {
        target.addEffect(new MobEffectInstance(MobEffects.POISON, ticks, poisonAmplifier(seq)), caster);
        if (isBlack(seq)) target.addEffect(new MobEffectInstance(MobEffects.WITHER, ticks, seq >= 3 ? 0 : 1), caster);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case 0 -> createPoisonArea(serverLevel, entity);
            case 1 -> createPoisonThreads(serverLevel, entity);
        }
    }

    private void createPoisonThreads(ServerLevel level, LivingEntity entity) {
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        boolean black = isBlack(seq);
        LivingEntity target = AbilityUtil.getTargetEntity(entity, baseDistance, 2);
        Vec3 aim = target != null ? target.position().add(0, target.getBbHeight() * .5, 0) : AbilityUtil.getTargetLocation(entity, 16, 1.4f);
        Vec3 look = entity.getLookAngle().normalize();

        level.playSound(null, entity.blockPosition(), SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS, 1.2f, 0.5f);
        level.playSound(null, entity.blockPosition(), SoundEvents.SPIDER_AMBIENT, SoundSource.PLAYERS, 0.8f, 1.6f);

        int longest = 0;
        for (int i = 0; i < 6; i++) {
            Vec3 anchor = VectorUtil.getRelativePosition(entity.getEyePosition(), look, random.nextDouble(-1.2, -.2),
                    (i - 2.5) * .9 + random.nextDouble(-.3, .3), random.nextDouble(-.6, 1.4));
            int reach = Math.max(3, (int) Math.ceil(anchor.distanceTo(aim) / 2.2));
            longest = Math.max(longest, reach);
            TendrilEntity.spawn(level, black ? TendrilEntity.Kind.POISON_BLACK : TendrilEntity.Kind.POISON, anchor, target, aim,
                    reach, reach + 18 + THREAD_FADE, THREAD_FADE, 0, .022f + random.nextFloat() * .01f);
        }

        if (target == null) return;
        TargetLock.drop(entity, target, ServerScheduler.scheduleDelayed(longest, () -> {
            if (!target.isAlive()) return;
            afflict(entity, target, seq, 20 * 8);
            FxHandler.playOnBody(level, black ? "poison_threads_hit_black" : "poison_threads_hit", target);
            level.playSound(null, target.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.2f, 0.6f);
        }, level, () -> AbilityUtil.getTimeInArea(entity, new Location(target.position(), level))));
    }

    private void createPoisonArea(ServerLevel level, LivingEntity entity) {
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        boolean black = isBlack(seq);
        double radius = cloudRadius(seq);
        Vec3 center = entity.position().add(0, 0.1, 0);

        UUID cloud = FxHandler.playCancellable(level, black ? "poison_cloud_black" : "poison_cloud", center, radius / 5);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 1.4f, 0.5f);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.2f, 0.4f);

        float damage = baseDamage;
        int[] elapsed = {0};
        AtomicReference<UUID> task = new AtomicReference<>();
        task.set(ServerScheduler.scheduleForDuration(0, 10, CLOUD_TICKS, () -> {
            elapsed[0] += 10;
            Location here = new Location(center, level);
            double current = Math.min(radius, 1 + (radius - 1) * elapsed[0] / (double) SPREAD_TICKS);

            if (InteractionHandler.isInteractionPossible(here, "burning", seq)) {
                FxHandler.cancel(level, cloud);
                FxHandler.play(level, "explosion", center, current / 3);
                AbilityUtil.damageNearbyEntities(level, entity, current + 1, ModDamageTypes.FIRE, damage, center, true, false, true, 0);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.4f, 0.8f);
                ServerScheduler.cancel(task.get());
                return;
            }
            if (InteractionHandler.isInteractionPossible(here, "purification", seq)) {
                FxHandler.cancel(level, cloud);
                ServerScheduler.cancel(task.get());
                return;
            }

            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, center, current)) {
                afflict(entity, target, seq, 20 * 5);
            }
        }, null, level, () -> AbilityUtil.getTimeInArea(entity, new Location(center, level))));
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 16)) return -1;
        return npcPick(entity, 0, 1);
    }
}
