package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.symbolism.MoonSymbolism;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class MoonSymbolismAbility extends SelectableAbility {
   private static final MoonSymbolism.Phase[] PHASES = new MoonSymbolism.Phase[]{
      MoonSymbolism.Phase.SILVER,
      MoonSymbolism.Phase.STANDARD,
      MoonSymbolism.Phase.CRIMSON,
      MoonSymbolism.Phase.BLOOD,
      MoonSymbolism.Phase.FULL,
      MoonSymbolism.Phase.WANING
   };

   public MoonSymbolismAbility(String id) {
      super(id, 30.0F);
      this.canAlwaysBeUsed = true;
      this.cannotBeStolen = true;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.canBeShared = false;
      this.canBeUsedByNPC = false;
      this.canBeImitated = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 6000.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.moon_symbolism.silver",
         "ability.lotmcraft.moon_symbolism.red",
         "ability.lotmcraft.moon_symbolism.crimson",
         "ability.lotmcraft.moon_symbolism.blood",
         "ability.lotmcraft.moon_symbolism.full",
         "ability.lotmcraft.moon_symbolism.waning"
      };
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
      if (level instanceof ServerLevel server && selected >= 0 && selected < PHASES.length) {
         MoonSymbolism.Phase phase = PHASES[selected];
         MoonSymbolism.setPhase(server.getServer(), phase, entity);
         int rgb = phase.color;
         MoonFx.send(server, MoonFx.Kind.SIGIL, entity.position(), 6.0F, rgb, 60);
         MoonFx.send(server, MoonFx.Kind.SPHERE, entity.position().add(0.0, 1.0, 0.0), 24.0F, rgb, 30);

         for (ServerPlayer p : server.getServer().getPlayerList().getPlayers()) {
            MoonUtil.chat(p, 0xFF000000 | rgb, "lotm.moon.symbolism." + phase.name().toLowerCase(Locale.ROOT));
            p.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.AMBIENT, 0.8F, 0.4F);
         }

         server.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 4.0F, 0.4F);
      }
   }
}
