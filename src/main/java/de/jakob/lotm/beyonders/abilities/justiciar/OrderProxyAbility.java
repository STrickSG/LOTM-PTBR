package de.jakob.lotm.beyonders.abilities.justiciar;

import de.jakob.lotm.util.LotmText;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class OrderProxyAbility extends SelectableAbility {

    public static final List<PermanentProhibitionZone> PERMANENT_PROHIBITION_ZONES = new CopyOnWriteArrayList<>();
    public static final List<PermanentLawZone> PERMANENT_LAW_ZONES = new CopyOnWriteArrayList<>();

    public static final Set<UUID> IMMUNE_ENTITIES = Collections.newSetFromMap(new ConcurrentHashMap<>());
    public static final Set<UUID> NO_REVIVAL_ENTITIES = Collections.newSetFromMap(new ConcurrentHashMap<>());

    public static final double PROHIBITION_RADIUS = 100.0;
    public static final double LAW_RADIUS = 60.0;

    public OrderProxyAbility(String id) {
        super(id, 20f, "order_proxy");
        interactionRadius = 50;
        hasOptimalDistance = false;
        postsUsedAbilityEventManually = true;
        canBeShared = false;
        canBeCopied = false;
        canBeReplicated = false;
        cannotBeStolen = true;
        canBeImitated = false;
        canBeUsedInArtifact = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("justiciar", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 200;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.order_proxy.prohibition_resurrecting",
                "ability.lotmcraft.order_proxy.prohibition_dying",
                "ability.lotmcraft.order_proxy.prohibition_demigods",
                "ability.lotmcraft.order_proxy.law_combat",
                "ability.lotmcraft.order_proxy.law_losing_control",
                "ability.lotmcraft.order_proxy.order_sacrifice",
                "ability.lotmcraft.order_proxy.prohibition_healing",
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (level.isClientSide) return;
        ServerLevel serverLevel = (ServerLevel) level;

        switch (abilityIndex) {
            case 0 -> orderProhibition(serverLevel, entity, OrderProhibitionType.RESURRECTING);
            case 1 -> orderProhibition(serverLevel, entity, OrderProhibitionType.DYING);
            case 2 -> orderProhibition(serverLevel, entity, OrderProhibitionType.DEMIGODS);
            case 3 -> orderLaw(serverLevel, entity, LawType.COMBAT);
            case 4 -> orderLaw(serverLevel, entity, LawType.LOSING_CONTROL);
            case 5 -> orderSacrifice(serverLevel, entity);
            case 6 -> orderProhibition(serverLevel, entity, OrderProhibitionType.HEALING);
        }

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, entity.position(), entity, this, interactionFlags, interactionRadius, 20 * 2));
    }

    private void orderSacrifice(ServerLevel serverLevel, LivingEntity entity) {
        UUID uuid = entity.getUUID();

        IMMUNE_ENTITIES.add(uuid);
        BeyonderData.addModifierWithTimeLimit(entity, "order_sacrifice_boost", 3.0, 15000L);

        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5f, 0.45f);

        FxHandler.playAtFeet(serverLevel, "order_sacrifice_rise", entity);
        FxHandler.holdAtFeet(serverLevel, "order_sacrifice_hold", entity, FxHandler.bodyScale(entity), 20, 300, () -> IMMUNE_ENTITIES.contains(uuid));

        broadcastToNearby(serverLevel, entity,
                Component.translatable("ability.lotmcraft.order_proxy.sacrifice_level_prefix")
                        .withStyle(ChatFormatting.DARK_RED)
                        .append(Component.literal(entity.getDisplayName().getString()).withStyle(ChatFormatting.WHITE))
                        .append(Component.translatable("ability.lotmcraft.order_proxy.sacrifice_level_suffix").withStyle(ChatFormatting.DARK_RED)));

        if (entity instanceof ServerPlayer sp) {
            AbilityUtil.sendActionBar(sp, Component.translatable("ability.lotmcraft.order_proxy.sacrifice_notification")
                    .withStyle(ChatFormatting.GOLD));
        }

        ServerScheduler.scheduleDelayed(300, () -> {
            IMMUNE_ENTITIES.remove(uuid);
            LivingEntity target = (LivingEntity) serverLevel.getEntity(uuid);
            if (target == null || !target.isAlive()) return;

            serverLevel.playSound(null, target.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.5f, 0.4f);
            FxHandler.play(serverLevel, "order_sacrifice_end", target.position(), 1.0);

            target.kill();
        });
    }

    private void orderProhibition(ServerLevel serverLevel, LivingEntity entity, OrderProhibitionType type) {
        Vec3 pos = entity.position();

        PermanentProhibitionZone existing = PERMANENT_PROHIBITION_ZONES.stream()
                .filter(z -> z.type() == type && z.isInZone(pos, serverLevel))
                .findFirst().orElse(null);

        if (existing != null) {
            PERMANENT_PROHIBITION_ZONES.remove(existing);

            serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 0.7f);
            FxHandler.playWide(serverLevel, "order_prohibition_end", existing.center(), 1.0, PROHIBITION_RADIUS * 2);

            if (entity instanceof ServerPlayer sp) {
                AbilityUtil.sendActionBar(sp, Component.translatable("ability.lotmcraft.order_proxy.prohibition_lifted", LotmText.trc(type.displayName))
                        .withStyle(ChatFormatting.YELLOW));
            }
            return;
        }

        int MAX_PROHIBITION_ZONES = (int) (3 * multiplier(entity));
        if (PERMANENT_PROHIBITION_ZONES.size() >= MAX_PROHIBITION_ZONES) {
            if (entity instanceof ServerPlayer sp) {
                AbilityUtil.sendActionBar(sp, Component.translatable("ability.lotmcraft.order_proxy.prohibition_limit")
                        .withStyle(ChatFormatting.RED));
            }
            return;
        }

        PermanentProhibitionZone zone = new PermanentProhibitionZone(entity.getUUID(), type, pos, serverLevel);
        PERMANENT_PROHIBITION_ZONES.add(zone);

        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2f, 0.5f);

        FxHandler.playWide(serverLevel, "order_prohibition_rise", pos, 1.0, PROHIBITION_RADIUS * 2);

        broadcastToNearby(serverLevel, entity,
                Component.translatable("ability.lotmcraft.order_proxy.prohibition_permanent", LotmText.trc(type.displayName))
                        .withStyle(ChatFormatting.GOLD));
    }

    private void orderLaw(ServerLevel serverLevel, LivingEntity entity, LawType type) {
        Vec3 pos = entity.position();

        PermanentLawZone existing = PERMANENT_LAW_ZONES.stream()
                .filter(z -> z.type() == type && z.isInZone(pos, serverLevel))
                .findFirst().orElse(null);

        if (existing != null) {
            PERMANENT_LAW_ZONES.remove(existing);

            serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 0.75f);
            FxHandler.playWide(serverLevel, "order_law_end", existing.center(), 1.0, LAW_RADIUS * 3);

            if (entity instanceof ServerPlayer sp) {
                AbilityUtil.sendActionBar(sp, Component.translatable("ability.lotmcraft.order_proxy.law_lifted", LotmText.trc(type.displayName))
                        .withStyle(ChatFormatting.YELLOW));
            }
            return;
        }

        int MAX_LAW_ZONES = (int) (2 * multiplier(entity));
        if (PERMANENT_LAW_ZONES.size() >= MAX_LAW_ZONES) {
            if (entity instanceof ServerPlayer sp) {
                AbilityUtil.sendActionBar(sp, Component.translatable("ability.lotmcraft.order_proxy.law_limit")
                        .withStyle(ChatFormatting.RED));
            }
            return;
        }

        PermanentLawZone zone = new PermanentLawZone(entity.getUUID(), type, pos, serverLevel);
        PERMANENT_LAW_ZONES.add(zone);

        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2f, 0.6f);

        FxHandler.playWide(serverLevel, "order_law_rise", pos, 1.0, LAW_RADIUS * 3);

        broadcastToNearby(serverLevel, entity,
                Component.translatable("ability.lotmcraft.order_proxy.law_active", LotmText.trc(type.displayName))
                        .withStyle(ChatFormatting.GOLD));
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (IMMUNE_ENTITIES.contains(event.getEntity().getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (!IMMUNE_ENTITIES.contains(event.getEntity().getUUID())) return;
        if (event.getEffectInstance().getEffect().is(ModEffects.LOOSING_CONTROL)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    private static void broadcastToNearby(ServerLevel level, LivingEntity source, Component msg) {
        level.getServer().getPlayerList().getPlayers().forEach(p -> {
            if (p.level().equals(level) && p.distanceTo(source) <= PROHIBITION_RADIUS) {
                AbilityUtil.sendChat(p, msg);
            }
        });
    }

    public record PermanentProhibitionZone(UUID ownerId, OrderProhibitionType type, Vec3 center, ServerLevel level) {
        public boolean isInZone(Vec3 pos, ServerLevel lvl) {
            return lvl.equals(level) && pos.distanceTo(center) <= PROHIBITION_RADIUS;
        }
    }

    public record PermanentLawZone(UUID ownerId, LawType type, Vec3 center, ServerLevel level) {
        public boolean isInZone(Vec3 pos, ServerLevel lvl) {
            return lvl.equals(level) && pos.distanceTo(center) <= LAW_RADIUS;
        }
    }

    public enum OrderProhibitionType {
        RESURRECTING(LotmText.reg("lotmcraft.text.order_resurrecting", "Resurrecting")),
        DYING(LotmText.reg("lotmcraft.text.order_dying", "Dying")),
        DEMIGODS(LotmText.reg("lotmcraft.text.order_demigods", "Demigods")),
        HEALING(LotmText.reg("lotmcraft.text.healing", "Healing"));

        public final String displayName;

        OrderProhibitionType(String name) {
            this.displayName = name;
        }
    }

    public enum LawType {
        COMBAT(LotmText.reg("lotmcraft.text.order_combat", "Combat")),
        LOSING_CONTROL(LotmText.reg("lotmcraft.text.order_losing_control", "Losing Control"));

        public final String displayName;

        LawType(String name) {
            this.displayName = name;
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return -1;
    }
}