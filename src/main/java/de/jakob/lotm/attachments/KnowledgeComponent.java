package de.jakob.lotm.attachments;

import de.jakob.lotm.beyonders.abilities.white_tower.arts.MysticArt;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.common.util.INBTSerializable;

public class KnowledgeComponent implements INBTSerializable<CompoundTag> {
   public static final StreamCodec<RegistryFriendlyByteBuf, KnowledgeComponent> STREAM_CODEC = StreamCodec.of((buf, c) -> {
      buf.writeVarInt(c.knowledge.size());
      c.knowledge.forEach((pathway, value) -> {
         buf.writeUtf(pathway);
         buf.writeFloat(value);
      });
      buf.writeVarInt(c.read.size());
      c.read.forEach(buf::writeInt);
      buf.writeVarInt(c.ingredients.size());
      c.ingredients.forEach(buf::writeUtf);
      buf.writeVarInt(c.slain.size());
      c.slain.forEach(buf::writeUtf);
      buf.writeLong(c.lastGain);
      buf.writeLong(c.eurekaUntil);
      buf.writeBoolean(c.restless);
      buf.writeVarInt(c.analysis.size());
      c.analysis.forEach((ability, value) -> {
         buf.writeUtf(ability);
         buf.writeFloat(value);
      });
      buf.writeVarInt(c.analysisSequence.size());
      c.analysisSequence.forEach((ability, sequence) -> {
         buf.writeUtf(ability);
         buf.writeVarInt(sequence);
      });
      buf.writeVarInt(c.studied.size());
      c.studied.forEach((pathway, sequence) -> {
         buf.writeUtf(pathway);
         buf.writeVarInt(sequence);
      });
      buf.writeVarInt(c.imitatedPassives.size());
      c.imitatedPassives.forEach(buf::writeUtf);
      buf.writeVarInt(c.arts.size());
      c.arts.forEach(art -> buf.writeNbt(art.save()));
      buf.writeVarInt(c.principles.size());
      c.principles.forEach(buf::writeUtf);
      buf.writeVarInt(c.depth.size());
      c.depth.forEach((principle, value) -> {
         buf.writeUtf(principle);
         buf.writeFloat(value);
      });
      buf.writeUtf(c.school);
      buf.writeUtf(c.specialty);
      buf.writeBoolean(c.presets);
   }, buf -> {
      KnowledgeComponent c = new KnowledgeComponent();
      int size = buf.readVarInt();

      for (int i = 0; i < size; i++) {
         c.knowledge.put(buf.readUtf(), buf.readFloat());
      }

      size = buf.readVarInt();

      for (int i = 0; i < size; i++) {
         c.read.add(buf.readInt());
      }

      size = buf.readVarInt();

      for (int i = 0; i < size; i++) {
         c.ingredients.add(buf.readUtf());
      }

      size = buf.readVarInt();

      for (int i = 0; i < size; i++) {
         c.slain.add(buf.readUtf());
      }

      c.lastGain = buf.readLong();
      c.eurekaUntil = buf.readLong();
      c.restless = buf.readBoolean();
      size = buf.readVarInt();

      for (int i = 0; i < size; i++) {
         c.analysis.put(buf.readUtf(), buf.readFloat());
      }

      size = buf.readVarInt();

      for (int i = 0; i < size; i++) {
         c.analysisSequence.put(buf.readUtf(), buf.readVarInt());
      }

      size = buf.readVarInt();

      for (int i = 0; i < size; i++) {
         c.studied.put(buf.readUtf(), buf.readVarInt());
      }

      size = buf.readVarInt();

      for (int i = 0; i < size; i++) {
         c.imitatedPassives.add(buf.readUtf());
      }

      size = buf.readVarInt();

      for (int i = 0; i < size; i++) {
         CompoundTag art = buf.readNbt();
         if (art != null) {
            c.arts.add(MysticArt.load(art));
         }
      }

      size = buf.readVarInt();

      for (int ix = 0; ix < size; ix++) {
         c.principles.add(buf.readUtf());
      }

      size = buf.readVarInt();

      for (int ix = 0; ix < size; ix++) {
         c.depth.put(buf.readUtf(), buf.readFloat());
      }

      c.school = buf.readUtf();
      c.specialty = buf.readUtf();
      c.presets = buf.readBoolean();
      return c;
   });
   private final Map<String, Float> knowledge = new LinkedHashMap<>();
   private final Set<Integer> read = new LinkedHashSet<>();
   private final Set<String> ingredients = new LinkedHashSet<>();
   private final Set<String> slain = new LinkedHashSet<>();
   private long lastGain = -1L;
   private long eurekaUntil;
   private boolean restless;
   private final Map<String, Float> analysis = new LinkedHashMap<>();
   private final Map<String, Integer> analysisSequence = new LinkedHashMap<>();
   private final Map<String, Integer> studied = new LinkedHashMap<>();
   private final Set<String> imitatedPassives = new LinkedHashSet<>();
   private final List<MysticArt> arts = new ArrayList<>();
   private final Set<String> principles = new LinkedHashSet<>();
   private final Map<String, Float> depth = new LinkedHashMap<>();
   private String school = "";
   private String specialty = "";
   private boolean presets;
   private boolean prophetPresets;

