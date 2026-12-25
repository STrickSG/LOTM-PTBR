package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.source.HermitPryingSource;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class BackupAbility extends Ability {
   public static final int MAX = 3;
   private static final ResourceLocation ENTROPY_ID = ResourceLocation.fromNamespaceAndPath("lotmcraft", "hermit_entropy");
   private static final long DAY_MS = 86400000L;
   private static final Map<UUID, List<HermitFieldEntity>> MARKERS = new ConcurrentHashMap<>();

   public BackupAbility(String id) {
      super(id, 5.0F);
      this.canBeCopied = false;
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
      return new HashMap<>(Map.of("hermit", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 2000.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) {
         return;
      }

      HermitComponent data = HermitUtil.data(player);
      List backups = data.backups();
      if (!player.isShiftKeyDown()) {
         while (backups.size() >= 3) {
            backups.remove(0);
         }

         backups.add(
            new HermitComponent.Backup(
               level.dimension().location().toString(), player.getX(), player.getY(), player.getZ(), player.getHealth(), level.getGameTime()
            )
         );
         HermitUtil.sync(player);
         refreshMarkers(serverLevel, player);
         FxHandler.playOnBody(serverLevel, "hermit_knowledge_settle", player);
         level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.5F, 0.5F);
         level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.8F);
         HermitUtil.message(player, "lotm.hermit.backup.saved", backups.size(), 3);
         return;
      }

      if (backups.isEmpty()) {
         HermitUtil.warn(player, "lotm.hermit.backup.none");
         return;
      }

      HermitComponent.Backup pick = nearest(player, backups);
      backups.remove(pick);
      backups.add(pick);
      data.setFlag((byte)4, true);
      HermitUtil.sync(player);
      refreshMarkers(serverLevel, player);
      level.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.PLAYERS, 1.0F, 1.4F);
      HermitUtil.message(player, "lotm.hermit.backup.activated", (int)pick.x(), (int)pick.y(), (int)pick.z());
   }

   private static HermitComponent.Backup nearest(ServerPlayer player, List<HermitComponent.Backup> backups) {
      String dim = player.level().dimension().location().toString();
      HermitComponent.Backup best = null;
      double bestD = Double.MAX_VALUE;

      for (HermitComponent.Backup b : backups) {
         if (b.dimension().equals(dim)) {
            double d = player.distanceToSqr(b.x(), b.y(), b.z());
            if (d < bestD) {
               bestD = d;
               best = b;
            }
         }
      }

      return best != null ? best : backups.get(backups.size() - 1);
   }

   public static boolean revive(ServerLevel level, ServerPlayer player, DamageSource source) {
      HermitComponent data = HermitUtil.data(player);
      List<HermitComponent.Backup> backups = data.backups();
      if (backups.isEmpty()) {
         return false;
      } else {
         HermitComponent.Backup backup = data.flag((byte)4) ? backups.get(backups.size() - 1) : nearest(player, backups);
         backups.remove(backup);
         data.setFlag((byte)4, false);
         boolean self = source.getEntity() == player;
         data.setEntropy(data.entropy() + (self ? 2 : 1));
         if (data.entropyDecay() <= System.currentTimeMillis()) {
            data.setEntropyDecay(System.currentTimeMillis() + 86400000L);
         }

         HermitUtil.sync(player);
         player.setHealth(1.0F);
         player.removeAllEffects();
         player.clearFire();
         HermitHigh.set(player, HermitHigh.State.VANISHED, 60);
         player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, false, false));
         PacketHandler.sendToAllPlayers(HermitHighPacket.entity((byte)0, player.getId(), 60));
         FxHandler.play(level, "hermit_knowledge_flood", player.position().add(0.0, 1.0, 0.0), 1.5);
         level.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1.5F, 0.4F);
         HermitUtil.message(player, "lotm.hermit.backup.dying");
         ServerScheduler.scheduleDelayed(60, () -> {
            if (player.isAlive()) {
               ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(backup.dimension()));
               ServerLevel to = player.server.getLevel(key);
               if (to == null) {
                  to = level;
               }

               applyEntropy(player);
               player.teleportTo(to, backup.x(), backup.y(), backup.z(), player.getYRot(), player.getXRot());
               player.setHealth(Math.max(1.0F, Math.min(player.getMaxHealth(), backup.health())));
               PacketHandler.sendToAllPlayers(HermitHighPacket.entity((byte)0, player.getId(), 0));
               FxHandler.play(to, "hermit_summon", new Vec3(backup.x(), backup.y(), backup.z()), 1.2);
               to.playSound(null, player.blockPosition(), (SoundEvent)SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
               CorruptionManager.applyCorruption(player, new HermitPryingSource("hermit", 0, 2.0F * data.entropy()), false);
               refreshMarkers(to, player);
               HermitUtil.message(player, "lotm.hermit.backup.revived", data.entropy());
            }
         }, level);
         return true;
      }
   }

   public static void applyEntropy(LivingEntity player) {
      AttributeInstance hp = player.getAttribute(Attributes.MAX_HEALTH);
      if (hp != null) {
         hp.removeModifier(ENTROPY_ID);
         int stacks = HermitUtil.data(player).entropy();
         if (stacks > 0) {
            hp.addPermanentModifier(new AttributeModifier(ENTROPY_ID, -0.05 * Math.min(stacks, 15), Operation.ADD_MULTIPLIED_TOTAL));
         }

         if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
         }
      }
   }

   private static void refreshMarkers(ServerLevel level, ServerPlayer player) {
      List<HermitFieldEntity> old = MARKERS.remove(player.getUUID());
      if (old != null) {
         old.forEach(Entity::discard);
      }

      List<HermitFieldEntity> list = new ArrayList<>();
      List<HermitComponent.Backup> backups = HermitUtil.data(player).backups();
      String dim = level.dimension().location().toString();

      for (int i = 0; i < backups.size(); i++) {
         HermitComponent.Backup b = backups.get(i);
         if (b.dimension().equals(dim) && !(player.distanceToSqr(b.x(), b.y(), b.z()) > 25600.0)) {
            boolean active = i == backups.size() - 1 && HermitUtil.data(player).flag((byte)4);
            list.add(HermitFieldEntity.spawn(level, 17, new Vec3(b.x(), b.y(), b.z()), 1.0F, 24000).owner(player).data(active ? 1 : 0));
         }
      }

      MARKERS.put(player.getUUID(), list);
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 200 != 0) {
         return;
      }
      if (!(player.level() instanceof ServerLevel level) || !HermitUtil.atLeast(player, 0)) {
         return;
      }
      if (HermitUtil.data(player).backups().isEmpty()) {
         return;
      }

      List<HermitFieldEntity> list = MARKERS.get(player.getUUID());
      if (list == null || list.stream().anyMatch(f -> !f.isAlive() || f.level() != level)) {
         refreshMarkers(level, player);
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         applyEntropy(p);
      }
   }

   @SubscribeEvent
   public static void onChangeDim(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && p.level() instanceof ServerLevel level && HermitUtil.atLeast(p, 0)) {
         refreshMarkers(level, p);
      }
   }
}
