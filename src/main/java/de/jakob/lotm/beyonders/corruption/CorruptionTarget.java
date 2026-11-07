package de.jakob.lotm.beyonders.corruption;

public enum CorruptionTarget {
    // Only the pathway currently responsible for the target's Beyonder identity.
    CURRENT_PATHWAY,
    // A single pathway chosen by the source, even if the target does not have it.
    SPECIFIC_PATHWAY,
    // Every pathway on the target's Beyonder Map, each receiving the full amount
    ALL_PATHWAYS
}