package de.jakob.lotm.entity.custom.npc;

import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.faction.Faction;
import de.jakob.lotm.faction.FactionManager;
import de.jakob.lotm.faction.FactionRank;
import de.jakob.lotm.faction.NpcFactionRules;
import de.jakob.lotm.faction.shop.FactionShopCatalog;
import de.jakob.lotm.faction.shop.ShopKeeper;
import de.jakob.lotm.faction.shop.ShopListing;
import de.jakob.lotm.faction.shop.ShopService;
import de.jakob.lotm.item.PotionIngredient;
import de.jakob.lotm.rewards.ContestRewards;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class FactionNPCEntity extends BeyonderNPCEntity implements ShopKeeper {
   private static final EntityDataAccessor<String> LEADER_RANK = SynchedEntityData.defineId(FactionNPCEntity.class, EntityDataSerializers.STRING);
   private static final int LEADER_WINDOW = 5;
   private static final int MEMBER_STOCK_PERCENT = 50;
   private static final int MEMBER_MIN_STOCK = 3;
   @Nullable
   private BlockPos home;
   private String garrison = "";
   private final List<ShopListing> vault = new ArrayList<>();
   private boolean vaultRolled = false;
   private long vaultRestockAt = -1L;

   public FactionNPCEntity(EntityType<? extends PathfinderMob> type, Level level) {
      super(type, level);
      this.setPersistenceRequired();
   }

   @Nullable
   public static FactionNPCEntity create(ServerLevel level, Faction faction, BlockPos pos, String garrison) {
      return create(level, faction, pos, garrison, false, -1);
   }

   @Nullable
   public static FactionNPCEntity create(ServerLevel level, Faction faction, BlockPos pos, String garrison, boolean leader, int scaleTo) {
      String pathway = pickPathway(faction, level.random);
      if (pathway == null) {
         return null;
      } else {
         FactionNPCEntity npc = new FactionNPCEntity((EntityType<? extends PathfinderMob>)ModEntities.FACTION_NPC.get(), level);
         npc.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
         npc.setup(faction, pathway, pos, garrison, leader, scaleTo);
         return npc;
      }
   }

   private void setup(Faction faction, String pathway, BlockPos home, String garrison) {
      this.setup(faction, pathway, home, garrison, false, -1);
   }

   private void setup(Faction faction, String pathway, BlockPos home, String garrison, boolean leader, int scaleTo) {
      this.setFactionId(faction.id());
      int sequence = leader ? rollLeaderSequence(pathway, this.getRandom()) : rollSequence(pathway, this.getRandom());
      sequence = Math.max(scaled(sequence, scaleTo, leader, this.getRandom()), BeyonderData.getHighestImplementedSequence(pathway));
      this.setPathwayAndSequence(pathway, sequence);
      if (leader) {
         this.entityData.set(LEADER_RANK, leaderRankFor(sequence).getSerializedName());
      }

      String skin = ContestRewards.rollNpcSkin(this.getRandom(), pathway);
      this.setSkinName(skin != null ? skin : getRandomBeyonderSkin());
      this.setHome(home);
      this.garrison = garrison;
   }

   @Nullable
   private static String pickPathway(Faction faction, RandomSource random) {
      List<String> options = faction.pathways().stream().filter(BeyonderData.implementedPathways::contains).toList();
      return options.isEmpty() ? null : options.get(random.nextInt(options.size()));
   }

   private static int rollSequence(String pathway, RandomSource random) {
      float roll = random.nextFloat();
      int sequence = roll < 0.45F ? 9 : (roll < 0.75F ? 8 : (roll < 0.9F ? 7 : (roll < 0.97F ? 6 : 5)));
      return Math.max(sequence, BeyonderData.getHighestImplementedSequence(pathway));
   }

   private static int rollLeaderSequence(String pathway, RandomSource random) {
      float roll = random.nextFloat();
      int sequence = roll < 0.45F ? 7 : (roll < 0.75F ? 6 : (roll < 0.93F ? 5 : 4));
      return Math.max(sequence, BeyonderData.getHighestImplementedSequence(pathway));
   }

   private static int scaled(int rolled, int scaleTo, boolean leader, RandomSource random) {
      if (scaleTo < 0) {
         return rolled;
      } else {
         int target = scaleTo + (leader ? 0 : 2) + random.nextInt(4);
         return Math.min(rolled, Math.max(2, target));
      }
   }

   public static int weakestFor(boolean leader, int scaleTo) {
      return Math.max(2, scaleTo + (leader ? 3 : 5));
   }

   private static FactionRank leaderRankFor(int sequence) {
      FactionRank rank = NpcFactionRules.rankFor(sequence);
      if (!rank.atLeast(FactionRank.OFFICER)) {
         return FactionRank.OFFICER;
      } else {
         return rank.atLeast(FactionRank.SAINT) ? FactionRank.SAINT : rank;
      }
   }

   @Override
   protected void defineSynchedData(Builder builder) {
      super.defineSynchedData(builder);
      builder.define(LEADER_RANK, "");
   }

   public boolean isLeader() {
      return !((String)this.entityData.get(LEADER_RANK)).isEmpty();
   }

   @Nullable
   public FactionRank leaderRank() {
      String name = (String)this.entityData.get(LEADER_RANK);

      for (FactionRank rank : FactionRank.values()) {
         if (rank.getSerializedName().equals(name)) {
            return rank;
         }
      }

      return null;
   }

   public boolean handlesFactionBusiness() {
      return this.isLeader() && !this.garrison.isEmpty();
   }

   public void setHome(BlockPos pos) {
      this.home = pos.immutable();
      this.restrictTo(this.home, this.isLeader() ? 4 : 10);
   }

   @Nullable
   public BlockPos getHome() {
      return this.home;
   }

   public String getGarrison() {
      return this.garrison;
   }

   @Override
   protected float questChance() {
      return 0.25F;
   }

   @Override
   protected float tradeChance() {
      return 0.0F;
   }

   @Override
   public boolean requiresCustomPersistence() {
      return true;
   }

   @Override
   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   @Override
   public void checkDespawn() {
   }

   @Override
   public void tick() {
      super.tick();
      if (!this.level().isClientSide
         && this.home != null
         && this.tickCount % 40 == 0
         && this.getTarget() == null
         && this.home.distSqr(this.blockPosition()) > 400.0) {
         this.getNavigation().moveTo(this.home.getX() + 0.5, this.home.getY(), this.home.getZ() + 0.5, 1.0);
      }
   }

   @Override
   public List<ShopListing> shopListings() {
      Faction faction = this.shopFaction();
      if (faction == null) {
         return List.of();
      } else {
         List<ShopListing> all = new ArrayList<>(FactionShopCatalog.of(faction));
         if (this.isLeader()) {
            this.restockVault(faction);
            all.addAll(this.vault);
         }

         return all;
      }
   }

   @Override
   public List<ShopListing> shopListings(ServerPlayer player) {
      Faction faction = this.shopFaction();
      if (faction == null) {
         return List.of();
      } else {
         int own = BeyonderData.isBeyonder(player) ? BeyonderData.getSequence(player) : 10;
         List<ShopListing> out = new ArrayList<>();
         if (this.isLeader()) {
            int strongest = Mth.clamp(own - 2, 1, 5);
            int weakest = strongest + 5 - 1;

            for (ShopListing listing : FactionShopCatalog.of(faction)) {
               if (listing.sequence() >= strongest && listing.sequence() <= weakest) {
                  out.add(listing);
               }
            }

            this.restockVault(faction);
            out.addAll(this.vault);
            return out;
         } else {
            int floor = Mth.clamp(own - 1, 1, 9);
            List<ShopListing> candidates = FactionShopCatalog.of(faction)
               .stream()
               .filter(l -> l.item().getItem() instanceof PotionIngredient)
               .filter(l -> l.sequence() >= floor && !ShopService.hiddenFrom(player, faction, l))
               .sorted(Comparator.comparingInt(ShopListing::sequence))
               .toList();

            for (ShopListing listingx : candidates) {
               if (listingx.sequence() <= floor + 1 && this.carries(listingx)) {
                  out.add(listingx);
               }
            }

            for (boolean pass : new boolean[]{true, false}) {
               for (ShopListing listingxx : candidates) {
                  if (out.size() >= 3) {
                     return out;
                  }

                  if (this.carries(listingxx) == pass && !out.contains(listingxx)) {
                     out.add(listingxx);
                  }
               }
            }

            return out;
         }
      }
   }

   private boolean carries(ShopListing listing) {
      return Math.floorMod(this.getUUID().hashCode() * 31 + listing.key().hashCode(), 100) < 50;
   }

   @Override
   public boolean showsLockedGoods() {
      return this.isLeader();
   }

   private void restockVault(Faction faction) {
      long now = this.level().getGameTime();
      if (!this.vaultRolled || this.vaultRestockAt >= 0L && now >= this.vaultRestockAt) {
         this.vault.clear();
         this.vault.addAll(FactionShopCatalog.rollVault(faction, this.getRandom()));
         this.vaultRolled = true;
         this.vaultRestockAt = -1L;
      }
   }

   @Nullable
   @Override
   public Faction shopFaction() {
      return FactionManager.get(this.getFactionId());
   }

   @Override
   public void onSold(String key) {
      for (int i = 0; i < this.vault.size(); i++) {
         ShopListing listing = this.vault.get(i);
         if (listing.key().equals(key) && listing.stock() > 0) {
            this.vault.set(i, listing.withStock(listing.stock() - 1));
            if (this.vaultRestockAt < 0L) {
               this.vaultRestockAt = this.level().getGameTime() + 72000L;
            }
         }
      }
   }

   @Override
   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      if (this.home != null) {
         tag.putLong("FactionHome", this.home.asLong());
      }

      tag.putString("Garrison", this.garrison);
      tag.putString("LeaderRank", (String)this.entityData.get(LEADER_RANK));
      tag.putBoolean("VaultRolled", this.vaultRolled);
      tag.putLong("VaultRestockAt", this.vaultRestockAt);
      ListTag list = new ListTag();

      for (ShopListing listing : this.vault) {
         list.add(listing.save(this.registryAccess()));
      }

      tag.put("Vault", list);
   }

   @Override
   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.entityData.set(LEADER_RANK, tag.getString("LeaderRank"));
      if (tag.contains("FactionHome")) {
         this.setHome(BlockPos.of(tag.getLong("FactionHome")));
      }

      this.garrison = tag.getString("Garrison");
      this.vaultRolled = tag.getBoolean("VaultRolled");
      this.vaultRestockAt = tag.contains("VaultRestockAt") ? tag.getLong("VaultRestockAt") : -1L;
      this.vault.clear();

      for (Tag t : tag.getList("Vault", 10)) {
         ShopListing listing = ShopListing.load((CompoundTag)t, this.registryAccess());
         if (listing != null) {
            this.vault.add(listing);
         }
      }
   }

   @Override
   public void onAddedToLevel() {
      if (!this.level().isClientSide && this.getFactionId().isEmpty()) {
         Faction faction = FactionManager.forPathway(this.getPathway());
         if (faction == null) {
            faction = FactionManager.get("evernight_church");
         }

         if (faction != null && this.level() instanceof ServerLevel server) {
            String pathway = pickPathway(faction, server.random);
            if (pathway != null) {
               this.setup(faction, pathway, this.blockPosition(), "");
            }
         }
      }

      super.onAddedToLevel();
   }
}
