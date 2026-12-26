package de.jakob.lotm.faction.mission;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.jakob.lotm.beyonders.artifacts.ArtifactInfluenceHandler;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.faction.FactionManager;
import de.jakob.lotm.faction.shop.Money;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public record FactionMission(
   String id,
   MissionType type,
   String target,
   String pathway,
   int minSeq,
   int maxSeq,
   long pos,
   int required,
   int progress,
   int points,
   int money,
   boolean promotion
) {
   public static final String ANY_FOE = "";
   public static final String ENEMY_FACTION = "#enemy";
   public static final String ARTIFACT = "#artifact";
   public static final Codec<FactionMission> CODEC = RecordCodecBuilder.create(
      i -> i.group(
            Codec.STRING.fieldOf("id").forGetter(FactionMission::id),
            MissionType.CODEC.fieldOf("type").forGetter(FactionMission::type),
            Codec.STRING.optionalFieldOf("target", "").forGetter(FactionMission::target),
            Codec.STRING.optionalFieldOf("pathway", "").forGetter(FactionMission::pathway),
            Codec.INT.optionalFieldOf("min_seq", 9).forGetter(FactionMission::minSeq),
            Codec.INT.optionalFieldOf("max_seq", 9).forGetter(FactionMission::maxSeq),
            Codec.LONG.optionalFieldOf("pos", 0L).forGetter(FactionMission::pos),
            Codec.INT.optionalFieldOf("required", 1).forGetter(FactionMission::required),
            Codec.INT.optionalFieldOf("progress", 0).forGetter(FactionMission::progress),
            Codec.INT.optionalFieldOf("points", 0).forGetter(FactionMission::points),
            Codec.INT.optionalFieldOf("money", 0).forGetter(FactionMission::money),
            Codec.BOOL.optionalFieldOf("promotion", false).forGetter(FactionMission::promotion)
         )
         .apply(i, FactionMission::new)
   );

   private static String key(String suffix) {
      return "faction.lotmcraft.mission." + suffix;
   }

   public FactionMission withProgress(int progress) {
      return new FactionMission(
         this.id, this.type, this.target, this.pathway, this.minSeq, this.maxSeq, this.pos, this.required, progress, this.points, this.money, this.promotion
      );
   }

   public BlockPos blockPos() {
      return BlockPos.of(this.pos);
   }

   public boolean matchesKill(BeyonderNPCEntity npc, String playerFaction) {
      if (this.type == MissionType.HUNT && this.progress < this.required) {
         int sequence = npc.get_sequence();
         if (sequence >= this.minSeq && sequence <= this.maxSeq) {
            if (!this.pathway.isEmpty() && !this.pathway.equals(npc.getPathway())) {
               return false;
            } else {
               String faction = npc.getFactionId();
               boolean enemy = !npc.isRogue() && FactionManager.areEnemies(faction, playerFaction);
               String var6 = this.target;

               return switch (var6) {
                  case "" -> npc.isRogue() || enemy;
                  case "#enemy" -> enemy;
                  default -> faction.equals(this.target);
               };
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public Item item() {
      ResourceLocation id = ResourceLocation.tryParse(this.target);
      return id == null ? Items.AIR : (Item)BuiltInRegistries.ITEM.get(id);
   }

   public boolean counts(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else {
         return this.target.equals("#artifact") ? ArtifactInfluenceHandler.isArtifact(stack) : stack.is(this.item());
      }
   }

   public int carried(Player player) {
      Inventory inv = player.getInventory();
      int total = 0;

      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack stack = inv.getItem(i);
         if (this.counts(stack)) {
            total += stack.getCount();
         }
      }

      return total;
   }

   public boolean ready(Player player) {
      return this.type.handIn() ? this.carried(player) >= this.required : this.progress >= this.required;
   }

   public Component title() {
      MutableComponent title = this.type.title().copy();
      if (this.promotion) {
         title = Component.translatable(key("promotion_title"), new Object[]{title});
      }

      return title;
   }

   public Component describe() {
      return switch (this.type) {
         case HUNT -> {
            Component sequence = this.minSeq == this.maxSeq
               ? Component.translatable(key("sequence_one"), new Object[]{this.minSeq})
               : Component.translatable(key("sequence_range"), new Object[]{this.maxSeq, this.minSeq});
            Component path = this.pathway.isEmpty() ? Component.empty() : Component.translatable("lotm.pathway." + this.pathway).append(" ");
            String var4 = this.target;

            MutableComponent line = switch (var4) {
               case "" -> Component.translatable(key("hunt.any"), new Object[]{sequence, path});
               case "#enemy" -> Component.translatable(key("hunt.enemy"), new Object[]{sequence, path});
               default -> Component.translatable(key("hunt.faction"), new Object[]{sequence, path, factionName(this.target)});
            };
            if (this.required > 1) {
               line.append(Component.translatable(key("times"), new Object[]{this.required}));
            }

            yield line;
         }
         case RETRIEVE -> this.target.equals("#artifact")
            ? Component.translatable(key("retrieve.artifact"))
            : Component.translatable(key("retrieve"), new Object[]{this.required, this.item().getDescription()});
         case ERRAND -> Component.translatable(key("errand"), new Object[]{this.required, this.item().getDescription()});
         case DELIVER -> Component.translatable(key("deliver"), new Object[]{factionName(this.target), this.blockPos().getX(), this.blockPos().getZ()});
         case INVESTIGATE -> this.target.isEmpty()
            ? Component.translatable(key("investigate.place"), new Object[]{this.blockPos().getX(), this.blockPos().getZ()})
            : Component.translatable(key("investigate.base"), new Object[]{factionName(this.target), this.blockPos().getX(), this.blockPos().getZ()});
      };
   }

   public Component status(Player player) {
      if (this.ready(player)) {
         return Component.translatable(key("status.ready"));
      } else {
         return switch (this.type) {
            case HUNT -> Component.translatable(key("status.killed"), new Object[]{this.progress, this.required});
            case RETRIEVE, ERRAND -> Component.translatable(key("status.carried"), new Object[]{Math.min(this.carried(player), this.required), this.required});
            case DELIVER -> Component.translatable(key("status.not_delivered"));
            case INVESTIGATE -> Component.translatable(key("status.not_visited"));
         };
      }
   }

   public Component reward() {
      MutableComponent line = Component.translatable(key("reward.points"), new Object[]{this.points});
      if (this.money > 0) {
         line.append(Component.translatable(key("reward.money"), new Object[]{Money.format(this.money)}));
      }

      return line;
   }

   private static Component factionName(String id) {
      return Component.translatable("faction.lotmcraft." + id);
   }
}
