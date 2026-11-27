package de.jakob.lotm.beyonders.abilities.darkness.handlers;

import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.beyonders.abilities.darkness.NightmareAbility;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.common.SpiritVisionAbility;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.darkness_pathway.NightmareBodyEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncNightmareStatePacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class NightmareState {
    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();
    private static final DustParticleOptions SLEEPER = new DustParticleOptions(new Vector3f(0.9f, 0.08f, 0.08f), 1.4f);

    private NightmareState() {
    }

    private static final class State {
        private final UUID body;
        private final ResourceKey<Level> dimension;
        private final Vec3 position;
        private final float yRot;
        private final float xRot;
        private final Set<Integer> glowing = new HashSet<>();
        private boolean dreamed;

        private State(UUID body, ResourceKey<Level> dimension, Vec3 position, float yRot, float xRot) {
            this.body = body;
            this.dimension = dimension;
            this.position = position;
            this.yRot = yRot;
            this.xRot = xRot;
        }
    }

    public static boolean isActive(Entity entity) {
        return entity != null && STATES.containsKey(entity.getUUID());
    }

    public static void toggle(ServerPlayer player) {
        if (STATES.containsKey(player.getUUID())) {
            end(player);
            return;
        }
        if (player.level().dimension() == ModDimensions.DREAM_MAZE_DIMENSION_KEY) return;
        NightmareBodyEntity body = new NightmareBodyEntity(ModEntities.NIGHTMARE_BODY.get(), player.level());
        body.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        body.yBodyRot = player.yBodyRot;
        body.yHeadRot = player.yHeadRot;
        body.setOwner(player.getUUID());
        body.setSkin(player.getUUID());
        player.level().addFreshEntity(body);
        body.holdChunk();
        STATES.put(player.getUUID(), new State(body.getUUID(), player.level().dimension(), player.position(), player.getYRot(), player.getXRot()));
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, -1, 0, false, false));
        player.getAbilities().mayfly = true;
        player.onUpdateAbilities();
        PacketHandler.sendToPlayer(player, new SyncNightmareStatePacket(true));
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1f, 0.6f);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.nightmare.state_on").withColor(0xFF3300b5));
    }

    public record Home(ResourceKey<Level> dimension, Vec3 position, float yRot, float xRot) {
    }

    public static Home release(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        if (state == null) return null;
        ServerLevel level = player.server.getLevel(state.dimension);
        Entity body = level == null ? null : level.getEntity(state.body);
        Home home = new Home(state.dimension, body != null ? body.position() : state.position, state.yRot, state.xRot);
        finish(player, false);
        return home;
    }

    public static void end(ServerPlayer player) {
        finish(player, true);
    }

    private static void finish(ServerPlayer player, boolean teleport) {
        State state = STATES.remove(player.getUUID());
        if (state == null) return;
        for (int id : state.glowing) {
            Entity entity = player.level().getEntity(id);
            if (entity != null) SpiritVisionAbility.setGlowingForPlayer(entity, player, false);
        }
        ServerLevel level = player.server.getLevel(state.dimension);
        if (level != null) {
            Entity body = level.getEntity(state.body);
            Vec3 back = body != null ? body.position() : state.position;
            if (body != null) body.discard();
            if (teleport) player.teleportTo(level, back.x, back.y, back.z, state.yRot, state.xRot);
        }
        player.removeEffect(MobEffects.INVISIBILITY);
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        player.resetFallDistance();
        PacketHandler.sendToPlayer(player, new SyncNightmareStatePacket(false));
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.nightmare.state_off").withColor(0xFF3300b5));
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 5 != 0) return;
        State state = STATES.get(player.getUUID());
        if (state == null) return;
        if (player.level().dimension() == ModDimensions.DREAM_MAZE_DIMENSION_KEY) {
            state.dreamed = true;
            return;
        }
        ServerLevel home = player.server.getLevel(state.dimension);
        Entity body = home == null ? null : home.getEntity(state.body);
        if (state.dreamed || player.level().dimension() != state.dimension || body == null || !body.isAlive()
                || player.position().distanceTo(body.position()) > 96 + 32 * Math.max(0, 7 - BeyonderData.getSequence(player))) {
            end(player);
            return;
        }
        Set<Integer> seen = new HashSet<>();
        for (LivingEntity target : player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(32),
                target -> target != player && target != body && target.isAlive())) {
            seen.add(target.getId());
            if (state.glowing.add(target.getId())) SpiritVisionAbility.setGlowingForPlayer(target, player, true);
            if (target.isSleeping() || NightmareAbility.isDreaming(target)) {
                player.serverLevel().sendParticles(player, SLEEPER, true, target.getX(), target.getY() + target.getBbHeight() + 0.3, target.getZ(), 6, 0.25, 0.2, 0.25, 0);
            }
        }
        state.glowing.removeIf(id -> {
            if (seen.contains(id)) return false;
            Entity entity = player.level().getEntity(id);
            if (entity != null) SpiritVisionAbility.setGlowingForPlayer(entity, player, false);
            return true;
        });
    }

    private static boolean restricted(Entity entity) {
        return isActive(entity) && entity.level().dimension() != ModDimensions.DREAM_MAZE_DIMENSION_KEY;
    }

    private static void block(Entity entity, ICancellableEvent event) {
        if (!entity.level().isClientSide && restricted(entity)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        block(event.getEntity(), event);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        block(event.getEntity(), event);
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        block(event.getEntity(), event);
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        block(event.getEntity(), event);
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        block(event.getEntity(), event);
    }

    @SubscribeEvent
    public static void onInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        block(event.getEntity(), event);
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        block(event.getPlayer(), event);
    }

    @SubscribeEvent
    public static void onAbility(AbilityUseEvent event) {
        if (event.getAbility() instanceof NightmareAbility) return;
        block(event.getEntity(), event);
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (restricted(event.getNewAboutToBeSetTarget())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && restricted(player)) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getEntity() instanceof NightmareBodyEntity body) || event.getEntity().level().isClientSide) return;
        for (Map.Entry<UUID, State> entry : STATES.entrySet()) {
            if (!entry.getValue().body.equals(body.getUUID())) continue;
            if (!(body.getServer().getPlayerList().getPlayer(entry.getKey()) instanceof ServerPlayer owner)) return;
            event.setCanceled(true);
            end(owner);
            owner.hurt(event.getSource(), event.getAmount());
            return;
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) end(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) end(player);
    }
}
