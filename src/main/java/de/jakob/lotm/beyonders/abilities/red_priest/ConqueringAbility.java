package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.FearResistanceAbility;
import de.jakob.lotm.damage.Destruction;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class ConqueringAbility extends Ability {

    private static final double RADIUS = 20;
    private static final float HEALTH_TOO_GREAT = 300f;

    public ConqueringAbility(String id) {
        super(id, 40, "morale_boost");
        optimalDistance = 8.0f;
        canBeShared = false;
        canBeImitated = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(9600f, 3200f));

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(30, 40));

        baseDamage = 50.5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 3200;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        int casterSeq = AbilityUtil.getSeqWithArt(entity, this);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 4, 0.8f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 3, 0.7f);
        EffectManager.playEffect(EffectIds.CONQUERING, entity.getX(), entity.getY(), entity.getZ(), serverLevel, entity);

        int taken = 0;
        for (LivingEntity e : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), RADIUS * multiplier(entity))) {
            int targetSeq = BeyonderData.getSequence(e);
            if ("death".equals(BeyonderData.getPathway(e)) && casterSeq + 2 >= targetSeq) continue;

            awe(serverLevel, entity, e, casterSeq, targetSeq);
            if (tryConquer(serverLevel, entity, e, casterSeq, targetSeq)) taken++;
        }
        if (taken > 0) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.conquering_ability.taken", taken).withColor(0xFFd9ae5b));
        }
    }

    private void awe(ServerLevel level, LivingEntity caster, LivingEntity e, int casterSeq, int targetSeq) {
        boolean weaker = casterSeq < targetSeq;
        e.addEffect(FearResistanceAbility.weaken(e, new MobEffectInstance(ModEffects.CONQUERED, weaker ? 20 * 15 : 20 * 4, weaker ? 11 : 5)));
        e.addEffect(FearResistanceAbility.weaken(e, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 10, 6, false, false, false)));
        e.addEffect(FearResistanceAbility.weaken(e, new MobEffectInstance(MobEffects.WEAKNESS, 20 * 10, 4, false, false, false)));
        if (BeyonderData.isBeyonder(e)) BeyonderData.addModifier(e, "conquest", FearResistanceAbility.modifier(e, 0.7));

        e.hurt(Destruction.source(level, ModDamageTypes.AWE, caster, e), baseDamage / 2);
        e.hurt(ModDamageTypes.source(level, ModDamageTypes.LOOSING_CONTROL, caster), baseDamage / 2);
        if (caster instanceof ServerPlayer player) FxHandler.playAtHeadFor(player, "awe_mark", e);

        ServerScheduler.scheduleForDuration(0, 8, FearResistanceAbility.duration(e, 20 * 5), () -> {
            if (InteractionHandler.isInteractionPossibleForEntity(new Location(e.position(), e.level()), "morale_boost", casterSeq, e)) {
                if (BeyonderData.isBeyonder(e)) BeyonderData.removeModifier(e, "conquest");
                e.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                e.removeEffect(MobEffects.WEAKNESS);
                return;
            }
            e.setDeltaMovement(new Vec3(random.nextDouble(-1, 1), random.nextDouble(0, .1), random.nextDouble(-1, 1)).normalize().scale(0.25));
            e.hurtMarked = true;
        }, () -> {
            if (BeyonderData.isBeyonder(e)) BeyonderData.removeModifier(e, "conquest");
        }, level);
    }

    private static float conquestChance(LivingEntity e, int casterSeq, int targetSeq) {
        if (e instanceof Player || e.getMaxHealth() > HEALTH_TOO_GREAT) return 0f;
        if (!BeyonderData.isBeyonder(e)) return 0.6f;
        int gap = targetSeq - casterSeq;
        if (gap >= 4) return 0.5f;
        if (gap >= 2) return 0.3f;
        if (gap == 1) return 0.12f;
        return 0f;
    }

    private boolean tryConquer(ServerLevel level, LivingEntity caster, LivingEntity e, int casterSeq, int targetSeq) {
        if (!(e instanceof Mob mob) || SubordinateUtils.isSubordinate(e)) return false;
        if (random.nextFloat() >= conquestChance(e, casterSeq, targetSeq) * FearResistanceAbility.factor(e)) return false;

        if (!SubordinateUtils.turnEntityIntoSubordinate(e, caster)) return false;

        mob.setTarget(null);
        e.removeEffect(ModEffects.CONQUERED);
        e.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        e.removeEffect(MobEffects.WEAKNESS);
        level.playSound(null, BlockPos.containing(e.position()), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1f, 0.7f);
        if (caster instanceof ServerPlayer player) SubordinateUtils.highlightFor(e, player, 60);
        return true;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 15);
    }
}
