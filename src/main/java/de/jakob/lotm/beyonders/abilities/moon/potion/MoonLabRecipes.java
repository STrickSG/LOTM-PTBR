package de.jakob.lotm.beyonders.abilities.moon.potion;

import de.jakob.lotm.beyonders.abilities.moon.blood.MoonBlood;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import org.jetbrains.annotations.Nullable;

public final class MoonLabRecipes {
   public static final List<MoonLabRecipes.Recipe> APOTHECARY = new ArrayList<>();
   public static final List<MoonLabRecipes.Recipe> PROFESSOR = new ArrayList<>();
   private static final MoonLabRecipes.Ingredient WATER_BOTTLE = new MoonLabRecipes.Ingredient((s, b) -> {
      PotionContents c = (PotionContents)s.get(DataComponents.POTION_CONTENTS);
      return s.is(Items.POTION) && c != null && c.is(Potions.WATER) && MoonPotions.data(s).isEmpty();
   }, Component.translatable("item.lotmcraft.moon_lab.water_bottle"));
   private static final MoonLabRecipes.Ingredient VANILLA_POTION = new MoonLabRecipes.Ingredient(
      (s, b) -> {
         PotionContents c = (PotionContents)s.get(DataComponents.POTION_CONTENTS);
         return (s.is(Items.POTION) || s.is(Items.SPLASH_POTION) || s.is(Items.LINGERING_POTION))
            && c != null
            && c.getAllEffects().iterator().hasNext()
            && MoonPotions.data(s).isEmpty();
      },
      Component.translatable("item.lotmcraft.moon_lab.vanilla_potion")
   );
   private static final MoonLabRecipes.Ingredient ANY_POTION = new MoonLabRecipes.Ingredient(
      (s, b) -> s.is(Items.POTION) || s.is(Items.SPLASH_POTION), Component.translatable("item.lotmcraft.moon_lab.any_potion")
   );
   private static final MoonLabRecipes.Ingredient OWN_BLOOD = new MoonLabRecipes.Ingredient(
      (s, b) -> MoonBlood.isBlood(s) && b != null && b.equals(MoonBlood.owner(s)), Component.translatable("item.lotmcraft.moon_lab.own_blood")
   );
   private static final MoonLabRecipes.Ingredient OTHER_BLOOD = new MoonLabRecipes.Ingredient(
      (s, b) -> MoonBlood.isBlood(s) && MoonBlood.owner(s) != null && !MoonBlood.owner(s).equals(b),
      Component.translatable("item.lotmcraft.moon_lab.other_blood")
   );

   private static MoonLabRecipes.Ingredient mod(String name) {
      return new MoonLabRecipes.Ingredient((s, b) -> s.is(item(name)), Component.translatable("item.lotmcraft." + name));
   }

   private static MoonLabRecipes.Ingredient of(Item item) {
      return new MoonLabRecipes.Ingredient((s, b) -> s.is(item), item.getDescription());
   }

   private static MoonLabRecipes.Ingredient ofAny(Component label, Item... items) {
      return new MoonLabRecipes.Ingredient((s, b) -> {
         for (Item i : items) {
            if (s.is(i)) {
               return true;
            }
         }

         return false;
      }, label);
   }

   private static void apothecary(String id, MoonLabRecipes.Ingredient a, MoonLabRecipes.Ingredient b, MoonLabRecipes.Output output, int color) {
      APOTHECARY.add(new MoonLabRecipes.Recipe(id, false, null, a, b, false, output, color));
   }

   private static void professor(
      String id,
      String essence,
      @Nullable MoonLabRecipes.Ingredient solid,
      MoonLabRecipes.Ingredient liquid,
      boolean coil,
      MoonLabRecipes.Output output,
      int color
   ) {
      PROFESSOR.add(new MoonLabRecipes.Recipe(id, true, essence, liquid, solid, coil, output, color));
   }

