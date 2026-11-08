package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.entity.custom.ability_entities.wheel_of_fortune_pathway.CycleOfFateEntity;
import de.jakob.lotm.network.packets.toClient.OpenConnectionOfFatePacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.CycleOfFateHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class CycleOfFateAbility extends SelectableAbility {
    private static final int CYCLE_RADIUS = 100;
    private static final Map<UUID, List<Loop>> loops = new HashMap<>();

    private record Loop(UUID itemId, ResourceKey<Level> dimension, Vec3 origin, Map<UUID, Vec3> places) {}

    public CycleOfFateAbility(String id) {
        super(id, 1);
        canBeCopied = false;
        canBeUsedByNPC = false;
        cannotBeStolen = true;
        canBeReplicated = false;
        canBeShared = false;
        canBeUsedInArtifact = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(35000f, 17500f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 2000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.cycle_of_fate.create_cycle",
                "ability.lotmcraft.cycle_of_fate.trigger_cycle",
                "ability.lotmcraft.cycle_of_fate.mark"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) return;
        if (selectedAbility == 0) CycleOfFateHelper.spawnCycleOfFateAtOwner(entity);
        else if (selectedAbility == 1) trigger(player, serverLevel);
        else mark(player, serverLevel);
    }

    private void trigger(ServerPlayer player, ServerLevel level) {
        CycleOfFateEntity cycle = CycleOfFateHelper.findUnmarkedForOwner(level, player);
        if (cycle != null) cycle.trigger(player);
        else AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.cycle_of_fate.no_trigger").withColor(0xFFc0f6fc));
    }

    public static List<OpenConnectionOfFatePacket.MarkLine> rows(ServerPlayer player) {
        List<OpenConnectionOfFatePacket.MarkLine> lines = new ArrayList<>();
        UUID none = new UUID(0L, 0L);
        for (Loop loop : loops.getOrDefault(player.getUUID(), List.of())) {
            Vec3 origin = loop.origin();
            lines.add(new OpenConnectionOfFatePacket.MarkLine(loop.itemId(), none, -2, none, "cycle", "", (int) origin.x, (int) origin.y, (int) origin.z, loop.dimension().location().getPath()));
        }
        for (ServerLevel level : player.server.getAllLevels()) {
            for (CycleOfFateEntity cycle : cycles(level, player.getUUID())) {
                lines.add(new OpenConnectionOfFatePacket.MarkLine(cycle.getUUID(), none, -3, cycle.getUUID(), cycle.paused() ? "stilled" : "mark", "", cycle.getBlockX(), cycle.getBlockY(), cycle.getBlockZ(), level.dimension().location().getPath()));
            }
        }
        return lines;
    }

    public static void disable(ServerPlayer player, UUID id, int slot) {
        if (slot == -2) {
            drop(player.getUUID(), id);
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.cycle_of_fate.disabled").withColor(0xFFc0f6fc));
            return;
        }
        for (ServerLevel level : player.server.getAllLevels()) {
            for (CycleOfFateEntity cycle : cycles(level, player.getUUID())) {
                if (!cycle.getUUID().equals(id)) continue;
                cycle.setPaused(true);
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.cycle_of_fate.disabled").withColor(0xFFc0f6fc));
                return;
            }
        }
    }

    public static void removeOne(ServerPlayer player, UUID id, int slot) {
        if (slot == -2) {
            drop(player.getUUID(), id);
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.cycle_of_fate.removed").withColor(0xFFc0f6fc));
            return;
        }
        for (ServerLevel level : player.server.getAllLevels()) {
            for (CycleOfFateEntity cycle : List.copyOf(cycles(level, player.getUUID()))) {
                if (!cycle.getUUID().equals(id)) continue;
                cycle.discard();
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.cycle_of_fate.removed").withColor(0xFFc0f6fc));
                return;
            }
        }
    }

    public static void quiet(ServerPlayer player) {
        boolean loop = loops.remove(player.getUUID()) != null;
        boolean any = false;
        for (ServerLevel level : player.server.getAllLevels()) {
            for (CycleOfFateEntity cycle : cycles(level, player.getUUID())) {
                cycle.setPaused(true);
                any = true;
            }
        }
        AbilityUtil.sendActionBar(player, Component.translatable(any || loop ? "ability.lotmcraft.cycle_of_fate.disabled" : "ability.lotmcraft.cycle_of_fate.no_cycle").withColor(0xFFc0f6fc));
    }

    public static void removeOwned(ServerPlayer player) {
        loops.remove(player.getUUID());
        int removed = 0;
        for (ServerLevel level : player.server.getAllLevels()) {
            for (CycleOfFateEntity cycle : List.copyOf(cycles(level, player.getUUID()))) {
                cycle.discard();
                removed++;
            }
        }
        AbilityUtil.sendActionBar(player, Component.translatable(removed > 0 ? "ability.lotmcraft.cycle_of_fate.removed" : "ability.lotmcraft.cycle_of_fate.no_cycle").withColor(0xFFc0f6fc));
    }

    private static void drop(UUID owner, UUID itemId) {
        List<Loop> list = loops.get(owner);
        if (list == null) return;
        list.removeIf(loop -> loop.itemId().equals(itemId));
        if (list.isEmpty()) loops.remove(owner);
    }

    private static List<CycleOfFateEntity> cycles(ServerLevel level, UUID owner) {
        List<CycleOfFateEntity> found = new java.util.ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof CycleOfFateEntity cycle && owner.equals(cycle.getOwnerUUID())) found.add(cycle);
        }
        return found;
    }

    public static void beginItemCycle(ServerPlayer player, UUID markId) {
        ConnectionOfFateAbility.Anchor anchor = ConnectionOfFateAbility.locate(player, markId);
        if (anchor == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.cycle_of_fate.no_item").withColor(0xFFc0f6fc));
            return;
        }
        Map<UUID, Vec3> places = new HashMap<>();
        Vec3 origin = anchor.pos();
        AABB box = new AABB(origin, origin).inflate(CYCLE_RADIUS);
        for (LivingEntity living : anchor.level().getEntitiesOfClass(LivingEntity.class, box, candidate -> candidate != player && candidate.isAlive())) {
            if (living.distanceToSqr(origin) > (double) CYCLE_RADIUS * CYCLE_RADIUS) continue;
            places.put(living.getUUID(), living.position());
        }
        List<Loop> owned = loops.computeIfAbsent(player.getUUID(), key -> new ArrayList<>());
        owned.removeIf(loop -> loop.itemId().equals(anchor.id()));
        owned.add(new Loop(anchor.id(), anchor.level().dimension(), origin, places));
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.cycle_of_fate.cycling", places.size()).withColor(0xFFc0f6fc));
    }

    private void mark(ServerPlayer player, ServerLevel level) {
        BlockPos pos = AbilityUtil.getTargetBlock(player, 32);
        if (pos == null || level.getBlockState(pos).isAir()) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.cycle_of_fate.no_mark").withColor(0xFFc0f6fc));
            return;
        }
        if (CycleOfFateEntity.wouldOverlap(level, pos)) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.cycle_of_fate.overlap").withColor(0xFFc0f6fc));
            return;
        }
        if (CycleOfFateHelper.spawnMarked(level, pos, player, 0, null) == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.cycle_of_fate.no_cycle").withColor(0xFFc0f6fc));
            return;
        }
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.cycle_of_fate.marked").withColor(0xFFc0f6fc));
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 40 != 0) return;
        Iterator<Map.Entry<UUID, List<Loop>>> iterator = loops.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, List<Loop>> entry = iterator.next();
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                iterator.remove();
                continue;
            }
            Iterator<Loop> cycles = entry.getValue().iterator();
            while (cycles.hasNext()) {
                Loop loop = cycles.next();
                ConnectionOfFateAbility.Anchor anchor = ConnectionOfFateAbility.locate(player, loop.itemId());
                if (anchor == null || !anchor.level().dimension().equals(loop.dimension()) || anchor.pos().distanceToSqr(loop.origin()) > (double) CYCLE_RADIUS * CYCLE_RADIUS) {
                    cycles.remove();
                    AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.cycle_of_fate.ended").withColor(0xFFc0f6fc));
                    continue;
                }
                ServerLevel level = player.server.getLevel(loop.dimension());
                if (level == null) continue;
                for (Map.Entry<UUID, Vec3> place : loop.places().entrySet()) {
                    Entity found = level.getEntity(place.getKey());
                    if (!(found instanceof LivingEntity living) || !living.isAlive()) continue;
                    Vec3 spot = place.getValue();
                    living.teleportTo(spot.x, spot.y, spot.z);
                    living.setDeltaMovement(Vec3.ZERO);
                }
            }
            if (entry.getValue().isEmpty()) iterator.remove();
        }
    }

    @SubscribeEvent
    public static void onPlayerDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        if (player.getHealth() - event.getNewDamage() > 0) {
            return;
        }

        if (event.getSource().is(DamageTypes.GENERIC_KILL)) {
            return;
        }

        ServerLevel level = player.serverLevel();

        var cycle = CycleOfFateHelper.findUnmarkedForOwner(level, player);
        if (cycle == null) {
            CycleOfFateEntity marked = CycleOfFateHelper.findCycleOfFateForOwner(level, player);
            if (marked != null && marked.marked()) {
                event.setNewDamage(0);
                marked.restore();
            }
            return;
        }

        var skill = LOTMCraft.abilityHandler.getById("cycle_of_fate_ability");

        float sp = BeyonderData.getSpirituality(player);
        float neededSp = skill.getInflatedSpiritualityCost(
                player,
                level,
                BeyonderData.getSequence(player)
        );

        if (sp <= neededSp) {
            cycle.discard();
            return;
        }

        BeyonderData.incrementSpirituality(player, -neededSp);

        cycle.trigger(player);
        CycleOfFateHelper.spawnCycleOfFateAtOwner(player);

        event.setNewDamage(0);
    }
}
