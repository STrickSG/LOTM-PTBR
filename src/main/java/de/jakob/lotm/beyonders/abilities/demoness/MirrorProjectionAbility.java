package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessStatus;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorClones;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorWorld;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.shapeShifting.ShapeShiftingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MirrorProjectionAbility extends Ability {

    public static final int RANGE = 1000;
    private static final Set<UUID> PROJECTING = ConcurrentHashMap.newKeySet();

    public MirrorProjectionAbility(String id) {
        super(id, 30);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeShared = false;
        canBeUsedInArtifact = false;
        canBeUsedWhileControlling = false;
        hasOptimalDistance = false;
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(10, 15, 20, 25, 30));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(8000f, 4000f, 2400f, 1600f, 1200f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1200;
    }

    public static boolean isProjecting(LivingEntity entity) {
        return PROJECTING.contains(entity.getUUID());
    }

    @Override
    public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
        if (!super.canUse(entity, hasToHaveAbility, doesConsumeSpirituality, isCopied)) return false;
        if (!(entity.level() instanceof ServerLevel level) || MirrorWorld.isMirrorWorld(level)) return true;
        if (DemonessUtil.lookedAtMirror(entity, 32) != null || DemonessUtil.nearestMirror(level, entity.position().add(0, 1, 0), 6) != null) return true;
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_projection.no_mirror");
        return false;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        int power = sequence <= 3 ? 4 : 6;

        BeyonderNPCEntity projection = MirrorClones.reflection(serverLevel, player, "demoness", power, false);
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        BlockPos mirror = DemonessUtil.nearestMirror(serverLevel, player.position().add(0, 1, 0), 6);
        Vec3 spot = mirror != null ? MirrorWorld.standNear(serverLevel, mirror, null) : player.position().add(look.scale(1.5));
        projection.moveTo(spot.x, spot.y, spot.z, player.getYRot(), player.getXRot());
        var health = projection.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(Math.max(6, player.getMaxHealth() * 0.4));
        projection.setHealth(projection.getMaxHealth());
        if (!serverLevel.addFreshEntity(projection)) return;
        MirrorClones.shatter(serverLevel, spot.add(0, 1, 0), 0.6f);

        if (!ControllingUtils.startControlling(player, projection, false, true)) {
            projection.discard();
            return;
        }
        ShapeShiftingUtil.resetShape(player);
        PROJECTING.add(player.getUUID());
        DemonessStatus.set(player, DemonessStatus.Kind.MIRROR_GLASS, 20 * 60 * 60, 0);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 1.3f);
        DemonessUtil.msg(player, "ability.lotmcraft.mirror_projection.projecting", power);
    }

    public static void end(ServerPlayer player) {
        if (!PROJECTING.remove(player.getUUID())) return;
        Vec3 at = player.position().add(0, 1, 0);
        ServerLevel level = player.serverLevel();
        if (ControllingUtils.isControlling(player)) ControllingUtils.cancel(player, 0, false, false);
        MirrorClones.shatter(level, at, 0.8f);
        DemonessStatus.clear(player, DemonessStatus.Kind.MIRROR_GLASS);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !PROJECTING.contains(player.getUUID())) return;
        if (!ControllingUtils.isControlling(player)) {
            PROJECTING.remove(player.getUUID());
            DemonessStatus.clear(player, DemonessStatus.Kind.MIRROR_GLASS);
            return;
        }
        if (player.tickCount % 5 != 0 || !player.isShiftKeyDown() || MirrorWorld.isMirrorWorld(player.level())) return;
        ServerLevel level = player.serverLevel();
        BlockPos mirror = DemonessUtil.nearestMirror(level, player.position().add(0, 1, 0), 1);
        if (mirror != null) MirrorWorld.enter(player, MirrorWorld.roomForMirror(level, mirror), mirror);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) end(player);
    }
}
