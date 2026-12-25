package de.jakob.lotm.beyonders.abilities.hermit.spells;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitSightPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class SecretVoice {

    private static final int DURATION = 20 * 60 * 10;

    private record Channel(List<UUID> members, long until) {
    }

    private static final Map<UUID, Channel> CHANNELS = new ConcurrentHashMap<>();

    private SecretVoice() {
    }

    public static boolean link(ServerLevel level, LivingEntity caster) {
        if (!(caster instanceof ServerPlayer reader)) return false;
        List<ServerPlayer> allies = new ArrayList<>(level.players().stream()
                .filter(p -> p != reader && p.distanceTo(reader) <= 50 && AllyUtil.areAllies(reader, p))
                .sorted(Comparator.comparingDouble(p -> p.distanceToSqr(reader)))
                .limit(4).toList());
        if (allies.isEmpty()) {
            HermitUtil.warn(reader, "lotm.hermit.secret_voice_alone");
            return false;
        }
        allies.add(0, reader);
        List<UUID> ids = allies.stream().map(ServerPlayer::getUUID).toList();
        Channel channel = new Channel(ids, level.getGameTime() + DURATION);
        for (ServerPlayer member : allies) {
            CHANNELS.put(member.getUUID(), channel);
            FxHandler.playOnBody(level, "hermit_secret_voice", member);
            level.playSound(null, member.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 1.6f);
            PacketHandler.sendToPlayer(member, new HermitSightPacket(HermitSightPacket.VOICE, 0, 0, 0, 0, DURATION, ids));
            AbilityUtil.sendActionBar(member, Component.translatable("lotm.hermit.secret_voice_linked", allies.size() - 1)
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        }
        return true;
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        String raw = event.getRawText();
        if (!raw.startsWith("#")) return;
        ServerPlayer sender = event.getPlayer();
        Channel channel = CHANNELS.get(sender.getUUID());
        if (channel == null) return;
        if (sender.level().getGameTime() > channel.until) {
            CHANNELS.remove(sender.getUUID());
            return;
        }
        event.setCanceled(true);
        Component line = Component.translatable("lotm.hermit.secret_voice_line", sender.getDisplayName(), raw.substring(1).trim())
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC);
        for (UUID id : channel.members) {
            ServerPlayer member = sender.server.getPlayerList().getPlayer(id);
            if (member != null) AbilityUtil.sendActionBar(member, line);

        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        CHANNELS.clear();
    }
}
