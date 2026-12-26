package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.acting.ActingHandler;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.FilteredText;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ServerGamePacketListenerImpl.class})
public abstract class BookSignActingMixin {
   @Shadow
   public ServerPlayer player;

   @Inject(
      method = {"signBook"},
      at = {@At("TAIL")}
   )
   private void lotm$writeBookActing(FilteredText title, List<FilteredText> pages, int index, CallbackInfo ci) {
      if (this.player.getInventory().getItem(index).is(Items.WRITTEN_BOOK)) {
         ActingHandler.onActingEvent(this.player, "write_book");
      }
   }
}
