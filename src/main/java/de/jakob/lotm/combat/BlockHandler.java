package de.jakob.lotm.combat;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class BlockHandler {
   private static final int WINDOW_TICKS = 20;
   private static final int COOLDOWN_TICKS = 80;
   private static final float DAMAGE_TAKEN = 0.4F;
   private static final Map<UUID, Integer> STARTED = new ConcurrentHashMap<>();

   public static void block(ServerPlayer player) {
      if (player.isAlive() && !player.isSpectator()) {
         int now = player.server.getTickCount();
         Integer last = STARTED.get(player.getUUID());
         if (last == null || now - last >= 80) {
            STARTED.put(player.getUUID(), now);
            player.serverLevel().playSound(null, player.blockPosition(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0F, 0.8F);
         }
      }
   }

   public static boolean isBlocking(ServerPlayer player) {
      Integer last = STARTED.get(player.getUUID());
      return last != null && player.isAlive() && player.server.getTickCount() - last <= 20;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onDamage(Pre event) {
      if (!(event.getEntity() instanceof ServerPlayer player) || !isBlocking(player)) return;
      if (event.getNewDamage() <= 0.0F || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
      event.setNewDamage(event.getNewDamage() * 0.4F);
      player.serverLevel().sendParticles(ParticleTypes.CRIT, player.getX(), player.getY(0.6), player.getZ(), 8, 0.3, 0.3, 0.3, 0.2);
      player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8F, 0.9F);
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      STARTED.remove(event.getEntity().getUUID());
   }
}
