package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CopiedAbilityComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.error.handler.TheftHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.custom.ability_entities.door_pathway.ExileDoorsEntity;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.StrongLightningEntity;
import de.jakob.lotm.events.LuckHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenMisfortuneGiftPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.CopiedAbilityHelper;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import static de.jakob.lotm.events.LuckHandler.capForSequence;

public class MisfortuneGiftingAbility extends SelectableAbility {
    private static final String CONFIG = "lotm_misfortune_gift";
    public static final String[] EVENTS = {
            "deceit_ability",
            "strong_lightning",
            "disorder",
            "prohibition_ability",
            "exile_ability",
            "cleave_of_purification_ability",
            "frenzy_ability",
            "ability_theft_ability"
    };
    public static final String[] LUCK_EVENTS = {
            "trip", "debuff", "misfire", "seal", "seal_all", "calamity", "stray",
            "lightning", "pit", "sink", "hunter", "death", "gaze", "aggro"
    };
    public static final int[] LUCK_BASE = {
            -75, -150, -150, -500, -1000, -500, -75,
            -250, -250, -250, -500, -1000, -4000, -75
    };
    public static final int[] GIFT_BASE = {-1000, -500, -2000, -500, -2000, -250, -1000, -1000, -75};
    public static final int FLOOR = -75;
    private static final int TOGETHER_EXTRA = -500;
    private static final Map<String, String> NAMES = Map.of(
            "deceit_ability", "ability.lotmcraft.misfortune_gifting.deceit",
            "strong_lightning", "ability.lotmcraft.misfortune_gifting.lightning",
            "disorder", "ability.lotmcraft.misfortune_gifting.disorder",
            "prohibition_ability", "ability.lotmcraft.misfortune_gifting.prohibition",
            "exile_ability", "ability.lotmcraft.misfortune_gifting.exile",
            "cleave_of_purification_ability", "ability.lotmcraft.misfortune_gifting.purification",
            "frenzy_ability", "ability.lotmcraft.misfortune_gifting.frenzy",
            "ability_theft_ability", "ability.lotmcraft.misfortune_gifting.theft",
            "unluck", "ability.lotmcraft.misfortune_gifting.unluck"
    );
    private static final Map<UUID, Pending> queued = new HashMap<>();
    private static final DustParticleOptions dust = new DustParticleOptions(new Vector3f(201 / 255f, 150 / 255f, 79 / 255f), 1.5f);
    private static final Random CAST_RANDOM = new Random();

    public MisfortuneGiftingAbility(String id) {
        super(id, 5);
        optimalDistance = 8.0f;
        hasDynamicSpirituality = true;
        canBeShared = false;
        cannotBeStolen = true;
        canBeReplicated = false;
        canBeCopied = false;
        dynamicSpirituality = new LinkedList<>(List.of(25000f, 20000f, 18000f, 12500f, 10000f, 5000f));
    }

    public static void release(LivingEntity target, ServerLevel level, int luck) {
        Pending pending = queued.get(target.getUUID());
        if (pending == null || pending.cues.isEmpty()) return;
        if (pending.together) {
            int need = Integer.MAX_VALUE;
            for (Cue cue : pending.cues) need = Math.min(need, cue.line);
            if (luck > need) return;
            List<Cue> cues = new ArrayList<>(pending.cues);
            queued.remove(target.getUUID());
            for (Cue cue : cues) castNow(level, target, cue.id, pending.owner);
            return;
        }
        List<Cue> due = new ArrayList<>();
        pending.cues.removeIf(cue -> {
            if (luck > cue.line) return false;
            due.add(cue);
            return true;
        });
        if (pending.cues.isEmpty()) queued.remove(target.getUUID());
        for (Cue cue : due) castNow(level, target, cue.id, pending.owner);
    }

    public static int shiftForSequence(int sequence) {
        int steps = Math.max(0, Math.min(4, 4 - sequence));
        return 250 << steps;
    }

    public static int earliest(int base, int sequence) {
        return Math.min(FLOOR, base + shiftForSequence(sequence));
    }

    public static int clampLine(int base, int sequence, int chosen) {
        int earliest = earliest(base, sequence);
        if (chosen > earliest) return earliest;
        return chosen;
    }

    public static int nextChoice(int base, int sequence, int current) {
        int earliest = earliest(base, sequence);
        int clamped = clampLine(base, sequence, current);
        if (clamped >= earliest) return base;
        int next = clamped + 250;
        return next > earliest ? earliest : next;
    }

