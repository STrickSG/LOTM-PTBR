package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ApotheosisComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.UniquenessComponent;
import de.jakob.lotm.gamerule.ModGameRules;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncApotheosisPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.handling.IPayloadContext;


public record RequestUniquenessApotheosisPacket() implements CustomPacketPayload {

    public static final int KILLS_REQUIRED_FOR_APOTHEOSIS = 500;

    public static final Type<RequestUniquenessApotheosisPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "request_uniqueness_apotheosis"));

    public static final StreamCodec<ByteBuf, RequestUniquenessApotheosisPacket> STREAM_CODEC =
            StreamCodec.unit(new RequestUniquenessApotheosisPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RequestUniquenessApotheosisPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().isServerbound() && context.player() instanceof ServerPlayer player) {
                handleApotheosisRequest(player);
            }
        });
    }

    private static void handleApotheosisRequest(ServerPlayer player) {
        UniquenessComponent comp = player.getData(ModAttachments.UNIQUENESS_COMPONENT);

        if (!comp.hasUniqueness()) {
            AbilityUtil.sendActionBar(player,
                    Component.translatable("lotm.uniqueness.fail")
            );
            return;
        }

        String pathway = comp.getUniquenessPathway();
        if (pathway.isEmpty() || !pathway.equalsIgnoreCase(BeyonderData.getPathway(player))) {
            AbilityUtil.sendActionBar(player,
                    Component.translatable("lotm.uniqueness.fail")
            );
            return;
        }

        int charStack = BeyonderData.getCurrentCharStack(player);
        int requiredStack = player.serverLevel().getGameRules().getInt(ModGameRules.CHARSTACK_REQUIRED_FOR_APOTHEOSIS);
//        boolean isRitualCompleted = player.getData(ModAttachments.RITUALS.get()).isCompleted();

        if (charStack < requiredStack) {
            AbilityUtil.sendActionBar(player,
                    Component.translatable("lotm.uniqueness.fail")
            );
            return;
        }

        if (!player.serverLevel().dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) {
            AbilityUtil.sendActionBar(player,
                    Component.translatable("lotm.uniqueness.overworld")
            );
            return;
        }

        // Start apotheosis
        ApotheosisComponent apotheosis = player.getData(ModAttachments.APOTHEOSIS_COMPONENT);
        if (apotheosis.getApotheosisTicksLeft() > 0) return;

        int color = BeyonderData.pathwayInfos.get(pathway).color();
        player.level().players().forEach(p ->
                AbilityUtil.sendActionBar(p,
                        Component.literal(player.getName().getString())
                                .append(Component.translatable("lotm.uniqueness.start"))
                                .withColor(color)
                )
        );

        // pathway is the uniqueness' id, which can differ in case from the player's pathway
        apotheosis.start(player, BeyonderData.getPathway(player), ApotheosisComponent.DEFAULT_DURATION);

        player.closeContainer();
    }
}
