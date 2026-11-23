package de.jakob.lotm.beyonders.abilities.death;

import java.util.UUID;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class DeathSpellsAbility extends SelectableAbility {

    public DeathSpellsAbility(String id) {
        super(id, 3);
        optimalDistance = 10.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(2, 2, 2, 3, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2950f, 1700f, 1200f, 850f, 750f));

        baseDamage = 22f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("death", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 750;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.death_spells.withering_wind",
                "ability.lotmcraft.death_spells.soul_siphon"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        switch (selectedAbility) {
            case 0 -> castWitheringWind(serverLevel, entity);
            case 1 -> castSoulSiphon(serverLevel, entity);
        }
    }

    private void castWitheringWind(ServerLevel level, LivingEntity caster) {
        Vec3 look = caster.getLookAngle();
        Vec3 flatLook = new Vec3(look.x, 0, look.z).normalize();

        Vec3[] pos = { caster.getEyePosition().add(flatLook.scale(2.0)) };
        float damage = baseDamage;

        FxHandler.play(level, "withering_wind", caster.position().add(flatLook.scale(0.5)), 1, FxHandler.yawTowards(flatLook));

        ServerScheduler.scheduleForDuration(0, 1, 80, () -> {
            AbilityUtil.damageNearbyEntities(level, caster, 9, damage, pos[0], true, false);

            pos[0] = pos[0].add(flatLook.scale(0.5));
            if(BeyonderData.isGriefingEnabled(caster)) {
                AbilityUtil.getBlocksInSphereRadius(level, pos[0], 8, true, true, false).forEach(b -> {
                    if(random.nextInt(5) == 0) return;
                    BlockState state = level.getBlockState(b);
                    if(state.getDestroySpeed(level, b) < 0) return;
                    if(state.getBlock() == Blocks.SOUL_SOIL || state.getBlock() == Blocks.BASALT) return;

                    if(random.nextBoolean()) level.setBlockAndUpdate(b, Blocks.SOUL_SOIL.defaultBlockState());
                    else                     level.setBlockAndUpdate(b, Blocks.BASALT.defaultBlockState());
                });
            }
        }, null, level, () -> AbilityUtil.getTimeInArea(caster, new Location(caster.position(), level)));

        ServerScheduler.scheduleDelayed(80, () -> {
            FxHandler.play(level, "withering_wind_end", pos[0], 1);
        }, level, () -> AbilityUtil.getTimeInArea(caster, new Location(caster.position(), level)));
    }

    private void castSoulSiphon(ServerLevel level, LivingEntity caster) {
        LivingEntity target = AbilityUtil.getTargetEntity(caster, 20, 0.8f, true);
        if (target == null) return;

        AtomicInteger tick = new AtomicInteger(0);
        float damage = baseDamage * .9f;
        UUID drain = FxHandler.playOnBody(level, "soul_siphon", target);

        ServerScheduler.scheduleForDuration(0, 1, 60, () -> {
            int t = tick.getAndIncrement();

            if (!target.isAlive() || !caster.isAlive()) return;
            if (target.distanceTo(caster) > 25) return;

            if (t % 6 == 0) {
                Vec3 from = FxHandler.chest(target);
                Vec3 to = caster.getEyePosition().subtract(0, 0.3, 0);
                Vec3 side = to.subtract(from).cross(new Vec3(0, 1, 0));
                side = side.lengthSqr() < 1e-6 ? Vec3.ZERO : side.normalize();
                int beads = Math.max(4, (int) (from.distanceTo(to) * 1.3));
                double sway = Math.sin(t * 0.7) * 0.35;
                List<Vec3> stream = new ArrayList<>();
                for (int i = 0; i <= beads; i++) {
                    double s = i / (double) beads;
                    stream.add(from.lerp(to, s).add(side.scale(Math.sin(s * Math.PI) * sway)).add(0, Math.sin(s * Math.PI) * 0.4, 0));
                }
                FxHandler.playAlong(level, "soul_orb", stream, 8.0 / beads);
            }

            if (t % 4 == 0) {
                if (!AbilityUtil.mayTarget(caster, target)) return;
                boolean hit = target.hurt(ModDamageTypes.source(level, ModDamageTypes.BEYONDER_GENERIC, caster), damage);
                if (hit) {
                    caster.setHealth(Math.min(caster.getHealth() + 2.5f * 0.6f, caster.getMaxHealth()));
                    FxHandler.playOnBody(level, "soul_siphon_gain", caster);
                }
            }
        }, null, level, () -> AbilityUtil.getTimeInArea(caster, new Location(caster.position(), level)));

        ServerScheduler.scheduleDelayed(60, () -> {
            FxHandler.cancelOnEntity(level, drain);
            if (target.isAlive()) {
                FxHandler.playOnBody(level, "soul_siphon_end", target);
            }
        }, level, () -> AbilityUtil.getTimeInArea(caster, new Location(caster.position(), level)));
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 20)) return -1;
        if (NPCAI.health(entity) < 0.6f && npcHasSub(entity, 1)) return 1;
        return npcPick(entity, 0, 1);
    }
}