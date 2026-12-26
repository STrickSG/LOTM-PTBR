package de.jakob.lotm.util.helper;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.*;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.RedefineTargetAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.error.DeceitAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.SoothsayerMythic;
import de.jakob.lotm.beyonders.permanentWounds.BodyPartDamageHandler;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.MurphysLawAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.DisorderAuthorityPassiveAbility;
import de.jakob.lotm.beyonders.abilities.hermit.high.HermitHigh;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.StormIncarnationAbility;
import de.jakob.lotm.combat.DodgeHandler;
import de.jakob.lotm.combat.Reflection;
import de.jakob.lotm.damage.Destruction;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.dimension.SubconsciousSeaHandler;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.AvatarEntity;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.custom.ability_entities.TimeChangeEntity;
import de.jakob.lotm.events.custom.*;
import de.jakob.lotm.faction.NpcFactionRules;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import de.jakob.lotm.network.packets.toClient.AbilityFeedPacket;
import de.jakob.lotm.network.packets.toClient.AbilityStatusPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.subordinates.SubordinateComponent;
import de.jakob.lotm.beyonders.abilities.twilight_giant.LastStandAbility;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import de.jakob.lotm.beyonders.abilities.hanged_man.SinBearingAbility;

public class AbilityUtil {

    public static final int PROJECTILE_AIM_DISTANCE = 96;


    private static final ThreadLocal<Boolean> INSIDE_GET_TARGET_LOCATION = ThreadLocal.withInitial(() -> false);

    //if map contains entiy - ignore ally
    //if bool is true - it will not clear the map after skill usage
    public static Map<UUID, Boolean> ignoreAllies = new ConcurrentHashMap<UUID, Boolean>();

    //invul for skills
    public static Map<UUID, Integer> invul = new ConcurrentHashMap<>();

    private static final Map<UUID, String> LAST_CHAT = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_CHAT_TIME = new ConcurrentHashMap<>();

    // ==================== SEQUENCE UTILITY METHODS ====================

    public static int getSequenceDifference(LivingEntity source, LivingEntity target) {
        boolean sourceIsBeyonder = BeyonderData.isBeyonder(source);
        boolean targetIsBeyonder = BeyonderData.isBeyonder(target);

        if (!sourceIsBeyonder && !targetIsBeyonder) {
            return 0;
        }

        if (sourceIsBeyonder && !targetIsBeyonder) {
            return 10 - BeyonderData.getSequence(source);
        }

        if (!sourceIsBeyonder && targetIsBeyonder) {
            return 10 - BeyonderData.getSequence(target);
        }

        return getSequenceDifference(HermitHigh.contestSequence(target), HermitHigh.contestSequence(source));
    }

    public static int getSequenceDifference(int sourceSeq, int targetSeq){
        return targetSeq - sourceSeq;
    }

    public static boolean isTargetSignificantlyWeaker(LivingEntity source, LivingEntity target) {
        if (LastStandAbility.tramples(source, target)) return true;
        return isTargetSignificantlyWeaker(contestSeq(source), contestSeq(target));
    }

    public static boolean isTargetSignificantlyWeaker(int sourceSeq, int targetSeq) {
        if (sourceSeq == LOTMCraft.NON_BEYONDER_SEQ) {
            return false;
        }

        if (targetSeq == LOTMCraft.NON_BEYONDER_SEQ) {
            return true;
        }

        return isSequenceSignificantlyHigher(targetSeq, sourceSeq);
    }

    public static boolean isTargetSignificantlyStronger(LivingEntity source, LivingEntity target) {
        return isTargetSignificantlyStronger(contestSeq(source), contestSeq(target));
    }

    private static int contestSeq(LivingEntity e) {
        int seq = BeyonderData.getSequence(e);
        return seq == LOTMCraft.NON_BEYONDER_SEQ ? seq : Math.max(0, HermitHigh.contestSequence(e));
    }

    public static boolean isTargetSignificantlyStronger(int sourceSeq, int targetSeq) {
        if (targetSeq == LOTMCraft.NON_BEYONDER_SEQ) {
            return false;
        }

        if (sourceSeq == LOTMCraft.NON_BEYONDER_SEQ) {
            return true;
        }

        return isSequenceSignificantlyHigher(sourceSeq, targetSeq);
    }

    private static boolean isSequenceSignificantlyHigher(int higher, int lower) {
        if (lower <= 4 && higher > 4) return true;
        if (lower <= 2 && higher > 2) return true;
        if (lower == 0 && higher > 0) return true;
        return false;
    }

    /**
     * Returns the sequence category for the given sequence number.
     * Sequences 9-5 = 1 (low/mid), 4-3 = 2 (demigods), 2-1 = 3 (angels), 0 = 4 (beyond).
     * Non-beyonder sequences (>= 10) return 0.
     */
    public static int getSequenceCategory(int sequence) {
        if (sequence <= 0) return 5;
        if (sequence <= 1) return 4;
        if (sequence <= 2) return 3;
        if (sequence <= 4) return 2;
        if (sequence <= 9) return 1;
        return 0; // non-beyonder (sequence 10+)
    }

    /**
     * Returns a resistance factor (0.0 = no resistance, 1.0 = full immunity) representing
     * how well the opponent resists an ability used by the caster, based on sequence comparison.
     * Resistance is especially pronounced when the opponent is in a higher sequence category.
     * A null or non-beyonder caster is treated as sequence 10 (non-beyonder).
     */
    public static double getSequenceResistanceFactor(LivingEntity caster, LivingEntity opponent) {
        if (opponent == null || !BeyonderData.isBeyonder(opponent)) return 0.0;

        int casterSeq = (caster != null && BeyonderData.isBeyonder(caster)) ? BeyonderData.getSequence(caster) : 10;
        if (caster != null && BeyonderData.isBeyonder(caster)) casterSeq = Math.max(0, casterSeq - de.jakob.lotm.beyonders.abilities.hanged_man.SelfProclamationAbility.sequenceBonus(caster));
        int opponentSeq = BeyonderData.getSequence(opponent);

        return getSequenceResistanceFactor(casterSeq, opponentSeq);
    }

    public static double getSequenceResistanceFactor(int casterSeq, int opponentSeq) {
        // Opponent weaker or same sequence: no resistance
        if (opponentSeq >= casterSeq) return 0.0;

        int casterCat = getSequenceCategory(casterSeq);
        int opponentCat = getSequenceCategory(opponentSeq);
        int catDiff = opponentCat - casterCat; // positive = opponent is in a stronger category

        if (catDiff == 0) {
            // Same category, opponent is a few levels stronger
            int levelDiff = casterSeq - opponentSeq;
            return Math.min(0.35, levelDiff * 0.1);
        } else if (catDiff == 1) {
            return 0.65;
        } else if (catDiff == 2) {
            return 0.85;
        } else {
            return 0.95;
        }
    }

    /**
     * Returns the probability (0.0–1.0) that an ability completely fails when used by caster on
     * opponent because the opponent is in a higher sequence category. Failure is only possible
     * when the opponent is in a strictly higher category than the caster.
     */
    public static double getSequenceFailureChance(LivingEntity caster, LivingEntity opponent) {
        if (opponent == null || !BeyonderData.isBeyonder(opponent)) return 0.0;

        int casterSeq = (caster != null && BeyonderData.isBeyonder(caster)) ? BeyonderData.getSequence(caster) : LOTMCraft.NON_BEYONDER_SEQ;
        if (caster != null && BeyonderData.isBeyonder(caster)) casterSeq = Math.max(0, casterSeq - de.jakob.lotm.beyonders.abilities.hanged_man.SelfProclamationAbility.sequenceBonus(caster));
        int opponentSeq = BeyonderData.getSequence(opponent);

        return MurphysLawAbility.failureChance(opponent, getSequenceFailureChance(casterSeq, opponentSeq));
    }

