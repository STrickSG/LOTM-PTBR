package de.jakob.lotm.beyonders.acting.method.trouble;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.acting.method.ActingCtx;
import de.jakob.lotm.beyonders.acting.method.ActingEngine;
import de.jakob.lotm.beyonders.acting.method.DayLog;
import de.jakob.lotm.beyonders.acting.method.Places;
import de.jakob.lotm.beyonders.acting.method.Relations;
import de.jakob.lotm.gamerule.ModGameRules;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.TroubleMarkerPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.StartTracking;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class TroubleManager {
   public static final String LOST_TAG = "lotm_lost_of";
   public static final String THREAT_TAG = "lotm_threat_of";
   public static final String SHAKEN_TAG = "lotm_shaken_until";
   public static final String DISPUTE_TAG = "lotm_dispute_with";
   static final Map<UUID, LivingEntity> ACTIVE = new ConcurrentHashMap<>();
   private static final Item[] LOST_ITEMS = new Item[]{
      Items.EMERALD, Items.CLOCK, Items.COMPASS, Items.BOOK, Items.GOLD_INGOT, Items.AMETHYST_SHARD, Items.NAME_TAG, Items.SPYGLASS, Items.LEAD, Items.BELL
   };
   private static final Item[][] WANTS = new Item[][]{
      {Items.DIAMOND, Items.EMERALD},
      {Items.GOLDEN_APPLE, Items.APPLE},
      {Items.CAKE, Items.BREAD},
      {Items.BOOK, Items.PAPER},
      {Items.IRON_INGOT, Items.COPPER_INGOT},
      {Items.GOLDEN_CARROT, Items.CARROT},
      {Items.PUMPKIN_PIE, Items.PUMPKIN},
      {Items.BREAD, Items.WHEAT},
      {Items.BAKED_POTATO, Items.POTATO},
      {Items.COOKED_BEEF, Items.BEEF},
      {Items.LANTERN, Items.TORCH},
      {Items.SHIELD, Items.STICK}
   };
   public static final Item[] CURES = new Item[]{
      Items.GOLDEN_APPLE, Items.MILK_BUCKET, Items.HONEY_BOTTLE, Items.GLISTERING_MELON_SLICE, Items.POTION, Items.SPLASH_POTION
   };

   private TroubleManager() {
   }

   public static Trouble of(LivingEntity e) {
      if (e != null && e.hasData(ModAttachments.TROUBLE)) {
         Trouble t = ((TroubleHolder)e.getData(ModAttachments.TROUBLE)).trouble;
         return t != null && t.active() ? t : null;
      } else {
         return null;
      }
   }

   public static List<LivingEntity> activeNear(ServerLevel level, Vec3 pos, double r) {
      List<LivingEntity> out = new ArrayList<>();

      for (LivingEntity e : ACTIVE.values()) {
         if (e.level() == level && e.isAlive() && e.position().distanceTo(pos) <= r && of(e) != null) {
            out.add(e);
         }
      }

      return out;
   }

   public static LivingEntity disputeOwner(ServerLevel level, LivingEntity e) {
      return e.getPersistentData().hasUUID("lotm_dispute_with")
            && level.getEntity(e.getPersistentData().getUUID("lotm_dispute_with")) instanceof LivingEntity le
         ? le
         : e;
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 400 != 37) {
         return;
      }
      ServerLevel level = p.serverLevel();
      if (!level.getGameRules().getBoolean(ModGameRules.ACTING_TROUBLES) || !BeyonderData.isBeyonder(p)) {
         return;
      }
      if (activeNear(level, p.position(), 64.0).size() >= 3) {
         return;
      }
      if (p.getRandom().nextFloat() > 0.3F) {
         return;
      }
      List<LivingEntity> candidates = level.getEntitiesOfClass(
         LivingEntity.class,
         p.getBoundingBox().inflate(48.0),
         e -> {
            if (Relations.isNpcSubject(e) && !e.isBaby() && of(e) == null) {
               return e.getPersistentData().hasUUID("lotm_dispute_with")
                  ? false
                  : ((TroubleHolder)e.getData(ModAttachments.TROUBLE)).cooldownUntil <= level.getGameTime();
            } else {
               return false;
            }
         }
      );
      if (!candidates.isEmpty()) {
         LivingEntity subject = candidates.get(p.getRandom().nextInt(candidates.size()));
         Trouble.Type[] types = Trouble.Type.values();

         for (int tries = 0; tries < 4; tries++) {
            Trouble.Type type = types[p.getRandom().nextInt(types.length)];
            if (create(level, subject, type)) {
               return;
            }
         }
      }
   }

   public static boolean create(ServerLevel level, LivingEntity subject, Trouble.Type type) {
      long now = level.getGameTime();
      Trouble t = new Trouble();
      t.type = type;
      t.created = now;
      t.deadline = now + 24000L + level.random.nextInt(24000);
      t.selfResolve = level.random.nextFloat() < 0.4F;
      t.settlement = Places.settlementKey(level, subject.blockPosition());
      switch (type) {
         case LOST -> {
            t.item = new ItemStack(LOST_ITEMS[level.random.nextInt(LOST_ITEMS.length)]);
            BlockPos hide = hidingSpot(level, subject.blockPosition(), 16, 40);
            if (hide == null) {
               return false;
            }

            boolean bury = level.random.nextBoolean() && level.getBlockState(hide.below(2)).isSolid();
            BlockPos chestPos = bury ? hide.below(2) : hide;
            level.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), 3);
            if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
               ItemStack stack = t.item.copy();
               CompoundTag tag = new CompoundTag();
               tag.putUUID("lotm_lost_of", subject.getUUID());
               stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
               chest.setItem(level.random.nextInt(27), stack);
            } else {
               return false;
            }
            t.answerPos = chestPos;
            t.info.putBoolean("buried", bury);
         }
         case THREATENED -> {
            long tod = level.getDayTime() % 24000L;
            long until = tod < 13000L ? 13000L - tod + level.random.nextInt(4000) : 200 + level.random.nextInt(1200);
            t.threatAt = now + until;
            long dayTimeAt = (level.getDayTime() + until) % 24000L;
            t.deadline = t.threatAt + (24000L - dayTimeAt) + 500L;
            BlockPos from = hidingSpot(level, subject.blockPosition(), 20, 28);
            if (from == null) {
               return false;
            }

            t.answerPos = from;
            t.info.putString("mob", level.random.nextBoolean() ? "zombie" : "pillager");
            t.info.putInt("count", 3 + level.random.nextInt(3));
         }
         case SICK -> {
            subject.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, -1, 1));
            subject.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, -1, 0));
            t.item = new ItemStack(CURES[level.random.nextInt(4)]);
            t.answerPos = subject.blockPosition();
         }
         case WANTING -> {
            Item[] want = WANTS[level.random.nextInt(WANTS.length)];
            t.item = new ItemStack(want[0]);
            t.info.putString("lower", BuiltInRegistries.ITEM.getKey(want[1]).toString());
            t.info.putBoolean("food", t.item.has(DataComponents.FOOD) || t.item.is(Items.CAKE));
            t.answerPos = subject.blockPosition();
         }
         case STRANDED -> {
            if (!(subject instanceof Villager)) {
               return false;
            }

            BlockPos home = Places.settlementCenter(level, subject.blockPosition()).orElse(null);
            if (home == null) {
               return false;
            }

            BlockPos away = hidingSpot(level, home, 60, 90);
            if (away == null) {
               return false;
            }

            subject.teleportTo(away.getX() + 0.5, away.getY(), away.getZ() + 0.5);
            t.answerPos = home;
         }
         case DISPUTE -> {
            List<Villager> others = level.getEntitiesOfClass(
               Villager.class,
               subject.getBoundingBox().inflate(12.0),
               v -> v != subject && !v.isBaby() && of(v) == null && !v.getPersistentData().hasUUID("lotm_dispute_with")
            );
            if (others.isEmpty() || !(subject instanceof Villager)) {
               return false;
            }

            Villager partner = others.get(level.random.nextInt(others.size()));
            t.partner = partner.getUUID();
            partner.getPersistentData().putUUID("lotm_dispute_with", subject.getUUID());
            t.info.putString("strong", level.random.nextBoolean() ? "subject" : "partner");
            t.info.putString("weak", level.random.nextBoolean() ? "subject" : "partner");
            t.answerPos = subject.blockPosition();
            setMarker(partner, Trouble.Type.DISPUTE.ordinal());
         }
      }

      TroubleHolder h = (TroubleHolder)subject.getData(ModAttachments.TROUBLE);
      h.trouble = t;
      ACTIVE.put(subject.getUUID(), subject);
      setMarker(subject, type.ordinal());
      return true;
   }

   public static void questCompleted(ServerPlayer p, LivingEntity giver) {
      Trouble t = new Trouble();
      t.type = Trouble.Type.WANTING;
      t.created = p.level().getGameTime() - 1L;
      t.touch(p.getUUID(), "quest", p.level().getGameTime());
      t.state = Trouble.State.SUCCESS;
      t.info.putBoolean("quest", true);
      fireResolved(p.serverLevel(), giver, t);
   }

   private static BlockPos hidingSpot(ServerLevel level, BlockPos around, int min, int max) {
      for (int i = 0; i < 12; i++) {
         double a = level.random.nextDouble() * Math.PI * 2.0;
         int d = min + level.random.nextInt(Math.max(1, max - min));
         int x = around.getX() + (int)(Math.cos(a) * d);
         int z = around.getZ() + (int)(Math.sin(a) * d);
         if (level.isLoaded(new BlockPos(x, 0, z))) {
            int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (level.getFluidState(pos.below()).isEmpty() && level.getBlockState(pos.below()).isSolid() && level.getBlockState(pos).isAir()) {
               return pos;
            }
         }
      }

      return null;
   }

   @SubscribeEvent
   public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
      MinecraftServer server = event.getServer();
      if (server.getTickCount() % 20 == 0) {
         for (LivingEntity e : new ArrayList<>(ACTIVE.values())) {
            if (e.isAlive() && !e.isRemoved()) {
               Trouble t = of(e);
               if (t == null) {
                  ACTIVE.remove(e.getUUID());
               } else {
                  tick((ServerLevel)e.level(), e, t);
               }
            } else {
               ACTIVE.remove(e.getUUID());
            }
         }
      }
   }

   private static void tick(ServerLevel level, LivingEntity s, Trouble t) {
      long now = level.getGameTime();
      if (t.type == Trouble.Type.THREATENED && !t.threatSpawned && now >= t.threatAt && !"fate".equals(t.creditKind) && !t.info.getBoolean("warned")) {
         spawnThreat(level, s, t);
      }

      if (t.type == Trouble.Type.THREATENED && t.threatSpawned) {
         boolean anyAlive = false;

         for (UUID id : t.threats) {
            if (level.getEntity(id) instanceof Mob m && m.isAlive()) {
               anyAlive = true;
               if (m.getTarget() == null || !m.getTarget().isAlive()) {
                  m.setTarget(s);
               }
            }
         }

         if (!anyAlive && !t.touched.isEmpty() && t.info.getBoolean("threatKilled")) {
            resolve(level, s, t, true);
            return;
         }
      }

      if (t.type == Trouble.Type.DISPUTE && t.partner != null && level.getEntity(t.partner) instanceof LivingEntity partner) {
         if (s.distanceTo(partner) > 3.0F) {
            moveTo(s, partner.blockPosition());
         }

         if (level.random.nextFloat() < 0.3F) {
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, s.getX(), s.getEyeY() + 0.3, s.getZ(), 1, 0.2, 0.1, 0.2, 0.0);
         }
      }

      TroubleAI.tick(level, s, t);
      TroubleInteractions.watchTick(level, s, t);
      if (!t.active()) {
         return;
      }
      if (now >= t.deadline) {
         boolean success;
         if (t.touched.isEmpty() || "fate".equals(t.creditKind) || t.info.getBoolean("warned")) {
            success = t.selfResolve;
         } else if (t.type != Trouble.Type.THREATENED) {
            success = false;
         } else {
            success = t.threatSpawned && t.info.getBoolean("threatKilled") && noThreatAlive(level, t);
         }

         resolve(level, s, t, success);
      }
   }

   private static boolean noThreatAlive(ServerLevel level, Trouble t) {
      for (UUID id : t.threats) {
         if (level.getEntity(id) instanceof LivingEntity le && le.isAlive()) {
            return false;
         }
      }

      return true;
   }

   private static void spawnThreat(ServerLevel level, LivingEntity s, Trouble t) {
      t.threatSpawned = true;
      EntityType<? extends Mob> type = "pillager".equals(t.info.getString("mob")) ? EntityType.PILLAGER : EntityType.ZOMBIE;
      int count = Math.max(1, t.info.getInt("count"));

      for (int i = 0; i < count; i++) {
         Mob m = (Mob)type.create(level);
         if (m != null) {
            BlockPos at = t.answerPos.offset(level.random.nextInt(5) - 2, 0, level.random.nextInt(5) - 2);
            int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
            m.moveTo(at.getX() + 0.5, y, at.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
            m.setPersistenceRequired();
            m.getPersistentData().putUUID("lotm_threat_of", s.getUUID());
            m.setTarget(s);
            level.addFreshEntity(m);
            t.threats.add(m.getUUID());
         }
      }
   }

   public static void resolve(ServerLevel level, LivingEntity s, Trouble t, boolean success) {
      if (t.active()) {
         t.state = success ? Trouble.State.SUCCESS : Trouble.State.FAIL;

         for (UUID id : t.threats) {
            if (level.getEntity(id) instanceof Mob m && m.isAlive()) {
               m.discard();
            }
         }

         if (t.type == Trouble.Type.SICK && success) {
            s.removeEffect(MobEffects.WEAKNESS);
            s.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
         }

         if (t.type == Trouble.Type.LOST) {
            removeLostItem(level, t, s.getUUID());
         }

         if (t.type == Trouble.Type.STRANDED && success && s.distanceToSqr(Vec3.atCenterOf(t.answerPos)) > 1024.0) {
            s.teleportTo(t.answerPos.getX() + 0.5, t.answerPos.getY(), t.answerPos.getZ() + 0.5);
         }

         if (t.partner != null && level.getEntity(t.partner) instanceof LivingEntity partner) {
            partner.getPersistentData().remove("lotm_dispute_with");
            setMarker(partner, -1);
         }

         if (!success) {
            for (ServerPlayer near : level.getEntitiesOfClass(ServerPlayer.class, s.getBoundingBox().inflate(48.0))) {
               DayLog.add(near, "troubles_failed", 1.0F);
            }
         }

         if (!success && s instanceof AbstractVillager) {
            s.getPersistentData().putLong("lotm_shaken_until", level.getGameTime() + 24000L);
         }

         if (success && t.credit != null && level.getPlayerByUUID(t.credit) instanceof ServerPlayer cp) {
            Relations.markHelped(s, cp);
            DayLog.add(cp, "troubles_resolved", 1.0F);
            DayLog.addSet(cp, "troubles_settlements", t.settlement);
         }

         fireResolved(level, s, t);
         TroubleHolder h = (TroubleHolder)s.getData(ModAttachments.TROUBLE);
         h.trouble = null;
         h.cooldownUntil = level.getGameTime() + 36000L;
         ACTIVE.remove(s.getUUID());
         setMarker(s, -1);
         level.sendParticles(success ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.SMOKE, s.getX(), s.getEyeY() + 0.4, s.getZ(), 8, 0.3, 0.3, 0.3, 0.0);
      }
   }

   private static void fireResolved(ServerLevel level, LivingEntity s, Trouble t) {
      Set<ServerPlayer> players = new HashSet<>();

      for (ServerPlayer p : level.players()) {
         if (p.distanceTo(s) <= 64.0F) {
            players.add(p);
         }
      }

      Set<UUID> involved = new HashSet<>(t.touched);
      involved.addAll(t.divined.keySet());
      involved.addAll(t.predictions.keySet());
      if (t.credit != null) {
         involved.add(t.credit);
      }

      for (UUID id : involved) {
         ServerPlayer how = level.getServer().getPlayerList().getPlayer(id);
         if (how instanceof ServerPlayer) {
            players.add(how);
         }
      }

      for (ServerPlayer px : players) {
         ActingCtx ctx = new ActingCtx(px, "trouble_resolved");
         ctx.trouble = t;
         ctx.subject = s;
         ctx.target = s;

         for (String k : t.info.getAllKeys()) {
            Tag tag = t.info.get(k);
            String v;
            if (tag instanceof ByteTag b) {
               v = b.getAsByte() != 0 ? "true" : "false";
            } else if (tag instanceof IntArrayTag ia && ia.size() == 4) {
               v = NbtUtils.loadUUID(ia).toString();
            } else if (tag instanceof NumericTag n) {
               v = String.valueOf(n.getAsNumber());
            } else {
               v = tag.getAsString();
            }

            ctx.values.put(k, v);
            if (v.equals(px.getStringUUID())) {
               ctx.values.put(k + "_me", "true");
            }
         }

         String how = t.answers.get(px.getUUID());
         if (how != null) {
            ctx.values.put("answer_by", how);
         }

         ActingEngine.fire(ctx);
         if (px.getUUID().equals(t.credit)) {
            AbilityUtil.sendActionBar(
               px,
               (t.state == Trouble.State.SUCCESS ? Component.translatableWithFallback("lotmcraft.msg.trouble_manager.their_trouble_is_over", "Their trouble is over.") : Component.translatableWithFallback("lotmcraft.msg.trouble_manager.their_trouble_ended_badly", "Their trouble ended badly."))
                  .withStyle(t.state == Trouble.State.SUCCESS ? ChatFormatting.GREEN : ChatFormatting.GRAY)
            );
         }
      }
   }

   private static void removeLostItem(ServerLevel level, Trouble t, UUID subject) {
      if (!level.isLoaded(t.answerPos)) {
         return;
      }
      if (level.getBlockEntity(t.answerPos) instanceof ChestBlockEntity chest) {
         for (int i = 0; i < chest.getContainerSize(); i++) {
            if (isLostItemOf(chest.getItem(i), subject)) {
               chest.setItem(i, ItemStack.EMPTY);
            }
         }
      }
   }

   public static boolean isLostItemOf(ItemStack stack, UUID subject) {
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      if (data == null) {
         return false;
      } else {
         CompoundTag tag = data.copyTag();
         return tag.hasUUID("lotm_lost_of") && tag.getUUID("lotm_lost_of").equals(subject);
      }
   }

   public static void moveTo(LivingEntity e, BlockPos pos) {
      if (e instanceof Villager v) {
         v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(pos, 0.6F, 1));
      } else if (e instanceof PathfinderMob m) {
         m.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.8);
      }
   }

   public static void setMarker(LivingEntity e, int type) {
      PacketHandler.sendToTracking(e, new TroubleMarkerPacket(e.getId(), type));
   }

   @SubscribeEvent
   public static void onStartTracking(StartTracking event) {
      if (event.getEntity() instanceof ServerPlayer p && event.getTarget() instanceof LivingEntity le) {
         Trouble t = of(le);
         if (t != null) {
            PacketHandler.sendToPlayer(p, new TroubleMarkerPacket(le.getId(), t.type.ordinal()));
         } else if (le.getPersistentData().hasUUID("lotm_dispute_with")) {
            PacketHandler.sendToPlayer(p, new TroubleMarkerPacket(le.getId(), Trouble.Type.DISPUTE.ordinal()));
         }
      }
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent event) {
      if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity le)) {
         return;
      }
      if (le.hasData(ModAttachments.TROUBLE) && of(le) != null) {
         ACTIVE.put(le.getUUID(), le);
      }
   }

   @SubscribeEvent
   public static void onLeave(EntityLeaveLevelEvent event) {
      ACTIVE.remove(event.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onSubjectHurt(LivingIncomingDamageEvent event) {
      LivingEntity s = event.getEntity();
      if (!(s.level() instanceof ServerLevel level)) {
         return;
      }
      Trouble t = of(s);
      if (t == null) {
         return;
      }
      Entity src = event.getSource().getEntity();
      if (src instanceof ServerPlayer p) {
         t.touch(p.getUUID(), "harm", level.getGameTime());
      }

      if (t.type != Trouble.Type.THREATENED) {
         return;
      }
      if (src != null && src.getPersistentData().hasUUID("lotm_threat_of")) {
         float amount = Math.min(event.getAmount(), Math.max(0.0F, s.getHealth() - 1.0F));
         event.setAmount(amount);
         t.harm += amount;
         if (t.harm >= s.getMaxHealth() * 0.5F) {
            resolve(level, s, t, false);
         }
      }
   }

   @SubscribeEvent
   public static void onDeath(LivingDeathEvent event) {
      LivingEntity dead = event.getEntity();
      if (!(dead.level() instanceof ServerLevel level)) {
         return;
      }
      Trouble own = of(dead);
      if (own != null) {
         resolve(level, dead, own, false);
         return;
      }
      if (!dead.getPersistentData().hasUUID("lotm_threat_of")) {
         return;
      }
      if (!(level.getEntity(dead.getPersistentData().getUUID("lotm_threat_of")) instanceof LivingEntity s)) {
         return;
      }
      Trouble t = of(s);
      if (t == null) {
         return;
      }
      Entity killer = event.getSource().getEntity();
      if (killer instanceof ServerPlayer p) {
         t.touch(p.getUUID(), "kill", level.getGameTime());
         t.info.putBoolean("threatKilled", true);
      } else if (killer != null) {
         UUID owner = Relations.ownerOf(killer);
         if (owner != null) {
            t.touch(owner, "owned", level.getGameTime());
            t.info.putBoolean("threatKilled", true);
         }
      }
   }

   public static void touch(ServerPlayer p, LivingEntity subject, String kind) {
      Trouble t = of(subject);
      if (t != null) {
         t.touch(p.getUUID(), kind, p.level().getGameTime());
      }
   }

   public static GlobalPos posOf(LivingEntity e) {
      return GlobalPos.of(e.level().dimension(), e.blockPosition());
   }
}
