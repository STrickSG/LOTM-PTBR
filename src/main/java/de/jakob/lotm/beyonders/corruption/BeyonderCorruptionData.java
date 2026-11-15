package de.jakob.lotm.beyonders.corruption;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.corruption.handlers.CorruptionDeathHandler;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import java.util.Arrays;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.AnvilUpdateEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class BeyonderCorruptionData extends SavedData {
    private static final String NPC_ROLLED = "lotm_corruption_rolled";
    private static final String NPC_CORRUPTED = "lotm_corrupted";
    private static final float NPC_CORRUPTION_CHANCE = 0.1f;
    private static final int HOLD_GRACE_SECONDS = 30;
    private static final float HELD_ITEM_CHANCE = 0.03f;
    private static final float HELD_ITEM_AMOUNT = 8f;
    private static final float BLOCK_CHANCE = 0.25f;
    private static final float BLOCK_AMOUNT = 15f;
    private static final float POTION_CHANCE = 0.4f;
    private static final float FULL_CORRUPTION = 100f;
    private static final int CONSUME_DELAY = 20;
    private static final float[] CONSUMED_CORRUPTION = {1, 4, 5, 8, 10, 14, 16, 20, 25};

    private static final Map<UUID, Integer> holdSeconds = new ConcurrentHashMap<>();
    private static final Map<UUID, Pending> pending = new ConcurrentHashMap<>();
    private static final Map<UUID, BlockPos> openedBlocks = new ConcurrentHashMap<>();

    private final Map<BlockPos, String> corruptedBlocks = new HashMap<>();

    public static final SavedData.Factory<BeyonderCorruptionData> FACTORY =
            new SavedData.Factory<>(BeyonderCorruptionData::new, BeyonderCorruptionData::load, null);

    public static BeyonderCorruptionData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "beyonder_corruption");
    }

    public static BeyonderCorruptionData load(CompoundTag tag, HolderLookup.Provider registries) {
        BeyonderCorruptionData data = new BeyonderCorruptionData();
        ListTag list = tag.getList("blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            data.corruptedBlocks.put(BlockPos.of(entry.getLong("pos")), entry.getString("pathway"));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        corruptedBlocks.forEach((pos, pathway) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("pos", pos.asLong());
            entry.putString("pathway", pathway);
            list.add(entry);
        });
        tag.put("blocks", list);
        return tag;
    }

    @Nullable
    public String getBlockCorruption(BlockPos pos) {
        return corruptedBlocks.get(pos);
    }

    public void corruptBlock(BlockPos pos, String pathway) {
        if (pathway.equals(corruptedBlocks.put(pos.immutable(), pathway))) return;
        setDirty();
    }

    public void cleanseBlock(BlockPos pos) {
        if (corruptedBlocks.remove(pos) != null) setDirty();
    }

    @Nullable
    public static String corruptionOf(ItemStack stack) {
        return stack.isEmpty() ? null : stack.get(ModDataComponents.CORRUPTED.get());
    }

    public static void corrupt(ItemStack stack, String pathway) {
        if (!stack.isEmpty()) stack.set(ModDataComponents.CORRUPTED.get(), pathway);
    }

    public static boolean isSealed(ItemStack stack) {
        return !stack.isEmpty() && stack.getOrDefault(ModDataComponents.SEALED_CHARACTERISTIC.get(), false);
    }

    public static ItemStack unseal(ItemStack stack) {
        ItemStack unsealed = stack.copyWithCount(1);
        unsealed.remove(ModDataComponents.SEALED_CHARACTERISTIC.get());
        unsealed.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        return unsealed;
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        if (!(left.getItem() instanceof BeyonderCharacteristicItem) || isSealed(left) || left.getCount() != 1) return;
        if (!event.getRight().is(Items.DIAMOND)) return;
        ItemStack result = left.copy();
        result.set(ModDataComponents.SEALED_CHARACTERISTIC.get(), true);
        result.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        event.setOutput(result);
        event.setCost(10);
        event.setMaterialCost(1);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseSealed(PlayerInteractEvent.RightClickItem event) {
        if (!isSealed(event.getItemStack())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
        if (event.getEntity() instanceof ServerPlayer player) AbilityUtil.sendActionBar(player, Component.translatable("lotm.sealed_characteristic.locked").withStyle(ChatFormatting.GRAY));
    }

    public static boolean isCorruptedNPC(BeyonderNPCEntity npc) {
        return npc.getPersistentData().getBoolean(NPC_CORRUPTED);
    }

    @Nullable
    private static String dangerOf(ItemStack stack) {
        if (isSealed(stack)) return null;
        String corrupted = corruptionOf(stack);
        if (corrupted != null) return corrupted;
        if (stack.getItem() instanceof BeyonderCharacteristicItem characteristic && characteristic.getSequence() <= 4) return characteristic.getPathway();
        return null;
    }

    private static void corruptPlayer(ServerPlayer player, String pathway, float amount, OptionalInt sequence) {
        if (player.isCreative() || player.isSpectator()) return;
        if (!BeyonderData.isBeyonder(player)) {
            if (sequence.isPresent()) return;
            pending.merge(player.getUUID(), new Pending(pathway, amount), (a, b) -> new Pending(b.pathway(), a.amount() + b.amount()));
            return;
        }
        CorruptionManager.applyCorruption(player, new Source(pathway, amount, sequence));
    }

    @SubscribeEvent
    public static void onPlayerTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;

        for (String conflict : List.copyOf(player.getData(ModAttachments.CONFLICTING_CHARACTERISTICS))) {
            String conflictPathway = conflict.split(":")[0];
            if (!player.isAlive()) break;
            if (CorruptionTier.MAJOR.isAbove(CorruptionManager.get(player).getTier(conflictPathway))) CorruptionManager.setPermanentTier(player, conflictPathway, CorruptionTier.MAJOR);
        }

        Pending waiting = pending.get(player.getUUID());
        if (waiting != null && BeyonderData.isBeyonder(player)) {
            pending.remove(player.getUUID());
            CorruptionManager.applyCorruption(player, new Source(waiting.pathway(), waiting.amount(), OptionalInt.empty()));
        }

        BeyonderCharacteristicItem held = null;
        String corrupted = null;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            if (isSealed(stack)) continue;
            if (corrupted == null) corrupted = corruptionOf(stack);
            if (stack.getItem() instanceof BeyonderCharacteristicItem characteristic && characteristic.getSequence() <= 4
                    && (held == null || characteristic.getSequence() < held.getSequence())) held = characteristic;
        }
        if (corrupted != null && player.getRandom().nextFloat() < HELD_ITEM_CHANCE) {
            corruptPlayer(player, corrupted, HELD_ITEM_AMOUNT, OptionalInt.empty());
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.corruption.whisper").withStyle(ChatFormatting.DARK_RED));
        }

        if (held == null) {
            holdSeconds.remove(player.getUUID());
            return;
        }
        int seconds = holdSeconds.merge(player.getUUID(), 1, Integer::sum);
        if (seconds == HOLD_GRACE_SECONDS) AbilityUtil.sendActionBar(player, Component.translatable("lotm.corruption.held_too_long").withStyle(ChatFormatting.DARK_RED));
        if (seconds < HOLD_GRACE_SECONDS) return;
        corruptPlayer(player, held.getPathway(), 1f, OptionalInt.of(held.getSequence()));
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return;
        BlockPos pos = event.getPos();
        if (level.getBlockEntity(pos) instanceof Container) openedBlocks.put(player.getUUID(), pos.immutable());
        String corrupted = get(level).getBlockCorruption(pos);
        if (corrupted == null || player.getRandom().nextFloat() >= BLOCK_CHANCE) return;
        corruptPlayer(player, corrupted, BLOCK_AMOUNT, OptionalInt.empty());
        level.sendParticles(ParticleTypes.SQUID_INK, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.02);
        level.playSound(null, pos, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.BLOCKS, 0.6f, 0.5f);
        AbilityUtil.sendActionBar(player, Component.translatable("lotm.corruption.block").withStyle(ChatFormatting.DARK_RED));
    }

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return;
        BlockPos pos = openedBlocks.remove(player.getUUID());
        if (pos == null) return;

        String danger = null;
        for (Slot slot : event.getContainer().slots) {
            if (slot.container instanceof Inventory) continue;
            String found = dangerOf(slot.getItem());
            if (found != null) {
                danger = found;
                break;
            }
        }
        if (danger == null) return;

        for (Slot slot : event.getContainer().slots) {
            if (slot.container instanceof Inventory || !slot.hasItem() || corruptionOf(slot.getItem()) != null) continue;
            corrupt(slot.getItem(), danger);
            slot.setChanged();
        }

        BeyonderCorruptionData data = get(level);
        data.corruptBlock(pos, danger);
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            data.corruptBlock(pos.relative(ChestBlock.getConnectedDirection(state)), danger);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level) get(level).cleanseBlock(event.getPos());
    }

    @SubscribeEvent
    public static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getItem().getItem() instanceof BeyonderPotion potion)) return;
        applyImprint(player, event.getItem().get(ModDataComponents.DEATH_IMPRINT.get()));
        String corrupted = corruptionOf(event.getItem());
        if (corrupted == null || player.getRandom().nextFloat() >= POTION_CHANCE) return;
        corruptPlayer(player, potion.getPathway(), FULL_CORRUPTION, OptionalInt.empty());
        player.sendSystemMessage(Component.translatable("lotm.corruption.potion").withStyle(ChatFormatting.DARK_RED));
    }

    public static ItemStack expelConflict(LivingEntity entity) {
        List<String> conflicts = new ArrayList<>(entity.getData(ModAttachments.CONFLICTING_CHARACTERISTICS));
        if (conflicts.isEmpty()) return ItemStack.EMPTY;
        String[] conflict = conflicts.removeLast().split(":");
        entity.setData(ModAttachments.CONFLICTING_CHARACTERISTICS, conflicts);
        String pathway = conflict[0];
        if (conflicts.stream().noneMatch(entry -> entry.startsWith(pathway + ":")) && entity instanceof ServerPlayer player) {
            CorruptionManager.get(player).setTier(pathway, CorruptionTier.fromLevel(Integer.parseInt(conflict[2])));
            CorruptionManager.sync(player);
        }
        BeyonderCharacteristicItem item = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(pathway, Integer.parseInt(conflict[1]));
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPlayerDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        while (!player.getData(ModAttachments.CONFLICTING_CHARACTERISTICS).isEmpty()) {
            ItemStack expelled = expelConflict(player);
            if (!expelled.isEmpty()) event.getDrops().add(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), expelled));
        }
    }

    private static int sequenceTier(int sequence) {
        if (sequence >= 8) return 0;
        if (sequence >= 5) return 1;
        if (sequence >= 3) return 2;
        return 3;
    }

    public static CompoundTag takeImprint(LivingEntity entity, int sequence) {
        CompoundTag tag = new CompoundTag();
        CorruptionComponent component = CorruptionManager.get(entity);
        CompoundTag permanent = new CompoundTag();
        component.getPermanent().forEach((pathway, tier) -> permanent.putInt(pathway, tier.level()));
        tag.put("permanent", permanent);
        CompoundTag temporary = new CompoundTag();
        component.getTemporaryView().forEach(temporary::putFloat);
        tag.put("temporary", temporary);
        CompoundTag abilities = new CompoundTag();
        entity.getData(ModAttachments.CONSUMED_ABILITIES).forEach((id, bound) -> {
            if (bound == sequence) abilities.putInt(id, bound);
        });
        tag.put("abilities", abilities);
        return tag;
    }

    public static void pruneConsumed(LivingEntity entity) {
        int sequence = BeyonderData.isBeyonder(entity) ? BeyonderData.getSequence(entity) : LOTMCraft.NON_BEYONDER_SEQ;
        Map<String, Integer> consumed = new HashMap<>(entity.getData(ModAttachments.CONSUMED_ABILITIES));
        if (consumed.values().removeIf(abilitySequence -> abilitySequence < sequence)) entity.setData(ModAttachments.CONSUMED_ABILITIES, consumed);
    }

    public static void imprint(ItemStack stack, @Nullable CompoundTag imprint) {
        if (stack.isEmpty() || imprint == null) return;
        if (imprint.getCompound("permanent").isEmpty() && imprint.getCompound("temporary").isEmpty() && imprint.getCompound("abilities").isEmpty()) return;
        stack.set(ModDataComponents.DEATH_IMPRINT.get(), imprint.copy());
    }

    public static void inherit(ItemStack result, List<ItemStack> ingredients) {
        for (ItemStack ingredient : ingredients) {
            String corrupted = corruptionOf(ingredient);
            if (corrupted != null && corruptionOf(result) == null) corrupt(result, corrupted);
            CompoundTag imprint = ingredient.isEmpty() ? null : ingredient.get(ModDataComponents.DEATH_IMPRINT.get());
            if (imprint != null && !result.has(ModDataComponents.DEATH_IMPRINT.get())) imprint(result, imprint);
        }
    }

    private static void applyImprint(ServerPlayer player, @Nullable CompoundTag imprint) {
        if (imprint == null) return;
        CorruptionComponent component = CorruptionManager.get(player);
        CompoundTag permanent = imprint.getCompound("permanent");
        for (String pathway : permanent.getAllKeys()) {
            CorruptionTier tier = CorruptionTier.fromLevel(permanent.getInt(pathway));
            if (tier.isAbove(component.getTier(pathway))) CorruptionManager.setPermanentTier(player, pathway, tier);
        }
        CompoundTag temporary = imprint.getCompound("temporary");
        for (String pathway : temporary.getAllKeys()) component.addTemporary(pathway, temporary.getFloat(pathway));
        if (component.isMeterFull()) CorruptionManager.awardPermanentTier(player);
        else CorruptionManager.sync(player);

        CompoundTag abilities = imprint.getCompound("abilities");
        if (abilities.isEmpty()) return;
        Map<String, Integer> consumed = new HashMap<>(player.getData(ModAttachments.CONSUMED_ABILITIES));
        for (String id : abilities.getAllKeys()) consumed.merge(id, abilities.getInt(id), Math::max);
        player.setData(ModAttachments.CONSUMED_ABILITIES, consumed);
        player.sendSystemMessage(Component.translatable("lotm.corruption.imprint_absorbed").withStyle(ChatFormatting.DARK_RED));
    }

    @SubscribeEvent
    public static void onConsumeCharacteristic(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.isCanceled() || !player.isShiftKeyDown()) return;
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof BeyonderCharacteristicItem characteristic)) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        boolean wasCorrupted = corruptionOf(stack) != null;
        CompoundTag imprint = stack.get(ModDataComponents.DEATH_IMPRINT.get());
        stack.shrink(1);

        if (!BeyonderData.isBeyonder(player) || characteristic.getSequence() < BeyonderData.getSequence(player)) {
            player.serverLevel().sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 1, player.getZ(), 25, 0.3, 0.5, 0.3, 0.03);
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1, 0.6f);
            ServerScheduler.scheduleDelayed(CONSUME_DELAY, () -> {
                if (!player.isAlive()) return;
                player.serverLevel().sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 1, player.getZ(), 40, 0.4, 0.8, 0.4, 0.05);
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.WARDEN_DEATH, SoundSource.PLAYERS, 1, 0.6f);
                player.sendSystemMessage(Component.translatable("lotm.corruption.consumed_stronger").withStyle(ChatFormatting.DARK_RED));
                player.hurt(ModDamageTypes.source(player.level(), ModDamageTypes.LOOSING_CONTROL), Float.MAX_VALUE);
            }, player.serverLevel());
            return;
        }

        MutableComponent gained = Component.empty();
        MutableComponent known = Component.empty();
        int borrowed = 0;
        int owned = 0;
        Map<String, Integer> consumed = new HashMap<>(player.getData(ModAttachments.CONSUMED_ABILITIES));
        for (Ability ability : LOTMCraft.abilityHandler.getByPathwayAndSequenceExact(characteristic.getPathway(), characteristic.getSequence())) {
            if (ability.hasAbility(player, true)) {
                consumed.computeIfPresent(ability.getId(), (id, bound) -> Math.max(bound, characteristic.getSequence()));
                known.append(owned++ > 0 ? Component.literal(", ") : Component.empty()).append(Component.translatable("lotmcraft." + ability.getId()));
                continue;
            }
            consumed.put(ability.getId(), characteristic.getSequence());
            gained.append(borrowed++ > 0 ? Component.literal(", ") : Component.empty()).append(Component.translatable("lotmcraft." + ability.getId()));
        }
        player.setData(ModAttachments.CONSUMED_ABILITIES, consumed);

        String pathway = characteristic.getPathway();
        String own = BeyonderData.getPathway(player);
        boolean related = BeyonderData.isBeyonder(player) && (own.equals(pathway)
                || (BeyonderData.pathwayInfos.containsKey(own) && Arrays.asList(BeyonderData.pathwayInfos.get(own).neighboringPathways()).contains(pathway)));
        player.serverLevel().sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 1, player.getZ(), 25, 0.3, 0.5, 0.3, 0.03);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1, 0.6f);
        player.sendSystemMessage(Component.translatable(related ? "lotm.corruption.consumed_related" : "lotm.corruption.consumed", borrowed).withStyle(ChatFormatting.DARK_RED));
        if (borrowed > 0) player.sendSystemMessage(Component.translatable("lotm.corruption.consumed_gained", gained).withStyle(ChatFormatting.LIGHT_PURPLE));
        if (owned > 0) player.sendSystemMessage(Component.translatable("lotm.corruption.consumed_known", known).withStyle(ChatFormatting.GRAY));
        if (borrowed == 0 && owned == 0) player.sendSystemMessage(Component.translatable("lotm.corruption.consumed_empty").withStyle(ChatFormatting.GRAY));

        ServerScheduler.scheduleDelayed(CONSUME_DELAY, () -> {
            if (player.isAlive()) afflict(player, characteristic, related, wasCorrupted, imprint);
        }, player.serverLevel());
    }

    private static void afflict(ServerPlayer player, BeyonderCharacteristicItem characteristic, boolean related, boolean wasCorrupted, @Nullable CompoundTag imprint) {
        String pathway = characteristic.getPathway();
        CorruptionComponent component = CorruptionManager.get(player);
        if (sequenceTier(characteristic.getSequence()) == sequenceTier(BeyonderData.getSequence(player))) {
            List<String> conflicts = new ArrayList<>(player.getData(ModAttachments.CONFLICTING_CHARACTERISTICS));
            conflicts.add(pathway + ":" + characteristic.getSequence() + ":" + component.getTier(pathway).level());
            player.setData(ModAttachments.CONFLICTING_CHARACTERISTICS, conflicts);
            if (CorruptionTier.MAJOR.isAbove(component.getTier(pathway))) CorruptionManager.setPermanentTier(player, pathway, CorruptionTier.MAJOR);
            else CorruptionManager.sync(player);
        }
        else if (!related) {
            CorruptionTier cap = CorruptionDeathHandler.getSurvivableTier(BeyonderData.getSequence(player));
            if (cap.isAbove(component.getTier(pathway))) component.setTier(pathway, cap);
            CorruptionManager.sync(player);
        }
        else {
            int index = Math.max(0, Math.min(CONSUMED_CORRUPTION.length - 1, 9 - characteristic.getSequence()));
            component.addTemporary(pathway, CONSUMED_CORRUPTION[index] * (wasCorrupted ? 2 : 1));
            if (component.isMeterFull()) CorruptionManager.awardPermanentTier(player);
            else CorruptionManager.sync(player);
        }
        applyImprint(player, imprint);
    }

    @SubscribeEvent
    public static void onNPCJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof BeyonderNPCEntity npc)) return;
        CompoundTag data = npc.getPersistentData();
        if (data.getBoolean(NPC_ROLLED)) return;
        data.putBoolean(NPC_ROLLED, true);
        if (npc.getRandom().nextFloat() < NPC_CORRUPTION_CHANCE) data.putBoolean(NPC_CORRUPTED, true);
    }

    @SubscribeEvent
    public static void onNPCTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof BeyonderNPCEntity npc) || npc.tickCount % 20 != 0) return;
        if (!(npc.level() instanceof ServerLevel level) || !isCorruptedNPC(npc)) return;
        level.sendParticles(ParticleTypes.SQUID_INK, npc.getX(), npc.getY() + npc.getBbHeight() * 0.6, npc.getZ(), 4, 0.3, 0.4, 0.3, 0.01);
    }

    @SubscribeEvent
    public static void onNPCDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof BeyonderNPCEntity npc) || !isCorruptedNPC(npc)) return;
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.getItem() instanceof BeyonderCharacteristicItem characteristic) {
                ItemStack corrupted = stack.copy();
                corrupt(corrupted, characteristic.getPathway());
                drop.setItem(corrupted);
            }
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (isSealed(event.getItemStack())) event.getToolTip().add(Component.translatable("lotm.sealed_characteristic").withStyle(ChatFormatting.AQUA));
        if (event.getItemStack().has(ModDataComponents.DEATH_IMPRINT.get())) event.getToolTip().add(Component.translatable("lotm.death_imprint").withStyle(ChatFormatting.DARK_PURPLE));
        if (corruptionOf(event.getItemStack()) == null) return;
        event.getToolTip().add(Component.translatable("lotm.corrupted").withStyle(ChatFormatting.DARK_RED));
    }

    private record Pending(String pathway, float amount) {}

    private record Source(String pathway, float amount, OptionalInt sequence) implements CorruptionSource {
        @Override public float getBaseAmount() { return amount; }
        @Override public CorruptionTarget getTargetMode() { return CorruptionTarget.SPECIFIC_PATHWAY; }
        @Override public String getSpecificPathway() { return pathway; }
        @Override public String getSourcePathway() { return pathway; }
        @Override public OptionalInt getSourceSequence() { return sequence; }
    }
}
