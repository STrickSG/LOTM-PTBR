package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Added;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class KnowledgeImpartingAbility extends SelectableAbility {
   private static final Random RANDOM = new Random();
   private static final Map<HermitFieldEntity, KnowledgeImpartingAbility.Absorbed> APPARITIONS = new ConcurrentHashMap<>();

   public KnowledgeImpartingAbility(String id) {
      super(id, 6.0F);
      this.canBeCopied = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.optimalDistance = 14.0F;
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 2));
   }

   @Override
   protected float getSpiritualityCost() {
      return 220.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.knowledge_imparting.popup", "ability.lotmcraft.knowledge_imparting.materialized", "ability.lotmcraft.knowledge_imparting.burst"
      };
   }

   @Override
   public String[] getSequenceDependantAbilityNames(LivingEntity entity, int sequence) {
      String[] all = this.getAllAbilityNames();
      return sequence <= 1 ? all : new String[]{all[0], all[1]};
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
      if (level instanceof ServerLevel serverLevel) {
         boolean ok = switch (index) {
            case 0 -> this.popUp(serverLevel, entity);
            case 1 -> this.materialized(serverLevel, entity);
            default -> this.burst(serverLevel, entity);
         };
         if (!ok) {
            HermitUtil.warn(entity, "lotm.hermit.no_target");
            if (entity instanceof Player p) {
               AbilityUtil.refund(p, this);
            }
         } else {
            HermitUtil.act(entity, "impart_knowledge");
         }
      }
   }

   private boolean popUp(ServerLevel level, LivingEntity caster) {
      Vec3 eye = caster.getEyePosition();
      Vec3 look = caster.getLookAngle();
      List<LivingEntity> targets = AbilityUtil.getNearbyEntities(caster, level, caster.position(), 20.0)
         .stream()
         .filter(e -> AbilityUtil.mayDamage(caster, e) && !Reenactments.isAlly(caster, e) && caster.hasLineOfSight(e))
         .filter(e -> e.getEyePosition().subtract(eye).normalize().dot(look) > 0.82)
         .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(caster)))
         .limit(4L)
         .toList();
      if (targets.isEmpty()) {
         return false;
      } else {
         for (LivingEntity t : targets) {
            HermitHigh.stun(caster, t, 50, 100);
         }

         level.playSound(null, caster.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1.2F, 0.7F);
         level.playSound(null, caster.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.8F, 1.4F);
         return true;
      }
   }

   private boolean materialized(ServerLevel level, LivingEntity caster) {
      LivingEntity target = AbilityUtil.getTargetEntity(caster, 28, 2.0F);
      if (target == null) {
         return false;
      } else {
         apparitions(level, caster, target, 6, 8.0F);
         level.playSound(null, caster.blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.PLAYERS, 1.2F, 0.6F);
         return true;
      }
   }

   private boolean burst(ServerLevel level, LivingEntity caster) {
      LivingEntity target = AbilityUtil.getTargetEntity(caster, 24, 1.5F);
      if (target == null) {
         return false;
      } else {
         target.invulnerableTime = 0;
         target.hurt(ModDamageTypes.source(level, ModDamageTypes.MIND_BASED, caster), 30.0F);
         HermitHigh.stun(caster, target, 60, 60);
         FxHandler.playOnBody(level, "hermit_focus", target);
         level.playSound(null, target.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 0.8F, 1.4F);
         return true;
      }
   }

   public static void apparitions(ServerLevel level, LivingEntity caster, LivingEntity target, int count, float damage) {
      for (int i = 0; i < count; i++) {
         double a = (Math.PI * 2) * i / count;
         Vec3 at = caster.position().add(Math.cos(a) * 1.6, 1.0 + RANDOM.nextDouble(), Math.sin(a) * 1.6);
         HermitFieldEntity f = HermitFieldEntity.spawn(level, 11, at, 0.8F, 300).owner(caster).target(target).data(RANDOM.nextInt(3));
         KnowledgeImpartingAbility.Absorbed absorbed = new KnowledgeImpartingAbility.Absorbed();
         APPARITIONS.put(f, absorbed);
         double speed = 0.32 + RANDOM.nextDouble() * 0.12;
         double phase = RANDOM.nextDouble() * Math.PI * 2.0;
         int delay = i * 4;
         f.tick(self -> {
            if (!target.isAlive() || target.level() != level) {
               self.discard();
            } else if (self.tickCount >= delay) {
               BlockState in = level.getBlockState(self.blockPosition());
               if (!absorbed.fire && (in.is(Blocks.FIRE) || in.is(Blocks.LAVA))) {
                  absorbed.fire = true;
                  self.setData(self.data() | 256);
               }

               Vec3 goal = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0);
               Vec3 to = goal.subtract(self.position());
               double d = to.length();
               if (d < 1.1) {
                  burstOn(level, caster, target, self, absorbed, damage);
               } else {
                  Vec3 side = new Vec3(-to.z, 0.0, to.x).normalize().scale(Math.sin(self.tickCount * 0.3 + phase) * 0.12);
                  Vec3 step = to.normalize().scale(Math.min(speed, d)).add(side).add(0.0, Math.cos(self.tickCount * 0.25 + phase) * 0.04, 0.0);
                  self.setPos(self.position().add(step));
               }
            }
         }).end(self -> APPARITIONS.remove(self));
      }
   }

   private static void burstOn(
      ServerLevel level, LivingEntity caster, LivingEntity target, HermitFieldEntity self, KnowledgeImpartingAbility.Absorbed absorbed, float damage
   ) {
      target.invulnerableTime = 0;
      target.hurt(ModDamageTypes.source(level, ModDamageTypes.MIND_BASED, caster), damage);

      for (MobEffectInstance e : absorbed.effects) {
         target.addEffect(new MobEffectInstance(e));
      }

      if (absorbed.fire) {
         target.igniteForSeconds(4.0F);
      }

      FxHandler.play(level, "hermit_knowledge_flood", self.position(), 0.6);
      level.playSound(null, self.blockPosition(), (SoundEvent)SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.7F);
      self.discard();
   }

   @SubscribeEvent
   public static void onEffectAdded(Added event) {
      if (!APPARITIONS.isEmpty() && !event.getEntity().level().isClientSide) {
         MobEffectInstance inst = event.getEffectInstance();
         if (inst != null && ((MobEffect)inst.getEffect().value()).getCategory() == MobEffectCategory.HARMFUL) {
            Entity source = event.getEffectSource();
            LivingEntity hit = event.getEntity();

            for (Entry<HermitFieldEntity, KnowledgeImpartingAbility.Absorbed> entry : APPARITIONS.entrySet()) {
               HermitFieldEntity f = entry.getKey();
               if (f.isAlive() && f.level() == hit.level() && !(f.distanceToSqr(hit) > 9.0) && (source == null || source.getId() != f.ownerId())) {
                  KnowledgeImpartingAbility.Absorbed a = entry.getValue();
                  if (a.effects.size() < 3 && !a.effects.stream().anyMatch(e -> e.getEffect().equals(inst.getEffect()))) {
                     a.effects.add(new MobEffectInstance(inst.getEffect(), Math.min(inst.getDuration(), 100), inst.getAmplifier()));
                     f.setData(f.data() | 256);
                  }
               }
            }
         }
      }
   }

   private static final class Absorbed {
      final List<MobEffectInstance> effects = new ArrayList<>();
      boolean fire;
   }
}
