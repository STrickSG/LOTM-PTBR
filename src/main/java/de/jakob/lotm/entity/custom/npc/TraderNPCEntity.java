package de.jakob.lotm.entity.custom.npc;

import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.faction.Faction;
import de.jakob.lotm.faction.shop.FactionShopCatalog;
import de.jakob.lotm.faction.shop.ShopKeeper;
import de.jakob.lotm.faction.shop.ShopListing;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class TraderNPCEntity extends BeyonderNPCEntity implements ShopKeeper {
   private final List<ShopListing> stock = new ArrayList<>();
   private boolean stockRolled = false;
   private int lifetime = 48000;

   public TraderNPCEntity(EntityType<? extends PathfinderMob> type, Level level) {
      super(type, level);
      this.setFactionId("rogue");
   }

   @Override
   protected float questChance() {
      return 0.0F;
   }

   @Override
   protected float tradeChance() {
      return 0.0F;
   }

   @Override
   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         if (!this.stockRolled) {
            this.stock.addAll(FactionShopCatalog.rollTraderStock(this.getRandom()));
            this.stockRolled = true;
         }

         if (--this.lifetime <= 0 && this.level().getNearestPlayer(this, 6.0) == null && this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 1.0, this.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
            this.discard();
         }
      }
   }

   @Override
   public List<ShopListing> shopListings() {
      return List.copyOf(this.stock);
   }

   @Nullable
   @Override
   public Faction shopFaction() {
      return null;
   }

   @Override
   public void onSold(String key) {
      for (int i = 0; i < this.stock.size(); i++) {
         ShopListing listing = this.stock.get(i);
         if (listing.key().equals(key) && listing.stock() > 0) {
            this.stock.set(i, listing.withStock(listing.stock() - 1));
         }
      }
   }

   @Override
   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putBoolean("StockRolled", this.stockRolled);
      tag.putInt("Lifetime", this.lifetime);
      ListTag list = new ListTag();

      for (ShopListing listing : this.stock) {
         list.add(listing.save(this.registryAccess()));
      }

      tag.put("Stock", list);
   }

   @Override
   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.stockRolled = tag.getBoolean("StockRolled");
      if (tag.contains("Lifetime")) {
         this.lifetime = tag.getInt("Lifetime");
      }

      this.stock.clear();

      for (Tag t : tag.getList("Stock", 10)) {
         ShopListing listing = ShopListing.load((CompoundTag)t, this.registryAccess());
         if (listing != null) {
            this.stock.add(listing);
         }
      }

      this.setFactionId("rogue");
   }
}
