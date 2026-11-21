package de.jakob.lotm.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.paragon.handler.BodyModifications;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;
import java.util.Set;

public class BodyModificationLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private enum Part {HEAD, BODY, RIGHT_ARM, LEFT_ARM, RIGHT_LEG, LEFT_LEG}

    private record Piece(String modification, Part part, ResourceLocation texture, float x1, float y1, float z1, float x2, float y2, float z2) {}

    private static ResourceLocation block(String name) {
        return ResourceLocation.withDefaultNamespace("textures/block/" + name + ".png");
    }

    private static final ResourceLocation BLAST_FURNACE = block("blast_furnace_front_on");
    private static final ResourceLocation GOLD = block("gold_block");
    private static final ResourceLocation REDSTONE = block("redstone_block");
    private static final ResourceLocation COPPER = block("copper_block");
    private static final ResourceLocation PRISMARINE = block("prismarine");
    private static final ResourceLocation AMETHYST = block("amethyst_block");
    private static final ResourceLocation BONE = block("bone_block_side");
    private static final ResourceLocation FURNACE = block("furnace_front");
    private static final ResourceLocation CRYING_OBSIDIAN = block("crying_obsidian");
    private static final ResourceLocation IRON_BARS = block("iron_bars");
    private static final ResourceLocation OBSERVER = block("observer_front");
    private static final ResourceLocation IRON = block("iron_block");

    private static final List<Piece> PIECES = List.of(
            new Piece("cognition_speed", Part.HEAD, GOLD, -4.1f, -7f, -4.3f, 4.1f, -6.3f, -4f),
            new Piece("cognition_speed", Part.HEAD, GOLD, 4f, -6f, -1f, 4.4f, -4f, 1f),
            new Piece("cognition_speed", Part.HEAD, GOLD, -4.4f, -6f, -1f, -4f, -4f, 1f),
            new Piece("mental_resistance", Part.HEAD, AMETHYST, -2f, -7f, 4f, 2f, -3f, 4.4f),
            new Piece("artificial_gills", Part.HEAD, PRISMARINE, -4.4f, -3f, -1f, -4f, -0.5f, 1f),
            new Piece("artificial_gills", Part.HEAD, PRISMARINE, 4f, -3f, -1f, 4.4f, -0.5f, 1f),
            new Piece("lung_filters", Part.HEAD, IRON_BARS, -2.5f, -2.5f, -4.4f, 2.5f, -0.5f, -4f),
            new Piece("ocular_enhancement", Part.HEAD, OBSERVER, -3.2f, -5.2f, -4.4f, -0.8f, -2.8f, -4f),
            new Piece("muscle_microfilaments", Part.RIGHT_ARM, REDSTONE, -2f, 1f, -2.3f, 0f, 8f, -2f),
            new Piece("muscle_microfilaments", Part.LEFT_ARM, REDSTONE, 0f, 1f, -2.3f, 2f, 8f, -2f),
            new Piece("mechanical_stomach", Part.BODY, FURNACE, -2f, 8f, -2.4f, 2f, 11f, -2f),
            new Piece("sanctified_warding", Part.BODY, GOLD, -1f, 2f, -2.9f, 1f, 3.5f, -2.7f),
            new Piece("accursed_warding", Part.BODY, CRYING_OBSIDIAN, -1f, 4f, -2.9f, 1f, 5.5f, -2.7f),
            new Piece("installed_artifact", Part.BODY, AMETHYST, -1f, 5.8f, -3f, 1f, 7.6f, -2.6f),
            new Piece("propulsion", Part.RIGHT_LEG, COPPER, -1.5f, 6f, 2f, 1.5f, 11f, 3.5f),
            new Piece("propulsion", Part.LEFT_LEG, COPPER, -1.5f, 6f, 2f, 1.5f, 11f, 3.5f),
            new Piece("propulsion", Part.RIGHT_LEG, BLAST_FURNACE, -1f, 11f, 2.2f, 1f, 12.5f, 3.3f),
            new Piece("propulsion", Part.LEFT_LEG, BLAST_FURNACE, -1f, 11f, 2.2f, 1f, 12.5f, 3.3f),
            new Piece("prosthetic_left_arm", Part.LEFT_ARM, IRON, -1.1f, -2.1f, -2.1f, 3.1f, 10.1f, 2.1f),
            new Piece("prosthetic_right_arm", Part.RIGHT_ARM, IRON, -3.1f, -2.1f, -2.1f, 1.1f, 10.1f, 2.1f),
            new Piece("prosthetic_left_leg", Part.LEFT_LEG, IRON, -2.1f, -0.1f, -2.1f, 2.1f, 12.1f, 2.1f),
            new Piece("prosthetic_right_leg", Part.RIGHT_LEG, IRON, -2.1f, -0.1f, -2.1f, 2.1f, 12.1f, 2.1f),
            new Piece("bone_density", Part.RIGHT_LEG, BONE, -2.2f, 4f, -2.2f, 2.2f, 5.5f, 2.2f),
            new Piece("bone_density", Part.LEFT_LEG, BONE, -2.2f, 4f, -2.2f, 2.2f, 5.5f, 2.2f)
    );

    private static final List<String> PLATES = List.of("armour_plates_netherite", "armour_plates_diamond", "armour_plates_iron");
    private static final List<ResourceLocation> PLATE_TEXTURES = List.of(armor("netherite"), armor("diamond"), armor("iron"));

    private static ResourceLocation armor(String material) {
        return ResourceLocation.withDefaultNamespace("textures/models/armor/" + material + "_layer_1.png");
    }

    private final HumanoidModel<AbstractClientPlayer> plateModel;

    public BodyModificationLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, HumanoidModel<AbstractClientPlayer> plateModel) {
        super(parent);
        this.plateModel = plateModel;
    }

    private void renderPlates(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player, Set<String> installed) {
        if (!player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) return;
        for (int i = 0; i < PLATES.size(); i++) {
            if (BodyModifications.count(installed, PLATES.get(i)) == 0) continue;
            getParentModel().copyPropertiesTo(plateModel);
            plateModel.setAllVisible(false);
            plateModel.body.visible = true;
            plateModel.rightArm.visible = true;
            plateModel.leftArm.visible = true;
            plateModel.renderToBuffer(pose, buffer.getBuffer(RenderType.armorCutoutNoCull(PLATE_TEXTURES.get(i))), light, OverlayTexture.NO_OVERLAY);
            return;
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick, float age, float yaw, float pitch) {
        if (player.isInvisible() || !player.hasData(ModAttachments.BODY_MODIFICATIONS)) return;
        Set<String> installed = player.getData(ModAttachments.BODY_MODIFICATIONS);
        if (installed.isEmpty()) return;
        renderPlates(pose, buffer, light, player, installed);
        PlayerModel<AbstractClientPlayer> model = getParentModel();
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
        for (Piece piece : PIECES) {
            if (BodyModifications.count(installed, piece.modification()) == 0) continue;
            ModelPart part = switch (piece.part()) {
                case HEAD -> model.head;
                case BODY -> model.body;
                case RIGHT_ARM -> model.rightArm;
                case LEFT_ARM -> model.leftArm;
                case RIGHT_LEG -> model.rightLeg;
                case LEFT_LEG -> model.leftLeg;
            };
            if (!part.visible) continue;
            VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(piece.texture()));
            pose.pushPose();
            part.translateAndRotate(pose);
            pose.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
            box(pose, consumer, light, overlay, piece);
            pose.popPose();
        }
    }

    private static void box(PoseStack pose, VertexConsumer consumer, int light, int overlay, Piece piece) {
        float x1 = piece.x1(), y1 = piece.y1(), z1 = piece.z1(), x2 = piece.x2(), y2 = piece.y2(), z2 = piece.z2();
        float w = (x2 - x1) / 16f, h = (y2 - y1) / 16f, d = (z2 - z1) / 16f;
        face(pose, consumer, light, overlay, 0, 0, -1, w, h, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1);
        face(pose, consumer, light, overlay, 0, 0, 1, w, h, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2);
        face(pose, consumer, light, overlay, -1, 0, 0, d, h, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1);
        face(pose, consumer, light, overlay, 1, 0, 0, d, h, x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2);
        face(pose, consumer, light, overlay, 0, -1, 0, w, d, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
        face(pose, consumer, light, overlay, 0, 1, 0, w, d, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1);
    }

    private static void face(PoseStack pose, VertexConsumer consumer, int light, int overlay, float nx, float ny, float nz, float u, float v,
                             float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        Matrix4f matrix = pose.last().pose();
        Vector3f normal = new Vector3f(nx, ny, nz);
        pose.last().normal().transform(normal);
        normal.normalize();
        vertex(consumer, matrix, normal, light, overlay, ax, ay, az, 0, 0);
        vertex(consumer, matrix, normal, light, overlay, bx, by, bz, u, 0);
        vertex(consumer, matrix, normal, light, overlay, cx, cy, cz, u, v);
        vertex(consumer, matrix, normal, light, overlay, dx, dy, dz, 0, v);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Vector3f normal, int light, int overlay, float x, float y, float z, float u, float v) {
        consumer.addVertex(matrix, x, y, z)
                .setColor(1.0F, 1.0F, 1.0F, 1.0F)
                .setUv(u, v)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(normal.x, normal.y, normal.z);
    }
}
