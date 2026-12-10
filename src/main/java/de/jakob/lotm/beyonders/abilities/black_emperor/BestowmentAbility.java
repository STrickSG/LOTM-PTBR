package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.RingEffectManager;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.*;

public class BestowmentAbility extends SelectableAbility {

    // How long the target is forced into each state.
    // Tweak these if you want the effects to last longer or shorter.
    private static final String ANXIOUS_UNTIL_KEY = "lotm_bestowment_anxious_until";
    private static final String SEALED_UNTIL_KEY = "lotm_bestowment_sealed_until";
    private static final String RASH_UNTIL_KEY = "lotm_bestowment_rash_until";
    private static final String SLUGGISH_NEXT_CAST_UNTIL_KEY = "lotm_bestowment_sluggish_next_cast_until";


    public BestowmentAbility(String id) {
        super(id, 0);
        optimalDistance = 8.0f;
        canBeCopied = false;
        canBeReplicated = false;
        hasDynamicSpirituality = true;
        hasDynamicCooldown = true;

        dynamicCooldown = new LinkedList<>(List.of(10, 13, 15, 20, 20));
        dynamicSpirituality = new LinkedList<>(List.of(4000f, 1600f, 1300f, 650f, 500f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("black_emperor", 4));
    }

    @Override
    public float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.bestowment.rash",
                "ability.lotmcraft.bestowment.sluggish",
                "ability.lotmcraft.bestowment.anxiety",
                "ability.lotmcraft.bestowment.will_to_fight"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 15, 1.5f);
        if (target == null) {
            AbilityUtil.sendActionBar(entity,
                    Component.translatableWithFallback("lotmcraft.msg.bestowment_ability.no_target_in_range", "No target in range.").withColor(0xFF5555));
            return;
        }

        if (!canBestow(entity, target)) {
            AbilityUtil.sendActionBar(entity,
                    Component.translatableWithFallback("lotmcraft.msg.bestowment_ability.target_resists_bestowment", "Target resists Bestowment.").withColor(0xFF5555));
            return;
        }

