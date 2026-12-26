package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.field.MoonFields;
import de.jakob.lotm.beyonders.abilities.moon.menu.MoonChoices;
import de.jakob.lotm.beyonders.abilities.moon.symbolism.MoonSymbolism;
import de.jakob.lotm.entity.custom.ability_entities.BigMoonEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class MoonAuthorityAbility extends SelectableAbility {
   private static final int MOON_TICKS = 1200;
   private static final String COLOUR = "moon_colour";
   private static final Map<String, Integer> COLOURS = new LinkedHashMap<>();

   public MoonAuthorityAbility(String id) {
      super(id, 30.0F);
      this.hasOptimalDistance = false;
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 1));
   }

   @Override
   protected float getSpiritualityCost() {
      return 3000.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.moon_authority.silver",
         "ability.lotmcraft.moon_authority.red",
         "ability.lotmcraft.moon_authority.blood",
         "ability.lotmcraft.moon_authority.colour"
      };
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
      if (level instanceof ServerLevel server) {
         switch (selected) {
            case 0:
               moon(server, entity, entity.position(), MoonFields.Type.SILVER_MOON, 64.0, 14214399);
               break;
            case 1:
               this.red(server, entity);
               break;
            case 2:
               moon(server, entity, entity.position(), MoonFields.Type.BLOOD_MOON, 48.0, 9046554);
               break;
            case 3:
               if (!(entity instanceof ServerPlayer player)) {
                  return;
               }

               ArrayList entries = new ArrayList();
               COLOURS.forEach(
                  (key, rgb) -> entries.add(
                     new MoonChoices.Entry(key, Component.translatable("gui.lotmcraft.moon.colour." + key).withColor(rgb == 0 ? -1 : 0xFF000000 | rgb))
                  )
               );
               MoonChoices.open(player, "moon_colour", Component.translatable("gui.lotmcraft.moon.colour"), entries);
               AbilityUtil.refund(player, this);
         }
      }
   }

   private static void moon(ServerLevel level, LivingEntity entity, Vec3 at, MoonFields.Type type, double radius, int color) {
      MoonFields.removeOwned(level, entity.getUUID(), type);
      MoonFields.add(level, entity, at, radius, type, 1200, false);
      MoonFx.send(level, MoonFx.Kind.RING, at, (float)radius, color, 30);
      MoonFx.send(level, MoonFx.Kind.SIGIL, at, 5.0F, color, 50);
      level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 3.0F, type == MoonFields.Type.SILVER_MOON ? 1.4F : 0.5F);
      level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 3.0F, 0.5F);
   }

   private void red(ServerLevel level, LivingEntity entity) {
      Vec3 target = AbilityUtil.getTargetLocation(entity, 64, 1.5F, true);
      if (level.getEntitiesOfClass(BigMoonEntity.class, entity.getBoundingBox().inflate(100.0)).isEmpty()) {
         BigMoonEntity moon = new BigMoonEntity(level, 90.0F * this.multiplier(entity), BeyonderData.isGriefingEnabled(entity), entity.getUUID(), 400);
         moon.setPos(target.x, target.y + 25.0, target.z);
         level.addFreshEntity(moon);
      }

      moon(level, entity, target, MoonFields.Type.FULL_MOON, MoonlightEnvironmentAbility.radius(1), 15214142);
   }

   @Override
   public int getNPCSelectedAbility(LivingEntity entity, Level level) {
      return NPCAI.attack(entity, 40.0) ? this.npcPick(entity, new int[]{1, 2}) : -1;
   }

   static {
      COLOURS.put("none", 0);
      COLOURS.put("silver", 14214399);
      COLOURS.put("crimson", 15212602);
      COLOURS.put("rose", 15755944);
      COLOURS.put("violet", 10119904);
      COLOURS.put("gold", 16765562);
      COLOURS.put("azure", 6990064);
      COLOURS.put("jade", 7004328);
      MoonChoices.register("moon_colour", (player, key) -> {
         Integer tint = COLOURS.get(key);
         if (tint != null) {
            MoonSymbolism.setTint(player.server, tint);
            MoonUtil.msg(player, tint == 0 ? -2562817 : 0xFF000000 | tint, "lotm.moon.authority.colour_set");
         }
      });
   }
}
