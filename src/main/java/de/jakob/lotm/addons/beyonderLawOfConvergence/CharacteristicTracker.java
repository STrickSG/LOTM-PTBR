package de.jakob.lotm.addons.beyonderLawOfConvergence;

import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.custom.ConcealedBundleItem;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import org.jetbrains.annotations.Nullable;

public class CharacteristicTracker extends SavedData {
   private static final String NAME = "lotm_characteristic_tracker";
   public static final Factory<CharacteristicTracker> FACTORY = new Factory<CharacteristicTracker>(CharacteristicTracker::new, CharacteristicTracker::new, null);
   final Map<UUID, CharacteristicTracker.Entry> entries = new HashMap<>();
   final Map<UUID, Map<String, Integer>> absorbed = new HashMap<>();
   final Map<UUID, Long> loggedOut = new HashMap<>();
   final Map<UUID, Integer> loggedOutSequence = new HashMap<>();
   final Map<UUID, Integer> penaltySteps = new HashMap<>();
   final Set<UUID> confiscated = new HashSet<>();
   final Map<UUID, ConvergenceHunt.Hunt> hunts = new HashMap<>();
   boolean npcsPlaced;

   public CharacteristicTracker() {
   }

   public CharacteristicTracker(CompoundTag tag, Provider provider) {
      for (Tag t : tag.getList("entries", 10)) {
         CompoundTag e = (CompoundTag)t;

         try {
            ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(e.getString("dim")));
            this.entries
               .put(
                  e.getUUID("id"),
                  new CharacteristicTracker.Entry(
                     CharacteristicTracker.Kind.valueOf(e.getString("kind")),
                     e.getString("path"),
                     e.getInt("seq"),
                     CharacteristicTracker.State.valueOf(e.getString("state")),
                     dimension,
                     BlockPos.of(e.getLong("pos")),
                     e.hasUUID("holder") ? e.getUUID("holder") : null
                  )
               );
         } catch (IllegalArgumentException var10) {
         }
      }

      CompoundTag absorbedTag = tag.getCompound("absorbed");

      for (String key : absorbedTag.getAllKeys()) {
         CompoundTag inner = absorbedTag.getCompound(key);
         Map<String, Integer> counts = new HashMap<>();

         for (String c : inner.getAllKeys()) {
            counts.put(c, inner.getInt(c));
         }

         this.absorbed.put(UUID.fromString(key), counts);
      }

      CompoundTag out = tag.getCompound("logged_out");

      for (String key : out.getAllKeys()) {
         this.loggedOut.put(UUID.fromString(key), out.getLong(key));
      }

      CompoundTag outSequence = tag.getCompound("logged_out_sequence");

      for (String key : outSequence.getAllKeys()) {
         this.loggedOutSequence.put(UUID.fromString(key), outSequence.getInt(key));
      }

      CompoundTag steps = tag.getCompound("penalty_steps");

      for (String key : steps.getAllKeys()) {
         this.penaltySteps.put(UUID.fromString(key), steps.getInt(key));
      }

      for (Tag t : tag.getList("confiscated", 10)) {
         this.confiscated.add(((CompoundTag)t).getUUID("id"));
      }

      CompoundTag huntTag = tag.getCompound("hunts");

      for (String key : huntTag.getAllKeys()) {
         this.hunts.put(UUID.fromString(key), ConvergenceHunt.Hunt.load(huntTag.getCompound(key)));
      }

