package de.jakob.lotm.beyonders.abilities.moon.servants;

import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.menu.MoonChoices;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

public final class MoonContracts extends SavedData {
   private static final String NAME = "lotm_moon_contracts";
   private static final String SIGN = "moon_contract_sign";
   private static final String SUMMON = "moon_contract_summon";
   private static final long REQUEST_TICKS = 600L;
   private final Map<UUID, Map<UUID, CompoundTag>> contracts = new HashMap<>();
   private static final Map<UUID, MoonContracts.Pending> PENDING = new HashMap<>();

   public static MoonContracts get(MinecraftServer server) {
      return (MoonContracts)server.overworld().getDataStorage().computeIfAbsent(new Factory<MoonContracts>(MoonContracts::new, MoonContracts::load), "lotm_moon_contracts");
   }

   public CompoundTag save(CompoundTag tag, Provider registries) {
      CompoundTag all = new CompoundTag();
      this.contracts.forEach((summoner, map) -> {
         CompoundTag inner = new CompoundTag();
         map.forEach((id, e) -> inner.put(id.toString(), e));
         all.put(summoner.toString(), inner);
      });
      tag.put("contracts", all);
      return tag;
   }

   public static MoonContracts load(CompoundTag tag, Provider registries) {
      MoonContracts data = new MoonContracts();
      CompoundTag all = tag.getCompound("contracts");

      for (String s : all.getAllKeys()) {
         try {
            Map<UUID, CompoundTag> map = new HashMap<>();
            CompoundTag inner = all.getCompound(s);

            for (String c : inner.getAllKeys()) {
               map.put(UUID.fromString(c), inner.getCompound(c));
            }

            data.contracts.put(UUID.fromString(s), map);
         } catch (IllegalArgumentException var10) {
         }
      }

      return data;
   }

   public static List<CompoundTag> contractors(MinecraftServer server, UUID summoner) {
      MoonContracts data = get(server);
      List<CompoundTag> out = new ArrayList<>();
      Map<UUID, CompoundTag> map = data.contracts.get(summoner);
      if (map == null) {
         return out;
      } else {
         map.forEach((id, e) -> {
            LivingEntity live = find(server, id);
            if (live != null) {
               e.putInt("seq", BeyonderData.isBeyonder(live) ? BeyonderData.getSequence(live) : 10);
               e.putString("pathway", BeyonderData.getPathway(live));
               e.putString("name", live.getDisplayName().getString());
            }

            CompoundTag copy = e.copy();
            copy.putUUID("id", id);
            out.add(copy);
         });
         data.setDirty();
         return out;
      }
   }

   public static boolean hasContract(MinecraftServer server, UUID summoner, UUID contractor) {
      Map<UUID, CompoundTag> map = get(server).contracts.get(summoner);
      return map != null && map.containsKey(contractor);
   }

   private static int seqOf(MinecraftServer server, UUID id, int stored) {
      LivingEntity live = find(server, id);
      if (live == null) {
         return stored;
      } else {
         return BeyonderData.isBeyonder(live) ? BeyonderData.getSequence(live) : 10;
      }
   }