    public static double getSequenceFailureChance(int casterSeq, int opponentSeq){
        if (opponentSeq >= casterSeq) return 0.0;

        int casterCat = getSequenceCategory(casterSeq);
        int opponentCat = getSequenceCategory(opponentSeq);
        int catDiff = opponentCat - casterCat;

        if (catDiff <= 0) return 0.0;
        if (catDiff == 1) return 0.35;
        if (catDiff == 2) return 0.70;
        return 0.95;
    }

    // ==================== TARGETING VALIDATION METHODS ====================

    /**
     * Checks if the source entity may damage the target entity.
     * This includes checking for ally relationships, controller relationships, and game mode.
     */
    public static boolean mayDamage(LivingEntity source, LivingEntity target) {
        if (source == null || target == null) return true;
        if (source == target) return false;
        if (target instanceof Player player && player.isCreative()) return false;
        if (!source.canAttack(target)) return false;

        if(invul.containsKey(target.getUUID()))
            return false;

        // Check ally relationship - allies cannot damage each other
        if (AllyUtil.areAllies(source, target)) {
            return false;
        }

        if (source instanceof BeyonderNPCEntity npc && NpcFactionRules.shieldsFromSplash(npc, target)) {
            return false;
        }

        // Avatar cannot damage original owner
        // equals, not ==: the owner UUID comes from synched entity data and is never the same instance
        if (source instanceof AvatarEntity avatar && target.getUUID().equals(avatar.getOriginalOwner())) {
            return false;
        }

        // Parasitation checks
        if (!mayDamageParasitation(source, target)) {
            return false;
        }

        // Marionette checks
        if (!mayDamageMarionette(source, target)) {
            return false;
        }

        // Subordinate checks
        if (!mayDamageSubordinate(source, target)) {
            return false;
        }

        return true;
    }

    /**
     * Checks if the source entity may target the target entity.
     * This is stricter than mayDamage and includes additional targeting restrictions.
     */
    public static boolean mayTarget(LivingEntity source, LivingEntity target) {
        return mayTarget(source, target, false, false);
    }

    /**
     * Checks if the source entity may target the target entity.
     * @param allowAllies If true, allows targeting allies (for support abilities)
     */
    public static boolean mayTarget(LivingEntity source, LivingEntity target, boolean allowAllies, boolean targetMarionettes) {
        source = Reflection.resolve(source);
        if (source == null || target == null) return true;

        if(source == target) return false;

        TransformationComponent transformationComponent = target.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        if(transformationComponent.isTransformed()
                && transformationComponent.getTransformationIndex() == TransformationComponent.TransformationType.FOG_OF_HISTORY.getIndex()) return false;


        if(ignoreAllies.containsKey(source.getUUID())) allowAllies = true;

        // If we're allowing allies for support abilities, skip the mayDamage check
        if (!allowAllies && !mayDamage(source, target)) {
           return false;
        }

        // Still check these even for support abilities
        if (DeceitAbility.cannotBeTargeted.contains(target.getUUID()) &&
                BeyonderData.getSequence(source) > BeyonderData.getSequence(target)) {
            return false;
        }

        if (SinBearingAbility.shieldedFromJudgement(source, target)) return false;

        // When allowing allies, skip controller/subordinate checks as they're allies
        if (allowAllies) {
            return true;
        }

        // Marionette targeting restrictions - invert for targeting only your marionettes
        if (!mayTargetMarionette(source, target) ^ targetMarionettes) {
            return false;
        }

        // Subordinate targeting restrictions
        if (!mayTargetSubordinate(source, target)) {
            return false;
        }

        return true;
    }

    // ==================== HELPER METHODS FOR TARGETING VALIDATION ====================

    private static boolean mayDamageParasitation(LivingEntity source, LivingEntity target) {
        return de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteApi.mayDamage(source, target);
    }

    private static boolean mayDamageMarionette(LivingEntity source, LivingEntity target) {
        MarionetteComponent sourceComponent = source.getData(ModAttachments.MARIONETTE_COMPONENT.get());
        if (!sourceComponent.isMarionette()) {
            return true;
        }

        if (target.getUUID().toString().equals(sourceComponent.getControllerUUID())) {
            return false;
        }

        MarionetteComponent targetComponent = target.getData(ModAttachments.MARIONETTE_COMPONENT.get());
        if (targetComponent.isMarionette() &&
                targetComponent.getControllerUUID().equals(sourceComponent.getControllerUUID())) {
            return false;
        }

        return true;
    }

    private static boolean mayDamageSubordinate(LivingEntity source, LivingEntity target) {
        SubordinateComponent sourceComponent = source.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        if (!sourceComponent.isSubordinate()) {
            return true;
        }

        if (target.getUUID().toString().equals(sourceComponent.getControllerUUID())) {
            return false;
        }

        SubordinateComponent targetComponent = target.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        if (targetComponent.isSubordinate() &&
                targetComponent.getControllerUUID().equals(sourceComponent.getControllerUUID())) {
            return false;
        }

        return true;
    }

    private static boolean mayTargetMarionette(LivingEntity source, LivingEntity target) {
        MarionetteComponent targetComponent = target.getData(ModAttachments.MARIONETTE_COMPONENT.get());
        if (!targetComponent.isMarionette()) {
            return true;
        }

        if (source.getUUID().toString().equals(targetComponent.getControllerUUID())) {
            return false;
        }

        MarionetteComponent sourceComponent = source.getData(ModAttachments.MARIONETTE_COMPONENT.get());
        if (sourceComponent.isMarionette() &&
                sourceComponent.getControllerUUID().equals(targetComponent.getControllerUUID())) {
            return false;
        }

        return true;
    }

    private static boolean mayTargetSubordinate(LivingEntity source, LivingEntity target) {
        SubordinateComponent targetComponent = target.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        if (!targetComponent.isSubordinate()) {
            return true;
        }

        if (source.getUUID().toString().equals(targetComponent.getControllerUUID())) {
            return false;
        }

        SubordinateComponent sourceComponent = source.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        if (sourceComponent.isSubordinate() &&
                sourceComponent.getControllerUUID().equals(targetComponent.getControllerUUID())) {
            return false;
        }

        return true;
    }

    // ==================== TARGET BLOCK METHODS ====================

    public static BlockPos getTargetBlock(LivingEntity entity, int radius) {
        return getTargetBlock(entity, radius, false);
    }

    public static BlockPos getTargetBlock(LivingEntity entity, double radius, boolean oneBlockBefore) {
        return getTargetBlock(entity, 0, radius, oneBlockBefore, false);
    }

    public static BlockPos getTargetBlock(LivingEntity entity, double radius, boolean oneBlockBefore, boolean includePassableBlocks) {
        return getTargetBlock(entity, 0, radius, oneBlockBefore, includePassableBlocks);
    }

    public static BlockPos getTargetBlock(LivingEntity entity, double minRadius, double maxRadius, boolean oneBlockBefore) {
        return getTargetBlock(entity, minRadius, maxRadius, oneBlockBefore, false);
    }

    /**
     * Core method for finding target blocks with raycasting
     */
    private static BlockPos getTargetBlock(LivingEntity entity, double minRadius, double maxRadius,
                                           boolean oneBlockBefore, boolean includePassableBlocks) {
        Vec3 lookDirection = entity.getLookAngle().normalize();
        Vec3 startPosition = entity.position().add(0, entity.getEyeHeight(), 0);
        Vec3 targetPosition = startPosition;

        for (int i = 0; i < maxRadius; i++) {
            targetPosition = startPosition.add(lookDirection.scale(i));
            BlockPos pos = BlockPos.containing(targetPosition);
            BlockState block = entity.level().getBlockState(pos);

            boolean hitBlock = includePassableBlocks
                    ? !block.isAir()
                    : !block.getCollisionShape(entity.level(), pos).isEmpty();

            if (hitBlock && i >= minRadius) {
                int offset = oneBlockBefore ? i - 1 : i;
                return BlockPos.containing(startPosition.add(lookDirection.scale(offset)));
            }
        }

        return BlockPos.containing(targetPosition);
    }

