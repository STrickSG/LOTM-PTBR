package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.StrataAbility;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

import java.util.*;

public class GigantificationAbility extends ToggleAbility {

    private static final ResourceLocation SCALE_ID      = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "gigantification_scale");
    private static final ResourceLocation KNOCKBACK_ID  = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "gigantification_knockback");
    private static final ResourceLocation KB_RESIST_ID  = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "gigantification_kb_resist");
    private static final ResourceLocation SPEED_ID      = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "gigantification_speed");
    private static final ResourceLocation STEP_ID       = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "gigantification_step");
    private static final ResourceLocation FALL_ID       = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "gigantification_fall");
    private static final ResourceLocation JUMP_ID       = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "gigantification_jump");
    private static final ResourceLocation BLOCK_REACH_ID  = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "gigantification_block_reach");
    private static final ResourceLocation ENTITY_REACH_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "gigantification_entity_reach");
    private static final HashMap<UUID, Integer> ticks = EntityCleanup.track(new HashMap<>());

    public static void clearServerState() {
        ticks.clear();
    }

    public GigantificationAbility(String id) {
        super(id);
        clientTicks = false;
        hasOptimalDistance = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeShared = false;
        canBeUsedInArtifact = false;
        cannotBeStolen=true;
        hasDynamicCooldown = true;
        hasDynamicSpirituality = true;
        canBeImitated = false;
        dynamicSpirituality = new LinkedList<>(List.of(300f, 120f, 70f, 30f));
        dynamicCooldown = new LinkedList<>(List.of(10, 15, 15, 20));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide()) return;
        int tick = ticks.getOrDefault(entity.getUUID(), 0);
        ticks.put(entity.getUUID(), tick+=5);
        int seq = BeyonderData.getSequence(entity);

        double BASE_HEIGHT = 1.8;
        double minHeight = 3.0;
        double maxHeight = 6.0;

        if (seq <= 2) {
            minHeight = 5.0;
            maxHeight = 10.0;
        }

        double minSize = minHeight / BASE_HEIGHT;
        double maxSize = maxHeight / BASE_HEIGHT;

        int stacks = StrataAbility.getStacks(entity);
        double ratio = Math.max(0.0, Math.min(1.0, stacks / 100.0));

        double targetScale = minSize + (maxSize - minSize) * ratio;

        double excessScale = Math.max(0, targetScale - 1.0);
        double curve = Math.sqrt(excessScale);

        double attackKnockback = curve * 2.0;

        double kbResist = Math.min(curve * 0.35, 0.95);

        double speedMultiplier = Math.min(curve * 0.10, 0.8);
        double stepBonus = Math.min(excessScale * 0.3, 2.0);
        double safeFall = curve * 3.0;
        double jumpStrength = Math.min(curve * 0.05, 0.25);

        double blockReach = curve * 2.5;
        double entityReach = curve * 2.0;

        apply(entity, Attributes.SCALE, SCALE_ID, targetScale - 1.0, AttributeModifier.Operation.ADD_VALUE);

        apply(entity, Attributes.ATTACK_KNOCKBACK, KNOCKBACK_ID, attackKnockback, AttributeModifier.Operation.ADD_VALUE);
        apply(entity, Attributes.KNOCKBACK_RESISTANCE, KB_RESIST_ID, kbResist, AttributeModifier.Operation.ADD_VALUE);
        apply(entity, Attributes.MOVEMENT_SPEED, SPEED_ID, speedMultiplier, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(entity, Attributes.STEP_HEIGHT, STEP_ID, stepBonus, AttributeModifier.Operation.ADD_VALUE);
        apply(entity, Attributes.SAFE_FALL_DISTANCE, FALL_ID, safeFall, AttributeModifier.Operation.ADD_VALUE);
        apply(entity, Attributes.JUMP_STRENGTH, JUMP_ID, jumpStrength, AttributeModifier.Operation.ADD_VALUE);

        apply(entity, Attributes.BLOCK_INTERACTION_RANGE, BLOCK_REACH_ID, blockReach, AttributeModifier.Operation.ADD_VALUE);
        apply(entity, Attributes.ENTITY_INTERACTION_RANGE, ENTITY_REACH_ID, entityReach, AttributeModifier.Operation.ADD_VALUE);
        entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20, (stacks >= 50 ) ? 4 : 2));
        entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20, (stacks >= 50 ) ? 3 : 2));

        if(tick%60==0) {
            List<LivingEntity> entities = AbilityUtil.getNearbyEntities(entity, (ServerLevel) level, entity.position(), 10).stream().filter(e -> e instanceof ServerPlayer || e instanceof BeyonderNPCEntity).toList();
            if(!entities.isEmpty()) {
                for (LivingEntity nearby : entities) {
                    StrataAbility.addStacksToward(nearby, entity.getUUID(), 1);
                }
            }
        }
    }

    private void apply(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr,
                       ResourceLocation id, double amount, AttributeModifier.Operation op) {
        var instance = entity.getAttribute(attr);
        if (instance == null) return;
        AttributeModifier existing = instance.getModifier(id);
        boolean wanted = Math.abs(amount) > 0.001;
        if (existing == null && !wanted) return;
        if (existing != null && wanted && existing.operation() == op && Math.abs(existing.amount() - amount) < 1.0E-4) return;
        instance.removeModifier(id);
        if (wanted) {
            instance.addTransientModifier(new AttributeModifier(id, amount, op));
        }
    }

    private void remove(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, ResourceLocation id) {
        var instance = entity.getAttribute(attr);
        if (instance != null) instance.removeModifier(id);
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!level.isClientSide()) {
            FxHandler.playAtFeet((ServerLevel) level, "gigantify", entity);
            if(entity instanceof ServerPlayer player) AbilityUtil.refund(player, this, true, false);
            List<LivingEntity> entities = AbilityUtil.getNearbyEntities(entity, (ServerLevel) level, entity.position(), 10).stream().filter(e -> e instanceof ServerPlayer || e instanceof BeyonderNPCEntity).toList();
            int newStacks = entities.size()*3;
            if(!entities.isEmpty()) {
                StrataAbility.setStacks(entity, StrataAbility.getStacks(entity) + newStacks);
                for (LivingEntity entity2 : entities) {
                    StrataAbility.addStacksToward(entity2, entity.getUUID(), 10);
                }
            }
            entity.getPersistentData().putBoolean("FRENZY_GIANT", true);
        }
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide()) return;

        if (level instanceof ServerLevel serverLevel) {
            FxHandler.playAtFeet(serverLevel, "gigantify_end", entity);
        }

        remove(entity, Attributes.SCALE, SCALE_ID);
        remove(entity, Attributes.MOVEMENT_SPEED, SPEED_ID);
        remove(entity, Attributes.STEP_HEIGHT, STEP_ID);
        remove(entity, Attributes.ATTACK_KNOCKBACK, KNOCKBACK_ID);
        remove(entity, Attributes.KNOCKBACK_RESISTANCE, KB_RESIST_ID);
        remove(entity, Attributes.BLOCK_INTERACTION_RANGE,  BLOCK_REACH_ID);
        remove(entity, Attributes.ENTITY_INTERACTION_RANGE, ENTITY_REACH_ID);
        remove(entity, Attributes.SAFE_FALL_DISTANCE, FALL_ID);
        remove(entity, Attributes.JUMP_STRENGTH, JUMP_ID);
        entity.fallDistance = 0;
        entity.getPersistentData().putBoolean("FRENZY_GIANT", false);

    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 3);
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity) && NPCAI.worthy(entity);
    }
}