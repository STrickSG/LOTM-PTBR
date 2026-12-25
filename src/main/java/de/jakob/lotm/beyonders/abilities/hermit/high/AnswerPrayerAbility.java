package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class AnswerPrayerAbility extends Ability {
   public AnswerPrayerAbility(String id) {
      super(id, 10.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedByNPC = false;
      this.canBeShared = false;
      this.canBeImitated = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 3));
   }

   @Override
   protected float getSpiritualityCost() {
      return 40.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         UUID senderId = HermitHigh.LAST_PRAYER.get(player.getUUID());
         ServerPlayer believer = senderId == null ? null : player.server.getPlayerList().getPlayer(senderId);
         if (believer == null) {
            HermitUtil.warn(player, "lotm.hermit.prayer.none");
            AbilityUtil.refund(player, this);
         } else if (believer.level() == level && !(believer.distanceToSqr(player) > 4000000.0)) {
            HermitHigh.LAST_PRAYER.remove(player.getUUID());
            if (HermitUtil.isHermit(believer)) {
               HermitUtil.addKnowledge(believer, 5);
            } else {
               ((SanityComponent)believer.getData(ModAttachments.SANITY_COMPONENT)).increaseSanityAndSync(0.03F, believer);
            }

            FxHandler.playOnBody((ServerLevel)believer.level(), "hermit_knowledge_settle", believer);
            believer.level().playSound(null, believer.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.7F);
            believer.displayClientMessage(
               Component.translatable("lotm.hermit.prayer.answered", new Object[]{player.getDisplayName()})
                  .withStyle(new ChatFormatting[]{ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC}),
               false
            );
            HermitUtil.message(player, "lotm.hermit.prayer.gifted", believer.getDisplayName());
            HermitUtil.act(player, "answer_prayer");
         } else {
            HermitUtil.warn(player, "lotm.hermit.prayer.far");
            AbilityUtil.refund(player, this);
         }
      }
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return entity instanceof Player && super.shouldUseAbility(entity);
   }
}