    // ==================== TARGET ENTITY METHODS ====================

    @Nullable
    public static LivingEntity getTargetEntity(LivingEntity entity, int radius, float entityDetectionRadius) {
        return getTargetEntity(entity, radius, entityDetectionRadius, false, false, false, false);
    }

    @Nullable
    public static LivingEntity getTargetEntity(LivingEntity entity, int radius, float entityDetectionRadius,
                                               boolean onlyAllowWithLineOfSight) {
        return getTargetEntity(entity, radius, entityDetectionRadius, onlyAllowWithLineOfSight, false, false, false);
    }

    @Nullable
    public static LivingEntity getTargetEntity(LivingEntity entity, int radius, float entityDetectionRadius,
                                               boolean onlyAllowWithLineOfSight, boolean allowAllies) {
        return getTargetEntity(entity, radius, entityDetectionRadius, onlyAllowWithLineOfSight, allowAllies, false, false);
    }

    /**
     * Core method for finding target entities with raycasting
     * @param entity The source entity
     * @param radius Maximum search distance
     * @param entityDetectionRadius Detection radius for entities along the ray
     * @param onlyAllowWithLineOfSight If true, ignores current target and only uses line of sight
     * @param allowAllies If true, allows targeting allies (for support abilities)
     */
    @Nullable
    public static LivingEntity getTargetEntity(LivingEntity entity, int radius, float entityDetectionRadius,
                                               boolean onlyAllowWithLineOfSight, boolean allowAllies, boolean targetMarionettes,
                                               boolean ignoreBlocks) {
        radius = StormIncarnationAbility.range(entity, radius);
        LivingEntity targetEntity = getTargetEntityInternal(entity, radius, entityDetectionRadius,
                onlyAllowWithLineOfSight, allowAllies, targetMarionettes, ignoreBlocks);


        if (targetEntity instanceof ArmorStand) return null;

        LivingEntity projected = SubconsciousSeaHandler.redirect(entity, targetEntity);
        if (projected != null) targetEntity = projected;

        // Only fire event if we're not being called from getTargetLocation
        if (!INSIDE_GET_TARGET_LOCATION.get()) {
            return fireTargetEntityEvent(entity, radius, entityDetectionRadius,
                    onlyAllowWithLineOfSight, allowAllies, targetEntity);
        }

        return targetEntity;
    }

    /**
     * Core method for finding target entities with raycasting
     * @param entity The source entity
     * @param radius Maximum search distance
     * @param entityDetectionRadius Detection radius for entities along the ray
     * @param onlyAllowWithLineOfSight If true, ignores current target and only uses line of sight
     * @param allowAllies If true, allows targeting allies (for support abilities)
     */
    @Nullable
    public static Entity getTargetEntityNonLivingIncluded(LivingEntity entity, int radius, float entityDetectionRadius,
                                               boolean onlyAllowWithLineOfSight, boolean allowAllies, boolean targetMarionettes) {
        radius = StormIncarnationAbility.range(entity, radius);
        Entity targetEntity = getNonLivingTargetEntityInternal(entity, radius, entityDetectionRadius,
                onlyAllowWithLineOfSight, allowAllies, targetMarionettes);

        return fireNonLivingTargetEntityEvent(entity, radius, entityDetectionRadius,
                onlyAllowWithLineOfSight, allowAllies, targetEntity);

    }

    /**
     * Internal implementation of target entity finding without event firing
     */
    @Nullable
    private static LivingEntity getTargetEntityInternal(LivingEntity entity, int radius, float entityDetectionRadius,
                                                        boolean onlyAllowWithLineOfSight, boolean allowAllies, boolean targetMarionettes,
                                                        boolean ignoreBlocks) {
        // Check for existing targets first (unless line of sight only)
        if (!onlyAllowWithLineOfSight) {
            LivingEntity currentTarget = getCurrentTarget(entity);
            if (currentTarget != null && currentTarget.distanceTo(entity) <= radius) {
                if (allowAllies || mayTarget(entity, currentTarget)) {
                    return currentTarget;
                }
            }
        }

        // Raycast for entities
        Vec3 lookDirection = entity.getLookAngle().normalize();
        Vec3 startPosition = entity.position().add(0, entity.getEyeHeight(), 0);
        List<Entity> candidates = rayCandidates(entity, startPosition, lookDirection, radius, entityDetectionRadius);

        for (int i = 0; i < radius; i++) {
            Vec3 currentPosition = startPosition.add(lookDirection.scale(i));

            // Check for entities at this position
            AABB detectionBox = new AABB(
                    currentPosition.subtract(entityDetectionRadius, entityDetectionRadius, entityDetectionRadius),
                    currentPosition.add(entityDetectionRadius, entityDetectionRadius, entityDetectionRadius)
            );

            for (Entity candidate : candidates) {
                if (candidate instanceof LivingEntity living && candidate.getBoundingBox().intersects(detectionBox)
                        && !DodgeHandler.evades(entity, living) && mayTarget(entity, living, allowAllies, targetMarionettes)) {
                    return living;
                }
            }

            // Check for blocks
            if(!ignoreBlocks) {
                if (!entity.level().hasChunkAt(BlockPos.containing(currentPosition))) break;
                BlockState block = entity.level().getBlockState(BlockPos.containing(currentPosition));
                if (!block.getCollisionShape(entity.level(), BlockPos.containing(currentPosition)).isEmpty()) {
                    break;
                }
            }
        }

        return null;
    }

    /**
     * Internal implementation of target entity finding without event firing
     */
    @Nullable
    private static Entity getNonLivingTargetEntityInternal(LivingEntity entity, int radius, float entityDetectionRadius,
                                                        boolean onlyAllowWithLineOfSight, boolean allowAllies, boolean targetMarionettes) {
        // Check for existing targets first (unless line of sight only)
        if (!onlyAllowWithLineOfSight) {
            LivingEntity currentTarget = getCurrentTarget(entity);
            if (currentTarget != null && currentTarget.distanceTo(entity) <= radius) {
                if (allowAllies || mayTarget(entity, currentTarget)) {
                    return currentTarget;
                }
            }
        }

        // Raycast for entities
        Vec3 lookDirection = entity.getLookAngle().normalize();
        Vec3 startPosition = entity.position().add(0, entity.getEyeHeight(), 0);
        List<Entity> candidates = rayCandidates(entity, startPosition, lookDirection, radius, entityDetectionRadius);

        for (int i = 0; i < radius; i++) {
            Vec3 currentPosition = startPosition.add(lookDirection.scale(i));

            // Check for entities at this position
            AABB detectionBox = new AABB(
                    currentPosition.subtract(entityDetectionRadius, entityDetectionRadius, entityDetectionRadius),
                    currentPosition.add(entityDetectionRadius, entityDetectionRadius, entityDetectionRadius)
            );

            for (Entity candidate : candidates) {
                if (candidate.getBoundingBox().intersects(detectionBox) && !DodgeHandler.evades(entity, candidate)
                        && (!(candidate instanceof LivingEntity living) || mayTarget(entity, living, allowAllies, targetMarionettes))) {
                    return candidate;
                }
            }

            // Check for blocks
            if (entity.level().hasChunkAt(BlockPos.containing(currentPosition))) {
                BlockState block = entity.level().getBlockState(BlockPos.containing(currentPosition));
                if (block.getCollisionShape(entity.level(), BlockPos.containing(currentPosition)).isEmpty()) {
                    continue;
                }
            }
            break;
        }

        return null;
    }

    private static List<Entity> rayCandidates(LivingEntity entity, Vec3 start, Vec3 direction, int radius, float detectionRadius) {
        if (radius <= 0) return List.of();

        Vec3 end = start.add(direction.scale(radius - 1));
        List<Entity> candidates = new ArrayList<>();
        for (Entity candidate : entity.level().getEntities(entity, new AABB(start, end).inflate(detectionRadius))) {
            AABB reach = candidate.getBoundingBox().inflate(detectionRadius + 0.01);
            if (reach.contains(start) || reach.clip(start, end).isPresent()) {
                candidates.add(candidate);
            }
        }
        return candidates;
    }

