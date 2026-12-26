package de.jakob.lotm.block.entity;

import de.jakob.lotm.addons.beyonderLawOfConvergence.CharacteristicTracker;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.beyonders.potions.*;
import de.jakob.lotm.block.ModBlockEntities;
import de.jakob.lotm.block.custom.BrewingCauldronBlock;
import de.jakob.lotm.events.LuckHandler;
import de.jakob.lotm.gamerule.ModGameRules;
import de.jakob.lotm.gui.custom.brewing_cauldron.BrewingCauldronMenu;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;
import de.jakob.lotm.beyonders.artifacts.ArtifactFormationHandler;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BrewingCauldronBlockEntity extends BlockEntity implements MenuProvider {
    private static final int SLOT_COUNT = 7;

    private static final int INPUT_SLOT_SUPP_1 = 5;
    private static final int INPUT_SLOT_SUPP_2 = 0;
    private static final int INPUT_SLOT_SUPP_3 = 1;
    private static final int INPUT_SLOT_SUPP_4 = 6;
    private static final int[] SUPPLEMENTARY_SLOTS = {
            INPUT_SLOT_SUPP_1, INPUT_SLOT_SUPP_2, INPUT_SLOT_SUPP_3, INPUT_SLOT_SUPP_4
    };
    private static final int INPUT_SLOT_MAIN = 2;
    private static final int INPUT_SLOT_RECIPE = 4;
    private static final int OUTPUT_SLOT = 3;

    public static final int BASE_LIQUID_COLOR = 0x4A3D66;

    public static final float LIQUID_FLOOR = 4f / 16f;

    public final ItemStackHandler itemHandler = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if(level != null && !level.isClientSide()) {
                level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
            }
        }
    };

    protected final ContainerData data;
    private int progress = 0;
    private int maxProgress = 144;
    @Nullable
    private UUID brewerId;

    public BrewingCauldronBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.BREWING_BLOCK_BE.get(), pos, blockState);
        data = new ContainerData() {
            @Override
            public int get(int index) {
                return switch(index) {
                    case 0 -> BrewingCauldronBlockEntity.this.progress;
                    case 1 -> BrewingCauldronBlockEntity.this.maxProgress;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                switch(index) {
                    case 0 -> BrewingCauldronBlockEntity.this.progress = value;
                    case 1 -> BrewingCauldronBlockEntity.this.maxProgress = value;
                }
            }

            @Override
            public int getCount() {
                return 2;
            }
        };
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.lotmcraft.brewing_cauldron");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {
        brewerId = player.getUUID();
        return new BrewingCauldronMenu(i, inventory, this, this.data);
    }

    public void drops() {
        if(this.level == null)
            return;

        SimpleContainer inventory = new SimpleContainer(itemHandler.getSlots());
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            inventory.setItem(i, itemHandler.getStackInSlot(i));
        }

        Containers.dropContents(this.level, this.worldPosition, inventory);
    }

    @Override
    protected void saveAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        pTag.put("inventory", itemHandler.serializeNBT(pRegistries));
        pTag.putInt("brewing_cauldron.progress", progress);
        pTag.putInt("brewing_cauldron.max_progress", maxProgress);

        super.saveAdditional(pTag, pRegistries);
    }

    @Override
    protected void loadAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        super.loadAdditional(pTag, pRegistries);

        if (pTag.contains("inventory")) {
            CompoundTag inv = pTag.getCompound("inventory").copy();
            inv.putInt("Size", itemHandler.getSlots());
            itemHandler.deserializeNBT(pRegistries, inv);
        }

        progress = pTag.getInt("brewing_cauldron.progress");
        maxProgress = pTag.getInt("brewing_cauldron.max_progress");
        visualsDirty = true;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries) {
        return saveWithoutMetadata(pRegistries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void tick(Level level, BlockPos blockPos, BlockState blockState) {
        if(level.isClientSide) {
            return;
        }

        boolean brewing = hasRecipe();
        boolean finished = false;
        if(brewing) {
            increaseCraftingProgress();
            setChanged(level, blockPos, blockState);

            if(hasCraftingFinished()) {
                craftItem(level);
                resetProgress();
                brewing = false;
                finished = true;
            }
        } else {
            resetProgress();
        }
        updateBrewingState(level, blockPos, brewing, finished);
    }

    private void updateBrewingState(Level level, BlockPos pos, boolean brewing, boolean finished) {
        BlockState state = level.getBlockState(pos);
        if (!state.hasProperty(BrewingCauldronBlock.BREWING) || state.getValue(BrewingCauldronBlock.BREWING) == brewing) return;
        level.setBlock(pos, state.setValue(BrewingCauldronBlock.BREWING, brewing), Block.UPDATE_CLIENTS);

        if (brewing) {
            level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.45f, 1.35f);
            level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.5f, 0.7f);
        } else if (!finished) {
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.3f, 1.4f);
        }
    }

    @Nullable
    private BeyonderPotion findPotion() {
        List<ItemStack> supplementaryStacks = new ArrayList<>();
        for (int slot : SUPPLEMENTARY_SLOTS) {
            ItemStack stack = itemHandler.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                supplementaryStacks.add(stack);
            }
        }
        return PotionRecipes.getByIngredients(
                supplementaryStacks,
                itemHandler.getStackInSlot(INPUT_SLOT_MAIN)
        );
    }

    private void craftItem(Level level) {
        BeyonderPotion potion = findPotion();

        if(potion == null)
            return;
        ItemStack mainIngredient = itemHandler.getStackInSlot(INPUT_SLOT_MAIN);
        if (level instanceof ServerLevel server && ArtifactFormationHandler.expired(mainIngredient, level.getGameTime())) {
            itemHandler.setStackInSlot(INPUT_SLOT_MAIN, ArtifactFormationHandler.formSingle(server, worldPosition.getCenter(), mainIngredient));
            return;
        }
        CorruptedCharacteristics.Corruption corruption = level.getGameRules().getBoolean(ModGameRules.DO_CORRUPT_CHAR) ? CorruptedCharacteristics.read(mainIngredient) : null;

        for (int slot : SUPPLEMENTARY_SLOTS) {
            CharacteristicTracker.forget(level.getServer(), itemHandler.getStackInSlot(slot));
            itemHandler.setStackInSlot(slot, ItemStack.EMPTY);
        }
        CharacteristicTracker.forget(level.getServer(), mainIngredient);
        itemHandler.setStackInSlot(INPUT_SLOT_MAIN, ItemStack.EMPTY);

        if (!BeyonderData.playerMap.check(potion.getPathway(), potion.getSequence())) {
            playFinishEffects(level, false, pathwayColor(potion.getPathway()));
            return;
        }
        ItemStack result = new ItemStack(potion, 1);
        if (corruption != null) CorruptedCharacteristics.attach(result, corruption.pathway(), corruption.tier());
        // brewed from a formula the story handed out: the potion counts as a story item (kept on death, returned
        // after a failed advancement in story mode)
        if (de.jakob.lotm.story.engine.StoryItems.isStoryItem(itemHandler.getStackInSlot(INPUT_SLOT_RECIPE)))
            de.jakob.lotm.story.engine.StoryItems.mark(result);
        ServerPlayer brewer = brewingPlayer(level);
        if (brewer != null) LuckHandler.onBeyonderBrew(brewer, result, worldPosition);
        if (result.isEmpty()) itemHandler.setStackInSlot(INPUT_SLOT_RECIPE, ItemStack.EMPTY);
        itemHandler.setStackInSlot(OUTPUT_SLOT, result.isEmpty() ? ItemStack.EMPTY : result);
        playFinishEffects(level, !result.isEmpty(), pathwayColor(potion.getPathway()));
        if (brewer != null && brewer.containerMenu instanceof BrewingCauldronMenu menu && menu.blockEntity == this) {
            brewer.containerMenu.broadcastChanges();
        }
    }

    private void playFinishEffects(Level level, boolean success, int rgb) {
        if (!(level instanceof ServerLevel server)) return;
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY() + 0.8;
        double z = worldPosition.getZ() + 0.5;

        if (success) {
            server.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1.0f, 0.9f);
            server.playSound(null, worldPosition, SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.BLOCKS, 0.6f, 1.3f);
            server.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2f, 0.8f);

            server.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | rgb),
                    x, y, z, 45, 0.25, 0.2, 0.25, 1.0);
            server.sendParticles(dust(rgb, 1.3f), x, y + 0.2, z, 30, 0.35, 0.35, 0.35, 0.0);
            server.sendParticles(ParticleTypes.END_ROD, x, y, z, 14, 0.05, 0.05, 0.05, 0.09);
            server.sendParticles(ParticleTypes.ENCHANT, x, y + 0.4, z, 40, 0.4, 0.4, 0.4, 0.6);
        } else {
            server.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8f, 0.7f);
            server.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 0.6f);
            server.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 14, 0.2, 0.1, 0.2, 0.03);
            server.sendParticles(ParticleTypes.SMOKE, x, y, z, 20, 0.25, 0.1, 0.25, 0.02);
            server.sendParticles(ParticleTypes.SQUID_INK, x, y, z, 6, 0.2, 0.05, 0.2, 0.02);
        }
    }

    @Nullable
    private ServerPlayer brewingPlayer(Level level) {
        if (brewerId != null && level.getServer() != null) {
            ServerPlayer opened = level.getServer().getPlayerList().getPlayer(brewerId);
            if (opened != null && opened.level() == level) return opened;
        }
        if (!(level instanceof ServerLevel server)) return null;
        AABB area = new AABB(worldPosition).inflate(8);
        ServerPlayer nearest = null;
        double best = 64;
        for (ServerPlayer player : server.getEntitiesOfClass(ServerPlayer.class, area)) {
            if (player.containerMenu instanceof BrewingCauldronMenu menu && menu.blockEntity == this) return player;
            double dist = player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5);
            if (dist < best) {
                best = dist;
                nearest = player;
            }
        }
        return nearest;
    }

    private void resetProgress() {
        progress = 0;
        maxProgress = 72;
    }

    private boolean hasCraftingFinished() {
        return this.progress >= this.maxProgress;
    }

    private void increaseCraftingProgress() {
        progress++;
    }

    private boolean hasRecipe() {
        BeyonderPotion potion = findPotion();

        if (itemHandler.getStackInSlot(INPUT_SLOT_MAIN)
                .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .contains("VoidSummonTime")) {
            return false;
        }
        if(potion == null)
            return false;

        ItemStack recipeItem = itemHandler.getStackInSlot(INPUT_SLOT_RECIPE);
        // A Card of Blasphemy works as the recipe of any sequence of its pathway
        if(recipeItem.getItem() instanceof de.jakob.lotm.beyonders.blasphemy.BlasphemyCardItem card) {
            if(!card.getPathway().equals(potion.getPathway()) || !card.coversSequence(potion.getSequence())) {
                return false;
            }
        } else if(recipeItem.getItem() instanceof de.jakob.lotm.beyonders.potions.CompleteFormulaItem formula) {
            // the Complete Formula holds the recipe of its sequence
            if(!formula.getPathway().equals(potion.getPathway()) || formula.getSequence() != potion.getSequence()) {
                return false;
            }
        } else {
            if(recipeItem.isEmpty() || !(recipeItem.getItem() instanceof PotionRecipeItem recipe)) {
                return false;
            }

            if(recipe.getRecipe() == null || recipe.getRecipe().potion().getSequence() != potion.getSequence() || !recipe.getRecipe().potion().getPathway().equals(potion.getPathway())) {
                return false;
            }
        }

        if (!itemHandler.getStackInSlot(OUTPUT_SLOT).isEmpty()) return false;
        return true;
    }

    public static int pathwayColor(String pathway) {
        PathwayInfos info = BeyonderData.pathwayInfos.get(pathway);
        return info == null ? 0xA070E0 : info.color() & 0xFFFFFF;
    }

    private static DustParticleOptions dust(int rgb, float scale) {
        return new DustParticleOptions(new Vector3f(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f), scale);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Client-side visual state (read by BrewingCauldronBlockEntityRenderer and BrewingCauldronScreen)
    // ------------------------------------------------------------------------------------------------------------

    private boolean visualsDirty = true;
    private boolean visualsInitialized;
    private long finishAnimStart = Long.MIN_VALUE;
    private int potionColor = BASE_LIQUID_COLOR;
    @Nullable
    private BeyonderPotion visualPotion;
    private int ingredientCount;
    private boolean outputReady;
    private final List<ItemStack> floatingIngredients = new ArrayList<>();
    private ItemStack outputStack = ItemStack.EMPTY;

    private float brewAnim, brewAnimO;
    private float fill = LIQUID_FLOOR, fillO = LIQUID_FLOOR;
    private float swirl, swirlO;
    private float outputAnim, outputAnimO;
    private float colR = 0.29f, colG = 0.24f, colB = 0.40f;
    private float colRO = colR, colGO = colG, colBO = colB;

    public void clientTick(Level level, BlockPos pos, BlockState state) {
        if (visualsDirty) {
            boolean wasReady = outputReady;
            refreshVisuals();
            // the "brewfinish" flourish only plays when a brew completes in view, not when a chunk loads
            if (visualsInitialized && !wasReady && outputReady) finishAnimStart = level.getGameTime();
            visualsInitialized = true;
        }
        boolean brewing = isBrewingState(state);

        if (brewing) {
            if (progress < maxProgress) progress++;
        } else {
            progress = 0;
        }

        brewAnimO = brewAnim;
        brewAnim += ((brewing ? 1f : 0f) - brewAnim) * 0.08f;

        fillO = fill;
        fill += (targetFill() - fill) * 0.08f;

        swirlO = swirl;
        swirl += 0.4f + 6f * brewAnim;
        if (swirl > 360f) {
            swirl -= 360f;
            swirlO -= 360f;
        }

        outputAnimO = outputAnim;
        outputAnim += ((outputReady ? 1f : 0f) - outputAnim) * (outputReady ? 0.06f : 0.3f);

        int target;
        if (brewing) {
            target = lerpColor(BASE_LIQUID_COLOR, potionColor, Mth.clamp(getProgressFraction(0f) * 1.3f, 0f, 1f));
        } else if (outputReady && ingredientCount == 0) {
            target = potionColor;
        } else {
            target = BASE_LIQUID_COLOR;
        }
        colRO = colR; colGO = colG; colBO = colB;
        colR += (((target >> 16) & 0xFF) / 255f - colR) * 0.1f;
        colG += (((target >> 8) & 0xFF) / 255f - colG) * 0.1f;
        colB += ((target & 0xFF) / 255f - colB) * 0.1f;

        spawnAmbientParticles(level, pos, brewing);
    }

    private float targetFill() {
        if (ingredientCount > 0) return 6.5f / 16f + Math.min(ingredientCount, 5) * (1.1f / 16f);
        if (outputReady) return 11f / 16f;
        return LIQUID_FLOOR;
    }

    private void refreshVisuals() {
        visualsDirty = false;
        floatingIngredients.clear();
        ingredientCount = 0;
        ItemStack main = itemHandler.getStackInSlot(INPUT_SLOT_MAIN);
        if (!main.isEmpty()) {
            floatingIngredients.add(main.copyWithCount(1));
            ingredientCount++;
        }
        for (int slot : SUPPLEMENTARY_SLOTS) {
            ItemStack stack = itemHandler.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                floatingIngredients.add(stack.copyWithCount(1));
                ingredientCount++;
            }
        }

        outputStack = itemHandler.getStackInSlot(OUTPUT_SLOT).copy();
        outputReady = !outputStack.isEmpty();

        BeyonderPotion potion = null;
        if (ingredientCount > 0) {
            try {
                potion = findPotion();
            } catch (RuntimeException ignored) {
            }
        }
        if (potion == null && outputStack.getItem() instanceof BeyonderPotion out) potion = out;
        visualPotion = potion;
        potionColor = potion != null ? pathwayColor(potion.getPathway()) : BASE_LIQUID_COLOR;
    }

    private void spawnAmbientParticles(Level level, BlockPos pos, boolean brewing) {
        RandomSource rand = level.random;
        float surface = fill;
        boolean hasLiquid = surface > LIQUID_FLOOR + 0.03f;
        double cx = pos.getX() + 0.5, cz = pos.getZ() + 0.5;
        double sy = pos.getY() + surface + 0.02;
        int rgb = getLiquidColor(1f);

        if (brewing) {
            float p = getProgressFraction(0f);
            float intensity = 0.6f + 0.8f * p;

            if (hasLiquid && rand.nextFloat() < 0.55f * intensity) {
                double[] o = randomInDisc(rand, 0.36);
                level.addParticle(ParticleTypes.BUBBLE_POP, cx + o[0], sy, cz + o[1], 0, 0.02, 0);
            }
            if (rand.nextFloat() < 0.3f * intensity) {
                double[] o = randomInDisc(rand, 0.3);
                level.addParticle(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | rgb),
                        cx + o[0], sy + 0.05, cz + o[1], 0, 0.06, 0);
            }
            if (level.getGameTime() % 2 == 0) {
                for (int k = 0; k < 2; k++) {
                    double a = Math.toRadians(swirl * 1.5 + k * 180);
                    double r = 0.30 - 0.12 * p;
                    level.addParticle(dust(rgb, 0.6f), cx + Math.cos(a) * r, sy + 0.08 + 0.1 * p, cz + Math.sin(a) * r, 0, 0, 0);
                }
            }
            if (rand.nextFloat() < 0.07f + 0.08f * p) {
                double[] o = randomInDisc(rand, 0.25);
                level.addParticle(ParticleTypes.WHITE_SMOKE, cx + o[0], sy + 0.15, cz + o[1], 0, 0.035, 0);
            }
            if (p > 0.75f && rand.nextFloat() < 0.35f) {
                double[] o = randomInDisc(rand, 0.3);
                level.addParticle(ParticleTypes.WITCH, cx + o[0], sy + 0.1, cz + o[1], 0, 0.05, 0);
            }
            if (rand.nextFloat() < 0.4f) {
                level.addParticle(ParticleTypes.SMALL_FLAME,
                        cx + (rand.nextDouble() - 0.5) * 0.55, pos.getY() + 0.05, cz + (rand.nextDouble() - 0.5) * 0.55,
                        0, 0.004, 0);
            }

            if (rand.nextFloat() < 0.08f * intensity) {
                level.playLocalSound(cx, sy, cz, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS,
                        0.5f + rand.nextFloat() * 0.3f, 0.7f + rand.nextFloat() * 0.5f, false);
            }
            if (rand.nextFloat() < 0.02f) {
                level.playLocalSound(cx, pos.getY() + 0.1, cz, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS,
                        0.4f, 0.9f + rand.nextFloat() * 0.3f, false);
            }
        } else if (outputReady) {
            if (rand.nextFloat() < 0.15f) {
                double[] o = randomInDisc(rand, 0.3);
                level.addParticle(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | potionColor),
                        cx + o[0], sy + 0.05, cz + o[1], 0, 0.03, 0);
            }
            if (rand.nextFloat() < 0.05f) {
                level.addParticle(ParticleTypes.END_ROD, cx + (rand.nextDouble() - 0.5) * 0.4,
                        pos.getY() + 1.0 + rand.nextDouble() * 0.4, cz + (rand.nextDouble() - 0.5) * 0.4, 0, 0.01, 0);
            }
        } else if (hasLiquid && rand.nextFloat() < 0.03f) {
            double[] o = randomInDisc(rand, 0.35);
            level.addParticle(ParticleTypes.BUBBLE_POP, cx + o[0], sy, cz + o[1], 0, 0.01, 0);
        }
    }

    private static double[] randomInDisc(RandomSource rand, double radius) {
        double a = rand.nextDouble() * Math.PI * 2;
        double r = Math.sqrt(rand.nextDouble()) * radius;
        return new double[]{Math.cos(a) * r, Math.sin(a) * r};
    }

    private static int lerpColor(int from, int to, float t) {
        int r = (int) Mth.lerp(t, (from >> 16) & 0xFF, (to >> 16) & 0xFF);
        int g = (int) Mth.lerp(t, (from >> 8) & 0xFF, (to >> 8) & 0xFF);
        int b = (int) Mth.lerp(t, from & 0xFF, to & 0xFF);
        return (r << 16) | (g << 8) | b;
    }

    private static boolean isBrewingState(BlockState state) {
        return state.hasProperty(BrewingCauldronBlock.BREWING) && state.getValue(BrewingCauldronBlock.BREWING);
    }

    public boolean isBrewingVisual() {
        return isBrewingState(getBlockState());
    }

    public float getBrewAnim(float pt) {
        return Mth.lerp(pt, brewAnimO, brewAnim);
    }

    public float getFinishAnimSeconds(float pt) {
        if (finishAnimStart == Long.MIN_VALUE || level == null) return -1f;
        return (level.getGameTime() - finishAnimStart + pt) / 20f;
    }

    public float getFill(float pt) {
        return Mth.lerp(pt, fillO, fill);
    }

    public float getSwirl(float pt) {
        return Mth.lerp(pt, swirlO, swirl);
    }

    public float getOutputAnim(float pt) {
        return Mth.lerp(pt, outputAnimO, outputAnim);
    }

    public float getProgressFraction(float pt) {
        if (maxProgress <= 0 || !isBrewingVisual()) return 0f;
        return Mth.clamp((progress + pt) / maxProgress, 0f, 1f);
    }

    public int getLiquidColor(float pt) {
        int r = Mth.clamp((int) (Mth.lerp(pt, colRO, colR) * 255f), 0, 255);
        int g = Mth.clamp((int) (Mth.lerp(pt, colGO, colG) * 255f), 0, 255);
        int b = Mth.clamp((int) (Mth.lerp(pt, colBO, colB) * 255f), 0, 255);
        return (r << 16) | (g << 8) | b;
    }

    public int getPotionColor() {
        return potionColor;
    }

    @Nullable
    public BeyonderPotion getVisualPotion() {
        return visualPotion;
    }

    public List<ItemStack> getFloatingIngredients() {
        return floatingIngredients;
    }

    public ItemStack getOutputStack() {
        return outputStack;
    }

    public boolean hasLiquid(float pt) {
        return getFill(pt) > LIQUID_FLOOR + 0.01f;
    }
}
