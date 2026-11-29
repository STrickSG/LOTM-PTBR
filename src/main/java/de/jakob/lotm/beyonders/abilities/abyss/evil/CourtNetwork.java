package de.jakob.lotm.beyonders.abilities.abyss.evil;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.abyss.MonarchOfTheSinfulAbility;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class CourtNetwork {

    public static final int SUMMON = 0;
    public static final int PUNISH = 1;
    public static final int END = 2;
    public static final int MAX_NAMES = 16;
    public static final int MAX_NAME_LENGTH = 32;
    private static final int PENDING_TICKS = 20 * 60 * 5;

    private record Pending(int mode, int casterSeq, long expires) {}

    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();
    public static void open(ServerPlayer player, int mode, int casterSeq) {
        long now = player.serverLevel().getGameTime();
        boolean courtActive = mode == SUMMON && MonarchOfTheSinfulAbility.hasActiveCourt(player.getUUID());
        PENDING.put(player.getUUID(), new Pending(mode, casterSeq, now + PENDING_TICKS));
        PacketDistributor.sendToPlayer(player, new OpenScreen(mode, EvilStacks.get(player), courtActive));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING.remove(event.getEntity().getUUID());
    }
    public record OpenScreen(int mode, float casterStacks, boolean courtActive) implements CustomPacketPayload {
        public static final Type<OpenScreen> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "court_open"));
        public static final StreamCodec<FriendlyByteBuf, OpenScreen> STREAM_CODEC = StreamCodec.ofMember(OpenScreen::write, OpenScreen::read);
        void write(FriendlyByteBuf buf) {
            buf.writeVarInt(mode);
            buf.writeFloat(casterStacks);
            buf.writeBoolean(courtActive);
        }

        static OpenScreen read(FriendlyByteBuf buf) {
            return new OpenScreen(buf.readVarInt(), buf.readFloat(), buf.readBoolean());
        }

        public static void handle(OpenScreen payload, IPayloadContext ctx) {
            ctx.enqueueWork(() -> CourtScreen.open(payload.mode(), payload.casterStacks(), payload.courtActive()));
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
    public record Action(int mode, int punishment, List<String> names) implements CustomPacketPayload {
        public static final Type<Action> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "court_action"));
        public static final StreamCodec<FriendlyByteBuf, Action> STREAM_CODEC = StreamCodec.ofMember(Action::write, Action::read);

        void write(FriendlyByteBuf buf) {
            buf.writeVarInt(mode);
            buf.writeVarInt(punishment);
            buf.writeVarInt(names.size());
            for (String n : names) buf.writeUtf(n, MAX_NAME_LENGTH);
        }

        static Action read(FriendlyByteBuf buf) {
            int mode = buf.readVarInt();
            int punishment = buf.readVarInt();
            int n = buf.readVarInt();
            if (n < 0 || n > MAX_NAMES) throw new DecoderException("Too many names on the guest list: " + n);
            List<String> names = new ArrayList<>(n);
            for (int i = 0; i < n; i++) names.add(buf.readUtf(MAX_NAME_LENGTH));
            return new Action(mode, punishment, names);
        }

        public static void handle(Action action, IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (!(ctx.player() instanceof ServerPlayer player)) return;
                Pending pending = PENDING.remove(player.getUUID());
                if (pending == null || player.serverLevel().getGameTime() > pending.expires()) return;
                if (action.mode() == END) {
                    if (pending.mode() == SUMMON && MonarchOfTheSinfulAbility.hasActiveCourt(player.getUUID())) {
                        MonarchOfTheSinfulAbility.endCourt(player);
                    }
                    return;
                }
                if (pending.mode() != action.mode()) return;
                if (!EvilStacks.isEvil(player)) return;
                if (action.names().isEmpty()) return;

                if (action.mode() == SUMMON) {
                    MonarchOfTheSinfulAbility.summonCourt(player, action.names(), pending.casterSeq());
                } else if (action.mode() == PUNISH && action.names().size() == 1) {
                    MonarchOfTheSinfulAbility.Punishment[] all = MonarchOfTheSinfulAbility.Punishment.values();
                    if (action.punishment() < 0 || action.punishment() >= all.length) return;
                    MonarchOfTheSinfulAbility.punish(player, action.names().get(0), all[action.punishment()], pending.casterSeq());
                }
            });
        }
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}