   public List<MysticArt> getArts() {
      return this.arts;
   }

   public boolean hasPrinciple(String principle) {
      return this.principles.contains(principle);
   }

   public boolean inscribePrinciple(String principle) {
      return this.principles.add(principle);
   }

   public Set<String> getPrinciples() {
      return Collections.unmodifiableSet(this.principles);
   }

   public float getDepth(String principle) {
      return this.depth.getOrDefault(principle, 0.0F);
   }

   public void setDepth(String principle, float value) {
      this.depth.put(principle, value);
   }

   public String getSchool() {
      return this.school;
   }

   public String getSpecialty() {
      return this.specialty;
   }

   public void setSchool(String school, String specialty) {
      this.school = school == null ? "" : school;
      this.specialty = specialty == null ? "" : specialty;
   }

   public boolean hasPresets() {
      return this.presets;
   }

   public void setPresets(boolean presets) {
      this.presets = presets;
   }

   public boolean hasProphetPresets() {
      return this.prophetPresets;
   }

   public void setProphetPresets(boolean prophetPresets) {
      this.prophetPresets = prophetPresets;
   }

   public boolean identified(String ingredient) {
      return this.ingredients.contains(ingredient);
   }

   public int getAnalysisSequence(String ability) {
      return this.analysisSequence.getOrDefault(ability, 9);
   }

   public void observeSequence(String ability, int sequence) {
      this.analysisSequence.merge(ability, sequence, Math::min);
   }

   public boolean hasStudied(String pathway) {
      return this.studied.containsKey(pathway);
   }

   public int getStudiedSequence(String pathway) {
      return this.studied.getOrDefault(pathway, 10);
   }

   public boolean study(String pathway, int sequence) {
      Integer before = this.studied.get(pathway);
      if (before != null && before <= sequence) {
         return false;
      } else {
         this.studied.put(pathway, sequence);
         return true;
      }
   }

   public Set<String> getImitatedPassives() {
      return Collections.unmodifiableSet(this.imitatedPassives);
   }

   public boolean isImitatingPassive(String passive) {
      return this.imitatedPassives.contains(passive);
   }

   public void setImitatingPassive(String passive, boolean active) {
      if (active) {
         this.imitatedPassives.add(passive);
      } else {
         this.imitatedPassives.remove(passive);
      }
   }

   public float getAnalysis(String ability) {
      return this.analysis.getOrDefault(ability, 0.0F);
   }

   public void setAnalysis(String ability, float value) {
      this.analysis.put(ability, value);
   }

   public Map<String, Float> getAnalysis() {
      return Collections.unmodifiableMap(this.analysis);
   }

   public float getKnowledge(String pathway) {
      return this.knowledge.getOrDefault(pathway, 0.0F);
   }

   public void setKnowledge(String pathway, float value) {
      this.knowledge.put(pathway, value);
   }

   public Map<String, Float> getKnowledge() {
      return Collections.unmodifiableMap(this.knowledge);
   }

   public boolean hasRead(int hash) {
      return this.read.contains(hash);
   }

   public void markRead(int hash) {
      this.read.add(hash);
   }

   public int readCount() {
      return this.read.size();
   }

   public boolean identify(String ingredient) {
      return this.ingredients.add(ingredient);
   }

   public int ingredientCount() {
      return this.ingredients.size();
   }

   public boolean slay(String pathway) {
      return this.slain.add(pathway);
   }

   public long getLastGain() {
      return this.lastGain;
   }

   public void setLastGain(long lastGain) {
      this.lastGain = lastGain;
   }

   public long getEurekaUntil() {
      return this.eurekaUntil;
   }

   public void setEurekaUntil(long eurekaUntil) {
      this.eurekaUntil = eurekaUntil;
   }

   public boolean isRestless() {
      return this.restless;
   }

   public void setRestless(boolean restless) {
      this.restless = restless;
   }

