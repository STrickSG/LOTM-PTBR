package de.jakob.lotm.beyonders.quest.dialogue;

import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.faction.Faction;
import de.jakob.lotm.faction.FactionData;
import de.jakob.lotm.faction.FactionManager;
import de.jakob.lotm.faction.FactionStructureIndex;
import de.jakob.lotm.faction.PlayerFactions;
import de.jakob.lotm.faction.StructureLookup;
import de.jakob.lotm.faction.mission.FactionMission;
import de.jakob.lotm.faction.mission.MissionType;
import de.jakob.lotm.item.ModIngredients;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.item.PotionIngredient;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.jetbrains.annotations.Nullable;

public final class RumourLeads {
   private static final int INFORMED_PERCENT = 25;
   private static final long COOLDOWN = 6000L;
   private static final String TOLD = "lotm_lead_told";
   private static final String PLAYER_LAST = "lotm_last_lead";
   private static final int MIN_DISTANCE = 48;
   private static final int MAX_DISTANCE = 96;
   private static final int STRONGEST_SPAWN = 3;

   private RumourLeads() {
   }

   private static String key(String suffix) {
      return "lotm.npc.lead." + suffix;
   }

   public static boolean informed(BeyonderNPCEntity npc) {
      return NpcPersonality.variant(npc, 9, 100) < 25;
   }

   public static void tell(ServerPlayer player, BeyonderNPCEntity npc, DialogueView view) {
      ListTag told = npc.getPersistentData().getList("lotm_lead_told", 8);
      String id = player.getStringUUID();

      for (int i = 0; i < told.size(); i++) {
         if (told.getString(i).equals(id)) {
            view.say(key("already_told." + player.getRandom().nextInt(2)));
            return;
         }
      }

      long now = player.level().getGameTime();
      CompoundTag playerData = player.getPersistentData();
      if (playerData.contains("lotm_last_lead") && now - playerData.getLong("lotm_last_lead") < 6000L) {
         view.say(key("nothing_new." + player.getRandom().nextInt(2)));
      } else if (!leadFor(player, npc, view)) {
         view.say(key("nothing_new." + player.getRandom().nextInt(2)));
      } else {
         told.add(StringTag.valueOf(id));

         while (told.size() > 32) {
            told.remove(0);
         }

         npc.getPersistentData().put("lotm_lead_told", told);
         playerData.putLong("lotm_last_lead", now);
      }
   }

   private static boolean leadFor(ServerPlayer player, BeyonderNPCEntity npc, DialogueView view) {
      RandomSource random = player.getRandom();
      FactionMission hunt = huntMission(player);
      if (hunt != null && random.nextFloat() < 0.7F && quarry(player, hunt, view)) {
         return true;
      } else {
         List<Integer> order = new ArrayList<>(List.of(0, 1, 2));
         Collections.shuffle(order, new Random(random.nextLong()));

         for (int type : order) {
            boolean done = switch (type) {
               case 0 -> rogue(player, view);
               case 1 -> stash(player, view);
               default -> base(player, npc, view);
            };
            if (done) {
               return true;
            }
         }

         return hunt != null && quarry(player, hunt, view);
      }
   }

   @Nullable
   private static FactionMission huntMission(ServerPlayer player) {
      FactionData data = PlayerFactions.get(player);
      if (!data.isMember()) {
         return null;
      } else {
         FactionMission best = null;

         for (FactionMission mission : data.getActiveMissions()) {
            if (mission.type() == MissionType.HUNT && mission.progress() < mission.required() && (best == null || mission.promotion() && !best.promotion())) {
               best = mission;
            }
         }

         return best;
      }
   }

