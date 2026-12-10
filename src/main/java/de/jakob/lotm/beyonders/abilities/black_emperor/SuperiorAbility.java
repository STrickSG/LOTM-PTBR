package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.beyonders.abilities.black_emperor.passives.StrataAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;

@EventBusSubscriber
public class SuperiorAbility extends Ability {
    private static final Random RANDOM = new Random();

    public SuperiorAbility(String id) {
        super(id, 0);
        canBeCopied = false;
        canBeReplicated = false;
        canBeShared = false;
        canBeUsedInArtifact = false;
        cannotBeStolen = true;
        hasDynamicCooldown = true;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3000f, 1200f, 1000f, 700f));
        dynamicCooldown = new LinkedList<>(List.of(6, 7, 8, 10));
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!(entity instanceof ServerPlayer player)) return;

        LivingEntity target = AbilityUtil.getTargetEntity(player, 30, 3);
        if (!(target instanceof ServerPlayer targetPlayer) || target == player) {
            player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.superior_ability.no_valid_player_target_found", "§cNo valid player target found."));
            AbilityUtil.refund(player, this);
            return;
        }
        if(MagnifyAbility.cantMagnify(player, target) || StrataAbility.getPressuredTowardStacks(target, entity.getUUID()) < 15) {
            player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.superior_ability.player_is_too_powerful_for_you", "§cPlayer is too powerful for you to command."));
            AbilityUtil.refund(player, this);
            return;
        }
        StrataAbility.addStacksToward(target, entity.getUUID(), -15);
        assignTask(serverLevel, player, targetPlayer);

        serverLevel.sendParticles(ParticleTypes.SOUL, targetPlayer.getX(), targetPlayer.getY() + 1, targetPlayer.getZ(), 30, 0.5, 0.5, 0.5, 0.05);
        serverLevel.sendParticles(ParticleTypes.SQUID_INK, targetPlayer.getX(), targetPlayer.getY() + 1, targetPlayer.getZ(), 20, 0.5, 0.5, 0.5, 0.05);
    }

    private static void assignTask(ServerLevel level, ServerPlayer player, ServerPlayer target) {
        CompoundTag data = target.getPersistentData();
        int taskType = RANDOM.nextInt(6);

        data.putString("sup_player", player.getUUID().toString());
        data.putLong("sup_time", level.getGameTime() + 600); // 30 seconds default
        data.putString("sup_task", "");
        data.putString("sup_arg", "");
        data.putInt("sup_prog", 0);
        data.putInt("sup_goal", 0);

        String[] blocks = {"stone", "dirt", "oak_log", "cobblestone", "sand"};
        String[] mobs = {"zombie", "skeleton", "cow", "pig", "spider"};

        switch (taskType) {
            case 0 -> {
                String block = blocks[RANDOM.nextInt(blocks.length)];
                int goal = 5 + RANDOM.nextInt(10);
                data.putString("sup_task", "BREAK");
                data.putString("sup_arg", "minecraft:"+block);
                data.putInt("sup_goal", goal);
                target.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.superior_ability.superior_break_s_s", "§6[Superior] §fBreak %s %s!", String.valueOf(goal), String.valueOf(block)));
            }
            case 1 -> {
                String mob = mobs[RANDOM.nextInt(mobs.length)];
                int goal = 1 + RANDOM.nextInt(3);
                data.putString("sup_task", "KILL");
                data.putString("sup_arg", "minecraft:"+ mob);
                data.putInt("sup_goal", goal);
                target.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.superior_ability.superior_kill_s_s", "§6[Superior] §fKill %s %s!", String.valueOf(goal), String.valueOf(mob)));
            }
            case 2 -> {
                int goal = 2 + RANDOM.nextInt(4); // 2-5 hits
                data.putString("sup_task", "TAKE_DMG");
                data.putInt("sup_goal", goal);
                target.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.superior_ability.superior_take_damage_s_times", "§6[Superior] §fTake damage %s times!", String.valueOf(goal)));
            }
            case 3 -> {
                int goal = 1 + RANDOM.nextInt(3); // 1-3 items
                data.putString("sup_task", "DROP");
                data.putInt("sup_goal", goal);
                target.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.superior_ability.superior_drop_s_item_s", "§6[Superior] §fDrop %s item(s)!", String.valueOf(goal)));
            }
            case 4 -> {
                int goal = 5 + RANDOM.nextInt(6); // 5-10 crouches
                data.putString("sup_task", "SNEAK");
                data.putInt("sup_goal", goal);
                target.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.superior_ability.superior_crouch_s_times", "§6[Superior] §fCrouch %s times!", String.valueOf(goal)));
            }
            case 5 -> {
                int goal = 1 + RANDOM.nextInt(2); // 1-2 hits on another player
                data.putString("sup_task", "HIT_PLAYER");
                data.putInt("sup_goal", goal);
                target.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.superior_ability.superior_hit_another_player_s_time", "§6[Superior] §fHit another player %s time(s)!", String.valueOf(goal)));
            }
        }
    }

    private static void completeTask(ServerPlayer player) {
        player.getPersistentData().remove("sup_task");
        player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.superior_ability.superior_task_completed_you_are_spared", "§a[Superior] Task completed. You are spared."));
    }

    private static void punish(ServerPlayer player) {
//        int type = 0;
        int type = RANDOM.nextInt(6);
        ServerPlayer tasker = player.getServer().getPlayerList().getPlayer(UUID.fromString(player.getPersistentData().getString("sup_player")));
        switch (type) {
            case 0 -> {
                player.getPersistentData().putLong("sup_punish_lockout", player.level().getGameTime() + 200); // 10s
                AbilityUtil.sealAllTargetAbilities(tasker, player, "Superior's command", 200);
                player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.superior_ability.superior_punishment_abilities_locked_for_s", "§c[Superior] Punishment: Abilities locked for 10s!"));
            }
            case 1 -> {
                player.getPersistentData().putLong("sup_punish_spirit", player.level().getGameTime() + 200);
                player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.superior_ability.superior_punishment_spirituality_regeneration_halted", "§c[Superior] Punishment: Spirituality regeneration halted!"));
            }
            case 2 -> {
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
                player.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));

                List<MobEffectInstance> toRemove = new ArrayList<>();
                List<MobEffectInstance> toAdd = new ArrayList<>();

                player.getActiveEffects().forEach(effect -> {
                    if (effect.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) {
                        toRemove.add(effect);
                    }

                    if (effect.is(MobEffects.REGENERATION)) {
                        toAdd.add(new MobEffectInstance(MobEffects.POISON, effect.getDuration(), effect.getAmplifier()));
                    }
                    if (effect.is(MobEffects.MOVEMENT_SPEED)) {
                        toAdd.add(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, effect.getDuration(), effect.getAmplifier()));
                    }
                    if (effect.is(MobEffects.DIG_SPEED)) {
                        toAdd.add(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, effect.getDuration(), effect.getAmplifier()));
                    }
                    if (effect.is(MobEffects.DAMAGE_BOOST)) {
                        toAdd.add(new MobEffectInstance(MobEffects.WEAKNESS, effect.getDuration(), effect.getAmplifier()));
                    }
                    if (effect.is(MobEffects.DAMAGE_RESISTANCE)) {
                        toAdd.add(new MobEffectInstance(MobEffects.WEAKNESS, effect.getDuration(), 1));
                    }
                    if (effect.is(MobEffects.NIGHT_VISION)) {
                        toAdd.add(new MobEffectInstance(MobEffects.BLINDNESS, effect.getDuration(), 0));
                    }
                    if (effect.is(MobEffects.ABSORPTION)) {
                        toAdd.add(new MobEffectInstance(MobEffects.WITHER, effect.getDuration(), effect.getAmplifier()));
                    }
                    if (effect.is(MobEffects.HEALTH_BOOST)) {
                        toAdd.add(new MobEffectInstance(MobEffects.WITHER, effect.getDuration(), effect.getAmplifier()));
                    }
                });

                toRemove.forEach(e -> player.removeEffect(e.getEffect()));
                toAdd.forEach(player::addEffect);

                player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.superior_ability.superior_punishment_inverted_potions", "§c[Superior] Punishment: Inverted potions!"));
            }
            case 3 -> {
                String[] types = new String[]{"WEAKEN", "CHARM", "CONNECTION", "ARROGANCE"};
                if(tasker != null) BribeAbility.apply(player.level(), tasker, player, BribeAbility.BribeTypes.valueOf(types[RANDOM.nextInt(types.length)]));
                else {
                    player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 2));
                }
                player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.superior_ability.superior_punishment_bribe_applied", "§c[Superior] Punishment: Bribe applied!"));
            }
            case 4 -> {
                player.getPersistentData().putLong("sup_punish_delay", player.level().getGameTime() + 200);
                player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.superior_ability.superior_punishment_cast_times_delayed", "§c[Superior] Punishment: Cast times delayed!"));
            }
            case 5 -> {
                player.getPersistentData().putLong("sup_punish_immune", player.level().getGameTime() + 200);
                player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.superior_ability.superior_punishment_you_cannot_deal_damage", "§c[Superior] Punishment: You cannot deal damage for 10s!"));
            }
        }
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 3);
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        CompoundTag data = player.getPersistentData();
        if ("BREAK".equals(data.getString("sup_task"))) {
            String targetBlock = data.getString("sup_arg");
            String brokenBlock = BuiltInRegistries.BLOCK.getKey(event.getState().getBlock()).toString();
            if (brokenBlock.equals(targetBlock)) {
                int prog = data.getInt("sup_prog") + 1;
                if (prog >= data.getInt("sup_goal")) {
                    completeTask(player);
                } else {
                    data.putInt("sup_prog", prog);
                    player.displayClientMessage(Component.literal("§eProgress: " + prog + "/" + data.getInt("sup_goal")), true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        CompoundTag data = player.getPersistentData();
        if ("KILL".equals(data.getString("sup_task"))) {
            String targetMob = data.getString("sup_arg");
            String killedMob = BuiltInRegistries.ENTITY_TYPE.getKey(event.getEntity().getType()).toString();
            if (killedMob.equals(targetMob)) {
                int prog = data.getInt("sup_prog") + 1;
                if (prog >= data.getInt("sup_goal")) {
                    completeTask(player);
                } else {
                    data.putInt("sup_prog", prog);
                    player.displayClientMessage(Component.literal("§eProgress: " + prog + "/" + data.getInt("sup_goal")), true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CompoundTag data = player.getPersistentData();
            if ("TAKE_DMG".equals(data.getString("sup_task"))) {
                int prog = data.getInt("sup_prog") + 1;
                if (prog >= data.getInt("sup_goal")) {
                    completeTask(player);
                } else {
                    data.putInt("sup_prog", prog);
                    player.displayClientMessage(Component.literal("§eProgress: " + prog + "/" + data.getInt("sup_goal")), true);
                }
            }
        }

        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() instanceof ServerPlayer target && player != target) {
            CompoundTag data = player.getPersistentData();
            if ("HIT_PLAYER".equals(data.getString("sup_task"))) {
                int prog = data.getInt("sup_prog") + 1;
                if (prog >= data.getInt("sup_goal")) {
                    completeTask(player);
                } else {
                    data.putInt("sup_prog", prog);
                    player.displayClientMessage(Component.literal("§eProgress: " + prog + "/" + data.getInt("sup_goal")), true);
                }
            }
        }

        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            if (attacker.getPersistentData().getLong("sup_punish_immune") > attacker.level().getGameTime()) {
                event.setAmount(0);
            }
        }
    }

    @SubscribeEvent
    public static void onDrop(ItemTossEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        CompoundTag data = player.getPersistentData();
        if ("DROP".equals(data.getString("sup_task"))) {
            int prog = data.getInt("sup_prog") + 1;
            if (prog >= data.getInt("sup_goal")) {
                completeTask(player);
            } else {
                data.putInt("sup_prog", prog);
                player.displayClientMessage(Component.literal("§eProgress: " + prog + "/" + data.getInt("sup_goal")), true);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            CompoundTag data = player.getPersistentData();
            if(data.contains("sup_punish_spirit") && data.getLong("sup_punish_spirit") <= player.level().getGameTime()) data.remove("sup_punish_spirit");
            if(data.contains("sup_punish_lockout") && data.getLong("sup_punish_lockout") <= player.level().getGameTime()) data.remove("sup_punish_lockout");
            if(data.contains("sup_punish_delay") && data.getLong("sup_punish_delay") <= player.level().getGameTime()) data.remove("sup_punish_delay");
            if (data.contains("sup_task") && !data.getString("sup_task").isEmpty()) {
                long time = data.getLong("sup_time");
                if (player.level().getGameTime() > time) {
                    punish(player);
                    data.remove("sup_task");
                    continue;
                }
            }
            if(data.contains("sup_punish_spirit")){

                float amount = BeyonderData.getMaxSpirituality(BeyonderData.getPathway(player, true),
                        BeyonderData.getSequence(player, false, true), player) * 0.0006f;

                BeyonderData.reduceSpirituality(player, amount);
            }
            if ("SNEAK".equals(data.getString("sup_task"))) {
                if (player.isShiftKeyDown() && !data.getBoolean("sup_was_sneaking")) {
                    data.putBoolean("sup_was_sneaking", true);
                    int prog = data.getInt("sup_prog") + 1;
                    if (prog >= data.getInt("sup_goal")) {
                        completeTask(player);
                    } else {
                        data.putInt("sup_prog", prog);
                        player.displayClientMessage(
                                Component.literal("§eProgress: " + prog + "/" + data.getInt("sup_goal")), true);
                    }
                } else if (!player.isShiftKeyDown()) {
                    data.putBoolean("sup_was_sneaking", false);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onAbilityUsed(AbilityUseEvent event) {
        LivingEntity player = event.getEntity();
        if(player == null) return;
        if(!(player.level() instanceof ServerLevel serverLevel)) return;
        if (player.level().isClientSide) return;
        long now = player.level().getGameTime();
        long lockedUntil = player.getPersistentData().getLong("sup_punish_lockout");
        long delayUntil = player.getPersistentData().getLong("sup_punish_delay");

        if (lockedUntil > now) {
            event.setCanceled(true);
            int[] delays = new int[]{2,3,4};
            Ability ability = event.getAbility();
            event.setCanceled(true);
            ServerScheduler.scheduleDelayed(delays[RANDOM.nextInt(delays.length)]*20, () -> ability.useAbility(serverLevel, player));
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return false;
    }
}
