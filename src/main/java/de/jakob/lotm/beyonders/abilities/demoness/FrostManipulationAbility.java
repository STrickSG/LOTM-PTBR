package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.LOTMCraft;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.Entity;
import java.util.UUID;
import java.util.ArrayList;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.common.FrostSeal;
import de.jakob.lotm.entity.custom.projectiles.FrostSpearProjectileEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.VectorUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.joml.Vector3f;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class FrostManipulationAbility extends SelectableAbility {

    public FrostManipulationAbility(String id) {
        super(id, 1.5f, "freezing");
        optimalDistance = 12f;
        hasDynamicCooldown = true;
        canBeImitated = false;
        dynamicCooldown = new LinkedList<>(List.of(4, 5, 6, 7, 8, 9, 10, 12));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(550f, 275f, 175f, 95f, 70f, 50f, 35f, 22.5f));
        baseDamage = 14.6f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 22.5f;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.frost_manipulation.seal", "ability.lotmcraft.frost_manipulation.wall"};
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        String[] all = getAllAbilityNames();
        return sequence <= 5 ? all : new String[]{all[0]};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (selectedAbility) {
            case 0 -> seal(serverLevel, entity);
            case 1 -> wall(serverLevel, entity);
        }
    }

    private void seal(ServerLevel level, LivingEntity entity) {
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        if (sequence <= 6 && entity.isShiftKeyDown()) {
            if (FrostSeal.seal(entity, 20 * (12 + (6 - sequence) * 3), 2, true)) {
                DemonessUtil.msg(entity, DemonessUtil.FROST_COLOR, "ability.lotmcraft.frost_manipulation.self_sealed");
            }
            return;
        }
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 20, 1.5f);
        if (target == null) {
            DemonessUtil.msg(entity, DemonessUtil.FROST_COLOR, "ability.lotmcraft.frost_manipulation.no_target");
            return;
        }
        if (DemonessUtil.outclasses(sequence, target)) {
            DemonessUtil.msg(entity, DemonessUtil.FROST_COLOR, "ability.lotmcraft.frost_manipulation.too_strong");
            level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1f, 1.4f);
            return;
        }
        int targetSeq = DemonessUtil.sequenceOf(target);
        double resistance = AbilityUtil.getSequenceResistanceFactor(sequence, targetSeq);
        int ticks = (int) (20 * Math.min(21, (6 + (7 - Math.min(7, sequence)) * 1.2) * 1.5) * (1 - resistance));
        int hits = Math.max(2, Math.min(14, 6 + (targetSeq - sequence) * 2));
        Vec3 from = entity.getEyePosition();
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.5, 0);
        for (int i = 0; i <= 12; i++) {
            Vec3 p = from.lerp(to, i / 12.0);
            level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.01);
        }
        FxHandler.play(level, "frost_shard_hit", to, 1.4);
        if (FrostSeal.seal(target, Math.max(40, ticks), hits, false)) {
            DemonessUtil.msg(entity, DemonessUtil.FROST_COLOR, "ability.lotmcraft.frost_manipulation.sealed", target.getName());
        }
    }

    private record IceWall(UUID owner, ServerLevel level, Vec3 center, double radius, long until) {
    }

    private static final List<IceWall> WALLS = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static final DustParticleOptions ICE = new DustParticleOptions(new Vector3f(0.65f, 0.88f, 1f), 1.4f);

    private void wall(ServerLevel level, LivingEntity entity) {
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        double radius = 4 + (5 - Math.min(5, sequence)) / 2;
        Vec3 center = entity.position();
        int duration = 20 * (10 + (5 - Math.min(5, sequence)) * 2);
        IceWall wall = new IceWall(entity.getUUID(), level, center, radius, level.getGameTime() + duration);
        WALLS.add(wall);
        level.playSound(null, BlockPos.containing(center), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.5f, 0.6f);
        drawWall(wall);
    }

    private static void drawWall(IceWall wall) {
        int columns = Math.max(20, (int) (wall.radius * 8));
        for (int i = 0; i < columns; i++) {
            double angle = (Math.PI * 2 * i) / columns;
            double x = wall.center.x + Math.cos(angle) * wall.radius;
            double z = wall.center.z + Math.sin(angle) * wall.radius;
            for (double y = 0; y <= 3.2; y += 0.8) {
                wall.level.sendParticles(ICE, x, wall.center.y + y, z, 1, 0.04, 0.06, 0.04, 0);
            }
        }
    }

    private static boolean friendly(IceWall wall, Entity other) {
        if (other == null) return false;
        if (other.getUUID().equals(wall.owner)) return true;
        return wall.level.getEntity(wall.owner) instanceof LivingEntity owner && other instanceof LivingEntity living && AllyUtil.areAllies(owner, living);
    }

    private static boolean inside(IceWall wall, Vec3 pos) {
        return pos.y >= wall.center.y - 1 && pos.distanceTo(wall.center) < wall.radius;
    }

    @SubscribeEvent
    public static void onWallTick(ServerTickEvent.Post event) {
        if (WALLS.isEmpty()) return;
        for (IceWall wall : WALLS) {
            if (wall.level.getGameTime() >= wall.until) {
                WALLS.remove(wall);
                wall.level.playSound(null, BlockPos.containing(wall.center), SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.2f, 0.8f);
                continue;
            }
            if ((wall.level.getGameTime() & 1) == 0) drawWall(wall);
            for (Projectile projectile : wall.level.getEntitiesOfClass(Projectile.class, new AABB(wall.center, wall.center).inflate(wall.radius + 2))) {
                if (friendly(wall, projectile.getOwner())) continue;
                Vec3 next = projectile.position().add(projectile.getDeltaMovement());
                if (inside(wall, projectile.position()) == inside(wall, next)) continue;
                wall.level.sendParticles(ParticleTypes.SNOWFLAKE, projectile.getX(), projectile.getY(), projectile.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
                wall.level.playSound(null, projectile.blockPosition(), SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 1f, 1.2f);
                projectile.discard();
            }
        }
    }

    @SubscribeEvent
    public static void onWallDamage(LivingIncomingDamageEvent event) {
        if (WALLS.isEmpty() || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        LivingEntity victim = event.getEntity();
        for (IceWall wall : WALLS) {
            if (wall.level != victim.level() || friendly(wall, attacker)) continue;
            if (inside(wall, victim.position()) && !inside(wall, attacker.position())) {
                event.setCanceled(true);
                return;
            }
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.hasTarget(entity)) return -1;
        if (NPCAI.attack(entity, 18) && !FrostSeal.isSealed(NPCAI.target(entity)) && npcHasSub(entity, 0) && random.nextBoolean()) return 0;
        return -1;
    }
}
