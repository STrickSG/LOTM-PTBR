package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.red_priest.ConjureAbility;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public record WhipSlashPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<WhipSlashPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "whip_slash"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WhipSlashPayload> STREAM_CODEC =
            StreamCodec.unit(new WhipSlashPayload());

    private static final Map<UUID, Long> LAST_SLASH = new ConcurrentHashMap<>();

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WhipSlashPayload payload, IPayloadContext context) {
        ServerPlayer player = (ServerPlayer) context.player();
        ServerLevel level = player.serverLevel();
        if (!player.getMainHandItem().is(ModItems.CONJURED_WHIP)) return;

        long now = level.getGameTime();
        Long last = LAST_SLASH.get(player.getUUID());
        if (last != null && now - last < 5) return;
        LAST_SLASH.put(player.getUUID(), now);

        Vec3 start = ConjureAbility.whipStart(player);
        double reach = 6.0;
        HitResult hit = player.pick(reach, 0.0F, false);
        Vec3 end = (hit.getType() != HitResult.Type.MISS)
                ? hit.getLocation()
                : start.add(player.getLookAngle().scale(reach));

        ConjureAbility.makeFireSlash(level, start, end, player);
    }
}