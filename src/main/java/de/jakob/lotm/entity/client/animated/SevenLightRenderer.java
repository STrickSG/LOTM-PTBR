package de.jakob.lotm.entity.client.animated;

import de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;

public class SevenLightRenderer extends BbMobRenderer<SevenLightEntity> {

    public SevenLightRenderer(EntityRendererProvider.Context context, String modelId) {
        super(context, modelId, 0.5f, 1f);
    }

    public static EntityRendererProvider<SevenLightEntity> of(String modelId) {
        return ctx -> new SevenLightRenderer(ctx, modelId);
    }

    @Override
    protected int getBlockLightLevel(SevenLightEntity entity, BlockPos pos) {
        return 15;
    }
}
