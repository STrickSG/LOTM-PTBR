package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.ImitationHandler;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record ImitationTogglePacket(String id, boolean passive) implements CustomPacketPayload {
   public static final Type<ImitationTogglePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "imitation_toggle"));
   public static final StreamCodec<ByteBuf, ImitationTogglePacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8, ImitationTogglePacket::id, ByteBufCodecs.BOOL, ImitationTogglePacket::passive, ImitationTogglePacket::new
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(ImitationTogglePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player && WhiteTowerUtil.isWhiteTower(player, 6)) {
            if (packet.passive()) {
               PassiveAbility passive = PassiveAbilityHandler.getById(packet.id());
               if (passive == null) {
                  return;
               }

               ImitationHandler.setPassive(player, passive, !WhiteTowerUtil.codex(player).isImitatingPassive(passive.getId()));
            } else {
               Ability ability = LOTMCraft.abilityHandler.getById(packet.id());
               if (ability != null) {
                  ImitationHandler.toggleLearned(player, ability);
               }
            }
         }
      });
   }
}
