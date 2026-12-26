package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonState;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class SpiritualForcesAbility extends SelectableAbility {
   public SpiritualForcesAbility(String id) {
      super(id, 20.0F);
      this.hasOptimalDistance = true;
      this.canBeImitated = false;
      this.optimalDistance = 20.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 8000.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.spiritual_forces.single", "ability.lotmcraft.spiritual_forces.mass"};
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
      if (level instanceof ServerLevel server) {
         if (selected == 0) {
            LivingEntity target = AbilityUtil.getTargetEntity(entity, 48, 1.5F);
            if (target == null) {
               MoonUtil.fail(entity, this, "lotm.moon.no_target");
            } else {
               target.addEffect(new MobEffectInstance(ModEffects.SPIRITUAL_DRAIN, 200, 0, false, true, true), entity);
               MoonFx.send(server, MoonFx.Kind.SPHERE, target.position().add(0.0, target.getBbHeight() * 0.5, 0.0), 2.0F, 9059008, 16);
               server.playSound(null, target.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.5F, 0.5F);
            }
         } else {
            MoonState.startMassDrain(server.getServer(), entity, 6000);
            MoonFx.send(server, MoonFx.Kind.SPHERE, entity.position().add(0.0, 1.0, 0.0), 40.0F, 9059008, 40);

            for (ServerPlayer p : server.getServer().getPlayerList().getPlayers()) {
               MoonUtil.chat(p, -706485, "lotm.moon.spiritual_forces.mass");
            }

            server.playSound(null, entity.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 4.0F, 0.3F);
         }
      }
   }

   @Override
   public int getNPCSelectedAbility(LivingEntity entity, Level level) {
      return NPCAI.attack(entity, 40.0) ? 0 : -1;
   }
}
