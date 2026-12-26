package de.jakob.lotm.beyonders.quest;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.QuestComponent;
import de.jakob.lotm.beyonders.quest.dialogue.NpcPersonality;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class QuestHelper {
   public static final String KEEP = "lotm_quest_keep";
   public static final String OWNER = "lotm_quest_owner";
   public static final String QUEST = "lotm_quest_id";
   public static final String ROLE = "lotm_quest_role";
   public static final String NPC_TAG = "lotm_quest_npc";
   public static final String ITEM_KEY = "lotm_quest_item";
   public static final String VANISH_AT = "lotm_quest_vanish_at";

   private QuestHelper() {
   }

   public static QuestComponent component(ServerPlayer player) {
      return (QuestComponent)player.getData(ModAttachments.QUEST_COMPONENT);
   }

   public static CompoundTag data(ServerPlayer player, String questId) {
      return component(player).data(questId);
   }

   public static boolean isActive(ServerPlayer player, String questId) {
      return component(player).getQuestProgress().containsKey(questId);
   }

   public static void setGiver(ServerPlayer player, String questId, BeyonderNPCEntity giver) {
      CompoundTag data = data(player, questId);
      data.putUUID("Giver", giver.getUUID());
      data.putString("GiverName", NpcPersonality.name(giver));
      data.putString("GiverPathway", BeyonderData.getPathway(giver));
      data.putInt("GiverSequence", BeyonderData.getSequence(giver));
      data.putDouble("GiverX", giver.getX());
      data.putDouble("GiverY", giver.getY());
      data.putDouble("GiverZ", giver.getZ());
      giver.getPersistentData().putBoolean("lotm_quest_keep", true);
   }

   public static boolean isGiver(ServerPlayer player, String questId, Entity entity) {
      CompoundTag data = component(player).getQuestData().get(questId);
      return data != null && data.hasUUID("Giver") && data.getUUID("Giver").equals(entity.getUUID());
   }

   public static Component giverName(ServerPlayer player, String questId) {
      String name = data(player, questId).getString("GiverName");
      return Component.literal(name.isEmpty() ? "?" : name).withStyle(ChatFormatting.GOLD);
   }

   public static String giverCoords(ServerPlayer player, String questId) {
      CompoundTag data = data(player, questId);
      return Mth.floor(data.getDouble("GiverX")) + ", " + Mth.floor(data.getDouble("GiverZ"));
   }

   @Nullable
   public static BeyonderNPCEntity giver(ServerPlayer player, String questId) {
      CompoundTag data = data(player, questId);
      if (!data.hasUUID("Giver")) {
         return null;
      } else {
         return player.serverLevel().getEntity(data.getUUID("Giver")) instanceof BeyonderNPCEntity npc ? npc : null;
      }
   }

   public static void releaseGiver(ServerPlayer player, String questId) {
      BeyonderNPCEntity giver = giver(player, questId);
      if (giver != null) {
         giver.getPersistentData().remove("lotm_quest_keep");
      }
   }

   public static void markQuestNpc(LivingEntity entity, ServerPlayer owner, String questId, String role) {
      CompoundTag tag = entity.getPersistentData();
      tag.putUUID("lotm_quest_owner", owner.getUUID());
      tag.putString("lotm_quest_id", questId);
      tag.putString("lotm_quest_role", role);
      tag.putBoolean("lotm_quest_keep", true);
      entity.addTag("lotm_quest_npc");
   }

   public static boolean isQuestNpc(Entity entity) {
      return entity.getPersistentData().hasUUID("lotm_quest_owner");
   }

   public static boolean isQuestNpcOf(Entity entity, ServerPlayer player, String questId) {
      CompoundTag tag = entity.getPersistentData();
      return tag.hasUUID("lotm_quest_owner") && tag.getUUID("lotm_quest_owner").equals(player.getUUID()) && questId.equals(tag.getString("lotm_quest_id"));
   }

   public static String role(Entity entity) {
      return entity.getPersistentData().getString("lotm_quest_role");
   }

   public static boolean hasRole(Entity entity, ServerPlayer player, String questId, String role) {
      return isQuestNpcOf(entity, player, questId) && role.equals(role(entity));
   }

   public static List<LivingEntity> questNpcs(ServerPlayer player, String questId, @Nullable String role) {
      List<LivingEntity> found = new ArrayList<>();

      for (Entity entity : player.serverLevel().getAllEntities()) {
         if (entity instanceof LivingEntity living
            && entity.isAlive()
            && entity.getTags().contains("lotm_quest_npc")
            && isQuestNpcOf(entity, player, questId)
            && (role == null || role.equals(role(entity)))) {
            found.add(living);
         }
      }

      return found;
   }

   public static void removeQuestNpcs(ServerPlayer player, String questId) {
      for (LivingEntity npc : questNpcs(player, questId, null)) {
         vanish(npc);
      }
   }

   public static void vanishLater(LivingEntity npc, int ticks) {
      npc.getPersistentData().putLong("lotm_quest_vanish_at", npc.level().getGameTime() + ticks);
   }

   public static void tickVanish(LivingEntity npc) {
      CompoundTag tag = npc.getPersistentData();
      if (tag.contains("lotm_quest_vanish_at") && npc.level().getGameTime() >= tag.getLong("lotm_quest_vanish_at")) {
         tag.remove("lotm_quest_vanish_at");
         vanish(npc);
      }
   }

   public static void vanish(LivingEntity npc) {
      if (npc.level() instanceof ServerLevel level) {
         level.sendParticles(ParticleTypes.LARGE_SMOKE, npc.getX(), npc.getY() + 1.0, npc.getZ(), 20, 0.3, 0.6, 0.3, 0.02);
      }

      npc.discard();
   }

   public static BeyonderNPCEntity spawnNpc(
      ServerLevel level, Vec3 pos, boolean hostile, String pathway, int sequence, ServerPlayer owner, String questId, String role
   ) {
      BeyonderNPCEntity npc = new BeyonderNPCEntity(
         (EntityType<? extends PathfinderMob>)ModEntities.BEYONDER_NPC.get(), level, hostile, "?random", pathway, Mth.clamp(sequence, 1, 9), false, false
      );
      npc.moveTo(pos.x, pos.y, pos.z, level.random.nextFloat() * 360.0F, 0.0F);
      npc.setShouldIgnoreGamerule(true);
      markQuestNpc(npc, owner, questId, role);
      level.addFreshEntity(npc);
      return npc;
   }

   public static String randomPathway(RandomSource random) {
      List<String> pathways = BeyonderData.implementedPathways;
      return pathways.get(random.nextInt(pathways.size()));
   }

   public static int enemySequence(ServerPlayer player, int weakest, int strongest) {
      int own = BeyonderData.isBeyonder(player) ? BeyonderData.getSequence(player) : 9;
      return Mth.clamp(own + 1, strongest, weakest);
   }

   public static void pickDestination(ServerPlayer player, String questId, int min, int max) {
      RandomSource random = player.getRandom();
      double angle = random.nextDouble() * Math.PI * 2.0;
      double distance = min + random.nextDouble() * (max - min);
      int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
      int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
      component(player).getQuestLocation().put(questId, new Vec3(x + 0.5, player.getY(), z + 0.5));
   }

   @Nullable
   public static Vec3 destination(ServerPlayer player, String questId) {
      return component(player).getQuestLocation().get(questId);
   }

   public static String coords(@Nullable Vec3 pos) {
      return pos == null ? "?" : Mth.floor(pos.x) + ", " + Mth.floor(pos.z);
   }

   public static double horizontalDistance(Entity entity, Vec3 pos) {
      double dx = entity.getX() - pos.x;
      double dz = entity.getZ() - pos.z;
      return Math.sqrt(dx * dx + dz * dz);
   }

   public static boolean nearLoaded(ServerPlayer player, Vec3 pos, double radius) {
      return horizontalDistance(player, pos) <= radius && player.serverLevel().hasChunk(Mth.floor(pos.x) >> 4, Mth.floor(pos.z) >> 4);
   }

   public static Vec3 surface(ServerLevel level, Vec3 pos, int spread, RandomSource random) {
      int x = Mth.floor(pos.x) + (spread > 0 ? random.nextInt(spread * 2 + 1) - spread : 0);
      int z = Mth.floor(pos.z) + (spread > 0 ? random.nextInt(spread * 2 + 1) - spread : 0);
      BlockPos top = level.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
      return new Vec3(x + 0.5, top.getY(), z + 0.5);
   }

   public static ItemStack questItem(Item base, String questId, String kind, String nameKey, String loreKey) {
      ItemStack stack = new ItemStack(base);
      stack.set(DataComponents.CUSTOM_NAME, Component.translatable(nameKey).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD)));
      stack.set(
         DataComponents.LORE,
         new ItemLore(List.of(Component.translatable(loreKey).withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC})))
      );
      CompoundTag tag = new CompoundTag();
      tag.putString("lotm_quest_item", questId + ":" + kind);
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      return stack;
   }

   public static boolean isQuestItem(ItemStack stack, String questId, String kind) {
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      return data != null && (questId + ":" + kind).equals(data.copyTag().getString("lotm_quest_item"));
   }

   public static boolean hasItem(ServerPlayer player, Predicate<ItemStack> test) {
      for (ItemStack stack : player.getInventory().items) {
         if (test.test(stack)) {
            return true;
         }
      }

      for (ItemStack stackx : player.getInventory().offhand) {
         if (test.test(stackx)) {
            return true;
         }
      }

      return false;
   }

   public static int count(ServerPlayer player, Predicate<ItemStack> test) {
      int n = 0;

      for (ItemStack stack : player.getInventory().items) {
         if (test.test(stack)) {
            n += stack.getCount();
         }
      }

      for (ItemStack stackx : player.getInventory().offhand) {
         if (test.test(stackx)) {
            n += stackx.getCount();
         }
      }

      return n;
   }

   public static boolean take(ServerPlayer player, Predicate<ItemStack> test, int amount) {
      if (count(player, test) < amount) {
         return false;
      } else {
         int left = amount;
         List<ItemStack> stacks = new ArrayList<>(player.getInventory().items);
         stacks.addAll(player.getInventory().offhand);

         for (ItemStack stack : stacks) {
            if (left <= 0) {
               break;
            }

            if (test.test(stack)) {
               int n = Math.min(left, stack.getCount());
               stack.shrink(n);
               left -= n;
            }
         }

         player.getInventory().setChanged();
         return true;
      }
   }

   public static void removeAll(ServerPlayer player, Predicate<ItemStack> test) {
      take(player, test, count(player, test));
   }

   public static void give(ServerPlayer player, ItemStack stack) {
      if (!player.addItem(stack)) {
         player.drop(stack, false);
      }
   }

   public static void message(ServerPlayer player, Component text) {
      player.sendSystemMessage(text);
   }

   public static UUID uuidOr(CompoundTag tag, String key, UUID fallback) {
      return tag.hasUUID(key) ? tag.getUUID(key) : fallback;
   }
}
