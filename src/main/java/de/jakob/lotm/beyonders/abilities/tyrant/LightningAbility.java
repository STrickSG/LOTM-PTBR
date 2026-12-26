package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.sun.SunPurity;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.LightningInfusion;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.WrathPassiveAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.passives.WeaponMasteryAbility;
import de.jakob.lotm.combat.TargetLock;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.LightningEntity;
import de.jakob.lotm.util.AuthorityResistanceManager;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import de.jakob.lotm.damage.ModDamageTypes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class LightningAbility extends SelectableAbility {
    private static final int ROD_RADIUS = 20;
    private static final int COLOR = 0x11A8DD;
    private static final float THUNDER_BONUS = 1.5f;
    private static final int CHAIN_RANGE = 28;
    private static final double CHAIN_JUMP = 12;
    private static final int CHAIN_PRIMARY = 3;
    private static final double CHAIN_CONE = 0.8;
    private static final int CHAIN_PER_THRESHOLD = 2;
    private static final float CHAIN_FACTOR = 1.5f;
    private static final float CHAIN_FALLOFF = 0.75f;
    private static final int CHAIN_DELAY = 4;
    private static final int CHAIN_STUN = 20;
    private static final int STRIKE_COOLDOWN = 20 * 8;
    private static final float STRIKE_BONUS = 2f;
    private static final double STRIKE_RADIUS = 2.5;
    private static final int STRIKE_STUN = 40;
    private static final int PURIFY_TICKS = 100;
    private static final float WRATH_EXPLOSION_CHANCE = 0.2f;
    private static final int WRATH_EXPLOSIONS = 4;
    private static final double EXPLOSION_SPREAD = 4;
    private static final double EXPLOSION_RADIUS = 2.5;
    private static final float EXPLOSION_FACTOR = 0.5f;
    private static final double PURIFICATION_RADIUS = 6;
    private static final float PURIFICATION_FACTOR = 0.5f;
    private static final int PURIFICATION_STUN = 20;
    private static final List<ResourceKey<DamageType>> STRIKE_TYPES = List.of(ModDamageTypes.LIGHTNING, ModDamageTypes.HOLY_BASED, ModDamageTypes.PURIFICATION);

    public LightningAbility(String id) {
        super(id, 2f, "purification");
        optimalDistance = 12.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 2, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3500f, 1330f, 670f, 330f, 260f, 130f));

        baseDamage = 13f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 5));
    }

    @Override
    public float getSpiritualityCost() {
        return 120;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.lightning_manipulation.strike",
                "ability.lotmcraft.lightning_manipulation.enchant",
                "ability.lotmcraft.lightning_manipulation.purification",
                "ability.lotmcraft.lightning_manipulation.chain_lightning"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        if (sequence > 4) return Arrays.copyOf(getAllAbilityNames(), 3);
        String[] names = getAllAbilityNames().clone();
        names[0] = "ability.lotmcraft.lightning_manipulation.thunder_strike";
        return names;
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!(entity instanceof Player) && (abilityIndex == 1 || abilityIndex == 2)) abilityIndex = 0;
        switch (abilityIndex) {
            case 0 -> strike(serverLevel, entity);
            case 1 -> enchant(serverLevel, entity);
            case 2 -> purificationLightning(serverLevel, entity);
            case 3 -> chainLightning(serverLevel, entity);
        }
    }

    private static boolean doubled(LivingEntity target) {
        return target.getType().is(EntityTypeTags.UNDEAD) || (BeyonderData.isBeyonder(target) && "moon".equals(BeyonderData.getPathway(target)));
    }

    private static DamageSource weakestSource(ServerLevel level, LivingEntity caster, LivingEntity target) {
        DamageSource best = null;
        float bestFactor = -1;
        for (ResourceKey<DamageType> type : STRIKE_TYPES) {
            DamageSource source = ModDamageTypes.source(level, type, caster);
            float factor = BeyonderData.isBeyonder(target) ? AuthorityResistanceManager.getResistance(target, source, BeyonderData.getPathway(target), BeyonderData.getSequence(target)) : 1;
            if (factor > bestFactor) {
                bestFactor = factor;
                best = source;
            }
        }
        return best;
    }

    public static void smite(ServerLevel level, LivingEntity caster, LivingEntity target, float damage) {
        target.hurt(weakestSource(level, caster, target), doubled(target) ? damage * 2 : damage);
        SunPurity.purify(target, caster, PURIFY_TICKS);
    }

    public static void pillar(ServerLevel level, Vec3 at) {
        level.addFreshEntity(new LightningEntity(level, null, at, 50, 6, 0, false, 0, 200, COLOR));
    }

    private void purificationLightning(ServerLevel level, LivingEntity entity) {
        Vec3 at = entity.position();
        pillar(level, at);
        float damage = baseDamage * PURIFICATION_FACTOR;
        for (LivingEntity target : AbilityUtil.getNearbyEntities(null, level, at, PURIFICATION_RADIUS, false, true)) {
            smite(level, entity, target, damage);
            if (AbilityUtil.mayDamage(entity, target)) stun(target, PURIFICATION_STUN);
        }
        level.playSound(null, entity.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, entity.getSoundSource(), 2f, 1.4f);
        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_POWER_SELECT, entity.getSoundSource(), 1.5f, 1.6f);
    }

    private void wrathExplosions(ServerLevel level, LivingEntity entity, Vec3 center, float damage) {
        for (int i = 0; i < WRATH_EXPLOSIONS; i++) {
            Vec3 at = center.add((random.nextDouble() - 0.5) * 2 * EXPLOSION_SPREAD, 0, (random.nextDouble() - 0.5) * 2 * EXPLOSION_SPREAD);
            ServerScheduler.scheduleDelayed((i + 1) * CHAIN_DELAY, () -> {
                FxHandler.play(level, "lightning_explosion", at, 1);
                level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, 2, 0.5, 0.5, 0.5, 0);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.5, at.z, 30, 1, 1, 1, 0.3);
                level.playSound(null, BlockPos.containing(at), SoundEvents.LIGHTNING_BOLT_IMPACT, entity.getSoundSource(), 1.5f, 1.5f);
                for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, at, EXPLOSION_RADIUS)) {
                    if (!AbilityUtil.mayDamage(entity, target)) continue;
                    target.invulnerableTime = 0;
                    smite(level, entity, target, damage);
                }
            }, level);
        }
    }

    private void chainLightning(ServerLevel level, LivingEntity entity) {
        Vec3 look = entity.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() < 1.0E-4) look = new Vec3(0, 0, 1);
        Vec3 forward = look.normalize();
        List<LivingEntity> primary = AbilityUtil.getNearbyEntities(entity, level, entity.position(), CHAIN_RANGE).stream()
                .filter(target -> AbilityUtil.mayDamage(entity, target))
                .filter(target -> {
                    Vec3 to = target.position().subtract(entity.position()).multiply(1, 0, 1);
                    return to.lengthSqr() > 1.0E-4 && to.normalize().dot(forward) > CHAIN_CONE;
                })
                .sorted(Comparator.comparingDouble(target -> target.distanceToSqr(entity)))
                .limit(CHAIN_PRIMARY)
                .toList();
        if (primary.isEmpty()) return;
        float damage = baseDamage * CHAIN_FACTOR;
        for (int i = 0; i < primary.size(); i++) {
            LivingEntity target = primary.get(i);
            LivingEntity previous = i == 0 ? null : primary.get(i - 1);
            TargetLock.drop(entity, target, ServerScheduler.scheduleDelayed(i * CHAIN_DELAY, () -> {
                if (!target.isAlive()) return;
                Vec3 start = previous == null ? entity.getEyePosition() : previous.position().add(0, previous.getBbHeight() * 0.6, 0);
                Vec3 direction = target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(start);
                level.addFreshEntity(new LightningEntity(level, entity, start, 0, 0, (float) direction.length(), direction.normalize(), COLOR));
                smite(level, entity, target, damage);
                stun(target, CHAIN_STUN);
                level.playSound(null, target.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, entity.getSoundSource(), 1.5f, 1.3f);
            }, level));
        }

        if (!WrathPassiveAbility.active(entity)) return;
        int budget = CHAIN_PER_THRESHOLD * RageHandler.reachedThresholds(entity);
        List<LivingEntity> struck = new ArrayList<>(primary);
        List<LivingEntity> heads = new ArrayList<>(primary);
        int[] hops = new int[heads.size()];
        boolean progressed = true;
        int order = 0;
        while (budget > 0 && progressed) {
            progressed = false;
            for (int h = 0; h < heads.size() && budget > 0; h++) {
                LivingEntity from = heads.get(h);
                LivingEntity next = AbilityUtil.getNearbyEntities(entity, level, from.position(), CHAIN_JUMP).stream()
                        .filter(candidate -> !struck.contains(candidate) && AbilityUtil.mayDamage(entity, candidate))
                        .min(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(from)))
                        .orElse(null);
                if (next == null) continue;
                struck.add(next);
                heads.set(h, next);
                hops[h]++;
                budget--;
                progressed = true;
                order++;
                float hopDamage = damage * (float) Math.pow(CHAIN_FALLOFF, hops[h]);
                TargetLock.drop(entity, next, ServerScheduler.scheduleDelayed(primary.size() * CHAIN_DELAY + order * CHAIN_DELAY, () -> {
                    if (!next.isAlive()) return;
                    Vec3 start = from.position().add(0, from.getBbHeight() * 0.6, 0);
                    Vec3 direction = next.position().add(0, next.getBbHeight() * 0.6, 0).subtract(start);
                    level.addFreshEntity(new LightningEntity(level, entity, start, 0, 0, (float) direction.length(), direction.normalize(), COLOR));
                    smite(level, entity, next, hopDamage);
                    stun(next, CHAIN_STUN);
                    level.playSound(null, next.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, entity.getSoundSource(), 1.5f, 1.3f);
                }, level));
            }
        }
    }

    private void strike(ServerLevel level, LivingEntity entity) {
        boolean thunder = AbilityUtil.getSeqWithArt(entity, this) <= 4;
        Vec3 targetLoc = AbilityUtil.getTargetLocation(entity, baseDistance, 2, true);
        for(int i = 0; i < 35; i++) {
            BlockState state = level.getBlockState(BlockPos.containing(targetLoc.subtract(0, 1, 0)));
            if(state.getCollisionShape(level, BlockPos.containing(targetLoc)).isEmpty())
                targetLoc = targetLoc.subtract(0, 1, 0);
        }
        BlockPos rod = thunder ? null : nearestRod(level, BlockPos.containing(targetLoc));
        Vec3 strikeAt = rod != null ? Vec3.atBottomCenterOf(rod.above()) : targetLoc;

        float damage = baseDamage * STRIKE_BONUS * (thunder ? THUNDER_BONUS : 1);
        pillar(level, strikeAt);
        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, strikeAt, STRIKE_RADIUS)) {
            if (!AbilityUtil.mayDamage(entity, target)) continue;
            smite(level, entity, target, damage);
            stun(target, STRIKE_STUN);
        }

        if (WrathPassiveAbility.active(entity) && random.nextFloat() < WRATH_EXPLOSION_CHANCE * RageHandler.reachedThresholds(entity)) {
            RageHandler.add(entity, -RageHandler.THRESHOLD);
            wrathExplosions(level, entity, strikeAt, damage * EXPLOSION_FACTOR);
        }

        entity.getData(ModAttachments.COOLDOWN_COMPONENT).setCooldown(getId(), STRIKE_COOLDOWN);
        AbilityCooldownComponent.syncToClient(entity);
        level.playSound(null, BlockPos.containing(strikeAt), SoundEvents.LIGHTNING_BOLT_THUNDER, entity.getSoundSource(), 2.5f, 1.1f);
        level.playSound(null, BlockPos.containing(strikeAt), SoundEvents.LIGHTNING_BOLT_IMPACT, entity.getSoundSource(), 2f, 1.2f);
    }

    public static void stun(LivingEntity target, int ticks) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 9, false, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 4, false, true, true));
        target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
        target.hurtMarked = true;
    }

    private static BlockPos nearestRod(ServerLevel level, BlockPos center) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-ROD_RADIUS, -ROD_RADIUS, -ROD_RADIUS), center.offset(ROD_RADIUS, ROD_RADIUS, ROD_RADIUS))) {
            if (!level.getBlockState(pos).is(Blocks.LIGHTNING_ROD)) continue;
            double distance = pos.distSqr(center);
            if (distance <= ROD_RADIUS * ROD_RADIUS && distance < bestDistance) {
                bestDistance = distance;
                best = pos.immutable();
            }
        }
        return best;
    }

    private void enchant(ServerLevel level, LivingEntity entity) {
        ItemStack weapon = entity.getMainHandItem();
        if (!WeaponMasteryAbility.isWeapon(weapon)) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.lightning_manipulation.no_weapon").withColor(0x11A8DD));
            return;
        }
        LightningInfusion.infuse(weapon, level.getGameTime());
        level.playSound(null, entity.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), entity.getSoundSource(), 0.8f, 1.6f);
        level.playSound(null, entity.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, entity.getSoundSource(), 0.9f, 0.8f);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.lightning_manipulation.infused").withColor(0x11A8DD));
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, NPCAI.castRange(entity))) return -1;
        return 0;
    }
}
