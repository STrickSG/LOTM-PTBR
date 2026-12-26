package de.jakob.lotm.item;

import de.jakob.lotm.item.custom.ParagonSchematicItem;
import de.jakob.lotm.item.custom.IceAmuletItem;
import de.jakob.lotm.item.custom.DarknessSwordItem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.abyss.contract.ContractItem;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.FlameDevil.LavaSwordItem;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.Shapeshifter.SkinMaskItem;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactItem;
import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.data.ModTags;
import de.jakob.lotm.item.custom.*;
import de.jakob.lotm.item.custom.moon.FruitOfLifeItem;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import de.jakob.lotm.item.custom.MedicineItem;
import de.jakob.lotm.item.custom.WoundTreatmentItem;
import de.jakob.lotm.beyonders.permanentWounds.InjuryType;
import java.util.Set;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

public class ModItems {
    private static final Tier PAPER_TOOL_TIER = new SimpleTier(
            BlockTags.INCORRECT_FOR_IRON_TOOL, 15, 6.0F, 2.0F, 14, () -> Ingredient.of(Items.PAPER));
    public static final Tier CONJURED_TOOL_TIER = new SimpleTier(
            BlockTags.INCORRECT_FOR_IRON_TOOL, 2000, 12.0F, 8.0F, 14, () -> Ingredient.EMPTY);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(LOTMCraft.MOD_ID);
    public static final Tier HOLY_TOOL_TIER = new SimpleTier(
            BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2031, 9.0F, 4.0F, 15, () -> Ingredient.of(Items.NETHERITE_INGOT));