      this.npcsPlaced = tag.getBoolean("npcs_placed");
   }

   public CompoundTag save(CompoundTag tag, Provider provider) {
      ListTag list = new ListTag();

      for (Map.Entry<UUID, CharacteristicTracker.Entry> e : this.entries.entrySet()) {
         CompoundTag t = new CompoundTag();
         CharacteristicTracker.Entry entry = e.getValue();
         t.putUUID("id", e.getKey());
         t.putString("kind", entry.kind.name());
         t.putString("path", entry.pathway);
         t.putInt("seq", entry.sequence);
         t.putString("state", entry.state.name());
         t.putString("dim", entry.dimension.location().toString());
         t.putLong("pos", entry.pos.asLong());
         if (entry.holder != null) {
            t.putUUID("holder", entry.holder);
         }

         list.add(t);
      }

      tag.put("entries", list);
      CompoundTag absorbedTag = new CompoundTag();
      this.absorbed.forEach((idx, counts) -> {
         CompoundTag inner = new CompoundTag();
         counts.forEach(inner::putInt);
         absorbedTag.put(idx.toString(), inner);
      });
      tag.put("absorbed", absorbedTag);
      CompoundTag out = new CompoundTag();
      this.loggedOut.forEach((idx, time) -> out.putLong(idx.toString(), time));
      tag.put("logged_out", out);
      CompoundTag outSequence = new CompoundTag();
      this.loggedOutSequence.forEach((idx, seq) -> outSequence.putInt(idx.toString(), seq));
      tag.put("logged_out_sequence", outSequence);
      CompoundTag steps = new CompoundTag();
      this.penaltySteps.forEach((idx, step) -> steps.putInt(idx.toString(), step));
      tag.put("penalty_steps", steps);
      ListTag taken = new ListTag();

      for (UUID id : this.confiscated) {
         CompoundTag t = new CompoundTag();
         t.putUUID("id", id);
         taken.add(t);
      }

      tag.put("confiscated", taken);
      CompoundTag huntTag = new CompoundTag();
      this.hunts.forEach((idx, hunt) -> huntTag.put(idx.toString(), hunt.save()));
      tag.put("hunts", huntTag);
      tag.putBoolean("npcs_placed", this.npcsPlaced);
      return tag;
   }

   public static CharacteristicTracker get(MinecraftServer server) {
      return (CharacteristicTracker)server.overworld().getDataStorage().computeIfAbsent(FACTORY, "lotm_characteristic_tracker");
   }

   @Nullable
   public static CharacteristicTracker.Source sourceOf(ItemStack stack) {
      if (stack.isEmpty()) {
         return null;
      } else {
         SealedArtifactData data = (SealedArtifactData)stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
         if (data != null) {
            return new CharacteristicTracker.Source(CharacteristicTracker.Kind.ARTIFACT, data.pathway(), data.sequence());
         } else if (stack.getItem() instanceof BeyonderPotion potion) {
            return new CharacteristicTracker.Source(CharacteristicTracker.Kind.POTION, potion.getPathway(), potion.getSequence());
         } else {
            return stack.getItem() instanceof BeyonderCharacteristicItem characteristic
               ? new CharacteristicTracker.Source(CharacteristicTracker.Kind.CHARACTERISTIC, characteristic.getPathway(), characteristic.getSequence())
               : null;
         }
      }
   }

   public static boolean blockedFromEnderChest(ItemStack stack) {
      return sourceOf(stack) != null || stack.getItem() instanceof ConcealedBundleItem;
   }

   public static void forEachNested(ItemStack stack, Consumer<ItemStack> visitor) {
      ItemContainerContents container = (ItemContainerContents)stack.get(DataComponents.CONTAINER);
      if (container != null) {
         for (ItemStack inner : container.nonEmptyItems()) {
            visitor.accept(inner);
            forEachNested(inner, visitor);
         }
      }

      BundleContents bundle = (BundleContents)stack.get(DataComponents.BUNDLE_CONTENTS);
      if (bundle != null) {
         for (ItemStack inner : bundle.items()) {
            visitor.accept(inner);
            forEachNested(inner, visitor);
         }
      }
   }

   public static Set<UUID> ids(Collection<ItemStack> stacks) {
      Set<UUID> ids = new HashSet<>();

      for (ItemStack stack : stacks) {
         UUID id = (UUID)stack.get(ModDataComponents.TRACKED_ID);
         if (id != null) {
            ids.add(id);
         }
      }

      return ids;
   }

   public static void forget(@Nullable MinecraftServer server, ItemStack stack) {
      if (server != null) {
         UUID id = (UUID)stack.get(ModDataComponents.TRACKED_ID);
         if (id != null) {
            get(server).remove(id);
         }
      }
   }

   @Nullable
   public UUID see(ItemStack stack, boolean assign, CharacteristicTracker.State state, ResourceKey<Level> dimension, BlockPos pos, @Nullable UUID holder) {
      CharacteristicTracker.Source source = sourceOf(stack);
      if (source == null) {
         return null;
      } else {
         UUID id = (UUID)stack.get(ModDataComponents.TRACKED_ID);
         if (id == null) {
            if (!assign) {
               return null;
            }

            id = UUID.randomUUID();
            stack.set(ModDataComponents.TRACKED_ID, id);
         }

         if (this.confiscated.contains(id)) {
            return null;
         } else {
            CharacteristicTracker.Entry entry = this.entries.get(id);
            if (entry != null && entry.kind == source.kind() && entry.sequence == source.sequence() && entry.pathway.equals(source.pathway())) {
               if (entry.state != state || !entry.dimension.equals(dimension) || !entry.pos.equals(pos) || !Objects.equals(entry.holder, holder)) {
                  entry.state = state;
                  entry.dimension = dimension;
                  entry.pos = pos.immutable();
                  entry.holder = holder;
                  this.setDirty();
               }

               return id;
            } else {
               this.entries
                  .put(id, new CharacteristicTracker.Entry(source.kind(), source.pathway(), source.sequence(), state, dimension, pos.immutable(), holder));
               this.setDirty();
               return id;
            }
         }
      }
   }

   public void remove(UUID id) {
      if (this.entries.remove(id) != null) {
         this.setDirty();
      }
   }

   @Nullable
   public CharacteristicTracker.Entry entry(UUID id) {
      return this.entries.get(id);
   }

   public UUID addNpc(String pathway, int sequence, ResourceKey<Level> dimension, BlockPos pos) {
      UUID id = UUID.randomUUID();
      this.entries
         .put(
            id,
            new CharacteristicTracker.Entry(
               CharacteristicTracker.Kind.NPC, pathway, sequence, CharacteristicTracker.State.NPC, dimension, pos.immutable(), null
            )
         );
      this.setDirty();
      return id;
   }

   public Map<UUID, CharacteristicTracker.Entry> entries() {
      return this.entries;
   }

   public void setAbsorbed(UUID player, Map<String, Integer> counts) {
      if (counts.isEmpty()) {
         if (this.absorbed.remove(player) != null) {
            this.setDirty();
         }
      } else if (!counts.equals(this.absorbed.get(player))) {
         this.absorbed.put(player, new HashMap<>(counts));
         this.setDirty();
      }
   }

   public int absorbed(UUID player, String path, int seq) {
      Map<String, Integer> counts = this.absorbed.get(player);
      return counts == null ? 0 : counts.getOrDefault(path + ":" + seq, 0);
   }

   public int count(String path, int seq, @Nullable UUID exclude, Set<UUID> excludedItems) {
      int res = 0;

      for (Map.Entry<UUID, CharacteristicTracker.Entry> e : this.entries.entrySet()) {
         CharacteristicTracker.Entry entry = e.getValue();
         if (entry.sequence == seq && entry.pathway.equals(path) && !excludedItems.contains(e.getKey())) {
            res++;
         }
      }

      for (Map.Entry<UUID, Map<String, Integer>> ex : this.absorbed.entrySet()) {
         if (!ex.getKey().equals(exclude)) {
            res += ex.getValue().getOrDefault(path + ":" + seq, 0);
         }
      }

      return res;
   }

   public static final class Entry {
      public final CharacteristicTracker.Kind kind;
      public final String pathway;
      public final int sequence;
      public CharacteristicTracker.State state;
      public ResourceKey<Level> dimension;
      public BlockPos pos;
      @Nullable
      public UUID holder;

      Entry(
         CharacteristicTracker.Kind kind,
         String pathway,
         int sequence,
         CharacteristicTracker.State state,
         ResourceKey<Level> dimension,
         BlockPos pos,
         @Nullable UUID holder
      ) {
         this.kind = kind;
         this.pathway = pathway;
         this.sequence = sequence;
         this.state = state;
         this.dimension = dimension;
         this.pos = pos;
         this.holder = holder;
      }
   }

   public static enum Kind {
      NPC,
      ARTIFACT,
      POTION,
      CHARACTERISTIC;
   }

   public record Source(CharacteristicTracker.Kind kind, String pathway, int sequence) {
   }

   public static enum State {
      PLAYER,
      CONTAINER,
      ENTITY,
      NPC;
   }
}
