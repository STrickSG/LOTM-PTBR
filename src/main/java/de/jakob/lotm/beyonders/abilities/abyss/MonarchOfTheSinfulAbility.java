package de.jakob.lotm.beyonders.abilities.abyss;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.abyss.evil.CourtNetwork;
import de.jakob.lotm.beyonders.abilities.abyss.evil.EvilStacks;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityHandler;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MonarchOfTheSinfulAbility extends SelectableAbility {

    private static final int COLOR = 0xFF8F34EB;
    //tuning
    public static final int COURT_TICKS = 20 * 60 * 10;
    public static final int LOSS_OF_CONTROL_TICKS = 20 * 5;
    public static final int WILD_CAST_TICKS = 20 * 10;
    public static final int WILD_CAST_INTERVAL = 40;
    public static final int ALLY_DISABLED_TICKS = 20 * 7;
    public static final double COURT_RING_RADIUS = 4.0;
    public static final int COURT_SUMMON_DELAY = 20 * 20;
    public enum Punishment {
        LOSS_OF_CONTROL("Loss of Control", "Their mind slips out of their grasp.", 3f),
        WILD_CASTING("Wild Casting", "Their abilities fire off at random.", 4f),
        STRIP_ALLEGIANCE("Strip Allegiance", "Their allies can hit them.", 5f);
        public final String title;
        public final String description;
        public final float cost;
        public String key() { return "lotmcraft.punishment." + name().toLowerCase(java.util.Locale.ROOT); }
        public Component titleComponent() { return Component.translatableWithFallback(key(), title); }
        Punishment(String title, String description, float cost) {
            this.title = title;
            this.description = description;
            this.cost = cost;
        }
    }
    private record Summon(UUID caster, ResourceKey<Level> dimension, Vec3 origin, float yRot, float xRot, long end) {}
    private static final class WildCast {
        final long end;
        long next;
        WildCast(long end, long next) {
            this.end = end;
            this.next = next;
        }
    }
    private record PendingSummon(
            UUID caster,
            ResourceKey<Level> dimension,
            Vec3 origin,
            float yRot,
            float xRot,
            long summonAt
    ) {}
    private static final Map<UUID, Summon> SUMMONED = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ALLY_DISABLED = new ConcurrentHashMap<>();
    private static final Map<UUID, WildCast> WILD_CASTING = new ConcurrentHashMap<>();
    private static final Map<UUID, PendingSummon> PENDING_SUMMONS = new ConcurrentHashMap<>();
    private static final String COURT_SEAL_CAUSE = "monarch_of_the_sinful";

    public MonarchOfTheSinfulAbility(String id) {
        super(id, 20f, "corruption");
        canBeUsedInArtifact = false;
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeImitated = false;
        canBeShared = false;
        canBeReplicated = true;
        cannotBeStolen = true;
    }
    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("abyss", 1));
    }
    @Override
    protected float getSpiritualityCost() {
        return 300;
    }
    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.monarch_of_the_sinful.summon_court",
                "ability.lotmcraft.monarch_of_the_sinful.punish_court"
        };
    }
    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel) || !(entity instanceof ServerPlayer player)) return;

        float stacks = EvilStacks.get(player);
        if (!EvilStacks.isEvil(player)) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.monarch_of_the_sinful_ability.not_evil_enough", "You are not evil enough (%s / %s stacks).", String.format(Locale.ROOT, "%.2f", stacks), String.format(Locale.ROOT, "%.0f", EvilStacks.EVIL_THRESHOLD)).withColor(COLOR));
            return;
        }
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        switch (abilityIndex) {
            case 0 -> CourtNetwork.open(player, CourtNetwork.SUMMON, seq);
            case 1 -> CourtNetwork.open(player, CourtNetwork.PUNISH, seq);
        }
    }
    //candidates
    public static int seqOf(LivingEntity e) {
        return BeyonderData.isBeyonder(e) ? BeyonderData.getSequence(e) : 10;
    }
    public static boolean isEvilTarget(ServerPlayer p) {
        return EvilStacks.isEvil(p);
    }
    private static boolean isCandidate(ServerPlayer caster, ServerPlayer t, int casterSeq) {
        return t != caster && t.isAlive() && !t.isSpectator() && seqOf(t) > casterSeq && isEvilTarget(t);
    }
    public static List<ServerPlayer> candidates(ServerPlayer caster, int casterSeq) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer t : Objects.requireNonNull(caster.getServer()).getPlayerList().getPlayers()) if (isCandidate(caster, t, casterSeq)) out.add(t);
        out.sort(Comparator.<ServerPlayer>comparingInt(MonarchOfTheSinfulAbility::seqOf).thenComparing(p -> p.getName().getString()));
        return out;
    }
    // summon the court
    public static void summonCourt(ServerPlayer caster, Collection<String> names, int casterSeq) {
        if (!(caster.level() instanceof ServerLevel level)) return;
        MinecraftServer server = level.getServer();
        List<ServerPlayer> valid = new ArrayList<>();
        for (String name : names) {
            ServerPlayer t = server.getPlayerList().getPlayerByName(name);
            if (t != null && isCandidate(caster, t, casterSeq)
                    && !SUMMONED.containsKey(t.getUUID())
                    && !PENDING_SUMMONS.containsKey(t.getUUID())
                    && !valid.contains(t)) valid.add(t);
        }
        if (valid.isEmpty()) {
            AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.msg.monarch_of_the_sinful_ability.no_one_answered_your_invitation", "No one answered your invitation.").withColor(COLOR));
            return;
        }
        long summonAt = level.getGameTime() + COURT_SUMMON_DELAY;
        int seconds = COURT_SUMMON_DELAY / 20;
        for (ServerPlayer t : valid) {
            PENDING_SUMMONS.put(t.getUUID(), new PendingSummon(caster.getUUID(), t.level().dimension(), t.position(), t.getYRot(), t.getXRot(), summonAt));
            AbilityUtil.sendActionBar(t, Component.translatableWithFallback("lotmcraft.msg.monarch_of_the_sinful_ability.s_has_invited_you_to_their", "%s has invited you to their court. You will be brought before them in %s seconds, and your abilities will be sealed.", caster.getName().getString(), String.valueOf(seconds)).withColor(COLOR));
        }
        AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.msg.monarch_of_the_sinful_ability.s_of_s_guest_s_answered", "%s of %s guest(s) answered your invitation. They arrive in %s seconds.", String.valueOf(valid.size()), String.valueOf(names.size()), String.valueOf(seconds)).withColor(COLOR));
    }
    public static boolean hasActiveCourt(UUID caster) {
        return SUMMONED.values().stream().anyMatch(s -> s.caster().equals(caster));
    }
    public static void endCourt(ServerPlayer caster) {
        if (caster.getServer() == null) return;
        endCourt(caster.getServer(), caster.getUUID());
    }
    private static void endCourt(MinecraftServer server, UUID casterId) {
        List<UUID> participants = SUMMONED.entrySet().stream()
                .filter(e -> e.getValue().caster().equals(casterId))
                .map(Map.Entry::getKey)
                .toList();
        if (participants.isEmpty()) return;
        for (UUID id : participants) endSummon(server, id);
        ServerPlayer caster = server.getPlayerList().getPlayer(casterId);
        if (caster != null) {
            AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.msg.monarch_of_the_sinful_ability.your_court_has_been_dismissed", "Your court has been dismissed.").withColor(COLOR));
        }
    }
    private static boolean isCourtParticipant(UUID caster, UUID player) {
        return caster.equals(player) || Optional.ofNullable(SUMMONED.get(player)).map(s -> s.caster().equals(caster)).orElse(false);
    }
    private static UUID getCourtCaster(UUID participant) {
        Summon own = SUMMONED.get(participant);
        if (own != null) return own.caster();
        if (hasActiveCourt(participant)) return participant;
        return null;
    }
    @SubscribeEvent
    public static void onCourtDamage(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        UUID caster = getCourtCaster(victim.getUUID());
        if (caster == null) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        if (isCourtParticipant(caster, attacker.getUUID())) return;
        if (victim.level() instanceof ServerLevel level) endCourt(level.getServer(), caster);
    }
    private static void endSummon(MinecraftServer server, UUID targetId) {
        Summon s = SUMMONED.remove(targetId);
        if (s == null) return;
        ServerPlayer t = server.getPlayerList().getPlayer(targetId);
        if (t == null) return;
        BeyonderData.removeModifier(t, "sealed");
        t.getData(de.jakob.lotm.attachments.ModAttachments.DISABLED_ABILITIES_COMPONENT).enableAbilityUsage(COURT_SEAL_CAUSE);
        if (!t.isAlive()) return;
        ServerLevel dest = server.getLevel(s.dimension());
        if (dest != null) {
            t.teleportTo(dest, s.origin().x, s.origin().y, s.origin().z, s.yRot(), s.xRot());
        }
        AbilityUtil.sendActionBar(t, Component.translatableWithFallback("lotmcraft.msg.monarch_of_the_sinful_ability.the_court_is_dismissed", "The court is dismissed.").withColor(COLOR));
    }
    //punish the court
    public static void punish(ServerPlayer caster, String targetName, Punishment punishment, int casterSeq) {
        if (!(caster.level() instanceof ServerLevel level)) return;
        MinecraftServer server = level.getServer();
        ServerPlayer target = server.getPlayerList().getPlayerByName(targetName);
        if (target == null || !isCandidate(caster, target, casterSeq)) {
            AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.msg.monarch_of_the_sinful_ability.that_sinner_is_beyond_your_reach", "That sinner is beyond your reach.").withColor(COLOR));
            return;
        }
        if (!EvilStacks.spend(caster, punishment.cost)) {
            AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.msg.monarch_of_the_sinful_ability.not_enough_evil_stacks", "Not enough evil stacks.").withColor(COLOR));
            return;
        }
        long now = level.getGameTime();
        switch (punishment) {
            case LOSS_OF_CONTROL -> target.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, LOSS_OF_CONTROL_TICKS, 0, false, true));
            case WILD_CASTING -> WILD_CASTING.put(target.getUUID(), new WildCast(now + WILD_CAST_TICKS, now + WILD_CAST_INTERVAL));
            case STRIP_ALLEGIANCE -> ALLY_DISABLED.put(target.getUUID(), now + ALLY_DISABLED_TICKS);
        }
        ServerLevel targetLevel = target.serverLevel();
        targetLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.getX(), target.getY() + 1, target.getZ(), 40, 0.5, 0.9, 0.5, 0.03);
        AbilityUtil.sendActionBar(target, Component.translatableWithFallback("lotmcraft.msg.monarch_of_the_sinful_ability.s_punishes_you_s", "%s punishes you: %s.", caster.getName().getString(), punishment.titleComponent()).withColor(COLOR));
        AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.msg.monarch_of_the_sinful_ability.s_inflicted_on_s", "%s inflicted on %s.", punishment.titleComponent(), target.getName().getString()).withColor(COLOR));
    }
    private static final Set<String> WILD_CAST_EXCLUDED = Set.of(
            "cogitation_ability",
            "spirit_vision_ability",
            "mythical_creature_form_ability",
            "angel_authority_ability",
            "angel_authority_flight");
    private static List<Ability> castableAbilities(ServerPlayer p) {
        AbilityHandler handler = LOTMCraft.abilityHandler;
        List<Ability> out = new ArrayList<>();
        for (Ability a : handler.getAllAbilitiesForEntity(p)) {
            if (handler.isDisabled(a)) continue;
            if (WILD_CAST_EXCLUDED.contains(a.getId())) continue;
            if (a instanceof ToggleAbility || a instanceof MonarchOfTheSinfulAbility) continue;
            out.add(a);
        }
        return out;
    }
    //ally overrides
    public static boolean isAllyDisabled(LivingEntity e) {
        return ALLY_DISABLED.containsKey(e.getUUID());
    }
    public static Boolean allyOverride(UUID a, UUID b) {
        if (a.equals(b)) return null;
        if (ALLY_DISABLED.containsKey(b)) return Boolean.FALSE;
        Summon sa = SUMMONED.get(a);
        if (sa != null && sa.caster().equals(b)) return Boolean.TRUE;
        Summon sb = SUMMONED.get(b);
        if (sb != null && sb.caster().equals(a)) return Boolean.TRUE;
        return null;
    }
    //ticking & cleanup
    @SubscribeEvent
    public static void onCourtServerTick(ServerTickEvent.Post event) {
        if (SUMMONED.isEmpty() && ALLY_DISABLED.isEmpty() && WILD_CASTING.isEmpty() && PENDING_SUMMONS.isEmpty()) return;
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        for (var entry : SUMMONED.entrySet()) {
            UUID id = entry.getKey();
            Summon s = entry.getValue();
            if (server.getPlayerList().getPlayer(id) == null) {
                SUMMONED.remove(id);
                continue;
            }
            ServerPlayer caster = server.getPlayerList().getPlayer(s.caster());
            if (caster == null || !caster.isAlive() || now >= s.end()) endSummon(server, id);
        }
        ALLY_DISABLED.values().removeIf(until -> now >= until);
        for (var entry : WILD_CASTING.entrySet()) {
            ServerPlayer t = server.getPlayerList().getPlayer(entry.getKey());
            WildCast w = entry.getValue();
            if (t == null || !t.isAlive() || now >= w.end) {
                WILD_CASTING.remove(entry.getKey());
                continue;
            }
            if (now < w.next) continue;
            w.next = now + WILD_CAST_INTERVAL;
            List<Ability> pool = castableAbilities(t);
            if (pool.isEmpty()) continue;
            Ability pick = pool.get(t.getRandom().nextInt(pool.size()));
            pick.useAbility(t.serverLevel(), t);
        }
        long end = server.overworld().getGameTime() + COURT_TICKS;
        for (var entry : PENDING_SUMMONS.entrySet()) {
            UUID id = entry.getKey();
            PendingSummon pending = entry.getValue();
            if (now < pending.summonAt()) continue;
            if (!PENDING_SUMMONS.remove(id, pending)) continue;
            ServerPlayer target = server.getPlayerList().getPlayer(id);
            ServerPlayer caster = server.getPlayerList().getPlayer(pending.caster());
            if (target == null || !target.isAlive() || caster == null || !caster.isAlive()) continue;
            if (!(caster.level() instanceof ServerLevel level)) continue;
            SUMMONED.put(id, new Summon(
                    caster.getUUID(),
                    pending.dimension(),
                    pending.origin(),
                    pending.yRot(),
                    pending.xRot(),
                    end
            ));
            int remainingTicks = (int) Math.max(1, end - now);
            BeyonderData.addModifierWithTimeLimit(target, "sealed", 0.6, remainingTicks);
            AbilityUtil.sealAllTargetAbilities(caster, target, COURT_SEAL_CAUSE, remainingTicks);
            double angle = SUMMONED.values().stream().filter(s -> s.caster().equals(caster.getUUID())).count() * Mth.TWO_PI / Math.max(1, SUMMONED.size());
            Vec3 spot = caster.position().add(Math.cos(angle) * COURT_RING_RADIUS, 0, Math.sin(angle) * COURT_RING_RADIUS);
            if (!level.noCollision(target.getDimensions(target.getPose()).makeBoundingBox(spot))) {
                spot = caster.position();
            }
            float yaw = (float) (Mth.atan2(caster.getZ() - spot.z, caster.getX() - spot.x) * 180.0 / Math.PI) - 90f;
            target.teleportTo(level, spot.x, spot.y, spot.z, yaw, 0f);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, spot.x, spot.y + 1, spot.z, 30, 0.4, 0.8, 0.4, 0.02);
            AbilityUtil.sendActionBar(target, Component.translatableWithFallback("lotmcraft.msg.monarch_of_the_sinful_ability.you_have_been_brought_before_the", "You have been brought before the Monarch's court. Your abilities are sealed.").withColor(COLOR));
        }
    }
    @SubscribeEvent
    public static void onCourtDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        UUID id = p.getUUID();
        SUMMONED.remove(id);
        ALLY_DISABLED.remove(id);
        WILD_CASTING.remove(id);
    }
    @SubscribeEvent
    public static void onCourtLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.getServer() == null) return;
        MinecraftServer server = p.getServer();
        UUID id = p.getUUID();
        // leaving as a summoned guest: release the seal and send them home
        endSummon(server, id);
        // leaving while an invitation is still pending: cancel it
        PENDING_SUMMONS.remove(id);
        // leaving as the caster: dismiss their court
        endCourt(server, id);

        ALLY_DISABLED.remove(id);
        WILD_CASTING.remove(id);
    }
    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return -1;
    }
}