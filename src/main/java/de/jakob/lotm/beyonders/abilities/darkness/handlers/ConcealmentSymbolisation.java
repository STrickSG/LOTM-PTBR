package de.jakob.lotm.beyonders.abilities.darkness.handlers;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.darkness_pathway.ConcealedDomainEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ConcealmentSymbolisation {
    private static final Map<UUID, ConcealedDomainEntity> ACTIVE = new ConcurrentHashMap<>();

    private ConcealmentSymbolisation() {
    }

    public static boolean active(LivingEntity entity) {
        return ACTIVE.containsKey(entity.getUUID());
    }

    public static void toggle(ServerPlayer player) {
        if (stop(player)) return;
        ServerLevel level = player.serverLevel();
        ConcealedDomainEntity existing = ConcealedDomainEntity.getActiveForOwner(player.getUUID());
        if (existing != null) existing.discard();
        ConcealedDomainEntity domain = new ConcealedDomainEntity(ModEntities.CONCEALED_DOMAIN.get(), level);
        domain.setOwner(player);
        domain.setPos(player.position());
        domain.unbreakable = true;
        level.addFreshEntity(domain);
        ConcealedDomainEntity.registerForOwner(player.getUUID(), domain);
        ACTIVE.put(player.getUUID(), domain);
        FxHandler.play(level, "darkness_birth", player.position(), 2.0);
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.PLAYERS, 1.2f, 0.6f);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.concealment.symbolisation_on").withColor(0xFF3300b5));
    }

    private static boolean stop(ServerPlayer player) {
        ConcealedDomainEntity domain = ACTIVE.remove(player.getUUID());
        if (domain == null) return false;
        if (!domain.isRemoved()) domain.discard();
        player.removeEffect(MobEffects.INVISIBILITY);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.concealment.symbolisation_off").withColor(0xFF3300b5));
        return true;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !ACTIVE.containsKey(player.getUUID())) return;
        ConcealedDomainEntity domain = ACTIVE.get(player.getUUID());
        if (domain.isRemoved() || !player.isAlive() || BeyonderData.getSequence(player) > 0) {
            stop(player);
            return;
        }
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, false, false, false));
        if (player.tickCount % 20 != 0) return;
        if (BeyonderData.getSpirituality(player) < 400) {
            stop(player);
            return;
        }
        BeyonderData.reduceSpirituality(player, 400);
        int seq = BeyonderData.getSequence(player);
        for (LivingEntity target : AbilityUtil.getNearbyEntities(player, player.serverLevel(), domain.position(), ConcealedDomainEntity.RADIUS)) {
            if (AllyUtil.areAllies(player, target)) continue;
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 3, false, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 3, false, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2, false, false, false));
            target.getData(ModAttachments.SANITY_COMPONENT.get()).decreaseSanityWithSequenceDifference(0.02f, target, BeyonderData.getSequence(target), seq);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (ACTIVE.containsKey(event.getEntity().getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) stop(player);
    }
}
