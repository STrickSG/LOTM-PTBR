package de.jakob.lotm.beyonders.abilities.tyrant.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.sun.SunPurity;
import de.jakob.lotm.beyonders.abilities.twilight_giant.ArsenalOfDawnAbility;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.LightningEntity;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.WindBladeEntity;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ArrowNockEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class LightningArrowAbility extends PassiveAbility {
    private static final int PURIFY_TICKS = 100;
    private static final float WRATH_LIGHTNING_CHANCE = 0.1f;
    private static final float WRATH_LIGHTNING_DAMAGE = 10f;
    private static final int COLOR = 0x11A8DD;

    public LightningArrowAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 5));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    private static final DustParticleOptions dust = new DustParticleOptions(new Vector3f(0, 0.75f, .9f), 2);

    private static boolean applies(LivingEntity entity) {
        return PassiveAbilityHandler.getById("lightning_arrow_ability") instanceof LightningArrowAbility ability && ability.shouldApplyTo(entity);
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if(!(event.getLevel() instanceof ServerLevel serverLevel)) return;

        if (!(event.getEntity() instanceof AbstractArrow arrow) || (arrow instanceof WindBladeEntity blade && !blade.isArrowMode()))
            return;

        if (!(arrow.getOwner() instanceof Player player))
            return;

        if(!((LightningArrowAbility) PassiveAbilityHandler.getById("lightning_arrow_ability")).shouldApplyTo(player)) {
            return;
        }

        if(event.loadedFromDisk()) return;

        ParticleUtil.spawnParticles(
                serverLevel,
                ModParticles.LIGHTNING.get(),
                player.getEyePosition(),
                20, .4, .1
        );

        serverLevel.playSound(null, arrow.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, arrow.getSoundSource(), 1.0f, 1.0f);

        arrow.setDeltaMovement(
                arrow.getDeltaMovement().scale(2.0)
        );

        arrow.setBaseDamage(
                arrow.getBaseDamage() * 2.0
        );
    }

    @SubscribeEvent
    public static void onArrowHit(ProjectileImpactEvent event) {
        if(!(event.getProjectile() instanceof AbstractArrow arrow) || (arrow instanceof WindBladeEntity blade && !blade.isArrowMode()))
            return;

        if (!(arrow.getOwner() instanceof Player player))
            return;

        if(!((LightningArrowAbility) PassiveAbilityHandler.getById("lightning_arrow_ability")).shouldApplyTo(player)) {
            return;
        }

        Level level = arrow.level();
        if(!(level instanceof ServerLevel serverLevel)) return;
        ParticleUtil.spawnParticles(
                serverLevel,
                ModParticles.LIGHTNING.get(),
                arrow.position(),
                50, .2, .2
        );

        if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity target && target != player) {
            SunPurity.purify(target, player, PURIFY_TICKS);
        }

        if (WrathPassiveAbility.active(player) && player.getRandom().nextFloat() < WRATH_LIGHTNING_CHANCE) {
            Vec3 at = event.getRayTraceResult().getLocation();
            serverLevel.addFreshEntity(new LightningEntity(serverLevel, player, at, 50, 2, WRATH_LIGHTNING_DAMAGE, BeyonderData.isGriefingEnabled(player), 0, 200, COLOR));
        }
    }

    @SubscribeEvent
    public static void onArrowDamage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow arrow) || (arrow instanceof WindBladeEntity blade && !blade.isArrowMode()))
            return;

        if (!(arrow.getOwner() instanceof Player player) || !(player.level() instanceof ServerLevel level) || !applies(player))
            return;

        ArsenalOfDawnAbility.purify(event, player, level);
    }

    @SubscribeEvent
    public static void onArrowNock(ArrowNockEvent event) {
        Player player = event.getEntity();
        if (event.hasAmmo() || !applies(player)) return;

        player.startUsingItem(event.getHand());
        event.setAction(InteractionResultHolder.consume(event.getBow()));
    }

    @SubscribeEvent
    public static void onStopUsing(LivingEntityUseItemEvent.Stop event) {
        if (!(event.getEntity() instanceof Player player) || !(player.level() instanceof ServerLevel level)) return;

        ItemStack bow = event.getItem();
        if (!(bow.getItem() instanceof BowItem bowItem) || !player.getProjectile(bow).isEmpty() || !applies(player)) return;

        float power = BowItem.getPowerForTime(bowItem.getUseDuration(bow, player) - event.getDuration());
        if (power < 0.1f) return;

        WindBladeEntity blade = new WindBladeEntity(level, player, 0, false);
        blade.setArrowMode(true);
        blade.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
        blade.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, power * 3f, 1f);
        blade.setCritArrow(power >= 1f);
        level.addFreshEntity(blade);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST, SoundSource.PLAYERS, 1f, 1.4f + power * 0.4f);
        bow.hurtAndBreak(1, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
    }
}
