package de.jakob.lotm.rendering.demoness;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.demoness.CurseOfDestinyAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessStatus;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.FrostStrugglePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class DemonessClientState {

    private record Entry(int amount, long until, long started) {
    }

    private static final Map<Integer, EnumMap<DemonessStatus.Kind, Entry>> STATES = new ConcurrentHashMap<>();
    private static long clientTicks;
    private static boolean jumpWasDown;

    private DemonessClientState() {
    }

    public static void apply(int entityId, int kindId, int ticks, int amount) {
        DemonessStatus.Kind kind = DemonessStatus.Kind.byId(kindId);
        if (ticks <= 0) {
            EnumMap<DemonessStatus.Kind, Entry> states = STATES.get(entityId);
            if (states != null) {
                states.remove(kind);
                if (states.isEmpty()) STATES.remove(entityId);
            }
            return;
        }
        EnumMap<DemonessStatus.Kind, Entry> states = STATES.computeIfAbsent(entityId, k -> new EnumMap<>(DemonessStatus.Kind.class));
        Entry previous = states.get(kind);
        long started = previous != null && previous.until > clientTicks ? previous.started : clientTicks;
        states.put(kind, new Entry(amount, clientTicks + ticks, started));
    }

    public static boolean has(Entity entity, DemonessStatus.Kind kind) {
        EnumMap<DemonessStatus.Kind, Entry> states = STATES.get(entity.getId());
        if (states == null) return false;
        Entry entry = states.get(kind);
        return entry != null && entry.until > clientTicks;
    }

    public static int amount(Entity entity, DemonessStatus.Kind kind) {
        EnumMap<DemonessStatus.Kind, Entry> states = STATES.get(entity.getId());
        if (states == null) return 0;
        Entry entry = states.get(kind);
        return entry == null || entry.until <= clientTicks ? 0 : entry.amount;
    }

    public static long age(Entity entity, DemonessStatus.Kind kind) {
        EnumMap<DemonessStatus.Kind, Entry> states = STATES.get(entity.getId());
        if (states == null) return 0;
        Entry entry = states.get(kind);
        return entry == null ? 0 : clientTicks - entry.started;
    }

    public static long remaining(Entity entity, DemonessStatus.Kind kind) {
        EnumMap<DemonessStatus.Kind, Entry> states = STATES.get(entity.getId());
        if (states == null) return 0;
        Entry entry = states.get(kind);
        return entry == null ? 0 : Math.max(0, entry.until - clientTicks);
    }

    public static boolean hasAny(Entity entity) {
        return STATES.containsKey(entity.getId());
    }

    public static long ticks() {
        return clientTicks;
    }

    public static void openPlagueCreator(int budget, int slotsLeft, boolean wounds) {
        Minecraft.getInstance().setScreen(new PlagueCreatorScreen(budget, slotsLeft, wounds));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        clientTicks++;
        Minecraft mc = Minecraft.getInstance();
        if (clientTicks % 40 == 0) {
            STATES.values().forEach(states -> states.values().removeIf(entry -> entry.until <= clientTicks));
            STATES.values().removeIf(EnumMap::isEmpty);
        }
        if (mc.player == null || mc.screen != null) {
            jumpWasDown = false;
            return;
        }
        boolean jumpDown = mc.options.keyJump.isDown();
        if (jumpDown && !jumpWasDown && has(mc.player, DemonessStatus.Kind.FROST_SEAL)) {
            PacketHandler.sendToServer(new FrostStrugglePacket());
        }
        jumpWasDown = jumpDown;
    }

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && has(mc.player, DemonessStatus.Kind.DEAF)) event.setSound(null);
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !CurseOfDestinyAbility.isCursed(event.getItemStack()) || !DemonessUtil.isFateSensitive(mc.player)) return;
        event.getToolTip().add(Component.translatable("ability.lotmcraft.curse_of_destiny.tooltip").withColor(0xFFB0203A));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        STATES.clear();
        de.jakob.lotm.beyonders.abilities.demoness.PlagueAuthorityAbility.setClientPlagues(java.util.List.of());
    }
}
