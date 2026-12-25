package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.blood.MoonBlood;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.neoforged.neoforge.event.level.BlockEvent.BreakEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class MoonActing {
   private MoonActing() {
   }

   private static boolean beyonder(Player p) {
      return p instanceof ServerPlayer && BeyonderData.isBeyonder(p);
   }

   private static void fire(ServerPlayer p, String id, LivingEntity target, String... tags) {
      ActingCtx ctx = new ActingCtx(p, "event");
      ctx.event = id;
      ctx.target = target;
      ctx.fight = FightTracker.currentOrLast(p);
      ctx.tag(tags);
      ActingEngine.fire(ctx);
   }

   public static void drankBlood(Player player, ItemStack blood) {
      if (!(player instanceof ServerPlayer p) || !beyonder(p)) {
         return;
      }
      String path = MoonBlood.pathway(blood);
      int seq = MoonBlood.sequence(blood);
      ActingCtx ctx = new ActingCtx(p, "event");
      ctx.event = "drink_blood";
      ctx.fight = FightTracker.current(p);
      ctx.value("pathway", path);
      if ("none".equals(path)) {
         ctx.tag("mortal");
      } else {
         ctx.tag("beyonder");
         if (seq < BeyonderData.getSequence(p)) {
            ctx.tag("stronger");
         }
      }

      ActingEngine.fire(ctx);
   }

   public static void servantCreated(LivingEntity owner, LivingEntity servant) {
      if (owner instanceof ServerPlayer p && beyonder(p)) {
         fire(p, "create_blood_servant", servant);
      }
   }

   public static void summoned(LivingEntity summoner, LivingEntity summon) {
      if (!(summoner instanceof ServerPlayer p) || !beyonder(p)) {
         return;
      }
      int seq = summon != null && BeyonderData.isBeyonder(summon) ? BeyonderData.getSequence(summon) : 9;
      ActingCtx ctx = new ActingCtx(p, "event");
      ctx.event = "moon_summon";
      ctx.target = summon;
      ctx.num("seq", seq);
      if (seq <= BeyonderData.getSequence(p)) {
         ctx.tag("stronger");
      }

      ActingEngine.fire(ctx);
      if (summon instanceof Player && seq <= 0 && MoonUtil.isMoon(p, 3)) {
         BeyonderData.digest(p, 1.0F, false);
      }
   }

   public static void beastMadeBeyonder(LivingEntity caster, LivingEntity beast) {
      if (caster instanceof ServerPlayer p && beyonder(p)) {
         fire(p, "beast_beyonder", beast);
      }
   }

   public static void cursed(LivingEntity caster, LivingEntity target) {
      if (caster instanceof ServerPlayer p && beyonder(p)) {
         fire(p, "moon_curse", target);
      }
   }

   public static void used(LivingEntity caster, String id, LivingEntity target) {
      if (caster instanceof ServerPlayer p && beyonder(p)) {
         fire(p, id, target);
      }
   }

   public static void summoningRitual(ServerPlayer p) {
      if (beyonder(p)) {
         fire(p, "summoning_ritual", null);
      }
   }

   public static Vec3 moonDirection(ServerLevel level) {
      float angle = level.getTimeOfDay(1.0F) * Mth.TWO_PI;
      return new Vec3(Mth.sin(angle), -Mth.cos(angle), 0.0).normalize();
   }

   private static boolean seesMoon(ServerPlayer p) {
      ServerLevel level = p.serverLevel();
      if (level.dimension() != Level.OVERWORLD || !MoonUtil.isNight(level) || level.isRaining()) {
         return false;
      } else if (!level.canSeeSky(BlockPos.containing(p.getEyePosition()))) {
         return false;
      } else {
         Vec3 moon = moonDirection(level);
         return moon.y > 0.02;
      }
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0 || !MoonUtil.isMoon(p)) {
         return;
      }
      ServerLevel level = p.serverLevel();
      CompoundTag misc = ((ActingState)p.getData(ModAttachments.ACTING_STATE)).misc;
      long day = Places.day(level);
      long time = level.getDayTime() % 24000L;
      if (time >= 12600L && time <= 14200L && seesMoon(p) && misc.getLong("moon_rise_day") != day + 1L) {
         misc.putLong("moon_rise_day", day + 1L);
         fire(p, "witness_moonrise", null);
      }

      int gaze = misc.getInt("moon_gaze");
      boolean looking = seesMoon(p) && p.getLookAngle().dot(moonDirection(level)) > 0.985;
      if (looking) {
         gaze += 10;
         if (gaze >= 300) {
            gaze = -900;
            fire(p, "moon_gaze", null, p.isScoping() ? "spyglass" : "naked_eye");
         }
      } else if (gaze > 0) {
         gaze = 0;
      } else if (gaze < 0) {
         gaze = Math.min(0, gaze + 10);
      }

      misc.putInt("moon_gaze", gaze);
      if (p.isScoping() && p.tickCount % 200 == 0) {
         fire(p, "use_spyglass", null);
      }
   }

   @SubscribeEvent
   public static void onDrink(Finish event) {
      if (!(event.getEntity() instanceof ServerPlayer p) || !beyonder(p) || !MoonUtil.isMoon(p)) {
         return;
      }
      if (event.getItem().getItem() instanceof PotionItem && !event.getItem().is(Items.SPLASH_POTION) && !event.getItem().is(Items.LINGERING_POTION)) {
         fire(p, "drink_potion", null, healing(event.getItem()) ? "healing" : "other");
      }
   }

   private static boolean healing(ItemStack stack) {
      PotionContents contents = (PotionContents)stack.get(DataComponents.POTION_CONTENTS);
      if (contents == null) {
         return false;
      } else {
         for (MobEffectInstance e : contents.getAllEffects()) {
            if (e.getEffect().equals(MobEffects.HEAL) || e.getEffect().equals(MobEffects.REGENERATION)) {
               return true;
            }
         }

         return false;
      }
   }

   @SubscribeEvent
   public static void onThrown(EntityJoinLevelEvent event) {
      if (event.getLevel().isClientSide) {
         return;
      }
      if (event.getEntity() instanceof ThrownPotion potion
         && potion.getOwner() instanceof ServerPlayer p
         && MoonUtil.isMoon(p)
         && potion.tickCount == 0
         && !potion.getPersistentData().getBoolean("lotm_moon_seen")) {
         potion.getPersistentData().putBoolean("lotm_moon_seen", true);
         fire(p, "throw_potion", null, healing(potion.getItem()) ? "healing" : "other");
      }

      if (event.getEntity() instanceof WitherBoss wither && event.getLevel() instanceof ServerLevel level && wither.getInvulnerableTicks() > 0) {
         for (ServerPlayer p : level.players()) {
            if (p.distanceTo(wither) <= 12.0F && MoonUtil.isMoon(p)) {
               fire(p, "create_wither", wither);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPotionImpact(ProjectileImpactEvent event) {
      if (!(event.getProjectile() instanceof ThrownPotion potion) || !(potion.getOwner() instanceof ServerPlayer p)) {
         return;
      }
      if (!MoonUtil.isMoon(p) || !healing(potion.getItem())) {
         return;
      }
      for (LivingEntity e : p.serverLevel()
         .getEntitiesOfClass(
            LivingEntity.class,
            new AABB(potion.position(), potion.position()).inflate(4.0),
            e -> e != p && e.isAlive() && !(e instanceof Enemy) && e.getHealth() < e.getMaxHealth()
         )) {
         fire(p, "potion_heal_other", e);
         break;
      }
   }

   @SubscribeEvent
   public static void onBreak(BreakEvent event) {
      if (!(event.getPlayer() instanceof ServerPlayer p) || !MoonUtil.isMoon(p)) {
         return;
      }
      BlockState state = event.getState();
      if (state.is(Blocks.NETHER_WART) && (Integer)state.getValue(NetherWartBlock.AGE) >= 3) {
         fire(p, "harvest_nether_wart", null);
      }

      boolean ripe = state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)
         || state.is(Blocks.NETHER_WART) && (Integer)state.getValue(NetherWartBlock.AGE) >= 3
         || state.is(Blocks.MELON)
         || state.is(Blocks.PUMPKIN);
      if (ripe && MoonUtil.moonlit(p)) {
         fire(p, "moonlit_harvest", null);
      }
   }

   @SubscribeEvent
   public static void onBaby(BabyEntitySpawnEvent event) {
      if (!(event.getChild() instanceof AbstractVillager v) || !(v.level() instanceof ServerLevel level)) {
         return;
      }
      for (ServerPlayer p : level.players()) {
         if (MoonUtil.isMoon(p) && p.distanceTo(event.getParentA()) <= 15.0F) {
            fire(p, "villager_birth_near", v);
         }
      }
   }

   @SubscribeEvent
   public static void onDimension(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && MoonUtil.isMoon(p) && event.getTo() == ModDimensions.SPIRIT_WORLD_DIMENSION_KEY) {
         fire(p, "enter_spirit_world", null);
      }
   }
}
