package de.jakob.lotm.beyonders.abilities.common;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAbility;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAuthorityAbility;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryHandler;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.beyonders.corruption.BeyonderCorruptionData;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.data.ModDataComponents;
import net.minecraft.network.chat.Component;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import de.jakob.lotm.network.packets.handlers.PendingSelectionRequests;
import de.jakob.lotm.network.packets.toClient.*;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PlayerSelectionWorkType;
import de.jakob.lotm.util.data.PlayerInfo;
import de.jakob.lotm.util.scheduling.ClientScheduler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;

public class DivinationAbility extends SelectableAbility {
    public static final Set<UUID> DIVINATION_IMMUNE = Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());
    public static final String STRUCTURE_DIVINATION = "structure_divination";
    public static final String BIOME_DIVINATION = "biome_divination";
    public static final int SELECTION_TIMEOUT_TICKS = 20 * 120;
    private DangerPremonitionDivinationAbility divinationAbility;


    public DivinationAbility(String id) {
        super(id, 1);

        canBeCopied = false;
        canBeUsedByNPC = false;
        cannotBeStolen = true;
        canBeReplicated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() { // Remember to also update Danger Premonitions Requirements when making changes here
        Map<String, Integer> reqs = new HashMap(
                Map.of(
                        "fool", 9,
                        "door", 7,
                        "hermit", 9,
                        "demoness", 7,
                        "wheel_of_fortune", 8,
                        "abyss", 4,
                        "darkness", 4,
                        "twilight_giant", 4
        ));

        for(String pathway : BeyonderData.pathways) {
            if (!reqs.containsKey(pathway) && !pathway.equalsIgnoreCase("death"))
                reqs.put(pathway, 4);
        }

        return reqs;
    }

    @Override
    protected float getSpiritualityCost() {
        return 10;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[] {
                "ability.lotmcraft.divination.danger_premonition",
                "ability.lotmcraft.divination.dream_divination",
                "ability.lotmcraft.divination.structure_divination",
                "ability.lotmcraft.divination.biome_divination",
                "ability.lotmcraft.divination.player_divination",
                "ability.lotmcraft.divination.anti_divination",
                "ability.lotmcraft.divination.characteristic_divination"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        switch(abilityIndex) {
            case 0 -> dangerPremonition(level, entity);
            case 1 -> dreamDivination(level, entity);
            case 2 -> structureDivination(level, entity);
            case 3 -> biomeDivination(level, entity);
            case 4 -> playerDivination(level, entity);
            case 5 -> antiDivination(level, entity);
            case 6 -> characteristicDivination(level, entity);
        }
    }

    private void dangerPremonition(Level level, LivingEntity entity) {
        if(level.isClientSide) return;
        if(divinationAbility == null)
            divinationAbility = (DangerPremonitionDivinationAbility) LOTMCraft.abilityHandler.getById("danger_premonition_divination_ability");

        if(divinationAbility == null) return;

        divinationAbility.useAbility((ServerLevel) level, entity);

    }

    private void dreamDivination(Level level, LivingEntity entity) {
        if(level.isClientSide) {
            return;
        }

        if(!(entity instanceof ServerPlayer player)) {
            return;
        }

        PacketHandler.sendToPlayer(player, new OpenCoordinateScreenPacket("dream_divination"));
    }

    private static final HashMap<UUID, Integer> dreamDivinationUsers = new HashMap<>();
    private static final HashMap<UUID, BlockPos> previousCoordinates = new HashMap<>();

    public static void performDreamDivination(Level level, Player player, BlockPos blockPos) {
        if(!(level instanceof ServerLevel serverLevel)) {
            ClientHandler.hideGUI();
            ClientHandler.changeToThirdPerson(player);
            ClientScheduler.scheduleDelayed(20 * 10, ClientHandler::showGui);
            ClientScheduler.scheduleDelayed(20 * 10, () -> ClientHandler.changeToFirstPerson(player));
            return;
        }

        if(dreamDivinationUsers.containsKey(player.getUUID()) && dreamDivinationUsers.get(player.getUUID()) + 20 * 10 > player.tickCount) {
            return;
        }
        if (player instanceof ServerPlayer serverPlayer && (ConcealmentAuthorityAbility.nearAuthority(serverLevel, blockPos, serverPlayer) || ConcealmentAuthorityAbility.dreamMislead(serverLevel, blockPos))) {
            ConcealmentAuthorityAbility.forceSpiritVision(serverPlayer);
            return;
        }
        dreamDivinationUsers.put(player.getUUID(), player.tickCount);

        TransformationComponent transformationComponent = player.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        transformationComponent.setTransformedAndSync(true, player);
        transformationComponent.setTransformationIndexAndSync(TransformationComponent.TransformationType.DREAM_DIVINATION, player);

        previousCoordinates.put(player.getUUID(), player.blockPosition());

        player.setInvulnerable(true);

        ServerScheduler.scheduleForDuration(0, 1, 20 * 10, () -> {
            player.teleportTo((ServerLevel) level, blockPos.getX() + 0.5, blockPos.getY(), blockPos.getZ() + 0.5, Set.of(), player.getYRot() + 1, player.getXRot());
        }, () -> {
            transformationComponent.setTransformedAndSync(false, player);

            player.teleportTo(serverLevel, previousCoordinates.get(player.getUUID()).getX() + 0.5, previousCoordinates.get(player.getUUID()).getY(), previousCoordinates.get(player.getUUID()).getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot());

            player.setInvulnerable(false);
            dreamDivinationUsers.remove(player.getUUID());
            previousCoordinates.remove(player.getUUID());
        }, serverLevel);

    }

    private void playerDivination(Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) return;

        var server = player.getServer();
        if (server == null) return;

        List<PlayerInfo> players = server.getPlayerList()
                .getPlayers()
                .stream()
                .filter(p -> p != player)
                .filter(p -> !ConcealmentAbility.peaceful(p))
                .filter(p -> !ConcealmentAuthorityAbility.undivinable(p))
                .filter(p -> !DIVINATION_IMMUNE.contains(p.getUUID()))
                .map(p -> new PlayerInfo(p.getUUID(), p.getGameProfile().getName()))
                .toList();

        PacketDistributor.sendToPlayer(
                player,
                new OpenPlayerDivinationScreenPacket(players, PlayerSelectionWorkType.DIVINATION)
        );
    }

    private void structureDivination(Level level, Entity entity) {
        if (!(entity instanceof ServerPlayer player)) return;

        Registry<Structure> registry = player.serverLevel().registryAccess()
                .registry(Registries.STRUCTURE).orElseThrow();

        List<String> structureIds = registry.holders()
                .map(holder -> holder.key().location().toString())
                .filter(id -> !id.contains("uniqueness"))
                .filter(id -> !id.contains("brood_hive"))
                .sorted()
                .toList();

        PendingSelectionRequests.arm(player, STRUCTURE_DIVINATION, SELECTION_TIMEOUT_TICKS, structureIds);
        PacketDistributor.sendToPlayer(
                player,
                new OpenStructureDivinationScreenPacket(structureIds)
        );
    }

    private void antiDivination(Level level, LivingEntity entity) {
        if(level.isClientSide) return;

        if(!(entity instanceof ServerPlayer player)) return;

        level.playSound(null,
                player.blockPosition(),
                SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.BLOCKS,
                10.0f,
                1.0f);
    }

    private void characteristicDivination(Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) return;

        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof BeyonderCharacteristicItem)) stack = player.getOffhandItem();
        if (!(stack.getItem() instanceof BeyonderCharacteristicItem characteristic)) {
            player.sendSystemMessage(Component.translatable("ability.lotmcraft.divination.characteristic.no_item").withColor(0xFF9b6bd6));
            return;
        }

        String pathway = characteristic.getPathway();
        int sequence = characteristic.getSequence();
        String corrupted = BeyonderCorruptionData.corruptionOf(stack);
        CompoundTag imprint = stack.get(ModDataComponents.DEATH_IMPRINT.get());

        player.sendSystemMessage(Component.translatable("ability.lotmcraft.divination.characteristic.header",
                Component.translatable("lotm.sequence." + BeyonderData.pathwayInfos.get(pathway).getRawSequenceName(sequence)), Component.translatable("lotm.pathway." + pathway), sequence).withColor(0xFFb58cff));

        List<String> abilities = LOTMCraft.abilityHandler.getByPathwayAndSequenceExact(pathway, sequence).stream()
                .map(ability -> ability.getId()).sorted().toList();
        player.sendSystemMessage(Component.translatable("ability.lotmcraft.divination.characteristic.abilities",
                joinAbilities(abilities)).withColor(0xFF9b6bd6));

        player.sendSystemMessage(corrupted == null
                ? Component.translatable("ability.lotmcraft.divination.characteristic.clean").withColor(0xFF9b6bd6)
                : Component.translatable("ability.lotmcraft.divination.characteristic.corrupted", Component.translatable("lotm.pathway." + corrupted)).withColor(0xFFd63a3a));

        if (imprint != null) {
            player.sendSystemMessage(Component.translatable("ability.lotmcraft.divination.characteristic.imprint").withColor(0xFFd63a3a));
            CompoundTag permanent = imprint.getCompound("permanent");
            for (String key : permanent.getAllKeys()) {
                player.sendSystemMessage(Component.literal(" - ").append(Component.translatable("lotm.pathway." + key)).append(Component.literal(": "))
                        .append(Component.literal(CorruptionTier.fromLevel(permanent.getInt(key)).name())).withColor(0xFFd63a3a));
            }
            CompoundTag temporary = imprint.getCompound("temporary");
            float meter = 0;
            for (String key : temporary.getAllKeys()) meter += temporary.getFloat(key);
            if (meter > 0) player.sendSystemMessage(Component.translatable("ability.lotmcraft.divination.characteristic.meter", (int) meter).withColor(0xFFd63a3a));
            CompoundTag consumed = imprint.getCompound("abilities");
            if (!consumed.isEmpty()) {
                player.sendSystemMessage(Component.translatable("ability.lotmcraft.divination.characteristic.consumed", joinAbilities(consumed.getAllKeys().stream().sorted().toList())).withColor(0xFFd63a3a));
            }
        }

        int casterSequence = BeyonderData.getSequence(player);
        int gap = casterSequence - sequence + (corrupted != null ? 1 : 0) + (imprint != null ? 1 : 0);
        if (gap <= 0) return;
        player.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, 20 * 5 * gap, Math.min(gap - 1, 4), false, true));
        if (gap >= 3) player.hurt(ModDamageTypes.source(level, ModDamageTypes.LOOSING_CONTROL), 2f * (gap - 2));
        player.sendSystemMessage(Component.translatable("ability.lotmcraft.divination.characteristic.losing_control").withColor(0xFFd63a3a));
    }

    private static Component joinAbilities(List<String> ids) {
        if (ids.isEmpty()) return Component.literal("-");
        MutableComponent joined = Component.empty();
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) joined.append(Component.literal(", "));
            joined.append(Component.translatable("lotmcraft." + ids.get(i)));
        }
        return joined;
    }

    private void biomeDivination(Level level, Entity entity) {
        if (!(entity instanceof ServerPlayer player)) return;

        Registry<Biome> registry = player.serverLevel().registryAccess()
                .registry(Registries.BIOME).orElseThrow();

        List<String> biomeIds = registry.holders()
                .map(holder -> holder.key().location().toString())
                .sorted()
                .toList();

        PendingSelectionRequests.arm(player, BIOME_DIVINATION, SELECTION_TIMEOUT_TICKS, biomeIds);
        PacketDistributor.sendToPlayer(
                player,
                new OpenBiomeDivinationScreenPacket(biomeIds)
        );
    }

    // Search radius in blocks; every sequence reaches at least as far as the one below it
    public static int getDivinationRange(int sequence, double worldBorderSize) {
        return switch (sequence) {
            case 9, 8, 7, 6, 5 -> 500 * (10 - sequence);
            case 4             -> 5000;
            case 3             -> 15000;
            case 2             -> Math.max(30000, (int) (worldBorderSize * 0.001));
            case 1             -> Math.max(60000, (int) (worldBorderSize * 0.01));
            case 0             -> Math.max(600000, (int) (worldBorderSize * 0.1));
            default            -> 100;
        };
    }

    public static void cleanupOnLogout(Player player) {
        if(!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if(previousCoordinates.containsKey(player.getUUID())) {
            player.setInvulnerable(false);
            player.teleportTo(serverLevel, previousCoordinates.get(player.getUUID()).getX() + 0.5, previousCoordinates.get(player.getUUID()).getY(), previousCoordinates.get(player.getUUID()).getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot());
            previousCoordinates.remove(player.getUUID());
        }
        dreamDivinationUsers.remove(player.getUUID());
    }
}
