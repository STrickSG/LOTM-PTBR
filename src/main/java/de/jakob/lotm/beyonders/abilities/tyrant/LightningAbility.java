package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.LightningInfusion;
import de.jakob.lotm.beyonders.abilities.twilight_giant.passives.WeaponMasteryAbility;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.LightningEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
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
    private static final double HIT_RADIUS = 2.0;
    private static final double SPLASH_RADIUS = 6.0;
    private static final int STRIKE_DELAY = 4;
    private static final int STUN_TICKS = 20;
    private static final int COLOR = 0x11A8DD;
    private static final float THUNDER_BONUS = 1.5f;
    private static final int CHAIN_RANGE = 28;
    private static final double CHAIN_JUMP = 12;
    private static final int CHAIN_TARGETS = 4;
    private static final float CHAIN_FALLOFF = 0.75f;
    private static final int CHAIN_DELAY = 4;
    private static final int CHAIN_STUN = 15;

    public LightningAbility(String id) {
        super(id, 2f, "purification");
        optimalDistance = 12.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 2, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3500f, 1500f, 1000f, 700f, 500f, 300f));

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
                "ability.lotmcraft.lightning_manipulation.chain_lightning"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        if (sequence > 4) return Arrays.copyOf(getAllAbilityNames(), 2);
        String[] names = getAllAbilityNames().clone();
        names[0] = "ability.lotmcraft.lightning_manipulation.thunder_strike";
        return names;
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!(entity instanceof Player) && abilityIndex == 1) abilityIndex = 0;
        switch (abilityIndex) {
            case 0 -> strike(serverLevel, entity);
            case 1 -> enchant(serverLevel, entity);
            case 2 -> chainLightning(serverLevel, entity);
        }
    }

    private void chainLightning(ServerLevel level, LivingEntity entity) {
        LivingEntity first = AbilityUtil.getTargetEntity(entity, CHAIN_RANGE, 2f);
        if (first == null) return;
        List<LivingEntity> chain = new ArrayList<>();
        chain.add(first);
        while (chain.size() < CHAIN_TARGETS) {
            LivingEntity from = chain.get(chain.size() - 1);
            LivingEntity next = AbilityUtil.getNearbyEntities(entity, level, from.position(), CHAIN_JUMP).stream()
                    .filter(candidate -> !chain.contains(candidate) && AbilityUtil.mayDamage(entity, candidate))
                    .min(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(from)))
                    .orElse(null);
            if (next == null) break;
            chain.add(next);
        }
        float damage = baseDamage;
        for (int i = 0; i < chain.size(); i++) {
            LivingEntity target = chain.get(i);
            Vec3 start = i == 0 ? entity.getEyePosition() : chain.get(i - 1).position().add(0, chain.get(i - 1).getBbHeight() * 0.6, 0);
            float hopDamage = damage * (float) Math.pow(CHAIN_FALLOFF, i);
            ServerScheduler.scheduleDelayed(i * CHAIN_DELAY, () -> {
                if (!target.isAlive()) return;
                Vec3 end = target.position().add(0, target.getBbHeight() * 0.6, 0);
                Vec3 direction = end.subtract(start);
                level.addFreshEntity(new LightningEntity(level, entity, start, 0, 2, (float) direction.length(), direction.normalize(), COLOR));
                target.hurt(ModDamageTypes.source(level, ModDamageTypes.LIGHTNING, entity), hopDamage);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, CHAIN_STUN, 9, false, true, true));
                target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
                target.hurtMarked = true;
                level.playSound(null, target.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, entity.getSoundSource(), 1.5f, 1.3f);
            }, level);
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

        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        float damage = thunder ? baseDamage * THUNDER_BONUS : baseDamage;
        level.addFreshEntity(new LightningEntity(level, entity, strikeAt, 50, 6, damage, griefing, 0, 200 * multiplier(entity), COLOR));

        ServerScheduler.scheduleDelayed(STRIKE_DELAY, () -> {
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, strikeAt, SPLASH_RADIUS)) {
                if (!AbilityUtil.mayDamage(entity, target)) continue;
                stun(target);
                if (target.position().distanceTo(strikeAt) <= HIT_RADIUS) continue;
                level.addFreshEntity(new LightningEntity(level, entity, target.position(), 20, 2, damage / 2, false, 0, 40, COLOR));
            }
            level.playSound(null, BlockPos.containing(strikeAt), SoundEvents.LIGHTNING_BOLT_IMPACT, entity.getSoundSource(), 2f, 1.2f);
        }, level);
    }

    private static void stun(LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STUN_TICKS, 9, false, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, STUN_TICKS, 4, false, true, true));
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
        return NPCAI.attack(entity, NPCAI.castRange(entity)) ? 0 : -1;
    }
}
