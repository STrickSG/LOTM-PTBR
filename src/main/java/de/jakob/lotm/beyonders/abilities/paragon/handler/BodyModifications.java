package de.jakob.lotm.beyonders.abilities.paragon.handler;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactItem;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.item.custom.BeyonderBloodItem;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import de.jakob.lotm.beyonders.permanentWounds.WoundData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

public final class BodyModifications {
    public static final int RAW_MEAT_PER_WEIGHT = 4;
    private static final List<Item> RAW_MEAT = List.of(Items.BEEF, Items.PORKCHOP, Items.MUTTON, Items.CHICKEN, Items.RABBIT);

    public record Requirement(String kind, Item item, int count, String pathway) {
        public static Requirement item(Item item, int count) {
            return new Requirement("item", item, count, "");
        }

        public static Requirement blood(String pathway) {
            return new Requirement("blood", Items.AIR, 1, pathway);
        }

        public static Requirement gems(int count) {
            return new Requirement("item", ModItems.SPIRITUALITY_GEM.get(), count, "");
        }

        public static Requirement artifact() {
            return new Requirement("artifact", Items.AIR, 1, "");
        }

        public static Requirement tool() {
            return new Requirement("tool", Items.AIR, 1, "");
        }

        public static Requirement shulker() {
            return new Requirement("shulker", Items.AIR, 1, "");
        }

        public static Requirement characteristic(int sequence) {
            return new Requirement("characteristic", Items.AIR, 1, String.valueOf(sequence));
        }

        Predicate<ItemStack> matcher() {
            return switch (kind) {
                case "blood" -> stack -> stack.getItem() instanceof BeyonderBloodItem && pathway.equals(stack.get(ModDataComponents.BLOOD_PATHWAY));
                case "artifact" -> stack -> stack.getItem() instanceof SealedArtifactItem && stack.has(ModDataComponents.SEALED_ARTIFACT_DATA) && !stack.has(ModDataComponents.MANUFACTURED_EXPIRES);
                case "tool" -> InstalledTools::installable;
                case "shulker" -> stack -> stack.getItem() instanceof BlockItem block && block.getBlock() instanceof ShulkerBoxBlock;
                case "characteristic" -> stack -> stack.getItem() instanceof BeyonderCharacteristicItem characteristic
                        && String.valueOf(characteristic.getSequence()).equals(pathway);
                default -> stack -> stack.is(item);
            };
        }

        public String encode() {
            return switch (kind) {
                case "item" -> "item:" + BuiltInRegistries.ITEM.getKey(item) + ":" + count;
                case "blood" -> "blood:" + pathway + ":" + count;
                case "characteristic" -> "characteristic:" + pathway + ":" + count;
                default -> kind + ":" + count;
            };
        }
    }

    public record Modification(String id, int weight, int maxSequence, String group, String scope, List<Requirement> requirements) {
        public boolean forPlayers() {
            return !scope.equals(SCOPE_GOLEM);
        }

        public boolean forGolems() {
            return !scope.equals(SCOPE_PLAYER);
        }
    }

    public static final char INSTANCE_SEPARATOR = '#';
    public static final String SCOPE_BOTH = "both";
    public static final String SCOPE_PLAYER = "player";
    public static final String SCOPE_GOLEM = "golem";
    public static final String DISGUISE_PREFIX = "disguise_";
    public static final List<String> DISGUISES = List.of("minecraft:villager", "minecraft:wandering_trader", "minecraft:witch", "minecraft:pillager",
            "minecraft:vindicator", "minecraft:evoker", "lotmcraft:beyonder_npc");

    private static final Map<String, Modification> MODIFICATIONS = new LinkedHashMap<>();

    private static void add(String id, int weight, int maxSequence, String group, Requirement... requirements) {
        add(id, weight, maxSequence, group, SCOPE_BOTH, requirements);
    }

    private static void add(String id, int weight, int maxSequence, String group, String scope, Requirement... requirements) {
        MODIFICATIONS.put(id, new Modification(id, weight, maxSequence, group, scope, List.of(requirements)));
    }

    public static WoundData.BodyPart prostheticPart(String modificationId) {
        return switch (modificationId) {
            case "prosthetic_left_arm" -> WoundData.BodyPart.LEFT_ARM;
            case "prosthetic_right_arm" -> WoundData.BodyPart.RIGHT_ARM;
            case "prosthetic_left_leg" -> WoundData.BodyPart.LEFT_LEG;
            case "prosthetic_right_leg" -> WoundData.BodyPart.RIGHT_LEG;
            default -> null;
        };
    }

    public static String disguiseModel(String modificationId) {
        if (!modificationId.startsWith(DISGUISE_PREFIX)) return null;
        String key = modificationId.substring(DISGUISE_PREFIX.length());
        for (String model : DISGUISES) {
            if (model.substring(model.indexOf(':') + 1).equals(key)) return model;
        }
        return null;
    }

