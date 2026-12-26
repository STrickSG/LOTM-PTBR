package de.jakob.lotm.cutscene;

import de.jakob.lotm.cutscene.client.CutsceneClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class CutsceneNetwork {
   private CutsceneNetwork() {
   }

   private static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("lotmcraft", path);
   }

   @SubscribeEvent
   public static void register(RegisterPayloadHandlersEvent event) {
      PayloadRegistrar registrar = event.registrar("lotmcraft").versioned("cutscene-1");
      registrar.playToClient(CutsceneNetwork.Play.TYPE, CutsceneNetwork.Play.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> CutsceneClient.start(p)));
      registrar.playToClient(CutsceneNetwork.Stop.TYPE, CutsceneNetwork.Stop.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> CutsceneClient.stop(p.session())));
      registrar.playToServer(CutsceneNetwork.Skip.TYPE, CutsceneNetwork.Skip.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
         if (ctx.player() instanceof ServerPlayer sp) {
            CutsceneManager.onSkip(sp, p.session());
         }
      }));
   }

   public record Play(int session, ResourceLocation id, CutsceneDefinition def, double x, double y, double z, float yaw, int subject, int seed)
      implements CustomPacketPayload {
      public static final Type<CutsceneNetwork.Play> TYPE = new Type(CutsceneNetwork.id("cutscene_play"));
      public static final StreamCodec<FriendlyByteBuf, CutsceneNetwork.Play> STREAM_CODEC = StreamCodec.of(
         (buf, p) -> {
            buf.writeVarInt(p.session);
            buf.writeResourceLocation(p.id);
            p.def.write(buf);
            buf.writeDouble(p.x);
            buf.writeDouble(p.y);
            buf.writeDouble(p.z);
            buf.writeFloat(p.yaw);
            buf.writeVarInt(p.subject + 1);
            buf.writeVarInt(p.seed);
         },
         buf -> new CutsceneNetwork.Play(
            buf.readVarInt(),
            buf.readResourceLocation(),
            CutsceneDefinition.read(buf),
            buf.readDouble(),
            buf.readDouble(),
            buf.readDouble(),
            buf.readFloat(),
            buf.readVarInt() - 1,
            buf.readVarInt()
         )
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Skip(int session) implements CustomPacketPayload {
      public static final Type<CutsceneNetwork.Skip> TYPE = new Type(CutsceneNetwork.id("cutscene_skip"));
      public static final StreamCodec<FriendlyByteBuf, CutsceneNetwork.Skip> STREAM_CODEC = StreamCodec.of(
         (buf, p) -> buf.writeVarInt(p.session), buf -> new CutsceneNetwork.Skip(buf.readVarInt())
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Stop(int session) implements CustomPacketPayload {
      public static final Type<CutsceneNetwork.Stop> TYPE = new Type(CutsceneNetwork.id("cutscene_stop"));
      public static final StreamCodec<FriendlyByteBuf, CutsceneNetwork.Stop> STREAM_CODEC = StreamCodec.of(
         (buf, p) -> buf.writeVarInt(p.session + 1), buf -> new CutsceneNetwork.Stop(buf.readVarInt() - 1)
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}
