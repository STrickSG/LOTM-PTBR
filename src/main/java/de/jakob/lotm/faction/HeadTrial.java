package de.jakob.lotm.faction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record HeadTrial(String target, String pathway, int strongest, int weakest, int count) {
   public static final HeadTrial DEFAULT = new HeadTrial("", "", 3, 4, 2);
   public static final Codec<HeadTrial> CODEC = RecordCodecBuilder.create(
      i -> i.group(
            Codec.STRING.optionalFieldOf("target", "").forGetter(HeadTrial::target),
            Codec.STRING.optionalFieldOf("pathway", "").forGetter(HeadTrial::pathway),
            Codec.intRange(1, 9).optionalFieldOf("strongest", 3).forGetter(HeadTrial::strongest),
            Codec.intRange(1, 9).optionalFieldOf("weakest", 4).forGetter(HeadTrial::weakest),
            Codec.intRange(1, 10).optionalFieldOf("count", 2).forGetter(HeadTrial::count)
         )
         .apply(i, HeadTrial::new)
   );
}
