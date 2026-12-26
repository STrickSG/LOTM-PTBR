package de.jakob.lotm.entity.client.ability_entities.tyrant_pathway.subconscious_projection;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.SubconsciousProjectionEntity;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.PlayerSkin.Model;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class SubconsciousProjectionRenderer extends LivingEntityRenderer<SubconsciousProjectionEntity, PlayerModel<SubconsciousProjectionEntity>> {
   private static final ResourceLocation DEFAULT_SKIN = ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png");
   private final PlayerModel<SubconsciousProjectionEntity> wideModel = (PlayerModel<SubconsciousProjectionEntity>)this.getModel();
   private final PlayerModel<SubconsciousProjectionEntity> slimModel;

   public SubconsciousProjectionRenderer(Context context) {
      super(context, new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
      this.slimModel = new PlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
   }

   public void render(SubconsciousProjectionEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      PlayerSkin skin = resolveSkin(entity.getOwnerId());
      this.model = skin.model() == Model.SLIM ? this.slimModel : this.wideModel;
      super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
   }

   @NotNull
   public ResourceLocation getTextureLocation(SubconsciousProjectionEntity entity) {
      return resolveSkin(entity.getOwnerId()).texture();
   }

   private static PlayerSkin resolveSkin(@Nullable UUID skin) {
      if (skin != null && Minecraft.getInstance().getConnection() != null) {
         PlayerInfo info = Minecraft.getInstance().getConnection().getPlayerInfo(skin);
         if (info != null) {
            return info.getSkin();
         }
      }

      return new PlayerSkin(DEFAULT_SKIN, null, null, null, Model.WIDE, true);
   }

   protected boolean shouldShowName(SubconsciousProjectionEntity entity) {
      return entity.hasCustomName();
   }
}
