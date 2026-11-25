package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.common.FrostSeal;
import de.jakob.lotm.entity.custom.projectiles.FrostSpearProjectileEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.VectorUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class FrostManipulationAbility extends SelectableAbility {

    public FrostManipulationAbility(String id) {
        super(id, 1.5f, "freezing");
        optimalDistance = 12f;
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(4, 5, 6, 7, 8, 9, 10, 12));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2200f, 1100f, 700f, 380f, 280f, 200f, 140f, 90f));
        baseDamage = 7f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 90;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.frost_manipulation.seal", "ability.lotmcraft.frost_manipulation.spear"};
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        String[] all = getAllAbilityNames();
        return sequence <= 6 ? all : new String[]{all[0]};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (selectedAbility) {
            case 0 -> seal(serverLevel, entity);
            case 1 -> spear(serverLevel, entity);
        }
    }

    private void seal(ServerLevel level, LivingEntity entity) {
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        if (sequence <= 6 && entity.isShiftKeyDown()) {
            if (FrostSeal.seal(entity, 20 * (8 + (6 - sequence) * 2), 2, true)) {
                DemonessUtil.msg(entity, DemonessUtil.FROST_COLOR, "ability.lotmcraft.frost_manipulation.self_sealed");
            }
            return;
        }
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 20, 1.5f);
        if (target == null) {
            DemonessUtil.msg(entity, DemonessUtil.FROST_COLOR, "ability.lotmcraft.frost_manipulation.no_target");
            return;
        }
        if (DemonessUtil.outclasses(sequence, target)) {
            DemonessUtil.msg(entity, DemonessUtil.FROST_COLOR, "ability.lotmcraft.frost_manipulation.too_strong");
            level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1f, 1.4f);
            return;
        }
        int targetSeq = DemonessUtil.sequenceOf(target);
        double resistance = AbilityUtil.getSequenceResistanceFactor(sequence, targetSeq);
        int ticks = (int) (20 * Math.min(14, 6 + (7 - Math.min(7, sequence)) * 1.2) * (1 - resistance));
        int hits = Math.max(2, Math.min(14, 6 + (targetSeq - sequence) * 2));
        Vec3 from = entity.getEyePosition();
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.5, 0);
        for (int i = 0; i <= 12; i++) {
            Vec3 p = from.lerp(to, i / 12.0);
            level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.01);
        }
        FxHandler.play(level, "frost_shard_hit", to, 1.4);
        if (FrostSeal.seal(target, Math.max(40, ticks), hits, false)) {
            DemonessUtil.msg(entity, DemonessUtil.FROST_COLOR, "ability.lotmcraft.frost_manipulation.sealed", target.getName());
        }
    }

    private void spear(ServerLevel level, LivingEntity entity) {
        Vec3 startPos = VectorUtil.getRelativePosition(entity.getEyePosition().add(entity.getLookAngle().normalize()), entity.getLookAngle().normalize(), 0, random.nextDouble(1, 2.85f), random.nextDouble(-.1, .6));
        Vec3 direction = AbilityUtil.getTargetLocation(entity, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(startPos).normalize();
        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.GLASS_BREAK, entity.getSoundSource(), 1.0f, 1.0f);
        FrostSpearProjectileEntity spear = new FrostSpearProjectileEntity(level, entity, baseDamage, BeyonderData.isGriefingEnabled(entity));
        spear.setPos(startPos.x, startPos.y, startPos.z);
        spear.shoot(direction.x, direction.y, direction.z, 2f * multiplier(entity), 0);
        level.addFreshEntity(spear);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.hasTarget(entity)) return -1;
        if (NPCAI.attack(entity, 18) && !FrostSeal.isSealed(NPCAI.target(entity)) && npcHasSub(entity, 0) && random.nextBoolean()) return 0;
        return NPCAI.attack(entity, 40) ? npcFirst(entity, 1) : -1;
    }
}
