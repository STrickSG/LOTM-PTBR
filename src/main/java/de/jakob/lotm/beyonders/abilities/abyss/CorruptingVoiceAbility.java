package de.jakob.lotm.beyonders.abilities.abyss;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.abyss.AbyssSeeds.MaliceSeedAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.WordImmunityAbility;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.corruption.source.AbilityCorruptionSource;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.playerMap.HonorificName;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class CorruptingVoiceAbility extends SelectableAbility {

    //tuning
    private static final int VOICE_AOE_RANGE = 50;
    private static final float BASE_DAMAGE_HEARTS = 2f;
    private static final float DAMAGE_PER_CHAR_HEARTS = 0.5f;
    private static final int MAX_CHAR_COUNT = 30;
    private static final float CORRUPTION_AMOUNT = 50f;

    private static final int ARM_TIMEOUT_TICKS = 20 * 120;

    private static final int LINK_DIVINATIONS_NEEDED = 5;
    private static final int LINK_NOTIFY_AT = 3;
    private static final int ANTI_DIVINATION_TICKS = 20 * 60 * 10; // 10 minutes
    private static final double NAME_LINK_RANGE = 1000.0;

    private static final double MIN_ECHO_POWER = 0.05;

    private static final int KEYWORD_SEQ = 2;
    private static final int REQUIRED_SEQ = 3;

    private static final Random RANDOM = new Random();
    private static final DustParticleOptions DARK_DUST = new DustParticleOptions(new Vector3f(0.15f, 0.0f, 0.25f), 1.8f);

    //state
    private static final class Link {
        int divinations;
        boolean connected;
    }
    private static final Map<UUID, Map<UUID, Link>> LINKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ARMED = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> ARMED_ECHO = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ANTI_DIVINATION_UNTIL = new ConcurrentHashMap<>();

    public CorruptingVoiceAbility(String id) {
        super(id, 60f);
        canBeUsedByNPC = false;
        cannotBeStolen = false;
        canBeCopied = false;
        canBeImitated = false;
        canBeShared = true;
        canBeReplicated = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("abyss", 3));
    }

    @Override
    public float getSpiritualityCost() {
        return 1000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.corrupting_voice.corrupting_voice",
                "ability.lotmcraft.corrupting_voice.echo_of_corruption"
        };
    }
    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        switch (abilityIndex) {
            case 0 -> armVoice(player);
            case 1 -> armEcho(player);
        }
    }

    //Corrupting Voice
    private static void armVoice(ServerPlayer player) {
        UUID id = player.getUUID();
        if (ARMED_ECHO.containsKey(id)) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.corrupting_voice_ability.you_already_have_an_echo_transmission", "You already have an Echo transmission prepared.").withColor(0x9932cc));
            return;
        }
        if (ARMED.containsKey(id)) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.corrupting_voice_ability.your_next_message_already_carries_the", "Your next message already carries the Corrupting Voice.").withColor(0x9932cc));
            return;
        }
        ARMED.put(id, player.serverLevel().getGameTime());
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.corrupting_voice_ability.your_next_message_carries_the_corrupting", "Your next message carries the Corrupting Voice.").withColor(0x3d005c));
        ParticleUtil.spawnParticles(player.serverLevel(), ParticleTypes.SMOKE, player.getEyePosition(), 20, 0.4, 0.4, 0.4, 0.05);
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        if (!(player.level() instanceof ServerLevel level)) return;
        String message = event.getRawText();
        checkNameConnection(player, message.toLowerCase(Locale.ROOT));
        UUID echoTargetId = ARMED_ECHO.remove(player.getUUID());
        if (echoTargetId != null) {
            event.setCanceled(true);
            ServerPlayer target = Objects.requireNonNull(player.getServer()).getPlayerList().getPlayer(echoTargetId);
            if (target == null || !target.isAlive() || !hasAbility(player)) {
                AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.corrupting_voice_ability.echo_transmission_failed", "Echo transmission failed.").withColor(0x9932cc));
                return;
            }
            AbilityUtil.sendChat(target, Component.literal("<" + player.getGameProfile().getName() + "> " + message));
            echoVoice(player, target, message);
            return;
        }
        // Normal Corrupting Voice.
        Long armedAt = ARMED.remove(player.getUUID());
        if (armedAt == null) return;
        if (level.getGameTime() - armedAt > ARM_TIMEOUT_TICKS) return;
        if (!hasAbility(player)) return;
        event.setCanceled(true);
        fireVoice(player, level, message);
    }

    private static void fireVoice(ServerPlayer player, ServerLevel level, String message) {
        LivingEntity speakAsHost = MaliceSeedAbility.getSpeakAsHost(player.getUUID());
        LivingEntity speaker = (speakAsHost != null && speakAsHost.isAlive()) ? speakAsHost : player;
        int charCount = Math.min(message.length(), MAX_CHAR_COUNT);
        float damage = (BASE_DAMAGE_HEARTS + charCount * DAMAGE_PER_CHAR_HEARTS) * 2f;
        Map<String, Integer> keywords = BeyonderData.getSequence(player) <= KEYWORD_SEQ ? detectCorruptionKeywords(message) : Map.of();
        Set<UUID> hit = new HashSet<>();
        int total = 0;
        Vec3 origin = speaker.position();
        for (LivingEntity target : AbilityUtil.getNearbyEntities(speaker, level, origin, VOICE_AOE_RANGE, false)) {
            if (target == speaker || !target.isAlive() || !AbilityUtil.mayDamage(speaker, target)) continue;
            if (MaliceSeedAbility.isSpeakAsHost(player.getUUID(), target.getUUID())) continue;
            hit.add(target.getUUID());
            if (strike(speaker, target, damage, 1.0, keywords)) total++;
        }
        total += echoHits(player, speaker, damage, keywords, hit);
        AbilityUtil.sendChat(player, Component.translatableWithFallback("lotmcraft.msg.corrupting_voice_ability.corrupting_voice_s_chars_s_struck", "Corrupting Voice: %s chars, %s struck", String.valueOf(charCount), String.valueOf(total)).withColor(0x6600cc));
    }

    private static int echoHits(ServerPlayer player, LivingEntity speaker, float damage, Map<String, Integer> keywords, Set<UUID> alreadyHit) {
        Map<UUID, Link> links = LINKS.get(player.getUUID());
        MinecraftServer server = player.getServer();
        if (links == null || server == null) return 0;

        int count = 0;
        for (Map.Entry<UUID, Link> e : links.entrySet()) {
            if (!e.getValue().connected || alreadyHit.contains(e.getKey())) continue;
            ServerPlayer target = server.getPlayerList().getPlayer(e.getKey());
            if (target == null || !target.isAlive()) continue;
            if (strike(speaker, target, damage, echoPower(speaker, target), keywords)) count++;
        }
        return count;
    }
    public static void echoVoice(ServerPlayer caster, LivingEntity target, String message) {
        int charCount = Math.min(message.length(), MAX_CHAR_COUNT);
        float damage = (BASE_DAMAGE_HEARTS + charCount * DAMAGE_PER_CHAR_HEARTS) * 2f;
        Map<String, Integer> keywords = BeyonderData.getSequence(caster) <= KEYWORD_SEQ ? detectCorruptionKeywords(message) : Map.of();
        strike(caster, target, damage, echoPower(caster, target), keywords);
    }
    private static boolean strike(LivingEntity caster, LivingEntity target, float damage, double power, Map<String, Integer> keywords) {
        if (WordImmunityAbility.immuneToVoice(caster, target)) return false;

        if (target.level() instanceof ServerLevel targetLevel) {
            target.hurt(ModDamageTypes.source(targetLevel, ModDamageTypes.FILTH, caster), (float) (damage * power));
            ParticleUtil.spawnParticles(targetLevel, DARK_DUST, target.getEyePosition(), 15, 0.4, 0.4, 0.4, 0.08);
            ParticleUtil.spawnParticles(targetLevel, ParticleTypes.SMOKE, target.getEyePosition(), 10, 0.3, 0.3, 0.3, 0.05);
        }
        applyRandomNegativeEffects(target, power);
        applyCorruption(caster, target, (float) (CORRUPTION_AMOUNT * power), keywords);
        return true;
    }
    //corruption
    private static void applyCorruption(LivingEntity caster, LivingEntity target, float amount, Map<String, Integer> keywords) {
        int total = 0;
        for (int count : keywords.values()) total += count;
        if (total <= 0) {
            AbilityCorruptionSource.currentPathway(caster, target, amount);
            return;
        }
        for (Map.Entry<String, Integer> e : keywords.entrySet()) {
            float share = amount * e.getValue() / total;
            AbilityCorruptionSource.specificPathway(caster, target, share, e.getKey());
        }
    }
    private static Map<String, Integer> detectCorruptionKeywords(String message) {
        String lower = message.toLowerCase(Locale.ROOT);
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String pathway : BeyonderData.pathways) {
            int count = 0;
            for (String word : HonorificName.getMustHaveWords(pathway)) {
                Matcher m = Pattern.compile("(?<![a-z])" + Pattern.quote(word.toLowerCase(Locale.ROOT)) + "(?![a-z])").matcher(lower);
                if (m.find()) count++;
            }
            if (count > 0) counts.put(pathway, count);
        }
        return counts;
    }
    private static void applyRandomNegativeEffects(LivingEntity entity, double power) {
        for (int i = 0; i < 3; i++) {
            int effectChoice = RANDOM.nextInt(9);
            int amplifier = RANDOM.nextInt(5);
            int duration = (int) (20 * (10 + RANDOM.nextInt(21)) * power);
            if (duration < 20) continue;
            switch (effectChoice) {
                case 0 -> entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, amplifier, false, false));
                case 1 -> entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration, amplifier, false, false));
                case 2 -> entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, duration, 0, false, false));
                case 3 -> entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, duration, 0, false, false));
                case 4 -> entity.addEffect(new MobEffectInstance(MobEffects.HUNGER, duration, amplifier, false, false));
                case 5 -> entity.addEffect(new MobEffectInstance(MobEffects.WITHER, duration, amplifier, false, false));
                case 6 -> entity.addEffect(new MobEffectInstance(MobEffects.POISON, duration, amplifier, false, false));
                case 7 -> entity.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, duration, amplifier, false, false));
                case 8 -> entity.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, duration, amplifier, false, false));
            }
        }
    }
    //reach and echo weakening
    public static double detectionRange(LivingEntity caster, LivingEntity target) {
        if (caster.level() == target.level() && BeyonderData.getSequence(caster) <= 0) {
            return Double.POSITIVE_INFINITY;
        }
        //(Danger Premonition is on the abyss branch): once both branches are merged, replace with return DangerPremonitionAbility.getDetectionRange(caster, target);
        return fallbackRange(caster, target);
    }
    private static double fallbackRange(LivingEntity caster, LivingEntity target) {
        int diff = BeyonderData.getSequence(caster) - BeyonderData.getSequence(target);
        return Math.clamp(60.0 * Math.pow(1.5, diff), 10.0, 1200.0);
    }
    private static double echoPower(LivingEntity caster, LivingEntity target) {
        if (caster.level() != target.level()) return MIN_ECHO_POWER;
        double range = detectionRange(caster, target);
        if (Double.isInfinite(range)) return 1.0;

        double distance = caster.distanceTo(target);
        if (distance <= range) return 1.0;

        double percentBeyond = (distance - range) / range * 100.0;
        return Math.clamp(1.0 - percentBeyond / 100.0, MIN_ECHO_POWER, 1.0);
    }
    //Echo of Corruption
    private static boolean hasAbility(LivingEntity entity) {
        return "abyss".equals(BeyonderData.getPathway(entity)) && BeyonderData.getSequence(entity) <= REQUIRED_SEQ;
    }
    private static Link linkOf(UUID caster, UUID target) {
        return LINKS.computeIfAbsent(caster, k -> new ConcurrentHashMap<>()).computeIfAbsent(target, k -> new Link());
    }
    public static void onDivination(LivingEntity diviner, LivingEntity divined) {
        if (!(diviner instanceof ServerPlayer caster) || !(divined instanceof ServerPlayer target) || caster == target) return;
        if (!hasAbility(caster)) return;
        Long until = ANTI_DIVINATION_UNTIL.get(target.getUUID());
        if (until != null) {
            if (target.serverLevel().getGameTime() < until) {
                AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.msg.corrupting_voice_ability.the_divination_slips_away", "The divination slips away.").withColor(0x9932cc));
                return;
            }
            ANTI_DIVINATION_UNTIL.remove(target.getUUID());
        }
        Link link = linkOf(caster.getUUID(), target.getUUID());
        if (link.connected) return;
        link.divinations++;
        if (link.divinations == LINK_NOTIFY_AT) {
            AbilityUtil.sendActionBar(target, Component.translatableWithFallback("lotmcraft.msg.corrupting_voice_ability.abyss_gazes_at_you", "Abyss gazes at you").withColor(0xA3070C));
        }
        if (link.divinations >= LINK_DIVINATIONS_NEEDED) {
            connect(caster, target, link);
        } else {
            AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.msg.corrupting_voice_ability.echo_of_corruption_s_s", "Echo of Corruption: %s/%s", String.valueOf(link.divinations), String.valueOf(LINK_DIVINATIONS_NEEDED)).withColor(0x9932cc));
            saveFor(caster);
        }
    }
    public static void onAntiDivination(ServerPlayer player) {
        ANTI_DIVINATION_UNTIL.put(player.getUUID(), player.serverLevel().getGameTime() + ANTI_DIVINATION_TICKS);
        for (Map<UUID, Link> casterLinks : LINKS.values()) {
            Link link = casterLinks.get(player.getUUID());
            if (link != null && !link.connected) link.divinations = 0;
        }
    }
    private static void checkNameConnection(ServerPlayer speaker, String lowerMessage) {
        MinecraftServer server = speaker.getServer();
        if (server == null) return;
        for (ServerPlayer caster : server.getPlayerList().getPlayers()) {
            if (caster == speaker || !hasAbility(caster)) continue;
            if (!lowerMessage.contains(caster.getGameProfile().getName().toLowerCase(Locale.ROOT))) continue;
            if (caster.level() != speaker.level() || caster.distanceTo(speaker) > NAME_LINK_RANGE) continue;

            Link link = linkOf(caster.getUUID(), speaker.getUUID());
            if (!link.connected) connect(caster, speaker, link);
        }
    }

    private static void connect(ServerPlayer caster, ServerPlayer target, Link link) {
        link.connected = true;
        link.divinations = Math.max(link.divinations, LINK_DIVINATIONS_NEEDED);
        AbilityUtil.sendActionBar(caster, Component.translatableWithFallback("lotmcraft.msg.corrupting_voice_ability.echo_of_corruption_connected_to_s", "Echo of Corruption: connected to %s", String.valueOf(target.getGameProfile().getName())).withColor(0x6600cc));
        saveFor(caster);
    }

    private static void armEcho(ServerPlayer player) {
        if (!hasAbility(player)) return;
        Map<UUID, Link> links = LINKS.get(player.getUUID());
        if (ARMED.containsKey(player.getUUID())) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.corrupting_voice_ability.your_corrupting_voice_is_already_prepared", "Your Corrupting Voice is already prepared.").withColor(0x9932cc));
            return;
        }
        if (links == null || links.isEmpty()) {
            AbilityUtil.sendActionBar(player,
                    Component.translatableWithFallback("lotmcraft.msg.corrupting_voice_ability.you_have_no_echo_connections", "You have no Echo connections.").withColor(0x9932cc));
            return;
        }
        // Find the first available connected target.
        for (Map.Entry<UUID, Link> entry : links.entrySet()) {
            if (!entry.getValue().connected) continue;
            ServerPlayer target = Objects.requireNonNull(player.getServer()).getPlayerList().getPlayer(entry.getKey());
            if (target == null || !target.isAlive()) continue;
            ARMED_ECHO.put(player.getUUID(), target.getUUID());
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.corrupting_voice_ability.your_next_message_will_echo_to", "Your next message will echo to %s", String.valueOf(target.getGameProfile().getName())).withColor(0x9932cc));
            return;
        }
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.corrupting_voice_ability.none_of_your_echo_connections_are", "None of your Echo connections are online.").withColor(0x9932cc));
    }
    //persistence
    private static final String NBT_ROOT = "lotm_voice_of_corruption";
    private static void saveFor(ServerPlayer player) {
        CompoundTag root = new CompoundTag();
        ListTag list = new ListTag();
        Map<UUID, Link> links = LINKS.get(player.getUUID());
        if (links != null) {
            for (Map.Entry<UUID, Link> e : links.entrySet()) {
                CompoundTag t = new CompoundTag();
                t.putUUID("target", e.getKey());
                t.putInt("divinations", e.getValue().divinations);
                t.putBoolean("connected", e.getValue().connected);
                list.add(t);
            }
        }
        root.put("links", list);
        player.getPersistentData().put(NBT_ROOT, root);
    }
    private static void loadFor(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(NBT_ROOT)) return;
        ListTag list = data.getCompound(NBT_ROOT).getList("links", Tag.TAG_COMPOUND);
        Map<UUID, Link> links = new ConcurrentHashMap<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            Link link = new Link();
            link.divinations = t.getInt("divinations");
            link.connected = t.getBoolean("connected");
            links.put(t.getUUID("target"), link);
        }
        LINKS.put(player.getUUID(), links);
    }
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) loadFor(player);
    }
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            saveFor(player);
            LINKS.remove(player.getUUID());
        }
        ARMED_ECHO.remove(event.getEntity().getUUID());
        ARMED.remove(event.getEntity().getUUID());
    }
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) saveFor(player);
    }
}