package de.jakob.lotm.beyonders.abilities.white_tower.arts;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

public class MysticArt {
   public static final int DEFAULT_COLOR = 9219583;
   public static final int MAX_NAME = 64;
   public static final List<String> MATERIALS = List.of("mirror", "gold", "silver");
   private String name = "";
   private int color = 9219583;
   private ArtShape shape = ArtShape.PROJECTILE;
   private ArtComponent component = ArtComponent.ARCANE_DAMAGE;
   private final List<ArtModifier> modifiers = new ArrayList<>();
   private final Map<String, Float> values = new LinkedHashMap<>();
   private final Map<String, Float> inscribed = new LinkedHashMap<>();
   private String imitate = "";
   private String material = MATERIALS.get(0);
   private boolean equipped;

   public MysticArt() {
      this.normalize();
   }

   public MysticArt(String name, ArtShape shape, ArtComponent component, ArtModifier... modifiers) {
      this.name = name;
      this.shape = shape;
      this.component = component;
      this.modifiers.addAll(List.of(modifiers));
      this.normalize();
   }

   public static int complexityCap(int sequence) {
      return switch (sequence) {
         case 0 -> 400;
         case 1 -> 250;
         case 2 -> 180;
         case 3 -> 130;
         case 4 -> 90;
         case 5 -> 60;
         default -> 0;
      };
   }

   public static int modifierSlots(int sequence) {
      return switch (sequence) {
         case 0 -> 5;
         case 1 -> 4;
         case 2, 3 -> 3;
         case 4, 5 -> 2;
         default -> 0;
      };
   }

   public static int equipLimit(int sequence) {
      return switch (sequence) {
         case 0 -> Integer.MAX_VALUE;
         case 1 -> 20;
         case 2, 3 -> 16;
         case 4, 5 -> 12;
         default -> 0;
      };
   }

   public static float cost(float complexity) {
      return complexity * 1.5F;
   }

   public static int cooldown(float complexity) {
      return 10 + Math.round(complexity);
   }

   public MysticArt with(String part, String attribute, float value) {
      for (MysticArt.Slot slot : this.slots()) {
         if (slot.part().equals(part) && slot.attribute().id().equals(attribute)) {
            this.values.put(slot.key(), slot.attribute().clamp(value));
            this.inscribed.put(slot.key(), slot.attribute().clamp(value));
         }
      }

      return this;
   }

   public List<MysticArt.Slot> slots() {
      List<MysticArt.Slot> slots = new ArrayList<>();

      for (ArtAttribute attribute : this.shape.attributes) {
         slots.add(new MysticArt.Slot("shape", this.raise(attribute), attribute));
      }

      for (ArtAttribute attribute : this.component.attributes) {
         slots.add(new MysticArt.Slot("component", this.raise(attribute), attribute));
      }

      for (ArtModifier modifier : this.modifiers) {
         for (ArtAttribute attribute : modifier.attributes) {
            slots.add(new MysticArt.Slot(modifier.id(), this.raise(attribute), attribute));
         }
      }

      return slots;
   }

   private ArtAttribute raise(ArtAttribute attribute) {
      float max = attribute.max();

      for (ArtModifier modifier : ArtModifier.values()) {
         if (this.modifiers.contains(modifier)) {
            max = modifier.raise(attribute, max);
         }
      }

      return max > attribute.max() ? attribute.raise(max) : attribute;
   }

   public boolean fits(ArtModifier modifier) {
      return modifier.fits(this.shape, this.component, this.modifiers);
   }

   public void normalize() {
      List<ArtModifier> unique = this.modifiers.stream().distinct().toList();
      this.modifiers.clear();
      this.modifiers.addAll(unique);
      boolean pruned = true;

      while (pruned) {
         List<ArtModifier> current = List.copyOf(this.modifiers);
         pruned = this.modifiers.removeIf(modifier -> !modifier.fits(this.shape, this.component, current));
      }

      Map<String, Float> nextValues = new LinkedHashMap<>();
      Map<String, Float> nextInscribed = new LinkedHashMap<>();

      for (MysticArt.Slot slot : this.slots()) {
         float value = slot.attribute().clamp(this.values.getOrDefault(slot.key(), slot.attribute().def()));
         nextValues.put(slot.key(), value);
         nextInscribed.put(slot.key(), slot.attribute().clamp(this.inscribed.getOrDefault(slot.key(), value)));
      }

      this.values.clear();
      this.values.putAll(nextValues);
      this.inscribed.clear();
      this.inscribed.putAll(nextInscribed);
      if (this.name.length() > 64) {
         this.name = this.name.substring(0, 64);
      }

      if (!MATERIALS.contains(this.material)) {
         this.material = MATERIALS.get(0);
      }

      if (this.component != ArtComponent.IMITATE) {
         this.imitate = "";
      }
   }

   public float value(MysticArt.Slot slot) {
      return this.values.getOrDefault(slot.key(), slot.attribute().def());
   }

   public float value(String part, String attribute) {
      for (MysticArt.Slot slot : this.slots()) {
         if (slot.part().equals(part) && slot.attribute().id().equals(attribute)) {
            return this.value(slot);
         }
      }

      return 0.0F;
   }

   public float inscribed(MysticArt.Slot slot) {
      return this.inscribed.getOrDefault(slot.key(), this.value(slot));
   }

   public void setValue(MysticArt.Slot slot, float value) {
      this.values.put(slot.key(), slot.attribute().clamp(value));
   }

   public void inscribe() {
      this.inscribed.clear();
      this.inscribed.putAll(this.values);
   }

