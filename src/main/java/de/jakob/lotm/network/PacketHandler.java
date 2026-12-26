package de.jakob.lotm.network;

import de.jakob.lotm.network.packets.toServer.PathwayAuthorityActionPacket;
import de.jakob.lotm.network.packets.toClient.OpenPathwayAuthorityScreenPacket;
import de.jakob.lotm.network.packets.toClient.PathwayAuthoritySyncPacket;
import de.jakob.lotm.network.packets.toClient.OpenMirrorViewScreenPacket;
import de.jakob.lotm.network.packets.toClient.OpenSchematicScreenPacket;
import de.jakob.lotm.network.packets.toServer.SchematicActionPacket;
import de.jakob.lotm.network.packets.toServer.MirrorViewSelectedPacket;
import de.jakob.lotm.network.packets.toClient.RigidLockPacket;
import de.jakob.lotm.network.packets.toClient.CharmPullPacket;
import de.jakob.lotm.network.packets.toServer.RenameArtifactDesignPacket;
import de.jakob.lotm.network.packets.toClient.OpenArtifactDesignNamePacket;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.abyss.evil.CourtNetwork;
import de.jakob.lotm.network.packets.toServer.CreateContractPayload;
import de.jakob.lotm.network.packets.toClient.*;
import de.jakob.lotm.network.packets.toServer.*;
import de.jakob.lotm.beyonders.abilities.twilight_giant.ProxyAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import de.jakob.lotm.network.packets.toClient.SyncWoundsGamerulePacket;
import de.jakob.lotm.network.packets.toClient.OpenWoundInspectionPacket;

public class PacketHandler {

    private static final String PROTOCOL_VERSION = "1";

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        final var registrar = event.registrar(LOTMCraft.MOD_ID)
                .versioned(PROTOCOL_VERSION);

        registerServerPackets(registrar);

        registerClientPackets(registrar);

