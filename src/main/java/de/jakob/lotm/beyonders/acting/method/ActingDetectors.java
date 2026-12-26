package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.acting.method.trouble.TroubleInteractions;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.brewing.PlayerBrewedPotionEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.AnimalTameEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Added;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Remove;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Close;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.ItemCraftedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.neoforged.neoforge.event.level.BlockEvent.BreakEvent;
import net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class ActingDetectors {
   public static final String DEAD_SUBJECT_ITEM = "lotm_dead_subject_item";
   private static final Map<UUID, long[]> OPEN_CONTAINER = new ConcurrentHashMap<>();
   private static final Map<UUID, BlockPos> OPEN_POS = new ConcurrentHashMap<>();
   private static final Set<Block> STATIONS = Set.of(
      Blocks.CRAFTING_TABLE,
      Blocks.FURNACE,
      Blocks.SMOKER,
      Blocks.BLAST_FURNACE,
      Blocks.ANVIL,
      Blocks.CHIPPED_ANVIL,
      Blocks.DAMAGED_ANVIL,
      Blocks.SMITHING_TABLE,
      Blocks.GRINDSTONE,
      Blocks.STONECUTTER,
      Blocks.LOOM,
      Blocks.CARTOGRAPHY_TABLE,
      Blocks.FLETCHING_TABLE,
      Blocks.BREWING_STAND,
      Blocks.ENCHANTING_TABLE,
      Blocks.CAULDRON,
      Blocks.WATER_CAULDRON,
      Blocks.COMPOSTER,
      Blocks.LECTERN,
      Blocks.CAMPFIRE,
      Blocks.SOUL_CAMPFIRE
   );

   private ActingDetectors() {
   }

   private static boolean beyonder(Player p) {
      return p instanceof ServerPlayer && BeyonderData.isBeyonder(p);
   }

   public static void event(ServerPlayer p, String id, LivingEntity target) {
      ActingCtx ctx = new ActingCtx(p, "event");
      ctx.event = id;
      ctx.target = target;
      ctx.fight = FightTracker.currentOrLast(p);
      ActingEngine.fire(ctx);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onAbility(AbilityUsedEvent event) {
      if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer p && event.getAbility() != null && beyonder(p)) {
         String id = event.getAbility().getId();
         LivingEntity target = event.getAbilityTarget();
         if (target == null) {
            target = TroubleInteractions.lookedAt(p, 24.0);
         }

         DayLog.add(p, "abilities", 1.0F);
         DayLog.addSet(p, "ability_ids", id);

         for (String c : AbilityIndex.categories(id)) {
            DayLog.add(p, "cat_" + c, 1.0F);
         }

         if (target != null && Relations.isNpcSubject(target)) {
            DayLog.add(p, "abilities_on_subjects", 1.0F);
            if (id.contains("authority")) {
               DayLog.add(p, "authority_on_subjects", 1.0F);
            }

            DayLog.addSet(p, "settlements_touched", Places.settlementKey(p.serverLevel(), target.blockPosition()));
         }

         if (target == p || target == null && AbilityIndex.isOf(id, "visionary", -1)) {
            DayLog.add(p, "mind_self", AbilityIndex.isOf(id, "visionary", -1) ? 1.0F : 0.0F);
         }

         ActingCtx ctx = new ActingCtx(p, "ability");
         ctx.ability = id;
         ctx.target = target;
         ctx.fight = FightTracker.current(p);
         ctx.num(
            "affected",
            p.level()
               .getEntitiesOfClass(
                  LivingEntity.class, p.getBoundingBox().inflate(Math.max(4.0, event.getInteractionRadius())), e -> e != p && Relations.isNpcSubject(e)
               )
               .size()
         );
         if (target != null && target.isSleeping()) {
            ctx.tag("target_sleeping");
         }

         ActingEngine.fire(ctx);
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         st.misc.putLong("m_ability_" + id, p.level().getGameTime());
         st.misc.putLong("m_ability_any", p.level().getGameTime());
      }
   }

   @SubscribeEvent
   public static void onDeath(LivingDeathEvent event) {
      LivingEntity dead = event.getEntity();
      if (dead.level() instanceof ServerLevel level) {
         Entity var13 = event.getSource().getEntity();
         ServerPlayer p = null;
         String by = "self";
         if (var13 instanceof ServerPlayer sp) {
            p = sp;
         } else if (var13 != null) {
            UUID owner = Relations.ownerOf(var13);
            if (owner != null && level.getPlayerByUUID(owner) instanceof ServerPlayer sp) {
               p = sp;
               by = Relations.isMarionetteOf(var13, sp) ? "marionette" : (var13 instanceof TamableAnimal ? "beast" : "summon");
            }
         }

         if (Relations.isNpcSubject(dead)) {
            SpiritMessages.onSubjectDeath(level, dead);
         }

         if (p != null && beyonder(p) && dead != p) {
            ActingCtx ctx = new ActingCtx(p, "kill");
            ctx.target = dead;
            ctx.fight = FightTracker.currentOrLast(p);
            ctx.tag("by_" + by);
            if (!by.equals("self")) {
               ctx.tag("owned");
            }

            DamageSource src = event.getSource();
            if (src.is(DamageTypeTags.IS_FIRE)) {
               ctx.tag("fire");
            }

            if (src.is(DamageTypes.LIGHTNING_BOLT)) {
               ctx.tag("lightning");
            }

            if (src.getDirectEntity() instanceof Projectile) {
               ctx.tag("ranged");
            } else if (src.getDirectEntity() == p) {
               ctx.tag(p.getMainHandItem().isEmpty() ? "fists" : "melee");
            } else if (by.equals("self")) {
               ctx.tag("ability");
            }

            ItemStack hand = p.getMainHandItem();
            ctx.value("weapon", FightTracker.isWeapon(hand) ? weaponKey(hand) : (hand.isEmpty() ? "fist" : "other"));
            ctx.value("time", String.valueOf(Places.timeOfDay(level) / 1000L));
            long now = level.getGameTime();
            CompoundTag pd = dead.getPersistentData();
            if (pd.contains("lotm_hit_subject_t") && now - pd.getLong("lotm_hit_subject_t") <= 200L) {
               ctx.tag("avenged");
            }

            if (pd.getInt("lotm_subject_hits") == 1) {
               ctx.tag("first_hit_only");
            }

            if (pd.contains("lotm_hit_player_t")
               && now - pd.getLong("lotm_hit_player_t") <= 600L
               && p.getUUID().equals(pd.hasUUID("lotm_hit_player") ? pd.getUUID("lotm_hit_player") : null)) {
               ctx.tag("hit_me");
            }

            if (pd.contains("lotm_targeted_me_t") && now - pd.getLong("lotm_targeted_me_t") <= 1200L) {
               ctx.tag("hunted_me");
            }

            if (dead instanceof Mob m
               && m.getTarget() != null
               && m.getTarget() != p
               && (Relations.isNpcSubject(m.getTarget()) || Relations.isAlly(m.getTarget(), p))) {
               ctx.tag("defending");
            }

            if (dead.getHealth() <= 0.0F && dead.getMaxHealth() > 0.0F && pd.getFloat("lotm_low_flee") > 0.0F) {
               ctx.tag("fleeing");
            }

            if (pd.getBoolean("lotm_provoked_" + p.getStringUUID())) {
               ctx.tag("provoked");
            }

            ActingEngine.fire(ctx);
            DayLog.add(p, "kills_total", 1.0F);
            if (Forms.transformed(p)) {
               DayLog.add(p, "kills_transformed", 1.0F);
            }

            if (by.equals("self")) {
               DayLog.add(p, "kills_self", 1.0F);
            }

            if (Places.inSettlement(level, dead.blockPosition())) {
               DayLog.add(p, "kills_in_settlement", 1.0F);
            }
         }
      }
   }

   private static String weaponKey(ItemStack s) {
      String path = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();

      for (String w : new String[]{"sword", "axe", "trident", "crossbow", "bow"}) {
         if (path.contains(w)) {
            return w;
         }
      }

      return path;
   }

   @SubscribeEvent
   public static void onDrops(LivingDropsEvent event) {
      if (Relations.isNpcSubject(event.getEntity())) {
         for (ItemEntity ie : event.getDrops()) {
            ItemStack stack = ie.getItem();
            CompoundTag tag = ((CustomData)stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)).copyTag();
            tag.putUUID("lotm_dead_subject_item", event.getEntity().getUUID());
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
         }
      }
   }

   @SubscribeEvent
   public static void onDamage(Post event) {
      LivingEntity victim = event.getEntity();
      if (victim.level() instanceof ServerLevel level) {
         Entity var10 = event.getSource().getEntity();
         long now = level.getGameTime();
         if (var10 instanceof ServerPlayer sp && Relations.isNpcSubject(victim) && beyonder(sp) && event.getSource().getDirectEntity() == sp) {
            ActingCtx ctx = new ActingCtx(sp, "event");
            ctx.event = "hit_subject";
            ctx.target = victim;
            if (level.isNight()) {
               ctx.tag("night");
            }

            if (victim.isAlive()) {
               ctx.tag("survived");
            }

            ActingEngine.fire(ctx);
         }

         if (var10 instanceof LivingEntity la && la != victim) {
            if (Relations.isNpcSubject(victim) || victim instanceof Player) {
               la.getPersistentData().putLong("lotm_hit_subject_t", now);
               if (Relations.isNpcSubject(victim)) {
                  la.getPersistentData().putInt("lotm_subject_hits", la.getPersistentData().getInt("lotm_subject_hits") + 1);
               }
            }

            if (victim instanceof ServerPlayer vp) {
               la.getPersistentData().putLong("lotm_hit_player_t", now);
               la.getPersistentData().putUUID("lotm_hit_player", vp.getUUID());
               vp.getPersistentData().putLong("lotm_last_hit_t", now);
               if (la instanceof Mob m
                  && m.getTarget() != null
                  && m.getTarget() != vp
                  && (Relations.isNpcSubject(m.getTarget()) || Relations.isAlly(m.getTarget(), vp))
                  && beyonder(vp)) {
                  DayLog.add(vp, "took_for_others", event.getNewDamage());
                  ActingCtx ctxx = new ActingCtx(vp, "event");
                  ctxx.event = "took_hit_for";
                  ctxx.target = m.getTarget();
                  ctxx.num("amount", event.getNewDamage());
                  ctxx.fight = FightTracker.current(vp);
                  ActingEngine.fire(ctxx);
               }
            }
         }

         if (var10 instanceof ServerPlayer dp && victim != dp) {
            ((ActingState)dp.getData(ModAttachments.ACTING_STATE)).misc.putLong("m_dealt_damage", now);
         }

         if (var10 instanceof ServerPlayer p
            && event.getSource().getDirectEntity() == p
            && beyonder(p)
            && now - p.getPersistentData().getLong("lotm_last_hit_t") <= 100L) {
            ActingCtx ctxx = new ActingCtx(p, "event");
            ctxx.event = "revenge_hit";
            ctxx.target = victim;
            ctxx.fight = FightTracker.current(p);
            ActingEngine.fire(ctxx);
         }

         if (victim instanceof ServerPlayer vpx && beyonder(vpx) && vpx.isAlive() && vpx.getHealth() <= 1.0F && event.getNewDamage() >= 4.0F) {
            event(vpx, "survived_killing_blow", var10 instanceof LivingEntity la2 ? la2 : null);
         }

         if (victim.getHealth() < victim.getMaxHealth() * 0.2F) {
            victim.getPersistentData().putFloat("lotm_low_flee", 1.0F);
         }
      }
   }

   @SubscribeEvent
   public static void onHeal(LivingHealEvent event) {
      LivingEntity e = event.getEntity();
      if (!(e instanceof Player) && e.level() instanceof ServerLevel) {
         for (ServerPlayer p : ((ServerLevel)e.level()).players()) {
            if (!(p.distanceToSqr(e) > 256.0) && beyonder(p)) {
               long last = ((ActingState)p.getData(ModAttachments.ACTING_STATE)).misc.getLong("m_ability_any");
               if (e.level().getGameTime() - last <= 20L && (Relations.isAlly(e, p) || Relations.isNpcSubject(e) || e instanceof Animal)) {
                  ActingCtx ctx = new ActingCtx(p, "event");
                  ctx.event = "heal_other";
                  ctx.target = e;
                  ctx.num("health", e.getHealth() / e.getMaxHealth());
                  ctx.fight = FightTracker.current(p);
                  ActingEngine.fire(ctx);
                  DayLog.addSet(p, "healed", e.getUUID().toString());
                  return;
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRightClickBlock(RightClickBlock event) {
      if (event.getEntity() instanceof ServerPlayer p && beyonder(p)) {
         BlockPos pos = event.getPos();
         BlockState state = p.level().getBlockState(pos);
         if (STATIONS.contains(state.getBlock())) {
            String station = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().replace("chipped_", "").replace("damaged_", "").replace("water_", "");
            DayLog.addSet(p, "stations", station);
            ActingCtx ctx = new ActingCtx(p, "event");
            ctx.event = "station";
            ctx.value("station", station);
            ctx.num("stations_today", DayLog.set(p, "stations").size());
            ActingEngine.fire(ctx);
         }

         BlockEntity be = p.level().getBlockEntity(pos);
         if (be instanceof Container c) {
            OPEN_POS.put(p.getUUID(), pos.immutable());
            OPEN_CONTAINER.put(p.getUUID(), new long[]{count(c), p.level().getGameTime()});
         }

         if (be instanceof Container
            && ((ActingState)p.getData(ModAttachments.ACTING_STATE)).miscSet("placed_containers").contains(pos.toShortString() + "@" + Places.dimension(p))
            && pos.getY() < p.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - 1) {
            event(p, "open_buried_own", null);
         }

         if (be instanceof RandomizableContainerBlockEntity rc && rc.getPersistentData().getBoolean("lotm_acting_cache")) {
            LuckCaches.opened(p, rc, pos);
         }
      }
   }

   private static long count(Container c) {
      long n = 0L;

      for (int i = 0; i < c.getContainerSize(); i++) {
         n += c.getItem(i).getCount();
      }

      return n;
   }

   @SubscribeEvent
   public static void onClose(Close event) {
      if (!(event.getEntity() instanceof ServerPlayer p)) return;
      BlockPos pos = OPEN_POS.remove(p.getUUID());
      long[] before = OPEN_CONTAINER.remove(p.getUUID());
      if (pos == null || before == null || p.level().getGameTime() - before[1] > 12000L) return;
      if (!(p.level().getBlockEntity(pos) instanceof Container c)) return;
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      String key = pos.toShortString() + "@" + Places.dimension(p);
      long after = count(c);
      if (after < before[0] && !st.miscSet("placed_containers").contains(key)) {
         ActingCtx ctx = new ActingCtx(p, "event");
         ctx.event = "loot";
         ctx.num("taken", (float)(before[0] - after));
         ctx.value("structure", Places.structureAt(p.serverLevel(), pos));
         if (Places.inSettlement(p.serverLevel(), pos)) {
            ctx.tag("settlement");
         }

         if (!Places.structureAt(p.serverLevel(), pos).isEmpty()) {
            ctx.tag("structure");
         }

         int near = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16.0), Relations::isNpcSubject).size();
         ctx.num("subjects_near", near);
         if (!SeenTracker.seenByAnySubjectSince(p, p.level().getGameTime() - 40L)) {
            ctx.tag("unseen");
         }

         if (p.level()
               .getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32.0), e -> e instanceof BeyonderNPCEntity npc && npc.isHostile())
               .size()
            > 0) {
            ctx.tag("hostile_camp");
         }

         ctx.fight = FightTracker.currentOrLast(p);
         ActingEngine.fire(ctx);
         st.misc.putLong("m_looted", p.level().getGameTime());
         st.misc.put("loot_pos", NbtUtils.writeBlockPos(pos));
      }

      if (after > before[0] && st.miscSet("placed_containers").contains(key)) {
         int surface = p.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
         boolean buried = pos.getY() < surface - 1;
         boolean deadItems = false;

         for (int i = 0; i < c.getContainerSize(); i++) {
            CustomData d = (CustomData)c.getItem(i).get(DataComponents.CUSTOM_DATA);
            if (d != null && d.copyTag().hasUUID("lotm_dead_subject_item")) {
               deadItems = true;
            }
         }

         if (buried) {
            ActingCtx ctx = new ActingCtx(p, "event");
            ctx.event = deadItems ? "bury_dead_items" : "bury_items";
            ActingEngine.fire(ctx);
         }
      }
   }

   @SubscribeEvent
   public static void onPlace(EntityPlaceEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         BlockState var4 = event.getPlacedBlock();
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         DayLog.add(p, "placed_blocks", 1.0F);
         if (p.level().getBlockEntity(event.getPos()) instanceof Container || var4.is(Blocks.CHEST) || var4.is(Blocks.BARREL)) {
            capAdd(st, "placed_containers", event.getPos().toShortString() + "@" + Places.dimension(p), 256);
         }

         if (var4.getBlock() instanceof CropBlock || var4.is(BlockTags.SAPLINGS) || var4.is(Blocks.MELON_STEM) || var4.is(Blocks.PUMPKIN_STEM)) {
            capAdd(st, "planted", event.getPos().toShortString(), 1024);
         }
      }
   }

   private static void capAdd(ActingState st, String key, String value, int cap) {
      ListTag list = st.misc.getList(key, 8);

      for (int i = 0; i < list.size(); i++) {
         if (list.getString(i).equals(value)) {
            return;
         }
      }

      list.add(StringTag.valueOf(value));

      while (list.size() > cap) {
         list.remove(0);
      }

      st.misc.put(key, list);
   }

   @SubscribeEvent
   public static void onBreak(BreakEvent event) {
      if (event.getPlayer() instanceof ServerPlayer p && beyonder(p)) {
         BlockState state = event.getState();
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state) && st.miscSet("planted").contains(event.getPos().toShortString())) {
            st.miscAdd("grown_items", BuiltInRegistries.ITEM.getKey(crop.asItem()).toString());

            for (ItemStack drop : Block.getDrops(state, p.serverLevel(), event.getPos(), null)) {
               st.miscAdd("grown_items", BuiltInRegistries.ITEM.getKey(drop.getItem()).toString());
            }

            DayLog.add(p, "harvested_own", 1.0F);
            ActingCtx ctx = new ActingCtx(p, "event");
            ctx.event = "harvest_own";
            ctx.num("today", DayLog.get(p, "harvested_own"));
            ActingEngine.fire(ctx);
         }

         if (state.is(Blocks.SPAWNER) || state.is(Blocks.TRIAL_SPAWNER)) {
            boolean clean = p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16.0), m -> m instanceof Enemy).isEmpty();
            ActingCtx ctx = new ActingCtx(p, "event");
            ctx.event = "spawner_destroyed";
            if (clean) {
               ctx.tag("clean");
            }

            ctx.value("structure", Places.structureAt(p.serverLevel(), event.getPos()));
            ActingEngine.fire(ctx);
         }
      }
   }

   @SubscribeEvent
   public static void onCraft(ItemCraftedEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && beyonder(p)) {
         String id = BuiltInRegistries.ITEM.getKey(event.getCrafting().getItem()).toString();
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         st.miscAdd("crafted_items", id);
         DayLog.addSet(p, "crafted_today", id);
         ActingCtx ctx = new ActingCtx(p, "event");
         ctx.event = "craft";
         ctx.value("item", id);
         ctx.num("distinct_today", DayLog.set(p, "crafted_today").size());
         if (event.getCrafting().getItem() instanceof ArmorItem || FightTracker.isWeapon(event.getCrafting()) || event.getCrafting().isDamageableItem()) {
            ctx.tag("equipment");
         }

         if (!id.startsWith("minecraft:")) {
            ctx.tag("mod_item");
         }

         if (event.getCrafting().is(Items.FLOWER_POT) || event.getCrafting().is(Items.PAINTING) || event.getCrafting().is(ItemTags.BANNERS)) {
            ctx.tag("useless");
         }

         ActingEngine.fire(ctx);
      }
   }

   @SubscribeEvent
   public static void onBrew(PlayerBrewedPotionEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && beyonder(p)) {
         ItemStack stack = event.getStack();
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         st.miscAdd("brewed_items", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
         PotionContents contents = (PotionContents)stack.get(DataComponents.POTION_CONTENTS);
         String potion = contents != null && contents.potion().isPresent() ? ((Holder)contents.potion().get()).getRegisteredName() : "";
         ActingCtx ctx = new ActingCtx(p, "event");
         ctx.event = "brew";
         ctx.value("potion", potion);
         if (potion.contains("long_") || potion.contains("strong_") || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) {
            ctx.tag("complex");
         }

         if (potion.contains("healing") || potion.contains("regeneration")) {
            ctx.tag("healing");
         }

         if (potion.contains("poison") || potion.contains("harming") || potion.contains("weakness")) {
            ctx.tag("poison");
            st.misc.putLong("poison_brewed_day", Places.day(p.serverLevel()));
         }

         ActingEngine.fire(ctx);
      }
   }

   @SubscribeEvent
   public static void onEat(Finish event) {
      if (event.getEntity() instanceof ServerPlayer p && beyonder(p)) {
         ItemStack item = event.getItem();
         if (item.has(DataComponents.FOOD)) {
            ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
            String id = BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
            long now = p.level().getGameTime();
            DayLog.add(p, "ate", 1.0F);
            ListTag list = st.misc.getList("recent_food", 10);
            CompoundTag entry = new CompoundTag();
            entry.putString("id", id);
            entry.putLong("t", now);
            list.add(entry);
            Set<String> distinct = new HashSet<>();
            ListTag keep = new ListTag();

            for (int i = 0; i < list.size(); i++) {
               CompoundTag e = list.getCompound(i);
               if (now - e.getLong("t") <= 1200L) {
                  keep.add(e);
                  distinct.add(e.getString("id"));
               }
            }

            st.misc.put("recent_food", keep);
            ActingCtx ctx = new ActingCtx(p, "event");
            ctx.event = "eat";
            ctx.value("item", id);
            ctx.num("feast", distinct.size());
            if (st.miscSet("cooked").contains(id)) {
               ctx.tag("cooked");
            }

            if (st.miscSet("grown_items").contains(id)) {
               ctx.tag("grown");
            }

            if (item.is(Items.GOLDEN_APPLE) || item.is(Items.ENCHANTED_GOLDEN_APPLE) || item.is(Items.GOLDEN_CARROT) || item.is(Items.CAKE)) {
               ctx.tag("rare");
            }

            if (now - st.misc.getLong("m_starved") <= 24000L) {
               ctx.tag("after_fast");
            }

            ActingEngine.fire(ctx);
         }
      }
   }

   @SubscribeEvent
   public static void onToss(ItemTossEvent event) {
      if (event.getPlayer() instanceof ServerPlayer p && beyonder(p)) {
         ItemEntity ie = event.getEntity();
         LivingEntity near = null;
         Iterator stack = p.level()
            .getEntitiesOfClass(LivingEntity.class, ie.getBoundingBox().inflate(3.0), e -> e != p && (Relations.isAlly(e, p) || Relations.isNpcSubject(e)))
            .iterator();
         if (stack.hasNext()) {
            LivingEntity e = (LivingEntity)stack.next();
            near = e;
         }

         if (near != null) {
            ItemStack stackx = ie.getItem();
            ActingCtx ctx = new ActingCtx(p, "event");
            ctx.event = "gift";
            ctx.target = near;
            ctx.value("item", BuiltInRegistries.ITEM.getKey(stackx.getItem()).toString());
            if (stackx.is(Items.GOLDEN_APPLE) || stackx.is(Items.ENCHANTED_GOLDEN_APPLE) || stackx.is(Items.GOLDEN_CARROT) || stackx.is(Items.CAKE)) {
               ctx.tag("rare_food");
            }

            if (stackx.has(DataComponents.FOOD)) {
               ctx.tag("food");
            }

            ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
            String id = BuiltInRegistries.ITEM.getKey(stackx.getItem()).toString();
            if (st.miscSet("brewed_items").contains(id)) {
               ctx.tag("brewed");
            }

            if (st.miscSet("crafted_items").contains(id)) {
               ctx.tag("crafted");
            }

            if (st.miscSet("grown_items").contains(id)) {
               ctx.tag("grown");
            }

            if (stackx.is(Items.WRITTEN_BOOK)) {
               WrittenBookContent content = (WrittenBookContent)stackx.get(DataComponents.WRITTEN_BOOK_CONTENT);
               if (content != null && content.author().equals(p.getGameProfile().getName())) {
                  ctx.tag("signed_book");
               }
            }

            long now = p.level().getGameTime();
            if (stackx.has(DataComponents.FOOD) && Relations.isNpcSubject(near)) {
               DayLog.addSet(p, "fed_subjects_" + now / 1200L, near.getUUID().toString());
               ctx.num("fed_recent", DayLog.set(p, "fed_subjects_" + now / 1200L).size());
            }

            ActingEngine.fire(ctx);
         }
      }
   }

   @SubscribeEvent
   public static void onPickup(net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent.Post event) {
      if (event.getPlayer() instanceof ServerPlayer p && beyonder(p)) {
         ItemStack stack = event.getOriginalStack();
         CustomData d = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
         if (d != null && d.copyTag().hasUUID("lotm_dead_subject_item")) {
            event(p, "keep_dead_item", null);
         }

         if (stack.is(Items.BONE) || stack.is(Items.ROTTEN_FLESH)) {
            long now = p.level().getGameTime();
            if (now - ((ActingState)p.getData(ModAttachments.ACTING_STATE)).misc.getLong("m_kill_undead") <= 600L) {
               event(p, "collect_corpse", null);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTrade(TradeWithVillagerEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && beyonder(p)) {
         MerchantOffer offer = event.getMerchantOffer();
         ActingCtx ctx = new ActingCtx(p, "event");
         ctx.event = "trade";
         ctx.target = event.getAbstractVillager();
         if (offer.getCostA().getCount() < offer.getBaseCostA().getCount()) {
            ctx.tag("discount");
         }

         if (offer.getCostA().getCount() == offer.getBaseCostA().getCount() && offer.getSpecialPriceDiff() == 0 && offer.getDemand() <= 0) {
            ctx.tag("exact");
         }

         if (SeenTracker.disguised(p)) {
            ctx.tag("disguised");
         }

         ActingEngine.fire(ctx);
         DayLog.add(p, "trades", 1.0F);
         DayLog.addSet(p, "traded_with", event.getAbstractVillager().getUUID().toString());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onInteractEntity(EntityInteract event) {
      if (!(event.getEntity() instanceof ServerPlayer p) || event.getHand() != InteractionHand.MAIN_HAND || !beyonder(p)) return;
      if (!(event.getTarget() instanceof LivingEntity target)) return;
      if (Relations.isNpcSubject(target)) {
         ActingCtx ctx = new ActingCtx(p, "event");
         ctx.event = "talk";
         ctx.target = target;
         if (SeenTracker.disguised(p)) {
            ctx.tag("disguised");
            DayLog.addSet(p, "talked_disguised", target.getUUID().toString());
            ((ActingState)p.getData(ModAttachments.ACTING_STATE))
               .miscAdd("disguise_talks_" + StateTracker.ticks(p, "disguised") / 24000, target.getUUID().toString());
            ctx.num("disguised_talks", DayLog.set(p, "talked_disguised").size());
         }

         if (Relations.wasHelpedBy(target, p)) {
            ctx.tag("helped");
         }

         ActingEngine.fire(ctx);
      }

      if (p.isShiftKeyDown() && p.getMainHandItem().isEmpty() && !Relations.isNpcSubject(target)) {
         boolean tamed = target instanceof TamableAnimal ta && ta.isTame() && p.getUUID().equals(ta.getOwnerUUID());
         boolean owned = !tamed && p.getUUID().equals(Relations.ownerOf(target));
         if (tamed || owned) {
            ActingCtx ctx = new ActingCtx(p, "event");
            ctx.event = "release_owned";
            ctx.target = target;
            ctx.tag(tamed ? "tamed" : "owned");
            if (target.getMaxHealth() >= p.getMaxHealth() * 2.0F || Relations.isStronger(target, p)) {
               ctx.tag("strong");
            }

            ActingEngine.fire(ctx);
            if (tamed && target instanceof TamableAnimal ta) {
               ta.setTame(false, true);
               ta.setOwnerUUID(null);
               ta.setOrderedToSit(false);
            } else {
               target.discard();
            }

            AbilityUtil.sendActionBar(p, Component.translatableWithFallback("lotmcraft.msg.acting_detectors.you_let_it_go", "You let it go.").withStyle(ChatFormatting.GRAY));
            event.setCanceled(true);
            return;
         }
      }

      Bribes.onInteract(p, target, event);
      SpecialTaming.onInteract(p, target, event);
      SpiritMessages.onInteract(p, target);
   }

   @SubscribeEvent
   public static void onUseItem(RightClickItem event) {
      if (event.getEntity() instanceof ServerPlayer p && beyonder(p)) {
         ItemStack s = event.getItemStack();
         if (s.is(Items.SPLASH_POTION) || s.is(Items.LINGERING_POTION)) {
            ((ActingState)p.getData(ModAttachments.ACTING_STATE)).misc.putLong("m_potion_thrown", p.level().getGameTime());
         }
      }
   }

   @SubscribeEvent
   public static void onTame(AnimalTameEvent event) {
      if (event.getTamer() instanceof ServerPlayer p && beyonder(p)) {
         event(p, "tame", event.getAnimal());
      }
   }

   @SubscribeEvent
   public static void onFish(ItemFishedEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && beyonder(p)) {
         event(p, "fish", null);
      }
   }

   @SubscribeEvent
   public static void onEffectAdded(Added event) {
      if (!(event.getEntity() instanceof ServerPlayer p) || !beyonder(p)) return;
      if (((MobEffect)event.getEffectInstance().getEffect().value()).getCategory() != MobEffectCategory.HARMFUL) return;
      if (!(event.getEffectSource() instanceof LivingEntity src) || src == p) return;
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      if (p.level().getGameTime() - st.misc.getLong("m_controlled") < 200L) return;
      st.misc.putLong("m_controlled", p.level().getGameTime());
      event(p, "controlled", src);
   }

   @SubscribeEvent
   public static void onEffectRemoved(Remove event) {
      if (!(event.getEntity() instanceof ServerPlayer p) || !beyonder(p) || event.getEffectInstance() == null) return;
      if (((MobEffect)event.getEffectInstance().getEffect().value()).getCategory() != MobEffectCategory.HARMFUL) return;
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      long now = p.level().getGameTime();
      if (!st.misc.contains("m_controlled") || now - st.misc.getLong("m_controlled") > 200L) return;
      st.misc.putLong("m_broke_free", now);
      event(p, "broke_free", null);
   }

   @SubscribeEvent
   public static void onBaby(BabyEntitySpawnEvent event) {
      if (event.getCausedByPlayer() instanceof ServerPlayer p && beyonder(p)) {
         ActingCtx ctx = new ActingCtx(p, "event");
         ctx.event = "breed";
         ctx.target = event.getChild();
         if (event.getChild() != null && !event.getChild().getType().builtInRegistryHolder().key().location().getNamespace().equals("minecraft")) {
            ctx.tag("rare");
         }

         if (event.getChild() instanceof AbstractHorse || event.getChild() instanceof Panda || event.getChild() instanceof Axolotl) {
            ctx.tag("variant");
         }

         ActingEngine.fire(ctx);
      }

      if (event.getChild() instanceof AbstractVillager v && v.level() instanceof ServerLevel level) {
         for (ServerPlayer p : level.players()) {
            if (p.distanceTo(v) <= 64.0F && beyonder(p)) {
               DayLog.add(p, "settlement_births", 1.0F);
               event(p, "settlement_birth", v);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
      if (event.getEntity() instanceof ServerPlayer p && beyonder(p)) {
         ServerLevel level = p.serverLevel();
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         if (p.getFoodData().getFoodLevel() <= 0) {
            st.misc.putLong("m_starved", level.getGameTime());
         }

         if (p.tickCount % 100 == 13) {
            long here = p.blockPosition().asLong();
            boolean moved = !st.misc.contains("last_structure_pos") || st.misc.getLong("last_structure_pos") != here;
            String structure = moved ? Places.structureAt(level, p.blockPosition()) : st.misc.getString("last_structure");
            st.misc.putLong("last_structure_pos", here);
            ActingCtx ctx = new ActingCtx(p, "event");
            ctx.event = "visit";
            ctx.value("structure", structure);
            String last = st.misc.getString("last_structure");
            if (!structure.isEmpty() && !structure.equals(last)) {
               ctx.tag("entered_structure");
            }

            st.misc.putString("last_structure", structure);
            ActingEngine.fire(ctx);
         }

         if (p.tickCount % 20 == 5) {
            Studies.tick(p);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onTarget(LivingChangeTargetEvent event) {
      if (event.isCanceled() || !(event.getEntity() instanceof Mob m) || m.level().isClientSide) return;
      if (!(event.getNewAboutToBeSetTarget() instanceof ServerPlayer p) || !beyonder(p)) return;
      if (!m.getPersistentData().contains("lotm_targeted_me_t")) {
         m.getPersistentData().putLong("lotm_targeted_me_t", m.level().getGameTime());
      }
   }

   static void onWake(ServerPlayer p, boolean ownBed) {
      if (beyonder(p)) {
         ActingCtx ctx = new ActingCtx(p, "event");
         ctx.event = "wake";
         if (ownBed) {
            ctx.tag("own_bed");
         }

         if (StateTracker.company(p, 16.0, false) > 0) {
            ctx.tag("company");
         }

         ActingEngine.fire(ctx);
      }
   }

   @SubscribeEvent
   public static void onUndeadKill(LivingDeathEvent event) {
      if (event.getSource().getEntity() instanceof ServerPlayer p && event.getEntity().getType().is(EntityTypeTags.UNDEAD)) {
         ((ActingState)p.getData(ModAttachments.ACTING_STATE)).misc.putLong("m_kill_undead", p.level().getGameTime());
      }
   }
}
