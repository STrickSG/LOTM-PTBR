package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class LandOfFairyTalesAbility extends Ability {
   private static final float RADIUS = 48.0F;
   private static final int TICKS = 2400;

   public LandOfFairyTalesAbility(String id) {
      super(id, 600.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedByNPC = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.hasOptimalDistance = false;
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 5000.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel) {
         HermitFieldEntity kingdom = HermitFieldEntity.spawn(serverLevel, 14, entity.position(), 48.0F, 2400).owner(entity);
         kingdom.tick(f -> {
            if (f.tickCount % 40 == 0 && entity instanceof ServerPlayer player && entity.isAlive()) {
               for (LivingEntity e : serverLevel.getEntitiesOfClass(LivingEntity.class, f.getBoundingBox().inflate(48.0))) {
                  if (e != entity && f.inside(e.position())) {
                     PacketHandler.sendToPlayer(player, new HermitHighPacket((byte)4, e.getId(), 50, 4.0F, 0.0, 0.0, 0.0, e.getName().getString()));
                  }
               }
            }
         });
         FxHandler.playWide(serverLevel, "hermit_fairy_open", entity.position().add(0.0, 0.1, 0.0), 1.0, 96.0);
         serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0F, 0.6F);
         serverLevel.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2.0F, 0.5F);
         HermitUtil.message(entity, "lotm.hermit.kingdom.cast");
         HermitUtil.act(entity, "use_reenactment");
      }
   }
}
