package de.jakob.lotm.network.packets.handlers;

import de.jakob.lotm.gui.custom.pathway_authority.PathwayAuthorityScreen;
import de.jakob.lotm.gui.custom.mirror_view.MirrorViewScreen;
import de.jakob.lotm.gui.custom.schematic.SchematicScreen;
import de.jakob.lotm.gui.custom.red_priest.PreciseWeaponizationScreen;
import de.jakob.lotm.beyonders.abilities.demoness.handlers.RigidityClientHandler;
import de.jakob.lotm.beyonders.abilities.demoness.handlers.CharmPullClientHandler;
import de.jakob.lotm.network.packets.toClient.ItemHologramPacket;
import de.jakob.lotm.network.packets.toClient.ParagonVfxPacket;
import de.jakob.lotm.rendering.paragon.HologramManager;
import de.jakob.lotm.rendering.paragon.VfxManager;
import de.jakob.lotm.gui.custom.math_maze.MathMazeReopener;
import de.jakob.lotm.gui.custom.characteristic_passing.MythicalRebirthScreen;
import de.jakob.lotm.gui.custom.characteristic_passing.CharacteristicDuelScreen;
import de.jakob.lotm.gui.custom.darkness_bloodline.DarknessBloodlineChoiceScreen;
import de.jakob.lotm.gui.custom.mythical_creature.MythicalCreatureChoiceScreen;
import de.jakob.lotm.gui.custom.artifact_forging.ArtifactForgingScreen;
import de.jakob.lotm.gui.custom.manufacturing.ArtifactDesignNameScreen;
import com.lowdragmc.lowdraglib2.Platform;
import com.lowdragmc.photon.client.fx.*;
import com.lowdragmc.photon.client.gameobject.IFXObject;
import com.lowdragmc.photon.client.gameobject.emitter.beam.BeamEmitter;
import com.lowdragmc.photon.client.gameobject.emitter.data.number.NumberFunction;
import com.lowdragmc.photon.client.gameobject.emitter.data.number.NumberFunctionConfig;
import com.lowdragmc.photon.client.gameobject.emitter.data.number.configurator.NumberFunctionConfigurator;
import com.lowdragmc.photon.client.gameobject.emitter.particle.ParticleEmitter;
import com.lowdragmc.photon.client.gameobject.emitter.trail.TrailEmitter;
import com.zigythebird.playeranimcore.math.Vec3f;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.black_emperor.client.NationModels;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.TyrantVoice;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.VisionaryAbilityMenus;
import de.jakob.lotm.beyonders.acting.ActingCapHelper;
import de.jakob.lotm.beyonders.acting.ActingHelper;
import de.jakob.lotm.attachments.AllyComponent;
import de.jakob.lotm.attachments.DisabledAbilitiesComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.gui.custom.conceal_secret.ConcealSecretScreen;
import de.jakob.lotm.gui.custom.blessing.BlessingMenuScreen;
import de.jakob.lotm.gui.custom.fate.ConnectionOfFateScreen;
import de.jakob.lotm.gui.custom.fate.FateKeeperScreen;
import de.jakob.lotm.gui.custom.misfortune.MisfortunePrepareScreen;
import de.jakob.lotm.gui.custom.misfortune.MisfortuneWheelScreen;
import de.jakob.lotm.gui.custom.passive_luck.PassiveLuckScreen;
import de.jakob.lotm.gui.custom.light_cone.LightConeWorldScreen;
import de.jakob.lotm.gui.custom.global_luck.GlobalLuckMenuScreen;
import de.jakob.lotm.gui.custom.global_luck.PlayerRatesScreen;
import de.jakob.lotm.gui.custom.coordinate_input.CoordinateInputScreen;
import de.jakob.lotm.gui.custom.divination_mislead.DivinationMisleadScreen;
import de.jakob.lotm.gui.custom.introspect.IntrospectScreen;
import de.jakob.lotm.gui.custom.quest.QuestAcceptanceScreen;
import de.jakob.lotm.gui.custom.abolition.AbolishSealScreen;
import de.jakob.lotm.gui.custom.aquatic_life.AquaticLifeScreen;
import de.jakob.lotm.gui.custom.authority.SubAbilityWheelScreen;
import de.jakob.lotm.gui.custom.calamities.CalamitiesScreen;
import de.jakob.lotm.gui.custom.definition.DefinitionScreen;
import de.jakob.lotm.gui.custom.definition.SubstituteExchangeScreen;
import de.jakob.lotm.gui.custom.grimoire.GrimoireScreen;
import de.jakob.lotm.gui.custom.imitation.ImitationScreen;
import de.jakob.lotm.gui.custom.matter_creation.MatterCreationScreen;
import de.jakob.lotm.gui.custom.quest.NpcDialogueScreen;
import de.jakob.lotm.gui.custom.reconstruction.ReconstructionScreen;
import de.jakob.lotm.gui.custom.rhythm_game.RhythmGameScreen;
import de.jakob.lotm.gui.custom.sea_master.SeaMasterMenuScreen;
import de.jakob.lotm.gui.custom.sea_master.SeaReportsScreen;
import de.jakob.lotm.gui.custom.selection_gui.*;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.*;
import de.jakob.lotm.entity.custom.ability_entities.door_pathway.DimensionSightEntity;
import de.jakob.lotm.entity.custom.ability_entities.wheel_of_fortune_pathway.CycleOfFateEntity;
import de.jakob.lotm.network.packets.toClient.moon.OpenMoonChoicePacket;
import de.jakob.lotm.network.packets.toServer.RemoveSpatialCagePacket;
import de.jakob.lotm.network.packets.toServer.ShapeShiftingPlayerModelPacket;
import de.jakob.lotm.beyonders.quest.Quest;
import de.jakob.lotm.beyonders.quest.QuestRegistry;
import de.jakob.lotm.rendering.*;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.rendering.effectRendering.VFXRenderer;
import de.jakob.lotm.rendering.tyrant.NavigationRenderer;
import de.jakob.lotm.rendering.white_tower.DeductionCardRenderer;
import de.jakob.lotm.rendering.white_tower.ObservationRenderer;
import de.jakob.lotm.rendering.white_tower.ReconstructionRenderer;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.ClientBeyonderCache;
import de.jakob.lotm.util.data.ClientSacrificeCache;
import de.jakob.lotm.util.data.ClientSpiritCache;
import de.jakob.lotm.util.helper.AnimationUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.RingExpansionRenderer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Random;
import de.jakob.lotm.beyonders.permanentWounds.WoundData;
import de.jakob.lotm.gui.custom.wounds.WoundScreen;
import net.minecraft.nbt.CompoundTag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Supplier;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class ClientHandler {
    public static Boolean isSpectating = false;
    private static final ArrayList<Double> concealmentSpheres = new ArrayList<>();
    private static final ArrayList<Double> cycleSpheres = new ArrayList<>();
    private static final ArrayList<HashSet<Integer>> cycleMembers = new ArrayList<>();
    private static final HashSet<Integer> bareConcealment = new HashSet<>();
    private static final HashSet<Integer> concealedOthers = new HashSet<>();
    private static float holdCharge;
    private static int holdNeeded;

    private static long holdUpdated;

    public static void handleAbilityFeed(Component message) {
        AbilityMessagesRenderer.push(message);
    }

    public static void handleLocalAbilityFeed(Entity entity, Component message) {
        if (entity == Minecraft.getInstance().player) {
            AbilityMessagesRenderer.push(message);
        }
    }

    public static void handleAbilityStatus(AbilityStatusPacket packet) {
        AbilityMessagesRenderer.status(packet);
    }

    public static void handleObservationTraces(ObservationTracesPacket packet) {
        ObservationRenderer.receive(packet);
    }

    public static void handleDeductionCard(DeductionCardPacket packet) {
        DeductionCardRenderer.show(packet);
    }

    public static void handleReconstruction(ReconstructionPacket packet) {
        ReconstructionRenderer.play(packet);
    }

    public static void handleReconstructionFrames(ReconstructionFramesPacket packet) {
        ReconstructionRenderer.append(packet);
    }

    public static void openReconstruction(int max) {
        Minecraft.getInstance().setScreen(new ReconstructionScreen(max));
    }

    public static void handleNavigation(boolean active, BlockPos target) {
        NavigationRenderer.setTarget(active ? target : null);
    }

    public static void openRhythmGame(int notes) {
        Minecraft.getInstance().setScreen(new RhythmGameScreen(notes));
    }

    public static void openSeaMasterMenu(int mode, List<String> ids, List<String> labels, List<String> extras) {
        Minecraft.getInstance().setScreen(new SeaMasterMenuScreen(mode, ids, labels, extras));
    }

    public static void openMatterCreation() {
        Minecraft.getInstance().setScreen(new MatterCreationScreen());
    }

    public static void openAquaticLife(List<String> designs) {
        Minecraft.getInstance().setScreen(new AquaticLifeScreen(designs));
    }

    public static void openCalamities(List<Boolean> enabled, List<Integer> chances) {
        Minecraft.getInstance().setScreen(new CalamitiesScreen(enabled, chances));
    }

    public static void openSeaReports(OpenSeaReportsPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        List<Component> components = new ArrayList<>();
        for (String json : packet.texts()) {
            Component parsed = Component.Serializer.fromJson(json, minecraft.level.registryAccess());
            components.add(parsed == null ? Component.literal(json) : parsed);
        }
        minecraft.setScreen(new SeaReportsScreen(packet, components));
    }

    public static void setTyrantVoice(int voice) {
        TyrantVoice.clientVoice = voice;
    }

    public static void setHoldCharge(float charge, int needed) {
        holdCharge = charge;
        holdNeeded = needed;
        holdUpdated = System.currentTimeMillis();
    }

    public static boolean remoteHold() {
        return holdNeeded > 0 && System.currentTimeMillis() - holdUpdated < 250;
    }

    public static void syncDimensionSight(SyncDimensionSightPacket packet) {
        if (Minecraft.getInstance().level == null) return;
        if (Minecraft.getInstance().level.getEntity(packet.veil()) instanceof DimensionSightEntity veil) {
            veil.receive(packet);
        }
    }

    public static float holdCharge() {
        return holdCharge;
    }

    public static int holdNeeded() {
        return holdNeeded;
    }

    private static final HashMap<UUID, EntityEffectExecutor> activeEffects = new HashMap<>();
    private static final HashMap<UUID, BlockEffectExecutor> activeBlockEffects = new HashMap<>();
    private static final Map<FX, Map<Integer, FX>> tintedEffects = new WeakHashMap<>();
    public static void openPathwayAuthorityScreen(String pathway) {
        Minecraft.getInstance().setScreen(new PathwayAuthorityScreen(pathway));
    }

    public static void openDefinitionScreen(CompoundTag data) {
        if (Minecraft.getInstance().screen instanceof DefinitionScreen screen) {
            screen.refresh(data);
        } else {
            Minecraft.getInstance().setScreen(new DefinitionScreen(data));
        }
    }

    public static void openSubAbilityWheel(String abilityId, int picked) {
        if (!(LOTMCraft.abilityHandler.getById(abilityId) instanceof SelectableAbility selectable)) return;
        String[] options = selectable.getWheelOptions();
        if (options.length == 0) return;
        Minecraft.getInstance().setScreen(new SubAbilityWheelScreen(abilityId, options, picked));
    }

    public static void applyKingdomModels(CompoundTag data) {
        NationModels.apply(data);
    }

    public static void openSubstituteExchangeScreen(CompoundTag data) {
        Minecraft.getInstance().setScreen(new SubstituteExchangeScreen(data));
    }

    public static void openAbolishSealScreen(CompoundTag data) {
        if (Minecraft.getInstance().screen instanceof AbolishSealScreen screen) {
            screen.refresh(data);
        } else {
            Minecraft.getInstance().setScreen(new AbolishSealScreen(data));
        }
    }

    public static void openSchematicScreen(int hand) {
        Minecraft.getInstance().setScreen(new SchematicScreen(hand));
    }

    public static void openMirrorViewScreen(List<String> mirrors) {
        Minecraft.getInstance().setScreen(new MirrorViewScreen(mirrors));
    }

    public static void openPreciseWeaponization() {
        Minecraft.getInstance().setScreen(new PreciseWeaponizationScreen());
    }

    public static void openImitation() {
        Minecraft.getInstance().setScreen(new ImitationScreen());
    }

    public static void openGrimoire(int index) {
        Minecraft.getInstance().setScreen(new GrimoireScreen(index));
    }

    public static void openCoordinateScreen(Player player, String use) {
        Minecraft.getInstance().setScreen(new CoordinateInputScreen(player, use));
    }

    public static void openSpatialCageScreen(UUID cage, int cost, int seconds) {
        Component message = cost > 0
                ? Component.translatable("ability.lotmcraft.spatial_cage.remove_message", seconds, cost)
                : Component.translatable("ability.lotmcraft.spatial_cage.remove_free", seconds);
        Minecraft.getInstance().setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) PacketHandler.sendToServer(new RemoveSpatialCagePacket(cage));
            Minecraft.getInstance().setScreen(null);
        }, Component.translatable("ability.lotmcraft.spatial_cage.remove_title"), message));
    }

    public static void openMythicalCreatureChoice(String pathway) {
        Minecraft.getInstance().setScreen(new MythicalCreatureChoiceScreen(pathway));
    }

    public static void onCharacteristicPassing(CompoundTag data) {
        Minecraft minecraft = Minecraft.getInstance();
        switch (data.getString("kind")) {
            case "start" -> minecraft.setScreen(new CharacteristicDuelScreen(data.getLong("seed"), data.getString("opponent")));
            case "rebirth" -> minecraft.setScreen(new MythicalRebirthScreen(data.getUUID("giver"), data.getString("giverName"), data.getString("pathway"), data.getInt("sequence")));
            case "end" -> {
                if (minecraft.screen instanceof CharacteristicDuelScreen duel) duel.end();
                if (minecraft.player != null) minecraft.player.displayClientMessage(Component.translatable(data.getString("message")), false);
            }
            default -> {
                if (minecraft.screen instanceof CharacteristicDuelScreen duel) duel.receive(data);
            }
        }
    }

    public static void openMathMaze(List<String> problems, int correct) {
        MathMazeReopener.show(problems, correct);
    }

    public static void onParagonVfx(ParagonVfxPacket packet) {
        VfxManager.spawn(packet);
    }

    public static void onItemHologram(ItemHologramPacket packet) {
        HologramManager.spawn(packet);
    }

    public static void openArtifactForging(long seed, float threshold) {
        Minecraft.getInstance().setScreen(new ArtifactForgingScreen(seed, threshold));
    }

    public static void openDarknessBloodlineChoice(List<String> pathways) {
        Minecraft.getInstance().setScreen(new DarknessBloodlineChoiceScreen(pathways));
    }

    public static void openWoundInspection(int entityId, CompoundTag data) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || !(minecraft.level.getEntity(entityId) instanceof LivingEntity target)) return;
        minecraft.setScreen(new WoundScreen(target, target == minecraft.player, WoundData.load(data)));
    }

    public static void openConcealSecretScreen(List<String> words) {
        Minecraft.getInstance().setScreen(new ConcealSecretScreen(words));
    }

    public static void openPassiveLuckMenu(OpenPassiveLuckMenuPacket packet) {
        Minecraft.getInstance().setScreen(new PassiveLuckScreen(
                packet.dodge(), packet.disasters(), packet.fortune(), packet.luckOff(), packet.order(), packet.sequence(), packet.dodges()
        ));
    }

    public static void openLightConeWorld(OpenLightConeWorldPacket packet) {
        Minecraft.getInstance().setScreen(new LightConeWorldScreen(packet));
    }

    public static long hideCoordinatesUntil;

    public static void hideCoordinates(int ticks) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || ticks <= 0) {
            hideCoordinatesUntil = 0;
            return;
        }
        hideCoordinatesUntil = minecraft.level.getGameTime() + ticks;
    }

    public static void openFateKeeper(List<String> lines) {
        Minecraft.getInstance().setScreen(new FateKeeperScreen(lines));
    }

    public static void openConnectionOfFate(List<OpenConnectionOfFatePacket.MarkLine> lines) {
        Minecraft.getInstance().setScreen(new ConnectionOfFateScreen(lines));
    }

    public static void openGlobalLuckMenu(int luckMult, int misfortuneMult, int baseGain, int luckChance, int misfortuneChance) {
        Minecraft.getInstance().setScreen(new GlobalLuckMenuScreen(luckMult, misfortuneMult, baseGain, luckChance, misfortuneChance));
    }

    public static void openPlayerRates(OpenPlayerRatesPacket packet) {
        Minecraft.getInstance().setScreen(new PlayerRatesScreen(packet));
    }

    public static void openMisfortuneGift(OpenMisfortuneGiftPacket packet) {
        Minecraft.getInstance().setScreen(packet.prepare()
                ? new MisfortunePrepareScreen(packet.bits(), packet.together(), packet.cap(), packet.line(), packet.lines())
                : new MisfortuneWheelScreen(packet.bits(), packet.together()));
    }

    public static void openBlessingMenu(OpenBlessingMenuPacket packet) {
        Minecraft.getInstance().setScreen(new BlessingMenuScreen(packet.kind(), packet.sequence(), packet.casterSequence(), packet.luck()));
    }

    public static void openArtifactDesignNameScreen(int index, String name) {
        Minecraft.getInstance().setScreen(new ArtifactDesignNameScreen(index, name));
    }

    public static void openDivinationMisleadScreen(List<String> lines) {
        Minecraft.getInstance().setScreen(new DivinationMisleadScreen(lines));
    }

    public static void syncLivingEntityBeyonderData(SyncLivingEntityBeyonderDataPacket packet) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return;

        Entity entity = level.getEntity(packet.entityId());
        if (entity instanceof LivingEntity living) {
            ClientBeyonderCache.updateData(
                    living.getUUID(),
                    packet.pathway(),
                    packet.sequence(),
                    packet.spirituality(),
                    false,
                    false,
                    0.0f,
                    0
            );
        }
    }

    public static void closeGUI() {
        Minecraft.getInstance().setScreen(null);
    }

    public static Minecraft getMinecraftInstance() {
        return Minecraft.getInstance();
    }

    public static void handleSyncPlayerData(SyncPlayerActingDataPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = Minecraft.getInstance().player;
            if (player != null) {
                player.getPersistentData().put(ActingHelper.NBT_UNLOCKED_KEY, payload.data());
            }
        });
    }

    public static void reloadChunks(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        Minecraft.getInstance().levelRenderer.setBlocksDirty(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public static void syncSpectatingAbility(SyncSpectatingAbilityPacket packet, Player player) {
        if(packet.active()) {
            Level level = Minecraft.getInstance().level;
            if (level == null) return;

            Entity entity = packet.entityId() == -1 ? null : level.getEntity(packet.entityId());
            LivingEntity living = entity instanceof LivingEntity ? (LivingEntity) entity : null;
            SpectatingOverlayRenderer.entitiesLookedAtByPlayerWithActiveSpectating.put(player.getUUID(), living);
            isSpectating = true;
        }
        else {
            SpectatingOverlayRenderer.entitiesLookedAtByPlayerWithActiveSpectating.remove(player.getUUID());
            isSpectating = false;
        }
    }
    public static void syncSpiritVisionAbility(SyncSpiritVisionAbilityPacket packet, Player player) {
        if(packet.active()) {
            Level level = Minecraft.getInstance().level;
            if (level == null) return;

            Entity entity = packet.entityId() == -1 ? null : level.getEntity(packet.entityId());
            LivingEntity living = entity instanceof LivingEntity ? (LivingEntity) entity : null;
            SpiritVisionOverlayRenderer.entitiesLookedAt.put(player.getUUID(), living);
        }
        else {
            SpiritVisionOverlayRenderer.entitiesLookedAt.remove(player.getUUID());
        }
    }

    public static void playActingEffect() {
        Player player = Minecraft.getInstance().player;
        ClientLevel level = Minecraft.getInstance().level;
        ParticleUtil.spawnParticles(level, ParticleTypes.END_ROD, player.getEyePosition(), 60, .7, .1);
        player.level().playSound(player, BlockPos.containing(player.getEyePosition()), SoundEvents.ENCHANTMENT_TABLE_USE, player.getSoundSource(), .5f, 1);
    }

    public static void syncEyeOfDeathAbility(SyncEyeOfDeathAbilityPacket packet, Player player) {
        if (packet.active()) {
            Level level = Minecraft.getInstance().level;
            if (level == null) return;

            Entity entity = packet.entityId() == -1 ? null : level.getEntity(packet.entityId());
            LivingEntity living = entity instanceof LivingEntity ? (LivingEntity) entity : null;
            EyeOfDeathOverlayRenderer.entitiesLookedAt.put(player.getUUID(), living);
        } else {
            EyeOfDeathOverlayRenderer.entitiesLookedAt.remove(player.getUUID());
        }
    }

    public static void handleRingPacket(RingEffectPacket packet) {
        RingExpansionRenderer.handleRingEffectPacket(packet);
    }

    public static void syncTelepathyAbility(SyncTelepathyAbilityPacket packet, Player player) {
        if(packet.active()) {
            Level level = Minecraft.getInstance().level;
            if (level == null) return;

            TelepathyOverlayRenderer.entitiesLookedAtByPlayerWithActiveTelepathy.put(player.getUUID(), packet.goalNames());
        }
        else {
            TelepathyOverlayRenderer.entitiesLookedAtByPlayerWithActiveTelepathy.remove(player.getUUID());
        }
    }

    private static float shakeIntensity = 0;
    private static int shakeDuration = 0;
    private static final Random random = new Random();

    public static void applyCameraShake(float intensity, int duration) {
        shakeIntensity = intensity;
        shakeDuration = duration;
    }

    public static void applyCameraShakeToPlayersInRadius(float intensity, int duration, ClientLevel level, Vec3 center, float radius) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;

        if (player.position().distanceTo(new Vec3(center.x(), center.y(), center.z())) <= radius && level == Minecraft.getInstance().level) {
            applyCameraShake(intensity, duration);
        }
    }

    public static void applyCameraShakeToPlayer(float intensity, int duration, Player player) {
        if(Minecraft.getInstance().player == null) return;
        if(player.getUUID().equals(Minecraft.getInstance().player.getUUID())) {
             applyCameraShake(intensity, duration);
        }
    }

    @SubscribeEvent
    public static void onCameraSetup(ViewportEvent.ComputeCameraAngles event) {
        if (shakeDuration > 0) {
            float currentIntensity = shakeIntensity * (shakeDuration / 20f); // Fade out

            float shakeX = (random.nextFloat() - 0.5f) * currentIntensity;
            float shakeY = (random.nextFloat() - 0.5f) * currentIntensity;
            float shakeZ = (random.nextFloat() - 0.5f) * currentIntensity * 0.5f; // Less roll

            event.setPitch((float) (event.getPitch() + shakeX));
            event.setYaw((float) (event.getYaw() + shakeY));
            event.setRoll((float) (event.getRoll() + shakeZ));

            shakeDuration--;
        }
    }

    public static void syncSelectedMarionette(SyncSelectedMarionettePacket packet, Player player) {
        if(packet.active()) {
            MarionettePanelRenderer.currentMarionette.put(
                    player.getUUID(),
                    new MarionettePanelRenderer.MarionetteInfos(
                            packet.name(),
                            packet.health(),
                            packet.maxHealth(),
                            packet.hasWorm()
                    )
            );
        }
        else {
            MarionettePanelRenderer.currentMarionette.remove(player.getUUID());
        }
    }

    public static void handleTransformationPacket(SyncTransformationPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        Entity entity = level.getEntity(packet.entityId());
        if(entity == null) {
            return;
        }

        entity.getData(ModAttachments.TRANSFORMATION_COMPONENT.get()).setTransformed(packet.isTransformed());
        entity.getData(ModAttachments.TRANSFORMATION_COMPONENT.get()).setTransformationIndex(packet.transformationIndex());
        entity.getData(ModAttachments.TRANSFORMATION_COMPONENT.get()).setAdditionalData(packet.additionalData());
    }

    public static void changeToThirdPerson(LivingEntity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        if(minecraft.player == entity)
            minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
    }

    public static void changeToFirstPerson(LivingEntity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        if(minecraft.player == entity)
            minecraft.options.setCameraType(CameraType.FIRST_PERSON);
    }

    public static void handleShaderPacket(SyncShaderPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        Entity entity = level.getEntity(packet.entityId());
        if(entity == null) {
            return;
        }

        entity.getData(ModAttachments.SHADER_COMPONENT.get()).setShaderActive(packet.shaderActive());
        entity.getData(ModAttachments.SHADER_COMPONENT.get()).setShaderIndex(packet.shaderIndex());
    }

    public static void handleFogPacket(SyncFogPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        Entity entity = level.getEntity(packet.entityId());
        if(entity == null) {
            return;
        }

        entity.getData(ModAttachments.FOG_COMPONENT.get()).apply(packet.active(), packet.index(), new Vec3f(packet.red(), packet.green(), packet.blue()), packet.durationMillis());
    }

    private static final HashSet<Integer> distortionHidden = new HashSet<>();

    public static void setDistortionHidden(List<Integer> ids) {
        distortionHidden.clear();
        if (ids != null) distortionHidden.addAll(ids);
    }

    public static void setOrderSightTargets(List<Integer> ids) {
        OrderSightRenderLayer.activeOrderSight.clear();
        if (ids != null) OrderSightRenderLayer.activeOrderSight.addAll(ids);
    }

    public static void setConcealmentSpheres(List<Double> packed, List<Integer> bare, List<Integer> concealed) {
        concealmentSpheres.clear();
        bareConcealment.clear();
        concealedOthers.clear();
        if (packed != null) concealmentSpheres.addAll(packed);
        if (bare != null) bareConcealment.addAll(bare);
        if (concealed != null) concealedOthers.addAll(concealed);
    }

    public static final int VEIL_STRIDE = 8;

    public static List<Double> concealmentSpheres() {
        return concealmentSpheres;
    }

    public static boolean concealmentHides(Entity entity) {
        if (distortionHidden.contains(entity.getId())) return true;
        if (concealedOthers.contains(entity.getId())) return true;
        if (bareConcealment.contains(entity.getId())) return false;
        return concealmentHides(entity.getX(), entity.getY(), entity.getZ());
    }

    public static boolean concealmentHides(double x, double y, double z) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        for (int i = 0; i + VEIL_STRIDE - 1 < concealmentSpheres.size(); i += VEIL_STRIDE) {
            if (concealmentSpheres.get(i + 4) < 0.5 || !insideVeil(i, x, y, z)) continue;
            boolean ground = concealmentSpheres.get(i + 5) > 0.5;
            boolean affected = concealmentSpheres.get(i + 7) > 0.5;
            if (!ground && affected && insideVeil(i, camera.x, camera.y, camera.z)) continue;
            return true;
        }
        return false;
    }

    public static boolean concealmentMutes(double x, double y, double z) {
        if (concealmentHides(x, y, z)) return true;
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        for (int i = 0; i + VEIL_STRIDE - 1 < concealmentSpheres.size(); i += VEIL_STRIDE) {
            if (concealmentSpheres.get(i + 5) > 0.5 || concealmentSpheres.get(i + 7) < 0.5) continue;
            if (insideVeil(i, camera.x, camera.y, camera.z) && !insideVeil(i, x, y, z)) return true;
        }
        return false;
    }

    public static void setCycleSpheres(List<Double> packed, List<Integer> members) {
        cycleSpheres.clear();
        cycleMembers.clear();
        if (packed != null) cycleSpheres.addAll(packed);
        int cursor = 0;
        int spheres = cycleSpheres.size() / 5;
        for (int i = 0; i < spheres; i++) {
            HashSet<Integer> ids = new HashSet<>();
            int count = members != null && cursor < members.size() ? members.get(cursor++) : 0;
            for (int n = 0; n < count && members != null && cursor < members.size(); n++) ids.add(members.get(cursor++));
            cycleMembers.add(ids);
        }
    }

    public static boolean cycleHides(Entity entity) {
        Entity viewer = Minecraft.getInstance().getCameraEntity();
        if (viewer == null || viewer == entity) return false;
        if (entity instanceof CycleOfFateEntity) {
            int sphere = sphereHolding(entity);
            return sphere >= 0 && !inSphere(sphere, viewer);
        }
        return sidesDiffer(viewer, entity);
    }

    public static boolean cycleHidesPoint(double x, double y, double z) {
        Entity viewer = Minecraft.getInstance().getCameraEntity();
        if (viewer == null) return false;
        int spheres = cycleSpheres.size() / 5;
        for (int i = 0; i < spheres; i++) {
            if (inSphere(i, viewer) != inPoint(i, x, y, z)) return true;
        }
        return false;
    }

    private static int sphereHolding(Entity entity) {
        int spheres = cycleSpheres.size() / 5;
        int found = -1;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < spheres; i++) {
            if (!inPoint(i, entity.getX(), entity.getY(), entity.getZ())) continue;
            int index = i * 5;
            double dx = entity.getX() - cycleSpheres.get(index);
            double dy = entity.getY() - cycleSpheres.get(index + 1);
            double dz = entity.getZ() - cycleSpheres.get(index + 2);
            double distance = dx * dx + dy * dy + dz * dz;
            if (distance < best) {
                best = distance;
                found = i;
            }
        }
        return found;
    }

    private static boolean sidesDiffer(Entity viewer, Entity target) {
        int spheres = cycleSpheres.size() / 5;
        for (int i = 0; i < spheres; i++) {
            if (inSphere(i, viewer) != inSphere(i, target)) return true;
        }
        return false;
    }

    private static boolean inSphere(int sphere, Entity entity) {
        if (sphere < cycleMembers.size() && cycleMembers.get(sphere).contains(entity.getId())) return true;
        if (closed(sphere)) return false;
        return inPoint(sphere, entity.getX(), entity.getY(), entity.getZ());
    }

    private static boolean closed(int sphere) {
        int index = sphere * 5 + 4;
        return index < cycleSpheres.size() && cycleSpheres.get(index) > 0.5;
    }

    private static boolean inPoint(int sphere, double x, double y, double z) {
        int index = sphere * 5;
        double dx = x - cycleSpheres.get(index);
        double dy = y - cycleSpheres.get(index + 1);
        double dz = z - cycleSpheres.get(index + 2);
        double radius = cycleSpheres.get(index + 3);
        return dx * dx + dy * dy + dz * dz < radius * radius;
    }

    private static boolean insideVeil(int index, double x, double y, double z) {
        double dx = x - concealmentSpheres.get(index);
        double dy = y - concealmentSpheres.get(index + 1);
        double dz = z - concealmentSpheres.get(index + 2);
        double radius = concealmentSpheres.get(index + 3);
        return dx * dx + dy * dy + dz * dz < radius * radius;
    }

    public static void addEffect(AddEffectPacket packet) {
        LivingEntity entity = null;
        if (packet.entityId() != AddEffectPacket.NO_ENTITY && Minecraft.getInstance().level != null) {
            var raw = Minecraft.getInstance().level.getEntity(packet.entityId());
            if (raw instanceof LivingEntity le) entity = le;
        }

        Integer duration = packet.duration() == AddEffectPacket.NO_DURATION_OVERRIDE ? null : packet.duration();
        Boolean infinite = packet.infiniteOverridden() ? packet.infinite() : null;
        EffectParams overrides = new EffectParams(duration, infinite, packet.params());

        VFXRenderer.addActiveEffect(packet.effectId(), packet.index(),
                packet.x(), packet.y(), packet.z(), entity, packet.followEntity(), overrides);
    }

    public static void updateEffectPosition(UUID effectId, double x, double y, double z) {
        VFXRenderer.updateEffectPosition(effectId, x, y, z);
    }

    public static void cancelEffect(UUID effectId) {
        VFXRenderer.cancelEffect(effectId);
    }

    public static void cancelEffectsNear(double x, double y, double z, double radius) {
        VFXRenderer.cancelEffectsNear(x, y, z, radius);
    }

    public static void handleReplicationAnalysis(ReplicationAnalysisPacket packet) {
        ReplicationOverlayRenderer.update(packet);
    }

    public static void syncDecryptionAbility(SyncDecryptionLookedAtEntitiesAbilityPacket packet, Player player) {
        if(packet.active()) {
            DecryptionRenderLayer.activeDecryption.add(player.getUUID());
            Level level = Minecraft.getInstance().level;
            if (level == null) return;

            Entity entity = packet.entityId() == -1 ? null : level.getEntity(packet.entityId());
            LivingEntity living = entity instanceof LivingEntity ? (LivingEntity) entity : null;
            DecryptionOverlayRenderer.entitiesLookedAtByPlayerWithActiveDecryption.put(player.getUUID(), living);
        }
        else {
            DecryptionRenderLayer.activeDecryption.remove(player.getUUID());
            DecryptionOverlayRenderer.entitiesLookedAtByPlayerWithActiveDecryption.remove(player.getUUID());
        }
    }

    public static void syncDiscernmentAbility(StartStopDiscernmentPacket packet, Player player) {
        if(packet.active()) {
           DiscernmentRenderer.activeDiscernment.put(player.getUUID(), packet.range());
        }
        else {
            DiscernmentRenderer.activeDiscernment.remove(player.getUUID());
        }
    }

    public static void handleSanityPacket(SyncSanityPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        Entity entity = level.getEntity(packet.entityId());
        if(entity == null) {
            return;
        }
        entity.getData(ModAttachments.SANITY_COMPONENT.get()).setSanity(packet.sanity());
    }

    public static void handleSkillScalingPacket(SyncSkillScalingPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        Entity entity = level.getEntity(packet.entityId());
        if(entity == null) {
            return;
        }
        var component = entity.getData(ModAttachments.SKILL_SCALING_COMPONENT.get());

        component.setScalingToSkill(packet.scaleToSkill())
                .setPath(packet.path())
                .setSeq(packet.seq());
    }

    public static void handleAllyPacket(SyncAllyDataPacket packet) {
        if (Minecraft.getInstance().player != null) {
            AllyComponent newComponent = new AllyComponent(packet.allies(), packet.requests());
            newComponent = de.jakob.lotm.rendering.error.ErrorClientHandler.withFakeAllies(newComponent);
            Minecraft.getInstance().player.setData(ModAttachments.ALLY_COMPONENT.get(), newComponent);
        }
    }

    public static void handleDarknessEffectPacket(boolean restore, List<BlockPos> blockPositions, int waveNumber) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        if (!restore) {
            // Turn blocks black client-side
            for (BlockPos pos : blockPositions) {
                level.setBlock(pos, ModBlocks.SOLID_VOID.get().defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
            }
        } else {
            // Force client to re-sync these blocks from server
            for (BlockPos pos : blockPositions) {
                // Remove the fake block and request update from server
                level.setBlock(pos, level.getBlockState(pos), Block.UPDATE_ALL);
            }
        }
    }

    public static void handleHotGroundEffectPacket(boolean restore, List<BlockPos> blockPositions, int waveNumber) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        if (!restore) {
            // Turn blocks black client-side
            for (BlockPos pos : blockPositions) {
                level.setBlock(pos, Blocks.MAGMA_BLOCK.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
            }
        } else {
            // Force client to re-sync these blocks from server
            for (BlockPos pos : blockPositions) {
                // Remove the fake block and request update from server
                level.setBlock(pos, level.getBlockState(pos), Block.UPDATE_ALL);
            }
        }
    }

    public static void hideGUI() {
        Minecraft.getInstance().options.hideGui = true;
    }

    public static void showGui() {
        Minecraft.getInstance().options.hideGui = false;
    }

    public static void useAbility(UseAbilityPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        de.jakob.lotm.beyonders.abilities.error.handler.ErrorClientFlags.lastOwnAbilityUse = level.getGameTime();

        Entity entity = level.getEntity(packet.entityId());
        if(!(entity instanceof LivingEntity living)) {
            return;
        }

        Ability ability = LOTMCraft.abilityHandler.getById(packet.abilityId());
        if(ability == null) {
            return;
        }

        if(ability instanceof SelectableAbility selectableAbility) {
            selectableAbility.onClientAbilityUse(level, living, packet.subAbility());
            return;
        }

        ability.onAbilityUse(level, living);
    }

    public static void handleSyncAbilityWheelDataPacket(SyncAbilityWheelDataToIntrospectPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof IntrospectScreen screen) {
            screen.setAbilityWheelSlots(packet.abilityIds());
            screen.setWheelPage(packet.activeWheel(), packet.wheelCount());
        }
    }

    public static void handleUpdateAbilityBarPacket(ArrayList<String> abilities) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof IntrospectScreen screen) {
            screen.setAbilityBarSlots(abilities);
        }
    }

    public static void handleFireEffectPacket(boolean restore, List<BlockPos> blockPositions, int waveNumber) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        if (!restore) {
            // Turn blocks black client-side
            for (BlockPos pos : blockPositions) {
                level.setBlock(pos, Blocks.FIRE.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
            }
        } else {
            // Force client to re-sync these blocks from server
            for (BlockPos pos : blockPositions) {
                // Remove the fake block and request update from server
                level.setBlock(pos, level.getBlockState(pos), Block.UPDATE_ALL);
            }
        }
    }

    public static void handleQuestScreenPacket(OpenQuestAcceptanceScreenPacket packet) {
        Quest quest = QuestRegistry.getQuest(packet.questId());
        if (quest == null) {
            return;
        }

        Component questName = quest.getName();
        Component questDescription = quest.getDescription();

        Minecraft.getInstance().setScreen(new QuestAcceptanceScreen(
                packet.questId(),
                questName,
                questDescription,
                packet.rewards(),
                packet.digestionReward(),
                packet.questSequence(),
                packet.npcId()
        ));
    }

    public static void handleNpcDialoguePacket(OpenNpcDialoguePacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof NpcDialogueScreen screen && screen.npcId() == packet.npcId()) {
            screen.update(packet);
        } else {
            mc.setScreen(new NpcDialogueScreen(packet));
        }
    }

    public static Player getPlayer() {
        return Minecraft.getInstance().player;
    }

    public static void handlePlayerDivinationScreenPacket(OpenPlayerDivinationScreenPacket packet) {
        Minecraft.getInstance().setScreen(new PlayerSelectionGui(packet.players(), packet.types()));
    }

    public static void openPsychologicalCueExplanation() {
        Minecraft.getInstance().setScreen(VisionaryAbilityMenus.createPsychologicalCueAbilityMenu(Minecraft.getInstance().screen));
    }

    public static void openStoryWritingExplanation() {
        Minecraft.getInstance().setScreen(VisionaryAbilityMenus.createStoryWritingAbilityMenu(Minecraft.getInstance().screen));
    }

    public static void handleStructureDivinationScreenPacket(OpenStructureDivinationScreenPacket packet) {
        Minecraft.getInstance().setScreen(new StructureSelectionGui(packet.structureIds()));
    }

    public static void handleBiomeDivinationScreenPacket(OpenBiomeDivinationScreenPacket packet) {
        Minecraft.getInstance().setScreen(new BiomeSelectionGui(packet.biomeIds()));
    }

    public static void openMoonChoice(OpenMoonChoicePacket packet) {
        Minecraft.getInstance().setScreen(new MoonChoiceGui(packet));
    }

    public static void handleMotherFormScreenPacket(de.jakob.lotm.network.packets.toClient.OpenMotherFormScreenPacket packet) {
        Minecraft.getInstance().setScreen(new de.jakob.lotm.gui.custom.selection_gui.MotherFormSelectionGui(packet.forms()));
    }

    public static void handleShapeShiftingScreenPacket(OpenShapeShiftingScreenPacket packet) {
        Minecraft.getInstance().setScreen(new ShapeShiftingSelectionGui(packet.entityTypes()));
    }

    public static void handleWanderingSelectionScreenPacket(OpenWanderingSelectionScreenPacket packet) {
        Minecraft.getInstance().setScreen(new WanderingSelectionGui(packet.dimensionIds()));
    }

    public static void handleWaypointSelectionScreenPacket(OpenWaypointSelectionScreenPacket packet) {
        Minecraft.getInstance().setScreen(new WaypointMenuScreen(packet.waypoints(), packet.use()));
    }


    public static void handleDiscernmentScreenPacket(OpenDiscernmentScreenPacket packet) {
        Minecraft.getInstance().setScreen(new DiscernmentSelectionGui(packet.saved()));
    }

    public static void handleDisableAbilityUsageForTimePacket(DisableAbilityUsageForTimePacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        Entity entity = level.getEntity(packet.entityId());
        if (!(entity instanceof LivingEntity living)) {
            return;
        }

        DisabledAbilitiesComponent disabledComponent = living.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT);
        disabledComponent.disableAbilityUsageForTime(packet.cause(), packet.ticks(), living);
    }

    public static void handleSyncToggleAbility(SyncToggleAbilityPacket packet, IPayloadContext context) {
        Entity entity = context.player().level().getEntity(packet.entityId());
        Ability ability = LOTMCraft.abilityHandler.getById(packet.abilityId());
        if(!(ability instanceof ToggleAbility toggleAbility) || !(entity instanceof LivingEntity living)) {
            return;
        }



        switch (packet.action()) {
            case 0 -> {
                toggleAbility.updateClientCache(living, true);
                if(entity != Minecraft.getInstance().player) return;
                StatusPanelRenderer.activeToggleAbilities.add(packet.abilityId());
                toggleAbility.start(living.level(), living);
            }
            case 1 -> {
                if(entity != Minecraft.getInstance().player) return;
                toggleAbility.prepareTick(living.level(), living);
            }
            case 2 -> {
                toggleAbility.updateClientCache(living, false);
                if(entity != Minecraft.getInstance().player) return;
                StatusPanelRenderer.activeToggleAbilities.remove(packet.abilityId());
                toggleAbility.stop(living.level(), living);
            }

        }
    }

    public static void handleAddClientSideTagPacket(AddEntityTagPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        Entity entity = level.getEntity(packet.entityId());
        if (entity != null) {
            entity.getTags().add(packet.tag());
        }
    }

    public static void handleSyncWeaknessDetectionPacket(SyncWeaknessDetectionTargetsAbilityPacket packet) {
        WeaknessDetectionRenderLayer.activeWeaknessDetection.clear();
        if (packet.active()) {
            WeaknessDetectionRenderLayer.activeWeaknessDetection.putAll(packet.targets());
        }
    }

    public static void handleDiscernmentDataPacket(SyncDiscernmentDataPacket packet) {
        Entity entity = Minecraft.getInstance().level.getEntity(packet.entityId());
        if(entity == null) {
            return;
        }
        entity.getData(ModAttachments.DISCERNMENT_DATA.get()).setDiscerning(packet.isDiscerning());
    }

    public static void syncKillCount(int killCount) {
        ClientSacrificeCache.setKillCount(killCount);
        if (Minecraft.getInstance().screen instanceof IntrospectScreen screen) {
            screen.updateKillCount(killCount);
        }
    }

    public static void syncSacrificeDuration(int totalTicks) {
        ClientSacrificeCache.setTotalTicks(totalTicks);
        ClientSacrificeCache.setRemainingTicks(totalTicks);
    }

    public static void rigidLock(int ticks) {
        RigidityClientHandler.lock(ticks);
    }

    public static void charmPull(int entityId, float strength, boolean lock) {
        CharmPullClientHandler.pull(entityId, strength, lock);
    }

    public static void syncNightmareState(boolean active) {
        NightmareStateOverlay.active = active;
    }

    public static void handleSpiritChannelingPacket(de.jakob.lotm.network.packets.toClient.SyncSpiritChannelingPacket packet) {
        ClientSpiritCache.setSpiritTypeOrdinal(packet.spiritType());
    }

    public static void handleSyncIntrospectMenuPacket(SyncIntrospectMenuPacket packet, UUID playerUUID) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof IntrospectScreen screen) {
            screen.updateMenuData(packet.sequence(), packet.pathway(), ClientBeyonderCache.getDigestionProgress(playerUUID), packet.sanity(), packet.frenzyStacks(), packet.years());
//            screen.updateMenuData(packet.sequence(), packet.pathway(), ClientBeyonderCache.getDigestionProgress(playerUUID), packet.sanity(), packet.years());
        }
    }

    public static void syncDangerArrowsOverlay(SyncDangerArrowsOverlayPacket packet) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return;

        DangerArrowsOverlay.show(packet.direction(), packet.duration());
    }

    public static void isPlayerModel(String entityType, boolean sequenceRestrict) {
        boolean isPlayerModel = false;

        Level level = Minecraft.getInstance().level;
        if (level != null) {
            String cleanEntityType = entityType;
            if (entityType.indexOf(':') != entityType.lastIndexOf(':')) {
                cleanEntityType = entityType.substring(0, entityType.lastIndexOf(':'));
            }
            EntityType<?> shapeEntity = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(cleanEntityType));
            Entity dummyEntity = shapeEntity.create(level);

            if (dummyEntity instanceof LivingEntity livingEntity) {
                var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(livingEntity);

                if (renderer instanceof LivingEntityRenderer livingRenderer) {
                    isPlayerModel = livingRenderer.getModel() instanceof PlayerModel;
                }
            }
        }
        PacketHandler.sendToServer(new ShapeShiftingPlayerModelPacket(entityType, isPlayerModel, sequenceRestrict));
    }

    public static void handleActingCapPacket(SyncActingCapPacket packet) {
        net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        player.getPersistentData().putFloat(
                ActingCapHelper.CAP_REDUCTION_KEY, packet.capReduction());
        player.getPersistentData().put(
                ActingCapHelper.MISSED_ACTING_KEY, packet.missedActing());
    }
    public static void handleSanityCapPacket(float penalty) {
        net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        player.getPersistentData().putFloat(de.jakob.lotm.util.helper.SanityCapHelper.PENALTY_KEY, penalty);
    }

    public static void handleApotheosisPacket(SyncApotheosisPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        Entity entity = level.getEntity(packet.entityId());
        if (entity instanceof LivingEntity living) {
            var component = living.getData(ModAttachments.APOTHEOSIS_COMPONENT);
            component.setApotheosisTicksLeft(packet.ticks());
            component.setTotalTicks(packet.total());
            component.setPathway(packet.pathway());
            component.setAnchor(new net.minecraft.world.phys.Vec3(packet.anchorX(), packet.anchorY(), packet.anchorZ()));
        }

        de.jakob.lotm.rendering.ascension.ApotheosisClient.handle(packet);
    }

    public static void playAnimation(PlayAnimationPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        Entity entity = level.getEntity(packet.playerId());
        if(!(entity instanceof AbstractClientPlayer player)) {
            return;
        }

        AnimationUtil.playAnimation(player, AnimationUtil.getResourceLocationById(packet.animId()));
    }

    public static void handleSyncHistoricalVoidSummoningCountPacket(SyncHistoricalVoidSummoningCountPacket packet) {
        getPlayer().getData(ModAttachments.HISTORICAL_VOID_COMPONENT).summonedCount = packet.amount();
    }

    public static Entity getById(int entityId) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return null;

        return level.getEntity(entityId);
    }

    public static void handleParticleBatch(ParticleBatchPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) return;
        Vec3 viewer = Vec3.atCenterOf(mc.player.blockPosition());
        float[] points = packet.points();
        float speed = packet.speed();
        try {
            for (int i = 0; i + 5 < points.length; i += 6) {
                double x = packet.x() + points[i];
                double y = packet.y() + points[i + 1];
                double z = packet.z() + points[i + 2];
                if (viewer.distanceToSqr(x, y, z) >= 1024) continue;
                float dx = points[i + 3];
                float dy = points[i + 4];
                float dz = points[i + 5];
                if (packet.count() == 0) {
                    level.addParticle(packet.particle(), false, x, y, z, speed * dx, speed * dy, speed * dz);
                } else {
                    for (int k = 0; k < packet.count(); k++) {
                        level.addParticle(packet.particle(), false,
                                x + level.random.nextGaussian() * dx,
                                y + level.random.nextGaussian() * dy,
                                z + level.random.nextGaussian() * dz,
                                level.random.nextGaussian() * speed,
                                level.random.nextGaussian() * speed,
                                level.random.nextGaussian() * speed);
                    }
                }
            }
        } catch (Throwable t) {
            LOTMCraft.LOGGER.warn("Could not spawn particle batch {}", packet.particle(), t);
        }
    }

    public static void playPhotonBlockEffect(PlayPhotonBlockEffectPacket packet) {
        FX fx = FXHelper.getFX(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, packet.effectPath()));
        if (fx != null) {
            BlockEffectExecutor fxExecutor = packet.checkState()
                    ? new BlockEffectExecutor(fx, Minecraft.getInstance().level, packet.pos())
                    : new StableBlockEffectExecutor(fx, Minecraft.getInstance().level, packet.pos());
            fxExecutor.setOffset(packet.xOffset(), packet.yOffset(), packet.zOffset());
            if(packet.scaleVector() != null) {
                fxExecutor.setScale(packet.scaleVector().x(), packet.scaleVector().y(), packet.scaleVector().z());
            } else {
                fxExecutor.setScale(packet.scale(), packet.scale(), packet.scale());
            }
            if(packet.rot() != null) {
                fxExecutor.setRotation(packet.rot());
            }
            fxExecutor.setCheckState(packet.checkState());
            fxExecutor.setAllowMulti(packet.allowMulti());
            fxExecutor.start();
        }

    }

    /** O pacote de cada efeito cancelável, para recriá-lo quando o pedaço do mundo volta a carregar */
    private static final HashMap<UUID, PlayCancellablePhotonBlockEffectPacket> blockEffectPackets = new HashMap<>();
    /** Efeitos parados porque o pedaço do mundo onde estão descarregou */
    private static final java.util.Set<UUID> suspendedBlockEffects = new java.util.HashSet<>();

    public static void playCancellablePhotonBlockEffect(PlayCancellablePhotonBlockEffectPacket packet) {
        destroyBlockEffect(packet.effectUUID());
        blockEffectPackets.put(packet.effectUUID(), packet);
        if (Minecraft.getInstance().level != null && Minecraft.getInstance().level.isLoaded(packet.pos())) {
            startCancellableBlockEffect(packet);
        } else {
            suspendedBlockEffects.add(packet.effectUUID());
        }
    }

    private static void startCancellableBlockEffect(PlayCancellablePhotonBlockEffectPacket packet) {
        FX fx = FXHelper.getFX(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, packet.effectPath()));
        if (fx != null) {
            BlockEffectExecutor fxExecutor = packet.checkState()
                    ? new BlockEffectExecutor(fx, Minecraft.getInstance().level, packet.pos())
                    : new StableBlockEffectExecutor(fx, Minecraft.getInstance().level, packet.pos());
            fxExecutor.setOffset(packet.xOffset(), packet.yOffset(), packet.zOffset());
            if(packet.scaleVector() != null) {
                fxExecutor.setScale(packet.scaleVector().x(), packet.scaleVector().y(), packet.scaleVector().z());
            } else {
                fxExecutor.setScale(packet.scale(), packet.scale(), packet.scale());
            }
            if(packet.rot() != null) {
                fxExecutor.setRotation(packet.rot());
            }
            fxExecutor.setCheckState(packet.checkState());
            fxExecutor.setAllowMulti(packet.allowMulti());
            fxExecutor.start();
            activeBlockEffects.put(packet.effectUUID(), fxExecutor);
        }
    }

    /** Apaga o efeito na hora, sem deixar restos (o Photon, sozinho, deixa o domo preto quando o pedaço descarrega) */
    private static void destroyBlockEffect(UUID effectUUID) {
        BlockEffectExecutor executor = activeBlockEffects.remove(effectUUID);
        if (executor != null && executor.getRuntime() != null) executor.getRuntime().destroy(true);
    }

    /**
     * A cada tick: um efeito cujo pedaço do mundo descarregou (você se afastou) é apagado por inteiro e fica guardado;
     * quando o pedaço volta a carregar (você voltou), ele é recriado do zero. Se você trocou de mundo, ele é esquecido:
     * o servidor manda de novo quando você voltar para perto.
     */
    public static void tickBlockEffects() {
        if (blockEffectPackets.isEmpty()) return;
        var level = Minecraft.getInstance().level;
        for (UUID id : new java.util.ArrayList<>(blockEffectPackets.keySet())) {
            PlayCancellablePhotonBlockEffectPacket packet = blockEffectPackets.get(id);
            BlockEffectExecutor executor = activeBlockEffects.get(id);
            if (level == null || (executor != null && executor.level != level)) {
                destroyBlockEffect(id);
                blockEffectPackets.remove(id);
                suspendedBlockEffects.remove(id);
                continue;
            }
            boolean loaded = level.isLoaded(packet.pos());
            if (suspendedBlockEffects.contains(id)) {
                if (loaded) {
                    suspendedBlockEffects.remove(id);
                    startCancellableBlockEffect(packet);
                }
            } else if (!loaded) {
                destroyBlockEffect(id);
                suspendedBlockEffects.add(id);
            }
        }
    }

    public static void playPhotonEntityEffect(PlayPhotonEntityEffectPacket packet) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, packet.effectPath());
        FX fx = FXHelper.getFX(id);
        if(fx == null) return;

        Entity entity = getById(packet.entityId());
        if(entity == null) return;

        EntityEffectExecutor executor = new EntityEffectExecutor(fx, Minecraft.getInstance().level, entity, packet.autoRotate() ? EntityEffectExecutor.AutoRotate.LOOK : EntityEffectExecutor.AutoRotate.NONE);
        executor.setScale(packet.scale(), packet.scale(), packet.scale());
        executor.setOffset(packet.xOffset(), packet.yOffset(), packet.zOffset());
        if(packet.rot() != null)  executor.setRotation(packet.rot());
        executor.setAllowMulti(packet.allowMulti());

        executor.start();

        // a start skipped as a duplicate (allowMulti=false) must not replace the running executor under the same id,
        // or cancelling that id would no longer reach the live effect
        if (executor.getRuntime() != null) activeEffects.put(packet.effectUUID(), executor);
    }


    public static void cancelEntityEffect(UUID effectUUID) {
        System.out.println("Canceling effect with UUID: " + effectUUID);
        EntityEffectExecutor executor = activeEffects.get(effectUUID);
        if(executor != null) {
            System.out.println("Found executor for effect UUID: " + effectUUID);
            FXRuntime runtime = executor.getRuntime();
            if (runtime != null) {
                runtime.destroy(true);
            }
            activeEffects.remove(effectUUID);
        }
    }
    public static void cancelBlockEffect(UUID effectUUID) {
        blockEffectPackets.remove(effectUUID);
        suspendedBlockEffects.remove(effectUUID);
        destroyBlockEffect(effectUUID);
    }

    public static void playTintedPhotonEffect(PlayTintedPhotonEffectPacket packet) {
        FX fx = FXHelper.getFX(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, packet.effectPath()));
        ClientLevel level = Minecraft.getInstance().level;
        if (fx == null || level == null) return;

        FX tinted = tintedPhotonEffect(fx, packet.color());
        Vec3 pos = packet.pos();
        Vec3 scale = packet.scale();
        if (packet.entityId() >= 0) {
            Entity entity = level.getEntity(packet.entityId());
            if (entity != null) {
                EntityEffectExecutor executor = new EntityEffectExecutor(tinted, level, entity, EntityEffectExecutor.AutoRotate.NONE);
                executor.setScale(scale.x, scale.y, scale.z);
                executor.setOffset(pos.x, pos.y, pos.z);
                if (packet.rot() != null) executor.setRotation(packet.rot());
                executor.setAllowMulti(true);
                executor.start();
                if (packet.effectUUID() != null && executor.getRuntime() != null) activeEffects.put(packet.effectUUID(), executor);
            }
        } else {
            BlockPos block = BlockPos.containing(pos);
            BlockEffectExecutor executor = new BlockEffectExecutor(tinted, level, block);
            executor.setOffset(pos.x - block.getX() - 0.5, pos.y - block.getY() - 0.5, pos.z - block.getZ() - 0.5);
            executor.setScale(scale.x, scale.y, scale.z);
            if (packet.rot() != null) executor.setRotation(packet.rot());
            executor.setCheckState(false);
            executor.setAllowMulti(true);
            executor.start();
            if (packet.effectUUID() != null) activeBlockEffects.put(packet.effectUUID(), executor);
        }
    }

    public static void followEffect(int effectId, Entity entity, float scale, float power) {
        VFXRenderer.addFollowingEffect(effectId, entity, EffectParams.ofParams(scale, power));
    }

    public static FX tintedPhotonEffect(FX fx, int color) {
        return tintedEffects.computeIfAbsent(fx, key -> new HashMap<>()).computeIfAbsent(color, key -> {
            FX copy = new FX();
            copy.setFxLocation(fx.getFxLocation());
            copy.deserializeNBT(Platform.getFrozenRegistry(), fx.serializeNBT(Platform.getFrozenRegistry()));
            for (IFXObject object : copy.getFxData().objects()) {
                if (object instanceof ParticleEmitter emitter) {
                    emitter.config.setStartColor(tint(emitter.config.getStartColor(), color));
                } else if (object instanceof TrailEmitter trail) {
                    trail.config.setColorOverTrail(tint(trail.config.getColorOverTrail(), color));
                } else if (object instanceof BeamEmitter beam) {
                    beam.getConfig().setColor(tint(beam.getConfig().getColor(), color));
                }
            }
            return copy;
        });
    }

    private static NumberFunction tint(NumberFunction base, int color) {
        return base == null ? NumberFunction.color(0xFF000000 | color) : new TintedColor(base, color);
    }

    public static void handleControllingSync(SyncControllingPacket packet) {
        Player player = getPlayer();
        if(player == null) return;

        player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT).setControlling(packet.isControlling());
        player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT).setControlledEntityPathway(packet.controlledEntityPathway());
        player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT).setControlledEntitySequence(packet.controlledEntitySequence());
        player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT).setCanUseOwnAbilities(packet.canUseOwnAbilities());
    }

    private static AABB clientSealBounds = null;
    private static ClientLevel clientSealLevel = null;

    public static void handleSealSync(SyncSealPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        clientSealBounds = payload.sealed()
                ? new AABB(payload.minX(), payload.minY(), payload.minZ(),
                payload.maxX(), payload.maxY(), payload.maxZ())
                : null;
        clientSealLevel = clientSealBounds == null ? null : mc.level;
    }

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        if (clientSealBounds == null) return;
        if (clientSealLevel == null || clientSealLevel != Minecraft.getInstance().level) {
            clientSealBounds = null;
            clientSealLevel = null;
            return;
        }
        SoundInstance sound = event.getSound();
        if (sound == null) return;
        if (!sealMuffles(sound.getSource())) return;

        if (!clientSealBounds.contains(sound.getX(), sound.getY(), sound.getZ())) {
            event.setSound(null);
        }
    }

    private static boolean sealMuffles(SoundSource source) {
        return switch (source) {
            case BLOCKS, HOSTILE, NEUTRAL, PLAYERS -> true;
            default -> false;
        };
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clientSealBounds = null;
        clientSealLevel = null;
        NationModels.clear();
        setDistortionHidden(null);
        setOrderSightTargets(null);
    }

    public static void handleDodgeStarted(int untargetableTicks, int cooldownTicks) {
        DodgeIndicatorOverlay.start(untargetableTicks, cooldownTicks);
    }

    public static void handleCommandMenuData(boolean open, int tab, de.jakob.lotm.gui.custom.command.CommandMenuData data) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof de.jakob.lotm.gui.custom.command.CommandScreen screen) {
            screen.setData(data);
            if (open && tab >= 0) screen.selectTab(tab);
            return;
        }
        if (!open) return;
        mc.setScreen(new de.jakob.lotm.gui.custom.command.CommandScreen(data, tab));
    }

    private record TintedColor(NumberFunction base, int tint) implements NumberFunction {
        @Override
        public Number get(float t, Supplier<Float> lerp) {
            int color = base.get(t, lerp).intValue();
            int red = (color >> 16 & 0xFF) * (tint >> 16 & 0xFF) / 255;
            int green = (color >> 8 & 0xFF) * (tint >> 8 & 0xFF) / 255;
            int blue = (color & 0xFF) * (tint & 0xFF) / 255;
            return color & 0xFF000000 | red << 16 | green << 8 | blue;
        }

        @Override
        public NumberFunction copy() {
            return new TintedColor(base.copy(), tint);
        }

        @Override
        public void loadConfig(NumberFunctionConfig config) {
        }

        @Override
        public void createConfigurator(NumberFunctionConfigurator configurator) {
        }
    }
}
