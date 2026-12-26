package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.demoness.common.CharmStacks;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.servants.MoonServants;
import de.jakob.lotm.beyonders.acting.method.MoonActing;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class BeautyAbility extends Ability {
   private static final int STACKS_PER_CAST = 4;
   private static final int SERVANT_AT = 8;

   public BeautyAbility(String id) {
      super(id, 6.0F);
      this.hasOptimalDistance = true;
      this.canBeImitated = false;
      this.optimalDistance = 14.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 1));
   }

   @Override
   protected float getSpiritualityCost() {
      return 1500.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel server) {
         LivingEntity target = AbilityUtil.getTargetEntity(entity, 28, 1.5F, true);
         if (target == null) {
            MoonUtil.fail(entity, this, "lotm.moon.no_target");
         } else {
            int seq = AbilityUtil.getSeqWithArt(entity, this);

            for (int i = 0; i < 4; i++) {
               CharmStacks.charm(entity, target, seq, false, i == 0);
            }

            MoonFx.send(server, MoonFx.Kind.FLASH, target.position().add(0.0, target.getBbHeight() * 0.6, 0.0), 1.1F, 15755944, 16);
            MoonFx.strand(
               server, entity.position().add(0.0, entity.getBbHeight() * 0.8, 0.0), target.position().add(0.0, target.getBbHeight() * 0.7, 0.0), 15755944, 18
            );
            server.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 1.5F);
            MoonActing.used(entity, "use_beauty", target);
            int targetSeq = MoonServants.seqOf(target);
            if (targetSeq > seq) {
               ((SanityComponent)target.getData(ModAttachments.SANITY_COMPONENT)).decreaseSanityAndSync(Math.min(0.3F, 0.06F * (targetSeq - seq)), target);
            }

            if (CharmStacks.stacks(target) >= 8
               && targetSeq >= seq + 2
               && !MoonServants.isServantOf(target, entity.getUUID())
               && MoonServants.convert(server, target, entity, false, entity)) {
               CharmStacks.clear(target);
            }
         }
      }
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return NPCAI.attack(entity, 24.0);
   }
}
