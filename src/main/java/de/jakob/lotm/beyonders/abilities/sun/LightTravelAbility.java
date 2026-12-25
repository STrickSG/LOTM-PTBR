package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.gui.custom.sun.LightTravelMenu;
import de.jakob.lotm.network.packets.toServer.LightTravelPayload;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class LightTravelAbility extends Ability {

    public static final int RANGE = 10_000;

    public LightTravelAbility(String id) {
        super(id, 30);
        hasOptimalDistance = false;
        canBeUsedByNPC = false;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1500;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) open(player, RANGE, "ability.lotmcraft.light_travel.title");
    }

    public static void open(ServerPlayer player, int range, String titleKey) {
        List<LightTravelMenu.Destination> destinations = new ArrayList<>();
        for (ServerPlayer other : player.serverLevel().players()) {
            if (other != player && AllyUtil.areAllies(player, other) && inRange(player, other.blockPosition(), range)) {
                destinations.add(new LightTravelMenu.Destination(other.getUUID(), other.getGameProfile().getName(), other.blockPosition()));
            }
        }
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new LightTravelMenu(id, destinations, range), Component.translatable(titleKey)),
                buf -> {
                    LightTravelMenu.Destination.LIST_CODEC.encode(buf, destinations);
                    buf.writeVarInt(range);
                });
    }

    private static boolean inRange(ServerPlayer player, BlockPos pos, int range) {
        if (range == Integer.MAX_VALUE) return true;
        double dx = pos.getX() - player.getX(), dz = pos.getZ() - player.getZ();
        return dx * dx + dz * dz <= (double) range * range;
    }

    public static void travel(ServerPlayer player, LightTravelPayload request) {
        if (!(player.containerMenu instanceof LightTravelMenu menu)) return;
        ServerLevel level = player.serverLevel();
        Vec3 destination;
        if (request.target().isPresent()) {
            ServerPlayer target = level.getServer().getPlayerList().getPlayer(request.target().get());
            if (target == null || target.level() != level || !AllyUtil.areAllies(player, target)) return;
            destination = target.position();
        } else {
            BlockPos column = new BlockPos(request.x(), 0, request.z());
            if (!level.getWorldBorder().isWithinBounds(column)) return;
            if (!inRange(player, column, menu.range())) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.light_travel.too_far", menu.range()).withColor(0xffd04f));
                return;
            }
            level.getChunk(column.getX() >> 4, column.getZ() >> 4);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
            destination = new Vec3(column.getX() + .5, y, column.getZ() + .5);
        }
        if (!inRange(player, BlockPos.containing(destination), menu.range())) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.light_travel.too_far", menu.range()).withColor(0xffd04f));
            return;
        }
        player.closeContainer();
        Vec3 from = player.position();
        FxHandler.play(level, "light_travel", from.add(0, 1, 0), 1);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.5f, 2f);
        player.teleportTo(destination.x, destination.y, destination.z);
        player.resetFallDistance();
        FxHandler.play(level, "light_travel", destination.add(0, 1, 0), 1);
        level.playSound(null, destination.x, destination.y, destination.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5f, 1.8f);
    }
}
