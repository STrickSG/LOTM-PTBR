package de.jakob.lotm.entity;

import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.*;
import de.jakob.lotm.entity.custom.ability_entities.demoness_pathway.DemonessSnakeEntity;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.death.handlers.SpiritHandler;
import de.jakob.lotm.entity.custom.*;
import de.jakob.lotm.entity.custom.ability_entities.*;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.*;
import de.jakob.lotm.entity.custom.ability_entities.darkness_pathway.ConcealedDomainEntity;
import de.jakob.lotm.entity.custom.ability_entities.darkness_pathway.DarknessPourEntity;
import de.jakob.lotm.entity.custom.ability_entities.darkness_pathway.NightmareBodyEntity;
import de.jakob.lotm.entity.custom.ability_entities.death_pathway.DeathDivineKingdomEntity;
import de.jakob.lotm.entity.custom.ability_entities.death_pathway.UnderworldGateEntity;
import de.jakob.lotm.entity.custom.ability_entities.demoness_pathway.ChaosVortexEntity;
import de.jakob.lotm.entity.custom.ability_entities.door_pathway.*;
import de.jakob.lotm.entity.custom.ability_entities.mother_pathway.BloomingAreaEntity;
import de.jakob.lotm.entity.custom.ability_entities.mother_pathway.CoffinEntity;
import de.jakob.lotm.entity.custom.ability_entities.mother_pathway.DesolateAreaEntity;
import de.jakob.lotm.entity.custom.ability_entities.red_priest_pathway.FirePlateEntity;
import de.jakob.lotm.entity.custom.ability_entities.moon.MoonBoltEntity;
import de.jakob.lotm.entity.custom.boss.AdamEntity;
import de.jakob.lotm.entity.custom.boss.SasrirEntity;
import de.jakob.lotm.entity.custom.npc.FactionNPCEntity;
import de.jakob.lotm.entity.custom.npc.ForsWallEntity;
import de.jakob.lotm.entity.custom.npc.TraderNPCEntity;
import de.jakob.lotm.entity.custom.projectiles.*;
import de.jakob.lotm.entity.custom.ability_entities.red_priest_pathway.WarBannerEntity;
import de.jakob.lotm.entity.custom.ability_entities.justiciar_pathway.AncientCourtEntity;
import de.jakob.lotm.entity.custom.ability_entities.justiciar_pathway.JudgmentSwordEntity;
import de.jakob.lotm.entity.custom.ability_entities.sun_pathway.JusticeSwordEntity;
import de.jakob.lotm.entity.custom.ability_entities.sun_pathway.SunEntity;
import de.jakob.lotm.entity.custom.ability_entities.sun_pathway.SunKingdomEntity;
import de.jakob.lotm.entity.custom.ability_entities.twilight_giant.FightingArenaEntity;
import de.jakob.lotm.entity.custom.ability_entities.twilight_giant.ProtectionBarrierEntity;
import de.jakob.lotm.entity.custom.ability_entities.twilight_giant.HurricaneOfLightEntity;
import de.jakob.lotm.entity.custom.ability_entities.twilight_giant.ProtectiveCageEntity;
import de.jakob.lotm.entity.custom.ability_entities.twilight_giant.SilverRapierEntity;
import de.jakob.lotm.entity.custom.ability_entities.twilight_giant.TwilightDomeEntity;
import de.jakob.lotm.entity.custom.ability_entities.twilight_giant.TwilightSlashEntity;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.*;
import de.jakob.lotm.entity.custom.ability_entities.wheel_of_fortune_pathway.CycleOfFateEntity;
import de.jakob.lotm.entity.custom.ability_entities.wheel_of_fortune_pathway.FortuneWordsEntity;
import de.jakob.lotm.entity.custom.ability_entities.wheel_of_fortune_pathway.MisfortuneWordsEntity;
import de.jakob.lotm.entity.custom.spirits.*;
import de.jakob.lotm.entity.custom.forsaken_land.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import de.jakob.lotm.entity.custom.creatures.*;

