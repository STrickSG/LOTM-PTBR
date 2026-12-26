package de.jakob.lotm.beyonders.rituals.impl;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.moon.MoonCorruption;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonState;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.blood.MoonBlood;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.rituals.RitualResultHandler;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class RitualMoon implements RitualResultHandler {
   @Override
   public void perform(Map<String, Object> params, ServerPlayer player, BlockPos ritualCenter) {
      this.perform(params, player, ritualCenter, List.of());
   }

   @Override
   public void perform(Map<String, Object> params, ServerPlayer player, BlockPos center, List<ItemStack> sacrifices) {
      Object kind = params == null ? null : params.get("kind");
      if ("moons_blessing".equals(kind)) {
         ServerLevel level = player.serverLevel();
         boolean blood = sacrifices.stream().anyMatch(s -> MoonBlood.isMoonBlood(s) && MoonBlood.sequence(s) == 5);
         if (!blood) {
            MoonUtil.chat(player, -6090721, "lotm.moon.ritual.blessing.wrong_blood");
         } else {
            ((SanityComponent)player.getData(ModAttachments.SANITY_COMPONENT)).increaseSanityAndSyncIgnoreSequence(-0.8F, player);
            MoonCorruption.atLeast(player, CorruptionTier.NORMAL);
            MoonState.bless(player);
            MoonFx.send(level, MoonFx.Kind.SIGIL, Vec3.atBottomCenterOf(center.above()), 3.0F, 14688314, 60);
            MoonFx.send(level, MoonFx.Kind.FLASH, player.position().add(0.0, 1.0, 0.0), 2.2F, 16735856, 20);
            level.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2F, 1.2F);
            MoonUtil.chat(player, -2562817, "lotm.moon.blessing.granted");
         }
      }
   }
}