    private static void ensureRegistered() {
        if (!MODIFICATIONS.isEmpty()) return;
        add("cognition_speed", 1, 3, "", Requirement.item(Items.COPPER_INGOT, 3), Requirement.item(Items.REDSTONE, 2));
        add("mental_resistance", 1, 3, "", SCOPE_PLAYER, Requirement.item(Items.GOLD_INGOT, 5), Requirement.item(Items.DIAMOND, 1));
        add("gigantification", 2, 3, "", Requirement.item(Items.IRON_BLOCK, 1), Requirement.item(Items.NETHERITE_INGOT, 2));
        add("muscle_microfilaments", 1, 4, "", Requirement.item(Items.GOLD_INGOT, 3), Requirement.item(Items.BLAZE_ROD, 2));
        add("ageless_vessel", 5, 2, "", SCOPE_PLAYER, Requirement.item(Items.NETHERITE_BLOCK, 5), Requirement.gems(32));
        add("artificial_gills", 1, 4, "", Requirement.item(Items.IRON_INGOT, 3), Requirement.item(Items.COPPER_INGOT, 2));
        add("armour_plates_iron", 1, 4, "armour", Requirement.item(Items.IRON_BLOCK, 2));
        add("armour_plates_diamond", 1, 4, "armour", Requirement.item(Items.DIAMOND_BLOCK, 2));
        add("armour_plates_netherite", 1, 4, "armour", Requirement.item(Items.NETHERITE_BLOCK, 2));
        add("mechanical_stomach", 1, 4, "", SCOPE_PLAYER, Requirement.item(Items.IRON_INGOT, 4), Requirement.item(Items.EMERALD, 1));
        add("element_resistant_skin", 1, 4, "", Requirement.item(Items.IRON_INGOT, 5), Requirement.item(Items.NETHERITE_BLOCK, 1));
        add("sanctified_warding", 1, 4, "", Requirement.item(Items.GOLD_INGOT, 5), Requirement.blood("sun"));
        add("accursed_warding", 1, 4, "", Requirement.item(Items.GOLD_INGOT, 5), Requirement.blood("abyss"));
        add("cell_division", 1, 4, "", Requirement.item(Items.GOLD_INGOT, 5), Requirement.item(Items.TURTLE_EGG, 1));
        add("lung_filters", 1, 4, "", Requirement.item(Items.GOLD_INGOT, 5), Requirement.item(Items.LAPIS_LAZULI, 3));
        add("hormone_receptors", 1, 4, "", Requirement.item(Items.NETHERITE_INGOT, 2), Requirement.item(Items.DRAGON_BREATH, 1));
        add("liver_kidneys", 1, 4, "", Requirement.item(Items.GOLD_INGOT, 5), Requirement.item(Items.REDSTONE, 5));
        add("ocular_enhancement", 1, 4, "", Requirement.item(Items.DIAMOND, 2), Requirement.item(Items.QUARTZ, 8));
        add("prosthetic_left_arm", 1, 4, "", SCOPE_PLAYER, Requirement.item(Items.IRON_INGOT, 8), Requirement.item(Items.REDSTONE, 4));
        add("prosthetic_right_arm", 1, 4, "", SCOPE_PLAYER, Requirement.item(Items.IRON_INGOT, 8), Requirement.item(Items.REDSTONE, 4));
        add("prosthetic_left_leg", 1, 4, "", SCOPE_PLAYER, Requirement.item(Items.IRON_INGOT, 10), Requirement.item(Items.PISTON, 1));
        add("prosthetic_right_leg", 1, 4, "", SCOPE_PLAYER, Requirement.item(Items.IRON_INGOT, 10), Requirement.item(Items.PISTON, 1));
        add("bone_density", 1, 4, "", Requirement.item(Items.COPPER_INGOT, 2), Requirement.item(Items.FEATHER, 5));
        add("propulsion", 1, 4, "", SCOPE_PLAYER, Requirement.item(Items.IRON_INGOT, 4), Requirement.item(Items.ELYTRA, 1));
        add("installed_artifact", 1, 3, "", SCOPE_PLAYER, Requirement.artifact(), Requirement.shulker());
        add(InstalledTools.ID, 1, 4, "", Requirement.tool(), Requirement.shulker());
        add("size_manipulation", 1, 4, "", SCOPE_GOLEM, Requirement.item(Items.GOLD_INGOT, 5), Requirement.shulker());
        for (String model : DISGUISES) {
            add(DISGUISE_PREFIX + model.substring(model.indexOf(':') + 1), 1, 4, "disguise", SCOPE_GOLEM,
                    Requirement.item(Items.IRON_INGOT, 3), Requirement.item(Items.LAPIS_BLOCK, 2));
        }
    }

    private BodyModifications() {
    }

    public static List<Modification> all() {
        ensureRegistered();
        return new ArrayList<>(MODIFICATIONS.values());
    }

    public static Modification get(String id) {
        ensureRegistered();
        return MODIFICATIONS.get(id);
    }

