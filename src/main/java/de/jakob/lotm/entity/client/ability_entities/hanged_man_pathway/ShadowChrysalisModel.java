package de.jakob.lotm.entity.client.ability_entities.hanged_man_pathway;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowChrysalisEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class ShadowChrysalisModel<T extends ShadowChrysalisEntity> extends HierarchicalModel<T> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "shadow_chrysalis"), "main");

	private final ModelPart root;
	public final ModelPart cocoon;
	public final ModelPart seg_0;
	public final ModelPart seg_1;
	public final ModelPart seg_2;
	public final ModelPart seg_3;
	public final ModelPart seg_4;
	public final ModelPart seg_5;
	public final ModelPart seg_6;
	public final ModelPart seg_7;
	public final ModelPart seg_8;
	public final ModelPart seg_9;
	public final ModelPart seg_10;
	public final ModelPart band_0;
	public final ModelPart band_1;
	public final ModelPart band_2;
	public final ModelPart band_3;
	public final ModelPart band_4;
	public final ModelPart band_5;
	public final ModelPart band_6;
	public final ModelPart band_7;

	public ShadowChrysalisModel(ModelPart root) {
		this.root = root;
		this.cocoon = root.getChild("cocoon");
		this.seg_0 = root.getChild("cocoon").getChild("seg_0");
		this.seg_1 = root.getChild("cocoon").getChild("seg_1");
		this.seg_2 = root.getChild("cocoon").getChild("seg_2");
		this.seg_3 = root.getChild("cocoon").getChild("seg_3");
		this.seg_4 = root.getChild("cocoon").getChild("seg_4");
		this.seg_5 = root.getChild("cocoon").getChild("seg_5");
		this.seg_6 = root.getChild("cocoon").getChild("seg_6");
		this.seg_7 = root.getChild("cocoon").getChild("seg_7");
		this.seg_8 = root.getChild("cocoon").getChild("seg_8");
		this.seg_9 = root.getChild("cocoon").getChild("seg_9");
		this.seg_10 = root.getChild("cocoon").getChild("seg_10");
		this.band_0 = root.getChild("cocoon").getChild("band_0");
		this.band_1 = root.getChild("cocoon").getChild("band_1");
		this.band_2 = root.getChild("cocoon").getChild("band_2");
		this.band_3 = root.getChild("cocoon").getChild("band_3");
		this.band_4 = root.getChild("cocoon").getChild("band_4");
		this.band_5 = root.getChild("cocoon").getChild("band_5");
		this.band_6 = root.getChild("cocoon").getChild("band_6");
		this.band_7 = root.getChild("cocoon").getChild("band_7");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition cocoon = partdefinition.addOrReplaceChild("cocoon", CubeListBuilder.create(), PartPose.offset(0F, 24F, 0F));
		PartDefinition seg_0 = cocoon.addOrReplaceChild("seg_0", CubeListBuilder.create().texOffs(36, 121).addBox(-4F, -3.8F, -4F, 8F, 3.8F, 8F), PartPose.offset(0F, 0F, 0F));
		PartDefinition seg_1 = cocoon.addOrReplaceChild("seg_1", CubeListBuilder.create().texOffs(60, 86).addBox(-6F, -3.8F, -6F, 12F, 3.8F, 12F), PartPose.offsetAndRotation(0F, -3.6F, 0F, 0F, 0.21F, 0F));
		PartDefinition seg_2 = cocoon.addOrReplaceChild("seg_2", CubeListBuilder.create().texOffs(68, 65).addBox(-7.5F, -3.8F, -7.5F, 15F, 3.8F, 15F), PartPose.offsetAndRotation(0F, -7.2F, 0F, 0F, 0.42F, 0F));
		PartDefinition seg_3 = cocoon.addOrReplaceChild("seg_3", CubeListBuilder.create().texOffs(0, 44).addBox(-8.5F, -3.8F, -8.5F, 17F, 3.8F, 17F), PartPose.offsetAndRotation(0F, -10.8F, 0F, 0F, 0.63F, 0F));
		PartDefinition seg_4 = cocoon.addOrReplaceChild("seg_4", CubeListBuilder.create().texOffs(0, 0).addBox(-9F, -3.8F, -9F, 18F, 3.8F, 18F), PartPose.offsetAndRotation(0F, -14.4F, 0F, 0F, 0.84F, 0F));
		PartDefinition seg_5 = cocoon.addOrReplaceChild("seg_5", CubeListBuilder.create().texOffs(0, 22).addBox(-9F, -3.8F, -9F, 18F, 3.8F, 18F), PartPose.offsetAndRotation(0F, -18F, 0F, 0F, 1.05F, 0F));
		PartDefinition seg_6 = cocoon.addOrReplaceChild("seg_6", CubeListBuilder.create().texOffs(0, 65).addBox(-8.5F, -3.8F, -8.5F, 17F, 3.8F, 17F), PartPose.offsetAndRotation(0F, -21.6F, 0F, 0F, 1.26F, 0F));
		PartDefinition seg_7 = cocoon.addOrReplaceChild("seg_7", CubeListBuilder.create().texOffs(0, 86).addBox(-7.5F, -3.8F, -7.5F, 15F, 3.8F, 15F), PartPose.offsetAndRotation(0F, -25.2F, 0F, 0F, 1.47F, 0F));
		PartDefinition seg_8 = cocoon.addOrReplaceChild("seg_8", CubeListBuilder.create().texOffs(0, 105).addBox(-6F, -3.8F, -6F, 12F, 3.8F, 12F), PartPose.offsetAndRotation(0F, -28.8F, 0F, 0F, 1.68F, 0F));
		PartDefinition seg_9 = cocoon.addOrReplaceChild("seg_9", CubeListBuilder.create().texOffs(0, 121).addBox(-4.5F, -3.8F, -4.5F, 9F, 3.8F, 9F), PartPose.offsetAndRotation(0F, -32.4F, 0F, 0F, 1.89F, 0F));
		PartDefinition seg_10 = cocoon.addOrReplaceChild("seg_10", CubeListBuilder.create().texOffs(68, 121).addBox(-2.5F, -3.8F, -2.5F, 5F, 3.8F, 5F), PartPose.offsetAndRotation(0F, -36F, 0F, 0F, 2.1F, 0F));
		PartDefinition band_0 = cocoon.addOrReplaceChild("band_0", CubeListBuilder.create().texOffs(48, 105).addBox(5.8F, -7F, -0.7F, 0.8F, 14F, 1.4F), PartPose.offsetAndRotation(0F, -6F, 0F, 0F, 0F, -0.55F));
		PartDefinition band_1 = cocoon.addOrReplaceChild("band_1", CubeListBuilder.create().texOffs(54, 105).addBox(8.3F, -7F, -0.7F, 0.8F, 14F, 1.4F), PartPose.offsetAndRotation(0F, -13F, 0F, 0F, 0.7854F, 0.55F));
		PartDefinition band_2 = cocoon.addOrReplaceChild("band_2", CubeListBuilder.create().texOffs(60, 105).addBox(8.8F, -7F, -0.7F, 0.8F, 14F, 1.4F), PartPose.offsetAndRotation(0F, -20F, 0F, 0F, 1.5708F, -0.55F));
		PartDefinition band_3 = cocoon.addOrReplaceChild("band_3", CubeListBuilder.create().texOffs(66, 105).addBox(7.3F, -7F, -0.7F, 0.8F, 14F, 1.4F), PartPose.offsetAndRotation(0F, -27F, 0F, 0F, 2.3562F, 0.55F));
		PartDefinition band_4 = cocoon.addOrReplaceChild("band_4", CubeListBuilder.create().texOffs(72, 105).addBox(5.8F, -7F, -0.7F, 0.8F, 14F, 1.4F), PartPose.offsetAndRotation(0F, -6F, 0F, 0F, 3.1416F, -0.55F));
		PartDefinition band_5 = cocoon.addOrReplaceChild("band_5", CubeListBuilder.create().texOffs(78, 105).addBox(8.3F, -7F, -0.7F, 0.8F, 14F, 1.4F), PartPose.offsetAndRotation(0F, -13F, 0F, 0F, 3.927F, 0.55F));
		PartDefinition band_6 = cocoon.addOrReplaceChild("band_6", CubeListBuilder.create().texOffs(84, 105).addBox(8.8F, -7F, -0.7F, 0.8F, 14F, 1.4F), PartPose.offsetAndRotation(0F, -20F, 0F, 0F, 4.7124F, -0.55F));
		PartDefinition band_7 = cocoon.addOrReplaceChild("band_7", CubeListBuilder.create().texOffs(90, 105).addBox(7.3F, -7F, -0.7F, 0.8F, 14F, 1.4F), PartPose.offsetAndRotation(0F, -27F, 0F, 0F, 5.4978F, 0.55F));

		return LayerDefinition.create(meshdefinition, 128, 256);
	}

	@Override
	public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
		this.root().getAllParts().forEach(ModelPart::resetPose);
		float breathe = Mth.sin(age * 0.18F);
		for (int i = 0; i < 11; i++) {
			ModelPart seg = cocoon.getChild("seg_" + i);
			float wave = Mth.sin(age * 0.22F - i * 0.6F);
			seg.xScale = 1.0F + wave * 0.04F + breathe * 0.02F;
			seg.zScale = seg.xScale;
			seg.yRot += age * 0.004F * (i % 2 == 0 ? 1 : -1);
		}
		float struggle = entity.getStruggle(age - entity.tickCount);
		cocoon.xRot = Mth.sin(age * 1.7F) * 0.05F * struggle;
		cocoon.zRot = Mth.cos(age * 1.3F) * 0.05F * struggle;
		cocoon.yRot = age * 0.01F;
	}

	@Override
	public ModelPart root() {
		return root;
	}
}
