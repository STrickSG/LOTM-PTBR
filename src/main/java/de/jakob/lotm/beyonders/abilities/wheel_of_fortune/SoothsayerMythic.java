package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.LuckComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.HighSpiritualityAbility;
import de.jakob.lotm.events.LuckHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class SoothsayerMythic {
    private static final int IMMUNITY = 20 * 10;
    private static final int COOLDOWN = 20 * 60 * 10;
    private static final Map<UUID, Long> immuneUntil = EntityCleanup.track(new HashMap<>());
    private static final Map<UUID, Long> readyAt = EntityCleanup.track(new HashMap<>());

    private static final Map<UUID, Long> doubling = new HashMap<>();
    private static final Map<UUID, Long> authorityUntil = new HashMap<>();

    private SoothsayerMythic() {
    }

    public static void onFormStart(ServerLevel level, LivingEntity entity) {
        if (!HighSpiritualityAbility.applies(entity)) return;
        long now = level.getGameTime();
        if (now < readyAt.getOrDefault(entity.getUUID(), 0L)) return;
        readyAt.put(entity.getUUID(), now + COOLDOWN);
        immuneUntil.put(entity.getUUID(), now + IMMUNITY);
        doubling.put(entity.getUUID(), Long.MAX_VALUE);
        int cap = LuckHandler.capForSequence(BeyonderData.getSequence(entity)) + FateAbility.extraCap(entity);
        AbilityUtil.setTargetLuck(entity, entity, Math.min(LuckComponent.HARD_MAX, cap));
    }

    public static void onFormStop(LivingEntity entity) {
        doubling.remove(entity.getUUID());
    }

    public static int gain(LivingEntity entity, int amount) {
        if (amount <= 0 || entity == null) return amount;
        long until = doubling.getOrDefault(entity.getUUID(), 0L);
        if (!(entity.level() instanceof ServerLevel level) || level.getGameTime() > until) return amount;
        return amount * 2;
    }

    @SubscribeEvent
    public static void onUse(AbilityUseEvent event) {
        Ability ability = event.getAbility();
        LivingEntity caster = event.getEntity();
        if (ability == null || caster == null || !ability.getId().contains("authority")) return;
        if (!(caster.level() instanceof ServerLevel level)) return;
        authorityUntil.put(caster.getUUID(), level.getGameTime() + 60);
    }

    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        long until = immuneUntil.getOrDefault(victim.getUUID(), 0L);
        if (level.getGameTime() > until) return;
        Entity attacker = event.getSource().getEntity();
        if (attacker != null && level.getGameTime() <= authorityUntil.getOrDefault(attacker.getUUID(), 0L)) return;
        event.setCanceled(true);
    }
}
