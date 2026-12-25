package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class DigitalAvatarAbility extends SelectableAbility {
   private static final Map<UUID, DigitalAvatarAbility.Host> INSIDE = new ConcurrentHashMap<>();
   private static final int LONG = 432000;

   public DigitalAvatarAbility(String id) {
      super(id, 1.0F);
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
      return new HashMap<>(Map.of("hermit", 1));
   }

   @Override
   protected float getSpiritualityCost() {
      return 60.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.digital_avatar.enter", "ability.lotmcraft.digital_avatar.jump", "ability.lotmcraft.digital_avatar.leave"};
   }

   public static boolean inside(LivingEntity e) {
      return INSIDE.containsKey(e.getUUID());
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         switch (index) {
            case 0:
               if (inside(player)) {
                  HermitUtil.warn(player, "lotm.hermit.avatar.already");
                  this.refund(player);
                  return;
               }

               DigitalAvatarAbility.Host host = find(serverLevel, player, player.position(), 4, null);
               if (host == null) {
                  HermitUtil.warn(player, "lotm.hermit.avatar.no_host");
                  this.refund(player);
                  return;
               }

               enter(serverLevel, player, host);
               break;
            case 1:
               DigitalAvatarAbility.Host current = INSIDE.get(player.getUUID());
               if (current == null) {
                  HermitUtil.warn(player, "lotm.hermit.avatar.not_inside");
                  this.refund(player);
                  return;
               }

               DigitalAvatarAbility.Host next = lookedAtHost(serverLevel, player, current);
               if (next == null) {
                  HermitUtil.warn(player, "lotm.hermit.avatar.no_host_far");
                  this.refund(player);
                  return;
               }

               move(serverLevel, player, next);
               break;
            default:
               if (!inside(player)) {
                  HermitUtil.warn(player, "lotm.hermit.avatar.not_inside");
                  this.refund(player);
                  return;
               }

               if (!HermitUtil.spend(player, 100.0F)) {
                  HermitUtil.warn(player, "lotm.hermit.avatar.no_spirituality");
                  this.refund(player);
                  return;
               }

               leave(serverLevel, player, true);
         }
      }
   }

   private static boolean isHostEntity(Entity e) {
      return e instanceof Painting ? true : e instanceof ItemFrame frame && frame.getItem().is(Items.FILLED_MAP);
   }

   private static boolean isHostBlock(BlockState state, Level level, BlockPos pos) {
      return state.getBlock() instanceof SignBlock ? true : state.getBlock() instanceof LecternBlock && (Boolean)state.getValue(LecternBlock.HAS_BOOK);
   }

   private static DigitalAvatarAbility.Host hostOf(Entity e) {
      Direction d = e.getDirection();
      Vec3 view = e.position().add(d.getStepX() * 0.6, -0.9, d.getStepZ() * 0.6);
      return new DigitalAvatarAbility.Host(e, null, view);
   }

   private static DigitalAvatarAbility.Host hostOf(BlockPos pos) {
      return new DigitalAvatarAbility.Host(null, pos, Vec3.atBottomCenterOf(pos).add(0.0, 0.1, 0.0));
   }

   private static List<DigitalAvatarAbility.Host> hosts(ServerLevel level, Vec3 around, int radius) {
      List<DigitalAvatarAbility.Host> out = new ArrayList<>();

      for (Entity e : level.getEntities((Entity)null, new AABB(around, around).inflate(radius))) {
         if (isHostEntity(e) && e.position().distanceTo(around) <= radius) {
            out.add(hostOf(e));
         }
      }

      int cx0 = (int)Math.floor(around.x) - radius >> 4;
      int cx1 = (int)Math.floor(around.x) + radius >> 4;
      int cz0 = (int)Math.floor(around.z) - radius >> 4;
      int cz1 = (int)Math.floor(around.z) + radius >> 4;

      for (int cx = cx0; cx <= cx1; cx++) {
         for (int cz = cz0; cz <= cz1; cz++) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
            if (chunk != null) {
               for (BlockPos p : chunk.getBlockEntities().keySet()) {
                  if (!(Vec3.atCenterOf(p).distanceTo(around) > radius) && isHostBlock(level.getBlockState(p), level, p)) {
                     out.add(hostOf(p.immutable()));
                  }
               }
            }
         }
      }

      return out;
   }

   private static DigitalAvatarAbility.Host find(ServerLevel level, Player player, Vec3 around, int radius, DigitalAvatarAbility.Host except) {
      DigitalAvatarAbility.Host best = null;
      double bestD = Double.MAX_VALUE;

      for (DigitalAvatarAbility.Host h : hosts(level, around, radius)) {
         if (except == null || !same(h, except)) {
            double d = h.view.distanceToSqr(player.position());
            if (d < bestD) {
               bestD = d;
               best = h;
            }
         }
      }

      return best;
   }

   private static boolean same(DigitalAvatarAbility.Host a, DigitalAvatarAbility.Host b) {
      return a.entity != null ? a.entity == b.entity : b.block != null && a.block.equals(b.block);
   }

   private static DigitalAvatarAbility.Host lookedAtHost(ServerLevel level, Player player, DigitalAvatarAbility.Host current) {
      Vec3 eye = player.getEyePosition();
      Vec3 look = player.getLookAngle();
      DigitalAvatarAbility.Host best = null;
      double bestScore = Double.MAX_VALUE;

      for (DigitalAvatarAbility.Host h : hosts(level, player.position(), 64)) {
         if (!same(h, current)) {
            Vec3 to = h.view.subtract(eye);
            double dist = to.length();
            if (!(dist < 1.0)) {
               double dot = to.normalize().dot(look);
               if (!(dot < 0.9)) {
                  double score = (1.0 - dot) * 200.0 + dist * 0.05;
                  if (score < bestScore) {
                     bestScore = score;
                     best = h;
                  }
               }
            }
         }
      }

      return best;
   }

   private static void enter(ServerLevel level, ServerPlayer player, DigitalAvatarAbility.Host host) {
      INSIDE.put(player.getUUID(), host);
      HermitHigh.set(player, HermitHigh.State.AVATAR, 432000);
      player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 432000, 0, false, false, false));
      PacketHandler.sendToAllPlayers(HermitHighPacket.entity((byte)0, player.getId(), 432000));
      PacketHandler.sendToPlayer(player, HermitHighPacket.entity((byte)10, player.getId(), 432000));
      player.setNoGravity(true);
      FxHandler.playOnBody(level, "hermit_knowledge_flood", player);
      player.teleportTo(host.view.x, host.view.y, host.view.z);
      player.setDeltaMovement(Vec3.ZERO);
      level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.5F, 0.6F);
      level.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.8F, 1.2F);
      HermitUtil.message(player, "lotm.hermit.avatar.entered");

      for (Entity e : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32.0))) {
         if (e instanceof Mob mob && mob.getTarget() == player) {
            mob.setTarget(null);
         }
      }
   }

   private static void move(ServerLevel level, ServerPlayer player, DigitalAvatarAbility.Host next) {
      INSIDE.put(player.getUUID(), next);
      FxHandler.play(level, "hermit_knowledge_settle", player.position().add(0.0, 1.0, 0.0), 0.6);
      player.teleportTo(next.view.x, next.view.y, next.view.z);
      player.setDeltaMovement(Vec3.ZERO);
      level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.2F, 1.2F);
   }

   public static void leave(ServerLevel level, ServerPlayer player, boolean voluntary) {
      DigitalAvatarAbility.Host host = INSIDE.remove(player.getUUID());
      if (host != null) {
         HermitHigh.clear(player, HermitHigh.State.AVATAR);
         player.removeEffect(MobEffects.INVISIBILITY);
         PacketHandler.sendToAllPlayers(HermitHighPacket.entity((byte)0, player.getId(), 0));
         PacketHandler.sendToPlayer(player, HermitHighPacket.entity((byte)10, player.getId(), 0));
         player.setNoGravity(false);
         Vec3 out = HermitHigh.hiddenSpot(level, player.position(), 2);
         player.teleportTo(out.x, out.y, out.z);
         FxHandler.playOnBody(level, "hermit_knowledge_settle", player);
         level.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, SoundSource.PLAYERS, 0.8F, 1.2F);
         HermitUtil.message(player, voluntary ? "lotm.hermit.avatar.left" : "lotm.hermit.avatar.ejected");
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer player && player.level() instanceof ServerLevel level) {
         DigitalAvatarAbility.Host host = INSIDE.get(player.getUUID());
         if (host != null) {
            if (player.isAlive() && (player.tickCount % 10 != 0 || host.valid(level))) {
               if (player.position().distanceToSqr(host.view) > 0.5) {
                  player.teleportTo(host.view.x, host.view.y, host.view.z);
               }

               player.setDeltaMovement(Vec3.ZERO);
               player.fallDistance = 0.0F;
            } else {
               leave(level, player, false);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && p.level() instanceof ServerLevel level) {
         leave(level, p, false);
      }
   }

   private void refund(LivingEntity entity) {
      if (entity instanceof Player player) {
         AbilityUtil.refund(player, this);
      }
   }

   private record Host(Entity entity, BlockPos block, Vec3 view) {
      boolean valid(ServerLevel level) {
         return this.entity == null
            ? DigitalAvatarAbility.isHostBlock(level.getBlockState(this.block), level, this.block)
            : this.entity.isAlive() && DigitalAvatarAbility.isHostEntity(this.entity);
      }
   }
}
