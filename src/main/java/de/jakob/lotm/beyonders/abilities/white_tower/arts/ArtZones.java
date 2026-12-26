package de.jakob.lotm.beyonders.abilities.white_tower.arts;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Close;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class ArtZones {
   public static final String CONJURED = "lotmcraft_conjured";
   public static final String MISFIRE_FX = "ability_misfire";
   public static final int MAX_SIGILS = 3;
   private static final ResourceLocation WARD_ARMOR = ResourceLocation.fromNamespaceAndPath("lotmcraft", "mystic_ward_armor");
   private static final ResourceLocation WARD_TOUGHNESS = ResourceLocation.fromNamespaceAndPath("lotmcraft", "mystic_ward_toughness");
   private static final List<ArtZones.Zone> ZONES = new ArrayList<>();
   private static final List<ArtZones.Sigil> SIGILS = new ArrayList<>();
   private static final Map<ResourceKey<Level>, Map<BlockPos, Integer>> LIGHTS = new HashMap<>();
   private static final Map<UUID, ArtZones.Follow> FOLLOWING = new HashMap<>();
   private static final Map<UUID, ArtZones.Daze> DAZED = new HashMap<>();
   private static final Map<UUID, Integer> WARDS = new HashMap<>();
   private static int now;

   private ArtZones() {
   }

   public static void linger(ArtCaster.Cast cast, Vec3 center, double radius, int ticks) {
      ZONES.add(new ArtZones.Zone(cast, center, Vec3.ZERO, radius, 0.0, 0.0, false, now + ticks, ArtFx.loop(cast, "mystic_art_lingering", center, radius)));
   }

   public static void wall(ArtCaster.Cast cast, Vec3 center, Vec3 axis, double width, double height, int ticks) {
      UUID fx = ArtFx.loop(cast, "mystic_art_wall", center, new Vec3(width, height, 1.0), FxHandler.yawTowards(new Vec3(-axis.z, 0.0, axis.x)));
      ZONES.add(new ArtZones.Zone(cast, center, axis, 0.0, width, height, true, now + ticks, fx));
   }

   public static void sigil(ArtCaster.Cast cast, Vec3 center, int ticks) {
      UUID owner = cast.caster().getUUID();
      List<ArtZones.Sigil> own = SIGILS.stream().filter(sigil -> sigil.cast().caster().getUUID().equals(owner)).toList();

      for (int i = 0; i <= own.size() - 3; i++) {
         SIGILS.remove(own.get(i));
      }

      SIGILS.add(new ArtZones.Sigil(cast, center, now + ticks));
      ArtFx.caster(cast, "mystic_art_sigil", center);
   }

   public static void light(ServerLevel level, Vec3 point, int ticks) {
      BlockPos pos = free(level, BlockPos.containing(point));
      if (pos != null) {
         if (level.getBlockState(pos).isAir()) {
            level.setBlock(pos, (BlockState)Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15), 3);
         }

         if (level.getBlockState(pos).is(Blocks.LIGHT)) {
            LIGHTS.computeIfAbsent(level.dimension(), key -> new HashMap<>()).merge(pos.immutable(), now + ticks, Math::max);
         }
      }
   }

   public static void follow(LivingEntity entity, int ticks) {
      ArtZones.Follow previous = FOLLOWING.get(entity.getUUID());
      ArtZones.Follow follow = new ArtZones.Follow(entity, now + ticks);
      if (previous != null) {
         follow.level = previous.level;
         follow.light = previous.light;
      }

      FOLLOWING.put(entity.getUUID(), follow);
   }

   private static BlockPos free(ServerLevel level, BlockPos pos) {
      for (BlockPos candidate : new BlockPos[]{pos, pos.above(), pos.below(), pos.north(), pos.south(), pos.east(), pos.west()}) {
         BlockState state = level.getBlockState(candidate);
         if (state.isAir() || state.is(Blocks.LIGHT)) {
            return candidate;
         }
      }

      return null;
   }

   private static void unlight(ServerLevel level, BlockPos pos) {
      if (level != null && pos != null && level.getBlockState(pos).is(Blocks.LIGHT)) {
         level.removeBlock(pos, false);
      }
   }

   public static void daze(LivingEntity target, float chance, int ticks) {
      DAZED.merge(
         target.getUUID(),
         new ArtZones.Daze(chance, now + ticks),
         (a, b) -> new ArtZones.Daze(Math.max(a.chance(), b.chance()), Math.max(a.until(), b.until()))
      );
   }

   public static boolean clearDaze(LivingEntity entity) {
      return DAZED.remove(entity.getUUID()) != null;
   }

   public static float dazeChance(LivingEntity entity) {
      ArtZones.Daze daze = DAZED.get(entity.getUUID());
      return daze != null && daze.until() > now ? daze.chance() : 0.0F;
   }

   public static boolean dazed(ServerLevel level, LivingEntity entity, Ability ability) {
      float chance = dazeChance(entity);
      if (chance <= 0.0F) {
         return false;
      } else if (ability instanceof ToggleAbility toggle && toggle.isActiveForEntity(entity)) {
         return false;
      } else if (entity.getRandom().nextFloat() >= chance) {
         return false;
      } else {
         int sequence = BeyonderData.getSequence(entity);
         if (entity instanceof Player player && !player.hasInfiniteMaterials()) {
            BeyonderData.reduceSpirituality(entity, ability.getInflatedSpiritualityCost(entity, level, sequence));
         }

         AbilityCooldownComponent cooldowns = (AbilityCooldownComponent)entity.getData(ModAttachments.COOLDOWN_COMPONENT);
         cooldowns.setCooldown(ability.getId(), ability.getCooldown(sequence));
         AbilityCooldownComponent.syncToClient(entity);
         FxHandler.playOnBody(level, "ability_misfire", entity);
         if (entity instanceof ServerPlayer player) {
            AbilityUtil.sendActionBar(
               player, Component.translatable("ability.lotmcraft.mystic_arts.dazed", new Object[]{ability.getName()}).withStyle(ChatFormatting.GRAY)
            );
         }

         return true;
      }
   }

   public static void armor(LivingEntity target, double armor, double toughness, int ticks) {
      modify(target, Attributes.ARMOR, WARD_ARMOR, armor);
      modify(target, Attributes.ARMOR_TOUGHNESS, WARD_TOUGHNESS, toughness);
      WARDS.put(target.getUUID(), now + ticks);
   }

   private static void modify(LivingEntity target, Holder<Attribute> attribute, ResourceLocation id, double amount) {
      AttributeInstance instance = target.getAttribute(attribute);
      if (instance != null) {
         instance.removeModifier(id);
         if (amount > 0.0) {
            instance.addTransientModifier(new AttributeModifier(id, amount, Operation.ADD_VALUE));
         }
      }
   }

   public static void conjure(ServerPlayer player, int tier, int ticks) {
      Item item = switch (tier) {
         case 1 -> Items.WOODEN_SWORD;
         case 2 -> Items.STONE_SWORD;
         case 3 -> Items.IRON_SWORD;
         case 4 -> Items.DIAMOND_SWORD;
         default -> Items.NETHERITE_SWORD;
      };
      ItemStack stack = new ItemStack(item);
      long expiry = player.server.overworld().getGameTime() + ticks;
      CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putLong("lotmcraft_conjured", expiry));
      stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
      stack.set(DataComponents.UNBREAKABLE, new Unbreakable(false));
      stack.set(
         DataComponents.ITEM_NAME, Component.translatable("item.lotmcraft.conjured_weapon", new Object[]{Component.translatable(item.getDescriptionId())})
      );
      Inventory inventory = player.getInventory();

      for (int i = 0; i < inventory.getContainerSize(); i++) {
         if (conjured(inventory.getItem(i))) {
            inventory.setItem(i, ItemStack.EMPTY);
         }
      }

      if (!inventory.add(stack)) {
         AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.mystic_arts.no_room").withStyle(ChatFormatting.GRAY));
      }
   }

   public static boolean conjured(ItemStack stack) {
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      return data != null && data.contains("lotmcraft_conjured");
   }

   private static boolean expired(ItemStack stack, long time) {
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      return data != null && data.contains("lotmcraft_conjured") && data.copyTag().getLong("lotmcraft_conjured") <= time;
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      now++;
      tickZones();
      tickSigils();
      MinecraftServer server = event.getServer();
      if (now % 5 == 0) {
         tickLights(server);
      }

      if (now % 20 == 0) {
         DAZED.values().removeIf(daze -> daze.until() <= now);
         tickWards(server);
      }
   }

   private static void tickZones() {
      Iterator<ArtZones.Zone> iterator = ZONES.iterator();

      while (iterator.hasNext()) {
         ArtZones.Zone zone = iterator.next();
         if (now >= zone.until || zone.cast.caster().isRemoved()) {
            iterator.remove();
            ArtFx.stop(zone.cast, zone.fx);
         } else if (zone.wall) {
            tickWall(zone);
         } else {
            tickLinger(zone);
         }
      }
   }

   private static void tickSigils() {
      Iterator<ArtZones.Sigil> iterator = SIGILS.iterator();
      List<ArtZones.Sigil> triggered = new ArrayList<>();

      while (iterator.hasNext()) {
         ArtZones.Sigil sigil = iterator.next();
         ArtCaster.Cast cast = sigil.cast();
         if (now < sigil.until() && !cast.caster().isRemoved()) {
            ServerLevel level = cast.level();
            if ((sigil.until() - now) % 20 == 0 && cast.caster().level() == level) {
               ArtFx.caster(cast, "mystic_art_sigil", sigil.center());
            }

            if (now % 2 == 0 && !level.getEntitiesOfClass(LivingEntity.class, sigil.trigger(), entity -> ArtCaster.affects(cast, entity, false)).isEmpty()) {
               iterator.remove();
               triggered.add(sigil);
            }
         } else {
            iterator.remove();
         }
      }

      for (ArtZones.Sigil sigil : triggered) {
         ArtCaster.Cast cast = sigil.cast();
         ServerLevel levelx = cast.level();
         Vec3 center = sigil.center();
         List<LivingEntity> inside = levelx.getEntitiesOfClass(LivingEntity.class, sigil.trigger(), entity -> ArtCaster.affects(cast, entity, false));
         levelx.playSound(null, center.x, center.y, center.z, SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.PLAYERS, 0.8F, 1.4F);
         ArtFx.at(cast, "mystic_art_sigil_trigger", center, 1.0);
         ArtCaster.strike(cast, inside, center, center, null, true);
      }
   }

   private static void tickLinger(ArtZones.Zone zone) {
      ArtCaster.Cast cast = zone.cast;
      ServerLevel level = cast.level();
      int left = zone.until - now;
      if (left % 20 == 0) {
         double radiusSqr = zone.radius * zone.radius;
         List<LivingEntity> inside = level.getEntitiesOfClass(
            LivingEntity.class,
            new AABB(zone.center, zone.center).inflate(zone.radius),
            entity -> entity.position().distanceToSqr(zone.center) <= radiusSqr && ArtCaster.affects(cast, entity, false)
         );
         ArtCaster.apply(cast, inside, zone.center, zone.center, null);
      }
   }

   private static void tickWall(ArtZones.Zone zone) {
      ArtCaster.Cast cast = zone.cast;
      ServerLevel level = cast.level();

      for (LivingEntity entity : level.getEntitiesOfClass(
         LivingEntity.class, zone.bounds(), entityx -> zone.contains(entityx) && ArtCaster.affects(cast, entityx, false)
      )) {
         Integer last = zone.touched.get(entity.getUUID());
         if (last == null || now - last >= 20) {
            zone.touched.put(entity.getUUID(), now);
            ArtCaster.impact(cast, List.of(entity), entity.position().add(0.0, entity.getBbHeight() / 2.0F, 0.0), zone.center, null, false);
         }
      }
   }

   private static void tickLights(MinecraftServer server) {
      for (Entry<ResourceKey<Level>, Map<BlockPos, Integer>> entry : LIGHTS.entrySet()) {
         ServerLevel level = server.getLevel(entry.getKey());
         entry.getValue().entrySet().removeIf(light -> {
            if (light.getValue() > now) {
               return false;
            } else {
               unlight(level, light.getKey());
               return true;
            }
         });
      }

      Iterator<ArtZones.Follow> iterator = FOLLOWING.values().iterator();

      while (iterator.hasNext()) {
         ArtZones.Follow follow = iterator.next();
         LivingEntity entity = follow.entity;
         boolean expired = follow.until <= now || entity.isRemoved() || !entity.isAlive();
         ServerLevel level = entity.level() instanceof ServerLevel serverLevel ? serverLevel : null;
         BlockPos target = !expired && level != null ? free(level, BlockPos.containing(entity.getEyePosition())) : null;
         if (follow.light != null && (target == null || level != follow.level || !follow.light.equals(target))) {
            unlight(follow.level, follow.light);
            follow.light = null;
         }

         if (target != null && follow.light == null) {
            if (level.getBlockState(target).isAir()) {
               level.setBlock(target, (BlockState)Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15), 3);
            }

            follow.level = level;
            follow.light = target.immutable();
         }

         if (expired) {
            iterator.remove();
         }
      }
   }

   private static void tickWards(MinecraftServer server) {
      WARDS.entrySet().removeIf(entry -> {
         if (entry.getValue() > now) {
            return false;
         } else {
            for (ServerLevel level : server.getAllLevels()) {
               if (level.getEntity(entry.getKey()) instanceof LivingEntity living) {
                  modify(living, Attributes.ARMOR, WARD_ARMOR, 0.0);
                  modify(living, Attributes.ARMOR_TOUGHNESS, WARD_TOUGHNESS, 0.0);
                  break;
               }
            }

            return true;
         }
      });
   }

   @SubscribeEvent
   public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
      if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) {
         long time = player.server.overworld().getGameTime();
         Inventory inventory = player.getInventory();

         for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && expired(stack, time)) {
               inventory.setItem(i, ItemStack.EMPTY);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onToss(ItemTossEvent event) {
      if (conjured(event.getEntity().getItem())) {
         event.getEntity().discard();
      }
   }

   @SubscribeEvent
   public static void onDrops(LivingDropsEvent event) {
      event.getDrops().removeIf(drop -> conjured(drop.getItem()));
   }

   @SubscribeEvent
   public static void onContainerClose(Close event) {
      for (Slot slot : event.getContainer().slots) {
         if (slot.container != event.getEntity().getInventory() && conjured(slot.getItem())) {
            slot.set(ItemStack.EMPTY);
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent event) {
      MinecraftServer server = event.getServer();
      LIGHTS.forEach((key, lights) -> {
         ServerLevel level = server.getLevel(key);
         lights.keySet().forEach(pos -> unlight(level, pos));
      });
      FOLLOWING.values().forEach(follow -> unlight(follow.level, follow.light));
      LIGHTS.clear();
      FOLLOWING.clear();
      ZONES.clear();
      SIGILS.clear();
      DAZED.clear();
      WARDS.clear();
      now = 0;
   }

   private record Daze(float chance, int until) {
   }

   private static final class Follow {
      private final LivingEntity entity;
      private final int until;
      private ServerLevel level;
      private BlockPos light;

      private Follow(LivingEntity entity, int until) {
         this.entity = entity;
         this.until = until;
      }
   }

   private record Sigil(ArtCaster.Cast cast, Vec3 center, int until) {
      private AABB trigger() {
         return new AABB(this.center.x - 0.8, this.center.y - 0.2, this.center.z - 0.8, this.center.x + 0.8, this.center.y + 0.6, this.center.z + 0.8);
      }
   }

   private static final class Zone {
      private final ArtCaster.Cast cast;
      private final Vec3 center;
      private final Vec3 axis;
      private final double radius;
      private final double width;
      private final double height;
      private final boolean wall;
      private final int until;
      private final UUID fx;
      private final Map<UUID, Integer> touched = new HashMap<>();

      private Zone(ArtCaster.Cast cast, Vec3 center, Vec3 axis, double radius, double width, double height, boolean wall, int until, UUID fx) {
         this.cast = cast;
         this.center = center;
         this.axis = axis;
         this.radius = radius;
         this.width = width;
         this.height = height;
         this.wall = wall;
         this.until = until;
         this.fx = fx;
      }

      private Vec3 normal() {
         return new Vec3(-this.axis.z, 0.0, this.axis.x);
      }

      private boolean contains(LivingEntity entity) {
         Vec3 relative = entity.position().add(0.0, entity.getBbHeight() / 2.0F, 0.0).subtract(this.center);
         Vec3 normal = this.normal();
         double along = relative.x * this.axis.x + relative.z * this.axis.z;
         double across = relative.x * normal.x + relative.z * normal.z;
         double half = entity.getBbWidth() / 2.0F;
         return Math.abs(along) <= this.width / 2.0 + half
            && Math.abs(across) <= 0.5 + half
            && relative.y >= -entity.getBbHeight() / 2.0F
            && relative.y <= this.height + entity.getBbHeight() / 2.0F;
      }

      private AABB bounds() {
         Vec3 corner = this.axis.scale(this.width / 2.0);
         return new AABB(this.center.subtract(corner), this.center.add(corner).add(0.0, this.height, 0.0)).inflate(1.5);
      }
   }
}
