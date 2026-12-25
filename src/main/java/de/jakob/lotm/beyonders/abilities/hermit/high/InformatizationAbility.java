package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class InformatizationAbility extends ToggleAbility {
   public InformatizationAbility(String id) {
      super(id);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedByNPC = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.canBeImitated = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 2));
   }

   @Override
   protected float getSpiritualityCost() {
      return 40.0F;
   }

   public static boolean flagged(LivingEntity e) {
      return e instanceof Player && HermitUtil.data(e).flag((byte)8);
   }

   public static void enter(ServerLevel level, LivingEntity e) {
      HermitUtil.data(e).setFlag((byte)8, true);
      HermitUtil.sync(e);
      HermitHigh.informatize(e);
      e.fallDistance = 0.0F;
      PacketHandler.sendToAllPlayers(HermitHighPacket.entity((byte)1, e.getId(), Integer.MAX_VALUE));
      FxHandler.playOnBody(level, "hermit_knowledge_flood", e);
      level.playSound(null, e.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1.2F, 0.5F);
      level.playSound(null, e.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.5F, 0.6F);
      HermitUtil.act(e, "informatize");
   }

   public static void exit(ServerLevel level, LivingEntity e) {
      if (HermitUtil.data(e).flag((byte)8)) {
         HermitUtil.data(e).setFlag((byte)8, false);
         HermitUtil.sync(e);
         HermitHigh.reform(e);
         PacketHandler.sendToAllPlayers(HermitHighPacket.entity((byte)1, e.getId(), 0));
         if (!level.noCollision(e)) {
            Vec3 free = HermitHigh.hiddenSpot(level, e.position(), 4);
            e.teleportTo(free.x, free.y, free.z);
         }

         FxHandler.playOnBody(level, "hermit_knowledge_settle", e);
         level.playSound(null, e.blockPosition(), SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, SoundSource.PLAYERS, 1.0F, 0.8F);
      }
   }

   public static void enterTimed(ServerLevel level, LivingEntity e, int ticks) {
      if (!flagged(e)) {
         enter(level, e);
         ServerScheduler.scheduleDelayed(ticks, () -> exit(level, e), level);
      }
   }

   @Override
   public void start(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof Player) {
         enter(serverLevel, entity);
      }
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel) {
         entity.fallDistance = 0.0F;
         if (!HermitUtil.spend(entity, 5.0F)) {
            this.cancel(serverLevel, entity);
         }
      }
   }

   @Override
   public void stop(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel) {
         exit(serverLevel, entity);
      }
   }
}
