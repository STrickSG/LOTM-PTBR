package de.jakob.lotm.beyonders.abilities.hermit;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.hermit.spells.HermitSpell;
import de.jakob.lotm.beyonders.abilities.hermit.spells.HermitSpells;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WarlockSpellsAbility extends SelectableAbility {

    private static final List<HermitSpell> NPC_SPELLS = List.of(HermitSpell.HAND_OF_FORCE, HermitSpell.WIND, HermitSpell.FLAMES,
            HermitSpell.SOUL_SUMMONING, HermitSpell.LIGHTNING, HermitSpell.PLANT_SNARE, HermitSpell.ILLUSORY_ROPES);

    public WarlockSpellsAbility(String id) {
        super(id, 1.5f);
        isHoldable(30);
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        canBeUsedInCharm = false;
        canBeShared = false;
        optimalDistance = 12f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HermitUtil.PATHWAY, 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 10;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return Arrays.stream(HermitSpell.values()).filter(s -> !s.scrollOnly()).map(HermitSpell::key).toArray(String[]::new);
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        return Arrays.stream(HermitSpell.values())
                .filter(s -> !s.scrollOnly() && s.research().length == 0 && s.castableLiveIgnoringResearch(sequence))
                .map(HermitSpell::key).toArray(String[]::new);
    }

    @Override
    public String[] getSequenceDependantAbilityNames(LivingEntity entity, int sequence) {
        return HermitSpell.live(entity, sequence).stream().map(HermitSpell::key).toArray(String[]::new);
    }

    @Override
    public int getHoldTime(LivingEntity entity, int subIndex) {
        int seq = BeyonderData.getSequence(entity);
        return seq <= 5 ? 10 : seq == 6 ? 20 : 30;
    }

    private static HermitSpell spellAt(LivingEntity entity, int index) {
        List<HermitSpell> spells = HermitSpell.live(entity, BeyonderData.getSequence(entity));
        return index >= 0 && index < spells.size() ? spells.get(index) : null;
    }

    @Override
    public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        HermitSpell spell = spellAt(entity, subIndex);
        if (spell == null) return;
        if (ticks == 1) {
            FxHandler.playAtFeet(level, "hermit_focus", entity, 1);
            level.playSound(null, entity.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8f, 1.4f);
        }
        if (ticks == Math.max(2, holdTime / 2)) {
            Vec3 look = entity.getLookAngle();
            FxHandler.play(level, spell.sigil().fx(), entity.getEyePosition().add(look.scale(1.2)).add(0, -0.2, 0), 0.8,
                    FxHandler.facing(entity, 0));
            level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 0.8f + ticks * 0.02f);
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!de.jakob.lotm.entity.goals.NPCAI.hasTarget(entity)) return -1;
        List<HermitSpell> live = HermitSpell.live(entity, BeyonderData.getSequence(entity));
        List<HermitSpell> usable = NPC_SPELLS.stream().filter(live::contains).toList();
        if (usable.isEmpty()) return -1;
        return live.indexOf(usable.get(random.nextInt(usable.size())));
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        HermitSpell spell = spellAt(entity, index);
        if (spell == null) return;
        int seq = BeyonderData.getSequence(entity);
        Player player = entity instanceof Player p && !p.hasInfiniteMaterials() ? p : null;

        Item material = spell.materialFor(seq, false);
        int slot = -1;
        if (player != null && material != null) {
            slot = findMaterial(player, material);
            if (slot < 0) {
                HermitUtil.warn(entity, "lotm.hermit.missing_material", new ItemStack(material).getHoverName());
                AbilityUtil.refund(player, this);
                return;
            }
        }

        float cost = spell.cost() * (material == null && spell.material() != null ? 1.25f : 1f);
        if (player != null && BeyonderData.getSpirituality(player) < cost * BeyonderData.getSpiritualityCostMultiplier()) {
            HermitUtil.warn(entity, "lotm.hermit.no_spirituality");
            AbilityUtil.refund(player, this);
            return;
        }

        if (!HermitSpells.cast(spell, serverLevel, entity, HermitUtil.power(entity))) {
            HermitUtil.warn(entity, "lotm.hermit.no_target");
            if (player != null) AbilityUtil.refund(player, this);
            return;
        }

        HermitUtil.spend(entity, cost);
        if (player != null && slot >= 0) player.getInventory().getItem(slot).shrink(1);
        level.playSound(null, entity.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 0.7f, 1.3f);
        HermitUtil.act(entity, "cast_spell");
        HermitUtil.act(entity, "cast_" + spell.id());
    }

    static int findMaterial(Player player, Item material) {
        if (player.getOffhandItem().is(material)) return net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(material)) return i;
        }
        return -1;
    }

    static Component spellName(HermitSpell spell) {
        return Component.translatable(spell.key());
    }
}
