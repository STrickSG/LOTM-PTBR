package de.jakob.lotm.rendering;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactHandler;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.minecraft.world.item.Items;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class SealedArtifactModels {
    private SealedArtifactModels() {
    }

    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        ModelResourceLocation location = ModelResourceLocation.inventory(BuiltInRegistries.ITEM.getKey(ModItems.SEALED_ARTIFACT.get()));
        BakedModel original = event.getModels().get(location);
        if (original != null) event.getModels().put(location, new BondedModel(original));
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.SEALED_ARTIFACT.get(), ResourceLocation.withDefaultNamespace("blocking"),
                (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0f : 0.0f));
    }

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private BondedRenderer renderer;

            @Override
            public @NotNull BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new BondedRenderer();
                return renderer;
            }
        }, ModItems.SEALED_ARTIFACT.get());
    }

    private static final class BondedRenderer extends BlockEntityWithoutLevelRenderer {
        private BondedRenderer() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(@NotNull ItemStack stack, @NotNull ItemDisplayContext displayContext, @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffer, int packedLight, int packedOverlay) {
            Item item = bondedDisplayItem(stack);
            if (item == null) return;
            ItemStack bonded = new ItemStack(item);
            if (stack.hasFoil()) bonded.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            Minecraft.getInstance().getItemRenderer().getBlockEntityRenderer().renderByItem(bonded, displayContext, poseStack, buffer, packedLight, packedOverlay);
        }
    }

    @Nullable
    public static Item bondedDisplayItem(ItemStack stack) {
        String bonded = stack.get(ModDataComponents.SEALED_ARTIFACT_BONDED);
        ResourceLocation id = bonded == null ? null : ResourceLocation.tryParse(bonded);
        if (id == null) return null;
        Item item = BuiltInRegistries.ITEM.get(id);
        return item == Items.AIR || SealedArtifactHandler.isValidBaseItem(item) ? null : item;
    }

    private static final class BondedModel extends BakedModelWrapper<BakedModel> {
        private final ItemOverrides overrides;

        private BondedModel(BakedModel original) {
            super(original);
            this.overrides = new BondedOverrides(original.getOverrides());
        }

        @Override
        public @NotNull ItemOverrides getOverrides() {
            return overrides;
        }
    }

    private static final class BondedOverrides extends ItemOverrides {
        private final ItemOverrides fallback;

        private BondedOverrides(ItemOverrides fallback) {
            this.fallback = fallback;
        }

        @Override
        public @Nullable BakedModel resolve(@NotNull BakedModel model, @NotNull ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
            Item item = bondedDisplayItem(stack);
            if (item instanceof ShieldItem) {
                BakedModel base = Minecraft.getInstance().getItemRenderer().getItemModelShaper().getItemModel(item);
                BakedModel bonded = base.getOverrides().resolve(base, stack, level, entity, seed);
                if (bonded != null) return bonded;
            }
            if (item != null) {
                BakedModel bonded = Minecraft.getInstance().getItemRenderer().getModel(new ItemStack(item), level, entity, seed);
                if (bonded != null) return bonded;
            }
            return fallback.resolve(model, stack, level, entity, seed);
        }
    }
}