    public static int togetherCeiling(int bits, int[] lines) {
        int deepest = 0;
        for (int i = 0; i < lines.length; i++) {
            if ((bits & (1 << i)) != 0) deepest = Math.min(deepest, lines[i]);
        }
        return deepest == 0 ? FLOOR : deepest + TOGETHER_EXTRA;
    }

    public static int nextShared(int current, int highest) {
        int lowest = Math.min(-4000, highest);
        int clamped = Math.max(lowest, Math.min(highest, current));
        if (clamped >= highest) return lowest;
        int next = clamped + 250;
        return next > highest ? highest : next;
    }

    public static int baseOf(String eventId) {
        if (eventId != null && eventId.startsWith("luck:")) {
            String name = eventId.substring(5);
            for (int i = 0; i < LUCK_EVENTS.length; i++) if (LUCK_EVENTS[i].equals(name)) return LUCK_BASE[i];
        }
        if ("unluck".equals(eventId)) return GIFT_BASE[EVENTS.length];
        for (int i = 0; i < EVENTS.length; i++) if (EVENTS[i].equals(eventId)) return GIFT_BASE[i];
        return FLOOR;
    }

    public static int[] joinLines(int[] gifts, int[] luck) {
        int[] joined = new int[GIFT_BASE.length + LUCK_BASE.length];
        for (int i = 0; i < GIFT_BASE.length; i++) joined[i] = i < gifts.length ? gifts[i] : GIFT_BASE[i];
        for (int i = 0; i < LUCK_BASE.length; i++) joined[GIFT_BASE.length + i] = i < luck.length ? luck[i] : LUCK_BASE[i];
        return joined;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 4));
    }

    @Override
    public float getSpiritualityCost() {
        return 120;
    }

    @Override
    public float getInflatedSpiritualityCost(LivingEntity entity, ServerLevel level, int seq) {
        if (seq <= 4 && getSelectedAbilityIndex(entity.getUUID()) == 0) return 0;
        return super.getInflatedSpiritualityCost(entity, level, seq);
    }

    public static String nameKey(int choice) {
        if (choice < 0) return "gui.lotmcraft.misfortune_gift.set";
        if (choice == EVENTS.length) return "ability.lotmcraft.misfortune_gifting.unluck";
        if (choice < EVENTS.length) return NAMES.get(EVENTS[choice]);
        int luck = choice - EVENTS.length - 1;
        if (luck >= 0 && luck < LUCK_EVENTS.length) return "ability.lotmcraft.misfortune_gifting.luck." + LUCK_EVENTS[luck];
        return "ability.lotmcraft.misfortune_gifting.unluck";
    }

    public static int capFor(LivingEntity entity) {
        return 2 + Math.max(0, 4 - BeyonderData.getSequence(entity));
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.misfortune_gifting.prepare",
                "ability.lotmcraft.misfortune_gifting.apply"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!(entity instanceof ServerPlayer player)) {
            gift(serverLevel, entity);
            return;
        }
        if (selectedAbility == 0) open(player, true);
        else open(player, false);
    }

    private void open(ServerPlayer player, boolean prepare) {
        int sequence = BeyonderData.getSequence(player);
        PacketHandler.sendToPlayer(player, new OpenMisfortuneGiftPacket(
                prepare, storedBits(player), storedTogether(player), capFor(player), storedShared(player), joinLines(storedGifts(player, sequence), storedLuck(player, sequence))));
    }

    public void saveConfig(ServerPlayer player, int bits, boolean togetherFlag, int line, int[] lines) {
        int sequence = BeyonderData.getSequence(player);
        int kept = 0;
        int count = 0;
        int cap = capFor(player);
        int last = EVENTS.length + LUCK_EVENTS.length;
        for (int i = 0; i <= last; i++) {
            if ((bits & (1 << i)) == 0 || count >= cap) continue;
            kept |= 1 << i;
            count++;
        }
        int[] keptGifts = new int[GIFT_BASE.length];
        int[] keptLines = new int[LUCK_EVENTS.length];
        for (int i = 0; i < keptGifts.length; i++) {
            int chosen = lines != null && i < lines.length ? lines[i] : GIFT_BASE[i];
            keptGifts[i] = clampLine(GIFT_BASE[i], sequence, chosen);
        }
        for (int i = 0; i < keptLines.length; i++) {
            int source = GIFT_BASE.length + i;
            int chosen = lines != null && source < lines.length ? lines[source] : LUCK_BASE[i];
            keptLines[i] = clampLine(LUCK_BASE[i], sequence, chosen);
        }
        int shared = Math.min(clampShared(line), togetherCeiling(kept, joinLines(keptGifts, keptLines)));
        CompoundTag tag = new CompoundTag();
        tag.putInt("bits", kept);
        tag.putBoolean("together", togetherFlag);
        tag.putBoolean("no_tsunami", true);
        tag.putInt("line", shared);
        tag.putIntArray("gift_lines", keptGifts);
        tag.putIntArray("luck_lines", keptLines);
        player.getPersistentData().put(CONFIG, tag);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.misfortune_gifting.line", shared).withColor(0xFFc0f6fc));
        AbilityUtil.sendActionBar(player, Component.translatable(togetherFlag
                ? "ability.lotmcraft.misfortune_gifting.together_on"
                : "ability.lotmcraft.misfortune_gifting.together_off").withColor(0xFFc0f6fc));
    }

    public void applyFromWheel(ServerPlayer player, int choice) {
        int max = EVENTS.length + LUCK_EVENTS.length;
        if (BeyonderData.getSequence(player) > 4 || choice < -1 || choice > max) return;
        ServerLevel level = player.serverLevel();
        if (choice == EVENTS.length) {
            gift(level, player);
            return;
        }
        if (choice < 0) {
            int bits = storedBits(player);
            if (bits == 0) {
                AbilityUtil.sendActionBar(player, Component.translatable("gui.lotmcraft.misfortune_gift.empty").withColor(0xFFc0f6fc));
                return;
            }
            LivingEntity target = AbilityUtil.getTargetEntity(player, reach(player), 2, true);
            if (target == null) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.misfortune_gifting.no_target").withColor(0xFFc0f6fc));
                return;
            }
            int shared = storedShared(player);
            int last = EVENTS.length + LUCK_EVENTS.length;
            for (int i = 0; i <= last; i++) {
                if ((bits & (1 << i)) == 0) continue;
                String id = eventId(i);
                if (!queueOn(player, target, id, trigger(player, id), shared)) break;
            }
            return;
        }
        queue(player, eventId(choice));
    }

    private static int storedBits(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(CONFIG, Tag.TAG_COMPOUND)) return 0;
        CompoundTag tag = data.getCompound(CONFIG);
        int bits = tag.getInt("bits");
        if (!tag.getBoolean("no_tsunami")) {
            bits = (bits & 0b11) | ((bits >>> 3) << 2);
            tag.putInt("bits", bits);
            tag.putBoolean("no_tsunami", true);
        }
        return bits;
    }

    private static boolean storedTogether(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(CONFIG, Tag.TAG_COMPOUND)) return false;
        return data.getCompound(CONFIG).getBoolean("together");
    }

    private int reach(LivingEntity entity) {
        int sequence = BeyonderData.getSequence(entity);
        return (int) (Math.clamp(1L << Math.max(0, 9 - sequence), 10, 200) * multiplier(entity));
    }

    private void gift(ServerLevel level, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, reach(entity), 2, true);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.misfortune_gifting.no_target").withColor(0xFFc0f6fc));
            return;
        }
        applyUnluck(level, entity, target);
    }

    private static void applyUnluck(ServerLevel level, LivingEntity source, LivingEntity target) {
        Ability ability = LOTMCraft.abilityHandler.getById("misfortune_gifting_ability");
        int sequence = ability instanceof MisfortuneGiftingAbility gift
                ? AbilityUtil.getSeqWithArt(source, gift)
                : BeyonderData.getSequence(source);
        int amplifier = giftAmount(sequence);
        int cap = capForSequence(sequence);
        double eyeHeight = target.getEyeHeight();
        ParticleUtil.spawnParticles(level, dust, target.position().add(0, eyeHeight / 2, 0), 120, .3, eyeHeight / 2, .3, 0);
        AbilityUtil.addTargetLuckWithMin(source, target, -amplifier, (int) (-cap * 1.5));
    }

    private void queue(LivingEntity entity, String eventId) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, reach(entity), 2, true);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.misfortune_gifting.no_target").withColor(0xFFc0f6fc));
            return;
        }
        queueOn(entity, target, eventId, trigger(entity, eventId), storedShared(entity));
    }

    private boolean queueOn(LivingEntity entity, LivingEntity target, String eventId, int at, int shared) {
        int cap = capFor(entity);
        Pending pending = queued.computeIfAbsent(target.getUUID(), id -> new Pending());
        if (pending.cues.size() >= cap) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.misfortune_gifting.full", cap).withColor(0xFFc0f6fc));
            return false;
        }
        pending.cues.add(new Cue(eventId, at));
        pending.owner = entity.getUUID();
        pending.shared = shared;
        pending.together = entity instanceof ServerPlayer player && storedTogether(player);
        String key = eventId.startsWith("luck:")
                ? "ability.lotmcraft.misfortune_gifting.luck." + eventId.substring(5)
                : NAMES.getOrDefault(eventId, eventId);
        AbilityUtil.sendActionBar(entity, Component.translatable(
                "ability.lotmcraft.misfortune_gifting.queued_at",
                Component.translatable(key),
                at,
                pending.cues.size(),
                cap
        ).withColor(0xFFc0f6fc));
        return true;
    }

    public static void castNow(ServerLevel level, LivingEntity target, String eventId, UUID ownerId) {
        if (eventId != null && eventId.startsWith("luck:")) {
            LuckHandler.forceMisfortune(level, target, eventId.substring(5));
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerId);
            if (owner != null) {
                AbilityUtil.sendActionBar(owner, Component.translatable(
                        "ability.lotmcraft.misfortune_gifting.struck",
                        Component.translatable("ability.lotmcraft.misfortune_gifting.luck." + eventId.substring(5))
                ).withColor(0xFFc0f6fc));
            }
            return;
        }
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerId);
        switch (eventId) {
            case "unluck" -> applyUnluck(level, owner != null ? owner : target, target);
            case "strong_lightning" -> lightning(level, target, owner);
            case "disorder" -> disorder(target, owner);
            case "exile_ability" -> exile(level, target, owner);
            case "ability_theft_ability" -> theft(level, target, owner);
            case "cleave_of_purification_ability" -> purify(level, target, owner);
            default -> castNear(level, target, eventId);
        }
        if (owner != null) {
            AbilityUtil.sendActionBar(owner, Component.translatable(
                    "ability.lotmcraft.misfortune_gifting.struck",
                    Component.translatable(NAMES.getOrDefault(eventId, eventId))
            ).withColor(0xFFc0f6fc));
        }
    }

    private static void lightning(ServerLevel level, LivingEntity target, LivingEntity owner) {
        LivingEntity source = owner != null ? owner : target;
        boolean griefing = owner != null && BeyonderData.isGriefingEnabled(owner);
        level.addFreshEntity(new StrongLightningEntity(level, source, target.position(), 50, 6, 26, griefing, 1, 200, 0xe0ac00));
    }

    private static void disorder(LivingEntity target, LivingEntity owner) {
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 1));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
        LivingEntity source = owner != null ? owner : target;
        AbilityUtil.addTargetLuckWithMin(source, target, -200, -2000);
    }

    private static void exile(ServerLevel level, LivingEntity target, LivingEntity owner) {
        int sequence = owner == null ? 4 : BeyonderData.getSequence(owner);
        ExileDoorsEntity door = new ExileDoorsEntity(ModEntities.EXILE_DOORS.get(), level, 20 * 5, owner, sequence, 1);
        door.setPos(target.getX(), target.getY(), target.getZ());
        level.addFreshEntity(door);
    }

    private static void theft(ServerLevel level, LivingEntity target, LivingEntity owner) {
        if (owner == null) {
            AbilityUtil.addTargetLuckWithMin(target, target, -150, -2000);
            return;
        }
        Ability ability = LOTMCraft.abilityHandler.getById("ability_theft_ability");
        if (ability == null) return;
        CopiedAbilityComponent copied = owner.getData(ModAttachments.COPIED_ABILITY_COMPONENT);
        int before = copied.getAbilities().size();
        TheftHandler.performAbilityTheft(level, owner, target, CAST_RANDOM, false, ability);
        while (copied.getAbilities().size() > before) {
            CopiedAbilityHelper.removeAbilityIndex(owner, copied.getAbilities().size() - 1);
        }
    }

    private static void purify(ServerLevel level, LivingEntity target, LivingEntity owner) {
        float damage = 10f;
        if (owner != null) damage += Math.max(0, 4 - BeyonderData.getSequence(owner)) * 4f;
        target.hurt(ModDamageTypes.source(level, ModDamageTypes.PURIFICATION, owner), damage);
    }

    private static void castNear(ServerLevel level, LivingEntity target, String abilityId) {
        Ability ability = LOTMCraft.abilityHandler.getById(abilityId);
        if (ability == null) return;
        String pathway = "wheel_of_fortune";
        int sequence = 5;
        for (Map.Entry<String, Integer> entry : ability.getRequirements().entrySet()) {
            pathway = entry.getKey();
            sequence = entry.getValue();
            break;
        }
        double angle = level.getRandom().nextDouble() * Math.PI * 2;
        double distance = 4 + level.getRandom().nextDouble() * 2;
        BeyonderNPCEntity npc = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, true, pathway, sequence);
        npc.setPos(target.getX() + Math.cos(angle) * distance, target.getY(), target.getZ() + Math.sin(angle) * distance);
        npc.setShouldDrop(false);
        level.addFreshEntity(npc);
        npc.setTarget(target);
        npc.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
        try {
            ability.useAbility(level, npc, false, false, false, false);
        } finally {
            npc.discard();
        }
    }

    private static int giftAmount(int sequence) {
        return switch (sequence) {
            case 5 -> 200;
            case 4 -> 400;
            case 3 -> 600;
            case 2 -> 800;
            case 1 -> 1200;
            case 0 -> 1700;
            default -> 0;
        };
    }

    private static int clampShared(int line) {
        if (line > FLOOR) return FLOOR;
        if (line < -4000) return -4000;
        return line;
    }

    private static int storedShared(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) return FLOOR;
        CompoundTag data = player.getPersistentData();
        if (!data.contains(CONFIG, Tag.TAG_COMPOUND) || !data.getCompound(CONFIG).contains("line")) return FLOOR;
        return clampShared(data.getCompound(CONFIG).getInt("line"));
    }

    private static int[] storedLuck(ServerPlayer player, int sequence) {
        int[] lines = LUCK_BASE.clone();
        CompoundTag data = player.getPersistentData();
        if (data.contains(CONFIG, Tag.TAG_COMPOUND)) {
            int[] stored = data.getCompound(CONFIG).getIntArray("luck_lines");
            for (int i = 0; i < lines.length && i < stored.length; i++) lines[i] = stored[i];
        }
        for (int i = 0; i < lines.length; i++) lines[i] = clampLine(LUCK_BASE[i], sequence, lines[i]);
        return lines;
    }

    private static int[] storedGifts(ServerPlayer player, int sequence) {
        int[] lines = GIFT_BASE.clone();
        CompoundTag data = player.getPersistentData();
        if (data.contains(CONFIG, Tag.TAG_COMPOUND)) {
            int[] stored = data.getCompound(CONFIG).getIntArray("gift_lines");
            for (int i = 0; i < lines.length && i < stored.length; i++) lines[i] = stored[i];
        }
        for (int i = 0; i < lines.length; i++) lines[i] = clampLine(GIFT_BASE[i], sequence, lines[i]);
        return lines;
    }

    private static int storedGiftLine(ServerPlayer player, String eventId) {
        int[] lines = storedGifts(player, BeyonderData.getSequence(player));
        if ("unluck".equals(eventId)) return lines[EVENTS.length];
        for (int i = 0; i < EVENTS.length; i++) if (EVENTS[i].equals(eventId)) return lines[i];
        return baseOf(eventId);
    }

    private static int storedLuckLine(ServerPlayer player, String eventId) {
        int[] lines = storedLuck(player, BeyonderData.getSequence(player));
        String name = eventId.substring(5);
        for (int i = 0; i < LUCK_EVENTS.length; i++) if (LUCK_EVENTS[i].equals(name)) return lines[i];
        return baseOf(eventId);
    }

    private int trigger(LivingEntity entity, String eventId) {
        int sequence = BeyonderData.getSequence(entity);
        int chosen = storedShared(entity);
        if (togetherNow(entity) && entity instanceof ServerPlayer player) {
            chosen = Math.min(chosen, togetherCeiling(storedBits(player), joinLines(storedGifts(player, sequence), storedLuck(player, sequence))));
        }
        if (!togetherNow(entity) && entity instanceof ServerPlayer player) {
            chosen = eventId.startsWith("luck:") ? storedLuckLine(player, eventId) : storedGiftLine(player, eventId);
        }
        return clampLine(baseOf(eventId), sequence, chosen);
    }

    private static boolean togetherNow(LivingEntity entity) {
        return entity instanceof ServerPlayer player && storedTogether(player);
    }

    private static String eventId(int index) {
        if (index == EVENTS.length) return "unluck";
        if (index < EVENTS.length) return EVENTS[index];
        return "luck:" + LUCK_EVENTS[index - EVENTS.length - 1];
    }

    private record Cue(String id, int line) {}

    private static final class Pending {
        private final List<Cue> cues = new ArrayList<>();
        private UUID owner;
        private boolean together;
        private int shared = FLOOR;
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return NPCAI.attack(entity, 15) ? 0 : -1;
    }
}
