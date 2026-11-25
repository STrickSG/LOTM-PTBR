
package de.jakob.lotm.beyonders.abilities.abyss.evil;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.abyss.MonarchOfTheSinfulAbility;
import de.jakob.lotm.util.BeyonderData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class CourtNetwork {
    public static final int SUMMON = 0;
    public static final int PUNISH = 1;
    public static final int END_COURT = 2;
    private static final int MAX_ENTRIES = 64;
    private static final int PENDING_TICKS = 20 * 60 * 5;

    private record Pending(int mode, int casterSeq, long expires) {}
    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();

    public static void open(ServerPlayer player, int mode, int casterSeq) {
        boolean courtActive = mode == SUMMON && MonarchOfTheSinfulAbility.hasActiveCourt(player.getUUID());
        if (courtActive) {
            PENDING.put(player.getUUID(), new Pending(SUMMON, casterSeq, player.serverLevel().getGameTime() + PENDING_TICKS));
            PacketDistributor.sendToPlayer(player, new OpenScreen(SUMMON, EvilStacks.get(player), List.of(), true));
            return;
        }
        List<ServerPlayer> candidates = MonarchOfTheSinfulAbility.candidates(player, casterSeq);
        List<Entry> entries = new ArrayList<>();
        for (ServerPlayer target : candidates) {
            if (entries.size() >= MAX_ENTRIES) break;
            String pathway = BeyonderData.isBeyonder(target) ? BeyonderData.getPathway(target) : "";
            entries.add(new Entry(
                    target.getUUID().toString(),
                    target.getName().getString(),
                    MonarchOfTheSinfulAbility.seqOf(target),
                    pathway == null ? "" : pathway,
                    EvilStacks.get(target)
            ));
        }
        PENDING.put(player.getUUID(), new Pending(mode, casterSeq, player.serverLevel().getGameTime() + PENDING_TICKS));
        PacketDistributor.sendToPlayer(player, new OpenScreen(mode, EvilStacks.get(player), entries, false));
    }
    private static void handleAction(Action action, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            Pending pending = PENDING.remove(player.getUUID());
            if (pending == null) return;
            if (player.serverLevel().getGameTime() > pending.expires()) return;
            if (!EvilStacks.isEvil(player)) return;
            if (action.mode() == END_COURT) {
                if (pending.mode() != SUMMON) return;
                if (!MonarchOfTheSinfulAbility.hasActiveCourt(player.getUUID())) return;
                MonarchOfTheSinfulAbility.endCourt(player);
                return;
            }
            if (pending.mode() != action.mode()) return;
            if (action.mode() == SUMMON) MonarchOfTheSinfulAbility.summonCourt(player, action.targets().stream().map(UUID::fromString).toList(), pending.casterSeq());
            else if (action.mode() == PUNISH && action.targets().size() == 1) {
                MonarchOfTheSinfulAbility.Punishment[] all = MonarchOfTheSinfulAbility.Punishment.values();
                if (action.punishment() < 0 || action.punishment() >= all.length) return;
                MonarchOfTheSinfulAbility.punish(
                        player,
                        UUID.fromString(action.targets().getFirst()),
                        all[action.punishment()],
                        pending.casterSeq()
                );
            }
        });
    }
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING.remove(event.getEntity().getUUID());
    }
    public record Entry(String uuid, String name, int seq, String pathway, float stacks) {
        public static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Entry::uuid,
                ByteBufCodecs.STRING_UTF8, Entry::name,
                ByteBufCodecs.VAR_INT, Entry::seq,
                ByteBufCodecs.STRING_UTF8, Entry::pathway,
                ByteBufCodecs.FLOAT, Entry::stacks,
                Entry::new
        );
    }
    public record OpenScreen(int mode, float casterStacks, List<Entry> entries, boolean courtActive) implements CustomPacketPayload {
        public static final Type<OpenScreen> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "court_open"));
        public static final StreamCodec<ByteBuf, OpenScreen> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, OpenScreen::mode,
                        ByteBufCodecs.FLOAT, OpenScreen::casterStacks,
                        Entry.STREAM_CODEC.apply(ByteBufCodecs.list()),
                        OpenScreen::entries,
                        ByteBufCodecs.BOOL, OpenScreen::courtActive,
                        OpenScreen::new
                );
        @Override
        public @NotNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
        public static void handle(OpenScreen packet, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.flow().getReceptionSide().isClient()) CourtScreen.open(packet.mode(), packet.casterStacks(), packet.entries(), packet.courtActive());
            });
        }
    }
    public record Action(int mode, int punishment, List<String> targets) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "court_action"));
        public static final StreamCodec<ByteBuf, Action> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Action::mode,
                ByteBufCodecs.VAR_INT, Action::punishment,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Action::targets,
                Action::new
        );
        @Override
        public @NotNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
        public static void handle(Action packet, IPayloadContext context) {
            handleAction(packet, context);
        }
    }
}
