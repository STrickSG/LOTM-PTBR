package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SefirotData;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonMobs;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.menu.MoonChoices;
import de.jakob.lotm.beyonders.abilities.moon.servants.MoonContracts;
import de.jakob.lotm.beyonders.acting.method.MoonActing;
import de.jakob.lotm.beyonders.sefirah.SefirahHandler;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.moon.MoonOldOnePacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public class DoorsOfSummoningAbility extends SelectableAbility {
   private static final int SUMMON_TICKS = 6000;
   private static final String CONTRACTOR = "doors_contractor";
   private static final String POWER = "doors_power";
   private static final String SEPHIRAH = "doors_sephirah";
   private static final String OLD_ONE = "doors_old_one";
   private static final int CHANNEL_GOD = 400;
   private static final int CHANNEL_OLD_ONE = 200;
   private static final int LENT_TOGGLE_TICKS = 400;
   private static final Map<UUID, Integer> PICKS = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> DOOR_INDEX = new ConcurrentHashMap<>();
   private static final String SUMMON_COOLDOWN = "lotm_moon_doors_ready";

   static {
      MoonChoices.register("doors_contractor", (player, key) -> pickContractor(player, key, false));
      MoonChoices.register("doors_power", (player, key) -> pickContractor(player, key, true));
      MoonChoices.register("doors_sephirah", DoorsOfSummoningAbility::openSephirah);
      MoonChoices.register("doors_old_one", (player, key) -> {
         if ("confirm".equals(key)) {
            greatOldOne(player);
         }
      });
   }

   public DoorsOfSummoningAbility(String id) {
      super(id, 5.0F);
      this.canAlwaysBeUsed = true;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeImitated = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 3));
   }

   @Override
   protected float getSpiritualityCost() {
      return 400.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.doors_of_summoning.spirit",
         "ability.lotmcraft.doors_of_summoning.contract",
         "ability.lotmcraft.doors_of_summoning.contractor",
         "ability.lotmcraft.doors_of_summoning.power",
         "ability.lotmcraft.doors_of_summoning.old_one",
         "ability.lotmcraft.doors_of_summoning.sephirah"
      };
   }

   @Override
   public String[] getSequenceDependantAbilityNames(int sequence) {
      String[] all = this.getAllAbilityNames();
      return sequence <= 0 ? all : Arrays.copyOf(all, 4);
   }

   public static int doors(int seq) {
      return seq <= 0 ? 5 : (seq <= 2 ? 3 : 1);
   }

   private boolean summonReady(LivingEntity entity) {
      long ready = MoonUtil.data(entity).getLong("lotm_moon_doors_ready");
      long now = entity.level().getGameTime();
      if (now >= ready || entity instanceof Player p && p.isCreative()) {
         return true;
      }
      MoonUtil.fail(entity, this, "lotm.moon.doors.cooldown", (ready - now) / 20L + 1L);
      return false;
   }

   private static void startSummonCooldown(LivingEntity entity) {
      MoonUtil.data(entity).putLong("lotm_moon_doors_ready", entity.level().getGameTime() + 6000L);
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
      if (!(level instanceof ServerLevel server)) {
         return;
      }
      int seq = AbilityUtil.getSeqWithArt(entity, this);
      if (selected == 1) {
         this.contract(server, entity);
         return;
      }
      if (selected == 5) {
         this.sephirah(entity);
         return;
      }
      if (!this.summonReady(entity)) {
         return;
      }
      if (server.random.nextFloat() < 0.01F) {
         startSummonCooldown(entity);
         hostileSpirit(server, entity, seq);
         return;
      }
      switch (selected) {
         case 0 -> {
            startSummonCooldown(entity);
            summonSpirits(server, entity, seq);
         }
         case 2, 3 -> {
            if (entity instanceof ServerPlayer player) {
               openContractors(player, selected == 3, true);
            }
         }
         case 4 -> {
            if (entity instanceof ServerPlayer player) {
               MoonChoices.open(
                  player,
                  "doors_old_one",
                  Component.translatable("gui.lotmcraft.moon.old_one"),
                  List.of(
                     new MoonChoices.Entry("confirm", Component.translatable("gui.lotmcraft.moon.old_one_confirm")),
                     new MoonChoices.Entry("cancel", Component.translatable("gui.lotmcraft.moon.decline"))
                  )
               );
            }
         }
         default -> {}
      }
   }

   private static Vec3 doorPos(LivingEntity entity, int i, int n) {
      return doorPos(entity, i, n, false);
   }

   private static Vec3 doorPos(LivingEntity entity, int i, int n, boolean behind) {
      Vec3 look = entity.getLookAngle().multiply(1.0, 0.0, 1.0);
      if (look.lengthSqr() < 1.0E-4) {
         look = new Vec3(0.0, 0.0, 1.0);
      }

      look = look.normalize();
      if (behind) {
         look = look.reverse();
      }

      float spread = n == 1 ? 0.0F : (i - (n - 1) / 2.0F) * 0.55F;
      double c = Math.cos(spread);
      double s = Math.sin(spread);
      Vec3 dir = new Vec3(look.x * c - look.z * s, 0.0, look.x * s + look.z * c);
      Vec3 p = entity.position().add(dir.scale(4.0));
      Level level = entity.level();
      BlockPos b = BlockPos.containing(p);

      for (int k = 0; k < 4 && !level.getBlockState(b).isAir(); k++) {
         b = b.above();
      }

      for (int k = 0; k < 4 && level.getBlockState(b.below()).isAir(); k++) {
         b = b.below();
      }

      return new Vec3(p.x, b.getY(), p.z);
   }

   private static void openDoor(ServerLevel level, Vec3 pos, LivingEntity facing, int life) {
      Vec3 dir = facing.position().subtract(pos);
      MoonFx.send(level, MoonFx.Kind.DOOR, pos, new Vec3(dir.x, 0.0, dir.z), 3.2F, 14214399, life, null);
      level.playSound(null, BlockPos.containing(pos), SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.PLAYERS, 1.2F, 0.5F);
      level.playSound(null, BlockPos.containing(pos), SoundEvents.WOODEN_DOOR_OPEN, SoundSource.PLAYERS, 1.2F, 0.4F);
   }

   private static void summonSpirits(ServerLevel level, LivingEntity caster, int seq) {
      int n = doors(seq);

      for (int i = 0; i < n; i++) {
         Vec3 pos = doorPos(caster, i, n);
         openDoor(level, pos, caster, 70);
         ServerScheduler.scheduleDelayed(
            20 + i * 6,
            () -> {
               if (!caster.isAlive()) {
                  return;
               }
               int spiritSeq = Math.clamp((long)(seq + (level.random.nextBoolean() ? 1 : -1)), 1, 9);
               BeyonderNPCEntity spirit = MoonMobs.spawnFormNpc(
                  level, pos, MoonMobs.randomPathway(level.random), spiritSeq, false, MoonMobs.randomSpiritForm(level.random)
               );
               spirit.getPersistentData().putBoolean("lotm_moon_summoned_spirit", true);
               spirit.getPersistentData().putLong("lotm_moon_expires", level.getGameTime() + 6000L);
               SubordinateUtils.turnEntityIntoSubordinate(spirit, caster);
               MoonActing.summoned(caster, spirit);
            },
            level
         );
      }
   }

   private static void hostileSpirit(ServerLevel level, LivingEntity caster, int seq) {
      Vec3 pos = doorPos(caster, 0, 1);
      MoonFx.send(level, MoonFx.Kind.DOOR, pos, caster.position().subtract(pos), 3.2F, 14688314, 70, null);
      level.playSound(null, BlockPos.containing(pos), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.6F, 1.6F);
      MoonUtil.msg(caster, -6090721, "lotm.moon.doors.hostile");
      ServerScheduler.scheduleDelayed(
         20,
         () -> {
            int spiritSeq = Math.clamp((long)(seq + (level.random.nextBoolean() ? 1 : -1)), 1, 9);
            BeyonderNPCEntity spirit = MoonMobs.spawnFormNpc(
               level, pos, MoonMobs.randomPathway(level.random), spiritSeq, true, MoonMobs.randomSpiritForm(level.random)
            );
            spirit.getPersistentData().putBoolean("lotm_moon_summoned_spirit", true);
            spirit.getPersistentData().putLong("lotm_moon_expires", level.getGameTime() + 6000L);
            spirit.setTarget(caster);
         },
         level
      );
   }

   private void contract(ServerLevel level, LivingEntity entity) {
      if (!(entity instanceof ServerPlayer player)) {
         return;
      }
      LivingEntity found = AbilityUtil.getTargetEntity(entity, 16, 1.5F, false, true);
      LivingEntity target = (LivingEntity)(found == null ? player : found);
      MoonFx.send(level, MoonFx.Kind.SIGIL, target.position(), 1.4F, 14214399, 40);
      MoonContracts.offer(player, target);
      AbilityUtil.refund(player, this);
   }

   private static void openContractors(ServerPlayer player, boolean power, boolean first) {
      List<CompoundTag> contractors = MoonContracts.contractors(player.server, player.getUUID());
      if (contractors.isEmpty()) {
         MoonUtil.msg(player, -6090721, "lotm.moon.doors.no_contractors");
         PICKS.remove(player.getUUID());
         return;
      }
      if (first) {
         PICKS.put(player.getUUID(), doors(BeyonderData.getSequence(player)));
         DOOR_INDEX.put(player.getUUID(), 0);
      }

      List<MoonChoices.Entry> entries = new ArrayList<>();

      for (CompoundTag c : contractors) {
         int seq = c.getInt("seq");
         Component label = Component.literal(c.getString("name")).append(Component.literal(seq >= 10 ? "" : "  (" + seq + ")").withColor(-6645072));
         entries.add(new MoonChoices.Entry(c.getUUID("id").toString(), label));
      }

      MoonChoices.open(
         player,
         power ? "doors_power" : "doors_contractor",
         Component.translatable(
            power ? "gui.lotmcraft.moon.call_for_power" : "gui.lotmcraft.moon.summon_contractor", new Object[]{PICKS.getOrDefault(player.getUUID(), 1)}
         ),
         entries
      );
   }

   private static void pickContractor(ServerPlayer player, String key, boolean power) {
      UUID id;
      try {
         id = UUID.fromString(key);
      } catch (IllegalArgumentException e) {
         return;
      }

      if (!MoonContracts.hasContract(player.server, player.getUUID(), id)) {
         return;
      }
      int seq = BeyonderData.getSequence(player);
      int n = doors(seq);
      int index = DOOR_INDEX.merge(player.getUUID(), 1, Integer::sum) - 1;
      Vec3 door = doorPos(player, index % n, n, power);
      if (index == 0) {
         startSummonCooldown(player);
      }

      if (power) {
         callForPower(player, id, door);
      } else {
         LivingEntity contractor = MoonContracts.contractor(player.server, id);
         boolean god = contractor != null && BeyonderData.isBeyonder(contractor) && BeyonderData.getSequence(contractor) <= 0;
         if (god && BeyonderData.getSequence(player) > 0) {
            channel(player, 400, 64.0, "lotm.moon.doors.channel_god", () -> summonContractor(player, id, door));
         } else {
            summonContractor(player, id, door);
         }
      }

      int left = PICKS.merge(player.getUUID(), -1, Integer::sum);
      if (left > 0 && n > 1) {
         openContractors(player, power, false);
      } else {
         PICKS.remove(player.getUUID());
      }
   }

   private static void summonContractor(ServerPlayer player, UUID id, Vec3 door) {
      MoonContracts.summon(player, id, door);
      LivingEntity contractor = MoonContracts.contractor(player.server, id);
      if (contractor != null) {
         MoonActing.summoned(player, contractor);
      }
   }

   private static void callForPower(ServerPlayer player, UUID id, Vec3 door) {
      CompoundTag entry = null;

      for (CompoundTag c : MoonContracts.contractors(player.server, player.getUUID())) {
         if (c.getUUID("id").equals(id)) {
            entry = c;
         }
      }

      if (entry == null) {
         return;
      }
      String path = entry.getString("pathway");
      int seq = entry.getInt("seq");
      if (seq >= 10 || path.isEmpty() || "none".equals(path)) {
         MoonUtil.msg(player, -6090721, "lotm.moon.doors.no_power", entry.getString("name"));
         return;
      }
      List<Ability> options = new ArrayList<>();

      int abilitySeq = seq;
      while (abilitySeq <= 9 && options.isEmpty()) {
         for (Ability a : LOTMCraft.abilityHandler.getByPathwayAndSequenceExact(path, abilitySeq)) {
            if (a instanceof ToggleAbility || !a.canBeUsedByNPC || a instanceof DoorsOfSummoningAbility) {
               continue;
            }
            options.add(a);
         }
         abilitySeq++;
      }

      if (options.isEmpty()) {
         MoonUtil.msg(player, -6090721, "lotm.moon.doors.no_power", entry.getString("name"));
         return;
      }
      ServerLevel level = player.serverLevel();
      openDoor(level, door, player, 50);
      Ability ability = options.get(level.random.nextInt(options.size()));
      String name = entry.getString("name");
      ServerScheduler.scheduleDelayed(
         15,
         () -> {
            if (!player.isAlive()) {
               return;
            }
            Set<ToggleAbility> togglesBefore = new HashSet<>(ToggleAbility.getActiveAbilitiesForEntity(player));
            TransformationComponent form = (TransformationComponent)player.getData(ModAttachments.TRANSFORMATION_COMPONENT);
            boolean wasTransformed = form.isTransformed();
            int formBefore = form.getTransformationIndex();
            if (ability instanceof SelectableAbility selectable) {
               int subs = Math.min(
                  selectable.getSequenceDependantAbilityNames(seq).length,
                  selectable.getSequenceDependantAbilityNames(BeyonderData.getSequence(player)).length
               );
               if (subs > 0) {
                  selectable.addSubAbilityOverride(player, level.random.nextInt(subs));
               }
            }

            AbilityUtil.setArtifactScaling(player, path, seq);
            ability.useAbility(level, player, false, false, false, false);
            AbilityUtil.removeArtifactScaling(player);
            ability.clearArtifactScaling(player);
            MoonUtil.msg(player, -2562817, "lotm.moon.doors.power", name, Component.translatable("lotmcraft." + ability.getId()));
            endLentToggles(player, togglesBefore, wasTransformed, formBefore);
         },
         level
      );
   }

   private static void endLentToggles(ServerPlayer player, Set<ToggleAbility> togglesBefore, boolean wasTransformed, int formBefore) {
      Set<ToggleAbility> started = new HashSet<>(ToggleAbility.getActiveAbilitiesForEntity(player));
      started.removeAll(togglesBefore);
      TransformationComponent form = (TransformationComponent)player.getData(ModAttachments.TRANSFORMATION_COMPONENT);
      boolean newForm = form.isTransformed() && (!wasTransformed || form.getTransformationIndex() != formBefore);
      int formIndex = form.getTransformationIndex();
      if (started.isEmpty() && !newForm) {
         return;
      }
      ServerScheduler.scheduleDelayed(400, () -> {
         for (ToggleAbility t : started) {
            t.forceCancel(player.serverLevel(), player);
         }

         TransformationComponent now = (TransformationComponent)player.getData(ModAttachments.TRANSFORMATION_COMPONENT);
         if (newForm && now.isTransformed() && now.getTransformationIndex() == formIndex) {
            now.setTransformedAndSync(false, player);
         }
      }, player.serverLevel());
   }

   private void sephirah(LivingEntity entity) {
      if (!(entity instanceof ServerPlayer player)) {
         return;
      }
      if (SefirahHandler.isInSefirot(player)) {
         ServerLevel level = player.serverLevel();
         openDoor(level, player.position().add(player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(2.0)), player, 40);
         ServerScheduler.scheduleDelayed(20, () -> SefirahHandler.leaveSefirah(player, true), level);
         return;
      }
      List<MoonChoices.Entry> entries = new ArrayList<>();

      for (String s : SefirahHandler.implementedSefirah) {
         if ("empty".equals(s)) {
            continue;
         }
         entries.add(new MoonChoices.Entry(s, Component.translatable("lotm.sefirot." + s)));
      }

      MoonChoices.open(player, "doors_sephirah", Component.translatable("gui.lotmcraft.moon.sephirah"), entries);
   }

   private static void openSephirah(ServerPlayer player, String sefirah) {
      ServerLevel level = player.serverLevel();
      UUID owner = SefirotData.get(player.server).getOwner(sefirah);
      if (owner != null && !owner.equals(player.getUUID()) && !MoonContracts.hasContract(player.server, player.getUUID(), owner)) {
         MoonUtil.msg(player, -6090721, "lotm.moon.doors.sephirah_owned");
         return;
      }
      Vec3 door = doorPos(player, 0, 1);
      openDoor(level, door, player, 240);
      AtomicBoolean done = new AtomicBoolean(false);
      ServerScheduler.scheduleForDuration(0, 5, 200, () -> {
         if (done.get() || !player.isAlive() || player.level() != level) {
            return;
         }
         if (player.position().distanceToSqr(door.x, player.getY(), door.z) < 1.2 && Math.abs(player.getY() - door.y) < 2.0) {
            done.set(true);
            SefirahHandler.teleportToSefirot(player, sefirah, true);
         }
      }, level);
   }

   private static void greatOldOne(ServerPlayer player) {
      for (ServerPlayer p : player.server.getPlayerList().getPlayers()) {
         MoonUtil.chat(p, -6090721, "lotm.moon.doors.old_one_warning", player.getDisplayName());
      }

      ServerLevel level = player.serverLevel();
      Vec3 look = player.getLookAngle();
      Vec3 rawFlat = new Vec3(look.x, 0.0, look.z);
      Vec3 flat = rawFlat.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : rawFlat.normalize();
      Vec3 spot = player.position().add(flat.scale(34.0));
      int ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(spot.x), (int)Math.floor(spot.z));
      Vec3 door = new Vec3(spot.x, Math.max((double)ground, player.getY() - 6.0), spot.z);
      oldOneVisual(level, 0, door, flat.reverse(), 200);
      AtomicBoolean done = new AtomicBoolean(false);
      long callStart = level.getGameTime();
      long[] nextBeat = new long[]{callStart};
      ServerScheduler.scheduleForDuration(0, 1, 200, () -> {
         long now = level.getGameTime();
         if (done.get() || now < nextBeat[0]) {
            return;
         }
         float progress = Mth.clamp((float)(now - callStart) / 200.0F, 0.0F, 1.0F);
         nextBeat[0] = now + Math.round(22.0F - 13.0F * progress);

         for (ServerPlayer p : oldOneListeners(player)) {
            p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 0.6F + 0.6F * progress, 0.55F + 0.35F * progress);
         }
      }, () -> {}, level);
      int[] beats = new int[]{0, 40, 90, 130, 170};

      for (int k = 0; k < beats.length; k++) {
         int idx = k;
         ServerScheduler.scheduleDelayed(beats[k], () -> {
            if (done.get()) {
               return;
            }
            for (ServerPlayer p : oldOneListeners(player)) {
               switch (idx) {
                  case 0:
                     p.playNotifySound(SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 0.8F, 0.5F);
                     break;
                  case 1:
                  case 3:
                     p.playNotifySound(SoundEvents.IRON_DOOR_OPEN, SoundSource.HOSTILE, 1.2F, 0.25F);
                     break;
                  case 2:
                     p.playNotifySound(SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 1.0F, 0.45F);
                     break;
                  default:
                     p.playNotifySound(SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.0F, 0.35F);
               }
            }
         }, level);
      }

      channel(player, 200, -1.0, "lotm.moon.doors.channel_old_one", () -> {
         done.set(true);
         ServerLevel overworld = player.server.overworld();
         MoonUtil.data(player).putLong("lotm_moon_doors_ready", player.level().getGameTime() + 6000L);
         oldOneVisual(level, 1, door, flat.reverse(), 0);

         for (ServerPlayer p : player.server.getPlayerList().getPlayers()) {
            MoonUtil.chat(p, -6090721, "lotm.moon.doors.old_one_arrived");
            p.playNotifySound(SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 1.0F, 0.3F);
            p.playNotifySound(SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.0F, 0.5F);
         }

         List<LivingEntity> doomed = new ArrayList<>();

         for (Entity e : overworld.getAllEntities()) {
            if (e instanceof LivingEntity l && l.isAlive()) {
               doomed.add(l);
            }
         }

         for (LivingEntity l : doomed) {
            if (l instanceof Player p && (p.isCreative() || p.isSpectator())) {
               continue;
            }
            l.kill();
         }
      }, () -> {
         done.set(true);
         oldOneVisual(level, 2, door, flat.reverse(), 0);

         for (ServerPlayer p : oldOneListeners(player)) {
            p.playNotifySound(SoundEvents.IRON_DOOR_CLOSE, SoundSource.HOSTILE, 1.4F, 0.3F);
         }
      });
   }

   private static List<ServerPlayer> oldOneListeners(ServerPlayer summoner) {
      return summoner.server.overworld().players();
   }

   private static void oldOneVisual(ServerLevel level, int phase, Vec3 door, Vec3 facing, int ticks) {
      PacketHandler.sendToAllPlayersInSameLevel(
         new MoonOldOnePacket(phase, door.x, door.y, door.z, (float)facing.x, (float)facing.z, ticks), level.getServer().overworld()
      );
   }

   private static void channel(ServerPlayer player, int ticks, double notifyRadius, String key, Runnable onDone) {
      channel(player, ticks, notifyRadius, key, onDone, () -> {});
   }

   private static void channel(ServerPlayer player, int ticks, double notifyRadius, String key, Runnable onDone, Runnable onBroken) {
      ServerLevel level = player.serverLevel();
      Vec3 start = player.position();

      for (ServerPlayer p : player.server.getPlayerList().getPlayers()) {
         if (p == player) {
            continue;
         }
         if (notifyRadius < 0.0 || p.level() == level && p.distanceToSqr(start) <= notifyRadius * notifyRadius) {
            MoonUtil.chat(p, -2562817, key, player.getDisplayName());
         }
      }

      MoonFx.send(level, MoonFx.Kind.SIGIL, start, 3.5F, 14214399, ticks);
      MoonUtil.msg(player, -2562817, "lotm.moon.doors.channeling", ticks / 20);
      AtomicBoolean broken = new AtomicBoolean(false);
      ServerScheduler.scheduleForDuration(0, 5, ticks, () -> {
         if (broken.get()) {
            return;
         }
         if (!player.isAlive() || player.level() != level || player.position().distanceToSqr(start) > 2.25) {
            broken.set(true);
            MoonUtil.msg(player, -6090721, "lotm.moon.doors.channel_broken");
            onBroken.run();
         }
      }, () -> {
         if (!broken.get()) {
            onDone.run();
         }
      }, level);
   }

   @Override
   public int getNPCSelectedAbility(LivingEntity entity, Level level) {
      return NPCAI.attack(entity, 24.0) && entity.getRandom().nextInt(3) == 0 ? 0 : -1;
   }
}
