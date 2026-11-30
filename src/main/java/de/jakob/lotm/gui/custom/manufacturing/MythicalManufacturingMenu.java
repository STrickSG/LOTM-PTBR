package de.jakob.lotm.gui.custom.manufacturing;

import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.beyonders.abilities.paragon.handler.MythicalArt;
import java.util.Optional;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.Items;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Registry;
import net.minecraft.core.Holder;
import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeModifications;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.paragon.handler.MythicalWeaponHandler;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.gui.ModMenuTypes;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.item.custom.BeyonderBloodItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class MythicalManufacturingMenu extends ManufacturingMenu {
    private static final float WEAPON_COST = 300f;
    private static final float CHARM_COST_PER_SEQUENCE = 50f;
    public static final long WEAPON_DURATION = 20L * 60 * 20;
    public static final long CHARM_DURATION = 20L * 60 * 60;

    private static final float POTION_COST = 150f;
    private static final float BOOK_COST = 250f;
    private static final float ART_COST = 600f;
    private static final int POTION_TICKS = 20 * 60 * 3;
    private static final List<Holder<MobEffect>> POTION_EFFECTS = List.of(MobEffects.MOVEMENT_SPEED, MobEffects.MOVEMENT_SLOWDOWN,
            MobEffects.DAMAGE_BOOST, MobEffects.JUMP, MobEffects.REGENERATION, MobEffects.FIRE_RESISTANCE, MobEffects.WATER_BREATHING,
            MobEffects.INVISIBILITY, MobEffects.NIGHT_VISION, MobEffects.WEAKNESS, MobEffects.POISON, MobEffects.SLOW_FALLING,
            MobEffects.HEAL, MobEffects.HARM, MobEffects.LUCK, MobEffects.DAMAGE_RESISTANCE);

    private final List<String> pending = new ArrayList<>();

    public MythicalManufacturingMenu(int containerId, Inventory inventory) {
        super(ModMenuTypes.MYTHICAL_MANUFACTURING_MENU.get(), containerId, inventory);
    }

    private boolean charmInputs() {
        return main().is(ModItems.BLANK_CHARM.get()) && ingredient().getItem() instanceof BeyonderBloodItem
                && ingredient().has(ModDataComponents.BLOOD_PATHWAY) && ingredient().has(ModDataComponents.BLOOD_SEQUENCE);
    }

    private boolean weaponInputs() {
        return MythicalWeaponHandler.isWeapon(main()) && !main().has(ModDataComponents.MYTHICAL_WEAPON);
    }

    private static boolean charmable(Ability ability) {
        return ability.canBeUsedInArtifact && ability.canBeUsedInCharm && !(ability instanceof ToggleAbility) && !KnowledgeModifications.abilityBlocked(ability.getId());
    }

    private boolean potionInputs() {
        PotionContents contents = main().get(DataComponents.POTION_CONTENTS);
        return main().is(Items.POTION) && contents != null && contents.is(Potions.WATER) && contents.customEffects().isEmpty();
    }

    private boolean artInputs() {
        if (!MythicalArt.canCarry(main()) || main().has(ModDataComponents.MYTHICAL_EMOTION)) return false;
        return player.isCreative() || BeyonderData.isBeyonder(player) && BeyonderData.getSequence(player) <= 1;
    }

    private boolean bookInputs() {
        return main().is(Items.BOOK);
    }

    @Override
    public boolean searchable() {
        return true;
    }

    @Override
    protected void computeOptions(List<String> options, List<Float> costs) {
        pending.clear();
        if (artInputs()) {
            for (String emotion : MythicalArt.emotionsFor(main())) {
                pending.add(emotion);
                options.add("Y:" + emotion);
                costs.add(ART_COST);
            }
            return;
        }
        if (potionInputs()) {
            for (Holder<MobEffect> effect : POTION_EFFECTS) {
                String id = BuiltInRegistries.MOB_EFFECT.getKey(effect.value()).toString();
                pending.add(id);
                options.add("X:" + id);
                costs.add(POTION_COST);
            }
            return;
        }
        if (bookInputs()) {
            Registry<Enchantment> registry = player.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
            List<ResourceLocation> keys = new ArrayList<>(registry.keySet());
            keys.sort(Comparator.comparing(ResourceLocation::toString));
            for (ResourceLocation key : keys) {
                pending.add(key.toString());
                options.add("E:" + key);
                costs.add(BOOK_COST);
            }
            return;
        }
        if (weaponInputs()) {
            for (String effect : MythicalWeaponHandler.EFFECTS) {
                pending.add(effect);
                options.add("W:" + effect);
                costs.add(WEAPON_COST);
            }
            return;
        }
        if (!charmInputs()) return;
        String pathway = ingredient().get(ModDataComponents.BLOOD_PATHWAY);
        int sequence = ingredient().get(ModDataComponents.BLOOD_SEQUENCE);
        List<Ability> pool = new ArrayList<>();
        for (Ability ability : LOTMCraft.abilityHandler.getByPathwayAndSequence(pathway, sequence)) {
            if (charmable(ability)) pool.add(ability);
        }
        pool.sort(Comparator.comparingInt((Ability ability) -> ability.getRequirements().get(pathway)).thenComparing(Ability::getId));
        for (Ability ability : pool) {
            float cost = CHARM_COST_PER_SEQUENCE * (10 - ability.getRequirements().get(pathway));
            if (ability instanceof SelectableAbility selectable) {
                String[] subs = selectable.getSequenceDependantAbilityNames(sequence);
                for (int sub = 0; sub < subs.length; sub++) {
                    pending.add(ability.getId() + "#" + sub);
                    options.add("C:" + ability.getId() + "#" + sub + "#" + subs[sub]);
                    costs.add(cost);
                }
            }
            else {
                pending.add(ability.getId());
                options.add("C:" + ability.getId());
                costs.add(cost);
            }
        }
    }

    @Override
    protected ItemStack craft(ServerPlayer player, int option) {
        if (option >= pending.size()) return ItemStack.EMPTY;
        long now = player.level().getGameTime();
        if (artInputs()) {
            ItemStack art = MythicalArt.imbue(main().copyWithCount(1), pending.get(option), player.getUUID());
            main().shrink(1);
            return art;
        }
        if (potionInputs()) {
            Holder<MobEffect> effect = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(pending.get(option))).orElse(null);
            if (effect == null) return ItemStack.EMPTY;
            ItemStack potion = new ItemStack(Items.POTION);
            int ticks = effect.value().isInstantenous() ? 1 : POTION_TICKS;
            potion.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(effect.value().getColor()),
                    List.of(new MobEffectInstance(effect, ticks, 2))));
            potion.set(DataComponents.ITEM_NAME, Component.translatable("item.lotmcraft.mythical_potion", effect.value().getDisplayName()));
            potion.set(ModDataComponents.MYTHICAL_EXPIRES, now + WEAPON_DURATION);
            main().shrink(1);
            return potion;
        }
        if (bookInputs()) {
            Registry<Enchantment> registry = player.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
            Holder<Enchantment> enchantment = registry.getHolder(ResourceLocation.parse(pending.get(option))).orElse(null);
            if (enchantment == null) return ItemStack.EMPTY;
            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            ItemEnchantments.Mutable stored = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            stored.set(enchantment, enchantment.value().getMaxLevel());
            book.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());
            book.set(ModDataComponents.MYTHICAL_EXPIRES, now + WEAPON_DURATION);
            main().shrink(1);
            return book;
        }
        if (weaponInputs()) {
            ItemStack weapon = main().copyWithCount(1);
            MythicalWeaponHandler.imbue(weapon, pending.get(option), now + WEAPON_DURATION);
            main().shrink(1);
            return weapon;
        }
        if (!charmInputs()) return ItemStack.EMPTY;
        ItemStack charm = new ItemStack(ModItems.CHARM.get());
        String[] choice = pending.get(option).split("#");
        charm.set(ModDataComponents.CHARM_ABILITY, choice[0]);
        if (choice.length > 1) charm.set(ModDataComponents.CHARM_SUB, Integer.parseInt(choice[1]));
        charm.set(ModDataComponents.BLOOD_PATHWAY, ingredient().get(ModDataComponents.BLOOD_PATHWAY));
        charm.set(ModDataComponents.BLOOD_SEQUENCE, ingredient().get(ModDataComponents.BLOOD_SEQUENCE));
        charm.set(ModDataComponents.MYTHICAL_EXPIRES, now + CHARM_DURATION);
        main().shrink(1);
        ingredient().shrink(1);
        return charm;
    }
}