   private static boolean quarry(ServerPlayer player, FactionMission mission, DialogueView view) {
      RandomSource random = player.getRandom();
      String playerFaction = PlayerFactions.get(player).getFaction();
      String faction;
      if ("".equals(mission.target())) {
         faction = "rogue";
      } else if ("#enemy".equals(mission.target())) {
         List<String> enemies = FactionManager.enemiesOf(playerFaction)
            .stream()
            .filter(id -> pathwayFor(FactionManager.get(id), mission.pathway(), mission.maxSeq(), random) != null)
            .sorted()
            .toList();
         if (enemies.isEmpty()) {
            return false;
         }

         faction = enemies.get(random.nextInt(enemies.size()));
      } else {
         faction = mission.target();
      }

      String pathway;
      if ("rogue".equals(faction)) {
         pathway = mission.pathway().isEmpty() ? anyPathway(mission.maxSeq(), random) : mission.pathway();
      } else {
         pathway = pathwayFor(FactionManager.get(faction), mission.pathway(), mission.maxSeq(), random);
      }

      if (pathway == null) {
         return false;
      } else {
         int strongest = Math.max(Math.max(mission.minSeq(), 3), BeyonderData.getHighestImplementedSequence(pathway));
         if (strongest > mission.maxSeq()) {
            return false;
         } else {
            int sequence = Mth.nextInt(random, strongest, mission.maxSeq());
            BlockPos pos = spotAway(player);
            if (pos == null) {
               return false;
            } else if (spawnBeyonder(player.serverLevel(), pos, pathway, sequence, faction) == null) {
               return false;
            } else {
               Component who = "rogue".equals(faction)
                  ? Component.translatable(key("quarry.rogue"))
                  : Component.translatable(key("quarry.member"), new Object[]{Component.translatable("faction.lotmcraft." + faction)});
               view.say(key("quarry." + random.nextInt(2)), who, pos.getX(), pos.getZ());
               view.narrate(key("quarry.note"), mission.title());
               return true;
            }
         }
      }
   }

   private static boolean rogue(ServerPlayer player, DialogueView view) {
      RandomSource random = player.getRandom();
      int own = BeyonderData.isBeyonder(player) ? BeyonderData.getSequence(player) : 10;
      int sequence = Mth.clamp(own + random.nextInt(3) - (own >= 9 ? 0 : 1), 3, 9);
      String pathway = anyPathway(sequence, random);
      if (pathway == null) {
         return false;
      } else {
         sequence = Math.max(sequence, BeyonderData.getHighestImplementedSequence(pathway));
         BlockPos pos = spotAway(player);
         if (pos == null) {
            return false;
         } else if (spawnBeyonder(player.serverLevel(), pos, pathway, sequence, "rogue") == null) {
            return false;
         } else {
            view.say(key("rogue." + random.nextInt(3)), pos.getX(), pos.getZ());
            return true;
         }
      }
   }

