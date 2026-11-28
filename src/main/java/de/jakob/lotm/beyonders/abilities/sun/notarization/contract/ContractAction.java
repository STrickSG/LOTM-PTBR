package de.jakob.lotm.beyonders.abilities.sun.notarization.contract;

import net.minecraft.network.chat.Component;

public enum ContractAction {
    EXCHANGE("exchange", true),
    NOT_KILL("not_kill", false),
    NOT_DAMAGE("not_damage", false),
    NOT_BE_NEAR("not_be_near", false),
    NOT_BREAK_ALLIANCE("not_break_alliance", false),
    NOT_ALLY("not_ally", false),
    NOT_GO_NEAR("not_go_near", false);

    private final String key;
    private final boolean deadline;

    ContractAction(String key, boolean deadline) {
        this.key = key;
        this.deadline = deadline;
    }

    public String key() { return key; }
    public boolean isDeadline() { return deadline; }
    public int getId() { return ordinal(); }
    public boolean needsItems() { return this == EXCHANGE; }
    public boolean needsPosition() { return this == NOT_GO_NEAR; }
    public boolean bindsBoth() { return this == EXCHANGE; }

    public Component displayName() { return Component.translatable("contractnotary.action." + key); }
    public Component description() { return Component.translatable("contractnotary.action." + key + ".desc"); }

    public static ContractAction byId(int id) {
        ContractAction[] v = values();
        return id >= 0 && id < v.length ? v[id] : null;
    }
}
