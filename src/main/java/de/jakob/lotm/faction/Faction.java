package de.jakob.lotm.faction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public record Faction(
   String id, FactionType type, List<String> pathways, List<ResourceLocation> structures, List<String> enemies, List<String> allies, HeadTrial headTrial
) {
   public static final String ROGUE = "rogue";
   public static final Codec<Faction> CODEC = RecordCodecBuilder.create(
      i -> i.group(
            FactionType.CODEC.fieldOf("type").forGetter(Faction::type),
            Codec.STRING.listOf().optionalFieldOf("pathways", List.of()).forGetter(Faction::pathways),
            ResourceLocation.CODEC.listOf().optionalFieldOf("structures", List.of()).forGetter(Faction::structures),
            Codec.STRING.listOf().optionalFieldOf("enemies", List.of()).forGetter(Faction::enemies),
            Codec.STRING.listOf().optionalFieldOf("allies", List.of()).forGetter(Faction::allies),
            HeadTrial.CODEC.optionalFieldOf("head_trial", HeadTrial.DEFAULT).forGetter(Faction::headTrial)
         )
         .apply(i, (type, pathways, structures, enemies, allies, trial) -> new Faction("", type, pathways, structures, enemies, allies, trial))
   );

   Faction withId(String id) {
      return new Faction(id, this.type, this.pathways, this.structures, this.enemies, this.allies, this.headTrial);
   }

   public Component displayName() {
      return Component.translatable("faction.lotmcraft." + this.id);
   }

   public Component rankTitle(FactionRank rank) {
      return Component.translatableWithFallback("faction.lotmcraft." + this.id + ".rank." + rank.getSerializedName(), rank.genericTitle().getString());
   }
}
