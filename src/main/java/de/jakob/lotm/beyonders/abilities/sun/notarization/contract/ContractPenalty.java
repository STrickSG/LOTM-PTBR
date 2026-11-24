package de.jakob.lotm.beyonders.abilities.sun.notarization.contract;

import net.minecraft.network.chat.Component;

public enum ContractPenalty {
    SEALING("sealing", -1),
    DEATH("death", -1),
    DEATH_WITHOUT_RECOURSE("death_without_recourse", 0);

    private final String key;
    private final int maxSequence;

    ContractPenalty(String key, int maxSequence) {
        this.key = key;
        this.maxSequence = maxSequence;
    }

    public String key() { return key; }
    public int getId() { return ordinal(); }

    public boolean availableTo(int notarySeq) {
        return maxSequence < 0 || notarySeq <= maxSequence;
    }

    public boolean kills() { return this != SEALING; }

    public Component displayName() { return Component.translatable("contractnotary.penalty." + key); }

    public static ContractPenalty byId(int id) {
        ContractPenalty[] v = values();
        return id >= 0 && id < v.length ? v[id] : SEALING;
    }
}
