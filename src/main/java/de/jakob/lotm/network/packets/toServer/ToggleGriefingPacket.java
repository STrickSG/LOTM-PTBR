package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.gamerule.ModGameRules;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ToggleGriefingPacket() implements CustomPacketPayload {
    public static final Type<ToggleGriefingPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "toggle_griefing"));

    public static final StreamCodec<FriendlyByteBuf, ToggleGriefingPacket> STREAM_CODEC =
            StreamCodec.unit(new ToggleGriefingPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ToggleGriefingPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            boolean isGriefingEnabled = BeyonderData.isGriefingEnabled(player);

            if(!player.level().getGameRules().getBoolean(ModGameRules.ALLOW_GRIEFING)) {
                if(!isGriefingEnabled) {
                    Component message = Component.translatableWithFallback("lotmcraft.text.griefing_is_disabled_globally", "Griefing is disabled globally").withStyle(ChatFormatting.RED);

                    AbilityUtil.sendActionBar(player, message);
                    return;
                }
            }

            BeyonderData.setGriefingEnabled(player, !isGriefingEnabled);


            Component message = isGriefingEnabled ?
                    Component.translatableWithFallback("lotmcraft.text.griefing_disabled", "Griefing disabled").withStyle(ChatFormatting.RED) :
                    Component.translatableWithFallback("lotmcraft.text.griefing_enabled", "Griefing enabled").withStyle(ChatFormatting.GREEN);

            AbilityUtil.sendActionBar(player, message);
        });
    }
}