package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.common.SpiritVisionAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class ExtraordinarySensesAbility extends ToggleAbility {
   public static final String ID = "extraordinary_senses_ability";
   private static final float AIRBORNE_MULTIPLIER = 1.25F;
   private static final int MAX_HIGHLIGHTS = 120;
   private static final Map<UUID, Set<LivingEntity>> HIGHLIGHTED = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> SENSED = new ConcurrentHashMap<>();

   public ExtraordinarySensesAbility(String id) {
      super(id);
      this.clientTicks = false;
      this.canBeUsedByNPC = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 6));
   }

   @Override
   protected float getSpiritualityCost() {
      return 1.0F;
   }

   public static int range(int seq) {
      return seq <= 3 ? 160 : 48;
   }

   @Override
   public void start(Level level, LivingEntity entity) {
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (level.isClientSide) {
         return;
      }
      entity.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, false, false, true));
      if (!(entity instanceof ServerPlayer player) || entity.tickCount % 20 >= this.tickRate) {
         return;
      }
      int seq = BeyonderData.getSequence(entity);
      int range = range(seq);
      List<LivingEntity> near = level.getEntitiesOfClass(
         LivingEntity.class, entity.getBoundingBox().inflate(range), e -> e != entity && e.isAlive() && e.distanceToSqr(entity) <= (double)range * range
      );
      near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(entity)));
      int beyonders = 0;
      Set<LivingEntity> now = new HashSet<>();

      for (int i = 0; i < near.size(); i++) {
         LivingEntity e = near.get(i);
         if (i < 120 && !e.hasEffect(ModEffects.SCENT_MASKING)) {
            now.add(e);
            SpiritVisionAbility.setGlowingForPlayer(e, player, true);
         }

         if (BeyonderData.isBeyonder(e) && !AllyUtil.areAllies(entity, e) && !SubordinateUtils.isSubordinateOf(e, entity.getUUID())) {
            beyonders++;
         }
      }

      Set<LivingEntity> before = HIGHLIGHTED.put(player.getUUID(), now);
      if (before != null) {
         for (LivingEntity old : before) {
            if (!now.contains(old)) {
               SpiritVisionAbility.setGlowingForPlayer(old, player, old.isCurrentlyGlowing());
            }
         }
      }

      int sensed = seq <= 4 ? beyonders : 0;
      Integer last = SENSED.put(player.getUUID(), sensed);
      if (sensed > 0 && (last == null || last != sensed)) {
         AbilityUtil.sendActionBar(player, Component.translatable("lotm.moon.senses.warning", new Object[]{sensed}).withColor(16070731));
      }
   }

   @Override
   public void stop(Level level, LivingEntity entity) {
      if (level.isClientSide) {
         return;
      }
      entity.removeEffect(MobEffects.NIGHT_VISION);
      SENSED.remove(entity.getUUID());
      Set<LivingEntity> before = HIGHLIGHTED.remove(entity.getUUID());
      if (before == null || !(entity instanceof ServerPlayer player)) {
         return;
      }
      for (LivingEntity old : before) {
         SpiritVisionAbility.setGlowingForPlayer(old, player, old.isCurrentlyGlowing());
      }
   }

   @SubscribeEvent
   public static void onDamage(LivingIncomingDamageEvent event) {
      LivingEntity target = event.getEntity();
      if (target.level().isClientSide) {
         return;
      }
      boolean airborne = event.getSource().is(ModDamageTypes.PLAGUE) || event.getSource().getDirectEntity() instanceof AreaEffectCloud;
      if (!airborne) {
         return;
      }
      if (LOTMCraft.abilityHandler.getById("extraordinary_senses_ability") instanceof ToggleAbility senses && senses.isActiveForEntity(target)) {
         event.setAmount(event.getAmount() * 1.25F);
      }
   }
}