    // ==================== TARGET LOCATION METHODS ====================

    public static Vec3 getTargetLocation(LivingEntity entity, int radius, float entityDetectionRadius) {
        return getTargetLocation(entity, radius, entityDetectionRadius, false, false);
    }

    public static Vec3 getTargetLocation(LivingEntity entity, int radius, float entityDetectionRadius,
                                         boolean positionAtEntityFeet) {
        return getTargetLocation(entity, radius, entityDetectionRadius, positionAtEntityFeet, false);
    }

    public static Vec3 getTargetLocation(LivingEntity entity, int radius, float entityDetectionRadius,
                                         boolean positionAtEntityFeet, boolean allowAllies) {
        radius = StormIncarnationAbility.range(entity, radius);
        INSIDE_GET_TARGET_LOCATION.set(true);

        try {
            LivingEntity currentTarget = getCurrentTarget(entity);
            if (currentTarget != null && currentTarget.distanceTo(entity) <= radius) {
                if (allowAllies || mayTarget(entity, currentTarget)) {
                    Vec3 location = getEntityTargetPosition(currentTarget, positionAtEntityFeet);
                    return fireTargetLocationEvent(entity, radius, entityDetectionRadius, positionAtEntityFeet, allowAllies, location);
                }
            }

            Vec3 lookDirection = entity.getLookAngle().normalize();
            Vec3 startPosition = entity.position().add(0, entity.getEyeHeight(), 0);
            Vec3 targetPosition = startPosition;
            List<Entity> candidates = rayCandidates(entity, startPosition, lookDirection, radius, entityDetectionRadius);

            for (int i = 0; i < radius; i++) {
                targetPosition = startPosition.add(lookDirection.scale(i));

                // Check for entities at this position
                AABB detectionBox = new AABB(
                        targetPosition.subtract(entityDetectionRadius, entityDetectionRadius, entityDetectionRadius),
                        targetPosition.add(entityDetectionRadius, entityDetectionRadius, entityDetectionRadius)
                );

                for (Entity target : candidates) {
                    if (target instanceof LivingEntity living && target.getBoundingBox().intersects(detectionBox)
                            && !DodgeHandler.evades(entity, living) && mayTarget(entity, living, allowAllies, false)) {
                        Vec3 location = getEntityTargetPosition(target, positionAtEntityFeet);
                        return fireTargetLocationEvent(entity, radius, entityDetectionRadius, positionAtEntityFeet, allowAllies, location);
                    }
                }

                // Check for blocks
                BlockState block = entity.level().getBlockState(BlockPos.containing(targetPosition));
                if (!block.getCollisionShape(entity.level(), BlockPos.containing(targetPosition)).isEmpty()) {
                    Vec3 location = startPosition.add(lookDirection.scale(i - 1));
                    return fireTargetLocationEvent(entity, radius, entityDetectionRadius, positionAtEntityFeet, allowAllies, location);
                }
            }

            return fireTargetLocationEvent(entity, radius, entityDetectionRadius, positionAtEntityFeet, allowAllies, targetPosition);
        } finally {
            // Always reset the flag
            INSIDE_GET_TARGET_LOCATION.set(false);
        }
    }

    // ==================== HELPER METHODS FOR TARGET DETECTION ====================

    @Nullable
    private static LivingEntity getCurrentTarget(LivingEntity entity) {
        LivingEntity target = null;
        if (entity instanceof BeyonderNPCEntity npc) {
            target = npc.getCurrentTarget();
        } else if (entity instanceof Mob mob) {
            target = mob.getTarget();
        }
        return DodgeHandler.evades(entity, target) ? null : target;
    }

    private static Vec3 getEntityTargetPosition(Entity entity, boolean atFeet) {
        if (atFeet) {
            return entity.position();
        }
        return entity.getEyePosition().subtract(0, entity.getEyeHeight() / 2, 0);
    }

    /**
     * Fires a TargetLocationEvent to allow modification of the target location
     * @return The potentially modified target location from the event
     */
    private static Vec3 fireTargetLocationEvent(LivingEntity entity, int radius,
                                                float entityDetectionRadius,
                                                boolean positionAtEntityFeet,
                                                boolean allowAllies,
                                                Vec3 targetLocation) {
        TargetLocationEvent event = new TargetLocationEvent(
                entity,
                radius,
                entityDetectionRadius,
                positionAtEntityFeet,
                allowAllies,
                targetLocation
        );
        NeoForge.EVENT_BUS.post(event);
        return event.getTargetLocation();
    }

    /**
     * Fires a TargetEntityEvent to allow modification of the target entity
     * @return The potentially modified target entity from the event
     */
    @Nullable
    private static LivingEntity fireTargetEntityEvent(LivingEntity entity, int radius,
                                                      float entityDetectionRadius,
                                                      boolean onlyAllowWithLineOfSight,
                                                      boolean allowAllies,
                                                      @Nullable LivingEntity targetEntity) {
        TargetEntityEvent event = new TargetEntityEvent(
                entity,
                radius,
                entityDetectionRadius,
                onlyAllowWithLineOfSight,
                allowAllies,
                targetEntity
        );
        NeoForge.EVENT_BUS.post(event);
        return event.getTargetEntity();
    }

    /**
     * Fires a TargetEntityEvent to allow modification of the target entity
     * @return The potentially modified target entity from the event
     */
    @Nullable
    private static Entity fireNonLivingTargetEntityEvent(LivingEntity entity, int radius,
                                                      float entityDetectionRadius,
                                                      boolean onlyAllowWithLineOfSight,
                                                      boolean allowAllies,
                                                      @Nullable Entity targetEntity) {
        TargetNonLivingEntityEvent event = new TargetNonLivingEntityEvent(
                entity,
                radius,
                entityDetectionRadius,
                onlyAllowWithLineOfSight,
                allowAllies,
                targetEntity
        );
        NeoForge.EVENT_BUS.post(event);
        return event.getTargetEntity();
    }

    // ==================== DISTANCE UTILITY METHODS ====================

    public static double distanceToGround(Level level, Entity entity) {
        Vec3 startPos = entity.position();
        BlockPos pos = BlockPos.containing(startPos);

        for (int i = 0; i < 500; i++) {
            Vec3 currentPos = startPos.subtract(0, i * 0.5, 0);
            pos = BlockPos.containing(currentPos);
            BlockState block = level.getBlockState(pos);

            if (!block.getCollisionShape(level, pos).isEmpty()) {
                break;
            }
        }

        return pos.getCenter().distanceTo(startPos);
    }

    public static boolean isGroundWithin(Level level, Entity entity, double distance) {
        Vec3 startPos = entity.position();

        for (double depth = 0; depth <= distance + 0.5; depth += 0.5) {
            BlockPos pos = BlockPos.containing(startPos.subtract(0, depth, 0));
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return pos.getCenter().distanceTo(startPos) <= distance;
            }
        }

