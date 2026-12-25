package de.jakob.lotm.beyonders.abilities.common;

import net.minecraft.network.chat.Component;
import de.jakob.lotm.util.PlayableMythicalCreatures;
import net.minecraft.sounds.SoundEvents;

import de.jakob.lotm.util.scheduling.ServerScheduler;

import de.jakob.lotm.util.helper.FxHandler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.hermit.high.HermitForm;
import de.jakob.lotm.beyonders.abilities.hermit.high.HermitHigh;
import de.jakob.lotm.beyonders.abilities.twilight_giant.SilverRapierAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.SoothsayerMythic;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryHandler;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryLoosingControlHandler;
import de.jakob.lotm.beyonders.abilities.white_tower.SelfSealAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.LightningEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.shapeShifting.ShapeShiftingUtil;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;

import java.util.HashMap;
import java.util.List;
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
            "hermit", 3.2f,
            "sun", 6.59f,
            "visionary", 20.41f,
            "wheel_of_fortune", 0.37f);
    private static final ResourceLocation FORM_MOBILITY = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mythical_creature_form_mobility");

    public static float growth(int sequence) {
        return Mth.lerp(Mth.clamp(sequence, 0, 4) / 4f, 1f, 0.6f);
    }

    public static double formScale(String form, LivingEntity entity) {
        Float height = FORM_HEIGHTS.get(form);
        double full = height == null ? 2.9 : Math.min(2.9, Math.max(1.0, height / 1.8));
        return Math.max(1.0, full * growth(BeyonderData.getSequence(entity))) - 1.0;
    }

    public static void addMobility(LivingEntity entity, String form) {
        Float height = FORM_HEIGHTS.get(form);
        if (height == null) return;
        float step = Math.max(0.6f, height * growth(BeyonderData.getSequence(entity)) * 0.25f);
        float ratio = step / 0.6f;
        float jump = 0.42f * (float) Math.sqrt(ratio);
        mobility(entity, Attributes.STEP_HEIGHT, step - 0.6f, AttributeModifier.Operation.ADD_VALUE);
        mobility(entity, Attributes.JUMP_STRENGTH, jump - 0.42f, AttributeModifier.Operation.ADD_VALUE);
        mobility(entity, Attributes.BLOCK_INTERACTION_RANGE, Math.min(12.0, 4.5 * ratio) - 4.5, AttributeModifier.Operation.ADD_VALUE);
        mobility(entity, Attributes.ENTITY_INTERACTION_RANGE, Math.min(12f, 3f * ratio) - 3f, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void mobility(LivingEntity entity, Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(FORM_MOBILITY);
        instance.addTransientModifier(new AttributeModifier(FORM_MOBILITY, amount, operation));
    }

    public static void removeMobility(LivingEntity entity) {
        for (Holder<Attribute> attribute : List.of(Attributes.STEP_HEIGHT, Attributes.JUMP_STRENGTH,
                Attributes.BLOCK_INTERACTION_RANGE, Attributes.ENTITY_INTERACTION_RANGE)) {
            AttributeInstance instance = entity.getAttribute(attribute);
            if (instance != null) instance.removeModifier(FORM_MOBILITY);
        }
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
        if(seq > 2 && !PlayableMythicalCreatures.isMythical(entity) && !HermitHigh.has(entity, HermitHigh.State.SAFE_FORM)
                && !PlayableMythicalCreatures.isMythical(entity) && !SelfSealAbility.sealed(entity)){
            var sanity = entity.getData(ModAttachments.SANITY_COMPONENT.get());
            sanity.setSanityAndSync(Math.max(0.0f, sanity.getSanity() - (seq == 4 ? 0.03f : 0.01f)), entity);
        }

        int range = 100;

        // Make all entities lower than you loose control when seeing you
        AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), range).forEach(e -> {
                    if (!looksAt(e, entity, range)) {
                        return;
                    }

                    if (!entity.getData(ModAttachments.ALLY_COMPONENT.get()).isAlly(e.getUUID())) {
                        int entitySeq = BeyonderData.getSequence(entity);

                        if(!VisionaryHandler.isInvisible(entity) && ! entity.hasEffect(MobEffects.INVISIBILITY)) {
                            if(entitySeq < BeyonderData.getSequence(e) && !SilverRapierAbility.isRapier(e)) {
                                e.getData(ModAttachments.SANITY_COMPONENT.get()).decreaseSanityWithSequenceDifference(
                                        getAmount(entitySeq), e,
                                        BeyonderData.getSequence(e), entitySeq);

                                VisionaryLoosingControlHandler.applyEffect(entity, e, this);
                            }
                        }

                        doPathRelatedEffect(BeyonderData.getPathway(entity), level, entity, e);
                    }
        });

        if ("hermit".equals(BeyonderData.getPathway(entity))) {
            HermitForm.tick(serverLevel, entity, seq);
        }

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
        if (entity.tickCount % 20 == 0) resize(entity, transformationComponent.getAdditionalData());
    }

    private static void resize(LivingEntity entity, String form) {
        AttributeInstance scaleAttribute = entity.getAttribute(Attributes.SCALE);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mythical_creature_form");
        double scale = formScale(BeyonderData.getPathway(entity), entity);
        if (scaleAttribute == null || scaleAttribute.getModifier(id) == null || scaleAttribute.getModifier(id).amount() == scale) return;
        scaleAttribute.removeModifier(id);
        scaleAttribute.addTransientModifier(new AttributeModifier(id, scale, AttributeModifier.Operation.ADD_VALUE));
        addMobility(entity, form);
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

        if(entity instanceof ServerPlayer player && !player.getData(ModAttachments.SHAPE_SHIFT).getShape().isEmpty()) {
            ShapeShiftingUtil.resetShape(player);
        }

        AttributeInstance scaleAttribute = entity.getAttribute(Attributes.SCALE);
        if(scaleAttribute != null) {
            scaleAttribute.addTransientModifier(new AttributeModifier(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mythical_creature_form"), formScale(BeyonderData.getPathway(entity), entity), AttributeModifier.Operation.ADD_VALUE));
        }

        BeyonderData.addModifier(entity, "mythical_creature_form", getAmplifier(BeyonderData.getSequence(entity)));

        TransformationComponent transformationComponent = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        transformationComponent.setTransformedAndSync(true, entity);
        transformationComponent.setTransformationIndexAndSync(TransformationComponent.TransformationType.MYTHICAL_CREATURE, entity);
        String additionalData = BeyonderData.getPathway(entity);
        if(additionalData.equals("door") && BeyonderData.getSequence(entity) <= 2) {
            additionalData = "door_high";
        }
        if(additionalData.equals("hermit") && BeyonderData.getSequence(entity) <= 2) {
            additionalData = "hermit_high";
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
        WhiteTowerUtil.formLossOfControl(entity);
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

    private static boolean looksAt(LivingEntity viewer, LivingEntity owner, int range) {
        if (viewer instanceof Mob mob && mob.getTarget() == owner) return true;
        Vec3 eye = viewer.getEyePosition();
        Vec3 to = owner.getBoundingBox().getCenter().subtract(eye);
        double along = to.dot(viewer.getLookAngle());
        if (along <= 0 || along > range) return false;
        double reach = 5f + owner.getBbWidth() / 2f + owner.getBbHeight() / 2f;
        if (to.lengthSqr() - along * along > reach * reach) return false;
        return viewer.hasLineOfSight(owner);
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
