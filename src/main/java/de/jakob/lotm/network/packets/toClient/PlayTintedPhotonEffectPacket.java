package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Quaternionf;

public record PlayTintedPhotonEffectPacket(String effectPath, int entityId, Vec3 pos, Vec3 scale, Quaternionf rot, UUID effectUUID, int color)
   implements CustomPacketPayload {
   public static final Type<PlayTintedPhotonEffectPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "play_tinted_photon_effect"));
   public static final StreamCodec<ByteBuf, PlayTintedPhotonEffectPacket> STREAM_CODEC = StreamCodec.of(
      (buf, packet) -> {
         ByteBufCodecs.STRING_UTF8.encode(buf, packet.effectPath());
         ByteBufCodecs.INT.encode(buf, packet.entityId());
         ByteBufCodecs.DOUBLE.encode(buf, packet.pos().x);
         ByteBufCodecs.DOUBLE.encode(buf, packet.pos().y);
         ByteBufCodecs.DOUBLE.encode(buf, packet.pos().z);
         ByteBufCodecs.DOUBLE.encode(buf, packet.scale().x);
         ByteBufCodecs.DOUBLE.encode(buf, packet.scale().y);
         ByteBufCodecs.DOUBLE.encode(buf, packet.scale().z);
         ByteBufCodecs.BOOL.encode(buf, packet.rot() != null);
         if (packet.rot() != null) {
            ByteBufCodecs.FLOAT.encode(buf, packet.rot().x());
            ByteBufCodecs.FLOAT.encode(buf, packet.rot().y());
            ByteBufCodecs.FLOAT.encode(buf, packet.rot().z());
            ByteBufCodecs.FLOAT.encode(buf, packet.rot().w());
         }

         ByteBufCodecs.BOOL.encode(buf, packet.effectUUID() != null);
         if (packet.effectUUID() != null) {
            UUIDUtil.STREAM_CODEC.encode(buf, packet.effectUUID());
         }

         ByteBufCodecs.INT.encode(buf, packet.color());
      },
      buf -> {
         String effectPath = (String)ByteBufCodecs.STRING_UTF8.decode(buf);
         int entityId = (Integer)ByteBufCodecs.INT.decode(buf);
         Vec3 pos = new Vec3((Double)ByteBufCodecs.DOUBLE.decode(buf), (Double)ByteBufCodecs.DOUBLE.decode(buf), (Double)ByteBufCodecs.DOUBLE.decode(buf));
         Vec3 scale = new Vec3((Double)ByteBufCodecs.DOUBLE.decode(buf), (Double)ByteBufCodecs.DOUBLE.decode(buf), (Double)ByteBufCodecs.DOUBLE.decode(buf));
         Quaternionf rot = ByteBufCodecs.BOOL.decode(buf)
            ? new Quaternionf(
               (Float)ByteBufCodecs.FLOAT.decode(buf),
               (Float)ByteBufCodecs.FLOAT.decode(buf),
               (Float)ByteBufCodecs.FLOAT.decode(buf),
               (Float)ByteBufCodecs.FLOAT.decode(buf)
            )
            : null;
         UUID effectUUID = ByteBufCodecs.BOOL.decode(buf) ? (UUID)UUIDUtil.STREAM_CODEC.decode(buf) : null;
         int color = (Integer)ByteBufCodecs.INT.decode(buf);
         return new PlayTintedPhotonEffectPacket(effectPath, entityId, pos, scale, rot, effectUUID, color);
      }
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(PlayTintedPhotonEffectPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().isClientbound()) {
            ClientHandler.playTintedPhotonEffect(packet);
         }
      });
   }
}
