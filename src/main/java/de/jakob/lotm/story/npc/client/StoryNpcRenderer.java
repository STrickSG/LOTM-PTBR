package de.jakob.lotm.story.npc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.gui.custom.brass.BrassUi;
import de.jakob.lotm.story.npc.StoryNpcEntity;
import de.jakob.lotm.story.npc.StoryNpcs;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@OnlyIn(Dist.CLIENT)
public class StoryNpcRenderer extends LivingEntityRenderer<StoryNpcEntity, StoryNpcRenderer.NpcModel> {

    public static class NpcModel extends PlayerModel<StoryNpcEntity> {
        public boolean sitting;

        public NpcModel(net.minecraft.client.model.geom.ModelPart root, boolean slim) {
            super(root, slim);
        }

        @Override
        public void setupAnim(StoryNpcEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            this.riding = sitting;
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        }
    }

    private final NpcModel wide;
    private final NpcModel slim;

    public StoryNpcRenderer(EntityRendererProvider.Context context) {
        super(context, new NpcModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        this.wide = this.model;
        this.slim = new NpcModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()));
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public void render(StoryNpcEntity npc, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!npc.isPlayerForm()) {
            Entity disguise = disguise(npc);
            if (disguise != null) {
                renderDisguise(npc, disguise, yaw, partialTicks, pose, buffers, light);
                return;
            }
        }
        StoryNpcSkins.Skin skin = StoryNpcSkins.get(npc.getSkin(), npc.isSlim());
        this.model = skin.slim() ? slim : wide;
        this.model.sitting = npc.isSitting();
        pose.pushPose();
        if (npc.isSitting()) pose.translate(0, -0.62, 0); // the entity stands at seat height; lower the hips onto it
        super.render(npc, yaw, partialTicks, pose, buffers, light);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(StoryNpcEntity npc) {
        return StoryNpcSkins.get(npc.getSkin(), npc.isSlim()).texture();
    }

    @Override
    protected boolean shouldShowName(StoryNpcEntity npc) {
        if (BrassUi.isRenderingPortrait()) return false;
        if (!npc.hasCustomName() || !npc.isCustomNameVisible()) return false;
        if (npc.nameThroughWalls()) return true;
        var viewer = net.minecraft.client.Minecraft.getInstance().player;
        return viewer == null || viewer.hasLineOfSight(npc);
    }

    private static Entity disguise(StoryNpcEntity npc) {
        String key = npc.getForm() + "|" + npc.getFormNbt();
        if (npc.disguise != null && key.equals(npc.disguiseKey)) return npc.disguise;
        npc.disguiseKey = key;
        npc.disguise = null;
        EntityType<?> type = EntityType.byString(npc.getForm()).orElse(null);
        if (type == null || type == StoryNpcs.STORY_NPC.get()) return null;
        Entity entity = type.create(npc.level());
        if (entity == null) return null;
        if (!npc.getFormNbt().isBlank()) {
            try {
                CompoundTag tag = TagParser.parseTag(npc.getFormNbt());
                tag.putString("id", npc.getForm());
                entity.load(tag);
            } catch (Exception e) {
                LOTMCraft.LOGGER.warn("[Story] Bad FormNbt on story NPC: {}", npc.getFormNbt());
            }
        }
        entity.setCustomName(null);
        npc.disguise = entity;
        return entity;
    }

    @SuppressWarnings("unchecked")
    private void renderDisguise(StoryNpcEntity npc, Entity disguise, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        disguise.setPos(npc.getX(), npc.getY(), npc.getZ());
        disguise.xo = npc.xo;
        disguise.yo = npc.yo;
        disguise.zo = npc.zo;
        disguise.setYRot(npc.getYRot());
        disguise.yRotO = npc.yRotO;
        disguise.setXRot(npc.getXRot());
        disguise.xRotO = npc.xRotO;
        disguise.tickCount = npc.tickCount;
        disguise.setInvisible(npc.isInvisible());
        if (disguise instanceof LivingEntity living) {
            living.yBodyRot = npc.yBodyRot;
            living.yBodyRotO = npc.yBodyRotO;
            living.yHeadRot = npc.yHeadRot;
            living.yHeadRotO = npc.yHeadRotO;
            living.hurtTime = npc.hurtTime;
        }
        EntityRenderer<Entity> renderer = (EntityRenderer<Entity>) this.entityRenderDispatcher.getRenderer(disguise);
        renderer.render(disguise, yaw, partialTicks, pose, buffers, light);
        if (shouldShowName(npc)) renderNameTag(npc, npc.getDisplayName(), pose, buffers, light, partialTicks);
    }

    @EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent
        public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(StoryNpcs.STORY_NPC.get(), StoryNpcRenderer::new);
        }
    }
}