    public static Set<String> installed(LivingEntity entity) {
        return entity.getData(ModAttachments.BODY_MODIFICATIONS);
    }

    public static String baseId(String entry) {
        int separator = entry.indexOf(INSTANCE_SEPARATOR);
        return separator < 0 ? entry : entry.substring(0, separator);
    }

    public static int count(Set<String> installed, String id) {
        int total = 0;
        for (String entry : installed) {
            if (baseId(entry).equals(id)) total++;
        }
        return total;
    }

    public static int count(LivingEntity entity, String id) {
        if (!entity.hasData(ModAttachments.BODY_MODIFICATIONS) || PrinciplesAuthorityHandler.disruptsModifications(entity)) return 0;
        return count(installed(entity), id);
    }

    public static boolean stackable(Modification modification, boolean onGolem) {
        return modification.id().equals("installed_artifact") || modification.id().equals(InstalledTools.ID) || (onGolem && modification.id().equals("gigantification"));
    }

    public static void addInstance(Set<String> installed, String id) {
        if (!installed.contains(id)) {
            installed.add(id);
            return;
        }
        int index = 2;
        while (installed.contains(id + INSTANCE_SEPARATOR + index)) index++;
        installed.add(id + INSTANCE_SEPARATOR + index);
    }

    public static void removeInstance(Set<String> installed, String id) {
        String last = null;
        int highest = 0;
        for (String entry : installed) {
            if (!baseId(entry).equals(id)) continue;
            int separator = entry.indexOf(INSTANCE_SEPARATOR);
            int index = separator < 0 ? 1 : Integer.parseInt(entry.substring(separator + 1));
            if (index > highest) {
                highest = index;
                last = entry;
            }
        }
        if (last != null) installed.remove(last);
    }

    public static boolean has(LivingEntity entity, String id) {
        return count(entity, id) > 0;
    }

    public static int weight(LivingEntity entity) {
        if (!entity.hasData(ModAttachments.BODY_MODIFICATIONS)) return 0;
        int total = 0;
        for (String id : installed(entity)) {
            Modification modification = get(baseId(id));
            if (modification != null) total += modification.weight();
        }
        return total;
    }

    public static float capReductionPerWeight(LivingEntity entity) {
        int sequence = BeyonderData.isBeyonder(entity) ? BeyonderData.getSequence(entity, false, true) : 9;
        if (!"paragon".equals(BeyonderData.getPathway(entity))) return 0.07f;
        if (sequence <= 0) return 0.005f;
        if (sequence <= 2) return 0.01f;
        return 0.025f;
    }

    public static float capReduction(Player player) {
        return weight(player) * capReductionPerWeight(player);
    }

    public static boolean meets(Player player, Modification modification) {
        return meets(player, modification.requirements());
    }

    private static int count(Player player, Predicate<ItemStack> matcher) {
        int total = 0;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && matcher.test(stack)) total += stack.getCount();
        }
        return total;
    }

    private static List<ItemStack> take(Player player, Predicate<ItemStack> matcher, int amount) {
        List<ItemStack> taken = new ArrayList<>();
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && amount > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty() || !matcher.test(stack)) continue;
            int removed = Math.min(amount, stack.getCount());
            taken.add(stack.split(removed));
            amount -= removed;
        }
        return taken;
    }

    public static ItemStack consume(Player player, Modification modification) {
        return consume(player, modification.requirements());
    }

    public static boolean meets(Player player, List<Requirement> requirements) {
        if (player.isCreative()) return requirements.stream().filter(BodyModifications::special).allMatch(requirement -> count(player, requirement.matcher()) >= requirement.count());
        for (Requirement requirement : requirements) {
            if (count(player, requirement.matcher()) < requirement.count()) return false;
        }
        return true;
    }

    private static boolean special(Requirement requirement) {
        return requirement.kind().equals("artifact") || requirement.kind().equals("characteristic") || requirement.kind().equals("tool");
    }

    public static ItemStack consume(Player player, List<Requirement> requirements) {
        ItemStack special = ItemStack.EMPTY;
        for (Requirement requirement : requirements) {
            if (player.isCreative() && !special(requirement)) continue;
            List<ItemStack> taken = take(player, requirement.matcher(), requirement.count());
            if (special(requirement) && !taken.isEmpty()) special = taken.getFirst();
        }
        return special;
    }

    public static boolean canUndo(Player player, Modification modification) {
        return player.isCreative() || count(player, stack -> RAW_MEAT.contains(stack.getItem())) >= modification.weight() * RAW_MEAT_PER_WEIGHT;
    }

    public static void consumeUndo(Player player, Modification modification) {
        if (!player.isCreative()) take(player, stack -> RAW_MEAT.contains(stack.getItem()), modification.weight() * RAW_MEAT_PER_WEIGHT);
    }

    public static void setInstalled(LivingEntity entity, Set<String> modifications) {
        entity.setData(ModAttachments.BODY_MODIFICATIONS, new HashSet<>(modifications));
    }
}
