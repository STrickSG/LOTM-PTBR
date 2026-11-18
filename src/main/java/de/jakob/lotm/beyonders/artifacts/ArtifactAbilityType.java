package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.ShieldItem;

import java.util.List;
import java.util.Locale;

public enum ArtifactAbilityType {
    ITEM,
    WEAPON,
    ARMOR,
    BLOCK;

    private static final List<String> WEAPON_WORDS = List.of("sword", "blade", "spear", "lance", "slash", "cleave", "strike", "punch", "fist", "claw",
            "bite", "arrow", "bolt", "bullet", "shot", "axe", "whip", "dagger", "cut", "pierce", "weapon", "hammer", "scythe", "knife", "stab");
    private static final List<String> ARMOR_WORDS = List.of("armor", "armour", "shield", "barrier", "skin", "defen", "protect", "ward", "guard",
            "resist", "immun", "halo", "aegis", "flesh", "scale", "shell", "mail");
    private static final List<String> BLOCK_WORDS = List.of("wall", "trap", "door", "domain", "kingdom", "field", "zone", "plant", "garden", "nest",
            "totem", "altar", "gate", "seal", "prison", "cage", "house", "forest", "tower", "fortress");

    private static boolean matches(String id, List<String> words) {
        for (String word : words) {
            if (id.contains(word)) return true;
        }
        return false;
    }

    public static ArtifactAbilityType classify(Ability ability) {
        String id = ability.getId().toLowerCase(Locale.ROOT);
        if (matches(id, WEAPON_WORDS)) return WEAPON;
        if (matches(id, ARMOR_WORDS)) return ARMOR;
        if (matches(id, BLOCK_WORDS)) return BLOCK;
        return ITEM;
    }

    public static ArtifactAbilityType ofItem(Item item) {
        if (item instanceof ArmorItem || item instanceof ShieldItem) return ARMOR;
        if (item instanceof SwordItem || item instanceof AxeItem || item instanceof TridentItem || item instanceof BowItem
                || item instanceof CrossbowItem || item instanceof MaceItem) return WEAPON;
        if (item instanceof BlockItem) return BLOCK;
        return ITEM;
    }

    public static ArtifactAbilityType ofBaseType(String baseType) {
        if (baseType == null || baseType.equals("item")) return null;
        return ITEM;
    }

    public static ArtifactAbilityType parse(String name) {
        try {
            return valueOf(name);
        } catch (IllegalArgumentException | NullPointerException e) {
            return ITEM;
        }
    }

    public String translationKey() {
        return "lotm.sealed_artifact.ability_type." + name().toLowerCase(Locale.ROOT);
    }
}
