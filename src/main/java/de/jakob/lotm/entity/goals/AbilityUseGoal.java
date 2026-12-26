package de.jakob.lotm.entity.goals;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.Definitions;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.attachments.MarionetteComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class AbilityUseGoal extends Goal {
    private final Mob entity;
    private final Random random = new Random();

    private int castDelay = 0;
    private Ability lastUsed = null;

    private static final int OUT_OF_COMBAT_CHECK_INTERVAL = 100;
    private int outOfCombatTimer = 0;

    private final boolean ignoreUsageConditions;
    private List<Ability> presetAbilities = null;

    public AbilityUseGoal(Mob entity) {
        this.entity = entity;
        this.ignoreUsageConditions = false;
        this.setFlags(EnumSet.noneOf(Flag.class));
    }

    public AbilityUseGoal(Mob entity, List<Ability> usableAbilities) {
        this.entity = entity;
        this.presetAbilities = usableAbilities;
        this.ignoreUsageConditions = true;
        this.setFlags(EnumSet.noneOf(Flag.class));
    }

    @Override
    public boolean canUse() {
        if (NPCAI.hasTarget(entity)) {
            return true;
        }

        outOfCombatTimer++;
        if (outOfCombatTimer >= OUT_OF_COMBAT_CHECK_INTERVAL) {
            outOfCombatTimer = 0;
            boolean needsRecovery = NPCAI.health(entity) < 0.8f || NPCAI.hasHarmfulEffect(entity);
            return random.nextInt(100) < (needsRecovery ? 50 : 2);
        }

        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return NPCAI.hasTarget(entity);
    }

    @Override
    public void start() {
        castDelay = NPCAI.hasTarget(entity) ? 5 + random.nextInt(10) : 0;
    }

    @Override
    public void tick() {
        if (castDelay > 0) {
            castDelay--;
            return;
        }

        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }

        List<Ability> abilities = presetAbilities == null ? getUsableAbilities(entity) : presetAbilities;
        boolean inCombat = NPCAI.hasTarget(entity);

        Ability used = abilities.isEmpty() ? null : useAbility(level, abilities);
        if (used != null) lastUsed = used;

        if (inCombat) {
            castDelay = combatCastDelay(used != null);
        } else {
            castDelay = 100 + random.nextInt(100);
        }
    }

    private int combatCastDelay(boolean cast) {
        if (!cast) return 4 + random.nextInt(6);
        int sequence = Math.clamp(BeyonderData.getSequence(entity), 0, 9);
        int base = 12 + sequence * 3;
        return base + random.nextInt(base / 2 + 1);
    }

    private Ability useAbility(ServerLevel level, List<Ability> abilities) {
        LivingEntity target = NPCAI.target(entity);
        boolean canSeeTarget = target != null && entity.hasLineOfSight(target);

        List<Ability> candidates = new ArrayList<>();
        for (Ability ability : abilities) {
            if (!ignoreUsageConditions && !ability.canUse(entity)) continue;

            if (ability instanceof ToggleAbility toggle && toggle.isActiveForEntity(entity)) {
                if (toggle.shouldNPCStop(entity)) candidates.add(ability);
                continue;
            }

            if (target != null && ability.hasOptimalDistance && !canSeeTarget) continue;

            if (!ability.shouldUseAbility(entity)) continue;

            candidates.add(ability);
        }

        Ability selected = selectWeightedAbility(candidates);
        if (selected == null) return null;

        if (target != null) aimAt(target);

        if (!ignoreUsageConditions)
            selected.useAbility(level, entity);
        else
            selected.useAbility(level, entity, false, false, false, false);
        return selected;
    }

    private void aimAt(LivingEntity target) {
        Vec3 eye = entity.getEyePosition();
        Vec3 aim = target.getEyePosition().subtract(0, target.getEyeHeight() * 0.4, 0);
        Vec3 delta = aim.subtract(eye);
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, horizontal));
        entity.setYRot(yaw);
        entity.setXRot(pitch);
        entity.yRotO = yaw;
        entity.xRotO = pitch;
        entity.setYHeadRot(yaw);
        entity.yBodyRot = yaw;
    }

    private Ability selectWeightedAbility(List<Ability> abilities) {
        if (abilities.isEmpty()) {
            return null;
        }

        double distance = NPCAI.distance(entity);
        boolean hasTarget = distance != Double.MAX_VALUE;

        double[] weights = new double[abilities.size()];
        double total = 0;
        for (int i = 0; i < abilities.size(); i++) {
            Ability ability = abilities.get(i);
            double weight = Math.max(0.05, ability.getNPCPriority(entity));

            int tier = Math.clamp(ability.lowestSequenceUsable(), 0, 9);
            weight *= 1.0 + (9 - tier) * 0.12;

            if (hasTarget && ability.hasOptimalDistance) {
                double tolerance = Math.max(3.0, ability.optimalDistance * 0.5);
                double offset = Math.abs(distance - ability.optimalDistance) / tolerance;
                weight *= Math.max(0.15, 1.0 / (1.0 + offset * offset));
            }

            if (ability == lastUsed) weight *= 0.35;

            weights[i] = weight;
            total += weight;
        }

        double roll = random.nextDouble() * total;
        for (int i = 0; i < abilities.size(); i++) {
            roll -= weights[i];
            if (roll <= 0) return abilities.get(i);
        }
        return abilities.getLast();
    }

    public static boolean hasRangedOption(Mob mob) {
        List<Ability> usableAbilities = getUsableAbilities(mob);
        if (usableAbilities.isEmpty()) {
            return false;
        }

        return usableAbilities.stream().anyMatch(ability -> ability.hasOptimalDistance && ability.optimalDistance > 4);
    }

    public static ArrayList<Ability> getUsableAbilities(LivingEntity entity) {
        if (Definitions.isDefinedSubstitute(entity)) return new ArrayList<>();

        String pathway = BeyonderData.getPathway(entity);
        int sequence = BeyonderData.getSequence(entity);

        ArrayList<Ability> usableAbilities = new ArrayList<>();

        LOTMCraft.abilityHandler.getByPathwayAndSequence(pathway, sequence).stream()
                .filter(a -> a.canBeUsedByNPC)
                .forEach(usableAbilities::add);

        MarionetteComponent component = entity.getData(ModAttachments.MARIONETTE_COMPONENT.get());
        if (component.isMarionette() && component.hasWorm()) {
            Player controller = getController(entity);
            if (controller != null && BeyonderData.isBeyonder(controller)) {
                String controllerPathway = BeyonderData.getPathway(controller);
                int controllerSequence = BeyonderData.getSequence(controller);
                LOTMCraft.abilityHandler.getByPathwayAndSequence(controllerPathway, controllerSequence).stream()
                        .filter(a -> a.canBeUsedByNPC)
                        .filter(a -> !usableAbilities.contains(a))
                        .forEach(usableAbilities::add);
            }
        }
        return usableAbilities;
    }

    private static Player getController(LivingEntity entity) {
        MarionetteComponent component = entity.getData(ModAttachments.MARIONETTE_COMPONENT.get());
        if (!component.isMarionette()) {
            return null;
        }

        try {
            UUID controllerUUID = UUID.fromString(component.getControllerUUID());
            Player controller = entity.level().getPlayerByUUID(controllerUUID);
            return (controller != null && controller.isAlive()) ? controller : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
