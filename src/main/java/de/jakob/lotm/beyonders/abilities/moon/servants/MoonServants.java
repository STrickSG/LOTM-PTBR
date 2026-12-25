package de.jakob.lotm.beyonders.abilities.moon.servants;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.moon.MoonMobs;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.blood.MoonBlood;
import de.jakob.lotm.beyonders.abilities.moon.menu.MoonChoices;
import de.jakob.lotm.beyonders.acting.method.MoonActing;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateComponent;
import de.jakob.lotm.util.helper.subordinates.SubordinateIndex;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class MoonServants extends SavedData {
   public static final String SUMMON_TAG = "lotm_moon_summoned_spirit";
   private static final String SERVITUDE_OWNER = "lotm_moon_servitude_owner";
   private static final String NAME = "lotm_moon_servants";
   private static final int SUMMON_DELAY = 1200;
   private static final int HUNT_PLAYER_DELAY = 12000;
   private static final int HUNT_DELAY = 36000;
   private static final int CONTRIBUTION_COOLDOWN = 12000;
   private final Map<UUID, CompoundTag> servants = new HashMap<>();
   private static final Map<UUID, UUID> SELECTED = new HashMap<>();
   private static final Map<UUID, String> HUNT_PATHWAY = new HashMap<>();

   public static MoonServants get(MinecraftServer server) {
      return (MoonServants)server.overworld().getDataStorage().computeIfAbsent(new Factory<MoonServants>(MoonServants::new, MoonServants::load), "lotm_moon_servants");
   }

   public CompoundTag save(CompoundTag tag, Provider registries) {
      CompoundTag all = new CompoundTag();
      this.servants.forEach((id, data) -> all.put(id.toString(), data));
      tag.put("servants", all);
      return tag;
   }

   public static MoonServants load(CompoundTag tag, Provider registries) {
      MoonServants data = new MoonServants();
      CompoundTag all = tag.getCompound("servants");

      for (String key : all.getAllKeys()) {
         try {
            data.servants.put(UUID.fromString(key), all.getCompound(key));
         } catch (IllegalArgumentException var7) {
         }
      }

      return data;
   }

   @Nullable
   private CompoundTag entry(UUID id) {
      return this.servants.get(id);
   }

   private static CompoundTag entry(MinecraftServer server, UUID id) {
      return get(server).entry(id);
   }

   public static boolean isServantOf(LivingEntity entity, UUID owner) {
      MinecraftServer server = entity.getServer();
      if (server == null) {
         return false;
      } else {
         CompoundTag e = entry(server, entity.getUUID());
         return e != null && !e.getBoolean("dead") && owner.equals(e.getUUID("owner"));
      }
   }

   public static boolean isServant(LivingEntity entity) {
      MinecraftServer server = entity.getServer();
      if (server == null) {
         return false;
      } else {
         CompoundTag e = entry(server, entity.getUUID());
         return e != null && !e.getBoolean("dead");
      }
   }

   public static boolean boundAlly(UUID first, UUID second) {
      MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
      if (server == null) {
         return false;
      } else {
         MoonServants data = get(server);

         for (UUID[] pair : new UUID[][]{{first, second}, {second, first}}) {
            CompoundTag e = data.entry(pair[0]);
            if (e != null && e.getBoolean("player") && !e.getBoolean("dead") && pair[1].equals(e.getUUID("owner"))) {
               return true;
            }
         }

         return MoonContracts.forcedAlly(first, second);
      }
   }

   public static int seqOf(LivingEntity e) {
      return BeyonderData.isBeyonder(e) ? BeyonderData.getSequence(e) : 9;
   }

   public static boolean immune(LivingEntity target) {
      return target.getPersistentData().getBoolean("lotm_moon_summoned_spirit") || target instanceof EnderDragon || target instanceof WitherBoss;
   }

   public static void addServitude(ServerLevel level, LivingEntity target, LivingEntity owner, @Nullable LivingEntity caster) {
      if (target == owner || immune(target) || isServantOf(target, owner.getUUID())) {
         return;
      }
      int casterSeq = BeyonderData.getSequence(caster != null ? caster : owner);
      int targetSeq = seqOf(target);
      if (targetSeq < casterSeq) {
         if (caster != null) {
            MoonUtil.msg(caster, -6090721, "lotm.moon.servant.too_strong");
         }
         return;
      }
      if (SubordinateUtils.isSubordinate(target) && !SubordinateUtils.isSubordinateOf(target, owner.getUUID())) {
         if (caster != null) {
            MoonUtil.msg(caster, -6090721, "lotm.moon.servant.claimed");
         }
         return;
      }

      String ownerId = owner.getUUID().toString();
      MobEffectInstance current = target.getEffect(ModEffects.BLOOD_SERVITUDE);
      int stacks = current != null && ownerId.equals(target.getPersistentData().getString("lotm_moon_servitude_owner")) ? current.getAmplifier() + 2 : 1;
      target.getPersistentData().putString("lotm_moon_servitude_owner", ownerId);
      int needed = Math.max(1, 10 - targetSeq);
      if (stacks >= needed) {
         target.removeEffect(ModEffects.BLOOD_SERVITUDE);
         target.getPersistentData().remove("lotm_moon_servitude_owner");
         convert(level, target, owner, true, caster);
      } else {
         target.addEffect(new MobEffectInstance(ModEffects.BLOOD_SERVITUDE, 1200, stacks - 1, false, true, true));
         if (caster != null) {
            MoonUtil.msg(caster, -6090721, "lotm.moon.servant.stack", stacks, needed);
         }
      }
   }

   public static boolean convert(ServerLevel level, LivingEntity target, LivingEntity owner, boolean body, @Nullable LivingEntity caster) {
      MoonServants data = get(level.getServer());
      CompoundTag e = data.entry(target.getUUID());
      boolean player = target instanceof Player;
      if (!player && !SubordinateUtils.turnEntityIntoSubordinate(target, owner)) {
         return false;
      } else {
         if (target instanceof Mob mob) {
            mob.setTarget(null);
         }

         if (e == null || e.getBoolean("dead")) {
            e = new CompoundTag();
         }

         e.putUUID("owner", owner.getUUID());
         e.putString("name", target.getDisplayName().getString());
         e.putString("type", BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString());
         e.putBoolean("player", player);
         e.putBoolean("dead", false);
         e.putInt("seq", BeyonderData.isBeyonder(target) ? BeyonderData.getSequence(target) : 10);
         if (!e.contains("behaviour")) {
            e.putString("behaviour", "follow");
         }

         if (body && !e.getBoolean("body")) {
            MoonMobs.applyServantBody(target);
            e.putBoolean("body", true);
         }

         data.servants.put(target.getUUID(), e);
         data.setDirty();
         if (player) {
            AllyUtil.makeAllies(owner, target, false);
            MoonUtil.chat((Player)target, -6090721, "lotm.moon.servant.you_serve", owner.getDisplayName());
         }

         level.sendParticles(MoonUtil.CRIMSON_DUST, target.getX(), target.getY(0.5), target.getZ(), 30, 0.4, 0.6, 0.4, 0.02);
         level.playSound(null, target.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.PLAYERS, 0.8F, 0.7F);
         MoonUtil.msg(owner, -6090721, "lotm.moon.servant.converted", target.getDisplayName());
         MoonActing.servantCreated(caster != null ? caster : owner, target);
         return true;
      }
   }

   public static void free(MinecraftServer server, LivingEntity servant, boolean died) {
      MoonServants data = get(server);
      CompoundTag e = data.entry(servant.getUUID());
      if (e != null && !e.getBoolean("dead")) {
         UUID owner = e.getUUID("owner");
         e.putBoolean("dead", true);
         data.setDirty();
         if (e.getBoolean("body") && !died) {
            MoonMobs.removeServantBody(servant);
         }

         if (servant instanceof Player p) {
            if (findEntity(server, owner) instanceof LivingEntity m) {
               AllyUtil.removeAllies(m, p, false);
            } else {
               AllyUtil.removeAllyOneWay(p, owner);
            }

            if (!died) {
               MoonUtil.chat(p, -2562817, "lotm.moon.servant.freed");
            }
         } else if (!died) {
            SubordinateUtils.release(servant);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onDeath(LivingDeathEvent event) {
      LivingEntity e = event.getEntity();
      if (!event.isCanceled() && !e.level().isClientSide && e.getServer() != null) {
         MoonContracts.onDeath(e);
         CompoundTag entry = entry(e.getServer(), e.getUUID());
         if (entry != null && !entry.getBoolean("dead")) {
            free(e.getServer(), e, true);
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      MinecraftServer server = event.getServer();
      if (server.getTickCount() % 20 == 0) {
         MoonServants data = get(server);
         long now = server.overworld().getGameTime();

         for (Entry<UUID, CompoundTag> en : new ArrayList<>(data.servants.entrySet())) {
            CompoundTag e = en.getValue();
            if (!e.getBoolean("dead")) {
               UUID id = en.getKey();
               if (e.getBoolean("player")) {
                  ServerPlayer p = server.getPlayerList().getPlayer(id);
                  if (p == null) {
                     continue;
                  }

                  boolean advanced = BeyonderData.isBeyonder(p) && BeyonderData.getSequence(p) < e.getInt("seq");
                  if (advanced || p.hasEffect(ModEffects.PURIFICATION)) {
                     free(server, p, false);
                  }
               } else {
                  LivingEntity loaded = SubordinateUtils.findLoaded(server, id);
                  if (loaded != null && loaded.hasEffect(ModEffects.PURIFICATION)) {
                     free(server, loaded, false);
                     continue;
                  }

                  if (loaded != null && "wander".equals(e.getString("behaviour")) && now % 200L < 20L) {
                     wander(loaded);
                  }
               }

               if (e.contains("task") && e.getLong("task_at") <= now) {
                  runTask(server, data, id, e);
               }
            }
         }
      }
   }

   private static void wander(LivingEntity servant) {
      SubordinateComponent c = (SubordinateComponent)servant.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
      if (!c.isFollowMode()) {
         BlockPos home = c.getStayPos() == null ? servant.blockPosition() : c.getStayPos();
         BlockPos next = home.offset(servant.getRandom().nextInt(17) - 8, 0, servant.getRandom().nextInt(17) - 8);
         c.setStayPos(servant.level().getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, next));
      }
   }

   @Nullable
   private static Entity findEntity(MinecraftServer server, UUID id) {
      ServerPlayer p = server.getPlayerList().getPlayer(id);
      if (p != null) {
         return p;
      } else {
         for (ServerLevel level : server.getAllLevels()) {
            Entity e = level.getEntity(id);
            if (e != null) {
               return e;
            }
         }

         return null;
      }
   }

   private static boolean stash(MoonServants data, LivingEntity servant, CompoundTag e) {
      CompoundTag nbt = new CompoundTag();
      if (!servant.save(nbt)) {
         return false;
      } else {
         e.put("stash", nbt);
         ServerLevel level = (ServerLevel)servant.level();
         level.sendParticles(MoonUtil.BLOOD_DUST, servant.getX(), servant.getY(0.5), servant.getZ(), 24, 0.4, 0.6, 0.4, 0.02);
         level.playSound(null, servant.blockPosition(), SoundEvents.BAT_TAKEOFF, SoundSource.NEUTRAL, 1.0F, 0.6F);
         servant.discard();
         data.setDirty();
         return true;
      }
   }

   @Nullable
   private static LivingEntity unstash(MoonServants data, CompoundTag e, ServerLevel level, Vec3 at) {
      if (!e.contains("stash", 10)) {
         return null;
      } else {
         CompoundTag nbt = e.getCompound("stash");
         Entity entity = EntityType.loadEntityRecursive(nbt, level, en -> {
            en.moveTo(at.x, at.y, at.z, en.getYRot(), en.getXRot());
            return en;
         });
         e.remove("stash");
         data.setDirty();
         if (entity instanceof LivingEntity living) {
            level.addFreshEntity(living);
            if (living instanceof Mob mob) {
               SubordinateUtils.applyGoals(mob);
            }

            level.sendParticles(MoonUtil.BLOOD_DUST, at.x, at.y + 0.8, at.z, 24, 0.4, 0.6, 0.4, 0.02);
            level.playSound(null, BlockPos.containing(at), SoundEvents.BAT_TAKEOFF, SoundSource.NEUTRAL, 1.0F, 0.8F);
            return living;
         } else {
            return null;
         }
      }
   }

   private static Vec3 near(LivingEntity e) {
      double a = e.getRandom().nextDouble() * Math.PI * 2.0;
      BlockPos p = BlockPos.containing(e.getX() + Math.cos(a) * 3.0, e.getY(), e.getZ() + Math.sin(a) * 3.0);

      for (int i = 0; i < 4 && !e.level().getBlockState(p).getCollisionShape(e.level(), p).isEmpty(); i++) {
         p = p.above();
      }

      return Vec3.atBottomCenterOf(p);
   }

   private static void schedule(MoonServants data, CompoundTag e, String task, long at) {
      e.putString("task", task);
      e.putLong("task_at", at);
      data.setDirty();
   }

   private static void runTask(MinecraftServer server, MoonServants data, UUID id, CompoundTag e) {
      String task = e.getString("task");
      e.remove("task");
      data.setDirty();
      UUID owner = e.getUUID("owner");
      ServerPlayer master = server.getPlayerList().getPlayer(owner);
      long now = server.overworld().getGameTime();
      switch (task) {
         case "summon":
            if (master == null) {
               schedule(data, e, "summon", now + 200L);
               return;
            }

            if (e.getBoolean("player")) {
               ServerPlayer p = server.getPlayerList().getPlayer(id);
               if (p == null) {
                  return;
               }

               Vec3 at = near(master);
               p.teleportTo(master.serverLevel(), at.x, at.y, at.z, p.getYRot(), p.getXRot());
               return;
            }

            LivingEntity loaded = SubordinateUtils.findLoaded(server, id);
            if (loaded != null) {
               if (stash(data, loaded, e)) {
                  unstash(data, e, master.serverLevel(), near(master));
               }
            } else {
               if (!e.contains("stash")) {
                  SubordinateIndex.Entry entry = SubordinateIndex.get(server).getEntry(id);
                  if (entry != null && e.getInt("summon_tries") < 15) {
                     ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(entry.dimension)));
                     if (level != null) {
                        level.getChunk(entry.pos);
                     }

                     e.putInt("summon_tries", e.getInt("summon_tries") + 1);
                     schedule(data, e, "summon", now + 20L);
                  } else {
                     e.remove("summon_tries");
                     MoonUtil.msg(master, -6090721, "lotm.moon.servant.summon_lost", e.getString("name"));
                  }

                  return;
               }

               unstash(data, e, master.serverLevel(), near(master));
            }

            e.remove("summon_tries");
            MoonUtil.msg(master, -6090721, "lotm.moon.servant.arrived", e.getString("name"));
            break;
         case "deliver": {
            ServerPlayer target = e.hasUUID("deliver_to") ? server.getPlayerList().getPlayer(e.getUUID("deliver_to")) : null;
            ItemStack item = ItemStack.parseOptional(server.registryAccess(), e.getCompound("deliver_item"));
            if (target != null) {
               LivingEntity servant = unstash(data, e, target.serverLevel(), near(target));
               if (!target.getInventory().add(item)) {
                  target.drop(item, false);
               }

               MoonUtil.chat(target, -6090721, "lotm.moon.servant.delivered_to", e.getString("name"));
               if (master != null) {
                  MoonUtil.msg(master, -6090721, "lotm.moon.servant.delivered", e.getString("name"), target.getDisplayName());
               }

               if (servant != null) {
                  stash(data, servant, e);
               }
            } else if (master != null) {
               giveBack(master, item);
            }

            e.remove("deliver_item");
            e.remove("deliver_to");
            schedule(data, e, "return", now + 600L);
            break;
         }
         case "return":
            if (master == null) {
               schedule(data, e, "return", now + 200L);
               return;
            }

            unstash(data, e, master.serverLevel(), near(master));

            for (String key : new String[]{"loot"}) {
               if (e.contains(key)) {
                  for (Tag t : e.getList(key, 10)) {
                     giveBack(master, ItemStack.parseOptional(server.registryAccess(), (CompoundTag)t));
                  }

                  e.remove(key);
               }
            }

            MoonUtil.msg(master, -6090721, "lotm.moon.servant.returned", e.getString("name"));
            break;
         case "hunt_player": {
            ServerPlayer target = e.hasUUID("hunt_target") ? server.getPlayerList().getPlayer(e.getUUID("hunt_target")) : null;
            boolean warded = target == null || master == null || divination(target) > divination(master);
            if (warded) {
               if (master != null) {
                  MoonUtil.msg(master, -6090721, "lotm.moon.servant.hunt_failed", e.getString("name"));
               }

               schedule(data, e, "return", now + 600L);
               return;
            }

            if (unstash(data, e, target.serverLevel(), near(target)) instanceof Mob mob) {
               SubordinateComponent c = (SubordinateComponent)mob.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
               c.setShouldAttack(true);
               c.setFollowMode(false);
               c.setStayPos(target.blockPosition());
               mob.setTarget(target);
            }

            MoonUtil.msg(master, -6090721, "lotm.moon.servant.hunt_found", e.getString("name"), target.getDisplayName());
            break;
         }
         case "hunt":
            int servantSeq = e.getInt("seq") >= 10 ? 9 : e.getInt("seq");
            boolean spirit = e.getBoolean("hunt_spirit");
            int targetSeq = spirit ? 6 : e.getInt("hunt_seq");
            int diff = targetSeq - servantSeq;
            double success = diff < 0 ? 0.0 : Math.min(1.0, 0.5 + 0.125 * diff);
            double death = Math.max(0.0, 0.05 - 0.01 * Math.max(0, diff));
            RandomSource random = server.overworld().random;
            if (random.nextDouble() < death) {
               e.putBoolean("dead", true);
               e.remove("stash");
               data.setDirty();
               if (master != null) {
                  MoonUtil.chat(master, -6090721, "lotm.moon.servant.hunt_died", e.getString("name"));
               }

               return;
            }

            ListTag loot = new ListTag();
            if (random.nextDouble() < success) {
               for (ItemStack stack : huntLoot(server, e, spirit)) {
                  loot.add(stack.save(server.registryAccess()));
               }
            }

            e.put("loot", loot);
            if (master != null) {
               MoonUtil.msg(master, -6090721, loot.isEmpty() ? "lotm.moon.servant.hunt_empty" : "lotm.moon.servant.hunt_success", e.getString("name"));
            }

            schedule(data, e, "return", now);
      }
   }

   private static List<ItemStack> huntLoot(MinecraftServer server, CompoundTag e, boolean spirit) {
      List<ItemStack> out = new ArrayList<>();
      ServerLevel level = server.overworld();
      if (spirit) {
         String form = MoonMobs.SPIRIT_FORMS.get(level.random.nextInt(MoonMobs.SPIRIT_FORMS.size()));
         EntityType<?> type = (EntityType<?>)BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(form));
         Entity dummy = type.create(level);
         if (dummy instanceof LivingEntity living) {
            LootTable table = server.reloadableRegistries().getLootTable(living.getLootTable());
            LootParams params = new Builder(level)
               .withParameter(LootContextParams.THIS_ENTITY, living)
               .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
               .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
               .create(LootContextParamSets.ENTITY);
            out.addAll(table.getRandomItems(params));
            dummy.discard();
         }
      } else {
         BeyonderCharacteristicItem item = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(
            e.getString("hunt_pathway"), e.getInt("hunt_seq")
         );
         if (item != null) {
            out.add(new ItemStack(item));
         }
      }

      return out;
   }

   private static void giveBack(ServerPlayer player, ItemStack item) {
      if (item.isEmpty()) {
         return;
      }
      if (!player.getInventory().add(item)) {
         player.drop(item, false);
      }
   }

   public static float divination(LivingEntity e) {
      if (!BeyonderData.isBeyonder(e)) {
         return 0.0F;
      } else {
         float base = 10 - BeyonderData.getSequence(e);
         String var2 = BeyonderData.getPathway(e);

         return switch (var2) {
            case "fool", "hermit", "wheel_of_fortune", "door", "error" -> base * 1.3F;
            case "visionary", "darkness", "white_tower" -> base * 1.1F;
            case "moon", "paragon" -> base * 0.9F;
            default -> base * 0.8F;
         };
      }
   }

   public static void openManagement(ServerPlayer player) {
      MoonServants data = get(player.server);
      List<MoonChoices.Entry> entries = new ArrayList<>();

      for (Entry<UUID, CompoundTag> en : data.servants.entrySet()) {
         CompoundTag e = en.getValue();
         if (!e.getBoolean("dead") && player.getUUID().equals(e.getUUID("owner"))) {
            String state = e.contains("task")
               ? "lotm.moon.servant.state.away"
               : (e.contains("stash") ? "lotm.moon.servant.state.business" : "lotm.moon.servant.state." + e.getString("behaviour"));
            entries.add(
               new MoonChoices.Entry(
                  en.getKey().toString(), Component.literal(e.getString("name") + "  ").append(Component.translatable(state).withColor(11176080))
               )
            );
         }
      }

      if (entries.isEmpty()) {
         MoonUtil.msg(player, -6090721, "lotm.moon.servant.none");
      } else {
         MoonChoices.open(player, "servants", Component.translatable("gui.lotmcraft.moon.servants"), entries);
      }
   }

   private static void pickServant(ServerPlayer player, String key) {
      UUID id = UUID.fromString(key);
      CompoundTag e = get(player.server).entry(id);
      if (e != null && !e.getBoolean("dead")) {
         SELECTED.put(player.getUUID(), id);
         List<MoonChoices.Entry> actions = new ArrayList<>();
         boolean away = e.contains("task");
         boolean business = !away && e.contains("stash");
         boolean isPlayer = e.getBoolean("player");
         if (!away && !business && !isPlayer) {
            actions.add(action("behaviour"));
         }

         if (!away) {
            actions.add(action("summon"));
         }

         if (!away && !business && !isPlayer) {
            actions.add(action("deliver"));
            actions.add(action("hunt_player"));
            actions.add(action("hunt"));
            actions.add(action("business"));
         }

         actions.add(action("contribution"));
         MoonChoices.open(player, "servant_action", Component.literal(e.getString("name")), actions);
      }
   }

   private static MoonChoices.Entry action(String key) {
      return new MoonChoices.Entry(key, Component.translatable("gui.lotmcraft.moon.servant." + key));
   }

   @Nullable
   private static CompoundTag selected(ServerPlayer player) {
      UUID id = SELECTED.get(player.getUUID());
      if (id == null) {
         return null;
      } else {
         CompoundTag e = get(player.server).entry(id);
         return e != null && !e.getBoolean("dead") && player.getUUID().equals(e.getUUID("owner")) ? e : null;
      }
   }

   private static void pickAction(ServerPlayer player, String key) {
      MoonServants data = get(player.server);
      CompoundTag e = selected(player);
      if (e != null) {
         UUID id = SELECTED.get(player.getUUID());
         long now = player.server.overworld().getGameTime();
         LivingEntity loaded = (LivingEntity)(e.getBoolean("player")
            ? player.server.getPlayerList().getPlayer(id)
            : SubordinateUtils.findLoaded(player.server, id));
         switch (key) {
            case "behaviour":
               String next = switch (e.getString("behaviour")) {
                  case "follow" -> "stay";
                  case "stay" -> "wander";
                  default -> "follow";
               };
               e.putString("behaviour", next);
               data.setDirty();
               if (loaded != null) {
                  SubordinateComponent c = (SubordinateComponent)loaded.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
                  c.setFollowMode(next.equals("follow"));
                  c.setStayPos(next.equals("follow") ? null : loaded.blockPosition());
                  SubordinateIndex.get(player.server).update(loaded, c);
               }

               MoonUtil.msg(player, -6090721, "lotm.moon.servant.behaviour_set", e.getString("name"), Component.translatable("lotm.moon.servant.state." + next));
               break;
            case "summon":
               schedule(data, e, "summon", now + 1200L);
               MoonUtil.msg(player, -6090721, "lotm.moon.servant.summon_sent", e.getString("name"));
               break;
            case "deliver":
               if (!player.getMainHandItem().isEmpty() && loaded != null) {
                  openPlayers(player, "servant_deliver", "gui.lotmcraft.moon.servant.deliver_to");
                  break;
               }

               MoonUtil.msg(player, -6090721, loaded == null ? "lotm.moon.servant.not_here" : "lotm.moon.servant.deliver_empty");
               return;
            case "hunt_player":
               if (loaded == null) {
                  MoonUtil.msg(player, -6090721, "lotm.moon.servant.not_here");
                  return;
               }

               openPlayers(player, "servant_hunt_player", "gui.lotmcraft.moon.servant.hunt_player");
               break;
            case "hunt":
               if (loaded == null) {
                  MoonUtil.msg(player, -6090721, "lotm.moon.servant.not_here");
                  return;
               }

               MoonChoices.open(
                  player,
                  "servant_hunt_kind",
                  Component.translatable("gui.lotmcraft.moon.servant.hunt"),
                  List.of(
                     new MoonChoices.Entry("beyonder", Component.translatable("gui.lotmcraft.moon.servant.hunt_beyonder")),
                     new MoonChoices.Entry("spirit", Component.translatable("gui.lotmcraft.moon.servant.hunt_spirit"))
                  )
               );
               break;
            case "business":
               if (loaded == null) {
                  MoonUtil.msg(player, -6090721, "lotm.moon.servant.not_here");
                  return;
               }

               if (stash(data, loaded, e)) {
                  MoonUtil.msg(player, -6090721, "lotm.moon.servant.business_sent", e.getString("name"));
               }
               break;
            case "contribution":
               if (e.getLong("contribution_at") > now) {
                  MoonUtil.msg(player, -6090721, "lotm.moon.servant.contribution_wait", (e.getLong("contribution_at") - now) / 1200L + 1L);
                  return;
               }

               if (loaded == null || loaded.level() != player.level() || loaded.distanceTo(player) > 16.0F) {
                  MoonUtil.msg(player, -6090721, "lotm.moon.servant.not_here");
                  return;
               }

               loaded.hurt(loaded.damageSources().magic(), 1.0F);
               giveBack(player, MoonBlood.bloodOf(loaded));
               e.putLong("contribution_at", now + 12000L);
               data.setDirty();
               MoonUtil.msg(player, -6090721, "lotm.moon.servant.contributed", e.getString("name"));
         }
      }
   }

   private static void openPlayers(ServerPlayer player, String kind, String title) {
      List<MoonChoices.Entry> entries = new ArrayList<>();

      for (ServerPlayer p : player.server.getPlayerList().getPlayers()) {
         if (p != player) {
            entries.add(new MoonChoices.Entry(p.getUUID().toString(), p.getDisplayName()));
         }
      }

      if (entries.isEmpty()) {
         MoonUtil.msg(player, -6090721, "lotm.moon.servant.no_players");
      } else {
         MoonChoices.open(player, kind, Component.translatable(title), entries);
      }
   }

   private static void pickDeliverTarget(ServerPlayer player, String key) {
      MoonServants data = get(player.server);
      CompoundTag e = selected(player);
      UUID id = SELECTED.get(player.getUUID());
      ServerPlayer target = player.server.getPlayerList().getPlayer(UUID.fromString(key));
      LivingEntity servant = id == null ? null : SubordinateUtils.findLoaded(player.server, id);
      ItemStack item = player.getMainHandItem();
      if (e != null && target != null && servant != null && !item.isEmpty()) {
         e.put("deliver_item", item.save(player.registryAccess()));
         e.putUUID("deliver_to", target.getUUID());
         player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
         double distance = target.level() == player.level() ? target.distanceTo(player) : 2000.0;
         stash(data, servant, e);
         schedule(data, e, "deliver", player.server.overworld().getGameTime() + 400L + (long)Math.min(2400.0, distance * 2.0));
         MoonUtil.msg(player, -6090721, "lotm.moon.servant.deliver_sent", e.getString("name"), target.getDisplayName());
      }
   }

   private static void pickHuntPlayer(ServerPlayer player, String key) {
      MoonServants data = get(player.server);
      CompoundTag e = selected(player);
      UUID id = SELECTED.get(player.getUUID());
      LivingEntity servant = id == null ? null : SubordinateUtils.findLoaded(player.server, id);
      if (e != null && servant != null) {
         e.putUUID("hunt_target", UUID.fromString(key));
         stash(data, servant, e);
         schedule(data, e, "hunt_player", player.server.overworld().getGameTime() + 12000L);
         MoonUtil.msg(player, -6090721, "lotm.moon.servant.hunt_sent", e.getString("name"));
      }
   }

   private static void pickHuntKind(ServerPlayer player, String key) {
      if ("spirit".equals(key)) {
         startHunt(player, true, "", 0);
      } else {
         List<MoonChoices.Entry> entries = new ArrayList<>();

         for (String path : BeyonderData.implementedPathways) {
            entries.add(new MoonChoices.Entry(path, Component.translatable("lotm.pathway." + path)));
         }

         MoonChoices.open(player, "servant_hunt_pathway", Component.translatable("gui.lotmcraft.moon.servant.hunt_pathway"), entries);
      }
   }

   private static void pickHuntPathway(ServerPlayer player, String key) {
      HUNT_PATHWAY.put(player.getUUID(), key);
      List<MoonChoices.Entry> entries = new ArrayList<>();
      PathwayInfos info = BeyonderData.pathwayInfos.get(key);

      for (int seq = 9; seq >= 1; seq--) {
         MutableComponent label = Component.translatable("gui.lotmcraft.moon.servant.hunt_seq_entry", new Object[]{seq});
         String raw = info == null ? "" : info.getRawSequenceName(seq);
         if (!raw.isEmpty()) {
            label.append(Component.literal(" · ").append(Component.translatable("lotm.sequence." + raw)).withColor(-6647640));
         }

         entries.add(new MoonChoices.Entry(String.valueOf(seq), label));
      }

      MoonChoices.open(player, "servant_hunt_seq", Component.translatable("gui.lotmcraft.moon.servant.hunt_seq"), entries);
   }

   private static void pickHuntSeq(ServerPlayer player, String key) {
      String path = HUNT_PATHWAY.remove(player.getUUID());
      if (path != null) {
         startHunt(player, false, path, Integer.parseInt(key));
      }
   }

   private static void startHunt(ServerPlayer player, boolean spirit, String pathway, int seq) {
      MoonServants data = get(player.server);
      CompoundTag e = selected(player);
      UUID id = SELECTED.get(player.getUUID());
      LivingEntity servant = id == null ? null : SubordinateUtils.findLoaded(player.server, id);
      if (e != null && servant != null) {
         e.putBoolean("hunt_spirit", spirit);
         e.putString("hunt_pathway", pathway);
         e.putInt("hunt_seq", seq);
         stash(data, servant, e);
         schedule(data, e, "hunt", player.server.overworld().getGameTime() + 36000L);
         MoonUtil.msg(player, -6090721, "lotm.moon.servant.hunt_sent", e.getString("name"));
      }
   }

   public static List<UUID> servantsOf(MinecraftServer server, UUID owner) {
      List<UUID> out = new ArrayList<>();
      get(server).servants.forEach((id, e) -> {
         if (!e.getBoolean("dead") && owner.equals(e.getUUID("owner"))) {
            out.add(id);
         }
      });
      return out;
   }

   public static boolean isPlayerServant(MinecraftServer server, UUID id) {
      CompoundTag e = entry(server, id);
      return e != null && !e.getBoolean("dead") && e.getBoolean("player");
   }

   private static Level levelOf(MinecraftServer server, String dim) {
      return server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dim)));
   }

   static {
      MoonChoices.register("servants", MoonServants::pickServant);
      MoonChoices.register("servant_action", MoonServants::pickAction);
      MoonChoices.register("servant_deliver", MoonServants::pickDeliverTarget);
      MoonChoices.register("servant_hunt_player", MoonServants::pickHuntPlayer);
      MoonChoices.register("servant_hunt_kind", MoonServants::pickHuntKind);
      MoonChoices.register("servant_hunt_pathway", MoonServants::pickHuntPathway);
      MoonChoices.register("servant_hunt_seq", MoonServants::pickHuntSeq);
   }
}
