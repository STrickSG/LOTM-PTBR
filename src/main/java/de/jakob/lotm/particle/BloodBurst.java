package de.jakob.lotm.particle;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.BloodSpikeEntity;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Standalone visual effect: blood spike (/b_spike) */
@Mod(BloodBurst.MODID)
public class BloodBurst {
    public static final String MODID = LOTMCraft.MOD_ID;

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<BloodSpikeEntity>> BLOOD_SPIKE =
            ENTITY_TYPES.register("blood_spike", () ->
                    EntityType.Builder.<BloodSpikeEntity>of(BloodSpikeEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(8)
                            .updateInterval(20)
                            .noSave()
                            .fireImmune()
                            .build("blood_spike"));

    /** Flying blood drop (leaves a splat when it lands) */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD_DROP =
            PARTICLE_TYPES.register("blood_drop", () -> new SimpleParticleType(true));
    /** Flat splat on the ground, slowly dries and fades */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD_SPLAT =
            PARTICLE_TYPES.register("blood_splat", () -> new SimpleParticleType(true));
    /** Wide splash fan/crown (like water splashing from a puddle) */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD_SPLASH =
            PARTICLE_TYPES.register("blood_splash", () -> new SimpleParticleType(true));
    /** Popping bubble of boiling blood */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD_BUBBLE =
            PARTICLE_TYPES.register("blood_bubble", () -> new SimpleParticleType(true));
    /** Ripple ring on the blood surface */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD_RIPPLE =
            PARTICLE_TYPES.register("blood_ripple", () -> new SimpleParticleType(true));
    /** Small short-lived drop (does not leave a splat) */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD_SPIT =
            PARTICLE_TYPES.register("blood_spit", () -> new SimpleParticleType(true));
    /** Elongated streak splash: flies with a tail along its velocity */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD_STREAK =
            PARTICLE_TYPES.register("blood_streak", () -> new SimpleParticleType(true));
    /** Veins on the ground: grow from the centre and fade */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD_VEIN =
            PARTICLE_TYPES.register("blood_vein", () -> new SimpleParticleType(true));
    /** Dark soot (grim elements) */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD_SOOT =
            PARTICLE_TYPES.register("blood_soot", () -> new SimpleParticleType(true));
    /** Blood mist */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD_MIST =
            PARTICLE_TYPES.register("blood_mist", () -> new SimpleParticleType(true));

    public BloodBurst(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        PARTICLE_TYPES.register(modBus);
    }
}
