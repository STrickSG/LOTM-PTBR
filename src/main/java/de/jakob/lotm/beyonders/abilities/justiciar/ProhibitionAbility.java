package de.jakob.lotm.beyonders.abilities.justiciar;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.abyss.TheCorroderAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.IntentDistortion;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.AbilitySelectionPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import de.jakob.lotm.util.LotmText;

public class ProhibitionAbility extends SelectableAbility {

    public static final List<ProhibitionZone> ACTIVE_ZONES = new CopyOnWriteArrayList<>();
    public static final Map<UUID, Integer> FAIL_COUNT_BY_ENTITY = EntityCleanup.track(new ConcurrentHashMap<>());

    private static final double ZONE_RADIUS = 80.0;
    private static final Map<UUID, Long> NEXT_BOUNDS = EntityCleanup.track(new ConcurrentHashMap<>());

    public ProhibitionAbility(String id) {
        super(id, 15f, "prohibition");
        interactionRadius = 40;
        hasOptimalDistance = false;
        postsUsedAbilityEventManually = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("justiciar", 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 800;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.prohibition.beyonder_abilities",
                "ability.lotmcraft.prohibition.combat",
                "ability.lotmcraft.prohibition.flying",
                "ability.lotmcraft.prohibition.item_use",
                "ability.lotmcraft.prohibition.players",
                "ability.lotmcraft.prohibition.outside_world",
                "ability.lotmcraft.prohibition.stand_ins",
                "ability.lotmcraft.prohibition.marionette_interchange",
                "ability.lotmcraft.prohibition.theft"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        return switch (sequence) {
            case 4 -> new String[] {
                    "ability.lotmcraft.prohibition.beyonder_abilities",
                    "ability.lotmcraft.prohibition.combat",
                    "ability.lotmcraft.prohibition.flying",
                    "ability.lotmcraft.prohibition.item_use",
            };
            case 5,6,7,8,9,10 -> new String[] {
                    "ability.lotmcraft.prohibition.beyonder_abilities",
                    "ability.lotmcraft.prohibition.combat",
                    "ability.lotmcraft.prohibition.flying",
            };
            default -> getAllAbilityNames();
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (level.isClientSide) return;
        ServerLevel serverLevel = (ServerLevel) level;

        int casterSeq = BeyonderData.getSequence(entity);
        int zoneDuration = (int) (3600 * multiplier(entity));
        int maxZonesPerType = (int) (3 * multiplier(entity));
        double failChance = casterSeq <= 4 ? 0.15 : 0.4;

        Optional<LivingEntity> resistor = AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), (int) ZONE_RADIUS)
                .stream()
                .filter(e -> e != entity && BeyonderData.isBeyonder(e))
                .filter(target -> BeyonderData.getSequence(target) <= casterSeq && random.nextDouble() < failChance)
                .findFirst();

        if (resistor.isPresent()) {
            FAIL_COUNT_BY_ENTITY.merge(resistor.get().getUUID(), 1, Integer::sum);
            spawnResistEffect(serverLevel, entity);
            if (entity instanceof ServerPlayer sp) {
                AbilityUtil.sendChat(sp, Component.translatable("ability.lotmcraft.prohibition.verdict_failed")
                        .withStyle(ChatFormatting.RED));
            }
            return;
        }

        ProhibitionType chosen = ProhibitionType.values()[abilityIndex];
        LivingEntity emperor = IntentDistortion.emperorNear(serverLevel, entity.position(), ZONE_RADIUS);
        if (emperor != null && IntentDistortion.distorts(emperor, entity)) {
            chosen = IntentDistortion.wrong(List.of(ProhibitionType.values()), chosen, serverLevel.random);
            IntentDistortion.feedback(emperor, entity);
        }
        ProhibitionType type = chosen;
        long expiryTick = serverLevel.getGameTime() + zoneDuration;

        List<ProhibitionZone> ownZones = new ArrayList<>(ACTIVE_ZONES.stream()
                .filter(z -> z.ownerId.equals(entity.getUUID()) && z.type == type)
                .sorted(Comparator.comparingLong(z -> z.expiryTick))
                .toList());
        while (ownZones.size() >= maxZonesPerType) {
            if(ownZones.isEmpty() || ACTIVE_ZONES.isEmpty()) break;
            ACTIVE_ZONES.remove(ownZones.remove(0));
        }

        long now = serverLevel.getGameTime();
        ACTIVE_ZONES.removeIf(z -> z.expiryTick < now);

        ProhibitionZone newZone = new ProhibitionZone(entity.getUUID(), type, entity.position(), serverLevel, expiryTick, AbilityUtil.getSeqWithArt(entity, this));
        ACTIVE_ZONES.add(newZone);

        spawnProhibitionCastEffect(serverLevel, entity);

        FxHandler.playWide(serverLevel, "prohibition_rise", newZone.center, 1.0, ZONE_RADIUS * 2);
        FxHandler.holdWide(serverLevel, "prohibition_hold", newZone.center, 1.0, ZONE_RADIUS * 2, 60, zoneDuration,
                () -> newZone.isActive() && ACTIVE_ZONES.contains(newZone));

        String typeName = LotmText.tr(type.displayName);
        Component message = Component.translatableWithFallback("lotmcraft.text.prohibition_declared", "§6⚖ §fProhibition declared: §e%s §6⚖", String.valueOf(typeName))
                .withStyle(ChatFormatting.WHITE);

        serverLevel.getServer().getPlayerList().getPlayers().forEach(p -> {
            if (p.level().equals(serverLevel) && p.distanceTo(entity) <= ZONE_RADIUS) {
                AbilityUtil.sendChat(p, message);
                p.playNotifySound(SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7f, 0.45f);
            }
        });

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, entity.position(), entity, this, interactionFlags, ZONE_RADIUS, 20 * 2));
    }

    @Override
    public void onHold(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        if (!(entity instanceof ServerPlayer player)) return;

        long now = level.getGameTime();
        if (now < NEXT_BOUNDS.getOrDefault(player.getUUID(), 0L)) return;
        NEXT_BOUNDS.put(player.getUUID(), now + 20);

        for (ProhibitionZone zone : ACTIVE_ZONES) {
            if (!zone.ownerId.equals(entity.getUUID())) continue;
            if (!zone.level.equals(level)) continue;
            if (!zone.isActive()) continue;

            FxHandler.playWideFor(player, "prohibition_bounds", new Vec3(zone.center.x, player.getY(), zone.center.z), 1.0);
        }
    }

    private void spawnProhibitionCastEffect(ServerLevel level, LivingEntity caster) {
        level.playSound(null, caster.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.5f, 0.9f);
        level.playSound(null, caster.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 0.4f);
        level.playSound(null, caster.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7f, 0.5f);
    }

    private void spawnResistEffect(ServerLevel level, LivingEntity caster) {
        level.playSound(null, caster.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.2f, 0.6f);
        level.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.5f);

        FxHandler.playOnBody(level, "law_resist", caster);
    }

    public enum ProhibitionType {
        BEYONDER_ABILITIES(LotmText.reg("lotmcraft.text.beyonder_abilities", "Beyonder Abilities")),
        COMBAT(LotmText.reg("lotmcraft.text.combat", "Combat")),
        FLYING(LotmText.reg("lotmcraft.text.flying", "Flying")),
        ITEM_USE(LotmText.reg("lotmcraft.text.item_use", "Item Use")),
        PLAYERS(LotmText.reg("lotmcraft.text.players", "Players")),
        OUTSIDE_WORLD(LotmText.reg("lotmcraft.text.outside_world", "Outside World")),
        STAND_INS(LotmText.reg("lotmcraft.text.stand_ins", "Stand-ins")),
        MARIONETTE_INTERCHANGE(LotmText.reg("lotmcraft.text.marionette_interchange", "Marionette Interchange")),
        THEFT(LotmText.reg("lotmcraft.text.theft", "Theft"));

        public final String displayName;

        ProhibitionType(String name) {
            this.displayName = name;
        }
    }

    public static class ProhibitionZone {
        public final UUID ownerId;
        public final ProhibitionType type;
        public final Vec3 center;
        public final ServerLevel level;
        public final int casterSequence;
        public final long expiryTick;

        public ProhibitionZone(UUID ownerId, ProhibitionType type, Vec3 center, ServerLevel level, long expiryTick, int casterSequence) {
            this.ownerId = ownerId;
            this.type = type;
            this.center = center;
            this.level = level;
            this.expiryTick = expiryTick;
            this.casterSequence = casterSequence;
        }

        public boolean isActive() {
            return level.getGameTime() < expiryTick;
        }

        public boolean isInZone(Vec3 pos, ServerLevel lvl) {
            return lvl.equals(level) && pos.distanceTo(center) <= ZONE_RADIUS;
        }
        public static boolean appliesTo(LivingEntity entity, ProhibitionType type) {
            if (type != ProhibitionType.BEYONDER_ABILITIES && type != ProhibitionType.PLAYERS) {
                return true;
            }
            return !TheCorroderAbility.isCorroding(entity.getUUID());
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.within(entity, 20) || !NPCAI.targetIsBeyonder(entity)) return -1;
        return npcPick(entity, 0, 1, 2);
    }
}