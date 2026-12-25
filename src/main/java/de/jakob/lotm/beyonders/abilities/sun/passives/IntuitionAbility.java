package de.jakob.lotm.beyonders.abilities.sun.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.sun.SunPurity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class IntuitionAbility extends PassiveAbility {

    private static IntuitionAbility instance;
    private static final int COLOR = 0xffd04f;
    private static final long REPEAT_TICKS = 30 * 20;
    private static final Map<UUID, Map<String, Long>> COOLDOWNS = new HashMap<>();

    public IntuitionAbility(String id) {
        super(id);
        instance = this;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 4));
    }

    private static boolean has(LivingEntity e) {
        return instance != null && e instanceof ServerPlayer && BeyonderData.isBeyonder(e) && instance.shouldApplyTo(e);
    }

    private static void warn(ServerPlayer holder, String key, Component message) {
        long now = holder.level().getGameTime();
        Map<String, Long> map = COOLDOWNS.computeIfAbsent(holder.getUUID(), k -> new HashMap<>());
        if (map.getOrDefault(key, 0L) > now) return;
        map.put(key, now + REPEAT_TICKS);
        AbilityUtil.sendActionBar(holder, Component.literal("☀ ").append(message).withColor(COLOR));
        holder.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .7f, 1.8f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || entity.tickCount % 20 != 0 || !(entity instanceof ServerPlayer holder)) return;
        int seq = BeyonderData.getSequence(holder);
        for (LivingEntity e : serverLevel.getEntitiesOfClass(LivingEntity.class, holder.getBoundingBox().inflate(60))) {
            if (e == holder || !e.isAlive() || AllyUtil.areAllies(holder, e)) continue;
            double d = e.distanceTo(holder);
            if (e instanceof Player p && !p.isSpectator() && d <= 40) {
                warn(holder, "player:" + e.getUUID(), Component.translatable("ability.lotmcraft.intuition.player"));
            }
            if (SunPurity.isEvil(e) && (BeyonderData.isBeyonder(e) || e instanceof Player) && d <= 60) {
                warn(holder, "evil:" + e.getUUID(), Component.translatable("ability.lotmcraft.intuition.evil"));
            }
            if (SunPurity.isSpiritCreature(e) && d <= 40
                    && (!BeyonderData.isBeyonder(e) || BeyonderData.getSequence(e) <= seq)) {
                warn(holder, "spirit:" + e.getUUID(), Component.translatable("ability.lotmcraft.intuition.spirit"));
            }
        }
    }

    public static void onConvergence(ServerPlayer player) {
        if (has(player)) warn(player, "convergence", Component.translatable("ability.lotmcraft.intuition.convergence"));
    }

    private static List<ServerPlayer> holdersAlliedTo(LivingEntity victim) {
        if (!(victim.level() instanceof ServerLevel level)) return List.of();
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            if (p != victim && has(p) && AllyUtil.areAllies(p, victim)) out.add(p);
        }
        return out;
    }

    @SubscribeEvent
    public static void onAllyHurt(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !(victim instanceof Player)) return;
        boolean serious = event.getNewDamage() >= victim.getMaxHealth() * 0.3f || victim.getHealth() <= victim.getMaxHealth() * 0.3f;
        if (!serious || victim.isDeadOrDying()) return;
        for (ServerPlayer holder : holdersAlliedTo(victim)) {
            warn(holder, "hurt:" + victim.getUUID(), Component.translatable("ability.lotmcraft.intuition.ally_hurt", victim.getDisplayName()));
        }
    }

    @SubscribeEvent
    public static void onAllyDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !(victim instanceof Player)) return;
        for (ServerPlayer holder : holdersAlliedTo(victim)) {
            warn(holder, "death:" + victim.getUUID(), Component.translatable("ability.lotmcraft.intuition.ally_killed", victim.getDisplayName()));
        }
    }

    @SubscribeEvent
    public static void onAbilityUsed(AbilityUsedEvent event) {
        LivingEntity user = event.getEntity();
        if (user == null || !(user.level() instanceof ServerLevel level)) return;
        for (ServerPlayer holder : level.players()) {
            if (holder == user || holder.distanceToSqr(user) > 70 * 70 || !has(holder) || AllyUtil.areAllies(holder, user)) continue;
            warn(holder, "ability:" + user.getUUID(), Component.translatable("ability.lotmcraft.intuition.ability"));
        }
    }
}