   public void keepInscription(MysticArt previous) {
      this.inscribed.clear();

      for (MysticArt.Slot slot : this.slots()) {
         this.inscribed.put(slot.key(), previous.inscribed(slot));
      }
   }

   public boolean sameStructure(MysticArt other) {
      return other != null
         && this.shape == other.shape
         && this.component == other.component
         && new HashSet<>(this.modifiers).equals(new HashSet<>(other.modifiers))
         && this.imitate.equals(other.imitate)
         && (!this.has(ArtModifier.INCANTATION) || this.material.equals(other.material));
   }

   public boolean withinInscription(MysticArt previous) {
      for (MysticArt.Slot slot : this.slots()) {
         if (!slot.attribute().within(this.value(slot), previous.inscribed(slot))) {
            return false;
         }
      }

      return true;
   }

   public float complexity(float depth) {
      float total = this.shape.base;
      float componentTotal = this.component == ArtComponent.IMITATE ? this.imitateCost() : this.component.base;

      for (ArtModifier modifier : this.modifiers) {
         total += modifier.base;
      }

      for (MysticArt.Slot slot : this.slots()) {
         float complexity = slot.attribute().complexity(this.value(slot));
         if (slot.part().equals("component")) {
            componentTotal += complexity;
         } else {
            total += complexity;
         }
      }

      return total + componentTotal * (1.0F - 0.25F * Math.max(0.0F, Math.min(1.0F, depth)));
   }

   public float imitateCost() {
      Ability ability = this.imitate.isEmpty() ? null : LOTMCraft.abilityHandler.getById(this.imitate);
      return ability == null ? 0.0F : ability.spiritualityCost(Math.max(0, ability.lowestSequenceUsable()));
   }

   public boolean has(ArtModifier modifier) {
      return this.modifiers.contains(modifier);
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name == null ? "" : (name.length() > 64 ? name.substring(0, 64) : name);
   }

   public int getColor() {
      return this.color;
   }

   public void setColor(int color) {
      this.color = color & 16777215;
   }

   public ArtShape getShape() {
      return this.shape;
   }

   public void setShape(ArtShape shape) {
      this.shape = shape;
      this.normalize();
   }

   public ArtComponent getComponent() {
      return this.component;
   }

   public void setComponent(ArtComponent component) {
      this.component = component;
      this.normalize();
   }

   public List<ArtModifier> getModifiers() {
      return List.copyOf(this.modifiers);
   }

   public void toggle(ArtModifier modifier) {
      if (!this.modifiers.remove(modifier)) {
         this.modifiers.add(modifier);
      }

      this.normalize();
   }

   public String getImitate() {
      return this.imitate;
   }

   public void setImitate(String imitate) {
      this.imitate = imitate == null ? "" : imitate;
   }

   public String getMaterial() {
      return this.material;
   }

   public void setMaterial(String material) {
      this.material = MATERIALS.contains(material) ? material : MATERIALS.get(0);
   }

   public boolean isEquipped() {
      return this.equipped;
   }

   public void setEquipped(boolean equipped) {
      this.equipped = equipped;
   }

   public CompoundTag save() {
      CompoundTag tag = new CompoundTag();
      tag.putString("name", this.name);
      tag.putInt("color", this.color);
      tag.putString("shape", this.shape.id());
      tag.putString("component", this.component.id());
      ListTag modifierList = new ListTag();
      this.modifiers.forEach(modifier -> modifierList.add(StringTag.valueOf(modifier.id())));
      tag.put("modifiers", modifierList);
      CompoundTag valueTag = new CompoundTag();
      this.values.forEach(valueTag::putFloat);
      tag.put("values", valueTag);
      CompoundTag inscribedTag = new CompoundTag();
      this.inscribed.forEach(inscribedTag::putFloat);
      tag.put("inscribed", inscribedTag);
      tag.putString("imitate", this.imitate);
      tag.putString("material", this.material);
      tag.putBoolean("equipped", this.equipped);
      return tag;
   }

   public static MysticArt load(CompoundTag tag) {
      MysticArt art = new MysticArt();
      art.name = tag.getString("name");
      art.color = tag.contains("color") ? tag.getInt("color") & 16777215 : 9219583;
      ArtShape shape = ArtShape.byId(tag.getString("shape"));
      if (shape != null) {
         art.shape = shape;
      }

      ArtComponent component = ArtComponent.byId(tag.getString("component"));
      if (component != null) {
         art.component = component;
      }

      art.modifiers.clear();
      ListTag modifierList = tag.getList("modifiers", 8);

      for (int i = 0; i < modifierList.size(); i++) {
         ArtModifier modifier = ArtModifier.byId(modifierList.getString(i));
         if (modifier != null) {
            art.modifiers.add(modifier);
         }
      }

      art.values.clear();
      CompoundTag valueTag = tag.getCompound("values");

      for (String key : valueTag.getAllKeys()) {
         art.values.put(key, valueTag.getFloat(key));
      }

      art.inscribed.clear();
      CompoundTag inscribedTag = tag.getCompound("inscribed");

      for (String key : inscribedTag.getAllKeys()) {
         art.inscribed.put(key, inscribedTag.getFloat(key));
      }

      art.imitate = tag.getString("imitate");
      art.material = tag.getString("material");
      art.equipped = tag.getBoolean("equipped");
      art.normalize();
      return art;
   }

   public MysticArt copy() {
      return load(this.save());
   }

   public record Slot(String part, ArtAttribute attribute, ArtAttribute base) {
      public String key() {
         return this.part + "." + this.attribute.id();
      }
   }
}
