package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class RebuiltOrderAbility extends Ability {
   private static final int RADIUS = 60;
   private static final int BATCH = 96;
   private static final double FIELD_RADIUS = 15.0;
   private static final String POSITIONS_KEY = "REBUILT_ORDER_POS";
   private static final String STATES_KEY = "REBUILT_ORDER_STATE";
   private static final String STATE_LIST_KEY = "REBUILT_ORDER_STATES";
   private static final String DIMENSION_KEY = "REBUILT_ORDER_DIMENSION";

   public RebuiltOrderAbility(String id) {
      super(id, 240.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInArtifact = false;
      this.cannotBeStolen = true;
      this.canBeShared = false;
      this.canBeImitated = false;
      this.canBeUsedByNPC = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 0);
   }

   @Override
   protected float getSpiritualityCost() {
      return 18000.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         Set restored = this.restorePrevious(serverLevel, player);
         this.rebuild(serverLevel, player, restored);
         this.openField(serverLevel, player);
      }
   }

   private void rebuild(ServerLevel level, ServerPlayer player, Set<Long> restored) {
      Vec3 center = player.position();
      BlockPos origin = player.blockPosition();
      FxHandler.playWide(level, "rebuilt_order_rise", center, 1.0, 200.0);
      level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2F, 0.55F);
      player.sendSystemMessage(Component.translatable("lotm.black_emperor.rebuilt_order.the_ground_has_forgotten_its").withStyle(ChatFormatting.DARK_PURPLE));
      List<Long> positions = new ArrayList<>();
      List<Integer> states = new ArrayList<>();

      for (int dx = -60; dx <= 60; dx++) {
         for (int dz = -60; dz <= 60; dz++) {
            if (dx * dx + dz * dz <= 3600) {
               BlockPos column = new BlockPos(origin.getX() + dx, 0, origin.getZ() + dz);
               BlockPos top = level.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, column);

               for (int i = 0; i < 4; i++) {
                  BlockPos pos = top.below(i);
                  BlockState state = level.getBlockState(pos);
                  if (barren(state) && !restored.contains(pos.asLong())) {
                     positions.add(pos.asLong());
                     states.add(Block.BLOCK_STATE_REGISTRY.getId(state));
                     break;
                  }
               }
            }
         }
      }

      if (!positions.isEmpty()) {
         int count = positions.size();
         Integer[] order = new Integer[count];
         double[] distance = new double[count];
         double centerX = origin.getX() + 0.5;
         double centerY = origin.getY() + 0.5;
         double centerZ = origin.getZ() + 0.5;

         for (int ix = 0; ix < count; ix++) {
            order[ix] = ix;
            distance[ix] = BlockPos.of(positions.get(ix)).distToCenterSqr(centerX, centerY, centerZ);
         }

         Arrays.sort(order, Comparator.comparingDouble(index -> distance[index]));
         long[] posArray = new long[count];
         int[] stateArray = new int[count];

         for (int ix = 0; ix < count; ix++) {
            posArray[ix] = positions.get(order[ix]);
            stateArray[ix] = states.get(order[ix]);
         }

         CompoundTag data = player.getPersistentData();
         data.putLongArray("REBUILT_ORDER_POS", posArray);
         ListTag stateList = new ListTag();

         for (int id : stateArray) {
            BlockState state = (BlockState)Block.BLOCK_STATE_REGISTRY.byId(id);
            stateList.add(NbtUtils.writeBlockState(state == null ? Blocks.AIR.defaultBlockState() : state));
         }

         data.put("REBUILT_ORDER_STATES", stateList);
         data.remove("REBUILT_ORDER_STATE");
         data.putString("REBUILT_ORDER_DIMENSION", level.dimension().location().toString());

         for (int start = 0; start < count; start += 96) {
            int from = start;
            int to = Math.min(count, from + 96);
            int delay = 1 + from / 96;
            ServerScheduler.scheduleDelayed(delay, () -> {
               for (int ix = from; ix < to; ix++) {
                  BlockPos pos = BlockPos.of(posArray[ix]);
                  BlockState original = (BlockState)Block.BLOCK_STATE_REGISTRY.byId(stateArray[ix]);
                  if (original != null && !original.isAir() && barren(level.getBlockState(pos))) {
                     level.setBlockAndUpdate(pos, Blocks.GRASS_BLOCK.defaultBlockState());
                  }
               }
            }, level);
         }
      }
   }

   private Set<Long> restorePrevious(ServerLevel level, ServerPlayer player) {
      CompoundTag data = player.getPersistentData();
      if (!data.contains("REBUILT_ORDER_POS")) {
         return Set.of();
      } else {
         long[] positions = data.getLongArray("REBUILT_ORDER_POS");
         BlockState[] states = new BlockState[positions.length];
         boolean known = data.contains("REBUILT_ORDER_STATES", 9);
         if (known) {
            ListTag list = data.getList("REBUILT_ORDER_STATES", 10);
            if (list.size() != positions.length) {
               states = null;
            } else {
               for (int i = 0; i < list.size(); i++) {
                  states[i] = NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), list.getCompound(i));
               }
            }
         } else {
            int[] ids = data.getIntArray("REBUILT_ORDER_STATE");
            if (ids.length != positions.length) {
               states = null;
            } else {
               for (int i = 0; i < ids.length; i++) {
                  states[i] = (BlockState)Block.BLOCK_STATE_REGISTRY.byId(ids[i]);
               }
            }
         }

         ServerLevel target = level;
         if (data.contains("REBUILT_ORDER_DIMENSION")) {
            ResourceLocation dimension = ResourceLocation.tryParse(data.getString("REBUILT_ORDER_DIMENSION"));
            target = dimension == null ? null : level.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
         }

         data.remove("REBUILT_ORDER_POS");
         data.remove("REBUILT_ORDER_STATE");
         data.remove("REBUILT_ORDER_STATES");
         data.remove("REBUILT_ORDER_DIMENSION");
         if (positions.length != 0 && states != null && target != null) {
            Set<Long> restored = new HashSet<>();

            for (int i = 0; i < positions.length; i++) {
               BlockPos pos = BlockPos.of(positions[i]);
               BlockState state = states[i];
               if (state != null && !state.isAir() && target.getBlockState(pos).is(Blocks.GRASS_BLOCK)) {
                  target.setBlockAndUpdate(pos, state);
                  restored.add(positions[i]);
               }
            }

            if (target != level) {
               restored.clear();
            }

            player.sendSystemMessage(Component.translatable("lotm.black_emperor.rebuilt_order.the_order_i_last_wrote").withStyle(ChatFormatting.GRAY));
            return restored;
         } else {
            return Set.of();
         }
      }
   }

   private void openField(ServerLevel level, ServerPlayer player) {
      RebuiltOrderAbility.Order.get(level).put(player.getUUID(), player.position());
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      for (ServerLevel level : event.getServer().getAllLevels()) {
         RebuiltOrderAbility.Order order = RebuiltOrderAbility.Order.get(level);
         if (!order.isEmpty() && level.getGameTime() % 20L == 0L) {
            for (Entry<UUID, Vec3> field : order.fields().entrySet()) {
               Vec3 center = field.getValue();
               boolean show = level.getGameTime() % 40L == 0L;
               if (show) {
                  FxHandler.playWide(level, "rebuilt_order_hold", center, 1.0, 128.0);
               }

               revive(level, field.getKey(), center, show);
            }
         }
      }
   }

   private static void revive(ServerLevel level, UUID ownerId, Vec3 center, boolean show) {
      ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerId);
      if (owner != null) {
         List<LivingEntity> allies = new ArrayList<>(AbilityUtil.getNearbyEntities(owner, level, center, 15.0, false, true));
         allies.add(owner);

         for (LivingEntity ally : allies) {
            if (ally.isAlive() && AllyUtil.areAllies(owner, ally)) {
               if (show) {
                  FxHandler.playAtFeet(level, "rebuilt_order_revive", ally);
               }

               ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, false, false, true));
               if (BeyonderData.isBeyonder(ally)) {
                  float max = BeyonderData.getMaxSpirituality(BeyonderData.getPathway(ally, true), BeyonderData.getSequence(ally, false, true));
                  BeyonderData.incrementSpirituality(ally, max * 0.01F);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onSpawn(FinalizeSpawnEvent event) {
      if (event.getEntity() instanceof Monster) {
         ServerLevel order = event.getLevel().getLevel();
         if (order instanceof ServerLevel) {
            RebuiltOrderAbility.Order orderx = RebuiltOrderAbility.Order.get(order);
            if (!orderx.isEmpty()) {
               for (Vec3 center : orderx.fields().values()) {
                  if (!(center.distanceToSqr(event.getX(), event.getY(), event.getZ()) > 225.0)) {
                     event.setSpawnCancelled(true);
                     return;
                  }
               }
            }
         }
      }
   }

   private static boolean barren(BlockState state) {
      return state.is(Blocks.DIRT)
         || state.is(Blocks.COARSE_DIRT)
         || state.is(Blocks.ROOTED_DIRT)
         || state.is(Blocks.PODZOL)
         || state.is(Blocks.SAND)
         || state.is(Blocks.RED_SAND)
         || state.is(Blocks.GRAVEL)
         || state.is(Blocks.STONE)
         || state.is(Blocks.ANDESITE)
         || state.is(Blocks.DIORITE)
         || state.is(Blocks.GRANITE)
         || state.is(Blocks.DEEPSLATE)
         || state.is(Blocks.NETHERRACK)
         || state.is(Blocks.END_STONE)
         || state.is(Blocks.SOUL_SAND)
         || state.is(Blocks.SOUL_SOIL)
         || state.is(Blocks.TUFF)
         || state.is(Blocks.CALCITE);
   }

   private static final class Order extends SavedData {
      private static final String NAME = "lotm_rebuilt_order";
      private static final Factory<RebuiltOrderAbility.Order> FACTORY = new Factory<RebuiltOrderAbility.Order>(RebuiltOrderAbility.Order::new, RebuiltOrderAbility.Order::load, null);
      private final Map<UUID, Vec3> fields = new HashMap<>();

      private static RebuiltOrderAbility.Order get(ServerLevel level) {
         return (RebuiltOrderAbility.Order)level.getDataStorage().computeIfAbsent(FACTORY, "lotm_rebuilt_order");
      }

      private Map<UUID, Vec3> fields() {
         return this.fields;
      }

      private boolean isEmpty() {
         return this.fields.isEmpty();
      }

      private void put(UUID owner, Vec3 center) {
         this.fields.put(owner, center);
         this.setDirty();
      }

      public CompoundTag save(CompoundTag tag, Provider registries) {
         ListTag list = new ListTag();
         this.fields.forEach((owner, center) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("owner", owner);
            entry.putDouble("x", center.x);
            entry.putDouble("y", center.y);
            entry.putDouble("z", center.z);
            list.add(entry);
         });
         tag.put("fields", list);
         return tag;
      }

      private static RebuiltOrderAbility.Order load(CompoundTag tag, Provider registries) {
         RebuiltOrderAbility.Order order = new RebuiltOrderAbility.Order();
         ListTag list = tag.getList("fields", 10);

         for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            order.fields.put(entry.getUUID("owner"), new Vec3(entry.getDouble("x"), entry.getDouble("y"), entry.getDouble("z")));
         }

         return order;
      }
   }
}
