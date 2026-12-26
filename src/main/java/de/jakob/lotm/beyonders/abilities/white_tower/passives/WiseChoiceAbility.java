package de.jakob.lotm.beyonders.abilities.white_tower.passives;

import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class WiseChoiceAbility extends PassiveAbility {
   public static final String ID = "wise_choice_ability";
   public static final String READY = "lotmcraft_wise_choice_ready";
   public static final int COOLDOWN = 400;
   public static final int RECENT = 40;
   public static final double DISTANCE = 7.0;
   private static final Map<UUID, WiseChoiceAbility.Cast> LAST_CAST = new HashMap<>();

   public WiseChoiceAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 2));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
   }

   @SubscribeEvent
   public static void onAbilityUsed(AbilityUsedEvent event) {
      if (event.getEntity() == null || event.getAbility() == null) {
         return;
      }
      LAST_CAST.put(event.getEntity().getUUID(), new WiseChoiceAbility.Cast(event.getAbility().getId(), event.getLevel().getGameTime()));
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onIncomingDamage(LivingIncomingDamageEvent event) {
      LivingEntity entity = event.getEntity();
      if (!(entity.level() instanceof ServerLevel level) || !WhiteTowerUtil.has(entity, "wise_choice_ability")) {
         return;
      }
      if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         return;
      }
      if (event.getAmount() < entity.getHealth() + entity.getAbsorptionAmount()) {
         return;
      }
      long now = level.getGameTime();
      if (entity.getPersistentData().getLong("lotmcraft_wise_choice_ready") > now) {
         return;
      }
      Vec3 escape = escape(level, entity);
      if (escape == null) {
         return;
      }
      event.setCanceled(true);
      float analysis = 0.0F;
      if (event.getSource().getEntity() instanceof LivingEntity attacker) {
         WiseChoiceAbility.Cast cast = LAST_CAST.get(attacker.getUUID());
         if (cast != null && now - cast.time() <= 40L) {
            analysis = WhiteTowerUtil.codex(entity).getAnalysis(cast.ability());
         }
      }

      entity.getPersistentData().putLong("lotmcraft_wise_choice_ready", now + Math.round(400.0F * (1.0F - 0.5F * analysis / 100.0F)));
      WhiteTowerFx.flare(level, WhiteTowerFx.chest(entity), 1.1F, 0);
      entity.teleportTo(escape.x, escape.y, escape.z);
      entity.resetFallDistance();
      WhiteTowerFx.flare(level, escape.add(0.0, 1.0, 0.0), 1.1F, 0);
      level.playSound(null, BlockPos.containing(escape), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.8F);
      AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.wise_choice.avoided").withColor(9219583));
   }

   private static Vec3 escape(ServerLevel level, LivingEntity entity) {
      for (int attempt = 0; attempt < 16; attempt++) {
         double angle = entity.getRandom().nextDouble() * Math.PI * 2.0;
         Vec3 base = entity.position().add(Math.cos(angle) * 7.0, 0.0, Math.sin(angle) * 7.0);

         for (int dy = 3; dy >= -4; dy--) {
            Vec3 feet = base.add(0.0, dy, 0.0);
            BlockPos below = BlockPos.containing(feet).below();
            if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
               continue;
            }
            if (level.noCollision(entity, entity.getBoundingBox().move(feet.subtract(entity.position())))) {
               return feet;
            }
         }
      }

      return null;
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      LAST_CAST.clear();
   }

   private record Cast(String ability, long time) {
   }
}