   private static boolean stash(ServerPlayer player, DialogueView view) {
      ServerLevel level = player.serverLevel();
      RandomSource random = player.getRandom();
      BlockPos pos = spotAway(player);
      if (pos != null && level.getBlockState(pos).canBeReplaced()) {
         int own = BeyonderData.isBeyonder(player) ? BeyonderData.getSequence(player) : 10;
         int target = Mth.clamp(own - 1, 1, 9);
         String pathway = BeyonderData.isBeyonder(player) ? BeyonderData.getPathway(player) : "";
         List<PotionIngredient> wanted = ModIngredients.getAll()
            .stream()
            .filter(ix -> ix.getSequence() == target)
            .filter(ix -> pathway.isEmpty() || ix.getPathways() == null || Arrays.asList(ix.getPathways()).contains(pathway))
            .toList();
         if (wanted.isEmpty()) {
            wanted = ModIngredients.getAll().stream().filter(ix -> ix.getSequence() == target).toList();
         }

         if (wanted.isEmpty()) {
            return false;
         } else if (!level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 3)) {
            return false;
         } else if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) {
            return false;
         } else {
            int var13 = 0;
            int count = 1 + random.nextInt(2);

            for (int i = 0; i < count; i++) {
               chest.setItem(var13++, new ItemStack((ItemLike)wanted.get(random.nextInt(wanted.size()))));
            }

            chest.setItem(var13++, new ItemStack((ItemLike)ModItems.ONE_POUND.get(), 2 + random.nextInt(6)));
            chest.setItem(var13, new ItemStack((ItemLike)ModItems.ONE_SOLI.get(), 5 + random.nextInt(15)));
            chest.setChanged();
            view.say(key("stash." + random.nextInt(3)), pos.getX(), pos.getZ());
            return true;
         }
      } else {
         return false;
      }
   }

   private static boolean base(ServerPlayer player, BeyonderNPCEntity npc, DialogueView view) {
      BlockPos here = player.blockPosition();
      FactionStructureIndex.Base nearest = null;
      double best = Double.MAX_VALUE;

      for (FactionStructureIndex.Base base : FactionStructureIndex.knownBases(player.serverLevel())) {
         double dx = base.center().getX() - here.getX();
         double dz = base.center().getZ() - here.getZ();
         double d = dx * dx + dz * dz;
         if (!(d < 40000.0) && !(d >= best)) {
            best = d;
            nearest = base;
         }
      }

      if (nearest == null) {
         return false;
      } else {
         Component faction = nearest.faction().displayName();
         String variant = nearest.faction().id().equals(npc.getFactionId()) ? "own" : "other";
         view.say(key("base." + variant), faction, nearest.center().getX(), nearest.center().getZ());
         return true;
      }
   }

   @Nullable
   private static String pathwayFor(@Nullable Faction faction, String wanted, int weakest, RandomSource random) {
      if (faction == null) {
         return null;
      } else {
         List<String> options = faction.pathways()
            .stream()
            .filter(p -> wanted.isEmpty() || p.equals(wanted))
            .filter(p -> BeyonderData.implementedPathways.contains(p) && BeyonderData.getHighestImplementedSequence(p) <= weakest)
            .toList();
         return options.isEmpty() ? null : options.get(random.nextInt(options.size()));
      }
   }

   @Nullable
   private static String anyPathway(int weakest, RandomSource random) {
      List<String> options = BeyonderData.implementedPathways.stream().filter(p -> BeyonderData.getHighestImplementedSequence(p) <= weakest).toList();
      return options.isEmpty() ? null : options.get(random.nextInt(options.size()));
   }

   @Nullable
   private static BlockPos spotAway(ServerPlayer player) {
      ServerLevel level = player.serverLevel();
      RandomSource random = player.getRandom();

      for (int attempt = 0; attempt < 12; attempt++) {
         double angle = random.nextDouble() * Math.PI * 2.0;
         int distance = Mth.nextInt(random, 48, 96) - attempt * 3;
         int x = player.getBlockX() + (int)(Math.cos(angle) * distance);
         int z = player.getBlockZ() + (int)(Math.sin(angle) * distance);
         BlockPos column = new BlockPos(x, player.getBlockY(), z);
         if (StructureLookup.isLoaded(level, column)) {
            int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (y > level.getMinBuildHeight() + 1 && level.getFluidState(pos.below()).isEmpty() && level.getBlockState(pos).getFluidState().isEmpty()) {
               return pos;
            }
         }
      }

      return null;
   }

   @Nullable
   private static BeyonderNPCEntity spawnBeyonder(ServerLevel level, BlockPos pos, String pathway, int sequence, String faction) {
      BeyonderNPCEntity npc = new BeyonderNPCEntity(
         (EntityType<? extends PathfinderMob>)ModEntities.BEYONDER_NPC.get(), level, true, "?random", pathway, sequence, false, false
      );
      npc.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
      npc.setFactionId(faction);
      npc.setPersistenceRequired();
      npc.restrictTo(pos, 16);
      return level.addFreshEntity(npc) ? npc : null;
   }
}
