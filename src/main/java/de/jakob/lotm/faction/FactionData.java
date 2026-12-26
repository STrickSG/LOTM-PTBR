package de.jakob.lotm.faction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.jakob.lotm.faction.mission.FactionMission;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public class FactionData {
   private String faction = "";
   private FactionRank rank = FactionRank.INFORMANT;
   private long joinedAt = 0L;
   private int missionsCompleted = 0;
   private int points = 0;
   private int totalPointsEarned = 0;
   private boolean promotionMissionDone = false;
   private final Map<String, Integer> reputation = new HashMap<>();
   private final List<FactionMission> activeMissions = new ArrayList<>();
   private final List<FactionMission> board = new ArrayList<>();
   private long boardDay = -1L;
   private long helpReadyAt = 0L;
   private final List<FactionLoan> loans = new ArrayList<>();
   public static final Codec<FactionData> CODEC = RecordCodecBuilder.create(
      i -> i.group(
            Codec.STRING.optionalFieldOf("faction", "").forGetter(d -> d.faction),
            FactionRank.CODEC.optionalFieldOf("rank", FactionRank.INFORMANT).forGetter(d -> d.rank),
            Codec.LONG.optionalFieldOf("joined_at", 0L).forGetter(d -> d.joinedAt),
            Codec.INT.optionalFieldOf("missions", 0).forGetter(d -> d.missionsCompleted),
            Codec.INT.optionalFieldOf("points", 0).forGetter(d -> d.points),
            Codec.INT.optionalFieldOf("total_points", 0).forGetter(d -> d.totalPointsEarned),
            Codec.BOOL.optionalFieldOf("promotion_mission_done", false).forGetter(d -> d.promotionMissionDone),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("reputation", Map.of()).forGetter(d -> d.reputation),
            FactionMission.CODEC.listOf().optionalFieldOf("active_missions", List.of()).forGetter(d -> d.activeMissions),
            FactionMission.CODEC.listOf().optionalFieldOf("board", List.of()).forGetter(d -> d.board),
            Codec.LONG.optionalFieldOf("board_day", -1L).forGetter(d -> d.boardDay),
            Codec.LONG.optionalFieldOf("help_ready_at", 0L).forGetter(d -> d.helpReadyAt),
            FactionLoan.CODEC.listOf().optionalFieldOf("loans", List.of()).forGetter(d -> d.loans)
         )
         .apply(i, (faction, rank, joinedAt, missions, points, total, promo, rep, active, board, boardDay, help, loans) -> {
            FactionData d = new FactionData();
            d.faction = faction;
            d.rank = rank;
            d.joinedAt = joinedAt;
            d.missionsCompleted = missions;
            d.points = points;
            d.totalPointsEarned = total;
            d.promotionMissionDone = promo;
            d.reputation.putAll(rep);
            d.activeMissions.addAll(active);
            d.board.addAll(board);
            d.boardDay = boardDay;
            d.helpReadyAt = help;
            d.loans.addAll(loans);
            return d;
         })
   );
   public static final StreamCodec<ByteBuf, FactionData> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

   public boolean isMember() {
      return !this.faction.isEmpty();
   }

   public boolean isMemberOf(String factionId) {
      return this.faction.equals(factionId);
   }

   public String getFaction() {
      return this.faction;
   }

   public FactionRank getRank() {
      return this.rank;
   }

   public long getJoinedAt() {
      return this.joinedAt;
   }

   public int getMissionsCompleted() {
      return this.missionsCompleted;
   }

   public int getPoints() {
      return this.points;
   }

   public int getTotalPointsEarned() {
      return this.totalPointsEarned;
   }

   public boolean isPromotionMissionDone() {
      return this.promotionMissionDone;
   }

   void setMembership(String factionId, long now) {
      this.faction = factionId;
      this.rank = FactionRank.INFORMANT;
      this.joinedAt = now;
      this.missionsCompleted = 0;
      this.points = 0;
      this.totalPointsEarned = 0;
      this.promotionMissionDone = false;
      this.activeMissions.clear();
      this.board.clear();
      this.boardDay = -1L;
   }

   void clearMembership() {
      this.setMembership("", 0L);
   }

   void setRank(FactionRank rank) {
      this.rank = rank;
      this.promotionMissionDone = false;
      this.board.clear();
      this.boardDay = -1L;
   }

   void addMission() {
      this.missionsCompleted++;
   }

   void setMissionsCompleted(int missions) {
      this.missionsCompleted = Math.max(0, missions);
   }

   void addPoints(int amount) {
      this.points = Math.max(0, this.points + amount);
      if (amount > 0) {
         this.totalPointsEarned += amount;
      }
   }

   void setPromotionMissionDone(boolean done) {
      this.promotionMissionDone = done;
   }

   public List<FactionMission> getActiveMissions() {
      return List.copyOf(this.activeMissions);
   }

   public List<FactionMission> getBoard() {
      return List.copyOf(this.board);
   }

   public long getBoardDay() {
      return this.boardDay;
   }

   void setBoard(List<FactionMission> offers, long day) {
      this.board.clear();
      this.board.addAll(offers);
      this.boardDay = day;
   }

   void removeFromBoard(String missionId) {
      this.board.removeIf(m -> m.id().equals(missionId));
   }

   void addActive(FactionMission mission) {
      this.activeMissions.add(mission);
   }

   void removeActive(String missionId) {
      this.activeMissions.removeIf(m -> m.id().equals(missionId));
   }

   void replaceActive(FactionMission mission) {
      this.activeMissions.replaceAll(m -> m.id().equals(mission.id()) ? mission : m);
   }

   public long getHelpReadyAt() {
      return this.helpReadyAt;
   }

   void setHelpReadyAt(long time) {
      this.helpReadyAt = time;
   }

   public List<FactionLoan> getLoans() {
      return List.copyOf(this.loans);
   }

   void addLoan(FactionLoan loan) {
      this.loans.add(loan);
   }

   void removeLoan(String id) {
      this.loans.removeIf(l -> l.id().equals(id));
   }

   public int getReputation(String factionId) {
      return this.reputation.getOrDefault(factionId, 0);
   }

   public Standing getStanding(String factionId) {
      return Standing.of(this.getReputation(factionId));
   }

   public Map<String, Integer> getAllReputation() {
      return Map.copyOf(this.reputation);
   }

   void setReputation(String factionId, int value) {
      if (value == 0) {
         this.reputation.remove(factionId);
      } else {
         this.reputation.put(factionId, value);
      }
   }
}
