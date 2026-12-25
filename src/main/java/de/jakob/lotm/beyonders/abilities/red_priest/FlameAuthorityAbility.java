package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.Destruction;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.projectiles.SpearOfDestructionProjectileEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.VectorUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class FlameAuthorityAbility extends SelectableAbility {
    public FlameAuthorityAbility(String id) {
        super(id, 8f, "burning");
        optimalDistance = 12.0f;
        canBeShared = false;
        canBeImitated = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(3, 5));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(4800f, 1600f));

        baseDamage = 101;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1600;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.flame_authority.destruction_spear", "ability.lotmcraft.flame_authority.inferno", "ability.lotmcraft.flame_authority.vortex"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if(!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        switch (abilityIndex) {
            case 0 -> destructionSpear(serverLevel, entity);
            case 1 -> inferno(serverLevel, entity);
            case 2 -> vortex(serverLevel, entity);
        }
    }

    private void vortex(ServerLevel serverLevel, LivingEntity entity) {
        Vec3 startPos = entity.position();

        PacketHandler.sendToNearbyPlayers(
                new PlayPhotonBlockEffectPacket("flamevortex", BlockPos.containing(startPos), 0, 0, 0, .1, null, -1, true, false, null),
                serverLevel,
                startPos,
                512
        );

        float damage = baseDamage/10;

        ServerScheduler.scheduleForDuration(0, 5, (int) (20 * 12),
                () -> Destruction.run(() -> AbilityUtil.damageNearbyEntities(serverLevel, entity, 15, ModDamageTypes.CHAOS, damage, startPos, true, false, 20 * 40)),
                null,
                serverLevel,
                () -> AbilityUtil.getTimeInArea(entity, new Location(startPos, serverLevel)));
    }

    private void inferno(ServerLevel serverLevel, LivingEntity entity) {
        Vec3 pos = AbilityUtil.getTargetLocation(entity, baseDistance, 2);

        // Sound
        serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, entity.getSoundSource(), 10.0f, 1.0f);
        serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.FIRECHARGE_USE, entity.getSoundSource(), 10.0f, 1.0f);
        ServerScheduler.scheduleForDuration(0, 5, (int) (20 * 4), () -> serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BLAZE_SHOOT, entity.getSoundSource(), 10.0f, random.nextFloat()));

        PacketHandler.sendToNearbyPlayers(
                new PlayPhotonBlockEffectPacket("inferno", BlockPos.containing(pos), 0, 0, 0, .2, null, -1, true, false, null),
                serverLevel,
                pos,
                512
        );

        //Damage
        double multiplier = multiplier(entity);
        float damage = baseDamage/6;

        ServerScheduler.scheduleForDuration(
                0, 5, (int) (20 * 6),
                () -> Destruction.run(() -> AbilityUtil.damageNearbyEntities(serverLevel, entity, 22.5, ModDamageTypes.CHAOS, damage, pos, true, false, 20 * 40)),

                null,
                serverLevel,
                () -> AbilityUtil.getTimeInArea(entity, new Location(pos, serverLevel)));
    }

    private void destructionSpear(ServerLevel serverLevel, LivingEntity entity) {
        Vec3 startPos = VectorUtil.getRelativePosition(entity.getEyePosition().add(entity.getLookAngle().normalize()), entity.getLookAngle().normalize(), 0, random.nextDouble(4.5f, 8f), random.nextDouble(-.1, .6));
        startPos = VectorUtil.clearSpawn(entity, startPos);
        Vec3 direction = AbilityUtil.getTargetLocation(entity, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(startPos).normalize();

        serverLevel.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BLAZE_SHOOT, entity.getSoundSource(), 10.0f, 1.0f);
        serverLevel.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BLAZE_SHOOT, entity.getSoundSource(), 10.0f, 1.0f);
        serverLevel.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BLAZE_SHOOT, entity.getSoundSource(), 10.0f, 1.0f);

        float damage = baseDamage;

        SpearOfDestructionProjectileEntity spear = new SpearOfDestructionProjectileEntity(serverLevel, entity, damage, BeyonderData.isGriefingEnabled(entity));

        spear.setPos(startPos.x, startPos.y, startPos.z);
        spear.shoot(direction.x, direction.y, direction.z, 6f, 0);
        serverLevel.addFreshEntity(spear);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.worthy(entity, 40)) return -1;
        if (NPCAI.within(entity, 12) && npcHasSub(entity, 1)) return 1;
        return NPCAI.canSee(entity) ? npcPick(entity, 0, 2) : -1;
    }
}
