package de.jakob.lotm.entity.client.beyonder_npc;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

final class SasrirRegaliaModel {
   private SasrirRegaliaModel() {
   }

   static LayerDefinition create() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_head = root.addOrReplaceChild(
         "head",
         CubeListBuilder.create().texOffs(0, 26).mirror(false).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.05F)),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      p_head.addOrReplaceChild(
         "hair",
         CubeListBuilder.create().texOffs(78, 26).mirror(false).addBox(-4.5F, 0.0F, -0.5F, 9.0F, 13.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -3.0F, 4.0F, 0.06F, 0.0F, 0.0F)
      );
      p_head.addOrReplaceChild(
         "lock_right",
         CubeListBuilder.create().texOffs(20, 42).mirror(false).addBox(-0.7F, 0.0F, -1.0F, 1.0F, 10.0F, 2.0F),
         PartPose.offsetAndRotation(-4.3F, -5.0F, -2.0F, 0.0F, 0.0F, 0.05F)
      );
      p_head.addOrReplaceChild(
         "lock_left",
         CubeListBuilder.create().texOffs(20, 42).mirror().addBox(-0.3F, 0.0F, -1.0F, 1.0F, 10.0F, 2.0F),
         PartPose.offsetAndRotation(4.3F, -5.0F, -2.0F, 0.0F, 0.0F, -0.05F)
      );
      PartDefinition p_halo = p_head.addOrReplaceChild("halo", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -6.0F, 7.0F, 0.0F, 0.0F, 0.0F));
      p_halo.addOrReplaceChild(
         "halo_0",
         CubeListBuilder.create().texOffs(92, 55).mirror(false).addBox(-0.5F, -2.2F, -0.5F, 1.0F, 4.0F, 1.0F),
         PartPose.offsetAndRotation(8.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      p_halo.addOrReplaceChild(
         "halo_spike_0",
         CubeListBuilder.create().texOffs(72, 67).mirror(false).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F),
         PartPose.offsetAndRotation(8.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      p_halo.addOrReplaceChild(
         "halo_3",
         CubeListBuilder.create().texOffs(92, 55).mirror(false).addBox(-0.5F, -2.2F, -0.5F, 1.0F, 4.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 1.5708F)
      );
      p_halo.addOrReplaceChild(
         "halo_spike_3",
         CubeListBuilder.create().texOffs(72, 67).mirror(false).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, 8.5F, 0.0F, 0.0F, 0.0F, 1.5708F)
      );
      p_halo.addOrReplaceChild(
         "halo_4",
         CubeListBuilder.create().texOffs(92, 55).mirror(false).addBox(-0.5F, -2.2F, -0.5F, 1.0F, 4.0F, 1.0F),
         PartPose.offsetAndRotation(-4.0F, 6.9282F, 0.0F, 0.0F, 0.0F, 2.0944F)
      );
      p_halo.addOrReplaceChild(
         "halo_5",
         CubeListBuilder.create().texOffs(92, 55).mirror(false).addBox(-0.5F, -2.2F, -0.5F, 1.0F, 4.0F, 1.0F),
         PartPose.offsetAndRotation(-6.9282F, 4.0F, 0.0F, 0.0F, 0.0F, 2.618F)
      );
      p_halo.addOrReplaceChild(
         "halo_6",
         CubeListBuilder.create().texOffs(92, 55).mirror(false).addBox(-0.5F, -2.2F, -0.5F, 1.0F, 4.0F, 1.0F),
         PartPose.offsetAndRotation(-8.0F, 0.0F, 0.0F, 0.0F, 0.0F, 3.1416F)
      );
      p_halo.addOrReplaceChild(
         "halo_spike_6",
         CubeListBuilder.create().texOffs(72, 67).mirror(false).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F),
         PartPose.offsetAndRotation(-8.5F, 0.0F, 0.0F, 0.0F, 0.0F, 3.1416F)
      );
      p_halo.addOrReplaceChild(
         "halo_8",
         CubeListBuilder.create().texOffs(92, 55).mirror(false).addBox(-0.5F, -2.2F, -0.5F, 1.0F, 4.0F, 1.0F),
         PartPose.offsetAndRotation(-4.0F, -6.9282F, 0.0F, 0.0F, 0.0F, 4.1888F)
      );
      p_halo.addOrReplaceChild(
         "halo_9",
         CubeListBuilder.create().texOffs(92, 55).mirror(false).addBox(-0.5F, -2.2F, -0.5F, 1.0F, 4.0F, 1.0F),
         PartPose.offsetAndRotation(-0.0F, -8.0F, 0.0F, 0.0F, 0.0F, 4.7124F)
      );
      p_halo.addOrReplaceChild(
         "halo_spike_9",
         CubeListBuilder.create().texOffs(72, 67).mirror(false).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F),
         PartPose.offsetAndRotation(-0.0F, -8.5F, 0.0F, 0.0F, 0.0F, 4.7124F)
      );
      p_halo.addOrReplaceChild(
         "halo_10",
         CubeListBuilder.create().texOffs(92, 55).mirror(false).addBox(-0.5F, -2.2F, -0.5F, 1.0F, 4.0F, 1.0F),
         PartPose.offsetAndRotation(4.0F, -6.9282F, 0.0F, 0.0F, 0.0F, 5.236F)
      );
      p_halo.addOrReplaceChild(
         "halo_11",
         CubeListBuilder.create().texOffs(92, 55).mirror(false).addBox(-0.5F, -2.2F, -0.5F, 1.0F, 4.0F, 1.0F),
         PartPose.offsetAndRotation(6.9282F, -4.0F, 0.0F, 0.0F, 0.0F, 5.7596F)
      );
      PartDefinition p_torso = root.addOrReplaceChild(
         "torso",
         CubeListBuilder.create().texOffs(96, 55).mirror(false).addBox(-1.5F, 2.5F, -3.0F, 3.0F, 3.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      p_torso.addOrReplaceChild(
         "collar_back",
         CubeListBuilder.create().texOffs(54, 55).mirror(false).addBox(-5.0F, -6.0F, 0.0F, 10.0F, 6.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, 1.0F, 2.4F, -0.28F, 0.0F, 0.0F)
      );
      p_torso.addOrReplaceChild(
         "collar_right",
         CubeListBuilder.create().texOffs(52, 42).mirror(false).addBox(-1.0F, -5.0F, -2.5F, 1.0F, 5.0F, 5.0F),
         PartPose.offsetAndRotation(-4.4F, 1.0F, 0.4F, 0.0F, 0.12F, -0.28F)
      );
      p_torso.addOrReplaceChild(
         "collar_left",
         CubeListBuilder.create().texOffs(52, 42).mirror().addBox(0.0F, -5.0F, -2.5F, 1.0F, 5.0F, 5.0F),
         PartPose.offsetAndRotation(4.4F, 1.0F, 0.4F, 0.0F, -0.12F, 0.28F)
      );
      PartDefinition p_cloak = p_torso.addOrReplaceChild(
         "cloak",
         CubeListBuilder.create().texOffs(26, 42).mirror(false).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 9.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, 0.6F, 2.5F, 0.1F, 0.0F, 0.0F)
      );
      PartDefinition p_cloak_mid = p_cloak.addOrReplaceChild(
         "cloak_mid",
         CubeListBuilder.create().texOffs(88, 42).mirror(false).addBox(-7.0F, 0.0F, 0.0F, 14.0F, 8.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, 0.06F, 0.0F, 0.0F)
      );
      p_cloak_mid.addOrReplaceChild(
         "cloak_end",
         CubeListBuilder.create().texOffs(0, 55).mirror(false).addBox(-8.0F, 0.0F, 0.0F, 16.0F, 8.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.06F, 0.0F, 0.0F)
      );
      p_torso.addOrReplaceChild(
         "skirt_right",
         CubeListBuilder.create().texOffs(100, 26).mirror(false).addBox(-2.5F, 0.0F, -0.5F, 4.0F, 13.0F, 1.0F),
         PartPose.offsetAndRotation(-2.2F, 10.5F, -2.2F, -0.05F, 0.0F, 0.03F)
      );
      p_torso.addOrReplaceChild(
         "skirt_left",
         CubeListBuilder.create().texOffs(100, 26).mirror().addBox(-1.5F, 0.0F, -0.5F, 4.0F, 13.0F, 1.0F),
         PartPose.offsetAndRotation(2.2F, 10.5F, -2.2F, -0.05F, 0.0F, -0.03F)
      );
      p_torso.addOrReplaceChild(
         "hip_right",
         CubeListBuilder.create().texOffs(96, 0).mirror(false).addBox(-0.7F, 0.0F, -2.5F, 1.0F, 13.0F, 5.0F),
         PartPose.offsetAndRotation(-4.3F, 10.5F, 0.0F, 0.0F, 0.0F, 0.1F)
      );
      p_torso.addOrReplaceChild(
         "hip_left",
         CubeListBuilder.create().texOffs(96, 0).mirror().addBox(-0.3F, 0.0F, -2.5F, 1.0F, 13.0F, 5.0F),
         PartPose.offsetAndRotation(4.3F, 10.5F, 0.0F, 0.0F, 0.0F, -0.1F)
      );
      PartDefinition p_upper_left = p_torso.addOrReplaceChild(
         "upper_left",
         CubeListBuilder.create()
            .texOffs(0, 67)
            .mirror(false)
            .addBox(0.0F, -1.0F, -0.5F, 16.0F, 2.0F, 1.0F)
            .texOffs(64, 0)
            .mirror(false)
            .addBox(0.0F, 0.5F, 0.0F, 16.0F, 20.0F, 0.0F),
         PartPose.offsetAndRotation(1.6F, 2.0F, 3.4F, 0.0F, -0.45F, -0.55F)
      );
      p_upper_left.addOrReplaceChild(
         "upper_left_tip",
         CubeListBuilder.create()
            .texOffs(34, 67)
            .mirror(false)
            .addBox(0.0F, -1.0F, -0.5F, 18.0F, 2.0F, 1.0F)
            .texOffs(0, 0)
            .mirror(false)
            .addBox(0.0F, 0.5F, 0.0F, 18.0F, 26.0F, 0.0F),
         PartPose.offsetAndRotation(16.0F, 0.0F, 0.0F, 0.0F, 0.25F, 0.22F)
      );
      PartDefinition p_upper_right = p_torso.addOrReplaceChild(
         "upper_right",
         CubeListBuilder.create()
            .texOffs(0, 67)
            .mirror()
            .addBox(-16.0F, -1.0F, -0.5F, 16.0F, 2.0F, 1.0F)
            .texOffs(64, 0)
            .mirror()
            .addBox(-16.0F, 0.5F, 0.0F, 16.0F, 20.0F, 0.0F),
         PartPose.offsetAndRotation(-1.6F, 2.0F, 3.4F, 0.0F, 0.45F, 0.55F)
      );
      p_upper_right.addOrReplaceChild(
         "upper_right_tip",
         CubeListBuilder.create()
            .texOffs(34, 67)
            .mirror()
            .addBox(-18.0F, -1.0F, -0.5F, 18.0F, 2.0F, 1.0F)
            .texOffs(0, 0)
            .mirror()
            .addBox(-18.0F, 0.5F, 0.0F, 18.0F, 26.0F, 0.0F),
         PartPose.offsetAndRotation(-16.0F, 0.0F, 0.0F, 0.0F, -0.25F, -0.22F)
      );
      PartDefinition p_middle_left = p_torso.addOrReplaceChild(
         "middle_left",
         CubeListBuilder.create()
            .texOffs(44, 64)
            .mirror(false)
            .addBox(0.0F, -1.0F, -0.5F, 13.0F, 2.0F, 1.0F)
            .texOffs(52, 26)
            .mirror(false)
            .addBox(0.0F, 0.5F, 0.0F, 13.0F, 16.0F, 0.0F),
         PartPose.offsetAndRotation(1.6F, 5.0F, 3.4F, 0.0F, -0.3F, -0.08F)
      );
      p_middle_left.addOrReplaceChild(
         "middle_left_tip",
         CubeListBuilder.create()
            .texOffs(72, 64)
            .mirror(false)
            .addBox(0.0F, -1.0F, -0.5F, 14.0F, 2.0F, 1.0F)
            .texOffs(36, 0)
            .mirror(false)
            .addBox(0.0F, 0.5F, 0.0F, 14.0F, 20.0F, 0.0F),
         PartPose.offsetAndRotation(13.0F, 0.0F, 0.0F, 0.0F, 0.25F, 0.22F)
      );
      PartDefinition p_middle_right = p_torso.addOrReplaceChild(
         "middle_right",
         CubeListBuilder.create()
            .texOffs(44, 64)
            .mirror()
            .addBox(-13.0F, -1.0F, -0.5F, 13.0F, 2.0F, 1.0F)
            .texOffs(52, 26)
            .mirror()
            .addBox(-13.0F, 0.5F, 0.0F, 13.0F, 16.0F, 0.0F),
         PartPose.offsetAndRotation(-1.6F, 5.0F, 3.4F, 0.0F, 0.3F, 0.08F)
      );
      p_middle_right.addOrReplaceChild(
         "middle_right_tip",
         CubeListBuilder.create()
            .texOffs(72, 64)
            .mirror()
            .addBox(-14.0F, -1.0F, -0.5F, 14.0F, 2.0F, 1.0F)
            .texOffs(36, 0)
            .mirror()
            .addBox(-14.0F, 0.5F, 0.0F, 14.0F, 20.0F, 0.0F),
         PartPose.offsetAndRotation(-13.0F, 0.0F, 0.0F, 0.0F, -0.25F, -0.22F)
      );
      PartDefinition p_lower_left = p_torso.addOrReplaceChild(
         "lower_left",
         CubeListBuilder.create()
            .texOffs(0, 64)
            .mirror(false)
            .addBox(0.0F, -1.0F, -0.5F, 10.0F, 2.0F, 1.0F)
            .texOffs(0, 42)
            .mirror(false)
            .addBox(0.0F, 0.5F, 0.0F, 10.0F, 13.0F, 0.0F),
         PartPose.offsetAndRotation(1.6F, 8.0F, 3.4F, 0.0F, -0.18F, 0.38F)
      );
      p_lower_left.addOrReplaceChild(
         "lower_left_tip",
         CubeListBuilder.create()
            .texOffs(22, 64)
            .mirror(false)
            .addBox(0.0F, -1.0F, -0.5F, 10.0F, 2.0F, 1.0F)
            .texOffs(32, 26)
            .mirror(false)
            .addBox(0.0F, 0.5F, 0.0F, 10.0F, 16.0F, 0.0F),
         PartPose.offsetAndRotation(10.0F, 0.0F, 0.0F, 0.0F, 0.25F, 0.22F)
      );
      PartDefinition p_lower_right = p_torso.addOrReplaceChild(
         "lower_right",
         CubeListBuilder.create()
            .texOffs(0, 64)
            .mirror()
            .addBox(-10.0F, -1.0F, -0.5F, 10.0F, 2.0F, 1.0F)
            .texOffs(0, 42)
            .mirror()
            .addBox(-10.0F, 0.5F, 0.0F, 10.0F, 13.0F, 0.0F),
         PartPose.offsetAndRotation(-1.6F, 8.0F, 3.4F, 0.0F, 0.18F, -0.38F)
      );
      p_lower_right.addOrReplaceChild(
         "lower_right_tip",
         CubeListBuilder.create()
            .texOffs(22, 64)
            .mirror()
            .addBox(-10.0F, -1.0F, -0.5F, 10.0F, 2.0F, 1.0F)
            .texOffs(32, 26)
            .mirror()
            .addBox(-10.0F, 0.5F, 0.0F, 10.0F, 16.0F, 0.0F),
         PartPose.offsetAndRotation(-10.0F, 0.0F, 0.0F, 0.0F, -0.25F, -0.22F)
      );
      PartDefinition p_right_arm = root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
      PartDefinition p_right_pauldron = p_right_arm.addOrReplaceChild(
         "right_pauldron",
         CubeListBuilder.create()
            .texOffs(64, 42)
            .mirror(false)
            .addBox(-4.2F, -3.2F, -3.0F, 6.0F, 4.0F, 6.0F)
            .texOffs(34, 55)
            .mirror(false)
            .addBox(-4.8F, 0.2F, -2.5F, 5.0F, 3.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.14F)
      );
      p_right_pauldron.addOrReplaceChild(
         "right_spike",
         CubeListBuilder.create().texOffs(104, 55).mirror(false).addBox(-5.0F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F),
         PartPose.offsetAndRotation(-3.6F, -2.6F, 0.0F, 0.0F, 0.0F, -0.75F)
      );
      p_right_arm.addOrReplaceChild(
         "right_cuff",
         CubeListBuilder.create().texOffs(76, 55).mirror(false).addBox(-3.0F, 6.5F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.6F)),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_left_arm = root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
      PartDefinition p_left_pauldron = p_left_arm.addOrReplaceChild(
         "left_pauldron",
         CubeListBuilder.create()
            .texOffs(64, 42)
            .mirror()
            .addBox(-1.8F, -3.2F, -3.0F, 6.0F, 4.0F, 6.0F)
            .texOffs(34, 55)
            .mirror()
            .addBox(-0.2F, 0.2F, -2.5F, 5.0F, 3.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.14F)
      );
      p_left_pauldron.addOrReplaceChild(
         "left_spike",
         CubeListBuilder.create().texOffs(104, 55).mirror().addBox(0.0F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F),
         PartPose.offsetAndRotation(3.6F, -2.6F, 0.0F, 0.0F, 0.0F, 0.75F)
      );
      p_left_arm.addOrReplaceChild(
         "left_cuff",
         CubeListBuilder.create().texOffs(76, 55).mirror().addBox(-1.0F, 6.5F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.6F)),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 128, 128);
   }
}
