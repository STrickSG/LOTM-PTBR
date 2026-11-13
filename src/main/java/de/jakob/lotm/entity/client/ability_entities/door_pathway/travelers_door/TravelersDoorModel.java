package de.jakob.lotm.entity.client.ability_entities.door_pathway.travelers_door;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

public class TravelersDoorModel<T extends Entity> extends EntityModel<T> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "travelers_door"), "main");

	public static final int OPEN_START = 7;
	public static final int OPEN_END = 22;

	private final ModelPart root;
	public final ModelPart frame;
	public final ModelPart leaf;

	public TravelersDoorModel(ModelPart root) {
		this.root = root;
		this.frame = root.getChild("frame");
		this.leaf = root.getChild("leaf");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition frame = partdefinition.addOrReplaceChild("frame", CubeListBuilder.create().texOffs(0, 61).addBox(-18F, -2F, -5F, 36F, 2F, 10F).texOffs(16, 84).addBox(-16F, -3F, -4F, 32F, 1F, 8F).texOffs(0, 0).addBox(-16F, -28F, -3F, 4F, 25F, 6F).texOffs(92, 61).addBox(-17F, -6F, -4F, 5F, 3F, 8F).texOffs(0, 73).addBox(-17F, -31F, -4F, 5F, 3F, 8F).texOffs(96, 0).addBox(-15F, -26F, -3.5F, 2F, 18F, 1F).texOffs(20, 0).addBox(12F, -28F, -3F, 4F, 25F, 6F).texOffs(26, 73).addBox(12F, -6F, -4F, 5F, 3F, 8F).texOffs(52, 73).addBox(12F, -31F, -4F, 5F, 3F, 8F).texOffs(102, 0).addBox(13F, -26F, -3.5F, 2F, 18F, 1F).texOffs(0, 31).addBox(-3F, -46F, -4F, 6F, 7F, 8F).texOffs(0, 94).addBox(-1.5F, -45F, -4.5F, 3F, 5F, 1F).texOffs(8, 94).addBox(-2F, -50F, -1F, 4F, 4F, 2F), PartPose.offset(0F, 0F, 0F));
		PartDefinition ring_0 = frame.addOrReplaceChild("ring_0", CubeListBuilder.create().texOffs(28, 31).addBox(-16F, -4.5F, -3F, 4F, 9F, 6F).texOffs(78, 73).addBox(-12.5F, -4.5F, -3.5F, 1F, 9F, 1F), PartPose.offsetAndRotation(0F, -28F, 0F, 0F, 0F, 0.2244F));
		PartDefinition ring_1 = frame.addOrReplaceChild("ring_1", CubeListBuilder.create().texOffs(48, 31).addBox(-16F, -4.5F, -3F, 4F, 9F, 6F).texOffs(82, 73).addBox(-12.5F, -4.5F, -3.5F, 1F, 9F, 1F), PartPose.offsetAndRotation(0F, -28F, 0F, 0F, 0F, 0.6732F));
		PartDefinition ring_2 = frame.addOrReplaceChild("ring_2", CubeListBuilder.create().texOffs(68, 31).addBox(-16F, -4.5F, -3F, 4F, 9F, 6F).texOffs(86, 73).addBox(-12.5F, -4.5F, -3.5F, 1F, 9F, 1F), PartPose.offsetAndRotation(0F, -28F, 0F, 0F, 0F, 1.122F));
		PartDefinition ring_3 = frame.addOrReplaceChild("ring_3", CubeListBuilder.create().texOffs(88, 31).addBox(-16F, -4.5F, -3F, 4F, 9F, 6F).texOffs(90, 73).addBox(-12.5F, -4.5F, -3.5F, 1F, 9F, 1F), PartPose.offsetAndRotation(0F, -28F, 0F, 0F, 0F, 1.5708F));
		PartDefinition ring_4 = frame.addOrReplaceChild("ring_4", CubeListBuilder.create().texOffs(108, 31).addBox(-16F, -4.5F, -3F, 4F, 9F, 6F).texOffs(94, 73).addBox(-12.5F, -4.5F, -3.5F, 1F, 9F, 1F), PartPose.offsetAndRotation(0F, -28F, 0F, 0F, 0F, 2.0196F));
		PartDefinition ring_5 = frame.addOrReplaceChild("ring_5", CubeListBuilder.create().texOffs(0, 46).addBox(-16F, -4.5F, -3F, 4F, 9F, 6F).texOffs(98, 73).addBox(-12.5F, -4.5F, -3.5F, 1F, 9F, 1F), PartPose.offsetAndRotation(0F, -28F, 0F, 0F, 0F, 2.4684F));
		PartDefinition ring_6 = frame.addOrReplaceChild("ring_6", CubeListBuilder.create().texOffs(20, 46).addBox(-16F, -4.5F, -3F, 4F, 9F, 6F).texOffs(102, 73).addBox(-12.5F, -4.5F, -3.5F, 1F, 9F, 1F), PartPose.offsetAndRotation(0F, -28F, 0F, 0F, 0F, 2.9172F));
		PartDefinition leaf = partdefinition.addOrReplaceChild("leaf", CubeListBuilder.create().texOffs(40, 0).addBox(0F, -28F, -1F, 24F, 25F, 2F).texOffs(20, 94).addBox(0.5F, -31F, -1F, 23F, 3F, 2F).texOffs(70, 94).addBox(1.5F, -34F, -1F, 21F, 3F, 2F).texOffs(0, 100).addBox(4F, -37F, -1F, 16F, 3F, 2F).texOffs(36, 100).addBox(10F, -40F, -1F, 4F, 3F, 2F).texOffs(106, 73).addBox(3F, -25F, -1.6F, 7F, 9F, 1F).texOffs(0, 84).addBox(14F, -25F, -1.6F, 7F, 9F, 1F).texOffs(96, 84).addBox(3F, -13F, -1.6F, 7F, 8F, 1F).texOffs(112, 84).addBox(14F, -13F, -1.6F, 7F, 8F, 1F).texOffs(92, 0).addBox(0.5F, -27F, -1.8F, 1F, 23F, 1F).texOffs(48, 100).addBox(19F, -16F, -2.5F, 2F, 3F, 2F).texOffs(56, 100).addBox(5.5F, -20.5F, -2F, 1F, 1F, 1F).texOffs(60, 100).addBox(16.5F, -20.5F, -2F, 1F, 1F, 1F).texOffs(64, 100).addBox(5.5F, -9.5F, -2F, 1F, 1F, 1F).texOffs(68, 100).addBox(16.5F, -9.5F, -2F, 1F, 1F, 1F).texOffs(72, 100).addBox(11.5F, -33.5F, -2F, 1F, 1F, 1F), PartPose.offset(-12F, 0F, 0F));

		return LayerDefinition.create(meshdefinition, 128, 128);
	}

	private static float phase(float age, float start, float end) {
		return Mth.clamp((age - start) / (end - start), 0, 1);
	}

	private static float easeOutBack(float t) {
		float c1 = 1.4F, c3 = c1 + 1;
		return 1 + c3 * (float) Math.pow(t - 1, 3) + c1 * (float) Math.pow(t - 1, 2);
	}

	public static float openness(float age) {
		return easeOutBack(phase(age, OPEN_START, OPEN_END));
	}

	public static float materialise(float age) {
		return easeOutBack(phase(age, 0, 8));
	}

	@Override
	public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
		setupAnim(age);
	}

	public void setupAnim(float age) {
		leaf.yRot = Mth.DEG_TO_RAD * 108 * openness(age) + (age > OPEN_END ? 0.02F * Mth.sin(age * 0.07F) : 0);
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
		root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
	}
}
