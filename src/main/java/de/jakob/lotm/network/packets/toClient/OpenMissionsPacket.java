package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.gui.custom.faction.MissionScreen;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record OpenMissionsPacket(int npcId, long boardPos, String factionId, Component title, Component notice) implements CustomPacketPayload {
   public static final Type<OpenMissionsPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "open_missions"));
   public static final StreamCodec<RegistryFriendlyByteBuf, OpenMissionsPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      OpenMissionsPacket::npcId,
      ByteBufCodecs.VAR_LONG,
      OpenMissionsPacket::boardPos,
      ByteBufCodecs.STRING_UTF8,
      OpenMissionsPacket::factionId,
      ComponentSerialization.TRUSTED_STREAM_CODEC,
      OpenMissionsPacket::title,
      ComponentSerialization.TRUSTED_STREAM_CODEC,
      OpenMissionsPacket::notice,
      OpenMissionsPacket::new
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(OpenMissionsPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> MissionScreen.receive(packet));
   }
}
