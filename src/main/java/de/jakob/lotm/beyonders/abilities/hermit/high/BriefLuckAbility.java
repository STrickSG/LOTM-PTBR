package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class BriefLuckAbility extends Ability {
   public static final String MERCURY = "mercury";

   public BriefLuckAbility(String id) {
      super(id, 5.0F);
      this.canBeCopied = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeShared = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 4));
   }

   @Override
   protected float getSpiritualityCost() {
      return 150.0F;
   }

   public static String blood(LivingEntity entity) {
      String blood = HermitUtil.data(entity).bloodSpell();
      return blood.isEmpty() ? "mercury" : blood;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel) {
         HermitComponent data = HermitUtil.data(entity);
         long day = HermitHigh.day(level);
         boolean free = entity instanceof Player p && p.hasInfiniteMaterials();
         if (!free && data.chargesUsed(this.id(), day) >= 1) {
            HermitUtil.warn(entity, "lotm.hermit.brief_luck.used");
            if (entity instanceof Player player) {
               AbilityUtil.refund(player, this);
            }
         } else {
            if (data.bloodSpell().isEmpty()) {
               data.setBloodSpell("mercury");
            }

            if (!free) {
               data.useCharge(this.id(), day);
            }

            HermitUtil.sync(entity);
            HermitHigh.set(entity, HermitHigh.State.LUCK, 120);
            HermitFieldEntity.spawn(serverLevel, 21, entity.position(), 1.0F, 120).owner(entity).follow(entity, 0.0);
            FxHandler.playOnBody(serverLevel, "hermit_sigil_green", entity);
            serverLevel.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 1.2F, 1.6F);
            serverLevel.playSound(null, entity.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.8F);
            HermitUtil.message(entity, "lotm.hermit.brief_luck.cast");
         }
      }
   }

   private String id() {
      return "brief_luck";
   }
}
