package de.jakob.lotm.network.packets.toClient.moon;

import de.jakob.lotm.rendering.moon.MoonHud;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record SpiritConditionsPacket(int entityId, List<String> effects, List<Integer> levels) implements CustomPacketPayload {
   public static final Type<SpiritConditionsPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "spirit_conditions"));
   public static final StreamCodec<FriendlyByteBuf, SpiritConditionsPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      SpiritConditionsPacket::entityId,
      ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.STRING_UTF8),
      SpiritConditionsPacket::effects,
      ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.VAR_INT),
      SpiritConditionsPacket::levels,
      SpiritConditionsPacket::new
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(SpiritConditionsPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> MoonHud.setConditions(packet.entityId(), packet.effects(), packet.levels()));
   }
}
