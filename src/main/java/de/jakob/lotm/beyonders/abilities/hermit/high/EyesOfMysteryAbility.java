package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.abilities.moon.menu.MoonChoices;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitSightPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class EyesOfMysteryAbility extends SelectableAbility {
   private static final int EYE_TICKS = 12000;
   private static final int VIEW_TICKS = 200;
   private static final Map<UUID, List<HermitFieldEntity>> EYES = new ConcurrentHashMap<>();
   private static final Map<UUID, EyesOfMysteryAbility.View> VIEWS = new ConcurrentHashMap<>();
   private static final String MENU = "hermit_eye_view";

   public EyesOfMysteryAbility(String id) {
      super(id, 1.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedByNPC = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.doesNotIncreaseDigestion = true;
      this.hasOptimalDistance = false;
      MoonChoices.register("hermit_eye_view", this::pick);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 4));
   }

   @Override
   protected float getSpiritualityCost() {
      return 20.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.eyes_of_mystery.toggle", "ability.lotmcraft.eyes_of_mystery.plant", "ability.lotmcraft.eyes_of_mystery.view"};
   }

   public static int maxEyes(LivingEntity entity) {
      return HermitUtil.atLeast(entity, 3) ? 3 : 1;
   }

   public static boolean eyesOpen(LivingEntity entity) {
      return !HermitUtil.data(entity).flag((byte)1);
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
      if (!(level instanceof ServerLevel serverLevel)) {
         return;
      }
      switch (index) {
         case 0:
            this.toggle(serverLevel, entity);
            break;
         case 1:
            this.plant(serverLevel, entity);
            break;
         case 2:
            this.view(serverLevel, entity);
      }
   }

   private void toggle(ServerLevel level, LivingEntity entity) {
      HermitComponent data = HermitUtil.data(entity);
      boolean close = !data.flag((byte)1);
      data.setFlag((byte)1, close);
      HermitUtil.sync(entity);
      level.playSound(
         null, entity.blockPosition(), close ? SoundEvents.ENDER_EYE_DEATH : SoundEvents.ENDER_EYE_LAUNCH, SoundSource.PLAYERS, 0.8F, close ? 0.6F : 1.2F
      );
      HermitFieldEntity.openEye(level, entity, close ? 2 : 0, 0.75F, close ? 22 : 40);
      if (!close) {
         FxHandler.playAtHead(level, "hermit_eye_open", entity);
      }

      HermitUtil.message(entity, close ? "lotm.hermit.eyes.closed" : "lotm.hermit.eyes.opened");
   }

   private static List<HermitFieldEntity> eyes(LivingEntity owner) {
      List<HermitFieldEntity> list = EYES.computeIfAbsent(owner.getUUID(), k -> new ArrayList<>());
      list.removeIf(f -> !f.isAlive());
      return list;
   }

   private void plant(ServerLevel level, LivingEntity entity) {
      LivingEntity target = AbilityUtil.getTargetEntity(entity, 4, 1.2F, true, true);
      if (target == null) {
         HermitUtil.warn(entity, "lotm.hermit.eyes.touch");
         this.refund(entity);
         return;
      }
      List<HermitFieldEntity> list = eyes(entity);

      while (list.size() >= maxEyes(entity)) {
         list.remove(0).discard();
      }

      HermitFieldEntity eye = HermitFieldEntity.spawn(level, 18, target.position(), 1.0F, 12000).owner(entity).target(target).follow(target, 0.0);
      list.add(eye);
      if (entity instanceof ServerPlayer player) {
         FxHandler.playFor(player, "hermit_eye_plant", FxHandler.chest(target), 1.0);
      }

      level.playSound(null, target.blockPosition(), SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 0.3F, 1.8F);
      HermitUtil.message(entity, "lotm.hermit.eyes.planted", target.getDisplayName(), list.size(), maxEyes(entity));
   }

   private void view(ServerLevel level, LivingEntity entity) {
      if (!(entity instanceof ServerPlayer player)) {
         return;
      }
      if (VIEWS.containsKey(player.getUUID())) {
         endView(player);
         this.refund(entity);
         return;
      }
      if (ControllingUtils.isProjecting(player) || ControllingUtils.isControlling(player)) {
         HermitUtil.warn(entity, "lotm.hermit.eyes.busy");
         this.refund(entity);
         return;
      }
      List<HermitFieldEntity> list = eyes(entity);
      if (list.isEmpty()) {
         HermitUtil.warn(entity, "lotm.hermit.eyes.none");
         this.refund(entity);
         return;
      }
      if (list.size() == 1) {
         this.viewEye(level, player, list.get(0));
         return;
      }
      List<MoonChoices.Entry> entries = new ArrayList<>();

      for (HermitFieldEntity eye : list) {
         Entity host = host(level, eye);
         Component label = host.level() == level
            ? Component.translatable("lotm.hermit.eyes.choice", new Object[]{host.getDisplayName(), (int)player.distanceTo(host)})
            : Component.translatable("lotm.hermit.eyes.choice_far", new Object[]{host.getDisplayName()});
         entries.add(new MoonChoices.Entry(eye.getUUID().toString(), label));
      }

      MoonChoices.open(player, "hermit_eye_view", Component.translatable("lotm.hermit.eyes.choose"), entries);
   }

   private void pick(ServerPlayer player, String key) {
      if (VIEWS.containsKey(player.getUUID()) || ControllingUtils.isProjecting(player) || ControllingUtils.isControlling(player)) {
         return;
      }
      for (HermitFieldEntity eye : eyes(player)) {
         if (eye.getUUID().toString().equals(key)) {
            this.viewEye(player.serverLevel(), player, eye);
            return;
         }
      }

      HermitUtil.warn(player, "lotm.hermit.eyes.none");
   }

   private void viewEye(ServerLevel level, ServerPlayer player, HermitFieldEntity eye) {
      LivingEntity entity = player;
      Entity host = host(level, eye);
      if (host.level() != level) {
         HermitUtil.warn(entity, "lotm.hermit.eyes.far");
         this.refund(entity);
         return;
      }
      if (host instanceof LivingEntity living) {
         if (!ControllingUtils.startSpiritProjection(player, living)) {
            HermitUtil.warn(entity, "lotm.hermit.eyes.busy");
            this.refund(entity);
            return;
         }

         boolean far = player.distanceTo(living) > 48.0F;
         if (far) {
            player.setCamera(player);
            player.teleportTo(level, living.getX(), living.getY(), living.getZ(), player.getYRot(), player.getXRot());
         }

         long now = level.getGameTime();
         VIEWS.put(player.getUUID(), new EyesOfMysteryAbility.View(living.getUUID(), now + 200L, now + (far ? 10 : 0)));
      }

      PacketHandler.sendToPlayer(player, HermitSightPacket.at((byte)0, host.position(), 18.0F, 200));
      FxHandler.play(level, "hermit_scrying", host.position(), 0.6);
      HermitFieldEntity.openEye(level, entity, 0, 0.75F, 40);
      HermitUtil.message(entity, "lotm.hermit.eyes.viewing", host.getDisplayName());
   }

   private static Entity host(ServerLevel level, HermitFieldEntity eye) {
      if (eye.follow != null) {
         return eye.follow;
      } else {
         Entity host = level.getEntity(eye.targetId());
         return (Entity)(host == null ? eye : host);
      }
   }

   @SubscribeEvent
   public static void onHostJoin(EntityJoinLevelEvent event) {
      if (!(event.getLevel() instanceof ServerLevel level) || EYES.isEmpty()) {
         return;
      }
      Entity joined = event.getEntity();

      for (Entry<UUID, List<HermitFieldEntity>> entry : EYES.entrySet()) {
         for (HermitFieldEntity eye : entry.getValue()) {
            if (eye.follow == null || eye.follow == joined || !eye.follow.getUUID().equals(joined.getUUID())) {
               continue;
            }
            UUID owner = entry.getKey();
            ServerScheduler.scheduleDelayed(1, () -> moveEye(level, owner, eye, joined), level);
         }
      }
   }

   private static void moveEye(ServerLevel level, UUID ownerId, HermitFieldEntity eye, Entity host) {
      List<HermitFieldEntity> list = EYES.get(ownerId);
      int index = list == null ? -1 : list.indexOf(eye);
      if (index < 0) {
         return;
      }
      int life = eye.life() - eye.tickCount;
      eye.discard();
      if (life <= 0 || !host.isAlive() || host.level() != level) {
         list.remove(index);
         return;
      }
      Entity owner = level.getServer().getPlayerList().getPlayer(ownerId);
      list.set(index, HermitFieldEntity.spawn(level, 18, host.position(), 1.0F, life).owner(owner).target(host).follow(host, 0.0));
   }

   private static void endView(ServerPlayer player) {
      if (VIEWS.remove(player.getUUID()) != null) {
         ControllingUtils.endSpiritProjection(player, true);
      }
   }

   @SubscribeEvent
   public static void onViewerTick(Post event) {
      if (!(event.getEntity() instanceof ServerPlayer player)) {
         return;
      }
      EyesOfMysteryAbility.View view = VIEWS.get(player.getUUID());
      if (view == null) {
         return;
      }
      if (!ControllingUtils.isProjecting(player)) {
         VIEWS.remove(player.getUUID());
         return;
      }
      ServerLevel level = player.serverLevel();
      long now = level.getGameTime();
      Entity found = level.getEntity(view.host());
      if (!(found instanceof LivingEntity host)
         || !host.isAlive()
         || now >= view.until()
         || now >= view.attachAt() && player.isShiftKeyDown()) {
         endView(player);
         return;
      }
      if (now >= view.attachAt() && player.getCamera() != host) {
         player.setCamera(host);
      }
   }

   @SubscribeEvent
   public static void onViewerLogout(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         endView(player);
      }
   }

   public static List<HermitFieldEntity> plantedBy(UUID owner) {
      List<HermitFieldEntity> list = EYES.getOrDefault(owner, List.of());
      return list.stream().filter(Entity::isAlive).toList();
   }

   private void refund(LivingEntity entity) {
      if (entity instanceof Player player) {
         AbilityUtil.refund(player, this);
      }
   }

   private record View(UUID host, long until, long attachAt) {
   }
}
