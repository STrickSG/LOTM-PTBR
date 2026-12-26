package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.LuckComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenConnectionOfFatePacket;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.HighSpiritualityAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class ConnectionOfFateAbility extends SelectableAbility {
    private static final String OWNER = "lotm_fate_owner";
    private static final String LUCK = "lotm_fate_luck";
    private static final String SEQUENCE = "lotm_fate_seq";
    private static final String ID = "lotm_fate_id";
    private static final UUID NONE = new UUID(0L, 0L);
    private static final Map<UUID, UUID> link = new HashMap<>();
    private static final Map<UUID, UUID> linkItem = new HashMap<>();
    private static final Map<UUID, UUID> dreamGuest = new HashMap<>();
    private record DreamReturn(ResourceKey<Level> dimension, Vec3 pos) {}
    private static final Map<UUID, DreamReturn> dreamReturn = new HashMap<>();
    private static final Set<UUID> dreaming = new HashSet<>();
    private static final Map<UUID, Integer> lent = new HashMap<>();
    private static final Map<UUID, Long> reboot = new HashMap<>();
    private static final Map<UUID, Long> attackNotice = new HashMap<>();

    public ConnectionOfFateAbility(String id) {
        super(id, 6);
        canBeShared = false;
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeReplicated = false;
        cannotBeStolen = true;
        canBeShared = false;
        canBeImitated = false;
        canBeUsedInArtifact = false;
        dynamicSpirituality = new LinkedList<>(List.of(22000f, 16000f, 8000f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 2));
    }

    @Override
    public float getSpiritualityCost() {
        return 800;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.connection_of_fate.mark",
                "ability.lotmcraft.connection_of_fate.menu"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel server)) return;
        if (selectedAbility == 1) openMenu(player);
        else mark(player, server);
    }

    public record Anchor(UUID id, ServerLevel level, Vec3 pos) {}

    public static Anchor first(ServerPlayer player) {
        ItemStack hand = player.getMainHandItem();
        if (player.getUUID().equals(ownerOf(hand))) return new Anchor(ensureId(hand), player.serverLevel(), player.position());
        for (OpenConnectionOfFatePacket.MarkLine line : survey(player)) {
            Found found = find(player, line.markId(), line.holderId(), line.slot(), line.entityId());
            if (found != null) return new Anchor(line.markId(), found.level(), found.pos());
        }
        return null;
    }

    public static Anchor locate(ServerPlayer player, UUID markId) {
        for (OpenConnectionOfFatePacket.MarkLine line : survey(player)) {
            if (!markId.equals(line.markId())) continue;
            Found found = find(player, line.markId(), line.holderId(), line.slot(), line.entityId());
            if (found != null) return new Anchor(markId, found.level(), found.pos());
        }
        return null;
    }

    public static void act(ServerPlayer player, int action, UUID markId, UUID holderId, int slot, UUID entityId, int amount) {
        if (!(LOTMCraft.abilityHandler.getById("connection_of_fate_ability") instanceof ConnectionOfFateAbility ability) || !ability.hasAbility(player, false)) return;
        switch (action) {
            case 1 -> ability.breakConnection(player, markId, holderId, slot, entityId);
            case 2 -> ability.invest(player, markId, holderId, slot, entityId, amount);
            case 3 -> {
                CycleOfFateAbility.disable(player, markId, slot);
                ability.openMenu(player);
            }
            case 4 -> {
                CycleOfFateAbility.removeOne(player, markId, slot);
                ability.openMenu(player);
            }
            case 5 -> {
                if (BeyonderData.getSequence(player) > 1) return;
                CycleOfFateAbility.beginItemCycle(player, markId);
                ability.openMenu(player);
            }
            default -> ability.teleport(player, markId, holderId, slot, entityId);
        }
    }

    private void mark(ServerPlayer player, ServerLevel level) {
        ItemStack stack = player.getMainHandItem();
        ItemEntity dropped = nearestDrop(player, level);
        ServerPlayer other = dropped != null && dropped.getOwner() instanceof ServerPlayer thrower && thrower != player ? thrower : null;
        if (stack.isEmpty() && other == null) {
            AbilityUtil.sendActionBar(player, Component.translatable(dropped == null ? "ability.lotmcraft.connection_of_fate.no_item" : "ability.lotmcraft.connection_of_fate.no_owner").withColor(0xFFc0f6fc));
            return;
        }
        if (!stack.isEmpty()) stamp(stack, player);
        if (other != null) {
            link.put(player.getUUID(), other.getUUID());
            linkItem.put(player.getUUID(), stamp(dropped.getItem(), player));
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.connection_of_fate.linked", other.getName()).withColor(0xFFc0f6fc));
            return;
        }
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.connection_of_fate.marked").withColor(0xFFc0f6fc));
    }

    private static ItemEntity nearestDrop(ServerPlayer player, ServerLevel level) {
        ItemEntity dropped = null;
        double best = 25;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(5))) {
            double distance = item.distanceToSqr(player);
            if (distance < best) {
                best = distance;
                dropped = item;
            }
        }
        return dropped;
    }

    private static UUID stamp(ItemStack stack, ServerPlayer player) {
        UUID id = idOf(stack);
        UUID markId = id == null ? UUID.randomUUID() : id;
        int sequence = BeyonderData.getSequence(player);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putUUID(ID, markId);
            tag.putUUID(OWNER, player.getUUID());
            tag.putInt(SEQUENCE, sequence);
        });
        return markId;
    }

    private void openMenu(ServerPlayer player) {
        List<OpenConnectionOfFatePacket.MarkLine> lines = new ArrayList<>(survey(player));
        lines.addAll(CycleOfFateAbility.rows(player));
        PacketHandler.sendToPlayer(player, new OpenConnectionOfFatePacket(lines));
    }

    private void invest(ServerPlayer player, UUID markId, UUID holderId, int slot, UUID entityId, int amount) {
        Found found = find(player, markId, holderId, slot, entityId);
        int luck = player.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
        if (found == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.connection_of_fate.out_of_reach").withColor(0xFFc0f6fc));
            return;
        }
        int stored = luckOf(found.stack);
        if (amount > 0) {
            if (amount > luck) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.connection_of_fate.bad_amount").withColor(0xFFc0f6fc));
                return;
            }
            AbilityUtil.addTargetLuck(player, player, -amount);
            CustomData.update(DataComponents.CUSTOM_DATA, found.stack, tag -> tag.putInt(LUCK, stored + amount));
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.connection_of_fate.invested", amount).withColor(0xFFc0f6fc));
        } else if (amount < 0) {
            int cap = (int) (luck * 1.5);
            if (stored + amount < -cap) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.connection_of_fate.bad_misfortune", cap).withColor(0xFFc0f6fc));
                return;
            }
            CustomData.update(DataComponents.CUSTOM_DATA, found.stack, tag -> tag.putInt(LUCK, stored + amount));
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.connection_of_fate.cursed", -amount).withColor(0xFFc0f6fc));
        } else {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.connection_of_fate.bad_amount").withColor(0xFFc0f6fc));
            return;
        }
        openMenu(player);
    }

    private void teleport(ServerPlayer player, UUID markId, UUID holderId, int slot, UUID entityId) {
        Found found = find(player, markId, holderId, slot, entityId);
        if (found == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.connection_of_fate.no_mark").withColor(0xFFc0f6fc));
            return;
        }
        if (found.level == player.serverLevel()) player.teleportTo(found.pos.x, found.pos.y, found.pos.z);
        else player.teleportTo(found.level, found.pos.x, found.pos.y, found.pos.z, Set.of(), player.getYRot(), player.getXRot());
    }

    private void breakConnection(ServerPlayer player, UUID markId, UUID holderId, int slot, UUID entityId) {
        Found found = find(player, markId, holderId, slot, entityId);
        if (found == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.connection_of_fate.out_of_reach").withColor(0xFFc0f6fc));
            return;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, found.stack, tag -> {
            tag.remove(OWNER);
            tag.remove(LUCK);
            tag.remove(SEQUENCE);
            tag.remove(ID);
        });
        if (markId.equals(linkItem.get(player.getUUID())) && !stillExists(player, markId)) {
            link.remove(player.getUUID());
            linkItem.remove(player.getUUID());
        }
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.connection_of_fate.broken").withColor(0xFFc0f6fc));
        openMenu(player);
    }

    private record Found(ItemStack stack, ServerLevel level, Vec3 pos) {}

    private static List<OpenConnectionOfFatePacket.MarkLine> survey(ServerPlayer owner) {
        List<OpenConnectionOfFatePacket.MarkLine> lines = new ArrayList<>();
        Set<UUID> seenEntities = new HashSet<>();
        for (ServerPlayer player : owner.server.getPlayerList().getPlayers()) {
            var inventory = player.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (!owner.getUUID().equals(ownerOf(stack))) continue;
                lines.add(line(ensureId(stack), player.getUUID(), slot, NONE, stack, player.getGameProfile().getName(), player.position(), player.serverLevel()));
            }
            if (!(player.level() instanceof ServerLevel level)) continue;
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(64))) {
                if (!seenEntities.add(item.getUUID())) continue;
                ItemStack stack = item.getItem();
                if (!owner.getUUID().equals(ownerOf(stack))) continue;
                lines.add(line(ensureId(stack), NONE, -1, item.getUUID(), stack, "", item.position(), level));
            }
        }
        return lines;
    }

    private static OpenConnectionOfFatePacket.MarkLine line(UUID markId, UUID holderId, int slot, UUID entityId, ItemStack stack, String holder, Vec3 pos, ServerLevel level) {
        return new OpenConnectionOfFatePacket.MarkLine(markId, holderId, slot, entityId, stack.getHoverName().getString(), holder, (int) pos.x, (int) pos.y, (int) pos.z, level.dimension().location().getPath());
    }

    private static Found find(ServerPlayer owner, UUID markId, UUID holderId, int slot, UUID entityId) {
        if (holderId != null && !NONE.equals(holderId)) {
            ServerPlayer holder = owner.server.getPlayerList().getPlayer(holderId);
            if (holder != null) {
                Found found = inInventory(holder, markId, slot);
                if (found != null) return found;
            }
        }
        if (entityId != null && !NONE.equals(entityId)) {
            for (ServerLevel level : owner.server.getAllLevels()) {
                if (level.getEntity(entityId) instanceof ItemEntity item && markId.equals(idOf(item.getItem())) && owner.getUUID().equals(ownerOf(item.getItem()))) {
                    return new Found(item.getItem(), level, item.position());
                }
            }
        }
        for (ServerPlayer player : owner.server.getPlayerList().getPlayers()) {
            Found found = inInventory(player, markId, -1);
            if (found != null) return found;
            if (!(player.level() instanceof ServerLevel level)) continue;
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(64))) {
                if (markId.equals(idOf(item.getItem())) && owner.getUUID().equals(ownerOf(item.getItem()))) {
                    return new Found(item.getItem(), level, item.position());
                }
            }
        }
        return null;
    }

    private static Found inInventory(ServerPlayer holder, UUID markId, int slot) {
        var inventory = holder.getInventory();
        if (slot >= 0 && slot < inventory.getContainerSize()) {
            ItemStack stack = inventory.getItem(slot);
            if (markId.equals(idOf(stack))) return new Found(stack, holder.serverLevel(), holder.position());
        }
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (markId.equals(idOf(stack))) return new Found(stack, holder.serverLevel(), holder.position());
        }
        return null;
    }

    private static boolean stillExists(ServerPlayer owner, UUID markId) {
        for (OpenConnectionOfFatePacket.MarkLine line : survey(owner)) {
            if (markId.equals(line.markId())) return true;
        }
        return false;
    }

    private static UUID ensureId(ItemStack stack) {
        UUID id = idOf(stack);
        if (id != null) return id;
        UUID created = UUID.randomUUID();
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putUUID(ID, created));
        return created;
    }

    private static UUID idOf(ItemStack stack) {
        CompoundTag tag = tag(stack);
        return tag != null && tag.hasUUID(ID) ? tag.getUUID(ID) : null;
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide) return;
        lend(player);
        if (!HighSpiritualityAbility.applies(player)) return;
        dream(player);
    }

    private static void dream(ServerPlayer player) {
        boolean asleep = player.isSleeping() || player.hasEffect(ModEffects.ASLEEP);
        UUID guestId = dreamGuest.get(player.getUUID());
        if (!asleep) {
            if (guestId == null) return;
            ServerPlayer guest = player.server.getPlayerList().getPlayer(guestId);
            DreamReturn back = dreamReturn.remove(guestId);
            dreaming.remove(player.getUUID());
            dreaming.remove(guestId);
            dreamGuest.remove(player.getUUID());
            if (guest != null && back != null) {
                ServerLevel home = player.server.getLevel(back.dimension());
                if (home != null) guest.teleportTo(home, back.pos().x, back.pos().y, back.pos().z, Set.of(), guest.getYRot(), guest.getXRot());
            }
            return;
        }
        if (guestId != null) return;
        ServerPlayer other = partner(player);
        if (other == null || other == player) return;
        dreamReturn.put(other.getUUID(), new DreamReturn(other.serverLevel().dimension(), other.position()));
        dreamGuest.put(player.getUUID(), other.getUUID());
        dreaming.add(player.getUUID());
        dreaming.add(other.getUUID());
        other.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), Set.of(), other.getYRot(), other.getXRot());
        other.addEffect(new MobEffectInstance(ModEffects.ASLEEP, 20 * 30, 0, false, false, true));
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.connection_of_fate.dream", other.getName()).withColor(0xFFc0f6fc));
    }

    private static ServerPlayer partner(ServerPlayer player) {
        UUID linked = link.get(player.getUUID());
        if (linked != null) {
            ServerPlayer other = player.server.getPlayerList().getPlayer(linked);
            if (other != null) return other;
        }
        for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
            if (other == player) continue;
            if (holds(other, player.getUUID())) return other;
        }
        return null;
    }

    @SubscribeEvent
    public static void onDreamHurt(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!dreaming.contains(victim.getUUID())) return;
        Entity attacker = event.getSource().getEntity();
        if (!(attacker instanceof LivingEntity living) || !dreaming.contains(living.getUUID())) return;
        if (spiritual(event.getSource())) return;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onAttacked(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer holder) || holder.level().isClientSide) return;
        UUID owner = ownerInInventory(holder);
        if (owner == null || owner.equals(holder.getUUID())) return;
        ServerPlayer soothsayer = holder.server.getPlayerList().getPlayer(owner);
        if (soothsayer == null) return;
        long now = holder.serverLevel().getGameTime();
        if (now < attackNotice.getOrDefault(soothsayer.getUUID(), 0L)) return;
        attackNotice.put(soothsayer.getUUID(), now + 20 * 5);
        AbilityUtil.sendActionBar(soothsayer, Component.translatable("ability.lotmcraft.connection_of_fate.attacked", holder.getName()).withColor(0xFFc0f6fc));

    }

    @SubscribeEvent
    public static void onReboot(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer holder)) return;
        if (event.getNewDamage() < holder.getHealth()) return;
        ItemStack stack = rebootStack(holder);
        if (stack == null) return;
        long now = holder.serverLevel().getGameTime();
        if (now < reboot.getOrDefault(holder.getUUID(), 0L)) return;
        event.setNewDamage(0);
        holder.setHealth(holder.getMaxHealth());
        holder.invulnerableTime = 60;
        reboot.put(holder.getUUID(), now + 20 * 60 * 10);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            int current = tag.getInt(LUCK);
            if (current > 0) tag.putInt(LUCK, Math.max(0, current - 50));
        });
        AbilityUtil.sendActionBar(holder, Component.translatable("ability.lotmcraft.connection_of_fate.reboot").withColor(0xFFc0f6fc));
    }

    private static ItemStack rebootStack(ServerPlayer holder) {
        ItemStack hand = holder.getMainHandItem();
        if (canReboot(hand, holder)) return hand;
        var inventory = holder.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == hand) continue;
            if (canReboot(stack, holder)) return stack;
        }
        return null;
    }

    private static boolean canReboot(ItemStack stack, ServerPlayer holder) {
        CompoundTag tag = tag(stack);
        if (tag == null || !tag.hasUUID(OWNER) || tag.getUUID(OWNER).equals(holder.getUUID())) return false;
        ServerPlayer owner = holder.server.getPlayerList().getPlayer(tag.getUUID(OWNER));
        int sequence = owner == null ? tag.getInt(SEQUENCE) : BeyonderData.getSequence(owner);
        return sequence <= 1;
    }

    private static void lend(ServerPlayer player) {
        int portion = carried(player);
        int previous = lent.getOrDefault(player.getUUID(), 0);
        if (previous == portion) return;
        LuckComponent component = player.getData(ModAttachments.LUCK_COMPONENT.get());
        AbilityUtil.setTargetLuck(player, player, component.getLuck() - previous + portion);
        if (portion == 0) lent.remove(player.getUUID());
        else lent.put(player.getUUID(), portion);
    }

    private static int carried(ServerPlayer player) {
        int portion = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            UUID owner = ownerOf(stack);
            if (owner == null || owner.equals(player.getUUID())) continue;
            portion += luckOf(stack);
        }
        return portion;
    }

    private static boolean holds(Player player, UUID owner) {
        if (owner.equals(ownerOf(player.getMainHandItem())) || owner.equals(ownerOf(player.getOffhandItem()))) return true;
        for (ItemStack stack : player.getInventory().items) {
            if (owner.equals(ownerOf(stack))) return true;
        }
        return false;
    }

    private static UUID ownerInInventory(Player player) {
        UUID owner = ownerOf(player.getMainHandItem());
        if (owner != null) return owner;
        for (ItemStack stack : player.getInventory().items) {
            owner = ownerOf(stack);
            if (owner != null) return owner;
        }
        return null;
    }

    private static boolean spiritual(DamageSource source) {
        return source.is(ModDamageTypes.MIND) || source.is(ModDamageTypes.SPIRITUAL)
                || source.is(ModDamageTypes.UNLUCK) || source.is(ModDamageTypes.IMAGINATION) || source.is(ModDamageTypes.CHAOS);
    }

    private static UUID ownerOf(ItemStack stack) {
        CompoundTag tag = tag(stack);
        return tag != null && tag.hasUUID(OWNER) ? tag.getUUID(OWNER) : null;
    }

    private static int luckOf(ItemStack stack) {
        CompoundTag tag = tag(stack);
        return tag == null ? 0 : tag.getInt(LUCK);
    }

    private static CompoundTag tag(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? null : data.copyTag();
    }
}
