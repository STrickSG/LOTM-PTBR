package de.jakob.lotm.beyonders.abilities.paragon.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class SchematicHandler {
    public static final int ROTATE_CW = 0;
    public static final int ROTATE_CCW = 1;
    public static final int MIRROR = 2;
    public static final int MOVE = 3;
    public static final int MOVE_HERE = 4;
    public static final int REMOVE = 5;
    public static final int BUILD = 6;

    private static final int MAX_SIZE = 64;
    private static final String FLIGHT_TAG = "lotm_schematic_flight";
    private static final DustParticleOptions FIRST = new DustParticleOptions(new Vector3f(0.3f, 0.9f, 1f), 1.2f);
    private static final DustParticleOptions SECOND = new DustParticleOptions(new Vector3f(1f, 0.6f, 0.2f), 1.2f);
    private static final DustParticleOptions EDGE = new DustParticleOptions(new Vector3f(0.95f, 0.95f, 0.95f), 0.8f);

    private record Selection(String dimension, BlockPos first, BlockPos second) {
    }

    private record Task(BlockPos pos, BlockState state) {
    }

    private static final class Flight {
        final Entity display;
        final Vec3 from;
        final BlockPos target;
        final BlockState state;
        final ItemStack paid;
        final int duration;
        int age;

        Flight(Entity display, Vec3 from, BlockPos target, BlockState state, ItemStack paid, int duration) {
            this.display = display;
            this.from = from;
            this.target = target;
            this.state = state;
            this.paid = paid;
            this.duration = duration;
        }
    }

    private static final class Build {
        final ServerLevel level;
        final Deque<Task> tasks;
        final Map<String, Integer> missing = new LinkedHashMap<>();
        final List<Flight> flights = new ArrayList<>();
        int placed;

        Build(ServerLevel level, Deque<Task> tasks) {
            this.level = level;
            this.tasks = tasks;
        }
    }

    private static final Map<UUID, Selection> SELECTIONS = new HashMap<>();
    private static final Map<UUID, Build> BUILDS = new HashMap<>();
    private static final Set<UUID> FLYING = new HashSet<>();

    private SchematicHandler() {
    }

    public static void select(ServerPlayer player) {
        UUID id = player.getUUID();
        String dimension = player.level().dimension().location().toString();
        if (player.isShiftKeyDown()) {
            SELECTIONS.remove(id);
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.manufacturing_authority.selection_cleared").withStyle(ChatFormatting.GRAY));
            return;
        }
        Selection selection = SELECTIONS.get(id);
        if (selection != null && !selection.dimension().equals(dimension)) selection = null;
        BlockPos target = AbilityUtil.getTargetBlock(player, 64, false);
        if (selection == null || selection.first() == null) {
            SELECTIONS.put(id, new Selection(dimension, target, null));
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.manufacturing_authority.first_corner",
                    target.getX(), target.getY(), target.getZ()).withStyle(ChatFormatting.AQUA));
            return;
        }
        if (selection.second() == null) {
            BlockPos first = selection.first();
            int sx = Math.abs(target.getX() - first.getX()) + 1;
            int sy = Math.abs(target.getY() - first.getY()) + 1;
            int sz = Math.abs(target.getZ() - first.getZ()) + 1;
            if (sx > MAX_SIZE || sy > MAX_SIZE || sz > MAX_SIZE) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.manufacturing_authority.too_large", MAX_SIZE).withStyle(ChatFormatting.RED));
                return;
            }
            SELECTIONS.put(id, new Selection(dimension, first, target));
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.manufacturing_authority.second_corner", sx, sy, sz).withStyle(ChatFormatting.GOLD));
            return;
        }
        save(player, selection);
    }

    private static void save(ServerPlayer player, Selection selection) {
        ServerLevel level = player.serverLevel();
        BlockPos min = BlockPos.min(selection.first(), selection.second());
        BlockPos max = BlockPos.max(selection.first(), selection.second());
        int sx = max.getX() - min.getX() + 1;
        int sy = max.getY() - min.getY() + 1;
        int sz = max.getZ() - min.getZ() + 1;
        List<String> palette = new ArrayList<>();
        Map<BlockState, Integer> indices = new HashMap<>();
        palette.add(SchematicData.encode(Blocks.AIR.defaultBlockState()));
        indices.put(Blocks.AIR.defaultBlockState(), 0);
        int[] blocks = new int[sx * sy * sz];
        boolean any = false;
        for (int y = 0; y < sy; y++) {
            for (int z = 0; z < sz; z++) {
                for (int x = 0; x < sx; x++) {
                    BlockState state = level.getBlockState(min.offset(x, y, z));
                    if (state.isAir() || state.is(Blocks.BEDROCK) || state.is(Blocks.STRUCTURE_VOID)) continue;
                    Integer index = indices.get(state);
                    if (index == null) {
                        index = palette.size();
                        palette.add(SchematicData.encode(state));
                        indices.put(state, index);
                    }
                    blocks[(y * sz + z) * sx + x] = index;
                    any = true;
                }
            }
        }
        if (!any) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.manufacturing_authority.empty_schematic").withStyle(ChatFormatting.RED));
            return;
        }
        SELECTIONS.remove(player.getUUID());
        SchematicData data = new SchematicData(palette, sx, sy, sz, blocks);
        ItemStack schematic = new ItemStack(ModItems.PARAGON_SCHEMATIC.get());
        schematic.set(ModDataComponents.SCHEMATIC_DATA, data);
        if (!player.getInventory().add(schematic)) player.drop(schematic, false);
        level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.6f);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.manufacturing_authority.saved", sx, sy, sz, data.blockCount()).withStyle(ChatFormatting.GREEN));
    }

    public static void place(ServerPlayer player, ItemStack stack, BlockPos anchor) {
        SchematicPlacement current = stack.get(ModDataComponents.SCHEMATIC_PLACEMENT);
        String dimension = player.level().dimension().location().toString();
        SchematicPlacement placement = current == null ? new SchematicPlacement(dimension, anchor, 0, false)
                : new SchematicPlacement(dimension, anchor, current.rotation(), current.mirror());
        stack.set(ModDataComponents.SCHEMATIC_PLACEMENT, placement);
        AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.paragon_schematic.placed", anchor.getX(), anchor.getY(), anchor.getZ()).withStyle(ChatFormatting.AQUA));
    }

    public static void action(ServerPlayer player, int hand, int action, int value) {
        ItemStack stack = player.getItemInHand(hand == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        SchematicData data = stack.get(ModDataComponents.SCHEMATIC_DATA);
        if (!stack.is(ModItems.PARAGON_SCHEMATIC.get()) || data == null) return;
        SchematicPlacement placement = stack.get(ModDataComponents.SCHEMATIC_PLACEMENT);
        if (action == MOVE_HERE) {
            place(player, stack, player.blockPosition());
            return;
        }
        if (action == BUILD && BUILDS.containsKey(player.getUUID())) {
            finish(player.getUUID(), BUILDS.remove(player.getUUID()), true);
            return;
        }
        if (placement == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.paragon_schematic.no_placement").withStyle(ChatFormatting.RED));
            return;
        }
        switch (action) {
            case ROTATE_CW -> stack.set(ModDataComponents.SCHEMATIC_PLACEMENT, placement.rotated(1));
            case ROTATE_CCW -> stack.set(ModDataComponents.SCHEMATIC_PLACEMENT, placement.rotated(3));
            case MIRROR -> stack.set(ModDataComponents.SCHEMATIC_PLACEMENT, placement.mirrored());
            case MOVE -> stack.set(ModDataComponents.SCHEMATIC_PLACEMENT, placement.withAnchor(placement.anchor().relative(Direction.from3DDataValue(value))));
            case REMOVE -> stack.remove(ModDataComponents.SCHEMATIC_PLACEMENT);
            case BUILD -> build(player, data, placement);
        }
    }

    private static boolean canBuild(ServerPlayer player) {
        if (player.isCreative()) return true;
        return "paragon".equals(BeyonderData.getPathway(player)) && BeyonderData.getSequence(player) <= 2;
    }

    private static boolean free(BlockState current) {
        return current.isAir() || current.canBeReplaced() || !current.getFluidState().isEmpty() && current.getBlock() == current.getFluidState().createLegacyBlock().getBlock();
    }

    private static void build(ServerPlayer player, SchematicData data, SchematicPlacement placement) {
        if (!canBuild(player)) {
            AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.paragon_schematic.cannot_build").withStyle(ChatFormatting.RED));
            return;
        }
        if (!placement.dimension().equals(player.level().dimension().location().toString())) {
            AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.paragon_schematic.other_dimension").withStyle(ChatFormatting.RED));
            return;
        }
        ServerLevel level = player.serverLevel();
        List<Task> solid = new ArrayList<>();
        List<Task> attached = new ArrayList<>();
        for (int index : data.filled()) {
            BlockPos pos = data.world(index, placement);
            BlockState state = data.worldState(index, placement);
            BlockState current = level.getBlockState(pos);
            if (current.equals(state) || !free(current) || SchematicData.cost(state) == null) continue;
            (state.isCollisionShapeFullBlock(level, pos) ? solid : attached).add(new Task(pos, state));
        }
        solid.sort((a, b) -> a.pos().getY() - b.pos().getY());
        attached.sort((a, b) -> a.pos().getY() - b.pos().getY());
        Deque<Task> tasks = new ArrayDeque<>(solid);
        tasks.addAll(attached);
        if (tasks.isEmpty()) {
            AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.paragon_schematic.complete").withStyle(ChatFormatting.GREEN));
            return;
        }
        BUILDS.put(player.getUUID(), new Build(level, tasks));
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1f, 1.4f);
        AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.paragon_schematic.building", tasks.size()).withStyle(ChatFormatting.AQUA));
    }

    private static int rate(ServerPlayer player) {
        int sequence = BeyonderData.getSequence(player);
        if (sequence <= 0) return 16;
        if (sequence <= 1) return 8;
        return 4;
    }

    private static ItemStack pay(ServerPlayer player, BlockState state) {
        ItemStack cost = SchematicData.cost(state);
        if (cost == null) return null;
        if (cost.isEmpty() || player.isCreative()) return ItemStack.EMPTY;
        int have = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(cost.getItem())) have += stack.getCount();
        }
        if (have < cost.getCount()) return null;
        int left = cost.getCount();
        for (ItemStack stack : player.getInventory().items) {
            if (left <= 0) break;
            if (!stack.is(cost.getItem())) continue;
            int take = Math.min(left, stack.getCount());
            stack.shrink(take);
            left -= take;
        }
        if (cost.is(Items.WATER_BUCKET) || cost.is(Items.LAVA_BUCKET)) {
            ItemStack bucket = new ItemStack(Items.BUCKET);
            if (!player.getInventory().add(bucket)) player.drop(bucket, false);
        }
        return cost;
    }

    private static Entity spawnDisplay(ServerLevel level, BlockState state, Vec3 at) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:block_display");
        tag.put("block_state", NbtUtils.writeBlockState(state));
        tag.putInt("teleport_duration", 2);
        Entity display = EntityType.loadEntityRecursive(tag, level, entity -> {
            entity.moveTo(at.x, at.y, at.z, 0, 0);
            return entity;
        });
        if (display == null) return null;
        display.addTag(FLIGHT_TAG);
        FLYING.add(display.getUUID());
        level.addFreshEntity(display);
        return display;
    }

    private static void land(Build build, Flight flight, ServerPlayer player) {
        if (flight.display != null) {
            FLYING.remove(flight.display.getUUID());
            flight.display.discard();
        }
        BlockState current = build.level.getBlockState(flight.target);
        if (free(current)) {
            build.level.setBlock(flight.target, flight.state, 3);
            build.placed++;
            return;
        }
        if (flight.paid.isEmpty()) return;
        ItemStack refund = flight.paid.copy();
        if (player != null) {
            if (!player.getInventory().add(refund)) player.drop(refund, false);
        } else {
            Vec3 center = flight.target.getCenter();
            build.level.addFreshEntity(new ItemEntity(build.level, center.x, center.y + 1, center.z, refund));
        }
    }

    private static void finish(UUID id, Build build, boolean cancelled) {
        ServerPlayer player = build.level.getServer().getPlayerList().getPlayer(id);
        for (Flight flight : build.flights) land(build, flight, player);
        build.flights.clear();
        if (player == null) return;
        if (cancelled) {
            AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.paragon_schematic.cancelled", build.placed).withStyle(ChatFormatting.GRAY));
            return;
        }
        AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.paragon_schematic.finished", build.placed).withStyle(ChatFormatting.GREEN));
        if (!build.missing.isEmpty()) {
            AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.paragon_schematic.missing").withStyle(ChatFormatting.RED));
            for (Map.Entry<String, Integer> entry : build.missing.entrySet()) {
                AbilityUtil.sendActionBar(player, Component.literal(" - ").append(Component.translatable(entry.getKey())).append(" x" + entry.getValue()).withStyle(ChatFormatting.GRAY));
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Iterator<Map.Entry<UUID, Build>> iterator = BUILDS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Build> entry = iterator.next();
            Build build = entry.getValue();
            ServerPlayer player = build.level.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null || player.level() != build.level) {
                iterator.remove();
                finish(entry.getKey(), build, true);
                continue;
            }
            Iterator<Flight> flights = build.flights.iterator();
            while (flights.hasNext()) {
                Flight flight = flights.next();
                flight.age++;
                if (flight.age >= flight.duration) {
                    flights.remove();
                    land(build, flight, player);
                    continue;
                }
                double t = (double) flight.age / flight.duration;
                double eased = t * t * (3 - 2 * t);
                Vec3 to = Vec3.atLowerCornerOf(flight.target);
                Vec3 at = flight.from.lerp(to, eased).add(0, Math.sin(t * Math.PI) * 1.5, 0);
                if (flight.display != null) flight.display.teleportTo(at.x, at.y, at.z);
            }
            int budget = rate(player);
            while (budget > 0 && !build.tasks.isEmpty()) {
                Task task = build.tasks.poll();
                if (!build.level.isLoaded(task.pos()) || !free(build.level.getBlockState(task.pos()))) continue;
                ItemStack paid = pay(player, task.state());
                if (paid == null) {
                    ItemStack cost = SchematicData.cost(task.state());
                    if (cost != null && !cost.isEmpty()) build.missing.merge(cost.getDescriptionId(), cost.getCount(), Integer::sum);
                    continue;
                }
                Vec3 from = player.getEyePosition().add(player.getLookAngle()).subtract(0.5, 0.5, 0.5);
                int duration = (int) Math.max(6, Math.min(20, from.distanceTo(Vec3.atLowerCornerOf(task.pos())) / 1.5));
                build.flights.add(new Flight(spawnDisplay(build.level, task.state(), from), from, task.pos(), task.state(), paid, duration));
                budget--;
            }
            if (build.level.getGameTime() % 4 == 0 && !build.flights.isEmpty()) {
                build.level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.4f, 1.6f);
            }
            if (build.tasks.isEmpty() && build.flights.isEmpty()) {
                iterator.remove();
                finish(entry.getKey(), build, false);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        Selection selection = SELECTIONS.get(player.getUUID());
        if (selection == null || !selection.dimension().equals(player.level().dimension().location().toString())) return;
        ServerLevel level = player.serverLevel();
        corner(level, player, selection.first(), FIRST);
        if (selection.second() == null) return;
        corner(level, player, selection.second(), SECOND);
        BlockPos min = BlockPos.min(selection.first(), selection.second());
        BlockPos max = BlockPos.max(selection.first(), selection.second()).offset(1, 1, 1);
        double[] xs = {min.getX(), max.getX()};
        double[] ys = {min.getY(), max.getY()};
        double[] zs = {min.getZ(), max.getZ()};
        for (double y : ys) for (double z : zs) line(level, player, xs[0], y, z, xs[1], y, z);
        for (double x : xs) for (double z : zs) line(level, player, x, ys[0], z, x, ys[1], z);
        for (double x : xs) for (double y : ys) line(level, player, x, y, zs[0], x, y, zs[1]);
    }

    private static void corner(ServerLevel level, ServerPlayer player, BlockPos pos, DustParticleOptions dust) {
        Vec3 center = pos.getCenter();
        level.sendParticles(player, dust, true, center.x, center.y, center.z, 6, 0.3, 0.3, 0.3, 0);
    }

    private static void line(ServerLevel level, ServerPlayer player, double x1, double y1, double z1, double x2, double y2, double z2) {
        double length = Math.sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1) + (z2 - z1) * (z2 - z1));
        int steps = Math.max(1, (int) (length * 2));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            level.sendParticles(player, EDGE, true, x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, z1 + (z2 - z1) * t, 1, 0, 0, 0, 0);
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        Entity entity = event.getEntity();
        if (entity.getTags().contains(FLIGHT_TAG) && !FLYING.contains(entity.getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SELECTIONS.remove(event.getEntity().getUUID());
        Build build = BUILDS.remove(event.getEntity().getUUID());
        if (build != null) finish(event.getEntity().getUUID(), build, true);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Map.Entry<UUID, Build> entry : new ArrayList<>(BUILDS.entrySet())) finish(entry.getKey(), entry.getValue(), true);
        BUILDS.clear();
        SELECTIONS.clear();
        FLYING.clear();
    }
}
