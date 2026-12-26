package de.jakob.lotm.beyonders.abilities.abyss.DangerPremonition;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.abyss.CorruptingVoiceAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbility.Bloodline;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.network.packets.toClient.DangerPremonitionPacket;
import de.jakob.lotm.network.packets.toClient.DangerPremonitionPacket.ProfileEntry;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class DangerPremonitionAbility extends ToggleAbility {

    //tuning
    private static final int TICK_STEP = 10;

    // Gains, lowest to highest.
    private static final double RANGE_GAIN = 0.25;
    private static final double ABILITY_GAIN = 8.0;
    private static final double NAME_GAIN = 20.0;

    // Start bar
    private static final double BASE_START_REQUIRED = 100.0;
    private static final double START_DISCOUNT_PER_SEQ = 0.05;
    private static final double START_MIN_FACTOR = 0.7;
    private static final double START_FACTOR_DIFF_1 = 1.25;
    private static final double START_GROWTH_PER_EXTRA_SEQ = 2.5;

    private static final Map<Bloodline, Double> SEQ6_RANGE = new EnumMap<>(Bloodline.class);

    static {
        SEQ6_RANGE.put(Bloodline.CURSELING, 500.0);
        SEQ6_RANGE.put(Bloodline.SHADOW_SHIFTER, 400.0);
        SEQ6_RANGE.put(Bloodline.SHAPESHIFTER, 300.0);
        SEQ6_RANGE.put(Bloodline.PHANTOM, 200.0);
        SEQ6_RANGE.put(Bloodline.CORRODER, 100.0);
        SEQ6_RANGE.put(Bloodline.FLAME_DEVIL, 100.0);
    }
    private static final Map<Bloodline, Double> START_FACTOR = new EnumMap<>(Bloodline.class);

    static {
        START_FACTOR.put(Bloodline.SHAPESHIFTER, 0.8);
        START_FACTOR.put(Bloodline.PHANTOM, 1.0);
        START_FACTOR.put(Bloodline.CORRODER, 1.2);
        START_FACTOR.put(Bloodline.FLAME_DEVIL, 1.4);
        START_FACTOR.put(Bloodline.CURSELING, 1.6);
        START_FACTOR.put(Bloodline.SHADOW_SHIFTER, 1.8);
    }

    // Profile stages: progress needed to reach each stage (index = stage).
    private static final double[] STAGE_THRESHOLDS = {0, 100, 250, 500, 900, 1500, 2400, 3600, 5200};
    private static final double SEQ_DIFF_SLOWDOWN = 0.35;

    private static final double DECAY_PER_STEP = 2.0;

    private static final int TICKS_PER_MINUTE = 20 * 60;
    private static final int AUTOSAVE_TICKS = 600;
    private static final int ECHO_UNLOCK_STAGE = 5;
    private static final int ECHO_COOLDOWN_MIN = 30;
    private static final int ECHO_COOLDOWN_FAST_MIN = 15; // stage 8

    //state
    private static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Map<UUID, Profile>> PROFILES = new ConcurrentHashMap<>();
    private static final Map<UUID, Map<UUID, Pending>> PENDING = new ConcurrentHashMap<>();
    private static final class Pending {
        double progress;
    }

    private static final class Profile {
        double progress;
        int stage;
        Vec3 directionPos;
        String directionDim = "";
        String name = "";
        String pathway = "";
        int sequence = -1;
        Vec3 lastKnownPos;
        List<String> allies = List.of();
        List<String> anchors = List.of();
        long lastSlowUpdateTick = Long.MIN_VALUE;
        long echoReadyTick = 0;
        boolean echoArmed;
    }

    public DangerPremonitionAbility(String id) {
        super(id, "malice");
        clientTicks = false;
        hasOptimalDistance = false;
        doesNotIncreaseDigestion = true;
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeShared = false;
        cannotBeStolen = true;
        canBeReplicated = false;
        tickRate = TICK_STEP;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("abyss", 6));
    }

    @Override
    public float getSpiritualityCost() {
        return 0;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return false; // profiles are player-vs-player only
    }

    //toggle lifecycle
    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer player && player.isShiftKeyDown() && isActiveForEntity(player)) {
            openProfileScreen(player);
            return;
        }
        super.onAbilityUse(level, entity);
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        ACTIVE.add(entity.getUUID());
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        ACTIVE.remove(entity.getUUID());
        Map<UUID, Profile> map = PROFILES.get(entity.getUUID());
        if (map != null) map.values().forEach(p -> p.echoArmed = false);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        if (!(entity instanceof ServerPlayer observer) || !(level instanceof ServerLevel serverLevel)) return;
        ACTIVE.add(observer.getUUID());
        if (observer.tickCount % AUTOSAVE_TICKS < TICK_STEP) saveFor(observer);
        for (ServerPlayer target : serverLevel.players()) {
            if (target == observer || !target.isAlive() || !BeyonderData.isBeyonder(target)) continue;
            if (isConcealed(observer, target)) continue;
            if (observer.distanceTo(target) <= getDetectionRange(observer, target)) {
                applyGain(observer, target, RANGE_GAIN);
            }
        }
        Map<UUID, Profile> profiles = PROFILES.get(observer.getUUID());
        if (profiles == null) return;
        MinecraftServer server = observer.server;
        long gameTime = serverLevel.getGameTime();
        Iterator<Map.Entry<UUID, Profile>> it = profiles.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Profile> e = it.next();
            Profile profile = e.getValue();
            ServerPlayer target = server.getPlayerList().getPlayer(e.getKey());
            if (target == null) continue;
            if (isConcealed(observer, target)) {
                profile.progress -= DECAY_PER_STEP;
                if (profile.progress <= 0) {
                    it.remove();
                    AbilityUtil.sendActionBar(observer, Component.translatableWithFallback("lotmcraft.msg.danger_premonition_ability.a_profile_has_faded_from_your", "A profile has faded from your senses"));
                } else {
                    profile.stage = stageFor(profile.progress);
                }
                continue;
            }
            refreshStatic(profile, target);
            if (profile.directionPos == null) snapshotDirection(profile, target);   // <- add (old saves, stages 0-3)
            int interval = coordIntervalMinutes(profile.stage);
            // Long.MIN_VALUE means "snapshot now"; gameTime - MIN_VALUE overflowed negative, so coords/allies never updated
            boolean due = profile.lastSlowUpdateTick == Long.MIN_VALUE || profile.lastSlowUpdateTick > gameTime
                    || gameTime - profile.lastSlowUpdateTick >= (long) interval * TICKS_PER_MINUTE;
            if (interval >= 0 && due) {
                profile.lastKnownPos = target.position();
                snapshotDirection(profile, target);                                  // <- add
                profile.allies = profile.stage >= 6 ? alliesOf(server, target) : List.of();
                profile.anchors = profile.stage >= 7 ? anchorsOf(target) : List.of();
                profile.lastSlowUpdateTick = gameTime;
            }
        }
    }

    //gains
    private static void applyGain(ServerPlayer observer, ServerPlayer target, double gain) {
        int diff = seqOf(observer) - seqOf(target); // > 0 => target is stronger
        Profile profile = profileOf(observer.getUUID(), target.getUUID());
        if (profile != null) {
            int before = profile.stage;
            addProgress(observer, profile, gain, diff, bloodlineStartFactor(target));
            if (profile.stage > before) snapshotDirection(profile, target);
            return;
        }
        Pending pending = pendingOf(observer.getUUID(), target.getUUID());
        pending.progress += gain;
        if (pending.progress >= startRequired(diff, target)) {
            Profile created = new Profile();
            refreshStatic(created, target);
            snapshotDirection(created, target);
            PROFILES.computeIfAbsent(observer.getUUID(), k -> new ConcurrentHashMap<>()).put(target.getUUID(), created);
            Map<UUID, Pending> m = PENDING.get(observer.getUUID());
            if (m != null) m.remove(target.getUUID());
            AbilityUtil.sendActionBar(observer, Component.translatableWithFallback("lotmcraft.msg.danger_premonition_ability.danger_premonition_an_investigation_has_begun", "Danger Premonition: an investigation has begun."));
        }
    }
    private static void addProgress(ServerPlayer observer, Profile profile, double amount, int seqDiff, double bloodlineFactor) {
        profile.progress += amount / (1.0 + SEQ_DIFF_SLOWDOWN * Math.abs(seqDiff)) / bloodlineFactor;
        int newStage = stageFor(profile.progress);
        if (newStage > profile.stage) {
            profile.stage = newStage;
            if (newStage >= 4) profile.lastSlowUpdateTick = Long.MIN_VALUE; // snapshot on the next tick
            AbilityUtil.sendActionBar(observer, Component.translatableWithFallback("lotmcraft.msg.danger_premonition_ability.danger_premonition_profile_reached_stage_s", "Danger Premonition: profile reached stage %s", String.valueOf(newStage)));
        } else {
            profile.stage = newStage;
        }
    }
    private static int stageFor(double progress) {
        int stage = 0;
        for (int i = 1; i < STAGE_THRESHOLDS.length; i++) {
            if (progress >= STAGE_THRESHOLDS[i]) stage = i;
        }
        return stage;
    }
    private static double startRequired(int diff, LivingEntity target) {
        double diffFactor;
        if (diff <= 0) {
            diffFactor = Math.max(START_MIN_FACTOR, 1.0 + START_DISCOUNT_PER_SEQ * diff);
        } else if (diff == 1) {
            diffFactor = START_FACTOR_DIFF_1;
        } else {
            diffFactor = START_FACTOR_DIFF_1 * Math.pow(START_GROWTH_PER_EXTRA_SEQ, diff - 1);
        }
        return BASE_START_REQUIRED * diffFactor * bloodlineStartFactor(target);
    }
    //range / bloodline ranking
    public static double getDetectionRange(LivingEntity observer, LivingEntity ignoredTarget) {
        int sequence = seqOf(observer);
        if (sequence <= 0) {
            return Double.POSITIVE_INFINITY;
        }
        if (sequence == 1) {
            return 8000.0;
        }
        Bloodline bloodline = bloodlineOf(observer);
        double startRange = SEQ6_RANGE.getOrDefault(bloodline, 2500.0);
        sequence = Math.clamp(sequence, 2, 6);
        double progress = (6.0 - sequence) / 5.0;
        return startRange + (8000.0 - startRange) * progress;
    }
    private static double bloodlineStartFactor(LivingEntity target) {
        Bloodline b = bloodlineOf(target);
        if (b == null) return 0.6;
        double seq6Factor = START_FACTOR.getOrDefault(b, 1.0);
        double progress = Math.clamp((6.0 - seqOf(target)) / 6.0, 0.0, 1.0);
        return seq6Factor + (0.6 - seq6Factor) * progress;
    }
    private static Bloodline bloodlineOf(LivingEntity target) {
        if (!"abyss".equals(BeyonderData.getPathway(target))) return null;
        if (target.level() instanceof ServerLevel sl) DevilBloodlineAbility.assignBloodlineIfMissing(target, sl);
        var comp = target.getData(ModAttachments.BLOODLINE_COMPONENT.get());
        if (comp.hasBloodline()) {
            try {
                return Bloodline.valueOf(comp.getBloodline());
            } catch (IllegalArgumentException ignored) {
                // fall through to the stable fallback below
            }
        }
        // Stable fallback so an Abyss player is never without one (same player => same bloodline).
        Bloodline[] all = Bloodline.values();
        return all[Math.floorMod(target.getUUID().hashCode(), all.length)];
    }

    //snapshots
    private static void refreshStatic(Profile p, ServerPlayer target) {
        p.name = target.getGameProfile().getName();
        p.pathway = BeyonderData.getPathway(target);
        p.sequence = seqOf(target);
    }
    private static void snapshotDirection(Profile p, ServerPlayer target) {
        p.directionPos = target.position();
        p.directionDim = target.level().dimension().location().toString();
    }
    private static List<String> alliesOf(MinecraftServer server, ServerPlayer target) {
        List<String> out = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p != target && AllyUtil.isAlly(target, p.getUUID())) out.add(p.getGameProfile().getName());
        }
        return out;
    }
    // PLACEHOLDER: wire to the anchor system
    private static List<String> anchorsOf(ServerPlayer ignoredTarget) {
        return List.of();
    }
    private static int coordIntervalMinutes(int stage) {
        if (stage >= 8) return 5;
        if (stage == 7) return 10;
        if (stage == 6) return 15;
        if (stage >= 4) return 20;
        return -1;
    }
    //concealment
    private static boolean isConcealed(LivingEntity observer, LivingEntity target) {
        return de.jakob.lotm.beyonders.abilities.error.handler.DeceitHandler.isHiddenFromIntuition(observer, target) || de.jakob.lotm.beyonders.abilities.twilight_giant.MindConcealmentAbility.isHiddenFrom(observer, target);
    }
    private static int seqOf(LivingEntity entity) {
        return BeyonderData.getSequence(entity);
    }
    //events and hooks
    @SubscribeEvent
    public static void onAbilityUsedEvent(AbilityUsedEvent event) {
        if (event.getAbility() instanceof ToggleAbility) return;
        onAbilityUsed(event.getEntity());
    }

    public static void onAbilityUsed(LivingEntity user) {
        if (!(user instanceof ServerPlayer target) || target.getServer() == null) return;
        for (UUID oid : ACTIVE) {
            if (oid.equals(target.getUUID())) continue;
            ServerPlayer observer = target.getServer().getPlayerList().getPlayer(oid);
            if (observer == null || observer.level() != target.level()) continue;
            if (isConcealed(observer, target)) continue;
            if (observer.distanceTo(target) > getDetectionRange(observer, target)) continue;
            applyGain(observer, target, ABILITY_GAIN);
        }
    }
    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer speaker = event.getPlayer();
        if (speaker.getServer() == null) return;
        String text = event.getRawText();
        String lower = text.toLowerCase(Locale.ROOT);
        Map<UUID, Profile> own = PROFILES.get(speaker.getUUID());
        if (own != null && ACTIVE.contains(speaker.getUUID())) {
            for (Map.Entry<UUID, Profile> e : own.entrySet()) {
                if (e.getValue().echoArmed) {
                    e.getValue().echoArmed = false;
                    triggerEchoOfCorruption(speaker, e.getKey(), e.getValue(), text);
                    break;
                }
            }
        }
        if (!BeyonderData.isBeyonder(speaker)) return;
        for (UUID oid : ACTIVE) {
            if (oid.equals(speaker.getUUID())) continue;
            ServerPlayer observer = speaker.getServer().getPlayerList().getPlayer(oid);
            if (observer == null) continue;
            if (!lower.contains(observer.getGameProfile().getName().toLowerCase(Locale.ROOT))) continue;
            if (isConcealed(observer, speaker)) continue;
            applyGain(observer, speaker, NAME_GAIN);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) loadFor(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            saveFor(player);
            PROFILES.remove(player.getUUID());
            PENDING.remove(player.getUUID());
        }
        ACTIVE.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) saveFor(player);
    }
    //Echo of Corruption (PLACEHOLDER)
    public static void armEchoOfCorruption(ServerPlayer observer, UUID targetId) {
        Profile profile = profileOf(observer.getUUID(), targetId);
        if (profile == null || profile.stage < ECHO_UNLOCK_STAGE) return;
        long now = observer.serverLevel().getGameTime();
        if (now < profile.echoReadyTick) {
            AbilityUtil.sendActionBar(observer, Component.translatableWithFallback("lotmcraft.msg.danger_premonition_ability.echo_of_corruption_on_cooldown_ss", "Echo of Corruption on cooldown (%ss)", String.valueOf(((profile.echoReadyTick - now) / 20))));
            return;
        }
        PROFILES.get(observer.getUUID()).values().forEach(p -> p.echoArmed = false);
        profile.echoArmed = true;
        AbilityUtil.sendActionBar(observer, Component.translatableWithFallback("lotmcraft.msg.danger_premonition_ability.echo_of_corruption_armed_your_next", "Echo of Corruption armed: your next message will carry it."));
    }
    private static void triggerEchoOfCorruption(ServerPlayer observer, UUID targetId, Profile profile, String message) {
        ServerPlayer target = observer.server.getPlayerList().getPlayer(targetId);
        if (target == null || !target.isAlive() || isConcealed(observer, target)) {
            AbilityUtil.sendActionBar(observer, Component.translatableWithFallback("lotmcraft.msg.danger_premonition_ability.your_echo_finds_no_one_to", "Your echo finds no one to reach."));
            return;
        }
        long now = observer.serverLevel().getGameTime();
        int cdMin = profile.stage >= 8 ? ECHO_COOLDOWN_FAST_MIN : ECHO_COOLDOWN_MIN;
        profile.echoReadyTick = now + (long) cdMin * TICKS_PER_MINUTE;

        deliverEcho(observer, target, message);
    }
    private static void deliverEcho(ServerPlayer observer, ServerPlayer target, String Message) {
        CorruptingVoiceAbility.echoVoice(observer, target, Message);
        AbilityUtil.sendActionBar(observer, Component.translatableWithFallback("lotmcraft.msg.danger_premonition_ability.echo_of_corruption_sent_to_s", "Echo of Corruption sent to %s", String.valueOf(target.getGameProfile().getName())));
    }
    //profile screen
    public static void openProfileScreen(ServerPlayer observer) {
        if (!ACTIVE.contains(observer.getUUID())) return;
        long now = observer.serverLevel().getGameTime();
        MinecraftServer server = observer.server;
        List<ProfileEntry> entries = new ArrayList<>();
        Map<UUID, Profile> profiles = PROFILES.get(observer.getUUID());
        if (profiles != null) {
            for (Map.Entry<UUID, Profile> e : profiles.entrySet()) {
                entries.add(buildEntry(observer, server.getPlayerList().getPlayer(e.getKey()), e.getKey(), e.getValue(), now));
            }
        }
        Map<UUID, Pending> pendings = PENDING.get(observer.getUUID());
        if (pendings != null) {
            for (Map.Entry<UUID, Pending> e : pendings.entrySet()) {
                if (profiles != null && profiles.containsKey(e.getKey())) continue;
                ServerPlayer target = server.getPlayerList().getPlayer(e.getKey());
                if (target == null || e.getValue().progress <= 0) continue;
                int diff = seqOf(observer) - seqOf(target);
                float fraction = (float) Math.min(1.0, e.getValue().progress / startRequired(diff, target));
                entries.add(new ProfileEntry(e.getKey().toString(), "Unknown Beyonder", 0, 0f, true, fraction,
                        "", "", -1, "", List.of(), List.of(), false, 0, -1));
            }
        }
        PacketDistributor.sendToPlayer(observer, new DangerPremonitionPacket.OpenProfileScreen(entries));
    }

    private static ProfileEntry buildEntry(ServerPlayer observer, ServerPlayer target, UUID targetId, Profile p, long now) {
        int s = p.stage;
        String direction = "?";
        if (p.directionPos != null && p.directionDim.equals(observer.level().dimension().location().toString())) {
            Vec3 dir = p.directionPos.subtract(observer.position());
            direction = angleToCompass(Math.toDegrees(Math.atan2(-dir.x, dir.z)), observer.getYRot());
        }
        float stageFraction = 1f;
        if (s < STAGE_THRESHOLDS.length - 1) {
            double lo = STAGE_THRESHOLDS[s], hi = STAGE_THRESHOLDS[s + 1];
            stageFraction = (float) Math.clamp((p.progress - lo) / (hi - lo), 0.0, 1.0);
        }
        String coords = "";
        if (s >= 4 && p.lastKnownPos != null) {
            coords = String.format("%.0f, %.0f, %.0f", p.lastKnownPos.x, p.lastKnownPos.y, p.lastKnownPos.z);
        }
        int echoCooldown = s >= ECHO_UNLOCK_STAGE ? (int) Math.max(0, (p.echoReadyTick - now) / 20) : 0;
        return new ProfileEntry(
                targetId.toString(),
                s >= 3 && !p.name.isEmpty() ? p.name : "Unknown Beyonder",
                s, stageFraction, false, 0f,
                direction,
                s >= 1 ? p.pathway : "",
                s >= 2 ? p.sequence : -1,
                coords,
                s >= 6 ? p.allies : List.of(),
                s >= 7 ? p.anchors : List.of(),
                s >= ECHO_UNLOCK_STAGE,
                echoCooldown,
                coordIntervalMinutes(s));
    }
    // persistence
    private static final String NBT_ROOT = "lotm_danger_premonition";
    private static ListTag stringList(List<String> values) {
        ListTag list = new ListTag();
        for (String v : values) list.add(StringTag.valueOf(v));
        return list;
    }
    private static List<String> readStringList(CompoundTag tag, String key) {
        ListTag list = tag.getList(key, Tag.TAG_STRING);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) out.add(list.getString(i));
        return out;
    }
    private static void saveFor(ServerPlayer player) {
        CompoundTag root = new CompoundTag();
        ListTag profileList = new ListTag();
        Map<UUID, Profile> profiles = PROFILES.get(player.getUUID());
        if (profiles != null) {
            for (Map.Entry<UUID, Profile> e : profiles.entrySet()) {
                Profile p = e.getValue();
                CompoundTag t = new CompoundTag();
                t.putUUID("target", e.getKey());
                t.putDouble("progress", p.progress);
                t.putInt("stage", p.stage);
                t.putString("name", p.name);
                t.putString("pathway", p.pathway);
                t.putInt("sequence", p.sequence);
                if (p.lastKnownPos != null) {
                    t.putBoolean("hasPos", true);
                    t.putDouble("x", p.lastKnownPos.x);
                    t.putDouble("y", p.lastKnownPos.y);
                    t.putDouble("z", p.lastKnownPos.z);
                }
                t.put("allies", stringList(p.allies));
                t.put("anchors", stringList(p.anchors));
                t.putLong("lastSlow", p.lastSlowUpdateTick);
                t.putLong("echoReady", p.echoReadyTick);
                profileList.add(t);
            }
        }
        root.put("profiles", profileList);

        ListTag pendingList = new ListTag();
        Map<UUID, Pending> pendings = PENDING.get(player.getUUID());
        if (pendings != null) {
            for (Map.Entry<UUID, Pending> e : pendings.entrySet()) {
                CompoundTag t = new CompoundTag();
                t.putUUID("target", e.getKey());
                t.putDouble("progress", e.getValue().progress);
                pendingList.add(t);
            }
        }
        root.put("pending", pendingList);
        player.getPersistentData().put(NBT_ROOT, root);
    }

    private static void loadFor(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(NBT_ROOT)) return;
        CompoundTag root = data.getCompound(NBT_ROOT);

        Map<UUID, Profile> profiles = new ConcurrentHashMap<>();
        ListTag profileList = root.getList("profiles", Tag.TAG_COMPOUND);
        for (int i = 0; i < profileList.size(); i++) {
            CompoundTag t = profileList.getCompound(i);
            Profile p = new Profile();
            p.progress = t.getDouble("progress");
            p.stage = t.getInt("stage");
            p.name = t.getString("name");
            p.pathway = t.getString("pathway");
            p.sequence = t.getInt("sequence");
            if (t.getBoolean("hasPos")) p.lastKnownPos = new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"));
            p.allies = readStringList(t, "allies");
            p.anchors = readStringList(t, "anchors");
            p.lastSlowUpdateTick = t.getLong("lastSlow");
            p.echoReadyTick = t.getLong("echoReady");
            profiles.put(t.getUUID("target"), p);
        }
        PROFILES.put(player.getUUID(), profiles);

        Map<UUID, Pending> pendings = new ConcurrentHashMap<>();
        ListTag pendingList = root.getList("pending", Tag.TAG_COMPOUND);
        for (int i = 0; i < pendingList.size(); i++) {
            CompoundTag t = pendingList.getCompound(i);
            Pending p = new Pending();
            p.progress = t.getDouble("progress");
            pendings.put(t.getUUID("target"), p);
        }
        PENDING.put(player.getUUID(), pendings);
    }
    //utils
    private static Profile profileOf(UUID observer, UUID target) {
        Map<UUID, Profile> m = PROFILES.get(observer);
        return m == null ? null : m.get(target);
    }
    private static Pending pendingOf(UUID observer, UUID target) {
        return PENDING.computeIfAbsent(observer, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(target, k -> new Pending());
    }
    private static String angleToCompass(double absoluteAngleDeg, float entityYaw) {
        double relative = (absoluteAngleDeg - entityYaw + 360) % 360;
        if (relative < 22.5 || relative >= 337.5) return "↑ N";
        if (relative < 67.5)  return "↗ NE";
        if (relative < 112.5) return "→ E";
        if (relative < 157.5) return "↘ SE";
        if (relative < 202.5) return "↓ S";
        if (relative < 247.5) return "↙ SW";
        if (relative < 292.5) return "← W";
        return "↖ NW";
    }
}