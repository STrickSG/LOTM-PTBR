package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class HidingAbility extends SelectableAbility {
   public static final int MAX_OTHERS = 5;
   private static final int AREA_TICKS = 2400;
   private static final float AREA_RADIUS = 32.0F;
   private static final Random RANDOM = new Random();
   private static final Map<UUID, List<UUID>> HIDING = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> IN_AREA = new ConcurrentHashMap<>();

   public HidingAbility(String id) {
      super(id, 1.0F);
      this.canBeCopied = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedByNPC = false;
      this.canBeImitated = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 200.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.hiding.information", "ability.lotmcraft.hiding.area"};
   }

   public static boolean areaHidden(LivingEntity e) {
      return e != null && IN_AREA.containsKey(e.getUUID());
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
      if (!(level instanceof ServerLevel serverLevel)) {
         return;
      }
      if (index == 0) {
         this.hideInformation(serverLevel, entity);
      } else {
         this.hiddenArea(serverLevel, entity);
      }
   }

   private void hideInformation(ServerLevel level, LivingEntity caster) {
      LivingEntity target = AbilityUtil.getTargetEntity(caster, 32, 1.5F, true, true);
      if (target == null) {
         target = caster;
      }

      List<UUID> list = HIDING.computeIfAbsent(caster.getUUID(), k -> new ArrayList<>());
      if (list.contains(target.getUUID())) {
         release(target.getUUID(), list);
         FxHandler.playOnBody(level, "hermit_knowledge_settle", target);
         HermitUtil.message(caster, "lotm.hermit.hiding.released", target.getDisplayName());
         if (caster instanceof Player p) {
            AbilityUtil.refund(p, this);
         }
         return;
      }
      long others = list.stream().filter(u -> !u.equals(caster.getUUID())).count();
      if (target != caster && others >= 5L) {
         HermitUtil.warn(caster, "lotm.hermit.hiding.full", 5);
         if (caster instanceof Player p) {
            AbilityUtil.refund(p, this);
         }
         return;
      }
      list.add(target.getUUID());
      HermitHigh.HIDDEN.put(target.getUUID(), caster.getUUID());
      FxHandler.playOnBody(level, "hermit_fade", target);
      level.playSound(null, target.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.8F, 1.4F);
      HermitUtil.message(caster, "lotm.hermit.hiding.hidden", target.getDisplayName(), list.size());
      if (target != caster) {
         HermitUtil.message(target, "lotm.hermit.hiding.you_are_hidden");
      }
   }

   private static void release(UUID hidden, List<UUID> list) {
      list.remove(hidden);
      HermitHigh.HIDDEN.remove(hidden);
   }

   private static void releaseAll(UUID hider) {
      List<UUID> list = HIDING.remove(hider);
      if (list != null) {
         for (UUID u : list) {
            HermitHigh.HIDDEN.remove(u);
         }
      }
   }

   private void hiddenArea(ServerLevel level, LivingEntity caster) {
      HermitFieldEntity area = HermitFieldEntity.spawn(level, 13, caster.position(), 32.0F, 2400).owner(caster);
      area.tick(
            f -> {
               if (f.tickCount % 10 != 0) {
                  return;
               }
               List<LivingEntity> inside = new ArrayList<>();

               for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, f.getBoundingBox().inflate(32.0))) {
                  if (f.inside(e.position())) {
                     inside.add(e);
                  }
               }

               IN_AREA.values().removeIf(id -> id == f.getId());

               for (LivingEntity e : inside) {
                  IN_AREA.put(e.getUUID(), f.getId());
               }

               for (ServerPlayer viewer : level.players()) {
                  if (f.inside(viewer.position()) || viewer.distanceToSqr(f) > 25600.0) {
                     continue;
                  }
                  if (ConcealmentAuthorityAbility.undivinable(viewer) && contest(caster, viewer)) {
                     continue;
                  }
                  for (LivingEntity e : inside) {
                     if (e == viewer) {
                        continue;
                     }
                     PacketHandler.sendToPlayer(viewer, HermitHighPacket.entity((byte)0, e.getId(), 15));
                  }
               }
            }
         )
         .end(f -> IN_AREA.values().removeIf(id -> id == f.getId()));
      FxHandler.play(level, "hermit_fade", caster.position(), 3.0);
      level.playSound(null, caster.blockPosition(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.PLAYERS, 1.5F, 0.5F);
      HermitUtil.message(caster, "lotm.hermit.hiding.area");
   }

   static boolean contest(LivingEntity hermit, LivingEntity darkness) {
      float h = BeyonderData.getSpirituality(hermit) * (0.75F + RANDOM.nextFloat() * 0.5F);
      float d = BeyonderData.getSpirituality(darkness) * (0.75F + RANDOM.nextFloat() * 0.5F);
      return d > h;
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
         return;
      }
      List<UUID> list = HIDING.get(player.getUUID());
      if (list == null || list.isEmpty()) {
         return;
      }
      if (!HermitUtil.atLeast(player, 0) || !HermitUtil.spend(player, 4.0F * list.size())) {
         releaseAll(player.getUUID());
         HermitUtil.warn(player, "lotm.hermit.hiding.drained");
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      releaseAll(event.getEntity().getUUID());
   }
}
