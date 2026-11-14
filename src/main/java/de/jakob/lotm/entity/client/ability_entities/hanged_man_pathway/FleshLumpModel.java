package de.jakob.lotm.entity.client.ability_entities.hanged_man_pathway;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.FleshLumpEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class FleshLumpModel<T extends FleshLumpEntity> extends HierarchicalModel<T> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "flesh_lump"), "main");

	private final ModelPart root;
	public final ModelPart core;
	public final ModelPart sac_0;
	public final ModelPart sac_1;
	public final ModelPart sac_2;
	public final ModelPart sac_3;
	public final ModelPart sac_4;
	public final ModelPart sac_5;

	public FleshLumpModel(ModelPart root) {
		this.root = root;
		this.core = root.getChild("core");
		this.sac_0 = root.getChild("core").getChild("sac_0");
		this.sac_1 = root.getChild("core").getChild("sac_1");
		this.sac_2 = root.getChild("core").getChild("sac_2");
		this.sac_3 = root.getChild("core").getChild("sac_3");
		this.sac_4 = root.getChild("core").getChild("sac_4");
		this.sac_5 = root.getChild("core").getChild("sac_5");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition core = partdefinition.addOrReplaceChild("core", CubeListBuilder.create().texOffs(0, 0).addBox(-3F, -3F, -3F, 6F, 6F, 6F).texOffs(36, 12).addBox(-0.8F, -4.6F, -0.5F, 1.6F, 1.4F, 1F).texOffs(42, 12).addBox(2.8F, 1.5F, 1F, 1.5F, 1.2F, 1F), PartPose.offset(0F, 20F, 0F));
		PartDefinition sac_0 = core.addOrReplaceChild("sac_0", CubeListBuilder.create().texOffs(24, 0).addBox(-3.8F, -2F, -1.5F, 1.2F, 3.5F, 3F), PartPose.offset(0F, 0F, 0F));
		PartDefinition sac_1 = core.addOrReplaceChild("sac_1", CubeListBuilder.create().texOffs(34, 0).addBox(2.6F, -1.2F, -2F, 1.3F, 3F, 3.4F), PartPose.offset(0F, 0F, 0F));
		PartDefinition sac_2 = core.addOrReplaceChild("sac_2", CubeListBuilder.create().texOffs(46, 0).addBox(-1.2F, -3.8F, -2F, 3F, 1.2F, 3.2F), PartPose.offset(0F, 0F, 0F));
		PartDefinition sac_3 = core.addOrReplaceChild("sac_3", CubeListBuilder.create().texOffs(10, 12).addBox(-2F, 2.6F, -1F, 3.4F, 1.3F, 3F), PartPose.offset(0F, 0F, 0F));
		PartDefinition sac_4 = core.addOrReplaceChild("sac_4", CubeListBuilder.create().texOffs(24, 12).addBox(-1.6F, -1.6F, -3.8F, 3.2F, 3F, 1.2F), PartPose.offset(0F, 0F, 0F));
		PartDefinition sac_5 = core.addOrReplaceChild("sac_5", CubeListBuilder.create().texOffs(0, 12).addBox(-1F, -2F, 2.6F, 2.5F, 3.4F, 1.3F), PartPose.offset(0F, 0F, 0F));

		return LayerDefinition.create(meshdefinition, 64, 64);
	}

	@Override
	public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
		this.root().getAllParts().forEach(ModelPart::resetPose);
		for (int i = 0; i < 6; i++) {
			ModelPart sac = core.getChild("sac_" + i);
			float p = 1.0F + Mth.sin(age * 0.6F + i * 1.3F) * 0.12F;
			sac.xScale = p;
			sac.yScale = p;
			sac.zScale = p;
		}
		core.yRot = age * 0.35F;
		core.xRot = age * 0.21F;
	}

	@Override
	public ModelPart root() {
		return root;
	}
}
