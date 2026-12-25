package de.jakob.lotm.beyonders.abilities.black_emperor.passives;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncOrderSightPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class ShadowOfOrderAbility extends PassiveAbility {
   public static final String ID = "shadow_of_order_ability";
   private static final double SIGHT_RADIUS = 30.0;
   private static final int SYNC_INTERVAL = 20;
   private static final Set<UUID> SIGHTED = ConcurrentHashMap.newKeySet();

   public ShadowOfOrderAbility(String id) {
      super(id);
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 0);
   }

   public static boolean shelters(LivingEntity entity) {
      return AuthoritySupport.atCrown(entity);
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!(level instanceof ServerLevel serverLevel)) {
         return;
      }
      if (!(entity instanceof ServerPlayer player)) {
         return;
      }
      if (player.tickCount % 20 != 0) {
         return;
      }
      if (!AuthoritySupport.atCrown(player)) {
         if (SIGHTED.remove(player.getUUID())) {
            PacketHandler.sendToPlayer(player, new SyncOrderSightPacket(List.of()));
         }
         return;
      }

      List<Integer> ids = new ArrayList<>();

      for (LivingEntity other : AbilityUtil.getNearbyEntities(player, serverLevel, player.position(), 30.0)) {
         if (other == player) {
            continue;
         }
         ids.add(other.getId());
      }

      PacketHandler.sendToPlayer(player, new SyncOrderSightPacket(ids));
      SIGHTED.add(player.getUUID());

      for (MobEffectInstance instance : new ArrayList<>(player.getActiveEffects())) {
         Holder<MobEffect> effect = instance.getEffect();
         if (effect != MobEffects.MOVEMENT_SLOWDOWN && effect != MobEffects.DIG_SLOWDOWN) {
            continue;
         }
         if (instance.getAmplifier() < 2) {
            continue;
         }
         int duration = instance.getDuration();
         player.removeEffect(effect);
         player.addEffect(
            new MobEffectInstance(effect, duration, instance.getAmplifier() / 2, instance.isAmbient(), instance.isVisible(), instance.showIcon())
         );
      }
   }
}
