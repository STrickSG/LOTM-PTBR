package de.jakob.lotm.util.helper.subordinates;

import de.jakob.lotm.attachments.MarionetteComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TeamComponent;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.goals.SubordinateFollowGoal;
import de.jakob.lotm.entity.goals.SubordinateStayGoal;
import de.jakob.lotm.entity.goals.SubordinateTargetGoal;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.mixin.EntityAccessor;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class SubordinateUtils {

    private static final Map<Mob, List<SuspendedGoal>> SUSPENDED_TARGET_GOALS = new WeakHashMap<>();
    private static final Map<String, Long> HIGHLIGHTS = new ConcurrentHashMap<>();

    private record SuspendedGoal(int priority, Goal goal) {}

    public static boolean turnEntityIntoSubordinate(LivingEntity entity, LivingEntity controller) {
        if (entity == null || controller == null || entity == controller) return false;
        if (entity instanceof Player) return false;

        SubordinateComponent component = entity.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        if (component.isSubordinate()) {
            return component.isControlledBy(controller.getStringUUID());
        }

        component.clear();
        component.setSubordinate(true);
        component.setControllerUUID(controller.getStringUUID());

        if (entity instanceof Mob mob) {
            applyGoals(mob);
            // Otherwise hostile subordinates despawn as soon as their controller walks away
            mob.setPersistenceRequired();
        }

        MinecraftServer server = entity.getServer();
        if (server != null) {
            SubordinateIndex index = SubordinateIndex.get(server);
            index.clearPendingRelease(entity.getUUID());
            index.update(entity, component);
        }
        return true;
    }

    public static void release(LivingEntity entity) {
        if (entity == null) return;
        SubordinateComponent component = entity.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        component.clear();

        if (entity instanceof Mob mob) {
            removeGoals(mob);
            mob.setTarget(null);
            mob.getNavigation().stop();
        }

        MinecraftServer server = entity.getServer();
        if (server != null) {
            SubordinateIndex.get(server).remove(entity.getUUID());
        }
    }

    public static boolean release(MinecraftServer server, UUID entityId, UUID controller) {
        SubordinateIndex index = SubordinateIndex.get(server);
        LivingEntity loaded = findLoaded(server, entityId);
        if (loaded != null) {
            if (!isSubordinateOf(loaded, controller)) return false;
            release(loaded);
            return true;
        }
        SubordinateIndex.Entry entry = index.getEntry(entityId);
        if (entry == null || !controller.equals(entry.controller)) return false;
        index.markPendingRelease(entityId);
        return true;
    }

    public static void applyGoals(Mob mob) {
        mob.goalSelector.removeAllGoals(g -> g instanceof SubordinateFollowGoal || g instanceof SubordinateStayGoal);
        mob.targetSelector.removeAllGoals(g -> g instanceof SubordinateTargetGoal);

        List<SuspendedGoal> suspended = SUSPENDED_TARGET_GOALS.computeIfAbsent(mob, m -> new ArrayList<>());
        for (WrappedGoal wrapped : new ArrayList<>(mob.targetSelector.getAvailableGoals())) {
            if (wrapped.getGoal() instanceof TargetGoal) {
                suspended.add(new SuspendedGoal(wrapped.getPriority(), wrapped.getGoal()));
            }
        }
        mob.targetSelector.removeAllGoals(g -> g instanceof TargetGoal);

        mob.goalSelector.addGoal(0, new SubordinateFollowGoal(mob));
        mob.goalSelector.addGoal(1, new SubordinateStayGoal(mob));
        mob.targetSelector.addGoal(0, new SubordinateTargetGoal(mob));
        mob.setTarget(null);
    }

    private static void removeGoals(Mob mob) {
        mob.goalSelector.removeAllGoals(g -> g instanceof SubordinateFollowGoal || g instanceof SubordinateStayGoal);
        mob.targetSelector.removeAllGoals(g -> g instanceof SubordinateTargetGoal);
        List<SuspendedGoal> suspended = SUSPENDED_TARGET_GOALS.remove(mob);
        if (suspended == null) return;
        for (SuspendedGoal goal : suspended) {
            mob.targetSelector.addGoal(goal.priority(), goal.goal());
        }
    }

    public static boolean isSubordinate(LivingEntity entity) {
        return entity != null && entity.getData(ModAttachments.SUBORDINATE_COMPONENT.get()).isSubordinate();
    }

    public static boolean isSubordinateOf(LivingEntity entity, UUID controller) {
        return entity != null && controller != null
                && entity.getData(ModAttachments.SUBORDINATE_COMPONENT.get()).isControlledBy(controller.toString());
    }

    @Nullable
    public static UUID getControllerUUID(LivingEntity entity) {
        SubordinateComponent component = entity.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        if (!component.isSubordinate()) return null;
        try {
            return UUID.fromString(component.getControllerUUID());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static List<LivingEntity> getLoadedSubordinates(LivingEntity controller) {
        MinecraftServer server = controller.getServer();
        if (server == null) return new ArrayList<>();
        List<LivingEntity> result = new ArrayList<>();
        for (UUID id : SubordinateIndex.get(server).forController(controller.getUUID()).keySet()) {
            LivingEntity entity = findLoaded(server, id);
            if (entity != null && entity.isAlive() && isSubordinateOf(entity, controller.getUUID())) {
                result.add(entity);
            }
        }
        return result;
    }

    @Nullable
    public static LivingEntity findLoaded(MinecraftServer server, UUID id) {
        SubordinateIndex.Entry entry = SubordinateIndex.get(server).getEntry(id);
        if (entry != null) {
            for (ServerLevel level : server.getAllLevels()) {
                if (!level.dimension().location().toString().equals(entry.dimension)) continue;
                if (level.getEntity(id) instanceof LivingEntity living) return living;
            }
        }
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof LivingEntity living) return living;
        }
        return null;
    }

    public static boolean isFriendly(UUID controllerUUID, @Nullable LivingEntity controller, LivingEntity target) {
        if (target == null || controllerUUID == null) return false;
        if (target.getUUID().equals(controllerUUID)) return true;

        SubordinateComponent targetSub = target.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        if (targetSub.isControlledBy(controllerUUID.toString())) return true;

        MarionetteComponent marionette = target.getData(ModAttachments.MARIONETTE_COMPONENT.get());
        if (marionette.isMarionette() && controllerUUID.toString().equals(marionette.getControllerUUID())) return true;

        if (controller != null && AllyUtil.isAlly(controller, target.getUUID())) return true;

        if (target instanceof Player && controller instanceof Player) {
            TeamComponent mine = controller.getData(ModAttachments.TEAM_COMPONENT.get());
            TeamComponent theirs = target.getData(ModAttachments.TEAM_COMPONENT.get());
            String me = controllerUUID.toString();
            String them = target.getStringUUID();
            if (mine.hasMember(them) || theirs.hasMember(me)) return true;
            if (me.equals(theirs.leaderUUID()) || them.equals(mine.leaderUUID())) return true;
            return !mine.leaderUUID().isEmpty() && mine.leaderUUID().equals(theirs.leaderUUID());
        }
        return false;
    }

    public static void highlightFor(LivingEntity entity, ServerPlayer player, int ticks) {
        if (entity.hasEffect(ModEffects.SCENT_MASKING)) return;

        // overlapping highlights: only the one that ends last clears the glow
        String key = player.getUUID() + ":" + entity.getUUID();
        HIGHLIGHTS.merge(key, entity.level().getGameTime() + ticks, Math::max);
        for (int t = 0; t < ticks; t += 20) {
            int delay = t;
            ServerScheduler.scheduleDelayed(delay, () -> {
                if (entity.isAlive() && player.connection != null) setGlowingForPlayer(entity, player, true);
            });
        }
        ServerScheduler.scheduleDelayed(ticks, () -> {
            Long until = HIGHLIGHTS.get(key);
            if (until != null && until - entity.level().getGameTime() > 1) return;
            HIGHLIGHTS.remove(key);
            if (player.connection != null) setGlowingForPlayer(entity, player, entity.isCurrentlyGlowing());
        });
    }

    private static void setGlowingForPlayer(Entity entity, ServerPlayer player, boolean glowing) {
        EntityDataAccessor<Byte> flagsId = EntityAccessor.getSharedFlagsId();
        byte flags = entity.getEntityData().get(flagsId);
        flags = glowing ? (byte) (flags | 0x40) : (byte) (flags & ~0x40);
        List<SynchedEntityData.DataValue<?>> values = List.of(SynchedEntityData.DataValue.create(flagsId, flags));
        player.connection.send(new ClientboundSetEntityDataPacket(entity.getId(), values));
    }
}