   public CompoundTag serializeNBT(Provider provider) {
      CompoundTag tag = new CompoundTag();
      CompoundTag values = new CompoundTag();
      this.knowledge.forEach(values::putFloat);
      tag.put("knowledge", values);
      tag.put("read", new IntArrayTag(this.read.stream().mapToInt(Integer::intValue).toArray()));
      ListTag ingredientList = new ListTag();
      this.ingredients.forEach(id -> ingredientList.add(StringTag.valueOf(id)));
      tag.put("ingredients", ingredientList);
      ListTag slainList = new ListTag();
      this.slain.forEach(id -> slainList.add(StringTag.valueOf(id)));
      tag.put("slain", slainList);
      tag.putLong("last_gain", this.lastGain);
      tag.putLong("eureka_until", this.eurekaUntil);
      tag.putBoolean("restless", this.restless);
      CompoundTag analyzed = new CompoundTag();
      this.analysis.forEach(analyzed::putFloat);
      tag.put("analysis", analyzed);
      CompoundTag sequences = new CompoundTag();
      this.analysisSequence.forEach(sequences::putInt);
      tag.put("analysis_sequence", sequences);
      CompoundTag studiedTag = new CompoundTag();
      this.studied.forEach(studiedTag::putInt);
      tag.put("studied", studiedTag);
      ListTag passiveList = new ListTag();
      this.imitatedPassives.forEach(id -> passiveList.add(StringTag.valueOf(id)));
      tag.put("imitated_passives", passiveList);
      ListTag artList = new ListTag();
      this.arts.forEach(art -> artList.add(art.save()));
      tag.put("arts", artList);
      ListTag principleList = new ListTag();
      this.principles.forEach(id -> principleList.add(StringTag.valueOf(id)));
      tag.put("principles", principleList);
      CompoundTag depthTag = new CompoundTag();
      this.depth.forEach(depthTag::putFloat);
      tag.put("depth", depthTag);
      tag.putString("school", this.school);
      tag.putString("specialty", this.specialty);
      tag.putBoolean("presets", this.presets);
      tag.putBoolean("prophet_presets", this.prophetPresets);
      return tag;
   }

   public void deserializeNBT(Provider provider, CompoundTag tag) {
      this.knowledge.clear();
      this.read.clear();
      this.ingredients.clear();
      this.slain.clear();
      CompoundTag values = tag.getCompound("knowledge");

      for (String pathway : values.getAllKeys()) {
         this.knowledge.put(pathway, values.getFloat(pathway));
      }

      for (int hash : tag.getIntArray("read")) {
         this.read.add(hash);
      }

      ListTag ingredientList = tag.getList("ingredients", 8);

      for (int i = 0; i < ingredientList.size(); i++) {
         this.ingredients.add(ingredientList.getString(i));
      }

      ListTag slainList = tag.getList("slain", 8);

      for (int i = 0; i < slainList.size(); i++) {
         this.slain.add(slainList.getString(i));
      }

      this.lastGain = tag.contains("last_gain") ? tag.getLong("last_gain") : -1L;
      this.eurekaUntil = tag.getLong("eureka_until");
      this.restless = tag.getBoolean("restless");
      this.analysis.clear();
      CompoundTag analyzed = tag.getCompound("analysis");

      for (String ability : analyzed.getAllKeys()) {
         this.analysis.put(ability, analyzed.getFloat(ability));
      }

      this.analysisSequence.clear();
      CompoundTag sequences = tag.getCompound("analysis_sequence");

      for (String ability : sequences.getAllKeys()) {
         this.analysisSequence.put(ability, sequences.getInt(ability));
      }

      this.studied.clear();
      CompoundTag studiedTag = tag.getCompound("studied");

      for (String pathway : studiedTag.getAllKeys()) {
         this.studied.put(pathway, studiedTag.getInt(pathway));
      }

      this.imitatedPassives.clear();
      ListTag passiveList = tag.getList("imitated_passives", 8);

      for (int i = 0; i < passiveList.size(); i++) {
         this.imitatedPassives.add(passiveList.getString(i));
      }

      this.arts.clear();
      ListTag artList = tag.getList("arts", 10);

      for (int i = 0; i < artList.size(); i++) {
         this.arts.add(MysticArt.load(artList.getCompound(i)));
      }

      this.principles.clear();
      ListTag principleList = tag.getList("principles", 8);

      for (int i = 0; i < principleList.size(); i++) {
         this.principles.add(principleList.getString(i));
      }

      this.depth.clear();
      CompoundTag depthTag = tag.getCompound("depth");

      for (String principle : depthTag.getAllKeys()) {
         this.depth.put(principle, depthTag.getFloat(principle));
      }

      this.school = tag.getString("school");
      this.specialty = tag.getString("specialty");
      this.presets = tag.getBoolean("presets");
      this.prophetPresets = tag.getBoolean("prophet_presets");
   }
}
