package de.jakob.lotm.faction;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

public enum FactionRank implements StringRepresentable {
   INFORMANT("informant", 9, 0, 0, false),
   MEMBER("member", 8, 3, 50, false),
   OFFICER("officer", 7, 5, 150, true),
   SENIOR("senior", 5, 8, 300, true),
   SAINT("saint", 4, 10, 500, true),
   HEAD("head", 2, 15, 1000, true),
   GOD("god", 0, -1, -1, false);

   public static final Codec<FactionRank> CODEC = StringRepresentable.fromEnum(FactionRank::values);
   private final String name;
   private final int maxSequence;
   private final int missions;
   private final int points;
   private final boolean promotionMission;

   private FactionRank(String name, int maxSequence, int missions, int points, boolean promotionMission) {
      this.name = name;
      this.maxSequence = maxSequence;
      this.missions = missions;
      this.points = points;
      this.promotionMission = promotionMission;
   }

   public String getSerializedName() {
      return this.name;
   }

   public int maxSequence() {
      return this.maxSequence;
   }

   public int requiredMissions() {
      return this.missions;
   }

   public int requiredPoints() {
      return this.points;
   }

   public boolean needsPromotionMission() {
      return this.promotionMission;
   }

   public boolean promotable() {
      return this != GOD;
   }

   @Nullable
   public FactionRank next() {
      FactionRank next = this.ordinal() + 1 < values().length ? values()[this.ordinal() + 1] : null;
      return next != null && next.promotable() ? next : null;
   }

   public boolean atLeast(FactionRank other) {
      return this.ordinal() >= other.ordinal();
   }

   public Component genericTitle() {
      return Component.translatable("faction.lotmcraft.rank." + this.name);
   }
}
