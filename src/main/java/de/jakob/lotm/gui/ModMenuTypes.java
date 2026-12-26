package de.jakob.lotm.gui;

import net.minecraft.world.flag.FeatureFlags;
import de.jakob.lotm.beyonders.abilities.moon.potion.MoonLabMenu;
import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeCraftingMenu;
import de.jakob.lotm.gui.custom.manufacturing.ModifyKnowledgeMenu;
import de.jakob.lotm.gui.custom.manufacturing.ArtifactSummonMenu;
import de.jakob.lotm.gui.custom.manufacturing.ArtifactDesignMenu;
import de.jakob.lotm.gui.custom.manufacturing.IngredientSummonMenu;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.gui.custom.artifact_wheel.ArtifactWheelMenu;
import de.jakob.lotm.gui.custom.manufacturing.ArtifactManufacturingMenu;
import de.jakob.lotm.gui.custom.manufacturing.BodyModificationMenu;
import de.jakob.lotm.gui.custom.manufacturing.GolemCreationMenu;
import de.jakob.lotm.gui.custom.manufacturing.KnowledgeSpiritMenu;
import de.jakob.lotm.gui.custom.manufacturing.MythicalManufacturingMenu;
import de.jakob.lotm.gui.custom.concealed_bundle.ConcealedBundleMenu;
import de.jakob.lotm.gui.custom.copied_ability_wheel.CopiedAbilityWheelMenu;
import de.jakob.lotm.gui.custom.encyclopedia.IngredientEncyclopediaMenu;
import de.jakob.lotm.gui.custom.flaming_jump.FlamingJumpMenu;
import de.jakob.lotm.gui.custom.honorific_names.HonorificNamesMenu;
import de.jakob.lotm.gui.custom.ability_wheel.AbilityWheelMenu;
import de.jakob.lotm.gui.custom.brewing_cauldron.BrewingCauldronMenu;
import de.jakob.lotm.gui.custom.introspect.IntrospectMenu;
import de.jakob.lotm.gui.custom.justice_selection.JusticePrincipleMenu;
import de.jakob.lotm.gui.custom.marionettes.MarionetteMenu;
import de.jakob.lotm.gui.custom.mass_puppeteering.MassPuppeteeringMenu;
import de.jakob.lotm.gui.custom.notarization.ConfirmMenu;
import de.jakob.lotm.gui.custom.notarization.ContractMenu;
import de.jakob.lotm.gui.custom.pathway_selection.PathwaySelectionMenu;
import de.jakob.lotm.gui.custom.recipe.RecipeMenu;
import de.jakob.lotm.gui.custom.ritualistic_table.RitualMenu;
import de.jakob.lotm.gui.custom.sefirah.SefirahMenu;
import de.jakob.lotm.gui.custom.trades.BeyonderTradeMenu;
import de.jakob.lotm.gui.custom.historical_void.HistoricalVoidMenu;
import de.jakob.lotm.gui.custom.spirit_command.SpiritCommandMenu;
import de.jakob.lotm.gui.custom.spirit_housing.SpiritManageMenu;
import de.jakob.lotm.gui.custom.malice_seed.MaliceSeedMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenuTypes {

    public static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(Registries.MENU, LOTMCraft.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<IntrospectMenu>> INTROSPECT_MENU =
            MENU_TYPES.register("introspect_menu", () ->
                    IMenuTypeExtension.create(IntrospectMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<MoonLabMenu>> MOON_LAB_MENU =
            MENU_TYPES.register("moon_lab_menu", () ->
                    IMenuTypeExtension.create(MoonLabMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<MarionetteMenu>> MARIONETTE_MENU =
            MENU_TYPES.register("marionette_menu", () ->
                    IMenuTypeExtension.create(MarionetteMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<BeyonderTradeMenu>> BEYONDER_TRADE_MENU = MENU_TYPES.register(
            "beyonder_trade_menu",
            () -> IMenuTypeExtension.create((windowId, inv, data) -> {
                int npcEntityId = data.readVarInt();
                // um vendedor que não é Beyonder NPC manda as ofertas junto
                var trades = data.isReadable() && data.readBoolean() ? BeyonderTradeMenu.readTrades(data) : null;
                return new BeyonderTradeMenu(windowId, inv, npcEntityId, trades);
            })
    );

    public static final DeferredHolder<MenuType<?>, MenuType<IngredientEncyclopediaMenu>> INGREDIENT_ENCYCLOPEDIA =
            MENU_TYPES.register("ingredient_encyclopedia",
                    () -> IMenuTypeExtension.create((containerId, inventory, buf) ->
                            new IngredientEncyclopediaMenu(containerId, inventory, buf)));

    public static final DeferredHolder<MenuType<?>, MenuType<CopiedAbilityWheelMenu>> COPIED_ABILITY_WHEEL_MENU = MENU_TYPES.register(
            "copied_ability_wheel_menu",
            () -> new MenuType<>(CopiedAbilityWheelMenu::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS)
    );

    public static final DeferredHolder<MenuType<?>, MenuType<ContractMenu>> CONTRACT =
            MENU_TYPES.register("contract", () -> IMenuTypeExtension.create(ContractMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<de.jakob.lotm.gui.custom.sun.LightTravelMenu>> LIGHT_TRAVEL =
            MENU_TYPES.register("light_travel", () -> IMenuTypeExtension.create(de.jakob.lotm.gui.custom.sun.LightTravelMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ConfirmMenu>> CONFIRM_CONTRACT =
            MENU_TYPES.register("confirm_contract", () -> IMenuTypeExtension.create(ConfirmMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<RitualMenu>> RITUAL_MENU =
            MENU_TYPES.register("ritual_menu", () ->
                    IMenuTypeExtension.create(RitualMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<PathwaySelectionMenu>> PATHWAY_SELECTION =
            MENU_TYPES.register("pathway_selection",
                    () -> IMenuTypeExtension.create(PathwaySelectionMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<SefirahMenu>> SEFIRAH_MENU =
            MENU_TYPES.register("sefirah_menu", () ->
                    IMenuTypeExtension.create(SefirahMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<RecipeMenu>> RECIPE_MENU =
            MENU_TYPES.register("recipe_menu", () ->
                    IMenuTypeExtension.create(RecipeMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<BrewingCauldronMenu>> BREWING_CAULDRON_MENU =
            MENU_TYPES.register("brewing_cauldron_menu", () ->
                IMenuTypeExtension.create(BrewingCauldronMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<HonorificNamesMenu>> HONORIFIC_NAMES_MENU =
            MENU_TYPES.register("honorific_names_menu", () ->
                    IMenuTypeExtension.create(HonorificNamesMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<AbilityWheelMenu>> ABILITY_WHEEL_MENU = MENU_TYPES.register(
            "ability_wheel_menu",
            () -> new MenuType<>(AbilityWheelMenu::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS)
    );

    public static final DeferredHolder<MenuType<?>, MenuType<HistoricalVoidMenu>> HISTORICAL_VOID_MENU =
            MENU_TYPES.register("historical_void_menu",
                    () -> IMenuTypeExtension.create((containerId, inv, buf) -> new HistoricalVoidMenu(containerId, inv)));

    public static final DeferredHolder<MenuType<?>, MenuType<FlamingJumpMenu>> FLAMING_JUMP_MENU =
            MENU_TYPES.register("flaming_jump_menu", () ->
                    IMenuTypeExtension.create(FlamingJumpMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<MassPuppeteeringMenu>> MASS_PUPPETEERING_MENU =
            MENU_TYPES.register("mass_puppeteering_menu", () ->
                    IMenuTypeExtension.create(MassPuppeteeringMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<SpiritManageMenu>> SPIRIT_MANAGE_MENU =
            MENU_TYPES.register("spirit_manage_menu", () ->
                    IMenuTypeExtension.create((containerId, inv, buf) -> new SpiritManageMenu(containerId, inv)));

    public static final DeferredHolder<MenuType<?>, MenuType<SpiritCommandMenu>> SPIRIT_COMMAND_MENU =
            MENU_TYPES.register("spirit_command_menu", () ->
                    IMenuTypeExtension.create(SpiritCommandMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ArtifactWheelMenu>> ARTIFACT_WHEEL_MENU = MENU_TYPES.register(
            "artifact_wheel_menu",
            () -> IMenuTypeExtension.create((windowId, inv, data) -> {
                ItemStack stack = ItemStack.OPTIONAL_STREAM_CODEC.decode(data);
                return new ArtifactWheelMenu(windowId, inv, stack);
            })
    );
    public static final DeferredHolder<MenuType<?>, MenuType<MaliceSeedMenu>> MALICE_SEED_MENU = MENU_TYPES.register(
            "malice_seed_menu",
            () -> IMenuTypeExtension.create((windowId, inv, buf) -> new MaliceSeedMenu(windowId, inv, MaliceSeedMenu.readSeeds(buf)))
    );

    public static final DeferredHolder<MenuType<?>, MenuType<JusticePrincipleMenu>> JUSTICE_PRINCIPLES =
            MENU_TYPES.register("justice_principles", () -> IMenuTypeExtension.create((id, inventory, buf) -> new JusticePrincipleMenu(id, inventory)));

    public static final DeferredHolder<MenuType<?>, MenuType<ConcealedBundleMenu>> CONCEALED_BUNDLE_MENU =
            MENU_TYPES.register("concealed_bundle_menu", () -> IMenuTypeExtension.create(ConcealedBundleMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ArtifactManufacturingMenu>> ARTIFACT_MANUFACTURING_MENU =
            MENU_TYPES.register("artifact_manufacturing_menu", () -> IMenuTypeExtension.create((id, inventory, buf) -> new ArtifactManufacturingMenu(id, inventory)));

    public static final DeferredHolder<MenuType<?>, MenuType<MythicalManufacturingMenu>> MYTHICAL_MANUFACTURING_MENU =
            MENU_TYPES.register("mythical_manufacturing_menu", () -> IMenuTypeExtension.create((id, inventory, buf) -> new MythicalManufacturingMenu(id, inventory)));

    public static final DeferredHolder<MenuType<?>, MenuType<BodyModificationMenu>> BODY_MODIFICATION_MENU =
            MENU_TYPES.register("body_modification_menu", () -> IMenuTypeExtension.create((id, inventory, buf) -> new BodyModificationMenu(id, inventory, buf != null && buf.readableBytes() > 0 ? buf.readVarInt() : -1)));

    public static final DeferredHolder<MenuType<?>, MenuType<KnowledgeCraftingMenu>> KNOWLEDGE_CRAFTING_MENU =
            MENU_TYPES.register("knowledge_crafting_menu", () -> new MenuType<>(KnowledgeCraftingMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<MenuType<?>, MenuType<GolemCreationMenu>> GOLEM_CREATION_MENU =
            MENU_TYPES.register("golem_creation_menu", () -> IMenuTypeExtension.create((id, inventory, buf) -> new GolemCreationMenu(id, inventory)));

    public static final DeferredHolder<MenuType<?>, MenuType<KnowledgeSpiritMenu>> KNOWLEDGE_SPIRIT_MENU =
            MENU_TYPES.register("knowledge_spirit_menu", () -> IMenuTypeExtension.create((id, inventory, buf) -> new KnowledgeSpiritMenu(id, inventory)));

    public static final DeferredHolder<MenuType<?>, MenuType<IngredientSummonMenu>> INGREDIENT_SUMMON_MENU =
            MENU_TYPES.register("ingredient_summon_menu", () -> IMenuTypeExtension.create((id, inventory, buf) -> new IngredientSummonMenu(id, inventory)));

    public static final DeferredHolder<MenuType<?>, MenuType<ArtifactDesignMenu>> ARTIFACT_DESIGN_MENU =
            MENU_TYPES.register("artifact_design_menu", () -> IMenuTypeExtension.create((id, inventory, buf) -> new ArtifactDesignMenu(id, inventory)));

    public static final DeferredHolder<MenuType<?>, MenuType<ArtifactSummonMenu>> ARTIFACT_SUMMON_MENU =
            MENU_TYPES.register("artifact_summon_menu", () -> IMenuTypeExtension.create((id, inventory, buf) -> new ArtifactSummonMenu(id, inventory)));

    public static final DeferredHolder<MenuType<?>, MenuType<ModifyKnowledgeMenu>> MODIFY_KNOWLEDGE_MENU =
            MENU_TYPES.register("modify_knowledge_menu", () -> IMenuTypeExtension.create((id, inventory, buf) -> new ModifyKnowledgeMenu(id, inventory)));

    public static final DeferredHolder<MenuType<?>, MenuType<ArtifactDesignMenu>> DIVINE_MANUFACTURING_MENU =
            MENU_TYPES.register("divine_manufacturing_menu", () -> IMenuTypeExtension.create((id, inventory, buf) -> new ArtifactDesignMenu(id, inventory, true)));

    public static void register(IEventBus eventBus) {
        MENU_TYPES.register(eventBus);
    }

}
