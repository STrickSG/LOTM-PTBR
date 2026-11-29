package de.jakob.lotm.rewards;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A personal photon effect a contest winner can toggle with {@code /cosmetic effect}. It only ever plays on beyonders;
 * the optional conditions narrow that further. Build one with {@link #builder(String, String)}.
 */
public final class RewardEffect {

    public enum Anchor { FEET, BODY, HEAD }

    public enum Mode {
        LOOP,
        REPEAT,
        ON_ABILITY_USE
    }

    public final String id;
    public final List<RewardOwner> owners;
    public final String fx;
    public final Mode mode;
    public final int interval;
    public final Anchor anchor;
    public final double yOffset;
    public final double scale;
    public final boolean rotateWithLook;
    public final Set<String> pathways;
    /** Inclusive sequence range; 9 is the weakest, 0 the strongest. */
    public final int strongestSequence, weakestSequence;
    public final Set<String> activeAbilities;
    public final Set<String> triggerAbilities;

    private RewardEffect(Builder b) {
        this.id = b.id;
        this.owners = List.copyOf(b.owners);
        this.fx = b.fx;
        this.mode = b.mode;
        this.interval = Math.max(1, b.interval);
        this.anchor = b.anchor;
        this.yOffset = b.yOffset;
        this.scale = b.scale;
        this.rotateWithLook = b.rotateWithLook;
        this.pathways = Set.copyOf(b.pathways);
        this.strongestSequence = b.strongestSequence;
        this.weakestSequence = b.weakestSequence;
        this.activeAbilities = Set.copyOf(b.activeAbilities);
        this.triggerAbilities = Set.copyOf(b.triggerAbilities);
    }

    public static Builder builder(String id, String fx) {
        return new Builder(id, fx);
    }

    public UUID instanceId(ServerPlayer player) {
        return UUID.nameUUIDFromBytes((player.getStringUUID() + "|" + id).getBytes());
    }

    public boolean conditionsMet(ServerPlayer player) {
        if (!BeyonderData.isBeyonder(player)) return false;
        if (!pathways.isEmpty() && !pathways.contains(BeyonderData.getPathway(player))) return false;
        int sequence = BeyonderData.getSequence(player);
        if (sequence < strongestSequence || sequence > weakestSequence) return false;
        if (!activeAbilities.isEmpty()) {
            boolean any = false;
            for (ToggleAbility ability : ToggleAbility.getActiveAbilitiesForEntity(player)) {
                if (activeAbilities.contains(ability.getId())) {
                    any = true;
                    break;
                }
            }
            if (!any) return false;
        }
        return true;
    }

    public boolean triggeredBy(Ability ability) {
        return triggerAbilities.isEmpty() || triggerAbilities.contains(ability.getId());
    }

    public String describeConditions() {
        List<String> parts = new ArrayList<>();
        parts.add("beyonder");
        if (!pathways.isEmpty()) parts.add("pathway " + String.join("/", pathways));
        if (strongestSequence > 0 || weakestSequence < 9) parts.add("sequence " + weakestSequence + "-" + strongestSequence);
        if (!activeAbilities.isEmpty()) parts.add("while " + String.join("/", activeAbilities) + " is active");
        if (mode == Mode.ON_ABILITY_USE) parts.add(triggerAbilities.isEmpty() ? "on any ability use" : "on using " + String.join("/", triggerAbilities));
        return String.join(", ", parts);
    }

    public static final class Builder {
        private final String id;
        private final String fx;
        private final List<RewardOwner> owners = new ArrayList<>();
        private Mode mode = Mode.LOOP;
        private int interval = 40;
        private Anchor anchor = Anchor.FEET;
        private double yOffset = 0;
        private double scale = 1;
        private boolean rotateWithLook = false;
        private Set<String> pathways = Set.of();
        private int strongestSequence = 0, weakestSequence = 9;
        private Set<String> activeAbilities = Set.of();
        private Set<String> triggerAbilities = Set.of();

        private Builder(String id, String fx) {
            this.id = id;
            this.fx = fx;
        }

        public Builder owner(String name) {
            owners.add(RewardOwner.of(name));
            return this;
        }

        public Builder owner(String name, String uuid) {
            owners.add(RewardOwner.of(name, uuid));
            return this;
        }

        public Builder loop() {
            this.mode = Mode.LOOP;
            return this;
        }

        public Builder every(int ticks) {
            this.mode = Mode.REPEAT;
            this.interval = ticks;
            return this;
        }

        public Builder onAbilityUse(String... abilityIds) {
            this.mode = Mode.ON_ABILITY_USE;
            this.triggerAbilities = Set.of(abilityIds);
            return this;
        }

        public Builder atFeet() { this.anchor = Anchor.FEET; return this; }
        public Builder atBody() { this.anchor = Anchor.BODY; return this; }
        public Builder atHead() { this.anchor = Anchor.HEAD; return this; }

        public Builder offset(double y) {
            this.yOffset = y;
            return this;
        }

        public Builder scale(double scale) {
            this.scale = scale;
            return this;
        }

        public Builder rotateWithLook() {
            this.rotateWithLook = true;
            return this;
        }

        public Builder pathways(String... pathways) {
            this.pathways = Set.of(pathways);
            return this;
        }

        public Builder sequence(int sequence) {
            return sequences(sequence, sequence);
        }

        /** Only between these sequences, inclusive, in either order (e.g. {@code sequences(5, 0)} = sequence 5 or stronger). */
        public Builder sequences(int a, int b) {
            this.strongestSequence = Math.min(a, b);
            this.weakestSequence = Math.max(a, b);
            return this;
        }

        public Builder whileActive(String... abilityIds) {
            this.activeAbilities = Set.of(abilityIds);
            return this;
        }

        public RewardEffect build() {
            if (owners.isEmpty()) throw new IllegalStateException("Reward effect " + id + " has no owner");
            return new RewardEffect(this);
        }
    }
}
