package de.jakob.lotm.faction.mission;

import de.jakob.lotm.faction.Faction;
import de.jakob.lotm.faction.FactionManager;
import de.jakob.lotm.faction.FactionRank;
import de.jakob.lotm.faction.FactionStructureIndex;
import de.jakob.lotm.faction.HeadTrial;
import de.jakob.lotm.item.ModIngredients;
import de.jakob.lotm.item.PotionIngredient;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

public final class MissionGenerator {
   private static final float[] RANK_MULTIPLIER = new float[]{1.0F, 1.5F, 2.5F, 4.0F, 6.0F, 9.0F};
   private static final List<MissionGenerator.Errand> ERRANDS = List.of(
      new MissionGenerator.Errand(Items.CANDLE, 4),
      new MissionGenerator.Errand(Items.PAPER, 16),
      new MissionGenerator.Errand(Items.BOOK, 3),
      new MissionGenerator.Errand(Items.GLASS_BOTTLE, 8),
      new MissionGenerator.Errand(Items.IRON_INGOT, 8),
      new MissionGenerator.Errand(Items.BREAD, 12),
      new MissionGenerator.Errand(Items.LEATHER, 6),
      new MissionGenerator.Errand(Items.COAL, 16),
      new MissionGenerator.Errand(Items.INK_SAC, 6),
      new MissionGenerator.Errand(Items.WHITE_WOOL, 8),
      new MissionGenerator.Errand(Items.HONEY_BOTTLE, 3),
      new MissionGenerator.Errand(Items.AMETHYST_SHARD, 6),
      new MissionGenerator.Errand(Items.FEATHER, 10),
      new MissionGenerator.Errand(Items.GOLD_INGOT, 4),
      new MissionGenerator.Errand(Items.REDSTONE, 12)
   );

   private MissionGenerator() {
   }

   public static MissionGenerator.Band band(FactionRank rank) {
      return switch (rank) {
         case INFORMANT -> new MissionGenerator.Band(9, 9);
         case MEMBER -> new MissionGenerator.Band(8, 9);
         case OFFICER -> new MissionGenerator.Band(7, 8);
         case SENIOR -> new MissionGenerator.Band(6, 7);
         case SAINT -> new MissionGenerator.Band(5, 6);
         default -> new MissionGenerator.Band(4, 5);
      };
   }

   public static List<FactionMission> board(MissionGenerator.Context ctx, int count) {
      List<FactionMission> out = new ArrayList<>();

      for (int i = 0; i < count * 3 && out.size() < count; i++) {
         FactionMission mission = roll(ctx, pickType(ctx));
         if (mission != null) {
            out.add(mission);
         }
      }

      return out;
   }

   private static MissionType pickType(MissionGenerator.Context ctx) {
      int[] weights = switch (ctx.rank()) {
         case INFORMANT -> new int[]{10, 20, 10, 20, 40};
         case MEMBER -> new int[]{30, 25, 15, 15, 15};
         default -> new int[]{45, 25, 15, 15, 0};
      };
      int total = 0;

      for (int w : weights) {
         total += w;
      }

      int roll = ctx.random().nextInt(total);

      for (int i = 0; i < weights.length; i++) {
         roll -= weights[i];
         if (roll < 0) {
            return MissionType.values()[i];
         }
      }

      return MissionType.ERRAND;
   }

   @Nullable
   private static FactionMission roll(MissionGenerator.Context ctx, MissionType type) {
      RandomSource random = ctx.random();

      return switch (type) {
         case HUNT -> {
            MissionGenerator.Band band = band(ctx.rank());
            int strongest = band.strongest();
            int weakest = band.weakest();
            int count = random.nextFloat() < 0.3F ? 2 : 1;
            String target = "";
            List<String> enemies = enemiesWithPathways(ctx.faction(), weakest);
            float roll = random.nextFloat();
            if (!enemies.isEmpty() && roll < 0.2F) {
               target = enemies.get(random.nextInt(enemies.size()));
            } else if (!enemies.isEmpty() && roll < 0.45F) {
               target = "#enemy";
            }

            yield make(ctx, type, target, "", strongest, weakest, 0L, count);
         }
         case RETRIEVE -> {
            if (ctx.rank().atLeast(FactionRank.SENIOR) && random.nextFloat() < 0.25F) {
               yield make(ctx, type, "#artifact", "", 9, 9, 0L, 1);
            } else {
               MissionGenerator.Band band = band(ctx.rank());
               int sequence = band.strongest() + random.nextInt(band.weakest() - band.strongest() + 1);
               List<PotionIngredient> options = ModIngredients.getAll().stream().filter(i -> i.getSequence() == sequence).toList();
               if (options.isEmpty()) {
                  yield null;
               } else {
                  Item item = options.get(random.nextInt(options.size()));
                  yield make(ctx, type, BuiltInRegistries.ITEM.getKey(item).toString(), "", 9, 9, 0L, 1 + random.nextInt(2));
               }
            }
         }
         case ERRAND -> {
            MissionGenerator.Errand errand = ERRANDS.get(random.nextInt(ERRANDS.size()));
            yield make(ctx, type, BuiltInRegistries.ITEM.getKey(errand.item()).toString(), "", 9, 9, 0L, errand.count());
         }
         case DELIVER -> {
            List<FactionStructureIndex.Base> options = FactionStructureIndex.knownBases(ctx.level())
               .stream()
               .filter(b -> b.faction().id().equals(ctx.faction().id()) || FactionManager.areAllies(b.faction().id(), ctx.faction().id()))
               .filter(b -> within(ctx.origin(), b.center(), 120, 4000))
               .toList();
            if (options.isEmpty()) {
               yield null;
            } else {
               FactionStructureIndex.Base base = options.get(random.nextInt(options.size()));
               yield make(ctx, type, base.faction().id(), "", 9, 9, base.center().asLong(), 1);
            }
         }
         case INVESTIGATE -> {
            if (random.nextBoolean()) {
               List<FactionStructureIndex.Base> enemyBases = FactionStructureIndex.knownBases(ctx.level())
                  .stream()
                  .filter(b -> FactionManager.areEnemies(b.faction().id(), ctx.faction().id()))
                  .filter(b -> within(ctx.origin(), b.center(), 150, 4000))
                  .toList();
               if (!enemyBases.isEmpty()) {
                  FactionStructureIndex.Base base = enemyBases.get(random.nextInt(enemyBases.size()));
                  yield make(ctx, type, base.faction().id(), "", 9, 9, base.center().asLong(), 1);
               }
            }

            double angle = random.nextDouble() * Math.PI * 2.0;
            int distance = 200 + random.nextInt(500);
            BlockPos spot = new BlockPos(ctx.origin().getX() + (int)(Math.cos(angle) * distance), 0, ctx.origin().getZ() + (int)(Math.sin(angle) * distance));
            yield make(ctx, type, "", "", 9, 9, spot.asLong(), 1);
         }
      };
   }

