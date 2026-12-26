package de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class HighSpiritualityAbility extends PassiveAbility {
    public HighSpiritualityAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 2));
    }

    public static boolean applies(LivingEntity entity) {
        PassiveAbility ability = PassiveAbilityHandler.getById("high_spirituality_ability");
        return ability != null && ability.shouldApplyTo(entity);
    }

    public static boolean blocksDream(LivingEntity visionary, LivingEntity target) {
        return target != null && applies(target) && BeyonderData.getSequence(visionary) >= BeyonderData.getSequence(target);
    }

    public static boolean blocksTeleport(LivingEntity traveler) {
        if (!(traveler.level() instanceof ServerLevel level)) return false;
        int sequence = BeyonderData.getSequence(traveler);
        for (ServerPlayer soothsayer : level.players()) {
            if (soothsayer == traveler || !applies(soothsayer) || soothsayer.distanceTo(traveler) > 32) continue;
            if (BeyonderData.getSequence(soothsayer) < sequence) return true;
        }
        return false;
    }

    public static void revived(LivingEntity demoness) {
        tell(demoness, "ability.lotmcraft.high_spirituality.revived");
    }

    public static void mirrored(LivingEntity demoness) {
        tell(demoness, "ability.lotmcraft.high_spirituality.mirror");
    }

    private static void tell(LivingEntity source, String key) {
        if (!(source.level() instanceof ServerLevel level)) return;
        for (ServerPlayer soothsayer : level.players()) {
            if (!applies(soothsayer) || soothsayer.distanceTo(source) > 64) continue;
            AbilityUtil.sendActionBar(soothsayer, Component.translatable(key).withColor(0xFFc0f6fc));

        }
    }

    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent event) {
        if (!(event.getEntity() instanceof LivingEntity traveler)) return;
        if (!blocksTeleport(traveler)) return;
        event.setCanceled(true);
        if (traveler instanceof Player player) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.high_spirituality.no_teleport").withColor(0xFFc0f6fc));
        }
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }
}
