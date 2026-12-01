package de.jakob.lotm.beyonders.abilities.hermit;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.hermit.spells.HermitSpell;
import de.jakob.lotm.item.HermitItems;
import de.jakob.lotm.item.custom.hermit.SpellScrollItem;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ScrollMakingAbility extends SelectableAbility {

    public static final float WRITING_COST = 1.5f;

    public ScrollMakingAbility(String id) {
        super(id, 3f);
        isHoldable(40);
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        canBeUsedInCharm = false;
        canBeUsedByNPC = false;
        canBeShared = false;
        doesNotIncreaseDigestion = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HermitUtil.PATHWAY, 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 10;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return Arrays.stream(HermitSpell.values()).map(HermitSpell::key).toArray(String[]::new);
    }

    @Override
    public String[] getSequenceDependantAbilityNames(LivingEntity entity, int sequence) {
        return HermitSpell.writable(entity, sequence).stream().map(HermitSpell::key).toArray(String[]::new);
    }

    @Override
    public int getHoldTime(LivingEntity entity, int subIndex) {
        return BeyonderData.getSequence(entity) <= 5 ? 30 : 40;
    }

    private static HermitSpell spellAt(LivingEntity entity, int index) {
        List<HermitSpell> spells = HermitSpell.writable(entity, BeyonderData.getSequence(entity));
        return index >= 0 && index < spells.size() ? spells.get(index) : null;
    }

    @Override
    public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (ticks == 1) {
            FxHandler.playOnEntity(level, "hermit_scroll_write", entity, -0.4, 1);
            level.playSound(null, entity.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.8f);
        }
        if (ticks % 10 == 5) level.playSound(null, entity.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 0.6f, 1.2f);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) return;
        HermitSpell spell = spellAt(entity, index);
        if (spell == null) return;
        boolean free = player.hasInfiniteMaterials();

        int blank = WarlockSpellsAbility.findMaterial(player, HermitItems.BLANK_SCROLL.get());
        if (!free && blank < 0) {
            HermitUtil.warn(player, "lotm.hermit.no_blank_scroll");
            AbilityUtil.refund(player, this);
            return;
        }
        Item material = spell.materialFor(6, true);
        int materialSlot = material == null ? -1 : WarlockSpellsAbility.findMaterial(player, material);
        if (!free && material != null && materialSlot < 0) {
            HermitUtil.warn(player, "lotm.hermit.missing_material", new ItemStack(material).getHoverName());
            AbilityUtil.refund(player, this);
            return;
        }
        if (!HermitUtil.spend(player, spell.cost() * WRITING_COST)) {
            AbilityUtil.refund(player, this);
            return;
        }
        if (!free) {
            player.getInventory().getItem(blank).shrink(1);
            if (materialSlot >= 0) player.getInventory().getItem(materialSlot).shrink(1);
        }

        ItemStack scroll = SpellScrollItem.create(spell, HermitUtil.power(player), 1);
        if (!player.getInventory().add(scroll)) player.drop(scroll, false);
        FxHandler.playOnBody(serverLevel, "hermit_cast", player);
        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1f, 1.2f);
        HermitUtil.message(player, "lotm.hermit.scroll_written", net.minecraft.network.chat.Component.translatable(spell.key()));
        HermitUtil.act(player, "write_scroll");
    }
}
