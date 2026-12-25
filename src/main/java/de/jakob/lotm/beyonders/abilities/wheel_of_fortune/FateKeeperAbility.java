package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.Prophecy;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.FateKeeperPassiveAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenFateKeeperPacket;
import de.jakob.lotm.events.custom.TargetEntityEvent;
import de.jakob.lotm.events.custom.TargetLocationEvent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class FateKeeperAbility extends SelectableAbility {
    private static final int PROLONG = 20 * 60 * 10;
    private static final int NEAR = 16;
    private static final int FIELD = 64;
    private static final Map<Prophecy, Long> held = new HashMap<>();
    private static final Map<UUID, UUID> viewing = new HashMap<>();
    private static final Set<UUID> keep = new HashSet<>();
    private static final Map<UUID, Integer> deny = new HashMap<>();
    private static final Map<UUID, Long> hitting = EntityCleanup.track(new HashMap<>());
    private static boolean quiet;

    public FateKeeperAbility(String id) {
        super(id, 1);
        canBeShared = false;
        canBeUsedByNPC = false;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(18500f, 15000f, 10000f, 5000f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 3));
    }

    @Override
    public float getSpiritualityCost() {
        return 100;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.fate_keeper.view",
                "ability.lotmcraft.fate_keeper.keep",
                "ability.lotmcraft.fate_keeper.deny"
        };
    }

    public static boolean quiet() {
        return quiet;
    }

    public static boolean fixed(Prophecy prophecy, LivingEntity bearer) {
        if (prophecy == null || bearer == null || prophecy.casterId() == null) return false;
        int casterSeq = 9;
        var stored = BeyonderData.playerMap.get(prophecy.casterId());
        if (stored.isPresent() && stored.get().sequence() != null) casterSeq = stored.get().sequence();
        if (bearer.level() instanceof ServerLevel level) {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(prophecy.casterId());
            if (caster != null) casterSeq = BeyonderData.getSequence(caster);
        }
        return BeyonderData.getSequence(bearer) - casterSeq >= 2;
    }

    public static void postponeInstant(Prophecy prophecy, ServerPlayer target, int seconds) {
        if (!(target.level() instanceof ServerLevel level)) return;
        held.put(prophecy, level.getGameTime() + 20L * seconds);
        AbilityUtil.sendActionBar(target, Component.translatable("ability.lotmcraft.fate_keeper.instant"
, seconds).withColor(0xFFc0f6fc));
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

    public static boolean hits(LivingEntity entity) {
        if (entity == null || !(entity.level() instanceof ServerLevel level)) return false;
        Long tick = hitting.get(entity.getUUID());
        return tick != null && tick == level.getGameTime();
    }

    public static void notify(ServerPlayer player, Prophecy prophecy) {
        if (quiet) return;
        String action = prophecy.trigger() == null ? "fate" : prophecy.trigger().getActionType().name().toLowerCase(Locale.ROOT);
        FateKeeperPassiveAbility.notice(player, action);
    }

    public static void notifyKind(ServerPlayer player, String kind) {
        if (quiet) return;
        FateKeeperPassiveAbility.notice(player, kind);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel)) return;
        switch (selectedAbility) {
            case 1 -> {
                keep.add(player.getUUID());
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate_keeper.kept").withColor(0xFFc0f6fc));
            }
            case 2 -> deny(player);
            default -> view(player);
        }
    }

    private void view(ServerPlayer player) {
        ServerPlayer target = lookedAt(player);
        if (target == null) target = player;
        viewing.put(player.getUUID(), target.getUUID());
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate_keeper.viewing", target.getName()).withColor(0xFFc0f6fc));
        open(player);
    }

    private void deny(ServerPlayer player) {
        ServerPlayer target = lookedAt(player);
        if (target == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate_keeper.no_player").withColor(0xFFc0f6fc));
            return;
        }
        int sequence = BeyonderData.getSequence(player);
        if (BeyonderData.getSequence(target) < sequence) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate_keeper.too_strong").withColor(0xFFc0f6fc));
            return;
        }
        deny.put(target.getUUID(), sequence);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate_keeper.denied", target.getName()).withColor(0xFFc0f6fc));
    }

    private static ServerPlayer lookedAt(ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, NEAR, 2, true, true);
        return target instanceof ServerPlayer other ? other : null;
    }

    public static void open(ServerPlayer player) {
        UUID targetId = viewing.get(player.getUUID());
        ServerPlayer target = targetId == null ? null : player.server.getPlayerList().getPlayer(targetId);
        List<String> lines = new ArrayList<>();
        if (target != null && FateAbility.fateHidden(target)) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate.hidden").withColor(0xFFc0f6fc));
        } else if (target != null && target.distanceTo(player) <= NEAR) {
            var data = BeyonderData.playerMap.get(target);
            if (data.isPresent()) {
                long now = player.serverLevel().getGameTime();
                int index = 0;
                for (Prophecy prophecy : data.get().prophecies()) {
                    String trigger = prophecy.triggerType() == null ? "?" : prophecy.triggerType().name().toLowerCase(Locale.ROOT);
                    String action = prophecy.trigger() == null ? "?" : prophecy.trigger().getActionType().name().toLowerCase(Locale.ROOT);
                    String caster = casterName(player, prophecy);
                    String wait = withheld(prophecy, now) ? " held" : "";
                    String lock = fixed(prophecy, target) ? " fixed" : "";
                    lines.add(index + ". " + trigger + " -> " + action + " (" + caster + ")" + wait + lock);
                    index++;
                    if (lines.size() >= 12) break;
                }
            }
        }
        PacketHandler.sendToPlayer(player, new OpenFateKeeperPacket(lines));
    }

    public static void handle(ServerPlayer player, int index, int action) {
        if (!(LOTMCraft.abilityHandler.getById("fate_keeper_ability") instanceof FateKeeperAbility ability) || !ability.hasAbility(player, false)) return;
        UUID targetId = viewing.get(player.getUUID());
        ServerPlayer target = targetId == null ? null : player.server.getPlayerList().getPlayer(targetId);
        if (target == null || target.distanceTo(player) > NEAR || FateAbility.fateHidden(target)) return;
        var data = BeyonderData.playerMap.get(target);
        if (data.isEmpty()) return;
        List<Prophecy> prophecies = new ArrayList<>(data.get().prophecies());
        if (index < 0 || index >= prophecies.size()) return;
        Prophecy prophecy = prophecies.get(index);
        long now = player.serverLevel().getGameTime();
        quiet = true;
        try {
            if (action == 0) {
                if (fixed(prophecy, target)) {
                    AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate_keeper.fixed").withColor(0xFFc0f6fc));
                } else {
                    prophecies.remove(index);
                    held.remove(prophecy);
                    BeyonderData.playerMap.setProphecies(target.getUUID(), new LinkedList<>(prophecies));
                }
            } else if (action == 1) {
                long until = Math.max(held.getOrDefault(prophecy, now), now) + PROLONG;
                held.put(prophecy, until);
            } else if (action == 2) {
                if (withheld(prophecy, now)) held.put(prophecy, now);
                else {
                    int result = prophecy.checkAndPerform(player.serverLevel(), target);
                    if (result == 1 || result == -1) {
                        prophecies.remove(index);
                        BeyonderData.playerMap.setProphecies(target.getUUID(), new LinkedList<>(prophecies));
                    }
                }
            }
        } finally {
            quiet = false;
        }
        open(player);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUse(AbilityUseEvent event) {
        LivingEntity user = event.getEntity();
        if (user == null || !(user.level() instanceof ServerLevel level)) return;
        Integer floor = deny.remove(user.getUUID());
        if (floor != null && BeyonderData.getSequence(user) >= floor) {
            event.setCanceled(true);
            AbilityUtil.sendActionBar(user, Component.translatable("ability.lotmcraft.fate_keeper.misfire").withColor(0xFFc0f6fc));
            return;
        }
        for (ServerPlayer keeper : level.players()) {
            if (!keep.contains(keeper.getUUID()) || keeper.distanceTo(user) > FIELD) continue;
            if (!(LOTMCraft.abilityHandler.getById("fate_keeper_ability") instanceof FateKeeperAbility ability) || !ability.hasAbility(keeper, false)) {
                keep.remove(keeper.getUUID());
                continue;
            }
            keep.remove(keeper.getUUID());
            hitting.put(user.getUUID(), level.getGameTime());
            LivingEntity nearest = nearest(user, FIELD);
            if (nearest != null) user.lookAt(EntityAnchorArgument.Anchor.EYES, nearest.getEyePosition());
            AbilityUtil.sendActionBar(user, Component.translatable("ability.lotmcraft.fate_keeper.hits").withColor(0xFFc0f6fc));
            return;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTarget(TargetEntityEvent event) {
        LivingEntity source = event.getSourceEntity();
        if (!hits(source)) return;
        LivingEntity nearest = nearest(source, event.getRadius());
        if (nearest != null) event.setTargetEntity(nearest);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLocation(TargetLocationEvent event) {
        LivingEntity source = event.getSourceEntity();
        if (!hits(source)) return;
        LivingEntity nearest = nearest(source, event.getRadius());
        if (nearest == null) return;
        event.setTargetLocation(event.isPositionAtEntityFeet() ? nearest.position() : nearest.getEyePosition());
    }

    private static LivingEntity nearest(LivingEntity source, int radius) {
        LivingEntity best = null;
        double bestDistance = (double) radius * radius;
        AABB box = source.getBoundingBox().inflate(radius);
        for (LivingEntity other : source.level().getEntitiesOfClass(LivingEntity.class, box, candidate -> candidate != source && !(candidate instanceof ArmorStand) && AbilityUtil.mayTarget(source, candidate, true, false))) {
            double distance = other.distanceToSqr(source);
            if (distance >= bestDistance) continue;
            bestDistance = distance;
            best = other;
        }
        return best;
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
