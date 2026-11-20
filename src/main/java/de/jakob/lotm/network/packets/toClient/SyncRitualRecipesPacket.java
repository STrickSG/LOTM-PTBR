package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.rituals.RitualManager;
import de.jakob.lotm.beyonders.rituals.RitualMemory;
import de.jakob.lotm.beyonders.rituals.RitualRecipe;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;

public record SyncRitualRecipesPacket(Map<ResourceLocation, String> rituals) implements CustomPacketPayload {

    public static final Type<SyncRitualRecipesPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "sync_ritual_recipes"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncRitualRecipesPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.STRING_UTF8), SyncRitualRecipesPacket::rituals,
            SyncRitualRecipesPacket::new
    );

    public static SyncRitualRecipesPacket fromServer() {
        Map<ResourceLocation, String> map = new HashMap<>();
        RitualManager.getRituals().forEach((id, ritual) -> map.put(id, RitualManager.GSON.toJson(ritual)));
        return new SyncRitualRecipesPacket(map);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncRitualRecipesPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Map<ResourceLocation, RitualRecipe> parsed = new HashMap<>();
            payload.rituals().forEach((id, json) -> {
                try {
                    parsed.put(id, RitualManager.GSON.fromJson(json, RitualRecipe.class));
                } catch (Exception ignored) {
                }
            });
            RitualMemory.setClientRituals(parsed);
        });
    }
}
