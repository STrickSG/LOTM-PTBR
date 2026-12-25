package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.DepravedShadowEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ShadowOfDepravationAbility extends SelectableAbility {

    private static final double BURST_RADIUS = 6;
    private static final List<Holder<MobEffect>> MIND_EFFECTS = List.of(MobEffects.CONFUSION, MobEffects.BLINDNESS, MobEffects.DARKNESS,
            ModEffects.MENTAL_PLAGUE, ModEffects.REVERSED_CONTROLS, ModEffects.ASLEEP, ModEffects.FOOLING);

    public ShadowOfDepravationAbility(String id) {
        super(id, 14f, "shadow");
        optimalDistance = 5.0f;
        baseDamage = 12.6f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 160;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.shadow_of_depravation.self", "ability.lotmcraft.shadow_of_depravation.purge",
                "ability.lotmcraft.shadow_of_depravation.burst"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (selectedAbility) {
            case 0 -> depravedSelf(serverLevel, entity, null);
            case 1 -> purge(serverLevel, entity);
            case 2 -> burst(serverLevel, entity);
            default -> {
            }
        }
    }

    private DepravedShadowEntity depravedSelf(ServerLevel level, LivingEntity entity, LivingEntity forcedTarget) {
        Vec3 spot = entity.position().subtract(entity.getLookAngle().multiply(1, 0, 1).normalize().scale(1.2));
        DepravedShadowEntity shadow = new DepravedShadowEntity(ModEntities.DEPRAVED_SHADOW.get(), level);
        shadow.setup(entity, 20 * 30, baseDamage);
        shadow.setSource(entity.getUUID());
        shadow.moveTo(spot.x, spot.y, spot.z, entity.getYRot(), 0);
        if (forcedTarget != null) shadow.setForcedTarget(forcedTarget);
        level.addFreshEntity(shadow);
        FxHandler.play(level, "depravation_peel", spot, FxHandler.bodyScale(entity));
        level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.PLAYERS, 0.5f, 1.5f);
        if (entity instanceof ServerPlayer player) {
            player.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSync(0.04f, player);
        }
        return shadow;
    }

    private void purge(ServerLevel level, LivingEntity entity) {
        int removed = 0;
        for (Holder<MobEffect> effect : MIND_EFFECTS) {
            if (entity.hasEffect(effect)) {
                entity.removeEffect(effect);
                removed++;
            }
        }
        if (entity instanceof ServerPlayer player) {
            removed += player.getData(ModAttachments.VIRTUAL_PERSONAS).purgeAffectedBy().size();
        }
        FxHandler.play(level, "depravation_peel", entity.position(), FxHandler.bodyScale(entity));
        level.playSound(null, entity.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.8f, 0.7f);
        LivingEntity source = entity.getLastHurtByMob();
        if (removed > 0 && source != null && source.isAlive() && source.distanceToSqr(entity) < 64 * 64) {
            depravedSelf(level, entity, source);
        }
        AbilityUtil.sendActionBar(entity, Component.translatable(removed > 0 ? "ability.lotmcraft.shadow_of_depravation.purged" : "ability.lotmcraft.shadow_of_depravation.nothing")
                .withColor(HangedManUtil.SHADOW_COLOR));
    }

    private void burst(ServerLevel level, LivingEntity entity) {
        FxHandler.play(level, "depravation_burst", entity.position(), FxHandler.bodyScale(entity));
        level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 1f, 0.6f);
        ServerScheduler.scheduleForDuration(0, 1, 60, () -> {
            if (!entity.isAlive()) return;
            Vec3 center = entity.position().add(0, entity.getBbHeight() / 2, 0);
            for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, new AABB(center, center).inflate(BURST_RADIUS),
                    p -> p.getOwner() != entity && p.position().distanceToSqr(center) < BURST_RADIUS * BURST_RADIUS)) {
                FxHandler.play(level, "shadow_bolt_puff", projectile.position(), 1);
                if (random.nextBoolean()) {
                    projectile.discard();
                } else {
                    projectile.setDeltaMovement(projectile.getDeltaMovement().scale(-1.1));
                    projectile.setOwner(entity);
                    projectile.hurtMarked = true;
                }
            }
        }, level);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.hasTarget(entity)) return -1;
        if (NPCAI.hasHarmfulEffect(entity) && npcHasSub(entity, 1)) return 1;
        if (NPCAI.within(entity, 6) && npcHasSub(entity, 2)) return 2;
        return npcFirst(entity, 0);
    }
}
