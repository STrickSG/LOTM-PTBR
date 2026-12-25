package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.field.MoonFields;
import de.jakob.lotm.beyonders.acting.method.MoonActing;
import de.jakob.lotm.entity.custom.ability_entities.BigMoonEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class MoonlightEnvironmentAbility extends SelectableAbility {
   private static final int DURATION = 1200;

   public MoonlightEnvironmentAbility(String id) {
      super(id, 45.0F);
      this.moonSealable = true;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 5));
   }

   @Override
   protected float getSpiritualityCost() {
      return 180.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.moonlight_environment.full_moon", "ability.lotmcraft.moonlight_environment.eclipse"};
   }

   public static double radius(int seq) {
      return seq <= 2 ? 72.0 : 30.0;
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
      if (level instanceof ServerLevel server) {
         if (MoonFields.daylightAt(server, entity.position())) {
            MoonUtil.fail(entity, this, "lotm.moon.environment.daylight");
         } else {
            MoonFields.Type type = selected == 1 ? MoonFields.Type.ECLIPSE : MoonFields.Type.FULL_MOON;
            MoonFields.removeOwned(server, entity.getUUID(), MoonFields.Type.FULL_MOON);
            MoonFields.removeOwned(server, entity.getUUID(), MoonFields.Type.ECLIPSE);
            int seq = AbilityUtil.getSeqWithArt(entity, this);
            double radius = radius(seq);
            MoonFields.add(server, entity, entity.position(), radius, type, 1200, false);
            if (type == MoonFields.Type.FULL_MOON
               && seq <= 3
               && server.getEntitiesOfClass(BigMoonEntity.class, entity.getBoundingBox().inflate(radius)).isEmpty()) {
               BigMoonEntity moon = new BigMoonEntity(server, 0.0F, false, entity.getUUID(), 1200);
               moon.setPos(entity.getX(), entity.getY() + 45.0, entity.getZ());
               server.addFreshEntity(moon);
            }

            int color = type == MoonFields.Type.ECLIPSE ? 14688314 : 15214142;
            MoonFx.send(server, MoonFx.Kind.SIGIL, entity.position(), 4.5F, color, 50);
            MoonFx.send(server, MoonFx.Kind.RING, entity.position(), (float)radius, color, 40);
            server.playSound(
               null,
               entity.blockPosition(),
               type == MoonFields.Type.ECLIPSE ? SoundEvents.WARDEN_HEARTBEAT : SoundEvents.AMETHYST_BLOCK_RESONATE,
               SoundSource.PLAYERS,
               2.0F,
               0.5F
            );
            server.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 0.6F);
            MoonActing.used(entity, "moon_environment", null);
         }
      }
   }

   @Override
   public int getNPCSelectedAbility(LivingEntity entity, Level level) {
      return !NPCAI.attack(entity, 24.0) ? -1 : this.npcPick(entity, new int[]{0, 1});
   }
}
