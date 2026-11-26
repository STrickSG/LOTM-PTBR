package de.jakob.lotm.rendering;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.permanentWounds.WoundData;
import de.jakob.lotm.beyonders.permanentWounds.WoundLimbs;
import de.jakob.lotm.gamerule.ClientGameruleCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class SeveredLimbRenderer {
    private SeveredLimbRenderer() {
    }

    private static void hide(ModelPart part, ModelPart layer) {
        part.visible = false;
        part.skipDraw = true;
        layer.visible = false;
        layer.skipDraw = true;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (!ClientGameruleCache.isPermanentWoundsEnabled || !(event.getEntity() instanceof AbstractClientPlayer player)) return;
        PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
        if (WoundLimbs.limbGone(player, WoundData.BodyPart.LEFT_ARM)) hide(model.leftArm, model.leftSleeve);
        if (WoundLimbs.limbGone(player, WoundData.BodyPart.RIGHT_ARM)) hide(model.rightArm, model.rightSleeve);
        if (WoundLimbs.limbGone(player, WoundData.BodyPart.LEFT_LEG)) hide(model.leftLeg, model.leftPants);
        if (WoundLimbs.limbGone(player, WoundData.BodyPart.RIGHT_LEG)) hide(model.rightLeg, model.rightPants);
        if (WoundLimbs.limbGone(player, WoundData.BodyPart.HEAD)) hide(model.head, model.hat);
        if (WoundLimbs.limbGone(player, WoundData.BodyPart.TORSO)) hide(model.body, model.jacket);
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
        model.leftArm.skipDraw = false;
        model.leftSleeve.skipDraw = false;
        model.rightArm.skipDraw = false;
        model.rightSleeve.skipDraw = false;
        model.leftLeg.skipDraw = false;
        model.leftPants.skipDraw = false;
        model.rightLeg.skipDraw = false;
        model.rightPants.skipDraw = false;
        model.head.skipDraw = false;
        model.hat.skipDraw = false;
        model.body.skipDraw = false;
        model.jacket.skipDraw = false;
    }

    @SubscribeEvent
    public static void onRenderArm(RenderArmEvent event) {
        if (!ClientGameruleCache.isPermanentWoundsEnabled || Minecraft.getInstance().player == null) return;
        WoundData.BodyPart part = event.getArm() == HumanoidArm.LEFT ? WoundData.BodyPart.LEFT_ARM : WoundData.BodyPart.RIGHT_ARM;
        if (WoundLimbs.limbGone(event.getPlayer(), part)) event.setCanceled(true);
    }
}
