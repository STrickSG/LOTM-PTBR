package de.jakob.lotm.rendering.effectRendering;

import de.jakob.lotm.rendering.effectRendering.impl.*;
import de.jakob.lotm.rendering.fool.AirBulletBurstEffect;
import de.jakob.lotm.rendering.fool.AirBulletChargeEffect;
import de.jakob.lotm.rendering.fool.AirBulletShotEffect;
import de.jakob.lotm.rendering.tyrant.LightningBranchEffect;
import de.jakob.lotm.rendering.tyrant.LightningCageEffect;
import de.jakob.lotm.rendering.white_tower.fx.AnalysisAuraEffect;
import de.jakob.lotm.rendering.white_tower.fx.CalamityEffect;
import de.jakob.lotm.rendering.white_tower.fx.CognizeEffect;
import de.jakob.lotm.rendering.white_tower.fx.ConceptZoneEffect;
import de.jakob.lotm.rendering.white_tower.fx.CreationEffect;
import de.jakob.lotm.rendering.white_tower.fx.DomainEffect;
import de.jakob.lotm.rendering.white_tower.fx.FlareEffect;
import de.jakob.lotm.rendering.white_tower.fx.LeverageEffect;
import de.jakob.lotm.rendering.white_tower.fx.MindSealEffect;
import de.jakob.lotm.rendering.white_tower.fx.MisleadEffect;
import de.jakob.lotm.rendering.white_tower.fx.OmniscienceEffect;
import de.jakob.lotm.rendering.white_tower.fx.OpenSourceEffect;
import de.jakob.lotm.rendering.white_tower.fx.ProphecyEffect;
import de.jakob.lotm.rendering.white_tower.fx.ReadingEffect;
import de.jakob.lotm.rendering.white_tower.fx.ReconstructionFxEffect;
import de.jakob.lotm.rendering.white_tower.fx.ScanEffect;
import de.jakob.lotm.rendering.white_tower.fx.SelfSealEffect;
import de.jakob.lotm.rendering.white_tower.fx.SimulationEffect;
import de.jakob.lotm.rendering.white_tower.fx.StabilizeEffect;
import de.jakob.lotm.rendering.white_tower.fx.SymbolEffect;
import de.jakob.lotm.rendering.white_tower.fx.TargetMarkEffect;
import de.jakob.lotm.rendering.white_tower.fx.TowerEffect;
import de.jakob.lotm.rendering.white_tower.fx.UnravelEffect;
import de.jakob.lotm.util.data.Location;

import java.util.HashMap;
import java.util.Map;

public class EffectRegistry {

    @FunctionalInterface
    public interface EffectSupplier {
        ActiveEffect create(Location location, int duration, boolean infinite);
    }

    private record EffectDefinition(EffectSupplier supplier, int defaultDuration, boolean defaultInfinite) {}

    private static final Map<Integer, EffectDefinition> REGISTRY = new HashMap<>();

    private EffectRegistry() {}

    public static void register(int id, EffectSupplier supplier, int defaultDuration) {
        register(id, supplier, defaultDuration, false);
    }

    public static void register(int id, EffectSupplier supplier, int defaultDuration, boolean defaultInfinite) {
        if (REGISTRY.putIfAbsent(id, new EffectDefinition(supplier, defaultDuration, defaultInfinite)) != null) {
            throw new IllegalStateException("Effect id already registered: " + id);
        }
    }

    public static ActiveEffect create(int id, Location location, EffectParams overrides) {
        EffectDefinition def = REGISTRY.get(id);
        if (def == null) throw new IllegalArgumentException("Unknown effect id: " + id);

        int duration = (overrides != null && overrides.duration() != null) ? overrides.duration() : def.defaultDuration();
        boolean infinite = (overrides != null && overrides.infinite() != null) ? overrides.infinite() : def.defaultInfinite();

        ActiveEffect effect = def.supplier().create(location, duration, infinite);

        if (overrides != null && overrides.params() != null) {
            effect.setParams(overrides.params());
        }
        return effect;
    }

