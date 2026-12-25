package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class MysticalReenactmentAbility extends SelectableAbility {
   private static final Random RANDOM = new Random();
   private final Map<UUID, Long> avalonReady = new HashMap<>();

   public MysticalReenactmentAbility(String id) {
      super(id, 1.5F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedByNPC = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.optimalDistance = 16.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 4));
   }

   @Override
   protected float getSpiritualityCost() {
      return 120.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return wheel().stream().map(Reenactment::key).toArray(String[]::new);
   }

   private static List<Reenactment> wheel() {
      List<Reenactment> out = new ArrayList<>();

      for (Reenactment r : Reenactment.values()) {
         if (!r.passive()) {
            out.add(r);
         }
      }

      return out;
   }

   public static List<Reenactment> known(LivingEntity entity) {
      List<Reenactment> out = new ArrayList<>();
      if (!HermitUtil.isHermit(entity)) {
         return out;
      } else {
         HermitComponent data = HermitUtil.data(entity);
         int seq = HermitUtil.sequence(entity);

         for (Reenactment r : wheel()) {
            if (data.knows(r.id) && seq <= r.minSequence) {
               out.add(r);
            }
         }

         return out;
      }
   }

   @Override
   public String[] getSequenceDependantAbilityNames(LivingEntity entity, int sequence) {
      List<Reenactment> known = known(entity);
      return known.isEmpty() ? new String[]{"ability.lotmcraft.mystical_reenactment.none"} : known.stream().map(Reenactment::key).toArray(String[]::new);
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
      if (level instanceof ServerLevel serverLevel) {
         List known = known(entity);
         if (index >= 0 && index < known.size()) {
            Reenactment r = (Reenactment)known.get(index);
            HermitComponent data = HermitUtil.data(entity);
            long day = HermitHigh.day(level);
            boolean mentorThread = r == Reenactment.ARIADNES_THREAD && HermitUtil.atLeast(entity, 0);
            if (mentorThread) {
               BeyonderData.incrementSpirituality(entity, this.getSpiritualityCost());
            }

            boolean free = mentorThread || HermitHigh.inKingdom(entity) || entity instanceof Player p && p.hasInfiniteMaterials();
            int charges = r.charges(entity);
            if (r == Reenactment.AVALON && !free) {
               long left = this.avalonReady.getOrDefault(entity.getUUID(), 0L) - level.getGameTime();
               if (left > 0L && level.dimension() != Reenactments.REALM) {
                  HermitUtil.warn(entity, "lotm.hermit.recovering", (left + 19L) / 20L);
                  this.refund(entity);
                  return;
               }
            } else if (charges > 0 && !free && data.chargesUsed(r.id, day) >= charges) {
               HermitUtil.warn(entity, "lotm.hermit.reenactment.no_charges", Component.translatable(r.key()));
               this.refund(entity);
               return;
            }

            float power = HermitHigh.reenactmentPower(entity, r);
            if (!Reenactments.cast(serverLevel, entity, r, power, null)) {
               this.refund(entity);
            } else {
               if (r == Reenactment.AVALON) {
                  this.avalonReady.put(entity.getUUID(), level.getGameTime() + 1200L);
               } else if (charges > 0 && !free) {
                  data.useCharge(r.id, day);
                  HermitUtil.sync(entity);
               }

               afterCast(serverLevel, entity, r, free ? -1 : Math.max(0, charges - data.chargesUsed(r.id, day)));
            }
         } else {
            HermitUtil.warn(entity, "lotm.hermit.reenactment.none_known");
            this.refund(entity);
         }
      }
   }

   public static boolean castFree(ServerLevel level, LivingEntity caster, Reenactment r, LivingEntity target) {
      if (!r.passive() && r != Reenactment.AVALON && r != Reenactment.ARIADNES_THREAD) {
         boolean ok = Reenactments.cast(level, caster, r, HermitHigh.reenactmentPower(caster, r), target);
         if (ok) {
            afterCast(level, caster, r, -1);
         }

         return ok;
      } else {
         return false;
      }
   }

   private static void afterCast(ServerLevel level, LivingEntity entity, Reenactment r, int left) {
      FxHandler.play(level, "hermit_cast", entity.position().add(0.0, 0.1, 0.0), 1.0);
      level.playSound(null, entity.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.2F, 0.6F);
      HermitUtil.act(entity, "use_reenactment");
      if (left >= 0 && r.charges(entity) > 0) {
         HermitUtil.message(entity, "lotm.hermit.reenactment.cast", Component.translatable(r.key()), left, r.charges(entity));
      }

      if (r.retaliation && !HermitHigh.blessed(entity)) {
         float chance = switch (r) {
            case FEAST_OF_BETRAYAL -> 0.2F;
            case SUN_AND_SHADOW -> 0.25F;
            default -> 0.3F;
         };
         if (RANDOM.nextFloat() < chance) {
            HermitHigh.retaliate(entity, r);
         }
      }
   }

   private void refund(LivingEntity entity) {
      if (entity instanceof Player player) {
         AbilityUtil.refund(player, this);
      }
   }
}
