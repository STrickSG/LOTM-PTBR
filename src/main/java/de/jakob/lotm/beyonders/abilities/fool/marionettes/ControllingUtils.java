package de.jakob.lotm.beyonders.abilities.fool.marionettes;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityWheelComponent;
import de.jakob.lotm.attachments.EntityControllingComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.abyss.AbyssSeeds.MaliceSeedAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.PhysicalEnhancementsAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonState;
import de.jakob.lotm.beyonders.abilities.paragon.handler.BodyModifications;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.beyonders.abilities.justiciar.LawAbility;
import de.jakob.lotm.entity.custom.ability_entities.ControlBodyDouble;
import de.jakob.lotm.events.BeyonderDataTickHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncControllingPacket;
import de.jakob.lotm.network.packets.toServer.RequestControllingSyncPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityBarHelper;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AbilityWheelHelper;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.shapeShifting.ShapeShiftingUtil;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.EventPriority;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class ControllingUtils {
    private static final Map<UUID, ControlBodyDouble> spiritBodies = new ConcurrentHashMap<>();

    public static boolean startControlling(ServerPlayer player, LivingEntity target, boolean keepOwnAbilities, boolean spawnOriginalBody) {
        if(target == null || !target.isAlive()) return false;

        if(target != player && MoonState.possessionImmune(target)) return false;

        if(target.level() != player.level()) {
            return false;
        }

        EntityControllingComponent component = player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);

        if(component.isControlling()) {
            return false;
        }

        ServerLevel level = player.serverLevel();

        component.captureAttributesFrom(player);

        PhysicalEnhancementsAbility.removeAllEnhancementsForEntity(player);

        ControlBodyDouble controlBodyDouble = ControlBodyDouble.create(level, player, !spawnOriginalBody);
        level.addFreshEntity(controlBodyDouble);
        component.setBodyDouble(controlBodyDouble);
        player.removeAllEffects();

        AllyUtil.makeAllies(player, controlBodyDouble, false);

        component.setControlling(true);
        component.setCanUseOwnAbilities(keepOwnAbilities);
        component.setControlledEntity(target);
        component.setControlledEntityPathway(BeyonderData.getPathway(target));
        component.setControlledEntitySequence(BeyonderData.getSequence(target));

        component.setActiveToggles(ToggleAbility.getActiveAbilitiesForEntity(player));
        ToggleAbility.cleanUp(player.serverLevel(), player);

        AbilityWheelComponent ownWheel = player.getData(ModAttachments.ABILITY_WHEEL_COMPONENT);
        component.setSavedWheel(ownWheel.copy());
        component.setAbilityWheelAbilities(ownWheel.getAbilities());
        component.setSelectedAbilityInWheel(ownWheel.getSelectedAbility());
        component.setAbilityBarAbilities(player.getData(ModAttachments.ABILITY_BAR_COMPONENT).getAbilities());

        ownWheel.copyFrom(target.getData(ModAttachments.ABILITY_WHEEL_COMPONENT));
        AbilityWheelHelper.syncToClient(player);
        AbilityBarHelper.setAbilities(player, target.getData(ModAttachments.ABILITY_BAR_COMPONENT).getAbilities());

        syncControllingData(player);

        ShapeShiftingUtil.shapeShift(player, target, false);
        player.teleportTo(level, target.getX(), target.getY(), target.getZ(), target.getYRot(), target.getXRot());

        copyAttributesAndHealthFrom(target, player);
        component.setSavedModifications(BodyModifications.installed(player));
        BodyModifications.setInstalled(player, target.hasData(ModAttachments.BODY_MODIFICATIONS) ? BodyModifications.installed(target) : Set.of());
        if (target instanceof ServerPlayer controlledPlayer) {
            EntityControllingComponent targetComponent = controlledPlayer.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
            targetComponent.setControlled(true);
            targetComponent.setControllingPlayerUUID(player.getUUID());
            controlledPlayer.setGameMode(GameType.SPECTATOR);
            controlledPlayer.setCamera(player);
        }
        else {
            // colono: fica "viajando" enquanto o corpo está com quem controla (sem o MineColonies criar outro igual)
            de.jakob.lotm.addons.colonies.ControlledCitizens.onStart(player, target);
            target.discard();
        }
        return true;
    }

    public static void copyAttributesAndHealthFrom(LivingEntity source, LivingEntity target) {
        for (Holder<Attribute> attributeHolder : BuiltInRegistries.ATTRIBUTE.asHolderIdMap()) {

            if (attributeHolder.is(Attributes.MOVEMENT_SPEED)) {
                continue;
            }

            AttributeInstance sourceInstance = source.getAttribute(attributeHolder);
            AttributeInstance targetInstance = target.getAttribute(attributeHolder);

            if (sourceInstance != null && targetInstance != null) {
                targetInstance.setBaseValue(sourceInstance.getBaseValue());

                // clear then copy all modifiers as well, to avoid health not updating and to avoid scheduling as well
                for (AttributeModifier modifier : targetInstance.getModifiers()) {
                    targetInstance.removeModifier(modifier);
                }

                for (AttributeModifier modifier : sourceInstance.getModifiers()) {
                    targetInstance.addTransientModifier(modifier);
                }
            }
        }

        PhysicalEnhancementsAbility.recalculateAllEnhancementsForEntity(target);
        PhysicalEnhancementsAbility.recalculateAllEnhancementsForEntity(source);


        float maxHealth = target.getMaxHealth();
        float sourceHealth = source.getHealth();
        target.setHealth(Math.min(sourceHealth, maxHealth));
    }

    // Client side: these methods are called by BeyonderData.getPathway/getSequence, including from
    // HUDs and renderers every frame. Each call used to send a sync request to the
    // server (and the server answered every one); now the request goes out at most once per second.
    private static volatile long lastControllingSyncRequest = 0;

    private static void requestControllingSync() {
        long now = System.currentTimeMillis();
        if (now - lastControllingSyncRequest < 1000) {
            return;
        }
        lastControllingSyncRequest = now;
        PacketHandler.sendToServer(new RequestControllingSyncPacket());
    }

    public static PathwayData currentlyControlling(Player player) {
        if(player.level().isClientSide()) {
            requestControllingSync();
        }
        EntityControllingComponent component = player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
        return new PathwayData(component.getControlledEntityPathway(), component.getControlledEntitySequence());
    }

    public static boolean isControlling(Player player) {
        if (player.level().isClientSide()) {
            requestControllingSync();
        }
        return player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT).isControlling();
    }

    public static int borrowedSequence(LivingEntity entity, Ability ability, int own) {
        if(!(entity instanceof Player player) || !isControlling(player)) return own;
        PathwayData data = currentlyControlling(player);
        Integer borrowed = ability.getRequirements().get(data.pathway());
        if(borrowed == null || borrowed < data.sequence()) return own;
        Integer ownLimit = ability.getRequirements().get(BeyonderData.getPathway(player));
        return canUseOwnAbilitiesWhileControlling(player) && ownLimit != null && ownLimit >= own ? own : data.sequence();
    }

    public static boolean canUseOwnAbilitiesWhileControlling(Player player) {
        if(player.level().isClientSide()) {
            requestControllingSync();
        }
        return player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT).isCanUseOwnAbilities();
    }

    public static void cancel(ServerPlayer player, float damage, boolean returnPreviousEntity, boolean killPreviousEntity) {
        if(player == null) return;

        EntityControllingComponent component = player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);

        if(!component.isControlling()) {
            return;
        }

        component.setControlling(false);

        ServerLevel level = player.serverLevel();

        if(returnPreviousEntity) {
            LivingEntity controlled = component.getControlledEntity();
            if(controlled != null) {
                controlled.setPos(player.position());
                if (controlled instanceof ServerPlayer controlledPlayer) {
                    EntityControllingComponent targetComponent = controlledPlayer.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
                    targetComponent.setControlled(false);
                    targetComponent.setControllingPlayerUUID(null);
                    controlledPlayer.setGameMode(GameType.SURVIVAL);
                    controlledPlayer.setCamera(controlledPlayer);
                    controlled.setHealth(Math.clamp(player.getHealth(), 1, controlled.getMaxHealth()));
                    if (killPreviousEntity) {controlled.hurt(controlled.damageSources().generic(), Float.MAX_VALUE);}
                }
                else {
                    controlled.unsetRemoved();
                    level.addFreshEntity(controlled);
                    controlled.setHealth(Math.clamp(player.getHealth(), 1, controlled.getMaxHealth()));
                    if (killPreviousEntity) {controlled.hurt(controlled.damageSources().generic(), Float.MAX_VALUE);}
                }
                MaliceSeedAbility.cleanupTakeover(player);
                if (component.getSavedModifications() != null) BodyModifications.setInstalled(controlled, BodyModifications.installed(player));
                controlled.getData(ModAttachments.ABILITY_WHEEL_COMPONENT).copyFrom(player.getData(ModAttachments.ABILITY_WHEEL_COMPONENT));
                AbilityBarHelper.setAbilities(controlled, player.getData(ModAttachments.ABILITY_BAR_COMPONENT).getAbilities());
            }
        }

        restoreModifications(player, component);
        ShapeShiftingUtil.resetShape(player);
        BeyonderDataTickHandler.invalidateCache(player);
        PhysicalEnhancementsAbility.removeAllEnhancementsForEntity(player);

        ControlBodyDouble controlBodyDouble = component.getBodyDouble();
        if(controlBodyDouble == null || !controlBodyDouble.isAlive()) {
            component.restoreAttributesTo(player);
        }
        else {
            copyAttributesAndHealthFrom(controlBodyDouble, player);
            controlBodyDouble.reapplyHeldEffectsTo(player);

            if(!controlBodyDouble.renderInvisible()) {
                ServerLevel returnLevel = (ServerLevel) controlBodyDouble.level(); // Should always be the same level but just to be sure

                player.teleportTo(returnLevel, controlBodyDouble.getX(), controlBodyDouble.getY(), controlBodyDouble.getZ(), Set.of(), controlBodyDouble.getYRot(), controlBodyDouble.getXRot());
                if(damage > 0) {
                    player.hurt(player.damageSources().generic(), damage);
                }
            }

            player.resetFallDistance();
            player.setDeltaMovement(0, 0, 0);
            player.hurtMarked = true;
            AllyUtil.removeAllies(player, controlBodyDouble, false);
            controlBodyDouble.discard();
        }

        AbilityBarHelper.setAbilities(player, component.getAbilityBarAbilities());
        AbilityWheelComponent savedWheel = component.getSavedWheel();
        if (savedWheel != null) {
            player.getData(ModAttachments.ABILITY_WHEEL_COMPONENT).copyFrom(savedWheel);
            AbilityWheelHelper.syncToClient(player);
        } else {
            AbilityWheelHelper.setAbilities(player, component.getAbilityWheelAbilities());
            AbilityWheelHelper.setSelectedAbility(player, component.getSelectedAbilityInWheel());
        }

        PhysicalEnhancementsAbility.resetEnhancements(player.getUUID(), player, false);
        PhysicalEnhancementsAbility.recalculateAllEnhancementsForEntity(player);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());

        component.getActiveToggles().forEach(toggle -> toggle.useAbility(level, player));

        component.reset();

        // Tell the client right away that the control ended (it used to find out only through the constant requests)
        syncControllingData(player);
        de.jakob.lotm.addons.colonies.ControlledCitizens.onStop(player);
    }

    public static void syncControllingData(ServerPlayer player) {
        PacketHandler.sendToPlayer(player, new SyncControllingPacket(
                isControlling(player),
                currentlyControlling(player).pathway(),
                currentlyControlling(player).sequence(),
                canUseOwnAbilitiesWhileControlling(player)
        ));
    }

    public static String getControlledPathway(Player player) {
        return player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT).getControlledEntityPathway();
    }

    public static int getControlledSequence(Player player) {
        return player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT).getControlledEntitySequence();
    }

    public static void handleRejoin(ServerPlayer player) {
        EntityControllingComponent controllingComponent = player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
        if(!controllingComponent.isControlling()) return;

        controllingComponent.restoreAttributesTo(player);
        restoreModifications(player, controllingComponent);
        controllingComponent.setControlling(false);
    }

    private static void restoreModifications(ServerPlayer player, EntityControllingComponent component) {
        Set<String> saved = component.getSavedModifications();
        if (saved == null) return;
        BodyModifications.setInstalled(player, saved);
        component.setSavedModifications(null);
    }

    public record PathwayData(@NonNull String pathway, int sequence) {}

    @SubscribeEvent
    public static void onDimensionChange(EntityTravelToDimensionEvent event) {
        if (!(event.getEntity() instanceof Player player) || !isControlling(player)) return;
        if (de.jakob.lotm.beyonders.abilities.demoness.MirrorProjectionAbility.isProjecting(player)
                && (event.getDimension().equals(ModDimensions.MIRROR_WORLD_DIMENSION_KEY) || player.level().dimension().equals(ModDimensions.MIRROR_WORLD_DIMENSION_KEY))) return;
        if (getManipulationDistance(BeyonderData.getSequence(player, false, true)) < 0 && BeyonderData.getPathway(player, true).equals("fool")) {
            if (event.getDimension().equals(Level.NETHER) ||
                    event.getDimension().equals(Level.END) ||
                    event.getDimension().equals(ModDimensions.SPIRIT_WORLD_DIMENSION_KEY)) return;
        }
        if (event.getDimension().equals(Level.OVERWORLD) ||
                event.getDimension().equals(ModDimensions.HISTORICAL_VOID_DIMENSION_KEY) ||
                event.getDimension().equals(ModDimensions.DREAM_MAZE_DIMENSION_KEY)) return;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if(!(event.getEntity() instanceof ServerPlayer player)) return;
        if(event.getAmount() < player.getHealth()) return;
        if(isControlling(player)) {
            event.setCanceled(true);
            cancel(player, 0, true, true);
            if(player.level().dimension().equals(ModDimensions.HISTORICAL_VOID_DIMENSION_KEY)) {
                AbilityUtil.sealAllTargetAbilities(player, player, "miracle_of_resurrection", 20 * 60 * 10);
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer controlledPlayer)) {return;}
        if (LawAbility.SOLACE_KILLED.contains(controlledPlayer.getUUID())) return;
        EntityControllingComponent component = controlledPlayer.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
        if (!component.isControlled()) {return;}
        ServerPlayer owner = getPlayerByUUID(component.getControllingPlayerUUID());
        component.setControlled(false);
        component.setControllingPlayerUUID(null);
        if (owner != null) {cancel(owner, 0, false, false);}
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if(!(event.getEntity() instanceof ServerPlayer player)) return;

        if(!isControlling(player)) return;
        //System.out.println("Pathway: " + BeyonderData.getPathway(player) + " - Sequence" + BeyonderData.getSequence(player) + " - Controlled Sequence: " + getControlledSequence(player));
        EntityControllingComponent component = player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
        if(component.bodyDouble == null) return;
        if(component.bodyDouble.level() != player.level() || !component.bodyDouble.isAlive()) return;
        // Error worm avatars can be controlled from anywhere
        if(de.jakob.lotm.beyonders.abilities.error.parasitism.AvatarManager.isControllingAvatar(player)) return;

        boolean projection = de.jakob.lotm.beyonders.abilities.demoness.MirrorProjectionAbility.isProjecting(player);
        int maxDistance = projection ? de.jakob.lotm.beyonders.abilities.demoness.MirrorProjectionAbility.RANGE / 5 : getManipulationDistance(BeyonderData.getSequence(player, false, true));
        if (maxDistance < 0) return;
        if(player.distanceTo(component.bodyDouble) > maxDistance * 5) {
            cancel(player, 0, true, false);
        }
    }

    private static int getManipulationDistance(int sequence) {
        return switch (sequence) {
            default -> 7;
            case 4 -> 75;
            case 3 -> 200;
            case 2 -> 500;
            case 1, 0 -> -1;
        };
    }
    @SubscribeEvent
    public static void onControlledPlayerTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer controlledPlayer)) {return;}
        EntityControllingComponent data = controlledPlayer.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
        if (!data.isControlled()) {return;}
        ServerPlayer owner = getPlayerByUUID(data.getControllingPlayerUUID());
        if (owner != null && owner.isAlive()) {
            controlledPlayer.setGameMode(GameType.SPECTATOR);
            controlledPlayer.setCamera(owner);
        }
        else {
            controlledPlayer.setGameMode(GameType.SURVIVAL);
            controlledPlayer.setCamera(controlledPlayer);
        }
    }
    private static ServerPlayer getPlayerByUUID(UUID uuid) {
        if (uuid == null) {
            return null;
        }
        var server = ServerLifecycleHooks.getCurrentServer();
        return server != null ? server.getPlayerList().getPlayer(uuid) : null;
    }
    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {return;}
        EntityControllingComponent component = player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
        if (component.isControlling()) {
            cancel(player, 0, true, false);
            return;
        }
        if (component.isControlled()) {
            ServerPlayer owner = getPlayerByUUID(component.getControllingPlayerUUID());
            if (owner != null) {cancel(owner, 0, false, false);}
            component.setControlled(false);
            component.setControllingPlayerUUID(null);
        }
    }
    public static void addTemporaryAbility(ServerPlayer player, String abilityId) {
        EntityControllingComponent component =
                player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);

        if (!component.isControlling()) {
            return;
        }

        ArrayList<String> abilities = new ArrayList<>(
                player.getData(ModAttachments.ABILITY_WHEEL_COMPONENT).getAbilities()
        );

        if (!abilities.contains(abilityId)) {
            abilities.add(abilityId);
            AbilityWheelHelper.setAbilities(player, abilities);
        }
    }

    public static void removeTemporaryAbility(ServerPlayer player, String abilityId) {
        EntityControllingComponent component =
                player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);

        if (!component.isControlling()) {
            return;
        }

        ArrayList<String> abilities = new ArrayList<>(
                player.getData(ModAttachments.ABILITY_WHEEL_COMPONENT).getAbilities()
        );

        if (abilities.remove(abilityId)) {
            AbilityWheelHelper.setAbilities(player, abilities);
        }
    }
    public static void setAllowedAbilitiesWhileControlling(ServerPlayer player, Collection<String> abilities) {
        EntityControllingComponent component = player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
        if (!component.isControlling()) {return;}
        component.setAllowedAbilitiesWhileControlling(abilities);
    }
    public static boolean canUseAbilityWhileControlling(Player player, String abilityId) {
        EntityControllingComponent component = player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
        if (!component.isControlling()) {return true;}
        if (component.isCanUseOwnAbilities()) {return true;}
        return component.getAllowedAbilitiesWhileControlling().contains(abilityId);
    }
    public static boolean isAbilityAllowedWhileControlling(Player player, String abilityId) {
        EntityControllingComponent component = player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
        return component.getAllowedAbilitiesWhileControlling().contains(abilityId);
    }
    private static final java.util.Map<UUID, GameType> spiritModes = new java.util.concurrent.ConcurrentHashMap<>();

    public static boolean startSpiritProjection(ServerPlayer caster, LivingEntity viewTarget) {
        if (spiritBodies.containsKey(caster.getUUID())) return false;
        if (!(caster.level() instanceof ServerLevel level)) return false;

        ControlBodyDouble spiritBody = ControlBodyDouble.create(level, caster, false);
        spiritBody.setPos(caster.getX(), caster.getY(), caster.getZ());
        spiritBody.setYRot(caster.getYRot());
        spiritBody.setXRot(caster.getXRot());
        level.addFreshEntity(spiritBody);

        spiritBodies.put(caster.getUUID(), spiritBody);
        spiritModes.put(caster.getUUID(), caster.gameMode.getGameModeForPlayer());
        caster.setGameMode(GameType.SPECTATOR);
        caster.setCamera(viewTarget);
        return true;
    }
    public static void endSpiritProjection(ServerPlayer caster) {
        endSpiritProjection(caster, true);
    }

    public static void endSpiritProjection(ServerPlayer caster, boolean returnToSpiritBody) {
        ControlBodyDouble spiritBody = spiritBodies.remove(caster.getUUID());
        GameType previous = spiritModes.remove(caster.getUUID());
        // nothing to end: never touch the game mode (the return-to-body key used to put creative players in survival)
        if (spiritBody == null && previous == null) return;
        GameType restore = previous == null || previous == GameType.SPECTATOR ? GameType.SURVIVAL : previous;

        if (spiritBody != null && spiritBody.isAlive()) {
            ServerLevel level = (ServerLevel) spiritBody.level();

            caster.setGameMode(restore);

            if (returnToSpiritBody && caster.level() == level) {
                caster.teleportTo(level, spiritBody.getX(), spiritBody.getY(), spiritBody.getZ(),
                        Set.of(), spiritBody.getYRot(), spiritBody.getXRot());
            }

            caster.setDeltaMovement(0, 0, 0);
            spiritBody.discard();
        } else {
            caster.setGameMode(restore);
        }

        caster.setCamera(caster);
    }

    public static boolean isProjecting(ServerPlayer caster) {
        return spiritBodies.containsKey(caster.getUUID());
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onSpiritBodyDamaged(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ControlBodyDouble body)) return;
        UUID casterUUID = null;
        for (Map.Entry<UUID, ControlBodyDouble> entry : spiritBodies.entrySet()) {
            if (entry.getValue() == body) {
                casterUUID = entry.getKey();
                break;
            }
        }
        if (casterUUID == null) return;
        event.setCanceled(true);
        ServerPlayer caster = getPlayerByUUID(casterUUID);
        if (caster == null) return;
        if (MaliceSeedAbility.getSpeakAsHost(casterUUID) != null) MaliceSeedAbility.endSpeakAs(caster);
        else endSpiritProjection(caster);
    }
}
