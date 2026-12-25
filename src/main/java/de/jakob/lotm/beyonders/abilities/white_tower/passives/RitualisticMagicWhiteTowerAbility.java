package de.jakob.lotm.beyonders.abilities.white_tower.passives;

import de.jakob.lotm.attachments.MemorizedRitualsComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.rituals.RitualMemory;
import de.jakob.lotm.beyonders.rituals.RitualRecipe;
import de.jakob.lotm.util.BeyonderData;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class RitualisticMagicWhiteTowerAbility extends PassiveAbility {
   public static final List<ResourceLocation> RITUALS = List.of(
      ResourceLocation.fromNamespaceAndPath("lotmcraft", "philosophers_clear_mind"),
      ResourceLocation.fromNamespaceAndPath("lotmcraft", "alchemists_elixir_of_vigor"),
      ResourceLocation.fromNamespaceAndPath("lotmcraft", "listening_beyond_the_veil"),
      ResourceLocation.fromNamespaceAndPath("lotmcraft", "veil_of_the_spirit_world"),
      ResourceLocation.fromNamespaceAndPath("lotmcraft", "dream_sanctuary"),
      ResourceLocation.fromNamespaceAndPath("lotmcraft", "balance_of_order"),
      ResourceLocation.fromNamespaceAndPath("lotmcraft", "starlit_sanctum"),
      ResourceLocation.fromNamespaceAndPath("lotmcraft", "eternal_slumber"),
      ResourceLocation.fromNamespaceAndPath("lotmcraft", "above_the_gray_fog")
   );

   public RitualisticMagicWhiteTowerAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 9));
   }

   @Override
   public void onPassiveAbilityGained(LivingEntity entity, ServerLevel serverLevel) {
      teach(entity);
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!level.isClientSide && entity.tickCount % 100 < 5) {
         teach(entity);
      }
   }

   private static void teach(LivingEntity entity) {
      if (entity instanceof ServerPlayer player && "white_tower".equals(BeyonderData.getPathway(player))) {
         int sequence = BeyonderData.getSequence(player);
         MemorizedRitualsComponent memorized = (MemorizedRitualsComponent)player.getData(ModAttachments.MEMORIZED_RITUALS);

         for (ResourceLocation id : RITUALS) {
            if (!memorized.hasMemorized(id)) {
               RitualRecipe ritual = RitualMemory.lookup(id);
               if (ritual != null && ritual.conditions().minSequence() >= sequence) {
                  RitualMemory.memorize(player, id);
               }
            }
         }
      }
   }
}