        switch (abilityIndex) {
            case 0 -> bestowRash(serverLevel, entity, target);
            case 1 -> bestowSluggish(serverLevel, entity, target);
            case 2 -> bestowAnxiety(serverLevel, entity, target);
            case 3 -> bestowWillToFightSeal(serverLevel, entity, target);
            default -> {
            }
        }
    }

    /**
     * Turning the target eager and rash.
     * Spams random abilities and adds a direct damage pulse so allies can still be hurt.
     */
    private void bestowRash(ServerLevel level, LivingEntity caster, LivingEntity target) {
        int duration = BlackEmperorProgression.scaleTicks(caster, 20 * 10, 20, 20 * 20);
        target.getPersistentData().putLong(RASH_UNTIL_KEY, level.getGameTime() + duration);

        RingEffectManager.createRingForAll(target.position(), 2.6f, 18,
                0.76f, 0.18f, 0.92f, 1.0f, 0.15f, 0.9f, level);
        ParticleUtil.createParticleSpirals(level, ModParticles.LIGHTNING.get(),
                target.position().add(0, 0.5, 0),
                0.25, 0.9, 1.4, 0.07, 8, 24, 2, 2);
        final int[] eq = {0};
        final int[] ab = {0};
        ServerScheduler.scheduleForDuration(
                0, 8, duration,
                () -> {
                    ab[0]++;
                    eq[0]++;
                    if (!target.isAlive()) return;

                    long now = level.getGameTime();

                    target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 30, 0, false, false, true));
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 1, false, false, true));

                    target.setDeltaMovement(target.getDeltaMovement().add(
                            (level.random.nextDouble() - 0.5D) * 0.18D,
                            0.0D,
                            (level.random.nextDouble() - 0.5D) * 0.18D
                    ));

                    if (eq[0] >= 15) {
                        eq[0] = 0;
                        dropRandomEquipment(level, target);
                    }

                    if (ab[0] >= 10) {
                        ab[0] = 0;
                        LivingEntity pulseVictim = findNearestLiving(level, target);
                        if(BeyonderData.isBeyonder(target)) {
                            Ability randomAbility = LOTMCraft.abilityHandler.getRandomAbility(
                                    BeyonderData.getPathway(target), BeyonderData.getSequence(target), new java.util.Random(), false, new ArrayList<>());
                            if(randomAbility != null) randomAbility.useAbility(level, target);
                        }
                        if (pulseVictim != null && pulseVictim != target) {
                            float pulseDamage = BlackEmperorProgression.scaleFloat(target, 1.5f, 0.4f, 4.0f);
                            pulseVictim.hurt(target.damageSources().mobAttack(target), pulseDamage);
                        }
                    }
                },
                () -> target.getPersistentData().remove(RASH_UNTIL_KEY),
                level
        );
    }

    private void dropRandomEquipment(ServerLevel level, LivingEntity target) {
        List<net.minecraft.world.entity.EquipmentSlot> candidates = new java.util.ArrayList<>();

        for (net.minecraft.world.entity.EquipmentSlot slot : new net.minecraft.world.entity.EquipmentSlot[]{
                net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                net.minecraft.world.entity.EquipmentSlot.OFFHAND,
                net.minecraft.world.entity.EquipmentSlot.HEAD,
                net.minecraft.world.entity.EquipmentSlot.CHEST,
                net.minecraft.world.entity.EquipmentSlot.LEGS,
                net.minecraft.world.entity.EquipmentSlot.FEET
        }) {
            if (!target.getItemBySlot(slot).isEmpty()) {
                candidates.add(slot);
            }
        }

        if (candidates.isEmpty()) return;

        net.minecraft.world.entity.EquipmentSlot chosen = candidates.get(level.random.nextInt(candidates.size()));
        net.minecraft.world.item.ItemStack item = target.getItemBySlot(chosen).copy();
        target.setItemSlot(chosen, net.minecraft.world.item.ItemStack.EMPTY);
        target.spawnAtLocation(item);
    }

    /**
     * The feeling of sluggishness.
     * Reduces spirituality, cancels regeneration, and slows the target.
     */
    private void bestowSluggish(ServerLevel level, LivingEntity caster, LivingEntity target) {
        int duration = BlackEmperorProgression.scaleTicks(caster, 20 * 12, 12, 20 * 18);
        long until = level.getGameTime() + duration;

        target.getPersistentData().putLong(SLUGGISH_NEXT_CAST_UNTIL_KEY, until);

        RingEffectManager.createRingForAll(target.position(), 2.3f, 18,
                0.56f, 0.12f, 0.72f, 1.0f, 0.16f, 0.8f, level);
        ParticleUtil.spawnSphereParticles(level, ModParticles.BLACK.get(),
                target.position().add(0, 1, 0), 0.9f, 14);

        ServerScheduler.scheduleForDuration(
                0, 40, duration,
                () -> {
                    target.removeEffect(MobEffects.REGENERATION);

                    if (!target.isAlive()) return;
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2, false, false, true));
                },
                () -> target.getPersistentData().remove(SLUGGISH_NEXT_CAST_UNTIL_KEY),
                level
        );

        ServerScheduler.scheduleForDuration(
                0, 50, duration,
                () -> {
                    if (!target.isAlive()) return;
                    BeyonderData.reduceSpirituality(target, BlackEmperorProgression.scaleFloat(target, 12, 20, 400));
                },
                () -> target.getPersistentData().remove(SLUGGISH_NEXT_CAST_UNTIL_KEY),
                level
        );

        AbilityUtil.sendActionBar(caster,
                Component.translatableWithFallback("lotmcraft.msg.bestowment_ability.sluggishness_bestowed", "Sluggishness bestowed.").withColor(0xAA77FF));
    }

    /**
     * Making the target anxious.
     * Uses the mod's existing losing-control effect so sanity drops naturally.
     */
    private void bestowAnxiety(ServerLevel level, LivingEntity caster, LivingEntity target) {
        int duration = 20 * 10;
        target.getPersistentData().putLong(ANXIOUS_UNTIL_KEY, level.getGameTime() + duration);

        RingEffectManager.createRingForAll(target.position(), 2.4f, 18,
                0.62f, 0.18f, 0.78f, 1.0f, 0.16f, 0.85f, level);
        ParticleUtil.spawnSphereParticles(level, ModParticles.BLACK.get(),
                target.position().add(0, 1, 0), 1.0f, 16);

        ServerScheduler.scheduleForDuration(
                0, 20, duration,
                () -> {
                    if (!target.isAlive()) return;
                    target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 40, 0, false, false, true));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, false, false, true));
                    var sanity = target.getData(ModAttachments.SANITY_COMPONENT);
                    sanity.decreaseSanityAndSync(0.03f, target);
                },
                () -> target.getPersistentData().remove(ANXIOUS_UNTIL_KEY),
                level
        );

        AbilityUtil.sendActionBar(caster,
                Component.translatableWithFallback("lotmcraft.msg.bestowment_ability.anxiety_bestowed", "Anxiety bestowed.").withColor(0xAA77FF));
    }

    /**
     * Losing the will to fight.
     * Seals Beyonder abilities for a short period.
     */
    private void bestowWillToFightSeal(ServerLevel level, LivingEntity caster, LivingEntity target) {
        int duration = BlackEmperorProgression.scaleTicks(caster, 20 * 10, 20, Integer.MAX_VALUE);
        target.getPersistentData().putLong(SEALED_UNTIL_KEY, level.getGameTime() + duration);

        RingEffectManager.createRingForAll(target.position(), 2.5f, 20,
                0.68f, 0.14f, 0.82f, 1.0f, 0.18f, 0.9f, level);
        ParticleUtil.spawnSphereParticles(level, ModParticles.LIGHTNING.get(),
                target.position().add(0, 1, 0), 1.0f, 18);

        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration, 1, false, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 1, false, false, true));
        for(Ability ability: LOTMCraft.abilityHandler.getAllAbilitiesForEntity(target)) {
            double chance = Math.random();
            if (chance < 0.4) {
                AbilityUtil.sealSpecificTargetAbility(caster, target, ability.getId(), "Will to Fight seal", duration);
            }
        }
        AbilityUtil.sendActionBar(caster,
                Component.translatableWithFallback("lotmcraft.msg.bestowment_ability.will_to_fight_sealed_you_lost", "Will to fight sealed, you lost some of your abilities for the next 10 seconds.").withColor(0xAA77FF));

        ServerScheduler.scheduleDelayed(duration, () ->
                target.getPersistentData().remove(SEALED_UNTIL_KEY), level);
    }

    private boolean canBestow(LivingEntity caster, LivingEntity target) {
        if (!BeyonderData.isBeyonder(target)) return true;

        int casterSeq = BeyonderData.getSequence(caster);
        int targetSeq = BeyonderData.getSequence(target);
        if (targetSeq == 0 && casterSeq != 0) return false;

        if (targetSeq >= casterSeq) return true;

        int diff = casterSeq - targetSeq;
        if (diff == 1 && casterSeq == 4) return random.nextFloat() < 0.40f;
        return false;
    }

    private static LivingEntity findNearestLiving(Level level, LivingEntity source) {
        return level.getEntitiesOfClass(
                        LivingEntity.class,
                        source.getBoundingBox().inflate(10),
                        e -> e != source && e.isAlive()
                ).stream()
                .min(Comparator.comparingDouble(a -> a.distanceToSqr(source)))
                .orElse(null);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 15)) return -1;
        return npcPick(entity, 0, 1, 2, 3);
    }
}