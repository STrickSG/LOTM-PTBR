package de.jakob.lotm.events;

import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.BloodCloneModel;
import de.jakob.lotm.entity.custom.ability_entities.demoness_pathway.DemonessSnakeEntity;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TeamComponent;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.beyonders.abilities.twilight_giant.ProxyAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.ServantsAbility;
import de.jakob.lotm.beyonders.sefirah.SefirahHandler;
import de.jakob.lotm.command.*;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.client.ability_entities.death_pathway.underworld_gate.UnderworldGateModel;
import de.jakob.lotm.entity.client.ability_entities.door_pathway.travelers_door.TravelersDoorModel;
import de.jakob.lotm.entity.client.ability_entities.meteor.MeteorModel;
import de.jakob.lotm.entity.client.ability_entities.mother_pathway.blooming_area.BloomingAreaModel;
import de.jakob.lotm.entity.client.ability_entities.red_priest_pathway.fire_plate.FirePlateModel;
import de.jakob.lotm.entity.client.beyonder_npc.TradeIndicatorModel;
import de.jakob.lotm.entity.client.spirits.headless_bride.HeadlessBrideModel;
import de.jakob.lotm.entity.client.spirits.knowledge_rabbit.RabbitOfKnowledgeModel;
import de.jakob.lotm.entity.client.murloc.MurlocModel;
import de.jakob.lotm.entity.client.projectiles.paper_dagger.PaperDaggerProjectileModel;
import de.jakob.lotm.entity.client.projectiles.spear_of_destruction.SpearOfDestructionProjectileModel;
import de.jakob.lotm.entity.client.projectiles.spear_of_light.SpearOfLightProjectileModel;
import de.jakob.lotm.entity.client.projectiles.unshadowed_spear.UnshadowedSpearProjectileModel;
import de.jakob.lotm.entity.client.projectiles.wind_blade.WindBladeModel;
import de.jakob.lotm.entity.client.ability_entities.red_priest_pathway.war_banner.WarBannerModel;
import de.jakob.lotm.entity.client.ability_entities.tornado.TornadoModel;
import de.jakob.lotm.entity.client.ability_entities.tyrant_pathway.tsunami.TsunamiModel;
import de.jakob.lotm.entity.client.ability_entities.volcano.VolcanoModel;
import de.jakob.lotm.entity.client.ability_entities.wheel_of_fortune_pathway.cycle_of_fate.CycleOfFateModel;
import de.jakob.lotm.entity.client.ability_entities.mother_pathway.desolate_area.DesolateAreaModel;
import de.jakob.lotm.entity.client.ability_entities.door_pathway.exile_doors.ExileDoorsModel;
import de.jakob.lotm.entity.client.ability_entities.door_pathway.return_portal.HighSequenceDoorsModel;
import de.jakob.lotm.entity.client.ability_entities.justiciar_pathway.judgment_sword.JudgmentSwordModel;
import de.jakob.lotm.entity.client.ability_entities.sun_pathway.justice_sword.JusticeSwordModel;
import de.jakob.lotm.entity.client.projectiles.fireball.FireballModel;
import de.jakob.lotm.entity.client.projectiles.flaming_spear.FlamingSpearProjectileModel;
import de.jakob.lotm.entity.client.projectiles.frost_spear.FrostSpearProjectileModel;
import de.jakob.lotm.entity.client.ability_entities.door_pathway.apprentice_door.ApprenticeDoorModel;
import de.jakob.lotm.entity.client.ability_entities.door_pathway.book.ApprenticeBookModel;
import de.jakob.lotm.entity.client.ability_entities.wheel_of_fortune_pathway.misfortune_words.MisfortuneWordsModel;
import de.jakob.lotm.entity.client.fire_raven.FireRavenModel;
import de.jakob.lotm.entity.client.spirits.abscessed_hand.AbscessedHandModel;
import de.jakob.lotm.entity.client.spirits.asmann.AsmannModel;
import de.jakob.lotm.entity.client.spirits.bizarro_bane.SpiritBizarroBaneModel;
import de.jakob.lotm.entity.client.spirits.blue_wizard.SpiritBlueWizardModel;
import de.jakob.lotm.entity.client.spirits.bubbles.SpiritBubblesModel;
import de.jakob.lotm.entity.client.spirits.dervish.SpiritDervishModel;
import de.jakob.lotm.entity.client.spirits.ghost.SpiritGhostModel;
import de.jakob.lotm.entity.client.spirits.grim_reaper.GrimReaperModel;
import de.jakob.lotm.entity.client.spirits.knowledge_demon.KnowledgeDemonModel;
import de.jakob.lotm.entity.client.spirits.malmouth.SpiritMalmouthModel;
import de.jakob.lotm.entity.client.spirits.spirit_bane.SpiritBaneModel;
import de.jakob.lotm.entity.client.spirits.translucent_wizard.SpiritTranslucentWizardModel;
import de.jakob.lotm.entity.client.stone_golem.StoneGolemModel;
import de.jakob.lotm.entity.custom.*;
import de.jakob.lotm.entity.custom.ability_entities.ControlBodyDouble;
import de.jakob.lotm.entity.custom.ability_entities.darkness_pathway.NightmareBodyEntity;
import de.jakob.lotm.entity.custom.ability_entities.twilight_giant.SilverRapierEntity;
import de.jakob.lotm.entity.custom.ability_entities.door_pathway.BlinkAfterimageEntity;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.SubconsciousProjectionEntity;
import de.jakob.lotm.entity.custom.boss.AdamEntity;
import de.jakob.lotm.entity.custom.boss.SasrirEntity;
import de.jakob.lotm.entity.custom.npc.ForsWallEntity;
import de.jakob.lotm.entity.custom.spirits.*;
import de.jakob.lotm.entity.custom.forsaken_land.*;
import de.jakob.lotm.entity.client.forsaken_land.*;
import net.minecraft.world.entity.monster.Monster;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.item.models.HolyArmour;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import de.jakob.lotm.network.packets.toClient.SyncSharedAbilitiesDataPacket;
import de.jakob.lotm.rendering.black_emperor.EmperorCrownLayer;
import de.jakob.lotm.rendering.models.door.DoorHighMythicalCreatureModel;
import de.jakob.lotm.rendering.models.justiciar.JusticiarMythicalCreatureModel;
import de.jakob.lotm.rendering.models.mother.MotherMythicalCreatureModel;
import de.jakob.lotm.rendering.models.red_priest.RedPriestMythicalCreatureModel;
import de.jakob.lotm.util.helper.CohortUtil;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.TeamUtils;
import de.jakob.lotm.rendering.models.door.DoorMythicalCreatureModel;
import de.jakob.lotm.rendering.models.tyrant.TyrantMythicalCreatureModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import de.jakob.lotm.beyonders.abilities.tyrant.LightningStormAbility;
import net.neoforged.neoforge.event.level.LevelEvent;
import de.jakob.lotm.beyonders.abilities.paragon.handler.BodyModificationConsent;
import de.jakob.lotm.beyonders.permanentWounds.WoundCommand;
import de.jakob.lotm.entity.custom.creatures.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class ModEvents {

    public static final Map<UUID, Integer> leoderoUsesLeft = new ConcurrentHashMap<>();
    private static final LightningStormAbility LIGHTNING_STORM = new LightningStormAbility("lightning_storm_leodero");

    @SubscribeEvent
    public static void onWorldLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            BeyonderData.initBeyonderMap(serverLevel);
        }
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(FlamingSpearProjectileModel.LAYER_LOCATION, FlamingSpearProjectileModel::createBodyLayer);
        event.registerLayerDefinition(FirePlateModel.LAYER_LOCATION, FirePlateModel::createBodyLayer);
        event.registerLayerDefinition(UnshadowedSpearProjectileModel.LAYER_LOCATION, UnshadowedSpearProjectileModel::createBodyLayer);
        event.registerLayerDefinition(FireballModel.LAYER_LOCATION, FireballModel::createBodyLayer);
        event.registerLayerDefinition(WindBladeModel.LAYER_LOCATION, WindBladeModel::createBodyLayer);
        event.registerLayerDefinition(ApprenticeDoorModel.LAYER_LOCATION, ApprenticeDoorModel::createBodyLayer);
        event.registerLayerDefinition(TravelersDoorModel.LAYER_LOCATION, TravelersDoorModel::createBodyLayer);
        event.registerLayerDefinition(ApprenticeBookModel.LAYER_LOCATION, ApprenticeBookModel::createBodyLayer);
        event.registerLayerDefinition(PaperDaggerProjectileModel.LAYER_LOCATION, PaperDaggerProjectileModel::createBodyLayer);
        event.registerLayerDefinition(FireRavenModel.LAYER_LOCATION, FireRavenModel::createBodyLayer);
        event.registerLayerDefinition(FrostSpearProjectileModel.LAYER_LOCATION, FrostSpearProjectileModel::createBodyLayer);
        event.registerLayerDefinition(TsunamiModel.LAYER_LOCATION, TsunamiModel::createBodyLayer);
        event.registerLayerDefinition(TornadoModel.LAYER_LOCATION, TornadoModel::createBodyLayer);
        event.registerLayerDefinition(ExileDoorsModel.LAYER_LOCATION, ExileDoorsModel::createBodyLayer);
        event.registerLayerDefinition(WarBannerModel.LAYER_LOCATION, WarBannerModel::createBodyLayer);
        event.registerLayerDefinition(MeteorModel.LAYER_LOCATION, MeteorModel::createBodyLayer);
        event.registerLayerDefinition(JudgmentSwordModel.LAYER_LOCATION, JudgmentSwordModel::createBodyLayer);
        event.registerLayerDefinition(JusticeSwordModel.LAYER_LOCATION, JusticeSwordModel::createBodyLayer);
        event.registerLayerDefinition(SpearOfLightProjectileModel.LAYER_LOCATION, SpearOfLightProjectileModel::createBodyLayer);
        event.registerLayerDefinition(VolcanoModel.LAYER_LOCATION, VolcanoModel::createBodyLayer);
        event.registerLayerDefinition(SpearOfDestructionProjectileModel.LAYER_LOCATION, SpearOfDestructionProjectileModel::createBodyLayer);
        event.registerLayerDefinition(HighSequenceDoorsModel.LAYER_LOCATION, HighSequenceDoorsModel::createBodyLayer);
        event.registerLayerDefinition(MisfortuneWordsModel.LAYER_LOCATION, MisfortuneWordsModel::createBodyLayer);
        event.registerLayerDefinition(BloomingAreaModel.LAYER_LOCATION, BloomingAreaModel::createBodyLayer);
        event.registerLayerDefinition(DesolateAreaModel.LAYER_LOCATION, DesolateAreaModel::createBodyLayer);
        event.registerLayerDefinition(TradeIndicatorModel.LAYER_LOCATION, TradeIndicatorModel::createBodyLayer);
        event.registerLayerDefinition(CycleOfFateModel.LAYER_LOCATION, CycleOfFateModel::createBodyLayer);
        event.registerLayerDefinition(UnderworldGateModel.LAYER_LOCATION, UnderworldGateModel::createBodyLayer);
        event.registerLayerDefinition(MurlocModel.LAYER_LOCATION, MurlocModel::createBodyLayer);
        event.registerLayerDefinition(RabbitOfKnowledgeModel.LAYER_LOCATION, RabbitOfKnowledgeModel::createBodyLayer);
        event.registerLayerDefinition(BloodCloneModel.LAYER, BloodCloneModel::createBodyLayer);


        // Spirits
        event.registerLayerDefinition(SpiritDervishModel.LAYER_LOCATION, SpiritDervishModel::createBodyLayer);
        event.registerLayerDefinition(SpiritBubblesModel.LAYER_LOCATION, SpiritBubblesModel::createBodyLayer);
        event.registerLayerDefinition(SpiritBlueWizardModel.LAYER_LOCATION, SpiritBlueWizardModel::createBodyLayer);
        event.registerLayerDefinition(SpiritTranslucentWizardModel.LAYER_LOCATION, SpiritTranslucentWizardModel::createBodyLayer);
        event.registerLayerDefinition(SpiritGhostModel.LAYER_LOCATION, SpiritGhostModel::createBodyLayer);
        event.registerLayerDefinition(SpiritBizarroBaneModel.LAYER_LOCATION, SpiritBizarroBaneModel::createBodyLayer);
        event.registerLayerDefinition(SpiritBaneModel.LAYER_LOCATION, SpiritBaneModel::createBodyLayer);
        event.registerLayerDefinition(SpiritMalmouthModel.LAYER_LOCATION, SpiritMalmouthModel::createBodyLayer);
        event.registerLayerDefinition(AbscessedHandModel.LAYER_LOCATION, AbscessedHandModel::createBodyLayer);
        event.registerLayerDefinition(GrimReaperModel.LAYER_LOCATION, GrimReaperModel::createBodyLayer);
        event.registerLayerDefinition(AsmannModel.LAYER_LOCATION, AsmannModel::createBodyLayer);
        event.registerLayerDefinition(KnowledgeDemonModel.LAYER_LOCATION, KnowledgeDemonModel::createBodyLayer);
        event.registerLayerDefinition(StoneGolemModel.LAYER_LOCATION, StoneGolemModel::createBodyLayer);
        event.registerLayerDefinition(ShadowLurkerModel.LAYER_LOCATION, ShadowLurkerModel::createBodyLayer);
        event.registerLayerDefinition(DegenerateModel.LAYER_LOCATION, DegenerateModel::createBodyLayer);
        event.registerLayerDefinition(DegeneratedBeastModel.LAYER_LOCATION, DegeneratedBeastModel::createBodyLayer);
        event.registerLayerDefinition(StormRemnantModel.LAYER_LOCATION, StormRemnantModel::createBodyLayer);
        event.registerLayerDefinition(BlackHuntingGiantLizardModel.LAYER_LOCATION, BlackHuntingGiantLizardModel::createBodyLayer);
        event.registerLayerDefinition(SwampGiantModel.LAYER_LOCATION, SwampGiantModel::createBodyLayer);
        event.registerLayerDefinition(MonsterBirdModel.LAYER_LOCATION, MonsterBirdModel::createBodyLayer);
        event.registerLayerDefinition(HeadlessBrideModel.LAYER_LOCATION, HeadlessBrideModel::createBodyLayer);

        for (String id : de.jakob.lotm.entity.custom.animated.BbMobs.MODEL_IDS) {
            event.registerLayerDefinition(de.jakob.lotm.entity.client.animated.BbModelData.layerLocation(id),
                    de.jakob.lotm.entity.client.animated.BbModelData.layerSupplier(id));
        }

        // Mythical Creature Forms
        event.registerLayerDefinition(TyrantMythicalCreatureModel.LAYER_LOCATION, TyrantMythicalCreatureModel::createBodyLayer);
        event.registerLayerDefinition(DoorMythicalCreatureModel.LAYER_LOCATION, DoorMythicalCreatureModel::createBodyLayer);
        event.registerLayerDefinition(RedPriestMythicalCreatureModel.LAYER_LOCATION, RedPriestMythicalCreatureModel::createBodyLayer);
        event.registerLayerDefinition(DoorHighMythicalCreatureModel.LAYER_LOCATION, DoorHighMythicalCreatureModel::createBodyLayer);
        event.registerLayerDefinition(MotherMythicalCreatureModel.LAYER_LOCATION, MotherMythicalCreatureModel::createBodyLayer);
        event.registerLayerDefinition(JusticiarMythicalCreatureModel.LAYER_LOCATION, JusticiarMythicalCreatureModel::createBodyLayer);

        event.registerLayerDefinition(HolyArmour.LAYER_LOCATION, HolyArmour::createBodyLayer);
        event.registerLayerDefinition(EmperorCrownLayer.LAYER, EmperorCrownLayer::createLayer);
    }

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.LAVOS_SQUID.get(), LavosSquidEntity.createAttributes().build());
        event.put(ModEntities.BLOOD_CLONE.get(), LivingEntity.createLivingAttributes().build());
        event.put(ModEntities.HORNACIS_GOAT.get(), HornacisGoatEntity.createAttributes().build());
        event.put(ModEntities.FACELESS_HUNTER.get(), FacelessHunterEntity.createAttributes().build());
        event.put(ModEntities.SPIRIT_WORLD_PLUNDERER.get(), SpiritWorldPlundererEntity.createAttributes().build());
        event.put(ModEntities.MANHAL_FISH.get(), ManhalFishEntity.createAttributes().build());
        event.put(ModEntities.RAINBOW_SALAMANDER.get(), RainbowSalamanderEntity.createAttributes().build());
        event.put(ModEntities.ELDER_TREE.get(), ElderTreeEntity.createAttributes().build());
        event.put(ModEntities.MIRROR_DRAGON.get(), MirrorDragonEntity.createAttributes().build());
        event.put(ModEntities.DREAM_CATCHER.get(), DreamCatcherEntity.createAttributes().build());
        event.put(ModEntities.TREE_MENTOR.get(), TreeMentorEntity.createAttributes().build());
        event.put(ModEntities.BLACK_MOSQUITO.get(), BlackMosquitoEntity.createAttributes().build());
        event.put(ModEntities.SPHINX.get(), SphinxEntity.createAttributes().build());
        event.put(ModEntities.LIONMAN.get(), LionmanEntity.createAttributes().build());
        event.put(ModEntities.BEWITCHING_SWARM.get(), BewitchingSwarmEntity.createAttributes().build());
        event.put(ModEntities.CRYSTAL_THREADWORM.get(), CrystalThreadwormEntity.createAttributes().build());
        event.put(ModEntities.DREAM_MOUSE.get(), DreamMouseEntity.createAttributes().build());
        event.put(ModEntities.SOUL_SNATCHER.get(), SoulSnatcherEntity.createAttributes().build());
        event.put(ModEntities.PUPPET_INSECT.get(), PuppetInsectEntity.createAttributes().build());
        event.put(ModEntities.SPIRIT_EATER.get(), SpiritEaterEntity.createAttributes().build());
        event.put(ModEntities.SHADOWLESS_DEMONIC_WOLF.get(), ShadowlessDemonicWolfEntity.createAttributes().build());
        event.put(ModEntities.SISKUN_DEMON_WORM.get(), SiskunDemonWormEntity.createAttributes().build());
        event.put(ModEntities.GOLDEN_PHOENIX.get(), GoldenPhoenixEntity.createAttributes().build());
        event.put(ModEntities.FIRE_RAVEN.get(), FireRavenEntity.createAttributes().build());
        event.put(ModEntities.SILVER_RAPIER.get(), SilverRapierEntity.createAttributes().build());
        event.put(ModEntities.BEYONDER_NPC.get(), BeyonderNPCEntity.createAttributes().build());
        event.put(ModEntities.FACTION_NPC.get(), BeyonderNPCEntity.createAttributes().build());
        event.put(ModEntities.TRADER_NPC.get(), BeyonderNPCEntity.createAttributes().build());
        event.put(ModEntities.FORS_WALL.get(), ForsWallEntity.createAttributes().build());
        event.put(ModEntities.SASRIR.get(), SasrirEntity.createAttributes().build());
        event.put(ModEntities.ADAM.get(), AdamEntity.createAttributes().build());
        event.put(ModEntities.AVATAR.get(), AvatarEntity.createAttributes().build());
        event.put(ModEntities.PARASITE_AVATAR.get(), de.jakob.lotm.entity.custom.ParasiteAvatarEntity.createAttributes().build());
        event.put(ModEntities.BLINK_AFTERIMAGE.get(), BlinkAfterimageEntity.createAttributes().build());
        event.put(ModEntities.DAMAGE_TRACKER.get(), DamageTrackerEntity.createAttributes().build());
        event.put(ModEntities.CONTROL_BODY_DOUBLE.get(), ControlBodyDouble.createAttributes().build());
        event.put(ModEntities.NIGHTMARE_BODY.get(), NightmareBodyEntity.createAttributes().build());
        event.put(ModEntities.SUBCONSCIOUS_PROJECTION.get(), SubconsciousProjectionEntity.createAttributes().build());
        event.put(ModEntities.DEMONESS_SNAKE.get(), DemonessSnakeEntity.createAttributes().build());
        event.put(ModEntities.MURLOC.get(), MurlocEntity.createAttributes().build());
        event.put(ModEntities.RABBIT_OF_KNOWLEDGE.get(), RabbitOfKnowledgeEntity.createAttributes().build());

        event.put(ModEntities.SPIRIT_DERVISH_ENTITY.get(), SpiritDervishEntity.createAttributes().build());
        event.put(ModEntities.SPIRIT_BLUE_WIZARD.get(), SpiritBlueWizardEntity.createAttributes().build());
        event.put(ModEntities.SPIRIT_BUBBLES_ENTITY.get(), SpiritBubblesEntity.createAttributes().build());
        event.put(ModEntities.SPIRIT_TRANSLUCENT_WIZARD.get(), SpiritTranslucentWizardEntity.createAttributes().build());
        event.put(ModEntities.SPIRIT_GHOST.get(), SpiritGhostEntity.createAttributes().build());
        event.put(ModEntities.SPIRIT_BIZARRO_BANE.get(), SpiritBizarroBaneEntity.createAttributes().build());
        event.put(ModEntities.SPIRIT_BANE.get(), SpiritBaneEntity.createAttributes().build());
        event.put(ModEntities.SPIRIT_MALMOUTH.get(), SpiritMalmouthEntity.createAttributes().build());
        event.put(ModEntities.ABSCESSED_HAND.get(), AbscessedHandEntity.createAttributes().build());
        event.put(ModEntities.GRIM_REAPER.get(), SpiritGrimReaperEntity.createAttributes().build());
        event.put(ModEntities.ASMANN.get(), AsmannEntity.createAttributes().build());
        event.put(ModEntities.MIRROR_SELF.get(), de.jakob.lotm.entity.custom.MirrorSelfEntity.createAttributes().build());
        event.put(ModEntities.KNOWLEDGE_DEMON.get(), KnowledgeDemonEntity.createAttributes().build());
        event.put(ModEntities.STONE_GOLEM.get(), StoneGolemEntity.createAttributes().build());
        event.put(ModEntities.HEADLESS_BRIDE.get(), HeadlessBrideEntity.createAttributes().build());

        event.put(ModEntities.SHADOW_LURKER.get(), ShadowLurkerEntity.createAttributes().build());
        event.put(ModEntities.DEGENERATE.get(), DegenerateEntity.createAttributes().build());
        event.put(ModEntities.DEGENERATED_BEAST.get(), DegeneratedBeastEntity.createAttributes().build());
        event.put(ModEntities.SIX_WINGED_GARGOYLE.get(), SixWingedGargoyleEntity.createAttributes().build());
        event.put(ModEntities.STORM_REMNANT.get(), StormRemnantEntity.createAttributes().build());
        event.put(ModEntities.ANCIENT_WRAITH.get(), AncientWraithEntity.createAttributes().build());
        event.put(ModEntities.BLACK_HUNTING_GIANT_LIZARD.get(), BlackHuntingGiantLizardEntity.createAttributes().build());
        event.put(ModEntities.SWAMP_GIANT.get(), SwampGiantEntity.createAttributes().build());
        event.put(ModEntities.MONSTER_BIRD.get(), MonsterBirdEntity.createAttributes().build());
        event.put(ModEntities.DEEP_SEA_NAGA.get(), DeepSeaNagaEntity.createAttributes().build());
        de.jakob.lotm.entity.custom.animated.BbMobs.registerAttributes(event);
    }

    @SubscribeEvent
    public static void registerExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
                               @Override
                               public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                                             EquipmentSlot slot, HumanoidModel<?> original) {
                                   return new HolyArmour(
                                           ClientHandler.getMinecraftInstance().getEntityModels().bakeLayer(HolyArmour.LAYER_LOCATION));
                               }
                           }, ModItems.HOLY_HELMET.get(), ModItems.HOLY_CHESTPLATE.get(),
                ModItems.HOLY_LEGGINGS.get(), ModItems.HOLY_BOOTS.get());
    }

    @SubscribeEvent
    public static void onRegisterSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(
                ModEntities.LAVOS_SQUID.get(),
                SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkWaterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.HORNACIS_GOAT.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkNeutralSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.FACELESS_HUNTER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkHostileSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.SPIRIT_WORLD_PLUNDERER.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkHostileSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.MANHAL_FISH.get(),
                SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkWaterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.RAINBOW_SALAMANDER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkNeutralSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.ELDER_TREE.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkNeutralSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.MIRROR_DRAGON.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkHostileSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.DREAM_CATCHER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkHostileSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.TREE_MENTOR.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkNeutralSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.BLACK_MOSQUITO.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkHostileSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.SPHINX.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkNeutralSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.LIONMAN.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkHostileSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.BEWITCHING_SWARM.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkHostileSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.CRYSTAL_THREADWORM.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkHostileSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.DREAM_MOUSE.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkHostileSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.SOUL_SNATCHER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkHostileSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.PUPPET_INSECT.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkHostileSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.SPIRIT_EATER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkHostileSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.SHADOWLESS_DEMONIC_WOLF.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkHostileSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.SISKUN_DEMON_WORM.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkHostileSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.GOLDEN_PHOENIX.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderCreatureEntity::checkNeutralSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.BEYONDER_NPC.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeyonderNPCEntity::canSpawn,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.SPIRIT_DERVISH_ENTITY.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.SPIRIT_BUBBLES_ENTITY.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.SPIRIT_BLUE_WIZARD.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.SPIRIT_TRANSLUCENT_WIZARD.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.SPIRIT_GHOST.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.SPIRIT_BIZARRO_BANE.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.SPIRIT_BANE.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.SPIRIT_MALMOUTH.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.ABSCESSED_HAND.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.MURLOC.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.OCEAN_FLOOR,
                Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.RABBIT_OF_KNOWLEDGE.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.GRIM_REAPER.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.ASMANN.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.OCEAN_FLOOR,
                AsmannEntity::checkAsmannSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.KNOWLEDGE_DEMON.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.STONE_GOLEM.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                StoneGolemEntity::checkStoneGolemSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.HEADLESS_BRIDE.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );

        // Forsaken Land of the Gods: everything crawls out of the darkness
        event.register(ModEntities.SHADOW_LURKER.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.DEGENERATE.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.DEGENERATED_BEAST.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.SIX_WINGED_GARGOYLE.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.STORM_REMNANT.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, StormRemnantEntity::checkStormSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.ANCIENT_WRAITH.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.BLACK_HUNTING_GIANT_LIZARD.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.SWAMP_GIANT.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.MONSTER_BIRD.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.DEEP_SEA_NAGA.get(), SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.OCEAN_FLOOR, DeepSeaNagaEntity::checkNagaSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        de.jakob.lotm.entity.custom.animated.BbMobs.registerSpawnPlacements(event);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        BeyonderCommand.register(event.getDispatcher());
        de.jakob.lotm.beyonders.rituals.RitualBookCommand.register(event.getDispatcher());
        SpawnBeyonderSpawnerCommand.register(event.getDispatcher());
        LuckCheckCommand.register(event.getDispatcher());
        EnablePlayerAbilitiesCommand.register(event.getDispatcher());
        SanityCommand.register(event.getDispatcher());
        KnowledgeCommand.register(event.getDispatcher());
        AgeCommand.register(event.getDispatcher());
        DigestionCommand.register(event.getDispatcher());
        ActingCommand.register(event.getDispatcher());
        de.jakob.lotm.command.AscensionPreviewCommand.register(event.getDispatcher());
        de.jakob.lotm.command.ApotheosisPreviewCommand.register(event.getDispatcher());
        SpawnBeyonderCommand.register(event.getDispatcher());
        QuestCommand.register(event.getDispatcher());
        BeyonderMapCommand.register(event.getDispatcher());
        ResetCooldownsCommand.register(event.getDispatcher());
        DisableAbilityCommand.register(event.getDispatcher());
        EnableAbilityCommand.register(event.getDispatcher());
        CharacteristicsStackCommand.register(event.getDispatcher());
        TeamCommand.register(event.getDispatcher());
        TeamInviteResponseCommand.register(event.getDispatcher());
        KillCountCommand.register(event.getDispatcher());
        FactionCommand.register(event.getDispatcher());
        UniquenessCommand.register(event.getDispatcher());
        SefirotCommand.register(event.getDispatcher());
        ResetCapCommand.register(event.getDispatcher());
        CombustCommand.register(event.getDispatcher());
        MythicalCreatureResetCommand.register(event.getDispatcher());
        PassCharacteristicCommand.register(event.getDispatcher());
        AllyCommand.register(event.getDispatcher());
        OpenPathwaySelectionCommand.register(event.getDispatcher());
        CopiedAbilitiesCommand.register(event.getDispatcher());
        KnowledgeWhiteTowerCommand.register(event.getDispatcher());
        ArtifactCommand.register(event.getDispatcher(), event.getBuildContext());
        BodyModificationConsent.register(event.getDispatcher());
        WoundCommand.register(event.getDispatcher());
        ProxyAbility.registerCommands(event.getDispatcher());
        ServantsAbility.registerCommands(event.getDispatcher());
        VfxCommand.register(event.getDispatcher());
        CutsceneCommand.register(event.getDispatcher());
        ResetPlayerShapeCommand.register(event.getDispatcher());
        event.getDispatcher().register(
                Commands.literal("accept_sefirot_invite")
                            .executes(ctx -> {
                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                SefirahHandler.acceptInvite(player);
                                return 1;
                            })
        );
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        MinecraftServer server = player.getServer();
        if (server == null) return;

        // Sync uniqueness data on login
        PacketHandler.syncUniquenessToPlayer(player);

        ControllingUtils.handleRejoin(player);

        de.jakob.lotm.beyonders.abilities.red_priest.ChainOfCommandAbility.onLogin(player);
        TeamUtils.pruneContributions(player);
        TeamComponent team = TeamUtils.get(player);
        String self = player.getStringUUID();

        if (team.isInTeam()) {
            ServerPlayer leader = server.getPlayerList().getPlayer(java.util.UUID.fromString(team.leaderUUID()));
            if (leader == null) return;
            if (!TeamUtils.get(leader).hasMember(self)) {
                player.setData(ModAttachments.TEAM_COMPONENT.get(), new TeamComponent());
                PacketHandler.sendToPlayer(player, new SyncSharedAbilitiesDataPacket(
                        "", new ArrayList<>(), new ArrayList<>(), new HashMap<>(), 0, 0));
            } else {
                TeamUtils.syncToTeam(leader);
            }
            return;
        }

        if (team.hasMembers()) {
            TeamComponent current = team;
            for (String memberUUID : new ArrayList<>(team.memberUUIDs())) {
                ServerPlayer member = server.getPlayerList().getPlayer(java.util.UUID.fromString(memberUUID));
                if (member != null && !self.equals(TeamUtils.get(member).leaderUUID())) {
                    current = current.removeMember(memberUUID);
                }
            }
            if (current != team) player.setData(ModAttachments.TEAM_COMPONENT.get(), current);
            TeamUtils.syncToTeam(player);
        }

        TeamComponent leaderTeam = TeamUtils.get(player);
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other == player) continue;
            TeamComponent otherTeam = TeamUtils.get(other);
            if (self.equals(otherTeam.leaderUUID()) && !leaderTeam.hasMember(other.getStringUUID())) {
                other.setData(ModAttachments.TEAM_COMPONENT.get(), new TeamComponent());
                PacketHandler.sendToPlayer(other, new SyncSharedAbilitiesDataPacket(
                        "", new ArrayList<>(), new ArrayList<>(), new HashMap<>(), 0, 0));
            }
        }
    }

    // --- WTF, why? That is way too op
/*    @SubscribeEvent
    public static void onServerChat(ServerChatEvent event) {
        if (!event.getMessage().getString().equalsIgnoreCase("LEODERO!")) return;

        ServerPlayer player = event.getPlayer();
        UUID uuid = player.getUUID();

        int usesLeft = leoderoUsesLeft.getOrDefault(uuid, 1);
        if (usesLeft <= 0) return;

        leoderoUsesLeft.put(uuid, usesLeft - 1);

        if (player.level() instanceof ServerLevel serverLevel) {
            net.minecraft.world.entity.decoration.ArmorStand dummy = new net.minecraft.world.entity.decoration.ArmorStand(serverLevel, player.getX(), player.getY(), player.getZ());
            dummy.setYRot(player.getYRot());
            dummy.setXRot(player.getXRot());
            serverLevel.addFreshEntity(dummy);
            ServerScheduler.scheduleDelayed(0, () -> {
                LIGHTNING_STORM.onAbilityUse(serverLevel, dummy);
                dummy.discard();
            }, serverLevel);

        }
    }*/
}
