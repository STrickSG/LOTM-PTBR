package de.jakob.lotm.beyonders.abilities.white_tower.handlers;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAbility;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class ReconstructionTracker {
   public static final int WINDOW = 1728000;
   public static final int INTERVAL = 10;
   public static final double RECORD_RADIUS = 40.0;
   public static final int MAX_FRAMES = 8000000;
   public static final int TRACK_LENGTH = 12000;
   public static final int HOLD_GAP = 25;
   public static final int FILL = 20;
   public static final int MAX_CASTS = 65536;
   public static final int STATE_INTERVAL = 20;
   public static final int STATE_REFRESH = 6000;
   public static final int MAX_STATES = 2048;
   public static final int ABILITY_INTERVAL = 2;
   public static final int MAX_EVENTS = 131072;
   private static final Deque<ReconstructionTracker.Track> TRACKS = new ArrayDeque<>();
   private static final Map<UUID, ReconstructionTracker.Track> OPEN = new HashMap<>();
   private static int frames;
   private static final Deque<ReconstructionTracker.Cast> CASTS = new ArrayDeque<>();
   private static final Deque<ReconstructionTracker.Hit> HITS = new ArrayDeque<>();
   private static final Deque<ReconstructionTracker.Death> DEATHS = new ArrayDeque<>();
   private static final Deque<ReconstructionTracker.Fx> EFFECTS = new ArrayDeque<>();
   private static final Map<UUID, ReconstructionTracker.Data> DATA = new HashMap<>();
   private static final Map<UUID, Deque<ReconstructionTracker.State>> STATES = new HashMap<>();
   private static final Map<String, Long> LAST_CAST = new HashMap<>();
   public static final int REPEAT_TICKS = 100;

   private static short angle(float degrees) {
      return (short)Math.round(Mth.wrapDegrees(degrees) * 32768.0F / 180.0F);
   }

   private static float degrees(short angle) {
      return angle * 180.0F / 32768.0F;
   }

   private ReconstructionTracker() {
   }

   private static boolean observed(ServerLevel level, Vec3 pos) {
      for (ServerPlayer player : level.players()) {
         if (WhiteTowerUtil.isWhiteTower(player, 7) && player.distanceToSqr(pos) <= 1600.0) {
            return true;
         }
      }

      return false;
   }

   private static boolean nearPlayer(ServerLevel level, Vec3 pos) {
      for (ServerPlayer player : level.players()) {
         if (player.distanceToSqr(pos) <= 1600.0) {
            return true;
         }
      }

      return false;
   }

   private static boolean tracked(Entity entity) {
      return entity instanceof Player || entity instanceof LivingEntity living && BeyonderData.isBeyonder(living);
   }

   private static boolean recorded(ServerLevel level, LivingEntity victim, Entity attacker) {
      return tracked(victim) || tracked(attacker) || observed(level, victim.position());
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onAbilityUsed(AbilityUsedEvent event) {
      if (!event.isCanceled() && event.getAbility() != null && event.getEntity() != null) {
         LivingEntity user = event.getEntity();
         ServerLevel level = event.getLevel();
         if (!ConcealmentAbility.shrouded(user) && (tracked(user) || observed(level, user.position()))) {
            Ability ability = event.getAbility();
            String pathway = WhiteTowerUtil.abilityPathway(user, ability);
            if (pathway != null) {
               long now = TraceTracker.now(level.getServer());
               String key = user.getUUID() + "/" + ability.getId();
               Long last = LAST_CAST.get(key);
               if (last == null || now - last >= 100L) {
                  LAST_CAST.put(key, now);
                  int sequence = WhiteTowerUtil.castSequence(user, ability);
                  CASTS.addLast(
                     new ReconstructionTracker.Cast(
                        level.dimension(), user.position(), ability.getId(), pathway, sequence, user.getUUID(), user.getDisplayName().getString(), now
                     )
                  );

                  while (CASTS.size() > 65536) {
                     CASTS.removeFirst();
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onDamage(Post event) {
      LivingEntity victim = event.getEntity();
      Entity attacker = event.getSource().getEntity();
      if (victim.level() instanceof ServerLevel level && !(event.getNewDamage() <= 0.0F) && recorded(level, victim, attacker)) {
         HITS.addLast(
            new ReconstructionTracker.Hit(
               level.dimension(),
               attacker == null ? null : attacker.getUUID(),
               victim.getUUID(),
               victim.position(),
               event.getNewDamage(),
               TraceTracker.now(level.getServer())
            )
         );

         while (HITS.size() > 131072) {
            HITS.removeFirst();
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onDeath(LivingDeathEvent event) {
      LivingEntity victim = event.getEntity();
      if (!event.isCanceled() && victim.level() instanceof ServerLevel level && recorded(level, victim, event.getSource().getEntity())) {
         DEATHS.addLast(
            new ReconstructionTracker.Death(
               level.dimension(), victim.getUUID(), victim.position(), event.getSource().getLocalizedDeathMessage(victim), TraceTracker.now(level.getServer())
            )
         );

         while (DEATHS.size() > 131072) {
            DEATHS.removeFirst();
         }
      }
   }

   public static void recordFx(ServerLevel level, Vec3 pos, PlayPhotonBlockEffectPacket packet) {
      if (nearPlayer(level, pos)) {
         EFFECTS.addLast(new ReconstructionTracker.Fx(level.dimension(), pos, packet, TraceTracker.now(level.getServer())));

         while (EFFECTS.size() > 131072) {
            EFFECTS.removeFirst();
         }
      }
   }

   private static boolean abilityEntity(Entity entity) {
      return !(entity instanceof LivingEntity) && !(entity instanceof ItemEntity) && !(entity instanceof ExperienceOrb) && entity.isAlive()
         ? entity instanceof Projectile || "lotmcraft".equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace())
         : false;
   }

   @SubscribeEvent
   public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
      MinecraftServer server = event.getServer();
      if (server.getTickCount() % 2 == 0) {
         boolean living = server.getTickCount() % 10 == 0;
         long now = TraceTracker.now(server);
         if (living) {
            while (!TRACKS.isEmpty() && now - TRACKS.peekFirst().last > 1728000L) {
               drop(TRACKS.removeFirst());
            }

            Iterator<ReconstructionTracker.Track> open = OPEN.values().iterator();

            while (open.hasNext()) {
               ReconstructionTracker.Track track = open.next();
               if (now - track.last > 12000L) {
                  frames = frames + track.close();
                  open.remove();
               }
            }

            while (!CASTS.isEmpty() && now - CASTS.peekFirst().time > 1728000L) {
               CASTS.removeFirst();
            }

            while (!HITS.isEmpty() && now - HITS.peekFirst().time() > 1728000L) {
               HITS.removeFirst();
            }

            while (!DEATHS.isEmpty() && now - DEATHS.peekFirst().time() > 1728000L) {
               DEATHS.removeFirst();
            }

            while (!EFFECTS.isEmpty() && now - EFFECTS.peekFirst().time() > 1728000L) {
               EFFECTS.removeFirst();
            }

            DATA.values().removeIf(data -> now - data.time() > 1728000L);
            STATES.values().removeIf(states -> {
               while (states.size() > 1) {
                  ReconstructionTracker.State first = states.pollFirst();
                  if (now - states.peekFirst().time() <= 1728000L) {
                     states.addFirst(first);
                     break;
                  }
               }

               return states.isEmpty() || now - states.peekLast().time() > 1728000L;
            });
            LAST_CAST.values().removeIf(time -> now - time > 100L);
         }

         for (ServerLevel level : server.getAllLevels()) {
            Set<UUID> recorded = new HashSet<>();

            for (ServerPlayer observer : level.players()) {
               if (WhiteTowerUtil.isWhiteTower(observer, 7)) {
                  AABB box = observer.getBoundingBox().inflate(40.0);
                  if (living) {
                     for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
                        if (recorded.add(entity.getUUID()) && !entity.isSpectator() && !entity.isInvisible() && !ConcealmentAbility.shrouded(entity)) {
                           snapshot(level, entity, now, server.getTickCount() % 20 == 0);
                        }
                     }
                  }

                  for (Entity entityx : level.getEntities((Entity)null, box, ReconstructionTracker::abilityEntity)) {
                     if (recorded.add(entityx.getUUID()) && !entityx.isInvisible()) {
                        String type = BuiltInRegistries.ENTITY_TYPE.getKey(entityx.getType()).toString().intern();
                        if (!DATA.containsKey(entityx.getUUID())) {
                           List<DataValue<?>> values = entityx.getEntityData().getNonDefaultValues();
                           DATA.put(entityx.getUUID(), new ReconstructionTracker.Data(values == null ? List.of() : values, now));
                        }

                        sample(
                           level.dimension(),
                           entityx.getUUID(),
                           type,
                           "",
                           false,
                           true,
                           entityx.getX(),
                           entityx.getY(),
                           entityx.getZ(),
                           entityx.getYRot(),
                           entityx.getYRot(),
                           entityx.getYRot(),
                           entityx.getXRot(),
                           now
                        );
                     }
                  }
               }
            }

            if (server.getTickCount() % 20 == 0) {
               for (Entity entityxx : level.getAllEntities()) {
                  if (entityxx instanceof LivingEntity target
                     && target.isAlive()
                     && tracked(target)
                     && recorded.add(target.getUUID())
                     && !target.isSpectator()
                     && !target.isInvisible()
                     && !ConcealmentAbility.shrouded(target)) {
                     snapshot(level, target, now, true);
                  }
               }
            }
         }

         while (frames > 8000000 && !TRACKS.isEmpty()) {
            drop(TRACKS.removeFirst());
         }
      }
   }

   private static void drop(ReconstructionTracker.Track track) {
      frames = frames - track.size;
      OPEN.remove(track.uuid, track);
   }

   private static void sample(
      ResourceKey<Level> dimension,
      UUID uuid,
      String type,
      String name,
      boolean player,
      boolean ability,
      double x,
      double y,
      double z,
      float yaw,
      float head,
      float body,
      float pitch,
      long now
   ) {
      ReconstructionTracker.Track track = OPEN.get(uuid);
      if (track == null || !track.matches(dimension, type, name, player, ability, now)) {
         if (track != null) {
            frames = frames + track.close();
         }

         track = new ReconstructionTracker.Track(dimension, uuid, type, name, player, ability, x, y, z, now, 16);
         OPEN.put(uuid, track);
         TRACKS.addLast(track);
      }

      frames = frames + track.add(now, x, y, z, yaw, head, body, pitch);
   }

   private static void snapshot(ServerLevel level, LivingEntity entity, long now, boolean state) {
      String type = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString().intern();
      sample(
         level.dimension(),
         entity.getUUID(),
         type,
         entity.getDisplayName().getString().intern(),
         entity instanceof Player,
         false,
         entity.getX(),
         entity.getY(),
         entity.getZ(),
         entity.getYRot(),
         entity.getYHeadRot(),
         entity.yBodyRot,
         entity.getXRot(),
         now
      );
      if (state) {
         recordState(entity, now);
      }
   }

   private static void writeVec(RegistryFriendlyByteBuf buf, Vec3 pos) {
      buf.writeDouble(pos.x);
      buf.writeDouble(pos.y);
      buf.writeDouble(pos.z);
   }

   private static Vec3 readVec(RegistryFriendlyByteBuf buf) {
      return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
   }

   private static void writeStacks(RegistryFriendlyByteBuf buf, List<ItemStack> stacks) {
      buf.writeVarInt(stacks.size());

      for (ItemStack stack : stacks) {
         ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, stack);
      }
   }

   private static List<ItemStack> readStacks(RegistryFriendlyByteBuf buf) {
      int size = buf.readVarInt();
      List<ItemStack> stacks = new ArrayList<>(size);

      for (int i = 0; i < size; i++) {
         stacks.add((ItemStack)ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
      }

      return stacks;
   }

   private static void writeNullable(RegistryFriendlyByteBuf buf, String value) {
      buf.writeBoolean(value != null);
      if (value != null) {
         buf.writeUtf(value);
      }
   }

   private static String readNullable(RegistryFriendlyByteBuf buf) {
      return buf.readBoolean() ? buf.readUtf() : null;
   }

   public static Consumer<RegistryFriendlyByteBuf> export() {
      List<ReconstructionTracker.Track> tracks = new ArrayList<>();

      for (ReconstructionTracker.Track track : TRACKS) {
         tracks.add(OPEN.get(track.uuid) == track ? track.copy() : track);
      }

      List<ReconstructionTracker.Cast> casts = new ArrayList<>();

      for (ReconstructionTracker.Cast cast : CASTS) {
         ReconstructionTracker.Cast copy = new ReconstructionTracker.Cast(
            cast.dimension, cast.pos, cast.ability, cast.pathway, cast.sequence, cast.who, cast.name, cast.time
         );
         copy.analyzedBy.addAll(cast.analyzedBy);
         casts.add(copy);
      }

      List<ReconstructionTracker.Hit> hits = new ArrayList<>(HITS);
      List<ReconstructionTracker.Death> deaths = new ArrayList<>(DEATHS);
      List<ReconstructionTracker.Fx> effects = new ArrayList<>(EFFECTS);
      Map<UUID, ReconstructionTracker.Data> data = new HashMap<>(DATA);
      Map<UUID, List<ReconstructionTracker.State>> states = new HashMap<>();
      STATES.forEach((uuid, list) -> states.put(uuid, new ArrayList<>(list)));
      return buf -> {
         buf.writeVarInt(tracks.size());

         for (ReconstructionTracker.Track track : tracks) {
            buf.writeResourceKey(track.dimension);
            buf.writeUUID(track.uuid);
            buf.writeUtf(track.type);
            buf.writeUtf(track.name);
            buf.writeBoolean(track.player);
            buf.writeBoolean(track.ability);
            buf.writeDouble(track.baseX);
            buf.writeDouble(track.baseY);
            buf.writeDouble(track.baseZ);
            buf.writeLong(track.start);
            buf.writeLong(track.last);
            buf.writeVarInt(track.size);

            for (int i = 0; i < track.size; i++) {
               buf.writeVarInt(track.times[i]);
               buf.writeFloat(track.positions[i * 3]);
               buf.writeFloat(track.positions[i * 3 + 1]);
               buf.writeFloat(track.positions[i * 3 + 2]);
               buf.writeShort(track.rotations[i * 4]);
               buf.writeShort(track.rotations[i * 4 + 1]);
               buf.writeShort(track.rotations[i * 4 + 2]);
               buf.writeShort(track.rotations[i * 4 + 3]);
               buf.writeBoolean(track.holds[i]);
            }
         }

         buf.writeVarInt(casts.size());

         for (ReconstructionTracker.Cast cast : casts) {
            buf.writeResourceKey(cast.dimension);
            writeVec(buf, cast.pos);
            buf.writeUtf(cast.ability);
            writeNullable(buf, cast.pathway);
            buf.writeInt(cast.sequence);
            buf.writeUUID(cast.who);
            buf.writeUtf(cast.name);
            buf.writeLong(cast.time);
            buf.writeVarInt(cast.analyzedBy.size());

            for (UUID uuid : cast.analyzedBy) {
               buf.writeUUID(uuid);
            }
         }

         buf.writeVarInt(hits.size());

         for (ReconstructionTracker.Hit hit : hits) {
            buf.writeResourceKey(hit.dimension());
            buf.writeBoolean(hit.attacker() != null);
            if (hit.attacker() != null) {
               buf.writeUUID(hit.attacker());
            }

            buf.writeUUID(hit.victim());
            writeVec(buf, hit.pos());
            buf.writeFloat(hit.amount());
            buf.writeLong(hit.time());
         }

         buf.writeVarInt(deaths.size());

         for (ReconstructionTracker.Death death : deaths) {
            buf.writeResourceKey(death.dimension());
            buf.writeUUID(death.victim());
            writeVec(buf, death.pos());
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, death.message());
            buf.writeLong(death.time());
         }

         buf.writeVarInt(effects.size());

         for (ReconstructionTracker.Fx fx : effects) {
            buf.writeResourceKey(fx.dimension());
            writeVec(buf, fx.pos());
            PlayPhotonBlockEffectPacket.STREAM_CODEC.encode(buf, fx.packet());
            buf.writeLong(fx.time());
         }

         buf.writeVarInt(data.size());
         data.forEach((uuidx, value) -> {
            buf.writeUUID(uuidx);
            buf.writeLong(value.time());

            for (DataValue<?> entry : value.values()) {
               entry.write(buf);
            }

            buf.writeByte(255);
         });
         buf.writeVarInt(states.size());
         states.forEach((uuidx, list) -> {
            buf.writeUUID(uuidx);
            buf.writeVarInt(list.size());

            for (ReconstructionTracker.State state : list) {
               ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, state.name());
               buf.writeFloat(state.health());
               buf.writeFloat(state.maxHealth());
               buf.writeInt(state.armor());
               writeStacks(buf, state.equipment());
               writeStacks(buf, state.hands());
               writeStacks(buf, state.items());
               buf.writeVarInt(state.effects().size());

               for (MobEffectInstance effect : state.effects()) {
                  MobEffectInstance.STREAM_CODEC.encode(buf, effect);
               }

               writeNullable(buf, state.pathway());
               buf.writeInt(state.sequence());
               buf.writeVarInt(state.cooldowns().size());
               state.cooldowns().forEach((id, ticks) -> {
                  buf.writeUtf(id);
                  buf.writeVarInt(ticks);
               });
               buf.writeLong(state.time());
            }
         });
      };
   }

   public static void read(RegistryFriendlyByteBuf buf) {
      List<ReconstructionTracker.Track> tracks = new ArrayList<>();
      int total = 0;

      for (int i = buf.readVarInt(); i > 0; i--) {
         ReconstructionTracker.Track track = new ReconstructionTracker.Track(
            buf.readResourceKey(Registries.DIMENSION),
            buf.readUUID(),
            buf.readUtf().intern(),
            buf.readUtf().intern(),
            buf.readBoolean(),
            buf.readBoolean(),
            buf.readDouble(),
            buf.readDouble(),
            buf.readDouble(),
            buf.readLong(),
            1
         );
         track.last = buf.readLong();
         int size = buf.readVarInt();
         track.times = new int[size];
         track.positions = new float[size * 3];
         track.rotations = new short[size * 4];
         track.holds = new boolean[size];

         for (int j = 0; j < size; j++) {
            long time = track.start + buf.readVarInt();
            float x = buf.readFloat();
            float y = buf.readFloat();
            float z = buf.readFloat();
            short yaw = buf.readShort();
            short head = buf.readShort();
            short body = buf.readShort();
            short pitch = buf.readShort();
            track.append(time, x, y, z, yaw, head, body, pitch, buf.readBoolean());
         }

         total += size;
         tracks.add(track);
      }

      List<ReconstructionTracker.Cast> casts = new ArrayList<>();

      for (int i = buf.readVarInt(); i > 0; i--) {
         ReconstructionTracker.Cast cast = new ReconstructionTracker.Cast(
            buf.readResourceKey(Registries.DIMENSION),
            readVec(buf),
            buf.readUtf(),
            readNullable(buf),
            buf.readInt(),
            buf.readUUID(),
            buf.readUtf(),
            buf.readLong()
         );

         for (int j = buf.readVarInt(); j > 0; j--) {
            cast.analyzedBy.add(buf.readUUID());
         }

         casts.add(cast);
      }

      List<ReconstructionTracker.Hit> hits = new ArrayList<>();

      for (int i = buf.readVarInt(); i > 0; i--) {
         ResourceKey<Level> dimension = buf.readResourceKey(Registries.DIMENSION);
         UUID attacker = buf.readBoolean() ? buf.readUUID() : null;
         hits.add(new ReconstructionTracker.Hit(dimension, attacker, buf.readUUID(), readVec(buf), buf.readFloat(), buf.readLong()));
      }

      List<ReconstructionTracker.Death> deaths = new ArrayList<>();

      for (int i = buf.readVarInt(); i > 0; i--) {
         deaths.add(
            new ReconstructionTracker.Death(
               buf.readResourceKey(Registries.DIMENSION),
               buf.readUUID(),
               readVec(buf),
               (Component)ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf),
               buf.readLong()
            )
         );
      }

      List<ReconstructionTracker.Fx> effects = new ArrayList<>();

      for (int i = buf.readVarInt(); i > 0; i--) {
         effects.add(
            new ReconstructionTracker.Fx(
               buf.readResourceKey(Registries.DIMENSION),
               readVec(buf),
               (PlayPhotonBlockEffectPacket)PlayPhotonBlockEffectPacket.STREAM_CODEC.decode(buf),
               buf.readLong()
            )
         );
      }

      Map<UUID, ReconstructionTracker.Data> data = new HashMap<>();

      for (int i = buf.readVarInt(); i > 0; i--) {
         UUID uuid = buf.readUUID();
         long time = buf.readLong();
         List<DataValue<?>> values = new ArrayList<>();

         for (int id = buf.readUnsignedByte(); id != 255; id = buf.readUnsignedByte()) {
            values.add(DataValue.read(buf, id));
         }

         data.put(uuid, new ReconstructionTracker.Data(values, time));
      }

      Map<UUID, Deque<ReconstructionTracker.State>> states = new HashMap<>();

      for (int i = buf.readVarInt(); i > 0; i--) {
         UUID uuid = buf.readUUID();
         Deque<ReconstructionTracker.State> list = new ArrayDeque<>();

         for (int j = buf.readVarInt(); j > 0; j--) {
            Component name = (Component)ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
            float health = buf.readFloat();
            float maxHealth = buf.readFloat();
            int armor = buf.readInt();
            List<ItemStack> equipment = readStacks(buf);
            List<ItemStack> hands = readStacks(buf);
            List<ItemStack> items = readStacks(buf);
            List<MobEffectInstance> effectList = new ArrayList<>();

            for (int k = buf.readVarInt(); k > 0; k--) {
               effectList.add((MobEffectInstance)MobEffectInstance.STREAM_CODEC.decode(buf));
            }

            String pathway = readNullable(buf);
            int sequence = buf.readInt();
            Map<String, Integer> cooldowns = new HashMap<>();

            for (int k = buf.readVarInt(); k > 0; k--) {
               cooldowns.put(buf.readUtf(), buf.readVarInt());
            }

            list.addLast(
               new ReconstructionTracker.State(
                  name, health, maxHealth, armor, equipment, hands, items, effectList, pathway, sequence, cooldowns, buf.readLong()
               )
            );
         }

         states.put(uuid, list);
      }

      TRACKS.clear();
      TRACKS.addAll(tracks);
      OPEN.clear();
      frames = total;
      CASTS.clear();
      CASTS.addAll(casts);
      HITS.clear();
      HITS.addAll(hits);
      DEATHS.clear();
      DEATHS.addAll(deaths);
      EFFECTS.clear();
      EFFECTS.addAll(effects);
      DATA.clear();
      DATA.putAll(data);
      STATES.clear();
      STATES.putAll(states);
   }

   private static ItemStack reuse(ItemStack stack, List<ItemStack> previous, int index) {
      return previous != null && index < previous.size() && ItemStack.matches(stack, previous.get(index)) ? previous.get(index) : stack.copy();
   }

   private static ReconstructionTracker.State capture(LivingEntity entity, long now, ReconstructionTracker.State last) {
      List<ItemStack> equipment = new ArrayList<>();
      int slots = 0;

      for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
         equipment.add(reuse(entity.getItemBySlot(slot), last == null ? null : last.equipment(), slots++));
      }

      List<ItemStack> previousHands = last == null ? null : last.hands();
      List<ItemStack> hands = List.of(reuse(entity.getMainHandItem(), previousHands, 0), reuse(entity.getOffhandItem(), previousHands, 1));
      List<ItemStack> items = new ArrayList<>();
      List<ItemStack> inventory = (List<ItemStack>)(entity instanceof Player owner
         ? owner.getInventory().items
         : (entity instanceof InventoryCarrier carrier ? carrier.getInventory().getItems() : List.of()));

      for (int i = 0; i < inventory.size(); i++) {
         items.add(reuse(inventory.get(i), last == null ? null : last.items(), i));
      }

      List<MobEffectInstance> effects = new ArrayList<>();

      for (MobEffectInstance effect : entity.getActiveEffects()) {
         if (effect.isVisible() || effect.showIcon()) {
            effects.add(new MobEffectInstance(effect));
         }
      }

      Map<String, Integer> cooldowns = new HashMap<>();
      ((AbilityCooldownComponent)entity.getData(ModAttachments.COOLDOWN_COMPONENT)).getCooldowns().forEach((id, ticks) -> {
         if (ticks > 0) {
            cooldowns.put(id, ticks);
         }
      });
      boolean beyonder = BeyonderData.isBeyonder(entity);
      return new ReconstructionTracker.State(
         entity.getDisplayName().copy(),
         entity.getHealth(),
         entity.getMaxHealth(),
         entity.getArmorValue(),
         equipment,
         hands,
         items,
         effects,
         beyonder ? BeyonderData.getPathway(entity) : null,
         beyonder ? BeyonderData.getSequence(entity) : -1,
         cooldowns,
         now
      );
   }

   private static boolean unchanged(LivingEntity entity, ReconstructionTracker.State last) {
      if (entity.getHealth() == last.health() && entity.getMaxHealth() == last.maxHealth() && entity.getArmorValue() == last.armor()) {
         boolean beyonder = BeyonderData.isBeyonder(entity);
         if ((beyonder ? BeyonderData.getSequence(entity) : -1) == last.sequence()
            && Objects.equals(beyonder ? BeyonderData.getPathway(entity) : null, last.pathway())) {
            int i = 0;

            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
               if (!ItemStack.matches(entity.getItemBySlot(slot), last.equipment().get(i++))) {
                  return false;
               }
            }

            if (ItemStack.matches(entity.getMainHandItem(), last.hands().get(0)) && ItemStack.matches(entity.getOffhandItem(), last.hands().get(1))) {
               List<ItemStack> items = (List<ItemStack>)(entity instanceof Player owner
                  ? owner.getInventory().items
                  : (entity instanceof InventoryCarrier carrier ? carrier.getInventory().getItems() : List.of()));
               if (!ItemStack.listMatches(items, last.items())) {
                  return false;
               } else {
                  int effects = 0;

                  for (MobEffectInstance effect : entity.getActiveEffects()) {
                     if (effect.isVisible() || effect.showIcon()) {
                        if (effects >= last.effects().size()) {
                           return false;
                        }

                        MobEffectInstance known = last.effects().get(effects++);
                        if (!effect.getEffect().equals(known.getEffect()) || effect.getAmplifier() != known.getAmplifier()) {
                           return false;
                        }
                     }
                  }

                  if (effects != last.effects().size()) {
                     return false;
                  } else {
                     Set<String> cooldowns = new HashSet<>();
                     ((AbilityCooldownComponent)entity.getData(ModAttachments.COOLDOWN_COMPONENT)).getCooldowns().forEach((id, ticks) -> {
                        if (ticks > 0) {
                           cooldowns.add(id);
                        }
                     });
                     return cooldowns.equals(last.cooldowns().keySet());
                  }
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void recordState(LivingEntity entity, long now) {
      Deque<ReconstructionTracker.State> states = STATES.computeIfAbsent(entity.getUUID(), id -> new ArrayDeque<>());
      ReconstructionTracker.State last = states.peekLast();
      if (last == null || now - last.time() >= 6000L || !unchanged(entity, last)) {
         ReconstructionTracker.State state = capture(entity, now, last);
         states.addLast(state);

         while (states.size() > 2048) {
            states.removeFirst();
         }
      }
   }

   public static ReconstructionTracker.State state(UUID uuid, long time) {
      Deque<ReconstructionTracker.State> states = STATES.get(uuid);
      if (states != null && !states.isEmpty()) {
         ReconstructionTracker.State found = states.peekFirst();

         for (ReconstructionTracker.State state : states) {
            if (state.time() > time) {
               break;
            }

            found = state;
         }

         return found;
      } else {
         return null;
      }
   }

   public static List<DataValue<?>> data(UUID uuid) {
      ReconstructionTracker.Data data = DATA.get(uuid);
      return data == null ? List.of() : data.values();
   }

   public static List<ReconstructionTracker.Hit> hits(ResourceKey<Level> dimension, Vec3 center, double radius, long from) {
      List<ReconstructionTracker.Hit> out = new ArrayList<>();

      for (ReconstructionTracker.Hit hit : HITS) {
         if (hit.time() >= from && hit.dimension() == dimension && hit.pos().distanceToSqr(center) <= radius * radius) {
            out.add(hit);
         }
      }

      return out;
   }

   public static List<ReconstructionTracker.Death> deaths(ResourceKey<Level> dimension, Vec3 center, double radius, long from) {
      List<ReconstructionTracker.Death> out = new ArrayList<>();

      for (ReconstructionTracker.Death death : DEATHS) {
         if (death.time() >= from && death.dimension() == dimension && death.pos().distanceToSqr(center) <= radius * radius) {
            out.add(death);
         }
      }

      return out;
   }

   public static List<ReconstructionTracker.Fx> effects(ResourceKey<Level> dimension, Vec3 center, double radius, long from) {
      List<ReconstructionTracker.Fx> out = new ArrayList<>();

      for (ReconstructionTracker.Fx fx : EFFECTS) {
         if (fx.time() >= from && fx.dimension() == dimension && fx.pos().distanceToSqr(center) <= radius * radius) {
            out.add(fx);
         }
      }

      return out;
   }

   public static List<ReconstructionTracker.Snapshot> snapshots(ResourceKey<Level> dimension, Vec3 center, double radius, long from) {
      List<ReconstructionTracker.Snapshot> out = new ArrayList<>();

      for (ReconstructionTracker.Track track : TRACKS) {
         if (track.dimension == dimension && track.last >= from && track.near(center, radius)) {
            track.collect(out, center, radius, from);
         }
      }

      return out;
   }

   public static List<ReconstructionTracker.Cast> casts(ResourceKey<Level> dimension, Vec3 center, double radius, long from) {
      List<ReconstructionTracker.Cast> out = new ArrayList<>();
      Iterator<ReconstructionTracker.Cast> casts = CASTS.descendingIterator();

      while (casts.hasNext()) {
         ReconstructionTracker.Cast cast = casts.next();
         if (cast.time < from) {
            break;
         }

         if (cast.dimension == dimension && !(cast.pos.distanceToSqr(center) > radius * radius)) {
            out.add(0, cast);
         }
      }

      return out;
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      TRACKS.clear();
      OPEN.clear();
      frames = 0;
      CASTS.clear();
      HITS.clear();
      DEATHS.clear();
      EFFECTS.clear();
      DATA.clear();
      STATES.clear();
      LAST_CAST.clear();
   }

   public static final class Cast {
      public final ResourceKey<Level> dimension;
      public final Vec3 pos;
      public final String ability;
      public final String pathway;
      public final int sequence;
      public final UUID who;
      public final String name;
      public final long time;
      public final Set<UUID> analyzedBy = new HashSet<>();

      Cast(ResourceKey<Level> dimension, Vec3 pos, String ability, String pathway, int sequence, UUID who, String name, long time) {
         this.dimension = dimension;
         this.pos = pos;
         this.ability = ability;
         this.pathway = pathway;
         this.sequence = sequence;
         this.who = who;
         this.name = name;
         this.time = time;
      }
   }

   private record Data(List<DataValue<?>> values, long time) {
   }

   public record Death(ResourceKey<Level> dimension, UUID victim, Vec3 pos, Component message, long time) {
   }

   public record Fx(ResourceKey<Level> dimension, Vec3 pos, PlayPhotonBlockEffectPacket packet, long time) {
   }

   public record Hit(ResourceKey<Level> dimension, UUID attacker, UUID victim, Vec3 pos, float amount, long time) {
   }

   public record Snapshot(
      ResourceKey<Level> dimension,
      UUID uuid,
      String type,
      String name,
      boolean player,
      boolean ability,
      double x,
      double y,
      double z,
      float yaw,
      float head,
      float body,
      float pitch,
      long time
   ) {
   }

   public record State(
      Component name,
      float health,
      float maxHealth,
      int armor,
      List<ItemStack> equipment,
      List<ItemStack> hands,
      List<ItemStack> items,
      List<MobEffectInstance> effects,
      String pathway,
      int sequence,
      Map<String, Integer> cooldowns,
      long time
   ) {
   }

   private static final class Track {
      final ResourceKey<Level> dimension;
      final UUID uuid;
      final String type;
      final String name;
      final boolean player;
      final boolean ability;
      final double baseX;
      final double baseY;
      final double baseZ;
      final long start;
      long last;
      int size;
      int[] times;
      float[] positions;
      short[] rotations;
      boolean[] holds;
      float minX;
      float maxX;
      float minZ;
      float maxZ;

      Track(
         ResourceKey<Level> dimension,
         UUID uuid,
         String type,
         String name,
         boolean player,
         boolean ability,
         double baseX,
         double baseY,
         double baseZ,
         long start,
         int capacity
      ) {
         this.dimension = dimension;
         this.uuid = uuid;
         this.type = type;
         this.name = name;
         this.player = player;
         this.ability = ability;
         this.baseX = baseX;
         this.baseY = baseY;
         this.baseZ = baseZ;
         this.start = start;
         this.last = start;
         this.times = new int[capacity];
         this.positions = new float[capacity * 3];
         this.rotations = new short[capacity * 4];
         this.holds = new boolean[capacity];
      }

      boolean matches(ResourceKey<Level> dimension, String type, String name, boolean player, boolean ability, long now) {
         return this.dimension == dimension
            && this.type.equals(type)
            && this.name.equals(name)
            && this.player == player
            && this.ability == ability
            && now - this.start < 12000L;
      }

      private void append(long time, float x, float y, float z, short yaw, short head, short body, short pitch, boolean hold) {
         if (this.size == this.times.length) {
            int capacity = this.size * 2;
            this.times = Arrays.copyOf(this.times, capacity);
            this.positions = Arrays.copyOf(this.positions, capacity * 3);
            this.rotations = Arrays.copyOf(this.rotations, capacity * 4);
            this.holds = Arrays.copyOf(this.holds, capacity);
         }

         this.times[this.size] = (int)(time - this.start);
         this.positions[this.size * 3] = x;
         this.positions[this.size * 3 + 1] = y;
         this.positions[this.size * 3 + 2] = z;
         this.rotations[this.size * 4] = yaw;
         this.rotations[this.size * 4 + 1] = head;
         this.rotations[this.size * 4 + 2] = body;
         this.rotations[this.size * 4 + 3] = pitch;
         this.holds[this.size] = hold;
         if (this.size == 0) {
            this.minX = this.maxX = x;
            this.minZ = this.maxZ = z;
         } else {
            this.minX = Math.min(this.minX, x);
            this.maxX = Math.max(this.maxX, x);
            this.minZ = Math.min(this.minZ, z);
            this.maxZ = Math.max(this.maxZ, z);
         }

         this.size++;
      }

      private int flush() {
         if (this.size != 0 && this.last > this.start + this.times[this.size - 1]) {
            int i = this.size - 1;
            this.append(
               this.last,
               this.positions[i * 3],
               this.positions[i * 3 + 1],
               this.positions[i * 3 + 2],
               this.rotations[i * 4],
               this.rotations[i * 4 + 1],
               this.rotations[i * 4 + 2],
               this.rotations[i * 4 + 3],
               true
            );
            return 1;
         } else {
            return 0;
         }
      }

      int add(long now, double x, double y, double z, float yaw, float head, float body, float pitch) {
         float fx = (float)(x - this.baseX);
         float fy = (float)(y - this.baseY);
         float fz = (float)(z - this.baseZ);
         short a = ReconstructionTracker.angle(yaw);
         short b = ReconstructionTracker.angle(head);
         short c = ReconstructionTracker.angle(body);
         short d = ReconstructionTracker.angle(pitch);
         if (this.size > 0 && now - this.last <= 25L) {
            int i = this.size - 1;
            if (this.positions[i * 3] == fx
               && this.positions[i * 3 + 1] == fy
               && this.positions[i * 3 + 2] == fz
               && this.rotations[i * 4] == a
               && this.rotations[i * 4 + 1] == b
               && this.rotations[i * 4 + 2] == c
               && this.rotations[i * 4 + 3] == d) {
               this.last = now;
               return 0;
            }
         }

         int added = this.flush();
         this.append(now, fx, fy, fz, a, b, c, d, false);
         this.last = now;
         return added + 1;
      }

      int close() {
         int added = this.flush();
         this.times = Arrays.copyOf(this.times, this.size);
         this.positions = Arrays.copyOf(this.positions, this.size * 3);
         this.rotations = Arrays.copyOf(this.rotations, this.size * 4);
         this.holds = Arrays.copyOf(this.holds, this.size);
         return added;
      }

      ReconstructionTracker.Track copy() {
         ReconstructionTracker.Track copy = new ReconstructionTracker.Track(
            this.dimension, this.uuid, this.type, this.name, this.player, this.ability, this.baseX, this.baseY, this.baseZ, this.start, Math.max(1, this.size)
         );
         copy.last = this.last;
         copy.size = this.size;
         System.arraycopy(this.times, 0, copy.times, 0, this.size);
         System.arraycopy(this.positions, 0, copy.positions, 0, this.size * 3);
         System.arraycopy(this.rotations, 0, copy.rotations, 0, this.size * 4);
         System.arraycopy(this.holds, 0, copy.holds, 0, this.size);
         copy.minX = this.minX;
         copy.maxX = this.maxX;
         copy.minZ = this.minZ;
         copy.maxZ = this.maxZ;
         return copy;
      }

      boolean near(Vec3 center, double radius) {
         return this.size > 0
            && center.x >= this.baseX + this.minX - radius
            && center.x <= this.baseX + this.maxX + radius
            && center.z >= this.baseZ + this.minZ - radius
            && center.z <= this.baseZ + this.maxZ + radius;
      }

      private void emit(List<ReconstructionTracker.Snapshot> out, int i, long time, Vec3 center, double radius, long from) {
         if (time >= from) {
            double x = this.baseX + this.positions[i * 3];
            double y = this.baseY + this.positions[i * 3 + 1];
            double z = this.baseZ + this.positions[i * 3 + 2];
            if (!(center.distanceToSqr(x, y, z) > radius * radius)) {
               out.add(
                  new ReconstructionTracker.Snapshot(
                     this.dimension,
                     this.uuid,
                     this.type,
                     this.name,
                     this.player,
                     this.ability,
                     x,
                     y,
                     z,
                     ReconstructionTracker.degrees(this.rotations[i * 4]),
                     ReconstructionTracker.degrees(this.rotations[i * 4 + 1]),
                     ReconstructionTracker.degrees(this.rotations[i * 4 + 2]),
                     ReconstructionTracker.degrees(this.rotations[i * 4 + 3]),
                     time
                  )
               );
            }
         }
      }

      private void fill(List<ReconstructionTracker.Snapshot> out, int i, long from, long to, Vec3 center, double radius, long since) {
         for (long time = Math.max(from + 20L, since); time < to; time += 20L) {
            this.emit(out, i, time, center, radius, since);
         }
      }

      void collect(List<ReconstructionTracker.Snapshot> out, Vec3 center, double radius, long from) {
         for (int i = 0; i < this.size; i++) {
            long time = this.start + this.times[i];
            if (this.holds[i] && i > 0) {
               this.fill(out, i - 1, this.start + this.times[i - 1], time, center, radius, from);
            }

            this.emit(out, i, time, center, radius, from);
         }

         if (this.size > 0 && this.last > this.start + this.times[this.size - 1]) {
            this.fill(out, this.size - 1, this.start + this.times[this.size - 1], this.last, center, radius, from);
            this.emit(out, this.size - 1, this.last, center, radius, from);
         }
      }
   }
}
