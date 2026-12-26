package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonCorruption;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonLife;
import de.jakob.lotm.beyonders.abilities.moon.MoonState;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.rituals.RitualManager;
import de.jakob.lotm.beyonders.rituals.RitualRecipe;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class NatureInteractionAbility extends ToggleAbility {
   public static final String ID = "nature_interaction_ability";
   private static final float CORRUPTION = 20.0F;
   private static final long LINE_WINDOW = 1200L;
   private static final List<String> EXTEND_LIFETIME = List.of(
      "One and only Crimson Moon", "Beauty Who governs life and Spirit", "Bless this ravaged body so that it may serve you longer"
   );
   private static final List<String> MOONS_BLESSING = List.of(
      "Source of all Spirituality", "Progenitor of us all", "Grant blessing of strength to this servant of yours"
   );
   private static final Map<UUID, Deque<NatureInteractionAbility.Line>> SPOKEN = new ConcurrentHashMap<>();

   public NatureInteractionAbility(String id) {
      super(id);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInArtifact = false;
      this.canBeShared = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 4));
   }

   @Override
   protected float getSpiritualityCost() {
      return 0.0F;
   }

   @Override
   public void start(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         SPOKEN.remove(entity.getUUID());
         MoonUtil.msg(entity, -2562817, "lotm.moon.nature.listening");
         level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.5F);
      }
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (level.isClientSide || !(entity instanceof Player player)) return;
      if (player.isCreative()) return;

      float upkeep = BeyonderData.getMaxSpirituality(player) * 6.0E-4F * 2.0F * this.tickRate;
      if (BeyonderData.getSpirituality(player) <= upkeep) {
         this.cancel((ServerLevel)level, entity);
         return;
      }

      BeyonderData.reduceSpirituality(player, upkeep);
      if (entity.tickCount % 40 < this.tickRate && level instanceof ServerLevel server) {
         server.sendParticles(MoonUtil.MOON_DUST, entity.getX(), entity.getY(1.1), entity.getZ(), 3, 0.5, 0.4, 0.5, 0.0);
      }
   }

   @Override
   public void stop(Level level, LivingEntity entity) {
      SPOKEN.remove(entity.getUUID());
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return false;
   }

   @SubscribeEvent
   public static void onChat(ServerChatEvent event) {
      ServerPlayer player = event.getPlayer();
      if (LOTMCraft.abilityHandler.getById("nature_interaction_ability") instanceof ToggleAbility nature && nature.isActiveForEntity(player)) {
         long now = player.serverLevel().getGameTime();
         Deque<NatureInteractionAbility.Line> lines = SPOKEN.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>());
         lines.addLast(new NatureInteractionAbility.Line(event.getRawText(), now));

         while (lines.size() > 3) {
            lines.removeFirst();
         }

         lines.removeIf(lx -> now - lx.at > 1200L);
         if (lines.size() >= 3) {
            List<String> spoken = new ArrayList<>();

            for (NatureInteractionAbility.Line l : lines) {
               spoken.add(normalise(l.text));
            }

            ServerScheduler.scheduleDelayed(1, () -> recite(player, spoken), player.serverLevel());
         }
      }
   }

   private static void recite(ServerPlayer player, List<String> spoken) {
      if (player.isAlive()) {
         ServerLevel level = player.serverLevel();
         Vec3 front = player.position().add(player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(2.5));
         if (matches(spoken, EXTEND_LIFETIME)) {
            SPOKEN.remove(player.getUUID());
            MoonLife.spawnBlessing(level, player, front);
            MoonCorruption.minorOrProgress(player, 30.0F);
         } else if (matches(spoken, MOONS_BLESSING)) {
            SPOKEN.remove(player.getUUID());
            moonsBlessing(player);
         } else {
            int seq = BeyonderData.getSequence(player);

            for (RitualRecipe ritual : RitualManager.getRituals().values()) {
               if (ritual.honorific() != null
                  && ritual.honorific().lines() != null
                  && ritual.honorific().lines().size() == 3
                  && matches(spoken, ritual.honorific().lines())) {
                  SPOKEN.remove(player.getUUID());
                  if (seq > ritual.conditions().minSequence()) {
                     MoonUtil.msg(player, -6090721, "lotm.moon.nature.too_weak");
                     return;
                  }

                  MoonFx.send(level, MoonFx.Kind.SIGIL, front, 2.2F, 15214142, 40);
                  RitualManager.performRitual(ritual, player, BlockPos.containing(front), List.of());
                  MoonCorruption.addProgress(player, 20.0F);
                  return;
               }
            }
         }
      }
   }

   private static void moonsBlessing(ServerPlayer player) {
      SanityComponent sanity = (SanityComponent)player.getData(ModAttachments.SANITY_COMPONENT);
      sanity.increaseSanityAndSync(-0.3F, player);
      MoonCorruption.minorOrProgress(player, 60.0F);
      MoonState.bless(player);
      ServerLevel level = player.serverLevel();
      MoonFx.send(level, MoonFx.Kind.SIGIL, player.position(), 3.0F, 15214142, 50);
      MoonFx.send(level, MoonFx.Kind.FLASH, player.position().add(0.0, 1.0, 0.0), 2.2F, 16735856, 20);
      level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2F, 1.2F);
      MoonUtil.msg(player, -2562817, "lotm.moon.blessing.granted");
   }

   private static boolean matches(List<String> spoken, List<String> lines) {
      for (int i = 0; i < 3; i++) {
         if (!spoken.get(i).equals(normalise(lines.get(i)))) {
            return false;
         }
      }

      return true;
   }

   private static String normalise(String s) {
      return s.toLowerCase(Locale.ROOT).replace(",", "").replace(".", "").replaceAll("\\s+", " ").strip();
   }

   private record Line(String text, long at) {
   }
}
