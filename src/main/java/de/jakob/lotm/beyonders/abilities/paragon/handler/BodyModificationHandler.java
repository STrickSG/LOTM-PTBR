package de.jakob.lotm.beyonders.abilities.paragon.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class BodyModificationHandler {
    private static final float WARDING_FACTOR = 0.7f;
    private static final float MUTATION_FACTOR = 1.5f;
    private static final float DEGENERATION_PER_WEIGHT = 0.05f;
    private static final float MENTAL_RESISTANCE_FACTOR = 0.9f;
    private static final float AGELESS_FACTOR = 0.5f;
    private static final float FLIGHT_COST = 15f;
    private static final Set<UUID> propelling = ConcurrentHashMap.newKeySet();

    private record AttributeBonus(String modification, Holder<Attribute> attribute, String key, double amount, AttributeModifier.Operation operation) {
        ResourceLocation id() {
            return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "body_" + key);
        }
    }

    private static final List<AttributeBonus> BONUSES = List.of(
            new AttributeBonus("cognition_speed", Attributes.MOVEMENT_SPEED, "cognition_speed", 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
            new AttributeBonus("gigantification", Attributes.SCALE, "giant_scale", 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
            new AttributeBonus("gigantification", Attributes.ENTITY_INTERACTION_RANGE, "giant_entity_reach", 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
            new AttributeBonus("gigantification", Attributes.BLOCK_INTERACTION_RANGE, "giant_block_reach", 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
            new AttributeBonus("gigantification", Attributes.MAX_HEALTH, "giant_health", 10.0, AttributeModifier.Operation.ADD_VALUE),
            new AttributeBonus("muscle_microfilaments", Attributes.ATTACK_DAMAGE, "microfilaments", 2.0, AttributeModifier.Operation.ADD_VALUE),
            new AttributeBonus("armour_plates_iron", Attributes.ARMOR, "iron_plates", 15.0, AttributeModifier.Operation.ADD_VALUE),
            new AttributeBonus("armour_plates_diamond", Attributes.ARMOR, "diamond_plates", 20.0, AttributeModifier.Operation.ADD_VALUE),
            new AttributeBonus("armour_plates_diamond", Attributes.ARMOR_TOUGHNESS, "diamond_plates_toughness", 8.0, AttributeModifier.Operation.ADD_VALUE),
            new AttributeBonus("armour_plates_netherite", Attributes.ARMOR, "netherite_plates", 20.0, AttributeModifier.Operation.ADD_VALUE),
            new AttributeBonus("armour_plates_netherite", Attributes.ARMOR_TOUGHNESS, "netherite_plates_toughness", 12.0, AttributeModifier.Operation.ADD_VALUE),
            new AttributeBonus("armour_plates_netherite", Attributes.KNOCKBACK_RESISTANCE, "netherite_plates_knockback", 0.4, AttributeModifier.Operation.ADD_VALUE)
    );

    private BodyModificationHandler() {
    }

    public static float sanityDamageMultiplier(LivingEntity entity) {
        return BodyModifications.has(entity, "mental_resistance") ? MENTAL_RESISTANCE_FACTOR : 1f;
    }

    public static float agingMultiplier(LivingEntity entity) {
        return BodyModifications.has(entity, "ageless_vessel") ? AGELESS_FACTOR : 1f;
    }

    public static void onChanged(LivingEntity entity) {
        applyAttributes(entity);
        if (entity instanceof ServerPlayer player && !BodyModifications.has(player, "propulsion")) stopPropulsion(player);
    }

    public static void applyAttributes(LivingEntity entity) {
        for (AttributeBonus bonus : BONUSES) {
            AttributeInstance instance = entity.getAttribute(bonus.attribute());
            if (instance == null) continue;
            int count = BodyModifications.count(entity, bonus.modification());
            if (count > 0) {
                instance.addOrUpdateTransientModifier(new AttributeModifier(bonus.id(), bonus.amount() * count, bonus.operation()));
            }
            else if (instance.hasModifier(bonus.id())) {
                instance.removeModifier(bonus.id());
            }
        }
        if (entity.getHealth() > entity.getMaxHealth()) entity.setHealth(entity.getMaxHealth());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (propelling.contains(player.getUUID()) && player.getAbilities().flying) {
            player.serverLevel().sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(), player.getZ(), 2, 0.15, 0.05, 0.15, 0.01);
        }
        if (player.tickCount % 20 != 0) return;
        tickModifications(player);
        if (BodyModifications.has(player, "mechanical_stomach")) {
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(5f);
        }
        if (propelling.contains(player.getUUID())) {
            if (!BodyModifications.has(player, "propulsion") || (!player.isCreative() && BeyonderData.getSpirituality(player) < FLIGHT_COST)) stopPropulsion(player);
            else if (!player.isCreative()) BeyonderData.reduceSpirituality(player, FLIGHT_COST);
        }
    }

    private static void tickModifications(LivingEntity entity) {
        applyAttributes(entity);
        if (BodyModifications.has(entity, "artificial_gills")) entity.setAirSupply(entity.getMaxAirSupply());
        if (BodyModifications.has(entity, "ageless_vessel")) entity.removeEffect(MobEffects.WITHER);
        if (BodyModifications.has(entity, "cell_division")) entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, false, false, false));
        if (BodyModifications.has(entity, "liver_kidneys")) entity.removeEffect(MobEffects.POISON);
        if (BodyModifications.has(entity, "ocular_enhancement")) {
            entity.removeEffect(MobEffects.DARKNESS);
            entity.removeEffect(MobEffects.BLINDNESS);
        }
        if (BodyModifications.has(entity, "hormone_receptors")) entity.removeEffect(ModEffects.CONQUERED);
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || entity instanceof Player || entity.level().isClientSide()) return;
        if (entity.tickCount % 20 != 0 || !entity.hasData(ModAttachments.BODY_MODIFICATIONS) || BodyModifications.installed(entity).isEmpty()) return;
        tickModifications(entity);
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity player = event.getEntity();
        if (!player.hasData(ModAttachments.BODY_MODIFICATIONS)) return;
        DamageSource source = event.getSource();
        if (BodyModifications.has(player, "bone_density") && source.is(DamageTypeTags.IS_FALL)) {
            event.setCanceled(true);
            return;
        }
        if (BodyModifications.has(player, "lung_filters") && (source.is(ModDamageTypes.PLAGUE) || source.is(ModDamageTypes.FILTH))) {
            event.setCanceled(true);
            return;
        }
        if (BodyModifications.has(player, "hormone_receptors") && (source.is(ModDamageTypes.HORROR) || source.is(ModDamageTypes.AWE) || source.is(ModDamageTypes.PROVOCATION))) {
            event.setCanceled(true);
            return;
        }
        float amount = event.getAmount();
        if (BodyModifications.has(player, "element_resistant_skin") && source.is(ModDamageTypes.PHYSICAL)) amount *= WARDING_FACTOR;
        if (BodyModifications.has(player, "sanctified_warding") && source.is(ModDamageTypes.EVIL)) amount *= WARDING_FACTOR;
        if (BodyModifications.has(player, "accursed_warding") && source.is(ModDamageTypes.HOLY)) amount *= WARDING_FACTOR;
        if (BodyModifications.has(player, "liver_kidneys") && source.is(ModDamageTypes.NATURE)) amount *= WARDING_FACTOR;
        if (BodyModifications.has(player, "cell_division") && source.is(ModDamageTypes.MUTATION)) amount *= MUTATION_FACTOR;
        if (source.is(ModDamageTypes.DEGENERATION)) amount *= 1f + DEGENERATION_PER_WEIGHT * BodyModifications.weight(player);
        event.setAmount(amount);
    }

    public static void togglePropulsion(ServerPlayer player) {
        if (!BodyModifications.has(player, "propulsion")) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.body_modification.not_installed").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (propelling.contains(player.getUUID())) {
            stopPropulsion(player);
            return;
        }
        propelling.add(player.getUUID());
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    private static void stopPropulsion(ServerPlayer player) {
        if (!propelling.remove(player.getUUID())) return;
        if (player.isCreative() || player.isSpectator()) return;
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
    }
}
