package de.jakob.lotm.beyonders.abilities.door;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.handlers.PendingSelectionRequests;
import de.jakob.lotm.network.packets.toClient.OpenPlayerDivinationScreenPacket;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.util.data.PlayerInfo;
import de.jakob.lotm.util.data.PlayerSelectionWorkType;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.*;

public class PlayerTeleportationAbility extends Ability {

    public static final String SELECTION_KIND = "player_teleportation";

    public PlayerTeleportationAbility(String id) {
        super(id, 20);

        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeShared = false;
        canBeImitated = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(5, 10));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(36000f, 20000f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("door", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 30000;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(level.isClientSide() || !(entity instanceof ServerPlayer player)) {
            return;
        }

        List<PlayerInfo> players = new ArrayList<>();
        for(ServerPlayer other : player.server.getPlayerList().getPlayers()) {
            if(other == player || unreachable(other)) continue;
            players.add(new PlayerInfo(other.getUUID(), other.getGameProfile().getName()));
        }

        if(players.isEmpty()) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.player_teleportation.none").withColor(0xFF68dff7));
            return;
        }

        PendingSelectionRequests.arm(player, SELECTION_KIND, 2400, players.stream().map(info -> info.uuid().toString()).toList());
        PacketHandler.sendToPlayer(player, new OpenPlayerDivinationScreenPacket(players, PlayerSelectionWorkType.PLAYER_TELEPORTATION));
    }

    public static void teleport(ServerPlayer player, UUID targetPlayerUUID) {
        if(!LOTMCraft.abilityHandler.getById("player_teleportation_ability").hasAbility(player, false)) {
            return;
        }

        if(!PendingSelectionRequests.consume(player, SELECTION_KIND, targetPlayerUUID.toString())) {
            return;
        }

        ServerPlayer targetPlayer = player.server.getPlayerList().getPlayer(targetPlayerUUID);
        if(targetPlayer == null || targetPlayer == player) {
            return;
        }

        ServerLevel targetLevel = targetPlayer.serverLevel();

//        if (50 <= DivinationUtil.getConcealmentPower(targetPlayer)) {
//            player.sendSystemMessage(Component.literal("Failed to locate the target"));
//            return;
//        }
        if (unreachable(targetPlayer)) {
            return;
        }

        player.teleportTo(targetLevel, targetPlayer.getX(), targetPlayer.getY(), targetPlayer.getZ(), Set.of(), player.getYRot(), player.getXRot());
        targetLevel.playSound(null, targetPlayer.getX(), targetPlayer.getY(), targetPlayer.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, 1);
        EffectManager.playEffect(EffectIds.WAYPOINT, targetPlayer.getX(), targetPlayer.getY() + 1, targetPlayer.getZ(), targetLevel);
    }

    // Used in teleport authority
    public static boolean unreachable(ServerPlayer player) {
        return unreachable(player.level().dimension());
    }

    public static boolean unreachable(ResourceKey<Level> dimension) {
        return dimension.location().equals(ModDimensions.SEFIRAH_CASTLE_TYPE_KEY.location())
                //|| (dimension.location().equals(ModDimensions.SPACE_TYPE_KEY.location()))
                || dimension.equals(ModDimensions.CONCEALMENT_WORLD_DIMENSION_KEY)
                //|| (dimension.location().equals(ModDimensions.WORLD_CREATION_LEVEL_KEY.location()))
                || dimension.equals(ModDimensions.DREAM_MAZE_DIMENSION_KEY);
    }
}
