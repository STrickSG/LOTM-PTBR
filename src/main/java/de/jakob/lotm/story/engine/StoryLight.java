package de.jakob.lotm.story.engine;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLand;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class StoryLight {

    public static final String KEY = "lotm_ember";
    public static final String LIGHTBANE_TAG = "lotm_story_lightbane";
    private static final String FLICKER = "lotmEmberFlicker";
    private static final String DIM = "lotmEmberDim";
    private static final int[] LIGHT = {0, 11, 13, 15, 15, 15};
    private static final int[] RADIUS = {0, 5, 7, 9, 12, 14};
    public static final int MAX_LEVEL = 5;

    private record Placed(ResourceKey<Level> dimension, List<BlockPos> blocks) {}

    private static final Map<UUID, Placed> PLACED = new HashMap<>();

    private StoryLight() {}

    public static int level(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : data.copyTag().getInt(KEY);
    }

    public static ItemStack charm(ServerPlayer player) {
        ItemStack best = ItemStack.EMPTY;
        for (ItemStack s : player.getInventory().items) if (level(s) > level(best)) best = s;
        for (ItemStack s : player.getInventory().offhand) if (level(s) > level(best)) best = s;
        return best;
    }

    public static int level(ServerPlayer player) {
        return level(charm(player));
    }

    public static int strength(ServerPlayer player) {
        int lvl = level(player);
        if (lvl <= 0) return 0;
        return Math.max(1, lvl - player.getPersistentData().getInt(DIM));
    }

    public static int radius(ServerPlayer player) {
        return RADIUS[Math.min(MAX_LEVEL, strength(player))];
    }

    public static boolean protects(LivingEntity entity) {
        return entity instanceof ServerPlayer player && level(player) > 0;
    }

    public static ItemStack makeCharm(int level) {
        ItemStack stack = new ItemStack(Items.BLAZE_POWDER);
        setLevel(stack, level);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Ember Charm").withStyle(s -> s.withItalic(false).withColor(0xFFC266)));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
        // its own texture (tools/story/paint_story_items.py: CMD_BASE + the ember_charm index)
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(731031));
        StoryItems.mark(stack);
        return stack;
    }

    public static void setLevel(ItemStack stack, int level) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putInt(KEY, Math.max(1, Math.min(MAX_LEVEL, level)));
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("A soft light that never goes out.").withStyle(s -> s.withColor(0xAAAAAA)),
                Component.literal("Strength " + "I II III IV V".split(" ")[Math.max(1, Math.min(MAX_LEVEL, level)) - 1])
                        .withStyle(s -> s.withColor(0xFFC266)))));
    }

    public static void setFlicker(ServerPlayer player, boolean flicker) {
        if (flicker) player.getPersistentData().putBoolean(FLICKER, true);
        else player.getPersistentData().remove(FLICKER);
    }

    public static void setDim(ServerPlayer player, int dim) {
        if (dim > 0) player.getPersistentData().putInt(DIM, dim);
        else player.getPersistentData().remove(DIM);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 4 != 0) return;
        ServerLevel level = player.serverLevel();
        int strength = ForsakenLand.isIn(level) && player.isAlive() && !player.isSpectator() ? strength(player) : 0;
        if (strength <= 0) {
            clear(player);
            return;
        }
        List<BlockPos> targets = new ArrayList<>();
        boolean flicker = player.getPersistentData().getBoolean(FLICKER);
        if (!flicker || player.getRandom().nextFloat() > 0.35f) {
            BlockPos head = BlockPos.containing(player.getEyePosition());
            targets.add(head);
            if (strength >= 4) {
                int r = strength >= 5 ? 7 : 5;
                targets.add(head.offset(r, 0, 0));
                targets.add(head.offset(-r, 0, 0));
                targets.add(head.offset(0, 0, r));
                targets.add(head.offset(0, 0, -r));
            }
        } else if (player.getRandom().nextInt(4) == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CANDLE_EXTINGUISH, SoundSource.PLAYERS, 0.6f, 0.6f);
        }
        place(player, level, targets, LIGHT[Math.min(MAX_LEVEL, strength)] - (flicker ? 2 : 0));
        if (player.tickCount % 20 == 0) burn(player, level, strength);
    }

    private static void place(ServerPlayer player, ServerLevel level, List<BlockPos> targets, int light) {
        Placed old = PLACED.get(player.getUUID());
        List<BlockPos> kept = new ArrayList<>();
        for (BlockPos p : targets) {
            BlockState state = level.getBlockState(p);
            boolean ours = old != null && old.dimension() == level.dimension() && old.blocks().contains(p) && state.is(Blocks.LIGHT);
            if (!state.isAir() && !ours) continue;
            BlockState want = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, Math.max(1, light));
            if (state != want) level.setBlock(p, want, 3);
            kept.add(p.immutable());
        }
        if (old != null) {
            ServerLevel oldLevel = level.getServer().getLevel(old.dimension());
            for (BlockPos p : old.blocks()) {
                if (kept.contains(p) && old.dimension() == level.dimension()) continue;
                if (oldLevel != null && oldLevel.isLoaded(p) && oldLevel.getBlockState(p).is(Blocks.LIGHT)) {
                    oldLevel.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        if (kept.isEmpty()) PLACED.remove(player.getUUID());
        else PLACED.put(player.getUUID(), new Placed(level.dimension(), kept));
    }

    private static void burn(ServerPlayer player, ServerLevel level, int strength) {
        double r = RADIUS[Math.min(MAX_LEVEL, strength)];
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(r), m -> m.isAlive() && m.distanceTo(player) <= r)) {
            boolean bane = mob.getTags().contains(LIGHTBANE_TAG);
            if (!(mob instanceof Enemy) && !bane) continue;
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, strength >= 3 ? 1 : 0, false, false));
            if (bane || strength >= 3) {
                float damage = bane ? 1.5f + strength * 0.75f : strength - 2;
                mob.hurt(level.damageSources().indirectMagic(player, player), damage);
                level.sendParticles(ParticleTypes.SMALL_FLAME, mob.getX(), mob.getY() + mob.getBbHeight() * 0.6, mob.getZ(), 4, 0.25, 0.3, 0.25, 0.01);
            }
        }
    }

    public static void clear(ServerPlayer player) {
        Placed old = PLACED.remove(player.getUUID());
        if (old == null) return;
        ServerLevel level = player.server.getLevel(old.dimension());
        if (level == null) return;
        for (BlockPos p : old.blocks()) {
            if (level.getBlockState(p).is(Blocks.LIGHT)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) clear(player);
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) clear(player);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) clear(player);
        PLACED.clear();
    }
}
