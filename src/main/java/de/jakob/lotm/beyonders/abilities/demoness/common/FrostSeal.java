package de.jakob.lotm.beyonders.abilities.demoness.common;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.effect.ModEffects;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class FrostSeal {

    private static final ResourceLocation FROZEN = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "frost_sealed");
    private static final int STRUGGLE_GAP = 4;

    private static final class Seal {
        final LivingEntity target;
        final boolean self;
        final Vec3 anchor;
        final int hitsTotal;
        final boolean hadNoAi;
        int hitsLeft;
        long until;
        long lastStruggle;

        Seal(LivingEntity target, boolean self, int hits, long until, boolean hadNoAi) {
            this.target = target;
            this.self = self;
            this.anchor = target.position();
            this.hitsTotal = hits;
            this.hitsLeft = hits;
            this.until = until;
            this.hadNoAi = hadNoAi;
        }
    }

    private static final Map<UUID, Seal> SEALS = new ConcurrentHashMap<>();

    private FrostSeal() {
    }

    public static boolean isSealed(LivingEntity entity) {
        return SEALS.containsKey(entity.getUUID());
    }

    public static boolean seal(LivingEntity target, int ticks, int hits, boolean self) {
        if (!(target.level() instanceof ServerLevel level) || !target.isAlive() || isSealed(target)) return false;
        boolean hadNoAi = target instanceof Mob mob && mob.isNoAi();
        Seal seal = new Seal(target, self, Math.max(1, hits), level.getGameTime() + ticks, hadNoAi);
        SEALS.put(target.getUUID(), seal);

        for (AttributeInstance attribute : new AttributeInstance[]{target.getAttribute(Attributes.MOVEMENT_SPEED), target.getAttribute(Attributes.JUMP_STRENGTH)}) {
            if (attribute == null) continue;
            attribute.removeModifier(FROZEN);
            attribute.addTransientModifier(new AttributeModifier(FROZEN, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (target instanceof Mob mob) mob.setNoAi(true);
        target.clearFire();
        target.setDeltaMovement(Vec3.ZERO);
        target.hurtMarked = true;
        target.addEffect(new MobEffectInstance(ModEffects.FROST_SEALED, ticks, 0, false, false, true));
        DemonessStatus.set(target, DemonessStatus.Kind.FROST_SEAL, ticks, 0);

        Vec3 center = target.position().add(0, target.getBbHeight() * 0.5, 0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
                center.x, center.y, center.z, 40, target.getBbWidth() * 0.6, target.getBbHeight() * 0.5, target.getBbWidth() * 0.6, 0.1);
        level.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y, center.z, 25, 0.8, 0.8, 0.8, 0.02);
        level.playSound(null, target.blockPosition(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.4f, 0.6f);
        level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1.2f, 0.7f);
        if (!self) DemonessUtil.msg(target, DemonessUtil.FROST_COLOR, "ability.lotmcraft.frost_manipulation.sealed_struggle", seal.hitsLeft);
        return true;
    }

    public static void struggle(ServerPlayer player) {
        Seal seal = SEALS.get(player.getUUID());
        if (seal == null) return;
        long now = player.serverLevel().getGameTime();
        if (now - seal.lastStruggle < STRUGGLE_GAP) return;
        seal.lastStruggle = now;
        crack(seal, player.serverLevel());
    }

    private static void crack(Seal seal, ServerLevel level) {
        LivingEntity target = seal.target;
        seal.hitsLeft--;
        Vec3 center = target.position().add(0, target.getBbHeight() * 0.5, 0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
                center.x, center.y, center.z, 8, target.getBbWidth() * 0.5, target.getBbHeight() * 0.4, target.getBbWidth() * 0.5, 0.05);
        level.playSound(null, target.blockPosition(), SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 1.0f, 0.8f + level.random.nextFloat() * 0.4f);
        if (seal.hitsLeft <= 0) {
            release(target, true);
            return;
        }
        int stage = Math.min(9, (int) (10 * (1 - seal.hitsLeft / (float) seal.hitsTotal)));
        DemonessStatus.set(target, DemonessStatus.Kind.FROST_SEAL, (int) Math.max(1, seal.until - level.getGameTime()), stage);
        if (!seal.self) DemonessUtil.msg(target, DemonessUtil.FROST_COLOR, "ability.lotmcraft.frost_manipulation.sealed_struggle", seal.hitsLeft);
    }

    public static void release(LivingEntity target, boolean shatter) {
        Seal seal = SEALS.remove(target.getUUID());
        if (seal == null) return;
        for (AttributeInstance attribute : new AttributeInstance[]{target.getAttribute(Attributes.MOVEMENT_SPEED), target.getAttribute(Attributes.JUMP_STRENGTH)}) {
            if (attribute != null) attribute.removeModifier(FROZEN);
        }
        if (target instanceof Mob mob) mob.setNoAi(seal.hadNoAi);
        target.removeEffect(ModEffects.FROST_SEALED);
        DemonessStatus.clear(target, DemonessStatus.Kind.FROST_SEAL);
        if (shatter && target.level() instanceof ServerLevel level) {
            Vec3 center = target.position().add(0, target.getBbHeight() * 0.5, 0);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
                    center.x, center.y, center.z, 60, target.getBbWidth() * 0.7, target.getBbHeight() * 0.5, target.getBbWidth() * 0.7, 0.2);
            level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.5f, 0.7f);
        }
    }

    @Nullable
    private static Seal get(LivingEntity entity) {
        return SEALS.get(entity.getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (SEALS.isEmpty()) return;
        Iterator<Seal> iterator = SEALS.values().iterator();
        while (iterator.hasNext()) {
            Seal seal = iterator.next();
            LivingEntity target = seal.target;
            if (!target.isAlive() || target.isRemoved() || !(target.level() instanceof ServerLevel level)) {
                iterator.remove();
                continue;
            }
            long now = level.getGameTime();
            if (now >= seal.until) {
                release(target, true);
                continue;
            }
            if (target.position().distanceToSqr(seal.anchor) > 0.04) {
                target.teleportTo(seal.anchor.x, Math.min(target.getY(), seal.anchor.y), seal.anchor.z);
            }
            target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
            target.hurtMarked = true;
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze() - 1));
            if (!(target instanceof ServerPlayer) && target.tickCount % 20 == 0 && level.random.nextFloat() < 0.35f) {
                crack(seal, level);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        Seal seal = get(event.getEntity());
        if (seal == null || !DemonessUtil.isPhysical(event.getSource())) return;
        event.setCanceled(true);
        if (event.getEntity().level() instanceof ServerLevel level) {
            level.playSound(null, event.getEntity().blockPosition(), SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 0.8f, 1.6f);
        }
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (isSealed(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (isSealed(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isSealed(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onAbilityUse(AbilityUseEvent event) {
        if (!isSealed(event.getEntity())) return;
        Ability ability = event.getAbility();
        if ("black_flame_cleanse_ability".equals(ability.getId())) return;
        if ("thread_manipulation_ability".equals(ability.getId()) && ability instanceof SelectableAbility threads
                && threads.getSelectedAbilityIndex(event.getEntity().getUUID()) == 1) return;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        release(event.getEntity(), false);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        release(event.getEntity(), false);
    }
}
