package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class EyeTorrentAbility extends Ability {
   private static final int RADIUS = 24;

   public EyeTorrentAbility(String id) {
      super(id, 50.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.canBeImitated = false;
      this.optimalDistance = 16.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 3000.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity caster) {
      if (level instanceof ServerLevel serverLevel) {
         HermitFieldEntity.spawn(serverLevel, 16, caster.position(), 24.0F, 60).owner(caster).follow(caster, 0.0);
         FxHandler.play(serverLevel, "hermit_eye_torrent", caster.position(), 1.0);
         HermitHigh.set(caster, HermitHigh.State.VANISHED, 60);
         caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, false, false));
         PacketHandler.sendToAllPlayers(HermitHighPacket.entity((byte)0, caster.getId(), 60));
         serverLevel.playSound(null, caster.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 2.0F, 0.5F);
         serverLevel.playSound(null, caster.blockPosition(), SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 2.0F, 0.4F);
         ServerScheduler.scheduleDelayed(20, () -> {
            if (caster.isAlive()) {
               for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, serverLevel, caster.position(), 24.0)) {
                  if (AbilityUtil.mayDamage(caster, e) && !Reenactments.isAlly(caster, e)) {
                     boolean weak = !BeyonderData.isBeyonder(e) || BeyonderData.getSequence(e) >= 4;
                     e.invulnerableTime = 0;
                     e.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.MIND_BASED, caster), 40.0F);
                     if (weak && e.isAlive() && e.getHealth() < e.getMaxHealth() * 0.25F) {
                        FxHandler.play(serverLevel, "hermit_knowledge_flood", e.getEyePosition(), 1.2);
                        serverLevel.playSound(null, e.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.5F, 0.5F);
                        e.invulnerableTime = 0;
                        e.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.MIND_BASED, caster), e.getHealth() + e.getAbsorptionAmount() + 100.0F);
                     } else if (e.isAlive()) {
                        HermitHigh.stun(caster, e, 80, 80);
                     }
                  }
               }

               serverLevel.playSound(null, caster.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.2F, 0.5F);
            }
         }, serverLevel);
      }
   }
}
