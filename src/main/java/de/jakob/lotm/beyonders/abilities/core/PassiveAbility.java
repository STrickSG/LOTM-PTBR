package de.jakob.lotm.beyonders.abilities.core;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.common.PathwayAuthority;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.beyonders.abilities.hanged_man.grazing.GrazingHandler;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.ImitationHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.ClientBeyonderCache;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public abstract class PassiveAbility {

    protected final Random random = new Random();
    private final String id;

    public boolean canBeImitated = true;

    // Separate caches per logical side: in singleplayer the client and the integrated server
    // share these objects (and the player UUID), and run on different threads.
    private final Map<UUID, Boolean> cached = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> clientCached = new ConcurrentHashMap<>();

    private Map<UUID, Boolean> cache(LivingEntity entity) {
        return entity.level().isClientSide ? clientCached : cached;
    }

    public PassiveAbility(String id) {
        this.id = id;
    }

    public abstract Map<String, Integer> getRequirements();

    public boolean meetsBloodlineRequirement(LivingEntity entity) {return true;}

    /**
     * Client-side variant keyed by UUID: called when new beyonder data arrives for a player,
     * so the passives shown/applied on the client follow a pathway or sequence change right away.
     */
    public static void invalidateClientCache(UUID uuid) {
        for (PassiveAbility ability : PassiveAbilityHandler.passiveAbilities) {
            ability.clientCached.remove(uuid);
        }
    }

    public boolean shouldApplyTo(LivingEntity entity) {
        if (!meetsBloodlineRequirement(entity)) return false;
        if (entity.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT).isSpecificAbilityDisabled(id)) return false;
        Boolean known = entity.tickCount % 20 != 0 ? cache(entity).get(entity.getUUID()) : null;
        if (known != null) {
            return known;
        }
        // getRequirements() builds a new map on every call, so fetch it once
        Map<String, Integer> requirements = getRequirements();
        if(
                entity instanceof Player player &&
                ControllingUtils.isControlling(player)
        ) {
            String pathway = ControllingUtils.getControlledPathway(player);
            int sequence = ControllingUtils.getControlledSequence(player);

            if(pathway != null) {
                if(requirements.containsKey(pathway)) {
                    Integer minSeq = requirements.get(pathway);
                    if (minSeq != null && sequence <= minSeq) {
                        cache(entity).put(entity.getUUID(), true);
                        return true;
                    }
                }
            }
            if(!ControllingUtils.canUseOwnAbilitiesWhileControlling(player)) {
                cache(entity).put(entity.getUUID(), false);
                return false;
            }
            if(this instanceof PhysicalEnhancementsAbility) {
                cache(entity).put(entity.getUUID(), false);
                return false;
            }
        }

        if (PathwayAuthority.blocked(entity, id)) {
            cache(entity).put(entity.getUUID(), false);
            return false;
        }
        Boolean shifted = PathwayAuthority.shiftedAccess(entity, id, requirements);
        if (shifted != null) {
            cache(entity).put(entity.getUUID(), shifted);
            return shifted;
        }

        String pathway = BeyonderData.getPathway(entity);
        int sequence = BeyonderData.getSequence(entity);

        if(requirements.containsKey(pathway)) {
            Integer minSeq = requirements.get(pathway);
            if (minSeq != null && sequence <= minSeq) {
                cache(entity).put(entity.getUUID(), true);
                return true;
            }
        }

        if (!(this instanceof PhysicalEnhancementsAbility)) {
            String[] history = BeyonderData.getPathwayHistory(entity);
            for (int i = sequence + 1; i < history.length; i++) {
                String histPathway = history[i];
                if (histPathway == null || histPathway.isEmpty()) continue;
                Integer minSeq = requirements.get(histPathway);
                if (minSeq != null && i <= minSeq) {
                    cache(entity).put(entity.getUUID(), true);
                    return true;
                }
            }
        }
        if (!(this instanceof PhysicalEnhancementsAbility) && BeyonderData.hasNonAdjAbility(entity, requirements)) {
            cache(entity).put(entity.getUUID(), true);
            return true;
        }

        if (GrazingHandler.grantsPassive(entity, this)
                || ImitationHandler.grantsPassive(entity, this)
                || de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteAbilityAccess.grantsPassive(entity, this)) {
            cache(entity).put(entity.getUUID(), true);
            return true;
        }

        cache(entity).put(entity.getUUID(), false);
        return false;
    }

    public void invalidateCache(LivingEntity entity) {
        cache(entity).remove(entity.getUUID());
    }

    /** Drops only this ability's cached shouldApplyTo result for the entity (both sides). */
    public void invalidateOwnCache(LivingEntity entity) {
        cached.remove(entity.getUUID());
        clientCached.remove(entity.getUUID());
    }

    public ResourceLocation getTexture() {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/abilities/passive/" + id + ".png");
    }

    public String getId() {
        return id;
    }

    /**
     * Gets called every 5 ticks from BeyonderDataTickHandler
     */
    public abstract void tick(Level level, LivingEntity entity);

    public void onPassiveAbilityGained(LivingEntity entity, ServerLevel serverLevel) {
    }

    public void onPassiveAbilityRemoved(LivingEntity entity, ServerLevel serverLevel) {

    }

    protected static int getColorForPathway(String pathway) {
        return BeyonderData.pathwayInfos.containsKey(pathway) ? BeyonderData.pathwayInfos.get(pathway).color() : 0xFFFFFF;
    }

    public MutableComponent getName() {
        return Component.translatable("ability.lotmcraft." + id).withStyle(ChatFormatting.BOLD);
    }

    public MutableComponent getDescription() {
        return Component.translatable("ability.lotmcraft." + id + ".description");
    }


}