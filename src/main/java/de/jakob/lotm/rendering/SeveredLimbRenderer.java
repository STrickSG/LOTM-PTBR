package de.jakob.lotm.rendering;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.permanentWounds.WoundData;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.gamerule.ClientGameruleCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class SeveredLimbRenderer {
    private SeveredLimbRenderer() {
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (!ClientGameruleCache.isPermanentWoundsEnabled || !(event.getEntity() instanceof AbstractClientPlayer player)) return;
        WoundData data = Wounds.get(player);
        PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
        if (data.severed(WoundData.BodyPart.LEFT_ARM)) {
            model.leftArm.visible = false;
            model.leftSleeve.visible = false;
        }
        if (data.severed(WoundData.BodyPart.RIGHT_ARM)) {
            model.rightArm.visible = false;
            model.rightSleeve.visible = false;
        }
        if (data.severed(WoundData.BodyPart.LEFT_LEG)) {
            model.leftLeg.visible = false;
            model.leftPants.visible = false;
        }
        if (data.severed(WoundData.BodyPart.RIGHT_LEG)) {
            model.rightLeg.visible = false;
            model.rightPants.visible = false;
        }
    }

    @SubscribeEvent
    public static void onRenderArm(RenderArmEvent event) {
        if (!ClientGameruleCache.isPermanentWoundsEnabled || Minecraft.getInstance().player == null) return;
        WoundData data = Wounds.get(event.getPlayer());
        WoundData.BodyPart part = event.getArm() == HumanoidArm.LEFT ? WoundData.BodyPart.LEFT_ARM : WoundData.BodyPart.RIGHT_ARM;
        if (data.severed(part)) event.setCanceled(true);
    }
}
