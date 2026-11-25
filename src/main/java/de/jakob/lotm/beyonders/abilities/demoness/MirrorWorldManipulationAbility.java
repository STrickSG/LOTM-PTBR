package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorClones;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorRoom;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorWorld;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MirrorWorldManipulationAbility extends SelectableAbility {

    private static final int CONSTRUCT_RADIUS = 16;
    private static final int BANISH_RADIUS = 48;

    public MirrorWorldManipulationAbility(String id) {
        super(id, 6);
        optimalDistance = 12;
        canBeCopied = false;
        canBeReplicated = false;
        canBeShared = false;
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(10, 15, 20, 25));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(9000f, 5000f, 3000f, 2000f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 3));
    }

    @Override
    protected float getSpiritualityCost() {
        return 2000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.mirror_world_manipulation.pull",
                "ability.lotmcraft.mirror_world_manipulation.construct",
                "ability.lotmcraft.mirror_world_manipulation.banish"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (selectedAbility) {
            case 0 -> pull(serverLevel, entity);
            case 1 -> construct(serverLevel, entity);
            case 2 -> banish(serverLevel, entity);
        }
    }

    private void pull(ServerLevel level, LivingEntity entity) {
        if (MirrorWorld.isMirrorWorld(level)) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_manipulation.already_inside");
            return;
        }
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 32, 1.5f);
        if (target == null) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_manipulation.no_target");
            return;
        }
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        if (DemonessUtil.outclasses(sequence, target) || MirrorWorld.isTrapped(target)) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_manipulation.resisted");
            return;
        }
        double resistance = AbilityUtil.getSequenceResistanceFactor(sequence, DemonessUtil.sequenceOf(target));
        int ticks = (int) (20 * 40 * (1 - resistance * 0.7));
        Vec3 from = target.position();
        ResourceKey<Level> home = level.dimension();
        MirrorRoom room = MirrorWorld.virtualRoom(level, target.blockPosition());
        MirrorClones.shatter(level, from.add(0, target.getBbHeight() * 0.5, 0), 1f);
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.4f, 0.5f);
        MirrorWorld.whenBuilt(level.getServer(), room, built -> {
            if (!target.isAlive() || target.level() != level) return;
            reflectInto(target, built, target.position());
            MirrorWorld.trap(target, home, from, ticks);
            DemonessUtil.msg(target, "ability.lotmcraft.mirror_world_manipulation.pulled_in");
        });
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_manipulation.pulled", target.getName(), ticks / 20);
    }

    private void construct(ServerLevel level, LivingEntity entity) {
        if (MirrorWorld.isMirrorWorld(level)) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_manipulation.already_inside");
            return;
        }
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        MirrorRoom room = MirrorWorld.virtualRoom(level, entity.blockPosition());
        Vec3 center = entity.position();
        ResourceKey<Level> home = level.dimension();
        int ticks = 20 * (60 + (3 - Math.min(3, sequence)) * 20);
        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2f, 0.5f);
        level.playSound(null, entity.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2f, 0.5f);
        MirrorClones.shatter(level, center.add(0, 1, 0), 3f);
        MirrorWorld.whenBuilt(level.getServer(), room, built -> {
            List<Entity> caught = level.getEntities((Entity) null, AABB.ofSize(center, CONSTRUCT_RADIUS * 2, CONSTRUCT_RADIUS * 2, CONSTRUCT_RADIUS * 2),
                    e -> e.position().distanceTo(center) <= CONSTRUCT_RADIUS && (e instanceof LivingEntity || e instanceof ItemEntity));
            for (Entity e : caught) {
                Vec3 from = e.position();
                if (e instanceof LivingEntity living) {
                    if (living != entity && DemonessUtil.outclasses(sequence, living)) continue;
                    reflectInto(living, built, from);
                    if (living != entity && !AllyUtil.areAllies(entity, living)) MirrorWorld.trap(living, home, from, ticks);
                } else {
                    Vec3 to = built.toRoom(from);
                    ServerLevel mirrorLevel = MirrorWorld.level(level.getServer());
                    if (mirrorLevel != null) e.teleportTo(mirrorLevel, to.x, to.y, to.z, Set.of(), e.getYRot(), e.getXRot());
                }
            }
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_manipulation.constructed", caught.size());
        });
    }

    private void banish(ServerLevel level, LivingEntity entity) {
        if (!MirrorWorld.isMirrorWorld(level)) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_manipulation.not_inside");
            return;
        }
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        int banished = 0;
        for (LivingEntity other : AbilityUtil.getNearbyEntities(entity, level, entity.position(), BANISH_RADIUS)) {
            if (DemonessUtil.sequenceOf(other) <= sequence) continue;
            MirrorWorld.banish(other);
            banished++;
        }
        level.playSound(null, entity.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2f, 0.4f);
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_world_manipulation.banished", banished);
    }

    private static void reflectInto(LivingEntity living, MirrorRoom room, Vec3 realPos) {
        ServerLevel mirrorLevel = MirrorWorld.level(living.getServer());
        if (mirrorLevel == null) return;
        Vec3 to = room.toRoom(realPos);
        living.teleportTo(mirrorLevel, to.x, to.y, to.z, Set.of(), -living.getYRot(), living.getXRot());
        mirrorLevel.playSound(null, living.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8f, 1.2f);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (MirrorWorld.isMirrorWorld(level)) return NPCAI.hasTarget(entity) ? npcFirst(entity, 2) : -1;
        return NPCAI.worthy(entity, 30) && NPCAI.canSee(entity) ? npcFirst(entity, 0) : -1;
    }
}
