package de.jakob.lotm.beyonders.abilities.justiciar;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class PunishmentAbility extends Ability {

    public static final Map<UUID, UUID> CASTER_TO_TARGET  = new ConcurrentHashMap<>();
    public static final Map<UUID, UUID> TARGET_TO_CASTER  = new ConcurrentHashMap<>();
    public static final Map<UUID, Long> PUNISHMENT_EXPIRY = new ConcurrentHashMap<>();

    private static final int    DURATION = 20 * 60 * 5;
    private static final Random RAND     = new Random();

    public PunishmentAbility(String id) {
        super(id, 5f, "punishment");
        interactionRadius = 20;
        hasOptimalDistance = false;
        postsUsedAbilityEventManually = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("justiciar", 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 150;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        ServerLevel serverLevel = (ServerLevel) level;
        UUID casterUUID = entity.getUUID();

        if (CASTER_TO_TARGET.containsKey(casterUUID)) {
            cancelPunishment(casterUUID, serverLevel);
            spawnDismissEffect(serverLevel, entity.position());
            if (entity instanceof ServerPlayer player) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.punishment.cancelled")
                        .withStyle(ChatFormatting.YELLOW));
            }
            return;
        }

        LivingEntity target = AbilityUtil.getTargetEntity(entity, (int) (20 * multiplier(entity)), 1.5f);
        if (target == null) {
            if (entity instanceof ServerPlayer player) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.punishment.no_target")
                        .withStyle(ChatFormatting.RED));
            }
            return;
        }

        UUID targetUUID = target.getUUID();
        CASTER_TO_TARGET.put(casterUUID, targetUUID);
        TARGET_TO_CASTER.put(targetUUID, casterUUID);
        PUNISHMENT_EXPIRY.put(casterUUID, serverLevel.getGameTime() + DURATION);

        ServerScheduler.scheduleForDuration(0, 5, DURATION, () -> {
            if(target.isAlive())
                entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 10, 0, false, false));
        });

        spawnMarkingEffect(serverLevel, entity, target);

        if (entity instanceof ServerPlayer player) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.punishment.marked_prefix")
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(target.getDisplayName().getString()).withStyle(ChatFormatting.WHITE))
                    .append(Component.translatable("ability.lotmcraft.punishment.marked_suffix").withStyle(ChatFormatting.GOLD)));
        }

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, entity.position(), entity, this, interactionFlags, interactionRadius, 20 * 2));
    }

    private static void spawnMarkingEffect(ServerLevel level, LivingEntity caster, LivingEntity target) {
        level.playSound(null, caster.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8f, 0.6f);
        level.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 0.5f);
        level.playSound(null, target.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7f, 0.55f);

        FxHandler.playAtFeet(level, "punishment_oath", caster);
        FxHandler.playAtFeet(level, "punishment_mark", target);
    }

    private static void spawnDismissEffect(ServerLevel level, Vec3 pos) {
        level.playSound(null, BlockPos.containing(pos), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8f, 0.7f);
        level.playSound(null, BlockPos.containing(pos), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5f, 1.6f);
        FxHandler.play(level, "punishment_dismiss", pos, 1);
    }

    private static void spawnTriggerEffect(ServerLevel level, LivingEntity caster, LivingEntity target) {
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4f, 0.5f);
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.1f);
        level.playSound(null, target.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.5f, 0.6f);

        if (caster != null) {
            level.playSound(null, caster.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.8f);
            FxHandler.playAtFeet(level, "punishment_reward", caster);
        }

        FxHandler.playAtFeet(level, "punishment_trigger", target);
    }

    public static void cancelPunishment(UUID casterUUID, ServerLevel serverLevel) {
        UUID targetUUID = CASTER_TO_TARGET.remove(casterUUID);
        if (targetUUID != null) TARGET_TO_CASTER.remove(targetUUID);
        PUNISHMENT_EXPIRY.remove(casterUUID);

        ServerPlayer casterPlayer = serverLevel.getServer().getPlayerList().getPlayer(casterUUID);
        if (casterPlayer != null) casterPlayer.removeEffect(MobEffects.GLOWING);
    }

    private static void triggerPunishment(UUID casterUUID, LivingEntity target, ServerLevel serverLevel, String reason) {
        Long expiry = PUNISHMENT_EXPIRY.get(casterUUID);
        if (expiry == null || serverLevel.getGameTime() > expiry) {
            cancelPunishment(casterUUID, serverLevel);
            return;
        }

        ServerPlayer casterPlayer = serverLevel.getServer().getPlayerList().getPlayer(casterUUID);
        if (casterPlayer != null) {
            applyRandomBuff(casterPlayer);
            AbilityUtil.sendActionBar(casterPlayer, Component.translatable("ability.lotmcraft.punishment.triggered_prefix")
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.translatable(reason).withStyle(ChatFormatting.WHITE)));
        }

        applyRandomDebuff(target);
        spawnTriggerEffect(serverLevel, casterPlayer, target);
    }

    private static void applyRandomBuff(LivingEntity entity) {
        entity.addEffect(switch (RAND.nextInt(5)) {
            case 0  -> new MobEffectInstance(MobEffects.DAMAGE_BOOST,      20 * 10, 1);
            case 1  -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED,    20 * 10, 1);
            case 2  -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 10, 1);
            case 3  -> new MobEffectInstance(MobEffects.REGENERATION,      20 * 10, 1);
            default -> new MobEffectInstance(MobEffects.ABSORPTION,        20 * 10, 1);
        });
        BeyonderData.addModifierWithTimeLimit(entity, "punishment_buff", 1.2, 20 * 5);
    }

    private static void applyRandomDebuff(LivingEntity entity) {
        entity.addEffect(switch (RAND.nextInt(5)) {
            case 0  -> new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 10, 1);
            case 1  -> new MobEffectInstance(MobEffects.WEAKNESS,          20 * 10, 1);
            case 2  -> new MobEffectInstance(MobEffects.BLINDNESS,         20 *  5, 0);
            case 3  -> new MobEffectInstance(MobEffects.POISON,            20 *  5, 1);
            default -> new MobEffectInstance(MobEffects.WITHER,            20 *  5, 0);
        });
        BeyonderData.addModifierWithTimeLimit(entity, "punishment_debuff", 0.7, 20 * 5);
    }

    @SubscribeEvent
    public static void onDamagePre(LivingDamageEvent.Pre event) {
        if (event.getEntity().level().isClientSide) return;
        ServerLevel serverLevel = (ServerLevel) event.getEntity().level();

        LivingEntity hurt     = event.getEntity();
        Entity       attacker = event.getSource().getEntity();
        if (!(attacker instanceof LivingEntity livingAttacker)) return;

        UUID markedTarget = CASTER_TO_TARGET.get(hurt.getUUID());
        if (markedTarget == null || !markedTarget.equals(livingAttacker.getUUID())) return;

        float amount = event.getNewDamage();
        event.setNewDamage(0f);
        livingAttacker.hurt(serverLevel.damageSources().magic(), amount);

        triggerPunishment(hurt.getUUID(), livingAttacker, serverLevel, "ability.lotmcraft.punishment.reason_attacking");
    }

    @SubscribeEvent
    public static void onAbilityUsed(AbilityUsedEvent event) {
        if (event.getLevel().isClientSide) return;
        ServerLevel serverLevel = event.getLevel();

        LivingEntity user      = event.getEntity();
        if(user == null) return;
        UUID casterUUID = TARGET_TO_CASTER.get(user.getUUID());
        if (casterUUID == null) return;

        ServerPlayer casterPlayer = serverLevel.getServer().getPlayerList().getPlayer(casterUUID);
        if (casterPlayer == null) return;

        if (event.getInteractionRadius() >= 30 && casterPlayer.distanceTo(user) <= 60) {
            triggerPunishment(casterUUID, user, serverLevel, "ability.lotmcraft.punishment.reason_large_area");
            return;
        }

        List<String> flags = event.getInteractionFlags();
        if ((flags.contains("imprison") || flags.contains("confinement"))
                && casterPlayer.distanceTo(user) <= event.getInteractionRadius()) {
            triggerPunishment(casterUUID, user, serverLevel, "ability.lotmcraft.punishment.reason_restriction");
        }
    }

    @SubscribeEvent
    public static void onEntityKilled(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (!(event.getEntity().level() instanceof ServerLevel serverLevel)) return;
        if(!(event.getSource().getEntity() instanceof LivingEntity)) return;

        UUID deadUUID = event.getEntity().getUUID();

        if(!TARGET_TO_CASTER.containsKey(deadUUID) || !TARGET_TO_CASTER.containsKey(event.getSource().getEntity().getUUID())) return;
        UUID casterOfKiller = TARGET_TO_CASTER.get(event.getSource().getEntity().getUUID());
        if (casterOfKiller != null) {
            triggerPunishment(casterOfKiller, (LivingEntity) event.getSource().getEntity(), serverLevel,
                    "ability.lotmcraft.punishment.reason_kill");
        }

        UUID casterWhoMarkedDead = TARGET_TO_CASTER.get(deadUUID);
        if (casterWhoMarkedDead != null) {
            ServerPlayer caster = serverLevel.getServer().getPlayerList().getPlayer(casterWhoMarkedDead);
            if (caster != null) {
                spawnDismissEffect(serverLevel, event.getEntity().position());
                caster.playSound(SoundEvents.BEACON_DEACTIVATE, 1.0f, 0.7f);
            }
            cancelPunishment(casterWhoMarkedDead, serverLevel);
        }
    }

    @SubscribeEvent
    public static void onBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) return;
        if (!(event.getEntity() instanceof LivingEntity livingPlacer)) return;

        if (event.getPlacedBlock().getBlock() != Blocks.FIRE
                && event.getPlacedBlock().getBlock() != Blocks.SOUL_FIRE) return;

        UUID casterUUID = TARGET_TO_CASTER.get(livingPlacer.getUUID());
        if (casterUUID == null) return;

        triggerPunishment(casterUUID, livingPlacer, serverLevel, "ability.lotmcraft.punishment.reason_arson");
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 20);
    }
}