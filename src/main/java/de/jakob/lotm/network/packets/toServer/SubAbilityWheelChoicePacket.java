package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SubAbilityWheelChoicePacket(String abilityId, int choice) implements CustomPacketPayload {
   public static final Type<SubAbilityWheelChoicePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "sub_ability_wheel_choice"));
   public static final StreamCodec<FriendlyByteBuf, SubAbilityWheelChoicePacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8,
      SubAbilityWheelChoicePacket::abilityId,
      ByteBufCodecs.INT,
      SubAbilityWheelChoicePacket::choice,
      SubAbilityWheelChoicePacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(SubAbilityWheelChoicePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (!(context.player() instanceof ServerPlayer player)) {
            return;
         }
         Ability ability = LOTMCraft.abilityHandler.getById(packet.abilityId());
         if (!(ability instanceof SelectableAbility selectable)) {
            return;
         }
         if (!ability.hasAbility(player, false)) {
            return;
         }
         if (packet.choice() < 0 || packet.choice() >= selectable.getWheelOptions().length) {
            return;
         }
         selectable.setPickedSubAbility(player, packet.choice());
         selectable.setSelectedSlot(player, 1);
      });
   }
}
