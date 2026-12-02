package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.network.packets.toServer.HoldAbilityPacket;
import de.jakob.lotm.util.BeyonderData;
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
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FleshBloodFusionAbility extends ToggleAbility {

    private static final Map<UUID, UUID> LOOP_FX = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> HOLDING = new ConcurrentHashMap<>();
    /** Host whose hold finished, and when: the cast that follows the release may fuse with exactly that host. */
    private static final Map<UUID, Channel> CHANNELED = new ConcurrentHashMap<>();

    private record Channel(UUID host, long time) {}

    private static final int HOLD_TICKS = 80;
    private static final int MIN_HOLD_TICKS = 20;
    private static final int HOST_REACH = 4;

    public FleshBloodFusionAbility(String id) {
        super(id);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeShared = false;
        isHoldable(HOLD_TICKS);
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

    private static LivingEntity hostInReach(LivingEntity entity) {
        LivingEntity host = AbilityUtil.getTargetEntity(entity, HOST_REACH, 1.2f, true, true);
        return host != null && canInhabit(host) && host.distanceTo(entity) <= HOST_REACH + 1 ? host : null;
    }

    private static int sequenceOf(LivingEntity entity) {
        return BeyonderData.isBeyonder(entity) ? BeyonderData.getSequence(entity) : LOTMCraft.NON_BEYONDER_SEQ;
    }

    private int holdTicks(LivingEntity caster, LivingEntity host) {
        int lead = sequenceOf(host) - AbilityUtil.getSeqWithArt(caster, this);
        return lead <= 0 ? HOLD_TICKS : Math.max(MIN_HOLD_TICKS, HOLD_TICKS - 20 * lead);
    }

    private float rejectChance(LivingEntity caster, LivingEntity host) {
        if (!BeyonderData.isBeyonder(host)) return 0f;
        int gap = AbilityUtil.getSeqWithArt(caster, this) - sequenceOf(host);
        if (gap > 0) return Math.min(0.95f, 0.5f + 0.15f * gap);
        return gap == 0 ? 0.3f : 0f;
    }

    @Override
    public int getHoldTime(LivingEntity entity, int subIndex) {
        if (entity instanceof Player player && isFused(player)) return 0;
        LivingEntity host = hostInReach(entity);
        if (host == null) return 0;
        // the client only needs to know a hold is coming; the server sends the real length with the hold progress
        return entity.level().isClientSide ? HOLD_TICKS : holdTicks(entity, host);
    }

    @Override
    public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (!(entity instanceof ServerPlayer player)) return;
        LivingEntity host = hostInReach(player);
        if (host == null) {
            if (HOLDING.remove(player.getUUID()) != null) {
                HoldAbilityPacket.resetCharge(player.getUUID());
                CHANNELED.remove(player.getUUID());
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.flesh_blood_fusion.hold").withColor(HangedManUtil.FLESH_COLOR));
            }
            return;
        }
        UUID previous = HOLDING.put(player.getUUID(), host.getUUID());
        if (previous != null && !previous.equals(host.getUUID())) {
            HoldAbilityPacket.resetCharge(player.getUUID());
            CHANNELED.remove(player.getUUID());
            return;
        }
        if (previous == null) {
            FxHandler.playAtFeet(level, "devour_engulf", host);
            level.playSound(null, host.blockPosition(), SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS, 1.0f, 0.5f);
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.flesh_blood_fusion.fusing", host.getDisplayName()).withColor(HangedManUtil.FLESH_COLOR));
        }
        player.setDeltaMovement(0, Math.min(0, player.getDeltaMovement().y), 0);
        player.hurtMarked = true;
        if (ticks >= holdTime) CHANNELED.put(player.getUUID(), new Channel(host.getUUID(), level.getGameTime()));
    }

    @Override
    public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        HOLDING.remove(entity.getUUID());
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        LivingEntity host = hostInReach(player);
        Channel channel = CHANNELED.remove(player.getUUID());
        HOLDING.remove(player.getUUID());
        if (host != null && (channel == null || !channel.host().equals(host.getUUID()) || serverLevel.getGameTime() - channel.time() > 40)) {
            // never held long enough next to this host: the toggle's own tick turns the ability back off
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.flesh_blood_fusion.hold").withColor(HangedManUtil.FLESH_COLOR));
            return;
        }
        if (!HangedManUtil.consumeReserve(player, 8)) {
            cancel(serverLevel, entity);
            return;
        }
        HangedManComponent data = HangedManUtil.data(player);
        if (host != null && random.nextFloat() < rejectChance(player, host)) {
            FxHandler.play(serverLevel, "flesh_bullet_impact", host.position().add(0, host.getBbHeight() * 0.5, 0), 2);
            serverLevel.playSound(null, host.blockPosition(), SoundEvents.SLIME_HURT, SoundSource.PLAYERS, 1.4f, 0.5f);
            Vec3 push = player.position().subtract(host.position()).normalize().scale(1.1);
            player.push(push.x, 0.35, push.z);
            player.hurtMarked = true;
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false));
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.flesh_blood_fusion.rejected", host.getDisplayName()).withColor(HangedManUtil.FLESH_COLOR));
            return;
        }
        FxHandler.play(serverLevel, "blood_melt", player.position(), FxHandler.bodyScale(player));
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS, 1.2f, 0.5f);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.2f, 0.4f);

        if (host != null) {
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
                if (sequenceOf(living) - AbilityUtil.getSeqWithArt(player, this) >= 2) {
                    living.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.CORROSION, player), Float.MAX_VALUE);
                    if (living.isAlive()) living.kill();
                    HangedManUtil.addReserve(player, 15);
                } else {
                    living.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.CORROSION, player), living.getMaxHealth() * 0.5f);
                    HangedManUtil.addReserve(player, 7.5f);
                }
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
