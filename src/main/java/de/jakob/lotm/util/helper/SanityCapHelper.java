package de.jakob.lotm.util.helper;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.acting.ActingCapHelper;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncSanityCapPacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class SanityCapHelper {
    public static final String PENALTY_KEY = "lotm_sanity_cap_penalty";
    private static final float MAX_PENALTY = 0.9f;
    private static boolean isExempt(Player p) {return p.isCreative() || p.isSpectator();}
    public static float getPenalty(Player player) {return player.getPersistentData().getFloat(PENALTY_KEY);}
    public static float getCap(LivingEntity entity) {
        if (entity instanceof Player p && !isExempt(p)) return Math.max(0f, 1f - getPenalty(p));
        return 1f;
    }
    public static float getEffectiveCap(LivingEntity entity) {
        if (!(entity instanceof Player p)) return 1f;
        float acting = ActingCapHelper.getEffectiveCap(p);
        if (acting < 1f) return acting;
        return getCap(p);
    }
    public static void add(Player player, float amount) {
        if (isExempt(player)) return;
        float total = Math.clamp(getPenalty(player) + amount, 0f, MAX_PENALTY);
        player.getPersistentData().putFloat(PENALTY_KEY, total);
        applyAndSync(player);
    }
    public static void remove(Player player) {
        if (getPenalty(player) <= 0f) return;
        player.getPersistentData().remove(PENALTY_KEY);
        applyAndSync(player);
    }
    private static void applyAndSync(Player player) {
        var sanity = player.getData(ModAttachments.SANITY_COMPONENT);
        sanity.setSanityAndSync(sanity.getSanity(), player);   // re-clamps to the new cap
        syncToClient(player);
    }
    public static void syncToClient(Player player) {if (player instanceof ServerPlayer sp) PacketHandler.sendToPlayer(sp, new SyncSanityCapPacket(getPenalty(player)));}
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.tickCount % 20 != 0 || getPenalty(player) <= 0f) return;
        boolean hasPassive = BeyonderData.isBeyonder(player)
                && "abyss".equals(BeyonderData.getPathway(player))
                && BeyonderData.getSequence(player) >= 3;
        if (!hasPassive) remove(player);
    }
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {syncToClient(event.getEntity());}
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        remove(event.getEntity());
        syncToClient(event.getEntity());
    }
}