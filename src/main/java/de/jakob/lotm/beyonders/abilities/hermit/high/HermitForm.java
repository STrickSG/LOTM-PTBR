package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

public final class HermitForm {
   private static final Map<UUID, HermitFieldEntity> STORMS = new ConcurrentHashMap<>();
   private static final Random RANDOM = new Random();

   private HermitForm() {
   }

   public static boolean inForm(LivingEntity e) {
      TransformationComponent t = (TransformationComponent)e.getData(ModAttachments.TRANSFORMATION_COMPONENT);
      return t.isTransformed() && t.getTransformationIndex() == TransformationComponent.TransformationType.MYTHICAL_CREATURE.getIndex();
   }

   public static void tick(ServerLevel level, LivingEntity caster, int seq) {
      float radius = seq <= 2 ? 20.0F : 12.0F;
      HermitFieldEntity storm = STORMS.get(caster.getUUID());
      if (storm == null || !storm.isAlive()) {
         storm = HermitFieldEntity.spawn(level, 29, caster.position(), radius * 0.6F, 36000).owner(caster).follow(caster, 0.0);
         storm.tick(f -> {
            if (!inForm(caster)) {
               f.discard();
            }
         });
         STORMS.put(caster.getUUID(), storm);
      }

      for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, caster.position(), radius)) {
         if (AbilityUtil.mayDamage(caster, e) && !Reenactments.isAlly(caster, e) && !(RANDOM.nextFloat() >= 0.054F)) {
            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0, false, true));
            AbilityUtil.sealAllTargetAbilities(caster, e, "knowledge_storm", 10);
            FxHandler.playOnBody(level, "hermit_knowledge_flood", e);
            if (seq <= 2) {
               HermitHigh.stun(caster, e, 20, 0);
            }
         }
      }
   }
}
