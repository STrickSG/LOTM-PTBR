package de.jakob.lotm.beyonders.abilities.moon;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.moon.actives.AbyssShacklesAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.AdvanceAnimalAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.AnimalSensesAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.AuraOfVitalityAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.BatScatterAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.BatWingIsolationAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.BeastTamingAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.BeautyAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.BizarrenessAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.BloodConversionAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.CorrosiveClawAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.DarknessSpellsAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.DiscernSpiritualMaterialsAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.DoorsOfSummoningAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.EmbraceAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.ExtraordinarySensesAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.HarvestBloodAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.IllusoryBatsAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.MedicinalConcoctionAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.MoonAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.MoonCursesAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.MoonLifeAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.MoonPaperFigurineAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.MoonSymbolismAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.MoonlightEnvironmentAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.MoonlightFlashAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.MoonlightTransformationAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.NatureInteractionAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.PotionFireballAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.PotionMakingAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.ProliferationAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.ServantManagementAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.SpiritualForcesAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.SpiritualityAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.UndeadConversionAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.VampireSpellsAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.WingsOfDarknessAbility;
import java.util.Set;

public final class MoonAbilities {
   private MoonAbilities() {
   }

   public static void register(Set<Ability> abilities) {
      abilities.add(new MedicinalConcoctionAbility("medicinal_concoction_ability"));
      abilities.add(new AnimalSensesAbility("animal_senses_ability"));
      abilities.add(new BeastTamingAbility("beast_taming_ability"));
      abilities.add(new AdvanceAnimalAbility("advance_animal_ability"));
      abilities.add(new HarvestBloodAbility("harvest_blood_ability"));
      abilities.add(new WingsOfDarknessAbility("wings_of_darkness_ability"));
      abilities.add(new CorrosiveClawAbility("corrosive_claw_ability"));
      abilities.add(new AbyssShacklesAbility("abyss_shackles_ability"));
      abilities.add(new VampireSpellsAbility("vampire_spells_ability"));
      abilities.add(new BatScatterAbility("bat_scatter_ability"));
      abilities.add(new MoonPaperFigurineAbility("moon_paper_figurine_ability"));
      abilities.add(new BizarrenessAuthorityAbility("bizarreness_authority_ability"));
      abilities.add(new EmbraceAbility("embrace_ability"));
      abilities.add(new BloodConversionAbility("blood_conversion_ability"));
      abilities.add(new ServantManagementAbility("servant_management_ability"));
      abilities.add(new PotionMakingAbility("potion_making_ability"));
      abilities.add(new ExtraordinarySensesAbility("extraordinary_senses_ability"));
      abilities.add(new DiscernSpiritualMaterialsAbility("discern_spiritual_materials_ability"));
      abilities.add(new MoonlightEnvironmentAbility("moonlight_environment_ability"));
      abilities.add(new MoonlightTransformationAbility("moonlight_transformation_ability"));
      abilities.add(new MoonlightFlashAbility("moonlight_flash_ability"));
      abilities.add(new NatureInteractionAbility("nature_interaction_ability"));
      abilities.add(new IllusoryBatsAbility("illusory_bats_ability"));
      abilities.add(new MoonCursesAbility("moon_curses_ability"));
      abilities.add(new UndeadConversionAbility("undead_conversion_ability"));
      abilities.add(new DarknessSpellsAbility("darkness_spells_ability"));
      abilities.add(new DoorsOfSummoningAbility("doors_of_summoning_ability"));
      abilities.add(new BatWingIsolationAbility("bat_wing_isolation_ability"));
      abilities.add(new AuraOfVitalityAbility("aura_of_vitality_ability"));
      abilities.add(new MoonLifeAuthorityAbility("moon_life_authority_ability"));
      abilities.add(new SpiritualityAuthorityAbility("spirituality_authority_ability"));
      abilities.add(new BeautyAbility("beauty_ability"));
      abilities.add(new MoonAuthorityAbility("moon_authority_ability"));
      abilities.add(new MoonSymbolismAbility("moon_symbolism_ability"));
      abilities.add(new SpiritualForcesAbility("spiritual_forces_ability"));
      abilities.add(new ProliferationAbility("proliferation_ability"));
      abilities.add(new PotionFireballAbility("potion_fireball_ability"));
   }
}
