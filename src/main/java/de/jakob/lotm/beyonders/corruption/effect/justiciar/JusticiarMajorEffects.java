package de.jakob.lotm.beyonders.corruption.effect.justiciar;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// Sheet: every 1200s, 0.62% per tick after the cooldown, a random deprivation for 300s.
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class JusticiarMajorEffects implements CorruptionEffectProvider {

    private static final String TIMER = "justiciar_deprivation";
    private static final int COOLDOWN_TICKS = 20 * 600;
    private static final int DURATION_TICKS = 20 * 300;
    private static final float CHANCE_PER_TICK = 0.0062f;
    private static final ResourceLocation JUMP_MODIFIER = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "corruption_no_jump");

    private enum Deprivation {
        MOVEMENT("You can no longer move."), SIGHT("Your eyes no longer see."), HEALING("Your wounds will not mend."),
        SPIRITUALITY("Your spirituality will not return."), LANGUAGE("Words no longer make sense.");

        final String message;
        Deprivation(String message) { this.message = message; }
    }

    private record Active(Deprivation type, long until, float heldSpirituality) {}

    private static final Map<UUID, Active> active = new ConcurrentHashMap<>();

    @Override public String getPathway() { return "justiciar"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (active.containsKey(player.getUUID())) return;
        if (!TriggerTimers.roll(player, TIMER, COOLDOWN_TICKS, CHANCE_PER_TICK)) return;
        Deprivation type = Deprivation.values()[player.getRandom().nextInt(Deprivation.values().length)];
        active.put(player.getUUID(), new Active(type, player.level().getGameTime() + DURATION_TICKS, BeyonderData.getSpirituality(player)));
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.corruption.justiciar.deprivation." + type.name().toLowerCase(java.util.Locale.ROOT), type.message).withColor(0xfcd99f));
    }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        Active current = active.get(player.getUUID());
        if (current == null) return;
        if (player.level().getGameTime() >= current.until()) {
            end(player);
            return;
        }
        switch (current.type()) {
            case MOVEMENT -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 9, false, false, true));
                AttributeInstance jump = player.getAttribute(Attributes.JUMP_STRENGTH);
                if (jump != null) jump.addOrUpdateTransientModifier(new AttributeModifier(JUMP_MODIFIER, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
            case SIGHT -> player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false, false));
            case SPIRITUALITY -> {
                if (BeyonderData.getSpirituality(player) > current.heldSpirituality()) {
                    BeyonderData.setSpirituality(player, current.heldSpirituality());
                }
            }
            default -> { }
        }
    }

    private static void end(ServerPlayer player) {
        Active ended = active.remove(player.getUUID());
        AttributeInstance jump = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null) jump.removeModifier(JUMP_MODIFIER);
        if (ended == null) return;
        switch (ended.type()) {
            case MOVEMENT -> player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            case SIGHT -> player.removeEffect(MobEffects.BLINDNESS);
            default -> { }
        }
    }

    @Override
    public void reset(ServerPlayer player) {
        TriggerTimers.forget(player.getUUID(), TIMER);
        end(player);
    }

    private static boolean has(net.minecraft.world.entity.LivingEntity entity, Deprivation type) {
        Active current = active.get(entity.getUUID());
        return current != null && current.type() == type && entity.level().getGameTime() < current.until() && CorruptionEffects.hasAtLeast(entity, "justiciar", CorruptionTier.MAJOR);
    }
    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (has(event.getEntity(), Deprivation.HEALING)) event.setCanceled(true);
    }
    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        if (!has(event.getPlayer(), Deprivation.LANGUAGE)) return;
        String[] words = event.getMessage().getString().split(" ", -1);
        for (int i = 0; i < words.length; i++) words[i] = scramble(words[i]);
        event.setMessage(Component.literal(String.join(" ", words)));
    }
    private static String scramble(String word) {
        if (word.length() < 3) return word;
        List<Character> letters = new ArrayList<>();
        for (char c : word.toCharArray()) letters.add(c);
        Collections.shuffle(letters);
        StringBuilder result = new StringBuilder();
        for (char c : letters) result.append(c);
        return result.toString();
    }
}