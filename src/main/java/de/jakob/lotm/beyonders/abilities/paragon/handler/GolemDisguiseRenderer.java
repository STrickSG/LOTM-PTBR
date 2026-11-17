package de.jakob.lotm.beyonders.abilities.paragon.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import java.util.Map;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class GolemDisguiseRenderer {
    private static final Map<IronGolem, LivingEntity> DUMMIES = new WeakHashMap<>();
    private static boolean rendering = false;

    private GolemDisguiseRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        if (rendering || !(event.getEntity() instanceof IronGolem golem) || !golem.hasData(ModAttachments.GOLEM_DISGUISE)) return;
        String model = golem.getData(ModAttachments.GOLEM_DISGUISE);
        if (model.isEmpty()) return;
        LivingEntity dummy = DUMMIES.get(golem);
        if (dummy == null || !EntityType.getKey(dummy.getType()).toString().equals(model)) {
            EntityType<?> type = EntityType.byString(model).orElse(null);
            Entity created = type == null ? null : type.create(golem.level());
            if (!(created instanceof LivingEntity living)) return;
            dummy = living;
            DUMMIES.put(golem, dummy);
        }
        if (dummy.tickCount != golem.tickCount) {
            dummy.tickCount = golem.tickCount;
            dummy.walkAnimation.update(golem.walkAnimation.speed(), 0.4f);
        }
        dummy.copyPosition(golem);
        dummy.xo = golem.xo;
        dummy.yo = golem.yo;
        dummy.zo = golem.zo;
        dummy.setYRot(golem.getYRot());
        dummy.setXRot(golem.getXRot());
        dummy.yBodyRot = golem.yBodyRot;
        dummy.yBodyRotO = golem.yBodyRotO;
        dummy.yHeadRot = golem.yHeadRot;
        dummy.yHeadRotO = golem.yHeadRotO;
        dummy.hurtTime = golem.hurtTime;
        dummy.deathTime = golem.deathTime;
        render(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(dummy), dummy, event);
        event.setCanceled(true);
    }

    @SuppressWarnings("unchecked")
    private static <T extends Entity> void render(EntityRenderer<T> renderer, Entity entity, RenderLivingEvent.Pre<?, ?> event) {
        rendering = true;
        try {
            renderer.render((T) entity, entity.getYRot(), event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
        } finally {
            rendering = false;
        }
    }
}