        DangerPremonitionPacket.register(registrar);
    }

    private static void registerClientPackets(PayloadRegistrar registrar) {
        registrar.playToClient(
                SyncCosmeticsPacket.TYPE,
                SyncCosmeticsPacket.STREAM_CODEC,
                SyncCosmeticsPacket::handle);
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.hermit.HermitPryPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.hermit.HermitPryPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.hermit.HermitPryPacket::handle);
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.hermit.HermitScenePacket.TYPE,
                de.jakob.lotm.network.packets.toClient.hermit.HermitScenePacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.hermit.HermitScenePacket::handle);
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.hermit.HermitSightPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.hermit.HermitSightPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.hermit.HermitSightPacket::handle);
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket::handle
        );
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.DemonessStatusPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.DemonessStatusPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.DemonessStatusPacket::handle);
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.EarthquakePacket.TYPE,
                de.jakob.lotm.network.packets.toClient.EarthquakePacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.EarthquakePacket::handle);
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.OpenPlagueCreatorPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.OpenPlagueCreatorPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.OpenPlagueCreatorPacket::handle);
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.SyncCustomPlaguesPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.SyncCustomPlaguesPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.SyncCustomPlaguesPacket::handle);

        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.DeathTrialPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.DeathTrialPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.DeathTrialPacket::handle);

        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.AscensionVisualPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.AscensionVisualPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.AscensionVisualPacket::handle);

        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.CommandMenuDataPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.CommandMenuDataPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.CommandMenuDataPacket::handle);

        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.SyncRitualRecipesPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.SyncRitualRecipesPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.SyncRitualRecipesPacket::handle
        );

        registrar.playToClient(
                SyncSealPayload.TYPE,
                SyncSealPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    de.jakob.lotm.network.packets.handlers.ClientHandler.handleSealSync(payload);
                })
        );
        registrar.playToClient(
                ObservationTracesPacket.TYPE,
                ObservationTracesPacket.STREAM_CODEC,
                ObservationTracesPacket::handle
        );
        registrar.playToClient(
                DeductionCardPacket.TYPE,
                DeductionCardPacket.STREAM_CODEC,
                DeductionCardPacket::handle
        );
        registrar.playToClient(
                ReconstructionPacket.TYPE,
                ReconstructionPacket.STREAM_CODEC,
                ReconstructionPacket::handle
        );
        registrar.playToClient(
                ReconstructionFramesPacket.TYPE,
                ReconstructionFramesPacket.STREAM_CODEC,
                ReconstructionFramesPacket::handle
        );
        registrar.playToClient(
                OpenReconstructionPacket.TYPE,
                OpenReconstructionPacket.STREAM_CODEC,
                OpenReconstructionPacket::handle
        );
        registrar.playToServer(
                ReconstructionStartPacket.TYPE,
                ReconstructionStartPacket.STREAM_CODEC,
                ReconstructionStartPacket::handle
        );
        registrar.playToServer(
                ReconstructionAimPacket.TYPE,
                ReconstructionAimPacket.STREAM_CODEC,
                ReconstructionAimPacket::handle
        );
        registrar.playToClient(
                OpenImitationPacket.TYPE,
                OpenImitationPacket.STREAM_CODEC,
                OpenImitationPacket::handle
        );
        registrar.playToServer(
                ImitationTogglePacket.TYPE,
                ImitationTogglePacket.STREAM_CODEC,
                ImitationTogglePacket::handle
        );
        registrar.playToClient(
                OpenGrimoirePacket.TYPE,
                OpenGrimoirePacket.STREAM_CODEC,
                OpenGrimoirePacket::handle
        );
        registrar.playToServer(
                GrimoireActionPacket.TYPE,
                GrimoireActionPacket.STREAM_CODEC,
                GrimoireActionPacket::handle
        );
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.HangedManSensePayload.TYPE,
                de.jakob.lotm.network.packets.toClient.HangedManSensePayload.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.HangedManSensePayload::handle
        );
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.OpenFlockPayload.TYPE,
                de.jakob.lotm.network.packets.toClient.OpenFlockPayload.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.OpenFlockPayload::handle
        );
        registrar.playToServer(
                de.jakob.lotm.network.packets.toServer.FlockActionPayload.TYPE,
                de.jakob.lotm.network.packets.toServer.FlockActionPayload.STREAM_CODEC,
                de.jakob.lotm.network.packets.toServer.FlockActionPayload::handle
        );

        registrar.playToClient(
                de.jakob.lotm.addons.church.ChurchMembersPacket.TYPE,
                de.jakob.lotm.addons.church.ChurchMembersPacket.STREAM_CODEC,
                de.jakob.lotm.addons.church.ChurchMembersPacket::handle
        );

        registrar.playToClient(
                de.jakob.lotm.addons.church.OpenChurchPacket.TYPE,
                de.jakob.lotm.addons.church.OpenChurchPacket.STREAM_CODEC,
                de.jakob.lotm.addons.church.OpenChurchPacket::handle
        );

        registrar.playToClient(
                de.jakob.lotm.addons.subconscious.DreamMindPacket.TYPE,
                de.jakob.lotm.addons.subconscious.DreamMindPacket.STREAM_CODEC,
                de.jakob.lotm.addons.subconscious.DreamMindPacket::handle
        );

        registrar.playToClient(
                de.jakob.lotm.addons.rituals.DisguiseCitizenWindowPacket.TYPE,
                de.jakob.lotm.addons.rituals.DisguiseCitizenWindowPacket.STREAM_CODEC,
                de.jakob.lotm.addons.rituals.DisguiseCitizenWindowPacket::handle
        );

        registrar.playToClient(
                de.jakob.lotm.addons.rituals.DisguiseSyncPacket.TYPE,
                de.jakob.lotm.addons.rituals.DisguiseSyncPacket.STREAM_CODEC,
                de.jakob.lotm.addons.rituals.DisguiseSyncPacket::handle
        );

        registrar.playToClient(
                de.jakob.lotm.beyonders.abilities.door.passives.SpiritCoordinatesPacket.TYPE,
                de.jakob.lotm.beyonders.abilities.door.passives.SpiritCoordinatesPacket.STREAM_CODEC,
                de.jakob.lotm.beyonders.abilities.door.passives.SpiritCoordinatesPacket::handle
        );

        registrar.playToClient(
                de.jakob.lotm.addons.colonies.MarionetteSkinPacket.TYPE,
                de.jakob.lotm.addons.colonies.MarionetteSkinPacket.STREAM_CODEC,
                de.jakob.lotm.addons.colonies.MarionetteSkinPacket::handle
        );

        registrar.playToClient(
                de.jakob.lotm.network.packets.error.ErrorSyncPacket.TYPE,
                de.jakob.lotm.network.packets.error.ErrorSyncPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.error.ErrorSyncPacket::handle
        );

        registrar.playToClient(
                BloodSovereignClient.SyncBlood.TYPE,
                BloodSovereignClient.SyncBlood.STREAM_CODEC,
                BloodSovereignClient.SyncBlood::handle
        );

        registrar.playToClient(
                CameraShakePacket.TYPE,
                CameraShakePacket.STREAM_CODEC,
                CameraShakePacket::handle
        );
        registrar.playToClient(
                AbilityFeedPacket.TYPE,
                AbilityFeedPacket.STREAM_CODEC,
                AbilityFeedPacket::handle
        );
        registrar.playToClient(
                AbilityStatusPacket.TYPE,
                AbilityStatusPacket.STREAM_CODEC,
                AbilityStatusPacket::handle
        );

        registrar.playToClient(
                HoldCastProgressPacket.TYPE,
                HoldCastProgressPacket.STREAM_CODEC,
                HoldCastProgressPacket::handle
        );

        registrar.playToClient(
                SyncDimensionSightPacket.TYPE,
                SyncDimensionSightPacket.STREAM_CODEC,
                SyncDimensionSightPacket::handle
        );

        registrar.playToClient(
                SyncBeyonderDataPacket.TYPE,
                SyncBeyonderDataPacket.STREAM_CODEC,
                SyncBeyonderDataPacket::handle
        );

        registrar.playToClient(
                RecognitionSyncPacket.TYPE,
                RecognitionSyncPacket.STREAM_CODEC,
                RecognitionSyncPacket::handle
        );

        registrar.playToClient(
                EyeOfOrderGlowPacket.TYPE,
                EyeOfOrderGlowPacket.STREAM_CODEC,
                EyeOfOrderGlowPacket::handle
        );


        registrar.playToClient(
                CancelPhotonEntityEffectPacket.TYPE,
                CancelPhotonEntityEffectPacket.STREAM_CODEC,
                CancelPhotonEntityEffectPacket::handle
        );

        registrar.playToClient(
                CancelPhotonBlockEffectPacket.TYPE,
                CancelPhotonBlockEffectPacket.STREAM_CODEC,
                CancelPhotonBlockEffectPacket::handle
        );

        registrar.playToClient(
                PlayCancellablePhotonBlockEffectPacket.TYPE,
                PlayCancellablePhotonBlockEffectPacket.STREAM_CODEC,
                PlayCancellablePhotonBlockEffectPacket::handle
        );
        registrar.playToClient(
                PlayTintedPhotonEffectPacket.TYPE,
                PlayTintedPhotonEffectPacket.STREAM_CODEC,
                PlayTintedPhotonEffectPacket::handle
        );

        registrar.playToClient(
                SyncPlayerSefirotPacket.TYPE,
                SyncPlayerSefirotPacket.STREAM_CODEC,
                SyncPlayerSefirotPacket::handle
        );


        registrar.playToClient(
                SyncAbilityBarPacket.TYPE,
                SyncAbilityBarPacket.STREAM_CODEC,
                SyncAbilityBarPacket::handle
        );

        registrar.playToClient(
                SyncAbilityCooldownsPacket.TYPE,
                SyncAbilityCooldownsPacket.STREAM_CODEC,
                SyncAbilityCooldownsPacket::handle
        );

        registrar.playToClient(
                SyncControllingPacket.TYPE,
                SyncControllingPacket.STREAM_CODEC,
                SyncControllingPacket::handle
        );

        registrar.playToClient(
                SyncHistoricalVoidSummoningCountPacket.TYPE,
                SyncHistoricalVoidSummoningCountPacket.STREAM_CODEC,
                SyncHistoricalVoidSummoningCountPacket::handle
        );

        registrar.playToClient(
                OpenWaypointSelectionScreenPacket.TYPE,
                OpenWaypointSelectionScreenPacket.STREAM_CODEC,
                OpenWaypointSelectionScreenPacket::handle
        );

        registrar.playToClient(
                SyncWeaknessDetectionTargetsAbilityPacket.TYPE,
                SyncWeaknessDetectionTargetsAbilityPacket.STREAM_CODEC,
                SyncWeaknessDetectionTargetsAbilityPacket::handle
        );

        registrar.playToClient(
                SyncApotheosisPacket.TYPE,
                SyncApotheosisPacket.STREAM_CODEC,
                SyncApotheosisPacket::handle
        );

        registrar.playToClient(
                DisableAbilityUsageForTimePacket.TYPE,
                DisableAbilityUsageForTimePacket.STREAM_CODEC,
                DisableAbilityUsageForTimePacket::handle
        );

        registrar.playToClient(
                FireEffectPacket.TYPE,
                FireEffectPacket.STREAM_CODEC,
                FireEffectPacket::handle
        );

        registrar.playToClient(
                SyncQuestDataPacket.TYPE,
                SyncQuestDataPacket.STREAM_CODEC,
                SyncQuestDataPacket::handle
        );

        registrar.playToClient(
                SyncAbilityActiveStatusPacket.TYPE,
                SyncAbilityActiveStatusPacket.STREAM_CODEC,
                SyncAbilityActiveStatusPacket::handle
        );

        registrar.playToClient(
                SyncToggleAbilityPacket.TYPE,
                SyncToggleAbilityPacket.STREAM_CODEC,
                SyncToggleAbilityPacket::handle
        );
        registrar.playToClient(
                TroubleMarkerPacket.TYPE,
                TroubleMarkerPacket.STREAM_CODEC,
                TroubleMarkerPacket::handle
        );
        registrar.playToClient(
                SyncActingStatePacket.TYPE,
                SyncActingStatePacket.STREAM_CODEC,
                SyncActingStatePacket::handle
        );

        registrar.playToClient(
                SyncActingCapPacket.TYPE,
                SyncActingCapPacket.STREAM_CODEC,
                SyncActingCapPacket::handle
        );

        registrar.playToClient(
                SyncOnHoldAbilityPacket.TYPE,
                SyncOnHoldAbilityPacket.STREAM_CODEC,
                SyncOnHoldAbilityPacket::handle
        );

        registrar.playToClient(
                SyncAbilityWheelDataToIntrospectPacket.TYPE,
                SyncAbilityWheelDataToIntrospectPacket.STREAM_CODEC,
                SyncAbilityWheelDataToIntrospectPacket::handle
        );

        registrar.playToClient(
                UseAbilityPacket.TYPE,
                UseAbilityPacket.STREAM_CODEC,
                UseAbilityPacket::handle
        );

        registrar.playToClient(
                SyncAbilityWheelPacket.TYPE,
                SyncAbilityWheelPacket.STREAM_CODEC,
                SyncAbilityWheelPacket::handle
        );

        registrar.playToClient(
                SyncCopiedAbilitiesPacket.TYPE,
                SyncCopiedAbilitiesPacket.STREAM_CODEC,
                SyncCopiedAbilitiesPacket::handle
        );

        registrar.playToClient(
                OpenCopiedAbilityWheelPacket.TYPE,
                OpenCopiedAbilityWheelPacket.STREAM_CODEC,
                OpenCopiedAbilityWheelPacket::handle
        );


        registrar.playToClient(
                HybridMobSyncPacket.TYPE,
                HybridMobSyncPacket.STREAM_CODEC,
                HybridMobSyncPacket::handle
        );

        registrar.playToClient(
                FlickerClonePacket.TYPE,
                FlickerClonePacket.STREAM_CODEC,
                FlickerClonePacket::handle
        );

        registrar.playToClient(
                SyncSanityPacket.TYPE,
                SyncSanityPacket.STREAM_CODEC,
                SyncSanityPacket::handle
        );


        registrar.playToClient(
                SendPassiveTheftEffectPacket.TYPE,
                SendPassiveTheftEffectPacket.STREAM_CODEC,
                SendPassiveTheftEffectPacket::handle
        );

        registrar.playToClient(
                SyncDecryptionLookedAtEntitiesAbilityPacket.TYPE,
                SyncDecryptionLookedAtEntitiesAbilityPacket.STREAM_CODEC,
                SyncDecryptionLookedAtEntitiesAbilityPacket::handle
        );

        registrar.playToClient(
                ReplicationAnalysisPacket.TYPE,
                ReplicationAnalysisPacket.STREAM_CODEC,
                ReplicationAnalysisPacket::handle
        );

        registrar.playToClient(
                StartStopDiscernmentPacket.TYPE,
                StartStopDiscernmentPacket.STREAM_CODEC,
                StartStopDiscernmentPacket::handle
        );

        registrar.playToClient(
                SyncIntrospectMenuPacket.TYPE,
                SyncIntrospectMenuPacket.STREAM_CODEC,
                SyncIntrospectMenuPacket::handle
        );

        registrar.playToClient(
                SyncKillCountPacket.TYPE,
                SyncKillCountPacket.STREAM_CODEC,
                SyncKillCountPacket::handle
        );

        registrar.playToClient(
                SyncSacrificeDurationPacket.TYPE,
                SyncSacrificeDurationPacket.STREAM_CODEC,
                SyncSacrificeDurationPacket::handle
        );

        registrar.playToClient(
                AddEffectPacket.TYPE,
                AddEffectPacket.STREAM_CODEC,
                AddEffectPacket::handle
        );

        registrar.playToClient(
                OpenCoordinateScreenPacket.TYPE,
                OpenCoordinateScreenPacket.CODEC,
                OpenCoordinateScreenPacket::handle
        );

        registrar.playToClient(
                OpenCoordinateScreenTravelersDoorPacket.TYPE,
                OpenCoordinateScreenTravelersDoorPacket.STREAM_CODEC,
                OpenCoordinateScreenTravelersDoorPacket::handle
        );

        registrar.playToClient(
                OpenEnvisionLocationScreenPacket.TYPE,
                OpenEnvisionLocationScreenPacket.STREAM_CODEC,
                OpenEnvisionLocationScreenPacket::handle
        );

        registrar.playToClient(
                DisplayShadowParticlesPacket.TYPE,
                DisplayShadowParticlesPacket.STREAM_CODEC,
                DisplayShadowParticlesPacket::handle
        );

        registrar.playToClient(
                DisplaySpaceConcealmentParticlesPacket.TYPE,
                DisplaySpaceConcealmentParticlesPacket.STREAM_CODEC,
                DisplaySpaceConcealmentParticlesPacket::handle
        );

        registrar.playToClient(
                SyncTransformationPacket.TYPE,
                SyncTransformationPacket.STREAM_CODEC,
                SyncTransformationPacket::handle
        );

        registrar.playToClient(
                SyncShaderPacket.TYPE,
                SyncShaderPacket.STREAM_CODEC,
                SyncShaderPacket::handle
        );

        registrar.playToClient(
                SyncFogPacket.TYPE,
                SyncFogPacket.STREAM_CODEC,
                SyncFogPacket::handle
        );

        registrar.playToClient(
                OpenConcealSecretScreenPacket.TYPE,
                OpenConcealSecretScreenPacket.STREAM_CODEC,
                OpenConcealSecretScreenPacket::handle
        );

        registrar.playToClient(
                OpenPassiveLuckMenuPacket.TYPE,
                OpenPassiveLuckMenuPacket.STREAM_CODEC,
                OpenPassiveLuckMenuPacket::handle
        );

        registrar.playToClient(
                SyncRagePacket.TYPE,
                SyncRagePacket.STREAM_CODEC,
                SyncRagePacket::handle
        );
        registrar.playToClient(
                SyncNavigationPacket.TYPE,
                SyncNavigationPacket.STREAM_CODEC,
                SyncNavigationPacket::handle
        );
        registrar.playToClient(
                OpenRhythmGamePacket.TYPE,
                OpenRhythmGamePacket.STREAM_CODEC,
                OpenRhythmGamePacket::handle
        );
        registrar.playToClient(
                SyncTyrantVoicePacket.TYPE,
                SyncTyrantVoicePacket.STREAM_CODEC,
                SyncTyrantVoicePacket::handle
        );
        registrar.playToServer(
                RhythmGameResultPacket.TYPE,
                RhythmGameResultPacket.STREAM_CODEC,
                RhythmGameResultPacket::handle
        );
        registrar.playToClient(
                OpenSeaMasterMenuPacket.TYPE,
                OpenSeaMasterMenuPacket.STREAM_CODEC,
                OpenSeaMasterMenuPacket::handle
        );
        registrar.playToClient(
                OpenMatterCreationPacket.TYPE,
                OpenMatterCreationPacket.STREAM_CODEC,
                OpenMatterCreationPacket::handle
        );
        registrar.playToServer(
                CreateMatterPacket.TYPE,
                CreateMatterPacket.STREAM_CODEC,
                CreateMatterPacket::handle
        );
        registrar.playToClient(
                OpenAquaticLifePacket.TYPE,
                OpenAquaticLifePacket.STREAM_CODEC,
                OpenAquaticLifePacket::handle
        );
        registrar.playToServer(
                DesignAquaticLifePacket.TYPE,
                DesignAquaticLifePacket.STREAM_CODEC,
                DesignAquaticLifePacket::handle
        );
        registrar.playToClient(
                AdvancementUnlocksPacket.TYPE,
                AdvancementUnlocksPacket.STREAM_CODEC,
                AdvancementUnlocksPacket::handle
        );
        registrar.playToClient(
                OpenCalamitiesPacket.TYPE,
                OpenCalamitiesPacket.STREAM_CODEC,
                OpenCalamitiesPacket::handle
        );
        registrar.playToServer(
                ConfigureCalamityPacket.TYPE,
                ConfigureCalamityPacket.STREAM_CODEC,
                ConfigureCalamityPacket::handle
        );
        registrar.playToClient(
                OpenSeaReportsPacket.TYPE,
                OpenSeaReportsPacket.STREAM_CODEC,
                OpenSeaReportsPacket::handle
        );
        registrar.playToServer(
                SeaMasterSelectPacket.TYPE,
                SeaMasterSelectPacket.STREAM_CODEC,
                SeaMasterSelectPacket::handle
        );

        registrar.playToClient(
                LubricateZonePacket.TYPE,
                LubricateZonePacket.STREAM_CODEC,
                LubricateZonePacket::handle
         );
        registrar.playToClient(
                OpenLightConeWorldPacket.TYPE,
                OpenLightConeWorldPacket.STREAM_CODEC,
                OpenLightConeWorldPacket::handle
        );

        registrar.playToClient(
                OpenMisfortuneGiftPacket.TYPE,
                OpenMisfortuneGiftPacket.STREAM_CODEC,
                OpenMisfortuneGiftPacket::handle
        );

        registrar.playToClient(
                OpenGlobalLuckMenuPacket.TYPE,
                OpenGlobalLuckMenuPacket.STREAM_CODEC,
                OpenGlobalLuckMenuPacket::handle
        );

        registrar.playToClient(
                OpenPlayerRatesPacket.TYPE,
                OpenPlayerRatesPacket.STREAM_CODEC,
                OpenPlayerRatesPacket::handle
        );

        registrar.playToClient(
                OpenFateKeeperPacket.TYPE,
                OpenFateKeeperPacket.STREAM_CODEC,
                OpenFateKeeperPacket::handle
        );

        registrar.playToClient(
                OpenConnectionOfFatePacket.TYPE,
                OpenConnectionOfFatePacket.STREAM_CODEC,
                OpenConnectionOfFatePacket::handle
        );

        registrar.playToClient(
                HideCoordinatesPacket.TYPE,
                HideCoordinatesPacket.STREAM_CODEC,
                HideCoordinatesPacket::handle
        );

        registrar.playToClient(
                OpenBlessingMenuPacket.TYPE,
                OpenBlessingMenuPacket.STREAM_CODEC,
                OpenBlessingMenuPacket::handle
        );

        registrar.playToClient(
                OpenArtifactDesignNamePacket.TYPE,
                OpenArtifactDesignNamePacket.STREAM_CODEC,
                OpenArtifactDesignNamePacket::handle
        );

        registrar.playToServer(
                RenameArtifactDesignPacket.TYPE,
                RenameArtifactDesignPacket.STREAM_CODEC,
                RenameArtifactDesignPacket::handle
        );

        registrar.playToClient(
                OpenDivinationMisleadScreenPacket.TYPE,
                OpenDivinationMisleadScreenPacket.STREAM_CODEC,
                OpenDivinationMisleadScreenPacket::handle
        );

        registrar.playToClient(
                RigidLockPacket.TYPE,
                RigidLockPacket.STREAM_CODEC,
                RigidLockPacket::handle
        );

        registrar.playToClient(
                CharmPullPacket.TYPE,
                CharmPullPacket.STREAM_CODEC,
                CharmPullPacket::handle
        );

        registrar.playToClient(
                SyncConcealmentVeilsPacket.TYPE,
                SyncConcealmentVeilsPacket.STREAM_CODEC,
                SyncConcealmentVeilsPacket::handle
        );
        registrar.playToClient(
                SyncDistortionHidingPacket.TYPE,
                SyncDistortionHidingPacket.STREAM_CODEC,
                SyncDistortionHidingPacket::handle
        );

        registrar.playToClient(
                SyncCycleVeilPacket.TYPE,
                SyncCycleVeilPacket.STREAM_CODEC,
                SyncCycleVeilPacket::handle
        );

        registrar.playToClient(
                SyncLivingEntityBeyonderDataPacket.TYPE,
                SyncLivingEntityBeyonderDataPacket.STREAM_CODEC,
                SyncLivingEntityBeyonderDataPacket::handle
        );

        registrar.playToClient(
                UpdateAbilityBarPacket.TYPE,
                UpdateAbilityBarPacket.STREAM_CODEC,
                UpdateAbilityBarPacket::handle
        );

        registrar.playToClient(
                ChangePlayerPerspectivePacket.TYPE,
                ChangePlayerPerspectivePacket.STREAM_CODEC,
                ChangePlayerPerspectivePacket::handle
        );

        registrar.playToClient(
                OpenWoundInspectionPacket.TYPE,
                OpenWoundInspectionPacket.STREAM_CODEC,
                OpenWoundInspectionPacket::handle
        );

        registrar.playToClient(
                SyncWoundsGamerulePacket.TYPE,
                SyncWoundsGamerulePacket.STREAM_CODEC,
                SyncWoundsGamerulePacket::handle
        );

        registrar.playToClient(
                SyncGriefingGamerulePacket.TYPE,
                SyncGriefingGamerulePacket.STREAM_CODEC,
                SyncGriefingGamerulePacket::handle
        );

        registrar.playToClient(
                SyncPreLoadGamerulePacket.TYPE,
                SyncPreLoadGamerulePacket.STREAM_CODEC,
                SyncPreLoadGamerulePacket::handle
        );


        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.RedPriestMarkPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.RedPriestMarkPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.RedPriestMarkPacket::handle
        );
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.FogOfWarZonePacket.TYPE,
                de.jakob.lotm.network.packets.toClient.FogOfWarZonePacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.FogOfWarZonePacket::handle
        );
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.OpenPreciseWeaponizationPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.OpenPreciseWeaponizationPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.OpenPreciseWeaponizationPacket::handle
        );
        registrar.playToServer(
                de.jakob.lotm.network.packets.toServer.PreciseWeaponizationPacket.TYPE,
                de.jakob.lotm.network.packets.toServer.PreciseWeaponizationPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toServer.PreciseWeaponizationPacket::handle
        );

        registrar.playToClient(
                SyncNightmareStatePacket.TYPE,
                SyncNightmareStatePacket.STREAM_CODEC,
                SyncNightmareStatePacket::handle
        );

        registrar.playToClient(
                SyncDangerPremonitionAbilityPacket.TYPE,
                SyncDangerPremonitionAbilityPacket.STREAM_CODEC,
                SyncDangerPremonitionAbilityPacket::handle
        );

        registrar.playToClient(
                SyncNightmareAbilityPacket.TYPE,
                SyncNightmareAbilityPacket.STREAM_CODEC,
                SyncNightmareAbilityPacket::handle
        );

        registrar.playToClient(
                SyncSpectatingAbilityPacket.TYPE,
                SyncSpectatingAbilityPacket.STREAM_CODEC,
                SyncSpectatingAbilityPacket::handle
        );

        registrar.playToClient(
                SyncTelepathyAbilityPacket.TYPE,
                SyncTelepathyAbilityPacket.STREAM_CODEC,
                SyncTelepathyAbilityPacket::handle
        );

        registrar.playToClient(
                SyncSelectedMarionettePacket.TYPE,
                SyncSelectedMarionettePacket.STREAM_CODEC,
                SyncSelectedMarionettePacket::handle
        );

        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.VisionTargetPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.VisionTargetPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.VisionTargetPacket::handle
        );

        registrar.playToClient(
                SyncSpiritVisionAbilityPacket.TYPE,
                SyncSpiritVisionAbilityPacket.STREAM_CODEC,
                SyncSpiritVisionAbilityPacket::handle
        );

        registrar.playToClient(
                SyncEyeOfDeathAbilityPacket.TYPE,
                SyncEyeOfDeathAbilityPacket.STREAM_CODEC,
                SyncEyeOfDeathAbilityPacket::handle
        );

        registrar.playToClient(
                RingEffectPacket.TYPE,
                RingEffectPacket.STREAM_CODEC,
                RingEffectPacket::handle
        );
        registrar.playToClient(
                DodgeStartedPacket.TYPE,
                DodgeStartedPacket.STREAM_CODEC,
                DodgeStartedPacket::handle
        );

        registrar.playToClient(
                SyncGriefingStatePacket.TYPE,
                SyncGriefingStatePacket.STREAM_CODEC,
                SyncGriefingStatePacket::handle
        );

        registrar.playToClient(
                DarknessEffectPacket.TYPE,
                DarknessEffectPacket.STREAM_CODEC,
                DarknessEffectPacket::handle
        );

        registrar.playToClient(
                PuppetTimerPacket.TYPE,
                PuppetTimerPacket.STREAM_CODEC,
                PuppetTimerPacket::handle
        );

        registrar.playToClient(
                SyncCorrosionFovPacket.TYPE,
                SyncCorrosionFovPacket.STREAM_CODEC,
                SyncCorrosionFovPacket::handle
        );

        registrar.playToClient(
                SyncAllyDataPacket.TYPE,
                SyncAllyDataPacket.STREAM_CODEC,
                SyncAllyDataPacket::handle
        );

        registrar.playToClient(
                PendingTeamInvitePacket.TYPE,
                PendingTeamInvitePacket.STREAM_CODEC,
                PendingTeamInvitePacket::handle
        );

        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.SyncBestiaryPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.SyncBestiaryPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.SyncBestiaryPacket::handle
        );

        registrar.playToClient(
                SyncPlayerActingDataPayload.TYPE,
                SyncPlayerActingDataPayload.STREAM_CODEC,
                SyncPlayerActingDataPayload::handle
        );

        registrar.playToClient(
                PlayActingEffectPacket.TYPE,
                PlayActingEffectPacket.STREAM_CODEC,
                PlayActingEffectPacket::handle
        );


        registrar.playToClient(
                SyncSharedAbilitiesDataPacket.TYPE,
                SyncSharedAbilitiesDataPacket.STREAM_CODEC,
                SyncSharedAbilitiesDataPacket::handle
        );

        registrar.playToClient(
                CancelEffectPacket.TYPE,
                CancelEffectPacket.STREAM_CODEC,
                CancelEffectPacket::handle
        );

        registrar.playToClient(
                CancelEffectByPositionPacket.TYPE,
                CancelEffectByPositionPacket.STREAM_CODEC,
                CancelEffectByPositionPacket::handle
        );

        registrar.playToClient(
                UpdateEffectPositionPacket.TYPE,
                UpdateEffectPositionPacket.STREAM_CODEC,
                UpdateEffectPositionPacket::handle
        );

        registrar.playToClient(
                HotGroundEffectPacket.TYPE,
                HotGroundEffectPacket.STREAM_CODEC,
                HotGroundEffectPacket::handle
        );

        registrar.playToClient(
                OpenQuestAcceptanceScreenPacket.TYPE,
                OpenQuestAcceptanceScreenPacket.STREAM_CODEC,
                OpenQuestAcceptanceScreenPacket::handle
        );

        registrar.playToClient(
                OpenPlayerDivinationScreenPacket.TYPE,
                OpenPlayerDivinationScreenPacket.STREAM_CODEC,
                OpenPlayerDivinationScreenPacket::handle
        );

        registrar.playToClient(
                OpenStructureDivinationScreenPacket.TYPE,
                OpenStructureDivinationScreenPacket.STREAM_CODEC,
                OpenStructureDivinationScreenPacket::handle
        );

        registrar.playToClient(
                OpenBiomeDivinationScreenPacket.TYPE,
                OpenBiomeDivinationScreenPacket.STREAM_CODEC,
                OpenBiomeDivinationScreenPacket::handle
        );

        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.OpenMotherFormScreenPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.OpenMotherFormScreenPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.OpenMotherFormScreenPacket::handle
        );

        registrar.playToClient(
                OpenShapeShiftingScreenPacket.TYPE,
                OpenShapeShiftingScreenPacket.STREAM_CODEC,
                OpenShapeShiftingScreenPacket::handle
        );

        registrar.playToClient(
                SyncPsychologicalInvisibilityPacket.TYPE,
                SyncPsychologicalInvisibilityPacket.STREAM_CODEC,
                SyncPsychologicalInvisibilityPacket::handle
        );

        registrar.playToClient(
                AddEntityTagPacket.TYPE,
                AddEntityTagPacket.STREAM_CODEC,
                AddEntityTagPacket::handle
        );

        registrar.playToClient(
                NameSyncPacket.TYPE,
                NameSyncPacket.CODEC,
                NameSyncPacket::handle
        );

        registrar.playToClient(
                ShapeShiftingSyncPacket.TYPE,
                ShapeShiftingSyncPacket.STREAM_CODEC,
                ShapeShiftingSyncPacket::handle
        );

        registrar.playToClient(
                PlayAnimationPacket.TYPE,
                PlayAnimationPacket.STREAM_CODEC,
                PlayAnimationPacket::handle
        );

        registrar.playToClient(
                ResetClientEffectsPacket.TYPE,
                ResetClientEffectsPacket.STREAM_CODEC,
                ResetClientEffectsPacket::handle
        );

        registrar.playToClient(
                SyncSkillScalingPacket.TYPE,
                SyncSkillScalingPacket.STREAM_CODEC,
                SyncSkillScalingPacket::handle
        );
      
        registrar.playToClient(
                SyncSpiritChannelingPacket.TYPE,
                SyncSpiritChannelingPacket.STREAM_CODEC,
                SyncSpiritChannelingPacket::handle
        );
      
        registrar.playToClient(
                SyncUniquenessPacket.TYPE,
                SyncUniquenessPacket.STREAM_CODEC,
                SyncUniquenessPacket::handle
        );

        registrar.playToClient(
                OpenDiscernmentScreenPacket.TYPE,
                OpenDiscernmentScreenPacket.STREAM_CODEC,
                OpenDiscernmentScreenPacket::handle
        );

        registrar.playToClient(
                SyncDiscernmentDataPacket.TYPE,
                SyncDiscernmentDataPacket.STREAM_CODEC,
                SyncDiscernmentDataPacket::handle
        );

        registrar.playToClient(
                SyncMarionettesToClient.TYPE,
                SyncMarionettesToClient.STREAM_CODEC,
                SyncMarionettesToClient::handle
        );

        registrar.playToClient(
                OpenWanderingSelectionScreenPacket.TYPE,
                OpenWanderingSelectionScreenPacket.STREAM_CODEC,
                OpenWanderingSelectionScreenPacket::handle
        );

        registrar.playToClient(
                SyncEnvisioningPacket.TYPE,
                SyncEnvisioningPacket.STREAM_CODEC,
                SyncEnvisioningPacket::handle
        );

        registrar.playToClient(
                SyncDangerArrowsOverlayPacket.TYPE,
                SyncDangerArrowsOverlayPacket.STREAM_CODEC,
                SyncDangerArrowsOverlayPacket::handle
        );

        registrar.playToClient(
                LuckPerceptionPacket.TYPE,
                LuckPerceptionPacket.STREAM_CODEC,
                LuckPerceptionPacket::handle
        );

        registrar.playToClient(
                SyncDemonHuntingGazePacket.TYPE,
                SyncDemonHuntingGazePacket.STREAM_CODEC,
                SyncDemonHuntingGazePacket::handle
        );

        registrar.playToClient(
                SyncDawnSpearThrowPacket.TYPE,
                SyncDawnSpearThrowPacket.STREAM_CODEC,
                SyncDawnSpearThrowPacket::handle
        );

        registrar.playToClient(
                IsPlayerModelPacket.TYPE,
                IsPlayerModelPacket.STREAM_CODEC,
                IsPlayerModelPacket::handle
        );
          
        registrar.playToClient(
                PlayPhotonBlockEffectPacket.TYPE,
                PlayPhotonBlockEffectPacket.STREAM_CODEC,
                PlayPhotonBlockEffectPacket::handle
        );
        registrar.playToClient(
                ParticleBatchPacket.TYPE,
                ParticleBatchPacket.STREAM_CODEC,
                ParticleBatchPacket::handle
        );

        registrar.playToClient(
                PlayPhotonEntityEffectPacket.TYPE,
                PlayPhotonEntityEffectPacket.STREAM_CODEC,
                PlayPhotonEntityEffectPacket::handle
        );
        registrar.playToClient(
                SyncMaliceSeedsToClient.TYPE,
                SyncMaliceSeedsToClient.STREAM_CODEC,
                SyncMaliceSeedsToClient::handle
        );
        registrar.playToClient(
                DevilWorshipNetwork.OpenSummonScreen.TYPE,
                DevilWorshipNetwork.OpenSummonScreen.STREAM_CODEC,
                DevilWorshipNetwork.OpenSummonScreen::handle
        );
        registrar.playToClient(
                SyncManufacturingOptionsPacket.TYPE,
                SyncManufacturingOptionsPacket.STREAM_CODEC,
                SyncManufacturingOptionsPacket::handle
        );
        registrar.playToClient(
                SyncCorruptionPacket.TYPE,
                SyncCorruptionPacket.STREAM_CODEC,
                SyncCorruptionPacket::handle
        );
        registrar.playToClient(
                FearAuraDelayPacket.TYPE,
                FearAuraDelayPacket.STREAM_CODEC,
                FearAuraDelayPacket::handle
        );
        registrar.playToClient(
                SyncSanityCapPacket.TYPE,
                SyncSanityCapPacket.STREAM_CODEC,
                SyncSanityCapPacket::handle
        );
        registrar.playToClient(
                CourtNetwork.OpenScreen.TYPE,
                CourtNetwork.OpenScreen.STREAM_CODEC,
                CourtNetwork.OpenScreen::handle
        );
        registrar.playToClient(
                SyncControlsInversionPacket.TYPE,
                SyncControlsInversionPacket.STREAM_CODEC,
                SyncControlsInversionPacket::handle
        );
        registrar.playToClient(
                SyncOrderSightPacket.TYPE,
                SyncOrderSightPacket.STREAM_CODEC,
                SyncOrderSightPacket::handle
        );
        registrar.playToClient(
                SyncForcedInversionPacket.TYPE,
                SyncForcedInversionPacket.STREAM_CODEC,
                SyncForcedInversionPacket::handle
        );
    }

    private static void registerServerPackets(PayloadRegistrar registrar) {
        registrar.playToServer(
                de.jakob.lotm.network.packets.toServer.LightTravelPayload.TYPE,
                de.jakob.lotm.network.packets.toServer.LightTravelPayload.CODEC,
                de.jakob.lotm.network.packets.toServer.LightTravelPayload::handle);
        registrar.playToServer(
                de.jakob.lotm.network.packets.toServer.FrostStrugglePacket.TYPE,
                de.jakob.lotm.network.packets.toServer.FrostStrugglePacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toServer.FrostStrugglePacket::handle);
        registrar.playToServer(
                de.jakob.lotm.network.packets.toServer.CreatePlaguePacket.TYPE,
                de.jakob.lotm.network.packets.toServer.CreatePlaguePacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toServer.CreatePlaguePacket::handle);
        registrar.playToServer(
                de.jakob.lotm.network.packets.toServer.RequestCommandMenuPacket.TYPE,
                de.jakob.lotm.network.packets.toServer.RequestCommandMenuPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toServer.RequestCommandMenuPacket::handle);
        registrar.playToServer(
                de.jakob.lotm.network.packets.toServer.SubordinateActionPacket.TYPE,
                de.jakob.lotm.network.packets.toServer.SubordinateActionPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toServer.SubordinateActionPacket::handle);
        registrar.playToServer(
                de.jakob.lotm.network.packets.toServer.CohortActionPacket.TYPE,
                de.jakob.lotm.network.packets.toServer.CohortActionPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toServer.CohortActionPacket::handle);

        registrar.playToServer(
                de.jakob.lotm.addons.church.ChurchActionPacket.TYPE,
                de.jakob.lotm.addons.church.ChurchActionPacket.STREAM_CODEC,
                de.jakob.lotm.addons.church.ChurchActionPacket::handle
        );


        registrar.playToServer(
                de.jakob.lotm.addons.subconscious.DreamActionPacket.TYPE,
                de.jakob.lotm.addons.subconscious.DreamActionPacket.STREAM_CODEC,
                de.jakob.lotm.addons.subconscious.DreamActionPacket::handle
        );

        registrar.playToServer(
                de.jakob.lotm.network.packets.error.ErrorActionPacket.TYPE,
                de.jakob.lotm.network.packets.error.ErrorActionPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.error.ErrorActionPacket::handle
        );

        registrar.playToServer(
                WhipSlashPayload.TYPE,
                WhipSlashPayload.STREAM_CODEC,
                WhipSlashPayload::handle
        );

        registrar.playToServer(
                CreateContractPayload.TYPE,
                CreateContractPayload.CODEC,
                CreateContractPayload::handle
        );

        registrar.playToServer(
                ConfirmDecisionPayload.TYPE,
                ConfirmDecisionPayload.CODEC,
                ConfirmDecisionPayload::handle
        );

        registrar.playToServer(
                UseCopiedAbilityPacket.TYPE,
                UseCopiedAbilityPacket.STREAM_CODEC,
                UseCopiedAbilityPacket::handle
        );

        registrar.playToServer(
                UseSpiritPowerPacket.TYPE,
                UseSpiritPowerPacket.STREAM_CODEC,
                UseSpiritPowerPacket::handle
        );

        registrar.playToServer(
                RequestSefirotSyncPacket.TYPE,
                RequestSefirotSyncPacket.STREAM_CODEC,
                RequestSefirotSyncPacket::handle
        );


        registrar.playToServer(
                NextMarionettePacket.TYPE,
                NextMarionettePacket.STREAM_CODEC,
                NextMarionettePacket::handle
        );

        registrar.playToServer(
                RequestControllingSyncPacket.TYPE,
                RequestControllingSyncPacket.STREAM_CODEC,
                RequestControllingSyncPacket::handle
        );

        registrar.playToServer(
                AcceptSefirotInvitePacket.TYPE,
                AcceptSefirotInvitePacket.STREAM_CODEC,
                AcceptSefirotInvitePacket::handle
        );

        registrar.playToServer(
                HandleSefirotGuestPacket.TYPE,
                HandleSefirotGuestPacket.STREAM_CODEC,
                HandleSefirotGuestPacket::handle
        );
        registrar.playToServer(
                RitualPrepareMemorizedPacket.TYPE,
                RitualPrepareMemorizedPacket.STREAM_CODEC,
                RitualPrepareMemorizedPacket::handle
        );

        registrar.playToServer(
                RitualSaveLinesPacket.TYPE,
                RitualSaveLinesPacket.STREAM_CODEC,
                RitualSaveLinesPacket::handle
        );

        registrar.playToServer(
                RequestMarionetteSyncPacket.TYPE,
                RequestMarionetteSyncPacket.STREAM_CODEC,
                RequestMarionetteSyncPacket::handle
        );

        registrar.playToServer(
                SyncMarionetteToServerPacket.TYPE,
                SyncMarionetteToServerPacket.STREAM_CODEC,
                SyncMarionetteToServerPacket::handle
        );

        registrar.playToServer(
                ReleaseMarionettePacket.TYPE,
                ReleaseMarionettePacket.STREAM_CODEC,
                ReleaseMarionettePacket::handle
        );

        registrar.playToServer(
                RemoveAllyPacket.TYPE,
                RemoveAllyPacket.STREAM_CODEC,
                RemoveAllyPacket::handle
        );

        registrar.playToServer(
                HandleAllyRequestPacket.TYPE,
                HandleAllyRequestPacket.STREAM_CODEC,
                HandleAllyRequestPacket::handle
        );

        registrar.playToServer(
                SendAllyRequestPacket.TYPE,
                SendAllyRequestPacket.STREAM_CODEC,
                SendAllyRequestPacket::handle
        );

        registrar.playToServer(
                RitualStartPacket.TYPE,
                RitualStartPacket.STREAM_CODEC,
                RitualStartPacket::handle
        );

        registrar.playToServer(
                PlayerLeftClickWhileSummonSelfPacket.TYPE,
                PlayerLeftClickWhileSummonSelfPacket.STREAM_CODEC,
                PlayerLeftClickWhileSummonSelfPacket::handle
        );

        registrar.playToServer(
                WaypointSelectedPacket.TYPE,
                WaypointSelectedPacket.STREAM_CODEC,
                WaypointSelectedPacket::handle
        );

        registrar.playToServer(
                UseTeleportationAuthorityPacket.TYPE,
                UseTeleportationAuthorityPacket.STREAM_CODEC,
                UseTeleportationAuthorityPacket::handle
        );

        registrar.playToServer(
                ExecuteBeyonderTradePacket.TYPE,
                ExecuteBeyonderTradePacket.STREAM_CODEC,
                ExecuteBeyonderTradePacket::handle
        );

        registrar.playToServer(
                DiscardQuestPacket.TYPE,
                DiscardQuestPacket.STREAM_CODEC,
                DiscardQuestPacket::handle
        );

        registrar.playToServer(
                QuestAcceptanceResponsePacket.TYPE,
                QuestAcceptanceResponsePacket.STREAM_CODEC,
                QuestAcceptanceResponsePacket::handle
        );
        registrar.playToServer(
                NpcDialogueChoicePacket.TYPE,
                NpcDialogueChoicePacket.STREAM_CODEC,
                NpcDialogueChoicePacket::handle
        );
        registrar.playToClient(
                OpenNpcDialoguePacket.TYPE,
                OpenNpcDialoguePacket.STREAM_CODEC,
                OpenNpcDialoguePacket::handle
        );
        registrar.playToClient(
                OpenShopPacket.TYPE,
                OpenShopPacket.STREAM_CODEC,
                OpenShopPacket::handle
        );
        registrar.playToServer(
                ShopBuyPacket.TYPE,
                ShopBuyPacket.STREAM_CODEC,
                ShopBuyPacket::handle
        );
        registrar.playToClient(
                OpenMissionsPacket.TYPE,
                OpenMissionsPacket.STREAM_CODEC,
                OpenMissionsPacket::handle
        );
        registrar.playToServer(
                MissionActionPacket.TYPE,
                MissionActionPacket.STREAM_CODEC,
                MissionActionPacket::handle
        );
        registrar.playToServer(
                CallForHelpPacket.TYPE,
                CallForHelpPacket.STREAM_CODEC,
                CallForHelpPacket::handle
        );
        registrar.playToServer(
                CommandMembersPacket.TYPE,
                CommandMembersPacket.STREAM_CODEC,
                CommandMembersPacket::handle
        );
        registrar.playToClient(
                SyncFactionsPacket.TYPE,
                SyncFactionsPacket.STREAM_CODEC,
                SyncFactionsPacket::handle
        );
        registrar.playToServer(
                ParryPacket.TYPE,
                ParryPacket.STREAM_CODEC,
                ParryPacket::handle
        );
        registrar.playToServer(
                BlockPacket.TYPE,
                BlockPacket.STREAM_CODEC,
                BlockPacket::handle
        );
        registrar.playToServer(
                DodgePacket.TYPE,
                DodgePacket.STREAM_CODEC,
                DodgePacket::handle
        );

        registrar.playToServer(
                NextArtifactAbilityPacket.TYPE,
                NextArtifactAbilityPacket.STREAM_CODEC,
                NextArtifactAbilityPacket::handle
        );

        registrar.playToServer(
                RequestQuestDataPacket.TYPE,
                RequestQuestDataPacket.STREAM_CODEC,
                RequestQuestDataPacket::handle
        );

        registrar.playToServer(
                UseKeyboundAbilityPacket.TYPE,
                UseKeyboundAbilityPacket.STREAM_CODEC,
                UseKeyboundAbilityPacket::handle
        );

        registrar.playToServer(
                SyncAbilityBarAbilitiesPacket.TYPE,
                SyncAbilityBarAbilitiesPacket.STREAM_CODEC,
                SyncAbilityBarAbilitiesPacket::handle
        );
        registrar.playToServer(
                SetAbilityBarSizePacket.TYPE,
                SetAbilityBarSizePacket.STREAM_CODEC,
                SetAbilityBarSizePacket::handle
        );
        registrar.playToServer(
                SwitchScatterBatPacket.TYPE,
                SwitchScatterBatPacket.STREAM_CODEC,
                SwitchScatterBatPacket::handle
        );

        registrar.playToServer(
                RequestAbilityBarPacket.TYPE,
                RequestAbilityBarPacket.STREAM_CODEC,
                RequestAbilityBarPacket::handle
        );

        registrar.playToServer(
                RequestActiveStatusOfAbilityPacket.TYPE,
                RequestActiveStatusOfAbilityPacket.STREAM_CODEC,
                RequestActiveStatusOfAbilityPacket::handle
        );

        registrar.playToServer(
                OpenAbilityWheelPacket.TYPE,
                OpenAbilityWheelPacket.STREAM_CODEC,
                OpenAbilityWheelPacket::handle
        );

        registrar.playToServer(
                CloseAbilityWheelPacket.TYPE,
                CloseAbilityWheelPacket.STREAM_CODEC,
                CloseAbilityWheelPacket::handle
        );

        registrar.playToServer(
                RequestAbilityWheelPacket.TYPE,
                RequestAbilityWheelPacket.STREAM_CODEC,
                RequestAbilityWheelPacket::handle
        );

        registrar.playToServer(
                SyncAbilityWheelAbilitiesPacket.TYPE,
                SyncAbilityWheelAbilitiesPacket.STREAM_CODEC,
                SyncAbilityWheelAbilitiesPacket::handle
        );

        registrar.playToServer(
                SwitchAbilityWheelPacket.TYPE,
                SwitchAbilityWheelPacket.STREAM_CODEC,
                SwitchAbilityWheelPacket::handle
        );

        registrar.playToServer(
                SelectAbilityWheelPacket.TYPE,
                SelectAbilityWheelPacket.STREAM_CODEC,
                SelectAbilityWheelPacket::handle
        );

        registrar.playToServer(
                SyncSharedAbilitiesPacket.TYPE,
                SyncSharedAbilitiesPacket.STREAM_CODEC,
                SyncSharedAbilitiesPacket::handle
        );

        registrar.playToServer(
                RequestSharedAbilitiesPacket.TYPE,
                RequestSharedAbilitiesPacket.STREAM_CODEC,
                RequestSharedAbilitiesPacket::handle
        );

        registrar.playToServer(
                UpdateSelectedAbilityPacket.TYPE,
                UpdateSelectedAbilityPacket.STREAM_CODEC,
                UpdateSelectedAbilityPacket::handle
        );

        registrar.playToServer(
                HoldAbilityPacket.TYPE,
                HoldAbilityPacket.STREAM_CODEC,
                HoldAbilityPacket::handle
        );

        registrar.playToServer(
                DimensionSightLocationPacket.TYPE,
                DimensionSightLocationPacket.STREAM_CODEC,
                DimensionSightLocationPacket::handle
        );

        registrar.playToServer(
                RemoveSpatialCagePacket.TYPE,
                RemoveSpatialCagePacket.STREAM_CODEC,
                RemoveSpatialCagePacket::handle
        );

        registrar.playToServer(
                DarknessBloodlineChoicePacket.TYPE,
                DarknessBloodlineChoicePacket.STREAM_CODEC,
                DarknessBloodlineChoicePacket::handle
        );

        registrar.playToClient(
                OpenDarknessBloodlineChoicePacket.TYPE,
                OpenDarknessBloodlineChoicePacket.STREAM_CODEC,
                OpenDarknessBloodlineChoicePacket::handle
        );

        registrar.playToServer(
                MythicalCreatureChoicePacket.TYPE,
                MythicalCreatureChoicePacket.STREAM_CODEC,
                MythicalCreatureChoicePacket::handle
        );

        registrar.playToClient(
                OpenMythicalCreatureChoicePacket.TYPE,
                OpenMythicalCreatureChoicePacket.STREAM_CODEC,
                OpenMythicalCreatureChoicePacket::handle
        );

        registrar.playToClient(
                CharacteristicPassingPacket.TYPE,
                CharacteristicPassingPacket.STREAM_CODEC,
                CharacteristicPassingPacket::handle
        );

        registrar.playToServer(
                CharacteristicPassingActionPacket.TYPE,
                CharacteristicPassingActionPacket.STREAM_CODEC,
                CharacteristicPassingActionPacket::handle
        );

        registrar.playToClient(
                MathMazePacket.TYPE,
                MathMazePacket.STREAM_CODEC,
                MathMazePacket::handle
        );

        registrar.playToServer(
                MathMazeAnswerPacket.TYPE,
                MathMazeAnswerPacket.STREAM_CODEC,
                MathMazeAnswerPacket::handle
        );

        registrar.playToClient(
                ParagonVfxPacket.TYPE,
                ParagonVfxPacket.STREAM_CODEC,
                ParagonVfxPacket::handle
        );

        registrar.playToClient(
                ItemHologramPacket.TYPE,
                ItemHologramPacket.STREAM_CODEC,
                ItemHologramPacket::handle
        );

        registrar.playToClient(
                OpenArtifactForgingPacket.TYPE,
                OpenArtifactForgingPacket.STREAM_CODEC,
                OpenArtifactForgingPacket::handle
        );

        registrar.playToServer(
                ArtifactForgingResultPacket.TYPE,
                ArtifactForgingResultPacket.STREAM_CODEC,
                ArtifactForgingResultPacket::handle
        );

        registrar.playToClient(
                OpenSpatialCageScreenPacket.TYPE,
                OpenSpatialCageScreenPacket.STREAM_CODEC,
                OpenSpatialCageScreenPacket::handle
        );

        registrar.playToServer(
                UseSelectedAbilityPacket.TYPE,
                UseSelectedAbilityPacket.STREAM_CODEC,
                UseSelectedAbilityPacket::handle
        );

        registrar.playToServer(
                UseSharedAbilityPacket.TYPE,
                UseSharedAbilityPacket.STREAM_CODEC,
                UseSharedAbilityPacket::handle
        );

        registrar.playToServer(
                OpenIntrospectMenuPacket.TYPE,
                OpenIntrospectMenuPacket.STREAM_CODEC,
                OpenIntrospectMenuPacket::handle
        );

        registrar.playToServer(
                PerformMiraclePacket.TYPE,
                PerformMiraclePacket.STREAM_CODEC,
                PerformMiraclePacket::handle
        );

        registrar.playToServer(
                OpenRecipeMenuPacket.TYPE,
                OpenRecipeMenuPacket.STREAM_CODEC,
                OpenRecipeMenuPacket::handle
        );


        registrar.playToServer(
                TeleportToSefirotPacket.TYPE,
                TeleportToSefirotPacket.STREAM_CODEC,
                TeleportToSefirotPacket::handle
        );

        registrar.playToServer(
                SyncDreamDivinationCoordinatesPacket.TYPE,
                SyncDreamDivinationCoordinatesPacket.STREAM_CODEC,
                SyncDreamDivinationCoordinatesPacket::handle
        );

        registrar.playToServer(
                SyncTravelersDoorCoordinatesPacket.TYPE,
                SyncTravelersDoorCoordinatesPacket.STREAM_CODEC,
                SyncTravelersDoorCoordinatesPacket::handle
        );

        registrar.playToServer(
                AbilitySelectionPacket.TYPE,
                AbilitySelectionPacket.STREAM_CODEC,
                AbilitySelectionPacket::handle
        );

        registrar.playToServer(
                FlamingJumpTeleportPacket.TYPE,
                FlamingJumpTeleportPacket.STREAM_CODEC,
                FlamingJumpTeleportPacket::handle
        );

        registrar.playToServer(
                TeleportToCoordinatesPacket.TYPE,
                TeleportToCoordinatesPacket.STREAM_CODEC,
                TeleportToCoordinatesPacket::handle
        );

        registrar.playToServer(
                ToggleGriefingPacket.TYPE,
                ToggleGriefingPacket.STREAM_CODEC,
                ToggleGriefingPacket::handle
        );

        registrar.playToServer(
                InventoryOpenedPacket.TYPE,
                InventoryOpenedPacket.STREAM_CODEC,
                InventoryOpenedPacket::handle);


        registrar.playToServer(
                OpenHonorificNamesMenuPacket.TYPE,
                OpenHonorificNamesMenuPacket.STREAM_CODEC,
                OpenHonorificNamesMenuPacket::handle);

        registrar.playToServer(
                HonorificNamesRespondPacket.TYPE,
                HonorificNamesRespondPacket.STREAM_CODEC,
                HonorificNamesRespondPacket::handle);

        registrar.playToServer(
                SetHonorificNamePacket.TYPE,
                SetHonorificNamePacket.STREAM_CODEC,
                SetHonorificNamePacket::handle);

        registrar.playToServer(
                PlayerDivinationSelectedPacket.TYPE,
                PlayerDivinationSelectedPacket.STREAM_CODEC,
                PlayerDivinationSelectedPacket::handle);

        registrar.playToServer(
                StructureDivinationSelectedPacket.TYPE,
                StructureDivinationSelectedPacket.STREAM_CODEC,
                StructureDivinationSelectedPacket::handle);

        registrar.playToServer(
                MirrorViewSelectedPacket.TYPE,
                MirrorViewSelectedPacket.STREAM_CODEC,
                MirrorViewSelectedPacket::handle);

        registrar.playToClient(
                PathwayAuthoritySyncPacket.TYPE,
                PathwayAuthoritySyncPacket.STREAM_CODEC,
                PathwayAuthoritySyncPacket::handle);

        registrar.playToClient(
                OpenPathwayAuthorityScreenPacket.TYPE,
                OpenPathwayAuthorityScreenPacket.STREAM_CODEC,
                OpenPathwayAuthorityScreenPacket::handle);

        registrar.playToServer(
                PathwayAuthorityActionPacket.TYPE,
                PathwayAuthorityActionPacket.STREAM_CODEC,
                PathwayAuthorityActionPacket::handle);
        registrar.playToClient(
                OpenDefinitionScreenPacket.TYPE,
                OpenDefinitionScreenPacket.STREAM_CODEC,
                OpenDefinitionScreenPacket::handle
        );
        registrar.playToClient(
                KingdomModelsPacket.TYPE,
                KingdomModelsPacket.STREAM_CODEC,
                KingdomModelsPacket::handle
        );
        registrar.playToClient(
                OpenSubAbilityWheelPacket.TYPE,
                OpenSubAbilityWheelPacket.STREAM_CODEC,
                OpenSubAbilityWheelPacket::handle
        );
        registrar.playToServer(
                SubAbilityWheelChoicePacket.TYPE,
                SubAbilityWheelChoicePacket.STREAM_CODEC,
                SubAbilityWheelChoicePacket::handle
        );
        registrar.playToServer(
                DefinitionActionPacket.TYPE,
                DefinitionActionPacket.STREAM_CODEC,
                DefinitionActionPacket::handle
        );
        registrar.playToClient(
                SyncHitboxScalePacket.TYPE,
                SyncHitboxScalePacket.STREAM_CODEC,
                SyncHitboxScalePacket::handle
        );
        registrar.playToClient(
                SyncPressureTowardPacket.TYPE,
                SyncPressureTowardPacket.STREAM_CODEC,
                SyncPressureTowardPacket::handle
        );
        registrar.playToClient(
                OpenSubstituteExchangePacket.TYPE,
                OpenSubstituteExchangePacket.STREAM_CODEC,
                OpenSubstituteExchangePacket::handle
        );
        registrar.playToServer(
                ExchangeSubstitutePacket.TYPE,
                ExchangeSubstitutePacket.STREAM_CODEC,
                ExchangeSubstitutePacket::handle
        );
        registrar.playToClient(
                OpenAbolishSealScreenPacket.TYPE,
                OpenAbolishSealScreenPacket.STREAM_CODEC,
                OpenAbolishSealScreenPacket::handle
        );
        registrar.playToServer(
                AbolishSealActionPacket.TYPE,
                AbolishSealActionPacket.STREAM_CODEC,
                AbolishSealActionPacket::handle
        );
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.moon.MoonOldOnePacket.TYPE,
                de.jakob.lotm.network.packets.toClient.moon.MoonOldOnePacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.moon.MoonOldOnePacket::handle
        );
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.moon.MoonFieldsPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.moon.MoonFieldsPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.moon.MoonFieldsPacket::handle
        );
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.moon.MoonSkyPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.moon.MoonSkyPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.moon.MoonSkyPacket::handle
        );
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.moon.MoonFxPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.moon.MoonFxPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.moon.MoonFxPacket::handle
        );
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.moon.OpenMoonChoicePacket.TYPE,
                de.jakob.lotm.network.packets.toClient.moon.OpenMoonChoicePacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.moon.OpenMoonChoicePacket::handle
        );
        registrar.playToClient(
                de.jakob.lotm.network.packets.toClient.moon.SpiritConditionsPacket.TYPE,
                de.jakob.lotm.network.packets.toClient.moon.SpiritConditionsPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toClient.moon.SpiritConditionsPacket::handle
        );
        registrar.playToServer(
                de.jakob.lotm.network.packets.toServer.moon.MoonChoicePacket.TYPE,
                de.jakob.lotm.network.packets.toServer.moon.MoonChoicePacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toServer.moon.MoonChoicePacket::handle
        );

        registrar.playToClient(
                OpenSchematicScreenPacket.TYPE,
                OpenSchematicScreenPacket.STREAM_CODEC,
                OpenSchematicScreenPacket::handle);

        registrar.playToServer(
                SchematicActionPacket.TYPE,
                SchematicActionPacket.STREAM_CODEC,
                SchematicActionPacket::handle);

        registrar.playToClient(
                OpenMirrorViewScreenPacket.TYPE,
                OpenMirrorViewScreenPacket.STREAM_CODEC,
                OpenMirrorViewScreenPacket::handle);

        registrar.playToServer(
                BiomeDivinationSelectedPacket.TYPE,
                BiomeDivinationSelectedPacket.STREAM_CODEC,
                BiomeDivinationSelectedPacket::handle);

        registrar.playToServer(
                WanderingSelectedPacket.TYPE,
                WanderingSelectedPacket.STREAM_CODEC,
                WanderingSelectedPacket::handle
        );

        registrar.playToServer(
                de.jakob.lotm.network.packets.toServer.MotherFormSelectedPacket.TYPE,
                de.jakob.lotm.network.packets.toServer.MotherFormSelectedPacket.STREAM_CODEC,
                de.jakob.lotm.network.packets.toServer.MotherFormSelectedPacket::handle);

        registrar.playToServer(
                ShapeShiftingSelectedPacket.TYPE,
                ShapeShiftingSelectedPacket.STREAM_CODEC,
                ShapeShiftingSelectedPacket::handle);

        registrar.playToServer(
                ReturnToMainBodyPacket.TYPE,
                ReturnToMainBodyPacket.STREAM_CODEC,
                ReturnToMainBodyPacket::handle);

        registrar.playToServer(
                OpenArtifactWheelPacket.TYPE,
                OpenArtifactWheelPacket.STREAM_CODEC,
                OpenArtifactWheelPacket::handle);

        registrar.playToServer(
                RequestGameruleSyncPacket.TYPE,
                RequestGameruleSyncPacket.STREAM_CODEC,
                RequestGameruleSyncPacket::handle);

        registrar.playToServer(
                RequestOpenMarionetteMenuPacket.TYPE,
                RequestOpenMarionetteMenuPacket.STREAM_CODEC,
                RequestOpenMarionetteMenuPacket::handle);

        registrar.playToServer(
                SetPassiveLuckPacket.TYPE,
                SetPassiveLuckPacket.STREAM_CODEC,
                SetPassiveLuckPacket::handle);

        registrar.playToServer(
                LightConeWorldSettingsPacket.TYPE,
                LightConeWorldSettingsPacket.STREAM_CODEC,
                LightConeWorldSettingsPacket::handle);

        registrar.playToServer(
                MisfortuneGiftActionPacket.TYPE,
                MisfortuneGiftActionPacket.STREAM_CODEC,
                MisfortuneGiftActionPacket::handle);

        registrar.playToServer(
                GlobalLuckRatesPacket.TYPE,
                GlobalLuckRatesPacket.STREAM_CODEC,
                GlobalLuckRatesPacket::handle);

        registrar.playToServer(
                PlayerRatesPacket.TYPE,
                PlayerRatesPacket.STREAM_CODEC,
                PlayerRatesPacket::handle);

        registrar.playToServer(
                FateKeeperActionPacket.TYPE,
                FateKeeperActionPacket.STREAM_CODEC,
                FateKeeperActionPacket::handle);

        registrar.playToServer(
                ConnectionOfFateActionPacket.TYPE,
                ConnectionOfFateActionPacket.STREAM_CODEC,
                ConnectionOfFateActionPacket::handle);

        registrar.playToServer(
                BlessingActionPacket.TYPE,
                BlessingActionPacket.STREAM_CODEC,
                BlessingActionPacket::handle);

        registrar.playToServer(
                SyncArtifactAbilityWheel.TYPE,
                SyncArtifactAbilityWheel.STREAM_CODEC,
                SyncArtifactAbilityWheel::handle
        );

        registrar.playToServer(
                RequestUniquenessApotheosisPacket.TYPE,
                RequestUniquenessApotheosisPacket.STREAM_CODEC,
                RequestUniquenessApotheosisPacket::handle
        );

        registrar.playToServer(
                DiscernmentSelectedPacket.TYPE,
                DiscernmentSelectedPacket.STREAM_CODEC,
                DiscernmentSelectedPacket::handle
        );

        registrar.playToServer(
                RequestBeyonderDataSyncPacket.TYPE,
                RequestBeyonderDataSyncPacket.STREAM_CODEC,
                RequestBeyonderDataSyncPacket::handle
        );

        registrar.playToServer(
                StopDiscernmentPacket.TYPE,
                StopDiscernmentPacket.STREAM_CODEC,
                StopDiscernmentPacket::handle
        );

        registrar.playToServer(
                SubmitConcealSecretPacket.TYPE,
                SubmitConcealSecretPacket.STREAM_CODEC,
                SubmitConcealSecretPacket::handle
        );

        registrar.playToServer(
                RemoveConcealSecretPacket.TYPE,
                RemoveConcealSecretPacket.STREAM_CODEC,
                RemoveConcealSecretPacket::handle
        );

        registrar.playToServer(
                SubmitDivinationMisleadPacket.TYPE,
                SubmitDivinationMisleadPacket.STREAM_CODEC,
                SubmitDivinationMisleadPacket::handle
        );

        registrar.playToServer(
                RemoveDivinationMisleadPacket.TYPE,
                RemoveDivinationMisleadPacket.STREAM_CODEC,
                RemoveDivinationMisleadPacket::handle
        );

        registrar.playToServer(
                ShapeShiftingPlayerModelPacket.TYPE,
                ShapeShiftingPlayerModelPacket.STREAM_CODEC,
                ShapeShiftingPlayerModelPacket::handle
        );

        registrar.playToServer(
                MassPuppeteeringSelectedEntitiesPacket.TYPE,
                MassPuppeteeringSelectedEntitiesPacket.STREAM_CODEC,
                MassPuppeteeringSelectedEntitiesPacket::handle
        );
        registrar.playToServer(
                RequestMaliceSeedSyncPacket.TYPE,
                RequestMaliceSeedSyncPacket.STREAM_CODEC,
                RequestMaliceSeedSyncPacket::handle
        );
        registrar.playToServer(
                DevilWorshipNetwork.ChooseMission.TYPE,
                DevilWorshipNetwork.ChooseMission.STREAM_CODEC,
                DevilWorshipNetwork.ChooseMission::handle
        );
        registrar.playToServer(
                SetMaliceChannelPacket.TYPE,
                SetMaliceChannelPacket.STREAM_CODEC,
                SetMaliceChannelPacket::handle
        );
        registrar.playToServer(
                TakeOverMaliceHostPacket.TYPE,
                TakeOverMaliceHostPacket.STREAM_CODEC,
                TakeOverMaliceHostPacket::handle
        );
        registrar.playToServer(
                SubmitContractBuilderPacket.TYPE,
                SubmitContractBuilderPacket.STREAM_CODEC,
                SubmitContractBuilderPacket::handle
        );
        registrar.playToServer(
                StruggleInFilthPacket.TYPE,
                StruggleInFilthPacket.STREAM_CODEC,
                StruggleInFilthPacket::handle
        );
        registrar.playToServer(
                CourtNetwork.Action.TYPE,
                CourtNetwork.Action.STREAM_CODEC,
                CourtNetwork.Action::handle
        );
        registrar.playToServer(
                RequestCorruptionPacket.TYPE,
                RequestCorruptionPacket.STREAM_CODEC,
                RequestCorruptionPacket::handle
        );
    }

    public static boolean sendToServer(CustomPacketPayload packet) {
        if(Minecraft.getInstance().getConnection() == null) return false;
        Minecraft.getInstance().getConnection().send(packet);
        return true;
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload packet) {
        player.connection.send(packet);
    }

    public static void syncBeyonderDataToPlayer(ServerPlayer player) {
        String pathway = BeyonderData.getPathway(player, true);
        int sequence = BeyonderData.getSequence(player, false, true);
        float spirituality = BeyonderData.getSpirituality(player);
        boolean griefingEnabled = BeyonderData.isGriefingEnabled(player);
        float digestionProgress = BeyonderData.getDigestionProgress(player);
        int[] charStacks = BeyonderData.getCharStacks(player);
        int cowardWormAmount = BeyonderData.getCowardWormAmount(player);
        String pledgedSefirot = BeyonderData.pledgedSefirot(player);
        boolean hasPatron = BeyonderData.hasPlayerPatron(player);

        String[] history = BeyonderData.getPathwayHistory(player);

        SyncBeyonderDataPacket packet = new SyncBeyonderDataPacket(player.getUUID(), pathway, sequence, spirituality, griefingEnabled, digestionProgress, history, charStacks, cowardWormAmount, pledgedSefirot, hasPatron);
        sendToPlayer(player, packet);
    }

    public static void syncBeyonderDataToEntity(LivingEntity entity) {
        if (entity instanceof ServerPlayer) return;

        String pathway = BeyonderData.getPathway(entity);
        int sequence = BeyonderData.getSequence(entity);

        SyncLivingEntityBeyonderDataPacket packet =
                new SyncLivingEntityBeyonderDataPacket(entity.getId(), pathway, sequence, BeyonderData.getMaxSpirituality(pathway, sequence));

        sendToAllPlayers(packet);
    }

    public static void sendToTracking(Entity entity, CustomPacketPayload payload) {
        if (!(entity.level() instanceof ServerLevel)) return;
        PacketDistributor.sendToPlayersTrackingEntity(entity, payload);
    }

    public static void sendToTrackingAndSelf(Entity entity, CustomPacketPayload payload) {
        if (!(entity.level() instanceof ServerLevel)) return;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, payload);
    }

    public static void sendToAllPlayers(CustomPacketPayload payload) {
        PacketDistributor.sendToAllPlayers(payload);
    }

    public static void sendToAllPlayersInSameLevel(CustomPacketPayload payload, ServerLevel level) {
        level.players().forEach(player -> sendToPlayer(player, payload));
    }

    public static void sendToNearbyPlayers(CustomPacketPayload payload, ServerLevel level, Vec3 pos, double radius) {
        PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, radius, payload);
    }

    public static void syncUniquenessToPlayer(ServerPlayer player) {
        de.jakob.lotm.attachments.UniquenessComponent comp = player.getData(de.jakob.lotm.attachments.ModAttachments.UNIQUENESS_COMPONENT);
        SyncUniquenessPacket packet = new SyncUniquenessPacket(
                comp.hasUniqueness(),
                comp.getUniquenessPathway(),
                comp.getKillCount()
        );
        sendToPlayer(player, packet);
    }

    // Helper method to sync to all players (useful for when other players need to see beyonder status)
    public static void syncBeyonderDataToAllPlayers(ServerPlayer targetPlayer) {
        String pathway = BeyonderData.getPathway(targetPlayer, true);
        int sequence = BeyonderData.getSequence(targetPlayer, false, true);
        float spirituality = BeyonderData.getSpirituality(targetPlayer);
        boolean griefingEnabled = BeyonderData.isGriefingEnabled(targetPlayer);
        float digestionProgress = BeyonderData.getDigestionProgress(targetPlayer);
        int[] charStacks = BeyonderData.getCharStacks(targetPlayer);
        int wormAmount = BeyonderData.getCowardWormAmount(targetPlayer);
        String pledgedSefirot = BeyonderData.pledgedSefirot(targetPlayer);
        boolean hasPatron = BeyonderData.hasPlayerPatron(targetPlayer);

        SyncBeyonderDataPacket packet = new SyncBeyonderDataPacket(targetPlayer.getUUID(), pathway, sequence, spirituality, griefingEnabled, digestionProgress, new String[10], charStacks, wormAmount,pledgedSefirot,hasPatron);

        targetPlayer.getServer().getPlayerList().getPlayers().forEach(player -> {
            sendToPlayer(player, packet);
        });
    }

    public static void requestBeyonderSync() {

    }
}