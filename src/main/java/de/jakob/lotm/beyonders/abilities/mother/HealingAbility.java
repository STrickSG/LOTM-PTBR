package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManCurses;
import de.jakob.lotm.beyonders.abilities.sun.SunPurity;
import de.jakob.lotm.beyonders.abilities.twilight_giant.handlers.TwilightAging;
import de.jakob.lotm.beyonders.corruption.ability.CorruptionHealing;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class HealingAbility extends SelectableAbility {
    private static final int SURGERY = 0, SUTURE = 1, TRAUMA = 2, RUPTURE = 3;
    private static final double SURGERY_REACH = 3.5;
    private static final ResourceLocation ROOTED = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "doctor_operating");

    private static final Map<UUID, Operation> OPERATIONS = new ConcurrentHashMap<>();

    private record Operation(UUID patient, int sub, long[] lastTick) {}

    public HealingAbility(String id) {
        super(id, 1);
        hasOptimalDistance = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 2, 3, 3, 4, 4));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(900f, 600f, 420f, 300f, 220f, 160f, 110f, 70f, 40f));

        isHoldable(100000, SURGERY, SUTURE);
        hideHoldBar(SURGERY, SUTURE);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 8));
    }

    @Override
    protected float getSpiritualityCost() {
        return 40;
    }

    @Override
    protected boolean shouldConsumeSpirituality(LivingEntity entity) {
        if (getCastSubAbilityIndex(entity) == SURGERY) return false;
        return super.shouldConsumeSpirituality(entity);
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.healing.surgical_mastery", "ability.lotmcraft.healing.soul_suture", "ability.lotmcraft.healing.trauma_treatment",
                "ability.lotmcraft.healing.soul_rupture"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case TRAUMA -> traumaTreatment(serverLevel, entity);
            case RUPTURE -> soulRupture(serverLevel, entity);
            case SURGERY, SUTURE -> {
                if (abilityIndex == SURGERY && MotherUtil.inCombat(entity)) {
                    MotherUtil.warn(entity, "ability.lotmcraft.healing.in_combat");
                    return;
                }
                treat(serverLevel, entity, entity, abilityIndex, AbilityUtil.getSeqWithArt(entity, this));
                if (abilityIndex == SUTURE) suture(serverLevel, entity, entity, AbilityUtil.getSeqWithArt(entity, this), true);
            }
        }
    }

    private void traumaTreatment(ServerLevel level, LivingEntity entity) {
        LivingEntity patient = AbilityUtil.getTargetEntity(entity, 6, 1.5f, false, true);
        if (patient == null) patient = entity;
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        float amount = 6f + Math.max(0, 8 - seq) * 3f;
        patient.heal(amount);
        if (BeyonderData.getSequence(entity) <= 0) TwilightAging.setYears(patient, TwilightAging.years(patient) - 500f);
        FxHandler.playOnBody(level, "trauma_treatment", patient);
        level.playSound(null, patient.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 1.4f);
        level.playSound(null, patient.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.5f, 1.8f);
    }

    private void soulRupture(ServerLevel level, LivingEntity entity) {
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        int reach = 12 + Math.max(0, 8 - seq) * 3;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, reach, 1.5f);
        if (target == null) {
            MotherUtil.warn(entity, "ability.lotmcraft.healing.no_soul");
            return;
        }
        float damage = RUPTURE_DAMAGE[MotherUtil.clampSeq(seq)];
        target.hurt(ModDamageTypes.source(level, ModDamageTypes.SOUL_BASED, entity), damage);
        int targetSeq = BeyonderData.isBeyonder(target) ? BeyonderData.getSequence(target) : 9;
        target.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityWithSequenceDifference(0.04f + Math.max(0, 8 - seq) * 0.01f, target, seq, targetSeq);
        MotherUtil.addVisibleEffect(target, new MobEffectInstance(MobEffects.CONFUSION, 60, 0, false, false, true));
        FxHandler.playOnBody(level, "soul_suture", target);
        level.playSound(null, target.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.6f, 0.7f);
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.2f, 0.6f);
    }

    private static final float[] RUPTURE_DAMAGE = {72f, 58f, 46f, 36f, 28f, 20f, 15f, 11f, 8f, 8f};

    @Override
    public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (subIndex != SURGERY && subIndex != SUTURE) return;
        Operation op = OPERATIONS.get(entity.getUUID());
        long now = level.getGameTime();
        if (op != null && op.sub() < 0) {
            op.lastTick()[0] = now;
            return;
        }

        if (op == null || op.sub() != subIndex) {
            if (op != null) endOperation(level, entity);
            LivingEntity patient = AbilityUtil.getTargetEntity(entity, (int) Math.ceil(SURGERY_REACH), 1.2f, false, true);
            if (patient == null || patient.distanceTo(entity) > SURGERY_REACH) patient = entity;
            if (subIndex == SURGERY && (MotherUtil.inCombat(entity) || MotherUtil.inCombat(patient))) {
                MotherUtil.warn(entity, "ability.lotmcraft.healing.in_combat");
                OPERATIONS.put(entity.getUUID(), new Operation(entity.getUUID(), -1, new long[]{now}));
                watchForAbandon(level, entity);
                return;
            }
            op = new Operation(patient.getUUID(), subIndex, new long[]{now});
            OPERATIONS.put(entity.getUUID(), op);
            root(entity, true);
            if (patient != entity) root(patient, true);
            FxHandler.playOnBody(level, subIndex == SUTURE ? "soul_suture" : "surgical_mastery", patient);
            level.playSound(null, patient.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 1.1f);
            if (patient == entity) MotherUtil.msg(entity, "ability.lotmcraft.healing.self_treatment");
            watchForAbandon(level, entity);
        }
        op.lastTick()[0] = now;

        LivingEntity patient = level.getEntity(op.patient()) instanceof LivingEntity living ? living : null;
        if (patient == null || !patient.isAlive() || patient.distanceTo(entity) > SURGERY_REACH + 1) {
            MotherUtil.warn(entity, "ability.lotmcraft.healing.patient_lost");
            endOperation(level, entity);
            OPERATIONS.put(entity.getUUID(), new Operation(entity.getUUID(), -1, new long[]{now}));
            return;
        }

        entity.setDeltaMovement(0, Math.min(0, entity.getDeltaMovement().y), 0);
        entity.hurtMarked = true;
        if (patient != entity) {
            patient.setDeltaMovement(0, Math.min(0, patient.getDeltaMovement().y), 0);
            patient.hurtMarked = true;
        }

        if (subIndex == SURGERY && (MotherUtil.inCombat(entity) || MotherUtil.inCombat(patient))) {
            MotherUtil.warn(entity, "ability.lotmcraft.healing.in_combat");
            endOperation(level, entity);
            OPERATIONS.put(entity.getUUID(), new Operation(entity.getUUID(), -1, new long[]{now}));
            return;
        }

        if (ticks % 20 != 0) return;
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        // Surgical Mastery is a learned skill, not magic: only the soul work costs spirituality
        if (subIndex == SUTURE && entity instanceof Player player && !player.isCreative()) {
            float upkeep = spiritualityCost(seq) * 0.35f;
            if (BeyonderData.getSpirituality(player) < upkeep) {
                MotherUtil.warn(entity, "ability.lotmcraft.healing.exhausted");
                endOperation(level, entity);
                OPERATIONS.put(entity.getUUID(), new Operation(entity.getUUID(), -1, new long[]{now}));
                return;
            }
            BeyonderData.reduceSpirituality(player, upkeep);
        }
        treat(level, entity, patient, subIndex, seq);
        if (subIndex == SUTURE) suture(level, entity, patient, seq, ticks % 60 == 0);
        FxHandler.playOnBody(level, subIndex == SUTURE ? "soul_suture" : "surgical_mastery", patient);
    }

    @Override
    public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (subIndex != SURGERY && subIndex != SUTURE) return;
        endOperation(level, entity);
        OPERATIONS.remove(entity.getUUID());
        entity.getData(ModAttachments.COOLDOWN_COMPONENT).setCooldown(getId(), 20);
        de.jakob.lotm.attachments.AbilityCooldownComponent.syncToClient(entity);
    }

    private void treat(ServerLevel level, LivingEntity caster, LivingEntity patient, int sub, int seq) {
        int amplifier = Math.min(5, 2 + Math.max(0, 8 - seq) / 2);
        patient.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 30, amplifier, false, true, true), caster);
    }

    private void suture(ServerLevel level, LivingEntity caster, LivingEntity patient, int seq, boolean cleanse) {
        float sanity = 0.02f + Math.max(0, 8 - seq) * 0.005f;
        patient.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSync(sanity, patient);
        if (!cleanse) return;
        SunPurity.cleanse(patient, caster, seq);
        HangedManCurses.end(patient.getUUID());
        patient.removeEffect(ModEffects.CORRODED);
        patient.removeEffect(ModEffects.LOOSING_CONTROL);
        patient.removeEffect(ModEffects.MENTAL_PLAGUE);
        patient.removeEffect(MobEffects.BAD_OMEN);
        patient.removeEffect(MobEffects.UNLUCK);
        if (caster instanceof ServerPlayer self) {
            CorruptionHealing.CorruptionHeal(patient, self);
        }
    }

    private static void root(LivingEntity entity, boolean rooted) {
        for (var attribute : List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH)) {
            AttributeInstance instance = entity.getAttribute(attribute);
            if (instance == null) continue;
            instance.removeModifier(ROOTED);
            if (rooted) instance.addTransientModifier(new AttributeModifier(ROOTED, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private void endOperation(ServerLevel level, LivingEntity entity) {
        Operation op = OPERATIONS.get(entity.getUUID());
        root(entity, false);
        if (op != null && level.getEntity(op.patient()) instanceof LivingEntity patient) root(patient, false);
    }

    private void watchForAbandon(ServerLevel level, LivingEntity entity) {
        UUID id = entity.getUUID();
        ServerScheduler.scheduleUntil(level, () -> {
        }, 10, () -> {
            endOperation(level, entity);
            OPERATIONS.remove(id);
        }, () -> {
            Operation op = OPERATIONS.get(id);
            return op == null || !entity.isAlive() || level.getGameTime() - op.lastTick()[0] > 10;
        }, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level)));
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (NPCAI.health(entity) < (NPCAI.hasTarget(entity) ? 0.55f : 0.9f)) return npcFirst(entity, TRAUMA, SURGERY);
        if (NPCAI.hasHarmfulEffect(entity)) return npcFirst(entity, SUTURE);
        return NPCAI.attack(entity, NPCAI.castRange(entity)) ? npcFirst(entity, RUPTURE) : -1;
    }

    @Override
    public float getNPCPriority(LivingEntity entity) {
        return NPCAI.inDanger(entity) ? 5f : 2f;
    }
}
