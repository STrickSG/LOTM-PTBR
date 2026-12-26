package de.jakob.lotm.events;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.DefinitionRules;
import de.jakob.lotm.beyonders.abilities.demoness.common.PetrifyStacks;
import de.jakob.lotm.beyonders.abilities.moon.MoonState;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.KnowledgeAddictionAbility;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PhysicalEnhancementsAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.darkness.SpiritualityTideAbility;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.beyonders.abilities.door.passives.VoidImmunityAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.ProxyAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.FateAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.PassiveLuckAbility;
import de.jakob.lotm.attachments.*;
import de.jakob.lotm.effect.FoolingEffect;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.network.packets.toClient.SyncBeyonderDataPacket;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncOnHoldAbilityPacket;
import de.jakob.lotm.network.packets.toClient.SyncToggleAbilityPacket;
import de.jakob.lotm.network.packets.toClient.SyncTransformationPacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static de.jakob.lotm.util.BeyonderData.getMaxWormAmount;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class BeyonderDataTickHandler {

    private static final Set<PassiveAbility> passiveAbilities = ConcurrentHashMap.newKeySet();


    private static final Map<UUID, Set<PassiveAbility>> cachedAbilities = new ConcurrentHashMap<>();

    public static void invalidateCache(LivingEntity entity) {
        cachedAbilities.remove(entity.getUUID());
        PassiveAbilityHandler.invalidate(entity);
        // each passive also caches shouldApplyTo for up to a second; a stale "yes" right after a pathway change
        // would let its tick re-apply effects (e.g. the Twilight Giant scale) that onPassiveAbilityRemoved just undid
        for (PassiveAbility ability : PassiveAbilityHandler.passiveAbilities) ability.invalidateOwnCache(entity);
    }

    private static final Object INIT_LOCK = new Object();

    private static Set<PassiveAbility> getApplicableAbilities(LivingEntity entity) {
        if (passiveAbilities.isEmpty()) {
            synchronized (INIT_LOCK) {
                if (passiveAbilities.isEmpty()) {
                    List<PassiveAbility> abilities = PassiveAbilityHandler.passiveAbilities.stream().toList();
                    passiveAbilities.addAll(abilities);
                }
            }
        }

        return cachedAbilities.computeIfAbsent(entity.getUUID(), k ->
                passiveAbilities.stream()
                        .filter(a -> a.shouldApplyTo(entity))
                        .collect(Collectors.toSet())
        );
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();

        if(!(entity instanceof LivingEntity livingEntity)) {
            return;
        }

        boolean clientSide = livingEntity.level().isClientSide;

        // hasData() guards: getData() would create (and later save) these attachments on every mob in the world
        if(livingEntity.hasData(ModAttachments.COOLDOWN_COMPONENT)) {
            AbilityCooldownComponent component = livingEntity.getData(ModAttachments.COOLDOWN_COMPONENT);
            de.jakob.lotm.beyonders.abilities.error.handler.TimeHandler.tickCooldowns(livingEntity, component);
        }

        if(!(livingEntity instanceof Player) && !livingEntity.level().isClientSide
                && livingEntity.hasData(ModAttachments.BEYONDER_COMPONENT) && BeyonderData.isBeyonder(livingEntity)) {
            float amount = BeyonderData.getMaxSpirituality(BeyonderData.getPathway(livingEntity, true),
                    BeyonderData.getSequence(livingEntity, false, true)) * 0.0006f * spiritualityMultiplier(livingEntity);
            if(livingEntity.hasData(ModAttachments.REGEN_DISABLER) && livingEntity.getData(ModAttachments.REGEN_DISABLER.get()).isDisabled())
                amount /= 2;
            amount *= PetrifyStacks.regenFactor(livingEntity);
            amount *= KnowledgeAddictionAbility.regenFactor(livingEntity);
            BeyonderData.incrementSpirituality(livingEntity, amount, false);
        }

        if(livingEntity instanceof ServerPlayer player) {
            VirtualPersonaComponent virtualPersonaComponent = player.getData(ModAttachments.VIRTUAL_PERSONAS);
            virtualPersonaComponent.heal(player);
        }

        if(livingEntity.hasData(ModAttachments.FLIGHT_DISABLE_COMPONENT)) {
            DisabledFlightComponent disabledFlightComponent = livingEntity.getData(ModAttachments.FLIGHT_DISABLE_COMPONENT);
            if(disabledFlightComponent.getCooldownTicks() > 0) {
                disabledFlightComponent.setCooldownTicks(disabledFlightComponent.getCooldownTicks() - 1);
            }
        }

        if (!livingEntity.level().isClientSide) {
            FoolingComponent foolingComponent = livingEntity.hasData(ModAttachments.FOOLING_COMPONENT) ? livingEntity.getData(ModAttachments.FOOLING_COMPONENT) : null;
            if (foolingComponent != null && foolingComponent.isFooled()) {
                if (foolingComponent.getTicksRemaining() % FoolingEffect.STUN_INTERVAL_TICKS == 0) {
                    foolingComponent.applyStun(FoolingEffect.STUN_DURATION_TICKS);
                }

                if (foolingComponent.isStunned()) {
                    livingEntity.setDeltaMovement(0, 0, 0);
                    livingEntity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 2, 254, false, false, false));
                    livingEntity.hurtMarked = true;
                }

                foolingComponent.tick();
                livingEntity.addEffect(new MobEffectInstance(ModEffects.FOOLING, foolingComponent.getTicksRemaining(), 0, false, true, true));
            } else if (livingEntity.hasEffect(ModEffects.FOOLING)) {
                livingEntity.removeEffect(ModEffects.FOOLING);
            }
        }

        if(entity.hasData(ModAttachments.SANITY_COMPONENT.get()) && entity.getData(ModAttachments.SANITY_COMPONENT.get()).getSanity() == 0.0f
                && !(entity instanceof Player && Wounds.enabled(entity.level()))){
            entity.kill();
        }

        if(BeyonderData.isBeyonder(livingEntity)) {

            if(entity.tickCount % 20 == 0){
                entity.getData(ModAttachments.REGEN_DISABLER.get()).incrementCount();
            }

            // Server only: the enhancement maps are static and keyed by UUID, so in singleplayer the
            // client copy of the player used to wipe the server's entries on its own schedule.
            if(!clientSide && entity.tickCount % 200 == 0) {
                invalidateCache(livingEntity);
                PhysicalEnhancementsAbility.resetEnhancements(event.getEntity().getUUID(), livingEntity, false);
                invalidateCache(livingEntity);
            }

            if(entity.tickCount % getWormRecoverTime(livingEntity) == 0) {
                BeyonderData.incrementWormAmount(livingEntity, 1);
            }

            // Tick Passive Abilities, and onHold for currently selected Ability and tick luck
            if(entity.tickCount % 5 == 0) {
                tickPassiveAbilities(livingEntity);

                // Remove Unluck gradually
                LuckComponent luckComponent = livingEntity.getData(ModAttachments.LUCK_COMPONENT);

                // Remove Luck gradually
                int luckFloor = PassiveLuckAbility.getNormalLuckForEntity(livingEntity)
                        + FateAbility.extraCap(livingEntity);
                if(luckComponent.getLuck() > luckFloor) {
                    luckComponent.addLuckWithMin(-1, luckFloor);
                }
            }

            tickOnHold(livingEntity, entity.tickCount);

            // Tick Toggle Abilities (server only; clients tick them through SyncToggleAbilityPacket TICK.
            // In singleplayer the client thread used to read the server's map here and tick them twice.)
            if(!clientSide) {
                ToggleAbility.getActiveAbilitiesForEntity(livingEntity).forEach(toggleAbility -> {
                    if(entity.tickCount % toggleAbility.tickRate != 0) {
                        return;
                    }
                    toggleAbility.prepareTick(livingEntity.level(), livingEntity);
                    if(livingEntity instanceof ServerPlayer player && toggleAbility.clientTicks) {
                        PacketHandler.sendToPlayer(player, new SyncToggleAbilityPacket(livingEntity.getId(), toggleAbility.getId(), SyncToggleAbilityPacket.Action.TICK.getValue()));
                    }
                });
            }

            // Only beyonders are re-synced; clearBeyonderData() tells clients when an entity stops being one
            if(entity.tickCount % 20 == 0 && !clientSide) {
                SyncBeyonderDataPacket packet = observerPacket(livingEntity);
                int signature = signature(packet);
                Integer last = lastObserverSync.put(entity.getUUID(), signature);
                if(last == null || last != signature || entity.tickCount % 60 == 0) {
                    PacketHandler.sendToTracking(entity, packet);
                }
            }
        }
    }

    private static final Map<UUID, Integer> lastObserverSync = new ConcurrentHashMap<>();

    private static SyncBeyonderDataPacket observerPacket(LivingEntity entity) {
        BeyonderComponent beyonderComponent = entity.getData(ModAttachments.BEYONDER_COMPONENT);
        int sequence = BeyonderData.getSequence(entity);
        return new SyncBeyonderDataPacket(entity.getUUID(), BeyonderData.getPathway(entity), sequence, beyonderComponent.getSpirituality(), false, 0.0f, beyonderComponent.getPathwayHistory(), beyonderComponent.getCharacteristicStack(), getMaxWormAmount(sequence), BeyonderData.pledgedSefirot(entity), BeyonderData.hasPlayerPatron(entity));
    }

    private static int signature(SyncBeyonderDataPacket packet) {
        return Objects.hash(packet.pathway(), packet.sequence(), Arrays.hashCode(packet.pathwayHistory()),
                Arrays.hashCode(packet.charStacks()), packet.pledgedSefirot(), packet.hasPlayerPatron());
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if(!(event.getEntity() instanceof ServerPlayer viewer) || !(event.getTarget() instanceof LivingEntity target)) {
            return;
        }

        if(target.hasData(ModAttachments.TRANSFORMATION_COMPONENT) && target.getData(ModAttachments.TRANSFORMATION_COMPONENT).isTransformed()) {
            TransformationComponent transformation = target.getData(ModAttachments.TRANSFORMATION_COMPONENT);
            PacketHandler.sendToPlayer(viewer, new SyncTransformationPacket(target.getId(), true, transformation.getTransformationIndex(), transformation.getAdditionalData()));
        }

        if(BeyonderData.isBeyonder(target)) {
            PacketHandler.sendToPlayer(viewer, observerPacket(target));
        }
    }

    private static float spiritualityMultiplier(LivingEntity entity) {
        float multiplier;
        if (entity != null && entity.level().dimension().equals(ModDimensions.SPIRIT_WORLD_DIMENSION_KEY)) multiplier = 10f;
        else if (entity != null && "darkness".equals(BeyonderData.getPathway(entity)) && BeyonderData.getSequence(entity) == 0) multiplier = 1.5f;
        else multiplier = Math.max(0f, 1f + 0.5f * SpiritualityTideAbility.tide());
        return multiplier * DefinitionRules.regenFactor(entity);
    }

    @SubscribeEvent
    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        // Drop per-entity caches of entities that are gone for good (killed / discarded mobs),
        // otherwise these maps grow for every beyonder mob that ever existed.
        Entity entity = event.getEntity();
        if(!(entity instanceof LivingEntity livingEntity) || entity instanceof Player) {
            return;
        }
        Entity.RemovalReason reason = entity.getRemovalReason();
        if(reason != null && reason.shouldDestroy()) {
            invalidateCache(livingEntity);
        }
    }

    private static int getWormRecoverTime(LivingEntity entity) {
        return switch (BeyonderData.getPathway(entity)) {
            case "fool" -> 20 * 60 * 5;
            default -> 20 * 30;
        };
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();

        if (player.level().isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        if(player.getY() < -200 && !VoidImmunityAbility.IMMUNE_ENTITIES.contains(player)) {
            player.kill();
        }

        if (BeyonderData.isBeyonder(player)) {
            // Regenerate Spirituality
            float amount = BeyonderData.getMaxSpirituality(BeyonderData.getPathway(player, true),
                    BeyonderData.getSequence(player, false, true), player) * 0.0006f * spiritualityMultiplier(player);

            var disabler = player.getData(ModAttachments.REGEN_DISABLER.get());
            if(disabler.isDisabled())
                amount /= 2;
            amount *= PetrifyStacks.regenFactor(player);
            amount *= KnowledgeAddictionAbility.regenFactor(player);
            amount *= MoonState.regenFactor(player);

            BeyonderData.incrementSpirituality(player, amount, player.tickCount % 10 == 0);

            // Slowly digest potion
            if(player.tickCount % 20 == 0) {
                BeyonderData.digest(player, 1 / (20 * 60 * 60f), true);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        PhysicalEnhancementsAbility.resetEnhancements(event.getEntity().getUUID(), event.getEntity(), true);
        invalidateCache(event.getEntity());
    }

    @SubscribeEvent
    public static void onEntityLeave(EntityLeaveLevelEvent event) {
        lastObserverSync.remove(event.getEntity().getUUID());
        if (event.getEntity() instanceof LivingEntity living && !(living instanceof Player)) invalidateCache(living);
    }

    private static void tickPassiveAbilities(LivingEntity entity) {
        if(entity.level().isClientSide) return;

        getApplicableAbilities(entity).forEach(abilityItem -> {
            abilityItem.tick(entity.level(), entity);
        });
    }

    private static void tickOnHold(LivingEntity entity, int tick) {
        if(entity instanceof ServerPlayer player) {
            AbilityWheelComponent component = player.getData(ModAttachments.ABILITY_WHEEL_COMPONENT);
            if(component.getSelectedAbility() < 0 || component.getSelectedAbility() >= component.getAbilities().size()) {
                return;
            }

            String abilityId = component.getAbilities().get(component.getSelectedAbility()).split(":")[0];
            Ability ability = LOTMCraft.abilityHandler.getById(abilityId);
            // only abilities that do something while held: the others sent a packet every 5 ticks that did nothing
            if(ability != null && ability.hasOnHold() && tick % ability.onHoldTickInverval == 0) {
                ability.onHold(player.serverLevel(), player);
                PacketHandler.sendToTrackingAndSelf(player, new SyncOnHoldAbilityPacket(player.getId(), abilityId));
            }
        }
    }

    @SubscribeEvent
    public static void disableRegen(LivingDamageEvent.Pre event) {
        var entity = event.getEntity();
        if(!BeyonderData.isBeyonder(entity)) return;
        if(de.jakob.lotm.beyonders.abilities.mother.passives.NaturesEmbodimentAbility.has(entity)) return;

        int duration = 10;

        if(BeyonderData.getPathway(entity).equals("mother")) duration = 2;

        entity.getData(ModAttachments.REGEN_DISABLER.get()).disableFor(duration);

        if (entity.hasEffect(MobEffects.REGENERATION)){
            entity.removeEffect(MobEffects.REGENERATION);
        }
    }
}