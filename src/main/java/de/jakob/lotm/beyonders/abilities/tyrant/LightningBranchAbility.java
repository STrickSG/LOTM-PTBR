package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.LightningBranchEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class LightningBranchAbility extends SelectableAbility {
    private static final int CHARGE_TICKS = 60;
    private static final float MIN_CHARGE = 0.15f;

    public LightningBranchAbility(String id) {
        super(id, 5f);
        optimalDistance = 12.0f;
        canBeShared = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(2, 3, 4, 5));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(5000f, 2000f, 1200f, 900f));

        baseDamage = 7f; //3 total attacks

        isHoldable(CHARGE_TICKS, 0);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 3));
    }

    @Override
    public float getSpiritualityCost() {
        return 900;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.lightning_branch.create",
                "ability.lotmcraft.lightning_branch.summon"
        };
    }

    private static boolean stormy(Level level) {
        return level.isRaining() || level.isThundering();
    }

    @Override
    public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
        if (entity instanceof Player && !entity.level().isClientSide && getCastSubAbilityIndex(entity) == 1 && !stormy(entity.level())) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.lightning_branch.no_rain").withColor(0xFF4a23e8));
            return false;
        }
        return super.canUse(entity, hasToHaveAbility, doesConsumeSpirituality, isCopied);
    }

    private static Vec3 ballPosition(LivingEntity entity) {
        return entity.getEyePosition().add(entity.getLookAngle().normalize().scale(1.6)).add(0, -0.2, 0);
    }

    @Override
    public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (subIndex != 0) return;
        float charge = Math.min(ticks, holdTime) / (float) Math.max(1, holdTime);
        Vec3 ball = ballPosition(entity);
        double size = 0.15 + charge * 0.6;
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, ball.x, ball.y, ball.z, 4 + (int) (charge * 16), size, size, size, 0.05);
        level.sendParticles(ParticleTypes.END_ROD, ball.x, ball.y, ball.z, 1 + (int) (charge * 3), size * 0.5, size * 0.5, size * 0.5, 0.01);
        if (ticks % 10 == 0 && ticks <= holdTime) {
            level.playSound(null, ball.x, ball.y, ball.z, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 0.8f, 0.8f + charge * 1.2f);
        }
    }

    @Override
    public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (subIndex != 0) return;
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        float cost = dynamicSpirituality.get(Math.max(0, Math.min(sequence, dynamicSpirituality.size() - 1)));
        if (entity instanceof Player player && !player.isCreative()) {
            if (BeyonderData.getSpirituality(entity) < cost) return;
            BeyonderData.reduceSpirituality(entity, cost);
        }
        float charge = Math.max(MIN_CHARGE, Math.min(ticks, holdTime) / (float) Math.max(1, holdTime));
        AbilityCooldownComponent cooldowns = entity.getData(ModAttachments.COOLDOWN_COMPONENT);
        cooldowns.setCooldown(getId(), getCooldown(sequence));
        AbilityCooldownComponent.syncToClient(entity);
        create(level, entity, charge, baseDamage * (float) multiplier(entity));
    }

    private void create(ServerLevel level, LivingEntity entity, float charge, float damage) {
        Vec3 ball = ballPosition(entity);
        Vec3 dir = entity.getLookAngle().normalize();
        level.sendParticles(ParticleTypes.FLASH, ball.x, ball.y, ball.z, 1, 0, 0, 0, 0);
        level.playSound(null, ball.x, ball.y, ball.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.5f + charge * 2, 1.4f - charge * 0.6f);

        int bolts = 1 + (int) (charge * 2.5f);
        for (int i = 0; i < bolts; i++) {
            Vec3 direction = i == 0 ? dir : dir.add(random.nextGaussian() * 0.12, random.nextGaussian() * 0.12, random.nextGaussian() * 0.12).normalize();
            LightningBranchEntity branch = new LightningBranchEntity(level, entity, ball, direction, 12 + 30 * charge, damage * (0.4f + 1.2f * charge));
            branch.setStunTicks(10 + (int) (30 * charge));
            level.addFreshEntity(branch);
        }
    }

    private void summon(ServerLevel level, LivingEntity entity) {
        if (!stormy(level)) return;
        Vec3 target = AbilityUtil.getTargetLocation(entity, 50, 2);
        Vec3 start = target.add(random.nextDouble(-3, 3), 38, random.nextDouble(-3, 3));
        Vec3 direction = target.subtract(start).normalize();
        level.playSound(null, target.x, target.y, target.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 6f, 0.9f);

        LightningBranchEntity branch = new LightningBranchEntity(level, entity, start, direction, 46, baseDamage * 1.3);
        branch.setStunTicks(40);
        level.addFreshEntity(branch);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (abilityIndex == 1) {
            summon(serverLevel, entity);
            return;
        }
        if (entity instanceof Player) return;
        create(serverLevel, entity, 0.6f, baseDamage);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 30)) return -1;
        return stormy(level) && npcHasSub(entity, 1) ? 1 : 0;
    }
}
