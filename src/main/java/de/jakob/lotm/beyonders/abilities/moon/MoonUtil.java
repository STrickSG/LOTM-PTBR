package de.jakob.lotm.beyonders.abilities.moon;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.moon.field.MoonFields;
import de.jakob.lotm.beyonders.abilities.moon.symbolism.MoonSymbolism;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import org.joml.Vector3f;

public final class MoonUtil {
   public static final String PATHWAY = "moon";
   public static final int COLOR = -706485;
   public static final int SILVER = -2562817;
   public static final int BLOOD = -6090721;
   public static final int MOONLIGHT = -4204801;
   public static final DustParticleOptions CRIMSON_DUST = new DustParticleOptions(new Vector3f(0.85F, 0.08F, 0.16F), 1.2F);
   public static final DustParticleOptions BLOOD_DUST = new DustParticleOptions(new Vector3f(0.45F, 0.02F, 0.06F), 1.0F);
   public static final DustParticleOptions SILVER_DUST = new DustParticleOptions(new Vector3f(0.84F, 0.89F, 1.0F), 1.1F);
   public static final DustParticleOptions MOON_DUST = new DustParticleOptions(new Vector3f(0.92F, 0.18F, 0.26F), 0.8F);
   public static final DustParticleOptions SHADOW_DUST = new DustParticleOptions(new Vector3f(0.08F, 0.02F, 0.06F), 1.4F);
   private static final String DATA = "lotm_moon";

   private MoonUtil() {
   }

   public static boolean isMoon(LivingEntity entity) {
      return entity != null && "moon".equals(BeyonderData.getPathway(entity)) && BeyonderData.isBeyonder(entity);
   }

   public static boolean isMoon(LivingEntity entity, int maxSequence) {
      return isMoon(entity) && BeyonderData.getSequence(entity) <= maxSequence;
   }

   public static int seq(LivingEntity entity) {
      return BeyonderData.getSequence(entity);
   }

   public static void msg(LivingEntity entity, String key, Object... args) {
      msg(entity, -706485, key, args);
   }

   public static void msg(LivingEntity entity, int color, String key, Object... args) {
      AbilityUtil.sendActionBar(entity, Component.translatable(key, args).withColor(color));
   }

   public static void fail(LivingEntity entity, Ability ability, String key, Object... args) {
      msg(entity, -6090721, key, args);
      if (entity instanceof Player player) {
         AbilityUtil.refund(player, ability);
      }
   }

   public static void chat(Player player, int color, String key, Object... args) {
      player.sendSystemMessage(Component.translatable(key, args).withColor(color));
   }

   public static boolean isNight(Level level) {
      if (level.dimensionType().hasSkyLight() && !level.dimensionType().hasFixedTime()) {
         long time = level.getDayTime() % 24000L;
         return time >= 13000L && time <= 23000L;
      } else {
         return false;
      }
   }

   public static boolean moonlit(LivingEntity entity) {
      Level level = entity.level();
      if (!isNight(level)) {
         return false;
      } else {
         BlockPos head = BlockPos.containing(entity.getEyePosition());
         return !level.canSeeSky(head) ? false : !MoonFields.daylightAt(level, entity.position());
      }
   }

   public static boolean inSunlight(LivingEntity entity) {
      Level level = entity.level();
      if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasFixedTime()) {
         return false;
      } else if (level.isDay() && !level.isRaining() && !level.isThundering()) {
         BlockPos head = BlockPos.containing(entity.getEyePosition());
         if (!level.canSeeSky(head)) {
            return false;
         } else {
            return level.getBrightness(LightLayer.SKY, head) < 13 ? false : MoonFields.typeAt(level, entity.position()) == null;
         }
      } else {
         return false;
      }
   }

   public static boolean moonlightSpellsAllowed(LivingEntity entity) {
      if (isMoon(entity, 2)) {
         return true;
      } else {
         return isNight(entity.level()) && !MoonFields.daylightAt(entity.level(), entity.position())
            ? true
            : MoonFields.typeAt(entity.level(), entity.position()) == MoonFields.Type.FULL_MOON;
      }
   }

   public static boolean moonPowersSealed(LivingEntity entity) {
      if (!(entity.level() instanceof ServerLevel level)) {
         return false;
      }
      return MoonSymbolism.silverSeals(level, entity) || MoonFields.silverSeals(level, entity);
   }

   public static CompoundTag data(LivingEntity entity) {
      CompoundTag root = entity.getPersistentData();
      if (entity instanceof Player) {
         CompoundTag persisted = root.getCompound("PlayerPersisted");
         root.put("PlayerPersisted", persisted);
         root = persisted;
      }

      CompoundTag tag = root.getCompound("lotm_moon");
      root.put("lotm_moon", tag);
      return tag;
   }

   public static long now(Level level) {
      return level.getGameTime();
   }

   public static String id(String path) {
      return "lotmcraft:" + path;
   }
}
