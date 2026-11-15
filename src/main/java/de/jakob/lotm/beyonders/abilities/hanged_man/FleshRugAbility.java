package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.Map;

public class FleshRugAbility extends ToggleAbility {

    public static final double HALF_SIZE = 3.5;
    private static final ResourceLocation ROOTED = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "flesh_rug");

    public FleshRugAbility(String id) {
        super(id);
        canBeUsedByNPC = false;
        canBeCopied = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1.5f;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        HangedManComponent data = HangedManUtil.data(player);
        if (data.getForm() != HangedManComponent.FORM_NORMAL || !HangedManUtil.consumeReserve(player, 15)) {
            cancel(serverLevel, entity);
            return;
        }
        data.setForm(HangedManComponent.FORM_RUG);
        data.sync(player);
        player.setForcedPose(Pose.SWIMMING);
        player.refreshDimensions();
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(ROOTED);
            speed.addTransientModifier(new AttributeModifier(ROOTED, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        FxHandler.play(serverLevel, "flesh_rug_spread", player.position(), 1);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 2f, 0.3f);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS, 1.5f, 0.4f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        if (HangedManUtil.data(player).getForm() != HangedManComponent.FORM_RUG || !HangedManUtil.consumeReserve(player, 0.3f)) {
            cancel(serverLevel, entity);
            return;
        }
        AABB area = new AABB(player.getX() - HALF_SIZE, player.getY() - 0.5, player.getZ() - HALF_SIZE,
                player.getX() + HALF_SIZE, player.getY() + 1.5, player.getZ() + HALF_SIZE);
        boolean damageTick = player.tickCount % 20 < tickRate;
        for (LivingEntity victim : serverLevel.getEntitiesOfClass(LivingEntity.class, area, e -> e != player && e.isAlive() && e.onGround())) {
            if (!AbilityUtil.mayTarget(player, victim)) continue;
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 15, 2, false, true));
            victim.setSprinting(false);
            victim.setDeltaMovement(victim.getDeltaMovement().multiply(1, 0, 1));
            victim.hurtMarked = true;
            if (damageTick && HangedManUtil.fleshHit(serverLevel, player, victim, 1.5f)) {
                victim.invulnerableTime = 0;
                HangedManUtil.addReserve(player, 0.5f);
            }
        }
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        HangedManComponent data = HangedManUtil.data(player);
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(ROOTED);
        if (data.getForm() != HangedManComponent.FORM_RUG) return;
        data.setForm(HangedManComponent.FORM_NORMAL);
        data.sync(player);
        player.setForcedPose(null);
        player.refreshDimensions();
        FxHandler.play(serverLevel, "blood_rise", player.position(), FxHandler.bodyScale(player));
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.5f, 0.6f);
    }
}
