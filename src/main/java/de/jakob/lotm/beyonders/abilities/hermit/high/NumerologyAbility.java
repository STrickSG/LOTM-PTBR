package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class NumerologyAbility extends SelectableAbility {
   private static final Map<UUID, HermitFieldEntity> WORLDS = new ConcurrentHashMap<>();

   public NumerologyAbility(String id) {
      super(id, 3.0F);
      this.canBeCopied = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.canBeImitated = false;
      this.optimalDistance = 12.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 600.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.numerology.zero",
         "ability.lotmcraft.numerology.one",
         "ability.lotmcraft.numerology.two",
         "ability.lotmcraft.numerology.three",
         "ability.lotmcraft.numerology.digital_world"
      };
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
      if (level instanceof ServerLevel serverLevel) {
         boolean ok = switch (index) {
            case 0 -> zero(serverLevel, entity);
            case 1 -> one(serverLevel, entity);
            case 2 -> two(serverLevel, entity);
            case 3 -> three(serverLevel, entity);
            default -> digitalWorld(serverLevel, entity);
         };
         if (!ok) {
            if (entity instanceof Player p) {
               AbilityUtil.refund(p, this);
            }
         } else {
            level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 0.5F + index * 0.15F);
         }
      }
   }

   private static void number(ServerLevel level, LivingEntity caster, int digit, Vec3 at) {
      HermitFieldEntity.spawn(level, 19, at, 1.5F, 48).owner(caster).data(digit);
      FxHandler.play(level, "hermit_number_" + digit, at.add(0.0, 2.1, 0.0), 1.0);
   }

   private static boolean zero(ServerLevel level, LivingEntity caster) {
      Vec3 at = targetPoint(caster, 24);
      number(level, caster, 0, at.add(0.0, 2.5, 0.0));
      HermitFieldEntity zero = HermitFieldEntity.spawn(level, 23, at, 10.0F, 100).owner(caster);
      zero.tick(f -> {
         if (f.tickCount % 5 == 0) {
            for (Entity e : level.getEntities(f, f.getBoundingBox().inflate(10.0))) {
               if (e != caster && f.inside(e.position())) {
                  if (e instanceof LivingEntity l) {
                     if (isSummon(l, caster)) {
                        FxHandler.play(level, "hermit_knowledge_settle", l.position().add(0.0, 1.0, 0.0), 0.8);
                        l.discard();
                     } else if (!Reenactments.isAlly(caster, l)) {
                        l.removeAllEffects();
                     }
                  } else if (isAbilityEntity(e) && !(e instanceof HermitFieldEntity hf && hf.ownerId() == caster.getId())) {
                     e.discard();
                  }
               }
            }
         }
      });
      FxHandler.play(level, "hermit_zero", at, 1.0);
      level.playSound(null, BlockPos.containing(at), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 2.0F, 0.5F);
      return true;
   }

   static boolean isSummon(LivingEntity e, LivingEntity caster) {
      if (e instanceof Player) {
         return false;
      } else {
         UUID owner = null;
         if (SubordinateUtils.isSubordinate(e)) {
            owner = SubordinateUtils.getControllerUUID(e);
         } else if (e instanceof OwnableEntity own) {
            owner = own.getOwnerUUID();
         }

         if (owner == null) {
            return false;
         } else {
            return owner.equals(caster.getUUID())
               ? false
               : !(((ServerLevel)e.level()).getEntity(owner) instanceof LivingEntity lo && Reenactments.isAlly(caster, lo));
         }
      }
   }

   static boolean isAbilityEntity(Entity e) {
      if (e instanceof Projectile) {
         return true;
      } else {
         String pkg = e.getClass().getName();
         return pkg.contains(".ability_entities.") && !(e instanceof LivingEntity);
      }
   }

   private static Vec3 targetPoint(LivingEntity caster, int range) {
      LivingEntity t = AbilityUtil.getTargetEntity(caster, range, 1.5F);
      if (t != null) {
         return t.position();
      } else {
         HitResult hit = caster.pick(range, 0.0F, false);
         return hit.getType() == Type.MISS ? caster.position() : hit.getLocation();
      }
   }

   private static boolean one(ServerLevel level, LivingEntity caster) {
      ItemEntity item = lookedAtItem(level, caster, 10.0);
      if (item != null) {
         ItemStack stack = item.getItem();
         if (isBeyonderItem(stack)) {
            HermitUtil.warn(caster, "lotm.hermit.numerology.beyonder_item");
            return false;
         } else {
            ItemStack copy = stack.copyWithCount(1);
            ItemEntity spawned = new ItemEntity(level, item.getX(), item.getY() + 0.3, item.getZ(), copy);
            level.addFreshEntity(spawned);
            number(level, caster, 1, item.position().add(0.0, 1.5, 0.0));
            FxHandler.play(level, "hermit_knowledge_settle", item.position(), 0.6);
            HermitUtil.message(caster, "lotm.hermit.numerology.copied", copy.getHoverName());
            return true;
         }
      } else {
         LivingEntity target = AbilityUtil.getTargetEntity(caster, 28, 2.0F);
         if (target == null) {
            HermitUtil.warn(caster, "lotm.hermit.no_target");
            return false;
         } else {
            number(level, caster, 1, caster.position().add(0.0, 3.0, 0.0));
            KnowledgeImpartingAbility.apparitions(level, caster, target, 3, 8.0F);
            return true;
         }
      }
   }

   static ItemEntity lookedAtItem(ServerLevel level, LivingEntity caster, double range) {
      Vec3 eye = caster.getEyePosition();
      Vec3 look = caster.getLookAngle();
      ItemEntity best = null;
      double bestOff = 1.2;

      for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, caster.getBoundingBox().inflate(range))) {
         Vec3 to = e.position().add(0.0, 0.2, 0.0).subtract(eye);
         double along = to.dot(look);
         if (!(along < 0.0) && !(along > range)) {
            double off = to.subtract(look.scale(along)).length();
            if (off < bestOff) {
               bestOff = off;
               best = e;
            }
         }
      }

      return best;
   }

   static boolean isBeyonderItem(ItemStack stack) {
      return "lotmcraft".equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
   }

   private static boolean two(ServerLevel level, LivingEntity caster) {
      HermitHigh.set(caster, HermitHigh.State.RAISED, 400);
      number(level, caster, 2, caster.position().add(0.0, 3.0, 0.0));
      FxHandler.playOnBody(level, "hermit_knowledge_settle", caster);
      HermitUtil.message(caster, "lotm.hermit.numerology.raised");
      return true;
   }

   private static boolean three(ServerLevel level, LivingEntity caster) {
      List<BlockPos> blocks = new ArrayList<>();
      LivingEntity target = AbilityUtil.getTargetEntity(caster, 20, 1.5F);
      Vec3 center;
      if (caster.isShiftKeyDown()) {
         Direction d = caster.getDirection();
         BlockPos start = caster.blockPosition().below();

         for (int i = 1; i <= 14; i++) {
            BlockPos p = start.relative(d, i);
            blocks.add(p);
            blocks.add(p.relative(d.getClockWise()));
         }

         center = Vec3.atCenterOf(start.relative(d, 7));
      } else if (target != null) {
         BlockPos c = target.blockPosition();
         int r = Math.max(1, (int)Math.ceil(target.getBbWidth() / 2.0F));
         int h = (int)Math.ceil(target.getBbHeight()) + 1;

         for (int x = -r - 1; x <= r + 1; x++) {
            for (int z = -r - 1; z <= r + 1; z++) {
               for (int y = -1; y <= h; y++) {
                  boolean shell = Math.abs(x) == r + 1 || Math.abs(z) == r + 1 || y == -1 || y == h;
                  if (shell) {
                     blocks.add(c.offset(x, y, z));
                  }
               }
            }
         }

         center = target.position();
      } else {
         HitResult hit = caster.pick(24.0, 0.0F, false);
         if (!(hit instanceof BlockHitResult bhr) || hit.getType() == Type.MISS) {
            HermitUtil.warn(caster, "lotm.hermit.no_target");
            return false;
         }

         BlockPos base = bhr.getBlockPos().relative(bhr.getDirection());
         Direction facing = caster.getDirection();
         Direction side = facing.getClockWise();

         for (int i = -3; i <= 3; i++) {
            for (int yx = 0; yx < 4; yx++) {
               blocks.add(base.relative(side, i).above(yx));
            }
         }

         center = Vec3.atCenterOf(base).add(0.0, 1.5, 0.0);
      }

      Map<BlockPos, BlockState> placed = new HashMap<>();

      for (BlockPos p : blocks) {
         BlockState s = level.getBlockState(p);
         if (s.isAir() || s.canBeReplaced()) {
            placed.put(p.immutable(), s);
            level.setBlock(p, Blocks.BARRIER.defaultBlockState(), 3);
         }
      }

      if (placed.isEmpty()) {
         HermitUtil.warn(caster, "lotm.hermit.no_target");
         return false;
      } else {
         AABB box = null;

         for (BlockPos px : placed.keySet()) {
            box = box == null ? new AABB(px) : box.minmax(new AABB(px));
         }

         HermitFieldEntity construct = HermitFieldEntity.spawn(level, 20, center, 1.0F, 600).owner(caster);
         Vec3 size = new Vec3(box.getXsize(), box.getYsize(), box.getZsize()).scale(0.5);
         construct.setPos(box.getCenter().x, box.getCenter().y, box.getCenter().z);
         construct.setDest(size);
         construct.end(f -> placed.forEach((px, old) -> {
            if (level.getBlockState(px).is(Blocks.BARRIER)) {
               level.setBlock(px, old, 3);
            }
         }));
         number(level, caster, 3, center.add(0.0, 3.0, 0.0));
         level.playSound(null, BlockPos.containing(center), SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.PLAYERS, 2.0F, 0.6F);
         return true;
      }
   }

   private static boolean digitalWorld(ServerLevel level, LivingEntity caster) {
      HermitFieldEntity world = WORLDS.get(caster.getUUID());
      if (world != null && world.isAlive() && world.data() == 0) {
         collapse(level, caster, world, true);
         return true;
      } else {
         HermitFieldEntity f = HermitFieldEntity.spawn(level, 12, caster.position(), 40.0F, 600).owner(caster);
         WORLDS.put(caster.getUUID(), f);
         f.tick(self -> {
            if (self.data() == 0 && self.tickCount % 20 == 0) {
               for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, self.position(), 40.0)) {
                  if (self.inside(e.position()) && AbilityUtil.mayDamage(caster, e) && !Reenactments.isAlly(caster, e)) {
                     e.invulnerableTime = 0;
                     e.hurt(ModDamageTypes.source(level, ModDamageTypes.INFORMATION_DESTRUCTION, caster), 11.0F);
                  }
               }
            }
         }).end(self -> WORLDS.remove(caster.getUUID(), self));
         Vec3 side = caster.getLookAngle().cross(new Vec3(0.0, 1.0, 0.0)).normalize().scale(1.3);
         number(level, caster, 1, caster.position().add(-side.x, 3.0, -side.z));
         number(level, caster, 0, caster.position().add(side.x, 3.0, side.z));
         FxHandler.playWide(level, "hermit_digital_open", caster.position().add(0.0, 0.1, 0.0), 1.0, 96.0);
         level.playSound(null, caster.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0F, 0.5F);
         HermitUtil.message(caster, "lotm.hermit.numerology.digital_world");
         return true;
      }
   }

   private static void collapse(ServerLevel level, LivingEntity caster, HermitFieldEntity world, boolean lethal) {
      world.setData(1);
      world.setLife(world.tickCount + 20);
      FxHandler.playWide(level, "hermit_digital_collapse", world.position().add(0.0, 1.2, 0.0), 1.0, 96.0);
      if (lethal) {
         for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, world.position(), 40.0)) {
            if (world.inside(e.position()) && AbilityUtil.mayDamage(caster, e) && !Reenactments.isAlly(caster, e)) {
               boolean low = !BeyonderData.isBeyonder(e) || BeyonderData.getSequence(e) >= 3;
               e.invulnerableTime = 0;
               float amount = low ? e.getHealth() + e.getAbsorptionAmount() + 1000.0F : 60.0F;
               e.hurt(ModDamageTypes.source(level, ModDamageTypes.INFORMATION_DESTRUCTION, caster), amount);
               FxHandler.play(level, "hermit_knowledge_flood", e.position().add(0.0, 1.0, 0.0), 1.0);
            }
         }

         level.playSound(null, caster.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.0F, 0.4F);
      }

      level.playSound(null, world.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 2.0F, 0.4F);
   }

   @SubscribeEvent
   public static void onAbilityUse(AbilityUseEvent event) {
      LivingEntity user = event.getEntity();
      if (user == null || !(user.level() instanceof ServerLevel level) || WORLDS.isEmpty()) return;
      if (!BeyonderData.isBeyonder(user) || BeyonderData.getSequence(user) > 0) return;
      for (HermitFieldEntity world : new ArrayList<>(WORLDS.values())) {
         if (world.isAlive()
            && world.level() == level
            && world.data() == 0
            && world.ownerId() != user.getId()
            && world.inside(user.position())
            && level.getEntity(world.ownerId()) instanceof LivingEntity o) {
            collapse(level, o, world, false);
            HermitUtil.warn(o, "lotm.hermit.numerology.broken", user.getDisplayName());
         }
      }
   }
}
