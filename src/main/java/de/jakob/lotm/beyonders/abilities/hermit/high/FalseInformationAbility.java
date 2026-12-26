package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.AvatarEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class FalseInformationAbility extends SelectableAbility {
   private static final int SELF_TICKS = 600;
   private static final int SENSATION_TICKS = 160;
   private static final Random RANDOM = new Random();
   private static final Map<UUID, Integer> DECOY_HITS = new ConcurrentHashMap<>();
   private static final Map<UUID, UUID> DECOY_OWNER = new ConcurrentHashMap<>();

   public FalseInformationAbility(String id) {
      super(id, 20.0F);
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
      return new HashMap<>(Map.of("hermit", 2));
   }

   @Override
   protected float getSpiritualityCost() {
      return 300.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.false_information.self", "ability.lotmcraft.false_information.sensation"};
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
      if (level instanceof ServerLevel serverLevel) {
         if (index == 0) {
            this.falseSelf(serverLevel, entity);
         } else {
            this.falseSensation(serverLevel, entity);
         }
      }
   }

   private void falseSelf(ServerLevel level, LivingEntity caster) {
      Entity old = HermitHigh.DECOYS.remove(caster.getUUID());
      if (old != null) {
         collapse(level, old);
      }

      AvatarEntity decoy = new AvatarEntity((EntityType<? extends PathfinderMob>)ModEntities.AVATAR.get(), level, caster.getUUID(), "none", 9);
      decoy.moveTo(caster.getX(), caster.getY(), caster.getZ(), caster.getYRot(), caster.getXRot());
      decoy.setCustomName(caster.getName());
      level.addFreshEntity(decoy);
      HermitHigh.DECOYS.put(caster.getUUID(), decoy);
      DECOY_HITS.put(decoy.getUUID(), 0);
      DECOY_OWNER.put(decoy.getUUID(), caster.getUUID());

      for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, caster.position(), 32.0)) {
         if (e instanceof Mob mob && mob.getTarget() == caster) {
            mob.setTarget(decoy);
         }
      }

      HermitHigh.set(caster, HermitHigh.State.FALSE_SELF, 600);
      caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 600, 0, false, false, true));
      PacketHandler.sendToAllPlayers(HermitHighPacket.entity((byte)1, decoy.getId(), 600));
      FxHandler.playOnBody(level, "hermit_fade", caster);
      level.playSound(null, caster.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1.2F, 0.7F);
      HermitUtil.message(caster, "lotm.hermit.false_self.cast");
      ServerScheduler.scheduleDelayed(600, () -> {
         if (HermitHigh.DECOYS.get(caster.getUUID()) == decoy) {
            HermitHigh.DECOYS.remove(caster.getUUID());
         }

         collapse(level, decoy);
         HermitHigh.clear(caster, HermitHigh.State.FALSE_SELF);
      }, level);
   }

   private static void collapse(ServerLevel level, Entity decoy) {
      DECOY_HITS.remove(decoy.getUUID());
      UUID owner = DECOY_OWNER.remove(decoy.getUUID());
      if (decoy.isAlive()) {
         FxHandler.play(level, "hermit_knowledge_flood", decoy.position().add(0.0, 1.0, 0.0), 1.0);
         level.playSound(null, decoy.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.5F, 0.5F);
         decoy.discard();
         if (owner != null && level.getEntity(owner) instanceof LivingEntity caster && HermitHigh.DECOYS.get(owner) == decoy) {
            HermitHigh.DECOYS.remove(owner);
            HermitHigh.clear(caster, HermitHigh.State.FALSE_SELF);
            HermitUtil.warn(caster, "lotm.hermit.false_self.collapsed");
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDecoyHit(LivingIncomingDamageEvent event) {
      LivingEntity e = event.getEntity();
      if (e.level() instanceof ServerLevel level && DECOY_HITS.containsKey(e.getUUID())) {
         event.setCanceled(true);
         int hits = DECOY_HITS.merge(e.getUUID(), 1, Integer::sum);
         FxHandler.playOnBody(level, "hermit_knowledge_settle", e);
         if (hits >= 3) {
            collapse(level, e);
         }
      }
   }

   private void falseSensation(ServerLevel level, LivingEntity caster) {
      List<LivingEntity> targets = AbilityUtil.getNearbyEntities(caster, level, caster.position(), 16.0)
         .stream()
         .filter(e -> AbilityUtil.mayDamage(caster, e) && !Reenactments.isAlly(caster, e))
         .toList();
      if (targets.isEmpty()) {
         HermitUtil.warn(caster, "lotm.hermit.no_target");
         if (caster instanceof Player p) {
            AbilityUtil.refund(p, this);
         }
      } else {
         for (LivingEntity target : targets) {
            sensation(level, target, RANDOM.nextInt(3));
         }

         FxHandler.play(level, "hermit_cast", caster.position().add(0.0, 0.1, 0.0), 2.0);
         level.playSound(null, caster.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1.2F, 0.8F);
         HermitUtil.message(caster, "lotm.hermit.false_sensation.cast", targets.size());
      }
   }

   private static void sensation(ServerLevel level, LivingEntity target, int kind) {
      if (target instanceof ServerPlayer player) {
         PacketHandler.sendToPlayer(player, new HermitHighPacket((byte)8, kind, 160, 0.0F, 0.0, 0.0, 0.0, ""));
         player.displayClientMessage(
            Component.translatable("lotm.hermit.false_sensation." + kind).withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC}), true
         );
      }

      switch (kind) {
         case 0:
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 160, 1, false, true, true));
            ServerScheduler.scheduleForDuration(0, 1, 160, () -> {
               if (target.isAlive()) {
                  target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze() - 1));
               }
            }, () -> target.setTicksFrozen(0), level);
            break;
         case 1:
            if (target instanceof Mob mob) {
               mob.getNavigation().stop();
            }
            break;
         default:
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 160, 1, false, true, true));
            int air = target.getAirSupply();
            ServerScheduler.scheduleForDuration(0, 1, 160, () -> {
               if (target.isAlive()) {
                  target.setAirSupply(Math.max(1, target.getAirSupply() - 3));
               }
            }, () -> target.setAirSupply(Math.max(air, target.getMaxAirSupply())), level);
      }

      FxHandler.playOnBody(level, "hermit_knowledge_flood", target);
   }
}
