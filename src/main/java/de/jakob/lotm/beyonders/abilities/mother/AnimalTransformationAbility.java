package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AnimalTransformationAbility extends ToggleAbility {
    public static final String ID = "animal_transformation_ability";
    private static final ResourceLocation FORM = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mother_bear_form");

    private record Boost(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {}

    private static final List<Boost> BOOSTS = List.of(
            new Boost(Attributes.SCALE, 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
            new Boost(Attributes.MAX_HEALTH, 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
            new Boost(Attributes.ARMOR, 8, AttributeModifier.Operation.ADD_VALUE),
            new Boost(Attributes.ARMOR_TOUGHNESS, 4, AttributeModifier.Operation.ADD_VALUE),
            new Boost(Attributes.KNOCKBACK_RESISTANCE, 0.6, AttributeModifier.Operation.ADD_VALUE),
            new Boost(Attributes.ENTITY_INTERACTION_RANGE, 1.5, AttributeModifier.Operation.ADD_VALUE),
            new Boost(Attributes.STEP_HEIGHT, 0.6, AttributeModifier.Operation.ADD_VALUE)
    );

    public AnimalTransformationAbility(String id) {
        super(id);
        tickRate = 5;
        canBeUsedByNPC = false;
        canBeCopied = false;
        hasOptimalDistance = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 6;
    }

    public static boolean isBear(LivingEntity entity) {
        TransformationComponent component = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        return component.isTransformed() && component.getTransformationIndex() == TransformationComponent.TransformationType.BEAR.getIndex();
    }

    public static float clawDamage(LivingEntity entity) {
        Ability ability = LOTMCraft.abilityHandler.getById(ID);
        int seq = ability != null ? AbilityUtil.getSeqWithArt(entity, ability) : BeyonderData.getSequence(entity);
        return (9f + Math.max(0, 5 - seq) * 2.5f) * (float) BeyonderData.getMultiplier(entity);
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        TransformationComponent component = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        component.setTransformationIndexAndSync(TransformationComponent.TransformationType.BEAR, entity);
        component.setTransformedAndSync(true, entity);

        float health = entity.getHealth() / entity.getMaxHealth();
        for (Boost boost : BOOSTS) {
            AttributeInstance instance = entity.getAttribute(boost.attribute());
            if (instance == null) continue;
            instance.removeModifier(FORM);
            instance.addTransientModifier(new AttributeModifier(FORM, boost.amount(), boost.operation()));
        }
        entity.setHealth(health * entity.getMaxHealth());

        FxHandler.play(serverLevel, "bear_transform", entity.position().add(0, 0.05, 0), 1.6);
        level.playSound(null, entity.blockPosition(), SoundEvents.POLAR_BEAR_WARNING, SoundSource.PLAYERS, 1.6f, 0.6f);
        level.playSound(null, entity.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.7f, 1.2f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !BeyonderData.isGriefingEnabled(entity)) return;
        AABB box = entity.getBoundingBox().inflate(0.4, 0, 0.4);
        boolean broke = false;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.LEAVES) || state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(BlockTags.FLOWERS) || state.is(BlockTags.SAPLINGS)) {
                serverLevel.destroyBlock(pos, true, entity);
                broke = true;
            }
        }
        if (broke) level.playSound(null, entity.blockPosition(), SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.PLAYERS, 1f, 0.7f);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        TransformationComponent component = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        if (isBear(entity)) {
            component.setTransformedAndSync(false, entity);
            component.setTransformationIndexAndSync(0, entity);
        }
        float health = entity.getHealth() / entity.getMaxHealth();
        for (Boost boost : BOOSTS) {
            AttributeInstance instance = entity.getAttribute(boost.attribute());
            if (instance != null) instance.removeModifier(FORM);
        }
        entity.setHealth(Math.max(1f, health * entity.getMaxHealth()));
        FxHandler.play(serverLevel, "bear_transform", entity.position().add(0, 0.05, 0), 0.8);
        level.playSound(null, entity.blockPosition(), SoundEvents.POLAR_BEAR_AMBIENT, SoundSource.PLAYERS, 1f, 0.8f);
    }
}
