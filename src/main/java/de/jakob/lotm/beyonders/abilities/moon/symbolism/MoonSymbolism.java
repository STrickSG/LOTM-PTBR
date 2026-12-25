package de.jakob.lotm.beyonders.abilities.moon.symbolism;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.moon.MoonMobs;
import de.jakob.lotm.beyonders.abilities.moon.MoonState;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.field.MoonFieldEffects;
import de.jakob.lotm.beyonders.abilities.moon.field.MoonFields;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.moon.MoonSkyPacket;
import de.jakob.lotm.util.BeyonderData;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class MoonSymbolism extends SavedData {
   private static final String NAME = "lotm_moon_symbolism";
   private static final Factory<MoonSymbolism> FACTORY = new Factory<MoonSymbolism>(MoonSymbolism::new, MoonSymbolism::load, null);
   private MoonSymbolism.Phase phase = MoonSymbolism.Phase.STANDARD;
   @Nullable
   private UUID owner;
   private int tint;

   public static MoonSymbolism get(MinecraftServer server) {
      return (MoonSymbolism)server.overworld().getDataStorage().computeIfAbsent(FACTORY, "lotm_moon_symbolism");
   }

   public CompoundTag save(CompoundTag tag, Provider registries) {
      tag.putInt("phase", this.phase.ordinal());
      if (this.owner != null) {
         tag.putUUID("owner", this.owner);
      }

      tag.putInt("tint", this.tint);
      return tag;
   }

   public static MoonSymbolism load(CompoundTag tag, Provider registries) {
      MoonSymbolism data = new MoonSymbolism();
      data.phase = MoonSymbolism.Phase.values()[Math.clamp((long)tag.getInt("phase"), 0, MoonSymbolism.Phase.values().length - 1)];
      if (tag.hasUUID("owner")) {
         data.owner = tag.getUUID("owner");
      }

      data.tint = tag.getInt("tint");
      return data;
   }

   public MoonSymbolism.Phase phase() {
      return this.phase;
   }

   @Nullable
   public UUID owner() {
      return this.owner;
   }

   public int tint() {
      return this.tint;
   }

   public static void setPhase(MinecraftServer server, MoonSymbolism.Phase phase, @Nullable LivingEntity owner) {
      MoonSymbolism data = get(server);
      data.phase = phase;
      data.owner = phase != MoonSymbolism.Phase.STANDARD && owner != null ? owner.getUUID() : null;
      data.setDirty();
      sync(server);
   }

   public static void setTint(MinecraftServer server, int tint) {
      MoonSymbolism data = get(server);
      data.tint = tint;
      if (data.phase != MoonSymbolism.Phase.STANDARD) {
         data.phase = MoonSymbolism.Phase.STANDARD;
         data.owner = null;
      }

      data.setDirty();
      sync(server);
   }

   public static void sync(MinecraftServer server) {
      MoonSymbolism data = get(server);
      PacketHandler.sendToAllPlayers(new MoonSkyPacket(data.phase.ordinal(), data.tint));
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         MoonSymbolism data = get(player.server);
         PacketHandler.sendToPlayer(player, new MoonSkyPacket(data.phase.ordinal(), data.tint));
      }
   }

   public static MoonSymbolism.Phase activeAt(ServerLevel level, Vec3 pos) {
      MoonSymbolism.Phase phase = get(level.getServer()).phase;
      if (phase == MoonSymbolism.Phase.STANDARD || !MoonUtil.isNight(level)) return MoonSymbolism.Phase.STANDARD;
      if (MoonFields.daylightAt(level, pos)) return MoonSymbolism.Phase.STANDARD;
      return phase;
   }

   private static boolean isOwner(ServerLevel level, LivingEntity entity) {
      return entity.getUUID().equals(get(level.getServer()).owner);
   }

   public static boolean silverSeals(ServerLevel level, LivingEntity entity) {
      return MoonUtil.isMoon(entity) && !isOwner(level, entity) && activeAt(level, entity.position()) == MoonSymbolism.Phase.SILVER;
   }

   public static boolean crimsonAt(LivingEntity entity) {
      return entity.level() instanceof ServerLevel level && activeAt(level, entity.position()) == MoonSymbolism.Phase.CRIMSON;
   }

   public static float crimsonBoost(LivingEntity entity) {
      return crimsonAt(entity) ? 1.2F : 1.0F;
   }

   public static float crimsonSpeedup(LivingEntity entity) {
      return crimsonAt(entity) ? 0.8F : 1.0F;
   }

   public static boolean substitutesEmpowered(LivingEntity entity) {
      return crimsonAt(entity);
   }

   public static float premonitionBonus(ServerLevel level) {
      MoonSymbolism.Phase phase = get(level.getServer()).phase;
      return phase == MoonSymbolism.Phase.CRIMSON && MoonUtil.isNight(level) ? 0.1F : 0.0F;
   }

   public static float natureBonus(ServerLevel level) {
      MoonSymbolism.Phase phase = get(level.getServer()).phase;
      return phase == MoonSymbolism.Phase.FULL && MoonUtil.isNight(level) ? 0.2F : 0.0F;
   }

   public static float regenFactor(ServerLevel level, Player player) {
      MoonSymbolism.Phase phase = activeAt(level, player.position());
      return phase != MoonSymbolism.Phase.BLOOD && phase != MoonSymbolism.Phase.FULL ? 1.0F : 1.5F;
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      MinecraftServer server = event.getServer();
      if (server.getTickCount() % 20 != 0) return;
      MoonSymbolism data = get(server);
      if (data.phase == MoonSymbolism.Phase.STANDARD || data.phase == MoonSymbolism.Phase.SILVER) {
         if (data.phase == MoonSymbolism.Phase.SILVER && server.getTickCount() % 40 == 0) silverTick(server);
         return;
      }

      long second = server.getTickCount() / 20;
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         ServerLevel level = player.serverLevel();
         if (activeAt(level, player.position()) == MoonSymbolism.Phase.STANDARD) continue;
         switch (data.phase) {
            case CRIMSON -> crimson(level, player);
            case BLOOD -> blood(level, player, second);
            case FULL -> full(level, player, second);
         }
      }
   }

   private static void silverTick(MinecraftServer server) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         if (silverSeals(player.serverLevel(), player)) {
            MoonState.endBlessing(player);
         }
      }
   }

   private static void crimson(ServerLevel level, ServerPlayer player) {
      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(32.0), MoonFieldEffects::empoweredByMoon)) {
         if (!MoonFields.daylightAt(level, e.position())) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 0, true, false, true));
            e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 50, 0, true, false, true));
            e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 50, 0, true, false, true));
         }
      }
   }

   private static void blood(ServerLevel level, ServerPlayer player, long second) {
      player.addEffect(new MobEffectInstance(ModEffects.BLOOD_MOON_SPIRIT, 50, 0, true, false, true));
      if (!player.isCreative() && !player.isSpectator()) {
         if (second % 30L == player.getId() % 30 && level.random.nextFloat() < 0.6F) {
            long count = level.getEntitiesOfClass(
                  LivingEntity.class, player.getBoundingBox().inflate(40.0), e -> e.getPersistentData().getBoolean("lotm_blood_moon_undead")
               )
               .size();
            if (count < 4L) {
               BlockPos pos = surfaceNear(level, player, 12, 24);
               if (pos != null) {
                  MoonMobs.spawnBloodMoonUndead(level, pos);
               }
            }
         }

         if (second % 45L == (player.getId() + 7) % 45 && level.random.nextFloat() < 0.4F) {
            BlockPos pos = surfaceNear(level, player, 10, 20);
            if (pos != null) {
               MoonMobs.spawnWildSpirit(level, pos);
            }
         }
      }
   }

   private static void full(ServerLevel level, ServerPlayer player, long second) {
      SanityComponent sanity = (SanityComponent)player.getData(ModAttachments.SANITY_COMPONENT);
      if (sanity.getSanity() < 1.0F) {
         sanity.increaseSanityAndSync(0.004F, player);
      }

      if (second % 60L == player.getId() % 60) {
         for (String path : BeyonderData.pathways) {
            if (CorruptionManager.get(player).getTier(path) == CorruptionTier.MINOR) {
               CorruptionManager.reduceTier(player, path);
            }
         }

         for (Animal animal : level.getEntitiesOfClass(
            Animal.class, player.getBoundingBox().inflate(32.0), a -> !a.isBaby() && a.canFallInLove() && a.getAge() == 0
         )) {
            animal.setInLove(null);
         }
      }
   }

   @Nullable
   private static BlockPos surfaceNear(ServerLevel level, ServerPlayer player, int min, int max) {
      for (int i = 0; i < 6; i++) {
         double angle = level.random.nextDouble() * Math.PI * 2.0;
         double dist = min + level.random.nextDouble() * (max - min);
         int x = (int)(player.getX() + Math.cos(angle) * dist);
         int z = (int)(player.getZ() + Math.sin(angle) * dist);
         BlockPos top = level.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
         if (!(Math.abs(top.getY() - player.getY()) > 12.0)
            && level.getBlockState(top.below()).isSolid()
            && !level.getFluidState(top.below()).isSource()
            && !MoonFields.daylightAt(level, Vec3.atCenterOf(top))) {
            return top;
         }
      }

      return null;
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onDamage(LivingIncomingDamageEvent event) {
      if (!(event.getEntity().level() instanceof ServerLevel level)) return;
      MoonSymbolism data = get(level.getServer());
      if (data.phase == MoonSymbolism.Phase.CRIMSON
         && event.getSource().is(ModDamageTypes.CURSE)
         && event.getSource().getEntity() instanceof LivingEntity curser
         && crimsonAt(curser)) {
         event.setAmount(event.getAmount() * 1.2F);
         return;
      }

      if (data.phase != MoonSymbolism.Phase.WANING) return;
      if (activeAt(level, event.getEntity().position()) != MoonSymbolism.Phase.WANING) return;
      float mult = 1.0F;
      if (event.getSource().is(ModDamageTypes.CURSE)) mult *= 2.0F;
      if (event.getSource().getEntity() instanceof LivingEntity attacker) {
         String path = BeyonderData.getPathway(attacker);
         if ("darkness".equals(path) && BeyonderData.isBeyonder(attacker)) mult *= 1.2F;
         if ("sun".equals(path) && BeyonderData.isBeyonder(attacker)) {
            LivingEntity ownerEntity = data.owner == null ? null : level.getServer().getPlayerList().getPlayer(data.owner);
            int ownerSeq = ownerEntity == null ? 0 : BeyonderData.getSequence(ownerEntity);
            if (BeyonderData.getSequence(attacker) > ownerSeq) mult *= 0.8F;
         }
      }

      if (mult != 1.0F) event.setAmount(event.getAmount() * mult);
   }

   private static AABB box(Vec3 c, double r) {
      return new AABB(c, c).inflate(r);
   }

   public static enum Phase {
      STANDARD(16777215),
      SILVER(14214399),
      CRIMSON(15212602),
      BLOOD(7996948),
      FULL(16774360),
      WANING(6969994);

      public final int color;

      private Phase(int color) {
         this.color = color;
      }
   }
}
