package de.jakob.lotm.beyonders.abilities.black_emperor.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PhysicalEnhancementsAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PhysicalEnhancementsEmperorAbility extends PhysicalEnhancementsAbility {

    private static final ResourceLocation ENTITY_REACH_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "imperial_entity_reach");
    private static final ResourceLocation BLOCK_REACH_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "imperial_block_reach");

    public PhysicalEnhancementsEmperorAbility(String id) {
        super(id);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        super.tick(level, entity);
        if (level.isClientSide()) return;

        int sequence = BeyonderData.getSequence(entity);
        if (sequence <= 1) {
            setReach(entity, Attributes.ENTITY_INTERACTION_RANGE, ENTITY_REACH_ID, sequence <= 0 ? 25.0 : 15.0);
            setReach(entity, Attributes.BLOCK_INTERACTION_RANGE, BLOCK_REACH_ID, sequence <= 0 ? 15.0 : 8.0);
        } else {
            removeReach(entity);
        }
    }

    @Override
    public void onPassiveAbilityRemoved(LivingEntity entity, ServerLevel serverLevel) {
        removeReach(entity);
        super.onPassiveAbilityRemoved(entity, serverLevel);
    }

    private static void setReach(LivingEntity entity, Holder<Attribute> attribute, ResourceLocation id, double total) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) return;
        double bonus = total - instance.getBaseValue();
        AttributeModifier existing = instance.getModifier(id);
        if (existing != null && Math.abs(existing.amount() - bonus) < 1.0E-4) return;
        if (existing != null) instance.removeModifier(id);
        instance.addTransientModifier(new AttributeModifier(id, bonus, AttributeModifier.Operation.ADD_VALUE));
    }

    private static void removeReach(LivingEntity entity) {
        AttributeInstance entityReach = entity.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (entityReach != null) entityReach.removeModifier(ENTITY_REACH_ID);
        AttributeInstance blockReach = entity.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
        if (blockReach != null) blockReach.removeModifier(BLOCK_REACH_ID);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(
                "black_emperor", 8
        ));
    }

    @Override
    public List<PhysicalEnhancement> getEnhancements() {
        return List.of();
    }

    @Override
    protected List<PhysicalEnhancement> getEnhancementsForSequence(int sequenceLevel) {
        return switch (sequenceLevel) {
            case 9 -> List.of(
                    new PhysicalEnhancement(EnhancementType.STRENGTH, 1),
                    new PhysicalEnhancement(EnhancementType.SPEED, 1),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 2)
            );

            case 8 -> List.of(
                    new PhysicalEnhancement(EnhancementType.STRENGTH, 1 ),
                    new PhysicalEnhancement(EnhancementType.SPEED, 1 ),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 7),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 1)
            );
            case 7 -> List.of(
                    new PhysicalEnhancement(EnhancementType.STRENGTH, 3 ),
                    new PhysicalEnhancement(EnhancementType.SPEED, 3 ),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 8),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 1)
            );

            case 6 -> List.of(
                    new PhysicalEnhancement(EnhancementType.STRENGTH, 3 ),
                    new PhysicalEnhancement(EnhancementType.RESISTANCE, 2),
                    new PhysicalEnhancement(EnhancementType.SPEED, 3 ),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 9),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 2)
            );

            case 5 -> List.of(
                    new PhysicalEnhancement(EnhancementType.STRENGTH, 3),
                    new PhysicalEnhancement(EnhancementType.RESISTANCE, 3),
                    new PhysicalEnhancement(EnhancementType.SPEED, 3 ),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 11),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 2)
            );

            case 4 -> List.of(
                    new PhysicalEnhancement(EnhancementType.STRENGTH, 5 ),
                    new PhysicalEnhancement(EnhancementType.RESISTANCE, 4),
                    new PhysicalEnhancement(EnhancementType.SPEED, 4 ),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 18),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 3)
            );

            case 3 -> List.of(
                    new PhysicalEnhancement(EnhancementType.STRENGTH, 6 ),
                    new PhysicalEnhancement(EnhancementType.RESISTANCE, 5),
                    new PhysicalEnhancement(EnhancementType.SPEED, 4 ),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 19),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 3)
            );

            case 2 -> List.of(
                    new PhysicalEnhancement(EnhancementType.STRENGTH, 7 ),
                    new PhysicalEnhancement(EnhancementType.RESISTANCE, 6),
                    new PhysicalEnhancement(EnhancementType.SPEED, 5 ),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 27),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 4)
            );

            case 1 -> List.of(
                    new PhysicalEnhancement(EnhancementType.STRENGTH, 8 ),
                    new PhysicalEnhancement(EnhancementType.RESISTANCE, 7),
                    new PhysicalEnhancement(EnhancementType.SPEED, 5 ),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 34),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 4)
            );

            case 0 -> List.of(
                    new PhysicalEnhancement(EnhancementType.STRENGTH, 9),
                    new PhysicalEnhancement(EnhancementType.NIGHT_VISION, 1),
                    new PhysicalEnhancement(EnhancementType.RESISTANCE, 8),
                    new PhysicalEnhancement(EnhancementType.SPEED, 6 ),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 47),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 6)
            );

            default -> List.of();
        };
    }
}