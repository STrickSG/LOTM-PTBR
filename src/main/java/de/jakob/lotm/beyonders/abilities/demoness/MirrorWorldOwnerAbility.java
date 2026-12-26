package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.beyonders.abilities.demoness.passives.RulerOfMirrorWorldAbility;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorClones;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorPersonas;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorRoom;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorWorld;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MirrorWorldOwnerAbility extends SelectableAbility {

    private static final int CREATURE_TICKS = 20 * 60;
    private static final String[] CREATURE_SKINS = {"demoness/mirror_creature_0", "demoness/mirror_creature_1", "demoness/mirror_creature_2"};

    private record Swap(ResourceKey<Level> dimension, BlockPos mirror, UUID standIn) {
    }

    private static final Map<UUID, Swap> SWAPPED = new ConcurrentHashMap<>();

    public MirrorWorldOwnerAbility(String id) {
        super(id, 3);
        hasOptimalDistance = false;
        canBeCopied = false;
        canBeImitated = false;
        canBeReplicated = false;
        canBeShared = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 6000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.mirror_world_owner.swap",
                "ability.lotmcraft.mirror_world_owner.creatures",
                "ability.lotmcraft.mirror_world_owner.fuse"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (selectedAbility) {
            case 0 -> {
                if (entity instanceof ServerPlayer player) swap(serverLevel, player);
            }
            case 1 -> summonCreatures(serverLevel, entity);
            case 2 -> {
                FuseToggleAbility fuse = FuseToggleAbility.get();
                if (fuse != null) fuse.useAbility(serverLevel, entity, false, false, false, false);
            }
        }
    }

    private void swap(ServerLevel level, ServerPlayer player) {
        Swap previous = SWAPPED.remove(player.getUUID());
        if (previous != null) {
            swapBack(player, previous);
            return;
        }
        List<GlobalPos> mirrors = MirrorSelfAbility.personaMirrors(player);
        if (mirrors.isEmpty()) {
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_world_owner.no_persona");
            return;
        }
        GlobalPos mark = mirrors.get(0);
        ServerLevel real = player.server.getLevel(mark.dimension());
        ServerLevel mirrorLevel = MirrorWorld.level(player.server);
        if (real == null || mirrorLevel == null) return;
        MirrorRoom room = MirrorWorld.roomForMirror(real, mark.pos());
        Vec3 from = player.position();
        ResourceKey<Level> fromDimension = level.dimension();
        MirrorWorld.whenBuilt(player.server, room, built -> {
            if (!player.isAlive()) return;
            BeyonderNPCEntity standIn = MirrorClones.reflection(level, player, "demoness", 0, false);
            standIn.moveTo(from.x, from.y, from.z, player.getYRot(), 0);
            standIn.setNoAi(true);
            standIn.setInvulnerable(true);
            if (!level.addFreshEntity(standIn)) return;
            MirrorClones.shine(standIn);
            MirrorPersonas.remove(player.server, player.getUUID(), mark.dimension(), mark.pos());
            Vec3 spot = MirrorWorld.standNear(mirrorLevel, built.toRoom(mark.pos()), built.origin);
            player.teleportTo(mirrorLevel, spot.x, spot.y, spot.z, Set.of(), -player.getYRot(), player.getXRot());
            SWAPPED.put(player.getUUID(), new Swap(mark.dimension(), mark.pos(), standIn.getUUID()));
            ServerScheduler.scheduleDelayed(40, () -> MirrorPersonas.remove(player.server, player.getUUID(), mark.dimension(), mark.pos()), mirrorLevel,
                    () -> AbilityUtil.getTimeInArea(player, new Location(player.position(), mirrorLevel)));
            mirrorLevel.playSound(null, BlockPos.containing(spot), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.4f, 1.2f);
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_world_owner.swapped", fromDimension.location().getPath());
        });
    }

    private void swapBack(ServerPlayer player, Swap swap) {
        Entity standIn = null;
        for (ServerLevel level : player.server.getAllLevels()) {
            standIn = level.getEntity(swap.standIn);
            if (standIn != null) break;
        }
        ServerLevel real = player.server.getLevel(swap.dimension);
        if (standIn != null && standIn.level() instanceof ServerLevel standLevel) {
            Vec3 at = standIn.position();
            float yaw = standIn.getYRot();
            if (standIn instanceof LivingEntity living) MirrorClones.dismiss(living);
            else standIn.discard();
            player.teleportTo(standLevel, at.x, at.y, at.z, Set.of(), yaw, player.getXRot());
        }
        if (real != null && MirrorSelfAbility.isMarked(player, swap.dimension.location().toString(), swap.mirror.asLong())) {
            MirrorPersonas.spawn(player, swap.dimension, swap.mirror, MirrorWorld.roomForMirror(real, swap.mirror));
        }
        DemonessUtil.msg(player, "ability.lotmcraft.mirror_world_owner.swapped_back");
    }

    private void summonCreatures(ServerLevel level, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 48, 2f);
        if (target == null && entity instanceof Mob mob) target = mob.getTarget();
        int count = 3 + random.nextInt(4);
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            double distance = 3 + random.nextDouble() * 4;
            BlockPos near = BlockPos.containing(entity.getX() + Math.cos(angle) * distance, entity.getY(), entity.getZ() + Math.sin(angle) * distance);
            Vec3 spot = MirrorWorld.standNear(level, near, entity.blockPosition());
            BeyonderNPCEntity creature = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, true,
                    CREATURE_SKINS[random.nextInt(CREATURE_SKINS.length)], "demoness", 1 + random.nextInt(2), false, false);
            creature.setQuestId("");
            creature.setShouldDrop(false);
            creature.getPersistentData().putBoolean("Initialized", true);
            creature.setCustomName(Component.translatable("entity.lotmcraft.mirror_creature"));
            creature.setPuppetWarrior(true);
            creature.setMaxLifetimeIfPuppet(CREATURE_TICKS);
            MirrorClones.markGlass(creature);
            creature.moveTo(spot.x, spot.y, spot.z, random.nextFloat() * 360, 0);
            if (!level.addFreshEntity(creature)) continue;
            AllyUtil.makeAllies(entity, creature, false);
            if (target != null) creature.setTarget(target);
            MirrorClones.shine(creature);
            MirrorClones.shatter(level, spot.add(0, 1, 0), 0.8f);
        }
        level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2f, 0.5f);
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_owner.creatures_called", count);
    }

    public static void shatterFusion(ServerLevel level, Vec3 center, double radius) {
        RulerOfMirrorWorldAbility.shatter(level, center, radius);
        FuseToggleAbility fuse = FuseToggleAbility.get();
        if (fuse == null) return;
        for (LivingEntity fused : level.getEntitiesOfClass(LivingEntity.class, net.minecraft.world.phys.AABB.ofSize(center, radius * 2, radius * 2, radius * 2),
                e -> FuseToggleAbility.isFused(e) && e.position().distanceTo(center) <= radius)) {
            fuse.breakFusion(level, fused);
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (NPCAI.inDanger(entity) && !FuseToggleAbility.isFused(entity)) return npcFirst(entity, 2);
        return NPCAI.worthy(entity, 40) ? npcFirst(entity, 1) : -1;
    }
}
