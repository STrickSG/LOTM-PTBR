package de.jakob.lotm.rewards;

import java.util.Locale;
import java.util.Set;

/**
 * A submitted player skin that beyonder NPCs occasionally wear.
 * The texture lives at {@code assets/lotmcraft/textures/entity/npc/contest/<id>.png} (a normal 64x64 Minecraft skin).
 *
 * @param id       file name of the texture without ".png", lowercase, no spaces
 * @param owner    who submitted it (credit only, shown in /cosmetic list)
 * @param slim     true for Alex-style (3px arm) skins
 * @param pathways pathways whose NPCs may wear it; empty = any pathway
 */
public record RewardSkin(String id, String owner, boolean slim, Set<String> pathways) {

    public static final String SKIN_PREFIX = "npc/contest/";

    public static RewardSkin of(String id, String owner) {
        return new RewardSkin(id.toLowerCase(Locale.ROOT), owner, false, Set.of());
    }

    public RewardSkin slimArms() {
        return new RewardSkin(id, owner, true, pathways);
    }

    public RewardSkin pathways(String... pathways) {
        return new RewardSkin(id, owner, slim, Set.of(pathways));
    }

    public String skinName() {
        return SKIN_PREFIX + id;
    }

    public boolean allows(String pathway) {
        return pathways.isEmpty() || pathways.contains(pathway);
    }
}
