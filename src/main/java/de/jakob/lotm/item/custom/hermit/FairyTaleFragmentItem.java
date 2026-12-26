package de.jakob.lotm.item.custom.hermit;

import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.abilities.hermit.high.HermitHigh;
import de.jakob.lotm.beyonders.abilities.hermit.high.Reenactment;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.HermitItems;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import org.jetbrains.annotations.NotNull;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class FairyTaleFragmentItem extends Item {
   private static final Map<String, Float> VANILLA_CHESTS = Map.of(
      "minecraft:chests/stronghold_library",
      0.3F,
      "minecraft:chests/ancient_city",
      0.12F,
      "minecraft:chests/woodland_mansion",
      0.15F,
      "minecraft:chests/desert_pyramid",
      0.05F,
      "minecraft:chests/jungle_temple",
      0.06F,
      "minecraft:chests/end_city_treasure",
      0.1F,
      "minecraft:chests/bastion_treasure",
      0.08F
   );

   public FairyTaleFragmentItem(Properties properties) {
      super(properties);
   }

   public static ItemStack of(Reenactment tale) {
      ItemStack stack = new ItemStack((ItemLike)HermitItems.FAIRY_TALE_FRAGMENT.get());
      stack.set(ModDataComponents.FAIRY_TALE, tale.id);
      return stack;
   }

   @NotNull
   public Component getName(@NotNull ItemStack stack) {
      Reenactment tale = Reenactment.byId((String)stack.getOrDefault(ModDataComponents.FAIRY_TALE, ""));
      return (Component)(tale == null
         ? super.getName(stack)
         : Component.translatable("item.lotmcraft.fairy_tale_fragment.named", new Object[]{Component.translatable(tale.key())}));
   }

   public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
      tooltip.add(
         Component.translatable("item.lotmcraft.fairy_tale_fragment.tooltip").withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC})
      );
   }

   @NotNull
   public InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player instanceof ServerPlayer serverPlayer) {
         level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.8F);
         if (!HermitUtil.atLeast(player, 4)) {
            player.displayClientMessage(
               Component.translatable("item.lotmcraft.fairy_tale_fragment.mundane").withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC}),
               true
            );
            return InteractionResultHolder.consume(stack);
         } else {
            HermitComponent data = HermitUtil.data(player);
            Reenactment tale = Reenactment.byId((String)stack.getOrDefault(ModDataComponents.FAIRY_TALE, ""));
            if (tale == null) {
               List<Reenactment> unknown = Reenactment.fairyTales().stream().filter(t -> !data.knows(t.id)).toList();
               if (unknown.isEmpty()) {
                  player.displayClientMessage(Component.translatable("item.lotmcraft.fairy_tale_fragment.known_all").withColor(13809919), true);
                  return InteractionResultHolder.consume(stack);
               }

               tale = unknown.get(level.random.nextInt(unknown.size()));
            }

            if (data.knows(tale.id)) {
               player.displayClientMessage(
                  Component.translatable("item.lotmcraft.fairy_tale_fragment.known", new Object[]{Component.translatable(tale.key())}).withColor(13809919),
                  true
               );
               return InteractionResultHolder.consume(stack);
            } else {
               HermitHigh.learn(serverPlayer, tale);
               HermitUtil.addKnowledge(player, 10);
               HermitUtil.act(player, "read_fairy_tale_fragment");
               if (!player.hasInfiniteMaterials()) {
                  stack.shrink(1);
               }

               return InteractionResultHolder.consume(stack);
            }
         }
      } else {
         return InteractionResultHolder.success(stack);
      }
   }

   @SubscribeEvent
   public static void onLootLoad(LootTableLoadEvent event) {
      ResourceLocation id = event.getName();
      float chance;
      if (VANILLA_CHESTS.containsKey(id.toString())) {
         chance = VANILLA_CHESTS.get(id.toString());
      } else {
         if (!id.getNamespace().equals("lotmcraft") || !id.getPath().startsWith("chests/")) {
            return;
         }

         chance = 0.06F;
      }

      event.getTable()
         .addPool(
            LootPool.lootPool()
               .setRolls(ConstantValue.exactly(1.0F))
               .when(LootItemRandomChanceCondition.randomChance(chance))
               .add(LootItem.lootTableItem((ItemLike)HermitItems.FAIRY_TALE_FRAGMENT.get()))
               .build()
         );
   }
}
