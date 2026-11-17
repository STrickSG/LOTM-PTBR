package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FleshBloodFusionAbility extends ToggleAbility {

    private static final Map<UUID, UUID> LOOP_FX = new ConcurrentHashMap<>();

    public FleshBloodFusionAbility(String id) {
        super(id);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeShared = false;
    }

    public static FleshBloodFusionAbility get() {
        return LOTMCraft.abilityHandler.getById("flesh_blood_fusion_ability") instanceof FleshBloodFusionAbility fusion ? fusion : null;
    }

    public static void forceStop(ServerLevel level, LivingEntity entity) {
        FleshBloodFusionAbility fusion = get();
        if (fusion != null && fusion.isActiveForEntity(entity)) fusion.cancel(level, entity);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0.4f;
    }

    private static boolean canInhabit(LivingEntity host) {
        return host instanceof Mob && !(host instanceof WitherBoss) && !(host instanceof EnderDragon)
                && host.getMaxHealth() <= 200 && host.isAlive();
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        if (!HangedManUtil.consumeReserve(player, 8)) {
            cancel(serverLevel, entity);
            return;
        }
        HangedManComponent data = HangedManUtil.data(player);
        FxHandler.play(serverLevel, "blood_melt", player.position(), FxHandler.bodyScale(player));
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS, 1.2f, 0.5f);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.2f, 0.4f);

        LivingEntity host = AbilityUtil.getTargetEntity(player, 4, 1.2f, true, true);
        if (host != null && canInhabit(host)) {
            data.setHost(host);
            FxHandler.playAtFeet(serverLevel, "devour_engulf", host);
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, false, false, false));
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.flesh_blood_fusion.host", host.getDisplayName()).withColor(HangedManUtil.FLESH_COLOR));
        } else {
            data.setPuddle();
            player.setForcedPose(Pose.SWIMMING);
            player.refreshDimensions();
            UUID loop = FxHandler.playAtFeet(serverLevel, "blood_puddle_loop", player);
            LOOP_FX.put(player.getUUID(), loop);
        }
        data.sync(player);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        HangedManComponent data = HangedManUtil.data(player);
        if (data.getForm() == HangedManComponent.FORM_NORMAL || !HangedManUtil.consumeReserve(player, 0.4f)) {
            cancel(serverLevel, entity);
            return;
        }
        if (data.isPuddle()) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20, 1, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20, 0, false, false, false));
            if (player.getForcedPose() != Pose.SWIMMING) player.setForcedPose(Pose.SWIMMING);
        } else if (data.isInHost() && serverLevel.getEntity(data.getHostUUID()) instanceof LivingEntity host) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.flesh_blood_fusion.host_status",
                    host.getDisplayName(), (int) host.getHealth(), (int) host.getMaxHealth()).withColor(HangedManUtil.FLESH_COLOR));
        }
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        HangedManComponent data = HangedManUtil.data(player);
        if (data.isInHost()) {
            Entity host = data.getHostUUID() == null ? null : serverLevel.getEntity(data.getHostUUID());
            if (host instanceof LivingEntity living && living.isAlive()) {
                player.teleportTo(living.getX(), living.getY(), living.getZ());
                FxHandler.play(serverLevel, "flesh_bomb_explode", living.position(), Math.max(0.6, living.getBbHeight() / 1.8));
                living.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.CORROSION, player), Float.MAX_VALUE);
                if (living.isAlive()) living.kill();
                HangedManUtil.addReserve(player, 15);
            }
        }
        UUID loop = LOOP_FX.remove(player.getUUID());
        if (loop != null) FxHandler.cancelOnEntity(serverLevel, loop);
        if (data.getForm() != HangedManComponent.FORM_NORMAL) {
            FxHandler.play(serverLevel, "blood_rise", player.position(), FxHandler.bodyScale(player));
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.2f, 0.7f);
        }
        player.setForcedPose(null);
        player.refreshDimensions();
        player.removeEffect(MobEffects.INVISIBILITY);
        data.clearForm();
        data.sync(player);
    }

    public static void tickHost(ServerPlayer player) {
        HangedManComponent data = HangedManUtil.data(player);
        if (!data.isInHost()) return;
        Entity host = data.getHostUUID() == null ? null : player.serverLevel().getEntity(data.getHostUUID());
        if (!(host instanceof LivingEntity living) || !living.isAlive()) {
            forceStop(player.serverLevel(), player);
            return;
        }
        if (player.tickCount % 2 == 0 && player.distanceToSqr(living) > 0.01) {
            player.connection.teleport(living.getX(), living.getY(), living.getZ(), player.getYRot(), player.getXRot());
        }
        player.setDeltaMovement(0, 0, 0);
        player.fallDistance = 0;
        if (player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, false, false, false));
        }
    }

    public static boolean isFused(Player player) {
        return HangedManUtil.data(player).getForm() != HangedManComponent.FORM_NORMAL;
    }
}
