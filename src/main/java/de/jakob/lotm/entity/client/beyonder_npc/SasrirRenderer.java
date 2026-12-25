package de.jakob.lotm.entity.client.beyonder_npc;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.custom.boss.SasrirEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.FastColor.ARGB32;

public class SasrirRenderer extends BeyonderNPCRenderer {
   private static final float SEATED_DROP = 0.6F;

   public SasrirRenderer(Context context) {
      super(context);
      this.addLayer(new SasrirRenderer.Regalia(this));
   }

   private static boolean seated(BeyonderNPCEntity entity) {
      return entity instanceof SasrirEntity sasrir && sasrir.isSeated();
   }

   protected void scale(BeyonderNPCEntity entity, PoseStack poseStack, float partialTick) {
      super.scale(entity, poseStack, partialTick);
      if (seated(entity)) {
         ((PlayerModel)this.model).riding = true;
         poseStack.translate(0.0F, 0.6F, 0.0F);
      }
   }

   private static final class Regalia extends RenderLayer<BeyonderNPCEntity, PlayerModel<BeyonderNPCEntity>> {
      private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("lotmcraft", "textures/entity/npc/sasrir_regalia.png");
      private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath("lotmcraft", "textures/entity/npc/sasrir_regalia_glow.png");
      private static final String[] PAIRS = new String[]{"upper", "middle", "lower"};
      private final ModelPart root;
      private final ModelPart head;
      private final ModelPart hair;
      private final ModelPart halo;
      private final ModelPart torso;
      private final ModelPart cloak;
      private final ModelPart cloakMid;
      private final ModelPart cloakEnd;
      private final ModelPart skirtRight;
      private final ModelPart skirtLeft;
      private final ModelPart hipRight;
      private final ModelPart hipLeft;
      private final ModelPart rightArm;
      private final ModelPart leftArm;
      private final ModelPart[] left = new ModelPart[3];
      private final ModelPart[] leftTip = new ModelPart[3];
      private final ModelPart[] right = new ModelPart[3];
      private final ModelPart[] rightTip = new ModelPart[3];

      Regalia(RenderLayerParent<BeyonderNPCEntity, PlayerModel<BeyonderNPCEntity>> parent) {
         super(parent);
         this.root = SasrirRegaliaModel.create().bakeRoot();
         this.head = this.root.getChild("head");
         this.hair = this.head.getChild("hair");
         this.halo = this.head.getChild("halo");
         this.torso = this.root.getChild("torso");
         this.cloak = this.torso.getChild("cloak");
         this.cloakMid = this.cloak.getChild("cloak_mid");
         this.cloakEnd = this.cloakMid.getChild("cloak_end");
         this.skirtRight = this.torso.getChild("skirt_right");
         this.skirtLeft = this.torso.getChild("skirt_left");
         this.hipRight = this.torso.getChild("hip_right");
         this.hipLeft = this.torso.getChild("hip_left");
         this.rightArm = this.root.getChild("right_arm");
         this.leftArm = this.root.getChild("left_arm");

         for (int i = 0; i < PAIRS.length; i++) {
            this.left[i] = this.torso.getChild(PAIRS[i] + "_left");
            this.leftTip[i] = this.left[i].getChild(PAIRS[i] + "_left_tip");
            this.right[i] = this.torso.getChild(PAIRS[i] + "_right");
            this.rightTip[i] = this.right[i].getChild(PAIRS[i] + "_right_tip");
         }
      }

      public void render(
         PoseStack poseStack,
         MultiBufferSource buffer,
         int light,
         BeyonderNPCEntity entity,
         float limbSwing,
         float limbSwingAmount,
         float partialTick,
         float age,
         float netHeadYaw,
         float headPitch
      ) {
         if (!entity.isInvisible()) {
            boolean seated = SasrirRenderer.seated(entity);
            boolean fighting = !seated && entity.isAggressive();
            boolean corrupted = entity instanceof SasrirEntity sasrir && sasrir.isCorrupted();
            this.pose(seated, fighting, corrupted, limbSwing, Math.min(limbSwingAmount, 1.0F), age);
            int overlay = OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(entity.hurtTime > 0 || entity.deathTime > 0));
            this.root.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, overlay);
            float pulse = (seated ? 0.45F : 0.75F) + 0.2F * Mth.sin(age * (corrupted ? 0.3F : 0.09F));
            int color = corrupted
               ? ARGB32.color(255, (int)(255.0F * pulse), (int)(36.0F * pulse), (int)(44.0F * pulse))
               : ARGB32.color(255, (int)(150.0F * pulse), (int)(105.0F * pulse), (int)(235.0F * pulse));
            this.root.render(poseStack, buffer.getBuffer(RenderType.eyes(GLOW)), 15728880, OverlayTexture.NO_OVERLAY, color);
         }
      }

      private void pose(boolean seated, boolean fighting, boolean corrupted, float limbSwing, float walk, float age) {
         this.root.getAllParts().forEach(ModelPart::resetPose);
         PlayerModel<BeyonderNPCEntity> body = (PlayerModel<BeyonderNPCEntity>)this.getParentModel();
         this.head.copyFrom(body.head);
         this.torso.copyFrom(body.body);
         this.rightArm.copyFrom(body.rightArm);
         this.leftArm.copyFrom(body.leftArm);
         ModelPart sway = this.hair;
         sway.xRot = sway.xRot + Math.max(-0.5F, -this.head.xRot * 0.8F);
         this.halo.zRot = age * (corrupted ? 0.05F : 0.012F);
         float swayx = Mth.sin(age * 0.07F) * 0.04F;
         this.cloak.xRot += (seated ? 0.15F : 0.0F) + walk * 0.35F + swayx;
         this.cloakMid.xRot += (seated ? 0.45F : 0.0F) + walk * 0.15F + swayx;
         this.cloakEnd.xRot += (seated ? 0.75F : 0.0F) + walk * 0.1F + swayx;
         float step = Mth.cos(limbSwing * 0.6662F) * walk;
         this.skirtRight.xRot = seated ? -1.35F : this.skirtRight.xRot - Math.max(0.0F, -step) * 0.9F;
         this.skirtLeft.xRot = seated ? -1.35F : this.skirtLeft.xRot - Math.max(0.0F, step) * 0.9F;
         this.hipRight.xRot = seated ? -1.2F : step * 0.5F;
         this.hipLeft.xRot = seated ? -1.2F : -step * 0.5F;

         for (int i = 0; i < PAIRS.length; i++) {
            float phase = i * 0.7F;
            float beat = Mth.sin(age * (fighting ? 0.24F : 0.06F) - phase);
            float open = fighting ? 0.12F + beat * 0.3F : (seated ? -0.55F : -0.35F) + beat * 0.06F;
            this.left[i].yRot += open;
            this.right[i].yRot -= open;
            this.left[i].zRot -= beat * (fighting ? 0.14F : 0.03F);
            this.right[i].zRot += beat * (fighting ? 0.14F : 0.03F);
            float tip = Mth.sin(age * (fighting ? 0.24F : 0.06F) - phase - 0.8F) * (fighting ? 0.22F : 0.05F);
            this.leftTip[i].yRot += tip;
            this.rightTip[i].yRot -= tip;
         }
      }
   }
}
