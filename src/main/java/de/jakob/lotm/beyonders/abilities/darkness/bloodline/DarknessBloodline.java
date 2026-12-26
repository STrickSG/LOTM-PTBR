package de.jakob.lotm.beyonders.abilities.darkness.bloodline;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.MemorizedRitualsComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.black_emperor.BribeAbility;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.beyonders.abilities.sun.SunPurity;
import de.jakob.lotm.beyonders.rituals.RitualManager;
import de.jakob.lotm.beyonders.rituals.RitualMemory;
import de.jakob.lotm.beyonders.rituals.RitualRecipe;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenDarknessBloodlineChoicePacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class DarknessBloodline {
    private static final String KEY = "lotm_darkness_bloodline";
    private static final String RITUALS = "lotm_darkness_bloodline_rituals";
    private static final int RITUAL_GRANT = 8;
    private static final List<String> ETERNAL_DARKNESS = List.of("death", "twilight_giant", "demoness", "red_priest");
    private static final Set<UUID> PENDING = ConcurrentHashMap.newKeySet();
    private static final Map<String, Long> DOMAIN_HITS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> TEMPTING = new ConcurrentHashMap<>();
    private static final Map<UUID, Set<UUID>> TEMPTED = new ConcurrentHashMap<>();
    private static final BribeAbility.BribeTypes[] TEMPTATIONS = {BribeAbility.BribeTypes.WEAKEN, BribeAbility.BribeTypes.ARROGANCE, BribeAbility.BribeTypes.CONNECTION, BribeAbility.BribeTypes.CHARM};

    private DarknessBloodline() {
    }

    public static String get(LivingEntity entity) {
        if (!(entity instanceof Player player)) return "";
        String bloodline = player.getData(ModAttachments.DARKNESS_BLOODLINE);
        if (bloodline.isEmpty() && !player.level().isClientSide) {
            String stored = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getString(KEY);
            if (!stored.isEmpty()) player.setData(ModAttachments.DARKNESS_BLOODLINE, stored);
            return stored;
        }
        return bloodline;
    }

    public static boolean has(LivingEntity entity, String pathway) {
        if (!BeyonderData.isBeyonder(entity) || !"darkness".equals(BeyonderData.getPathway(entity)) || BeyonderData.getSequence(entity) > 4) return false;
        return pathway.equals(get(entity));
    }

    private static void set(ServerPlayer player, String pathway) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.putString(KEY, pathway);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        player.setData(ModAttachments.DARKNESS_BLOODLINE, pathway);
        if (pathway.equals("hermit") || pathway.equals("white_tower")) teachRituals(player);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.bloodline_inheritance.chosen", Component.translatable("lotm.pathway." + pathway))
                .withColor(BeyonderData.pathwayInfos.get("darkness").color()));
    }

    public static List<String> choices() {
        return BeyonderData.implementedPathways.stream().filter(BeyonderData.pathwayInfos::containsKey).toList();
    }

    public static void onChoice(ServerPlayer player, String pathway) {
        if (!PENDING.remove(player.getUUID()) || !get(player).isEmpty() || !choices().contains(pathway)) return;
        set(player, pathway);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        String bloodline = get(player);
        if (!"darkness".equals(BeyonderData.getPathway(player)) || BeyonderData.getSequence(player) > 4) {
            if (bloodline.equals("darkness")) BeyonderData.removeModifier(player, "darkness_bloodline");
            return;
        }
        if (bloodline.isEmpty()) {
            if (PENDING.contains(player.getUUID())) return;
            String[] history = BeyonderData.getPathwayHistory(player);
            String previous = history.length > 5 ? history[5] : null;
            if (previous != null && ETERNAL_DARKNESS.contains(previous)) {
                set(player, previous);
                return;
            }
            PENDING.add(player.getUUID());
            PacketHandler.sendToPlayer(player, new OpenDarknessBloodlineChoicePacket(choices()));
            return;
        }
        if (bloodline.equals("darkness")) BeyonderData.addModifier(player, "darkness_bloodline", 1.1);
        if ((bloodline.equals("hermit") || bloodline.equals("white_tower")) && !ritualsTaught(player)) teachRituals(player);
    }

    public static int teachRituals(ServerPlayer player) {
        if (ritualsTaught(player)) return -1;
        int sequence = BeyonderData.getSequence(player);
        MemorizedRitualsComponent memorized = player.getData(ModAttachments.MEMORIZED_RITUALS);
        List<ResourceLocation> pool = new ArrayList<>();
        for (Map.Entry<ResourceLocation, RitualRecipe> entry : RitualManager.getRituals().entrySet()) {
            RitualRecipe ritual = entry.getValue();
            if (ritual.conditions().minSequence() >= sequence && !memorized.hasMemorized(entry.getKey())) pool.add(entry.getKey());
        }
        Collections.shuffle(pool, new Random(player.getRandom().nextLong()));
        int learned = 0;
        for (ResourceLocation id : pool) {
            if (learned >= RITUAL_GRANT) break;
            if (RitualMemory.memorize(player, id)) learned++;
        }
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.putBoolean(RITUALS, true);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        return learned;
    }

    private static boolean ritualsTaught(ServerPlayer player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(RITUALS);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING.remove(event.getEntity().getUUID());
        TEMPTING.remove(event.getEntity().getUUID());
        TEMPTED.remove(event.getEntity().getUUID());
    }

    public static boolean toggleTemptation(ServerPlayer player, int mode) {
        TEMPTED.remove(player.getUUID());
        if (mode < 0 || mode >= TEMPTATIONS.length || Integer.valueOf(mode).equals(TEMPTING.get(player.getUUID()))) {
            TEMPTING.remove(player.getUUID());
            return false;
        }
        TEMPTING.put(player.getUUID(), mode);
        return true;
    }

    public static String temptationName(int index) {
        return TEMPTATIONS[index].name().toLowerCase(Locale.ROOT);
    }

    public static int temptationCount() {
        return TEMPTATIONS.length;
    }

    public static void onDomainHit(LivingEntity caster, LivingEntity target) {
        if (!(caster instanceof ServerPlayer player) || target == caster || !(caster.level() instanceof ServerLevel level)) return;
        String bloodline = get(player);
        if (bloodline.isEmpty() || !has(player, bloodline) || !AbilityUtil.mayDamage(player, target)) return;
        long now = level.getGameTime();
        String key = player.getUUID() + "/" + target.getUUID();
        if (DOMAIN_HITS.getOrDefault(key, 0L) > now) return;
        DOMAIN_HITS.put(key, now + 20);
        if (DOMAIN_HITS.size() > 512) DOMAIN_HITS.values().removeIf(until -> until <= now);
        switch (bloodline) {
            case "sun" -> {
                SunPurity.purify(target, player, 100);
                target.hurt(ModDamageTypes.source(level, ModDamageTypes.PURIFICATION, player), 4f);
            }
            case "hanged_man" -> HangedManUtil.degenerate(target, 100, 0);
            case "red_priest" -> {
                target.hurt(ModDamageTypes.source(level, ModDamageTypes.FIRE, player), 4f);
                target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), 100));
            }
            case "black_emperor" -> tempt(level, player, target);
            default -> {
            }
        }
    }

    private static void tempt(ServerLevel level, ServerPlayer player, LivingEntity target) {
        Integer mode = TEMPTING.get(player.getUUID());
        if (mode == null) return;
        Set<UUID> tempted = TEMPTED.computeIfAbsent(player.getUUID(), id -> new HashSet<>());
        BribeAbility.BribeTypes type = TEMPTATIONS[mode];
        if (type == BribeAbility.BribeTypes.CONNECTION && !tempted.isEmpty()) return;
        if (!tempted.add(target.getUUID())) return;
        BribeAbility.apply(level, player, target, type);
    }
}
