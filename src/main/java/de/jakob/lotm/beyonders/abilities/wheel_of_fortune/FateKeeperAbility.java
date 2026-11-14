package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.Prophecy;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenFateKeeperPacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class FateKeeperAbility extends Ability {
    private static final int PROLONG = 20 * 60 * 10;
    private static final Map<Prophecy, Long> held = new HashMap<>();
    private static boolean quiet;

    public FateKeeperAbility(String id) {
        super(id, 1);
        canBeShared = false;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(400f, 300f, 200f, 100f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 3));
    }

    @Override
    public float getSpiritualityCost() {
        return 100;
    }

    public static boolean has(LivingEntity entity) {
        Ability ability = LOTMCraft.abilityHandler.getById("fate_keeper_ability");
        return ability != null && ability.hasAbility(entity, false);
    }

    public static boolean quiet() {
        return quiet;
    }

    public static boolean withheld(Prophecy prophecy, long now) {
        Long until = held.get(prophecy);
        if (until == null) return false;
        if (now >= until) {
            held.remove(prophecy);
            return false;
        }
        return true;
    }

    public static void notify(ServerPlayer player, Prophecy prophecy) {
        if (quiet || !has(player)) return;
        String action = prophecy.trigger() == null ? "fate" : prophecy.trigger().getActionType().name().toLowerCase();
        player.sendSystemMessage(Component.translatable("ability.lotmcraft.fate_keeper.tampered", action).withColor(0xFFc0f6fc));
    }

    public static void notifyKind(ServerPlayer player, String kind) {
        if (quiet || !has(player)) return;
        player.sendSystemMessage(Component.translatable("ability.lotmcraft.fate_keeper.tampered", kind).withColor(0xFFc0f6fc));
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) open(player);
    }

    public static void open(ServerPlayer player) {
        List<String> lines = new ArrayList<>();
        var data = BeyonderData.playerMap.get(player);
        if (data.isPresent()) {
            long now = player.serverLevel().getGameTime();
            int index = 0;
            for (Prophecy prophecy : data.get().prophecies()) {
                String trigger = prophecy.triggerType() == null ? "?" : prophecy.triggerType().name().toLowerCase();
                String action = prophecy.trigger() == null ? "?" : prophecy.trigger().getActionType().name().toLowerCase();
                String caster = casterName(player, prophecy);
                String wait = withheld(prophecy, now) ? " held" : "";
                lines.add(index + ". " + trigger + " -> " + action + " (" + caster + ")" + wait);
                index++;
                if (lines.size() >= 12) break;
            }
        }
        PacketHandler.sendToPlayer(player, new OpenFateKeeperPacket(lines));
    }

    public static void handle(ServerPlayer player, int index, int action) {
        Ability ability = LOTMCraft.abilityHandler.getById("fate_keeper_ability");
        if (!(ability instanceof FateKeeperAbility) || !ability.hasAbility(player, false)) return;
        var data = BeyonderData.playerMap.get(player);
        if (data.isEmpty()) return;
        List<Prophecy> prophecies = new ArrayList<>(data.get().prophecies());
        if (index < 0 || index >= prophecies.size()) return;
        Prophecy prophecy = prophecies.get(index);
        long now = player.serverLevel().getGameTime();
        quiet = true;
        try {
            if (action == 0) {
                prophecies.remove(index);
                held.remove(prophecy);
                BeyonderData.playerMap.setProphecies(player.getUUID(), new LinkedList<>(prophecies));
            } else if (action == 1) {
                long until = Math.max(held.getOrDefault(prophecy, now), now) + PROLONG;
                held.put(prophecy, until);
            } else if (action == 2) {
                if (withheld(prophecy, now)) held.put(prophecy, now);
                else {
                    int result = prophecy.checkAndPerform(player.serverLevel(), player);
                    if (result == 1 || result == -1) {
                        prophecies.remove(index);
                        BeyonderData.playerMap.setProphecies(player.getUUID(), new LinkedList<>(prophecies));
                    }
                }
            }
        } finally {
            quiet = false;
        }
        open(player);
    }

    private static String casterName(ServerPlayer player, Prophecy prophecy) {
        if (prophecy.casterId() == null) return "?";
        ServerPlayer caster = player.server.getPlayerList().getPlayer(prophecy.casterId());
        return caster == null ? "?" : caster.getGameProfile().getName();
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return false;
    }
}
