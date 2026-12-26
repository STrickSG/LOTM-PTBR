package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.LuckComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.EntityControllingComponent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.MarionetteUtils;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.Prophecy;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryHandler;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryLoosingControlHandler;
import de.jakob.lotm.beyonders.abilities.visionary.passives.MetaAwarenessAbility;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.triggers.TriggerBase;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.triggers.TriggerEnum;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.triggers.TriggerHelper;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Calamity;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Earthquake;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Meteor;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Tornado;
import de.jakob.lotm.dimension.RiverOfFateHandler;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.events.LuckHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class FateAbility extends SelectableAbility {
    private static final int VICTORY = 20 * 60 * 10;
    private static final int DESTRUCTION = 20 * 60 * 20;
    private static final int PENALTY = 3000;
    private static final int MAX_MINUTES = 60;
    private static final Map<UUID, Long> victory = new HashMap<>();
    private static final Map<UUID, Long> destruction = new HashMap<>();
    private static final Set<UUID> listening = new HashSet<>();
    private static final Map<UUID, List<FateCue>> pending = new HashMap<>();
    private static final Set<UUID> concealed = new HashSet<>();

    private record FateCue(TriggerBase trigger, long deadline, UUID caster) {}

    private record Written(String body, int minutes, boolean timed) {}

    public FateAbility(String id) {
        super(id, 8);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeReplicated = false;
        cannotBeStolen = true;
        canBeShared = false;
        canBeImitated = false;
        canBeUsedInArtifact = false;
        dynamicSpirituality = new LinkedList<>(List.of(40000f, 35000f, 20000f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 2));
    }

    @Override
    public float getSpiritualityCost() {
        return 1800;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.fate.prophecy",
                "ability.lotmcraft.fate.victory",
                "ability.lotmcraft.fate.destruction",
                "ability.lotmcraft.fate.conceal",
                "ability.lotmcraft.fate.river"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        if (sequence > 1) {
            return new String[]{
                    "ability.lotmcraft.fate.prophecy",
                    "ability.lotmcraft.fate.victory",
                    "ability.lotmcraft.fate.destruction"
            };
        }
        if (sequence > 0) {
            return new String[]{
                    "ability.lotmcraft.fate.prophecy",
                    "ability.lotmcraft.fate.victory",
                    "ability.lotmcraft.fate.destruction",
                    "ability.lotmcraft.fate.conceal"
            };
        }
        return getAllAbilityNames();
    }

    public static boolean commandsFate(LivingEntity entity) {
        return entity != null && BeyonderData.getSequence(entity) <= 0 && "wheel_of_fortune".equals(BeyonderData.getPathway(entity));
    }

    public static boolean commandsFate(UUID casterId, Level level) {
        if (casterId == null || !(level instanceof ServerLevel server)) return false;
        if (commandsFate(server.getServer().getPlayerList().getPlayer(casterId))) return true;
        var stored = BeyonderData.playerMap.get(casterId);
        return stored.isPresent()
                && "wheel_of_fortune".equals(stored.get().pathway())
                && stored.get().sequence() != null
                && stored.get().sequence() <= 0;
    }

    public static void scramble(List<ServerPlayer> players) {
        if (players.size() < 2) return;
        List<List<FateCue>> bags = new ArrayList<>();
        for (ServerPlayer player : players) {
            List<FateCue> held = pending.remove(player.getUUID());
            bags.add(held == null ? new ArrayList<>() : held);
        }
        Collections.shuffle(bags);
        for (int i = 0; i < players.size(); i++) {
            if (!bags.get(i).isEmpty()) pending.put(players.get(i).getUUID(), bags.get(i));
        }
        List<LinkedList<Prophecy>> woven = new ArrayList<>();
        for (ServerPlayer player : players) {
            LinkedList<Prophecy> list = new LinkedList<>();
            var data = BeyonderData.playerMap.get(player.getUUID());
            if (data.isPresent() && data.get().prophecies() != null) list.addAll(data.get().prophecies());
            woven.add(list);
            if (BeyonderData.playerMap.contains(player.getUUID())) BeyonderData.playerMap.setProphecies(player.getUUID(), new LinkedList<>());
        }
        Collections.shuffle(woven);
        for (int i = 0; i < players.size(); i++) {
            if (BeyonderData.playerMap.contains(players.get(i).getUUID())) {
                BeyonderData.playerMap.setProphecies(players.get(i).getUUID(), woven.get(i));
            }
        }
    }

    public static boolean fateHidden(LivingEntity entity) {
        return entity != null && entity.level() instanceof ServerLevel && concealed.contains(entity.getUUID());
    }

    public static int extraCap(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return 0;
        return level.getGameTime() < victory.getOrDefault(entity.getUUID(), 0L) ? 1000 : 0;
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel server)) return;
        if (selectedAbility == 4) {
            if (BeyonderData.getSequence(entity) > 0) {
                if (entity instanceof Player player) AbilityUtil.refund(player, this);
                return;
            }
            if (!RiverOfFateHandler.toggle(server, entity) && entity instanceof Player player) AbilityUtil.refund(player, this);
            return;
        }
        if (selectedAbility == 3) {
            if (concealed.remove(entity.getUUID())) {
                MobEffectInstance effect = entity.getEffect(ModEffects.CONCEALMENT);
                if (effect != null && effect.getAmplifier() >= 99) entity.removeEffect(ModEffects.CONCEALMENT);
                if (entity instanceof Player player) AbilityUtil.refund(player, this);
                AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.fate.revealed").withColor(0xFFc0f6fc));
                return;
            }
            concealed.add(entity.getUUID());
            entity.addEffect(new MobEffectInstance(ModEffects.CONCEALMENT, MobEffectInstance.INFINITE_DURATION, 99, false, true, true));
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.fate.concealed").withColor(0xFFc0f6fc));
            return;
        }
        if (selectedAbility == 0) {
            if (!(entity instanceof ServerPlayer player)) return;
            if (listening.remove(player.getUUID())) {
                AbilityUtil.refund(player, this);
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate.closed").withColor(0xFFc0f6fc));
                return;
            }
            listening.add(player.getUUID());
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate.listening").withColor(0xFFc0f6fc));
            return;
        }
        LivingEntity target = selectedAbility == 1 && !entity.isShiftKeyDown()
                ? entity
                : AbilityUtil.getTargetEntity(entity, 24, 2, true);
        if (target == null) {
            if (entity instanceof Player player) AbilityUtil.refund(player, this);
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.fate.needs_target").withColor(0xFFc0f6fc));
            return;
        }
        switch (selectedAbility) {
            case 1 -> bless(server, entity, target);
            case 2 -> ruin(server, entity, target);
            default -> {}
        }
    }

    private void bless(ServerLevel level, LivingEntity caster, LivingEntity target) {
        victory.put(target.getUUID(), level.getGameTime() + VICTORY);
        int cap = LuckHandler.capForSequence(BeyonderData.getSequence(target)) + 1000;
        int luck = target.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
        AbilityUtil.setTargetLuck(caster, target, Math.min(LuckComponent.HARD_MAX, Math.max(luck, cap)));
        AbilityUtil.sendActionBar(target, Component.translatable("ability.lotmcraft.fate.victorious").withColor(0xFFc0f6fc));
    }

    private void ruin(ServerLevel level, LivingEntity caster, LivingEntity target) {
        destruction.put(target.getUUID(), level.getGameTime() + DESTRUCTION);
        AbilityUtil.addTargetLuckWithMin(caster, target, -PENALTY, LuckComponent.HARD_MIN);
        AbilityUtil.sendActionBar(target, Component.translatable("ability.lotmcraft.fate.ruined").withColor(0xFFc0f6fc));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        if (!listening.contains(player.getUUID())) return;
        event.setCanceled(true);

        if (!(LOTMCraft.abilityHandler.getById("fate_ability") instanceof FateAbility ability) || !ability.hasAbility(player, false)) {
            listening.remove(player.getUUID());
            return;
        }

        int sequence = AbilityUtil.getSeqWithArt(player, ability);
        if (VisionaryHandler.shouldBeAffectedWithMindWorldSeal(sequence, BeyonderData.getPathway(player))) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.mind_world_authority_ability.is_sealed").withColor(0xFFff124d));
            return;
        }

        Written written = readCue(event.getRawText());
        if (written.body == null || (written.timed && (written.minutes < 1 || written.minutes > MAX_MINUTES))) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate.bad_time").withColor(0xFFc0f6fc));
            return;
        }

        TriggerBase trigger = readTrigger(written.body, player);
        if (trigger == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate.unreadable").withColor(0xFFc0f6fc));
            return;
        }

        boolean instant = trigger.getType() == TriggerEnum.INSTANT;
        if (!instant && !written.timed) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate.bad_time").withColor(0xFFc0f6fc));
            return;
        }

        LivingEntity named = namedTarget(player, trigger.getTarget());
        if (named == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate.no_target").withColor(0xFFc0f6fc));
            return;
        }
        LivingEntity body = prophecyBody(player, named);
        if (body != named) {
            AbilityUtil.sendActionBar(player, Component.translatable(body instanceof ServerPlayer ? "ability.lotmcraft.fate.main_body" : "ability.lotmcraft.fate.fooled").withColor(0xFFc0f6fc));
        }

        if (body instanceof ServerPlayer target) {
            var data = BeyonderData.playerMap.get(target.getUUID());
            if (!commandsFate(player) && data.isPresent() && sequence > data.get().sequence() && "visionary".equals(data.get().pathway())) {
                if (data.get().sequence() <= 1) MetaAwarenessAbility.onDivined(player, target);
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate.unreadable").withColor(0xFFc0f6fc));
                return;
            }

            if (!reaches(player, target, sequence)) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate.too_far").withColor(0xFFc0f6fc));
                return;
            }

            MetaAwarenessAbility.sendWithMessage(player, target, de.jakob.lotm.util.LotmText.k("lotmcraft.text.tried_to_use_cue", "Tried to use cue"));

            if (!commandsFate(player) && AbilityUtil.isTargetSignificantlyStronger(sequence, BeyonderData.getSequence(target))) {
                player.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, 20 * 25, VisionaryLoosingControlHandler.getBasePerSeq(BeyonderData.getSequence(target)), false, false, false));
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate.unreadable").withColor(0xFFc0f6fc));
                return;
            }
        }

        List<FateCue> list = pending.getOrDefault(body.getUUID(), List.of());
        if (!instant && crowded(list, player.getUUID(), trigger, sequence)) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate.crowded").withColor(0xFFc0f6fc));
            return;
        }

        if (!(body.level() instanceof ServerLevel bodyLevel)) return;
        int result = trigger.checkTrigger(bodyLevel, body, player.getUUID());
        if (result == -1 || (instant && result != 1)) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate.unreadable").withColor(0xFFc0f6fc));
            return;
        }

        listening.remove(player.getUUID());
        if (result == 1) {
            AbilityUtil.sendActionBar(body, Component.translatable("ability.lotmcraft.fate.fulfilled").withColor(0xFFc0f6fc));
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate.fulfilled").withColor(0xFFc0f6fc));
            return;
        }

        if (body instanceof ServerPlayer target) {
            AbilityUtil.sendActionBar(target, Component.translatable("ability.lotmcraft.fate.bound"
, triggerPhrase(written.body), written.minutes).withColor(0xFFc0f6fc));
        }
        pending.computeIfAbsent(body.getUUID(), id -> new ArrayList<>())
                .add(new FateCue(trigger, player.serverLevel().getGameTime() + (long) written.minutes * 20L * 60, player.getUUID()));
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.fate.set").withColor(0xFFc0f6fc));
    }

    private static boolean crowded(List<FateCue> list, UUID caster, TriggerBase trigger, int sequence) {
        long mine = list.stream().filter(cue -> caster.equals(cue.caster())).count();
        if (mine + 1 > TriggerHelper.getAmountPerSeq(sequence)) return true;
        long same = list.stream().filter(cue -> caster.equals(cue.caster())
                && cue.trigger().getType() == trigger.getType()
                && cue.trigger().getActionType() == trigger.getActionType()).count();
        return same + 1 > TriggerHelper.getCountPerSeq(sequence);
    }

    private static Written readCue(String raw) {
        String[] parts = raw.trim().split("\\s+");
        if (parts.length >= 2 && "within".equalsIgnoreCase(parts[parts.length - 2])) {
            try {
                int minutes = Integer.parseInt(parts[parts.length - 1]);
                String body = String.join(" ", Arrays.copyOf(parts, parts.length - 2));
                return new Written(body, minutes, true);
            } catch (NumberFormatException ignored) {
                return new Written(null, -1, true);
            }
        }
        return new Written(raw.trim(), 0, false);
    }

    private static TriggerBase readTrigger(String body, ServerPlayer player) {
        try {
            return TriggerHelper.deduceWithContext(body, 0, player);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static String triggerPhrase(String body) {
        String[] parts = body.trim().split("\\s+");
        int then = -1;
        for (int i = 0; i < parts.length; i++) {
            if ("then".equalsIgnoreCase(parts[i]) || "and".equalsIgnoreCase(parts[i])) {
                then = i;
                break;
            }
        }
        if (then <= 2) return body.trim();
        return String.join(" ", Arrays.copyOfRange(parts, 2, then));
    }

    private static boolean reaches(ServerPlayer player, ServerPlayer target, int sequence) {
        if (sequence <= 0) return true;
        if (player.serverLevel() != target.serverLevel()) return false;
        double border = player.serverLevel().getWorldBorder().getSize();
        double range = sequence == 1 ? border / 2 : border / 4;
        return player.distanceToSqr(target) <= range * range;
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || !(entity.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        if (pending.containsKey(entity.getUUID())) settle(entity, level, now);
        Long ruined = destruction.get(entity.getUUID());
        if (ruined != null && now >= ruined) destruction.remove(entity.getUUID());
        if (ruined != null && now < ruined && entity.tickCount % 600 == 0) strike(level, entity);
        Long blessed = victory.get(entity.getUUID());
        if (blessed != null && now >= blessed) victory.remove(entity.getUUID());
    }

    private static void settle(LivingEntity entity, ServerLevel level, long now) {
        List<FateCue> list = pending.get(entity.getUUID());
        if (list == null || list.isEmpty()) return;
        List<FateCue> done = new ArrayList<>();
        for (FateCue cue : list) {
            int result = cue.trigger().checkTrigger(level, entity, cue.caster());
            if (result == 1) {
                AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.fate.fulfilled").withColor(0xFFc0f6fc));
                done.add(cue);
                continue;
            }
            if (result == -1 || now >= cue.deadline()) {
                if (result != -1) punish(entity, cue.caster());
                done.add(cue);
            }
        }
        list.removeAll(done);
        if (list.isEmpty()) pending.remove(entity.getUUID());
    }

    private static LivingEntity namedTarget(ServerPlayer player, UUID id) {
        ServerPlayer online = player.server.getPlayerList().getPlayer(id);
        if (online != null) return online;
        for (ServerLevel world : player.server.getAllLevels()) {
            if (world.getEntity(id) instanceof LivingEntity living) return living;
        }
        return null;
    }

    private static LivingEntity prophecyBody(LivingEntity caster, LivingEntity named) {
        if (!commandsFate(caster)) return named;
        ServerPlayer fool = foolOf(named);
        if (fool == null || !"fool".equals(BeyonderData.getPathway(fool))) return named;
        LivingEntity puppet = puppetOf(named, fool);
        if (BeyonderData.getSequence(fool) <= 0) return puppet != null ? puppet : named;
        return fool;
    }

    private static ServerPlayer foolOf(LivingEntity named) {
        if (MarionetteUtils.isMarionette(named)) {
            String id = named.getData(ModAttachments.MARIONETTE_COMPONENT).getControllerUUID();
            try {
                if (named.getServer() == null) return null;
                return named.getServer().getPlayerList().getPlayer(UUID.fromString(id));
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        if (named instanceof ServerPlayer player) return player;
        return null;
    }

    private static LivingEntity puppetOf(LivingEntity named, ServerPlayer fool) {
        if (MarionetteUtils.isMarionette(named)) return named;
        if (fool != null && ControllingUtils.isControlling(fool)) {
            EntityControllingComponent control = fool.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
            return control.getControlledEntity();
        }
        return null;
    }

    private static void punish(LivingEntity target, UUID casterId) {
        if (!(target.level() instanceof ServerLevel level)) return;
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        LivingEntity source = caster != null ? caster : target;
        AbilityUtil.addTargetLuckWithMin(source, target, -PENALTY, LuckComponent.HARD_MIN);
        AbilityUtil.sendActionBar(target, Component.translatable("ability.lotmcraft.fate.lapsed").withColor(0xFFc0f6fc));
        if (caster != null && caster != target) {
            AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.fate.lapsed_caster", target.getName()).withColor(0xFFc0f6fc));
        }
    }

    private static void strike(ServerLevel level, LivingEntity target) {
        Calamity calamity = switch (level.getRandom().nextInt(3)) {
            case 0 -> new Tornado();
            case 1 -> new Earthquake();
            default -> new Meteor();
        };
        boolean grief = target instanceof Player player && BeyonderData.isGriefingEnabled(player);
        calamity.spawnCalamity(level, target.position(), 8f, grief, null);
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
        AbilityUtil.addTargetLuckWithMin(target, target, -200, LuckComponent.HARD_MIN);
    }

    @SubscribeEvent
    public static void onHit(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        Entity attacker = event.getSource().getEntity();
        misfortune(victim, attacker);
        if (attacker instanceof LivingEntity living) misfortune(living, victim);
    }

    private static void misfortune(LivingEntity marked, Entity other) {
        if (!(marked.level() instanceof ServerLevel level)) return;
        if (level.getGameTime() >= victory.getOrDefault(marked.getUUID(), 0L)) return;
        if (!(other instanceof LivingEntity living) || living == marked) return;
        AbilityUtil.addTargetLuckWithMin(marked, living, -250, LuckComponent.HARD_MIN);
    }
}
