package de.jakob.lotm.entity.client.ability_entities.demoness_pathway;

import de.jakob.lotm.entity.custom.ability_entities.demoness_pathway.DemonessSnakeEntity;
import net.minecraft.client.model.SilverfishModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class DemonessSnakeRenderer extends MobRenderer<DemonessSnakeEntity, SilverfishModel<DemonessSnakeEntity>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/silverfish.png");

    public DemonessSnakeRenderer(EntityRendererProvider.Context context) {
        super(context, new SilverfishModel<>(context.bakeLayer(ModelLayers.SILVERFISH)), 0.3f);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull DemonessSnakeEntity entity) {
        return TEXTURE;
    }
}
