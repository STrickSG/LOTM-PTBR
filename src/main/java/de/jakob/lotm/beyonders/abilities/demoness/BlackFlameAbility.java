package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.entity.custom.projectiles.FxProjectileEntity;

import com.google.common.util.concurrent.AtomicDouble;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.VectorUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

//TODO: Create black flame block
public class BlackFlameAbility extends SelectableAbility {

    public BlackFlameAbility(String id) {
        super(id, 1f, "soul_burn", "burning");
        optimalDistance = 10.0f;
        postsUsedAbilityEventManually = true;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 2, 3, 3, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2500f, 1000f, 750f, 360f, 280f, 200f, 150f, 100f, 40f, 40f));

        baseDamage = 7f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(
                "demoness", 7
        ));
    }

    @Override
    protected float getSpiritualityCost() {
        return 30;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.black_flame.burn",
                "ability.lotmcraft.black_flame.shoot",
                "ability.lotmcraft.black_flame.expel"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        switch(abilityIndex) {
            case 0 -> burn(level, entity);
            case 1 -> shoot(level, entity);
            case 2 -> expel(level, entity);
        }
    }

    DustParticleOptions dust = new DustParticleOptions(new Vector3f(0, 0, 0), 2f);

    private void burn(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        Vec3 targetPos = AbilityUtil.getTargetLocation(entity, baseDistance, 1.4f);
        level.playSound(null, targetPos.x, targetPos.y, targetPos.z, SoundEvents.BLAZE_SHOOT, entity.getSoundSource(), 2.0f, .5f);


        AbilityUtil.damageNearbyEntities((ServerLevel) level, entity, 2.5, ModDamageTypes.BLACK_FLAME, baseDamage, targetPos, true, false);

        BlockState block = level.getBlockState(BlockPos.containing(targetPos));
        if(block.isAir()) {
            level.setBlockAndUpdate(BlockPos.containing(targetPos), Blocks.LIGHT.defaultBlockState());
        }


        BlockPos blockPos = BlockPos.containing(targetPos);

        double offsetX = targetPos.x - (blockPos.getX() + 0.5);
        double offsetY = targetPos.y - (blockPos.getY() + 0.5) + 1;
        double offsetZ = targetPos.z - (blockPos.getZ() + 0.5);

        ServerScheduler.scheduleDelayed(2, () -> {
            PacketHandler.sendToNearbyPlayers(
                    new PlayPhotonBlockEffectPacket("black_flame_burn", blockPos, offsetX, offsetY, offsetZ, 1, null, -1, false, true, null),
                    (ServerLevel) level, targetPos, 128
            );
        });


        ServerScheduler.scheduleDelayed(60, () -> {
            if (level.getBlockState(BlockPos.containing(targetPos)).is(Blocks.LIGHT))
                level.setBlockAndUpdate(BlockPos.containing(targetPos), Blocks.AIR.defaultBlockState());
        });
        NeoForge.EVENT_BUS.post(new AbilityUsedEvent((ServerLevel) level, targetPos, entity, this, interactionFlags, 4, 10));
    }

    //TODO: Place Black Flames on griefing
    private void expel(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        Vec3 startPos = entity.getEyePosition().add(0, .5, 0);

        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BLAZE_SHOOT, entity.getSoundSource(), 1.0f, 1.0f);

        AtomicDouble i = new AtomicDouble(0.6);
        ServerScheduler.scheduleForDuration(0, 2, 80, () -> {
            double radius = i.get() < .71 ? i.get() : i.get() * 2;

            AbilityUtil.damageNearbyEntities((ServerLevel) level, entity, radius - .3, radius, baseDamage, startPos.subtract(0, 1, 0), true, false, true, 0, 20 * 5, ModDamageTypes.source(level, ModDamageTypes.BLACK_FLAME, entity));

            i.set(i.get() + .1);
        }, null, (ServerLevel) level, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level)));

        BlockPos blockPos = BlockPos.containing(startPos);

        double offsetX = startPos.x - (blockPos.getX() + 0.5);
        double offsetY = startPos.y - (blockPos.getY() + 0.5);
        double offsetZ = startPos.z - (blockPos.getZ() + 0.5);

        PacketHandler.sendToNearbyPlayers(
                new PlayPhotonBlockEffectPacket("black_flame_wave", blockPos, offsetX, offsetY, offsetZ, 1, null, -1, false, true, null),
                (ServerLevel) level, startPos, 128
        );

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent((ServerLevel) level, startPos, entity, this, interactionFlags, 9, 50));
    }

    private void shoot(Level level, LivingEntity entity) {
        if(!(level instanceof ServerLevel serverLevel))
            return;

        Vec3 startPos = VectorUtil.getRelativePosition(entity.getEyePosition().add(entity.getLookAngle().normalize()), entity.getLookAngle().normalize(), 0, random.nextDouble(-.65, .65), random.nextDouble(-.1, .6));
        Vec3 direction = AbilityUtil.getTargetLocation(entity, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(startPos).normalize();

        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BLAZE_SHOOT, entity.getSoundSource(), 1.0f, 0.6f);
        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.SOUL_ESCAPE.value(), entity.getSoundSource(), 1.0f, 0.5f);

        float damage = baseDamage;
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        FxProjectileEntity bolt = new FxProjectileEntity(level, entity, startPos, direction.scale(1.2), "black_flame_bolt", 1.0f)
                .impact("black_flame_hit", 1.0)
                .maxAge(20 * 6)
                .onEntityHit(pos -> {
                    if (!AbilityUtil.damageNearbyEntities(serverLevel, entity, 2.5f, damage, pos, true, false, true, 0, 20 * 5,
                            ModDamageTypes.source(level, ModDamageTypes.BLACK_FLAME, entity)))
                        return false;
                    NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, pos, entity, this, interactionFlags, 2.5, 10));
                    return true;
                })
                .onBlockHit(hit -> {
                    Vec3 pos = hit.getLocation();
                    NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, pos, entity, this, interactionFlags, 2.5, 10));
                    BlockPos firePos = hit.getBlockPos().relative(hit.getDirection());
                    if (griefing && level.getBlockState(firePos).canBeReplaced())
                        level.setBlockAndUpdate(firePos, Blocks.FIRE.defaultBlockState());
                });
        level.addFreshEntity(bolt);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.hasTarget(entity)) return -1;
        if (NPCAI.within(entity, 5) && npcHasSub(entity, 2)) return 2;
        if (!NPCAI.attack(entity, NPCAI.castRange(entity))) return -1;
        return npcPick(entity, 0, 1);
    }
}
