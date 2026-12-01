package de.jakob.lotm.particle;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES = DeferredRegister.create(BuiltInRegistries.PARTICLE_TYPE, LOTMCraft.MOD_ID);

    public static final Supplier<SimpleParticleType> HOLY_FLAME = PARTICLE_TYPES.register("holy_flame_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> PURPLE_FLAME = PARTICLE_TYPES.register("purple_flame_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> DARKER_FLAME = PARTICLE_TYPES.register("darker_flame_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> GREEN_FLAME = PARTICLE_TYPES.register("green_flame_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> BLACK_FLAME = PARTICLE_TYPES.register("black_flame_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> WHITE_FLAME = PARTICLE_TYPES.register("white_flame_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> TOXIC_SMOKE = PARTICLE_TYPES.register("toxic_smoke_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> HEALING = PARTICLE_TYPES.register("healing_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> CRIMSON_LEAF = PARTICLE_TYPES.register("crimson_leaf_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> BLACK_NOTE = PARTICLE_TYPES.register("black_note_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> GOLDEN_NOTE = PARTICLE_TYPES.register("golden_note_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> BLACK = PARTICLE_TYPES.register("black_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> DISEASE = PARTICLE_TYPES.register("disease_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> EARTHQUAKE = PARTICLE_TYPES.register("earthquake_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> LIGHTNING = PARTICLE_TYPES.register("lightning_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> STAR = PARTICLE_TYPES.register("star_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> FOG_OF_WAR = PARTICLE_TYPES.register("fog_of_war_particles", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> BLOOD_DROP = PARTICLE_TYPES.register("blood_drop", () -> new SimpleParticleType(true));
    // sovigen of blood particles
    public static final Supplier<SimpleParticleType> BLOOD_SPLAT = PARTICLE_TYPES.register("blood_splat", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> BLOOD_SPLASH = PARTICLE_TYPES.register("blood_splash", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> BLOOD_BUBBLE = PARTICLE_TYPES.register("blood_bubble", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> BLOOD_RIPPLE = PARTICLE_TYPES.register("blood_ripple", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> BLOOD_SPIT = PARTICLE_TYPES.register("blood_spit", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> BLOOD_STREAK = PARTICLE_TYPES.register("blood_streak", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> BLOOD_VEIN = PARTICLE_TYPES.register("blood_vein", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> BLOOD_SOOT = PARTICLE_TYPES.register("blood_soot", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> BLOOD_MIST = PARTICLE_TYPES.register("blood_mist", () -> new SimpleParticleType(true));

    public static void register(IEventBus eventBus) {
        PARTICLE_TYPES.register(eventBus);
    }
}