   public static boolean forcedAlly(UUID first, UUID second) {
      MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
      if (server == null) {
         return false;
      } else {
         MoonContracts data = get(server);

         for (UUID[] pair : new UUID[][]{{first, second}, {second, first}}) {
            Map<UUID, CompoundTag> map = data.contracts.get(pair[0]);
            CompoundTag e = map == null ? null : map.get(pair[1]);
            if (e != null && e.getBoolean("queen")) {
               int queenSeq = seqOf(server, pair[0], e.getInt("queen_seq"));
               int contractorSeq = seqOf(server, pair[1], e.getInt("seq"));
               if (queenSeq <= 1 && contractorSeq > queenSeq) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   public static void onAllyRemoved(UUID first, UUID second) {
      MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
      if (server != null) {
         MoonContracts data = get(server);
         boolean changed = false;

         for (UUID[] pair : new UUID[][]{{first, second}, {second, first}}) {
            Map<UUID, CompoundTag> map = data.contracts.get(pair[0]);
            if (map != null && map.remove(pair[1]) != null) {
               changed = true;
            }
         }

         if (changed) {
            data.setDirty();
         }
      }
   }

   public static void onDeath(LivingEntity contractor) {
      MinecraftServer server = contractor.getServer();
      if (server != null) {
         MoonContracts data = get(server);
         boolean changed = false;

         for (Entry<UUID, Map<UUID, CompoundTag>> en : data.contracts.entrySet()) {
            if (en.getValue().remove(contractor.getUUID()) != null) {
               changed = true;
               ServerPlayer summoner = server.getPlayerList().getPlayer(en.getKey());
               if (summoner != null && summoner != contractor) {
                  MoonUtil.msg(summoner, -6090721, "lotm.moon.contract.died", contractor.getDisplayName());
               }
            }
         }

         if (changed) {
            data.setDirty();
         }
      }
   }

   public static void offer(ServerPlayer summoner, LivingEntity target) {
      MinecraftServer server = summoner.server;
      if (hasContract(server, summoner.getUUID(), target.getUUID())) {
         MoonUtil.msg(summoner, -6090721, "lotm.moon.contract.already");
      } else if (target == summoner || MoonServants.isServantOf(target, summoner.getUUID())) {
         sign(summoner, target);
      } else if (target instanceof ServerPlayer player) {
         ask(
            player,
            summoner,
            "moon_contract_sign",
            Component.translatable("gui.lotmcraft.moon.contract_offer", new Object[]{summoner.getDisplayName()}),
            p -> sign(summoner, p)
         );
         MoonUtil.msg(summoner, -2562817, "lotm.moon.contract.sent", target.getDisplayName());
      } else {
         MoonUtil.msg(summoner, -6090721, "lotm.moon.contract.refused", target.getDisplayName());
      }
   }

   private static void sign(ServerPlayer summoner, LivingEntity contractor) {
      MoonContracts data = get(summoner.server);
      CompoundTag e = new CompoundTag();
      e.putString("name", contractor.getDisplayName().getString());
      e.putBoolean("player", contractor instanceof Player);
      e.putInt("seq", BeyonderData.isBeyonder(contractor) ? BeyonderData.getSequence(contractor) : 10);
      e.putString("pathway", BeyonderData.getPathway(contractor));
      int summonerSeq = BeyonderData.getSequence(summoner);
      e.putBoolean("queen", MoonUtil.isMoon(summoner, 1));
      e.putInt("queen_seq", summonerSeq);
      data.contracts.computeIfAbsent(summoner.getUUID(), k -> new HashMap<>()).put(contractor.getUUID(), e);
      data.setDirty();
      if (contractor == summoner) {
         MoonUtil.msg(summoner, -2562817, "lotm.moon.contract.self");
      } else {
         if (contractor instanceof Player) {
            AllyUtil.makeAllies(summoner, contractor, true);
         }

         MoonUtil.msg(summoner, -2562817, "lotm.moon.contract.signed", contractor.getDisplayName());
         if (contractor instanceof Player p) {
            MoonUtil.chat(p, -2562817, "lotm.moon.contract.you_signed", summoner.getDisplayName());
         }
      }
   }

   public static void summon(ServerPlayer summoner, UUID contractorId, Vec3 door) {
      MinecraftServer server = summoner.server;
      if (hasContract(server, summoner.getUUID(), contractorId)) {
         LivingEntity contractor = find(server, contractorId);
         if (contractor == null) {
            MoonUtil.msg(summoner, -6090721, "lotm.moon.contract.absent");
         } else {
            ServerLevel level = summoner.serverLevel();
            Vec3 facing = summoner.position().subtract(door);
            MoonFx.send(level, MoonFx.Kind.DOOR, door, new Vec3(facing.x, 0.0, facing.z), 3.2F, 14214399, 160, null);
            level.playSound(null, BlockPos.containing(door), SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.PLAYERS, 1.0F, 0.6F);
            boolean forced = !(contractor instanceof Player)
               || MoonUtil.isMoon(summoner, 1) && BeyonderData.getSequence(contractor) > BeyonderData.getSequence(summoner);
            if (forced) {
               arrive(contractor, level, door);
            } else {
               ask(
                  (ServerPlayer)contractor,
                  summoner,
                  "moon_contract_summon",
                  Component.translatable("gui.lotmcraft.moon.contract_summon", new Object[]{summoner.getDisplayName()}),
                  p -> arrive(p, level, door)
               );
               MoonUtil.msg(summoner, -2562817, "lotm.moon.contract.calling", contractor.getDisplayName());
            }
         }
      }
   }

   private static void arrive(LivingEntity contractor, ServerLevel level, Vec3 door) {
      if (contractor.isAlive()) {
         if (contractor.level() instanceof ServerLevel from) {
            MoonFx.send(from, MoonFx.Kind.DOOR, contractor.position(), contractor.getLookAngle(), 3.2F, 14214399, 40, null);
         }

         if (contractor instanceof ServerPlayer p) {
            p.teleportTo(level, door.x, door.y, door.z, p.getYRot(), p.getXRot());
         } else if (contractor.level() == level) {
            contractor.teleportTo(door.x, door.y, door.z);
         } else {
            contractor.changeDimension(
               new DimensionTransition(level, door, Vec3.ZERO, contractor.getYRot(), contractor.getXRot(), DimensionTransition.DO_NOTHING)
            );
         }

         level.playSound(null, BlockPos.containing(door), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.6F);
      }
   }

   private static void ask(ServerPlayer target, ServerPlayer summoner, String kind, Component title, Consumer<ServerPlayer> onAccept) {
      PENDING.put(target.getUUID(), new MoonContracts.Pending(summoner.getUUID(), kind, target.serverLevel().getGameTime() + 600L, onAccept));
      MoonChoices.open(
         target,
         kind,
         title,
         List.of(
            new MoonChoices.Entry("accept", Component.translatable("gui.lotmcraft.moon.accept")),
            new MoonChoices.Entry("decline", Component.translatable("gui.lotmcraft.moon.decline"))
         )
      );
   }

   private static void answer(ServerPlayer player, String key) {
      MoonContracts.Pending pending = PENDING.remove(player.getUUID());
      if (pending != null && player.serverLevel().getGameTime() <= pending.expires) {
         ServerPlayer summoner = player.server.getPlayerList().getPlayer(pending.summoner);
         if (!"accept".equals(key)) {
            if (summoner != null) {
               MoonUtil.msg(summoner, -6090721, "lotm.moon.contract.refused", player.getDisplayName());
            }
         } else if (summoner != null) {
            pending.onAccept.accept(player);
         }
      }
   }

   @Nullable
   static LivingEntity find(MinecraftServer server, UUID id) {
      Player player = server.getPlayerList().getPlayer(id);
      if (player != null) {
         return player;
      } else {
         for (ServerLevel l : server.getAllLevels()) {
            if (l.getEntity(id) instanceof LivingEntity living && living.isAlive()) {
               return living;
            }
         }

         return null;
      }
   }

   @Nullable
   public static LivingEntity contractor(MinecraftServer server, UUID id) {
      return find(server, id);
   }

   static {
      MoonChoices.register("moon_contract_sign", MoonContracts::answer);
      MoonChoices.register("moon_contract_summon", MoonContracts::answer);
   }

   private record Pending(UUID summoner, String kind, long expires, Consumer<ServerPlayer> onAccept) {
   }
}
