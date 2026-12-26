package de.jakob.lotm.beyonders.abilities.core;

import de.jakob.lotm.beyonders.abilities.common.PathwayAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.paragon.ManipulateEnvironmentAbility;
import de.jakob.lotm.beyonders.abilities.demoness.HairFightingAbility;
import de.jakob.lotm.beyonders.abilities.demoness.CharmGazeAbility;
import de.jakob.lotm.beyonders.abilities.demoness.RemoveTracesAbility;
import de.jakob.lotm.beyonders.abilities.demoness.AuraOfFlamesAbility;
import de.jakob.lotm.beyonders.abilities.darkness.bloodline.BloodlineInheritanceAbility;
import de.jakob.lotm.beyonders.abilities.paragon.LearningAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.paragon.DivineManufacturingAbility;
import de.jakob.lotm.beyonders.abilities.paragon.RealityKnowledgeAbility;
import de.jakob.lotm.beyonders.abilities.paragon.EducationAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.paragon.CivilizationAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.paragon.PrinciplesAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.paragon.ManufacturingAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.paragon.InformationTransformationAbility;
import de.jakob.lotm.beyonders.abilities.abyss.*;
import de.jakob.lotm.beyonders.abilities.abyss.DangerPremonition.DangerPremonitionAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.*;
import de.jakob.lotm.beyonders.abilities.abyss.AbyssSeeds.ColdBloodedSeedAbility;
import de.jakob.lotm.beyonders.abilities.abyss.AbyssSeeds.DefilingSeedAbility;
import de.jakob.lotm.beyonders.abilities.abyss.DevilWorship.DevilWorshipAbility;
import de.jakob.lotm.beyonders.abilities.abyss.AbyssSeeds.MaliceSeedAbility;
import de.jakob.lotm.beyonders.abilities.abyss.contract.ContractAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.Corroder.BloodlineCorroderAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.Curseling.BloodlineBloodDropAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.Curseling.BloodlineCurselingAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.Curseling.BloodlineDesireSymbiosisAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.Phantom.BloodlinePhantomAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.Shapeshifter.BloodlineSkinshifterAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.FlameDevil.FlameCageAbility;
import de.jakob.lotm.beyonders.abilities.abyss.FlameSpellsAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.FlameDevil.SwordOfLavaAbility;
import de.jakob.lotm.beyonders.abilities.common.*;
import de.jakob.lotm.beyonders.abilities.paragon.AlchemyAbility;
import de.jakob.lotm.beyonders.abilities.paragon.AppraisalAbility;
import de.jakob.lotm.beyonders.abilities.paragon.LifeExtractionAbility;
import de.jakob.lotm.beyonders.abilities.paragon.AstronomyAbility;
import de.jakob.lotm.beyonders.abilities.paragon.BodyModificationAbility;
import de.jakob.lotm.beyonders.abilities.paragon.DissociationAbility;
import de.jakob.lotm.beyonders.abilities.paragon.EnvironmentControllerAbility;
import de.jakob.lotm.beyonders.abilities.paragon.GolemCreationParagonAbility;
import de.jakob.lotm.beyonders.abilities.paragon.KnowledgeSpiritAbility;
import de.jakob.lotm.beyonders.abilities.paragon.KnowledgeParagonAbility;
import de.jakob.lotm.beyonders.abilities.paragon.ManufacturingAbility;
import de.jakob.lotm.beyonders.abilities.paragon.SurvivalKnowledgeAbility;
import de.jakob.lotm.beyonders.abilities.common.LuckPerceptionAbility;
import de.jakob.lotm.beyonders.abilities.justiciar.*;
import de.jakob.lotm.beyonders.abilities.darkness.*;
import de.jakob.lotm.beyonders.abilities.death.*;
import de.jakob.lotm.beyonders.abilities.demoness.*;
import de.jakob.lotm.beyonders.abilities.door.*;
import de.jakob.lotm.beyonders.abilities.door.PositionAuthority.*;
import de.jakob.lotm.beyonders.abilities.error.*;
import de.jakob.lotm.beyonders.abilities.twilight_giant.*;
import de.jakob.lotm.beyonders.abilities.fool.*;
import de.jakob.lotm.beyonders.abilities.hanged_man.*;
import de.jakob.lotm.beyonders.abilities.mother.*;
import de.jakob.lotm.beyonders.abilities.red_priest.*;
import de.jakob.lotm.beyonders.abilities.sun.*;
import de.jakob.lotm.beyonders.abilities.tyrant.*;
import de.jakob.lotm.beyonders.abilities.visionary.*;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.*;
import de.jakob.lotm.beyonders.abilities.moon.MoonAbilities;
import de.jakob.lotm.beyonders.abilities.white_tower.AnalysisAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.ArtifactSimulationAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.AstralWorldMentorAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.BodyOfHeartAndMindAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.CalamityOfKnowledgeAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.CognizingAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.CreationAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.DeductionAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.ImitationAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.LeverageAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.MisleadingAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.MysticArtsAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.OmniscienceAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.OpenSourceSpellsAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.PrinciplesDomainAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.ProphecyAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.ReadingAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.ReconstructionAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.SelfSealAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.StabilizationArtAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.SymbolReadingAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.TowerOfOmniscienceAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.UnravelAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.WhiteTowerExploitAbility;
import net.minecraft.world.entity.LivingEntity;
import de.jakob.lotm.beyonders.abilities.common.MedicalTreatmentAbility;
import de.jakob.lotm.beyonders.abilities.common.MedicalInspectionAbility;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class AbilityHandler {

    private final HashSet<Ability> abilities = new HashSet<>();
    private final HashSet<Ability> disabledAbilities = new HashSet<>();
    // getById() runs several times per tick per player, so it shouldn't scan every registered ability
    private final HashMap<String, Ability> abilitiesById = new HashMap<>();
    private final Map<String, List<Ability>> abilitiesByRank = new ConcurrentHashMap<>();

    public AbilityHandler() {
        registerAbilities();
        for (Ability ability : abilities) {
            abilitiesById.put(ability.getId(), ability);
        }
    }

    private void registerAbilities() {
        // COMMON
        abilities.add(new CogitationAbility("cogitation_ability"));
        abilities.add(new DivinationAbility("divination_ability"));
        abilities.add(new DangerPremonitionDivinationAbility("danger_premonition_divination_ability"));
        abilities.add(new SpiritVisionAbility("spirit_vision_ability"));
        abilities.add(new CurseOfMisfortuneAbility("curse_of_misfortune_ability"));
        abilities.add(new AngelAuthorityAbility("angel_authority_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.common.DivineAuthorityAbility("divine_authority_ability"));
        abilities.add(new AngelFlightAbility("angel_authority_flight"));
        abilities.add(new MythicalCreatureFormAbility("mythical_creature_form_ability"));
        abilities.add(new LuckPerceptionAbility("luck_perception_ability"));
        abilities.add(new ArtifactSealingAbility("artifact_sealing_ability"));

        // HERMIT
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.MysticRitesAbility("mystic_rites_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.MartialArtsAbility("martial_arts_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.WarlockSpellsAbility("warlock_spells_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.ScrollMakingAbility("scroll_making_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.StarRefinementAbility("star_refinement_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.StarlightCageAbility("starlight_cage_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.StarPillarAbility("star_pillar_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.StellarSelfAbility("stellar_self_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.StarConcealmentAbility("star_concealment_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.StarrySeaShuttleAbility("starry_sea_shuttle_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.StarlightArtsAbility("starlight_arts_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.MysticalReenactmentAbility("mystical_reenactment_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.BriefLuckAbility("brief_luck_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.EyesOfMysteryAbility("eyes_of_mystery_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.ClairvoyanceAbility("clairvoyance_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.AnswerPrayerAbility("answer_prayer_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.InformatizationAbility("informatization_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.InformationRevisionAbility("information_revision_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.InformationSightAbility("information_sight_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.FalseInformationAbility("false_information_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.KnowledgeImpartingAbility("knowledge_imparting_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.EmpoweredKnowledgeAbility("empowered_knowledge_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.CardOfBlasphemyAbility("card_of_blasphemy_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.InformationOrbAbility("information_orb_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.SharedInformatizationAbility("shared_informatization_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.DigitalAvatarAbility("digital_avatar_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.AmbushAbility("ambush_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.ForgedThreadsAbility("forged_threads_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.NumerologyAbility("numerology_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.InformationAuthorityAbility("information_authority_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.BackupAbility("backup_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.HidingAbility("hiding_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.IndoctrinationAbility("indoctrination_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.EyeTorrentAbility("eye_torrent_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.LandOfFairyTalesAbility("land_of_fairy_tales_ability"));

        // PARAGON
        abilities.add(new KnowledgeParagonAbility("knowledge_paragon_ability"));
        abilities.add(new SurvivalKnowledgeAbility("survival_knowledge_ability"));
        abilities.add(new AppraisalAbility("appraisal_ability"));
        abilities.add(new ManufacturingAbility("manufacturing_ability"));
        abilities.add(new AstronomyAbility("astronomy_ability"));
        abilities.add(new AlchemyAbility("alchemy_ability"));
        abilities.add(new LifeExtractionAbility("life_extraction_ability"));
        abilities.add(new BodyModificationAbility("body_modification_ability"));
        abilities.add(new MedicalTreatmentAbility("medical_treatment_ability"));
        abilities.add(new MedicalInspectionAbility("medical_inspection_ability"));
        abilities.add(new GolemCreationParagonAbility("golem_creation_paragon_ability"));
        abilities.add(new KnowledgeSpiritAbility("knowledge_spirit_ability"));
        abilities.add(new EnvironmentControllerAbility("environment_controller_ability"));
        abilities.add(new PathwayAuthorityAbility("pathway_authority_ability"));
        abilities.add(new RegenerationControlAbility("regeneration_control_ability"));
        abilities.add(new ManipulateEnvironmentAbility(ManipulateEnvironmentAbility.ID));
        abilities.add(new DissociationAbility("dissociation_ability"));
        abilities.add(new InformationTransformationAbility("information_transformation_ability"));
        abilities.add(new ManufacturingAuthorityAbility("manufacturing_authority_ability"));
        abilities.add(new PrinciplesAuthorityAbility("principles_authority_ability"));
        abilities.add(new CivilizationAuthorityAbility("civilization_authority_ability"));
        abilities.add(new EducationAuthorityAbility("education_authority_ability"));
        abilities.add(new RealityKnowledgeAbility("reality_knowledge_ability"));
        abilities.add(new DivineManufacturingAbility("divine_manufacturing_ability"));
        abilities.add(new LearningAuthorityAbility("learning_authority_ability"));

        // SUN PATHWAY
        abilities.add(new HolySongAbility("holy_song_ability"));
        abilities.add(new HolySongToggleAbility(HolySongToggleAbility.COURAGE_ID, true));
        abilities.add(new HolySongToggleAbility(HolySongToggleAbility.RECOVER_ID, false));
        abilities.add(new EvilDetectionAbility("evil_detection_ability"));
        abilities.add(new SunSpellsAbility("sun_spells_ability"));
        abilities.add(new HolyLightAbility("holy_light_ability"));
        abilities.add(new FireOfLightAbility("fire_of_light_ability"));
        abilities.add(new CleaveOfPurificationAbility("cleave_of_purification_ability"));
        abilities.add(new SunHaloAbility("sun_halo_ability"));
        abilities.add(new HolyOathAbility("holy_oath_ability"));
        abilities.add(new HolyLightSummoningAbility("holy_light_summoning_ability"));
        abilities.add(new HolyWaterAbility("holy_water_ability"));
        abilities.add(new NotarizationAbility("notarization_ability"));
        abilities.add(new HolyContractAbility("holy_contract_ability"));
        abilities.add(new GodSaysItsEffectiveAbility("notary_buff_ability"));
        abilities.add(new GodSaysItsNotEffectiveAbility("notary_debuff_ability"));
        abilities.add(new LightOfHolinessAbility("light_of_holiness_ability"));
        abilities.add(new PurificationHaloAbility("purification_halo_ability"));
        abilities.add(new SolarOathAbility("solar_oath_ability"));
        abilities.add(new PraiseTheSunAbility("praise_the_sun_ability"));
        abilities.add(new FlaringSunAbility("flaring_sun_ability"));
        abilities.add(new HolyEyeAbility("holy_eye_ability"));
        abilities.add(new UnshadowedSpearAbility("unshadowed_spear_ability"));
        abilities.add(new UnshadowedDomainAbility("unshadowed_domain_ability"));
        abilities.add(new HolyEquipmentAbility("holy_equipment_ability"));
        abilities.add(new PurificationAbility("purification_ability"));
        abilities.add(new WallOfLightAbility("wall_of_light_ability"));
        abilities.add(new SwordOfJusticeAbility("sword_of_justice_ability"));
        abilities.add(new SetOfPrinciplesAbility("set_of_principles_ability"));
        abilities.add(new JudgementOfJusticeAbility("judgement_of_justice_ability"));
        abilities.add(new JusticeHaloAbility("justice_halo_ability"));
        abilities.add(new SpearOfLightAbility("spear_of_light_ability"));
        abilities.add(new SolarEnvoyAbility("solar_envoy_ability"));
        abilities.add(new SunAbility("sun_ability"));
        abilities.add(new SunEmbodimentAbility("sun_embodiment_ability"));
        abilities.add(new SunBlinkAbility("sun_blink_ability"));
        abilities.add(new LightTravelAbility("light_travel_ability"));
        abilities.add(new SunbirdRestraintAbility("sunbird_restraint_ability"));
        abilities.add(new ServantOfFaithAbility("servant_of_faith_ability"));
        abilities.add(new IncarnationOfOrderAbility("incarnation_of_order_ability"));
        abilities.add(new SunCreationAbility("sun_creation_ability", false));
        abilities.add(new SunCreationAbility("true_sun_creation_ability", true));
        abilities.add(new SunHolinessAuthorityAbility("sun_holiness_authority_ability"));
        abilities.add(new SupernovaAbility("supernova_ability"));
        abilities.add(new WingsOfLightAbility("wings_of_light_ability"));
        abilities.add(new PureWhiteLightAbility("pure_white_light_ability"));
        abilities.add(new DivineKingdomManifestationAbility("divine_kingdom_manifestation_ability"));
        abilities.add(new LightAuthorityAbility("light_authority_ability"));
        abilities.add(new EternalDaytimeAbility("eternal_daytime_ability"));

        // RED-PRIEST PATHWAY
        abilities.add(new TrapAbility("trap_ability"));
        abilities.add(new ProvokingAbility("provoking_ability"));
        abilities.add(new PyrokinesisAbility("pyrokinesis_ability"));
        abilities.add(new CompressionAbility("compression_ability"));
        abilities.add(new FireArmorAbility("fire_armor_ability"));
        abilities.add(new ConjureAbility("conjure_ability"));
        abilities.add(new FlameClonesAbility("flame_clones_creation_ability"));
        abilities.add(new CullAbility(CullAbility.ID));
        abilities.add(new FlameMasteryAbility("flame_mastery_ability"));
        abilities.add(new SteelMasteryAbility("steel_mastery_ability"));
        abilities.add(new SteelSkinAbility(SteelSkinAbility.ID));
        abilities.add(new ChainOfCommandAbility("chain_of_command_ability"));
        abilities.add(new WarCryAbility("war_cry_ability"));
        abilities.add(new WarSongAbility("war_song_ability"));
        abilities.add(new FogOfWarAbility("fog_of_war_ability"));
        abilities.add(new EssenceOfWarAbility("essence_of_war_ability"));
        abilities.add(new SacrificeAbility("sacrifice_ability"));
        abilities.add(new FlightAbility("flight_ability"));
        abilities.add(new WeatherManipulationAbility("weather_manipulation_ability"));
        abilities.add(new ConqueringAbility("conquering_ability"));
        abilities.add(new FlameAuthorityAbility("flame_authority_ability"));
        abilities.add(new HeightenedSensesAbility(HeightenedSensesAbility.ID));
        abilities.add(new WeaknessInvestigationAbility(WeaknessInvestigationAbility.ID));
        abilities.add(new PrecisionAbility(PrecisionAbility.ID));
        abilities.add(new WeaponizingAbility(WeaponizingAbility.ID));
        abilities.add(new PreciseWeaponizationAbility(PreciseWeaponizationAbility.ID));
        abilities.add(new ExplosiveHitsAbility(ExplosiveHitsAbility.ID));
        abilities.add(new CalmTheWeatherAbility("calm_the_weather_ability"));
        abilities.add(new PuppetSoldierCreationAbility("puppet_soldier_creation_ability"));
        abilities.add(new WarAuthorityAbility("war_authority_ability"));
        abilities.add(new DestructionAuthorityAbility("destruction_authority_ability"));
        abilities.add(new RedPriestDisasterAuthorityAbility("red_priest_disaster_authority_ability"));

        // TYRANT PATHWAY
        abilities.add(new WrathAbility("wrath_ability"));
        abilities.add(new RagingBlowsAbility("raging_blows_ability"));
        abilities.add(new WaterManipulationAbility("water_manipulation_ability"));
        abilities.add(new NavigationAbility("navigation_ability"));
        abilities.add(new HandOfWindAbility("hand_of_wind_ability"));
        abilities.add(new WindManipulationAbility("wind_manipulation_ability"));
        abilities.add(new FloatAbility("float_ability"));
        abilities.add(new FloatingWindAbility("floating_wind_ability"));
        // Hidden flight toggle of Wind Manipulation (sequence 4 and up); WindManipulationAbility looks it up by this id
        abilities.add(new de.jakob.lotm.beyonders.abilities.tyrant.WindManipulationFlightAbility("wind_manipulation_flight"));
        abilities.add(new BlessingsOfWIndAbility("blessings_of_wind_ability"));
        abilities.add(new LightningAbility("lightning_ability"));
        abilities.add(new SirenSongAbility("siren_song_ability"));
        abilities.add(new StrongLightningAbility("strong_lightning_ability"));
        abilities.add(new CataclysmBeaconingAbility("cataclysm_beaconing_ability"));
        abilities.add(new RoarAbility("roar_ability"));
        abilities.add(new WaterMasteryAbility("water_mastery_ability"));
        abilities.add(new LightningStormAbility("lightning_storm_ability"));
        abilities.add(new LightningControlAbility("lightning_control_ability"));
        abilities.add(new WrathOfTheOceanAbility("wrath_of_the_ocean_ability"));
        abilities.add(new SeaMasterAbility("sea_master_ability"));
        abilities.add(new MutualDestructionAbility("mutual_destruction_ability"));
        abilities.add(new ThunderclapAbility("thunderclap_ability"));
        abilities.add(new MagneticPolePullAbility("magnetic_pole_pull_ability"));
        abilities.add(new CalamityCreationAbility("calamity_creation_ability"));
        abilities.add(new EnergyTransformationAbility("energy_transformation_ability"));
        abilities.add(new HeavenlyPunishmentAbility("heavenly_punishment_ability"));
        abilities.add(new ElectromagneticTornadoAbility("electromagnetic_tornado_ability"));
        abilities.add(new RoarOfTheThunderGodAbility("roar_of_the_thunder_god_ability"));
        abilities.add(new StormHellAbility("storm_hell_ability"));
        abilities.add(new OceanOfLightningAbility("ocean_of_lightning_ability"));
        abilities.add(new MatterAuthorityAbility("matter_authority_ability"));
        abilities.add(new ThunderAuthorityAbility("thunder_authority_ability"));
        abilities.add(new AuraOfTyrannyAbility("aura_of_tyranny_ability"));
        abilities.add(new CalamitiesAuthorityAbility("calamities_authority_ability"));
        abilities.add(new DreadfulHeavenAbility("dreadful_heaven_ability"));
        abilities.add(new WaterAuthorityAbility("water_authority_ability"));

        // ABYSS PATHWAY
        abilities.add(new ToxicSmokeAbility("toxic_smoke_ability"));
        abilities.add(new PoisonousFlameAbility("poisonous_flame_ability"));
        abilities.add(new DemonicAttributeAbility("demonic_attribute_ability"));
        abilities.add(new FilthyClawsAbility("filth_claws_ability"));
        abilities.add(new DevilWorshipAbility("devil_worship_ability"));
        abilities.add(new FlameSpellsAbility("flame_spells_ability"));
        abilities.add(new LanguageOfFoulnessAbility("language_of_foulness_ability"));
        abilities.add(new DevilTransformationAbility("devil_transformation_ability"));
        abilities.add(new ContractAbility("contract_ability"));
        abilities.add(new BloodlineSkinshifterAbility("bloodline_shapeshifter_ability"));
        abilities.add(new BloodlineCorroderAbility("bloodline_corroder_ability"));
        abilities.add(new BloodlineCurselingAbility("bloodline_curseling_ability"));
        abilities.add(new BloodlineBloodDropAbility("bloodline_blood_drop_ability"));
        abilities.add(new BloodlineDesireSymbiosisAbility("bloodline_desire_symbiosis_ability"));
        abilities.add(new BloodlinePhantomAbility("bloodline_phantom_ability"));
        abilities.add(new DangerPremonitionAbility("danger_premonition_ability"));
        abilities.add(new FlameCageAbility("flame_cage_ability"));
        abilities.add(new ShadowShiftAbility("shadow_shift_ability"));
        abilities.add(new SwordOfLavaAbility("sword_of_lava_ability"));
        abilities.add(new AvatarOfDesireAbility("avatar_of_desire_ability"));
        abilities.add(new DefilingSeedAbility("defiling_seed_ability"));
        abilities.add(new DemonicSpellsAbility("demonic_spells_ability"));
        abilities.add(new DemonicClawsAbility("demonic_claws_ability"));
        abilities.add(new MindFogAbility("mind_fog_ability"));
        abilities.add(new DesireControlAbility("desire_control_ability"));
        abilities.add(new CorruptingVoiceAbility("corrupting_voice_ability"));
        abilities.add(new MaliceSeedAbility("malice_seed_ability"));
        abilities.add(new ColdBloodedSeedAbility("cold_blooded_seed_ability"));
        abilities.add(new BloodSovereignAbility("blood_sovereign_ability"));
        abilities.add(new BloodDomainAbility("blood_domain_ability"));
        abilities.add(new BloodDodgeAbility("blood_dodge_ability"));
        abilities.add(new DoorToTheAbyssAbility("door_to_the_abyss_ability"));
        abilities.add(new FearAuraAbility("fear_aura_ability"));
        abilities.add(new MonarchOfTheSinfulAbility("monarch_of_the_sinful_ability"));
        abilities.add(new TheCorroderAbility("corroder_ability"));
        abilities.add(new FlamesOfTheAbyssAbility("flames_of_the_abyss_ability"));
        abilities.add(new DegenerationAbility("degeneration_ability"));
        abilities.add(new DivineKingdomAbyssAbility("divine_kingdom_abyss_ability"));
        abilities.add(new AbyssalAwakeningAbility("abyssal_awakening_ability"));


        // FOOL PATHWAY
        abilities.add(new AirBulletAbility("air_bullet_ability"));
        abilities.add(new PaperEquipmentAbility("paper_equipment_ability"));
        abilities.add(new DamageTransferAbility("damage_transfer_ability"));
        abilities.add(new FlameControllingAbility("flame_controlling_ability"));
        abilities.add(new PaperFigurineSubstituteAbility("paper_figurine_substitute_ability"));
        abilities.add(new FlamingJumpAbility("flaming_jump_ability"));
        abilities.add(new UnderWaterBreathingAbility("underwater_breathing_ability"));
        abilities.add(new ShapeShiftingAbility("shapeshifting_ability"));
        abilities.add(new PuppeteeringAbility("puppeteering_ability"));
        abilities.add(new MarionetteControllingAbility("marionette_controlling_ability"));
        abilities.add(new HistoricalVoidSummoningAbility("historical_void_summoning_ability"));
        abilities.add(new HistoricalVoidSummonSelfAbility("historical_void_summon_self_ability"));
        abilities.add(new HistoricalVoidBorrowingAbility("historical_void_borrowing_ability"));
        abilities.add(new HistoricalVoidHidingAbility("historical_void_hiding_ability"));
        abilities.add(new MiracleCreationAbility("miracle_creation_ability"));
        abilities.add(new GraftingAbility("grafting_ability"));
        abilities.add(new GraftingAbilitiesAbility("grafting_abilities_ability"));
        abilities.add(new FoolingAbility("fooling_ability"));

        // DARKNESS PATHWAY
        abilities.add(new MidnightPoemAbility("midnight_poem_ability"));
        abilities.add(new NightmareAbility("nightmare_ability"));
        abilities.add(new RequiemAbility("requiem_ability"));
        abilities.add(new SpiritCommandingAbility("spirit_commanding_ability"));
        abilities.add(new NightDomainAbility("night_domain_ability"));
        abilities.add(new HairEntanglementAbility("hair_entanglement_ability"));
        abilities.add(new LesserConcealmentAbility("lesser_concealment_ability"));
        abilities.add(new HorrorAuraAbility("horror_aura_ability"));
        abilities.add(new SurgeOfDarknessAbility("surge_of_darkness_ability"));
        abilities.add(new ConcealmentAbility("concealment_ability"));
        abilities.add(new ConcealmentAuthorityAbility("concealment_authority_ability"));
        abilities.add(new IdentityConcealmentAbility("identity_concealment_ability"));
        abilities.add(new ConcealedDomainAbility("concealed_domain_ability"));
        abilities.add(new SwordOfDarknessAbility("sword_of_darkness_ability"));
        abilities.add(new MisfortuneAuthorityAbility("misfortune_authority_ability"));
        abilities.add(new DarknessAuthorityAbility("darkness_authority_ability"));
        abilities.add(new SpiritualityTideAbility("spirituality_tide_ability"));

        // DEMONESS PATHWAY
        abilities.add(new ShadowConcealmentAbility("shadow_concealment_ability"));
        abilities.add(new MightyBlowAbility("mighty_blow_ability"));
        abilities.add(new InstigationAbility("instigation_ability"));
        abilities.add(new BlackFlameAbility("black_flame_ability"));
        abilities.add(new FrostAbility("frost_ability"));
        abilities.add(new InvisibilityAbility("invisibility_ability"));
        abilities.add(new MirrorSubstituteAbility("mirror_substitution_ability"));
        abilities.add(new ThreadManipulationAbility("thread_manipulation_ability"));
        abilities.add(new CharmAbility("charm_ability"));
        abilities.add(new CharmGazeAbility("charm_gaze_ability"));
        abilities.add(new DiseaseAbility("disease_ability"));
        abilities.add(new PlagueAbility("plague_ability"));
        abilities.add(new MirrorWorldTraversalAbility("mirror_world_traversal_ability"));
        abilities.add(new MirrorSelfAbility("mirror_self_ability"));
        abilities.add(new CurseAbility("curse_ability"));
        abilities.add(new BloodLossAbility("blood_loss_ability"));
        abilities.add(new AuraOfFlamesAbility(AuraOfFlamesAbility.ID));
        abilities.add(new HairFightingAbility(HairFightingAbility.ID));
        abilities.add(new RemoveTracesAbility(RemoveTracesAbility.ID));
        abilities.add(new PetrificationAbility("petrification_ability"));
        abilities.add(new DisasterManifestationAbility("disaster_manifestation_ability"));
        abilities.add(new StructuralCollapseAbility("structural_collapse_ability"));
        abilities.add(new ApocalypseAbility("apocalypse_ability"));
        abilities.add(new ChaosAuthorityAbility("chaos_authority_ability"));
        abilities.add(new InstigativeNatureAbility(InstigativeNatureAbility.ID));
        abilities.add(new EnvelopWeaponAbility("envelop_weapon_ability"));
        abilities.add(new FrostManipulationAbility("frost_manipulation_ability"));
        abilities.add(new MirrorHideoutAbility(MirrorHideoutAbility.ID));
        abilities.add(new BlackFlameCleanseAbility("black_flame_cleanse_ability"));
        abilities.add(new MirrorAreaAbility("mirror_area_ability"));
        abilities.add(new PlagueToggleAbility(PlagueToggleAbility.ID));
        abilities.add(new MirrorProjectionAbility("mirror_projection_ability"));
        abilities.add(new MirrorMazeAbility("mirror_maze_ability"));
        abilities.add(new MirrorKingdomAbility("mirror_kingdom_ability"));
        abilities.add(new MirrorWorldManipulationAbility("mirror_world_manipulation_ability"));
        abilities.add(new MirrorEyesAbility("mirror_eyes_ability"));
        abilities.add(new CurseOfDestinyAbility("curse_of_destiny_ability"));
        abilities.add(new LeaveAWordToggleAbility(LeaveAWordToggleAbility.ID));
        abilities.add(new MirrorEntitySummoningAbility("mirror_entity_summoning_ability"));
        abilities.add(new PlagueAuthorityAbility("plague_authority_ability"));
        abilities.add(new StillnessAndStagnationAbility("stillness_and_stagnation_ability"));
        abilities.add(new MirrorWorldOwnerAbility("mirror_world_owner_ability"));
        abilities.add(new FuseToggleAbility(FuseToggleAbility.ID));

        abilities.add(new AuraSensingAbility("aura_sensing_ability"));
        abilities.add(new ListeningAbility("listening_ability"));
        abilities.add(new ReadingAbility("reading_ability"));
        abilities.add(new DeductionAbility("deduction_ability"));
        abilities.add(new ReconstructionAbility("reconstruction_ability"));
        abilities.add(new AnalysisAbility("white_tower_analysis_ability"));
        abilities.add(new ImitationAbility("imitation_ability"));
        abilities.add(new MysticArtsAbility("mystic_arts_ability"));
        abilities.add(new StabilizationArtAbility("stabilization_art_ability"));
        abilities.add(new ArtifactSimulationAbility("artifact_simulation_ability"));
        abilities.add(new ProphecyAbility("white_tower_prophecy_ability"));
        abilities.add(new SelfSealAbility("self_seal_ability"));
        abilities.add(new CognizingAbility("cognizing_ability"));
        abilities.add(new LeverageAbility("leverage_ability"));
        abilities.add(new SymbolReadingAbility("symbol_reading_ability"));
        abilities.add(new MisleadingAbility("misleading_ability"));
        abilities.add(new UnravelAbility("unravel_ability"));
        abilities.add(new BodyOfHeartAndMindAbility("body_of_heart_and_mind_ability"));
        abilities.add(new OmniscienceAbility("omniscience_ability"));
        abilities.add(new WhiteTowerExploitAbility("white_tower_exploit_ability"));
        abilities.add(new AstralWorldMentorAbility("astral_world_mentor_ability"));
        abilities.add(new OpenSourceSpellsAbility("open_source_spells_ability"));
        abilities.add(new PrinciplesDomainAbility("principles_domain_ability"));
        abilities.add(new CalamityOfKnowledgeAbility("calamity_of_knowledge_ability"));
        abilities.add(new CreationAbility("creation_ability"));
        abilities.add(new TowerOfOmniscienceAbility("tower_of_omniscience_ability"));
        abilities.add(new ShadowLurkingAbility("shadow_lurking_ability"));
        abilities.add(new ShadowShapingAbility("shadow_shaping_ability"));
        abilities.add(new ConjuredWeaponAbility("shadow_weapon_ability", () -> de.jakob.lotm.item.ModItems.SHADOW_BLADE.get(), 7, false));
        abilities.add(new ShadowManipulationAbility("shadow_manipulation_ability"));
        abilities.add(new ShadowChrysalisAbility("shadow_chrysalis_ability"));
        abilities.add(new ShadowCurseAbility("shadow_curse_ability"));
        abilities.add(new SummonShadowsAbility("summon_shadows_ability"));
        abilities.add(new FleshCloakAbility("flesh_cloak_ability"));
        abilities.add(new FleshBloodFusionAbility("flesh_blood_fusion_ability"));
        abilities.add(new FleshBombAbility("flesh_bomb_ability"));
        abilities.add(new FleshBulletsAbility("flesh_bullets_ability"));
        abilities.add(new FleshServantsAbility("flesh_servants_ability"));
        abilities.add(new FleshBloodCurseAbility("flesh_blood_curse_ability"));
        abilities.add(new DevouringAbility("devouring_ability"));
        abilities.add(new ExtraLimbsAbility("extra_limbs_ability"));
        abilities.add(new ConjuredWeaponAbility("bone_weapons_ability", () -> de.jakob.lotm.item.ModItems.BONE_BLADE.get(), 6, true));
        abilities.add(new FleshShapingAbility("flesh_shaping_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.grazing.GrazingAbility("grazing_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulSwitchingAbility("soul_switching_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulReleaseAbility("soul_release_ability"));
        abilities.add(new ControllingShadowsAbility("controlling_shadows_ability"));
        abilities.add(new ConjuredWeaponAbility("cull_of_spiritual_flesh_ability", () -> de.jakob.lotm.item.ModItems.CULL_GREATSWORD.get(), 4, false));
        abilities.add(new BlackArmorAbility("black_armor_ability"));
        abilities.add(new ShadowOfDepravationAbility("shadow_of_depravation_ability"));
        abilities.add(new CommandeeringShadowsAbility("commandeering_shadows_ability"));
        abilities.add(new FleshRugAbility("flesh_rug_ability"));
        abilities.add(new TrinityAbility("trinity_ability"));
        abilities.add(new ProfaneLanguageAbility("profane_language_ability"));
        abilities.add(new SelfProclamationAbility("self_proclamation_ability"));
        abilities.add(new SpiritualCullAbility("spiritual_cull_ability"));
        abilities.add(new ProfaneCurseAbility("profane_curse_ability"));
        abilities.add(new ShadowWorldStepAbility("shadow_world_step_ability"));
        abilities.add(new BetrayalAbility("betrayal_ability"));
        abilities.add(new BlasphemerDieAbility("blasphemer_die_ability"));
        abilities.add(new OceanOfDarknessAbility("ocean_of_darkness_ability"));
        abilities.add(new SinBearingAbility("sin_bearing_ability"));
        abilities.add(new HangedSacrificeAbility("hanged_sacrifice_ability"));
        abilities.add(new DevouringDarknessAbility("devouring_darkness_ability"));
        abilities.add(new MutationAbility("mutation_ability"));
        abilities.add(new DegenerateNatureAbility("degenerate_nature_ability"));
        abilities.add(new SeedOfFilthAbility("seed_of_filth_ability"));
        abilities.add(new DivineProfaneLanguageAbility("divine_profane_language_ability"));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility("soul_art_fire_charge", de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility.Art.FIRE_CHARGE, 3f));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility("soul_art_ghast_fireball", de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility.Art.GHAST_FIREBALL, 6f));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility("soul_art_blink", de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility.Art.BLINK, 4f));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility("soul_art_fangs", de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility.Art.FANGS, 6f));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility("soul_art_web", de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility.Art.WEB, 8f));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility("soul_art_sonic_boom", de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility.Art.SONIC_BOOM, 10f));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility("soul_art_wither_skull", de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility.Art.WITHER_SKULL, 6f));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility("soul_art_explosion", de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility.Art.EXPLOSION, 10f));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility("soul_art_arrow_volley", de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility.Art.ARROW_VOLLEY, 4f));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility("soul_art_cursed_brew", de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility.Art.CURSED_BREW, 8f));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility("soul_art_charge", de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility.Art.CHARGE, 6f));
        abilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility("soul_art_levitation_bullet", de.jakob.lotm.beyonders.abilities.hanged_man.grazing.SoulArtAbility.Art.LEVITATION_BULLET, 6f));

        // MOTHER PATHWAY
        abilities.add(new HealingAbility("healing_ability"));
        abilities.add(new GivingLifeAbility("giving_life_ability"));
        abilities.add(new CleansingAbility("cleanse_ability"));
        abilities.add(new SeedCatalyzationAbility("seed_catalyzation_ability"));
        abilities.add(new PlantControllingAbility("plant_controlling_ability"));
        abilities.add(new PoisonCreationAbility("poison_creation_ability"));
        abilities.add(new CrossbreedingAbility("crossbreeding_ability"));
        abilities.add(new NatureSpellsAbility("nature_spells_ability"));
        abilities.add(new ChildOfOakAbility(ChildOfOakAbility.ID));
        abilities.add(new UndergroundTravelAbility("underground_travel_ability"));
        abilities.add(new GolemCreationAbility("golem_creation_ability"));
        abilities.add(new AnimalTransformationAbility(AnimalTransformationAbility.ID));
        abilities.add(new LifeAuraAbility("life_aura_ability"));
        abilities.add(new ArtificialLifeCreationAbility("artificial_life_creation_ability"));
        abilities.add(new CreatureCommandingAbility("creature_commanding_ability"));
        abilities.add(new LifeDeprivationAbility("life_deprivation_ability"));
        abilities.add(new TrialToggleAbility(TrialToggleAbility.DEATH_ID, de.jakob.lotm.beyonders.abilities.mother.trial.DeathTrial.Kind.DEATH));
        abilities.add(new TrialToggleAbility(TrialToggleAbility.MADNESS_ID, de.jakob.lotm.beyonders.abilities.mother.trial.DeathTrial.Kind.LOSING_CONTROL));
        abilities.add(new EvilSpiritTransformationAbility("evil_spirit_transformation_ability"));
        abilities.add(new MaternalEmbraceAbility("maternal_embrace_ability"));
        abilities.add(new ReturnToEarthAbility("return_to_earth_ability"));
        abilities.add(new AreaDesolationAbility("area_desolation_ability"));
        abilities.add(new BloomingAreaAbility("blooming_area_ability"));
        abilities.add(new ReshapingEnvironmentAbility("reshaping_environment_ability"));
        abilities.add(new BecomeOneWithNatureAbility("become_one_with_nature_ability"));
        abilities.add(new WorldCreationAbility("world_creation_ability"));
        abilities.add(new WrathOfNatureAbility("wrath_of_nature_ability"));
        abilities.add(new MotherAuthorityAbility("mother_authority_ability"));
        abilities.add(new EarthAuthorityAbility("earth_authority_ability"));
        abilities.add(new NaturesDomainAbility("natures_domain_ability"));
        abilities.add(new DeathAuthorityAbility(DeathAuthorityAbility.ID));
        abilities.add(new LifeAuthorityAbility("life_authority_ability"));

        // DOOR PATHWAY
        abilities.add(new DoorOpeningAbility("door_opening_ability"));
        abilities.add(new SpellsAbility("spells_ability"));
        abilities.add(new RecordingAbility("recording_ability"));
        abilities.add(new BlinkAbility("blink_ability"));
        abilities.add(new TravelersDoorAbility("travelers_door_ability"));
        abilities.add(new InvisibleHandAbility("invisible_hand_ability"));
        abilities.add(new SpaceConcealmentAbility("space_concealment_ability"));
        abilities.add(new SecretKeepingAbility("secret_keeping_ability"));
        abilities.add(new ConcealedBundleAbility("concealed_bundle_ability"));
        abilities.add(new DoorTransfigurationAbility("door_transfiguration_ability"));
        abilities.add(new BlinkAfterimageAbility("blink_afterimage_ability"));
        abilities.add(new ExileAbility("exile_ability"));
        abilities.add(new DoorSubstitutionAbility("door_substitution_ability"));
        abilities.add(new WanderingAbility("wandering_ability"));
        abilities.add(new SymbolizationAbility("symbolization_ability"));
        abilities.add(new SealingAbility("sealing_ability"));
        abilities.add(new SpatialCageAbility("spatial_cage_ability"));
        abilities.add(new PositionSummonAbility("position_summon_ability"));
        abilities.add(new PositionTravelAbility("position_travel_ability"));
        abilities.add(new PositionCageAbility("position_cage_ability"));
        abilities.add(new PositionSealAbility("position_seal_ability"));
        abilities.add(new PositionTearAbility("position_tear_ability"));
        abilities.add(new PositionFragmentationAbility("position_fragmentation_ability"));
        abilities.add(new PositionFlickerAbility("position_flicker_ability"));
        abilities.add(new SpaceTearingAbility("space_tearing_ability"));
        abilities.add(new WaypointAbility("waypoint_ability"));
        abilities.add(new ReplicatingAbility("replicating_ability"));
        abilities.add(new DistortionFieldAbility("distortion_field_ability"));
        abilities.add(new AreaMiniaturizationAbility("area_miniaturization_ability"));
        abilities.add(new DimensionSightAbility("dimension_sight_ability"));
        abilities.add(new TeleportationAuthorityAbility("teleportation_authority_ability"));
        abilities.add(new SpaceDistortionAbility("space_distortion_ability"));
        abilities.add(new PocketDimensionAbility("pocket_dimension_ability"));
        abilities.add(new BlackHoleAbility("black_hole_ability"));
        abilities.add(new SpaceTimeLabyrinthAbility("space_time_labyrinth_ability"));
        abilities.add(new PlayerTeleportationAbility("player_teleportation_ability"));
        abilities.add(new SpaceTimeStormAbility("space_time_storm_ability"));
        abilities.add(new SpaceFragmentationAbility("space_fragmentation_ability"));
        abilities.add(new ConceptualizationAbility("conceptualization_ability"));
        abilities.add(new DoorAuthorityAbility("door_authority_ability"));
        abilities.add(new ConcealNameAbility("conceal_name_ability"));
        abilities.add(new SealingAuthorityAbility("sealing_authority_ability"));

        // VISIONARY PATHWAY
        abilities.add(new SpectatingAbility("spectating_ability"));
        abilities.add(new TelepathyAbility("telepathy_ability"));
        abilities.add(new PsychologicalCueAbility("psychological_cue_ability"));
        abilities.add(new FrenzyAbility("frenzy_ability"));
        abilities.add(new AweAbility("awe_ability"));
        abilities.add(new PlacateAbility("placate_ability"));
        abilities.add(new PsychologicalInvisibilityAbility("psychological_invisibility_ability"));
        abilities.add(new BattleHypnosisAbility("battle_hypnosis_ability"));
        abilities.add(new DragonScalesAbility("dragon_scales_ability"));
        abilities.add(new SleepInducementAbility("sleep_inducement_ability"));
        abilities.add(new DreamTraversalAbility("dream_traversal_ability"));
        abilities.add(new NightmareSpectatorAbility("nightmare_spectator_ability"));
        abilities.add(new VirtualPersonaAbility("virtual_persona_ability"));
        abilities.add(new ManipulationAbility("manipulation_ability"));
        abilities.add(new MentalPlagueAbility("mental_plague_ability"));
        abilities.add(new DreamWeaveAbility("dream_weave_ability"));
        abilities.add(new DreamMazeAbility("dream_maze_ability"));
        abilities.add(new PureIdealismAbility("pure_idealism_ability"));
        abilities.add(new DiscernmentAbility("discernment_ability"));
        abilities.add(new DisasterFantasiaAbility("disaster_fantasia_ability"));
        abilities.add(new StoryWritingAbility("story_writing_ability"));
        abilities.add(new EnvisionPositionAbility("envision_position_ability"));

        abilities.add(new MindWorldAuthorityAbility("mind_world_authority_ability"));
        abilities.add(new MindWorldAuthorityEnvisioningAbility("mind_world_authority_envisioning_ability"));

        // WHEEL OF FORTUNE PATHWAY
        abilities.add(new PsycheStormAbility("psyche_storm_ability"));
        abilities.add(new CalamityAttractionAbility("calamity_attraction_ability"));
        abilities.add(new LuckReleaseAbility("luck_release_ability"));
        abilities.add(new MisfortuneGiftingAbility("misfortune_gifting_ability"));
        abilities.add(new MisfortuneFieldAbility("misfortune_field_ability"));
        abilities.add(new BlessingAbility("blessing_ability"));
        abilities.add(new SpiritualBaptismAbility("spiritual_baptism_ability"));
        abilities.add(new DisorderAuthorityAbility("disorder_authority_ability"));
        abilities.add(new ShatterFateAbility("shatter_fate_ability"));
        abilities.add(new DisorderFateAbility("disorder_fate_ability"));
        abilities.add(new FateKeeperAbility("fate_keeper_ability"));
        abilities.add(new MurphysLawAbility("murphys_law_ability"));
        abilities.add(new WordsOfMisfortuneAbility("words_of_misfortune_ability"));
        abilities.add(new ConnectionOfFateAbility("connection_of_fate_ability"));
        abilities.add(new FateAbility("fate_ability"));
        abilities.add(new RevelationOfFateAbility("revelation_of_fate_ability"));
        //abilities.add(new ProphecyAbility("prophecy_ability"));
        abilities.add(new CycleOfFateAbility("cycle_of_fate_ability"));
        abilities.add(new RebootAbility("reboot_ability"));
        abilities.add(new TunnelEffectAbility("tunnel_effect_ability"));
        abilities.add(new GlobalLuckAbility("global_luck_ability"));
        abilities.add(new ProbabilityAbility("probability_ability"));
        abilities.add(new LightConeWorldAbility("light_cone_world_ability"));
        abilities.add(new MercuryRebootAbility("mercury_reboot_ability"));
        abilities.add(new LuckySenseAbility("lucky_sense_ability"));
        abilities.add(new PassiveLuckMenuAbility("passive_luck_menu_ability"));

        // JUSTICIAR PATHWAY
        abilities.add(new AuthorityAbility("authority_ability"));
        abilities.add(new RecognitionAbility("recognition_ability"));
        abilities.add(new JurisdictionAbility("jurisdiction_ability"));
        abilities.add(new EyeOfOrderAbility("eye_of_order_ability"));
        abilities.add(new IllusionaryTortureDevicesAbility("illusionary_torture_devices_ability"));
        abilities.add(new VerdictExileAbility("verdict_exile_ability"));
        abilities.add(new ProhibitionAbility("prohibition_ability"));
        abilities.add(new ImprisonAbility("imprison_ability"));
        abilities.add(new JusticeLanguageAbility("justice_language_ability"));
        abilities.add(new ConfinementAbility("confinement_ability"));
        abilities.add(new PunishmentAbility("punishment_ability"));
        abilities.add(new LawAbility("law_ability"));
        abilities.add(new ExecutionAbility("execution_ability"));
        abilities.add(new BalancingAbility("balancing_ability"));
        abilities.add(new SwordOfJudgmentAbility("sword_of_judgment_ability"));
        abilities.add(new DeliveringJudgmentAbility("delivering_judgment_ability"));
        abilities.add(new ExileOfBalanceAbility("exile_of_balance_ability"));
        abilities.add(new IndividualBalanceAbility("individual_balance_ability"));
        abilities.add(new OrderProxyAbility("order_proxy_ability"));
        abilities.add(new AncientCourtOfJudgmentAbility("ancient_court_of_judgment_ability"));
        abilities.add(new WorldJudgmentAbility("world_judgment_ability"));


        // ERROR PATHWAY
        abilities.add(new TheftAbility("theft_ability"));
        abilities.add(new MentalDisruptionAbility("mental_disruption_ability"));
        abilities.add(new DecryptionAbility("decryption_ability"));
        abilities.add(new GiftAbility("gift_ability"));
        abilities.add(new AbilityTheftAbility("ability_theft_ability"));
        abilities.add(new MundaneConceptualTheft("mundane_conceptual_theft_ability"));
        // ids kept from the old parasitation abilities so existing wheels and bars keep working
        abilities.add(new ParasitismAbility("parasitation_ability"));
        abilities.add(new AvatarNetworkAbility("host_controlling_ability"));
        abilities.add(new WormSplittingAbility("avatar_creation_ability"));
        abilities.add(new DeceitAbility("deceit_ability"));
        abilities.add(new LoopHoleCreationAbility("loophole_creation_ability"));
        abilities.add(new FateSiphoningAbility("fate_siphoning_ability"));
        abilities.add(new ConceptualTheftAbility("conceptual_theft_ability"));
        abilities.add(new TimeManipulationAbility("time_manipulation_ability"));
        abilities.add(new PickpocketAbility("pickpocket_ability"));
        abilities.add(new ErrorEloquenceAbility("error_eloquence_ability"));
        abilities.add(new SuperiorObservationFocusAbility("superior_observation_focus_ability"));
        abilities.add(new StealYourselfAbility("steal_yourself_ability"));
        abilities.add(new TreasureHunterAbility("treasure_hunter_ability"));
        abilities.add(new DeceiveMindsAbility("deceive_minds_ability"));
        abilities.add(new DeceiveWorldAbility("deceive_world_ability"));
        abilities.add(new DeceiveConnectionAbility("deceive_connection_ability"));
        abilities.add(new TamperFateAbility("tamper_fate_ability"));
        abilities.add(new StealFateAbility("steal_fate_ability"));
        abilities.add(new StealCharacteristicAbility("steal_characteristic_ability"));
        abilities.add(new StealConnectionAbility("steal_connection_ability"));
        abilities.add(new StealAuthorityAbility("steal_authority_ability"));
        abilities.add(new StealUniquenessAbility("steal_uniqueness_ability"));

        // DEATH PATHWAY
        abilities.add(new EyeOfDeathAbility("eye_of_death_ability"));
        abilities.add(new SpiritCommunicationAbility("spirit_communication_ability"));
        abilities.add(new ZombieDisguiseAbility("zombie_disguise_ability"));
        abilities.add(new SpiritChannelingAbility("spirit_channeling_ability"));
        abilities.add(new RestructionAbility("restruction_ability"));
        abilities.add(new WordOfSpiritAbility("word_of_spirit_ability"));
        abilities.add(new DoorToTheUnderworldAbility("door_to_the_underworld_ability"));
        abilities.add(new InternalUnderworldAbility("internal_underworld_ability"));
        abilities.add(new DeathEnvoyAbility("death_envoy_ability"));
        abilities.add(new UndyingSealAbility("undying_seal_ability"));
        abilities.add(new SpiritWorldTraversalAbility("spirit_world_traversal_ability"));
        abilities.add(new BloodlineInheritanceAbility("bloodline_inheritance_ability"));
        abilities.add(new DeathSpellsAbility("death_spells_ability"));
        abilities.add(new PaleEyeAbility("pale_eye_ability"));
        abilities.add(new HandOfLifeAbility("hand_of_life_ability"));
        abilities.add(new HandOfDeathAbility("hand_of_death_ability"));
        abilities.add(new DeathFlameAbility("death_flame_ability"));
        abilities.add(new NationOfTheDeadAbility("nation_of_the_dead_ability"));

        // BLACK EMPEROR
        abilities.add(new BlackEmperorEloquenceAbility("blackemperor_eloquence_ability"));
        abilities.add(new BribeAbility("briber_ability"));
        abilities.add(new DistortionAbility("distortion_ability"));
        abilities.add(new SealAbility("seal_ability"));
        abilities.add(new CorrosionAbility("corrosion_ability"));
        abilities.add(new DisorderAbility("disorder_ability"));
        abilities.add(new DistortRuleAbility("distort_rule_ability"));
        abilities.add(new AbolitionAbility("abolition_ability"));
        abilities.add(new FrenziedSwordAbility("frenzied_sword_ability"));
        abilities.add(new MajesticAuraAbility("majesty_ability"));
        abilities.add(new ExploitAbility("exploit_ability"));
        abilities.add(new MagnifyAbility("magnify_ability"));
        abilities.add(new BestowmentAbility("bestowment_ability"));
        abilities.add(new GigantificationAbility("gigantification_ability"));
        abilities.add(new SuperiorAbility("commanding_presence_ability"));
        abilities.add(new DistortionAuthorityAbility("distortion_authority_ability"));
        abilities.add(new DistortionSpaceAbility("distortion_space_ability"));
        abilities.add(new DefinitionAuthorityIndividualAbility("definition_authority_individual_ability"));
        abilities.add(new DefinitionAuthorityAbility("definition_authority_ability"));
        abilities.add(new DefinitionAuthorityTerrainAbility("definition_authority_terrain_ability"));
        abilities.add(new WorldDistortionAuthorityAbility("world_distortion_authority_ability"));
        abilities.add(new DefinitionWorldAbility("definition_world_ability"));
        abilities.add(new ExploitMindAbility("exploit_mind_ability"));
        abilities.add(new AutocratAuthorityAbility("autocrat_authority_ability"));
        abilities.add(new DisorderDistanceAbility("disorder_distance_ability"));
        abilities.add(new EntropyAbility("entropy_ability"));
        abilities.add(new RebuiltOrderAbility("rebuilt_order_ability"));
        abilities.add(new DivineKingdomBlackEmperorAbility("divine_kingdom_black_emperor_ability"));


        //TWILIGHT
        abilities.add(new LightOfDawnAbility("light_of_dawn_ability"));
        abilities.add(new DawnArmorAbility("dawn_armor_ability"));
        abilities.add(new ArsenalOfDawnAbility("arsenal_of_dawn_ability"));
        abilities.add(new HurricaneOfLightAbility("hurricane_of_light_ability"));
        abilities.add(new ProtectionAbility("protection_ability"));
        abilities.add(new EyeOfDemonHuntingAbility("eye_of_demon_hunting_ability"));
        abilities.add(new KnowledgeAbility("knowledge_ability"));
        abilities.add(new MindConcealmentAbility("mind_concealment_ability"));
        abilities.add(new LightOfDawnCoatingAbility("light_of_dawn_coating_ability"));
        abilities.add(new MercuryLiquefactionAbility("mercury_liquefaction_ability"));
        abilities.add(new MercuryArmoryAbility("mercury_armory_ability"));
        abilities.add(new SilverRapierAbility("silver_rapier_ability"));
        abilities.add(new LightConcealmentAbility("light_concealment_ability"));
        abilities.add(new SilverArmorAbility("silver_armor_ability"));
        abilities.add(new GiantificationAbility("giantification_ability"));
        abilities.add(new BasicTwilightAuthorityAbility("basic_twilight_authority_ability"));
        abilities.add(new TwilightAuthorityAbility("twilight_authority_ability"));
        abilities.add(new DevastationAuthorityAbility("devastation_authority_ability"));
        abilities.add(new CombatAuthorityAbility("combat_authority_ability"));
        abilities.add(new TwilightSwordAbility("twilight_sword_ability"));
        abilities.add(new HolinessAuthorityAbility("holiness_authority_ability"));
        abilities.add(new ProxyAbility("proxy_ability"));
        abilities.add(new LastStandAbility("last_stand_ability"));
        abilities.add(new ServantsAbility("servants_ability"));
        MoonAbilities.register(abilities);


        //abilities.add(new DivineKingdomAbility("divine_kingdom_ability"));
    }

    public List<String> getRegisteredAbilityIds() {
        return abilities.stream()
                .map(Ability::getId)
                .sorted()
                .toList();
    }

    public HashSet<Ability> getAbilities() {
        return new HashSet<>(abilities);
    }

    public Ability getById(String id) {
        return abilitiesById.get(id);
    }

    public HashSet<Ability> getByPathwayAndSequenceExact(String pathway, int sequence) {
        return abilities
                .stream()
                .filter(ability ->
                        ability.getRequirements().containsKey(pathway) && ability.getRequirements().get(pathway) == sequence)
                .collect(Collectors.toCollection(HashSet::new));
    }

    public ArrayList<Ability> getByPathwayAndSequenceExactOrdered(String pathway, int sequence) {
        return abilities
                .stream()
                .filter(ability ->
                        ability.getRequirements().containsKey(pathway) && ability.getRequirements().get(pathway) == sequence)
                .sorted(Comparator.comparing(Ability::getId))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public HashSet<Ability> getByPathwayAndSequence(String pathway, int sequence) {
        return new HashSet<>(abilitiesByRank.computeIfAbsent(pathway + ":" + sequence, key -> abilities
                .stream()
                .filter(ability ->
                        ability.getRequirements().containsKey(pathway) && ability.getRequirements().get(pathway) >= sequence)
                .toList()));
    }

    public ArrayList<Ability> getByPathwayAndSequenceExactOrderedBySequence(String pathway, int sequence) {
        return new ArrayList<>(
                abilities.stream()
                        .filter(ability -> ability.getRequirements().containsKey(pathway) && ability.getRequirements().get(pathway) == sequence)
                        .sorted(Comparator.comparing(ability -> ability.getRequirements().get(pathway)))
                        .toList()
        );
    }

    public Ability getRandomAbility(String pathway, int sequence, Random random, boolean exact, List<Ability> excluded) {
        List<Ability> pool;
        if (exact) {
            pool = new ArrayList<>(getByPathwayAndSequenceExact(pathway, sequence));
        } else {
            pool = new ArrayList<>(getByPathwayAndSequence(pathway, sequence));
        }

        // filter the pool to remove excluded abilities
        List<Ability> filteredPool = pool.stream()
                .filter(ability -> !excluded.contains(ability))
                .toList();

        if (filteredPool.isEmpty()) return null;
        return filteredPool.get(random.nextInt(filteredPool.size()));
    }

    public List<Ability> getAllAbilitiesForEntity(LivingEntity entity) {
        ArrayList<Ability> applicableAbilities = new ArrayList<>();
        for (Ability ability : getAllAbilitiesOrdered()) {
            if (ability.hasAbility(entity, true)) {
                applicableAbilities.add(ability);
            }
        }
        return applicableAbilities.reversed();
    }

    public void disableAbility(Ability ability) {
        disabledAbilities.add(ability);
    }

    public void enableAbility(Ability ability) {
        disabledAbilities.remove(ability);
    }
    public boolean isDisabled(Ability ability) {
        return disabledAbilities.contains(ability);
    }

    public ArrayList<Ability> getByPathwayAndSequenceOrderedBySequence(String pathway, int sequence) {
        return new ArrayList<>(
                abilities.stream()
                        .filter(ability -> ability.getRequirements().containsKey(pathway) && ability.getRequirements().get(pathway) >= sequence)
                        .sorted(Comparator.comparing(Ability::getId))
                        .sorted(Comparator.comparing(ability -> ability.getRequirements().get(pathway)))
                        .toList()
        );
    }

    public ArrayList<Ability> getAllAbilitiesUpToSequenceOrdered(int sequence) {
        return new ArrayList<>(
                abilities.stream()
                        .filter(ability -> ability.getRequirements().values().stream().anyMatch(reqSeq -> reqSeq >= sequence))
                        .sorted(Comparator.comparing(Ability::getId))
                        .sorted(Comparator.comparingInt(Ability::lowestSequenceUsable).reversed())
                        .toList()
        );
    }

    public ArrayList<Ability> getAllAbilitiesOrdered() {
        return new ArrayList<>(
                abilities.stream()
                        .sorted(Comparator.comparing(Ability::getId))
                        .sorted(Comparator.comparingInt(Ability::lowestSequenceUsable).reversed())
                        .toList()
        );
    }
}