        return false;
    }

    // ==================== NEARBY ENTITY RETRIEVAL ====================

    public static List<LivingEntity> getNearbyEntities(@Nullable LivingEntity exclude, ServerLevel level,
                                                       Vec3 center, double radius) {
        return getNearbyEntities(exclude, level, center, radius, false);
    }

    public static List<LivingEntity> getNearbyEntities(@Nullable LivingEntity exclude, ServerLevel level,
                                                       Vec3 center, double radius, boolean allowCreativeMode) {
        return getNearbyEntitiesInternal(exclude, level, center, radius, allowCreativeMode, false, false);
    }

    public static List<LivingEntity> getNearbyEntities(@Nullable LivingEntity exclude, ServerLevel level,
                                                       Vec3 center, double radius, boolean allowCreativeMode, Boolean allowAllies) {
        return getNearbyEntitiesInternal(exclude, level, center, radius, allowCreativeMode, false, allowAllies);
    }

    public static List<Entity> getAllNearbyEntities(@Nullable LivingEntity exclude, ServerLevel level,
                                                    Vec3 center, double radius) {
        return getAllNearbyEntities(exclude, level, center, radius, false);
    }

    public static List<Entity> getAllNearbyEntities(@Nullable LivingEntity exclude, ServerLevel level,
                                                    Vec3 center, double radius, boolean allowCreativeMode) {
        return getNearbyEntitiesInternal(exclude, level, center, radius, allowCreativeMode, true, false);
    }

    private static <T extends Entity> List<T> getNearbyEntitiesInternal(@Nullable LivingEntity caster,
                                                                        ServerLevel level, Vec3 center,
                                                                        double radius, boolean allowCreativeMode,
                                                                        boolean includeAllEntities, boolean allowAllies) {
        LivingEntity exclude = Reflection.resolve(caster);
        AABB detectionBox = createDetectionBox(center, radius);
        double radiusSquared = radius * radius;

        Class<T> entityClass = (Class<T>) (includeAllEntities ? Entity.class : LivingEntity.class);

        List<T> found = level.getEntitiesOfClass(entityClass, detectionBox).stream()
                .filter(e -> !(e instanceof Player player) || (!player.isCreative() || allowCreativeMode))
                .filter(entity -> entity.position().distanceToSqr(center) <= radiusSquared)
                .filter(entity -> entity != exclude)
                .filter(entity -> !(entity instanceof LivingEntity living && RedefineTargetAbility.skipsAoe(exclude, living)))
                .filter(entity -> {
                    if (!(entity instanceof LivingEntity living)) return true;
                    if (!DisorderAuthorityPassiveAbility.skipsAoe(living)) return true;
                    if (exclude == null || !BeyonderData.isBeyonder(exclude)) return false;
                    return BeyonderData.getSequence(exclude) < BeyonderData.getSequence(living);
                })
                .filter(entity -> !(entity instanceof ArmorStand))
                .filter(e -> exclude == null || (!(e instanceof LivingEntity le) || mayTarget(exclude, le, allowAllies, false)))
                .toList();

        if (includeAllEntities || !SubconsciousSeaHandler.dreamer(exclude)) return found;

        List<T> projected = new ArrayList<>();
        for (T entity : found) {
            LivingEntity owner = SubconsciousSeaHandler.redirect(exclude, entity);
            T result = (T) (owner != null && mayTarget(exclude, owner, allowAllies, false) ? owner : entity);
            if (!projected.contains(result)) projected.add(result);
        }
        return projected;
    }

    private static AABB createDetectionBox(Vec3 center, double radius) {
        return new AABB(
                center.subtract(radius, radius, radius),
                center.add(radius, radius, radius)
        );
    }


    private static DamageSource defaultDamageSource(Level level, LivingEntity source) {
        return source != null
                ? ModDamageTypes.source(level, ModDamageTypes.BEYONDER_GENERIC, source)
                : ModDamageTypes.source(level, ModDamageTypes.BEYONDER_GENERIC);
    }

    private static DamageSource createDamageSource(Level level, LivingEntity source, ResourceKey<DamageType> type){
        return source != null
                ? ModDamageTypes.source(level, type, source)
                : ModDamageTypes.source(level, type);
    }

    public static boolean damageNearbyEntities(ServerLevel level, LivingEntity source, double radius, ResourceKey<DamageType> type,
                                               double damage, Vec3 center, boolean ignoreSource,
                                               boolean distanceFalloff) {
        return damageNearbyEntities(level, source, 0, radius, damage, center, ignoreSource,
                distanceFalloff, false, -1, 0, createDamageSource(level, source, type));
    }

    public static boolean damageNearbyEntities(ServerLevel level, LivingEntity source, double radius, ResourceKey<DamageType> type,
                                               double damage, Vec3 center, boolean ignoreSource,
                                               boolean distanceFalloff, int fireTicks) {
        return damageNearbyEntities(level, source, 0, radius, damage, center, ignoreSource,
                distanceFalloff, false, -1, fireTicks, createDamageSource(level, source, type));
    }

    public static boolean damageNearbyEntities(ServerLevel level, LivingEntity source,double radius, ResourceKey<DamageType> type,
                                               double damage, Vec3 center, boolean ignoreSource,
                                               boolean distanceFalloff, boolean ignoreCooldown,
                                               int cooldownTicks) {
        return damageNearbyEntities(level, source, 0, radius, damage, center, ignoreSource,
                distanceFalloff, ignoreCooldown, cooldownTicks, 0, createDamageSource(level, source, type));
    }

    public static boolean damageNearbyEntities(ServerLevel level, LivingEntity source, double radius,
                                               double damage, Vec3 center, boolean ignoreSource,
                                               boolean distanceFalloff) {
        return damageNearbyEntities(level, source, 0, radius, damage, center, ignoreSource,
                distanceFalloff, false, -1, 0, defaultDamageSource(level, source));
    }

    public static boolean damageNearbyEntities(ServerLevel level, LivingEntity source, double radius,
                                               double damage, Vec3 center, boolean ignoreSource,
                                               boolean distanceFalloff, int fireTicks) {
        return damageNearbyEntities(level, source, 0, radius, damage, center, ignoreSource,
                distanceFalloff, false, -1, fireTicks, defaultDamageSource(level, source));
    }

    public static boolean damageNearbyEntities(ServerLevel level, LivingEntity source, double radius,
                                               double damage, Vec3 center, boolean ignoreSource,
                                               boolean distanceFalloff, boolean ignoreCooldown,
                                               int cooldownTicks) {
        return damageNearbyEntities(level, source, 0, radius, damage, center, ignoreSource,
                distanceFalloff, ignoreCooldown, cooldownTicks, 0, defaultDamageSource(level, source));
    }

    public static boolean damageNearbyEntities(ServerLevel level, LivingEntity source, double radius,
                                               double damage, Vec3 center, boolean ignoreSource,
                                               boolean distanceFalloff, boolean ignoreCooldown,
                                               int cooldownTicks, int fireTicks) {
        return damageNearbyEntities(level, source, 0, radius, damage, center, ignoreSource,
                distanceFalloff, ignoreCooldown, cooldownTicks, fireTicks, defaultDamageSource(level, source));
    }

    public static boolean damageNearbyEntities(ServerLevel level, LivingEntity source, double minRadius,
                                               double maxRadius, double damage, Vec3 center,
                                               boolean ignoreSource, boolean distanceFalloff,
                                               boolean ignoreCooldown, int cooldownTicks) {
        return damageNearbyEntities(level, source, minRadius, maxRadius, damage, center, ignoreSource,
                distanceFalloff, ignoreCooldown, cooldownTicks, 0, defaultDamageSource(level, source));
    }

    public static boolean damageNearbyEntities(ServerLevel level, LivingEntity source, double minRadius,
                                               double maxRadius, double damage, Vec3 center,
                                               boolean ignoreSource, boolean distanceFalloff,
                                               boolean ignoreCooldown, int cooldownTicks, int fireticks) {
        return damageNearbyEntities(level, source, minRadius, maxRadius, damage, center, ignoreSource,
                distanceFalloff, ignoreCooldown, cooldownTicks, fireticks, defaultDamageSource(level, source));
    }

    public static boolean damageNearbyEntities(ServerLevel level, LivingEntity source, double radius,
                                               double damage, Vec3 center, boolean ignoreSource,
                                               boolean distanceFalloff, DamageSource damageSource) {
        return damageNearbyEntities(level, source, 0, radius, damage, center, ignoreSource,
                distanceFalloff, false, -1, 0, damageSource);
    }

    public static boolean damageNearbyEntities(ServerLevel level, LivingEntity source, double radius,
                                               double damage, Vec3 center, boolean ignoreSource,
                                               boolean distanceFalloff, int fireTicks, DamageSource damageSource) {
        return damageNearbyEntities(level, source, 0, radius, damage, center, ignoreSource,
                distanceFalloff, false, -1, fireTicks, damageSource);
    }

    public static boolean damageNearbyEntities(ServerLevel level, LivingEntity source, double radius,
                                               double damage, Vec3 center, boolean ignoreSource,
                                               boolean distanceFalloff, boolean ignoreCooldown,
                                               int cooldownTicks, DamageSource damageSource) {
        return damageNearbyEntities(level, source, 0, radius, damage, center, ignoreSource,
                distanceFalloff, ignoreCooldown, cooldownTicks, 0, damageSource);
    }

    public static boolean damageNearbyEntities(ServerLevel level, LivingEntity source, double radius,
                                               double damage, Vec3 center, boolean ignoreSource,
                                               boolean distanceFalloff, boolean ignoreCooldown,
                                               int cooldownTicks, int fireTicks, DamageSource damageSource) {
        return damageNearbyEntities(level, source, 0, radius, damage, center, ignoreSource,
                distanceFalloff, ignoreCooldown, cooldownTicks, fireTicks, damageSource);
    }

    public static boolean damageNearbyEntities(ServerLevel level, LivingEntity source, double minRadius,
                                               double maxRadius, double damage, Vec3 center,
                                               boolean ignoreSource, boolean distanceFalloff,
                                               boolean ignoreCooldown, int cooldownTicks, DamageSource damageSource) {
        return damageNearbyEntities(level, source, minRadius, maxRadius, damage, center, ignoreSource,
                distanceFalloff, ignoreCooldown, cooldownTicks, 0, damageSource);
    }


    /**
     * Core method for damaging nearby entities with all options.
     */
    public static boolean damageNearbyEntities(ServerLevel level, LivingEntity attacker, double minRadius,
                                               double maxRadius, double damage, Vec3 center,
                                               boolean ignoreSource, boolean distanceFalloff,
                                               boolean ignoreCooldown, int cooldownTicks, int fireTicks,
                                               DamageSource damageSource) {
        LivingEntity source = Reflection.resolve(attacker);
        AABB detectionBox = createDetectionBox(center, maxRadius);
        List<LivingEntity> nearbyEntities = level.getEntitiesOfClass(LivingEntity.class, detectionBox)
                .stream()
                .filter(e -> !DisorderAuthorityPassiveAbility.skipsAoe(source, e))
                .filter(e -> mayTarget(source, e))
                .toList();

        boolean hitAnyEntity = false;
        double maxRadiusSquared = maxRadius * maxRadius;
        double minRadiusSquared = minRadius * minRadius;

        for (LivingEntity entity : nearbyEntities) {
            if (ignoreSource && entity == source) continue;

            double distanceSquared = entity.position().distanceToSqr(center);

            if (distanceSquared > maxRadiusSquared || distanceSquared < minRadiusSquared) {
                continue;
            }

            float finalDamage = calculateDamageWithFalloff(damage, distanceSquared, maxRadius, distanceFalloff);

            if (ignoreCooldown || entity.invulnerableTime <= 0) {
                BodyPartDamageHandler.hurtSpread(entity, Destruction.active(level, entity, damageSource), finalDamage);

                if (cooldownTicks >= 0) {
                    entity.invulnerableTime = cooldownTicks;
                }

                if (fireTicks > 0) {
                    entity.setRemainingFireTicks(entity.getRemainingFireTicks() + fireTicks);
                }

                hitAnyEntity = true;
            }
        }

        return hitAnyEntity;
    }

    private static float calculateDamageWithFalloff(double baseDamage, double distanceSquared,
                                                    double maxRadius, boolean distanceFalloff) {
        if (!distanceFalloff) {
            return (float) baseDamage;
        }

        double distance = Math.sqrt(distanceSquared);
        double falloffMultiplier = Math.max(0.1, 1.0 - (distance / maxRadius));
        return (float) (baseDamage * falloffMultiplier);
    }

    // ==================== POTION EFFECT METHODS ====================

    public static void addPotionEffectToNearbyEntities(ServerLevel level, @Nullable LivingEntity entity,
                                                       double radius, Vec3 pos,
                                                       MobEffectInstance... mobEffectInstances) {
        List<LivingEntity> nearbyEntities = getNearbyEntities(entity, level, pos, radius);

        for (LivingEntity nearbyEntity : nearbyEntities) {
            if (!nearbyEntity.isAlive()) {
                continue;
            }

            if (entity != null && nearbyEntity.isInvulnerableTo(entity.damageSources().mobAttack(entity))) {
                continue;
            }

            for (MobEffectInstance effect : mobEffectInstances) {
                if (effect != null && !nearbyEntity.hasEffect(effect.getEffect())) {
                    nearbyEntity.addEffect(new MobEffectInstance(
                            effect.getEffect(),
                            effect.getDuration(),
                            effect.getAmplifier(),
                            effect.isAmbient(),
                            effect.isVisible(),
                            effect.showIcon()
                    ), entity);
                }
            }
        }
    }

    // ==================== BLOCK GEOMETRY METHODS ====================

    public static Set<BlockPos> getBlocksInCircleOutline(ServerLevel level, Vec3 center, double radius) {
        double circumference = 2 * Math.PI * radius;
        int steps = Math.max(6, (int) Math.ceil(circumference * 2));
        return getBlocksInCircleOutline(level, center, radius, steps);
    }

    public static Set<BlockPos> getBlocksInCircleOutline(ServerLevel level, Vec3 center,
                                                         double radius, int steps) {
        if (level == null) return Set.of();

        Set<BlockPos> blocks = new HashSet<>();
        for (int i = 0; i < steps; i++) {
            double angle = (2 * Math.PI * i) / steps;
            double x = center.x + radius * Math.cos(angle);
            double z = center.z + radius * Math.sin(angle);
            blocks.add(BlockPos.containing(x, center.y, z));
        }
        return blocks;
    }

    public static Set<BlockPos> getBlocksInCircle(ServerLevel level, Vec3 center, double radius) {
        double stepSize = 0.5;
        Set<BlockPos> blocks = new HashSet<>();

        for (double r = 0.2; r < radius + 0.2; r += 0.2) {
            double circumference = 2 * Math.PI * r;
            int steps = Math.max(6, (int) Math.ceil(circumference / stepSize));
            blocks.addAll(getBlocksInCircleOutline(level, center.add(0, 0, 0), r, steps));
        }
        return blocks;
    }

    public static Set<BlockPos> getBlocksInCircle(ServerLevel level, Vec3 center, double radius, int steps) {
        if (level == null) return Set.of();

        Set<BlockPos> blocks = new HashSet<>();
        for (double r = 0.2; r < radius + 0.2; r += 0.2) {
            blocks.addAll(getBlocksInCircleOutline(level, center, r, steps));
        }
        return blocks;
    }

    public static List<BlockPos> getBlocksInCone(Level level, Vec3 origin, Vec3 direction,
                                                 double startRadius, double endRadius, boolean includeAir) {
        List<BlockPos> result = new ArrayList<>();

        double length = direction.length();
        if (length < 1.0e-6) return result;

        Vec3 axis = direction.scale(1.0 / length);
        double maxRadius = Math.max(startRadius, endRadius);

        Vec3 end = origin.add(direction);

        int minX = Mth.floor(Math.min(origin.x, end.x) - maxRadius);
        int maxX = Mth.floor(Math.max(origin.x, end.x) + maxRadius);
        int minY = Mth.floor(Math.min(origin.y, end.y) - maxRadius);
        int maxY = Mth.floor(Math.max(origin.y, end.y) + maxRadius);
        int minZ = Mth.floor(Math.min(origin.z, end.z) - maxRadius);
        int maxZ = Mth.floor(Math.max(origin.z, end.z) + maxRadius);

        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    Vec3 point = new Vec3(x + 0.5, y + 0.5, z + 0.5);
                    Vec3 toPoint = point.subtract(origin);

                    double along = toPoint.dot(axis);
                    if (along < 0 || along > length) continue;

                    Vec3 projected = axis.scale(along);
                    double distFromAxis = toPoint.subtract(projected).length();

                    double t = along / length;
                    double radiusAtT = Mth.lerp(t, startRadius, endRadius);

                    if (distFromAxis <= radiusAtT) {
                        mutable.set(x, y, z);
                        if (includeAir || !level.getBlockState(mutable).isAir()) {
                            result.add(mutable.immutable());
                        }
                    }
                }
            }
        }

        return result;
    }

    public static List<BlockPos> getBlocksInSphereRadius(ServerLevel level, Vec3 center,
                                                         double radius, boolean filled) {
        return getBlocksInSphereRadius(level, center, radius, filled, false, false);
    }

    public static List<BlockPos> getBlocksInSphereRadius(Level level, Vec3 center, double radius,
                                                         boolean filled, boolean excludeEmptyBlocks,
                                                         boolean onlyExposed) {
        if (level == null) return List.of();

        List<BlockPos> blocks = new ArrayList<>();
        int steps = (int) Math.max(20, 4 * Math.PI * radius * radius);

        if (filled) {
            blocks.addAll(getFilledSphereBlocks(level, center, radius, excludeEmptyBlocks, onlyExposed));
        } else {
            blocks.addAll(getSphereShellBlocks(level, center, radius, steps, excludeEmptyBlocks, onlyExposed));
        }

        return blocks;
    }

    private static List<BlockPos> getFilledSphereBlocks(Level level, Vec3 center, double radius,
                                                        boolean excludeEmptyBlocks, boolean onlyExposed) {
        List<BlockPos> blocks = new ArrayList<>();
        int minX = Mth.floor(center.x - radius);
        int maxX = Mth.ceil(center.x + radius);
        int minY = Mth.floor(center.y - radius);
        int maxY = Mth.ceil(center.y + radius);
        int minZ = Mth.floor(center.z - radius);
        int maxZ = Mth.ceil(center.z + radius);
        double radiusSquared = radius * radius;

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    double dx = x + 0.5 - center.x;
                    double dy = y + 0.5 - center.y;
                    double dz = z + 0.5 - center.z;

                    if (dx * dx + dy * dy + dz * dz <= radiusSquared) {
                        BlockPos pos = new BlockPos(x, y, z);
                        if (shouldIncludeBlock(level, pos, excludeEmptyBlocks, onlyExposed)) {
                            blocks.add(pos);
                        }
                    }
                }
            }
        }
        return blocks;
    }

    private static List<BlockPos> getSphereShellBlocks(Level level, Vec3 center, double radius, int steps,
                                                       boolean excludeEmptyBlocks, boolean onlyExposed) {
        List<BlockPos> blocks = new ArrayList<>();
        RandomSource random = level.random;

        for (int i = 0; i < steps; i++) {
            double theta = 2 * Math.PI * random.nextDouble();
            double phi = Math.acos(2 * random.nextDouble() - 1);

            double x = center.x + radius * Math.sin(phi) * Math.cos(theta);
            double y = center.y + radius * Math.sin(phi) * Math.sin(theta);
            double z = center.z + radius * Math.cos(phi);

            BlockPos pos = BlockPos.containing(x, y, z);
            if (shouldIncludeBlock(level, pos, excludeEmptyBlocks, onlyExposed)) {
                blocks.add(pos);
            }
        }
        return blocks;
    }

    public static List<BlockPos> getBlocksInEllipsoid(ServerLevel level, Vec3 center, double xzRadius,
                                                      double yRadius, boolean filled,
                                                      boolean excludeEmptyBlocks, boolean onlyExposed) {
        return getBlocksInEllipsoidInternal(level, center, xzRadius, yRadius, filled,
                excludeEmptyBlocks, onlyExposed);
    }

    private static List<BlockPos> getBlocksInEllipsoidInternal(Level level, Vec3 center, double xzRadius,
                                                               double yRadius, boolean filled,
                                                               boolean excludeEmptyBlocks,
                                                               boolean onlyExposed) {
        if (level == null) return List.of();

        List<BlockPos> blocks = new ArrayList<>();
        double maxRadius = Math.max(xzRadius, yRadius);
        int steps = (int) Math.max(20, 4 * Math.PI * maxRadius * maxRadius);

        if (filled) {
            blocks.addAll(getFilledEllipsoidBlocks(level, center, xzRadius, yRadius,
                    excludeEmptyBlocks, onlyExposed));
        } else {
            blocks.addAll(getEllipsoidShellBlocks(level, center, xzRadius, yRadius, steps,
                    excludeEmptyBlocks, onlyExposed));
        }

        return blocks;
    }

    private static List<BlockPos> getFilledEllipsoidBlocks(Level level, Vec3 center, double xzRadius,
                                                           double yRadius, boolean excludeEmptyBlocks,
                                                           boolean onlyExposed) {
        List<BlockPos> blocks = new ArrayList<>();
        int minX = Mth.floor(center.x - xzRadius);
        int maxX = Mth.ceil(center.x + xzRadius);
        int minY = Mth.floor(center.y - yRadius);
        int maxY = Mth.ceil(center.y + yRadius);
        int minZ = Mth.floor(center.z - xzRadius);
        int maxZ = Mth.ceil(center.z + xzRadius);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    double dx = (x + 0.5 - center.x) / xzRadius;
                    double dy = (y + 0.5 - center.y) / yRadius;
                    double dz = (z + 0.5 - center.z) / xzRadius;

                    if (dx * dx + dy * dy + dz * dz <= 1.0) {
                        BlockPos pos = new BlockPos(x, y, z);
                        if (shouldIncludeBlock(level, pos, excludeEmptyBlocks, onlyExposed)) {
                            blocks.add(pos);
                        }
                    }
                }
            }
        }
        return blocks;
    }

    private static List<BlockPos> getEllipsoidShellBlocks(Level level, Vec3 center, double xzRadius,
                                                          double yRadius, int steps,
                                                          boolean excludeEmptyBlocks, boolean onlyExposed) {
        List<BlockPos> blocks = new ArrayList<>();
        RandomSource random = level.random;

        for (int i = 0; i < steps; i++) {
            double theta = 2 * Math.PI * random.nextDouble();
            double phi = Math.acos(2 * random.nextDouble() - 1);

            double x = center.x + xzRadius * Math.sin(phi) * Math.cos(theta);
            double y = center.y + yRadius * Math.sin(phi) * Math.sin(theta);
            double z = center.z + xzRadius * Math.cos(phi);

            BlockPos pos = BlockPos.containing(x, y, z);
            if (shouldIncludeBlock(level, pos, excludeEmptyBlocks, onlyExposed)) {
                blocks.add(pos);
            }
        }
        return blocks;
    }

    private static boolean shouldIncludeBlock(Level level, BlockPos pos,
                                              boolean excludeEmptyBlocks, boolean onlyExposed) {
        if (excludeEmptyBlocks && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
            return false;
        }

        if (onlyExposed) {
            BlockPos above = pos.above();
            if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
                return false;
            }
        }

        return true;
    }

    // ==================== TIME METHODS ====================

    public static double getTimeInArea(@Nullable LivingEntity entity, Location location) {
        Level level = location.getLevel();
        if (TimeChangeEntity.LIVE.stream().noneMatch(e -> e.level() == level)) {
            return 1.0;
        }

        TimeChangeEntity timeChangeEntity = level.getEntitiesOfClass(TimeChangeEntity.class,
                new AABB(BlockPos.containing(location.getPosition())).inflate(100))
                .stream()
                .filter(e -> entity == null || e.getCasterEntity() == null || AbilityUtil.mayTarget(e.getCasterEntity(), entity))
                .min(Comparator.comparingDouble(e -> e.position().distanceTo(location.getPosition())))
                .orElse(null);

        if(timeChangeEntity == null) {
            return 1.0;
        }

        if(location.getPosition().distanceTo(timeChangeEntity.position()) <= timeChangeEntity.getRadius()) {
            return timeChangeEntity.getTimeMultiplier();
        }

        return 1.0;
    }

    // ==================== UI UTILITY METHODS ====================

    public static void sendActionBar(Entity entity, Component message) {
        if (entity != null && entity.level().isClientSide()) {
            ClientHandler.handleLocalAbilityFeed(entity, message);
            return;
        }
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }
        PacketHandler.sendToPlayer(player, new AbilityFeedPacket(message));
    }

    public static void sendChat(Entity entity, Component message) {
        if (!(entity instanceof Player player)) {
            return;
        }
        String text = message.getString();
        long now = player.level().getGameTime();
        if (text.equals(LAST_CHAT.get(player.getUUID())) && now - LAST_CHAT_TIME.getOrDefault(player.getUUID(), 0L) < 40) {
            return;
        }
        LAST_CHAT.put(player.getUUID(), text);
        LAST_CHAT_TIME.put(player.getUUID(), now);
        player.displayClientMessage(message, false);
    }

    public static void refreshRegeneration(LivingEntity entity, int duration, int amplifier, boolean ambient, boolean visible,
                                           boolean showIcon, int interval) {
        MobEffectInstance current = entity.getEffect(MobEffects.REGENERATION);
        if (current != null && (current.isInfiniteDuration() || current.getAmplifier() > amplifier)) return;

        if (current == null || current.getAmplifier() != amplifier) {
            entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, duration, amplifier, ambient, visible, showIcon));
        } else if (current.getDuration() <= interval) {
            int period = Math.max(1, 50 >> amplifier);
            int extra = (duration + period - 1) / period * period;
            entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, current.getDuration() + extra, amplifier, ambient, visible, showIcon));
        }
    }

    public static void sendStatus(LivingEntity entity, String key, Component title, Component value, float progress,
                                  int marks, int litMarks, int color, int ticks) {
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }
        PacketHandler.sendToPlayer(player, new AbilityStatusPacket(key, title, value, progress, marks, litMarks, color, ticks));
    }

    public static boolean isUndead(LivingEntity entity){
        if(BeyonderData.getPathway(entity).equals("death")) return true;

        return entity.getType().is(EntityTypeTags.UNDEAD);
    }

    public static boolean isUndeadOrEvil(LivingEntity entity) {
        return de.jakob.lotm.beyonders.abilities.sun.SunPurity.isEvil(entity);
    }

    public static void setArtifactScaling(LivingEntity entity, String path, int seq){
        entity.getData(ModAttachments.SKILL_SCALING_COMPONENT.get())
                .setScalingToSkill(true)
                .setSeq(seq)
                .setPath(path)
                .Sync(entity);
    }

    public static void removeArtifactScaling(LivingEntity entity){
        entity.getData(ModAttachments.SKILL_SCALING_COMPONENT.get())
                .setScalingToSkill(false)
                .setSeq(LOTMCraft.NON_BEYONDER_SEQ)
                .setPath("none")
                .Sync(entity);
    }

    public static boolean hasArtifactScaling(LivingEntity entity){
        return entity.getData(ModAttachments.SKILL_SCALING_COMPONENT.get()).getScaleToSkill();
    }

    public static int getArtifactScalingSeq(LivingEntity entity){
        return entity.getData(ModAttachments.SKILL_SCALING_COMPONENT.get()).getSeq();
    }

    public static int getSeqWithArt(LivingEntity entity, Ability ability){
        if(entity == null) return LOTMCraft.NON_BEYONDER_SEQ;
        return ability.artifactScalingMap.containsKey(entity.getUUID()) ?
                ability.artifactScalingMap.get(entity.getUUID()) : BeyonderData.getSequence(entity);
    }

    public static double getMultiplierWithArt(LivingEntity entity, Ability ability){
        return ability.artifactScalingMap.containsKey(entity.getUUID()) ? 1 : BeyonderData.getMultiplier(entity);
    }

    public static void sealAllTargetAbilities(LivingEntity source ,LivingEntity target, String cause, int ticks){
        AbilitySealedEvent event = new AbilitySealedEvent(source, target, ticks, cause);
        NeoForge.EVENT_BUS.post(event);
        if(event.isCanceled()) {
            return;
        }

        LivingEntity newTarget = event.getTargetEntity();
        int newDuration = event.getDuration();
        String newCause = event.getCause() != null ? event.getCause() : "";
        LivingEntity newSource = event.getSourceEntity();

        if (newTarget == null || newDuration <= 0) {
            return;
        }

        DisabledAbilitiesComponent component = newTarget.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT);
        component.disableAbilityUsageForTime(newCause, newDuration, newTarget);
    }

    public static void sealSpecificTargetAbility(LivingEntity source ,LivingEntity target, String ability, String cause, int ticks){
        AbilitySealedEvent event = new AbilitySealedEvent(source, target, ticks, cause, ability);
        NeoForge.EVENT_BUS.post(event);
        if(event.isCanceled()) {
            return;
        }

        LivingEntity newTarget = event.getTargetEntity();
        int newDuration = event.getDuration();
        String newCause = event.getCause() != null ? event.getCause() : "";
        LivingEntity newSource = event.getSourceEntity();
        String newAbility = event.getAbility();

        if (newTarget == null || newDuration <= 0 || newAbility == null) {
            return;
        }

        DisabledAbilitiesComponent component = newTarget.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT);
        component.disableSpecificAbilityForTime(newAbility, newCause, newDuration);
    }

    public static void setTargetLuck(LivingEntity source, LivingEntity target, int luck) {
        if (target == null) return;

        LuckComponent comp = target.getData(ModAttachments.LUCK_COMPONENT);

        int oldLuck = comp.getLuck();
        luck = Mth.clamp(luck, LuckComponent.HARD_MIN, LuckComponent.HARD_MAX);
        boolean isLuckIncreased = luck > oldLuck;

        LuckSetEvent event = new LuckSetEvent(source, target, luck, isLuckIncreased);
        NeoForge.EVENT_BUS.post(event);

        if (event.isCanceled()) {
            return;
        }

        LivingEntity newTarget = event.getTargetEntity();
        if (newTarget == null) return;

        int newLuck = event.getLuck();

        comp = newTarget.getData(ModAttachments.LUCK_COMPONENT);
        comp.setLuck(newLuck);
    }

    public static void addTargetLuck(LivingEntity source, LivingEntity target, int amount) {
        if (target == null) return;

        LuckComponent comp = target.getData(ModAttachments.LUCK_COMPONENT);
        if (amount > 0) amount = SoothsayerMythic.gain(target, amount);
        setTargetLuck(source, target, comp.getLuck() + amount);
    }

    public static void addTargetLuckWithMax(LivingEntity source, LivingEntity target, int amount, int max) {
        if (target == null) return;

        LuckComponent comp = target.getData(ModAttachments.LUCK_COMPONENT);

        int currentLuck = comp.getLuck();
        if (amount > 0) amount = SoothsayerMythic.gain(target, amount);
        int proposedLuck = (amount >= 0 && currentLuck + amount > max) ? max : currentLuck + amount;

        setTargetLuck(source, target, proposedLuck);
    }

    public static void addTargetLuckWithMin(LivingEntity source, LivingEntity target, int amount, int min) {
        if (target == null) return;

        LuckComponent comp = target.getData(ModAttachments.LUCK_COMPONENT);

        int currentLuck = comp.getLuck();
        int proposedLuck = (amount < 0 && currentLuck + amount < min) ? min : currentLuck + amount;

        setTargetLuck(source, target, proposedLuck);
    }

    public static void refund(Player player, Ability ability) {
        refund(player, ability, true, true);
    }

    public static void refund(Player player, Ability ability, boolean cd, boolean sp) {
        if(cd) {
            player.getData(ModAttachments.COOLDOWN_COMPONENT).setCooldown(ability.getId(), 0);
            AbilityCooldownComponent.syncToClient(player);
        }
        if(sp) BeyonderData.incrementSpirituality(player, ability.spiritualityCost(BeyonderData.getSequence(player)) * BeyonderData.getSpiritualityCostMultiplier());
    }

}