    public static final DeferredItem<Item> FOOL_Card = ITEMS.registerItem("fool_card", Item::new, new Item.Properties());
    public static final DeferredItem<Item> MYSTERIOUS_SILVER_PLATE = ITEMS.registerItem("mysterious_silver_plate", Item::new, new Item.Properties());
    public static final DeferredItem<Item> ONE_POUND = ITEMS.registerItem("one_pound", Item::new, new Item.Properties());
    public static final DeferredItem<Item> ONE_SOLI = ITEMS.registerItem("one_soli", Item::new, new Item.Properties());
    /** O convite para a reunião de Beyonders de um reino de NPC */
    public static final DeferredItem<Item> GATHERING_INVITATION = ITEMS.registerItem("gathering_invitation",
            de.jakob.lotm.addons.colonies.GatheringInvitationItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> CRYSTAL_BALL = ITEMS.registerItem("crystal_ball", Item::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> BLOOD_LANCET = ITEMS.registerItem("blood_lancet", BloodLancetItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> CHARM = ITEMS.registerItem("charm", CharmItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> SPIRITUALITY_GEM = ITEMS.registerItem("spirituality_gem", SpiritualityGemItem::new, new Item.Properties().stacksTo(64));
    public static final DeferredItem<Item> MEDICINE = ITEMS.registerItem("medicine", MedicineItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> BANDAGE = ITEMS.registerItem("bandage", properties -> new WoundTreatmentItem(properties, Set.of(InjuryType.CUT, InjuryType.LACERATION, InjuryType.PUNCTURE), 0.5f, 40, false), new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> SPLINT = ITEMS.registerItem("splint", properties -> new WoundTreatmentItem(properties, Set.of(InjuryType.FRACTURE, InjuryType.SPRAIN), 3f, 100, false), new Item.Properties().stacksTo(8));
    public static final DeferredItem<Item> BURN_SALVE = ITEMS.registerItem("burn_salve", properties -> new WoundTreatmentItem(properties, Set.of(InjuryType.BURN, InjuryType.FROSTBITE), 0.5f, 60, false), new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> COLD_COMPRESS = ITEMS.registerItem("cold_compress", properties -> new WoundTreatmentItem(properties, Set.of(InjuryType.BRUISE, InjuryType.CONCUSSION), 0.5f, 40, false), new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> SURGICAL_KIT = ITEMS.registerItem("surgical_kit", properties -> new WoundTreatmentItem(properties, Set.of(InjuryType.INTERNAL_BLEEDING, InjuryType.ORGAN_PUNCTURE, InjuryType.ORGAN_RUPTURE), 0.35f, 200, true), new Item.Properties().stacksTo(4));
    public static final DeferredItem<Item> BLANK_CHARM = ITEMS.registerItem("blank_charm", Item::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> STORY_OF_CIVILIZATION = ITEMS.registerItem("story_of_civilization", StoryOfCivilizationItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> GOLEM_FIGURINE = ITEMS.registerItem("golem_figurine", GolemFigurineItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> CANE = ITEMS.registerItem("cane", Item::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> MOD_ICON = ITEMS.registerItem("lotm_icon", Item::new, new Item.Properties());
    public static final DeferredItem<Item> PAPER_FIGURINE_SUBSTITUTE = ITEMS.registerItem("paper_figurine_substitute", Item::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> MIRROR = ITEMS.registerItem("mirror", Item::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> SPELL_PARCHMENT = ITEMS.registerItem("spell_parchment", SpellParchmentItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> BLOOD = ITEMS.registerItem("blood", BeyonderBloodItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> SHADOW_BLADE = ITEMS.registerItem("shadow_blade", p -> new de.jakob.lotm.item.custom.ConjuredWeaponItem(de.jakob.lotm.item.custom.ConjuredWeaponItem.Kind.SHADOW, p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> BONE_BLADE = ITEMS.registerItem("bone_blade", p -> new de.jakob.lotm.item.custom.ConjuredWeaponItem(de.jakob.lotm.item.custom.ConjuredWeaponItem.Kind.BONE, p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> CULL_GREATSWORD = ITEMS.registerItem("cull_greatsword", p -> new de.jakob.lotm.item.custom.ConjuredWeaponItem(de.jakob.lotm.item.custom.ConjuredWeaponItem.Kind.CULL, p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> STORY_BOOK = ITEMS.registerItem("story_book", StoryBookItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> CONTRACT_ITEM = ITEMS.registerItem("contract", ContractItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> SKIN_MASK = ITEMS.registerItem("skin_mask", SkinMaskItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> LAVA_SWORD = ITEMS.register("lava_sword", () -> new LavaSwordItem(new Item.Properties()));
    public static final DeferredItem<Item> FRENZIED_SWORD = ITEMS.register("frenzied_sword", () -> new FrenziedSwordItem(new Item.Properties()));

    public static final DeferredItem<StructureMapItem> CITY_MAP =
            ITEMS.register("city_map", () -> new StructureMapItem(
                    ModTags.Structures.HIDEOUT,
                    "item.lotmcraft.city_map",
                    new Item.Properties()
            ));

    public static final DeferredItem<StructureMapItem> UNIQUENESS_MAP =
            ITEMS.register("uniqueness_map", () -> new StructureMapItem(
                    ModTags.Structures.UNIQUENESS_TEMPLE,
                    "item.lotmcraft.uniqueness_map",
                    new Item.Properties()
            ));

    private static final int DURABILITY = 37; // netherite multiplier

    public static final DeferredItem<ArmorItem> HOLY_HELMET = ITEMS.register("holy_helmet",
            () -> new ArmorItem(ModArmorMaterials.HOLY, ArmorItem.Type.HELMET,
                    new Item.Properties().fireResistant()
                            .durability(ArmorItem.Type.HELMET.getDurability(DURABILITY))));

    public static final DeferredItem<ArmorItem> HOLY_CHESTPLATE = ITEMS.register("holy_chestplate",
            () -> new ArmorItem(ModArmorMaterials.HOLY, ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().fireResistant()
                            .durability(ArmorItem.Type.CHESTPLATE.getDurability(DURABILITY))));

    public static final DeferredItem<ArmorItem> HOLY_LEGGINGS = ITEMS.register("holy_leggings",
            () -> new ArmorItem(ModArmorMaterials.HOLY, ArmorItem.Type.LEGGINGS,
                    new Item.Properties().fireResistant()
                            .durability(ArmorItem.Type.LEGGINGS.getDurability(DURABILITY))));

    public static final DeferredItem<ArmorItem> HOLY_BOOTS = ITEMS.register("holy_boots",
            () -> new ArmorItem(ModArmorMaterials.HOLY, ArmorItem.Type.BOOTS,
                    new Item.Properties().fireResistant()
                            .durability(ArmorItem.Type.BOOTS.getDurability(DURABILITY))));

    public static final DeferredItem<Item> HOLY_SWORD = ITEMS.registerItem("holy_sword",
            props -> new HolyWeaponItem(HOLY_TOOL_TIER,
                    props.attributes(SwordItem.createAttributes(HOLY_TOOL_TIER, 3, -2.4F)), 0.0F),
            new Item.Properties().fireResistant());

    public static final DeferredItem<Item> PAPER_SWORD = ITEMS.registerItem("paper_sword", props -> new SwordItem(PAPER_TOOL_TIER, props.attributes(SwordItem.createAttributes(PAPER_TOOL_TIER, 3, -2.4f))), new Item.Properties().durability(15));
    public static final DeferredItem<Item> PAPER_PICKAXE = ITEMS.registerItem("paper_pickaxe", props -> new PickaxeItem(PAPER_TOOL_TIER, props.attributes(PickaxeItem.createAttributes(PAPER_TOOL_TIER, 1, -2.8f))), new Item.Properties().durability(15));
    public static final DeferredItem<Item> PAPER_AXE = ITEMS.registerItem("paper_axe", props -> new AxeItem(PAPER_TOOL_TIER, props.attributes(AxeItem.createAttributes(PAPER_TOOL_TIER, 6, -3.1f))), new Item.Properties().durability(15));
    public static final DeferredItem<Item> PAPER_SHOVEL = ITEMS.registerItem("paper_shovel", props -> new ShovelItem(PAPER_TOOL_TIER, props.attributes(ShovelItem.createAttributes(PAPER_TOOL_TIER, 1.5f, -3))), new Item.Properties().durability(15));
    public static final DeferredItem<Item> DAWN_SWORD = ITEMS.registerItem("dawn_sword", props -> new SwordItem(Tiers.IRON, props), new Item.Properties().stacksTo(1).attributes(SwordItem.createAttributes(Tiers.IRON, 3, -2.4F)));
    public static final DeferredItem<Item> ICE_AMULET = ITEMS.registerItem("ice_amulet", IceAmuletItem::new, new Item.Properties());
    public static final DeferredItem<Item> SWORD_OF_DARKNESS = ITEMS.registerItem("sword_of_darkness", DarknessSwordItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> TWILIGHT_SWORD = ITEMS.registerItem("twilight_sword", props -> new SwordItem(Tiers.IRON, props), new Item.Properties().stacksTo(1).attributes(SwordItem.createAttributes(Tiers.IRON, 3, -2.4F)));
    public static final DeferredItem<Item> DAWN_AXE = ITEMS.registerItem("dawn_axe", props -> new AxeItem(Tiers.IRON, props), new Item.Properties().stacksTo(1).attributes(AxeItem.createAttributes(Tiers.IRON, 6.0F, -3.1F)));
    public static final DeferredItem<Item> DAWN_SPEAR = ITEMS.registerItem("dawn_spear", TridentItem::new, new Item.Properties().stacksTo(1).durability(250).attributes(TridentItem.createAttributes()));
    public static final DeferredItem<Item> SEVERED_LIMB = ITEMS.registerItem("severed_limb", SeveredLimbItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> DAWN_HELMET = ITEMS.registerItem("dawn_helmet", props -> new DawnArmorItem(EquipmentSlot.HEAD, props), new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> DAWN_CHESTPLATE = ITEMS.registerItem("dawn_chestplate", props -> new DawnArmorItem(EquipmentSlot.CHEST, props), new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> DAWN_LEGGINGS = ITEMS.registerItem("dawn_leggings", props -> new DawnArmorItem(EquipmentSlot.LEGS, props), new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> DAWN_BOOTS = ITEMS.registerItem("dawn_boots", props -> new DawnArmorItem(EquipmentSlot.FEET, props), new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> SILVER_HELMET = ITEMS.registerItem("silver_helmet", props -> new DawnArmorItem(EquipmentSlot.HEAD, props), new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> SILVER_CHESTPLATE = ITEMS.registerItem("silver_chestplate", props -> new DawnArmorItem(EquipmentSlot.CHEST, props), new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> SILVER_LEGGINGS = ITEMS.registerItem("silver_leggings", props -> new DawnArmorItem(EquipmentSlot.LEGS, props), new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> SILVER_BOOTS = ITEMS.registerItem("silver_boots", props -> new DawnArmorItem(EquipmentSlot.FEET, props), new Item.Properties().stacksTo(1));

    public static final DeferredItem<Item> CONJURED_SWORD = ITEMS.registerItem("conjured_sword", props -> new ConjuredSwordItem(CONJURED_TOOL_TIER, props.attributes(SwordItem.createAttributes(CONJURED_TOOL_TIER, 8, -2.4f))), new Item.Properties());
    public static final DeferredItem<Item> METALLIC_FIGURINE = ITEMS.registerItem("metallic_figurine", de.jakob.lotm.item.custom.MetallicFigurineItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> CONJURED_WHIP = ITEMS.registerItem("conjured_whip", props -> new ConjuredSwordItem(CONJURED_TOOL_TIER, props.attributes(SwordItem.createAttributes(CONJURED_TOOL_TIER, 6, -1.6f))), new Item.Properties());

    public static final DeferredItem<Item> NOTARY_SEAL = ITEMS.register("notary_seal",
            () -> new NotarySealItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));


    public static final Supplier<Item> EXCAVATED_AREA_ITEM = ITEMS.register("excavated_area",
            () -> new ExcavatedAreaItem(new Item.Properties()
                    .stacksTo(1)
            )
    );
    public static final Supplier<Item> PARAGON_SCHEMATIC = ITEMS.register("paragon_schematic",
            () -> new ParagonSchematicItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final Supplier<Item> MINIATURE_CREATURE = ITEMS.register("miniature_creature",
            () -> new MiniatureCreatureItem(new Item.Properties()
                    .stacksTo(1)
            )
    );
    public static final DeferredItem<Item> CONCEALED_BUNDLE = ITEMS.register("concealed_bundle",
            () -> new ConcealedBundleItem(new Item.Properties().stacksTo(1).fireResistant()));

    public static final Supplier<Item> SPIRIT_TOKEN = ITEMS.register("spirit_token",
            () -> new Item(new Item.Properties().stacksTo(1))
    );
    public static final Supplier<Item> SUN_ITEM = ITEMS.register("sun",
            () -> new SunItem(new Item.Properties()
                    .stacksTo(1)
            )
    );
    // Registro Sagrado: registra aldeões como fiéis de quem usa (qualquer jogador, de qualquer Caminho)
    public static final Supplier<Item> SACRED_REGISTER = ITEMS.register("sacred_register",
            () -> new de.jakob.lotm.item.custom.SacredRegisterItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.RARE)
            )
    );
    // Roupas de quem teve a vida tomada pelo Erro (Cavalo de Troia do Destino): disfarce, sem poderes
    public static final Supplier<Item> DISGUISE_CLOTHES = ITEMS.register("disguise_clothes",
            () -> new de.jakob.lotm.item.custom.DisguiseClothesItem(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> MOON_ITEM = ITEMS.register("moon",
            () -> new MoonItem(new Item.Properties()
                    .stacksTo(1)
            )
    );
    public static final DeferredItem<Item> SANGUINE_LEGACY = ITEMS.registerItem("sanguine_legacy", SanguineLegacyItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    public static final DeferredItem<Item> FRUIT_OF_LIFE = ITEMS.registerItem("fruit_of_life", FruitOfLifeItem::new,
            new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)
                    .food(new FoodProperties.Builder().nutrition(6).saturationModifier(1.2f).alwaysEdible().build()));

    public static final Supplier<Item> GUIDING_BOOK = ITEMS.register("guiding_book",
            () -> new GuidingBookItem(new Item.Properties()
                    .stacksTo(1)
            )
    );

    public static final Supplier<Item> INGREDIENT_ENCYCLOPEDIA = ITEMS.register("ingredient_encyclopedia",
            () -> new IngredientEncyclopediaItem(new Item.Properties()
                    .stacksTo(1)
            )
    );

    public static final Supplier<Item> RITUAL_BOOK = ITEMS.register("ritual_book",
            () -> new de.jakob.lotm.beyonders.rituals.RitualBookItem(new Item.Properties()
                    .stacksTo(1)
            )
    );

    public static final DeferredHolder<Item, Item> SEALED_ARTIFACT = ITEMS.register("sealed_artifact",
            () -> new SealedArtifactItem(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()));
    public static final DeferredHolder<Item, Item> SEALED_ARTIFACT_BELL = ITEMS.register("sealed_artifact_bell",
            () -> new SealedArtifactItem(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()));
    public static final DeferredHolder<Item, Item> SEALED_ARTIFACT_STAR = ITEMS.register("sealed_artifact_star",
            () -> new SealedArtifactItem(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()));
    public static final DeferredHolder<Item, Item> SEALED_ARTIFACT_CHAIN = ITEMS.register("sealed_artifact_chain",
            () -> new SealedArtifactItem(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()));
    public static final DeferredHolder<Item, Item> SEALED_ARTIFACT_GEM = ITEMS.register("sealed_artifact_gem",
            () -> new SealedArtifactItem(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()));

//    public static final DeferredItem<BlockItem> MYSTICAL_RING = ITEMS.register("mystical_ring",
//            () -> new BlockItem(ModBlocks.MYSTICAL_RING.get(), new Item.Properties())
//    );

    // Uniquenesses (registered, so I can use them in the renderer for the Uniqueness Entity)
    public static final DeferredItem<Item> RED_PRIEST_UNIQUENESS = ITEMS.register("red_priest_uniqueness",
            () -> new UniquenessItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), "red_priest")
    );
    public static final DeferredItem<Item> TYRANT_UNIQUENESS = ITEMS.register("tyrant_uniqueness",
            () -> new UniquenessItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), "tyrant")
    );
    public static final DeferredItem<Item> SUN_UNIQUENESS = ITEMS.register("sun_uniqueness",
            () -> new UniquenessItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), "sun")
    );
    public static final DeferredItem<Item> FOOL_UNIQUENESS = ITEMS.register("fool_uniqueness",
            () -> new UniquenessItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), "fool")
    );
    public static final DeferredItem<Item> ERROR_UNIQUENESS = ITEMS.register("error_uniqueness",
            () -> new UniquenessItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), "error")
    );
    public static final DeferredItem<Item> VISIONARY_UNIQUENESS = ITEMS.register("visionary_uniqueness",
            () -> new UniquenessItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), "visionary")
    );
    public static final DeferredItem<Item> DOOR_UNIQUENESS = ITEMS.register("door_uniqueness",
            () -> new UniquenessItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), "door")
    );
    public static final DeferredItem<Item> DARKNESS_UNIQUENESS = ITEMS.register("darkness_uniqueness",
            () -> new UniquenessItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), "darkness")
    );
    public static final DeferredItem<Item> WHEEL_OF_FORTUNE_UNIQUENESS = ITEMS.register("wheel_of_fortune_uniqueness",
            () -> new UniquenessItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), "wheel_of_fortune")
    );
    public static final DeferredItem<Item> ABYSS_UNIQUENESS = ITEMS.register("abyss_uniqueness",
            () -> new UniquenessItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), "abyss")
    );
    public static final DeferredItem<Item> MOTHER_UNIQUENESS = ITEMS.register("mother_uniqueness",
            () -> new UniquenessItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), "mother")
    );
    public static final DeferredItem<Item> DEMONESS_UNIQUENESS = ITEMS.register("demoness_uniqueness",
            () -> new UniquenessItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), "demoness")
    );
    public static final DeferredItem<Item> JUSTICIAR_UNIQUENESS = ITEMS.register("justiciar_uniqueness",
            () -> new UniquenessItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), "justiciar")
    );

    public static PotionIngredient selectRandomIngredient(List<PotionIngredient> ingredients, Random random) {
        if (ingredients == null || ingredients.isEmpty()) {
            return null;
        }

        // Calculate weights for each potion
        // Higher sequence = more common = higher weight
        // Weight formula: sequence + 1 makes sequence 9 -> weight 10, sequence 0 -> weight 1
        Map<PotionIngredient, Integer> weights = new HashMap<>();
        int totalWeight = 0;

        for (PotionIngredient ingredient : ingredients) {
            int weight = ingredient.getSequence() + 1; // Higher sequence = more common = higher weight
            weights.put(ingredient, weight);
            totalWeight += weight;
        }

        // Generate random number between 0 and totalWeight-1
        int randomValue = random.nextInt(totalWeight);

        // Find the selected potion based on cumulative weights
        int cumulativeWeight = 0;
        for (Map.Entry<PotionIngredient, Integer> entry : weights.entrySet()) {
            cumulativeWeight += entry.getValue();
            if (randomValue < cumulativeWeight) {
                return entry.getKey();
            }
        }

        // Fallback (should never reach here with valid input)
        return ingredients.getLast();
    }

    public static final java.util.List<net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem>> SPAWN_EGGS = new java.util.ArrayList<>();

    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> TREANT_SPAWN_EGG =
            spawnEgg("treant", de.jakob.lotm.entity.ModEntities.TREANT, 0x5B4226, 0x5E8C2F);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> TREANT_PRIEST_SPAWN_EGG =
            spawnEgg("treant_priest", de.jakob.lotm.entity.ModEntities.TREANT_PRIEST, 0x5B4226, 0xE8E0B0);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> MIST_TREANT_SPAWN_EGG =
            spawnEgg("mist_treant", de.jakob.lotm.entity.ModEntities.MIST_TREANT, 0x5B4226, 0xC9D3D8);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> FLAME_TREANT_SPAWN_EGG =
            spawnEgg("flame_treant", de.jakob.lotm.entity.ModEntities.FLAME_TREANT, 0x4A2A1A, 0xE0461C);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> DARK_TREANT_SPAWN_EGG =
            spawnEgg("dark_treant", de.jakob.lotm.entity.ModEntities.DARK_TREANT, 0x2B2119, 0x3C2A4D);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> TREANT_HIGH_PRIEST_SPAWN_EGG =
            spawnEgg("treant_high_priest", de.jakob.lotm.entity.ModEntities.TREANT_HIGH_PRIEST, 0x5B4226, 0xE6C34A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> ELDER_TREANT_SPAWN_EGG =
            spawnEgg("elder_treant", de.jakob.lotm.entity.ModEntities.ELDER_TREANT, 0x6E6455, 0x3F5A2A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> TREANT_KING_SPAWN_EGG =
            spawnEgg("treant_king", de.jakob.lotm.entity.ModEntities.TREANT_KING, 0x5B4226, 0x8E5BB5);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> THOUSAND_EYED_EVIL_SPAWN_EGG =
            spawnEgg("thousand_eyed_evil", de.jakob.lotm.entity.ModEntities.THOUSAND_EYED_EVIL, 0x2A1F33, 0xD9C84A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SHADOW_SWALLOWING_PYTHON_SPAWN_EGG =
            spawnEgg("shadow_swallowing_python", de.jakob.lotm.entity.ModEntities.SHADOW_SWALLOWING_PYTHON, 0x141418, 0x4B3B6B);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> AIUR_MORIA_SPAWN_EGG =
            spawnEgg("aiur_moria", de.jakob.lotm.entity.ModEntities.AIUR_MORIA, 0xC62828, 0xF2C230);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> HILARION_SPAWN_EGG =
            spawnEgg("hilarion", de.jakob.lotm.entity.ModEntities.HILARION, 0xE08A12, 0xF2C230);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> VENITHAN_SPAWN_EGG =
            spawnEgg("venithan", de.jakob.lotm.entity.ModEntities.VENITHAN, 0xC9CC2A, 0xF2C230);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SERAPIS_SPAWN_EGG =
            spawnEgg("serapis", de.jakob.lotm.entity.ModEntities.SERAPIS, 0x1FA82B, 0xF2C230);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> KUTHUMI_SPAWN_EGG =
            spawnEgg("kuthumi", de.jakob.lotm.entity.ModEntities.KUTHUMI, 0x1A2FB0, 0xF2C230);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> IESUS_SPAWN_EGG =
            spawnEgg("iesus", de.jakob.lotm.entity.ModEntities.IESUS, 0x4A1FB8, 0xF2C230);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SAINT_GERMAIN_SPAWN_EGG =
            spawnEgg("saint_germain", de.jakob.lotm.entity.ModEntities.SAINT_GERMAIN, 0x8A22C4, 0xF2C230);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SPIRIT_DERVISH_SPAWN_EGG =
            spawnEgg("spirit_dervish", de.jakob.lotm.entity.ModEntities.SPIRIT_DERVISH_ENTITY, 0xC8B27A, 0x7A3B2E);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SPIRIT_BUBBLES_SPAWN_EGG =
            spawnEgg("spirit_bubbles", de.jakob.lotm.entity.ModEntities.SPIRIT_BUBBLES_ENTITY, 0x9ED8F0, 0xF2F7FA);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SPIRIT_BLUE_WIZARD_SPAWN_EGG =
            spawnEgg("spirit_blue_wizard", de.jakob.lotm.entity.ModEntities.SPIRIT_BLUE_WIZARD, 0x2B4FA8, 0xC9D6FF);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SPIRIT_TRANSLUCENT_WIZARD_SPAWN_EGG =
            spawnEgg("spirit_translucent_wizard", de.jakob.lotm.entity.ModEntities.SPIRIT_TRANSLUCENT_WIZARD, 0xB8C4CC, 0x6E7F8C);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SPIRIT_GHOST_SPAWN_EGG =
            spawnEgg("spirit_ghost", de.jakob.lotm.entity.ModEntities.SPIRIT_GHOST, 0xE6EEF2, 0x9AA8B0);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SPIRIT_BIZARRO_BANE_SPAWN_EGG =
            spawnEgg("spirit_bizarro_bane", de.jakob.lotm.entity.ModEntities.SPIRIT_BIZARRO_BANE, 0x4A7A3A, 0xB33A3A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SPIRIT_BANE_SPAWN_EGG =
            spawnEgg("spirit_bane", de.jakob.lotm.entity.ModEntities.SPIRIT_BANE, 0x3A2A44, 0xA33A3A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SPIRIT_MALMOUTH_SPAWN_EGG =
            spawnEgg("spirit_malmouth", de.jakob.lotm.entity.ModEntities.SPIRIT_MALMOUTH, 0x7A4A5A, 0xE8C8B8);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> ABSCESSED_HAND_SPAWN_EGG =
            spawnEgg("abscessed_hand", de.jakob.lotm.entity.ModEntities.ABSCESSED_HAND, 0xB08A7A, 0x8C9A3A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> MURLOC_SPAWN_EGG =
            spawnEgg("murloc", de.jakob.lotm.entity.ModEntities.MURLOC, 0x3E8A6E, 0xD9A85A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> RABBIT_OF_KNOWLEDGE_SPAWN_EGG =
            spawnEgg("rabbit_of_knowledge", de.jakob.lotm.entity.ModEntities.RABBIT_OF_KNOWLEDGE, 0xE8E2D4, 0x6A4AA8);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GRIM_REAPER_SPAWN_EGG =
            spawnEgg("grim_reaper", de.jakob.lotm.entity.ModEntities.GRIM_REAPER, 0x1A1A1E, 0xB8B8B8);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> ASMANN_SPAWN_EGG =
            spawnEgg("asmann", de.jakob.lotm.entity.ModEntities.ASMANN, 0x2E5A7A, 0x9FD3E0);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> KNOWLEDGE_DEMON_SPAWN_EGG =
            spawnEgg("knowledge_demon", de.jakob.lotm.entity.ModEntities.KNOWLEDGE_DEMON, 0x3A1F4A, 0xE0C060);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> HEADLESS_BRIDE_SPAWN_EGG =
            spawnEgg("headless_bride", de.jakob.lotm.entity.ModEntities.HEADLESS_BRIDE, 0xF0EDE8, 0x8A1A2A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> STONE_GOLEM_SPAWN_EGG =
            spawnEgg("stone_golem", de.jakob.lotm.entity.ModEntities.STONE_GOLEM, 0x7A7A78, 0x4F4F4C);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SHADOW_LURKER_SPAWN_EGG =
            spawnEgg("shadow_lurker", de.jakob.lotm.entity.ModEntities.SHADOW_LURKER, 0x101014, 0x5A5070);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> DEGENERATE_SPAWN_EGG =
            spawnEgg("degenerate", de.jakob.lotm.entity.ModEntities.DEGENERATE, 0x6A6450, 0x8A3A2A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> DEGENERATED_BEAST_SPAWN_EGG =
            spawnEgg("degenerated_beast", de.jakob.lotm.entity.ModEntities.DEGENERATED_BEAST, 0x5A4A3A, 0x9A7A4A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SIX_WINGED_GARGOYLE_SPAWN_EGG =
            spawnEgg("six_winged_gargoyle", de.jakob.lotm.entity.ModEntities.SIX_WINGED_GARGOYLE, 0x5E605C, 0x9A9C96);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> STORM_REMNANT_SPAWN_EGG =
            spawnEgg("storm_remnant", de.jakob.lotm.entity.ModEntities.STORM_REMNANT, 0x3A4A5E, 0xCFE6FF);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> ANCIENT_WRAITH_SPAWN_EGG =
            spawnEgg("ancient_wraith", de.jakob.lotm.entity.ModEntities.ANCIENT_WRAITH, 0x4A5048, 0xA8C0A0);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> BLACK_HUNTING_GIANT_LIZARD_SPAWN_EGG =
            spawnEgg("black_hunting_giant_lizard", de.jakob.lotm.entity.ModEntities.BLACK_HUNTING_GIANT_LIZARD, 0x18181A, 0x5A6A3A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SWAMP_GIANT_SPAWN_EGG =
            spawnEgg("swamp_giant", de.jakob.lotm.entity.ModEntities.SWAMP_GIANT, 0x4D5A3E, 0x2D3526);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> MONSTER_BIRD_SPAWN_EGG =
            spawnEgg("monster_bird", de.jakob.lotm.entity.ModEntities.MONSTER_BIRD, 0x121214, 0x8A2A2A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> DEEP_SEA_NAGA_SPAWN_EGG =
            spawnEgg("deep_sea_naga", de.jakob.lotm.entity.ModEntities.DEEP_SEA_NAGA, 0x1B3A4A, 0x5AA0A8);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> BEYONDER_NPC_SPAWN_EGG =
            spawnEgg("beyonder_npc", de.jakob.lotm.entity.ModEntities.BEYONDER_NPC, 0x2A2A2E, 0xB89A5A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> FACTION_NPC_SPAWN_EGG =
            spawnEgg("faction_npc", de.jakob.lotm.entity.ModEntities.FACTION_NPC, 0x1E2233, 0xD9A94F);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> TRADER_NPC_SPAWN_EGG =
            spawnEgg("trader_npc", de.jakob.lotm.entity.ModEntities.TRADER_NPC, 0x3A2E22, 0x8FD694);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> FORS_WALL_SPAWN_EGG =
            spawnEgg("fors_wall", de.jakob.lotm.entity.ModEntities.FORS_WALL, 0x3A2E4A, 0xD8C8A8);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SASRIR_SPAWN_EGG =
            spawnEgg("sasrir", de.jakob.lotm.entity.ModEntities.SASRIR, 0x0E0B12, 0xB8B8C8);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> ADAM_SPAWN_EGG =
            spawnEgg("adam", de.jakob.lotm.entity.ModEntities.ADAM, 0xEDE6D6, 0xE0B84A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> FIRE_RAVEN_SPAWN_EGG =
            spawnEgg("fire_raven", de.jakob.lotm.entity.ModEntities.FIRE_RAVEN, 0x2A1A14, 0xF07020);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SHADOW_HOUND_SPAWN_EGG =
            spawnEgg("shadow_hound", de.jakob.lotm.entity.ModEntities.SHADOW_HOUND, 0x161618, 0x6A6A80);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SHADOW_RAVEN_SPAWN_EGG =
            spawnEgg("shadow_raven", de.jakob.lotm.entity.ModEntities.SHADOW_RAVEN, 0x161618, 0x40405A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SHADOW_STALKER_SPAWN_EGG =
            spawnEgg("shadow_stalker", de.jakob.lotm.entity.ModEntities.SHADOW_STALKER, 0x0E0E10, 0x7A3A8A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> FLESH_SERVANT_SPAWN_EGG =
            spawnEgg("flesh_servant", de.jakob.lotm.entity.ModEntities.FLESH_SERVANT, 0xA85A5A, 0x5A1E1E);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> DEPRAVED_SHADOW_SPAWN_EGG =
            spawnEgg("depraved_shadow", de.jakob.lotm.entity.ModEntities.DEPRAVED_SHADOW, 0x1A121E, 0x8A2A4A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> DAMAGE_TRACKER_SPAWN_EGG =
            spawnEgg("damage_tracker", de.jakob.lotm.entity.ModEntities.DAMAGE_TRACKER, 0xC8A878, 0xB03030);

    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> BEWITCHING_SWARM_SPAWN_EGG =
            spawnEgg("bewitching_swarm", de.jakob.lotm.entity.ModEntities.BEWITCHING_SWARM, 0x3A4A1E, 0xC8D850);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> BLACK_MOSQUITO_SPAWN_EGG =
            spawnEgg("black_mosquito", de.jakob.lotm.entity.ModEntities.BLACK_MOSQUITO, 0x141414, 0x8A1A1A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> CRYSTAL_THREADWORM_SPAWN_EGG =
            spawnEgg("crystal_threadworm", de.jakob.lotm.entity.ModEntities.CRYSTAL_THREADWORM, 0x6AA8C8, 0xE0F4FF);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> DREAM_CATCHER_SPAWN_EGG =
            spawnEgg("dream_catcher", de.jakob.lotm.entity.ModEntities.DREAM_CATCHER, 0x3A2E5A, 0xC8B8F0);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> DREAM_MOUSE_SPAWN_EGG =
            spawnEgg("dream_mouse", de.jakob.lotm.entity.ModEntities.DREAM_MOUSE, 0x5A4A3A, 0x9A7AE0);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> ELDER_TREE_SPAWN_EGG =
            spawnEgg("elder_tree", de.jakob.lotm.entity.ModEntities.ELDER_TREE, 0x4A3A22, 0x6A9A3A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> FACELESS_HUNTER_SPAWN_EGG =
            spawnEgg("faceless_hunter", de.jakob.lotm.entity.ModEntities.FACELESS_HUNTER, 0x2A2A2A, 0xD8C8B0);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GOLDEN_PHOENIX_SPAWN_EGG =
            spawnEgg("golden_phoenix", de.jakob.lotm.entity.ModEntities.GOLDEN_PHOENIX, 0xB8860B, 0xFFD84A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> HORNACIS_GOAT_SPAWN_EGG =
            spawnEgg("hornacis_goat", de.jakob.lotm.entity.ModEntities.HORNACIS_GOAT, 0x7A7A7A, 0xD0D0C8);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> LAVOS_SQUID_SPAWN_EGG =
            spawnEgg("lavos_squid", de.jakob.lotm.entity.ModEntities.LAVOS_SQUID, 0x1A2A4A, 0xE05A2A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> LIONMAN_SPAWN_EGG =
            spawnEgg("lionman", de.jakob.lotm.entity.ModEntities.LIONMAN, 0xA8782A, 0x5A3A1A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> MANHAL_FISH_SPAWN_EGG =
            spawnEgg("manhal_fish", de.jakob.lotm.entity.ModEntities.MANHAL_FISH, 0x2A6A7A, 0xB0E0D0);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> MIRROR_DRAGON_SPAWN_EGG =
            spawnEgg("mirror_dragon", de.jakob.lotm.entity.ModEntities.MIRROR_DRAGON, 0xA0C8E0, 0xFFFFFF);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> PUPPET_INSECT_SPAWN_EGG =
            spawnEgg("puppet_insect", de.jakob.lotm.entity.ModEntities.PUPPET_INSECT, 0x4A2A3A, 0xC0A060);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> RAINBOW_SALAMANDER_SPAWN_EGG =
            spawnEgg("rainbow_salamander", de.jakob.lotm.entity.ModEntities.RAINBOW_SALAMANDER, 0xE05A8A, 0x5AC8E0);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SHADOWLESS_DEMONIC_WOLF_SPAWN_EGG =
            spawnEgg("shadowless_demonic_wolf", de.jakob.lotm.entity.ModEntities.SHADOWLESS_DEMONIC_WOLF, 0x1A1A22, 0xB0B0C0);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SISKUN_DEMON_WORM_SPAWN_EGG =
            spawnEgg("siskun_demon_worm", de.jakob.lotm.entity.ModEntities.SISKUN_DEMON_WORM, 0x5A3A2A, 0x9A2A2A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SOUL_SNATCHER_SPAWN_EGG =
            spawnEgg("soul_snatcher", de.jakob.lotm.entity.ModEntities.SOUL_SNATCHER, 0x2A3A4A, 0x5AE0E0);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SPHINX_SPAWN_EGG =
            spawnEgg("sphinx", de.jakob.lotm.entity.ModEntities.SPHINX, 0xD8B878, 0x8A5A2A);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SPIRIT_EATER_SPAWN_EGG =
            spawnEgg("spirit_eater", de.jakob.lotm.entity.ModEntities.SPIRIT_EATER, 0x2A1A3A, 0x8A5AC8);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SPIRIT_WORLD_PLUNDERER_SPAWN_EGG =
            spawnEgg("spirit_world_plunderer", de.jakob.lotm.entity.ModEntities.SPIRIT_WORLD_PLUNDERER, 0x1A2A3A, 0x7AC8C8);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> TREE_MENTOR_SPAWN_EGG =
            spawnEgg("tree_mentor", de.jakob.lotm.entity.ModEntities.TREE_MENTOR, 0x5A4A2A, 0xA8D85A);

    private static <T extends net.minecraft.world.entity.Mob> net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> spawnEgg(
            String entity, java.util.function.Supplier<net.minecraft.world.entity.EntityType<T>> type, int base, int spots) {
        net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> egg = ITEMS.register(entity + "_spawn_egg",
                () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(type, base, spots, new Item.Properties()));
        SPAWN_EGGS.add(egg);
        return egg;
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
