package de.jakob.lotm.beyonders.abilities.demoness.common;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class Enthrallment {
    private static final int DURATION = 20 * 60;
    private static final Map<UUID, Bond> BONDS = new ConcurrentHashMap<>();

    private static final class Bond {
        final LivingEntity target;
        final UUID master;
        final int sequence;
        final long until;
        double will = 100;
        Vec3 last;

        Bond(LivingEntity target, UUID master, int sequence, long until) {
            this.target = target;
            this.master = master;
            this.sequence = sequence;
            this.until = until;
            this.last = target.position();
        }
    }

    private Enthrallment() {
    }

    public static boolean enthralled(LivingEntity target) {
        return BONDS.containsKey(target.getUUID());
    }

    public static void tryEnthrall(LivingEntity master, LivingEntity target, int sequence, int cap) {
        if (sequence > 5 || enthralled(target) || CharmStacks.stacks(target) < cap || !(target.level() instanceof ServerLevel level)) return;
        int targetSeq = BeyonderData.getSequence(target);
        if (BeyonderData.isBeyonder(target) && targetSeq - sequence < 1) return;
        if (target instanceof Mob) {
            if (!SubordinateUtils.turnEntityIntoSubordinate(target, master)) return;
            if (target instanceof Mob mob) mob.setTarget(null);
        } else if (!(target instanceof ServerPlayer)) {
            return;
        }
        BONDS.put(target.getUUID(), new Bond(target, master.getUUID(), sequence, level.getGameTime() + DURATION));
        level.sendParticles(ParticleTypes.HEART, target.getX(), target.getEyeY() + 0.4, target.getZ(), 10, 0.4, 0.3, 0.4, 0);
        DemonessUtil.msg(master, DemonessUtil.CHARM_COLOR, "ability.lotmcraft.charm.enslaved", target.getName());
        if (target instanceof ServerPlayer player) DemonessUtil.msg(player, DemonessUtil.CHARM_COLOR, "ability.lotmcraft.charm.you_are_enslaved", master.getName());
    }

    private static void free(Bond bond) {
        BONDS.remove(bond.target.getUUID());
        if (bond.target instanceof Mob && SubordinateUtils.isSubordinate(bond.target)) SubordinateUtils.release(bond.target);
        if (bond.target instanceof ServerPlayer player) DemonessUtil.msg(player, DemonessUtil.CHARM_COLOR, "ability.lotmcraft.charm.broke_free");
    }

    private static boolean protects(Bond bond, Entity victim) {
        if (victim.getUUID().equals(bond.master)) return true;
        if (!(bond.target.level() instanceof ServerLevel level) || !(level.getEntity(bond.master) instanceof LivingEntity master)) return false;
        return victim instanceof LivingEntity living && AllyUtil.areAllies(master, living);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (BONDS.isEmpty()) return;
        for (Bond bond : BONDS.values()) {
            LivingEntity target = bond.target;
            if (!target.isAlive() || target.isRemoved() || !(target.level() instanceof ServerLevel level)) {
                BONDS.remove(target.getUUID());
                continue;
            }
            long now = level.getGameTime();
            if (now >= bond.until || target.hasEffect(de.jakob.lotm.effect.ModEffects.PURIFICATION)
                    || InteractionHandler.isInteractionPossible(new Location(target.position(), level), "purification", bond.sequence)) {
                free(bond);
                continue;
            }
            if (!(target instanceof ServerPlayer player)) continue;
            Vec3 now3 = player.position();
            bond.will -= Math.min(1.5, now3.distanceTo(bond.last)) * 1.2;
            bond.last = now3;
            if (now % 10 == 0) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.charm.struggle", (int) Math.max(0, bond.will)).withColor(DemonessUtil.CHARM_COLOR));
            }
            if (bond.will <= 0) free(bond);
        }
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        Bond bond = BONDS.get(event.getEntity().getUUID());
        if (bond == null || !(event.getEntity() instanceof ServerPlayer)) return;
        bond.will -= 6;
        if (bond.will <= 0) free(bond);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Bond bond = BONDS.get(event.getEntity().getUUID());
        if (bond != null && protects(bond, event.getTarget())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (BONDS.isEmpty() || victim.level().isClientSide) return;
        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            Bond attackerBond = BONDS.get(attacker.getUUID());
            if (attackerBond != null && attackerBond.target instanceof ServerPlayer && protects(attackerBond, victim)) {
                event.setCanceled(true);
                return;
            }
            Bond victimBond = BONDS.get(victim.getUUID());
            if (victimBond != null && victimBond.target instanceof Mob && attacker.getUUID().equals(victimBond.master)) free(victimBond);
        }
    }

    public static float damageFactor(LivingEntity attacker, LivingEntity victim) {
        return CharmStacks.stacks(attacker) >= 5 && victim.getUUID().equals(CharmStacks.casterOf(attacker)) ? 0.7f : 1f;
    }

    @SubscribeEvent
    public static void onCharmedBlow(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        if (!DemonessUtil.isDemoness(event.getEntity(), 5)) return;
        float factor = damageFactor(attacker, event.getEntity());
        if (factor < 1f) event.setAmount(event.getAmount() * factor);
    }
}
