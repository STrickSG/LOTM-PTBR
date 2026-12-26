package de.jakob.lotm.beyonders.abilities.abyss.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.SanityCapHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class UnshackledDesireAbility extends PassiveAbility {

    private static final double SCAN_RANGE = 12;
    private static final double PRIDE_RANGE = 32;
    private static final int RETRY_TICKS = 20 * 30;
    private static final boolean USE_EATEN_FOODS = true;
    private static final String EATEN_KEY = "lotm_unshackled_eaten_foods";
    // Indexed by sequence 9..3. Minutes, except SLOTH_SEC (seconds) and PENALTY (fraction of max sanity).
    private static final Map<Integer, Integer> INTERVAL_MIN = Map.of(9, 8, 8, 6, 7, 4, 6, 3, 5, 4, 4, 6, 3, 8);
    private static final Map<Integer, Integer> LIMIT_MIN    = Map.of(9, 10, 8, 8, 7, 6, 6, 4, 5, 6, 4, 8, 3, 10);
    private static final Map<Integer, Integer> HOLD_MIN     = Map.of(9, 2, 8, 3, 7, 4, 6, 5, 5, 4, 4, 3, 3, 2);
    private static final Map<Integer, Integer> SLOTH_SEC    = Map.of(9, 30, 8, 45, 7, 60, 6, 90, 5, 60, 4, 45, 3, 30);
    private static final Map<Integer, Float> PENALTY = Map.of(9, 0.03f, 8, 0.04f, 7, 0.05f, 6, 0.06f, 5, 0.05f, 4, 0.04f, 3, 0.03f);
    private static final Set<Item> VALUABLES = Set.of(Items.DIAMOND, Items.NETHERITE_INGOT, Items.EMERALD, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.ELYTRA, Items.TOTEM_OF_UNDYING, Items.NETHER_STAR);
    private enum Type { EAT, STEAL, KILL, PRIDE, SLOTH }
    private static class Desire {
        final Type type; final Item item; final UUID target; final long deadline; final long holdTicks;
        Component successMsg = Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.satisfied", "Your desire has been satisfied.");
        Component failMsg = Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.failed", "You failed to satisfy your desire. Your mind frays.");
        long heldSince = -1;
        // Sloth
        long stillTicks;
        long stillSince = -1;
        Vec3 lastPos;
        Desire(Type type, Item item, UUID target, long deadline, long holdTicks) {this.type = type; this.item = item; this.target = target; this.deadline = deadline; this.holdTicks = holdTicks;}
        Desire messages(Component success, Component fail) { this.successMsg = success; this.failMsg = fail; return this; }
    }
    private static final Map<UUID, Desire> current = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> nextDesireAt = new ConcurrentHashMap<>();

    public UnshackledDesireAbility(String id) {super(id);}

    @Override
    public Map<String, Integer> getRequirements() {return new HashMap<>(Map.of("abyss", 9));}
    @Override
    public boolean shouldApplyTo(LivingEntity entity) {
        if (!super.shouldApplyTo(entity)) return false;
        return BeyonderData.getSequence(entity) >= 3;
    }
    //Tick
    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) return;
        if (player.tickCount % 20 != 0) return;
        if (player.isCreative() || player.isSpectator()) {
            current.remove(player.getUUID());
            nextDesireAt.remove(player.getUUID());
            return;
        }
        int seq = BeyonderData.getSequence(player);
        if (seq < 3 || seq > 9 || !shouldApplyTo(player)) {
            current.remove(player.getUUID());
            nextDesireAt.remove(player.getUUID());
            SanityCapHelper.remove(player);
            return;
        }
        long now = serverLevel.getGameTime();
        UUID id = player.getUUID();
        Desire desire = current.get(id);
        if (desire != null) {
            tickDesire(player, desire, now, seq);
            return;
        }
        long next = nextDesireAt.computeIfAbsent(id, k -> now + INTERVAL_MIN.get(seq) * 1200L);
        if (now < next) return;
        Desire created = createDesire(player, serverLevel, now, seq);
        if (created == null) nextDesireAt.put(id, now + RETRY_TICKS);
        else {
            current.put(id, created);
            nextDesireAt.put(id, created.deadline + INTERVAL_MIN.get(seq) * 1200L);
        }
    }
    private static void tickDesire(ServerPlayer player, Desire d, long now, int seq) {
        if (d.type == Type.STEAL) {
            if (!hasItem(player, d.item)) d.heldSince = -1;
            else {
                if (d.heldSince < 0) d.heldSince = now;
                if (now - d.heldSince >= d.holdTicks) { complete(player); return; }
            }
        }
        if (d.type == Type.SLOTH) {
            Vec3 pos = player.position();
            if (d.lastPos == null || pos.distanceToSqr(d.lastPos) > 0.25) {
                d.lastPos = pos;
                d.stillSince = now;
            }
            else if (now - d.stillSince >= d.stillTicks) {
                complete(player);
                return;
            }
        }
        if (now > d.deadline) fail(player, seq);
    }
    //Food pool
    private static List<Item> eatenFoods(Player p) {
        ListTag tag = p.getPersistentData().getList(EATEN_KEY, Tag.TAG_STRING);
        List<Item> out = new ArrayList<>();
        for (int i = 0; i < tag.size(); i++) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString(i));
            if (id != null && BuiltInRegistries.ITEM.containsKey(id)) out.add(BuiltInRegistries.ITEM.get(id));
        }
        return out;
    }
    private static void recordEaten(Player p, Item item) {
        String id = BuiltInRegistries.ITEM.getKey(item).toString();
        ListTag tag = p.getPersistentData().getList(EATEN_KEY, Tag.TAG_STRING);
        for (int i = 0; i < tag.size(); i++) if (tag.getString(i).equals(id)) return;
        tag.add(StringTag.valueOf(id));
        p.getPersistentData().put(EATEN_KEY, tag);
    }
    private static List<Item> allFoods() {
        List<Item> out = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item.getDefaultInstance().has(DataComponents.FOOD)) out.add(item);
        }
        return out;
    }
    private static Item pickFood(ServerPlayer player) {
        List<Item> pool = USE_EATEN_FOODS ? eatenFoods(player) : List.of();
        if (pool.isEmpty()) pool = allFoods();
        if (pool.isEmpty()) return null;
        return pool.get(player.getRandom().nextInt(pool.size()));
    }
    private static String nameOf(Item item) {return new ItemStack(item).getHoverName().getString();}

    //Desire creation
    private static Desire createDesire(ServerPlayer player, ServerLevel level, long now, int seq) {
        int minutes = LIMIT_MIN.get(seq);
        int holdMinutes = HOLD_MIN.get(seq);
        long deadline = now + minutes * 1200L;
        long holdTicks = holdMinutes * 1200L;
        List<Runnable> options = new ArrayList<>();
        Desire[] result = new Desire[1];
        List<Player> others = level.getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(SCAN_RANGE), p -> p != player && p.isAlive() && !p.isCreative() && !p.isSpectator() && !AllyUtil.areAllies(player, p));
        // Gluttony
        Item food = pickFood(player);
        if (food != null) {
            String foodName = nameOf(food);
            options.add(() -> {
                result[0] = new Desire(Type.EAT, food, null, deadline, 0).messages(
                        Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.eat_success", "You finally taste the %s, but it turns to ash on your tongue and the craving is gone.", foodName),
                        Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.eat_fail", "You never ate the %s. It was only food, but the thought gnaws at your mind.", foodName));
                AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.the_thought_of_s_will_not", "The thought of %s will not leave you. You have to eat it. You have %s minutes to satisfy this desire.", String.valueOf(foodName), String.valueOf(minutes)));
            });
        }
        for (Player other : others) {
            String otherName = other.getName().getString();
            // Greed / Envy
            for (ItemStack s : heldAndWorn(other)) {
                if (isDesirable(s) && !hasItem(player, s.getItem())) {
                    String itemName = s.getHoverName().getString();
                    options.add(() -> {
                        result[0] = new Desire(Type.STEAL, s.getItem(), other.getUUID(), deadline, holdTicks).messages(
                                Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.steal_success", "You have gotten %s's %s, but you have grown bored and no longer care about it.", otherName, itemName),
                                Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.steal_fail", "You don't have %s's %s. It was just a worthless trinket, but the thought of not getting it hurts your mind.", otherName, itemName));
                        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.you_have_seen_s_with_s", "You have seen %s with %s before. Now you want it one way or the other. Obtain it within %s minutes and keep it for %s minutes.", String.valueOf(otherName), String.valueOf(itemName), String.valueOf(minutes), String.valueOf(holdMinutes)));
                    });
                }
            }
            // Wrath
            if (other.distanceTo(player) < 1.5) {
                options.add(() -> {
                    result[0] = new Desire(Type.KILL, null, other.getUUID(), deadline, 0).messages(
                            Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.kill_success", "%s is dead, and you feel nothing at all. The urge is gone.", otherName),
                            Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.kill_fail", "%s still draws breath. The rage festers in your mind.", otherName));
                    AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.s_brushed_against_you_and_something", "%s brushed against you, and something inside you snapped. You have an urge to kill them. You have %s minutes to satisfy this desire.", String.valueOf(otherName), String.valueOf(minutes)));
                });
            }
        }
        // Pride
        if (!others.isEmpty()) {
            String myName = player.getGameProfile().getName();
            options.add(() -> {
                result[0] = new Desire(Type.PRIDE, null, null, deadline, 0).messages(
                        Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.pride_success", "Your name has been spoken aloud, and the thrill of it already fades."),
                        Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.pride_fail", "No one spoke your name. The slight festers in your mind."));
                AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.your_pride_demands_to_be_recognized", "Your pride demands to be recognized. Make a nearby player say your full name, %s, in chat. You have %s minutes to satisfy this desire.", String.valueOf(myName), String.valueOf(minutes)));
            });
        }
        // Sloth
        int stillSeconds = SLOTH_SEC.get(seq);
        options.add(() -> {
            Desire d = new Desire(Type.SLOTH, null, null, deadline, 0).messages(
                    Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.sloth_success", "You have rested long enough, and the heavy laziness lifts from you."),
                    Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.sloth_fail", "You could not find rest. The restlessness frays your mind."));
            d.stillTicks = stillSeconds * 20L;
            result[0] = d;
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.a_heavy_laziness_settles_over_you", "A heavy laziness settles over you. Stand completely still for %s seconds. You have %s minutes to satisfy this desire.", String.valueOf(stillSeconds), String.valueOf(minutes)));
        });
        options.get(player.getRandom().nextInt(options.size())).run();
        return result[0];
    }

    private static List<ItemStack> heldAndWorn(Player p) {
        List<ItemStack> list = new ArrayList<>();
        list.add(p.getMainHandItem());
        list.add(p.getOffhandItem());
        p.getArmorSlots().forEach(list::add);
        return list;
    }
    private static boolean isDesirable(ItemStack s) {
        if (s.isEmpty()) return false;
        return VALUABLES.contains(s.getItem()) || s.isEnchanted() || s.has(DataComponents.STORED_ENCHANTMENTS) || s.getItem() instanceof ArmorItem;
    }
    private static boolean hasItem(Player p, Item item) {
        for (ItemStack s : p.getInventory().items) if (s.is(item)) return true;
        for (ItemStack s : p.getInventory().armor) if (s.is(item)) return true;
        return p.getOffhandItem().is(item);
    }
    private static void complete(ServerPlayer player) {
        Desire d = current.remove(player.getUUID());
        SanityCapHelper.remove(player);
        AbilityUtil.sendActionBar(player, d != null ? d.successMsg : Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.satisfied", "Your desire has been satisfied."));
    }
    private static void fail(ServerPlayer player, int seq) {
        Desire d = current.remove(player.getUUID());
        SanityCapHelper.add(player, PENALTY.get(seq));
        AbilityUtil.sendActionBar(player, d != null ? d.failMsg : Component.translatableWithFallback("lotmcraft.msg.unshackled_desire_ability.failed", "You failed to satisfy your desire. Your mind frays."));
    }
    //Events
    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getItem().has(DataComponents.FOOD)) recordEaten(player, event.getItem().getItem());
        Desire d = current.get(player.getUUID());
        if (d != null && d.type == Type.EAT && event.getItem().is(d.item)) complete(player);
    }
    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        Desire d = current.get(player.getUUID());
        if (d != null && d.type == Type.KILL && event.getEntity().getUUID().equals(d.target)) complete(player);
    }
    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer speaker = event.getPlayer();
        if (!(speaker.level() instanceof ServerLevel level)) return;
        String text = event.getRawText().toLowerCase(Locale.ROOT);
        for (Map.Entry<UUID, Desire> entry : current.entrySet()) {
            if (entry.getValue().type != Type.PRIDE || entry.getKey().equals(speaker.getUUID())) continue;
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(entry.getKey());
            if (owner == null || owner.level() != speaker.level() || owner.distanceTo(speaker) > PRIDE_RANGE) continue;
            if (text.contains(owner.getGameProfile().getName().toLowerCase(Locale.ROOT))) complete(owner);
        }
    }
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        current.remove(player.getUUID());
        nextDesireAt.remove(player.getUUID());
    }
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        current.remove(id);
        nextDesireAt.remove(id);
    }
}