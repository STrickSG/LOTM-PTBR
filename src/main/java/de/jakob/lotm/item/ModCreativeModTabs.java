package de.jakob.lotm.item;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.beyonders.potions.PotionItemHandler;
import de.jakob.lotm.beyonders.potions.PotionRecipeItemHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Optional;
import java.util.function.Supplier;

public class ModCreativeModTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, LOTMCraft.MOD_ID);

    public static final Supplier<CreativeModeTab> LOTM_TAB = CREATIVE_MODE_TABS.register("lotm_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModItems.MOD_ICON.get()))
                    .title(Component.translatable("creativetab.lotmcraft.lotm_tab"))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.FOOL_Card.get());
                        output.accept(ModItems.CRYSTAL_BALL.get());
                        output.accept(de.jakob.lotm.addons.church.ChurchRegistry.CHURCH_HUT_ITEM.get());
                        output.accept(de.jakob.lotm.addons.church.ChurchRegistry.ALTAR_ITEM.get());
                        output.accept(ModItems.CANE.get());
                        output.accept(ModItems.METALLIC_FIGURINE.get());
                        //output.accept(ModItems.MYSTICAL_RING.get());
                        output.accept(ModItems.GUIDING_BOOK.get());
                        output.accept(ModItems.INGREDIENT_ENCYCLOPEDIA.get());
                        output.accept(ModBlocks.BREWING_CAULDRON.get());
                        output.accept(ModBlocks.VOID);
                        output.accept(ModBlocks.SOLID_VOID);
                        output.accept(ModBlocks.REALITY_PORTAL);
                        output.accept(ModItems.PAPER_SWORD);
                        output.accept(ModItems.PAPER_PICKAXE);
                        output.accept(ModItems.PAPER_AXE);
                        output.accept(ModItems.PAPER_SHOVEL);
                        output.accept(ModItems.DAWN_SWORD);
                        output.accept(ModItems.DAWN_AXE);
                        output.accept(ModItems.DAWN_SPEAR);
                        output.accept(ModItems.ONE_POUND);
                        output.accept(ModItems.ONE_SOLI);
                        output.accept(ModItems.UNIQUENESS_MAP);
                        output.accept(ModItems.CITY_MAP);
                        output.accept(ModBlocks.RITUALISTIC_TABLE);
                        output.accept(ModItems.MYSTERIOUS_SILVER_PLATE);
                        output.accept(ModBlocks.SEALING_CASE);
                        output.accept(ModBlocks.MAUSOLEUM_ANCHOR);
                        output.accept(ModBlocks.ARTIFACT_GATE);
                        output.accept(ModBlocks.ARTIFACT_GATE_EVERNIGHT);
                        output.accept(ModBlocks.ARTIFACT_GATE_STEAM);
                        output.accept(ModBlocks.ARTIFACT_GATE_SUN);
                        output.accept(ModBlocks.ARTIFACT_GATE_CLOCKWORK);
                        output.accept(ModItems.BLOOD_LANCET);
                        output.accept(ModItems.BANDAGE);
                        output.accept(ModItems.SPLINT);
                        output.accept(ModItems.BURN_SALVE);
                        output.accept(ModItems.COLD_COMPRESS);
                        output.accept(ModItems.SURGICAL_KIT);
                        output.accept(ModItems.PARAGON_SCHEMATIC.get());
                        output.accept(ModItems.BLANK_CHARM);
                        output.accept(ModItems.SPIRITUALITY_GEM);
                        HermitItems.ITEMS.getEntries().forEach(item -> {
                            if (item.get() != HermitItems.SPELL_SCROLL.get() && item.get() != HermitItems.PORTRAIT.get()
                                    && item.get() != HermitItems.CARD_OF_BLASPHEMY.get()) output.accept(item.get());
                        });
                        ModItems.SPAWN_EGGS.forEach(output::accept);
                        output.accept(ModItems.SACRED_REGISTER.get());
                    })
                    .build());

    public static final Supplier<CreativeModeTab> BEYONDER_POTIONS_TAB = CREATIVE_MODE_TABS.register("beyonder_potions_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(PotionItemHandler.SEER_POTION.get()))
                    .withTabsBefore(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "lotm_tab"))
                    .title(Component.translatable("creativetab.lotmcraft.beyonder_potions_tab"))
                    .displayItems((parameters, output) -> {
                        PotionItemHandler.ITEMS.getEntries().forEach(itemHolder -> {
                            output.accept(itemHolder.get());
                        });
                    })
                    .build());

    public static final Supplier<CreativeModeTab> BEYONDER_INGREDIENTS_TAB = CREATIVE_MODE_TABS.register("beyonder_ingredients_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModIngredients.LAVOS_SQUID_BLOOD.get()))
                    .withTabsBefore(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "beyonder_potions_tab"))
                    .title(Component.translatable("creativetab.lotmcraft.beyonder_ingredients_tab"))
                    .displayItems((parameters, output) -> {
                        ModIngredients.ITEMS.getEntries().forEach(itemHolder -> {
                            output.accept(itemHolder.get());

                        });
                    })
                    .build());

    public static final Supplier<CreativeModeTab> BEYONDER_POTION_RECIPES_TAB = CREATIVE_MODE_TABS.register("beyonder_recipes_tab",
            () -> CreativeModeTab.builder().icon(() -> {
                Optional<DeferredHolder<Item, ? extends Item>> optionalItem = PotionRecipeItemHandler.ITEMS.getEntries().stream().findFirst();
                        return optionalItem.map(itemDeferredHolder -> new ItemStack(itemDeferredHolder.get())).orElseGet(() -> new ItemStack(ModItems.FOOL_Card.get()));
                    })
                    .withTabsBefore(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "beyonder_ingredients_tab"))
                    .title(Component.translatable("creativetab.lotmcraft.beyonder_recipes_tab"))
                    .displayItems((parameters, output) -> {
                        PotionRecipeItemHandler.ITEMS.getEntries().forEach(itemHolder -> {
                            output.accept(itemHolder.get());
                        });
                        de.jakob.lotm.beyonders.blasphemy.BlasphemyCardItemHandler.ITEMS.getEntries().forEach(itemHolder -> output.accept(itemHolder.get()));
                        // Pergaminhos de ritual de avanço
                        de.jakob.lotm.beyonders.potions.RitualRecipeItemHandler.ITEMS.getEntries().forEach(itemHolder -> output.accept(itemHolder.get()));
                    })
                    .build());

    public static final Supplier<CreativeModeTab> BEYONDER_CHARACTERISTICS_TAB = CREATIVE_MODE_TABS.register("beyonder_characteristic_tab",
            () -> CreativeModeTab.builder().icon(() -> {
                        Optional<DeferredHolder<Item, ? extends Item>> optionalItem = BeyonderCharacteristicItemHandler.ITEMS.getEntries().stream().findFirst();
                        return optionalItem.map(itemDeferredHolder -> new ItemStack(itemDeferredHolder.get())).orElseGet(() -> new ItemStack(ModItems.FOOL_Card.get()));
                    })
                    .withTabsBefore(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "beyonder_recipes_tab"))
                    .title(Component.translatable("creativetab.lotmcraft.beyonder_characteristic_tab"))
                    .displayItems((parameters, output) -> {
                        BeyonderCharacteristicItemHandler.ITEMS.getEntries().forEach(itemHolder -> {
                            output.accept(itemHolder.get());
                        });
                    })
                    .build());


    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