import java.util.function.Supplier;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, LOTMCraft.MOD_ID);

    public static final Supplier<EntityType<LavosSquidEntity>> LAVOS_SQUID =
            ENTITY_TYPES.register("lavos_squid", () -> EntityType.Builder.<LavosSquidEntity>of(LavosSquidEntity::new, MobCategory.MONSTER)
                    .sized(1.4f, 1.3f).clientTrackingRange(10).build("lavos_squid"));

    public static final Supplier<EntityType<HornacisGoatEntity>> HORNACIS_GOAT =
            ENTITY_TYPES.register("hornacis_goat", () -> EntityType.Builder.<HornacisGoatEntity>of(HornacisGoatEntity::new, MobCategory.MONSTER)
                    .sized(0.8f, 1.6f).clientTrackingRange(10).build("hornacis_goat"));

    public static final Supplier<EntityType<FacelessHunterEntity>> FACELESS_HUNTER =
            ENTITY_TYPES.register("faceless_hunter", () -> EntityType.Builder.<FacelessHunterEntity>of(FacelessHunterEntity::new, MobCategory.MONSTER)
                    .sized(0.9f, 1.0f).clientTrackingRange(10).build("faceless_hunter"));

    public static final Supplier<EntityType<SpiritWorldPlundererEntity>> SPIRIT_WORLD_PLUNDERER =
            ENTITY_TYPES.register("spirit_world_plunderer", () -> EntityType.Builder.<SpiritWorldPlundererEntity>of(SpiritWorldPlundererEntity::new, MobCategory.MONSTER)
                    .sized(0.8f, 1.6f).clientTrackingRange(10).build("spirit_world_plunderer"));

    public static final Supplier<EntityType<ManhalFishEntity>> MANHAL_FISH =
            ENTITY_TYPES.register("manhal_fish", () -> EntityType.Builder.<ManhalFishEntity>of(ManhalFishEntity::new, MobCategory.MONSTER)
                    .sized(0.9f, 0.9f).clientTrackingRange(10).build("manhal_fish"));

    public static final Supplier<EntityType<RainbowSalamanderEntity>> RAINBOW_SALAMANDER =
            ENTITY_TYPES.register("rainbow_salamander", () -> EntityType.Builder.<RainbowSalamanderEntity>of(RainbowSalamanderEntity::new, MobCategory.MONSTER)
                    .sized(1.0f, 0.8f).clientTrackingRange(10).build("rainbow_salamander"));

    public static final Supplier<EntityType<ElderTreeEntity>> ELDER_TREE =
            ENTITY_TYPES.register("elder_tree", () -> EntityType.Builder.<ElderTreeEntity>of(ElderTreeEntity::new, MobCategory.MONSTER)
                    .sized(1.4f, 2.4f).clientTrackingRange(10).build("elder_tree"));

    public static final Supplier<EntityType<MirrorDragonEntity>> MIRROR_DRAGON =
            ENTITY_TYPES.register("mirror_dragon", () -> EntityType.Builder.<MirrorDragonEntity>of(MirrorDragonEntity::new, MobCategory.MONSTER)
                    .sized(1.2f, 1.8f).clientTrackingRange(10).build("mirror_dragon"));

    public static final Supplier<EntityType<DreamCatcherEntity>> DREAM_CATCHER =
            ENTITY_TYPES.register("dream_catcher", () -> EntityType.Builder.<DreamCatcherEntity>of(DreamCatcherEntity::new, MobCategory.MONSTER)
                    .sized(0.8f, 1.1f).clientTrackingRange(10).build("dream_catcher"));

    public static final Supplier<EntityType<TreeMentorEntity>> TREE_MENTOR =
            ENTITY_TYPES.register("tree_mentor", () -> EntityType.Builder.<TreeMentorEntity>of(TreeMentorEntity::new, MobCategory.MONSTER)
                    .sized(1.2f, 2.6f).clientTrackingRange(10).build("tree_mentor"));

    public static final Supplier<EntityType<BlackMosquitoEntity>> BLACK_MOSQUITO =
            ENTITY_TYPES.register("black_mosquito", () -> EntityType.Builder.<BlackMosquitoEntity>of(BlackMosquitoEntity::new, MobCategory.MONSTER)
                    .sized(0.8f, 0.6f).clientTrackingRange(10).build("black_mosquito"));

    public static final Supplier<EntityType<SphinxEntity>> SPHINX =
            ENTITY_TYPES.register("sphinx", () -> EntityType.Builder.<SphinxEntity>of(SphinxEntity::new, MobCategory.MONSTER)
                    .sized(1.0f, 1.7f).clientTrackingRange(10).build("sphinx"));

    public static final Supplier<EntityType<LionmanEntity>> LIONMAN =
            ENTITY_TYPES.register("lionman", () -> EntityType.Builder.<LionmanEntity>of(LionmanEntity::new, MobCategory.MONSTER)
                    .sized(0.8f, 2.0f).clientTrackingRange(10).build("lionman"));

    public static final Supplier<EntityType<BewitchingSwarmEntity>> BEWITCHING_SWARM =
            ENTITY_TYPES.register("bewitching_swarm", () -> EntityType.Builder.<BewitchingSwarmEntity>of(BewitchingSwarmEntity::new, MobCategory.MONSTER)
                    .sized(1.2f, 0.8f).clientTrackingRange(10).build("bewitching_swarm"));

    public static final Supplier<EntityType<CrystalThreadwormEntity>> CRYSTAL_THREADWORM =
            ENTITY_TYPES.register("crystal_threadworm", () -> EntityType.Builder.<CrystalThreadwormEntity>of(CrystalThreadwormEntity::new, MobCategory.MONSTER)
                    .sized(0.4f, 0.3f).clientTrackingRange(10).build("crystal_threadworm"));

    public static final Supplier<EntityType<DreamMouseEntity>> DREAM_MOUSE =
            ENTITY_TYPES.register("dream_mouse", () -> EntityType.Builder.<DreamMouseEntity>of(DreamMouseEntity::new, MobCategory.MONSTER)
                    .sized(0.4f, 0.6f).clientTrackingRange(10).build("dream_mouse"));

    public static final Supplier<EntityType<SoulSnatcherEntity>> SOUL_SNATCHER =
            ENTITY_TYPES.register("soul_snatcher", () -> EntityType.Builder.<SoulSnatcherEntity>of(SoulSnatcherEntity::new, MobCategory.MONSTER)
                    .sized(1.0f, 2.1f).clientTrackingRange(10).build("soul_snatcher"));

    public static final Supplier<EntityType<PuppetInsectEntity>> PUPPET_INSECT =
            ENTITY_TYPES.register("puppet_insect", () -> EntityType.Builder.<PuppetInsectEntity>of(PuppetInsectEntity::new, MobCategory.MONSTER)
                    .sized(1.2f, 1.1f).clientTrackingRange(10).build("puppet_insect"));

    public static final Supplier<EntityType<SpiritEaterEntity>> SPIRIT_EATER =
            ENTITY_TYPES.register("spirit_eater", () -> EntityType.Builder.<SpiritEaterEntity>of(SpiritEaterEntity::new, MobCategory.MONSTER)
                    .sized(0.8f, 1.6f).clientTrackingRange(10).build("spirit_eater"));

    public static final Supplier<EntityType<ShadowlessDemonicWolfEntity>> SHADOWLESS_DEMONIC_WOLF =
            ENTITY_TYPES.register("shadowless_demonic_wolf", () -> EntityType.Builder.<ShadowlessDemonicWolfEntity>of(ShadowlessDemonicWolfEntity::new, MobCategory.MONSTER)
                    .sized(0.8f, 1.5f).clientTrackingRange(10).build("shadowless_demonic_wolf"));

    public static final Supplier<EntityType<SiskunDemonWormEntity>> SISKUN_DEMON_WORM =
            ENTITY_TYPES.register("siskun_demon_worm", () -> EntityType.Builder.<SiskunDemonWormEntity>of(SiskunDemonWormEntity::new, MobCategory.MONSTER)
                    .sized(0.7f, 0.6f).clientTrackingRange(10).build("siskun_demon_worm"));

    public static final Supplier<EntityType<GoldenPhoenixEntity>> GOLDEN_PHOENIX =
            ENTITY_TYPES.register("golden_phoenix", () -> EntityType.Builder.<GoldenPhoenixEntity>of(GoldenPhoenixEntity::new, MobCategory.MONSTER)
                    .sized(1.8f, 1.8f).fireImmune().clientTrackingRange(10).build("golden_phoenix"));

    // Projectiles

    public static final Supplier<EntityType<FlamingSpearProjectileEntity>> FLAMING_SPEAR =
            ENTITY_TYPES.register("flaming_spear", () -> EntityType.Builder.<FlamingSpearProjectileEntity>of(FlamingSpearProjectileEntity::new, MobCategory.MISC)
                    .sized(.35f, .35f).noSave().build("flaming_spear"));

    public static final Supplier<EntityType<UnshadowedSpearProjectileEntity>> UNSHADOWED_SPEAR =
            ENTITY_TYPES.register("unshadowed_spear", () -> EntityType.Builder.<UnshadowedSpearProjectileEntity>of(UnshadowedSpearProjectileEntity::new, MobCategory.MISC)
                    .sized(.35f, .35f).noSave().build("unshadowed_spear"));

    public static final Supplier<EntityType<SpearOfLightProjectileEntity>> SPEAR_OF_LIGHT =
            ENTITY_TYPES.register("spear_of_light", () -> EntityType.Builder.<SpearOfLightProjectileEntity>of(SpearOfLightProjectileEntity::new, MobCategory.MISC)
                    .sized(.35f, .35f).noSave().build("spear_of_light"));

    public static final Supplier<EntityType<BribeProjectile>> BRIBE_PROJECTILE = ENTITY_TYPES.register("bribe_projectile",
            () -> EntityType.Builder.<BribeProjectile>of(BribeProjectile::new, MobCategory.MISC)
                            .sized(0.25F, 0.25F)
                            .clientTrackingRange(4)
                            .updateInterval(10)
                            .build("bribe_projectile"));

    public static final DeferredHolder<EntityType<?>, EntityType<BeyonderSpawnerEntity>> BEYONDER_SPAWNER =
            ENTITY_TYPES.register("beyonder_spawner",
                    () -> EntityType.Builder.of(BeyonderSpawnerEntity::new, MobCategory.MISC)
                            .sized(0.0f, 0.0f)
                            .clientTrackingRange(0)
                            .updateInterval(Integer.MAX_VALUE)
                            .build("beyonder_spawner"));

    public static final DeferredHolder<EntityType<?>, EntityType<MysticalDoorEntity>> MYSTICAL_DOOR =
            ENTITY_TYPES.register("mystical_door",
                    () -> EntityType.Builder.<MysticalDoorEntity>of(MysticalDoorEntity::new, MobCategory.MISC)
                            .sized(.6f, 1f)
                            .noSave()
                            .build("mystical_door"));

    public static final Supplier<EntityType<SpearOfDestructionProjectileEntity>> SPEAR_OF_DESTRUCTION =
            ENTITY_TYPES.register("spear_of_destruction", () -> EntityType.Builder.<SpearOfDestructionProjectileEntity>of(SpearOfDestructionProjectileEntity::new, MobCategory.MISC)
                    .sized(.35f, .35f).noSave().build("spear_of_destruction"));

    public static final Supplier<EntityType<FrostSpearProjectileEntity>> FROST_SPEAR =
            ENTITY_TYPES.register("frost_spear", () -> EntityType.Builder.<FrostSpearProjectileEntity>of(FrostSpearProjectileEntity::new, MobCategory.MISC)
                    .sized(.35f, .35f).noSave().build("frost_spear"));

    public static final Supplier<EntityType<PaperDaggerProjectileEntity>> PAPER_DAGGER =
            ENTITY_TYPES.register("paper_dagger", () -> EntityType.Builder.<PaperDaggerProjectileEntity>of(PaperDaggerProjectileEntity::new, MobCategory.MISC)
                    .sized(.35f, .35f).noSave().build("paper_dagger"));

    public static final Supplier<EntityType<FireballEntity>> FIREBALL =
            ENTITY_TYPES.register("fireball", () -> EntityType.Builder.<FireballEntity>of(FireballEntity::new, MobCategory.MISC)
                    .sized(.55f, .55f).noSave().build("fireball"));

    public static final Supplier<EntityType<WaterBoltEntity>> WATER_BOLT =
            ENTITY_TYPES.register("water_bolt", () -> EntityType.Builder.<WaterBoltEntity>of(WaterBoltEntity::new, MobCategory.MISC)
                    .sized(.55f, .55f).noSave().build("water_bolt"));

    public static final Supplier<EntityType<FxProjectileEntity>> FX_PROJECTILE =
            ENTITY_TYPES.register("fx_projectile", () -> EntityType.Builder.<FxProjectileEntity>of(FxProjectileEntity::new, MobCategory.MISC)
                    .sized(.4f, .4f).clientTrackingRange(10).updateInterval(1).noSave().build("fx_projectile"));

    public static final Supplier<EntityType<FirePlateEntity>> FIRE_PLATE =
            ENTITY_TYPES.register("fire_armor_plate", () -> EntityType.Builder.<FirePlateEntity>of(FirePlateEntity::new, MobCategory.MISC)
                    .sized(1.5f, 4f).build("fire_armor_plate"));

    public static final Supplier<EntityType<SpiritBallEntity>> SPIRIT_BALL =
            ENTITY_TYPES.register("spirit_ball", () -> EntityType.Builder.<SpiritBallEntity>of(SpiritBallEntity::new, MobCategory.MISC)
                    .sized(.55f, .55f).noSave().build("spirit_ball"));

    public static final Supplier<EntityType<SpiritBlockProjectileEntity>> SPIRIT_BLOCK_PROJECTILE =
            ENTITY_TYPES.register("spirit_block_projectile", () -> EntityType.Builder.<SpiritBlockProjectileEntity>of(SpiritBlockProjectileEntity::new, MobCategory.MISC)
                    .sized(0.98f, 0.98f).noSave().build("spirit_block_projectile"));

    public static final Supplier<EntityType<WindBladeEntity>> WIND_BLADE =
            ENTITY_TYPES.register("wind_blade", () -> EntityType.Builder.<WindBladeEntity>of(WindBladeEntity::new, MobCategory.MISC)
                    .sized(.75f, 2f).noSave().build("wind_blade"));

    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.ability_entities.demoness_pathway.MirrorKingdomEntity>> MIRROR_KINGDOM =
            ENTITY_TYPES.register("mirror_kingdom", () -> EntityType.Builder.<de.jakob.lotm.entity.custom.ability_entities.demoness_pathway.MirrorKingdomEntity>of(
                            de.jakob.lotm.entity.custom.ability_entities.demoness_pathway.MirrorKingdomEntity::new, MobCategory.MISC)
                    .sized(1f, 1f).noSave().clientTrackingRange(16).updateInterval(20).build("mirror_kingdom"));

    public static final Supplier<EntityType<ChaosVortexEntity>> CHAOS_VORTEX =
            ENTITY_TYPES.register("chaos_vortex", () -> EntityType.Builder.<ChaosVortexEntity>of(ChaosVortexEntity::new, MobCategory.MISC)
                    .sized(5f, 5f).noSave().build("chaos_vortex"));

    // Ability Entities - Death Pathway

    public static final Supplier<EntityType<DeathDivineKingdomEntity>> DEATH_DIVINE_KINGDOM =
            ENTITY_TYPES.register("death_divine_kingdom", () -> EntityType.Builder.<DeathDivineKingdomEntity>of(DeathDivineKingdomEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(64).updateInterval(1).noSummon().noSave().fireImmune().build("death_divine_kingdom"));

    // Ability Entities - Darkness Pathway

    public static final Supplier<EntityType<ConcealedDomainEntity>> CONCEALED_DOMAIN =
            ENTITY_TYPES.register("concealed_domain", () -> EntityType.Builder.<ConcealedDomainEntity>of(ConcealedDomainEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(64).updateInterval(1).noSummon().noSave().fireImmune().build("concealed_domain"));

    public static final Supplier<EntityType<DarknessPourEntity>> DARKNESS_POUR =
            ENTITY_TYPES.register("darkness_pour", () -> EntityType.Builder.<DarknessPourEntity>of(DarknessPourEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(64).updateInterval(1).noSummon().fireImmune().build("darkness_pour"));
    
    // Ability Entities - Door Pathway

    public static final Supplier<EntityType<ApprenticeDoorEntity>> APPRENTICE_DOOR =
            ENTITY_TYPES.register("apprentice_door", () -> EntityType.Builder.<ApprenticeDoorEntity>of(ApprenticeDoorEntity::new, MobCategory.MISC)
                    .sized(.005f, 2f).build("apprentice_door"));

    public static final Supplier<EntityType<PortalEntity>> PORTAL =
            ENTITY_TYPES.register("portal", () -> EntityType.Builder.<PortalEntity>of(PortalEntity::new, MobCategory.MISC)
                    .sized(1f, 1f).noSummon().build("portal"));

    public static final Supplier<EntityType<DimensionSightEntity>> DIMENSION_SIGHT =
            ENTITY_TYPES.register("dimension_sight", () -> EntityType.Builder.<DimensionSightEntity>of(DimensionSightEntity::new, MobCategory.MISC)
                    .sized(3.5f, 3.5f).clientTrackingRange(64).updateInterval(1).noSave().noSummon().fireImmune().build("dimension_sight"));

    public static final Supplier<EntityType<TravelersDoorEntity>> TRAVELERS_DOOR =
            ENTITY_TYPES.register("travelers_door", () -> EntityType.Builder.<TravelersDoorEntity>of(TravelersDoorEntity::new, MobCategory.MISC)
                    .sized(1.5f, 2.5f).noSave().build("travelers_door"));

    public static final Supplier<EntityType<ExileDoorsEntity>> EXILE_DOORS =
            ENTITY_TYPES.register("exile_doors", () -> EntityType.Builder.<ExileDoorsEntity>of(ExileDoorsEntity::new, MobCategory.MISC)
                    .sized(7.5f, 8f).build("exile_doors"));

    public static final Supplier<EntityType<ApprenticeBookEntity>> APPRENTICE_BOOK =
            ENTITY_TYPES.register("apprentice_book", () -> EntityType.Builder.<ApprenticeBookEntity>of(ApprenticeBookEntity::new, MobCategory.MISC)
                    .noSave()
                    .sized(.8f, .2f).build("apprentice_book"));

    // Ability Entities - Sun Pathway

    public static final DeferredHolder<EntityType<?>, EntityType<SunEntity>> SUN =
            ENTITY_TYPES.register("sun", () -> EntityType.Builder.<SunEntity>of(
                            SunEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("sun"));

    public static final DeferredHolder<EntityType<?>, EntityType<BigSunEntity>> BIG_SUN =
            ENTITY_TYPES.register("big_sun", () -> EntityType.Builder.<BigSunEntity>of(
                            BigSunEntity::new, MobCategory.MISC)
                    .sized(12.0F, 12.0F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .noSummon()
                    .build("big_sun"));

    public static final DeferredHolder<EntityType<?>, EntityType<JudgmentSwordEntity>> JUDGMENT_SWORD =
            ENTITY_TYPES.register("judgment_sword", () -> EntityType.Builder.of(
                            (EntityType<JudgmentSwordEntity> type, Level level) ->
                                    new JudgmentSwordEntity(type, level),
                            MobCategory.MISC)
                    .sized(2f, 2f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("judgment_sword"));

    public static final DeferredHolder<EntityType<?>, EntityType<JusticeSwordEntity>> JUSTICE_SWORD =
            ENTITY_TYPES.register("justice_sword", () -> EntityType.Builder.of(
                            (EntityType<JusticeSwordEntity> type, Level level) ->
                                    new JusticeSwordEntity(type, level),
                            MobCategory.MISC)
                    .sized(2f, 2f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("justice_sword"));

    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.ability_entities.sun_pathway.PureWhiteLightEntity>> PURE_WHITE_LIGHT =
            ENTITY_TYPES.register("pure_white_light", () -> EntityType.Builder.<de.jakob.lotm.entity.custom.ability_entities.sun_pathway.PureWhiteLightEntity>of(
                    de.jakob.lotm.entity.custom.ability_entities.sun_pathway.PureWhiteLightEntity::new, MobCategory.MISC)
                    .sized(1f, 1f).clientTrackingRange(16).updateInterval(1).build("pure_white_light"));

    public static final Supplier<EntityType<de.jakob.lotm.beyonders.abilities.sun.TrueSunEntity>> TRUE_SUN =
            ENTITY_TYPES.register("true_sun", () -> EntityType.Builder.<de.jakob.lotm.beyonders.abilities.sun.TrueSunEntity>of(
                    de.jakob.lotm.beyonders.abilities.sun.TrueSunEntity::new, MobCategory.MISC)
                    .sized(4f, 4f).clientTrackingRange(32).build("true_sun"));

    public static final Supplier<EntityType<SunKingdomEntity>> SUN_KINGDOM =
            ENTITY_TYPES.register("sun_kingdom", () -> EntityType.Builder.<SunKingdomEntity>of(SunKingdomEntity::new, MobCategory.MISC)
                    .sized(1.5f, 4f).build("sun_kingdom"));

    // Ability Entities - Justiciar Pathway

    public static final Supplier<EntityType<AncientCourtEntity>> ANCIENT_COURT =
            ENTITY_TYPES.register("ancient_court", () -> EntityType.Builder.<AncientCourtEntity>of(AncientCourtEntity::new, MobCategory.MISC)
                    .sized(1.5f, 4f).clientTrackingRange(256).updateInterval(1).noSummon().noSave().build("ancient_court"));

    // Ability Entities - Mother Pathway

    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.mother.MotherGolemEntity>> MOTHER_GOLEM =
            ENTITY_TYPES.register("mother_golem", () -> EntityType.Builder.<de.jakob.lotm.entity.custom.mother.MotherGolemEntity>of(de.jakob.lotm.entity.custom.mother.MotherGolemEntity::new, MobCategory.MISC)
                    .sized(1.4f, 2.7f).clientTrackingRange(10).build("mother_golem"));

    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.mother.GolemBoulderEntity>> GOLEM_BOULDER =
            ENTITY_TYPES.register("golem_boulder", () -> EntityType.Builder.<de.jakob.lotm.entity.custom.mother.GolemBoulderEntity>of(de.jakob.lotm.entity.custom.mother.GolemBoulderEntity::new, MobCategory.MISC)
                    .sized(0.9f, 0.9f).clientTrackingRange(8).updateInterval(1).build("golem_boulder"));

    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.mother.MotherBroodEntity>> MOTHER_BROOD =
            ENTITY_TYPES.register("mother_brood", () -> EntityType.Builder.<de.jakob.lotm.entity.custom.mother.MotherBroodEntity>of(de.jakob.lotm.entity.custom.mother.MotherBroodEntity::new, MobCategory.MONSTER)
                    .sized(0.4f, 0.3f).clientTrackingRange(8).build("mother_brood"));


    public static final Supplier<EntityType<CoffinEntity>> COFFIN =
            ENTITY_TYPES.register("coffin", () -> EntityType.Builder.<CoffinEntity>of(CoffinEntity::new, MobCategory.MISC)
                    .sized(5f, 2f).build("coffin"));

    public static final Supplier<EntityType<BloomingAreaEntity>> BLOOMING_AREA =
            ENTITY_TYPES.register("blooming_area", () -> EntityType.Builder.<BloomingAreaEntity>of(BloomingAreaEntity::new, MobCategory.MISC)
                    .sized(20f, 2f).build("blooming_area"));

    public static final Supplier<EntityType<DesolateAreaEntity>> DESOLATE_AREA =
            ENTITY_TYPES.register("desolate_area", () -> EntityType.Builder.<DesolateAreaEntity>of(DesolateAreaEntity::new, MobCategory.MISC)
                    .sized(20f, 2f).build("desolate_area"));

    // Ability Entities - Tyrant Pathway

    public static final DeferredHolder<EntityType<?>, EntityType<TornadoEntity>> TORNADO =
            ENTITY_TYPES.register("tornado", () -> EntityType.Builder.of(
                            (EntityType<TornadoEntity> type, net.minecraft.world.level.Level level) ->
                                    new TornadoEntity(type, level),
                            MobCategory.MISC)
                    .sized(8.0f, 16.0f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("tornado"));

    public static final DeferredHolder<EntityType<?>, EntityType<ElectromagneticTornadoEntity>> ELECTROMAGNETIC_TORNADO =
            ENTITY_TYPES.register("electromagnetic_tornado", () -> EntityType.Builder.of(
                            (EntityType<ElectromagneticTornadoEntity> type, net.minecraft.world.level.Level level) ->
                                    new ElectromagneticTornadoEntity(type, level),
                            MobCategory.MISC)
                    .sized(8.0f, 16.0f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("electromagnetic_tornado"));

    public static final DeferredHolder<EntityType<?>, EntityType<MeteorEntity>> METEOR =
            ENTITY_TYPES.register("meteor", () -> EntityType.Builder.of(
                            (EntityType<MeteorEntity> type, net.minecraft.world.level.Level level) ->
                                    new MeteorEntity(type, level),
                            MobCategory.MISC)
                    .sized(5.0f, 5.0f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("meteor"));

    public static final DeferredHolder<EntityType<?>, EntityType<VolcanoEntity>> VOLCANO =
            ENTITY_TYPES.register("volcano", () -> EntityType.Builder.of(
                            (EntityType<VolcanoEntity> type, Level level) ->
                                    new VolcanoEntity(type, level),
                            MobCategory.MISC)
                    .sized(2f, 2f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("volcano"));

    public static final Supplier<EntityType<TsunamiEntity>> TSUNAMI =
            ENTITY_TYPES.register("tsunami", () -> EntityType.Builder.<TsunamiEntity>of(TsunamiEntity::new, MobCategory.MISC)
                    .sized(4, 3)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("tsunami"));

    // Ability Entities - Wheel of Fortune Pathway

    public static final DeferredHolder<EntityType<?>, EntityType<CycleOfFateEntity>> CYCLE_OF_FATE =
            ENTITY_TYPES.register("cycle_of_fate", () -> EntityType.Builder.of(
                            CycleOfFateEntity::new,
                            MobCategory.MISC
                    )
                    .sized(0.5F, 0.5F) // Small invisible entity
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .noSummon() // Cannot be summoned via commands
                    .fireImmune()
                    .build("cycle_of_fate"));

    public static final Supplier<EntityType<MisfortuneWordsEntity>> MISFORTUNE_WORDS =
            ENTITY_TYPES.register("misfortune_words", () -> EntityType.Builder.<MisfortuneWordsEntity>of(MisfortuneWordsEntity::new, MobCategory.MISC)
                    .sized(20f, 2f).build("misfortune_words"));

    public static final Supplier<EntityType<FortuneWordsEntity>> FORTUNE_WORDS =
            ENTITY_TYPES.register("fortune_words", () -> EntityType.Builder.<FortuneWordsEntity>of(FortuneWordsEntity::new, MobCategory.MISC)
                    .sized(16f, 2f).build("fortune_words"));

    // Ability Entities - Red Priest Pathway

    public static final Supplier<EntityType<WarBannerEntity>> WAR_BANNER =
            ENTITY_TYPES.register("war_banner", () -> EntityType.Builder.<WarBannerEntity>of(WarBannerEntity::new, MobCategory.MISC)
                    .sized(1.5f, 4f).build("war_banner"));

    // ---- Hermit ----
    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarEntity>> HERMIT_STAR =
            ENTITY_TYPES.register("hermit_star", () -> EntityType.Builder.<de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarEntity>of(
                            de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarEntity::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f).clientTrackingRange(8).updateInterval(2).noSave().fireImmune().build("hermit_star"));

    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarlightAmberEntity>> STARLIGHT_AMBER =
            ENTITY_TYPES.register("starlight_amber", () -> EntityType.Builder.<de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarlightAmberEntity>of(
                            de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarlightAmberEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(1).noSave().fireImmune().build("starlight_amber"));

    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarDomeEntity>> STAR_DOME =
            ENTITY_TYPES.register("star_dome", () -> EntityType.Builder.<de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarDomeEntity>of(
                            de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarDomeEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(10).updateInterval(20).noSave().fireImmune().build("star_dome"));

    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity>> HERMIT_FIELD =
            ENTITY_TYPES.register("hermit_field", () -> EntityType.Builder.<de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity>of(
                            de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f).clientTrackingRange(12).updateInterval(1).noSave().fireImmune().build("hermit_field"));

    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.SpiritBarrierEntity>> SPIRIT_BARRIER =
            ENTITY_TYPES.register("spirit_barrier", () -> EntityType.Builder.<de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.SpiritBarrierEntity>of(
                            de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.SpiritBarrierEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(20).noSave().fireImmune().build("spirit_barrier"));

    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.ability_entities.red_priest_pathway.HunterTrapEntity>> HUNTER_TRAP =
            ENTITY_TYPES.register("hunter_trap", () -> EntityType.Builder.<de.jakob.lotm.entity.custom.ability_entities.red_priest_pathway.HunterTrapEntity>of(
                            de.jakob.lotm.entity.custom.ability_entities.red_priest_pathway.HunterTrapEntity::new, MobCategory.MISC)
                    .sized(0.8f, 0.2f).clientTrackingRange(6).updateInterval(5).noSave().fireImmune().build("hunter_trap"));

    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.ability_entities.red_priest_pathway.ThrownWeaponEntity>> THROWN_WEAPON =
            ENTITY_TYPES.register("thrown_weapon", () -> EntityType.Builder.<de.jakob.lotm.entity.custom.ability_entities.red_priest_pathway.ThrownWeaponEntity>of(
                            de.jakob.lotm.entity.custom.ability_entities.red_priest_pathway.ThrownWeaponEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f).clientTrackingRange(10).updateInterval(1).build("thrown_weapon"));

    // Ability Entities - General

    public static final DeferredHolder<EntityType<?>, EntityType<BigMoonEntity>> BIG_MOON =
            ENTITY_TYPES.register("big_moon", () -> EntityType.Builder.<BigMoonEntity>of(
                            BigMoonEntity::new, MobCategory.MISC)
                    .sized(12.0F, 12.0F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .noSummon()
                    .build("big_moon"));

    public static final Supplier<EntityType<DistortionFieldEntity>> DISTORTION_FIELD =
            ENTITY_TYPES.register("distortion_field", () -> EntityType.Builder.<DistortionFieldEntity>of(DistortionFieldEntity::new, MobCategory.MISC)
                    .sized(1.5f, 4f).build("distortion_field"));

    public static final DeferredHolder<EntityType<?>, EntityType<SpaceCollapseEntity>> SPACE_COLLAPSE =
            ENTITY_TYPES.register("space_collapse", () -> EntityType.Builder.<SpaceCollapseEntity>of(
                            SpaceCollapseEntity::new,
                            MobCategory.MISC
                    )
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("space_collapse"));

    public static final DeferredHolder<EntityType<?>, EntityType<BlackHoleEntity>> BLACK_HOLE =
            ENTITY_TYPES.register("black_hole", () -> EntityType.Builder.<BlackHoleEntity>of(
                            BlackHoleEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .noSave()
                    .build("black_hole"));

    // Lightning

    public static final Supplier<EntityType<ElectricShockEntity>> ELECTRIC_SHOCK =
            ENTITY_TYPES.register("electric_shock", () -> EntityType.Builder.<ElectricShockEntity>of(ElectricShockEntity::new, MobCategory.MISC)
                    .sized(0.1f, 0.1f)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("electric_shock"));

    public static final Supplier<EntityType<LightningBranchEntity>> LIGHTNING_BRANCH =
            ENTITY_TYPES.register("lightning_branch", () -> EntityType.Builder.<LightningBranchEntity>of(LightningBranchEntity::new, MobCategory.MISC)
                    .sized(0.1f, 0.1f)
                    .clientTrackingRange(64)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("lightning_branch"));

    public static final Supplier<EntityType<LightningEntity>> LIGHTNING =
            ENTITY_TYPES.register("lightning", () -> EntityType.Builder.<LightningEntity>of(LightningEntity::new, MobCategory.MISC)
                    .sized(0.1f, 0.1f)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("lightning"));

    public static final Supplier<EntityType<MoonBoltEntity>> MOON_BOLT =
            ENTITY_TYPES.register("moon_bolt", () -> EntityType.Builder.<MoonBoltEntity>of(MoonBoltEntity::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build("moon_bolt"));

    public static final Supplier<EntityType<TendrilEntity>> TENDRIL =
            ENTITY_TYPES.register("tendril", () -> EntityType.Builder.<TendrilEntity>of(TendrilEntity::new, MobCategory.MISC)
                    .sized(0.1f, 0.1f)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build("tendril"));

    public static final Supplier<EntityType<StrongLightningEntity>> STRONG_LIGHTNING =
            ENTITY_TYPES.register("strong_lightning", () -> EntityType.Builder.<StrongLightningEntity>of(StrongLightningEntity::new, MobCategory.MISC)
                    .sized(0.1f, 0.1f)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("strong_lightning"));

    public static final Supplier<EntityType<GiantLightningEntity>> GIANT_LIGHTNING =
            ENTITY_TYPES.register("giant_lightning", () -> EntityType.Builder.<GiantLightningEntity>of(GiantLightningEntity::new, MobCategory.MISC)
                    .sized(0.1f, 0.1f)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("giant_lightning"));

    // Spirits
    public static final Supplier<EntityType<SpiritDervishEntity>> SPIRIT_DERVISH_ENTITY =
            ENTITY_TYPES.register("spirit_dervish", () -> EntityType.Builder.<SpiritDervishEntity>of(SpiritDervishEntity::new, MobCategory.MONSTER)
                    .sized(1, 1).build("spirit_dervish"));

    public static final Supplier<EntityType<SpiritBubblesEntity>> SPIRIT_BUBBLES_ENTITY =
            ENTITY_TYPES.register("spirit_bubbles", () -> EntityType.Builder.<SpiritBubblesEntity>of(SpiritBubblesEntity::new, MobCategory.MONSTER)
                    .sized(.6f, .6f).build("spirit_bubbles"));

    public static final Supplier<EntityType<SpiritBlueWizardEntity>> SPIRIT_BLUE_WIZARD =
            ENTITY_TYPES.register("spirit_blue_wizard", () -> EntityType.Builder.of(SpiritBlueWizardEntity::new, MobCategory.MONSTER)
                    .sized(2, 2).build("spirit_blue_wizard"));

    public static final Supplier<EntityType<SpiritTranslucentWizardEntity>> SPIRIT_TRANSLUCENT_WIZARD =
            ENTITY_TYPES.register("spirit_translucent_wizard", () -> EntityType.Builder.of(SpiritTranslucentWizardEntity::new, MobCategory.MONSTER)
                    .sized(1.3f, 1.3f).build("spirit_translucent_wizard"));

    public static final Supplier<EntityType<SpiritGhostEntity>> SPIRIT_GHOST =
            ENTITY_TYPES.register("spirit_ghost", () -> EntityType.Builder.of(SpiritGhostEntity::new, MobCategory.MONSTER)
                    .sized(1.3f, 1.3f).build("spirit_ghost"));

    public static final Supplier<EntityType<SpiritBizarroBaneEntity>> SPIRIT_BIZARRO_BANE =
            ENTITY_TYPES.register("spirit_bizarro_bane", () -> EntityType.Builder.of(SpiritBizarroBaneEntity::new, MobCategory.MONSTER)
                    .sized(2.6f, 4f).build("spirit_bizarro_bane"));

    public static final Supplier<EntityType<SpiritBaneEntity>> SPIRIT_BANE =
            ENTITY_TYPES.register("spirit_bane", () -> EntityType.Builder.of(SpiritBaneEntity::new, MobCategory.MONSTER)
                    .sized(1.6f, 3.85f).build("spirit_bane"));

    public static final Supplier<EntityType<SpiritMalmouthEntity>> SPIRIT_MALMOUTH =
            ENTITY_TYPES.register("spirit_malmouth", () -> EntityType.Builder.of(SpiritMalmouthEntity::new, MobCategory.MONSTER)
                    .sized(1.3f, 1.3f).build("spirit_malmouth"));

    public static final Supplier<EntityType<AbscessedHandEntity>> ABSCESSED_HAND =
            ENTITY_TYPES.register("abscessed_hand", () -> EntityType.Builder.of(AbscessedHandEntity::new, MobCategory.MONSTER)
                    .sized(1.3f, 1.3f).build("abscessed_hand"));

    public static final Supplier<EntityType<MurlocEntity>> MURLOC =
            ENTITY_TYPES.register("murloc", () -> EntityType.Builder.of(MurlocEntity::new, MobCategory.MONSTER)
                    .sized(1.3f, 1.3f).build("murloc"));

    // Forsaken Land of the Gods

    public static final Supplier<EntityType<ShadowLurkerEntity>> SHADOW_LURKER =
            ENTITY_TYPES.register("shadow_lurker", () -> EntityType.Builder.of(ShadowLurkerEntity::new, MobCategory.MONSTER)
                    .sized(0.7f, 2.4f).clientTrackingRange(10).build("shadow_lurker"));

    public static final Supplier<EntityType<DegenerateEntity>> DEGENERATE =
            ENTITY_TYPES.register("degenerate", () -> EntityType.Builder.of(DegenerateEntity::new, MobCategory.MONSTER)
                    .sized(0.8f, 1.9f).clientTrackingRange(8).build("degenerate"));

    public static final Supplier<EntityType<DegeneratedBeastEntity>> DEGENERATED_BEAST =
            ENTITY_TYPES.register("degenerated_beast", () -> EntityType.Builder.of(DegeneratedBeastEntity::new, MobCategory.MONSTER)
                    .sized(0.9f, 0.95f).clientTrackingRange(8).build("degenerated_beast"));

    public static final Supplier<EntityType<SixWingedGargoyleEntity>> SIX_WINGED_GARGOYLE =
            ENTITY_TYPES.register("six_winged_gargoyle", () -> EntityType.Builder.of(SixWingedGargoyleEntity::new, MobCategory.MONSTER)
                    .sized(1.1f, 1.9f).clientTrackingRange(10).build("six_winged_gargoyle"));

    public static final Supplier<EntityType<StormRemnantEntity>> STORM_REMNANT =
            ENTITY_TYPES.register("storm_remnant", () -> EntityType.Builder.of(StormRemnantEntity::new, MobCategory.MONSTER)
                    .sized(0.9f, 1.4f).fireImmune().clientTrackingRange(10).build("storm_remnant"));

    public static final Supplier<EntityType<AncientWraithEntity>> ANCIENT_WRAITH =
            ENTITY_TYPES.register("ancient_wraith", () -> EntityType.Builder.of(AncientWraithEntity::new, MobCategory.MONSTER)
                    .sized(0.7f, 2.0f).clientTrackingRange(10).build("ancient_wraith"));

    public static final Supplier<EntityType<BlackHuntingGiantLizardEntity>> BLACK_HUNTING_GIANT_LIZARD =
            ENTITY_TYPES.register("black_hunting_giant_lizard", () -> EntityType.Builder.of(BlackHuntingGiantLizardEntity::new, MobCategory.MONSTER)
                    .sized(1.5f, 0.9f).clientTrackingRange(10).build("black_hunting_giant_lizard"));

    public static final Supplier<EntityType<SwampGiantEntity>> SWAMP_GIANT =
            ENTITY_TYPES.register("swamp_giant", () -> EntityType.Builder.of(SwampGiantEntity::new, MobCategory.MONSTER)
                    .sized(1.8f, 4.0f).clientTrackingRange(12).build("swamp_giant"));

    public static final Supplier<EntityType<MonsterBirdEntity>> MONSTER_BIRD =
            ENTITY_TYPES.register("monster_bird", () -> EntityType.Builder.of(MonsterBirdEntity::new, MobCategory.MONSTER)
                    .sized(0.7f, 0.6f).clientTrackingRange(10).build("monster_bird"));

    public static final Supplier<EntityType<DeepSeaNagaEntity>> DEEP_SEA_NAGA =
            ENTITY_TYPES.register("deep_sea_naga", () -> EntityType.Builder.of(DeepSeaNagaEntity::new, MobCategory.MONSTER)
                    .sized(0.9f, 1.9f).clientTrackingRange(10).build("deep_sea_naga"));

    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.forsaken_land.ShadowSwallowingPythonEntity>> SHADOW_SWALLOWING_PYTHON =
            ENTITY_TYPES.register("shadow_swallowing_python", () -> EntityType.Builder.of(de.jakob.lotm.entity.custom.forsaken_land.ShadowSwallowingPythonEntity::new, MobCategory.MONSTER)
                    .sized(1.0f, 0.6f).clientTrackingRange(10).build("shadow_swallowing_python"));

    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.spirits.ThousandEyedEvilEntity>> THOUSAND_EYED_EVIL =
            ENTITY_TYPES.register("thousand_eyed_evil", () -> EntityType.Builder.of(de.jakob.lotm.entity.custom.spirits.ThousandEyedEvilEntity::new, MobCategory.MONSTER)
                    .sized(1.0f, 0.9f).clientTrackingRange(10).build("thousand_eyed_evil"));

    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.treant.TreantEntity>> TREANT = treant("treant", de.jakob.lotm.entity.custom.treant.TreantEntity.Kind.BASE);
    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.treant.TreantEntity>> TREANT_PRIEST = treant("treant_priest", de.jakob.lotm.entity.custom.treant.TreantEntity.Kind.PRIEST);
    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.treant.TreantEntity>> MIST_TREANT = treant("mist_treant", de.jakob.lotm.entity.custom.treant.TreantEntity.Kind.MIST);
    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.treant.TreantEntity>> FLAME_TREANT = treant("flame_treant", de.jakob.lotm.entity.custom.treant.TreantEntity.Kind.FLAME);
    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.treant.TreantEntity>> DARK_TREANT = treant("dark_treant", de.jakob.lotm.entity.custom.treant.TreantEntity.Kind.DARK);
    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.treant.TreantEntity>> TREANT_HIGH_PRIEST = treant("treant_high_priest", de.jakob.lotm.entity.custom.treant.TreantEntity.Kind.HIGH_PRIEST);
    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.treant.TreantEntity>> ELDER_TREANT = treant("elder_treant", de.jakob.lotm.entity.custom.treant.TreantEntity.Kind.ELDER);
    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.treant.TreantEntity>> TREANT_KING = treant("treant_king", de.jakob.lotm.entity.custom.treant.TreantEntity.Kind.KING);

    private static Supplier<EntityType<de.jakob.lotm.entity.custom.treant.TreantEntity>> treant(String name, de.jakob.lotm.entity.custom.treant.TreantEntity.Kind kind) {
        return ENTITY_TYPES.register(name, () -> {
            EntityType.Builder<de.jakob.lotm.entity.custom.treant.TreantEntity> builder = EntityType.Builder.<de.jakob.lotm.entity.custom.treant.TreantEntity>of(
                    (type, level) -> new de.jakob.lotm.entity.custom.treant.TreantEntity(type, level, kind), MobCategory.MONSTER)
                    .sized(1.6f, 4.2f).clientTrackingRange(12);
            if (kind == de.jakob.lotm.entity.custom.treant.TreantEntity.Kind.FLAME) builder.fireImmune();
            return builder.build(name);
        });
    }

    // The Seven Lights (Sanctum of the Seven Lights, Spirit World)
    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity>> AIUR_MORIA = sevenLight(de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity.Light.AIUR_MORIA);
    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity>> HILARION = sevenLight(de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity.Light.HILARION);
    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity>> VENITHAN = sevenLight(de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity.Light.VENITHAN);
    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity>> SERAPIS = sevenLight(de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity.Light.SERAPIS);
    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity>> KUTHUMI = sevenLight(de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity.Light.KUTHUMI);
    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity>> IESUS = sevenLight(de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity.Light.IESUS);
    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity>> SAINT_GERMAIN = sevenLight(de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity.Light.SAINT_GERMAIN);

    private static Supplier<EntityType<de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity>> sevenLight(de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity.Light light) {
        return ENTITY_TYPES.register(light.id, () -> EntityType.Builder.<de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity>of(
                        (type, level) -> new de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity(type, level, light), MobCategory.MONSTER)
                .sized(0.75f, 2.2f).clientTrackingRange(12).fireImmune().build(light.id));
    }

    public static final Supplier<EntityType<RabbitOfKnowledgeEntity>> RABBIT_OF_KNOWLEDGE =
            ENTITY_TYPES.register("rabbit_of_knowledge", () -> EntityType.Builder.of(RabbitOfKnowledgeEntity::new, MobCategory.MONSTER)
                    .sized(1.3f, 1.3f).build("rabbit_of_knowledge"));

    public static final Supplier<EntityType<SpiritGrimReaperEntity>> GRIM_REAPER =
            ENTITY_TYPES.register("grim_reaper", () -> EntityType.Builder.of(SpiritGrimReaperEntity::new, MobCategory.MONSTER)
                    .sized(1.6f, 2.7f).build("grim_reaper"));

    /** O seu eu do espelho (Demônia, ritual da Sequência 3) */
    public static final Supplier<EntityType<de.jakob.lotm.entity.custom.MirrorSelfEntity>> MIRROR_SELF =
            ENTITY_TYPES.register("mirror_self", () -> EntityType.Builder.of(de.jakob.lotm.entity.custom.MirrorSelfEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f).build("mirror_self"));

    public static final Supplier<EntityType<AsmannEntity>> ASMANN =
            ENTITY_TYPES.register("asmann", () -> EntityType.Builder.of(AsmannEntity::new, MobCategory.MONSTER)
                    .sized(1.6f, 1.6f).build("asmann"));

    public static final Supplier<EntityType<KnowledgeDemonEntity>> KNOWLEDGE_DEMON =
            ENTITY_TYPES.register("knowledge_demon", () -> EntityType.Builder.of(KnowledgeDemonEntity::new, MobCategory.MONSTER)
                    .sized(1.6f, 1.6f).build("knowledge_demon"));

    public static final Supplier<EntityType<StoneGolemEntity>> STONE_GOLEM =
            ENTITY_TYPES.register("stone_golem", () -> EntityType.Builder.of(StoneGolemEntity::new, MobCategory.MONSTER)
                    .sized(1.5f, 3.25f).build("stone_golem"));

    public static final Supplier<EntityType<HeadlessBrideEntity>> HEADLESS_BRIDE =
            ENTITY_TYPES.register("headless_bride", () -> EntityType.Builder.of(HeadlessBrideEntity::new, MobCategory.MONSTER)
                    .sized(1.25f, 2f).build("headless_bride"));


    // NPCs and Living Entities

    public static final Supplier<EntityType<FireRavenEntity>> FIRE_RAVEN =
            ENTITY_TYPES.register("fire_raven", () -> EntityType.Builder.<FireRavenEntity>of(FireRavenEntity::new, MobCategory.CREATURE)
                    .sized(.6f, .8f).noSave().build("fire_raven"));

    public static final Supplier<EntityType<SeveredLimbEntity>> SEVERED_LIMB =
            ENTITY_TYPES.register("severed_limb", () -> EntityType.Builder.<SeveredLimbEntity>of(SeveredLimbEntity::new, MobCategory.MISC)
                    .sized(.3f, .3f).clientTrackingRange(8).noSave().build("severed_limb"));

    public static final Supplier<EntityType<ShadowHoundEntity>> SHADOW_HOUND =
            ENTITY_TYPES.register("shadow_hound", () -> EntityType.Builder.<ShadowHoundEntity>of(ShadowHoundEntity::new, MobCategory.MISC)
                    .sized(.8f, 1.1f).clientTrackingRange(10).noSave().build("shadow_hound"));

    public static final Supplier<EntityType<ShadowRavenEntity>> SHADOW_RAVEN =
            ENTITY_TYPES.register("shadow_raven", () -> EntityType.Builder.<ShadowRavenEntity>of(ShadowRavenEntity::new, MobCategory.MISC)
                    .sized(.6f, .7f).clientTrackingRange(10).updateInterval(1).noSave().build("shadow_raven"));

    public static final Supplier<EntityType<ShadowStalkerEntity>> SHADOW_STALKER =
            ENTITY_TYPES.register("shadow_stalker", () -> EntityType.Builder.<ShadowStalkerEntity>of(ShadowStalkerEntity::new, MobCategory.MISC)
                    .sized(.8f, 2.7f).clientTrackingRange(10).noSave().build("shadow_stalker"));

    public static final Supplier<EntityType<ShadowChrysalisEntity>> SHADOW_CHRYSALIS =
            ENTITY_TYPES.register("shadow_chrysalis", () -> EntityType.Builder.<ShadowChrysalisEntity>of(ShadowChrysalisEntity::new, MobCategory.MISC)
                    .sized(1.2f, 2.5f).clientTrackingRange(10).noSummon().noSave().build("shadow_chrysalis"));

    public static final Supplier<EntityType<FleshBombEntity>> FLESH_BOMB =
            ENTITY_TYPES.register("flesh_bomb", () -> EntityType.Builder.<FleshBombEntity>of(FleshBombEntity::new, MobCategory.MISC)
                    .sized(.45f, .45f).clientTrackingRange(8).updateInterval(1).noSummon().noSave().build("flesh_bomb"));

    public static final Supplier<EntityType<FleshBulletEntity>> FLESH_BULLET =
            ENTITY_TYPES.register("flesh_bullet", () -> EntityType.Builder.<FleshBulletEntity>of(FleshBulletEntity::new, MobCategory.MISC)
                    .sized(.2f, .2f).clientTrackingRange(8).updateInterval(1).noSummon().noSave().build("flesh_bullet"));

    public static final Supplier<EntityType<FleshServantEntity>> FLESH_SERVANT =
            ENTITY_TYPES.register("flesh_servant", () -> EntityType.Builder.<FleshServantEntity>of(FleshServantEntity::new, MobCategory.MISC)
                    .sized(1.4f, 2.4f).clientTrackingRange(10).noSave().build("flesh_servant"));

    public static final Supplier<EntityType<CorrosiveBloodPoolEntity>> CORROSIVE_BLOOD_POOL =
            ENTITY_TYPES.register("corrosive_blood_pool", () -> EntityType.Builder.<CorrosiveBloodPoolEntity>of(CorrosiveBloodPoolEntity::new, MobCategory.MISC)
                    .sized(5f, .2f).clientTrackingRange(8).noSummon().noSave().build("corrosive_blood_pool"));

    public static final Supplier<EntityType<ShadowCageEntity>> SHADOW_CAGE =
            ENTITY_TYPES.register("shadow_cage", () -> EntityType.Builder.<ShadowCageEntity>of(ShadowCageEntity::new, MobCategory.MISC)
                    .sized(1f, 1f).clientTrackingRange(10).noSummon().noSave().build("shadow_cage"));

    public static final Supplier<EntityType<DepravedShadowEntity>> DEPRAVED_SHADOW =
            ENTITY_TYPES.register("depraved_shadow", () -> EntityType.Builder.<DepravedShadowEntity>of(DepravedShadowEntity::new, MobCategory.MISC)
                    .sized(.6f, 1.8f).clientTrackingRange(10).noSave().build("depraved_shadow"));

    public static final Supplier<EntityType<RisenShadowEntity>> RISEN_SHADOW =
            ENTITY_TYPES.register("risen_shadow", () -> EntityType.Builder.<RisenShadowEntity>of(RisenShadowEntity::new, MobCategory.MISC)
                    .sized(.6f, 1.8f).clientTrackingRange(10).updateInterval(1).noSummon().noSave().build("risen_shadow"));

    public static final Supplier<EntityType<DarknessOceanEntity>> DARKNESS_OCEAN =
            ENTITY_TYPES.register("darkness_ocean", () -> EntityType.Builder.<DarknessOceanEntity>of(DarknessOceanEntity::new, MobCategory.MISC)
                    .sized(1f, 1f).clientTrackingRange(10).noSummon().noSave().build("darkness_ocean"));

    public static final Supplier<EntityType<DevouringDarknessEntity>> DEVOURING_DARKNESS =
            ENTITY_TYPES.register("devouring_darkness", () -> EntityType.Builder.<DevouringDarknessEntity>of(DevouringDarknessEntity::new, MobCategory.MISC)
                    .sized(1f, 1f).clientTrackingRange(10).noSummon().noSave().build("devouring_darkness"));

    public static final DeferredHolder<EntityType<?>, EntityType<BeyonderNPCEntity>> BEYONDER_NPC =
            ENTITY_TYPES.register("beyonder_npc", () -> EntityType.Builder.<BeyonderNPCEntity>of(BeyonderNPCEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(32)
                    .updateInterval(2)
                    .build("beyonder_npc"));

    public static final DeferredHolder<EntityType<?>, EntityType<FactionNPCEntity>> FACTION_NPC =
            ENTITY_TYPES.register("faction_npc", () -> EntityType.Builder.<FactionNPCEntity>of(FactionNPCEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(32)
                    .updateInterval(2)
                    .build("faction_npc"));

    public static final DeferredHolder<EntityType<?>, EntityType<TraderNPCEntity>> TRADER_NPC =
            ENTITY_TYPES.register("trader_npc", () -> EntityType.Builder.<TraderNPCEntity>of(TraderNPCEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(32)
                    .updateInterval(2)
                    .build("trader_npc"));

    public static final DeferredHolder<EntityType<?>, EntityType<ForsWallEntity>> FORS_WALL =
            ENTITY_TYPES.register("fors_wall", () -> EntityType.Builder.<ForsWallEntity>of(ForsWallEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(32)
                    .updateInterval(2)
                    .build("fors_wall"));

    public static final DeferredHolder<EntityType<?>, EntityType<SasrirEntity>> SASRIR =
            ENTITY_TYPES.register("sasrir", () -> EntityType.Builder.<SasrirEntity>of(SasrirEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(32)
                    .updateInterval(2)
                    .fireImmune()
                    .build("sasrir"));

    public static final DeferredHolder<EntityType<?>, EntityType<AdamEntity>> ADAM =
            ENTITY_TYPES.register("adam", () -> EntityType.Builder.<AdamEntity>of(AdamEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(32)
                    .updateInterval(2)
                    .build("adam"));

    public static final DeferredHolder<EntityType<?>, EntityType<de.jakob.lotm.entity.custom.ParasiteWormEntity>> PARASITE_WORM =
            ENTITY_TYPES.register("parasite_worm", () -> EntityType.Builder.<de.jakob.lotm.entity.custom.ParasiteWormEntity>of(de.jakob.lotm.entity.custom.ParasiteWormEntity::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .noSummon()
                    .noSave()
                    .build("parasite_worm"));

    public static final DeferredHolder<EntityType<?>, EntityType<de.jakob.lotm.entity.custom.ParasiteAvatarEntity>> PARASITE_AVATAR =
            ENTITY_TYPES.register("parasite_avatar", () -> EntityType.Builder.<de.jakob.lotm.entity.custom.ParasiteAvatarEntity>of(de.jakob.lotm.entity.custom.ParasiteAvatarEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f)
                    .clientTrackingRange(10)
                    .noSummon()
                    .build("parasite_avatar"));

    public static final DeferredHolder<EntityType<?>, EntityType<AvatarEntity>> AVATAR =
            ENTITY_TYPES.register("avatar", () -> EntityType.Builder.<AvatarEntity>of(AvatarEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(32)
                    .updateInterval(2)
                    .noSummon()
                    .noSave()
                    .build("avatar"));

    public static final DeferredHolder<EntityType<?>, EntityType<BlinkAfterimageEntity>> BLINK_AFTERIMAGE =
            ENTITY_TYPES.register("blink_afterimage", () -> EntityType.Builder.<BlinkAfterimageEntity>of(BlinkAfterimageEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(32)
                    .updateInterval(2)
                    .noSummon()
                    .noSave()
                    .build("blink_afterimage"));

    public static final Supplier<EntityType<ControlBodyDouble>> CONTROL_BODY_DOUBLE =
            ENTITY_TYPES.register("control_body_double", () -> EntityType.Builder.<ControlBodyDouble>of(ControlBodyDouble::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .noSave()
                    .noSummon()
                    .build("control_body_double"));

    public static final Supplier<EntityType<DemonessSnakeEntity>> DEMONESS_SNAKE =
            ENTITY_TYPES.register("demoness_snake", () -> EntityType.Builder.<DemonessSnakeEntity>of(DemonessSnakeEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.3F)
                    .noSave()
                    .build("demoness_snake"));

    public static final Supplier<EntityType<SubconsciousProjectionEntity>> SUBCONSCIOUS_PROJECTION =
            ENTITY_TYPES.register("subconscious_projection", () -> EntityType.Builder.<SubconsciousProjectionEntity>of(SubconsciousProjectionEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .noSave()
                    .noSummon()
                    .build("subconscious_projection"));

    public static final Supplier<EntityType<NightmareBodyEntity>> NIGHTMARE_BODY =
            ENTITY_TYPES.register("nightmare_body", () -> EntityType.Builder.<NightmareBodyEntity>of(NightmareBodyEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .noSave()
                    .noSummon()
                    .build("nightmare_body"));

    // Utility

    public static final Supplier<EntityType<UnderworldGateEntity>> UNDERWORLD_GATE =
            ENTITY_TYPES.register("underworld_gate", () -> EntityType.Builder.<UnderworldGateEntity>of(UnderworldGateEntity::new, MobCategory.MISC)
                    .sized(1.5f, 2.5f).build("underworld_gate"));

    public static final Supplier<EntityType<PlanetEntity>> PLANET =
            ENTITY_TYPES.register("planet", () -> EntityType.Builder.of(PlanetEntity::new, MobCategory.MISC)
                    .sized(2.5f, 2.5f).build("planet"));

    public static final DeferredHolder<EntityType<?>, EntityType<ReturnPortalEntity>> RETURN_PORTAL =
            ENTITY_TYPES.register("return_portal", () ->
                    EntityType.Builder.<ReturnPortalEntity>of(ReturnPortalEntity::new, MobCategory.MISC)
                            .sized(1.0F, 1.0F)
                            .clientTrackingRange(10)
                            .updateInterval(20)
                            .build("return_portal")
            );

    public static final DeferredHolder<EntityType<?>, EntityType<ReturnPortalEntity>> NATURE_RETURN_PORTAL =
            ENTITY_TYPES.register("nature_return_portal", () ->
                    EntityType.Builder.<ReturnPortalEntity>of(ReturnPortalEntity::new, MobCategory.MISC)
                            .sized(1.0F, 1.0F)
                            .clientTrackingRange(10)
                            .updateInterval(20)
                            .build("return_portal")
            );

    public static final DeferredHolder<EntityType<?>, EntityType<TimeChangeEntity>> TIME_CHANGE =
            ENTITY_TYPES.register("time_change", () ->
                    EntityType.Builder.<TimeChangeEntity>of(TimeChangeEntity::new, MobCategory.MISC)
                            .sized(1.0F, 1.0F)
                            .clientTrackingRange(10)
                            .updateInterval(20)
                            .noSummon()
                            .noSave()
                            .build("time_change")
            );

    public static final DeferredHolder<EntityType<?>, EntityType<LocationGraftingEntity>> GRAFTING_LOCATION_ENTITY =
            ENTITY_TYPES.register("grafting_location", () ->
                    EntityType.Builder.<LocationGraftingEntity>of(LocationGraftingEntity::new, MobCategory.MISC)
                            .sized(1.0F, 1.0F)
                            .clientTrackingRange(10)
                            .updateInterval(20)
                            .noSummon()
                            .build("grafting_location")
            );

    public static final DeferredHolder<EntityType<?>, EntityType<DamageTrackerEntity>> DAMAGE_TRACKER =
            ENTITY_TYPES.register("damage_tracker", () -> EntityType.Builder.<DamageTrackerEntity>of(DamageTrackerEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(32)
                    .updateInterval(1)
                    .build("damage_tracker"));
    public static final DeferredHolder<EntityType<?>, EntityType<AbyssGateEntity>> ABYSS_GATE =
            ENTITY_TYPES.register("abyss_gate", () -> EntityType.Builder.<AbyssGateEntity>of(AbyssGateEntity::new, MobCategory.MISC)
                    .sized(1.2F, 2.5F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("abyss_gate"));
    public static final Supplier<EntityType<BloodSpikeEntity>> BLOOD_SPIKE =
            ENTITY_TYPES.register("blood_spike", () -> EntityType.Builder.<BloodSpikeEntity>of(BloodSpikeEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .fireImmune()
                    .noSummon()
                    .noSave()
                    .build("blood_spike"));
    public static final Supplier<EntityType<BloodDomainEntity>> BLOOD_DOMAIN =
            ENTITY_TYPES.register("blood_domain", () -> EntityType.Builder.<BloodDomainEntity>of(BloodDomainEntity::new, MobCategory.MISC)
                    .sized(20.0F, 1.0F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .fireImmune()
                    .noSummon()
                    .noSave()
                    .build("blood_domain"));
    public static final Supplier<EntityType<BloodBladeEntity>> BLOOD_BLADE =
            ENTITY_TYPES.register("blood_blade", () -> EntityType.Builder.<BloodBladeEntity>of(BloodBladeEntity::new, MobCategory.MISC)
                    .sized(3.0F, 5.0F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .fireImmune()
                    .noSummon()
                    .noSave()
                    .build("blood_blade"));
    public static final Supplier<EntityType<BloodChainEntity>> BLOOD_CHAIN =
            ENTITY_TYPES.register("blood_chain", () -> EntityType.Builder.<BloodChainEntity>of(BloodChainEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .fireImmune()
                    .noSummon()
                    .noSave()
                    .build("blood_chain"));
    public static final Supplier<EntityType<BloodCloneEntity>> BLOOD_CLONE =
            ENTITY_TYPES.register("blood_clone", () -> EntityType.Builder.<BloodCloneEntity>of(BloodCloneEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .fireImmune()
                    .noSummon()
                    .noSave()
                    .build("blood_clone"));
    public static final Supplier<EntityType<BloodClawEntity>> BLOOD_CLAW =
            ENTITY_TYPES.register("blood_claw", () -> EntityType.Builder.<BloodClawEntity>of(BloodClawEntity::new, MobCategory.MISC)
                    .sized(3.0F, 3.0F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .fireImmune()
                    .noSummon()
                    .noSave()
                    .build("blood_claw"));
    public static final DeferredHolder<EntityType<?>, EntityType<de.jakob.lotm.entity.custom.uniqueness.UniquenessEntity>> UNIQUENESS_ENTITY =
            ENTITY_TYPES.register("uniqueness_entity", () ->
                    EntityType.Builder.<de.jakob.lotm.entity.custom.uniqueness.UniquenessEntity>of(
                                    de.jakob.lotm.entity.custom.uniqueness.UniquenessEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .build("uniqueness_entity")
            );

    public static final Supplier<EntityType<SilverRapierEntity>> SILVER_RAPIER =
            ENTITY_TYPES.register("silver_rapier", () -> EntityType.Builder.of(SilverRapierEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(64).updateInterval(1).noSummon().noSave().build("silver_rapier"));

    public static final Supplier<EntityType<ProtectionBarrierEntity>> PROTECTION_BARRIER =
            ENTITY_TYPES.register("protection_barrier", () -> EntityType.Builder.of(ProtectionBarrierEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).clientTrackingRange(24).updateInterval(1).fireImmune().noSummon().noSave().build("protection_barrier"));

    public static final Supplier<EntityType<TwilightDomeEntity>> TWILIGHT_DOME =
            ENTITY_TYPES.register("twilight_dome", () -> EntityType.Builder.of(TwilightDomeEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).clientTrackingRange(24).updateInterval(1).fireImmune().noSummon().noSave().build("twilight_dome"));

    public static final Supplier<EntityType<FightingArenaEntity>> FIGHTING_ARENA =
            ENTITY_TYPES.register("fighting_arena", () -> EntityType.Builder.of(FightingArenaEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).clientTrackingRange(24).updateInterval(10).fireImmune().noSummon().noSave().build("fighting_arena"));

    public static final Supplier<EntityType<ProtectiveCageEntity>> PROTECTIVE_CAGE =
            ENTITY_TYPES.register("protective_cage", () -> EntityType.Builder.of(ProtectiveCageEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).clientTrackingRange(24).updateInterval(10).fireImmune().noSummon().noSave().build("protective_cage"));

    public static final Supplier<EntityType<HurricaneOfLightEntity>> HURRICANE_OF_LIGHT =
            ENTITY_TYPES.register("hurricane_of_light", () -> EntityType.Builder.of(HurricaneOfLightEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).clientTrackingRange(24).updateInterval(1).fireImmune().noSummon().noSave().build("hurricane_of_light"));

    public static final Supplier<EntityType<TwilightSlashEntity>> TWILIGHT_SLASH =
            ENTITY_TYPES.register("twilight_slash", () -> EntityType.Builder.of(TwilightSlashEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).clientTrackingRange(24).updateInterval(1).fireImmune().noSummon().noSave().build("twilight_slash"));

    public static boolean isBeyonderMob(LivingEntity entity) {
        return entity instanceof MurlocEntity
                || entity instanceof StoneGolemEntity
                || entity instanceof AsmannEntity
                || entity instanceof ShadowLurkerEntity
                || entity instanceof DegenerateEntity
                || entity instanceof DegeneratedBeastEntity
                || entity instanceof SixWingedGargoyleEntity
                || entity instanceof StormRemnantEntity
                || entity instanceof AncientWraithEntity
                || entity instanceof BlackHuntingGiantLizardEntity
                || entity instanceof SwampGiantEntity
                || entity instanceof MonsterBirdEntity
                || entity instanceof DeepSeaNagaEntity
                || entity instanceof de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity
                || entity instanceof ShadowSwallowingPythonEntity
                || entity instanceof de.jakob.lotm.entity.custom.treant.TreantEntity
                || entity instanceof ThousandEyedEvilEntity
                || SpiritHandler.isSpirit(entity)
                || de.jakob.lotm.addons.compat.IceAndFireCompat.isDemigodDragon(entity);

    }

    public static int getSequenceForBeyonderEntity(LivingEntity entity) {
        if (!isBeyonderMob(entity)) return LOTMCraft.NON_BEYONDER_SEQ;

        if (SpiritHandler.isSpirit(entity)) return SpiritHandler.getSequenceOfSpirit(entity);
        // dragões do Ice and Fire de estágio 4 e 5: semideuses
        int dragon = de.jakob.lotm.addons.compat.IceAndFireCompat.demigodSequence(entity);
        if (dragon != LOTMCraft.NON_BEYONDER_SEQ) return dragon;

        if (entity instanceof MurlocEntity) return 9;
        else if (entity instanceof AsmannEntity) return 7;
        else if (entity instanceof StoneGolemEntity) return 5;
        else if (entity instanceof SixWingedGargoyleEntity) return 5;
        else if (entity instanceof StormRemnantEntity) return 6;
        else if (entity instanceof ShadowLurkerEntity) return 7;
        else if (entity instanceof DegenerateEntity) return 8;
        else if (entity instanceof DegeneratedBeastEntity) return 9;
        else if (entity instanceof SwampGiantEntity) return 5;
        else if (entity instanceof AncientWraithEntity) return 6;
        else if (entity instanceof BlackHuntingGiantLizardEntity) return 6;
        else if (entity instanceof DeepSeaNagaEntity) return 6;
        else if (entity instanceof MonsterBirdEntity) return 9;
        else if (entity instanceof de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity) return de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity.SEQUENCE;
        else if (entity instanceof ShadowSwallowingPythonEntity) return 7;
        else if (entity instanceof ThousandEyedEvilEntity) return 5;
        else if (entity instanceof de.jakob.lotm.entity.custom.treant.TreantEntity treant) {
            return switch (treant.kind()) {
                case BASE -> 8;
                case PRIEST -> 7;
                case MIST, FLAME -> 6;
                case DARK, HIGH_PRIEST -> 5;
                case ELDER, KING -> 4;
            };
        }

        return LOTMCraft.NON_BEYONDER_SEQ;
    }

    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);
    }
}
