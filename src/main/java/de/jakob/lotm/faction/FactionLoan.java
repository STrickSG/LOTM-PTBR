package de.jakob.lotm.faction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record FactionLoan(String id, String faction, long due) {
   public static final Codec<FactionLoan> CODEC = RecordCodecBuilder.create(
      i -> i.group(
            Codec.STRING.fieldOf("id").forGetter(FactionLoan::id),
            Codec.STRING.fieldOf("faction").forGetter(FactionLoan::faction),
            Codec.LONG.fieldOf("due").forGetter(FactionLoan::due)
         )
         .apply(i, FactionLoan::new)
   );
}