   public static FactionMission promotion(MissionGenerator.Context ctx, FactionRank next) {
      String target;
      String pathway;
      int strongest;
      int weakest;
      int count;
      target = "#enemy";
      pathway = "";
      count = 1;
      switch (next) {
         case OFFICER:
            strongest = 6;
            weakest = 7;
            break;
         case SENIOR:
            strongest = 5;
            weakest = 5;
            break;
         case SAINT:
            strongest = 3;
            weakest = 4;

            for (String id : ctx.faction().enemies()) {
               Faction enemy = id.startsWith("#") ? null : FactionManager.get(id);
               if (enemy == null) {
                  continue;
               }
               List<String> pathways = enemy.pathways().stream().filter(p -> reaches(p, 4)).toList();
               if (pathways.isEmpty()) {
                  continue;
               }
               target = enemy.id();
               if (pathways.size() == 1) {
                  pathway = pathways.get(0);
               }
               break;
            }
            break;
         default:
            HeadTrial trial = ctx.faction().headTrial();
            strongest = Math.min(trial.strongest(), trial.weakest());
            weakest = Math.max(trial.strongest(), trial.weakest());
            count = trial.count();
            Faction enemy = FactionManager.get(trial.target());
            if (enemy != null && FactionManager.areEnemies(enemy.id(), ctx.faction().id())) {
               target = enemy.id();
               if (!trial.pathway().isEmpty() && enemy.pathways().contains(trial.pathway()) && reaches(trial.pathway(), weakest)) {
                  pathway = trial.pathway();
               }
            }
      }

      float multiplier = RANK_MULTIPLIER[Math.min(ctx.rank().ordinal(), RANK_MULTIPLIER.length - 1)];
      return new FactionMission(
         newId(ctx.random()),
         MissionType.HUNT,
         target,
         pathway,
         strongest,
         weakest,
         0L,
         count,
         0,
         Math.round(30.0F * multiplier * (next == FactionRank.HEAD ? 2 : 1)),
         0,
         true
      );
   }

   private static boolean reaches(String pathway, int sequence) {
      return BeyonderData.implementedPathways.contains(pathway) && BeyonderData.getHighestImplementedSequence(pathway) <= sequence;
   }

   private static FactionMission make(
      MissionGenerator.Context ctx, MissionType type, String target, String pathway, int minSeq, int maxSeq, long pos, int required
   ) {
      float multiplier = RANK_MULTIPLIER[Math.min(ctx.rank().ordinal(), RANK_MULTIPLIER.length - 1)];

      int base = switch (type) {
         case HUNT -> 15;
         case RETRIEVE, INVESTIGATE -> 10;
         case ERRAND -> 6;
         case DELIVER -> 12;
      };
      if (type == MissionType.HUNT && required > 1) {
         base = base * 3 / 2;
      }

      int points = Math.max(1, Math.round(base * multiplier));
      int money = ctx.random().nextFloat() < 0.3F ? points * 2 : 0;
      return new FactionMission(newId(ctx.random()), type, target, pathway, minSeq, maxSeq, pos, required, 0, points, money, false);
   }

   private static List<String> enemiesWithPathways(Faction faction, int sequence) {
      return FactionManager.enemiesOf(faction.id()).stream().filter(id -> {
         Faction f = FactionManager.get(id);
         return f != null && f.pathways().stream().anyMatch(p -> reaches(p, sequence));
      }).sorted().toList();
   }

   private static boolean within(BlockPos from, BlockPos to, int min, int max) {
      double dx = to.getX() - from.getX();
      double dz = to.getZ() - from.getZ();
      double d = Math.sqrt(dx * dx + dz * dz);
      return d >= min && d <= max;
   }

   private static String newId(RandomSource random) {
      return Long.toString(random.nextLong() & Long.MAX_VALUE, 36);
   }

   public record Band(int strongest, int weakest) {
   }

   public record Context(ServerLevel level, BlockPos origin, Faction faction, FactionRank rank, RandomSource random) {
   }

   private record Errand(Item item, int count) {
   }
}
