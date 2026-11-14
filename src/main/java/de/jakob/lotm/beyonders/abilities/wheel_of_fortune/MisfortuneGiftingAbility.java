package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.error.handler.TheftHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.custom.ability_entities.door_pathway.ExileDoorsEntity;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.StrongLightningEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenMisfortuneGiftPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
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
    private static final Map<UUID, Boolean> together = new HashMap<>();
    private static final DustParticleOptions dust = new DustParticleOptions(new Vector3f(201 / 255f, 150 / 255f, 79 / 255f), 1.5f);
    private static final Random CAST_RANDOM = new Random();

    public MisfortuneGiftingAbility(String id) {
        super(id, 5);
        optimalDistance = 8.0f;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(8400f, 3500f, 2200f, 1750f, 1500f, 1000f));
    }

    public static void release(LivingEntity target, ServerLevel level) {
        Pending pending = queued.get(target.getUUID());
        if (pending == null || pending.events.isEmpty()) return;
        long now = level.getGameTime();
        if (now < pending.nextFire) return;
        boolean all = Boolean.TRUE.equals(together.get(pending.owner));
        if (all) {
            List<String> events = new ArrayList<>(pending.events);
            queued.remove(target.getUUID());
            for (String event : events) cast(level, target, event, pending.owner);
            return;
        }
        String event = pending.events.remove(0);
        if (pending.events.isEmpty()) queued.remove(target.getUUID());
        else pending.nextFire = now + 200;
        cast(level, target, event, pending.owner);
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
        if (choice >= EVENTS.length) return "ability.lotmcraft.misfortune_gifting.unluck";
        return NAMES.get(EVENTS[choice]);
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
        PacketHandler.sendToPlayer(player, new OpenMisfortuneGiftPacket(prepare, storedBits(player), storedTogether(player), capFor(player)));
    }

    public void saveConfig(ServerPlayer player, int bits, boolean togetherFlag) {
        int kept = 0;
        int count = 0;
        int cap = capFor(player);
        for (int i = 0; i <= EVENTS.length; i++) {
            if ((bits & (1 << i)) == 0 || count >= cap) continue;
            kept |= 1 << i;
            count++;
        }
        CompoundTag tag = new CompoundTag();
        tag.putInt("bits", kept);
        tag.putBoolean("together", togetherFlag);
        tag.putBoolean("no_tsunami", true);
        player.getPersistentData().put(CONFIG, tag);
        AbilityUtil.sendActionBar(player, Component.translatable(togetherFlag
                ? "ability.lotmcraft.misfortune_gifting.together_on"
                : "ability.lotmcraft.misfortune_gifting.together_off").withColor(0xFFc0f6fc));
    }

    public void applyFromWheel(ServerPlayer player, int choice) {
        if (BeyonderData.getSequence(player) > 4 || choice < -1 || choice > EVENTS.length) return;
        ServerLevel level = player.serverLevel();
        if (storedTogether(player)) together.put(player.getUUID(), true);
        else together.remove(player.getUUID());
        if (choice >= EVENTS.length) {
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
            for (int i = 0; i <= EVENTS.length; i++) {
                if ((bits & (1 << i)) == 0) continue;
                String eventId = i == EVENTS.length ? "unluck" : EVENTS[i];
                if (!queueOn(player, target, eventId)) break;
            }
            return;
        }
        queue(player, EVENTS[choice]);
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
        queueOn(entity, target, eventId);
    }

    private boolean queueOn(LivingEntity entity, LivingEntity target, String eventId) {
        int cap = capFor(entity);
        Pending pending = queued.computeIfAbsent(target.getUUID(), id -> new Pending());
        if (pending.events.size() >= cap) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.misfortune_gifting.full", cap).withColor(0xFFc0f6fc));
            return false;
        }
        pending.events.add(eventId);
        pending.owner = entity.getUUID();
        AbilityUtil.sendActionBar(entity, Component.translatable(
                "ability.lotmcraft.misfortune_gifting.queued",
                Component.translatable(NAMES.get(eventId)),
                pending.events.size(),
                cap
        ).withColor(0xFFc0f6fc));
        return true;
    }

    private static void cast(ServerLevel level, LivingEntity target, String eventId, UUID ownerId) {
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
        TheftHandler.performAbilityTheft(level, owner, target, CAST_RANDOM, false, ability);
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

    private static final class Pending {
        private final List<String> events = new ArrayList<>();
        private UUID owner;
        private long nextFire;
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return NPCAI.attack(entity, 15) ? 0 : -1;
    }
}
