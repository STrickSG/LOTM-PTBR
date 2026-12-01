package de.jakob.lotm.beyonders.abilities.hermit.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitSightPacket;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class SpiritualIntuitionAbility extends PassiveAbility {

    private static final int COOLDOWN = 160;
    private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();

    public SpiritualIntuitionAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HermitUtil.PATHWAY, 7));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        if (level.getGameTime() - LAST.getOrDefault(player.getUUID(), -1000L) < COOLDOWN) return;
        Vec3 center = player.position().add(0, player.getBbHeight() * 0.5, 0);
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(14))) {
            Entity owner = p.getOwner();
            if (owner == player || (owner instanceof LivingEntity o && AllyUtil.areAllies(player, o))) continue;
            Vec3 v = p.getDeltaMovement();
            double speed2 = v.lengthSqr();
            if (speed2 < 0.04) continue;
            Vec3 r = center.subtract(p.position());
            double t = r.dot(v) / speed2;
            if (t <= 0 || t > 14) continue;
            if (r.subtract(v.scale(t)).length() > 1.4) continue;
            warn(player, p.position());
            return;
        }
    }

    private static void warn(ServerPlayer player, Vec3 from) {
        LAST.put(player.getUUID(), player.level().getGameTime());
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 1.9f);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 25, 1, false, false, true));
        PacketHandler.sendToPlayer(player, HermitSightPacket.at(HermitSightPacket.WARNING, from, 0, 16));
    }

    @SubscribeEvent
    public static void onAbilityUse(AbilityUseEvent event) {
        LivingEntity caster = event.getEntity();
        if (caster == null || caster.level().isClientSide) return;
        for (ServerPlayer player : ((net.minecraft.server.level.ServerLevel) caster.level()).players()) {
            if (player == caster || !HermitUtil.atLeast(player, 7) || player.distanceToSqr(caster) > 32 * 32) continue;
            if (AllyUtil.areAllies(player, caster)) continue;
            if (player.level().getGameTime() - LAST.getOrDefault(player.getUUID(), -1000L) < COOLDOWN) continue;
            boolean aimed = caster instanceof Mob mob ? mob.getTarget() == player
                    : player.getEyePosition().subtract(caster.getEyePosition()).normalize().dot(caster.getLookAngle()) > 0.97;
            if (aimed) warn(player, caster.getEyePosition());
        }
    }
}
