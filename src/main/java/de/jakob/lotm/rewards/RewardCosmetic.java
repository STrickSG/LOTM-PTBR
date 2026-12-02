package de.jakob.lotm.rewards;

import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Unlike {@link RewardEffect} it shows on anyone (beyonder or not) unless a pathway or sequence range narrows it. */
public final class RewardCosmetic {

    public enum Look {
        GLITCH_CROWN,
        CHAIN_GLASSES,
        MONOCLE_RAVEN,
        ANGEL_WINGS,
        DOOR_ORBIT
    }

    public final String id;
    public final Look look;
    public final List<RewardOwner> owners;
    public final Set<String> pathways;
    /** Inclusive sequence range; 9 is the weakest, 0 the strongest. Only checked together with {@link #pathways}. */
    public final int strongestSequence, weakestSequence;
    /** While shown, the Sun Halo ability skips its photon halo so the two don't stack. */
    public final boolean replacesSunHalo;

    private RewardCosmetic(Builder b) {
        this.id = b.id;
        this.look = b.look;
        this.owners = List.copyOf(b.owners);
        this.pathways = Set.copyOf(b.pathways);
        this.strongestSequence = b.strongestSequence;
        this.weakestSequence = b.weakestSequence;
        this.replacesSunHalo = b.replacesSunHalo;
    }

    public static Builder builder(String id, Look look) {
        return new Builder(id, look);
    }

    public boolean conditionsMet(ServerPlayer player) {
        if (pathways.isEmpty()) return true;
        if (!BeyonderData.isBeyonder(player)) return false;
        if (!pathways.contains(BeyonderData.getPathway(player))) return false;
        int sequence = BeyonderData.getSequence(player);
        return sequence >= strongestSequence && sequence <= weakestSequence;
    }

    public String describeConditions() {
        List<String> parts = new ArrayList<>();
        if (pathways.isEmpty()) parts.add("always");
        else parts.add("pathway " + String.join("/", pathways));
        if (!pathways.isEmpty() && (strongestSequence > 0 || weakestSequence < 9)) parts.add("sequence " + weakestSequence + "-" + strongestSequence);
        if (replacesSunHalo) parts.add("hides the Sun Halo");
        return String.join(", ", parts);
    }

    public static final class Builder {
        private final String id;
        private final Look look;
        private final List<RewardOwner> owners = new ArrayList<>();
        private Set<String> pathways = Set.of();
        private int strongestSequence = 0, weakestSequence = 9;
        private boolean replacesSunHalo = false;

        private Builder(String id, Look look) {
            this.id = id;
            this.look = look;
        }

        public Builder owner(String name) {
            owners.add(RewardOwner.of(name));
            return this;
        }

        public Builder owner(String name, String uuid) {
            owners.add(RewardOwner.of(name, uuid));
            return this;
        }

        public Builder pathways(String... pathways) {
            this.pathways = Set.of(pathways);
            return this;
        }

        /** Only between these sequences, inclusive, in either order (e.g. {@code sequences(5, 0)} = sequence 5 or stronger). */
        public Builder sequences(int a, int b) {
            this.strongestSequence = Math.min(a, b);
            this.weakestSequence = Math.max(a, b);
            return this;
        }

        public Builder replacesSunHalo() {
            this.replacesSunHalo = true;
            return this;
        }

        public RewardCosmetic build() {
            if (owners.isEmpty()) throw new IllegalStateException("Reward cosmetic " + id + " has no owner");
            return new RewardCosmetic(this);
        }
    }
}
