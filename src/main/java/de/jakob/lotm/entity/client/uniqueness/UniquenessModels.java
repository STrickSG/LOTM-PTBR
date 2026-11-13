package de.jakob.lotm.entity.client.uniqueness;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

public final class UniquenessModels {
	public static final Map<String, ModelLayerLocation> LAYERS = new HashMap<>();

	static {
		LAYERS.put("fool", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_fool"), "main"));
		LAYERS.put("door", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_door"), "main"));
		LAYERS.put("error", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_error"), "main"));
		LAYERS.put("visionary", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_visionary"), "main"));
		LAYERS.put("hanged_man", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_hanged_man"), "main"));
		LAYERS.put("sun", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_sun"), "main"));
		LAYERS.put("tyrant", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_tyrant"), "main"));
		LAYERS.put("white_tower", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_white_tower"), "main"));
		LAYERS.put("darkness", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_darkness"), "main"));
		LAYERS.put("death", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_death"), "main"));
		LAYERS.put("twilight_giant", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_twilight_giant"), "main"));
		LAYERS.put("demoness", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_demoness"), "main"));
		LAYERS.put("red_priest", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_red_priest"), "main"));
		LAYERS.put("hermit", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_hermit"), "main"));
		LAYERS.put("paragon", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_paragon"), "main"));
		LAYERS.put("wheel_of_fortune", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_wheel_of_fortune"), "main"));
		LAYERS.put("mother", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_mother"), "main"));
		LAYERS.put("abyss", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_abyss"), "main"));
		LAYERS.put("black_emperor", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_black_emperor"), "main"));
		LAYERS.put("justiciar", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_justiciar"), "main"));
	}

	private UniquenessModels() {
	}

	public static void registerLayers(BiConsumer<ModelLayerLocation, Supplier<LayerDefinition>> register) {
		register.accept(LAYERS.get("fool"), UniquenessModels::fool);
		register.accept(LAYERS.get("door"), UniquenessModels::door);
		register.accept(LAYERS.get("error"), UniquenessModels::error);
		register.accept(LAYERS.get("visionary"), UniquenessModels::visionary);
		register.accept(LAYERS.get("hanged_man"), UniquenessModels::hanged_man);
		register.accept(LAYERS.get("sun"), UniquenessModels::sun);
		register.accept(LAYERS.get("tyrant"), UniquenessModels::tyrant);
		register.accept(LAYERS.get("white_tower"), UniquenessModels::white_tower);
		register.accept(LAYERS.get("darkness"), UniquenessModels::darkness);
		register.accept(LAYERS.get("death"), UniquenessModels::death);
		register.accept(LAYERS.get("twilight_giant"), UniquenessModels::twilight_giant);
		register.accept(LAYERS.get("demoness"), UniquenessModels::demoness);
		register.accept(LAYERS.get("red_priest"), UniquenessModels::red_priest);
		register.accept(LAYERS.get("hermit"), UniquenessModels::hermit);
		register.accept(LAYERS.get("paragon"), UniquenessModels::paragon);
		register.accept(LAYERS.get("wheel_of_fortune"), UniquenessModels::wheel_of_fortune);
		register.accept(LAYERS.get("mother"), UniquenessModels::mother);
		register.accept(LAYERS.get("abyss"), UniquenessModels::abyss);
		register.accept(LAYERS.get("black_emperor"), UniquenessModels::black_emperor);
		register.accept(LAYERS.get("justiciar"), UniquenessModels::justiciar);
	}

	public static Map<String, ModelPart> parts(String pathway, ModelPart root) {
		Map<String, ModelPart> parts = new HashMap<>();
		switch (pathway) {
			case "fool" -> {
				parts.put("mask", root.getChild("mask"));
			}
			case "door" -> {
				parts.put("pair", root.getChild("pair"));
				parts.put("eye_l", root.getChild("pair").getChild("eye_l"));
				parts.put("eye_r", root.getChild("pair").getChild("eye_r"));
				parts.put("motes", root.getChild("motes"));
			}
			case "error" -> {
				parts.put("monocle", root.getChild("monocle"));
				parts.put("lens", root.getChild("monocle").getChild("lens"));
			}
			case "visionary" -> {
				parts.put("brain", root.getChild("brain"));
				parts.put("mind", root.getChild("mind"));
				parts.put("spark_0", root.getChild("mind").getChild("spark_0"));
				parts.put("spark_1", root.getChild("mind").getChild("spark_1"));
				parts.put("spark_2", root.getChild("mind").getChild("spark_2"));
				parts.put("spark_3", root.getChild("mind").getChild("spark_3"));
				parts.put("spark_4", root.getChild("mind").getChild("spark_4"));
				parts.put("spark_5", root.getChild("mind").getChild("spark_5"));
				parts.put("spark_6", root.getChild("mind").getChild("spark_6"));
				parts.put("spark_7", root.getChild("mind").getChild("spark_7"));
			}
			case "hanged_man" -> {
				parts.put("shadow", root.getChild("shadow"));
				parts.put("blob_0", root.getChild("shadow").getChild("blob_0"));
				parts.put("blob_1", root.getChild("shadow").getChild("blob_1"));
				parts.put("blob_2", root.getChild("shadow").getChild("blob_2"));
				parts.put("blob_3", root.getChild("shadow").getChild("blob_3"));
				parts.put("blob_4", root.getChild("shadow").getChild("blob_4"));
				parts.put("tendril_0", root.getChild("shadow").getChild("tendril_0"));
				parts.put("tendril_1", root.getChild("shadow").getChild("tendril_1"));
				parts.put("tendril_2", root.getChild("shadow").getChild("tendril_2"));
				parts.put("tendril_3", root.getChild("shadow").getChild("tendril_3"));
				parts.put("tendril_4", root.getChild("shadow").getChild("tendril_4"));
				parts.put("tendril_5", root.getChild("shadow").getChild("tendril_5"));
			}
			case "sun" -> {
				parts.put("sun", root.getChild("sun"));
				parts.put("corona", root.getChild("corona"));
				parts.put("ray_0_0", root.getChild("corona").getChild("ray_0_0"));
				parts.put("ray_0_1", root.getChild("corona").getChild("ray_0_1"));
				parts.put("ray_0_2", root.getChild("corona").getChild("ray_0_2"));
				parts.put("ray_0_3", root.getChild("corona").getChild("ray_0_3"));
				parts.put("ray_0_4", root.getChild("corona").getChild("ray_0_4"));
				parts.put("ray_0_5", root.getChild("corona").getChild("ray_0_5"));
				parts.put("ray_0_6", root.getChild("corona").getChild("ray_0_6"));
				parts.put("ray_0_7", root.getChild("corona").getChild("ray_0_7"));
				parts.put("ray_1_0", root.getChild("corona").getChild("ray_1_0"));
				parts.put("ray_1_1", root.getChild("corona").getChild("ray_1_1"));
				parts.put("ray_1_2", root.getChild("corona").getChild("ray_1_2"));
				parts.put("ray_1_3", root.getChild("corona").getChild("ray_1_3"));
				parts.put("ray_1_4", root.getChild("corona").getChild("ray_1_4"));
				parts.put("ray_1_5", root.getChild("corona").getChild("ray_1_5"));
				parts.put("ray_1_6", root.getChild("corona").getChild("ray_1_6"));
				parts.put("ray_1_7", root.getChild("corona").getChild("ray_1_7"));
				parts.put("ray_2_0", root.getChild("corona").getChild("ray_2_0"));
				parts.put("ray_2_1", root.getChild("corona").getChild("ray_2_1"));
				parts.put("ray_2_2", root.getChild("corona").getChild("ray_2_2"));
				parts.put("ray_2_3", root.getChild("corona").getChild("ray_2_3"));
				parts.put("ray_2_4", root.getChild("corona").getChild("ray_2_4"));
				parts.put("ray_2_5", root.getChild("corona").getChild("ray_2_5"));
				parts.put("ray_2_6", root.getChild("corona").getChild("ray_2_6"));
				parts.put("ray_2_7", root.getChild("corona").getChild("ray_2_7"));
				parts.put("prominence", root.getChild("prominence"));
			}
			case "tyrant" -> {
				parts.put("cloud_0", root.getChild("cloud_0"));
				parts.put("cloud_1", root.getChild("cloud_1"));
				parts.put("cloud_2", root.getChild("cloud_2"));
				parts.put("cloud_3", root.getChild("cloud_3"));
				parts.put("cloud_4", root.getChild("cloud_4"));
				parts.put("eye_wall", root.getChild("eye_wall"));
				parts.put("bolt_0", root.getChild("bolt_0"));
				parts.put("bolt_1", root.getChild("bolt_1"));
				parts.put("bolt_2", root.getChild("bolt_2"));
				parts.put("rain_0", root.getChild("rain_0"));
				parts.put("rain_1", root.getChild("rain_1"));
				parts.put("rain_2", root.getChild("rain_2"));
				parts.put("rain_3", root.getChild("rain_3"));
				parts.put("rain_4", root.getChild("rain_4"));
				parts.put("rain_5", root.getChild("rain_5"));
			}
			case "white_tower" -> {
				parts.put("floor_0", root.getChild("floor_0"));
				parts.put("floor_1", root.getChild("floor_1"));
				parts.put("floor_2", root.getChild("floor_2"));
				parts.put("floor_3", root.getChild("floor_3"));
				parts.put("floor_4", root.getChild("floor_4"));
				parts.put("floor_5", root.getChild("floor_5"));
				parts.put("page_0", root.getChild("page_0"));
				parts.put("page_1", root.getChild("page_1"));
				parts.put("page_2", root.getChild("page_2"));
				parts.put("page_3", root.getChild("page_3"));
			}
			case "darkness" -> {
				parts.put("scythe", root.getChild("scythe"));
			}
			case "death" -> {
				parts.put("book", root.getChild("book"));
				parts.put("cover_l", root.getChild("book").getChild("cover_l"));
				parts.put("cover_r", root.getChild("book").getChild("cover_r"));
				parts.put("serpents", root.getChild("serpents"));
			}
			case "twilight_giant" -> {
				parts.put("sword", root.getChild("sword"));
			}
			case "demoness" -> {
				parts.put("statue", root.getChild("statue"));
				parts.put("arm_l", root.getChild("statue").getChild("arm_l"));
				parts.put("arm_r", root.getChild("statue").getChild("arm_r"));
				parts.put("head", root.getChild("statue").getChild("head"));
			}
			case "red_priest" -> {
				parts.put("banner", root.getChild("banner"));
				parts.put("cloth_0", root.getChild("banner").getChild("cloth_0"));
				parts.put("cloth_1", root.getChild("banner").getChild("cloth_0").getChild("cloth_1"));
				parts.put("cloth_2", root.getChild("banner").getChild("cloth_0").getChild("cloth_1").getChild("cloth_2"));
				parts.put("cloth_3", root.getChild("banner").getChild("cloth_0").getChild("cloth_1").getChild("cloth_2").getChild("cloth_3"));
				parts.put("cloth_4", root.getChild("banner").getChild("cloth_0").getChild("cloth_1").getChild("cloth_2").getChild("cloth_3").getChild("cloth_4"));
			}
			case "hermit" -> {
				parts.put("eye", root.getChild("eye"));
				parts.put("gaze", root.getChild("eye").getChild("gaze"));
				parts.put("lid_top", root.getChild("eye").getChild("lid_top"));
				parts.put("lid_bottom", root.getChild("eye").getChild("lid_bottom"));
			}
			case "paragon" -> {
				parts.put("core", root.getChild("core"));
				parts.put("orbit_0", root.getChild("orbit_0"));
				parts.put("orbit_1", root.getChild("orbit_1"));
				parts.put("orbit_2", root.getChild("orbit_2"));
			}
			case "wheel_of_fortune" -> {
				parts.put("die", root.getChild("die"));
			}
			case "mother" -> {
				parts.put("soil", root.getChild("soil"));
				parts.put("tree", root.getChild("soil").getChild("tree"));
				parts.put("grass_0", root.getChild("soil").getChild("grass_0"));
				parts.put("grass_1", root.getChild("soil").getChild("grass_1"));
				parts.put("grass_2", root.getChild("soil").getChild("grass_2"));
				parts.put("grass_3", root.getChild("soil").getChild("grass_3"));
				parts.put("grain_0", root.getChild("soil").getChild("grain_0"));
				parts.put("grain_1", root.getChild("soil").getChild("grain_1"));
				parts.put("mushroom_0", root.getChild("soil").getChild("mushroom_0"));
				parts.put("mushroom_1", root.getChild("soil").getChild("mushroom_1"));
				parts.put("organ_0", root.getChild("soil").getChild("organ_0"));
				parts.put("organ_1", root.getChild("soil").getChild("organ_1"));
				parts.put("organ_2", root.getChild("soil").getChild("organ_2"));
			}
			case "abyss" -> {
				parts.put("layer_0", root.getChild("layer_0"));
				parts.put("layer_1", root.getChild("layer_1"));
				parts.put("layer_2", root.getChild("layer_2"));
				parts.put("layer_3", root.getChild("layer_3"));
				parts.put("layer_4", root.getChild("layer_4"));
				parts.put("layer_5", root.getChild("layer_5"));
				parts.put("layer_6", root.getChild("layer_6"));
				parts.put("layer_7", root.getChild("layer_7"));
			}
			case "black_emperor" -> {
				parts.put("crown", root.getChild("crown"));
				parts.put("gem_0", root.getChild("crown").getChild("gem_0"));
				parts.put("gem_1", root.getChild("crown").getChild("gem_1"));
				parts.put("gem_2", root.getChild("crown").getChild("gem_2"));
				parts.put("gem_3", root.getChild("crown").getChild("gem_3"));
				parts.put("gem_4", root.getChild("crown").getChild("gem_4"));
				parts.put("gem_5", root.getChild("crown").getChild("gem_5"));
				parts.put("gem_6", root.getChild("crown").getChild("gem_6"));
			}
			case "justiciar" -> {
				parts.put("book", root.getChild("book"));
				parts.put("cover_l", root.getChild("book").getChild("cover_l"));
				parts.put("cover_r", root.getChild("book").getChild("cover_r"));
			}
			default -> {
			}
		}
		return parts;
	}

	public static LayerDefinition fool() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition mask = partdefinition.addOrReplaceChild("mask", CubeListBuilder.create().texOffs(52, 0).addBox(-3.5F, -6.5F, -0.75F, 7F, 2F, 1.5F).texOffs(70, 0).addBox(-4.5F, -4.5F, -0.75F, 2F, 2F, 1.5F).texOffs(78, 0).addBox(2.5F, -4.5F, -0.75F, 2F, 2F, 1.5F).texOffs(86, 0).addBox(-0.8F, -4.5F, -0.75F, 1.6F, 2F, 1.5F).texOffs(12, 0).addBox(-4.5F, -2.5F, -0.75F, 9F, 3F, 1.5F).texOffs(94, 0).addBox(-0.8F, -3F, -1.5F, 1.6F, 3F, 1F).texOffs(34, 0).addBox(-3.5F, 0.5F, -0.75F, 7F, 3F, 1.5F).texOffs(100, 0).addBox(-2F, 3.5F, -0.75F, 4F, 1.4F, 1.5F).texOffs(0, 8).addBox(-1.5F, 1.3F, -1.1F, 3F, 0.6F, 0.6F).texOffs(0, 0).addBox(-4.9F, -5F, -0.3F, 0.6F, 6F, 1.2F).texOffs(6, 0).addBox(4.3F, -5F, -0.3F, 0.6F, 6F, 1.2F).texOffs(8, 8).addBox(-1.5F, -7.7F, -1.1F, 3F, 1F, 0.6F).texOffs(16, 8).addBox(-0.5F, -7.7F, -1.4F, 1F, 1F, 0.6F).texOffs(112, 0).addBox(-1.8F, -9.2F, -1.1F, 0.6F, 1.2F, 0.6F).texOffs(116, 0).addBox(-0.3F, -9.5F, -1.1F, 0.6F, 1.8F, 0.6F).texOffs(120, 0).addBox(1.2F, -9.2F, -1.1F, 0.6F, 1.2F, 0.6F), PartPose.offset(0F, 0F, 0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition door() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition pair = partdefinition.addOrReplaceChild("pair", CubeListBuilder.create(), PartPose.offset(0F, 0F, 0F));
		PartDefinition eye_l = pair.addOrReplaceChild("eye_l", CubeListBuilder.create().texOffs(84, 0).addBox(-2.8F, -2.016F, -2.016F, 5.6F, 4.032F, 4.032F).texOffs(0, 0).addBox(-2.016F, -2.8F, -2.016F, 4.032F, 5.6F, 4.032F).texOffs(20, 0).addBox(-2.016F, -2.016F, -2.8F, 4.032F, 4.032F, 5.6F).texOffs(0, 11).addBox(-1.3F, -1.3F, -2.9F, 2.6F, 2.6F, 0.6F).texOffs(16, 11).addBox(-0.5F, -0.5F, -3.1F, 1F, 1F, 0.4F).texOffs(20, 11).addBox(1.35F, -2.05F, -1.65F, 0.5F, 0.5F, 0.5F).texOffs(24, 11).addBox(-2.15F, 0.95F, -1.05F, 0.5F, 0.5F, 0.5F).texOffs(28, 11).addBox(0.35F, 1.95F, -0.45F, 0.5F, 0.5F, 0.5F).texOffs(32, 11).addBox(-1.45F, -2.35F, 0.15F, 0.5F, 0.5F, 0.5F), PartPose.offset(-3.6F, 0F, 0F));
		PartDefinition eye_r = pair.addOrReplaceChild("eye_r", CubeListBuilder.create().texOffs(106, 0).addBox(-2.8F, -2.016F, -2.016F, 5.6F, 4.032F, 4.032F).texOffs(42, 0).addBox(-2.016F, -2.8F, -2.016F, 4.032F, 5.6F, 4.032F).texOffs(62, 0).addBox(-2.016F, -2.016F, -2.8F, 4.032F, 4.032F, 5.6F).texOffs(8, 11).addBox(-1.3F, -1.3F, -2.9F, 2.6F, 2.6F, 0.6F).texOffs(36, 11).addBox(-0.5F, -0.5F, -3.1F, 1F, 1F, 0.4F).texOffs(40, 11).addBox(1.35F, -2.05F, -1.65F, 0.5F, 0.5F, 0.5F).texOffs(44, 11).addBox(-2.15F, 0.95F, -1.05F, 0.5F, 0.5F, 0.5F).texOffs(48, 11).addBox(0.35F, 1.95F, -0.45F, 0.5F, 0.5F, 0.5F).texOffs(52, 11).addBox(-1.45F, -2.35F, 0.15F, 0.5F, 0.5F, 0.5F), PartPose.offset(3.6F, 0F, 0F));
		PartDefinition motes = partdefinition.addOrReplaceChild("motes", CubeListBuilder.create(), PartPose.offset(0F, 0F, 0F));
		PartDefinition motes_0 = motes.addOrReplaceChild("motes_0", CubeListBuilder.create().texOffs(56, 11).addBox(6.25F, -0.25F, -0.25F, 0.5F, 0.5F, 0.5F), PartPose.offset(0F, 0F, 0F));
		PartDefinition motes_1 = motes.addOrReplaceChild("motes_1", CubeListBuilder.create().texOffs(60, 11).addBox(6.25F, -0.25F, -0.25F, 0.5F, 0.5F, 0.5F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.7854F, 0F));
		PartDefinition motes_2 = motes.addOrReplaceChild("motes_2", CubeListBuilder.create().texOffs(64, 11).addBox(6.25F, -0.25F, -0.25F, 0.5F, 0.5F, 0.5F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.5708F, 0F));
		PartDefinition motes_3 = motes.addOrReplaceChild("motes_3", CubeListBuilder.create().texOffs(68, 11).addBox(6.25F, -0.25F, -0.25F, 0.5F, 0.5F, 0.5F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 2.3562F, 0F));
		PartDefinition motes_4 = motes.addOrReplaceChild("motes_4", CubeListBuilder.create().texOffs(72, 11).addBox(6.25F, -0.25F, -0.25F, 0.5F, 0.5F, 0.5F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 3.1416F, 0F));
		PartDefinition motes_5 = motes.addOrReplaceChild("motes_5", CubeListBuilder.create().texOffs(76, 11).addBox(6.25F, -0.25F, -0.25F, 0.5F, 0.5F, 0.5F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 3.927F, 0F));
		PartDefinition motes_6 = motes.addOrReplaceChild("motes_6", CubeListBuilder.create().texOffs(80, 11).addBox(6.25F, -0.25F, -0.25F, 0.5F, 0.5F, 0.5F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.7124F, 0F));
		PartDefinition motes_7 = motes.addOrReplaceChild("motes_7", CubeListBuilder.create().texOffs(84, 11).addBox(6.25F, -0.25F, -0.25F, 0.5F, 0.5F, 0.5F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 5.4978F, 0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition error() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition monocle = partdefinition.addOrReplaceChild("monocle", CubeListBuilder.create().texOffs(48, 8).addBox(-0.3F, 0.25F, -0.3F, 0.6F, 0.7F, 0.6F).texOffs(52, 8).addBox(-0.3F, 1F, -0.3F, 0.6F, 0.7F, 0.6F).texOffs(56, 8).addBox(-0.3F, 1.75F, -0.3F, 0.6F, 0.7F, 0.6F).texOffs(60, 8).addBox(-0.3F, 2.5F, -0.3F, 0.6F, 0.7F, 0.6F).texOffs(40, 0).addBox(-0.7F, -1.1F, -0.7F, 1.4F, 1.2F, 1.4F), PartPose.offset(0F, -6F, 0F));
		PartDefinition lens_ring = monocle.addOrReplaceChild("lens_ring", CubeListBuilder.create(), PartPose.offset(0F, 7F, 0F));
		PartDefinition lens_ring_0 = lens_ring.addOrReplaceChild("lens_ring_0", CubeListBuilder.create().texOffs(48, 0).addBox(3.6F, -0.95F, -0.7F, 1.2F, 1.9F, 1.4F), PartPose.offset(0F, 0F, 0F));
		PartDefinition lens_ring_1 = lens_ring.addOrReplaceChild("lens_ring_1", CubeListBuilder.create().texOffs(56, 0).addBox(3.6F, -0.95F, -0.7F, 1.2F, 1.9F, 1.4F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.3927F));
		PartDefinition lens_ring_2 = lens_ring.addOrReplaceChild("lens_ring_2", CubeListBuilder.create().texOffs(64, 0).addBox(3.6F, -0.95F, -0.7F, 1.2F, 1.9F, 1.4F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.7854F));
		PartDefinition lens_ring_3 = lens_ring.addOrReplaceChild("lens_ring_3", CubeListBuilder.create().texOffs(72, 0).addBox(3.6F, -0.95F, -0.7F, 1.2F, 1.9F, 1.4F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 1.1781F));
		PartDefinition lens_ring_4 = lens_ring.addOrReplaceChild("lens_ring_4", CubeListBuilder.create().texOffs(80, 0).addBox(3.6F, -0.95F, -0.7F, 1.2F, 1.9F, 1.4F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 1.5708F));
		PartDefinition lens_ring_5 = lens_ring.addOrReplaceChild("lens_ring_5", CubeListBuilder.create().texOffs(88, 0).addBox(3.6F, -0.95F, -0.7F, 1.2F, 1.9F, 1.4F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 1.9635F));
		PartDefinition lens_ring_6 = lens_ring.addOrReplaceChild("lens_ring_6", CubeListBuilder.create().texOffs(96, 0).addBox(3.6F, -0.95F, -0.7F, 1.2F, 1.9F, 1.4F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 2.3562F));
		PartDefinition lens_ring_7 = lens_ring.addOrReplaceChild("lens_ring_7", CubeListBuilder.create().texOffs(104, 0).addBox(3.6F, -0.95F, -0.7F, 1.2F, 1.9F, 1.4F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 2.7489F));
		PartDefinition lens_ring_8 = lens_ring.addOrReplaceChild("lens_ring_8", CubeListBuilder.create().texOffs(112, 0).addBox(3.6F, -0.95F, -0.7F, 1.2F, 1.9F, 1.4F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 3.1416F));
		PartDefinition lens_ring_9 = lens_ring.addOrReplaceChild("lens_ring_9", CubeListBuilder.create().texOffs(120, 0).addBox(3.6F, -0.95F, -0.7F, 1.2F, 1.9F, 1.4F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 3.5343F));
		PartDefinition lens_ring_10 = lens_ring.addOrReplaceChild("lens_ring_10", CubeListBuilder.create().texOffs(0, 8).addBox(3.6F, -0.95F, -0.7F, 1.2F, 1.9F, 1.4F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 3.927F));
		PartDefinition lens_ring_11 = lens_ring.addOrReplaceChild("lens_ring_11", CubeListBuilder.create().texOffs(8, 8).addBox(3.6F, -0.95F, -0.7F, 1.2F, 1.9F, 1.4F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 4.3197F));
		PartDefinition lens_ring_12 = lens_ring.addOrReplaceChild("lens_ring_12", CubeListBuilder.create().texOffs(16, 8).addBox(3.6F, -0.95F, -0.7F, 1.2F, 1.9F, 1.4F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 4.7124F));
		PartDefinition lens_ring_13 = lens_ring.addOrReplaceChild("lens_ring_13", CubeListBuilder.create().texOffs(24, 8).addBox(3.6F, -0.95F, -0.7F, 1.2F, 1.9F, 1.4F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 5.1051F));
		PartDefinition lens_ring_14 = lens_ring.addOrReplaceChild("lens_ring_14", CubeListBuilder.create().texOffs(32, 8).addBox(3.6F, -0.95F, -0.7F, 1.2F, 1.9F, 1.4F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 5.4978F));
		PartDefinition lens_ring_15 = lens_ring.addOrReplaceChild("lens_ring_15", CubeListBuilder.create().texOffs(40, 8).addBox(3.6F, -0.95F, -0.7F, 1.2F, 1.9F, 1.4F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 5.8905F));
		PartDefinition lens = monocle.addOrReplaceChild("lens", CubeListBuilder.create().texOffs(10, 0).addBox(-3F, -3F, -0.25F, 6F, 6F, 0.5F).texOffs(24, 0).addBox(-3.5F, -2F, -0.25F, 7F, 4F, 0.5F).texOffs(0, 0).addBox(-2F, -3.5F, -0.25F, 4F, 7F, 0.5F).texOffs(64, 8).addBox(-2.25F, -1.75F, -0.55F, 1.5F, 0.5F, 0.3F), PartPose.offset(0F, 7F, 0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition visionary() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition brain = partdefinition.addOrReplaceChild("brain", CubeListBuilder.create().texOffs(104, 21).addBox(-5.4F, -2.804F, -2.304F, 6.4F, 4.608F, 4.608F).texOffs(16, 21).addBox(-4.504F, -3.7F, -2.304F, 4.608F, 6.4F, 4.608F).texOffs(36, 21).addBox(-4.504F, -2.804F, -3.2F, 4.608F, 4.608F, 6.4F).texOffs(64, 34).addBox(-1.5F, -3.8F, -3F, 0.6F, 0.8F, 4F).texOffs(74, 34).addBox(-2.7F, -3.8F, -2F, 0.6F, 0.8F, 4F).texOffs(84, 34).addBox(-3.9F, -3.8F, -1F, 0.6F, 0.8F, 4F).texOffs(0, 34).addBox(-1F, -2.804F, -2.304F, 6.4F, 4.608F, 4.608F).texOffs(60, 21).addBox(-0.104F, -3.7F, -2.304F, 4.608F, 6.4F, 4.608F).texOffs(80, 21).addBox(-0.104F, -2.804F, -3.2F, 4.608F, 4.608F, 6.4F).texOffs(94, 34).addBox(0.9F, -3.8F, -3F, 0.6F, 0.8F, 4F).texOffs(104, 34).addBox(2.1F, -3.8F, -2F, 0.6F, 0.8F, 4F).texOffs(114, 34).addBox(3.3F, -3.8F, -1F, 0.6F, 0.8F, 4F).texOffs(0, 21).addBox(-0.3F, -3.5F, -3.25F, 0.6F, 6F, 6.5F).texOffs(50, 34).addBox(-1.8F, 1.704F, -0.296F, 3.6F, 2.592F, 2.592F).texOffs(24, 34).addBox(-1.296F, 1.2F, -0.296F, 2.592F, 3.6F, 2.592F).texOffs(36, 34).addBox(-1.296F, 1.704F, -0.8F, 2.592F, 2.592F, 3.6F).texOffs(0, 44).addBox(-0.6F, 3.75F, 0.4F, 1.2F, 2.5F, 1.2F), PartPose.offset(0F, 0F, 0F));
		PartDefinition mind = partdefinition.addOrReplaceChild("mind", CubeListBuilder.create().texOffs(78, 0).addBox(-5.6F, -4.532F, -4.032F, 11.2F, 8.064F, 8.064F).texOffs(0, 0).addBox(-4.032F, -6.1F, -4.032F, 8.064F, 11.2F, 8.064F).texOffs(36, 0).addBox(-4.032F, -4.532F, -5.6F, 8.064F, 8.064F, 11.2F), PartPose.offset(0F, 0F, 0F));
		PartDefinition spark_0 = mind.addOrReplaceChild("spark_0", CubeListBuilder.create().texOffs(8, 44).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 0.6F), PartPose.offset(6F, -0.5F, 0F));
		PartDefinition spark_1 = mind.addOrReplaceChild("spark_1", CubeListBuilder.create().texOffs(12, 44).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 0.6F), PartPose.offset(4.2426F, 1.5F, 4.2426F));
		PartDefinition spark_2 = mind.addOrReplaceChild("spark_2", CubeListBuilder.create().texOffs(16, 44).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 0.6F), PartPose.offset(0F, -0.5F, 6F));
		PartDefinition spark_3 = mind.addOrReplaceChild("spark_3", CubeListBuilder.create().texOffs(20, 44).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 0.6F), PartPose.offset(-4.2426F, -2.5F, 4.2426F));
		PartDefinition spark_4 = mind.addOrReplaceChild("spark_4", CubeListBuilder.create().texOffs(24, 44).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 0.6F), PartPose.offset(-6F, -0.5F, 0F));
		PartDefinition spark_5 = mind.addOrReplaceChild("spark_5", CubeListBuilder.create().texOffs(28, 44).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 0.6F), PartPose.offset(-4.2426F, 1.5F, -4.2426F));
		PartDefinition spark_6 = mind.addOrReplaceChild("spark_6", CubeListBuilder.create().texOffs(32, 44).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 0.6F), PartPose.offset(0F, -0.5F, -6F));
		PartDefinition spark_7 = mind.addOrReplaceChild("spark_7", CubeListBuilder.create().texOffs(36, 44).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 0.6F), PartPose.offset(4.2426F, -2.5F, -4.2426F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition hanged_man() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition shadow = partdefinition.addOrReplaceChild("shadow", CubeListBuilder.create().texOffs(60, 0).addBox(-4.2F, -3.024F, -3.024F, 8.4F, 6.048F, 6.048F).texOffs(0, 0).addBox(-3.024F, -4.2F, -3.024F, 6.048F, 8.4F, 6.048F).texOffs(28, 0).addBox(-3.024F, -3.024F, -4.2F, 6.048F, 6.048F, 8.4F).texOffs(88, 33).addBox(-1.5F, -1F, -4.2F, 0.6F, 0.4F, 0.4F).texOffs(92, 33).addBox(0.9F, -1F, -4.2F, 0.6F, 0.4F, 0.4F), PartPose.offset(0F, 0F, 0F));
		PartDefinition blob_0 = shadow.addOrReplaceChild("blob_0", CubeListBuilder.create().texOffs(102, 16).addBox(-2.4F, -1.728F, -1.728F, 4.8F, 3.456F, 3.456F).texOffs(0, 16).addBox(-1.728F, -2.4F, -1.728F, 3.456F, 4.8F, 3.456F).texOffs(16, 16).addBox(-1.728F, -1.728F, -2.4F, 3.456F, 3.456F, 4.8F), PartPose.offset(3F, -2F, 1F));
		PartDefinition blob_1 = shadow.addOrReplaceChild("blob_1", CubeListBuilder.create().texOffs(0, 25).addBox(-2.6F, -1.872F, -1.872F, 5.2F, 3.744F, 3.744F).texOffs(92, 0).addBox(-1.872F, -2.6F, -1.872F, 3.744F, 5.2F, 3.744F).texOffs(108, 0).addBox(-1.872F, -1.872F, -2.6F, 3.744F, 3.744F, 5.2F), PartPose.offset(-3F, -1.5F, -1F));
		PartDefinition blob_2 = shadow.addOrReplaceChild("blob_2", CubeListBuilder.create().texOffs(20, 25).addBox(-2.2F, -1.584F, -1.584F, 4.4F, 3.168F, 3.168F).texOffs(34, 16).addBox(-1.584F, -2.2F, -1.584F, 3.168F, 4.4F, 3.168F).texOffs(50, 16).addBox(-1.584F, -1.584F, -2.2F, 3.168F, 3.168F, 4.4F), PartPose.offset(1F, 3F, -2F));
		PartDefinition blob_3 = shadow.addOrReplaceChild("blob_3", CubeListBuilder.create().texOffs(82, 25).addBox(-2F, -1.44F, -1.44F, 4F, 2.88F, 2.88F).texOffs(56, 25).addBox(-1.44F, -2F, -1.44F, 2.88F, 4F, 2.88F).texOffs(68, 25).addBox(-1.44F, -1.44F, -2F, 2.88F, 2.88F, 4F), PartPose.offset(-2F, 2.5F, 2F));
		PartDefinition blob_4 = shadow.addOrReplaceChild("blob_4", CubeListBuilder.create().texOffs(38, 25).addBox(-2.2F, -1.584F, -1.584F, 4.4F, 3.168F, 3.168F).texOffs(68, 16).addBox(-1.584F, -2.2F, -1.584F, 3.168F, 4.4F, 3.168F).texOffs(84, 16).addBox(-1.584F, -1.584F, -2.2F, 3.168F, 3.168F, 4.4F), PartPose.offset(0F, -4F, 0F));
		PartDefinition tendril_0 = shadow.addOrReplaceChild("tendril_0", CubeListBuilder.create().texOffs(96, 25).addBox(-0.6F, 0.1F, -0.6F, 1.2F, 1.8F, 1.2F).texOffs(16, 33).addBox(-0.5F, 1.7F, -0.5F, 1F, 1.8F, 1F).texOffs(20, 33).addBox(-0.4F, 3.3F, -0.4F, 0.8F, 1.8F, 0.8F).texOffs(24, 33).addBox(-0.3F, 4.9F, -0.3F, 0.6F, 1.8F, 0.6F), PartPose.offset(3F, 3F, 0F));
		PartDefinition tendril_1 = shadow.addOrReplaceChild("tendril_1", CubeListBuilder.create().texOffs(104, 25).addBox(-0.6F, 0.1F, -0.6F, 1.2F, 1.8F, 1.2F).texOffs(28, 33).addBox(-0.5F, 1.7F, -0.5F, 1F, 1.8F, 1F).texOffs(32, 33).addBox(-0.4F, 3.3F, -0.4F, 0.8F, 1.8F, 0.8F).texOffs(36, 33).addBox(-0.3F, 4.9F, -0.3F, 0.6F, 1.8F, 0.6F), PartPose.offset(1.5F, 3F, 2.5981F));
		PartDefinition tendril_2 = shadow.addOrReplaceChild("tendril_2", CubeListBuilder.create().texOffs(112, 25).addBox(-0.6F, 0.1F, -0.6F, 1.2F, 1.8F, 1.2F).texOffs(40, 33).addBox(-0.5F, 1.7F, -0.5F, 1F, 1.8F, 1F).texOffs(44, 33).addBox(-0.4F, 3.3F, -0.4F, 0.8F, 1.8F, 0.8F).texOffs(48, 33).addBox(-0.3F, 4.9F, -0.3F, 0.6F, 1.8F, 0.6F), PartPose.offset(-1.5F, 3F, 2.5981F));
		PartDefinition tendril_3 = shadow.addOrReplaceChild("tendril_3", CubeListBuilder.create().texOffs(120, 25).addBox(-0.6F, 0.1F, -0.6F, 1.2F, 1.8F, 1.2F).texOffs(52, 33).addBox(-0.5F, 1.7F, -0.5F, 1F, 1.8F, 1F).texOffs(56, 33).addBox(-0.4F, 3.3F, -0.4F, 0.8F, 1.8F, 0.8F).texOffs(60, 33).addBox(-0.3F, 4.9F, -0.3F, 0.6F, 1.8F, 0.6F), PartPose.offset(-3F, 3F, 0F));
		PartDefinition tendril_4 = shadow.addOrReplaceChild("tendril_4", CubeListBuilder.create().texOffs(0, 33).addBox(-0.6F, 0.1F, -0.6F, 1.2F, 1.8F, 1.2F).texOffs(64, 33).addBox(-0.5F, 1.7F, -0.5F, 1F, 1.8F, 1F).texOffs(68, 33).addBox(-0.4F, 3.3F, -0.4F, 0.8F, 1.8F, 0.8F).texOffs(72, 33).addBox(-0.3F, 4.9F, -0.3F, 0.6F, 1.8F, 0.6F), PartPose.offset(-1.5F, 3F, -2.5981F));
		PartDefinition tendril_5 = shadow.addOrReplaceChild("tendril_5", CubeListBuilder.create().texOffs(8, 33).addBox(-0.6F, 0.1F, -0.6F, 1.2F, 1.8F, 1.2F).texOffs(76, 33).addBox(-0.5F, 1.7F, -0.5F, 1F, 1.8F, 1F).texOffs(80, 33).addBox(-0.4F, 3.3F, -0.4F, 0.8F, 1.8F, 0.8F).texOffs(84, 33).addBox(-0.3F, 4.9F, -0.3F, 0.6F, 1.8F, 0.6F), PartPose.offset(1.5F, 3F, -2.5981F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition sun() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition sun = partdefinition.addOrReplaceChild("sun", CubeListBuilder.create().texOffs(60, 0).addBox(-4.4F, -3.168F, -3.168F, 8.8F, 6.336F, 6.336F).texOffs(0, 0).addBox(-3.168F, -4.4F, -3.168F, 6.336F, 8.8F, 6.336F).texOffs(28, 0).addBox(-3.168F, -3.168F, -4.4F, 6.336F, 6.336F, 8.8F).texOffs(28, 16).addBox(-3.6F, -2.592F, -2.592F, 7.2F, 5.184F, 5.184F).texOffs(92, 0).addBox(-2.592F, -3.6F, -2.592F, 5.184F, 7.2F, 5.184F).texOffs(0, 16).addBox(-2.592F, -2.592F, -3.6F, 5.184F, 5.184F, 7.2F), PartPose.offset(0F, 0F, 0F));
		PartDefinition corona = partdefinition.addOrReplaceChild("corona", CubeListBuilder.create(), PartPose.offset(0F, 0F, 0F));
		PartDefinition ray_0_0 = corona.addOrReplaceChild("ray_0_0", CubeListBuilder.create().texOffs(116, 16).addBox(4.6F, -0.4F, -0.4F, 1.8F, 0.8F, 0.8F), PartPose.offset(0F, 0F, 0F));
		PartDefinition ray_0_1 = corona.addOrReplaceChild("ray_0_1", CubeListBuilder.create().texOffs(0, 30).addBox(4.6F, -0.4F, -0.4F, 2.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.7854F));
		PartDefinition ray_0_2 = corona.addOrReplaceChild("ray_0_2", CubeListBuilder.create().texOffs(8, 30).addBox(4.6F, -0.4F, -0.4F, 1.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 1.5708F));
		PartDefinition ray_0_3 = corona.addOrReplaceChild("ray_0_3", CubeListBuilder.create().texOffs(14, 30).addBox(4.6F, -0.4F, -0.4F, 2.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 2.3562F));
		PartDefinition ray_0_4 = corona.addOrReplaceChild("ray_0_4", CubeListBuilder.create().texOffs(22, 30).addBox(4.6F, -0.4F, -0.4F, 1.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 3.1416F));
		PartDefinition ray_0_5 = corona.addOrReplaceChild("ray_0_5", CubeListBuilder.create().texOffs(28, 30).addBox(4.6F, -0.4F, -0.4F, 2.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 3.927F));
		PartDefinition ray_0_6 = corona.addOrReplaceChild("ray_0_6", CubeListBuilder.create().texOffs(36, 30).addBox(4.6F, -0.4F, -0.4F, 1.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 4.7124F));
		PartDefinition ray_0_7 = corona.addOrReplaceChild("ray_0_7", CubeListBuilder.create().texOffs(42, 30).addBox(4.6F, -0.4F, -0.4F, 2.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 5.4978F));
		PartDefinition ray_1_0 = corona.addOrReplaceChild("ray_1_0", CubeListBuilder.create().texOffs(50, 30).addBox(4.6F, -0.4F, -0.4F, 1.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0.6F, 0.4F));
		PartDefinition ray_1_1 = corona.addOrReplaceChild("ray_1_1", CubeListBuilder.create().texOffs(56, 30).addBox(4.6F, -0.4F, -0.4F, 2.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0.6F, 1.1854F));
		PartDefinition ray_1_2 = corona.addOrReplaceChild("ray_1_2", CubeListBuilder.create().texOffs(64, 30).addBox(4.6F, -0.4F, -0.4F, 1.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0.6F, 1.9708F));
		PartDefinition ray_1_3 = corona.addOrReplaceChild("ray_1_3", CubeListBuilder.create().texOffs(70, 30).addBox(4.6F, -0.4F, -0.4F, 2.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0.6F, 2.7562F));
		PartDefinition ray_1_4 = corona.addOrReplaceChild("ray_1_4", CubeListBuilder.create().texOffs(78, 30).addBox(4.6F, -0.4F, -0.4F, 1.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0.6F, 3.5416F));
		PartDefinition ray_1_5 = corona.addOrReplaceChild("ray_1_5", CubeListBuilder.create().texOffs(84, 30).addBox(4.6F, -0.4F, -0.4F, 2.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0.6F, 4.327F));
		PartDefinition ray_1_6 = corona.addOrReplaceChild("ray_1_6", CubeListBuilder.create().texOffs(92, 30).addBox(4.6F, -0.4F, -0.4F, 1.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0.6F, 5.1124F));
		PartDefinition ray_1_7 = corona.addOrReplaceChild("ray_1_7", CubeListBuilder.create().texOffs(98, 30).addBox(4.6F, -0.4F, -0.4F, 2.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0.6F, 5.8978F));
		PartDefinition ray_2_0 = corona.addOrReplaceChild("ray_2_0", CubeListBuilder.create().texOffs(106, 30).addBox(4.6F, -0.4F, -0.4F, 1.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.5708F, 0.8F));
		PartDefinition ray_2_1 = corona.addOrReplaceChild("ray_2_1", CubeListBuilder.create().texOffs(112, 30).addBox(4.6F, -0.4F, -0.4F, 2.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.5708F, 1.5854F));
		PartDefinition ray_2_2 = corona.addOrReplaceChild("ray_2_2", CubeListBuilder.create().texOffs(120, 30).addBox(4.6F, -0.4F, -0.4F, 1.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.5708F, 2.3708F));
		PartDefinition ray_2_3 = corona.addOrReplaceChild("ray_2_3", CubeListBuilder.create().texOffs(0, 32).addBox(4.6F, -0.4F, -0.4F, 2.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.5708F, 3.1562F));
		PartDefinition ray_2_4 = corona.addOrReplaceChild("ray_2_4", CubeListBuilder.create().texOffs(8, 32).addBox(4.6F, -0.4F, -0.4F, 1.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.5708F, 3.9416F));
		PartDefinition ray_2_5 = corona.addOrReplaceChild("ray_2_5", CubeListBuilder.create().texOffs(14, 32).addBox(4.6F, -0.4F, -0.4F, 2.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.5708F, 4.727F));
		PartDefinition ray_2_6 = corona.addOrReplaceChild("ray_2_6", CubeListBuilder.create().texOffs(22, 32).addBox(4.6F, -0.4F, -0.4F, 1.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.5708F, 5.5124F));
		PartDefinition ray_2_7 = corona.addOrReplaceChild("ray_2_7", CubeListBuilder.create().texOffs(28, 32).addBox(4.6F, -0.4F, -0.4F, 2.8F, 0.8F, 0.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.5708F, 6.2978F));
		PartDefinition prominence = partdefinition.addOrReplaceChild("prominence", CubeListBuilder.create(), PartPose.offset(0F, 0F, 0F));
		PartDefinition prominence_0 = prominence.addOrReplaceChild("prominence_0", CubeListBuilder.create().texOffs(56, 16).addBox(5.2F, -0.4F, -0.8F, 0.8F, 0.8F, 1.6F), PartPose.offset(0F, 0F, 0F));
		PartDefinition prominence_1 = prominence.addOrReplaceChild("prominence_1", CubeListBuilder.create().texOffs(62, 16).addBox(5.2F, -0.4F, -0.8F, 0.8F, 0.8F, 1.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.6283F, 0F));
		PartDefinition prominence_2 = prominence.addOrReplaceChild("prominence_2", CubeListBuilder.create().texOffs(68, 16).addBox(5.2F, -0.4F, -0.8F, 0.8F, 0.8F, 1.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.2566F, 0F));
		PartDefinition prominence_3 = prominence.addOrReplaceChild("prominence_3", CubeListBuilder.create().texOffs(74, 16).addBox(5.2F, -0.4F, -0.8F, 0.8F, 0.8F, 1.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.885F, 0F));
		PartDefinition prominence_4 = prominence.addOrReplaceChild("prominence_4", CubeListBuilder.create().texOffs(80, 16).addBox(5.2F, -0.4F, -0.8F, 0.8F, 0.8F, 1.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 2.5133F, 0F));
		PartDefinition prominence_5 = prominence.addOrReplaceChild("prominence_5", CubeListBuilder.create().texOffs(86, 16).addBox(5.2F, -0.4F, -0.8F, 0.8F, 0.8F, 1.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 3.1416F, 0F));
		PartDefinition prominence_6 = prominence.addOrReplaceChild("prominence_6", CubeListBuilder.create().texOffs(92, 16).addBox(5.2F, -0.4F, -0.8F, 0.8F, 0.8F, 1.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 3.7699F, 0F));
		PartDefinition prominence_7 = prominence.addOrReplaceChild("prominence_7", CubeListBuilder.create().texOffs(98, 16).addBox(5.2F, -0.4F, -0.8F, 0.8F, 0.8F, 1.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.3982F, 0F));
		PartDefinition prominence_8 = prominence.addOrReplaceChild("prominence_8", CubeListBuilder.create().texOffs(104, 16).addBox(5.2F, -0.4F, -0.8F, 0.8F, 0.8F, 1.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 5.0265F, 0F));
		PartDefinition prominence_9 = prominence.addOrReplaceChild("prominence_9", CubeListBuilder.create().texOffs(110, 16).addBox(5.2F, -0.4F, -0.8F, 0.8F, 0.8F, 1.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 5.6549F, 0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition tyrant() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition cloud_0 = partdefinition.addOrReplaceChild("cloud_0", CubeListBuilder.create(), PartPose.offset(0F, -3F, 0F));
		PartDefinition cloud_0_0 = cloud_0.addOrReplaceChild("cloud_0_0", CubeListBuilder.create().texOffs(64, 0).addBox(4.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offset(0F, 0F, 0F));
		PartDefinition cloud_0_1 = cloud_0.addOrReplaceChild("cloud_0_1", CubeListBuilder.create().texOffs(76, 0).addBox(4.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.6981F, 0F));
		PartDefinition cloud_0_2 = cloud_0.addOrReplaceChild("cloud_0_2", CubeListBuilder.create().texOffs(88, 0).addBox(4.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.3963F, 0F));
		PartDefinition cloud_0_3 = cloud_0.addOrReplaceChild("cloud_0_3", CubeListBuilder.create().texOffs(100, 0).addBox(4.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 2.0944F, 0F));
		PartDefinition cloud_0_4 = cloud_0.addOrReplaceChild("cloud_0_4", CubeListBuilder.create().texOffs(112, 0).addBox(4.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 2.7925F, 0F));
		PartDefinition cloud_0_5 = cloud_0.addOrReplaceChild("cloud_0_5", CubeListBuilder.create().texOffs(0, 11).addBox(4.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 3.4907F, 0F));
		PartDefinition cloud_0_6 = cloud_0.addOrReplaceChild("cloud_0_6", CubeListBuilder.create().texOffs(12, 11).addBox(4.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.1888F, 0F));
		PartDefinition cloud_0_7 = cloud_0.addOrReplaceChild("cloud_0_7", CubeListBuilder.create().texOffs(24, 11).addBox(4.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.8869F, 0F));
		PartDefinition cloud_0_8 = cloud_0.addOrReplaceChild("cloud_0_8", CubeListBuilder.create().texOffs(36, 11).addBox(4.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 5.5851F, 0F));
		PartDefinition cloud_1 = partdefinition.addOrReplaceChild("cloud_1", CubeListBuilder.create(), PartPose.offset(0F, -1F, 0F));
		PartDefinition cloud_1_0 = cloud_1.addOrReplaceChild("cloud_1_0", CubeListBuilder.create().texOffs(48, 11).addBox(5.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.4F, 0F));
		PartDefinition cloud_1_1 = cloud_1.addOrReplaceChild("cloud_1_1", CubeListBuilder.create().texOffs(60, 11).addBox(5.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.9712F, 0F));
		PartDefinition cloud_1_2 = cloud_1.addOrReplaceChild("cloud_1_2", CubeListBuilder.create().texOffs(72, 11).addBox(5.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.5424F, 0F));
		PartDefinition cloud_1_3 = cloud_1.addOrReplaceChild("cloud_1_3", CubeListBuilder.create().texOffs(84, 11).addBox(5.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 2.1136F, 0F));
		PartDefinition cloud_1_4 = cloud_1.addOrReplaceChild("cloud_1_4", CubeListBuilder.create().texOffs(96, 11).addBox(5.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 2.6848F, 0F));
		PartDefinition cloud_1_5 = cloud_1.addOrReplaceChild("cloud_1_5", CubeListBuilder.create().texOffs(108, 11).addBox(5.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 3.256F, 0F));
		PartDefinition cloud_1_6 = cloud_1.addOrReplaceChild("cloud_1_6", CubeListBuilder.create().texOffs(0, 17).addBox(5.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 3.8272F, 0F));
		PartDefinition cloud_1_7 = cloud_1.addOrReplaceChild("cloud_1_7", CubeListBuilder.create().texOffs(12, 17).addBox(5.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.3984F, 0F));
		PartDefinition cloud_1_8 = cloud_1.addOrReplaceChild("cloud_1_8", CubeListBuilder.create().texOffs(24, 17).addBox(5.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.9696F, 0F));
		PartDefinition cloud_1_9 = cloud_1.addOrReplaceChild("cloud_1_9", CubeListBuilder.create().texOffs(36, 17).addBox(5.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 5.5408F, 0F));
		PartDefinition cloud_1_10 = cloud_1.addOrReplaceChild("cloud_1_10", CubeListBuilder.create().texOffs(48, 17).addBox(5.2F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 6.112F, 0F));
		PartDefinition cloud_2 = partdefinition.addOrReplaceChild("cloud_2", CubeListBuilder.create(), PartPose.offset(0F, 1F, 0F));
		PartDefinition cloud_2_0 = cloud_2.addOrReplaceChild("cloud_2_0", CubeListBuilder.create().texOffs(60, 17).addBox(3.7F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.8F, 0F));
		PartDefinition cloud_2_1 = cloud_2.addOrReplaceChild("cloud_2_1", CubeListBuilder.create().texOffs(72, 17).addBox(3.7F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.4981F, 0F));
		PartDefinition cloud_2_2 = cloud_2.addOrReplaceChild("cloud_2_2", CubeListBuilder.create().texOffs(84, 17).addBox(3.7F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 2.1963F, 0F));
		PartDefinition cloud_2_3 = cloud_2.addOrReplaceChild("cloud_2_3", CubeListBuilder.create().texOffs(96, 17).addBox(3.7F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 2.8944F, 0F));
		PartDefinition cloud_2_4 = cloud_2.addOrReplaceChild("cloud_2_4", CubeListBuilder.create().texOffs(108, 17).addBox(3.7F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 3.5925F, 0F));
		PartDefinition cloud_2_5 = cloud_2.addOrReplaceChild("cloud_2_5", CubeListBuilder.create().texOffs(0, 23).addBox(3.7F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.2907F, 0F));
		PartDefinition cloud_2_6 = cloud_2.addOrReplaceChild("cloud_2_6", CubeListBuilder.create().texOffs(12, 23).addBox(3.7F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.9888F, 0F));
		PartDefinition cloud_2_7 = cloud_2.addOrReplaceChild("cloud_2_7", CubeListBuilder.create().texOffs(24, 23).addBox(3.7F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 5.6869F, 0F));
		PartDefinition cloud_2_8 = cloud_2.addOrReplaceChild("cloud_2_8", CubeListBuilder.create().texOffs(36, 23).addBox(3.7F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 6.3851F, 0F));
		PartDefinition cloud_3 = partdefinition.addOrReplaceChild("cloud_3", CubeListBuilder.create(), PartPose.offset(0F, 3F, 0F));
		PartDefinition cloud_3_0 = cloud_3.addOrReplaceChild("cloud_3_0", CubeListBuilder.create().texOffs(48, 23).addBox(1.9F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.2F, 0F));
		PartDefinition cloud_3_1 = cloud_3.addOrReplaceChild("cloud_3_1", CubeListBuilder.create().texOffs(60, 23).addBox(1.9F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 2.0976F, 0F));
		PartDefinition cloud_3_2 = cloud_3.addOrReplaceChild("cloud_3_2", CubeListBuilder.create().texOffs(72, 23).addBox(1.9F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 2.9952F, 0F));
		PartDefinition cloud_3_3 = cloud_3.addOrReplaceChild("cloud_3_3", CubeListBuilder.create().texOffs(84, 23).addBox(1.9F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 3.8928F, 0F));
		PartDefinition cloud_3_4 = cloud_3.addOrReplaceChild("cloud_3_4", CubeListBuilder.create().texOffs(96, 23).addBox(1.9F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.7904F, 0F));
		PartDefinition cloud_3_5 = cloud_3.addOrReplaceChild("cloud_3_5", CubeListBuilder.create().texOffs(108, 23).addBox(1.9F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 5.688F, 0F));
		PartDefinition cloud_3_6 = cloud_3.addOrReplaceChild("cloud_3_6", CubeListBuilder.create().texOffs(0, 29).addBox(1.9F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 6.5856F, 0F));
		PartDefinition cloud_4 = partdefinition.addOrReplaceChild("cloud_4", CubeListBuilder.create(), PartPose.offset(0F, 5F, 0F));
		PartDefinition cloud_4_0 = cloud_4.addOrReplaceChild("cloud_4_0", CubeListBuilder.create().texOffs(12, 29).addBox(0.5F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.6F, 0F));
		PartDefinition cloud_4_1 = cloud_4.addOrReplaceChild("cloud_4_1", CubeListBuilder.create().texOffs(24, 29).addBox(0.5F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 2.8566F, 0F));
		PartDefinition cloud_4_2 = cloud_4.addOrReplaceChild("cloud_4_2", CubeListBuilder.create().texOffs(36, 29).addBox(0.5F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.1133F, 0F));
		PartDefinition cloud_4_3 = cloud_4.addOrReplaceChild("cloud_4_3", CubeListBuilder.create().texOffs(48, 29).addBox(0.5F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 5.3699F, 0F));
		PartDefinition cloud_4_4 = cloud_4.addOrReplaceChild("cloud_4_4", CubeListBuilder.create().texOffs(60, 29).addBox(0.5F, -1.1F, -1.5F, 2.6F, 2.2F, 3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 6.6265F, 0F));
		PartDefinition eye_wall = partdefinition.addOrReplaceChild("eye_wall", CubeListBuilder.create().texOffs(42, 0).addBox(-3F, -4.16F, -2.16F, 6F, 4.32F, 4.32F).texOffs(0, 0).addBox(-2.16F, -5F, -2.16F, 4.32F, 6F, 4.32F).texOffs(20, 0).addBox(-2.16F, -4.16F, -3F, 4.32F, 4.32F, 6F), PartPose.offset(0F, 0F, 0F));
		PartDefinition bolt_0 = partdefinition.addOrReplaceChild("bolt_0", CubeListBuilder.create().texOffs(72, 29).addBox(5.15F, -5.1F, -0.35F, 0.7F, 2.2F, 0.7F).texOffs(76, 29).addBox(6.15F, -3.1F, -0.35F, 0.7F, 2.2F, 0.7F).texOffs(80, 29).addBox(4.65F, -1.1F, -0.35F, 0.7F, 2.2F, 0.7F).texOffs(84, 29).addBox(6.15F, 0.9F, -0.35F, 0.7F, 2.2F, 0.7F).texOffs(88, 29).addBox(5.15F, 2.9F, -0.35F, 0.7F, 2.2F, 0.7F), PartPose.offset(0F, 0F, 0F));
		PartDefinition bolt_1 = partdefinition.addOrReplaceChild("bolt_1", CubeListBuilder.create().texOffs(92, 29).addBox(5.15F, -5.1F, -0.35F, 0.7F, 2.2F, 0.7F).texOffs(96, 29).addBox(6.15F, -3.1F, -0.35F, 0.7F, 2.2F, 0.7F).texOffs(100, 29).addBox(4.65F, -1.1F, -0.35F, 0.7F, 2.2F, 0.7F).texOffs(104, 29).addBox(6.15F, 0.9F, -0.35F, 0.7F, 2.2F, 0.7F).texOffs(108, 29).addBox(5.15F, 2.9F, -0.35F, 0.7F, 2.2F, 0.7F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 2.0944F, 0F));
		PartDefinition bolt_2 = partdefinition.addOrReplaceChild("bolt_2", CubeListBuilder.create().texOffs(112, 29).addBox(5.15F, -5.1F, -0.35F, 0.7F, 2.2F, 0.7F).texOffs(116, 29).addBox(6.15F, -3.1F, -0.35F, 0.7F, 2.2F, 0.7F).texOffs(120, 29).addBox(4.65F, -1.1F, -0.35F, 0.7F, 2.2F, 0.7F).texOffs(124, 29).addBox(6.15F, 0.9F, -0.35F, 0.7F, 2.2F, 0.7F).texOffs(0, 35).addBox(5.15F, 2.9F, -0.35F, 0.7F, 2.2F, 0.7F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.1888F, 0F));
		PartDefinition rain_0 = partdefinition.addOrReplaceChild("rain_0", CubeListBuilder.create().texOffs(4, 35).addBox(-0.15F, -0.75F, -0.15F, 0.3F, 1.5F, 0.3F), PartPose.offset(3F, 6F, 0F));
		PartDefinition rain_1 = partdefinition.addOrReplaceChild("rain_1", CubeListBuilder.create().texOffs(8, 35).addBox(-0.15F, -0.75F, -0.15F, 0.3F, 1.5F, 0.3F), PartPose.offset(1.5F, 6F, 2.5981F));
		PartDefinition rain_2 = partdefinition.addOrReplaceChild("rain_2", CubeListBuilder.create().texOffs(12, 35).addBox(-0.15F, -0.75F, -0.15F, 0.3F, 1.5F, 0.3F), PartPose.offset(-1.5F, 6F, 2.5981F));
		PartDefinition rain_3 = partdefinition.addOrReplaceChild("rain_3", CubeListBuilder.create().texOffs(16, 35).addBox(-0.15F, -0.75F, -0.15F, 0.3F, 1.5F, 0.3F), PartPose.offset(-3F, 6F, 0F));
		PartDefinition rain_4 = partdefinition.addOrReplaceChild("rain_4", CubeListBuilder.create().texOffs(20, 35).addBox(-0.15F, -0.75F, -0.15F, 0.3F, 1.5F, 0.3F), PartPose.offset(-1.5F, 6F, -2.5981F));
		PartDefinition rain_5 = partdefinition.addOrReplaceChild("rain_5", CubeListBuilder.create().texOffs(24, 35).addBox(-0.15F, -0.75F, -0.15F, 0.3F, 1.5F, 0.3F), PartPose.offset(1.5F, 6F, -2.5981F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition white_tower() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition floor_0 = partdefinition.addOrReplaceChild("floor_0", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -0.8F, -3F, 8F, 1.6F, 6F).texOffs(46, 15).addBox(-4F, -0.8F, -3.2F, 8F, 1.6F, 0.4F).texOffs(56, 0).addBox(-3.3F, -0.5F, -2.8F, 7.4F, 1F, 5.6F), PartPose.offset(0F, 6F, 0F));
		PartDefinition floor_1 = partdefinition.addOrReplaceChild("floor_1", CubeListBuilder.create().texOffs(28, 0).addBox(-3.6F, -0.8F, -2.7F, 7.2F, 1.6F, 5.4F).texOffs(64, 15).addBox(-3.6F, -0.8F, -2.9F, 7.2F, 1.6F, 0.4F).texOffs(22, 8).addBox(-2.9F, -0.5F, -2.5F, 6.6F, 1F, 5F), PartPose.offsetAndRotation(0F, 3.7F, 0F, 0F, 0.5F, 0F));
		PartDefinition floor_2 = partdefinition.addOrReplaceChild("floor_2", CubeListBuilder.create().texOffs(84, 0).addBox(-3.2F, -0.8F, -2.4F, 6.4F, 1.6F, 4.8F).texOffs(82, 15).addBox(-3.2F, -0.8F, -2.6F, 6.4F, 1.6F, 0.4F).texOffs(46, 8).addBox(-2.5F, -0.5F, -2.2F, 5.8F, 1F, 4.4F), PartPose.offsetAndRotation(0F, 1.4F, 0F, 0F, 1F, 0F));
		PartDefinition floor_3 = partdefinition.addOrReplaceChild("floor_3", CubeListBuilder.create().texOffs(0, 8).addBox(-2.8F, -0.8F, -2.1F, 5.6F, 1.6F, 4.2F).texOffs(98, 15).addBox(-2.8F, -0.8F, -2.3F, 5.6F, 1.6F, 0.4F).texOffs(94, 8).addBox(-2.1F, -0.5F, -1.9F, 5F, 1F, 3.8F), PartPose.offsetAndRotation(0F, -0.9F, 0F, 0F, 1.5F, 0F));
		PartDefinition floor_4 = partdefinition.addOrReplaceChild("floor_4", CubeListBuilder.create().texOffs(68, 8).addBox(-2.4F, -0.8F, -1.8F, 4.8F, 1.6F, 3.6F).texOffs(112, 15).addBox(-2.4F, -0.8F, -2F, 4.8F, 1.6F, 0.4F).texOffs(0, 15).addBox(-1.7F, -0.5F, -1.6F, 4.2F, 1F, 3.2F), PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 2F, 0F));
		PartDefinition floor_5 = partdefinition.addOrReplaceChild("floor_5", CubeListBuilder.create().texOffs(18, 15).addBox(-2F, -0.8F, -1.5F, 4F, 1.6F, 3F).texOffs(0, 20).addBox(-2F, -0.8F, -1.7F, 4F, 1.6F, 0.4F).texOffs(32, 15).addBox(-1.3F, -0.5F, -1.3F, 3.4F, 1F, 2.6F), PartPose.offsetAndRotation(0F, -5.5F, 0F, 0F, 2.5F, 0F));
		PartDefinition page_0 = partdefinition.addOrReplaceChild("page_0", CubeListBuilder.create().texOffs(10, 20).addBox(-1F, -0.1F, -0.7F, 2F, 0.2F, 1.4F), PartPose.offset(5.9869F, -2F, 2.5312F));
		PartDefinition page_1 = partdefinition.addOrReplaceChild("page_1", CubeListBuilder.create().texOffs(18, 20).addBox(-1F, -0.1F, -0.7F, 2F, 0.2F, 1.4F), PartPose.offset(-2.5312F, -1F, 5.9869F));
		PartDefinition page_2 = partdefinition.addOrReplaceChild("page_2", CubeListBuilder.create().texOffs(26, 20).addBox(-1F, -0.1F, -0.7F, 2F, 0.2F, 1.4F), PartPose.offset(-5.9869F, 0F, -2.5312F));
		PartDefinition page_3 = partdefinition.addOrReplaceChild("page_3", CubeListBuilder.create().texOffs(34, 20).addBox(-1F, -0.1F, -0.7F, 2F, 0.2F, 1.4F), PartPose.offset(2.5312F, 1F, -5.9869F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition darkness() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition scythe = partdefinition.addOrReplaceChild("scythe", CubeListBuilder.create().texOffs(0, 0).addBox(-0.6F, -6.5F, -0.6F, 1.2F, 17F, 1.2F).texOffs(110, 0).addBox(-0.9F, 10.3F, -0.9F, 1.8F, 1F, 1.8F).texOffs(118, 0).addBox(-4.2F, -7.2F, -0.7F, 0.4F, 0.4F, 0.4F).texOffs(122, 0).addBox(-7.2F, -4.7F, -0.7F, 0.4F, 0.4F, 0.4F).texOffs(0, 19).addBox(-2.2F, -5.7F, -0.7F, 0.4F, 0.4F, 0.4F).texOffs(4, 19).addBox(-6.2F, -7.7F, -0.7F, 0.4F, 0.4F, 0.4F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.35F));
		PartDefinition blade = scythe.addOrReplaceChild("blade", CubeListBuilder.create(), PartPose.offset(-6F, 0F, 0F));
		PartDefinition blade_0 = blade.addOrReplaceChild("blade_0", CubeListBuilder.create().texOffs(8, 0).addBox(6.25F, -1.0098F, -0.25F, 2.6F, 2.0196F, 0.5F).texOffs(16, 0).addBox(5.925F, -1.0098F, -0.275F, 0.35F, 2.0196F, 0.55F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.9119F));
		PartDefinition blade_1 = blade.addOrReplaceChild("blade_1", CubeListBuilder.create().texOffs(20, 0).addBox(6.4722F, -1.0098F, -0.25F, 2.3778F, 2.0196F, 0.5F).texOffs(28, 0).addBox(6.1472F, -1.0098F, -0.275F, 0.35F, 2.0196F, 0.55F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -1.0952F));
		PartDefinition blade_2 = blade.addOrReplaceChild("blade_2", CubeListBuilder.create().texOffs(32, 0).addBox(6.6944F, -1.0098F, -0.25F, 2.1556F, 2.0196F, 0.5F).texOffs(40, 0).addBox(6.3694F, -1.0098F, -0.275F, 0.35F, 2.0196F, 0.55F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -1.2785F));
		PartDefinition blade_3 = blade.addOrReplaceChild("blade_3", CubeListBuilder.create().texOffs(44, 0).addBox(6.9167F, -1.0098F, -0.25F, 1.9333F, 2.0196F, 0.5F).texOffs(50, 0).addBox(6.5917F, -1.0098F, -0.275F, 0.35F, 2.0196F, 0.55F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -1.4617F));
		PartDefinition blade_4 = blade.addOrReplaceChild("blade_4", CubeListBuilder.create().texOffs(54, 0).addBox(7.1389F, -1.0098F, -0.25F, 1.7111F, 2.0196F, 0.5F).texOffs(60, 0).addBox(6.8139F, -1.0098F, -0.275F, 0.35F, 2.0196F, 0.55F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -1.645F));
		PartDefinition blade_5 = blade.addOrReplaceChild("blade_5", CubeListBuilder.create().texOffs(64, 0).addBox(7.3611F, -1.0098F, -0.25F, 1.4889F, 2.0196F, 0.5F).texOffs(70, 0).addBox(7.0361F, -1.0098F, -0.275F, 0.35F, 2.0196F, 0.55F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -1.8282F));
		PartDefinition blade_6 = blade.addOrReplaceChild("blade_6", CubeListBuilder.create().texOffs(74, 0).addBox(7.5833F, -1.0098F, -0.25F, 1.2667F, 2.0196F, 0.5F).texOffs(80, 0).addBox(7.2583F, -1.0098F, -0.275F, 0.35F, 2.0196F, 0.55F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -2.0115F));
		PartDefinition blade_7 = blade.addOrReplaceChild("blade_7", CubeListBuilder.create().texOffs(84, 0).addBox(7.8056F, -1.0098F, -0.25F, 1.0444F, 2.0196F, 0.5F).texOffs(90, 0).addBox(7.4806F, -1.0098F, -0.275F, 0.35F, 2.0196F, 0.55F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -2.1948F));
		PartDefinition blade_8 = blade.addOrReplaceChild("blade_8", CubeListBuilder.create().texOffs(94, 0).addBox(8.0278F, -1.0098F, -0.25F, 0.8222F, 2.0196F, 0.5F).texOffs(98, 0).addBox(7.7028F, -1.0098F, -0.275F, 0.35F, 2.0196F, 0.55F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -2.378F));
		PartDefinition blade_9 = blade.addOrReplaceChild("blade_9", CubeListBuilder.create().texOffs(102, 0).addBox(8.25F, -1.0098F, -0.25F, 0.6F, 2.0196F, 0.5F).texOffs(106, 0).addBox(7.925F, -1.0098F, -0.275F, 0.35F, 2.0196F, 0.55F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -2.5613F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition death() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition book = partdefinition.addOrReplaceChild("book", CubeListBuilder.create().texOffs(0, 0).addBox(-0.6F, -4.5F, -0.6F, 1.2F, 9F, 1.2F), PartPose.offset(0F, 0F, 0F));
		PartDefinition cover_l = book.addOrReplaceChild("cover_l", CubeListBuilder.create().texOffs(8, 0).addBox(-7F, -4.5F, -0.3F, 7F, 9F, 0.6F).texOffs(24, 0).addBox(-6.5F, -4.1F, 0.3F, 6.4F, 8.2F, 0.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, -0.5F, 0F));
		PartDefinition cover_r = book.addOrReplaceChild("cover_r", CubeListBuilder.create().texOffs(40, 0).addBox(0F, -4.5F, -0.3F, 7F, 9F, 0.6F).texOffs(56, 0).addBox(0.1F, -4.1F, 0.3F, 6.4F, 8.2F, 0.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.5F, 0F));
		PartDefinition serpents = partdefinition.addOrReplaceChild("serpents", CubeListBuilder.create().texOffs(72, 0).addBox(4.5F, -6.7F, -0.7F, 1.4F, 1.4F, 1.4F).texOffs(80, 0).addBox(3.6994F, -5.85F, 1.84F, 1.4F, 1.4F, 1.4F).texOffs(88, 15).addBox(4.8593F, -5.95F, 2.421F, 0.4F, 1.6F, 1F).texOffs(88, 0).addBox(1.78F, -5F, 3.5955F, 1.4F, 1.4F, 1.4F).texOffs(96, 0).addBox(-0.7F, -4.15F, 4.14F, 1.4F, 1.4F, 1.4F).texOffs(104, 0).addBox(-3.06F, -3.3F, 3.3876F, 1.4F, 1.4F, 1.4F).texOffs(92, 15).addBox(-2.914F, -3.4F, 4.2008F, 0.4F, 1.6F, 1F).texOffs(112, 0).addBox(-4.6837F, -2.45F, 1.6F, 1.4F, 1.4F, 1.4F).texOffs(120, 0).addBox(-5.18F, -1.6F, -0.7F, 1.4F, 1.4F, 1.4F).texOffs(0, 11).addBox(-4.4759F, -0.75F, -2.88F, 1.4F, 1.4F, 1.4F).texOffs(96, 15).addBox(-4.5423F, -0.85F, -3.007F, 0.4F, 1.6F, 1F).texOffs(8, 11).addBox(-2.82F, 0.1F, -4.3719F, 1.4F, 1.4F, 1.4F).texOffs(16, 11).addBox(-0.7F, 0.95F, -4.82F, 1.4F, 1.4F, 1.4F).texOffs(24, 11).addBox(1.3F, 1.8F, -4.1641F, 1.4F, 1.4F, 1.4F).texOffs(100, 15).addBox(2.1F, 1.7F, -4.4837F, 0.4F, 1.6F, 1F).texOffs(32, 11).addBox(2.6602F, 2.65F, -2.64F, 1.4F, 1.4F, 1.4F).texOffs(40, 11).addBox(3.06F, 3.5F, -0.7F, 1.4F, 1.4F, 1.4F).texOffs(48, 11).addBox(2.4523F, 4.35F, 1.12F, 1.4F, 1.4F, 1.4F).texOffs(104, 15).addBox(3.4252F, 4.25F, 1.593F, 0.4F, 1.6F, 1F).texOffs(56, 11).addBox(1.06F, 5.2F, 2.3484F, 1.4F, 1.4F, 1.4F).texOffs(64, 11).addBox(-0.7F, 6.05F, 2.7F, 1.4F, 1.4F, 1.4F).texOffs(72, 11).addBox(4.3F, -7.5F, -0.9F, 1.8F, 1.4F, 1.8F).texOffs(0, 19).addBox(5F, -7.2F, -1.1F, 0.4F, 0.4F, 0.4F).texOffs(80, 11).addBox(-5.9F, -6.7F, -0.7F, 1.4F, 1.4F, 1.4F).texOffs(88, 11).addBox(-5.0994F, -5.85F, -3.24F, 1.4F, 1.4F, 1.4F).texOffs(108, 15).addBox(-5.2593F, -5.95F, -3.421F, 0.4F, 1.6F, 1F).texOffs(96, 11).addBox(-3.18F, -5F, -4.9955F, 1.4F, 1.4F, 1.4F).texOffs(104, 11).addBox(-0.7F, -4.15F, -5.54F, 1.4F, 1.4F, 1.4F).texOffs(112, 11).addBox(1.66F, -3.3F, -4.7876F, 1.4F, 1.4F, 1.4F).texOffs(112, 15).addBox(2.514F, -3.4F, -5.2008F, 0.4F, 1.6F, 1F).texOffs(120, 11).addBox(3.2837F, -2.45F, -3F, 1.4F, 1.4F, 1.4F).texOffs(0, 15).addBox(3.78F, -1.6F, -0.7F, 1.4F, 1.4F, 1.4F).texOffs(8, 15).addBox(3.0759F, -0.75F, 1.48F, 1.4F, 1.4F, 1.4F).texOffs(116, 15).addBox(4.1423F, -0.85F, 2.007F, 0.4F, 1.6F, 1F).texOffs(16, 15).addBox(1.42F, 0.1F, 2.9719F, 1.4F, 1.4F, 1.4F).texOffs(24, 15).addBox(-0.7F, 0.95F, 3.42F, 1.4F, 1.4F, 1.4F).texOffs(32, 15).addBox(-2.7F, 1.8F, 2.7641F, 1.4F, 1.4F, 1.4F).texOffs(120, 15).addBox(-2.5F, 1.7F, 3.4837F, 0.4F, 1.6F, 1F).texOffs(40, 15).addBox(-4.0602F, 2.65F, 1.24F, 1.4F, 1.4F, 1.4F).texOffs(48, 15).addBox(-4.46F, 3.5F, -0.7F, 1.4F, 1.4F, 1.4F).texOffs(56, 15).addBox(-3.8523F, 4.35F, -2.52F, 1.4F, 1.4F, 1.4F).texOffs(124, 15).addBox(-3.8252F, 4.25F, -2.593F, 0.4F, 1.6F, 1F).texOffs(64, 15).addBox(-2.46F, 5.2F, -3.7484F, 1.4F, 1.4F, 1.4F).texOffs(72, 15).addBox(-0.7F, 6.05F, -4.1F, 1.4F, 1.4F, 1.4F).texOffs(80, 15).addBox(-6.1F, -7.5F, -0.9F, 1.8F, 1.4F, 1.8F).texOffs(4, 19).addBox(-5.4F, -7.2F, -1.1F, 0.4F, 0.4F, 0.4F), PartPose.offset(0F, 0F, 0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition twilight_giant() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition sword = partdefinition.addOrReplaceChild("sword", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -5F, -0.45F, 3F, 15F, 0.9F).texOffs(16, 0).addBox(-0.5F, -4.5F, -0.65F, 1F, 14F, 0.3F).texOffs(20, 0).addBox(-0.5F, -4.5F, 0.35F, 1F, 14F, 0.3F).texOffs(78, 0).addBox(-0.9F, 9.75F, -0.45F, 1.8F, 1.5F, 0.9F).texOffs(90, 0).addBox(-0.4F, 11.1F, -0.45F, 0.8F, 1F, 0.9F).texOffs(8, 0).addBox(-1.8F, -5F, -0.5F, 0.4F, 15F, 1F).texOffs(12, 0).addBox(1.4F, -5F, -0.5F, 0.4F, 15F, 1F).texOffs(48, 0).addBox(-4.5F, -6.2F, -0.8F, 9F, 1.4F, 1.6F).texOffs(32, 0).addBox(-5.4F, -7.1F, -0.8F, 1.2F, 2.2F, 1.6F).texOffs(40, 0).addBox(4.2F, -7.1F, -0.8F, 1.2F, 2.2F, 1.6F).texOffs(84, 0).addBox(-0.7F, -6.2F, -1.1F, 1.4F, 1.4F, 0.4F).texOffs(24, 0).addBox(-0.65F, -10.75F, -0.65F, 1.3F, 4.5F, 1.3F).texOffs(70, 0).addBox(-1F, -12F, -1F, 2F, 1.6F, 2F), PartPose.offset(0F, 0F, 0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition demoness() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition statue = partdefinition.addOrReplaceChild("statue", CubeListBuilder.create().texOffs(20, 0).addBox(-3F, 8.5F, -2F, 6F, 1F, 4F).texOffs(0, 0).addBox(-1.45F, 2.5F, -0.45F, 0.9F, 6F, 0.9F).texOffs(4, 0).addBox(0.55F, 2.5F, -0.45F, 0.9F, 6F, 0.9F).texOffs(94, 0).addBox(-1.5F, 4.3F, -1F, 3F, 1F, 2F).texOffs(60, 0).addBox(-1.4F, 1.3F, -0.8F, 2.8F, 1.4F, 1.6F).texOffs(40, 0).addBox(-0.3F, -2.5F, -0.3F, 0.6F, 4F, 0.6F).texOffs(104, 0).addBox(-1.6F, -2F, -1.2F, 3.2F, 0.4F, 2F).texOffs(116, 0).addBox(-1.35F, -1F, -1.2F, 2.7F, 0.4F, 2F).texOffs(0, 7).addBox(-1.1F, 0F, -1.2F, 2.2F, 0.4F, 2F).texOffs(10, 7).addBox(-1.7F, -3.3F, -0.5F, 3.4F, 0.6F, 1F), PartPose.offset(0F, 0F, 0F));
		PartDefinition arm_l = statue.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(44, 0).addBox(-0.3F, 0F, -0.3F, 0.6F, 4F, 0.6F).texOffs(70, 0).addBox(-0.3F, 3.7F, -1.4F, 0.6F, 1.4F, 1.6F), PartPose.offsetAndRotation(-1.8F, -3F, 0F, 0F, 0F, 0.25F));
		PartDefinition arm_r = statue.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(48, 0).addBox(-0.3F, 0F, -0.3F, 0.6F, 4F, 0.6F).texOffs(76, 0).addBox(-0.3F, 3.7F, -1.4F, 0.6F, 1.4F, 1.6F), PartPose.offsetAndRotation(1.8F, -3F, 0F, 0F, 0F, -0.25F));
		PartDefinition head = statue.addOrReplaceChild("head", CubeListBuilder.create().texOffs(8, 0).addBox(-1.1F, -2.9F, -1.1F, 2.2F, 2.6F, 2.2F).texOffs(20, 7).addBox(-0.7F, -2F, -1.25F, 0.4F, 0.4F, 0.3F).texOffs(24, 7).addBox(0.3F, -2F, -1.25F, 0.4F, 0.4F, 0.3F).texOffs(52, 0).addBox(-1.2F, -3.1F, 0.5F, 2.4F, 3.6F, 0.8F).texOffs(82, 0).addBox(-1.3F, -3.4F, -1.2F, 2.6F, 0.6F, 2.4F), PartPose.offset(0F, -3.6F, 0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition red_priest() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition banner = partdefinition.addOrReplaceChild("banner", CubeListBuilder.create(), PartPose.offset(-3F, -6.5F, 0F));
		PartDefinition cloth_0 = banner.addOrReplaceChild("cloth_0", CubeListBuilder.create().texOffs(12, 0).addBox(0.2F, 0F, -0.2F, 8F, 2.6F, 0.4F), PartPose.offset(0F, 0F, 0F));
		PartDefinition cloth_1 = cloth_0.addOrReplaceChild("cloth_1", CubeListBuilder.create().texOffs(30, 0).addBox(0.2F, 0F, -0.2F, 8F, 2.6F, 0.4F), PartPose.offset(0F, 2.6F, 0F));
		PartDefinition cloth_2 = cloth_1.addOrReplaceChild("cloth_2", CubeListBuilder.create().texOffs(48, 0).addBox(0.2F, 0F, -0.2F, 8F, 2.6F, 0.4F), PartPose.offset(0F, 2.6F, 0F));
		PartDefinition cloth_3 = cloth_2.addOrReplaceChild("cloth_3", CubeListBuilder.create().texOffs(66, 0).addBox(0.2F, 0F, -0.2F, 8F, 2.6F, 0.4F).texOffs(20, 19).addBox(2.5F, 1.75F, -0.35F, 2.4F, 0.9F, 0.5F).texOffs(28, 19).addBox(5F, 2.1F, -0.35F, 1.2F, 0.6F, 0.5F), PartPose.offset(0F, 2.6F, 0F));
		PartDefinition cloth_4 = cloth_3.addOrReplaceChild("cloth_4", CubeListBuilder.create().texOffs(84, 0).addBox(0.2F, 0F, -0.2F, 7.5F, 2.6F, 0.4F).texOffs(34, 19).addBox(3.4F, 1.75F, -0.35F, 2.4F, 0.9F, 0.5F).texOffs(42, 19).addBox(5F, 2.1F, -0.35F, 1.2F, 0.6F, 0.5F), PartPose.offset(0F, 2.6F, 0F));
		PartDefinition emblem = banner.addOrReplaceChild("emblem", CubeListBuilder.create().texOffs(102, 0).addBox(-1.1F, -1.1F, -0.15F, 2.2F, 2.2F, 0.3F), PartPose.offset(4.2F, 4F, -0.3F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition hermit() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition eye = partdefinition.addOrReplaceChild("eye", CubeListBuilder.create().texOffs(60, 0).addBox(-4.2F, -3.024F, -3.024F, 8.4F, 6.048F, 6.048F).texOffs(0, 0).addBox(-3.024F, -4.2F, -3.024F, 6.048F, 8.4F, 6.048F).texOffs(28, 0).addBox(-3.024F, -3.024F, -4.2F, 6.048F, 6.048F, 8.4F), PartPose.offset(0F, 0F, 0F));
		PartDefinition gaze = eye.addOrReplaceChild("gaze", CubeListBuilder.create().texOffs(22, 16).addBox(-1.7F, -1.7F, -4.2F, 3.4F, 3.4F, 0.6F).texOffs(32, 16).addBox(-0.7F, -0.7F, -4.4F, 1.4F, 1.4F, 0.4F), PartPose.offset(0F, 0F, 0F));
		PartDefinition lid_top = eye.addOrReplaceChild("lid_top", CubeListBuilder.create().texOffs(92, 0).addBox(-4.2F, -4.4F, -3.3F, 8.4F, 3.6F, 1.8F), PartPose.offsetAndRotation(0F, 0F, 0F, -0.75F, 0F, 0F));
		PartDefinition lid_bottom = eye.addOrReplaceChild("lid_bottom", CubeListBuilder.create().texOffs(0, 16).addBox(-4.2F, 0.8F, -3.3F, 8.4F, 3.6F, 1.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0.9F, 0F, 0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition paragon() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition core = partdefinition.addOrReplaceChild("core", CubeListBuilder.create().texOffs(0, 14).addBox(-2.6F, -1.872F, -1.872F, 5.2F, 3.744F, 3.744F).texOffs(80, 0).addBox(-1.872F, -2.6F, -1.872F, 3.744F, 5.2F, 3.744F).texOffs(96, 0).addBox(-1.872F, -1.872F, -2.6F, 3.744F, 3.744F, 5.2F).texOffs(52, 0).addBox(-4F, -2.88F, -2.88F, 8F, 5.76F, 5.76F).texOffs(0, 0).addBox(-2.88F, -4F, -2.88F, 5.76F, 8F, 5.76F).texOffs(24, 0).addBox(-2.88F, -2.88F, -4F, 5.76F, 5.76F, 8F), PartPose.offset(0F, 0F, 0F));
		PartDefinition orbit_0 = partdefinition.addOrReplaceChild("orbit_0", CubeListBuilder.create().texOffs(20, 14).addBox(5.3F, -0.15F, -0.45F, 1.4F, 0.3F, 0.9F).texOffs(26, 14).addBox(4.4041F, -0.45F, 3.0767F, 0.9F, 0.9F, 0.9F).texOffs(30, 14).addBox(1.4041F, -0.45F, 5.2563F, 0.9F, 0.9F, 0.9F).texOffs(34, 14).addBox(-2.5541F, -0.15F, 5.2563F, 1.4F, 0.3F, 0.9F).texOffs(40, 14).addBox(-5.3041F, -0.45F, 3.0767F, 0.9F, 0.9F, 0.9F).texOffs(44, 14).addBox(-6.45F, -0.45F, -0.45F, 0.9F, 0.9F, 0.9F).texOffs(48, 14).addBox(-5.5541F, -0.15F, -3.9767F, 1.4F, 0.3F, 0.9F).texOffs(54, 14).addBox(-2.3041F, -0.45F, -6.1563F, 0.9F, 0.9F, 0.9F).texOffs(58, 14).addBox(1.4041F, -0.45F, -6.1563F, 0.9F, 0.9F, 0.9F).texOffs(62, 14).addBox(4.1541F, -0.15F, -3.9767F, 1.4F, 0.3F, 0.9F), PartPose.offset(0F, 0F, 0F));
		PartDefinition orbit_1 = partdefinition.addOrReplaceChild("orbit_1", CubeListBuilder.create().texOffs(68, 14).addBox(6.5F, -0.15F, -0.45F, 1.4F, 0.3F, 0.9F).texOffs(74, 14).addBox(5.7854F, -0.45F, 3.15F, 0.9F, 0.9F, 0.9F).texOffs(78, 14).addBox(3.15F, -0.45F, 5.7854F, 0.9F, 0.9F, 0.9F).texOffs(82, 14).addBox(-0.7F, -0.15F, 6.75F, 1.4F, 0.3F, 0.9F).texOffs(88, 14).addBox(-4.05F, -0.45F, 5.7854F, 0.9F, 0.9F, 0.9F).texOffs(92, 14).addBox(-6.6854F, -0.45F, 3.15F, 0.9F, 0.9F, 0.9F).texOffs(96, 14).addBox(-7.9F, -0.15F, -0.45F, 1.4F, 0.3F, 0.9F).texOffs(102, 14).addBox(-6.6854F, -0.45F, -4.05F, 0.9F, 0.9F, 0.9F).texOffs(106, 14).addBox(-4.05F, -0.45F, -6.6854F, 0.9F, 0.9F, 0.9F).texOffs(110, 14).addBox(-0.7F, -0.15F, -7.65F, 1.4F, 0.3F, 0.9F).texOffs(116, 14).addBox(3.15F, -0.45F, -6.6854F, 0.9F, 0.9F, 0.9F).texOffs(120, 14).addBox(5.7854F, -0.45F, -4.05F, 0.9F, 0.9F, 0.9F), PartPose.offsetAndRotation(0F, 0F, 0F, 1.1F, 0F, 0.66F));
		PartDefinition orbit_2 = partdefinition.addOrReplaceChild("orbit_2", CubeListBuilder.create().texOffs(0, 22).addBox(4.3F, -0.15F, -0.45F, 1.4F, 0.3F, 0.9F).texOffs(6, 22).addBox(3.0855F, -0.45F, 3.0855F, 0.9F, 0.9F, 0.9F).texOffs(10, 22).addBox(-0.45F, -0.45F, 4.55F, 0.9F, 0.9F, 0.9F).texOffs(14, 22).addBox(-4.2355F, -0.15F, 3.0855F, 1.4F, 0.3F, 0.9F).texOffs(20, 22).addBox(-5.45F, -0.45F, -0.45F, 0.9F, 0.9F, 0.9F).texOffs(24, 22).addBox(-3.9855F, -0.45F, -3.9855F, 0.9F, 0.9F, 0.9F).texOffs(28, 22).addBox(-0.7F, -0.15F, -5.45F, 1.4F, 0.3F, 0.9F).texOffs(34, 22).addBox(3.0855F, -0.45F, -3.9855F, 0.9F, 0.9F, 0.9F), PartPose.offsetAndRotation(0F, 0F, 0F, -0.9F, 0F, -0.54F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition wheel_of_fortune() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition die = partdefinition.addOrReplaceChild("die", CubeListBuilder.create().texOffs(66, 0).addBox(-4F, -4F, -4F, 8F, 8F, 8F).texOffs(0, 17).addBox(-4.3F, -3.6F, -3.6F, 8.6F, 7.2F, 7.2F).texOffs(0, 0).addBox(-3.6F, -4.3F, -3.6F, 7.2F, 8.6F, 7.2F).texOffs(32, 0).addBox(-3.6F, -3.6F, -4.3F, 7.2F, 7.2F, 8.6F).texOffs(76, 17).addBox(-0.7F, -0.7F, -4.5F, 1.4F, 1.4F, 0.3F).texOffs(82, 17).addBox(-2.9F, -4.5F, -2.9F, 1.4F, 0.3F, 1.4F).texOffs(90, 17).addBox(1.5F, -4.5F, 1.5F, 1.4F, 0.3F, 1.4F).texOffs(34, 17).addBox(-4.5F, -2.9F, -2.9F, 0.3F, 1.4F, 1.4F).texOffs(40, 17).addBox(-4.5F, -0.7F, -0.7F, 0.3F, 1.4F, 1.4F).texOffs(46, 17).addBox(-4.5F, 1.5F, 1.5F, 0.3F, 1.4F, 1.4F).texOffs(52, 17).addBox(4.2F, -2.9F, -2.9F, 0.3F, 1.4F, 1.4F).texOffs(58, 17).addBox(4.2F, 1.5F, -2.9F, 0.3F, 1.4F, 1.4F).texOffs(64, 17).addBox(4.2F, -2.9F, 1.5F, 0.3F, 1.4F, 1.4F).texOffs(70, 17).addBox(4.2F, 1.5F, 1.5F, 0.3F, 1.4F, 1.4F).texOffs(98, 17).addBox(-2.9F, 4.2F, -2.9F, 1.4F, 0.3F, 1.4F).texOffs(106, 17).addBox(1.5F, 4.2F, -2.9F, 1.4F, 0.3F, 1.4F).texOffs(114, 17).addBox(-0.7F, 4.2F, -0.7F, 1.4F, 0.3F, 1.4F).texOffs(0, 33).addBox(-2.9F, 4.2F, 1.5F, 1.4F, 0.3F, 1.4F).texOffs(8, 33).addBox(1.5F, 4.2F, 1.5F, 1.4F, 0.3F, 1.4F).texOffs(16, 33).addBox(-2.9F, -2.9F, 4.2F, 1.4F, 1.4F, 0.3F).texOffs(22, 33).addBox(-2.9F, -0.7F, 4.2F, 1.4F, 1.4F, 0.3F).texOffs(28, 33).addBox(-2.9F, 1.5F, 4.2F, 1.4F, 1.4F, 0.3F).texOffs(34, 33).addBox(1.5F, -2.9F, 4.2F, 1.4F, 1.4F, 0.3F).texOffs(40, 33).addBox(1.5F, -0.7F, 4.2F, 1.4F, 1.4F, 0.3F).texOffs(46, 33).addBox(1.5F, 1.5F, 4.2F, 1.4F, 1.4F, 0.3F), PartPose.offset(0F, 0F, 0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition mother() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition soil = partdefinition.addOrReplaceChild("soil", CubeListBuilder.create().texOffs(62, 0).addBox(-4.6F, -0.312F, -3.312F, 9.2F, 6.624F, 6.624F).texOffs(0, 0).addBox(-3.312F, -1.6F, -3.312F, 6.624F, 9.2F, 6.624F).texOffs(28, 0).addBox(-3.312F, -0.312F, -4.6F, 6.624F, 6.624F, 9.2F).texOffs(36, 17).addBox(0F, 3.5F, -1F, 4F, 3F, 4F).texOffs(52, 17).addBox(-4F, 4.25F, -2.5F, 3F, 2.5F, 3F), PartPose.offset(0F, 0F, 0F));
		PartDefinition tree = soil.addOrReplaceChild("tree", CubeListBuilder.create().texOffs(64, 17).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F).texOffs(18, 17).addBox(-2.2F, -7.584F, -1.584F, 4.4F, 3.168F, 3.168F).texOffs(96, 0).addBox(-1.584F, -8.2F, -1.584F, 3.168F, 4.4F, 3.168F).texOffs(0, 17).addBox(-1.584F, -7.584F, -2.2F, 3.168F, 3.168F, 4.4F), PartPose.offset(-1.5F, -0.5F, 0.5F));
		PartDefinition grass_0 = soil.addOrReplaceChild("grass_0", CubeListBuilder.create().texOffs(10, 26).addBox(-0.2F, -3F, -0.2F, 0.4F, 3F, 0.4F).texOffs(68, 26).addBox(0.3F, -2F, -0.2F, 0.4F, 2F, 0.4F), PartPose.offset(2.5F, -0.5F, -2F));
		PartDefinition grass_1 = soil.addOrReplaceChild("grass_1", CubeListBuilder.create().texOffs(14, 26).addBox(-0.2F, -3F, -0.2F, 0.4F, 3F, 0.4F).texOffs(72, 26).addBox(0.3F, -2F, -0.2F, 0.4F, 2F, 0.4F), PartPose.offset(1F, -0.5F, 3F));
		PartDefinition grass_2 = soil.addOrReplaceChild("grass_2", CubeListBuilder.create().texOffs(18, 26).addBox(-0.2F, -3F, -0.2F, 0.4F, 3F, 0.4F).texOffs(76, 26).addBox(0.3F, -2F, -0.2F, 0.4F, 2F, 0.4F), PartPose.offset(-3.5F, -0.5F, -1.5F));
		PartDefinition grass_3 = soil.addOrReplaceChild("grass_3", CubeListBuilder.create().texOffs(22, 26).addBox(-0.2F, -3F, -0.2F, 0.4F, 3F, 0.4F).texOffs(80, 26).addBox(0.3F, -2F, -0.2F, 0.4F, 2F, 0.4F), PartPose.offset(3.5F, -0.5F, 1.5F));
		PartDefinition grain_0 = soil.addOrReplaceChild("grain_0", CubeListBuilder.create().texOffs(68, 17).addBox(-0.15F, -5F, -0.15F, 0.3F, 5F, 0.3F).texOffs(84, 26).addBox(-0.4F, -6.5F, -0.4F, 0.8F, 1.8F, 0.8F), PartPose.offset(2.8F, -0.6F, 0.2F));
		PartDefinition grain_1 = soil.addOrReplaceChild("grain_1", CubeListBuilder.create().texOffs(72, 17).addBox(-0.15F, -5F, -0.15F, 0.3F, 5F, 0.3F).texOffs(88, 26).addBox(-0.4F, -6.5F, -0.4F, 0.8F, 1.8F, 0.8F), PartPose.offset(-0.5F, -0.6F, -3F));
		PartDefinition mushroom_0 = soil.addOrReplaceChild("mushroom_0", CubeListBuilder.create().texOffs(92, 26).addBox(-0.3F, -2F, -0.3F, 0.6F, 2F, 0.6F).texOffs(26, 26).addBox(-1.1F, -2.7F, -1.1F, 2.2F, 0.8F, 2.2F), PartPose.offset(-3.8F, 0F, 2F));
		PartDefinition mushroom_1 = soil.addOrReplaceChild("mushroom_1", CubeListBuilder.create().texOffs(96, 26).addBox(-0.21F, -1.4F, -0.21F, 0.42F, 1.4F, 0.42F).texOffs(100, 26).addBox(-0.77F, -1.89F, -0.77F, 1.54F, 0.56F, 1.54F), PartPose.offset(0.8F, 0F, 3.5F));
		PartDefinition organ_0 = soil.addOrReplaceChild("organ_0", CubeListBuilder.create().texOffs(38, 26).addBox(-1.2F, -0.864F, -0.864F, 2.4F, 1.728F, 1.728F).texOffs(76, 17).addBox(-0.864F, -1.2F, -0.864F, 1.728F, 2.4F, 1.728F).texOffs(84, 17).addBox(-0.864F, -0.864F, -1.2F, 1.728F, 1.728F, 2.4F).texOffs(108, 26).addBox(-0.25F, -0.25F, -1.45F, 0.5F, 0.5F, 0.5F), PartPose.offset(3.6F, 2.5F, -2.2F));
		PartDefinition organ_1 = soil.addOrReplaceChild("organ_1", CubeListBuilder.create().texOffs(48, 26).addBox(-1.2F, -0.864F, -0.864F, 2.4F, 1.728F, 1.728F).texOffs(94, 17).addBox(-0.864F, -1.2F, -0.864F, 1.728F, 2.4F, 1.728F).texOffs(102, 17).addBox(-0.864F, -0.864F, -1.2F, 1.728F, 1.728F, 2.4F).texOffs(112, 26).addBox(-0.25F, -0.25F, -1.45F, 0.5F, 0.5F, 0.5F), PartPose.offset(-3.4F, 3.5F, 2.6F));
		PartDefinition organ_2 = soil.addOrReplaceChild("organ_2", CubeListBuilder.create().texOffs(58, 26).addBox(-1.2F, -0.864F, -0.864F, 2.4F, 1.728F, 1.728F).texOffs(112, 17).addBox(-0.864F, -1.2F, -0.864F, 1.728F, 2.4F, 1.728F).texOffs(0, 26).addBox(-0.864F, -0.864F, -1.2F, 1.728F, 1.728F, 2.4F).texOffs(116, 26).addBox(-0.25F, -0.25F, -1.45F, 0.5F, 0.5F, 0.5F), PartPose.offset(0.5F, 6.5F, -2.8F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition abyss() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition layer_0 = partdefinition.addOrReplaceChild("layer_0", CubeListBuilder.create().texOffs(0, 0).addBox(-5.5F, -5.5F, -5.5F, 11F, 11F, 11F).texOffs(112, 0).addBox(-5.7F, -5.5F, -5.7F, 0.3F, 11F, 0.3F).texOffs(116, 0).addBox(5.4F, -5.5F, -5.7F, 0.3F, 11F, 0.3F), PartPose.offset(0F, 0F, 0F));
		PartDefinition layer_1 = partdefinition.addOrReplaceChild("layer_1", CubeListBuilder.create().texOffs(44, 0).addBox(-4.5F, -4.5F, -4.5F, 9F, 9F, 9F).texOffs(24, 22).addBox(-4.7F, -4.5F, -4.7F, 0.3F, 9F, 0.3F).texOffs(28, 22).addBox(4.4F, -4.5F, -4.7F, 0.3F, 9F, 0.3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0.3F, 0.5F, 0F));
		PartDefinition layer_2 = partdefinition.addOrReplaceChild("layer_2", CubeListBuilder.create().texOffs(80, 0).addBox(-3.7F, -3.7F, -3.7F, 7.4F, 7.4F, 7.4F).texOffs(52, 22).addBox(-3.9F, -3.7F, -3.9F, 0.3F, 7.4F, 0.3F).texOffs(56, 22).addBox(3.6F, -3.7F, -3.9F, 0.3F, 7.4F, 0.3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0.6F, 1F, 0F));
		PartDefinition layer_3 = partdefinition.addOrReplaceChild("layer_3", CubeListBuilder.create().texOffs(0, 22).addBox(-3F, -3F, -3F, 6F, 6F, 6F).texOffs(76, 22).addBox(-3.2F, -3F, -3.2F, 0.3F, 6F, 0.3F).texOffs(80, 22).addBox(2.9F, -3F, -3.2F, 0.3F, 6F, 0.3F), PartPose.offsetAndRotation(0F, 0F, 0F, 0.9F, 1.5F, 0F));
		PartDefinition layer_4 = partdefinition.addOrReplaceChild("layer_4", CubeListBuilder.create().texOffs(32, 22).addBox(-2.4F, -2.4F, -2.4F, 4.8F, 4.8F, 4.8F).texOffs(84, 22).addBox(-2.6F, -2.4F, -2.6F, 0.3F, 4.8F, 0.3F).texOffs(88, 22).addBox(2.3F, -2.4F, -2.6F, 0.3F, 4.8F, 0.3F), PartPose.offsetAndRotation(0F, 0F, 0F, 1.2F, 2F, 0F));
		PartDefinition layer_5 = partdefinition.addOrReplaceChild("layer_5", CubeListBuilder.create().texOffs(60, 22).addBox(-1.85F, -1.85F, -1.85F, 3.7F, 3.7F, 3.7F).texOffs(104, 22).addBox(-2.05F, -1.85F, -2.05F, 0.3F, 3.7F, 0.3F).texOffs(108, 22).addBox(1.75F, -1.85F, -2.05F, 0.3F, 3.7F, 0.3F), PartPose.offsetAndRotation(0F, 0F, 0F, 1.5F, 2.5F, 0F));
		PartDefinition layer_6 = partdefinition.addOrReplaceChild("layer_6", CubeListBuilder.create().texOffs(92, 22).addBox(-1.35F, -1.35F, -1.35F, 2.7F, 2.7F, 2.7F).texOffs(112, 22).addBox(-1.55F, -1.35F, -1.55F, 0.3F, 2.7F, 0.3F).texOffs(116, 22).addBox(1.25F, -1.35F, -1.55F, 0.3F, 2.7F, 0.3F), PartPose.offsetAndRotation(0F, 0F, 0F, 1.8F, 3F, 0F));
		PartDefinition layer_7 = partdefinition.addOrReplaceChild("layer_7", CubeListBuilder.create().texOffs(120, 22).addBox(-0.9F, -0.9F, -0.9F, 1.8F, 1.8F, 1.8F).texOffs(0, 34).addBox(-1.1F, -0.9F, -1.1F, 0.3F, 1.8F, 0.3F).texOffs(4, 34).addBox(0.8F, -0.9F, -1.1F, 0.3F, 1.8F, 0.3F), PartPose.offsetAndRotation(0F, 0F, 0F, 2.1F, 3.5F, 0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition black_emperor() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition crown = partdefinition.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -0.2F, -4F, 8F, 2.4F, 8F).texOffs(106, 11).addBox(-0.7F, -3.2F, -0.7F, 1.4F, 1.4F, 1.4F), PartPose.offset(0F, 0F, 0F));
		PartDefinition band = crown.addOrReplaceChild("band", CubeListBuilder.create(), PartPose.offset(0F, 2F, 0F));
		PartDefinition band_0 = band.addOrReplaceChild("band_0", CubeListBuilder.create().texOffs(32, 0).addBox(4.6F, -1.8F, -1.3F, 1.2F, 3.6F, 2.6F), PartPose.offset(0F, 0F, 0F));
		PartDefinition band_1 = band.addOrReplaceChild("band_1", CubeListBuilder.create().texOffs(42, 0).addBox(4.6F, -1.8F, -1.3F, 1.2F, 3.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.4488F, 0F));
		PartDefinition band_2 = band.addOrReplaceChild("band_2", CubeListBuilder.create().texOffs(52, 0).addBox(4.6F, -1.8F, -1.3F, 1.2F, 3.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.8976F, 0F));
		PartDefinition band_3 = band.addOrReplaceChild("band_3", CubeListBuilder.create().texOffs(62, 0).addBox(4.6F, -1.8F, -1.3F, 1.2F, 3.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.3464F, 0F));
		PartDefinition band_4 = band.addOrReplaceChild("band_4", CubeListBuilder.create().texOffs(72, 0).addBox(4.6F, -1.8F, -1.3F, 1.2F, 3.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.7952F, 0F));
		PartDefinition band_5 = band.addOrReplaceChild("band_5", CubeListBuilder.create().texOffs(82, 0).addBox(4.6F, -1.8F, -1.3F, 1.2F, 3.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 2.244F, 0F));
		PartDefinition band_6 = band.addOrReplaceChild("band_6", CubeListBuilder.create().texOffs(92, 0).addBox(4.6F, -1.8F, -1.3F, 1.2F, 3.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 2.6928F, 0F));
		PartDefinition band_7 = band.addOrReplaceChild("band_7", CubeListBuilder.create().texOffs(102, 0).addBox(4.6F, -1.8F, -1.3F, 1.2F, 3.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 3.1416F, 0F));
		PartDefinition band_8 = band.addOrReplaceChild("band_8", CubeListBuilder.create().texOffs(112, 0).addBox(4.6F, -1.8F, -1.3F, 1.2F, 3.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 3.5904F, 0F));
		PartDefinition band_9 = band.addOrReplaceChild("band_9", CubeListBuilder.create().texOffs(0, 11).addBox(4.6F, -1.8F, -1.3F, 1.2F, 3.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.0392F, 0F));
		PartDefinition band_10 = band.addOrReplaceChild("band_10", CubeListBuilder.create().texOffs(10, 11).addBox(4.6F, -1.8F, -1.3F, 1.2F, 3.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.488F, 0F));
		PartDefinition band_11 = band.addOrReplaceChild("band_11", CubeListBuilder.create().texOffs(20, 11).addBox(4.6F, -1.8F, -1.3F, 1.2F, 3.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.9368F, 0F));
		PartDefinition band_12 = band.addOrReplaceChild("band_12", CubeListBuilder.create().texOffs(30, 11).addBox(4.6F, -1.8F, -1.3F, 1.2F, 3.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 5.3856F, 0F));
		PartDefinition band_13 = band.addOrReplaceChild("band_13", CubeListBuilder.create().texOffs(40, 11).addBox(4.6F, -1.8F, -1.3F, 1.2F, 3.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 5.8344F, 0F));
		PartDefinition trim = crown.addOrReplaceChild("trim", CubeListBuilder.create(), PartPose.offset(0F, 3.9F, 0F));
		PartDefinition trim_0 = trim.addOrReplaceChild("trim_0", CubeListBuilder.create().texOffs(114, 11).addBox(5.35F, -0.3F, -1.3F, 0.5F, 0.6F, 2.6F), PartPose.offset(0F, 0F, 0F));
		PartDefinition trim_1 = trim.addOrReplaceChild("trim_1", CubeListBuilder.create().texOffs(0, 18).addBox(5.35F, -0.3F, -1.3F, 0.5F, 0.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.4488F, 0F));
		PartDefinition trim_2 = trim.addOrReplaceChild("trim_2", CubeListBuilder.create().texOffs(8, 18).addBox(5.35F, -0.3F, -1.3F, 0.5F, 0.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.8976F, 0F));
		PartDefinition trim_3 = trim.addOrReplaceChild("trim_3", CubeListBuilder.create().texOffs(16, 18).addBox(5.35F, -0.3F, -1.3F, 0.5F, 0.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.3464F, 0F));
		PartDefinition trim_4 = trim.addOrReplaceChild("trim_4", CubeListBuilder.create().texOffs(24, 18).addBox(5.35F, -0.3F, -1.3F, 0.5F, 0.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.7952F, 0F));
		PartDefinition trim_5 = trim.addOrReplaceChild("trim_5", CubeListBuilder.create().texOffs(32, 18).addBox(5.35F, -0.3F, -1.3F, 0.5F, 0.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 2.244F, 0F));
		PartDefinition trim_6 = trim.addOrReplaceChild("trim_6", CubeListBuilder.create().texOffs(40, 18).addBox(5.35F, -0.3F, -1.3F, 0.5F, 0.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 2.6928F, 0F));
		PartDefinition trim_7 = trim.addOrReplaceChild("trim_7", CubeListBuilder.create().texOffs(48, 18).addBox(5.35F, -0.3F, -1.3F, 0.5F, 0.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 3.1416F, 0F));
		PartDefinition trim_8 = trim.addOrReplaceChild("trim_8", CubeListBuilder.create().texOffs(56, 18).addBox(5.35F, -0.3F, -1.3F, 0.5F, 0.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 3.5904F, 0F));
		PartDefinition trim_9 = trim.addOrReplaceChild("trim_9", CubeListBuilder.create().texOffs(64, 18).addBox(5.35F, -0.3F, -1.3F, 0.5F, 0.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.0392F, 0F));
		PartDefinition trim_10 = trim.addOrReplaceChild("trim_10", CubeListBuilder.create().texOffs(72, 18).addBox(5.35F, -0.3F, -1.3F, 0.5F, 0.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.488F, 0F));
		PartDefinition trim_11 = trim.addOrReplaceChild("trim_11", CubeListBuilder.create().texOffs(80, 18).addBox(5.35F, -0.3F, -1.3F, 0.5F, 0.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.9368F, 0F));
		PartDefinition trim_12 = trim.addOrReplaceChild("trim_12", CubeListBuilder.create().texOffs(88, 18).addBox(5.35F, -0.3F, -1.3F, 0.5F, 0.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 5.3856F, 0F));
		PartDefinition trim_13 = trim.addOrReplaceChild("trim_13", CubeListBuilder.create().texOffs(96, 18).addBox(5.35F, -0.3F, -1.3F, 0.5F, 0.6F, 2.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 5.8344F, 0F));
		PartDefinition point_0 = crown.addOrReplaceChild("point_0", CubeListBuilder.create().texOffs(50, 11).addBox(-0.6F, -3.6F, -0.8F, 1.2F, 3.6F, 1.6F).texOffs(18, 22).addBox(-0.4F, -4.6F, -0.5F, 0.8F, 1.2F, 1F), PartPose.offset(5.2F, 0F, 0F));
		PartDefinition gem_0 = crown.addOrReplaceChild("gem_0", CubeListBuilder.create().texOffs(104, 18).addBox(-0.5F, -0.65F, -0.65F, 1F, 1.3F, 1.3F), PartPose.offset(5.9F, 2F, 0F));
		PartDefinition point_1 = crown.addOrReplaceChild("point_1", CubeListBuilder.create().texOffs(58, 11).addBox(-0.6F, -3.6F, -0.8F, 1.2F, 3.6F, 1.6F).texOffs(22, 22).addBox(-0.4F, -4.6F, -0.5F, 0.8F, 1.2F, 1F), PartPose.offsetAndRotation(3.2421F, 0F, 4.0655F, 0F, -0.8976F, 0F));
		PartDefinition gem_1 = crown.addOrReplaceChild("gem_1", CubeListBuilder.create().texOffs(110, 18).addBox(-0.5F, -0.65F, -0.65F, 1F, 1.3F, 1.3F), PartPose.offsetAndRotation(3.6786F, 2F, 4.6128F, 0F, -0.8976F, 0F));
		PartDefinition point_2 = crown.addOrReplaceChild("point_2", CubeListBuilder.create().texOffs(66, 11).addBox(-0.6F, -3.6F, -0.8F, 1.2F, 3.6F, 1.6F).texOffs(26, 22).addBox(-0.4F, -4.6F, -0.5F, 0.8F, 1.2F, 1F), PartPose.offsetAndRotation(-1.1571F, 0F, 5.0696F, 0F, -1.7952F, 0F));
		PartDefinition gem_2 = crown.addOrReplaceChild("gem_2", CubeListBuilder.create().texOffs(116, 18).addBox(-0.5F, -0.65F, -0.65F, 1F, 1.3F, 1.3F), PartPose.offsetAndRotation(-1.3129F, 2F, 5.7521F, 0F, -1.7952F, 0F));
		PartDefinition point_3 = crown.addOrReplaceChild("point_3", CubeListBuilder.create().texOffs(74, 11).addBox(-0.6F, -3.6F, -0.8F, 1.2F, 3.6F, 1.6F).texOffs(30, 22).addBox(-0.4F, -4.6F, -0.5F, 0.8F, 1.2F, 1F), PartPose.offsetAndRotation(-4.685F, 0F, 2.2562F, 0F, -2.6928F, 0F));
		PartDefinition gem_3 = crown.addOrReplaceChild("gem_3", CubeListBuilder.create().texOffs(122, 18).addBox(-0.5F, -0.65F, -0.65F, 1F, 1.3F, 1.3F), PartPose.offsetAndRotation(-5.3157F, 2F, 2.5599F, 0F, -2.6928F, 0F));
		PartDefinition point_4 = crown.addOrReplaceChild("point_4", CubeListBuilder.create().texOffs(82, 11).addBox(-0.6F, -3.6F, -0.8F, 1.2F, 3.6F, 1.6F).texOffs(34, 22).addBox(-0.4F, -4.6F, -0.5F, 0.8F, 1.2F, 1F), PartPose.offsetAndRotation(-4.685F, 0F, -2.2562F, 0F, -3.5904F, 0F));
		PartDefinition gem_4 = crown.addOrReplaceChild("gem_4", CubeListBuilder.create().texOffs(0, 22).addBox(-0.5F, -0.65F, -0.65F, 1F, 1.3F, 1.3F), PartPose.offsetAndRotation(-5.3157F, 2F, -2.5599F, 0F, -3.5904F, 0F));
		PartDefinition point_5 = crown.addOrReplaceChild("point_5", CubeListBuilder.create().texOffs(90, 11).addBox(-0.6F, -3.6F, -0.8F, 1.2F, 3.6F, 1.6F).texOffs(38, 22).addBox(-0.4F, -4.6F, -0.5F, 0.8F, 1.2F, 1F), PartPose.offsetAndRotation(-1.1571F, 0F, -5.0696F, 0F, -4.488F, 0F));
		PartDefinition gem_5 = crown.addOrReplaceChild("gem_5", CubeListBuilder.create().texOffs(6, 22).addBox(-0.5F, -0.65F, -0.65F, 1F, 1.3F, 1.3F), PartPose.offsetAndRotation(-1.3129F, 2F, -5.7521F, 0F, -4.488F, 0F));
		PartDefinition point_6 = crown.addOrReplaceChild("point_6", CubeListBuilder.create().texOffs(98, 11).addBox(-0.6F, -3.6F, -0.8F, 1.2F, 3.6F, 1.6F).texOffs(42, 22).addBox(-0.4F, -4.6F, -0.5F, 0.8F, 1.2F, 1F), PartPose.offsetAndRotation(3.2421F, 0F, -4.0655F, 0F, -5.3856F, 0F));
		PartDefinition gem_6 = crown.addOrReplaceChild("gem_6", CubeListBuilder.create().texOffs(12, 22).addBox(-0.5F, -0.65F, -0.65F, 1F, 1.3F, 1.3F), PartPose.offsetAndRotation(3.6786F, 2F, -4.6128F, 0F, -5.3856F, 0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	public static LayerDefinition justiciar() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition book = partdefinition.addOrReplaceChild("book", CubeListBuilder.create().texOffs(0, 0).addBox(-0.8F, -5F, -1F, 1.6F, 10F, 2F).texOffs(108, 0).addBox(7.1F, -1F, -1.3F, 0.6F, 2F, 2.6F).texOffs(116, 0).addBox(-4.6F, -1F, -0.95F, 2F, 2F, 0.3F), PartPose.offset(0F, 0F, 0F));
		PartDefinition cover_l = book.addOrReplaceChild("cover_l", CubeListBuilder.create().texOffs(8, 0).addBox(-7.2F, -5F, -0.4F, 7.2F, 10F, 0.8F).texOffs(26, 0).addBox(-6.8F, -4.6F, -0.625F, 6.4F, 9.2F, 0.25F).texOffs(122, 0).addBox(-7.2F, -4.6F, -0.7F, 1.2F, 1.2F, 0.3F).texOffs(0, 12).addBox(-7.2F, 3.4F, -0.7F, 1.2F, 1.2F, 0.3F).texOffs(42, 0).addBox(-6.6F, -4.6F, 0.3F, 6.4F, 9.2F, 0.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, -0.12F, 0F));
		PartDefinition cover_r = book.addOrReplaceChild("cover_r", CubeListBuilder.create().texOffs(58, 0).addBox(0F, -5F, -0.4F, 7.2F, 10F, 0.8F).texOffs(76, 0).addBox(0.4F, -4.6F, -0.625F, 6.4F, 9.2F, 0.25F).texOffs(6, 12).addBox(6F, -4.6F, -0.7F, 1.2F, 1.2F, 0.3F).texOffs(12, 12).addBox(6F, 3.4F, -0.7F, 1.2F, 1.2F, 0.3F).texOffs(92, 0).addBox(0.2F, -4.6F, 0.3F, 6.4F, 9.2F, 0.6F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.12F, 0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}
}
