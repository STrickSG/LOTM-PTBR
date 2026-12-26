package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.beyonders.abilities.paragon.passives.AppraisalPassiveAbility;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.characteristic.PathwayConflicts;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.beyonders.corruption.handlers.CorruptionExposureHandler;
import de.jakob.lotm.beyonders.corruption.source.ArtifactCorruptionSource;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import de.jakob.lotm.block.entity.SealingCaseBlockEntity;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ArtifactInfluenceHandler {
    private static final float USE_INFLUENCE = 15f;
    private static final float CONTAINER_INFLUENCE = 60f;
    private static final float DECAY_PER_SECOND = 2f;
    private static final float SEALED_RATE = 0.5f;
    private static final float AGGREGATION_PER_ARTIFACT = 0.5f;
    private static final double CONTAINER_RADIUS = 8;
    private static final int CONTAINER_INTERVAL = 20 * 60;
    private static final int LEAKING_GRADE = 1;
    private static final int CONTAINER_LEAKING_GRADE = 2;
    private static final int SENTIENT_GRADE = 0;
    private static final float SELF_TRIGGER_SANITY = 0.2f;
    private static final float SELF_TRIGGER_CHANCE = 0.02f;
    private static final float SENTIENT_TRIGGER_CHANCE = 0.005f;
    private static final float SENTIENT_WHISPER_CHANCE = 1f / 45f;
    private static final int CALLING_INTERVAL_SECONDS = 60 * 5;
    private static final double CALLING_RANGE = 128;
    private static final int STARVING_DAMAGE_INTERVAL_SECONDS = 5;
    private static final Set<String> HUNGRY_PATHWAYS = Set.of("mother", "abyss", "red_priest");
    private static final float[] SEALED_SANITY_DRAIN = {0.12f / 60f, 0.06f / 60f, 0.03f / 60f};
    private static final float UNSEALED_SANITY_MULTIPLIER = 3f;
    private static final int[] FEEDING_INTERVAL_SECONDS = {60 * 5, 60 * 10, 60 * 20, 60 * 40};
    private static final String[] DIRECTIONS = {"East", "South-East", "South", "South-West", "West", "North-West", "North", "North-East", "East"};

    private static volatile long serverTime = 0L;

    private static final Map<UUID, Float> influence = new ConcurrentHashMap<>();
    private static final Set<UUID> warned = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> starvingWarned = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, BlockPos> openedContainers = new ConcurrentHashMap<>();

    private ArtifactInfluenceHandler() {
    }

    public static boolean isSealed(ItemStack stack) {
        if (!stack.getOrDefault(ModDataComponents.SEALED_ARTIFACT_SEALED, false)) return false;
        Long until = stack.get(ModDataComponents.SEALED_UNTIL);
        return until == null || serverTime < until;
    }

    public static boolean isArtifact(ItemStack stack) {
        return stack.getItem() instanceof SealedArtifactItem && stack.has(ModDataComponents.SEALED_ARTIFACT_DATA);
    }

    public static boolean isActive(ItemStack stack) {
        return isArtifact(stack) && !isSealed(stack);
    }

    private static ItemStack strongest(Player player) {
        ItemStack best = ItemStack.EMPTY;
        int bestSequence = Integer.MAX_VALUE;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!isArtifact(stack)) continue;
            int sequence = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA).sequence();
            if (sequence < bestSequence || (sequence == bestSequence && isSealed(best) && !isSealed(stack))) {
                bestSequence = sequence;
                best = stack;
            }
        }
        return best;
    }

    private static boolean related(String first, String second) {
        return first.equals(second) || PathwayConflicts.adjacent(first, second);
    }

    private static float rate(ServerPlayer player, String pathway) {
        if (!BeyonderData.isBeyonder(player)) return 1f;
        String own = BeyonderData.getPathway(player, true);
        if (related(own, pathway)) return 1f;
        String nonAdjacent = CorruptionManager.get(player).getNonAdjPathway();
        if (nonAdjacent.isEmpty() || related(nonAdjacent, pathway)) return 2f;
        return 3f;
    }

    private static int carriedArtifacts(Player player) {
        int count = 0;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (isArtifact(inventory.getItem(i))) count++;
        }
        return count;
    }

    private static float aggregation(Player player, ItemStack source) {
        int others = carriedArtifacts(player) - (isArtifact(source) ? 1 : 0);
        return 1f + Math.max(0, others) * AGGREGATION_PER_ARTIFACT;
    }

    public static int amplification(Player player) {
        return Math.max(1, carriedArtifacts(player));
    }

    public static void addInfluence(Player player, float seconds) {
        influence.merge(player.getUUID(), seconds, Float::sum);
    }

    public static void onArtifactUsed(ServerPlayer player, ItemStack stack, SealedArtifactData data) {
        addInfluence(player, USE_INFLUENCE * rate(player, data.pathway()) * (isSealed(stack) ? SEALED_RATE : 1f));
    }

    public static boolean isOverexposed(Player player) {
        ItemStack stack = strongest(player);
        if (stack.isEmpty()) return false;
        int safe = SealedArtifactHandler.getSafeCarrySeconds(SealedArtifactHandler.getGrade(stack.get(ModDataComponents.SEALED_ARTIFACT_DATA).sequence()));
        return influence.getOrDefault(player.getUUID(), 0f) > safe;
    }

    public static boolean refuses(Player player, SealedArtifactData data) {
        if (SealedArtifactHandler.getGrade(data.sequence()) != SENTIENT_GRADE || AppraisalPassiveAbility.immuneTo(player, data.sequence())) return false;
        boolean weaker = !BeyonderData.isBeyonder(player) || BeyonderData.getSequence(player, false, true) > data.sequence();
        return weaker && player.getRandom().nextFloat() < 0.3f;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        serverTime = event.getServer().overworld().getGameTime();
    }

    public static boolean sealExpired(ItemStack stack, long now) {
        Long until = stack.get(ModDataComponents.SEALED_UNTIL);
        return until != null && now >= until;
    }

    public static void breakTimedSeal(ItemStack stack) {
        stack.remove(ModDataComponents.SEALED_ARTIFACT_SEALED);
        stack.remove(ModDataComponents.SEALED_UNTIL);
    }

    private static void expireSeals(ServerPlayer player) {
        long now = player.level().getGameTime();
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!sealExpired(stack, now)) continue;
            breakTimedSeal(stack);
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.artifact_sealing.expired", stack.getHoverName()).withStyle(ChatFormatting.DARK_PURPLE));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        expireSeals(player);
        UUID id = player.getUUID();
        ItemStack stack = strongest(player);
        SealedArtifactData data = stack.isEmpty() ? null : stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);

        boolean immune = data != null && AppraisalPassiveAbility.immuneTo(player, data.sequence());
        feed(player);
        drainSanity(player);

        int safe = data == null || immune ? Integer.MAX_VALUE : SealedArtifactHandler.getSafeCarrySeconds(SealedArtifactHandler.getGrade(data.sequence()));
        if (data == null || safe == Integer.MAX_VALUE) {
            Float current = influence.get(id);
            if (current != null) {
                if (current - DECAY_PER_SECOND <= 0) influence.remove(id);
                else influence.put(id, current - DECAY_PER_SECOND);
            }
            warned.remove(id);
        }
        else {
            float rate = rate(player, data.pathway()) * aggregation(player, stack) * (isSealed(stack) ? SEALED_RATE : 1f);
            float value = influence.merge(id, rate, Float::sum);
            boolean corrupts = BeyonderData.isBeyonder(player) && CorruptionExposureHandler.shouldCorrupt(data.sequence(), BeyonderData.getSequence(player, false, true));
            if (corrupts && value > safe) {
                if (warned.add(id)) AbilityUtil.sendActionBar(player, Component.translatable("lotm.sealed_artifact.overexposed").withStyle(ChatFormatting.DARK_RED));
                ArtifactCorruptionSource.apply(player, data.pathway(), data.sequence(), rate);
            }
            if (value > safe * 2f && CorruptedCharacteristics.isCorrupted(stack)) CorruptedCharacteristics.absorb(player, stack);
        }

        if (data == null || isSealed(stack) || immune) return;
        int grade = SealedArtifactHandler.getGrade(data.sequence());
        if (grade <= LEAKING_GRADE && (player.tickCount / 20) % CALLING_INTERVAL_SECONDS == 0) call(player, data);
        if (grade == SENTIENT_GRADE && player.getRandom().nextFloat() < SENTIENT_WHISPER_CHANCE) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.whisper." + player.getRandom().nextInt(5)));
        }
        boolean lowSanity = player.getData(ModAttachments.SANITY_COMPONENT).getSanity() < SELF_TRIGGER_SANITY;
        if (lowSanity && player.getRandom().nextFloat() < SELF_TRIGGER_CHANCE) selfTrigger(player, LEAKING_GRADE);
        else if (player.getRandom().nextFloat() < SENTIENT_TRIGGER_CHANCE) selfTrigger(player, SENTIENT_GRADE);
    }

    private static void selfTrigger(ServerPlayer player, int maxGrade) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (!isActive(stack)) continue;
            SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
            if (SealedArtifactHandler.getGrade(data.sequence()) > maxGrade || data.abilities().isEmpty() || AppraisalPassiveAbility.immuneTo(player, data.sequence())) continue;
            int selected = Math.min(stack.getOrDefault(ModDataComponents.SEALED_ARTIFACT_SELECTED, 0), data.abilities().size() - 1);
            Ability ability = data.abilities().get(selected);
            AbilityUtil.setArtifactScaling(player, data.pathway(), data.sequence());
            ability.useAbility(player.serverLevel(), player, false, false, true, false);
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.sealed_artifact.self_trigger").withStyle(ChatFormatting.DARK_RED));
            return;
        }
    }

    private static void call(ServerPlayer player, SealedArtifactData data) {
        ServerLevel level = player.serverLevel();
        AABB area = player.getBoundingBox().inflate(CALLING_RANGE);
        Entity nearest = null;
        double best = CALLING_RANGE * CALLING_RANGE;
        for (Entity entity : level.getEntities(player, area, entity -> holdsPathway(entity, data.pathway()))) {
            double distance = entity.distanceToSqr(player);
            if (distance < best) {
                best = distance;
                nearest = entity;
            }
        }
        if (nearest == null) return;
        Vec3 offset = nearest.position().subtract(player.position());
        double angle = Math.toDegrees(Math.atan2(offset.z, offset.x));
        if (angle < 0) angle += 360;
        String direction = DIRECTIONS[(int) Math.floor((angle + 22.5) / 45)];
        AbilityUtil.sendActionBar(player, Component.translatable("lotm.sealed_artifact.calling", de.jakob.lotm.util.LotmText.trc(direction), (int) Math.sqrt(best)).withStyle(ChatFormatting.DARK_PURPLE));
    }

    private static boolean holdsPathway(Entity entity, String pathway) {
        if (entity instanceof ItemEntity item) return item.getItem().getItem() instanceof BeyonderCharacteristicItem characteristic && characteristic.getPathway().equals(pathway);
        if (entity instanceof BeyonderNPCEntity npc) return pathway.equals(BeyonderData.getPathway(npc));
        if (entity instanceof ServerPlayer other) return !other.isSpectator() && BeyonderData.isBeyonder(other) && pathway.equals(BeyonderData.getPathway(other, true));
        return false;
    }

    private static boolean isHungry(SealedArtifactData data) {
        return HUNGRY_PATHWAYS.contains(data.pathway());
    }

    private static void drainSanity(ServerPlayer player) {
        float drain = 0f;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!isArtifact(stack)) continue;
            int sequence = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA).sequence();
            if (AppraisalPassiveAbility.immuneTo(player, sequence)) continue;
            int grade = SealedArtifactHandler.getGrade(sequence);
            if (grade < SEALED_SANITY_DRAIN.length) drain += SEALED_SANITY_DRAIN[grade] * (isSealed(stack) ? 1f : UNSEALED_SANITY_MULTIPLIER);
        }
        if (drain > 0) player.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(drain, player);
    }

    private static void feed(ServerPlayer player) {
        long now = player.level().getGameTime();
        boolean starving = false;
        int worstGrade = 3;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!isArtifact(stack)) continue;
            SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
            if (!isHungry(data) || AppraisalPassiveAbility.immuneTo(player, data.sequence())) continue;
            Long fed = stack.get(ModDataComponents.SEALED_ARTIFACT_LAST_FED);
            if (fed == null) {
                stack.set(ModDataComponents.SEALED_ARTIFACT_LAST_FED, now);
                continue;
            }
            int grade = SealedArtifactHandler.getGrade(data.sequence());
            long limit = FEEDING_INTERVAL_SECONDS[grade] * 20L * (isSealed(stack) ? 2 : 1);
            if (now - fed > limit) {
                starving = true;
                worstGrade = Math.min(worstGrade, grade);
            }
        }
        if (!starving) {
            starvingWarned.remove(player.getUUID());
            return;
        }
        if (starvingWarned.add(player.getUUID())) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.sealed_artifact.starving").withStyle(ChatFormatting.DARK_RED));
        }
        if ((player.tickCount / 20) % STARVING_DAMAGE_INTERVAL_SECONDS == 0) {
            player.hurt(player.damageSources().magic(), 2f + (3 - worstGrade));
        }
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer) || event.getEntity() == killer) return;
        long now = killer.level().getGameTime();
        Inventory inventory = killer.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (isArtifact(stack) && isHungry(stack.get(ModDataComponents.SEALED_ARTIFACT_DATA))) {
                stack.set(ModDataComponents.SEALED_ARTIFACT_LAST_FED, now);
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.level().getBlockEntity(event.getPos()) instanceof Container) openedContainers.put(player.getUUID(), event.getPos().immutable());
    }

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        BlockPos pos = openedContainers.remove(player.getUUID());
        if (pos == null) return;
        boolean leaking = false;
        for (Slot slot : event.getContainer().slots) {
            if (slot.container instanceof Inventory) continue;
            if (leaks(slot.getItem())) {
                leaking = true;
                break;
            }
        }
        ArtifactStorageData data = ArtifactStorageData.get(player.serverLevel());
        if (leaking) data.add(pos);
        else data.remove(pos);
    }

    private static boolean leaks(ItemStack stack) {
        return isActive(stack) && SealedArtifactHandler.getGrade(stack.get(ModDataComponents.SEALED_ARTIFACT_DATA).sequence()) <= CONTAINER_LEAKING_GRADE;
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % CONTAINER_INTERVAL != 0) return;
        ArtifactStorageData data = ArtifactStorageData.get(level);
        for (BlockPos pos : data.getContainers()) {
            if (!level.isLoaded(pos)) continue;
            if (!(level.getBlockEntity(pos) instanceof Container container)) {
                data.remove(pos);
                continue;
            }
            SealedArtifactData leaking = null;
            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack stack = container.getItem(i);
                if (!leaks(stack)) continue;
                if (container instanceof SealingCaseBlockEntity sealing && sealing.suppresses(stack)) continue;
                SealedArtifactData candidate = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
                if (leaking == null || candidate.sequence() < leaking.sequence()) leaking = candidate;
            }
            if (leaking == null) {
                data.remove(pos);
                continue;
            }
            for (ServerPlayer player : level.players()) {
                if (player.isSpectator() || player.distanceToSqr(pos.getCenter()) > CONTAINER_RADIUS * CONTAINER_RADIUS) continue;
                addInfluence(player, CONTAINER_INFLUENCE);
                ArtifactCorruptionSource.apply(player, leaking.pathway(), leaking.sequence(), rate(player, leaking.pathway()));
            }
        }
    }
}
