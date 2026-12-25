package de.jakob.lotm.beyonders.abilities.moon;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.moon.symbolism.MoonSymbolism;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class MoonState {
   public static final int BLESSING_TICKS = 2400;
   public static final String POTION_FIREBALL = "potion_fireball_ability";
   private static long massDrainUntil = -1L;
   private static UUID massDrainCaster;
   private static final String DESTABILISED = "lotm_moon_destabilised_until";

   private MoonState() {
   }

   public static boolean isBlessed(LivingEntity entity) {
      return entity.hasEffect(ModEffects.MOON_BLESSING);
   }

   public static void bless(LivingEntity entity) {
      entity.addEffect(new MobEffectInstance(ModEffects.MOON_BLESSING, 2400, 0, false, true, true));
   }

   public static void endBlessing(LivingEntity entity) {
      if (entity.hasEffect(ModEffects.MOON_BLESSING)) {
         entity.removeEffect(ModEffects.MOON_BLESSING);
         MoonUtil.msg(entity, -2562817, "lotm.moon.blessing_ended");
      }
   }

   public static boolean possessionImmune(LivingEntity entity) {
      return isBlessed(entity) && MoonUtil.isMoon(entity);
   }

   public static boolean grants(LivingEntity entity, Ability ability) {
      if ("potion_fireball_ability".equals(ability.getId())) {
         return entity.hasEffect(ModEffects.DRAGONS_BREATH);
      } else if (isBlessed(entity) && MoonUtil.isMoon(entity)) {
         Integer req = ability.getRequirements().get("moon");
         int seq = BeyonderData.getSequence(entity);
         return req != null && seq > 0 && req == seq - 1;
      } else {
         return false;
      }
   }

   public static void startMassDrain(MinecraftServer server, LivingEntity caster, int ticks) {
      massDrainUntil = server.getTickCount() + ticks;
      massDrainCaster = caster.getUUID();
   }

   public static boolean massDrainActive(MinecraftServer server) {
      return massDrainUntil > server.getTickCount();
   }

   public static float spiritualForcesCostMultiplier(LivingEntity entity) {
      return entity.hasEffect(ModEffects.SPIRITUAL_DRAIN) ? 2.0F : 1.0F;
   }

   public static float regenFactor(Player player) {
      if (player.hasEffect(ModEffects.SPIRITUAL_DRAIN)) {
         return 0.0F;
      } else {
         float factor = 1.0F;
         if (player.getServer() != null && massDrainActive(player.getServer()) && !player.getUUID().equals(massDrainCaster)) {
            factor *= 0.5F;
         }

         if (player.level() instanceof ServerLevel level) {
            factor *= MoonSymbolism.regenFactor(level, player);
         }

         return factor;
      }
   }

   public static void destabilise(LivingEntity entity, int ticks) {
      entity.getPersistentData().putLong("lotm_moon_destabilised_until", entity.level().getGameTime() + ticks);
   }

   public static boolean premonitionDestabilised(LivingEntity entity) {
      return entity.getPersistentData().getLong("lotm_moon_destabilised_until") > entity.level().getGameTime();
   }

   public static float poolSize(int seq) {
      return switch (seq) {
         case 1 -> 480.0F;
         case 2 -> 240.0F;
         case 3 -> 120.0F;
         case 4 -> 60.0F;
         default -> seq <= 0 ? Float.MAX_VALUE : 0.0F;
      };
   }

   private static CompoundTag pool(LivingEntity owner) {
      CompoundTag tag = MoonUtil.data(owner);
      int seq = BeyonderData.getSequence(owner);
      if (!tag.contains("pool_seq") || seq < tag.getInt("pool_seq")) {
         tag.putInt("pool_seq", seq);
         tag.putFloat("pool", poolSize(seq));
      }

      return tag;
   }

   public static boolean poolEmpty(LivingEntity owner) {
      return BeyonderData.getSequence(owner) <= 0 ? false : pool(owner).getFloat("pool") <= 0.01F;
   }

   public static float takeYears(LivingEntity owner, float wanted) {
      if (BeyonderData.getSequence(owner) <= 0) {
         return wanted;
      } else {
         CompoundTag tag = pool(owner);
         float left = tag.getFloat("pool");
         float granted = Math.min(left, wanted);
         tag.putFloat("pool", left - granted);
         return granted;
      }
   }

   @SubscribeEvent
   public static void onStopped(ServerStoppedEvent event) {
      massDrainUntil = -1L;
      massDrainCaster = null;
   }
}
