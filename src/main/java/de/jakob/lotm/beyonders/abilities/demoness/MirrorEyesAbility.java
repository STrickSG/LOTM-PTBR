package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.network.packets.toClient.OpenMirrorViewScreenPacket;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.beyonders.abilities.door.DimensionSightAbility;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorClones;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.Entity;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MirrorEyesAbility extends SelectableAbility {

    private static final int VOICE_RANGE = 20;
    private static final int VOICE_WINDOW = 20 * 60;
    private static final int ALERT_GAP = 20 * 15;

    private static final Map<UUID, List<GlobalPos>> WATCHED = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> RADIUS = EntityCleanup.track(new ConcurrentHashMap<>());
    private static final Map<String, Long> ALERTED = new ConcurrentHashMap<>();
    private static final Map<UUID, Voice> PENDING_VOICE = new ConcurrentHashMap<>();

    private record Voice(long until, List<GlobalPos> mirrors) {
    }

    public MirrorEyesAbility(String id) {
        super(id, 2);
        hasOptimalDistance = false;
        canBeUsedByNPC = false;
        canBeCopied = false;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(960f, 720f, 560f, 400f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 3));
    }

    @Override
    protected float getSpiritualityCost() {
        return 400;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.mirror_eyes.surveillance", "ability.lotmcraft.mirror_eyes.voice", "ability.lotmcraft.mirror_eyes.swallow", "ability.lotmcraft.mirror_eyes.view"};
    }

    private void swallow(ServerLevel level, LivingEntity entity, int sequence) {
        Vec3 eye = entity.getEyePosition();
        Vec3 end = eye.add(entity.getLookAngle().normalize().scale(64));
        Entity attack = null;
        double best = Double.MAX_VALUE;
        for (Entity candidate : level.getEntities(entity, new AABB(eye, end).inflate(4), other -> !(other instanceof LivingEntity) && !(other instanceof ItemEntity)
                && !(other instanceof net.minecraft.world.entity.decoration.HangingEntity) && other.isAlive())) {
            var hit = candidate.getBoundingBox().inflate(0.5).clip(eye, end);
            if (hit.isEmpty()) continue;
            double distance = hit.get().distanceTo(eye);
            if (distance < best) {
                best = distance;
                attack = candidate;
            }
        }
        if (attack == null) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_eyes.nothing_to_swallow");
            return;
        }
        AABB size = attack.getBoundingBox();
        float cost = (float) Math.max(20, size.getXsize() * size.getYsize() * size.getZsize() * 40);
        if (!entity.hasInfiniteMaterials() && BeyonderData.getSpirituality(entity) < cost) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_eyes.too_big");
            return;
        }
        if (!entity.hasInfiniteMaterials()) BeyonderData.reduceSpirituality(entity, cost);
        MirrorClones.shatter(level, attack.position(), (float) Math.min(3, Math.max(0.6, size.getSize())));
        attack.discard();
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_eyes.swallowed");
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        switch (selectedAbility) {
            case 0 -> watch(serverLevel, entity, sequence);
            case 1 -> prepareVoice(serverLevel, entity);
            case 2 -> swallow(serverLevel, entity, sequence);
            case 3 -> openView(entity);
        }
    }

    private static void openView(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) return;
        if (DimensionSightAbility.closeView(player.getUUID())) {
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_eyes.view_closed");
            return;
        }
        List<GlobalPos> watched = WATCHED.getOrDefault(player.getUUID(), List.of());
        if (watched.isEmpty()) {
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_eyes.no_watched");
            return;
        }
        List<String> labels = new ArrayList<>();
        for (GlobalPos mirror : watched) {
            BlockPos pos = mirror.pos();
            labels.add(mirror.dimension().location().getPath() + "  " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
        }
        PacketHandler.sendToPlayer(player, new OpenMirrorViewScreenPacket(labels));
    }

    public static void view(ServerPlayer player, int index) {
        List<GlobalPos> watched = WATCHED.get(player.getUUID());
        if (watched == null || index < 0 || index >= watched.size()) return;
        if (!(LOTMCraft.abilityHandler.getById("mirror_eyes_ability") instanceof MirrorEyesAbility ability) || !ability.hasAbility(player, false)) return;
        GlobalPos mirror = watched.get(index);
        ServerLevel level = player.server.getLevel(mirror.dimension());
        if (level == null) return;
        level.getChunk(mirror.pos().getX() >> 4, mirror.pos().getZ() >> 4);
        if (!DemonessUtil.isMirror(level, mirror.pos())) {
            watched.remove(index);
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_eyes.view_broken");
            return;
        }
        DimensionSightAbility.viewSpot(player, level, mirror.pos());
        DemonessUtil.msg(player, "ability.lotmcraft.mirror_eyes.view_opened");
    }

    private void watch(ServerLevel level, LivingEntity entity, int sequence) {
        BlockPos mirror = DemonessUtil.lookedAtMirror(entity, 32);
        if (mirror == null) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_eyes.no_mirror");
            return;
        }
        List<GlobalPos> watched = WATCHED.computeIfAbsent(entity.getUUID(), k -> new ArrayList<>());
        GlobalPos mark = GlobalPos.of(level.dimension(), mirror);
        if (watched.remove(mark)) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_eyes.unwatched");
            return;
        }
        int limit = 3 + (3 - Math.min(3, sequence)) * 2;
        if (watched.size() >= limit) watched.remove(0);
        watched.add(mark);
        RADIUS.put(entity.getUUID(), (int) Math.min(10, 5 + (3 - Math.min(3, sequence)) * 1.7));
        if (entity instanceof ServerPlayer player) {
            level.sendParticles(player, ParticleTypes.END_ROD, true, mirror.getX() + 0.5, mirror.getY() + 0.5, mirror.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.02);
        }
        level.playSound(null, mirror, SoundEvents.ENDER_EYE_LAUNCH, SoundSource.PLAYERS, 0.8f, 1.3f);
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_eyes.watching", watched.size(), limit);
    }

    private void prepareVoice(ServerLevel level, LivingEntity entity) {
        BlockPos looked = DemonessUtil.lookedAtMirror(entity, 32);
        List<GlobalPos> mirrors = looked != null ? List.of(GlobalPos.of(level.dimension(), looked))
                : new ArrayList<>(WATCHED.getOrDefault(entity.getUUID(), List.of()));
        if (mirrors.isEmpty()) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_eyes.no_mirror");
            return;
        }
        PENDING_VOICE.put(entity.getUUID(), new Voice(level.getGameTime() + VOICE_WINDOW, mirrors));
        level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.7f, 1.6f);
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_eyes.voice_ready", mirrors.size());
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer speaker = event.getPlayer();
        String text = event.getRawText();
        speaker.server.execute(() -> transmit(speaker, text));
    }

    private static void transmit(ServerPlayer speaker, String text) {
        Voice voice = PENDING_VOICE.remove(speaker.getUUID());
        if (voice == null || voice.until < speaker.serverLevel().getGameTime()) return;
        Component line = Component.translatable("ability.lotmcraft.mirror_eyes.voice_line", speaker.getName(), text).withColor(DemonessUtil.COLOR);
        int heard = 0;
        for (GlobalPos mirror : voice.mirrors) {
            ServerLevel level = speaker.server.getLevel(mirror.dimension());
            if (level == null) continue;
            for (ServerPlayer listener : level.getPlayers(p -> p != speaker && p.blockPosition().distSqr(mirror.pos()) <= VOICE_RANGE * VOICE_RANGE)) {
                AbilityUtil.sendActionBar(listener, line);
                listener.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 0.8f);
                heard++;
            }
            level.sendParticles(ParticleTypes.END_ROD, mirror.pos().getX() + 0.5, mirror.pos().getY() + 0.5, mirror.pos().getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.02);
        }
        DemonessUtil.msg(speaker, "ability.lotmcraft.mirror_eyes.voice_sent", heard);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (WATCHED.isEmpty() || event.getServer().getTickCount() % 20 != 0) return;
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        for (Map.Entry<UUID, List<GlobalPos>> entry : WATCHED.entrySet()) {
            ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());
            if (owner == null) continue;
            int radius = RADIUS.getOrDefault(entry.getKey(), 6);
            for (GlobalPos mirror : new ArrayList<>(entry.getValue())) {
                ServerLevel level = server.getLevel(mirror.dimension());
                if (level == null || !level.isLoaded(mirror.pos())) continue;
                if (!DemonessUtil.isMirrorBlock(level.getBlockState(mirror.pos()))) {
                    entry.getValue().remove(mirror);
                    DemonessUtil.msg(owner, "ability.lotmcraft.mirror_eyes.mirror_broken");
                    continue;
                }
                for (LivingEntity visitor : level.getEntitiesOfClass(LivingEntity.class, new AABB(mirror.pos()).inflate(radius),
                        e -> e != owner && e.isAlive() && worthWatching(e) && !AllyUtil.areAllies(owner, e))) {
                    String key = entry.getKey() + "|" + visitor.getUUID() + "|" + mirror.pos().asLong();
                    Long last = ALERTED.get(key);
                    if (last != null && now - last < ALERT_GAP) continue;
                    ALERTED.put(key, now);
                    AbilityUtil.sendActionBar(owner, Component.translatable("ability.lotmcraft.mirror_eyes.alert", visitor.getName(),
                            mirror.pos().getX(), mirror.pos().getY(), mirror.pos().getZ()).withColor(DemonessUtil.COLOR));
                    owner.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.5f);
                }
            }
        }
        if (server.getTickCount() % 1200 == 0) ALERTED.values().removeIf(at -> now - at > ALERT_GAP);
    }

    private static boolean worthWatching(LivingEntity entity) {
        return entity instanceof Player || entity instanceof BeyonderNPCEntity || entity.getType().getCategory() == MobCategory.MONSTER;
    }
}
