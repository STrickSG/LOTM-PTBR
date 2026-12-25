package de.jakob.lotm.beyonders.abilities.white_tower.passives;

import de.jakob.lotm.attachments.KnowledgeComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class KnowledgeAddictionAbility extends PassiveAbility {
   public static final String ID = "knowledge_addiction_ability";
   public static final int EUREKA_TICKS = 1200;
   public static final long RESTLESS_AFTER = 48000L;
   public static final float EUREKA_REGEN = 1.1F;
   public static final float RESTLESS_REGEN = 0.75F;
   public static final float RESTLESS_SANITY = 0.002F;

   public KnowledgeAddictionAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 9));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!level.isClientSide && entity instanceof ServerPlayer player && player.tickCount % 100 == 0) {
         KnowledgeComponent codex = WhiteTowerUtil.codex(player);
         long now = level.getGameTime();
         if (BeyonderData.getSequence(player) <= 4) {
            if (codex.isRestless()) {
               codex.setRestless(false);
               player.syncData(ModAttachments.KNOWLEDGE);
            }
         } else if (codex.getLastGain() < 0L) {
            codex.setLastGain(now);
            player.syncData(ModAttachments.KNOWLEDGE);
         } else {
            boolean restless = now - codex.getLastGain() > 48000L;
            if (restless != codex.isRestless()) {
               codex.setRestless(restless);
               player.syncData(ModAttachments.KNOWLEDGE);
               if (restless) {
                  AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.knowledge_addiction.restless").withStyle(ChatFormatting.GRAY));
               }
            }

            if (restless) {
               player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 140, 0, false, false, true));
               ((SanityComponent)player.getData(ModAttachments.SANITY_COMPONENT)).decreaseSanityAndSync(0.002F, player);
            }
         }
      }
   }

   public static void eureka(ServerPlayer player) {
      if (WhiteTowerUtil.has(player, "knowledge_addiction_ability")) {
         WhiteTowerUtil.codex(player).setEurekaUntil(player.level().getGameTime() + 1200L);
         player.removeEffect(MobEffects.DIG_SLOWDOWN);
         player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 1200, 0, false, false, true));
      }
   }

   public static float regenFactor(LivingEntity entity) {
      if (!WhiteTowerUtil.isWhiteTower(entity, 9)) {
         return 1.0F;
      } else {
         KnowledgeComponent codex = WhiteTowerUtil.codex(entity);
         float factor = 1.0F;
         if (codex.getEurekaUntil() > entity.level().getGameTime()) {
            factor *= 1.1F;
         }

         if (codex.isRestless()) {
            factor *= 0.75F;
         }

         return factor;
      }
   }
}
