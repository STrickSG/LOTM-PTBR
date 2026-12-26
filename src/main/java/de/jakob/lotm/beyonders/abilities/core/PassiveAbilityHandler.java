package de.jakob.lotm.beyonders.abilities.core;

import de.jakob.lotm.beyonders.abilities.demoness.passives.RulerOfMirrorWorldAbility;
import de.jakob.lotm.beyonders.abilities.demoness.passives.MirrorSightAbility;
import de.jakob.lotm.beyonders.abilities.demoness.passives.IceSkatingAbility;
import de.jakob.lotm.beyonders.abilities.demoness.passives.MaliceSenseAbility;
import de.jakob.lotm.beyonders.abilities.darkness.passives.HighSpiritualityDarknessAbility;
import de.jakob.lotm.beyonders.abilities.paragon.passives.AnalysisAbility;
import de.jakob.lotm.beyonders.abilities.paragon.passives.SpiritWorldMentorAbility;
import de.jakob.lotm.beyonders.abilities.paragon.passives.LearningAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.*;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.Corroder.BloodlineMindRotterAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.FlameDevil.BloodlineFilthFlameSpiritAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.ShadowShifter.BloodlineShadowShiftAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DomainOfBodyAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.FireResistanceAbyssAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.MaliceAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.PhysicalEnhancementsAbyssAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.PoisonResistanceAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.SinLordAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.UndyingBloodAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.WordImmunityAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.LastChanceEmperorAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.MentalResistanceEmperor;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.PhysicalEnhancementsEmperorAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.StrataAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.EmperorCrownAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.EndlessDefinitionAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.FallFromGraceAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.RedefineTargetAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.ResurrectionAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.ShadowOfOrderAbility;
import de.jakob.lotm.beyonders.abilities.darkness.passives.ConcealmentSenseAbility;
import de.jakob.lotm.beyonders.abilities.darkness.passives.DarknessRevivalAbility;
import de.jakob.lotm.beyonders.abilities.darkness.passives.NocturnalityAbility;
import de.jakob.lotm.beyonders.abilities.darkness.passives.PhysicalEnhancementsDarknessAbility;
import de.jakob.lotm.beyonders.abilities.death.passives.PhysicalEnhancementsDeathAbility;
import de.jakob.lotm.beyonders.abilities.death.passives.ReincarnationAbility;
import de.jakob.lotm.beyonders.abilities.death.passives.SolarSensitivityAbility;
import de.jakob.lotm.beyonders.abilities.death.passives.AbsoluteDeathAbility;
import de.jakob.lotm.beyonders.abilities.death.passives.UndeadIgnoranceAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.passives.*;
import de.jakob.lotm.beyonders.abilities.demoness.passives.FeatherFallAbility;
import de.jakob.lotm.beyonders.abilities.demoness.passives.PhysicalEnhancementsDemonessAbility;
import de.jakob.lotm.beyonders.abilities.door.passives.PhysicalEnhancementsDoorAbility;
import de.jakob.lotm.beyonders.abilities.door.passives.SpiritWorldAwarenessAbility;
import de.jakob.lotm.beyonders.abilities.door.passives.VoidImmunityAbility;
import de.jakob.lotm.beyonders.abilities.door.passives.SealingAuthorityPassiveAbility;
import de.jakob.lotm.beyonders.abilities.error.passives.*;
import de.jakob.lotm.beyonders.abilities.fool.passives.*;
import de.jakob.lotm.beyonders.abilities.justiciar.passives.ChaosHuntingAbility;
import de.jakob.lotm.beyonders.abilities.justiciar.passives.EnhancedMentalAttributesAbility;
import de.jakob.lotm.beyonders.abilities.justiciar.passives.PhysicalEnhancementsJusticiarAbility;
import de.jakob.lotm.beyonders.abilities.moon.passives.EmbodimentOfYinAbility;
import de.jakob.lotm.beyonders.abilities.moon.passives.InnerMoonAbility;
import de.jakob.lotm.beyonders.abilities.moon.passives.MoonLifeAbility;
import de.jakob.lotm.beyonders.abilities.moon.passives.MoonPoisonResistanceAbility;
import de.jakob.lotm.beyonders.abilities.moon.passives.NightmareResistanceAbility;
import de.jakob.lotm.beyonders.abilities.moon.passives.PhysicalEnhancementsMoonAbility;
import de.jakob.lotm.beyonders.abilities.moon.passives.RadiantBeautyAbility;
import de.jakob.lotm.beyonders.abilities.moon.passives.SunlightSensitivityAbility;
import de.jakob.lotm.beyonders.abilities.moon.passives.VampirismAbility;
import de.jakob.lotm.beyonders.abilities.paragon.passives.AdaptationAbility;
import de.jakob.lotm.beyonders.abilities.paragon.passives.AppraisalPassiveAbility;
import de.jakob.lotm.beyonders.abilities.paragon.passives.PhysicalEnhancementsParagonAbility;
import de.jakob.lotm.beyonders.abilities.paragon.passives.RecallAbility;
import de.jakob.lotm.beyonders.abilities.mother.passives.PhysicalEnhancementsMotherAbility;
import de.jakob.lotm.beyonders.abilities.red_priest.passive.FireResistanceAbility;
import de.jakob.lotm.beyonders.abilities.red_priest.passive.FlamingHitAbility;
import de.jakob.lotm.beyonders.abilities.red_priest.passive.PhysicalEnhancementsRedPriestAbility;
import de.jakob.lotm.beyonders.abilities.sun.passives.InextinguishableLightAbility;
import de.jakob.lotm.beyonders.abilities.sun.passives.PhysicalEnhancementsSunAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.LightningArrowAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.PhysicalEnhancementsTyrantAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.RiptideAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.SeaCreaturesAffinityAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.AquaticAffinityAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.AquaticLifeAffinityAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.BalanceAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.DanceOfThunderAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.FearResistanceAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.GatheringOfTheStormAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.IllusoryScalesAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.MentalEnhancementsTyrantAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.SpiritualIntuitionTyrantAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.StormIncarnationAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.WrathPassiveAbility;
import de.jakob.lotm.beyonders.abilities.visionary.passives.MetaAwarenessAbility;
import de.jakob.lotm.beyonders.abilities.visionary.passives.PhysicalEnhancementsVisionaryAbility;
import de.jakob.lotm.beyonders.abilities.visionary.passives.PureIdealism;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.AbsolutePerceptionAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.DisorderAuthorityPassiveAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.FateKeeperPassiveAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.ForesightAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.HighSpiritualityAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.MercuryBodyAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.MentalEnhancementsWheelOfFortuneAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.PassivePerceptionAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.PassiveCalamityAttraction;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.PassiveLuckAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.PassiveLuckAccumulationAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.PhysicalEnhancementsWheelOfFortuneAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.AstralWorldLadderAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.EnhancedMemoryAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.KnowledgeAddictionAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.ObservationAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.OmniscientKnowledgeAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.PhysicalEnhancementsWhiteTowerAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.RitualisticMagicExpertAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.RitualisticMagicMasterAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.RitualisticMagicWhiteTowerAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.WeaponProficiencyAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.WiseChoiceAbility;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PassiveAbilityHandler {

    public static HashSet<PassiveAbility> passiveAbilities = new HashSet<>();
    private static volatile Map<String, PassiveAbility> byId = Map.of();
    private static volatile int indexedSize = -1;
    private static final Map<UUID, Applicable> SERVER_APPLICABLE = new ConcurrentHashMap<>();
    private static final Map<UUID, Applicable> CLIENT_APPLICABLE = new ConcurrentHashMap<>();

    public PassiveAbilityHandler() {
        registerPassiveAbility();
    }

    public static void registerPassiveAbility() {
        // Physical enhancements
        passiveAbilities.add(new PhysicalEnhancementsRedPriestAbility("physical_enhancements_red_priest_ability"));
        passiveAbilities.add(new PhysicalEnhancementsSunAbility("physical_enhancements_sun_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.sun.passives.HorrorImmunityAbility("horror_immunity_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.sun.passives.IntuitionAbility("intuition_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.sun.passives.SolarResistanceAbility("solar_resistance_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.sun.passives.BlindingLightAbility("blinding_light_ability"));
        passiveAbilities.add(new PhysicalEnhancementsTyrantAbility("physical_enhancements_tyrant_ability"));
        passiveAbilities.add(new PhysicalEnhancementsDemonessAbility("physical_enhancements_demoness_ability"));
        passiveAbilities.add(new PhysicalEnhancementsAbyssAbility("physical_enhancements_abyss_ability"));
        passiveAbilities.add(new PhysicalEnhancementsFoolAbility("physical_enhancements_fool_ability"));
        passiveAbilities.add(new PhysicalEnhancementsErrorAbility("physical_enhancements_error_ability"));
        passiveAbilities.add(new PhysicalEnhancementsDarknessAbility("physical_enhancements_darkness_ability"));
        passiveAbilities.add(new PhysicalEnhancementsDoorAbility("physical_enhancements_door_ability"));
        passiveAbilities.add(new PhysicalEnhancementsMotherAbility("physical_enhancements_mother_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.mother.passives.FarmingProficiencyAbility("farming_proficiency_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.mother.passives.InsectCommandingAbility("insect_commanding_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.mother.passives.PoisonousBodyAbility("poisonous_body_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.mother.passives.MutationPassiveAbility("mutation_creation_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.mother.passives.NaturesEmbodimentAbility("natures_embodiment_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.passives.PhysicalEnhancementsHangedManAbility("physical_enhancements_hanged_man_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.passives.RitualisticMagicAbility("ritualistic_magic_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.passives.SpiritualPerceptionAbility("spiritual_perception_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.passives.WhispersAbility("whispers_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.passives.FleshRegenerationAbility("flesh_regeneration_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.passives.FleshSofteningAbility("flesh_softening_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.passives.ShadowSubstituteAbility("shadow_substitute_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.passives.FleshBloodImmortalityAbility("flesh_blood_immortality_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.passives.ShadowRulerAbility("shadow_ruler_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.passives.DepravedDependentsAbility("depraved_dependents_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.passives.LordOfShadowsAbility("lord_of_shadows_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hanged_man.passives.GrazingAuthorityAbility("grazing_authority_ability"));
        passiveAbilities.add(new EnhancedMemoryAbility("enhanced_memory_ability"));
        passiveAbilities.add(new KnowledgeAddictionAbility("knowledge_addiction_ability"));
        passiveAbilities.add(new RitualisticMagicWhiteTowerAbility("ritualistic_magic_white_tower_ability"));
        passiveAbilities.add(new ObservationAbility("observation_ability"));
        passiveAbilities.add(new RitualisticMagicExpertAbility("ritualistic_magic_expert_ability"));
        passiveAbilities.add(new WeaponProficiencyAbility("weapon_proficiency_ability"));
        passiveAbilities.add(new PhysicalEnhancementsWhiteTowerAbility("physical_enhancements_white_tower_ability"));
        passiveAbilities.add(new RitualisticMagicMasterAbility("ritualistic_magic_master_ability"));
        passiveAbilities.add(new WiseChoiceAbility("wise_choice_ability"));
        passiveAbilities.add(new OmniscientKnowledgeAbility("omniscient_knowledge_ability"));
        passiveAbilities.add(new AstralWorldLadderAbility("astral_world_ladder_ability"));
        passiveAbilities.add(new PhysicalEnhancementsVisionaryAbility("physical_enhancements_visionary_ability"));
        passiveAbilities.add(new PhysicalEnhancementsWheelOfFortuneAbility("physical_enhancements_wheel_of_fortune_ability"));
        passiveAbilities.add(new PhysicalEnhancementsJusticiarAbility("physical_enhancements_justiciar_ability"));
        passiveAbilities.add(new PhysicalEnhancementsParagonAbility("physical_enhancements_paragon_ability"));
        // Hermit
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hermit.passives.EyesOfMysteryPryingAbility("eyes_of_mystery_prying_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hermit.passives.KnowledgePursuitAbility("knowledge_pursuit_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hermit.passives.QuickRitualsAbility("quick_rituals_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hermit.passives.PhysicalEnhancementsHermitAbility("physical_enhancements_hermit_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hermit.passives.CombatPryingAbility("combat_prying_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hermit.passives.WitchcraftAbility("witchcraft_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hermit.passives.SpiritualIntuitionAbility("spiritual_intuition_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.KnowledgeEmperorAbility("knowledge_emperor_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.AllFormulasAbility("all_formulas_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.hermit.high.SpiritWorldMentorAbility("spirit_world_mentor_ability"));
        passiveAbilities.add(new RecallAbility("recall_ability"));
        passiveAbilities.add(new AdaptationAbility("adaptation_ability"));
        passiveAbilities.add(new AppraisalPassiveAbility("appraisal_passive_ability"));
        passiveAbilities.add(new LearningAbility("learning_ability"));
        passiveAbilities.add(new SpiritWorldMentorAbility("spirit_world_mentor_ability"));
        passiveAbilities.add(new AnalysisAbility("analysis_ability"));
        passiveAbilities.add(new PhysicalEnhancementsDeathAbility("physical_enhancements_death_ability"));
        passiveAbilities.add(new PhysicalEnhancementsEmperorAbility("physical_enhancements_black_emperor_ability"));

        passiveAbilities.add(new PhysicalEnhancementsTwilightGiantAbility("physical_enhancements_twilight_giant_ability"));
        passiveAbilities.add(new ChaosHuntingAbility("chaos_hunting_justiciar_ability"));

        // Justiciar
        passiveAbilities.add(new EnhancedMentalAttributesAbility("enhanced_mental_attributes_justiciar_ability"));
        passiveAbilities.add(new ChaosHuntingAbility("chaos_hunting_justiciar_ability"));

        // Sun
        passiveAbilities.add(new InextinguishableLightAbility("inextinguishable_light_ability"));

        // Black Emperor
        passiveAbilities.add(new MentalResistanceEmperor("mental_resistance_emperor_ability"));
        passiveAbilities.add(new LastChanceEmperorAbility("last_chance_emperor_ability"));
        passiveAbilities.add(new StrataAbility("strata_ability"));
        passiveAbilities.add(new EmperorCrownAbility("emperor_crown_ability"));
        passiveAbilities.add(new FallFromGraceAbility("fall_from_grace_ability"));
        passiveAbilities.add(new EndlessDefinitionAbility("endless_definition_ability"));
        passiveAbilities.add(new ResurrectionAuthorityAbility("resurrection_authority_ability"));
        passiveAbilities.add(new ShadowOfOrderAbility("shadow_of_order_ability"));
        passiveAbilities.add(new RedefineTargetAbility("redefine_target_ability"));

        // Red priest
        passiveAbilities.add(new FlamingHitAbility("flaming_hit_ability"));
        passiveAbilities.add(new FireResistanceAbility("fire_resistance_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.red_priest.passive.CourageAbility("courage_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.red_priest.passive.WarCharmAbility("red_priest_charm_ability"));

        // Abyss
        passiveAbilities.add(new UnshackledDesireAbility("unshackled_desire_ability"));
        passiveAbilities.add(new CriminalProficiencyAbility("criminal_proficiency_ability"));
        passiveAbilities.add(new FireResistanceAbyssAbility("fire_resistance_abyss_ability"));
        passiveAbilities.add(new PoisonResistanceAbility("poison_resistance_ability"));
        passiveAbilities.add(new CurseResistanceAbility("curse_resistance_ability"));
        passiveAbilities.add(new DevilBloodlineAbility("devil_bloodline_ability"));
        passiveAbilities.add(new BloodlineShadowShiftAbility("bloodline_shadowshift_ability"));
        passiveAbilities.add(new BloodlineMindRotterAbility("bloodline_mind_rotter_ability"));
        passiveAbilities.add(new BloodlineFilthFlameSpiritAbility("bloodline_filth_flame_spirit_ability"));
        passiveAbilities.add(new AbyssMentalResistanceAbility("abyss_mental_resistance_ability"));
        passiveAbilities.add(new DemonOfTheBodyAbility("demon_of_the_body_ability"));
        passiveAbilities.add(new WordImmunityAbility("word_immunity_abyss_ability"));
        passiveAbilities.add(new DomainOfBodyAbility("domain_of_body_ability"));
        passiveAbilities.add(new UndyingBloodAbility("undying_blood_ability"));
        passiveAbilities.add(new MaliceAuthorityAbility("malice_authority_ability"));
        passiveAbilities.add(new SinLordAbility("sin_lord_ability"));
        passiveAbilities.add(new HeartOfTheAbyssAbility("heart_of_the_abyss_ability"));

        // Door
        passiveAbilities.add(new SpiritWorldAwarenessAbility("spirit_world_awareness_ability"));
        passiveAbilities.add(new VoidImmunityAbility("void_immunity_ability"));
        passiveAbilities.add(new SealingAuthorityPassiveAbility("sealing_authority_passive_ability"));

        // Wheel of fortune
        passiveAbilities.add(new MentalEnhancementsWheelOfFortuneAbility("mental_enhancements_wheel_of_fortune_ability"));
        passiveAbilities.add(new PassivePerceptionAbility("passive_perception_ability"));
        passiveAbilities.add(new PassiveLuckAbility("passive_luck_ability"));
        passiveAbilities.add(new ForesightAbility("foresight_ability"));
        passiveAbilities.add(new HighSpiritualityAbility("high_spirituality_ability"));
        passiveAbilities.add(new MercuryBodyAbility("mercury_body_ability"));
        passiveAbilities.add(new AbsolutePerceptionAbility("absolute_perception_ability"));
        passiveAbilities.add(new PassiveCalamityAttraction("passive_calamity_attraction_ability"));
        passiveAbilities.add(new DisorderAuthorityPassiveAbility("disorder_authority_passive_ability"));
        passiveAbilities.add(new FateKeeperPassiveAbility("fate_keeper_passive_ability"));
        passiveAbilities.add(new PassiveLuckAccumulationAbility("passive_luck_accumulation_ability"));

        // Fool
        passiveAbilities.add(new PaperDaggersAbility("paper_dagger_ability"));
        passiveAbilities.add(new AcrobaticsAbility("acrobatics_ability"));
        passiveAbilities.add(new DangerPremonitionAbility("danger_premonition_ability"));
        passiveAbilities.add(new PuppeteeringEnhancementsAbility("puppeteering_enhancements_ability"));
        passiveAbilities.add(new MiracleOfResurrectionAbility("miracle_of_resurrection_ability"));

        // Darkness
        passiveAbilities.add(new NocturnalityAbility("nocturnality_ability"));
        passiveAbilities.add(new DarknessRevivalAbility("darkness_revival_ability"));
        passiveAbilities.add(new ConcealmentSenseAbility("concealment_sense_ability"));

        // Error
        passiveAbilities.add(new AgileHandsAbility("agile_hands_ability"));
        passiveAbilities.add(new CombatProficiencyAbility("combat_proficiency_ability"));
        passiveAbilities.add(new SuperiorObservationAbility("superior_observation_ability"));
        passiveAbilities.add(new SwindlerCharmAbility("swindler_charm_ability"));
        passiveAbilities.add(new QuickReactionAbility("quick_reaction_ability"));
        passiveAbilities.add(new MentalResistanceAbility("mental_resistance_ability"));
        passiveAbilities.add(new FateAbility("fate_ability"));
        passiveAbilities.add(new LuckSenseAbility("luck_sense_ability"));

        // Demoness
        passiveAbilities.add(new FeatherFallAbility("feather_fall_ability"));
        passiveAbilities.add(new MaliceSenseAbility(MaliceSenseAbility.ID));
        passiveAbilities.add(new RulerOfMirrorWorldAbility(RulerOfMirrorWorldAbility.ID));
        passiveAbilities.add(new IceSkatingAbility(IceSkatingAbility.ID));
        passiveAbilities.add(new MirrorSightAbility(MirrorSightAbility.ID));
        //passiveAbilities.add(new MirrorRevivalAbility("mirror_revival_ability"));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.demoness.passives.FearfulNameAbility(de.jakob.lotm.beyonders.abilities.demoness.passives.FearfulNameAbility.ID));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.demoness.passives.SovereignOfDarkMagicAbility(de.jakob.lotm.beyonders.abilities.demoness.passives.SovereignOfDarkMagicAbility.ID));
        passiveAbilities.add(new de.jakob.lotm.beyonders.abilities.demoness.passives.CharmAuthorityAbility("charm_authority_ability"));

        // Tyrant
        passiveAbilities.add(new AquaticAffinityAbility("aquatic_affinity_ability"));
        passiveAbilities.add(new IllusoryScalesAbility("illusory_scales_ability"));
        passiveAbilities.add(new FearResistanceAbility("fear_resistance_ability"));
        passiveAbilities.add(new BalanceAbility("balance_ability"));
        passiveAbilities.add(new GatheringOfTheStormAbility("gathering_of_the_storm_ability"));
        passiveAbilities.add(new WrathPassiveAbility("wrath_passive_ability"));
        passiveAbilities.add(new MentalEnhancementsTyrantAbility("mental_enhancements_tyrant_ability"));
        passiveAbilities.add(new AquaticLifeAffinityAbility("aquatic_life_affinity_ability"));
        passiveAbilities.add(new SpiritualIntuitionTyrantAbility("spiritual_intuition_tyrant_ability"));
        passiveAbilities.add(new LightningArrowAbility("lightning_arrow_ability"));
        passiveAbilities.add(new RiptideAbility("riptide_ability"));
        passiveAbilities.add(new SeaCreaturesAffinityAbility("sea_creatures_affinity_ability"));
        passiveAbilities.add(new StormIncarnationAbility("storm_incarnation_ability"));
        passiveAbilities.add(new DanceOfThunderAbility("dance_of_thunder_ability"));

        // Death
        passiveAbilities.add(new UndeadIgnoranceAbility("undead_ignorance_ability"));
        passiveAbilities.add(new AbsoluteDeathAbility("absolute_death_ability"));
        passiveAbilities.add(new SolarSensitivityAbility("solar_sensitivity_ability"));
        passiveAbilities.add(new ReincarnationAbility("reincarnation_ability"));


        //Twilight
        passiveAbilities.add(new CombatMasteryAbility("combat_mastery_ability"));
        passiveAbilities.add(new SupernaturalResistanceAbility("supernatural_resistance_ability"));
        passiveAbilities.add(new WeaponMasteryAbility("weapon_mastery_ability"));
        passiveAbilities.add(new FadingLightAbility("fading_light_ability"));
        passiveAbilities.add(new HighSpiritualityDarknessAbility("high_spirituality_darkness_ability"));
        passiveAbilities.add(new StrengthOfGiantsAbility("strength_of_giants_ability"));
        passiveAbilities.add(new IllusionImmunityAbility("illusion_immunity_ability"));

        // Visionary
        passiveAbilities.add(new MetaAwarenessAbility("meta_awareness_ability"));
        passiveAbilities.add(new PureIdealism("pure_idealism_ability"));

        // Moon
        passiveAbilities.add(new MoonPoisonResistanceAbility("moon_poison_resistance_ability"));
        passiveAbilities.add(new PhysicalEnhancementsMoonAbility("physical_enhancements_moon_ability"));
        passiveAbilities.add(new SunlightSensitivityAbility("sunlight_sensitivity_ability"));
        passiveAbilities.add(new VampirismAbility("vampirism_ability"));
        passiveAbilities.add(new NightmareResistanceAbility("nightmare_resistance_ability"));
        passiveAbilities.add(new InnerMoonAbility("inner_moon_ability"));
        passiveAbilities.add(new MoonLifeAbility("moon_life_ability"));
        passiveAbilities.add(new EmbodimentOfYinAbility("embodiment_of_yin_ability"));
        passiveAbilities.add(new RadiantBeautyAbility("radiant_beauty_ability"));
    }

    public static PassiveAbility getById(String id) {
        if (indexedSize != passiveAbilities.size()) {
            Map<String, PassiveAbility> index = new HashMap<>();
            for (PassiveAbility ability : passiveAbilities) {
                index.putIfAbsent(ability.getId(), ability);
            }
            byId = index;
            indexedSize = passiveAbilities.size();
        }
        return byId.get(id);
    }

    public static void invalidate(LivingEntity entity) {
        SERVER_APPLICABLE.remove(entity.getUUID());
        CLIENT_APPLICABLE.remove(entity.getUUID());
    }

    public List<PassiveAbility> getPassiveAbilitiesForEntity(LivingEntity entity) {
        Map<UUID, Applicable> cache = entity.level().isClientSide ? CLIENT_APPLICABLE : SERVER_APPLICABLE;
        int window = entity.tickCount / 20;
        Applicable cached = cache.get(entity.getUUID());
        if (cached != null && cached.window() == window) {
            return cached.abilities();
        }

        List<PassiveAbility> abilities = passiveAbilities.stream()
                .filter(ability -> ability.shouldApplyTo(entity))
                .toList();
        cache.put(entity.getUUID(), new Applicable(window, abilities));
        return abilities;
    }

    private record Applicable(int window, List<PassiveAbility> abilities) {}
}