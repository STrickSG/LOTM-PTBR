package de.jakob.lotm.faction.shop;

import de.jakob.lotm.beyonders.artifacts.ArtifactFormationHandler;
import de.jakob.lotm.beyonders.artifacts.ArtifactGenerator;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.beyonders.potions.PotionRecipeItem;
import de.jakob.lotm.beyonders.potions.PotionRecipeItemHandler;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.faction.Faction;
import de.jakob.lotm.faction.FactionRank;
import de.jakob.lotm.item.ModIngredients;
import de.jakob.lotm.item.PotionIngredient;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class FactionShopCatalog {
   private static final Map<String, List<ShopListing>> CACHE = new ConcurrentHashMap<>();

   private FactionShopCatalog() {
   }

   public static void clear() {
      CACHE.clear();
   }

   public static List<ShopListing> of(Faction faction) {
      return CACHE.computeIfAbsent(faction.id(), id -> build(faction));
   }

   private static List<ShopListing> build(Faction faction) {
      Map<String, ShopListing> listings = new LinkedHashMap<>();

      for (int sequence = 9; sequence >= 1; sequence--) {
         for (String pathway : faction.pathways()) {
            for (PotionIngredient ingredient : ingredientsOf(pathway)) {
               if (ingredient.getSequence() == sequence) {
                  add(listings, ingredient, pathway, sequence, ShopPrices.Kind.INGREDIENT);
               }
            }

            PotionRecipeItem formula = PotionRecipeItemHandler.selectRecipeOfPathwayAndSequence(pathway, sequence);
            if (formula != null) {
               add(listings, formula, pathway, sequence, ShopPrices.Kind.FORMULA);
            }

            if (sequence >= 6) {
               BeyonderCharacteristicItem characteristic = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(pathway, sequence);
               if (characteristic != null) {
                  add(listings, characteristic, pathway, sequence, ShopPrices.Kind.CHARACTERISTIC);
               }
            }
         }
      }

      return List.copyOf(listings.values());
   }

   private static List<PotionIngredient> ingredientsOf(String pathway) {
      List<PotionIngredient> out = new ArrayList<>(ModIngredients.getAllOfPathway(pathway));
      if (pathway.equals("wheel_of_fortune")) {
         out.addAll(ModIngredients.getAllOfPathway("wheel"));
      }

      return out;
   }

   private static void add(Map<String, ShopListing> listings, Item item, String pathway, int sequence, ShopPrices.Kind kind) {
      String key = "item:" + BuiltInRegistries.ITEM.getKey(item);
      if (listings.containsKey(key)) {
         return;
      }
      listings.put(
         key,
         new ShopListing(
            key,
            new ItemStack(item),
            pathway,
            sequence,
            ShopPrices.money(kind, sequence),
            ShopPrices.quests(kind, sequence),
            ShopPrices.points(kind, sequence),
            ShopPrices.pointsRank(sequence),
            -1
         )
      );
   }

   public static List<ShopListing> rollVault(Faction faction, RandomSource random) {
      String pathway = artifactPathway(faction);
      if (pathway == null) {
         return List.of();
      } else {
         List<ShopListing> vault = new ArrayList<>();
         vault.add(artifact("vault:low", pathway, 6 - random.nextInt(2), 200, FactionRank.SENIOR, random));
         if (random.nextFloat() < 0.5F) {
            vault.add(artifact("vault:high", pathway, 4 - random.nextInt(2), 600, FactionRank.SAINT, random));
         }

         vault.removeIf(Objects::isNull);
         return vault;
      }
   }

   @Nullable
   private static String artifactPathway(Faction faction) {
      for (String pathway : faction.pathways()) {
         if (BeyonderData.implementedPathways.contains(pathway)) {
            return pathway;
         }
      }

      return null;
   }

   @Nullable
   private static ShopListing artifact(String key, String pathway, int sequence, int points, FactionRank rank, RandomSource random) {
      try {
         ItemStack stack = ArtifactFormationHandler.createArtifact(
            new ArtifactGenerator.Source(pathway, sequence),
            List.of(),
            ArtifactGenerator.Method.TIME,
            ItemStack.EMPTY,
            List.of(),
            new Random(random.nextLong())
         );
         if (stack.isEmpty()) {
            return null;
         } else {
            stack.set(ModDataComponents.SEALED_ARTIFACT_APPRAISED, true);
            return new ShopListing(key, stack, pathway, sequence, -1, -1, points, rank, 1);
         }
      } catch (RuntimeException e) {
         return null;
      }
   }

   public static List<ShopListing> rollTraderStock(RandomSource random) {
      List<ShopListing> stock = new ArrayList<>();
      Set<Item> seen = new HashSet<>();
      int count = 4 + random.nextInt(4);

      for (int attempt = 0; attempt < count * 4 && stock.size() < count; attempt++) {
         int sequence = 6 + random.nextInt(4);
         float roll = random.nextFloat();
         ShopPrices.Kind kind = roll < 0.55F ? ShopPrices.Kind.INGREDIENT : (roll < 0.8F ? ShopPrices.Kind.FORMULA : ShopPrices.Kind.CHARACTERISTIC);

         Item item = switch (kind) {
            case INGREDIENT -> {
               List<PotionIngredient> all = ModIngredients.getAll().stream().filter(i -> i.getSequence() == sequence).toList();
               yield all.isEmpty() ? null : all.get(random.nextInt(all.size()));
            }
            case FORMULA -> PotionRecipeItemHandler.selectRandomRecipeOfSequence(random, sequence);
            case CHARACTERISTIC -> BeyonderCharacteristicItemHandler.selectRandomCharacteristicOfSequence(random, sequence);
         };
         if (item == null || !seen.add(item)) {
            continue;
         }
         String pathway = pathwayOf(item);
         if (!pathway.isEmpty() && !BeyonderData.implementedPathways.contains(pathway)) {
            continue;
         }
         int price = Math.max(1, ShopPrices.money(kind, sequence) * (85 + random.nextInt(41)) / 100);
         stock.add(new ShopListing("stock:" + stock.size(), new ItemStack(item), pathway, sequence, price, -1, -1, null, 1 + random.nextInt(3)));
      }

      return stock;
   }

   public static String pathwayOf(Item item) {
      if (item instanceof BeyonderCharacteristicItem c) {
         return c.getPathway();
      }
      if (item instanceof PotionRecipeItem r && r.getRecipe() != null) {
         return r.getRecipe().potion().getPathway();
      }
      if (item instanceof PotionIngredient i && i.getPathways() != null && i.getPathways().length == 1) {
         String p = i.getPathways()[0];
         return p.equals("wheel") ? "wheel_of_fortune" : p;
      }
      return "";
   }
}
