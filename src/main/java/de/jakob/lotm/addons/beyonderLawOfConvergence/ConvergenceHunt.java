package de.jakob.lotm.addons.beyonderLawOfConvergence;

import de.jakob.lotm.attachments.BeyonderComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.common.DivinationAbility;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAbility;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.hanged_man.passives.LordOfShadowsAbility;
import de.jakob.lotm.beyonders.abilities.hermit.high.HermitHigh;
import de.jakob.lotm.beyonders.abilities.twilight_giant.CombatAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.DreadfulHeavenAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.FateAbility;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.entity.custom.ability_entities.darkness_pathway.ConcealedDomainEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import de.jakob.lotm.util.helper.DivinationUtil;
import de.jakob.lotm.util.playerMap.PlayerMap;
import de.jakob.lotm.util.playerMap.StoredData;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import de.jakob.lotm.util.LotmText;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class ConvergenceHunt {
   private static final int COLOR = 11566079;
   private static final String[] DIRECTIONS = new String[]{"north", "north_east", "east", "south_east", "south", "south_west", "west", "north_west"};
   private static final Random RANDOM = new Random();

   private ConvergenceHunt() {
   }

   private static int[] sequences(int next) {
      if (next == 0) {
         return new int[]{0};
      } else {
         return next == 1 ? new int[]{0, 1} : new int[]{next, next - 1};
      }
   }

   public static boolean start(ServerPlayer player, int seq) {
      if (seq > 0 && BeyonderData.playerMap != null) {
         String path = BeyonderData.getPathway(player);
         int next = seq - 1;
         ConvergenceHunt.Candidate target = null;
         String targetPath = path;
         if (RANDOM.nextDouble() <= 0.25) {
            String neighbor = neighbor(path);
            if (neighbor != null && limitReached(player, neighbor, next)) {
               target = find(player, neighbor, next);
               targetPath = neighbor;
            }
         }

         if (target == null && limitReached(player, path, next)) {
            target = find(player, path, next);
            targetPath = path;
         }

         if (target == null) {
            return false;
         } else {
            CharacteristicTracker tracker = CharacteristicTracker.get(player.server);
            ConvergenceHunt.Hunt hunt = new ConvergenceHunt.Hunt(target.key());
            hunt.pathway = targetPath;
            tracker.hunts.put(player.getUUID(), hunt);
            tracker.setDirty();
            player.sendSystemMessage(Component.translatable("lotmcraft.convergence.start").withColor(11566079));
            hint(player, hunt, target.location());
            return true;
         }
      } else {
         return false;
      }
   }

   private static boolean limitReached(ServerPlayer player, String path, int next) {
      return BeyonderData.playerMap != null && !BeyonderData.playerMap.check(path, next, player.getUUID());
   }

   @Nullable
   private static String neighbor(String path) {
      PathwayInfos info = BeyonderData.pathwayInfos.get(path);
      if (info != null && info.neighboringPathways() != null) {
         List<String> valid = new ArrayList<>();

         for (String neighbor : info.neighboringPathways()) {
            if (BeyonderData.implementedPathways.contains(neighbor)) {
               valid.add(neighbor);
            }
         }

         return valid.isEmpty() ? null : valid.get(RANDOM.nextInt(valid.size()));
      } else {
         return null;
      }
   }

   public static boolean tick(ServerPlayer player) {
      CharacteristicTracker tracker = CharacteristicTracker.get(player.server);
      ConvergenceHunt.Hunt hunt = tracker.hunts.get(player.getUUID());
      if (hunt == null) {
         return false;
      } else {
         hunt.ticks++;
         if (hunt.ticks % 20 != 0) {
            return true;
         } else {
            tracker.setDirty();
            int seq = BeyonderData.getSequence(player, false, true);
            String path = hunt.pathway.isEmpty() ? BeyonderData.getPathway(player) : hunt.pathway;
            ConvergenceHunt.Location location = locate(player.server, hunt.target);
            ServerPlayer hunted = holder(player.server, hunt.target);
            if (location != null && !hidden(location) && (hunted == null || divinable(player, hunted)) && seq > 0 && limitReached(player, path, seq - 1)) {
               boolean sameDimension = location.dimension().equals(player.level().dimension());
               if (sameDimension && location.pos().distSqr(player.blockPosition()) <= 36.0) {
                  end(player, tracker, "lotmcraft.convergence.found");
                  return false;
               } else {
                  boolean moved = !hunt.lastDim.equals(location.dimension().location().toString())
                     || chunkDistance(BlockPos.of(hunt.lastPos), location.pos()) > 5;
                  if (sameDimension && !hunt.ranged && hunt.ticks >= 72000) {
                     setRange(hunt, location.pos());
                     hint(player, hunt, location);
                     return true;
                  } else {
                     if (sameDimension && hunt.ranged && !hunt.exact) {
                        int cx = player.blockPosition().getX() >> 4;
                        int cz = player.blockPosition().getZ() >> 4;
                        boolean inside = cx >= hunt.minX && cx <= hunt.maxX && cz >= hunt.minZ && cz <= hunt.maxZ;
                        hunt.inRange = inside ? hunt.inRange + 20 : 0;
                        if (hunt.inRange > 24000) {
                           hunt.exact = true;
                           hint(player, hunt, location);
                           return true;
                        }
                     }

                     if (sameDimension && hunt.ranged && !hunt.exact && !hunt.rangeSeen && nearRange(player, hunt)) {
                        hint(player, hunt, location);
                        return true;
                     } else if (sameDimension && !hunt.seenDim.equals(location.dimension().location().toString())) {
                        hint(player, hunt, location);
                        return true;
                     } else if (moved) {
                        if (hunt.ranged && !hunt.exact) {
                           setRange(hunt, location.pos());
                           hunt.inRange = 0;
                        }

                        player.sendSystemMessage(Component.translatable("lotmcraft.convergence.moved").withColor(11566079));
                        hint(player, hunt, location);
                        return true;
                     } else {
                        if (hunt.ticks % 12000 == 0) {
                           hint(player, hunt, location);
                        }

                        return true;
                     }
                  }
               }
            } else {
               end(player, tracker, "lotmcraft.convergence.end");
               return false;
            }
         }
      }
   }

   public static boolean stop(ServerPlayer player) {
      CharacteristicTracker tracker = CharacteristicTracker.get(player.server);
      if (!tracker.hunts.containsKey(player.getUUID())) {
         return false;
      } else {
         end(player, tracker, "lotmcraft.convergence.end");
         return true;
      }
   }

   public static boolean setTime(ServerPlayer player, int ticks, boolean inRange) {
      CharacteristicTracker tracker = CharacteristicTracker.get(player.server);
      ConvergenceHunt.Hunt hunt = tracker.hunts.get(player.getUUID());
      if (hunt == null) {
         return false;
      } else {
         if (inRange) {
            hunt.inRange = ticks;
         } else {
            hunt.ticks = ticks;
         }

         tracker.setDirty();
         return true;
      }
   }

   public static List<String> describe(ServerPlayer player) {
      List<String> lines = new ArrayList<>();
      ConvergenceHunt.Hunt hunt = CharacteristicTracker.get(player.server).hunts.get(player.getUUID());
      if (hunt == null) {
         lines.add(LotmText.k("lotmcraft.msg.convergence_hunt.no_active_hunt", "No active hunt."));
         return lines;
      } else {
         lines.add(LotmText.k("lotmcraft.msg.convergence_hunt.target", "Target: %s", hunt.target));
         if (hunt.target.startsWith("item:")) {
            CharacteristicTracker.Entry entry = CharacteristicTracker.get(player.server).entry(UUID.fromString(hunt.target.substring(5)));
            if (entry != null) {
               lines.add(LotmText.k("lotmcraft.msg.convergence_hunt.source", "Source: %s %s seq %s (%s)", entry.kind, entry.pathway, entry.sequence, entry.state));
            }
         }

         ConvergenceHunt.Location location = locate(player.server, hunt.target);
         lines.add(LotmText.k("lotmcraft.msg.convergence_hunt.location", "Location: %s", location == null ? LotmText.k("lotmcraft.msg.convergence_hunt.unknown", "unknown") : location.dimension().location() + " " + location.pos().toShortString()));
         lines.add(LotmText.k("lotmcraft.msg.convergence_hunt.hunting_for", "Hunting for: %s, range after %s", time(hunt.ticks), time(72000L)));
         lines.add(LotmText.k("lotmcraft.msg.convergence_hunt.range", "Range: %s", hunt.ranged ? LotmText.k("lotmcraft.msg.convergence_hunt.range_chunks", "chunks x %s..%s, z %s..%s", hunt.minX, hunt.maxX, hunt.minZ, hunt.maxZ) : LotmText.k("lotmcraft.msg.convergence_hunt.not_yet", "not yet")));
         lines.add(LotmText.k("lotmcraft.msg.convergence_hunt.inside_range_for", "Inside range for: %s, exact after %s", time(hunt.inRange), time(24000L)));
         lines.add(LotmText.k("lotmcraft.msg.convergence_hunt.exact", "Exact: %s", hunt.exact));
         ServerPlayer hunted = holder(player.server, hunt.target);
         if (hunted != null) {
            lines.add(LotmText.k("lotmcraft.msg.convergence_hunt.holder_divinable", "Holder %s divinable: %s", hunted.getGameProfile().getName(), divinable(player, hunted)));
         }

         if (location != null) {
            lines.add(LotmText.k("lotmcraft.msg.convergence_hunt.hidden_by_domain_dimension", "Hidden by domain/dimension: %s", hidden(location)));
         }

         return lines;
      }
   }

   public static String time(long ticks) {
      long seconds = ticks / 20L;
      return seconds / 60L + " min " + seconds % 60L + " s";
   }

   private static void end(ServerPlayer player, CharacteristicTracker tracker, String message) {
      tracker.hunts.remove(player.getUUID());
      tracker.setDirty();
      ((BeyonderComponent)player.getData(ModAttachments.BEYONDER_COMPONENT)).setConvergenceTimer(0);
      player.sendSystemMessage(Component.translatable(message).withColor(11566079));
   }

   private static int chunkDistance(BlockPos a, BlockPos b) {
      return Math.max(Math.abs((a.getX() >> 4) - (b.getX() >> 4)), Math.abs((a.getZ() >> 4) - (b.getZ() >> 4)));
   }

   private static boolean nearRange(ServerPlayer player, ConvergenceHunt.Hunt hunt) {
      double dx = Math.max(0.0, Math.max(hunt.minX * 16 - player.getX(), player.getX() - (hunt.maxX * 16 + 16)));
      double dz = Math.max(0.0, Math.max(hunt.minZ * 16 - player.getZ(), player.getZ() - (hunt.maxZ * 16 + 16)));

      int reach = switch (BeyonderData.getSequence(player, false, true)) {
         case 1 -> 3000;
         case 2 -> 2000;
         case 3 -> 1000;
         default -> 500;
      };
      return dx * dx + dz * dz <= (double)reach * reach;
   }

   private static void setRange(ConvergenceHunt.Hunt hunt, BlockPos pos) {
      int cx = (pos.getX() >> 4) + RANDOM.nextInt(5) - 2;
      int cz = (pos.getZ() >> 4) + RANDOM.nextInt(5) - 2;
      hunt.ranged = true;
      hunt.rangeSeen = false;
      hunt.minX = cx - 3;
      hunt.maxX = cx + 3;
      hunt.minZ = cz - 3;
      hunt.maxZ = cz + 3;
   }

   private static void hint(ServerPlayer player, ConvergenceHunt.Hunt hunt, ConvergenceHunt.Location location) {
      hunt.lastDim = location.dimension().location().toString();
      hunt.lastPos = location.pos().asLong();
      hunt.seenDim = player.level().dimension().location().toString();
      if (!location.dimension().equals(player.level().dimension())) {
         player.sendSystemMessage(
            Component.translatable("lotmcraft.convergence.dimension", new Object[]{location.dimension().location().toString()}).withColor(11566079)
         );
      } else {
         BlockPos pos = location.pos();
         if (hunt.exact) {
            player.sendSystemMessage(
               Component.translatable("lotmcraft.convergence.exact", new Object[]{pos.getX(), pos.getY(), pos.getZ()}).withColor(11566079)
            );
         } else {
            if (hunt.ranged && nearRange(player, hunt)) {
               hunt.rangeSeen = true;
               player.sendSystemMessage(
                  Component.translatable("lotmcraft.convergence.range", new Object[]{hunt.minX * 16, hunt.maxX * 16 + 15, hunt.minZ * 16, hunt.maxZ * 16 + 15})
                     .withColor(11566079)
               );
            }

            double dx = pos.getX() + 0.5 - player.getX();
            double dz = pos.getZ() + 0.5 - player.getZ();
            double angle = Math.toDegrees(Math.atan2(dx, -dz));
            int index = Math.floorMod((int)Math.round(angle / 45.0), 8);
            player.sendSystemMessage(
               Component.translatable("lotmcraft.convergence.direction", new Object[]{Component.translatable("lotm.hermit.direction." + DIRECTIONS[index])})
                  .withColor(11566079)
            );
         }
      }
   }

   @Nullable
   private static ConvergenceHunt.Location locate(MinecraftServer server, String key) {
      if (key.startsWith("item:")) {
         CharacteristicTracker.Entry entry = CharacteristicTracker.get(server).entry(UUID.fromString(key.substring(5)));
         if (entry == null) {
            return null;
         } else {
            if (entry.state == CharacteristicTracker.State.PLAYER && entry.holder != null) {
               ServerPlayer holder = server.getPlayerList().getPlayer(entry.holder);
               if (holder != null) {
                  return new ConvergenceHunt.Location(holder.level().dimension(), holder.blockPosition());
               }
            }

            if (entry.state == CharacteristicTracker.State.NPC && entry.holder != null) {
               ServerLevel level = server.getLevel(entry.dimension);
               Entity npc = level == null ? null : level.getEntity(entry.holder);
               if (npc != null && npc.isAlive()) {
                  return new ConvergenceHunt.Location(entry.dimension, npc.blockPosition());
               }
            }

            return new ConvergenceHunt.Location(entry.dimension, entry.pos);
         }
      } else if (key.startsWith("player:")) {
         ServerPlayer target = server.getPlayerList().getPlayer(UUID.fromString(key.substring(7)));
         return target == null ? null : new ConvergenceHunt.Location(target.level().dimension(), target.blockPosition());
      } else {
         return null;
      }
   }

   @Nullable
   private static ConvergenceHunt.Candidate find(ServerPlayer player, String path, int next) {
      int[] seqs = sequences(next);
      CharacteristicTracker tracker = CharacteristicTracker.get(player.server);
      ConvergenceHunt.Candidate best = null;

      for (Entry<UUID, CharacteristicTracker.Entry> e : tracker.entries().entrySet()) {
         CharacteristicTracker.Entry entry = e.getValue();
         if (entry.pathway.equals(path)
            && contains(seqs, entry.sequence)
            && (entry.state != CharacteristicTracker.State.PLAYER || !player.getUUID().equals(entry.holder))) {
            String key = "item:" + e.getKey();
            ServerPlayer holder = holder(player.server, key);
            if (holder == null || divinable(player, holder)) {
               ConvergenceHunt.Location location = locate(player.server, key);
               if (location != null && !hidden(location)) {
                  best = better(player, best, new ConvergenceHunt.Candidate(key, location, entry.kind.ordinal()));
               }
            }
         }
      }

      for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
         if (other != player && divinable(player, other)) {
            Optional<StoredData> data = BeyonderData.playerMap.get(other.getUUID());
            int amount = 0;

            for (int s : seqs) {
               if (data.isPresent()) {
                  amount += PlayerMap.contribution(data.get(), path, s);
               }

               amount += tracker.absorbed(other.getUUID(), path, s);
            }

            if (amount > 0) {
               best = better(
                  player,
                  best,
                  new ConvergenceHunt.Candidate(
                     "player:" + other.getUUID(),
                     new ConvergenceHunt.Location(other.level().dimension(), other.blockPosition()),
                     CharacteristicTracker.Kind.values().length
                  )
               );
            }
         }
      }

      return best;
   }

   private static boolean hidden(ConvergenceHunt.Location location) {
      return location.dimension().equals(ModDimensions.CONCEALMENT_WORLD_DIMENSION_KEY)
         || ConcealedDomainEntity.concealsPoint(location.dimension(), location.pos());
   }

   @Nullable
   private static ServerPlayer holder(MinecraftServer server, String key) {
      if (key.startsWith("player:")) {
         return server.getPlayerList().getPlayer(UUID.fromString(key.substring(7)));
      } else if (!key.startsWith("item:")) {
         return null;
      } else {
         CharacteristicTracker.Entry entry = CharacteristicTracker.get(server).entry(UUID.fromString(key.substring(5)));
         return entry != null && entry.state == CharacteristicTracker.State.PLAYER && entry.holder != null
            ? server.getPlayerList().getPlayer(entry.holder)
            : null;
      }
   }

   private static boolean divinable(ServerPlayer player, ServerPlayer target) {
      if (HermitHigh.spiritWorldLibrary(player, target)) {
         return true;
      } else if (ConcealmentAbility.peaceful(target) || ConcealmentAuthorityAbility.undivinable(target) || LordOfShadowsAbility.concealed(target)) {
         return false;
      } else if (!HermitHigh.undivinable(player, target)
         && !DreadfulHeavenAbility.blocksDivination(player, target)
         && !CombatAuthorityAbility.blocksDivination(player, target)) {
         if (FateAbility.commandsFate(player) || !FateAbility.fateHidden(target) && !DivinationAbility.DIVINATION_IMMUNE.contains(target.getUUID())) {
            return DivinationAbility.DIVINATION_IMMUNE.contains(target.getUUID())
               ? false
               : 3 + DivinationUtil.getDivinationPower(player) + HermitHigh.divinationBonus(player) - DivinationUtil.getConcealmentPower(target) > 0;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean contains(int[] values, int value) {
      for (int v : values) {
         if (v == value) {
            return true;
         }
      }

      return false;
   }

   private static ConvergenceHunt.Candidate better(ServerPlayer player, @Nullable ConvergenceHunt.Candidate current, ConvergenceHunt.Candidate candidate) {
      if (current == null || candidate.priority() < current.priority()) {
         return candidate;
      } else if (candidate.priority() > current.priority()) {
         return current;
      } else {
         return distance(player, candidate.location()) < distance(player, current.location()) ? candidate : current;
      }
   }

   private static double distance(ServerPlayer player, ConvergenceHunt.Location location) {
      return !location.dimension().equals(player.level().dimension()) ? Double.MAX_VALUE : location.pos().distSqr(player.blockPosition());
   }

   private record Candidate(String key, ConvergenceHunt.Location location, int priority) {
   }

   public static final class Hunt {
      String target;
      String pathway = "";
      int ticks;
      int inRange;
      boolean exact;
      boolean ranged;
      boolean rangeSeen;
      int minX;
      int maxX;
      int minZ;
      int maxZ;
      String lastDim = "";
      long lastPos;
      String seenDim = "";

      Hunt(String target) {
         this.target = target;
      }

      CompoundTag save() {
         CompoundTag tag = new CompoundTag();
         tag.putString("target", this.target);
         tag.putString("pathway", this.pathway);
         tag.putInt("ticks", this.ticks);
         tag.putInt("in_range", this.inRange);
         tag.putBoolean("exact", this.exact);
         tag.putBoolean("ranged", this.ranged);
         tag.putBoolean("range_seen", this.rangeSeen);
         tag.putIntArray("range", new int[]{this.minX, this.maxX, this.minZ, this.maxZ});
         tag.putString("last_dim", this.lastDim);
         tag.putLong("last_pos", this.lastPos);
         return tag;
      }

      static ConvergenceHunt.Hunt load(CompoundTag tag) {
         ConvergenceHunt.Hunt hunt = new ConvergenceHunt.Hunt(tag.getString("target"));
         hunt.pathway = tag.getString("pathway");
         hunt.ticks = tag.getInt("ticks");
         hunt.inRange = tag.getInt("in_range");
         hunt.exact = tag.getBoolean("exact");
         hunt.ranged = tag.getBoolean("ranged");
         hunt.rangeSeen = tag.getBoolean("range_seen");
         int[] range = tag.getIntArray("range");
         if (range.length == 4) {
            hunt.minX = range[0];
            hunt.maxX = range[1];
            hunt.minZ = range[2];
            hunt.maxZ = range[3];
         }

         hunt.lastDim = tag.getString("last_dim");
         hunt.lastPos = tag.getLong("last_pos");
         return hunt;
      }
   }

   private record Location(ResourceKey<Level> dimension, BlockPos pos) {
   }
}
