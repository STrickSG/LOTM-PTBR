package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.menu.MoonChoices;
import de.jakob.lotm.beyonders.corruption.effect.ExtraCharacteristics;
import de.jakob.lotm.item.custom.SanguineLegacyItem;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class EmbraceAbility extends Ability {
   private static final String MENU = "embrace";

   public EmbraceAbility(String id) {
      super(id, 20.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInArtifact = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 7));
   }

   @Override
   protected float getSpiritualityCost() {
      return 120.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (!level.isClientSide && entity instanceof ServerPlayer player) {
         List<Integer> stacks = ExtraCharacteristics.eligible(player);
         if (stacks.isEmpty()) {
            MoonUtil.fail(player, this, "lotm.moon.embrace.no_stack");
         } else if (stacks.size() == 1) {
            embrace(player, stacks.getFirst());
         } else {
            List<MoonChoices.Entry> entries = new ArrayList<>();

            for (int seq : stacks) {
               entries.add(
                  new MoonChoices.Entry(
                     String.valueOf(seq),
                     SanguineLegacyItem.of(seq).getHoverName().copy().append(Component.literal("  (" + BeyonderData.getCharStacks(player)[seq] + ")"))
                  )
               );
            }

            MoonChoices.open(player, "embrace", Component.translatable("gui.lotmcraft.moon.embrace"), entries);
         }
      }
   }

   private static void embrace(ServerPlayer player, int seq) {
      if (ExtraCharacteristics.eligible(player).contains(seq)) {
         ExtraCharacteristics.consume(player, seq);
         ItemStack legacy = SanguineLegacyItem.of(seq);
         if (!player.getInventory().add(legacy)) {
            player.drop(legacy, false);
         }

         MoonFx.send(player.serverLevel(), MoonFx.Kind.FLASH, player.position().add(0.0, 1.1, 0.0).add(player.getLookAngle().scale(0.6)), 0.6F, 14688314, 18);
         MoonFx.send(player.serverLevel(), MoonFx.Kind.RING, player.position(), 2.5F, 9046554, 20);
         player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.0F, 0.5F);
         MoonUtil.msg(player, "lotm.moon.embrace.done", legacy.getHoverName());
      }
   }

   static {
      MoonChoices.register("embrace", (player, key) -> {
         try {
            embrace(player, Integer.parseInt(key));
         } catch (NumberFormatException var3) {
         }
      });
   }
}
