package de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.common.SpiritVisionAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryHandler;
import de.jakob.lotm.beyonders.sefirah.SefirahHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.ClientBeyonderCache;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class AbsolutePerceptionAbility extends PassiveAbility {
    private static final int SCAN_INTERVAL = 10;
    private static final int ANGEL_INTERVAL = 20 * 60;

    private final Map<UUID, Long> angelWarned = new HashMap<>();
    private final Map<UUID, Boolean> visionShut = new HashMap<>();
    private final Map<UUID, Set<String>> noticed = new HashMap<>();

    public AbsolutePerceptionAbility(String id) {
        super(id);
    }

    public static int revealRadius(UUID player) {
        if (!"wheel_of_fortune".equals(ClientBeyonderCache.getPathway(player))) return 0;
        int sequence = ClientBeyonderCache.getSequence(player);
        return radius(sequence);
    }

    private static int radius(int sequence) {
        return 32 + Math.max(0, 4 - sequence) * 8;
    }

    public static int lookReach(int sequence) {
        return (int) Math.clamp(1L << Math.max(0, 9 - sequence), 10, 200);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 4));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        if (player.tickCount % SCAN_INTERVAL != 0) return;
        int sequence = BeyonderData.getSequence(player);
        List<LivingEntity> nearby = new ArrayList<>(AbilityUtil.getNearbyEntities(player, serverLevel, player.position(), radius(sequence)));
        LivingEntity looked = AbilityUtil.getTargetEntity(player, lookReach(sequence), 2, true, true);
        if (looked != null && !nearby.contains(looked)) nearby.add(looked);
        warnAngel(player, nearby);
        closeVision(serverLevel, player, nearby, sequence);
        warnPlayers(player, nearby);
    }

    private void warnAngel(ServerPlayer player, java.util.List<LivingEntity> nearby) {
        LivingEntity god = null;
        double godBest = Double.MAX_VALUE;
        LivingEntity nearest = null;
        double best = Double.MAX_VALUE;
        int viewerSeq = BeyonderData.getSequence(player);
        for (LivingEntity other : nearby) {
            if (VisionaryHandler.shouldStayInvisible(viewerSeq, other)) continue;
            if (!BeyonderData.isBeyonder(other)) continue;
            int sequence = BeyonderData.getSequence(other);
            if (sequence > 2) continue;
            double distance = other.distanceToSqr(player);
            if (sequence == 0 && distance < godBest) {
                godBest = distance;
                god = other;
            }
            if (distance < best) {
                best = distance;
                nearest = other;
            }
        }
        if (nearest == null) return;
        long now = player.level().getGameTime();
        Long last = angelWarned.get(player.getUUID());
        if (last != null && now - last < ANGEL_INTERVAL) return;
        angelWarned.put(player.getUUID(), now);
        String key = god != null ? "ability.lotmcraft.absolute_perception.god" : "ability.lotmcraft.absolute_perception.angel";
        player.displayClientMessage(Component.translatable(key, nearest.getDisplayName()).withColor(0xFFc0f6fc), false);
    }

    private void closeVision(ServerLevel level, ServerPlayer player, java.util.List<LivingEntity> nearby, int sequence) {
        boolean corrupt = false;
        for (LivingEntity other : nearby) {
            int otherSeq = BeyonderData.getSequence(other);
            if (BeyonderData.isBeyonder(other) && otherSeq <= 1 && otherSeq < sequence) {
                corrupt = true;
                break;
            }
            if (other instanceof ServerPlayer subject) {
                if ("sefirah_castle".equalsIgnoreCase(SefirahHandler.getClaimedSefirot(subject))) {
                    corrupt = true;
                    break;
                }
            }
        }
        if (!corrupt) {
            visionShut.remove(player.getUUID());
            return;
        }
        if (Boolean.TRUE.equals(visionShut.get(player.getUUID()))) return;
        if (!(LOTMCraft.abilityHandler.getById("spirit_vision_ability") instanceof SpiritVisionAbility vision)) return;
        if (!vision.isActiveForEntity(player)) return;
        vision.onAbilityUse(level, player);
        visionShut.put(player.getUUID(), true);
        player.displayClientMessage(Component.translatable("ability.lotmcraft.absolute_perception.vision").withColor(0xFFc0f6fc), false);
    }

    private void warnPlayers(ServerPlayer player, java.util.List<LivingEntity> nearby) {
        List<Notice> present = new ArrayList<>();
        for (LivingEntity other : nearby) {
            if (!(other instanceof Player subject)) continue;
            String id = subject.getUUID().toString();
            if (de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteApi.isDetectableHost(subject, de.jakob.lotm.util.BeyonderData.getSequence(player))) {
                present.add(new Notice(id + ":parasite", "ability.lotmcraft.absolute_perception.parasitized", subject));
            }
            if (subject.getData(ModAttachments.MARIONETTE_COMPONENT).isMarionette()) {
                present.add(new Notice(id + ":marionette", "ability.lotmcraft.absolute_perception.marionette", subject));
            }
            if (ControllingUtils.isControlling(subject)) {
                present.add(new Notice(id + ":controlled", "ability.lotmcraft.absolute_perception.controlled", subject));
            }
            if (!subject.getData(ModAttachments.SHAPE_SHIFT).getShape().isEmpty()) {
                present.add(new Notice(id + ":disguised", "ability.lotmcraft.absolute_perception.disguised", subject));
            }
        }
        Set<String> keys = new HashSet<>();
        for (Notice notice : present) keys.add(notice.key);
        Set<String> known = noticed.computeIfAbsent(player.getUUID(), id -> new HashSet<>());
        known.retainAll(keys);
        for (Notice notice : present) {
            if (!known.add(notice.key)) continue;
            player.displayClientMessage(Component.translatable(notice.lang, notice.subject.getDisplayName()).withColor(0xFFc0f6fc), false);
            return;
        }
    }

    private record Notice(String key, String lang, Player subject) {
    }
}
