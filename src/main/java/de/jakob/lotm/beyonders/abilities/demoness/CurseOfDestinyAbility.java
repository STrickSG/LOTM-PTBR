package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.Catastrophe;
import de.jakob.lotm.beyonders.abilities.demoness.common.CursedWords;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class CurseOfDestinyAbility extends SelectableAbility {

    public static final String ITEM_TAG = "lotm_catastrophe";
    private static final int SIGN_RANGE = 4;
    private static final int SENSE_RANGE = 14;
    private static final int SIGN_COOLDOWN = 20 * 60 * 5;
    private static final DustParticleOptions OMEN = new DustParticleOptions(new Vector3f(0.45f, 0.05f, 0.12f), 1.4f);
    private static final Map<String, Long> SIGN_STRUCK = new ConcurrentHashMap<>();

    public CurseOfDestinyAbility(String id) {
        super(id, 5);
        hasOptimalDistance = false;
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeShared = false;
        canBeImitated = false;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(4200f, 2800f, 1750f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1750;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.curse_of_destiny.word", "ability.lotmcraft.curse_of_destiny.item"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (selectedAbility) {
            case 0 -> {
                LeaveAWordToggleAbility toggle = LeaveAWordToggleAbility.get();
                if (toggle != null) toggle.useAbility(serverLevel, entity, false, false, false, false);
            }
            case 1 -> leaveItem(serverLevel, entity);
        }
    }

    private void leaveItem(ServerLevel level, LivingEntity entity) {
        ItemStack stack = entity.getItemInHand(InteractionHand.OFF_HAND);
        if (stack.isEmpty()) {
            DemonessUtil.msg(entity, "ability.lotmcraft.curse_of_destiny.no_item");
            return;
        }
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            CompoundTag curse = new CompoundTag();
            curse.putUUID("owner", entity.getUUID());
            curse.putInt("seq", sequence);
            tag.put(ITEM_TAG, curse);
        });
        level.sendParticles(OMEN, entity.getX(), entity.getY() + 1, entity.getZ(), 20, 0.3, 0.4, 0.3, 0);
        level.playSound(null, entity.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 0.5f, 0.5f);
        DemonessUtil.msg(entity, "ability.lotmcraft.curse_of_destiny.item_cursed", stack.getHoverName());
    }

    static void empowerBooks(ServerPlayer player, int sequence) {
        String name = player.getGameProfile().getName();
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.is(Items.WRITTEN_BOOK) || isCursed(stack)) continue;
            WrittenBookContent content = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
            if (content == null || !name.equals(content.author())) continue;
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                CompoundTag curse = new CompoundTag();
                curse.putUUID("owner", player.getUUID());
                curse.putInt("seq", sequence);
                tag.put(ITEM_TAG, curse);
            });
            DemonessUtil.msg(player, "ability.lotmcraft.curse_of_destiny.book_cursed");
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getPlacedBlock().getBlock() instanceof SignBlock)) return;
        LeaveAWordToggleAbility toggle = LeaveAWordToggleAbility.get();
        if (toggle == null || !toggle.isActiveForEntity(player)) return;
        CursedWords.get(player.server).put(player.level().dimension().location().toString(), event.getPos(),
                new CursedWords.Word(player.getUUID(), AbilityUtil.getSeqWithArt(player, toggle)));
        DemonessUtil.msg(player, "ability.lotmcraft.curse_of_destiny.sign_cursed");
    }

    @SubscribeEvent
    public static void onSignBroken(BlockEvent.BreakEvent event) {
        if (event.getState().getBlock() instanceof SignBlock && event.getLevel() instanceof ServerLevel level) {
            CursedWords.get(level.getServer()).remove(level.dimension().location().toString(), event.getPos());
        }
    }

    @SubscribeEvent
    public static void onReadSign(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof SignBlock)) return;
        CursedWords.Word word = CursedWords.get(player.server).at(player.level().dimension().location().toString(), event.getPos());
        if (word != null) comeAcross(player, event.getPos(), word);
    }

    @SubscribeEvent
    public static void onReadBook(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag curse = curse(event.getItemStack());
        if (curse == null || player.getUUID().equals(curse.getUUID("owner"))) return;
        CustomData.update(DataComponents.CUSTOM_DATA, event.getItemStack(), tag -> tag.remove(ITEM_TAG));
        strike(player, curse.getUUID("owner"), curse.getInt("seq"));
    }

    private static void comeAcross(ServerPlayer player, BlockPos sign, CursedWords.Word word) {
        if (player.getUUID().equals(word.owner())) return;
        String key = player.getUUID() + "|" + sign.asLong();
        long now = player.serverLevel().getGameTime();
        Long last = SIGN_STRUCK.get(key);
        if (last != null && now - last < SIGN_COOLDOWN) return;
        SIGN_STRUCK.put(key, now);
        strike(player, word.owner(), word.sequence());
    }

    private static void strike(LivingEntity victim, UUID owner, int sequence) {
        if (!(victim.level() instanceof ServerLevel level)) return;
        Entity curser = level.getEntity(owner);
        LivingEntity living = curser instanceof LivingEntity l ? l : null;
        boolean griefing = living == null || BeyonderData.isGriefingEnabled(living);
        Catastrophe.unleash(level, victim, living, sequence, griefing);
    }

    public static boolean isCursed(ItemStack stack) {
        return curse(stack) != null;
    }

    private static CompoundTag curse(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag tag = data.copyTag();
        return tag.contains(ITEM_TAG) ? tag.getCompound(ITEM_TAG) : null;
    }

    @SubscribeEvent
    public static void onPickup(ItemEntityPickupEvent.Post event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        ItemStack stack = event.getCurrentStack();
        CompoundTag curse = curse(stack);
        if (curse == null) curse = curse(event.getOriginalStack());
        if (curse == null || player.getUUID().equals(curse.getUUID("owner"))) return;
        CompoundTag struck = curse;
        for (ItemStack held : player.getInventory().items) {
            if (isCursed(held)) CustomData.update(DataComponents.CUSTOM_DATA, held, tag -> tag.remove(ITEM_TAG));
        }
        strike(player, struck.getUUID("owner"), struck.getInt("seq"));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        ServerLevel level = player.serverLevel();
        boolean sensitive = DemonessUtil.isFateSensitive(player);
        String dimension = level.dimension().location().toString();
        Map<Long, CursedWords.Word> signs = CursedWords.get(player.server).in(dimension);
        for (Map.Entry<Long, CursedWords.Word> entry : signs.entrySet()) {
            BlockPos sign = BlockPos.of(entry.getKey());
            double distance = sign.distSqr(player.blockPosition());
            if (distance <= SIGN_RANGE * SIGN_RANGE) comeAcross(player, sign, entry.getValue());
            else if (sensitive && distance <= SENSE_RANGE * SENSE_RANGE) {
                level.sendParticles(player, OMEN, true, sign.getX() + 0.5, sign.getY() + 0.6, sign.getZ() + 0.5, 6, 0.25, 0.25, 0.25, 0);
                if (player.tickCount % 100 == 0) DemonessUtil.msg(player, "ability.lotmcraft.curse_of_destiny.sense_word");
            }
        }
        if (!sensitive) return;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(SENSE_RANGE), e -> isCursed(e.getItem()))) {
            level.sendParticles(player, OMEN, true, item.getX(), item.getY() + 0.3, item.getZ(), 8, 0.2, 0.25, 0.2, 0);
            level.sendParticles(player, ParticleTypes.SMOKE, true, item.getX(), item.getY() + 0.4, item.getZ(), 2, 0.1, 0.1, 0.1, 0.01);
            if (player.tickCount % 100 == 0) DemonessUtil.msg(player, "ability.lotmcraft.curse_of_destiny.sense_item");
        }
    }
}
