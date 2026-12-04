package de.jakob.lotm.beyonders.abilities.demoness.common;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.abilities.twilight_giant.TwilightAuthorityAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class Affliction {

    public enum Type { DISEASE, SAPPING, RIGIDITY, FLESH, CUSTOM }

    public static final int MAX_STACKS = 15;
    private static final int FORGET_TICKS = 20 * 3;
    private static final int FLESH_SLOW_THRESHOLD = (MAX_STACKS + 1) / 2;
    private static final float FLESH_SLOW_GAIN_CHANCE = 0.5f;
    private static final ResourceLocation ROT_ARMOR = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "plague_rigidity_armor");
    private static final ResourceLocation ROT_TOUGHNESS = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "plague_rigidity_toughness");
    private static final DustParticleOptions SICK_HAZE = new DustParticleOptions(new Vector3f(0.42f, 0.5f, 0.18f), 2.2f);
    private static final DustParticleOptions DARK_HAZE = new DustParticleOptions(new Vector3f(0.12f, 0.14f, 0.06f), 2.6f);

    private static final class State {
        final LivingEntity target;
        UUID caster;
        Type type;
        CustomPlague custom;
        int sequence;
        float power;
        int stacks;
        long lastExposure;
        long lastDecay;
        Vec3 lastPos;
        double moved;

        State(LivingEntity target) {
            this.target = target;
            this.lastPos = target.position();
        }
    }

    public static final class Cloud {
        final LivingEntity caster;
        final Type type;
        @Nullable final CustomPlague custom;
        final int sequence;
        final float power;
        final double maxRadius;
        final double spreadPerSecond;
        final boolean affectsUndead;
        final float upkeep;
        double radius = 2;

        public Cloud(LivingEntity caster, Type type, @Nullable CustomPlague custom, int sequence, float power,
                     double maxRadius, double spreadPerSecond, boolean affectsUndead, float upkeep) {
            this.caster = caster;
            this.type = type;
            this.custom = custom;
            this.sequence = sequence;
            this.power = power;
            this.maxRadius = maxRadius;
            this.spreadPerSecond = spreadPerSecond;
            this.affectsUndead = affectsUndead;
            this.upkeep = upkeep;
        }

        public Type type() {
            return type;
        }

        public double radius() {
            return radius;
        }
    }

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();
    private static final Map<String, Cloud> CLOUDS = new ConcurrentHashMap<>();

    private Affliction() {
    }

    private static String key(LivingEntity caster, String slot) {
        return caster.getUUID() + ":" + slot;
    }

    public static void startCloud(String slot, Cloud cloud) {
        CLOUDS.put(key(cloud.caster, slot), cloud);
        if (cloud.caster.level() instanceof ServerLevel level) {
            level.playSound(null, cloud.caster.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 0.6f, 0.4f);
        }
    }

    public static void stopCloud(LivingEntity caster, String slot) {
        CLOUDS.remove(key(caster, slot));
    }

    @Nullable
    public static Cloud cloud(LivingEntity caster, String slot) {
        return CLOUDS.get(key(caster, slot));
    }

    public static int stacks(LivingEntity target) {
        State state = STATES.get(target.getUUID());
        return state == null ? 0 : state.stacks;
    }

    @Nullable
    public static boolean rigid(LivingEntity target) {
        State state = STATES.get(target.getUUID());
        return state != null && state.type == Type.RIGIDITY && state.stacks >= 10;
    }

    @SubscribeEvent
    public static void onRigidAttack(net.neoforged.neoforge.event.entity.player.AttackEntityEvent event) {
        if (rigid(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRigidUseItem(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem event) {
        if (rigid(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRigidUseBlock(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (rigid(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRigidBreak(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock event) {
        if (rigid(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRigidInteract(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract event) {
        if (rigid(event.getEntity())) event.setCanceled(true);
    }

    public static Type typeOf(LivingEntity target) {
        State state = STATES.get(target.getUUID());
        return state == null ? null : state.type;
    }

    public static boolean cleanse(LivingEntity target, int purifierSeq) {
        State state = STATES.get(target.getUUID());
        if (state == null || purifierSeq > state.sequence + 1) return false;
        STATES.remove(target.getUUID());
        clearEffects(target);
        return true;
    }

    private static void clearEffects(LivingEntity target) {
        target.removeEffect(ModEffects.DISEASE);
        target.removeEffect(ModEffects.PLAGUE);
        AttributeInstance armor = target.getAttribute(Attributes.ARMOR);
        if (armor != null) armor.removeModifier(ROT_ARMOR);
        AttributeInstance toughness = target.getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (toughness != null) toughness.removeModifier(ROT_TOUGHNESS);
    }

    private static void expose(LivingEntity target, Cloud cloud, long now) {
        if (!cloud.affectsUndead && AbilityUtil.isUndead(target)) return;
        if (cloud.type == Type.DISEASE && DemonessUtil.isDemoness(target, 5) && target.getRandom().nextFloat() < 0.5f) return;
        State state = STATES.computeIfAbsent(target.getUUID(), k -> new State(target));
        if (state.type != null && state.type != cloud.type) state.stacks = Math.max(1, state.stacks / 2);
        int gain = cloud.custom != null ? Math.max(1, cloud.custom.get(CustomPlague.Stat.VIRULENCE) / 2) : 1;
        state.type = cloud.type;
        state.custom = cloud.custom;
        state.caster = cloud.caster.getUUID();
        state.sequence = cloud.sequence;
        state.power = cloud.power;
        if (cloud.type == Type.FLESH && state.stacks >= FLESH_SLOW_THRESHOLD
                && target.getRandom().nextFloat() >= FLESH_SLOW_GAIN_CHANCE) {
            gain = 0; // past the threshold, only half of exposures add a stack
        }
        state.stacks = Math.min(MAX_STACKS, state.stacks + gain);
        state.lastExposure = now;
        state.lastDecay = now;
        Holder<MobEffect> marker = cloud.type == Type.DISEASE ? ModEffects.DISEASE : ModEffects.PLAGUE;
        target.removeEffect(cloud.type == Type.DISEASE ? ModEffects.PLAGUE : ModEffects.DISEASE);
        target.addEffect(new MobEffectInstance(marker, FORGET_TICKS + 40, state.stacks - 1, false, false, true));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        int tick = event.getServer().getTickCount();
        if (tick % 20 == 0) tickClouds();
        if (tick % 5 == 0) tickRigidity();
        if (tick % 20 == 0) tickStates();
    }

    private static void tickClouds() {
        Iterator<Map.Entry<String, Cloud>> iterator = CLOUDS.entrySet().iterator();
        while (iterator.hasNext()) {
            Cloud cloud = iterator.next().getValue();
            LivingEntity caster = cloud.caster;
            if (!caster.isAlive() || caster.isRemoved() || !(caster.level() instanceof ServerLevel level)) {
                iterator.remove();
                continue;
            }
            if (cloud.upkeep > 0 && !caster.hasInfiniteMaterials() && caster instanceof net.minecraft.world.entity.player.Player) {
                if (BeyonderData.getSpirituality(caster) < cloud.upkeep) {
                    iterator.remove();
                    DemonessUtil.msg(caster, DemonessUtil.PLAGUE_COLOR, "ability.lotmcraft.plague.out_of_spirituality");
                    continue;
                }
                BeyonderData.reduceSpirituality(caster, cloud.upkeep);
            }
            Vec3 center = caster.position();
            if (TwilightAuthorityAbility.dissipates(level, center, caster)) continue;
            Location location = new Location(center, level);
            if (InteractionHandler.isInteractionPossible(location, "purification", cloud.sequence)
                    || InteractionHandler.isInteractionPossible(location, "cleansing", cloud.sequence)) continue;

            cloud.radius = Math.min(cloud.maxRadius, cloud.radius + cloud.spreadPerSecond);
            drawCloud(level, center, cloud);

            long now = level.getGameTime();
            for (LivingEntity target : AbilityUtil.getNearbyEntities(caster, level, center, cloud.radius)) {
                if (InteractionHandler.isInteractionPossible(new Location(target.position(), level), "blooming", cloud.sequence)
                        && level.random.nextBoolean()) continue;
                if (cloud.type == Type.DISEASE && DemonicDisease.usesWounds(target)) {
                    DemonicDisease.infect((net.minecraft.server.level.ServerPlayer) target, caster);
                    continue;
                }
                if (cloud.custom != null && DemonicDisease.usesWounds(target)) {
                    float chance = 0.04f * cloud.custom.get(CustomPlague.Stat.VIRULENCE);
                    for (CustomPlague.Stat stat : CustomPlague.Stat.values()) {
                        if (stat.wound() && cloud.custom.get(stat) > 0) {
                            de.jakob.lotm.beyonders.permanentWounds.DiseaseHandler.infect(target, stat.disease,
                                    de.jakob.lotm.beyonders.permanentWounds.WoundData.Severity.MODERATE, chance);
                        }
                    }
                }
                if (cloud.type == Type.FLESH && DemonicDisease.usesWounds(target)) {
                    DemonicDisease.infectRot((net.minecraft.server.level.ServerPlayer) target);
                    continue;
                }
                expose(target, cloud, now);
            }
        }
    }

    private static void drawCloud(ServerLevel level, Vec3 center, Cloud cloud) {
        double r = cloud.radius;
        boolean dark = cloud.type != Type.DISEASE;
        int fill = (int) Mth.clamp(r * 1.4, 8, 70);
        for (int i = 0; i < fill; i++) {
            double a = level.random.nextDouble() * Mth.TWO_PI;
            double d = Math.sqrt(level.random.nextDouble()) * r;
            double x = center.x + Math.cos(a) * d, z = center.z + Math.sin(a) * d;
            double y = center.y + 0.3 + level.random.nextDouble() * 2.5;
            level.sendParticles(ModParticles.DISEASE.get(), x, y, z, 1, 0.3, 0.2, 0.3, 0.005);
        }
        if (r < cloud.maxRadius) {
            int front = (int) Mth.clamp(r * 1.2, 10, 60);
            for (int i = 0; i < front; i++) {
                double a = level.random.nextDouble() * Mth.TWO_PI;
                double x = center.x + Math.cos(a) * r, z = center.z + Math.sin(a) * r;
                level.sendParticles(dark ? DARK_HAZE : SICK_HAZE, x, center.y + 0.4 + level.random.nextDouble() * 1.4, z, 1, 0.4, 0.3, 0.4, 0);
            }
        }
    }

    private static void tickStates() {
        Iterator<State> iterator = STATES.values().iterator();
        while (iterator.hasNext()) {
            State state = iterator.next();
            LivingEntity target = state.target;
            if (!target.isAlive() || target.isRemoved() || !(target.level() instanceof ServerLevel level)) {
                iterator.remove();
                continue;
            }
            long now = level.getGameTime();
            if (now - state.lastExposure > FORGET_TICKS && now - state.lastDecay >= FORGET_TICKS) {
                state.lastDecay = now;
                state.stacks--;
                if (state.stacks <= 0) {
                    iterator.remove();
                    clearEffects(target);
                    continue;
                }
            }
            Location location = new Location(target.position(), level);
            if (DemonicDisease.burnedAway(target)) {
                iterator.remove();
                clearEffects(target);
                continue;
            }
            if (target.hasEffect(ModEffects.PURIFICATION) || InteractionHandler.isInteractionPossible(location, "purification", state.sequence)
                    || InteractionHandler.isInteractionPossible(location, "cleansing", state.sequence)) {
                iterator.remove();
                clearEffects(target);
                continue;
            }
            apply(state, level);
        }
    }

    private static void apply(State state, ServerLevel level) {
        LivingEntity target = state.target;
        int s = state.stacks;
        Entity caster = state.caster == null ? null : level.getEntity(state.caster);
        switch (state.type) {
            case DISEASE -> {
                effect(target, MobEffects.WEAKNESS, s >= 6 ? 1 : 0);
                effect(target, MobEffects.MOVEMENT_SLOWDOWN, Math.min(3, s / 4));
                effect(target, MobEffects.CONFUSION, 0, 100);
                if (s >= 6) {
                    effect(target, MobEffects.BLINDNESS, 0, 60);
                    hurt(target, level, caster, (0.35f + (s - 5) * 0.18f) * state.power);
                }
                if (s >= 11) convulse(target, level);
            }
            case SAPPING -> {
                if (s >= 8 && target instanceof net.minecraft.server.level.ServerPlayer player && level.getGameTime() % 200 == 0 && DemonicDisease.usesWounds(player)) {
                    de.jakob.lotm.beyonders.permanentWounds.Wounds.inflict(player, de.jakob.lotm.beyonders.permanentWounds.WoundData.Injury.create("organ_puncture", null,
                            de.jakob.lotm.beyonders.permanentWounds.WoundData.Organ.values()[level.random.nextInt(6)], de.jakob.lotm.beyonders.permanentWounds.WoundData.Severity.MINOR));
                }
                effect(target, MobEffects.WEAKNESS, Math.min(4, s / 3));
                effect(target, MobEffects.MOVEMENT_SLOWDOWN, Math.min(4, s / 3));
                effect(target, MobEffects.DIG_SLOWDOWN, Math.min(3, s / 4));
                effect(target, MobEffects.CONFUSION, 0, 100);
                if (BeyonderData.isBeyonder(target)) BeyonderData.reduceSpirituality(target, s * 6f * state.power);
                hurt(target, level, caster, 0.15f * s * state.power * 0.5f);
            }
            case RIGIDITY -> {
                state.moved = 0;
                effect(target, MobEffects.MOVEMENT_SLOWDOWN, Math.min(6, s / 2));
                effect(target, MobEffects.DIG_SLOWDOWN, Math.min(4, s / 3));
                if (s >= 10) {
                    target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
                    target.hurtMarked = true;
                    if (target instanceof net.minecraft.server.level.ServerPlayer player) {
                        de.jakob.lotm.network.PacketHandler.sendToPlayer(player, new de.jakob.lotm.network.packets.toClient.RigidLockPacket(30));
                    }
                }
            }
            case FLESH -> {
                hurt(target, level, caster, (0.8f + s * 0.55f) * state.power);
                if (s >= 8) effect(target, MobEffects.HUNGER, 1);
            }
            case CUSTOM -> applyCustom(state, level, caster);
        }
    }

    private static void applyCustom(State state, ServerLevel level, @Nullable Entity caster) {
        CustomPlague plague = state.custom;
        if (plague == null) return;
        LivingEntity target = state.target;
        float scale = state.stacks / (float) MAX_STACKS;
        int weakness = plague.get(CustomPlague.Stat.WEAKNESS);
        int slowness = plague.get(CustomPlague.Stat.SLOWNESS);
        int mining = plague.get(CustomPlague.Stat.MINING_FATIGUE);
        if (weakness > 0) effect(target, MobEffects.WEAKNESS, Math.round((weakness - 1) * scale * 2));
        if (slowness > 0) effect(target, MobEffects.MOVEMENT_SLOWDOWN, Math.round((slowness - 1) * scale * 2));
        if (mining > 0) effect(target, MobEffects.DIG_SLOWDOWN, Math.round((mining - 1) * scale * 2));
        if (plague.get(CustomPlague.Stat.BLINDNESS) > 0 && state.stacks >= 4) effect(target, MobEffects.BLINDNESS, 0, 60);
        if (plague.get(CustomPlague.Stat.NAUSEA) > 0) effect(target, MobEffects.CONFUSION, 0, 100);
        int drain = plague.get(CustomPlague.Stat.SPIRITUALITY_DRAIN);
        if (drain > 0 && BeyonderData.isBeyonder(target)) BeyonderData.reduceSpirituality(target, drain * state.stacks * 4f * state.power);
        int rot = plague.get(CustomPlague.Stat.ARMOR_ROT);
        if (rot > 0) {
            modifier(target, Attributes.ARMOR, ROT_ARMOR, -Math.min(0.9, rot * scale * 0.3));
            modifier(target, Attributes.ARMOR_TOUGHNESS, ROT_TOUGHNESS, -Math.min(0.9, rot * scale * 0.3));
        }
        int damage = plague.get(CustomPlague.Stat.DAMAGE);
        if (damage > 0) hurt(target, level, caster, damage * (0.4f + state.stacks * 0.18f) * state.power);
    }

    private static void tickRigidity() {
        for (State state : STATES.values()) {
            if (state.type != Type.RIGIDITY) continue;
            Vec3 now = state.target.position();
            double moved = Math.sqrt(Math.pow(now.x - state.lastPos.x, 2) + Math.pow(now.z - state.lastPos.z, 2));
            state.lastPos = now;
            if (moved > 0.05 && moved < 8) state.moved += moved;
        }
    }

    private static void convulse(LivingEntity target, ServerLevel level) {
        double a = level.random.nextDouble() * Mth.TWO_PI;
        target.setDeltaMovement(target.getDeltaMovement().add(Math.cos(a) * 0.45, 0.12, Math.sin(a) * 0.45));
        target.setYRot(target.getYRot() + (level.random.nextFloat() - 0.5f) * 80);
        target.hurtMarked = true;
    }

    private static void hurt(LivingEntity target, ServerLevel level, @Nullable Entity caster, float amount) {
        if (amount <= 0) return;
        target.hurt(ModDamageTypes.source(level, ModDamageTypes.PLAGUE, caster), amount);
    }

    private static void effect(LivingEntity target, Holder<MobEffect> effect, int amplifier) {
        effect(target, effect, amplifier, 50);
    }

    private static void effect(LivingEntity target, Holder<MobEffect> effect, int amplifier, int ticks) {
        target.addEffect(new MobEffectInstance(effect, ticks, Math.max(0, amplifier), false, false, false));
    }

    private static void modifier(LivingEntity target, Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, ResourceLocation id, double amount) {
        AttributeInstance instance = target.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    @SubscribeEvent
    public static void onAbilityUse(AbilityUseEvent event) {
        LivingEntity user = event.getEntity();
        State state = STATES.get(user.getUUID());
        if (state == null || state.type != Type.DISEASE || state.stacks < 11 || event.getAbility() instanceof ToggleAbility) return;
        if (user.getRandom().nextFloat() < 0.4f) {
            event.setCanceled(true);
            DemonessUtil.msg(user, DemonessUtil.PLAGUE_COLOR, "ability.lotmcraft.disease.misfire");
            if (user.level() instanceof ServerLevel level) {
                level.sendParticles(ModParticles.DISEASE.get(), user.getX(), user.getEyeY(), user.getZ(), 12, 0.4, 0.3, 0.4, 0.02);
                level.playSound(null, user.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.6f, 0.6f);
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }
}
