package de.jakob.lotm.beyonders.abilities.hermit.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.item.HermitItems;
import de.jakob.lotm.item.custom.hermit.SpellPowderItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class WitchcraftAbility extends PassiveAbility {

    public WitchcraftAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HermitUtil.PATHWAY, 7));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || !HermitUtil.atLeast(player, 7)) return;
        ItemStack result = event.getCrafting();
        if (!(result.getItem() instanceof SpellPowderItem) && !result.is(HermitItems.BLANK_SCROLL.get())) return;
        ItemStack bonus = result.copy();
        if (!player.getInventory().add(bonus)) player.drop(bonus, false);
        if (result.getItem() instanceof SpellPowderItem) HermitUtil.act(player, "craft_spell_powder");
    }
}
