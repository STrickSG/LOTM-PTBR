package de.jakob.lotm.beyonders.corruption.effect;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public final class BodyDistortion {
    private record State(long until, boolean jumpAndReach) {}
    private static final Map<UUID, State> active = new ConcurrentHashMap<>();
    private BodyDistortion() {}

    private static ResourceLocation id(String name) {return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "corruption_" + name);}
    public static boolean isActive(ServerPlayer player) {
        return active.containsKey(player.getUUID());
    }
    public static void start(ServerPlayer player, int ticks, boolean jumpAndReach) {
        active.put(player.getUUID(), new State(player.level().getGameTime() + ticks, jumpAndReach));
        reroll(player, jumpAndReach);
    }
    public static void tick(ServerPlayer player) {
        State state = active.get(player.getUUID());
        if (state == null) return;
        if (player.level().getGameTime() >= state.until()) {
            clear(player);
            return;
        }
        if ((player.tickCount / 20) % 2 == 0) reroll(player, state.jumpAndReach());
    }
    public static void clear(ServerPlayer player) {
        active.remove(player.getUUID());
        remove(player, Attributes.SCALE, "scale");
        remove(player, Attributes.MOVEMENT_SPEED, "speed");
        remove(player, Attributes.JUMP_STRENGTH, "jump");
        remove(player, Attributes.BLOCK_INTERACTION_RANGE, "block_reach");
        remove(player, Attributes.ENTITY_INTERACTION_RANGE, "entity_reach");
    }
    private static void reroll(ServerPlayer player, boolean jumpAndReach) {
        var random = player.getRandom();
        set(player, Attributes.SCALE, "scale", -0.5 + random.nextDouble() * 1.3, Operation.ADD_MULTIPLIED_TOTAL);     // 0.5x .. 1.8x
        set(player, Attributes.MOVEMENT_SPEED, "speed", -0.4 + random.nextDouble(), Operation.ADD_MULTIPLIED_TOTAL);
        if (jumpAndReach) {
            set(player, Attributes.JUMP_STRENGTH, "jump", -0.5 + random.nextDouble() * 1.3, Operation.ADD_MULTIPLIED_TOTAL);
            double reach = -2.0 + random.nextDouble() * 5.0;
            set(player, Attributes.BLOCK_INTERACTION_RANGE, "block_reach", reach, Operation.ADD_VALUE);
            set(player, Attributes.ENTITY_INTERACTION_RANGE, "entity_reach", reach, Operation.ADD_VALUE);
        }
    }
    private static void set(ServerPlayer player, Holder<Attribute> attribute, String name, double amount, Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) instance.addOrUpdateTransientModifier(new AttributeModifier(id(name), amount, operation));
    }
    private static void remove(ServerPlayer player, Holder<Attribute> attribute, String name) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) instance.removeModifier(id(name));
    }
}