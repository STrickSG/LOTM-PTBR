package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.Catastrophe;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessStatus;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.ability_entities.demoness_pathway.ChaosVortexEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class ChaosAuthorityAbility extends SelectableAbility {

    public static final int UNRAVEL_TICKS = 50;
    private static final double UNRAVEL_RANGE = 48;
    private static final int BARRIER_TICKS = 20 * 12;
    private static final float BARRIER_RADIUS = 3.2f;
    private static final Set<String> VOICE_WORDS = Set.of("song", "voice", "roar", "word", "language", "speech", "poem", "requiem", "hymn", "siren", "says", "chant", "prophecy");

    private static final Map<UUID, Long> UNRAVELING = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> BARRIERS = new ConcurrentHashMap<>();
    private static final Map<UUID, LivingEntity> BARRIER_HOLDERS = new ConcurrentHashMap<>();

    public ChaosAuthorityAbility(String id) {
        super(id, 20);
        optimalDistance = 12.0f;
        canBeImitated = false;
        baseDamage = 16.8f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("demoness", 0);
    }

    @Override
    protected float getSpiritualityCost() {
        return 4500;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.chaos_authority.chaos_vortex",
                "ability.lotmcraft.chaos_authority.unravel",
                "ability.lotmcraft.chaos_authority.defensive_chaos"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (selectedAbility) {
            case 0 -> spawnChaosVortex(serverLevel, entity);
            case 1 -> unravel(serverLevel, entity);
            case 2 -> defensiveChaos(serverLevel, entity);
        }
    }

    private void spawnChaosVortex(ServerLevel serverLevel, LivingEntity entity) {
        Vec3 direction = (new Vec3(entity.getLookAngle().x, 0, entity.getLookAngle().z)).normalize();
        Vec3 spawnPos = entity.getEyePosition().add(direction.scale(9));
        ChaosVortexEntity vortex = new ChaosVortexEntity(serverLevel, spawnPos, 5, 20 * 20, direction, entity, baseDamage, BeyonderData.isGriefingEnabled(entity));
        vortex.setPos(spawnPos);
        serverLevel.addFreshEntity(vortex);
    }

    private void unravel(ServerLevel level, LivingEntity entity) {
        List<LivingEntity> doomed = new ArrayList<>();
        int balanced = 0;
        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, entity.position(), UNRAVEL_RANGE)) {
            if (!Catastrophe.readyToUnravel(target)) continue;
            if (inBalance(target)) {
                balanced++;
                continue;
            }
            doomed.add(target);
        }
        if (doomed.isEmpty()) {
            DemonessUtil.msg(entity, balanced > 0 ? "ability.lotmcraft.chaos_authority.balanced" : "ability.lotmcraft.chaos_authority.not_ready");
            return;
        }
        level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 2f, 0.5f);
        for (LivingEntity target : doomed) startUnravel(level, entity, target);
        DemonessUtil.msg(entity, "ability.lotmcraft.chaos_authority.unravelling", doomed.size());
    }

    private void startUnravel(ServerLevel level, LivingEntity caster, LivingEntity target) {
        Catastrophe.consumeUnravel(target);
        UNRAVELING.put(target.getUUID(), level.getGameTime() + UNRAVEL_TICKS + 20);
        DemonessStatus.set(target, DemonessStatus.Kind.UNRAVEL, UNRAVEL_TICKS + 10, 0);
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, UNRAVEL_TICKS + 20, 0, false, false, false));
        if (target instanceof ServerPlayer player) {
            DemonessStatus.sendSelf(player, DemonessStatus.Kind.DEAF, UNRAVEL_TICKS + 20, 0);
            DemonessUtil.msg(player, "ability.lotmcraft.chaos_authority.being_unravelled");
        }
        level.playSound(null, target.blockPosition(), SoundEvents.PORTAL_TRIGGER, SoundSource.HOSTILE, 1.5f, 0.5f);
        ServerScheduler.scheduleForDuration(0, 5, UNRAVEL_TICKS, () -> {
            if (!target.isAlive()) return;
            target.setDeltaMovement(target.getDeltaMovement().scale(0.2).add(0, 0.02, 0));
            target.hurtMarked = true;
        }, () -> {
            UNRAVELING.remove(target.getUUID());
            if (!target.isAlive()) return;
            level.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.4f, 1.4f);
            level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 2f, 0.6f);
            target.invulnerableTime = 0;
            target.hurt(ModDamageTypes.source(level, ModDamageTypes.CHAOS, caster), Math.max(1000f, target.getMaxHealth() * 100f));
        }, level, () -> AbilityUtil.getTimeInArea(target, new de.jakob.lotm.util.data.Location(target.position(), level)));
    }

    private static boolean inBalance(LivingEntity target) {
        if (target.getDeltaMovement().horizontalDistanceSqr() > 1.0e-4) return false;
        if (target.getHealth() < target.getMaxHealth()) return false;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack armor = target.getItemBySlot(slot);
            if (target instanceof Player && armor.isEmpty()) return false;
            if (armor.isDamaged()) return false;
        }
        if (target instanceof Player player) {
            if (player.getFoodData().getFoodLevel() < 20) return false;
            if (player.getInventory().getFreeSlot() != -1) return false;
        }
        return true;
    }

    public static boolean isUnravelling(LivingEntity entity) {
        Long until = UNRAVELING.get(entity.getUUID());
        return until != null && until > entity.level().getGameTime();
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        if (!isUnravelling(event.getPlayer())) return;
        event.setMessage(Component.literal(DemonessUtil.garble(event.getRawText())).withColor(0xFF9A7BD1));
    }

    @SubscribeEvent
    public static void onAbilityUse(AbilityUseEvent event) {
        LivingEntity user = event.getEntity();
        if (!isUnravelling(user)) return;
        String id = event.getAbility().getId();
        boolean voice = VOICE_WORDS.stream().anyMatch(id::contains);
        if (!voice) return;
        event.setCanceled(true);
        if (user.level() instanceof ServerLevel level) {
            Component garbled = Component.literal("<" + user.getName().getString() + "> " + DemonessUtil.garble(event.getAbility().getName().getString())).withColor(0xFF9A7BD1);
            for (ServerPlayer listener : level.getPlayers(p -> p.distanceTo(user) < 32)) AbilityUtil.sendActionBar(listener, garbled);
        }
    }

    private void defensiveChaos(ServerLevel level, LivingEntity entity) {
        BARRIERS.put(entity.getUUID(), level.getGameTime() + BARRIER_TICKS);
        BARRIER_HOLDERS.put(entity.getUUID(), entity);
        DemonessStatus.set(entity, DemonessStatus.Kind.CHAOS_BARRIER, BARRIER_TICKS, (int) (BARRIER_RADIUS * 10));
        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5f, 0.6f);
        level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5f, 0.5f);
        DemonessUtil.msg(entity, "ability.lotmcraft.chaos_authority.barrier_up", BARRIER_TICKS / 20);
    }

    private static boolean shielded(LivingEntity entity) {
        Long until = BARRIERS.get(entity.getUUID());
        return until != null && until > entity.level().getGameTime();
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!shielded(event.getEntity())) return;
        event.setAmount(event.getAmount() * 0.3f);
        if (event.getEntity().level() instanceof ServerLevel level) {
            LivingEntity holder = event.getEntity();
            chaosSparks(level, holder.getX(), holder.getY() + holder.getBbHeight() * 0.5, holder.getZ(), 0.8);
        }
    }

    private static void chaosSparks(ServerLevel level, double x, double y, double z, double spread) {
        level.sendParticles(CHAOS_DARK, x, y, z, 5, spread, spread, spread, 0.02);
        level.sendParticles(CHAOS_SHEEN, x, y, z, 3, spread, spread, spread, 0.02);
    }

    private static final DustColorTransitionOptions CHAOS_DARK = new DustColorTransitionOptions(new Vector3f(0.16f, 0.05f, 0.26f), new Vector3f(0.02f, 0f, 0.04f), 1.1f);
    private static final DustColorTransitionOptions CHAOS_SHEEN = new DustColorTransitionOptions(new Vector3f(0.95f, 0.45f, 0.85f), new Vector3f(0.3f, 0.85f, 0.8f), 0.7f);

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (BARRIER_HOLDERS.isEmpty()) return;
        for (LivingEntity holder : new ArrayList<>(BARRIER_HOLDERS.values())) {
            if (!holder.isAlive() || !shielded(holder) || !(holder.level() instanceof ServerLevel level)) {
                BARRIER_HOLDERS.remove(holder.getUUID());
                BARRIERS.remove(holder.getUUID());
                continue;
            }
            AABB box = holder.getBoundingBox().inflate(BARRIER_RADIUS + 1);
            for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, box, p -> p.getOwner() != holder)) {
                chaosSparks(level, projectile.getX(), projectile.getY(), projectile.getZ(), 0.2);
                projectile.discard();
            }
            if (level.getGameTime() % 20 == 0) {
                for (LivingEntity near : AbilityUtil.getNearbyEntities(holder, level, holder.position(), BARRIER_RADIUS)) {
                    Vec3 push = near.position().subtract(holder.position()).normalize().scale(0.8);
                    near.setDeltaMovement(near.getDeltaMovement().add(push.x, 0.2, push.z));
                    near.hurtMarked = true;
                    near.hurt(ModDamageTypes.source(level, ModDamageTypes.CHAOS, holder), 6f);
                }
            }
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (NPCAI.inDanger(entity) && !shielded(entity)) return npcFirst(entity, 2);
        LivingEntity target = NPCAI.target(entity);
        if (target != null && Catastrophe.readyToUnravel(target)) return npcFirst(entity, 1);
        return NPCAI.attack(entity, 30) && NPCAI.worthy(entity) ? 0 : -1;
    }
}
