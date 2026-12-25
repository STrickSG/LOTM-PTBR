package de.jakob.lotm.beyonders.acting.method.trouble;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

public class Trouble {
   public Trouble.Type type = Trouble.Type.LOST;
   public Trouble.State state = Trouble.State.ACTIVE;
   public long created;
   public long deadline;
   public boolean selfResolve;
   public BlockPos answerPos = BlockPos.ZERO;
   public ItemStack item = ItemStack.EMPTY;
   public UUID partner;
   public long threatAt;
   public final List<UUID> threats = new ArrayList<>();
   public boolean threatSpawned;
   public UUID credit;
   public String creditKind = "";
   public long creditTick;
   public final Set<UUID> touched = new HashSet<>();
   public final Map<UUID, Long> divined = new HashMap<>();
   public final Map<UUID, Boolean> predictions = new HashMap<>();
   public final Map<UUID, Long> clues = new HashMap<>();
   public BlockPos cluePos;
   public UUID following;
   public UUID foundBy;
   public String settlement = "";
   public final Set<UUID> dreamEntered = new HashSet<>();
   public final Set<UUID> suggested = new HashSet<>();
   public final Map<UUID, String> answers = new HashMap<>();
   public final Map<UUID, Integer> watched = new HashMap<>();
   public float harm;
   public CompoundTag info = new CompoundTag();

   public boolean active() {
      return this.state == Trouble.State.ACTIVE;
   }

   public void touch(UUID player, String kind, long now) {
      this.touched.add(player);
      this.credit = player;
      this.creditKind = kind;
      this.creditTick = now;
   }

   public String typeName() {
      return this.type.name().toLowerCase(Locale.ROOT);
   }

   public CompoundTag save(Provider provider) {
      CompoundTag t = new CompoundTag();
      t.putString("type", this.type.name());
      t.putString("state", this.state.name());
      t.putLong("created", this.created);
      t.putLong("deadline", this.deadline);
      t.putBoolean("selfResolve", this.selfResolve);
      t.put("answer", NbtUtils.writeBlockPos(this.answerPos));
      if (!this.item.isEmpty()) {
         t.put("item", this.item.save(provider));
      }

      if (this.partner != null) {
         t.putUUID("partner", this.partner);
      }

      t.putLong("threatAt", this.threatAt);
      t.putBoolean("threatSpawned", this.threatSpawned);
      ListTag th = new ListTag();

      for (UUID u : this.threats) {
         th.add(NbtUtils.createUUID(u));
      }

      t.put("threats", th);
      if (this.credit != null) {
         t.putUUID("credit", this.credit);
      }

      t.putString("creditKind", this.creditKind);
      t.putLong("creditTick", this.creditTick);
      ListTag tc = new ListTag();

      for (UUID u : this.touched) {
         tc.add(NbtUtils.createUUID(u));
      }

      t.put("touched", tc);
      t.put("divined", uuidLongs(this.divined));
      CompoundTag pr = new CompoundTag();
      this.predictions.forEach((k, v) -> pr.putBoolean(k.toString(), v));
      t.put("predictions", pr);
      t.put("clues", uuidLongs(this.clues));
      if (this.cluePos != null) {
         t.put("cluePos", NbtUtils.writeBlockPos(this.cluePos));
      }

      if (this.following != null) {
         t.putUUID("following", this.following);
      }

      if (this.foundBy != null) {
         t.putUUID("foundBy", this.foundBy);
      }

      t.putString("settlement", this.settlement);
      ListTag de = new ListTag();

      for (UUID u : this.dreamEntered) {
         de.add(NbtUtils.createUUID(u));
      }

      t.put("dream", de);
      ListTag su = new ListTag();

      for (UUID u : this.suggested) {
         su.add(NbtUtils.createUUID(u));
      }

      t.put("suggested", su);
      CompoundTag an = new CompoundTag();
      this.answers.forEach((k, v) -> an.putString(k.toString(), v));
      t.put("answers", an);
      CompoundTag wa = new CompoundTag();
      this.watched.forEach((k, v) -> wa.putInt(k.toString(), v));
      t.put("watched", wa);
      t.putFloat("harm", this.harm);
      t.put("info", this.info.copy());
      return t;
   }

   public static Trouble load(CompoundTag t, Provider provider) {
      Trouble tr = new Trouble();
      tr.type = Trouble.Type.valueOf(t.getString("type"));
      tr.state = Trouble.State.valueOf(t.getString("state"));
      tr.created = t.getLong("created");
      tr.deadline = t.getLong("deadline");
      tr.selfResolve = t.getBoolean("selfResolve");
      tr.answerPos = NbtUtils.readBlockPos(t, "answer").orElse(BlockPos.ZERO);
      if (t.contains("item")) {
         tr.item = ItemStack.parse(provider, t.getCompound("item")).orElse(ItemStack.EMPTY);
      }

      if (t.hasUUID("partner")) {
         tr.partner = t.getUUID("partner");
      }

      tr.threatAt = t.getLong("threatAt");
      tr.threatSpawned = t.getBoolean("threatSpawned");

      for (Tag u : t.getList("threats", 11)) {
         tr.threats.add(NbtUtils.loadUUID(u));
      }

      if (t.hasUUID("credit")) {
         tr.credit = t.getUUID("credit");
      }

      tr.creditKind = t.getString("creditKind");
      tr.creditTick = t.getLong("creditTick");

      for (Tag u : t.getList("touched", 11)) {
         tr.touched.add(NbtUtils.loadUUID(u));
      }

      readUuidLongs(t.getCompound("divined"), tr.divined);
      CompoundTag pr = t.getCompound("predictions");

      for (String k : pr.getAllKeys()) {
         tr.predictions.put(UUID.fromString(k), pr.getBoolean(k));
      }

      readUuidLongs(t.getCompound("clues"), tr.clues);
      if (t.contains("cluePos")) {
         tr.cluePos = (BlockPos)NbtUtils.readBlockPos(t, "cluePos").orElse(null);
      }

      if (t.hasUUID("following")) {
         tr.following = t.getUUID("following");
      }

      if (t.hasUUID("foundBy")) {
         tr.foundBy = t.getUUID("foundBy");
      }

      tr.settlement = t.getString("settlement");

      for (Tag u : t.getList("dream", 11)) {
         tr.dreamEntered.add(NbtUtils.loadUUID(u));
      }

      for (Tag u : t.getList("suggested", 11)) {
         tr.suggested.add(NbtUtils.loadUUID(u));
      }

      CompoundTag an = t.getCompound("answers");

      for (String k : an.getAllKeys()) {
         tr.answers.put(UUID.fromString(k), an.getString(k));
      }

      CompoundTag wa = t.getCompound("watched");

      for (String k : wa.getAllKeys()) {
         tr.watched.put(UUID.fromString(k), wa.getInt(k));
      }

      tr.harm = t.getFloat("harm");
      tr.info = t.getCompound("info").copy();
      return tr;
   }

   private static CompoundTag uuidLongs(Map<UUID, Long> map) {
      CompoundTag c = new CompoundTag();
      map.forEach((k, v) -> c.putLong(k.toString(), v));
      return c;
   }

   private static void readUuidLongs(CompoundTag c, Map<UUID, Long> into) {
      for (String k : c.getAllKeys()) {
         into.put(UUID.fromString(k), c.getLong(k));
      }
   }

   public static enum State {
      ACTIVE,
      SUCCESS,
      FAIL;
   }

   public static enum Type {
      LOST,
      THREATENED,
      SICK,
      WANTING,
      STRANDED,
      DISPUTE;
   }
}
