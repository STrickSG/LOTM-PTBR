package de.jakob.lotm.beyonders.corruption.effect.hanged_man;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.util.ClientCorruptionCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;


@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class HangedManCorruptionClient {
    private HangedManCorruptionClient() {}
    public static boolean isActive() {return ClientCorruptionCache.getTier("hanged_man").level() >= CorruptionTier.MINOR.level();}
    public static boolean isAllyHidden(Entity entity) {
        if (!isActive()) return false;
        LocalPlayer self = Minecraft.getInstance().player;
        return self != null && entity != self && self.getData(ModAttachments.ALLY_COMPONENT).isAlly(entity.getUUID());
    }
    @SubscribeEvent
    public static void onNameTag(RenderNameTagEvent event) {if (isAllyHidden(event.getEntity())) event.setContent(Component.empty());}
}