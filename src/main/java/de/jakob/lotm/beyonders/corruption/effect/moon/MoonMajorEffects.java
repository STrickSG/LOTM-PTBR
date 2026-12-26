package de.jakob.lotm.beyonders.corruption.effect.moon;

import de.jakob.lotm.beyonders.abilities.moon.MoonCorruption;
import de.jakob.lotm.beyonders.abilities.moon.MoonMobs;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class MoonMajorEffects implements CorruptionEffectProvider {
   private static final String TIMER = "moon_attention";
   private static final int COOLDOWN = 12000;

   @Override
   public String getPathway() {
      return "moon";
   }

   @Override
   public CorruptionTier minimumTier() {
      return CorruptionTier.MAJOR;
   }

   @Override
   public void tick(ServerPlayer player, CorruptionTier tier) {
      if (player.isCreative() || player.isSpectator()) {
         return;
      }
      if (TriggerTimers.trigger(player, TIMER, COOLDOWN)) {
         attention(player);
      }
   }

   public static void rollOnSummon(LivingEntity caster) {
      if (!(caster instanceof ServerPlayer player)) {
         return;
      }
      if (MoonCorruption.tier(player).level() < CorruptionTier.MAJOR.level()) {
         return;
      }
      if (player.getRandom().nextFloat() < 0.01F) {
         attention(player);
      }
   }

   public static void attention(ServerPlayer player) {
      ServerLevel level = player.serverLevel();
      int seq = BeyonderData.isBeyonder(player) ? BeyonderData.getSequence(player) : 9;
      double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
      Vec3 pos = player.position().add(Math.cos(angle) * 6.0, 0.5, Math.sin(angle) * 6.0);
      String form = MoonMobs.ATTENTION_FORMS.get(player.getRandom().nextInt(MoonMobs.ATTENTION_FORMS.size()));
      BeyonderNPCEntity npc = MoonMobs.spawnFormNpc(level, pos, MoonMobs.randomPathway(player.getRandom()), seq, true, form);
      npc.setTarget(player);
      level.sendParticles(MoonUtil.BLOOD_DUST, pos.x, pos.y + 1.0, pos.z, 40, 0.6, 1.0, 0.6, 0.03);
      level.playSound(null, npc.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 1.2F, 0.7F);
      MoonUtil.msg(player, "lotm.moon.corruption.attention");
   }
}
