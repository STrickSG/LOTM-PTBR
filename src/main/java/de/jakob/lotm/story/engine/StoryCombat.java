package de.jakob.lotm.story.engine;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.story.objective.StoryEvent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class StoryCombat {

    public static final String UNKILLABLE_TAG = "lotm_story_unkillable";
    public static final String BOSS_TAG = "lotm_story_boss";

    private static final String GUARD = "lotmStoryDeathGuard";
    private static final String GUARD_ONCE = "lotmStoryDeathGuardOnce";
    private static final String GUARD_HEAL = "lotmStoryDeathGuardHeal";
    private static final double BOSS_BAR_RANGE = 48;

    private static final Map<UUID, Boss> BOSSES = new HashMap<>();

    private record Boss(ServerLevel level, ServerBossEvent bar) {}

    private StoryCombat() {}

    public static boolean isUnkillable(Entity entity) {
        return entity.getTags().contains(UNKILLABLE_TAG);
    }

    public static void setMaxHealth(LivingEntity entity, double health) {
        var attribute = entity.getAttribute(Attributes.MAX_HEALTH);
        if (attribute == null || health <= 0) return;
        attribute.setBaseValue(health);
        entity.setHealth(entity.getMaxHealth());
    }

    public static void setDeathGuard(ServerPlayer player, String trigger, boolean once, float heal) {
        CompoundTag data = player.getPersistentData();
        data.putString(GUARD, trigger);
        data.putBoolean(GUARD_ONCE, once);
        data.putFloat(GUARD_HEAL, heal);
    }

    public static void clearDeathGuard(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        data.remove(GUARD);
        data.remove(GUARD_ONCE);
        data.remove(GUARD_HEAL);
    }

    public static void trackBoss(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        entity.addTag(BOSS_TAG);
        Component name = entity.hasCustomName() ? entity.getCustomName() : entity.getName();
        ServerBossEvent bar = new ServerBossEvent(name, BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        Boss old = BOSSES.put(entity.getUUID(), new Boss(level, bar));
        if (old != null) old.bar().removeAllPlayers();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)) return;

        if (isUnkillable(entity)) {
            event.setCanceled(true);
            entity.setHealth(1f);
            entity.clearFire();
            return;
        }

        if (entity instanceof ServerPlayer player && player.getPersistentData().contains(GUARD)) {
            CompoundTag data = player.getPersistentData();
            String trigger = data.getString(GUARD);
            float heal = data.contains(GUARD_HEAL) ? data.getFloat(GUARD_HEAL) : 0.3f;
            if (data.getBoolean(GUARD_ONCE)) clearDeathGuard(player);
            event.setCanceled(true);
            player.setHealth(Math.max(1f, player.getMaxHealth() * heal));
            player.clearFire();
            player.invulnerableTime = 40;
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 4, false, false, false));
            level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 40, 0.4, 0.8, 0.4, 0.02);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(),
                    SoundSource.PLAYERS, 0.8f, 1.4f);
            if (!trigger.isEmpty()) StoryManager.fireEvent(new StoryEvent.Trigger(player, trigger, 1));
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (BOSSES.isEmpty() || server.getTickCount() % 5 != 0) return;
        Iterator<Map.Entry<UUID, Boss>> it = BOSSES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Boss> e = it.next();
            Boss boss = e.getValue();
            Entity entity = boss.level().getEntity(e.getKey());
            if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
                boss.bar().removeAllPlayers();
                it.remove();
                continue;
            }
            boss.bar().setProgress(Math.max(0f, Math.min(1f, living.getHealth() / living.getMaxHealth())));
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                boolean near = p.level() == boss.level() && p.distanceTo(living) < BOSS_BAR_RANGE;
                if (near && !boss.bar().getPlayers().contains(p)) boss.bar().addPlayer(p);
                else if (!near && boss.bar().getPlayers().contains(p)) boss.bar().removePlayer(p);
            }
        }
    }

    @SubscribeEvent
    public static void onJoin(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity living)) return;
        if (living.getTags().contains(BOSS_TAG) && !BOSSES.containsKey(living.getUUID())) trackBoss(living);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        BOSSES.values().forEach(b -> b.bar().removeAllPlayers());
        BOSSES.clear();
        StoryAnchors.reset();
    }
}
