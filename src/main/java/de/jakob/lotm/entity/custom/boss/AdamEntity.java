package de.jakob.lotm.entity.custom.boss;

import de.jakob.lotm.beyonders.quest.dialogue.DialogueOption;
import de.jakob.lotm.beyonders.quest.dialogue.DialogueView;
import de.jakob.lotm.beyonders.quest.dialogue.NpcDialogue;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class AdamEntity extends BeyonderNPCEntity {
   private static final int LINES = 5;

   public AdamEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
      super(entityType, level, false, "adam", "visionary", 1, false, false);
      this.setPersistenceRequired();
   }

   public static Builder createAttributes() {
      return BeyonderNPCEntity.createAttributes()
         .add(Attributes.MAX_HEALTH, 200.0)
         .add(Attributes.FOLLOW_RANGE, 48.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
   }

   @Override
   protected boolean wanders() {
      return false;
   }

   @Override
   public boolean canConverse() {
      return false;
   }

   @NotNull
   @Override
   protected InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
      if (!(player instanceof ServerPlayer serverPlayer && !this.isHostile() && this.getTarget() == null)) {
         return InteractionResult.PASS;
      } else if (!player.getItemInHand(hand).isEmpty() && player.isShiftKeyDown()) {
         return InteractionResult.PASS;
      } else {
         DialogueView view = new DialogueView(Component.translatable("entity.lotmcraft.adam").withStyle(ChatFormatting.GOLD));
         view.narrate("entity.lotmcraft.adam.aura");
         view.say("entity.lotmcraft.adam.line." + player.getRandom().nextInt(5));
         view.option(DialogueOption.leave());
         this.getNavigation().stop();
         this.getLookControl().setLookAt(player, 30.0F, 30.0F);
         NpcDialogue.send(serverPlayer, this, view);
         return InteractionResult.SUCCESS;
      }
   }

   @Override
   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   @Override
   public boolean requiresCustomPersistence() {
      return true;
   }
}
