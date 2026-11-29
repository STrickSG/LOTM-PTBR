package de.jakob.lotm.beyonders.corruption.effect.visonary;

import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

// Hallucinations: phantom sounds and fake particles (sent only to the player), plus a 95% max sanity cap. */
public class MinorVisionaryCorruptionEffects implements CorruptionEffectProvider {

    private static final SoundEvent[] PHANTOM_SOUNDS = {SoundEvents.ZOMBIE_AMBIENT, SoundEvents.SKELETON_AMBIENT, SoundEvents.SPIDER_AMBIENT, SoundEvents.CREEPER_PRIMED, SoundEvents.GRAVEL_STEP, SoundEvents.WOODEN_DOOR_OPEN, SoundEvents.GHAST_SCREAM, SoundEvents.WITHER_SPAWN};
    @Override public String getPathway() { return "visionary"; }
    @Override
    public float sanityCapReduction(ServerPlayer player, CorruptionTier tier) {
        return 0.05f;
    }
    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        RandomSource random = player.getRandom();
        if (random.nextInt(25) == 0) {
            Vec3 pos = player.position().add((random.nextDouble() - 0.5) * 12, 0, (random.nextDouble() - 0.5) * 12);
            SoundEvent sound = PHANTOM_SOUNDS[random.nextInt(PHANTOM_SOUNDS.length)];
            player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.HOSTILE, pos.x, pos.y, pos.z, 0.8f, 0.8f + random.nextFloat() * 0.4f, random.nextLong()));
        }
        if (random.nextInt(15) == 0 && player.level() instanceof ServerLevel level) {
            Vec3 pos = player.position().add((random.nextDouble() - 0.5) * 6, 0.5 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 6);
            level.sendParticles(player, ParticleTypes.SMOKE, true, pos.x, pos.y, pos.z, 6, 0.3, 0.3, 0.3, 0.01);
        }
    }
}