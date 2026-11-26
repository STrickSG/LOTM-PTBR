package de.jakob.lotm.entity.client.mother;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SilverfishRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Silverfish;
import org.jetbrains.annotations.NotNull;

public class MotherBroodRenderer extends SilverfishRenderer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/mother/brood.png");

    public MotherBroodRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.8f;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull Silverfish entity) {
        return TEXTURE;
    }
}
