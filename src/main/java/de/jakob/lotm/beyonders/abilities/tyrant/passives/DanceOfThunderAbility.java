package de.jakob.lotm.beyonders.abilities.tyrant.passives;

import de.jakob.lotm.attachments.SeaKingdomData;
import de.jakob.lotm.beyonders.abilities.common.ImmaterialForm;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.SeaKingdom;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class DanceOfThunderAbility extends PassiveAbility {
   private static final int INTERVAL = 20;
   private static final float DAMAGE = 8.0F;
   private final Map<UUID, Long> lastPulse = new ConcurrentHashMap<>();

   public DanceOfThunderAbility(String id) {
      super(id);
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 1));
   }

   private static boolean dancing(LivingEntity target) {
      ImmaterialForm.Form form = ImmaterialForm.form(target);
      return form == ImmaterialForm.Form.INFORMATION || form == ImmaterialForm.Form.SYMBOLIZATION;
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel) {
         long now = serverLevel.getGameTime();
         Long last = this.lastPulse.get(entity.getUUID());
         if (last == null || now - last >= 20L || now < last) {
            this.lastPulse.put(entity.getUUID(), now);
            SeaKingdomData.Kingdom kingdom = SeaKingdom.of(serverLevel.getServer(), entity.getUUID());
            if (kingdom != null && kingdom.dimension.equals(serverLevel.dimension())) {
               float damage = (float)(8.0 * BeyonderData.getMultiplier(entity));

               for (ServerPlayer player : serverLevel.players()) {
                  if (player != entity && dancing(player) && !AllyUtil.areAllies(entity, player) && kingdom.contains(serverLevel, player.position())) {
                     ImmaterialForm.pierce(() -> player.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.INFORMATION_DESTRUCTION, entity), damage));
                     serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0, player.getZ(), 25, 0.5, 0.8, 0.5, 0.15);
                     serverLevel.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.WEATHER, 1.2F, 1.6F);
                  }
               }
            }
         }
      }
   }
}
