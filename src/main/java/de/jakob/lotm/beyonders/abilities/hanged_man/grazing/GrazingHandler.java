package de.jakob.lotm.beyonders.abilities.hanged_man.grazing;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.GrazedSoulsComponent;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.UniquenessComponent;
import de.jakob.lotm.entity.custom.uniqueness.UniquenessEntity;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.core.PhysicalEnhancementsAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.beyonders.corruption.characteristic.ForeignCharacteristics;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenFlockPayload;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class GrazingHandler {

    public static final String PASSIVE_PREFIX = "passive:";
    public static final String RELEASED_TAG = "lotmcraft_released_soul";

    private static final Map<String, List<String>> MOB_KITS = Map.ofEntries(
            Map.entry("minecraft:blaze", List.of("soul_art_fire_charge")),
            Map.entry("minecraft:ghast", List.of("soul_art_ghast_fireball")),
            Map.entry("minecraft:enderman", List.of("soul_art_blink")),
            Map.entry("minecraft:evoker", List.of("soul_art_fangs")),
            Map.entry("minecraft:spider", List.of("soul_art_web")),
            Map.entry("minecraft:cave_spider", List.of("soul_art_web")),
            Map.entry("minecraft:warden", List.of("soul_art_sonic_boom")),
            Map.entry("minecraft:wither", List.of("soul_art_wither_skull")),
            Map.entry("minecraft:wither_skeleton", List.of("soul_art_wither_skull")),
            Map.entry("minecraft:creeper", List.of("soul_art_explosion")),
            Map.entry("minecraft:skeleton", List.of("soul_art_arrow_volley")),
            Map.entry("minecraft:stray", List.of("soul_art_arrow_volley")),
            Map.entry("minecraft:pillager", List.of("soul_art_arrow_volley")),
            Map.entry("minecraft:witch", List.of("soul_art_cursed_brew")),
            Map.entry("minecraft:ravager", List.of("soul_art_charge")),
            Map.entry("minecraft:hoglin", List.of("soul_art_charge")),
            Map.entry("minecraft:shulker", List.of("soul_art_levitation_bullet"))
    );

    private static final Set<String> NOT_GRAZEABLE = Set.of("grazing_ability", "soul_switching_ability", "soul_release_ability");

    public record Remnant(UUID killer, GrazedSoul soul, Vec3 pos, long expires, String uniqueness) {
    }

    private record Released(UUID owner, UUID soul, long expires) {
    }

    private static final Map<UUID, Remnant> REMNANTS = new ConcurrentHashMap<>();
    private static final Map<UUID, Released> RELEASED = new ConcurrentHashMap<>();
    private static final Set<UUID> SWALLOWED = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Set<PassiveAbility>> GRANTED_PASSIVES = new ConcurrentHashMap<>();

    private GrazingHandler() {
    }

    public static GrazedSoulsComponent souls(LivingEntity entity) {
        return entity.getData(ModAttachments.GRAZED_SOULS);
    }

    public static void sync(ServerPlayer player) {
        player.syncData(ModAttachments.GRAZED_SOULS);
    }

    public static int shepherdSequence(LivingEntity entity) {
        if (HangedManUtil.isNativeHangedMan(entity, 5)) return BeyonderData.getSequence(entity);
        if (!ForeignCharacteristics.grantsAbility(entity, Map.of("hanged_man", 5))) return 9;
        int absorbed = ForeignCharacteristics.strongestSequence(entity, "hanged_man", 0, 5);
        return absorbed < 0 ? 9 : absorbed;
    }

    public static int capacity(LivingEntity entity) {
        boolean own = HangedManUtil.isNativeHangedMan(entity, 5);
        float digestion = own && entity instanceof Player player ? BeyonderData.getDigestionProgress(player) : 1f;
        return capacity(shepherdSequence(entity), digestion);
    }

    public static int capacity(int sequence, float digestion) {
        return switch (sequence) {
            case 5 -> 3 + Math.round(4 * digestion);
            case 4 -> 9;
            case 3 -> 13;
            case 2 -> 18;
            default -> sequence <= 0 ? Integer.MAX_VALUE : sequence < 2 ? 22 : 0;
        };
    }

    public static int powersPerSoul(int shepherdSequence) {
        if (shepherdSequence >= 5) return 3;
        if (shepherdSequence >= 3) return 5;
        return shepherdSequence == 2 ? 6 : Integer.MAX_VALUE;
    }

    public static boolean canRelease(LivingEntity owner, GrazedSoul soul) {
        return shepherdSequence(owner) <= 4 || (!soul.isMobSoul() && soul.sequence() <= 4);
    }

    public static int maxReleased(LivingEntity owner) {
        int sequence = shepherdSequence(owner);
        if (sequence <= 0) return Integer.MAX_VALUE;
        if (sequence <= 1) return 22;
        HangedManComponent data = HangedManUtil.data(owner);
        return sequence <= 3 && data.hasTrinity() ? 3 : 1;
    }

    public static int maxLed(LivingEntity owner) {
        HangedManComponent data = HangedManUtil.data(owner);
        if (shepherdSequence(owner) > 2 || !data.hasTrinity()) return 1;
        return 1 + 2 * data.getTrinityHeads();
    }

    public static float potency(LivingEntity owner, GrazedSoul soul) {
        return shepherdSequence(owner) <= 1 ? 1f : soul.potency();
    }

    @Nullable
    public static GrazedSoul soulFor(LivingEntity entity, Ability ability) {
        if (!(entity instanceof Player)) return null;
        for (GrazedSoul soul : souls(entity).ledSouls()) {
            if (soul.isBound() && soul.powers().contains(ability.getId())) return soul;
        }
        return null;
    }

    public static boolean grants(LivingEntity entity, Ability ability) {
        return holderOf(entity, ability) != null;
    }

    @Nullable
    public static GrazedSoul holderOf(LivingEntity entity, Ability ability) {
        if (!(entity instanceof Player)) return null;
        GrazedSoul active = soulFor(entity, ability);
        if (active != null) return active;
        for (GrazedSoul soul : souls(entity).souls()) {
            if (soul.isBound() && soul.powers().contains(ability.getId())) return soul;
        }
        return null;
    }

    public static void notifyNotLed(LivingEntity entity, Ability ability) {
        GrazedSoul holder = holderOf(entity, ability);
        if (holder == null || !(entity instanceof ServerPlayer player)) return;
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.grazing.lead_first", holder.name()).withColor(HangedManUtil.SHADOW_COLOR));
    }

    public static boolean grantsPassive(LivingEntity entity, PassiveAbility passive) {
        if (!(entity instanceof Player) || passive instanceof PhysicalEnhancementsAbility) return false;
        for (GrazedSoul soul : souls(entity).ledSouls()) {
            if (soul.isBound() && soul.powers().contains(PASSIVE_PREFIX + passive.getId())) return true;
        }
        return false;
    }

    public static boolean spend(LivingEntity entity, GrazedSoul soul, float cost) {
        return spend(entity, soul, cost, 0.5f);
    }

    public static boolean spend(LivingEntity entity, GrazedSoul soul, float cost, float wearAmount) {
        if (!(entity instanceof ServerPlayer player)) return true;
        if (player.isCreative()) return true;
        if (soul.spirituality() < cost) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.grazing.soul_exhausted", soul.name()).withColor(HangedManUtil.SHADOW_COLOR));
            return false;
        }
        soul.setSpirituality(soul.spirituality() - cost);
        soul.setDurability(soul.durability() - wearAmount);
        if (soul.durability() <= 0) {
            fade(player, soul);
        } else if (wearAmount >= 0.5f || player.tickCount % 40 < 5) {
            sync(player);
        }
        return true;
    }

    public static void wear(ServerPlayer player, GrazedSoul soul, float amount) {
        soul.setDurability(soul.durability() - amount);
        if (soul.durability() <= 0) {
            fade(player, soul);
        } else {
            sync(player);
        }
    }

    private static void fade(ServerPlayer player, GrazedSoul soul) {
        cancelGrantedToggles(player, soul);
        souls(player).remove(soul.id());
        sync(player);
        refreshGrantedPassives(player);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.grazing.soul_faded", soul.name()).withColor(0x8A7AA8));
        player.playNotifySound(SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1f, 0.6f);
    }

    public static float maxSpirituality(GrazedSoul soul) {
        return soul.isMobSoul() ? 400f : Math.max(100f, BeyonderData.getMaxSpirituality(soul.pathway(), soul.sequence()));
    }

    public static boolean hasAuthority(LivingEntity entity) {
        return HangedManUtil.isHangedMan(entity, 0);
    }

    @Nullable
    public static GrazedSoul soulOf(LivingEntity victim) {
        return soulOf(victim, false);
    }

    @Nullable
    public static GrazedSoul soulOf(LivingEntity victim, boolean anySoul) {
        if (isReleasedBody(victim)) return null;
        long now = victim.level().getGameTime();
        boolean depraved = HangedManUtil.data(victim).getDepravity(now) >= 100f;
        String name = victim.getDisplayName().getString();
        if (BeyonderData.isBeyonder(victim)) {
            String pathway = BeyonderData.getPathway(victim);
            int sequence = BeyonderData.getSequence(victim);
            return new GrazedSoul(UUID.randomUUID(), name, pathway, sequence, "", depraved,
                    Math.max(100f, BeyonderData.getMaxSpirituality(pathway, sequence)));
        }
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString();
        if (!MOB_KITS.containsKey(type) && !anySoul) return null;
        return new GrazedSoul(UUID.randomUUID(), name, "", 9, type, depraved, 400f);
    }

    public static List<String> eligiblePowers(GrazedSoul soul) {
        if (soul.isMobSoul()) return MOB_KITS.getOrDefault(soul.mobType(), List.of());
        List<String> powers = new ArrayList<>();
        LOTMCraft.abilityHandler.getByPathwayAndSequence(soul.pathway(), soul.sequence()).stream()
                .filter(ability -> ability.canBeCopied && !NOT_GRAZEABLE.contains(ability.getId()))
                .sorted(Comparator.comparingInt((Ability ability) -> -ability.getRequirements().get(soul.pathway())).thenComparing(Ability::getId))
                .forEach(ability -> powers.add(ability.getId()));
        PassiveAbilityHandler.passiveAbilities.stream()
                .filter(passive -> !(passive instanceof PhysicalEnhancementsAbility))
                .filter(passive -> passive.getRequirements().getOrDefault(soul.pathway(), -1) >= soul.sequence())
                .sorted(Comparator.comparing(PassiveAbility::getId))
                .forEach(passive -> powers.add(PASSIVE_PREFIX + passive.getId()));
        return powers;
    }

    public static boolean addSoul(ServerPlayer owner, GrazedSoul soul) {
        GrazedSoulsComponent component = souls(owner);
        if (component.size() >= capacity(owner)) {
            AbilityUtil.sendActionBar(owner, Component.translatable("ability.lotmcraft.grazing.flock_full").withColor(HangedManUtil.SHADOW_COLOR));
            return false;
        }
        component.add(soul);
        if (component.ledCount() == 0) component.lead(soul.id(), maxLed(owner));
        List<String> eligible = eligiblePowers(soul);
        if (eligible.isEmpty()) soul.bind(List.of());
        sync(owner);
        AbilityUtil.sendActionBar(owner, Component.translatable("ability.lotmcraft.grazing.grazed", soul.name()).withColor(HangedManUtil.SHADOW_COLOR));
        if (soul.sequence() <= 4 && !soul.isMobSoul()) {
            owner.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(0.3f, owner);
            if (owner.getRandom().nextFloat() < 0.25f) {
                owner.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, 20 * 10, 0));
            }
        }
        if (soul.isBound()) {
            refreshGrantedPassives(owner);
        } else if (powersPerSoul(shepherdSequence(owner)) == Integer.MAX_VALUE) {
            bind(owner, soul.id(), eligible);
        } else {
            PacketHandler.sendToPlayer(owner, new OpenFlockPayload(OpenFlockPayload.MODE_BIND, soul.id()));
        }
        return true;
    }

    public static void bind(ServerPlayer player, UUID soulId, List<String> chosen) {
        GrazedSoul soul = souls(player).get(soulId);
        if (soul == null || soul.isBound()) return;
        List<String> eligible = eligiblePowers(soul);
        List<String> valid = chosen.stream().distinct().filter(eligible::contains)
                .limit(powersPerSoul(shepherdSequence(player))).toList();
        soul.bind(valid);
        sync(player);
        refreshGrantedPassives(player);
        player.playNotifySound(SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1f, 0.6f);
    }

    public static void activate(ServerPlayer player, @Nullable UUID soulId) {
        GrazedSoulsComponent component = souls(player);
        if (soulId == null) {
            component.unleadAll().forEach(id -> cancelGrantedToggles(player, id));
            sync(player);
            refreshGrantedPassives(player);
            return;
        }
        GrazedSoul soul = component.get(soulId);
        if (soul == null) return;
        int max = maxLed(player);
        if (component.isLed(soulId)) {
            if (max > 1) {
                component.unlead(soulId);
                cancelGrantedToggles(player, soulId);
                sync(player);
                refreshGrantedPassives(player);
            }
            return;
        }
        component.lead(soulId, max).forEach(id -> cancelGrantedToggles(player, id));
        sync(player);
        refreshGrantedPassives(player);
        FxHandler.play(player.serverLevel(), "soul_switch", player.position(), FxHandler.bodyScale(player));
        player.playNotifySound(SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.grazing.leading", soul.name()).withColor(pathwayColor(soul)));
    }

    public static void dismiss(ServerPlayer player, UUID soulId) {
        GrazedSoul soul = souls(player).get(soulId);
        if (soul == null) return;
        cancelGrantedToggles(player, soul);
        souls(player).remove(soulId);
        sync(player);
        refreshGrantedPassives(player);
        FxHandler.play(player.serverLevel(), "soul_switch", player.position(), FxHandler.bodyScale(player));
        player.playNotifySound(SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1f, 0.8f);
    }

    private static void cancelGrantedToggles(ServerPlayer player, UUID soulId) {
        GrazedSoul soul = souls(player).get(soulId);
        if (soul != null) cancelGrantedToggles(player, soul);
    }

    private static void cancelGrantedToggles(ServerPlayer player, GrazedSoul soul) {
        for (ToggleAbility toggle : ToggleAbility.getActiveAbilitiesForEntity(player)) {
            if (soul.powers().contains(toggle.getId()) && !toggle.hasNativeAbility(player, true)) {
                toggle.forceCancel(player.serverLevel(), player);
            }
        }
    }

    public static int pathwayColor(GrazedSoul soul) {
        if (soul.isMobSoul()) return 0xB8C4D8;
        return BeyonderData.pathwayInfos.containsKey(soul.pathway()) ? BeyonderData.pathwayInfos.get(soul.pathway()).color() & 0xFFFFFF : 0xA878FF;
    }

    public static boolean release(ServerPlayer owner, UUID soulId) {
        GrazedSoul soul = souls(owner).get(soulId);
        if (soul == null) return false;
        if (!canRelease(owner, soul)) {
            AbilityUtil.sendActionBar(owner, Component.translatable("ability.lotmcraft.soul_release.too_weak").withColor(HangedManUtil.SHADOW_COLOR));
            return false;
        }
        ServerLevel level = owner.serverLevel();
        for (Map.Entry<UUID, Released> entry : RELEASED.entrySet()) {
            if (entry.getValue().soul().equals(soulId)) {
                AbilityUtil.sendActionBar(owner, Component.translatable("ability.lotmcraft.soul_release.already").withColor(HangedManUtil.SHADOW_COLOR));
                return false;
            }
        }
        List<UUID> mine = RELEASED.entrySet().stream().filter(e -> e.getValue().owner().equals(owner.getUUID()))
                .sorted(Comparator.comparingLong(e -> e.getValue().expires())).map(Map.Entry::getKey).toList();
        int overflow = mine.size() - maxReleased(owner) + 1;
        for (int i = 0; i < overflow; i++) recall(level, mine.get(i));

        Vec3 look = owner.getLookAngle();
        Vec3 spot = owner.position().add(look.x * 2, 0, look.z * 2);
        LivingEntity body = createBody(level, soul);
        if (body == null) return false;
        body.moveTo(spot.x, spot.y, spot.z, owner.getYRot(), 0);
        body.getPersistentData().putBoolean(RELEASED_TAG, true);
        HangedManComponent data = HangedManUtil.data(body);
        data.setReleasedSoul(true, pathwayColor(soul));
        level.addFreshEntity(body);
        data.sync(body);
        SubordinateUtils.turnEntityIntoSubordinate(body, owner);
        int seconds = shepherdSequence(owner) <= 3 ? 90 : 60;
        RELEASED.put(body.getUUID(), new Released(owner.getUUID(), soulId, level.getGameTime() + seconds * 20L));
        wear(owner, soul, 10f);
        FxHandler.play(level, "soul_release", spot, Math.max(1.0, body.getBbHeight() / 1.8));
        level.playSound(null, body.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.5f, 0.5f);
        level.playSound(null, body.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.PLAYERS, 0.5f, 1.4f);
        return true;
    }

    @Nullable
    private static LivingEntity createBody(ServerLevel level, GrazedSoul soul) {
        if (soul.isMobSoul()) {
            EntityType<?> type = EntityType.byString(soul.mobType()).orElse(null);
            if (type == null || !(type.create(level) instanceof Mob mob)) return null;
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            return mob;
        }
        BeyonderNPCEntity npc = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, false,
                BeyonderNPCEntity.RANDOM_SKIN, soul.pathway(), soul.sequence(), false, false);
        npc.setCustomName(Component.literal(soul.name()));
        return npc;
    }

    private static void recall(ServerLevel level, UUID bodyId) {
        RELEASED.remove(bodyId);
        Entity body = level.getEntity(bodyId);
        if (body != null) {
            FxHandler.play(level, "soul_switch", body.position(), Math.max(1.0, body.getBbHeight() / 1.8));
            body.discard();
        }
    }

    public static boolean isReleasedBody(Entity entity) {
        return entity.getPersistentData().getBoolean(RELEASED_TAG);
    }

    public static boolean isTracked(Entity entity) {
        return RELEASED.containsKey(entity.getUUID());
    }

    public static void onReleasedDied(ServerLevel level, LivingEntity body) {
        Released released = RELEASED.remove(body.getUUID());
        if (released == null) return;
        if (level.getEntity(released.owner()) instanceof ServerPlayer owner) {
            GrazedSoul soul = souls(owner).get(released.soul());
            if (soul != null) wear(owner, soul, 25f);
        }
    }

    public static void markSwallowed(LivingEntity victim) {
        SWALLOWED.add(victim.getUUID());
    }

    public static boolean consumeSwallowed(LivingEntity victim) {
        return SWALLOWED.remove(victim.getUUID());
    }

    public static void recordKill(LivingEntity victim, LivingEntity killer) {
        if (SWALLOWED.contains(victim.getUUID()) || isReleasedBody(victim) || shepherdSequence(killer) > 5) return;
        GrazedSoul soul = soulOf(victim, hasAuthority(killer));
        if (soul == null) return;
        UniquenessComponent uniqueness = victim.getData(ModAttachments.UNIQUENESS_COMPONENT);
        REMNANTS.put(victim.getUUID(), new Remnant(killer.getUUID(), soul, victim.position().add(0, victim.getBbHeight() * 0.5, 0),
                victim.level().getGameTime() + 60, uniqueness.hasUniqueness() ? uniqueness.getUniquenessPathway() : ""));
    }

    public static void claimUniqueness(ServerPlayer owner, String pathway, @Nullable ServerPlayer from) {
        if (pathway == null || pathway.isEmpty() || !hasAuthority(owner)) return;
        UniquenessComponent mine = owner.getData(ModAttachments.UNIQUENESS_COMPONENT);
        if (mine.hasUniqueness()) return;
        ServerLevel level = owner.serverLevel();
        if (from != null) {
            UniquenessComponent theirs = from.getData(ModAttachments.UNIQUENESS_COMPONENT);
            if (!theirs.hasUniqueness() || !pathway.equals(theirs.getUniquenessPathway())) return;
            theirs.setHasUniqueness(false);
            theirs.setUniquenessPathway("");
            BeyonderData.playerMap.setUniqueness(from, "none");
            PacketHandler.syncUniquenessToPlayer(from);
        } else if (UniquenessEntity.existsInWorld(level, pathway) || UniquenessEntity.anyPlayerHoldsUniqueness(level, pathway)) {
            return;
        }
        mine.setHasUniqueness(true);
        mine.setUniquenessPathway(pathway);
        BeyonderData.playerMap.setUniqueness(owner, pathway);
        PacketHandler.syncUniquenessToPlayer(owner);
        FxHandler.play(level, "soul_release", owner.position(), FxHandler.bodyScale(owner));
        level.playSound(null, owner.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1f, 0.5f);
        AbilityUtil.sendActionBar(owner, Component.translatable("ability.lotmcraft.grazing.uniqueness", pathway.replace('_', ' ')).withColor(HangedManUtil.SHADOW_COLOR));
    }

    @Nullable
    public static Remnant takeRemnant(Player player, Vec3 near, double radius) {
        long now = player.level().getGameTime();
        REMNANTS.values().removeIf(remnant -> remnant.expires() < now);
        UUID best = null;
        double bestDist = radius * radius;
        for (Map.Entry<UUID, Remnant> entry : REMNANTS.entrySet()) {
            Remnant remnant = entry.getValue();
            if (!remnant.killer().equals(player.getUUID())) continue;
            double dist = remnant.pos().distanceToSqr(near);
            if (dist < bestDist) {
                bestDist = dist;
                best = entry.getKey();
            }
        }
        return best == null ? null : REMNANTS.remove(best);
    }

    public static void tick(ServerPlayer player) {
        GrazedSoulsComponent component = souls(player);
        long now = player.serverLevel().getGameTime();
        if (now % 20 == 0) {
            REMNANTS.values().removeIf(remnant -> remnant.expires() < now);
            List<UUID> displaced = component.trim(maxLed(player));
            if (!displaced.isEmpty()) {
                displaced.forEach(id -> cancelGrantedToggles(player, id));
                sync(player);
            }
            boolean changed = false;
            for (GrazedSoul soul : new ArrayList<>(component.souls())) {
                if (!soul.isBound() && eligiblePowers(soul).isEmpty()) {
                    soul.bind(List.of());
                    sync(player);
                }
                float max = maxSpirituality(soul);
                if (soul.spirituality() < max) {
                    soul.setSpirituality(Math.min(max, soul.spirituality() + max * 0.006f));
                    changed = true;
                }
                soul.setDurability(soul.durability() - 1f / 120f);
                if (soul.durability() <= 0) fade(player, soul);
            }
            if (changed && now % 100 == 0) sync(player);
            refreshGrantedPassives(player);

            boolean lost = component.size() > 0 && !(LOTMCraft.abilityHandler.getById("grazing_ability") instanceof Ability grazing && grazing.hasNativeAbility(player, true));
            if (lost) {
                player.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(0.02f, player);
                if (now % 200 == 0) {
                    GrazedSoul escaping = component.souls().get(0);
                    fade(player, escaping);
                }
            }
        }
        if (now % 10 == 0) {
            for (Map.Entry<UUID, Released> entry : new HashSet<>(RELEASED.entrySet())) {
                Released released = entry.getValue();
                if (!released.owner().equals(player.getUUID())) continue;
                if (released.expires() < now || component.get(released.soul()) == null || !player.isAlive()) {
                    recall(player.serverLevel(), entry.getKey());
                }
            }
        }
    }

    public static void forget(ServerPlayer player) {
        GRANTED_PASSIVES.remove(player.getUUID());
    }

    /**
     * Passives granted by led souls stop applying the moment the soul is unled, dismissed or fades, but the native
     * removal hook only fires on sequence changes. Diff what the flock grants now against last time and run the
     * removal hook for anything that dropped, so e.g. a Twilight Giant soul's body scale doesn't stick.
     */
    public static void refreshGrantedPassives(ServerPlayer player) {
        Set<PassiveAbility> now = new HashSet<>();
        for (PassiveAbility passive : PassiveAbilityHandler.passiveAbilities) {
            if (grantsPassive(player, passive)) now.add(passive);
        }
        Set<PassiveAbility> before = GRANTED_PASSIVES.getOrDefault(player.getUUID(), Set.of());
        if (now.equals(before)) return;
        for (PassiveAbility passive : before) {
            if (now.contains(passive)) continue;
            passive.invalidateOwnCache(player);
            if (!passive.shouldApplyTo(player)) passive.onPassiveAbilityRemoved(player, player.serverLevel());
        }
        for (PassiveAbility passive : now) {
            if (!before.contains(passive)) passive.invalidateOwnCache(player);
        }
        if (now.isEmpty()) GRANTED_PASSIVES.remove(player.getUUID());
        else GRANTED_PASSIVES.put(player.getUUID(), now);
    }

    public static void recallAll(ServerPlayer player) {
        for (Map.Entry<UUID, Released> entry : new HashSet<>(RELEASED.entrySet())) {
            if (entry.getValue().owner().equals(player.getUUID())) recall(player.serverLevel(), entry.getKey());
        }
    }
}
