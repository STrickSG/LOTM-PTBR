package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.*;

public class CreatureCommandingAbility extends SelectableAbility {
    public static final String CLAIMED = "claimed", SEIZED = "seized";
    private static final int CLAIM = 0, FORCE = 1;

    public CreatureCommandingAbility(String id) {
        super(id, 4);
        optimalDistance = 12;
        canBeShared = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(4, 5, 6, 8, 10));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(1500f, 1100f, 850f, 650f, 450f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 450;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.creature_commanding.claim", "ability.lotmcraft.creature_commanding.force_claim"};
    }

    private static int claimLimit(int seq) {
        return 6 + Math.max(0, 4 - seq) * 2;
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        switch (abilityIndex) {
            case CLAIM -> claim(serverLevel, entity, seq);
            case FORCE -> forceClaim(serverLevel, entity, seq);
        }
    }

    private static String refusal(LivingEntity target, LivingEntity caster) {
        if (!(target instanceof Mob) || MotherUtil.isBoss(target)) return "ability.lotmcraft.creature_commanding.invalid";
        if (MotherUtil.isHumanoid(target)) return "ability.lotmcraft.creature_commanding.humanoid";
        if (MotherUtil.ownedBySomeoneElse(target, caster)) return "ability.lotmcraft.creature_commanding.owned";
        return null;
    }

    private void claim(ServerLevel level, LivingEntity entity, int seq) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 16, 1.5f, false, true);
        if (target == null) {
            MotherUtil.warn(entity, "ability.lotmcraft.creature_commanding.no_target");
            refundFor(entity);
            return;
        }
        String refusal = refusal(target, entity);
        if (refusal == null && SubordinateUtils.isSubordinateOf(target, entity.getUUID())
                && !SEIZED.equals(target.getPersistentData().getString(MotherUtil.SERVANT_KIND)))
            refusal = "ability.lotmcraft.creature_commanding.already_yours";
        if (refusal != null) {
            MotherUtil.warn(entity, refusal);
            refundFor(entity);
            return;
        }
        if (MotherUtil.countServants(entity, CLAIMED) >= claimLimit(seq)) {
            MotherUtil.warn(entity, "ability.lotmcraft.creature_commanding.limit", claimLimit(seq));
            refundFor(entity);
            return;
        }

        float chance = claimChance(seq, target);
        if (level.getRandom().nextFloat() >= chance) {
            FxHandler.playOnBody(level, "claim_fail", target);
            level.playSound(null, target.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1f, 0.7f);
            MotherUtil.warn(entity, chance <= 0 ? "ability.lotmcraft.creature_commanding.too_strong" : "ability.lotmcraft.creature_commanding.resisted");
            return;
        }

        SubordinateUtils.release(target);
        MotherUtil.makeServant(target, entity, CLAIMED);
        ((Mob) target).setTarget(null);
        FxHandler.playOnBody(level, "claim", target);
        level.playSound(null, target.blockPosition(), SoundEvents.SNIFFER_HAPPY, SoundSource.PLAYERS, 1.2f, 0.8f);
        MotherUtil.msg(entity, "ability.lotmcraft.creature_commanding.claimed", target.getDisplayName());
    }

    private void forceClaim(ServerLevel level, LivingEntity entity, int seq) {
        double radius = 10 * Math.min(2.5, multiplier(entity));
        int duration = 20 * (20 + Math.max(0, 4 - seq) * 10);
        FxHandler.play(level, "force_claim", entity.position().add(0, 0.05, 0), radius / 10);
        level.playSound(null, entity.blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.PLAYERS, 1.4f, 0.7f);
        level.playSound(null, entity.blockPosition(), SoundEvents.SNIFFER_SCENTING, SoundSource.PLAYERS, 1.6f, 0.6f);

        int seized = 0;
        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, entity.position(), radius, false, true)) {
            if (refusal(target, entity) != null || SubordinateUtils.isSubordinate(target)) continue;
            float chance = claimChance(seq, target);
            if (level.getRandom().nextFloat() >= chance) {
                FxHandler.playOnBody(level, "claim_fail", target);
                continue;
            }
            MotherUtil.makeServant(target, entity, SEIZED);
            ((Mob) target).setTarget(null);
            FxHandler.playOnBody(level, "claim", target);
            seized++;
            ServerScheduler.scheduleDelayed(duration, () -> {
                if (target.isAlive() && SEIZED.equals(target.getPersistentData().getString(MotherUtil.SERVANT_KIND))
                        && SubordinateUtils.isSubordinateOf(target, entity.getUUID())) {
                    SubordinateUtils.release(target);
                    target.getPersistentData().remove(MotherUtil.SERVANT_KIND);
                    FxHandler.playOnBody(level, "claim_fail", target);
                }
            }, level, () -> AbilityUtil.getTimeInArea(target, new Location(target.position(), level)));
        }
        MotherUtil.msg(entity, "ability.lotmcraft.creature_commanding.force_result", seized, duration / 20);
    }

    static int creatureSequence(LivingEntity target) {
        if (BeyonderData.isBeyonder(target)) return BeyonderData.getSequence(target);
        float health = target.getMaxHealth();
        if (health <= 40) return 9;
        if (health <= 120) return 8;
        if (health <= 250) return 7;
        if (health <= 500) return 6;
        return 5;
    }

    static float claimChance(int seq, LivingEntity target) {
        int gap = creatureSequence(target) - seq;
        if (gap >= 3) return 1f;
        if (gap == 2) return 0.75f;
        if (gap == 1) return 0.5f;
        if (gap == 0) return 0.2f;
        return 0f;
    }

    private void refundFor(LivingEntity entity) {
        if (entity instanceof Player player) AbilityUtil.refund(player, this);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return NPCAI.enemiesNear(entity, 10) >= 2 ? npcFirst(entity, FORCE) : -1;
    }
}
