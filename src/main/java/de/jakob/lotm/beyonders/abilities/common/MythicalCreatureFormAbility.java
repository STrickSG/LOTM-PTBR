package de.jakob.lotm.beyonders.abilities.common;

import net.minecraft.network.chat.Component;
import de.jakob.lotm.util.PlayableMythicalCreatures;
import net.minecraft.sounds.SoundEvents;

import de.jakob.lotm.util.scheduling.ServerScheduler;

import de.jakob.lotm.util.helper.FxHandler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.SoothsayerMythic;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryHandler;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryLoosingControlHandler;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.LightningEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MythicalCreatureFormAbility extends ToggleAbility {

    private static final HashMap<UUID, Double> previousScale = new HashMap<>();
    private static final Map<String, Float> FORM_HEIGHTS = Map.of(
            "darkness", 4.52f,
            "death", 3.42f,
            "demoness", 3.45f,
            "error", 4.83f,
            "fool", 2.62f,
            "sun", 6.59f,
            "visionary", 20.41f,
            "wheel_of_fortune", 0.37f);
    private static final ResourceLocation FORM_MOBILITY = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mythical_creature_form_mobility");

    private static double formScale(String form) {
        Float height = FORM_HEIGHTS.get(form);
        if (height == null) return 1.9;
        return Math.min(2.9, Math.max(1.0, height / 1.8)) - 1.0;
    }

    private static void addMobility(LivingEntity entity, String form) {
        Float height = FORM_HEIGHTS.get(form);
        if (height == null) return;
        float step = Math.max(0.6f, height * 0.25f);
        float jump = 0.42f * (float) Math.sqrt(Math.max(1.25f, height * 0.3f) / 1.25f);
        AttributeInstance stepAttribute = entity.getAttribute(Attributes.STEP_HEIGHT);
        if (stepAttribute != null) {
            stepAttribute.removeModifier(FORM_MOBILITY);
            stepAttribute.addTransientModifier(new AttributeModifier(FORM_MOBILITY, step - 0.6f, AttributeModifier.Operation.ADD_VALUE));
        }
        AttributeInstance jumpAttribute = entity.getAttribute(Attributes.JUMP_STRENGTH);
        if (jumpAttribute != null) {
            jumpAttribute.removeModifier(FORM_MOBILITY);
            jumpAttribute.addTransientModifier(new AttributeModifier(FORM_MOBILITY, jump - 0.42f, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void removeMobility(LivingEntity entity) {
        AttributeInstance stepAttribute = entity.getAttribute(Attributes.STEP_HEIGHT);
        if (stepAttribute != null) stepAttribute.removeModifier(FORM_MOBILITY);
        AttributeInstance jumpAttribute = entity.getAttribute(Attributes.JUMP_STRENGTH);
        if (jumpAttribute != null) jumpAttribute.removeModifier(FORM_MOBILITY);
    }

    public MythicalCreatureFormAbility(String id) {
        super(id);
        hasOptimalDistance = false;

        this.canBeCopied = false;
        this.cannotBeStolen = true;
        this.canBeReplicated = false;
        this.canBeUsedInArtifact = false;
        this.canAlwaysBeUsed = true;
        this.doesNotIncreaseDigestion = true;
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if(!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        int seq = BeyonderData.getSequence(entity);
        if(seq > 2 && !PlayableMythicalCreatures.isMythical(entity)){
            var sanity = entity.getData(ModAttachments.SANITY_COMPONENT.get());
            sanity.setSanityAndSync(Math.max(0.0f, sanity.getSanity() - (seq == 4 ? 0.03f : 0.01f)), entity);
        }

        int range = 100;

        // Make all entities lower than you loose control when seeing you
        AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), range).forEach(e -> {
                    if (AbilityUtil.getTargetEntity(e, range, 5f) != entity) {
                        return;
                    }

                    if (!entity.getData(ModAttachments.ALLY_COMPONENT.get()).isAlly(e.getUUID())) {
                        int entitySeq = BeyonderData.getSequence(entity);

                        if(!VisionaryHandler.isInvisible(entity) && ! entity.hasEffect(MobEffects.INVISIBILITY)) {
                            if(entitySeq < BeyonderData.getSequence(e)) {
                                e.getData(ModAttachments.SANITY_COMPONENT.get()).decreaseSanityWithSequenceDifference(
                                        getAmount(entitySeq), e,
                                        BeyonderData.getSequence(e), entitySeq);

                                VisionaryLoosingControlHandler.applyEffect(entity, e, this);
                            }
                        }

                        doPathRelatedEffect(BeyonderData.getPathway(entity), level, entity, e);
                    }
        });

        if ("sun".equals(BeyonderData.getPathway(entity)) && entity.tickCount % 10 < tickRate) {
            de.jakob.lotm.beyonders.abilities.sun.SolarRadiance.pulse(serverLevel, entity, entity.getBoundingBox().getCenter(),
                    de.jakob.lotm.beyonders.abilities.sun.SolarRadiance.Tier.forSequence(seq), seq, 1f,
                    !de.jakob.lotm.beyonders.abilities.sun.SunbirdRestraintAbility.isRestrained(entity));
        }

        TransformationComponent transformationComponent = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        if (!transformationComponent.isTransformed() || transformationComponent.getTransformationIndex() != TransformationComponent.TransformationType.MYTHICAL_CREATURE.getIndex()) {
            cancel((ServerLevel) level, entity);
            return;
        }
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(!level.isClientSide && isActiveForEntity(entity) && PlayableMythicalCreatures.formLocked(entity)) {
            AbilityUtil.sendActionBar(entity, Component.translatable("lotmcraft.mythical_creature.form_locked").withColor(0xFF5555));
            return;
        }
        super.onAbilityUse(level, entity);
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if(!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        AttributeInstance scaleAttribute = entity.getAttribute(Attributes.SCALE);
        if(scaleAttribute != null) {
            scaleAttribute.addTransientModifier(new AttributeModifier(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mythical_creature_form"), formScale(BeyonderData.getPathway(entity)), AttributeModifier.Operation.ADD_VALUE));
        }

        BeyonderData.addModifier(entity, "mythical_creature_form", getAmplifier(BeyonderData.getSequence(entity)));

        TransformationComponent transformationComponent = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        transformationComponent.setTransformedAndSync(true, entity);
        transformationComponent.setTransformationIndexAndSync(TransformationComponent.TransformationType.MYTHICAL_CREATURE, entity);
        String additionalData = BeyonderData.getPathway(entity);
        if(additionalData.equals("door") && BeyonderData.getSequence(entity) <= 2) {
            additionalData = "door_high";
        }
        transformationComponent.setAdditionalDataAndSync(additionalData, entity);
        addMobility(entity, additionalData);

        String pathway = BeyonderData.getPathway(entity);
        String fx = BeyonderData.pathways.contains(pathway) ? "mythical_form_" + pathway : "mythical_form_fool";
        FxHandler.play(serverLevel, fx, entity.position().add(0, 0.05, 0), 2.0);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, entity.getSoundSource(), 1.2f, 0.8f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), entity.getSoundSource(), 1.0f, 0.6f);

        SoothsayerMythic.onFormStart(serverLevel, entity);

        if(additionalData.equals("visionary") || additionalData.equals("sun") || additionalData.equals("death") || additionalData.equals("wheel_of_fortune")) {
            if(entity instanceof Player player) {
                player.getAbilities().mayfly = true;
                player.getAbilities().flying = true;
                player.getAbilities().setFlyingSpeed(.25f);
                player.onUpdateAbilities();
            }
        }
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if(!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        AttributeInstance scaleAttribute = entity.getAttribute(Attributes.SCALE);
        if(scaleAttribute != null) {
            scaleAttribute.removeModifier(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mythical_creature_form"));
        }

        BeyonderData.removeModifier(entity, "mythical_creature_form");
        removeMobility(entity);
        SoothsayerMythic.onFormStop(entity);

        TransformationComponent transformationComponent = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        if(transformationComponent.isTransformed() && transformationComponent.getTransformationIndex() == TransformationComponent.TransformationType.MYTHICAL_CREATURE.getIndex()) {
            transformationComponent.setTransformedAndSync(false, entity);
        }

        if(entity instanceof Player player) {
            if(!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
            }
            player.getAbilities().setFlyingSpeed(.05f);
            player.onUpdateAbilities();
        }
    }

    @SubscribeEvent
    public static void onDimensionChange(EntityTravelToDimensionEvent event) {
        if(!(event.getEntity() instanceof LivingEntity livingEntity)) return;
        if(!(event.getEntity().level() instanceof ServerLevel serverLevel)) return;

        MythicalCreatureFormAbility ability = ((MythicalCreatureFormAbility) LOTMCraft.abilityHandler.getById("mythical_creature_form_ability"));
        if(!ability.isActiveForEntity(livingEntity)) return;

        ability.cancel(serverLevel, livingEntity);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        Map<String, Integer> reqs = new HashMap();

        for(String pathway : BeyonderData.pathways) {
            reqs.put(pathway, 4);
        }
        return reqs;
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    private void doPathRelatedEffect(String pathway, Level level, LivingEntity entity, LivingEntity e){
        switch (pathway){
            case "tyrant":
                if(random.nextInt(6) == 0) {
                    LightningEntity lightning = new LightningEntity(level, entity, e.position(), 50, 6, 13, false, 0, 200, 0x11A8DD);
                    level.addFreshEntity(lightning);
                }
                break;

            default:
                break;
        }
    }

    private float getAmount(int seq){
        return switch (seq){
          case 4 -> 0.04168f;
          case 3 -> 0.06168f;
          case 2 -> 0.09168f;
          case 1 -> 0.12168f;
          case 0 -> 0.19f;
          default -> 0f;
        };
    }

    private float getAmplifier(int seq){
        return switch (seq){
            case 4 -> 1.1f;
            case 3 -> 1.15f;
            case 2 -> 1.2f;
            case 1 -> 1.25f;
            case 0 -> 1.35f;
            default -> 1f;
        };
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        if(BeyonderData.getSequence(entity) > 2 && entity.getHealth() > entity.getMaxHealth() * 0.2) {
            return false;
        }
        return super.shouldUseAbility(entity);
    }
}
