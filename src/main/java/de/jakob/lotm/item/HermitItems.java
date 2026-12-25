package de.jakob.lotm.item;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.item.custom.hermit.CardOfBlasphemyItem;
import de.jakob.lotm.item.custom.hermit.FairyTaleFragmentItem;
import de.jakob.lotm.item.custom.hermit.PortraitItem;
import de.jakob.lotm.item.custom.hermit.SpellPowderItem;
import de.jakob.lotm.item.custom.hermit.SpellScrollItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class HermitItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(LOTMCraft.MOD_ID);

    public static final DeferredItem<Item> IRON_BLACK_POWDER = powder("iron_black_powder", "hand_of_force");
    public static final DeferredItem<Item> TRANSLUCENT_POWDER = powder("translucent_powder", "wind");
    public static final DeferredItem<Item> PEARL_POWDER = powder("pearl_powder", "weed_removal");
    public static final DeferredItem<Item> SCARLET_POWDER = powder("scarlet_powder", "flames");
    public static final DeferredItem<Item> SUNFLOWER_POWDER = powder("sunflower_powder", "purification");
    public static final DeferredItem<Item> THUNDERWOOD_POWDER = powder("thunderwood_powder", "lightning");
    public static final DeferredItem<Item> BRAMBLE_BUNDLE = powder("bramble_bundle", "plant_snare");
    public static final DeferredItem<Item> LIGHT_BLUE_POWDER = powder("light_blue_powder", "sea_wave");
    public static final DeferredItem<Item> FLUORESCENT_POWDER = powder("fluorescent_powder", "invisibility");
    public static final DeferredItem<Item> MIRROR_POWDER = powder("mirror_powder", "scene_depiction");
    public static final DeferredItem<Item> SOUL_POWDER = powder("soul_powder", "soul_summoning");

    public static final DeferredItem<Item> BLANK_SCROLL = ITEMS.registerItem("blank_scroll", Item::new,
            new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> SPELL_SCROLL = ITEMS.registerItem("spell_scroll", SpellScrollItem::new,
            new Item.Properties().stacksTo(8).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> PORTRAIT = ITEMS.registerItem("portrait", PortraitItem::new,
            new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> FAIRY_TALE_FRAGMENT = ITEMS.registerItem("fairy_tale_fragment", FairyTaleFragmentItem::new,
            new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> CARD_OF_BLASPHEMY = ITEMS.registerItem("card_of_blasphemy", CardOfBlasphemyItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());

    private HermitItems() {
    }

    private static DeferredItem<Item> powder(String id, String spell) {
        return ITEMS.registerItem(id, p -> new SpellPowderItem(p, spell), new Item.Properties().stacksTo(64));
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