   public static Item item(String name) {
      return (Item)BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("lotmcraft", name));
   }

   public static int potency(int bloodSeq) {
      if (bloodSeq <= 0) {
         return 5;
      } else if (bloodSeq <= 2) {
         return 4;
      } else if (bloodSeq <= 4) {
         return 3;
      } else {
         return bloodSeq <= 6 ? 2 : 1;
      }
   }

   @Nullable
   public static MoonLabRecipes.Recipe matchCauldron(ItemStack a, ItemStack b) {
      for (MoonLabRecipes.Recipe r : APOTHECARY) {
         if (r.first().test(a, null) && r.second().test(b, null) || r.first().test(b, null) && r.second().test(a, null)) {
            return r;
         }
      }

      return null;
   }

   @Nullable
   public static MoonLabRecipes.Recipe matchLab(ItemStack blood, ItemStack thimble, ItemStack alembic, ItemStack coil, UUID brewer) {
      if (!MoonBlood.isBlood(blood)) {
         return null;
      } else {
         String path = MoonBlood.pathway(blood);

         for (MoonLabRecipes.Recipe r : PROFESSOR) {
            if (path.equals(r.essence())
               && r.first().test(alembic, brewer)
               && (r.second() == null ? thimble.isEmpty() : r.second().test(thimble, brewer))
               && r.coil() == WATER_BOTTLE.test(coil, brewer)) {
               return r;
            }
         }

         return null;
      }
   }

   public static ItemStack result(MoonLabRecipes.Recipe recipe, int potency, ItemStack thimble, ItemStack alembic, @Nullable UUID brewer) {
      ItemStack out;
      switch (recipe.output()) {
         case SPONGE:
            out = new ItemStack(Items.SPONGE);
            out.set(DataComponents.CUSTOM_NAME, recipe.name().copy().withStyle(s -> s.withItalic(false)));
            out.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            break;
         case ENHANCED:
            PotionContents contents = (PotionContents)alembic.get(DataComponents.POTION_CONTENTS);
            List<MobEffectInstance> effects = new ArrayList<>();

            for (MobEffectInstance e : contents.getAllEffects()) {
               effects.add(new MobEffectInstance(e.getEffect(), e.getDuration(), e.getAmplifier() + potency, e.isAmbient(), e.isVisible(), e.showIcon()));
            }

            out = alembic.copyWithCount(1);
            out.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(contents.getColor()), effects));
            out.set(
               DataComponents.CUSTOM_NAME,
               Component.translatable("item.lotmcraft.moon_potion.enhanced_of", new Object[]{alembic.getHoverName(), potency})
                  .withStyle(s -> s.withItalic(false).withColor(-706485))
            );
            break;
         case DISGUISED:
            out = thimble.copyWithCount(1);
            break;
         default:
            out = new ItemStack(recipe.output() == MoonLabRecipes.Output.SPLASH ? Items.SPLASH_POTION : Items.POTION);
            out.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(recipe.color()), List.of()));
            out.set(DataComponents.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE);
            out.set(DataComponents.CUSTOM_NAME, recipe.name().copy().withStyle(s -> s.withItalic(false)));
      }

      CompoundTag d = new CompoundTag();
      d.putString("type", recipe.id());
      d.putInt("potency", potency);
      d.putBoolean("professor", recipe.professor());
      if (recipe.output() == MoonLabRecipes.Output.ENHANCED) {
         d.putBoolean("potent", true);
      }

      if (recipe.id().equals("love")) {
         d.putUUID("owner", MoonBlood.owner(alembic));
         d.putInt("owner_seq", MoonBlood.sequence(alembic));
      }

      if (recipe.id().equals("curse_bottle")) {
         d.putUUID("owner", MoonBlood.owner(alembic));
      }

      if (recipe.id().equals("growth_inductor") && brewer != null) {
         d.putUUID("brewer", brewer);
      }

      CompoundTag root = out.has(DataComponents.CUSTOM_DATA) ? ((CustomData)out.get(DataComponents.CUSTOM_DATA)).copyTag() : new CompoundTag();
      root.put("lotm_moon_potion", d);
      out.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
      if (recipe.output() != MoonLabRecipes.Output.DISGUISED && recipe.output() != MoonLabRecipes.Output.ENHANCED) {
         int p = Math.max(1, potency);
         out.set(
            DataComponents.LORE,
            new ItemLore(
               List.of(
                  Component.translatable("item.lotmcraft.moon_lab.potency." + potency).withStyle(s -> s.withItalic(false).withColor(-6645072)),
                  Component.translatable("item.lotmcraft.moon_potion." + recipe.id() + ".desc", new Object[]{time(30 + (p - 1) * 22), time(10 + (p - 1) * 12)})
                     .withStyle(s -> s.withItalic(false).withColor(-3618600))
               )
            )
         );
      }

      return out;
   }

   private static String time(int seconds) {
      if (seconds < 60) {
         return seconds + " s";
      } else {
         return seconds % 60 == 0 ? seconds / 60 + " min" : seconds / 60 + " min " + seconds % 60 + " s";
      }
   }

   public static List<Component> describeUses(ItemStack stack) {
      List<Component> out = new ArrayList<>();

      for (MoonLabRecipes.Recipe r : APOTHECARY) {
         if (r.first().test(stack, null) || r.second().test(stack, null)) {
            out.add(Component.translatable("lotm.moon.discern.recipe_cauldron", new Object[]{r.name(), r.first().label(), r.second().label()}));
         }
      }

      boolean blood = MoonBlood.isBlood(stack);
      String path = blood ? MoonBlood.pathway(stack) : null;

      for (MoonLabRecipes.Recipe rx : PROFESSOR) {
         boolean uses = blood ? rx.essence().equals(path) : rx.first().test(stack, null) || rx.second() != null && rx.second().test(stack, null);
         if (uses) {
            MutableComponent line = Component.translatable(
               "lotm.moon.discern.recipe_lab",
               new Object[]{
                  rx.name(),
                  Component.translatable("item.lotmcraft.moon_lab.essence", new Object[]{Component.translatable("lotm.pathway." + rx.essence())}),
                  rx.second() == null ? Component.literal("-") : rx.second().label(),
                  rx.first().label()
               }
            );
            if (rx.coil()) {
               line.append(Component.translatable("lotm.moon.discern.recipe_coil"));
            }

            out.add(line);
         }
      }

      return out;
   }

   static {
      apothecary("universal_remedy", of(Items.GOLD_INGOT), mod("purified_water"), MoonLabRecipes.Output.DRINK, 15254362);
      apothecary("healing_propagator", of(Items.HONEYCOMB), mod("purified_water"), MoonLabRecipes.Output.DRINK, 15901498);
      apothecary(
         "swimming_ointment",
         ofAny(Items.PRISMARINE_SHARD.getDescription(), Items.PRISMARINE_SHARD, Items.PRISMARINE_CRYSTALS),
         of(Items.SLIME_BALL),
         MoonLabRecipes.Output.DRINK,
         5945544
      );
      apothecary("libido_booster", mod("mummy_ashes"), mod("purified_water"), MoonLabRecipes.Output.DRINK, 14183066);
      apothecary("performance_enhancer", of(Items.GUNPOWDER), of(Items.MAGMA_CREAM), MoonLabRecipes.Output.DRINK, 13127722);
      apothecary("rage_inducer", mod("cursed_crystal"), mod("purified_water"), MoonLabRecipes.Output.DRINK, 10099226);
      apothecary("night_eye_drops", of(Items.GHAST_TEAR), of(Items.MAGMA_CREAM), MoonLabRecipes.Output.DRINK, 3820170);
      apothecary("symptoms_suppressor", of(Items.POPPY), mod("larch_essential_oil"), MoonLabRecipes.Output.DRINK, 12103840);
      apothecary("potent_poison", of(Items.SPIDER_EYE), mod("poison_hemlock"), MoonLabRecipes.Output.SPLASH, 5147178);
      apothecary("mind_soothing", of(Items.GLOW_BERRIES), of(Items.HONEY_BOTTLE), MoonLabRecipes.Output.DRINK, 10537200);
      professor("enhanced", "moon", null, VANILLA_POTION, false, MoonLabRecipes.Output.ENHANCED, 16070731);
      professor("solar_water", "sun", mod("crystal_sunflower"), of(Items.HONEY_BOTTLE), false, MoonLabRecipes.Output.SPLASH, 16771226);
      professor("shadow", "darkness", of(Items.WITHER_ROSE), mod("liquor"), false, MoonLabRecipes.Output.DRINK, 1707812);
      professor("dragons_breath", "red_priest", of(Items.GUNPOWDER), of(Items.MAGMA_CREAM), false, MoonLabRecipes.Output.DRINK, 14238746);
      professor("scent_masking", "fool", mod("wandering_skin_pus"), mod("liquor"), false, MoonLabRecipes.Output.DRINK, 6978138);
      professor("cleansing", "twilight_giant", mod("deep_grained_walnut"), mod("white_chestnut_balm"), false, MoonLabRecipes.Output.DRINK, 9092499);
      professor("anti_dreaming", "visionary", mod("droplet_gem_powder"), mod("purified_water"), false, MoonLabRecipes.Output.DRINK, 10465535);
      professor("mind_fortifying", "white_tower", mod("mirror_dragon_eyes"), of(Items.HONEY_BOTTLE), true, MoonLabRecipes.Output.DRINK, 7317724);
      professor("love", "demoness", ANY_POTION, OWN_BLOOD, false, MoonLabRecipes.Output.DISGUISED, 15755944);
      professor("invisibility_draught", "error", of(Items.STONE), mod("liquor"), false, MoonLabRecipes.Output.DRINK, 13160664);
      professor("astral_anchor", "door", mod("gem_devouring_worm"), mod("liquor"), false, MoonLabRecipes.Output.DRINK, 8018632);
      professor("lightning_rod", "tyrant", of(Items.WIND_CHARGE), mod("hornbeam_essential_oils"), false, MoonLabRecipes.Output.DRINK, 5941503);
      professor("sin_eater", "hanged_man", mod("human_skined_shadow_characteristic"), mod("swamp_giant_blood"), false, MoonLabRecipes.Output.DRINK, 3811866);
      professor("pale_fire", "death", mod("trapped_ghost_residue_powder"), mod("hornbeam_essential_oils"), false, MoonLabRecipes.Output.DRINK, 12118240);
      professor("star_light", "hermit", mod("meteorite_crystal"), mod("purified_water"), false, MoonLabRecipes.Output.DRINK, 13154559);
      professor("artifact_suppressing", "paragon", of(Items.GOLD_INGOT), mod("mercury"), false, MoonLabRecipes.Output.DRINK, 11580600);
      professor("growth_inductor", "mother", mod("beyonder_heart"), OTHER_BLOOD, false, MoonLabRecipes.Output.DRINK, 5941322);
      professor("corruption_absorbent", "abyss", mod("black_heart_of_an_archdemon"), of(Items.SPONGE), false, MoonLabRecipes.Output.SPONGE, 4856362);
      professor("entropic_aerosol", "black_emperor", of(Items.WIND_CHARGE), mod("another_tears"), false, MoonLabRecipes.Output.SPLASH, 9075258);
      professor("curse_bottle", "chained", mod("fingernail_sized_self_made_rubber_mask"), OTHER_BLOOD, false, MoonLabRecipes.Output.SPLASH, 5913194);
      professor("barrier_oil", "justiciar", mod("moonstone"), of(Items.SLIME_BALL), false, MoonLabRecipes.Output.DRINK, 15261896);
      professor("liquid_luck", "wheel_of_fortune", of(Items.RABBIT_FOOT), mod("distilled_liquor"), false, MoonLabRecipes.Output.DRINK, 15781952);
   }

   public record Ingredient(MoonLabRecipes.Matcher matcher, Component label) {
      boolean test(ItemStack stack, @Nullable UUID brewer) {
         return !stack.isEmpty() && this.matcher.test(stack, brewer);
      }
   }

   public interface Matcher {
      boolean test(ItemStack var1, @Nullable UUID var2);
   }

   public static enum Output {
      DRINK,
      SPLASH,
      SPONGE,
      ENHANCED,
      DISGUISED;
   }

   public record Recipe(
      String id,
      boolean professor,
      @Nullable String essence,
      MoonLabRecipes.Ingredient first,
      @Nullable MoonLabRecipes.Ingredient second,
      boolean coil,
      MoonLabRecipes.Output output,
      int color
   ) {
      public boolean bottled() {
         return this.output != MoonLabRecipes.Output.ENHANCED && this.output != MoonLabRecipes.Output.DISGUISED && this.output != MoonLabRecipes.Output.SPONGE;
      }

      public Component name() {
         return Component.translatable("item.lotmcraft.moon_potion." + this.id);
      }
   }
}
