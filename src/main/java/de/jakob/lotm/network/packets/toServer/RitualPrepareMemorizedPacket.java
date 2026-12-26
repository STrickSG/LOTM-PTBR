package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.attachments.MemorizedRitualsComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.rituals.RitualManager;
import de.jakob.lotm.beyonders.rituals.RitualRecipe;
import de.jakob.lotm.gui.custom.ritualistic_table.RitualMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RitualPrepareMemorizedPacket(BlockPos pos, ResourceLocation ritual) implements CustomPacketPayload {
   public static final Type<RitualPrepareMemorizedPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "ritual_prepare_memorized"));
   public static final StreamCodec<RegistryFriendlyByteBuf, RitualPrepareMemorizedPacket> STREAM_CODEC = StreamCodec.composite(
      BlockPos.STREAM_CODEC,
      RitualPrepareMemorizedPacket::pos,
      ResourceLocation.STREAM_CODEC,
      RitualPrepareMemorizedPacket::ritual,
      RitualPrepareMemorizedPacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(RitualPrepareMemorizedPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (!(context.player() instanceof ServerPlayer player)) {
            return;
         }
         if (!(player.containerMenu instanceof RitualMenu menu) || menu.blockEntity == null || !menu.blockEntity.getBlockPos().equals(packet.pos())) {
            return;
         }
         if (!((MemorizedRitualsComponent)player.getData(ModAttachments.MEMORIZED_RITUALS)).hasMemorized(packet.ritual())) {
            return;
         }
         RitualRecipe ritual = RitualManager.getRituals().get(packet.ritual());
         if (ritual == null) {
            return;
         }
         menu.blockEntity.prepareRitual(player, ritual);
         menu.broadcastChanges();
      });
   }
}