    static {
        register(EffectIds.THUNDER_EXPLOSION, ThunderExplosionEffect::new, 60);
        register(EffectIds.PURE_WHITE_LIGHT, HolyLightEffect::new, 20 * 9);
        register(EffectIds.CONQUERING, ConqueringEffect::new, 70);
        register(EffectIds.INFERNO, InfernoEffect::new, 120);
        register(EffectIds.FLAME_VORTEX, FlameVortexEffect::new, 20 * 6);
        register(EffectIds.EXPLOSION, ExplosionEffect::new, 70);
        register(EffectIds.COLLAPSE, CollapseEffect::new, 70);
        register(EffectIds.APOCALYPSE, ApocalypseEffect::new, 140);
        register(EffectIds.SPACE_FRAGMENTATION, SpaceFragmentationEffect::new, 20 * 25);
        register(EffectIds.WAYPOINT, WaypointEffect::new, 8);
        register(EffectIds.SPACE_DISTORTION, SpaceDistortionEffect::new, 20 * 60);
        register(EffectIds.HOLY_LIGHT_SMALL, HolyLightSmallEffect::new, 70);
        register(EffectIds.LIGHT_OF_HOLINESS, LightOfHolinessEffect::new, 70);
        register(EffectIds.SEFIRAH_CASTLE_PARTICLES, SefirahCastleParticlesEffect::new, 20 * 3);
        register(EffectIds.SEFIRAH_CASTLE, SefirahCastleEffect::new, 20 * 4);
        register(EffectIds.GIFTING_PARTICLES, GiftingParticlesEffect::new, 20 * 3);
        register(EffectIds.ABILITY_THEFT, AbilityTheftEffect::new, 8);
        register(EffectIds.CONCEPTUAL_THEFT, ConceptualTheftEffect::new, 30);
        register(EffectIds.DECEPTION, DeceptionEffect::new, 20 * 4);
        register(EffectIds.LOOPHOLE, LoopholeEffect::new, 20 * 14);
        register(EffectIds.MISFORTUNE_FIELD, MisfortuneFieldEffect::new, 20 * 4);
        register(EffectIds.MISFORTUNE_CURSE, MisfortuneCurseEffect::new, 20 * 2);
        register(EffectIds.BLESSING, BlessingEffect::new, 20 * 2);
        register(EffectIds.NIGHT_DOMAIN, NightDomainEffect::new, 20 * 25);
        register(EffectIds.MIRACLE, MiracleEffect::new, 20 * 2);
        register(EffectIds.SPIRITUAL_BAPTISM, BaptismEffect::new, 20 * 5);
        register(EffectIds.CONCEALMENT, ConcealmentEffect::new, 20 * 5);
        register(EffectIds.ABYSS_PILLAR, AbyssPillarEffect::new, 20 * 7);
        register(EffectIds.ACID_SWAMP, AcidSwampEffect::new, 20 * 8);
        register(EffectIds.ARTIFACT_EXPLOSION, ArtifactExplosionEffect::new, 90);
        register(EffectIds.BLOOD_INFERNO, BloodInfernoEffect::new, 120);
        register(EffectIds.FOOLING, FoolingEffect::new, 40);
        register(EffectIds.ROTATING_RINGS, RotatingRingsEffect::new, 160);
        register(EffectIds.SPACE_TEARING, SpaceTearingEffect::new, 140);
        register(EffectIds.DISCERNMENT, DiscernEffect::new, 20 * 2);
        register(EffectIds.PROHIBITION, ProhibitionEffect::new, 160);
        register(EffectIds.IMPRISON, ImprisonEffect::new, 120);
        register(EffectIds.ANCIENT_COURT, AncientCourtEffect::new, 120);
        register(EffectIds.NATION_OF_THE_DEAD, NationOfTheDeadEffect::new, 20 * 106);
        register(EffectIds.HOLY_IMPACT, HolyImpactEffect::new, 20);
        register(EffectIds.UNIQUENESS_SPAWN, UniquenessSpawnEffect::new, 20 * 7);
        register(EffectIds.TELEPORTATION, TeleportationEffect::new, 25);
        register(EffectIds.BANISHMENT, BanishEffect::new, 30);
        register(EffectIds.BLOOD_SURGE, BloodSurgeEffect::new, 20 * 8);
        register(EffectIds.HISTORICAL_VOID_SUMMONING, HistoricalVoidSummonEffect::new, 30);
        register(EffectIds.FATE_SIPHONING, FateSiphoningEffect::new, 40);
        register(EffectIds.HOLY_BEAM, HolyBeamEffect::new, 40);
        register(EffectIds.HORROR_AURA, HorrorAuraEffect::new, 40, true);
        register(EffectIds.LIFE_AURA, LifeAuraEffect::new, 40, true);
        register(EffectIds.FEAR_AURA, FearAuraEffect::new, 40, true);
        register(EffectIds.BEAMS_OF_LIGHT, BeamsOfLightEffect::new, 40, false);
        register(EffectIds.SPACE_TEAR, SpaceTearEffect::new, 40, true);
        register(EffectIds.RITUAL, RitualEffect::new, 20 * 6);
        register(EffectIds.RING_PULSE, RingPulseEffect::new, 20 * 2);
        register(EffectIds.CHAOS_VORTEX, ChaosVortexEffect::new, 20 * 6);
        register(EffectIds.MARIONETTE_THREADS, MarionetteThreadsEffect::new, 20 * 6);
        register(EffectIds.BONE_SWORDS_OF_DARKNESS, BoneSwordsOfDarknessEffect::new, 100);
        register(EffectIds.DARKNESS_WORLD_CUT, DarknessWorldCutEffect::new, 100);
        register(EffectIds.MIRROR_SHATTER, MirrorShatterEffect::new, MirrorShatterEffect.DURATION);
        register(EffectIds.DESTABILIZE, DestabilizeEffect::new, DestabilizeEffect.DURATION);
        register(EffectIds.WHIRLPOOL, WhirlpoolEffect::new, 20 * 10);
        register(EffectIds.OCEAN_OF_LIGHTNING, OceanOfLightningEffect::new, 20 * 20);
        register(EffectIds.LIGHTNING_DISCHARGE, LightningDischargeEffect::new, LightningDischargeEffect.DURATION);
        register(EffectIds.MATTER_BOMB, MatterBombEffect::new, 36);
        register(EffectIds.ELECTROMAGNETIC_STORM, ElectromagneticStormEffect::new, 20 * 15);
        register(EffectIds.STORM_CLOUD, StormCloudEffect::new, 20 * 12);
        register(EffectIds.WATER_SURGE, WaterSurgeEffect::new, 20 * 15);
        register(EffectIds.AQUATIC_MORPH, AquaticMorphEffect::new, AquaticMorphEffect.DURATION);
        register(EffectIds.LIGHT_OF_DAWN, LightOfDawnEffect::new, 20 * 30);
        register(EffectIds.DAWN_STEP, DawnStepEffect::new, 24);
        register(EffectIds.TWILIGHT_RING, TwilightRingEffect::new, 30);
        register(EffectIds.TWILIGHT_FLARE, TwilightFlareEffect::new, 30);
        register(EffectIds.TWILIGHT_AURA, TwilightAuraEffect::new, 30);
        register(EffectIds.SHATTERED_GLASS, de.jakob.lotm.rendering.red_priest.ShatteredGlassEffect::new, de.jakob.lotm.rendering.red_priest.ShatteredGlassEffect.DURATION);
        register(EffectIds.WAR_AUTHORITY, de.jakob.lotm.rendering.red_priest.WarAuthorityEffect::new, de.jakob.lotm.rendering.red_priest.WarAuthorityEffect.DURATION);
        register(EffectIds.CALM_SKY, de.jakob.lotm.rendering.red_priest.CalmSkyEffect::new, de.jakob.lotm.rendering.red_priest.CalmSkyEffect.DURATION);
        register(EffectIds.MUTUAL_DESTRUCTION_CHARGE, MutualDestructionChargeEffect::new, 200);
        register(EffectIds.MUTUAL_DESTRUCTION_BLAST, MutualDestructionBlastEffect::new, MutualDestructionBlastEffect.DURATION);
        register(EffectIds.BALL_LIGHTNING, BallLightningEffect::new, 60);
        register(EffectIds.BALL_LIGHTNING_FORM, BallLightningFormEffect::new, 40, true);
        register(EffectIds.AURA_OF_TYRANNY, AuraOfTyrannyEffect::new, 40, true);
        register(EffectIds.LIGHTNING_BRANCH, LightningBranchEffect::new, LightningBranchEffect.DURATION);
        register(EffectIds.LIGHTNING_CAGE, LightningCageEffect::new, 200);
        register(EffectIds.WT_FLARE, FlareEffect::new, 18);
        register(EffectIds.WT_READING, ReadingEffect::new, 80);
        register(EffectIds.WT_SCAN, ScanEffect::new, 50);
        register(EffectIds.WT_RECONSTRUCTION, ReconstructionFxEffect::new, 60);
        register(EffectIds.WT_ANALYSIS, AnalysisAuraEffect::new, 40, true);
        register(EffectIds.WT_STABILIZE, StabilizeEffect::new, 44);
        register(EffectIds.WT_SIMULATION, SimulationEffect::new, 60);
        register(EffectIds.WT_PROPHECY, ProphecyEffect::new, 44);
        register(EffectIds.WT_SELF_SEAL, SelfSealEffect::new, 48);
        register(EffectIds.WT_COGNIZE, CognizeEffect::new, 44);
        register(EffectIds.WT_LEVERAGE, LeverageEffect::new, 40);
        register(EffectIds.WT_TARGET_MARK, TargetMarkEffect::new, 200);
        register(EffectIds.WT_SYMBOL, SymbolEffect::new, 44);
        register(EffectIds.WT_MISLEAD, MisleadEffect::new, 40);
        register(EffectIds.WT_UNRAVEL, UnravelEffect::new, 40);
        register(EffectIds.WT_MIND_SEAL, MindSealEffect::new, 300);
        register(EffectIds.WT_OMNISCIENCE, OmniscienceEffect::new, 70);
        register(EffectIds.WT_CONCEPT_ZONE, ConceptZoneEffect::new, 400);
        register(EffectIds.WT_OPEN_SOURCE, OpenSourceEffect::new, 36);
        register(EffectIds.WT_DOMAIN, DomainEffect::new, 1200);
        register(EffectIds.WT_CALAMITY, CalamityEffect::new, 40);
        register(EffectIds.WT_CREATION, CreationEffect::new, 40);
        register(EffectIds.WT_TOWER, TowerEffect::new, 1800);
        register(EffectIds.AIR_BULLET_CHARGE, AirBulletChargeEffect::new, 600);
        register(EffectIds.AIR_BULLET_SHOT, AirBulletShotEffect::new, 200);
        register(EffectIds.AIR_BULLET_BURST, AirBulletBurstEffect::new, 20);
    }
}