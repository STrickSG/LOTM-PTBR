package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.events.custom.TargetEntityEvent;
import de.jakob.lotm.events.custom.TargetLocationEvent;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.EntropyUtil;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.StrataAbility;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.RingEffectManager;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

@EventBusSubscriber
public class DisorderAbility extends SelectableAbility {
    public DisorderAbility(String id) {
        super(id, 0);
        hasDynamicCooldown = true;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(4000f, 1300f, 1000f, 600f, 500f, 350f, 300f));
        dynamicCooldown = new LinkedList<>(List.of(5, 6, 6, 7, 7, 8));
    }
    private final int[] duration = new int[] {9, 7, 7, 6, 6, 5};
    private static final String DOMAIN_TAG = "DISORDER_DOMAIN";
    private static final String DISTANCE_TAG = "DISORDER_DISTANCE";
    private static final String FRENZY_CHARGES = "FRENZY_CHARGES";
    private static final String FRENZIED_TAG = "FRENZIED_ABILITY";
    private static final String FRENZY_OUTCOME = "FRENZY_OUTCOME";

    public static final int PROJECTILE_RANGE = 5;
    private static final double DISTORT_BLEND = 0.5;
    private static final double AWAY_BIAS     = 0.7;

    private static final double DISTORT_CIRCLE_RADIUS = 7.0;
    private static final int    DISTORT_CIRCLE_POINTS = 24;

    private static final ResourceLocation GIGANTIFICATION_SCALE_ID =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "gigantification_scale");

    private static double gigantificationScaleOf(LivingEntity entity) {
        var attr = entity.getAttribute(Attributes.SCALE);
        if (attr == null) return 1.0;
        var mod = attr.getModifier(GIGANTIFICATION_SCALE_ID);
        if (mod == null) return 1.0;
        return 1.0 + mod.amount();
    }

    public static final LinkedList<Integer> dynamicDistortCost = new LinkedList<>(List.of(1000, 700, 600, 400, 300, 100, 80));
    public static final LinkedList<Integer> dynamicDomainCost = new LinkedList<>(List.of(600, 200, 150, 90, 60, 25, 15));

    @Override
    public String[] getAllAbilityNames() {
        return new String[] {
                "ability.lotmcraft.disorder.domain",
                "ability.lotmcraft.disorder.cleanse",
                "ability.lotmcraft.disorder.distance",
                "ability.lotmcraft.disorder.frenzy",
                "ability.lotmcraft.disorder.entropy"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        List<String> list = new ArrayList<>(Arrays.stream(getAllAbilityNames()).toList());
        if(sequence > 3) list.remove("ability.lotmcraft.disorder.frenzy");
        if(sequence > 2) list.remove("ability.lotmcraft.disorder.entropy");
        return list.toArray(new String[0]);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if(!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel sl)) return;
        switch (selectedAbility) {
            case 0 -> domain(sl, player);
            case 1 -> cleanse(player);
            case 2 -> distance(sl, player);
            case 3 -> frenzy(sl, player);
            case 4 -> entropy(sl, player);
        }
    }

    private static final double ENTROPY_RADIUS = 25.0;
    private static final int ENTROPY_DURATION_TICKS = 20 * 60;
    private static final int ENTROPY_PULSE_INTERVAL_TICKS = 20 * 10;
    private static final int ENTROPY_PULSES = 6;
    private static final int ENTROPY_VISUAL_INTERVAL_TICKS = 10;
    private static final int ENTROPY_DEBUFF_TICKS = 20 * 8;
    private static final int ENTROPY_AURA_POINTS = 20;
    private static final float ENTROPY_SPIRITUALITY_FRACTION = 0.08f;

    private void entropy(ServerLevel sl, ServerPlayer player) {
        int sequence = BeyonderData.getSequence(player);
        if (sequence > 2) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.disorder_ability.entropy_requires_sequence", "Entropy requires Sequence 2.").withColor(0xFF5555));
            AbilityUtil.refund(player, this, true, false);
            return;
        }

        double scale = 1.0 + Math.max(0, 2 - sequence) * 0.25;

        player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.disorder_ability.order_begins_to_rot_around_you", "Order begins to rot around you. The entropy field opens.")
                .withStyle(ChatFormatting.DARK_PURPLE));
        sl.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 1.0f, 0.6f);
        RingEffectManager.createRingForAll(player.position(), (float) ENTROPY_RADIUS, 40,
                0.45f, 0.10f, 0.70f, 0.90f, 0.35f, 1.0f, sl);

        long endTick = sl.getGameTime() + ENTROPY_DURATION_TICKS;
        long[] nextPulse = { sl.getGameTime() };
        int[] pulses = { 0 };
        Map<UUID, Integer> stacks = new HashMap<>();
        AtomicBoolean stop = new AtomicBoolean(false);

        ServerScheduler.scheduleUntil(sl, () -> {
            if (!player.isAlive() || player.hasDisconnected() || player.level() != sl) {
                stop.set(true);
                return;
            }

            long now = sl.getGameTime();
            if (now >= endTick) {
                stop.set(true);
                return;
            }

            spawnEntropyAura(sl, player);

            if (pulses[0] >= ENTROPY_PULSES || now < nextPulse[0]) return;

            pulses[0]++;
            currentPulse = pulses[0];
            nextPulse[0] = now + ENTROPY_PULSE_INTERVAL_TICKS;

            if (!spendEntropyPulse(player)) {
                stop.set(true);
                return;
            }

            pulseEntropy(sl, player, scale, stacks);
        }, ENTROPY_VISUAL_INTERVAL_TICKS, () -> {
            if (player.isAlive() && player.level() == sl) {
                player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.disorder_ability.the_entropy_field_subsides", "The entropy field subsides.").withStyle(ChatFormatting.GRAY));
            }
        }, stop);
    }

    private static boolean spendEntropyPulse(ServerPlayer player) {
        float cost = BeyonderData.getMaxSpirituality(player) * ENTROPY_SPIRITUALITY_FRACTION;
        if (cost <= 0f) return true;

        if (BeyonderData.getSpirituality(player) < cost) {
            AbilityUtil.sendActionBar(player,
                    Component.translatableWithFallback("lotmcraft.msg.disorder_ability.not_enough_spirituality_the_entropy_field", "Not enough spirituality, the entropy field collapses.").withColor(0xFF5555));
            return false;
        }

        BeyonderData.reduceSpirituality(player, cost);
        return true;
    }

    private static final int[] ENTROPY_PULSE_BANDS_FLAT = {
            0, 24,
            25, 49,
            50, 69,
            70, 85,
            86, 95,
            96, 99
    };

    private static int currentPulse;

    private static void pulseEntropy(ServerLevel sl, ServerPlayer player, double scale,
                                     Map<UUID, Integer> stacks) {
        List<LivingEntity> targets = AbilityUtil.getNearbyEntities(player, sl, player.position(),
                ENTROPY_RADIUS, false, true);
        int bandIndex = currentPulse - 1;

        for (LivingEntity target : targets) {
            if (!target.isAlive()) continue;

            int stack = stacks.merge(target.getUUID(), 1, Integer::sum) - 1;
            StrataAbility.addStacksToward(target, player.getUUID(), 2);
            int lo = ENTROPY_PULSE_BANDS_FLAT[bandIndex * 2];
            int hi = ENTROPY_PULSE_BANDS_FLAT[bandIndex * 2 + 1];
            int roll = lo + sl.random.nextInt(Math.max(1, hi - lo + 1));
            applyEntropyOutcome(sl, player, target, roll, stack, scale);
        }

        RingEffectManager.createRingForAll(player.position(), (float) ENTROPY_RADIUS, 30,
                0.45f, 0.10f, 0.70f, 0.85f, 0.35f, 1.0f, sl);
        ParticleUtil.spawnSphereParticles(sl, ModParticles.PURPLE_FLAME.get(),
                player.position().add(0, 1, 0), 3.0f, 30);
        sl.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0f, 0.5f);

        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.disorder_ability.entropy_pulses_through_the_field", "Entropy pulses through the field.").withColor(0xAA55FF));
    }

    private static void applyEntropyOutcome(ServerLevel sl, ServerPlayer player, LivingEntity target,
                                            int roll, int stack, double scale) {
        int debuffTicks = Math.max(20, (int) Math.round(ENTROPY_DEBUFF_TICKS * scale));

        if (roll < 25) {
            // Minor Entropy, the target's body and its selected ability both lose their order
            applyEntropyEffect(target, MobEffects.MOVEMENT_SLOWDOWN, debuffTicks, 0);
            EntropyUtil.randomizeSelectedMode(target);
            notifyEntropy(target, Component.translatableWithFallback("lotmcraft.msg.disorder_ability.order_slips_away_your_body_and", "Order slips away, your body and abilities move on their own."));
        } else if (roll < 50) {
            // Control Collapse
            applyEntropyEffect(target, MobEffects.MOVEMENT_SLOWDOWN, debuffTicks, 0);
            EntropyUtil.applyLosingControl(target, 6 + stack, debuffTicks + 40);
            EntropyUtil.shuffleWheel(target);
            notifyEntropy(target, Component.translatableWithFallback("lotmcraft.msg.disorder_ability.your_control_collapses_everything_you_knew", "Your control collapses. Everything you knew is out of order."));
        } else if (roll < 70) {
            // Sensory Decay
            applyEntropyEffect(target, MobEffects.CONFUSION, debuffTicks, 0);
            applyEntropyEffect(target, MobEffects.MOVEMENT_SLOWDOWN, debuffTicks, 2);
            EntropyUtil.strainCooldowns(target, 1.0f + 0.10f + sl.random.nextFloat() * 0.40f);
            notifyEntropy(target, Component.translatableWithFallback("lotmcraft.msg.disorder_ability.your_senses_decay_and_your_abilities", "Your senses decay and your abilities feel distant."));
        } else if (roll < 86) {
            // Entropy Drain
            applyEntropyEffect(target, MobEffects.BLINDNESS, debuffTicks, 0);
            applyEntropyEffect(target, MobEffects.CONFUSION, debuffTicks, 0);
            applyEntropyEffect(target, MobEffects.MOVEMENT_SLOWDOWN, debuffTicks, 2);
            EntropyUtil.applyLosingControl(target, 1 + stack, debuffTicks);
            EntropyUtil.drainSpirituality(target, 0.10f + sl.random.nextFloat() * 0.40f);
            notifyEntropy(target, Component.translatableWithFallback("lotmcraft.msg.disorder_ability.your_spirituality_drains_away_into_the", "Your spirituality drains away into the decay."));
        } else if (roll < 96) {
            // Entropy Effect
            EntropyUtil.applyAllHarmfulEffects(target, 20 * 15);
            notifyEntropy(target, Component.translatableWithFallback("lotmcraft.msg.disorder_ability.every_kind_of_ruin_takes_hold", "Every kind of ruin takes hold of you at once."));
        } else {
            // Entropy Damage
            float damage = (float) (target.getMaxHealth() * 0.12 * scale) + (float) (stack * 2.5 * scale);
            target.hurt(player.damageSources().mobAttack(player), damage);
            EntropyUtil.applyLosingControl(target, 1 + stack, debuffTicks);
            sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                    target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    8, 0.3, 0.3, 0.3, 0.1);
            notifyEntropy(target, Component.translatableWithFallback("lotmcraft.msg.disorder_ability.decay_tears_through_you", "Decay tears through you."));
        }
    }

    private static void applyEntropyEffect(LivingEntity target, Holder<MobEffect> effect, int ticks, int amplifier) {
        target.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, true, true));
    }

    private static void notifyEntropy(LivingEntity target, net.minecraft.network.chat.MutableComponent message) {
        if (target instanceof ServerPlayer player) {
            AbilityUtil.sendActionBar(player, message.withColor(0xAA55FF));
        }
    }

    private static void spawnEntropyAura(ServerLevel sl, ServerPlayer player) {
        Vec3 center = player.position();
        double y = center.y + 0.2;

        for (int i = 0; i < ENTROPY_AURA_POINTS; i++) {
            double angle = (Math.PI * 2.0 * i) / ENTROPY_AURA_POINTS;
            double x = center.x + Math.cos(angle) * ENTROPY_RADIUS;
            double z = center.z + Math.sin(angle) * ENTROPY_RADIUS;
            sl.sendParticles(ModParticles.PURPLE_FLAME.get(), x, y, z, 1, 0, 0, 0, 0);
        }

        sl.sendParticles(ModParticles.DARKER_FLAME.get(), center.x, center.y + 1.0, center.z,
                4, 1.5, 1.0, 1.5, 0.01);
    }

    private void frenzy(ServerLevel sl, ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, 10, 5);
        if(target == null || !BeyonderData.isBeyonder(target)) {
            player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.disorder_ability.no_valid_beyonder_found", "No valid beyonder found").withStyle(ChatFormatting.RED));
            AbilityUtil.refund(player, this);
            return;
        }
        if(MagnifyAbility.cantMagnify(player, target)) {
            AbilityUtil.sendActionBar(player,
                    Component.translatableWithFallback("lotmcraft.msg.disorder_ability.target_resists_disorder", "Target resists Disorder.").withColor(0xFF5555));
            AbilityUtil.refund(player, this, true, false);
            return;
        }
        if(target.getPersistentData().getInt(FRENZY_CHARGES) > 0) {
            AbilityUtil.sendActionBar(player,
                    Component.translatableWithFallback("lotmcraft.msg.disorder_ability.target_already_in_frenzied_state", "Target already in frenzied state.").withColor(0xFF5555));
            AbilityUtil.refund(player, this, true, false);
            return;
        }
        RingEffectManager.createRingForAll(target.position(), 2.5f, 20,
                0.68f, 0.14f, 0.82f, 1.0f, 0.18f, 0.9f, sl);
        ParticleUtil.spawnSphereParticles(sl, ModParticles.LIGHTNING.get(),
                target.position().add(0, 1, 0), 1.0f, 18);
        target.getPersistentData().putInt(FRENZY_CHARGES, 3);
    }


    private static final int    COOLDOWN_TICKS = 20;
    private static final int    DASH_TICKS     = 5;
    private static final double DASH_DISTANCE  = 6.0;

    private void distance(ServerLevel sl, ServerPlayer player) {
        player.getPersistentData().putInt(DISTANCE_TAG, 3);

        int[]    dashRemain = { 0 };
        double[] stepX      = { 0 };
        double[] stepZ      = { 0 };
        Vec3[]   lastPos    = { player.position() };
        long[]   lastJump   = { 0L };
        AtomicBoolean cancelled = new AtomicBoolean(false);

        ServerScheduler.scheduleUntil(sl, () -> {
            if (!player.isAlive() || player.hasDisconnected()) {
                cancelled.set(true);
                return;
            }

            if (dashRemain[0] > 0) {
                Vec3 from = player.position();
                Vec3 to   = from.add(stepX[0], 0, stepZ[0]);

                if (wallBetween(sl, player, from, to)) {
                    dashRemain[0] = 0;
                    return;
                }

                player.teleportTo(to.x, to.y, to.z);
                dashRemain[0]--;
                lastPos[0] = to;
                return;
            }

            if (player.getPersistentData().getInt(DISTANCE_TAG) <= 0) {
                cancelled.set(true);
                return;
            }

            if (!player.onGround()) return;

            Vec3 current = player.position();
            Vec3 delta   = current.subtract(lastPos[0]);
            lastPos[0]   = current;

            if (delta.horizontalDistanceSqr() < 0.01) return;

            long now = sl.getGameTime();
            if (now - lastJump[0] < COOLDOWN_TICKS) return;

            Vec3 dir = new Vec3(delta.x, 0, delta.z).normalize();

            double dist = wallDistance(sl, player, dir);
            if (dist < 0.6) return;

            stepX[0]      = dir.x * dist / DASH_TICKS;
            stepZ[0]      = dir.z * dist / DASH_TICKS;
            dashRemain[0] = DASH_TICKS;

            player.getPersistentData().putInt(DISTANCE_TAG,
                    player.getPersistentData().getInt(DISTANCE_TAG) - 1);
            lastJump[0] = now;
        }, 1, null, cancelled);
    }

    private void cleanse(ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, 3, 3);
        if(target == null) target = player;
        List<Holder<MobEffect>> toRemove = new ArrayList<>();
        target.getActiveEffects().forEach(e -> {
            if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                toRemove.add(e.getEffect());
            }
        });
        toRemove.forEach(target::removeEffect);
        if(target == player) target.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.disorder_ability.you_cleansed_all_your_harmful_effects", "You cleansed all your harmful effects.").withStyle(ChatFormatting.GREEN));
        else {
            target.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.disorder_ability.s_has_cleansed_your_harmful_effects", "%s has cleansed your harmful effects.", player.getDisplayName().getString()).withStyle(ChatFormatting.GREEN));
            player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.disorder_ability.you_cleansed_all_harmful_effects_from", "You cleansed all harmful effects from %s.", target.getDisplayName().getString()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private void domain(ServerLevel serverLevel, ServerPlayer player) {

        player.getPersistentData().putBoolean(DOMAIN_TAG, true);
        ServerScheduler.scheduleDelayed(duration[BeyonderData.getSequence(player)]*20, () -> {
            player.getPersistentData().putBoolean(DOMAIN_TAG, false);
            player.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.disorder_ability.the_disorder_domain_vanished", "The disorder domain vanished.").withStyle(ChatFormatting.GRAY));
        });
        AtomicBoolean stop = new AtomicBoolean(false);
        ServerScheduler.scheduleUntil(serverLevel, () ->  {
            if(!player.getPersistentData().getBoolean(DOMAIN_TAG) || !affordDistort(player, dynamicDomainCost.get(BeyonderData.getSequence(player)))) stop.set(true);
            spawnDisorderCircle(serverLevel, player);
        }, 5, null, stop);
        Vec3 playerPos = player.position();
        Vec3 eyePos    = player.getEyePosition();

        // Distort Projectiles
        double rangeSq = PROJECTILE_RANGE * PROJECTILE_RANGE;
        for (Entity e : AbilityUtil.getAllNearbyEntities(player, serverLevel, eyePos, PROJECTILE_RANGE)) {
            if (e instanceof Projectile projectile) {
                attemptProjectileDistort(player, projectile, playerPos, rangeSq);
            }
        }

    }


    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 5);
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }


    public static boolean affordDistort(LivingEntity entity, int cost){
        if(BeyonderData.getSpirituality(entity) >= cost) {
            BeyonderData.reduceSpirituality(entity, cost);
            return true;
        }
        return false;
    }

    private static void attemptProjectileDistort(ServerPlayer player, Projectile projectile, Vec3 playerPos, double rangeSq) {
        if(!(projectile.getOwner() instanceof LivingEntity owner)) return;
        if (projectile.getOwner() == player) return;
        if (!canDistort(player, owner)) return;
        if (projectile.position().distanceToSqr(playerPos) > rangeSq) return;

        Vec3 motion = projectile.getDeltaMovement();
        double speed = motion.length();
        if (speed < 0.01) return;

        long seed = projectile.getUUID().getMostSignificantBits()
                ^ projectile.getUUID().getLeastSignificantBits();
        RandomSource projRand = RandomSource.create(seed);
        Vec3 randomDir = new Vec3(
                projRand.nextGaussian(),
                projRand.nextGaussian(),
                projRand.nextGaussian()
        ).normalize();

        Vec3 away = projectile.position().subtract(playerPos);
        if (away.lengthSqr() < 0.01) return;
        away = away.normalize();

        Vec3 targetDir = randomDir.scale(1 - AWAY_BIAS)
                .add(away.scale(AWAY_BIAS));
        if (targetDir.lengthSqr() < 1.0E-4) targetDir = away;
        targetDir = targetDir.normalize();

        Vec3 blended = motion.normalize().scale(1 - DISTORT_BLEND)
                .add(targetDir.scale(DISTORT_BLEND));
        Vec3 newDir = blended.lengthSqr() < 1.0E-4 ? targetDir : blended.normalize();

        projectile.setDeltaMovement(newDir.scale(speed));
        projectile.hurtMarked = true;
    }




    private static boolean attemptDistort(LivingEntity entity, LivingEntity target) {
        if (target instanceof ServerPlayer || target instanceof BeyonderNPCEntity) {
            return canDistort(entity, target) && affordDistort(entity, dynamicDistortCost.get(BeyonderData.getSequence(entity)));
        }
        return false;
    }

    public static boolean canDistort(LivingEntity entity, LivingEntity target) {
        RandomSource random = RandomSource.create();
        if(!entity.getPersistentData().getBoolean(DOMAIN_TAG)) return false;
        if(!BeyonderData.isBeyonder(target)) return true;
        double chance = random.nextDouble();
        return (chance < BlackEmperorEloquenceAbility.calculateMultiplier(BeyonderData.getSequence(entity), BeyonderData.getSequence(target)));
    }


    private static double wallDistance(ServerLevel level, ServerPlayer player, Vec3 dir) {
        Vec3 eye = player.getEyePosition();
        Vec3 target = eye.add(dir.scale(DASH_DISTANCE));
        ClipContext ctx = new ClipContext(eye, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player);
        BlockHitResult hit = level.clip(ctx);
        if (hit.getType() == HitResult.Type.MISS) return DASH_DISTANCE;
        return Math.max(0, eye.distanceTo(hit.getLocation()) - 0.5);
    }

    private static boolean wallBetween(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
        Vec3 chest = from.add(0, 0.9, 0);
        Vec3 target = new Vec3(to.x, chest.y, to.z);
        ClipContext ctx = new ClipContext(chest, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player);
        return level.clip(ctx).getType() != HitResult.Type.MISS;
    }

    private static void spawnDisorderCircle(ServerLevel level, ServerPlayer player) {
        double scale = gigantificationScaleOf(player);
        double cx = player.getX();
        double cy = player.getY() + 1.6 * scale + 0.1;
        double cz = player.getZ();

        SimpleParticleType particle = ParticleTypes.INSTANT_EFFECT;
        int height = 2;
        int points = Math.max(DISTORT_CIRCLE_POINTS, (int) Math.round(DISTORT_CIRCLE_POINTS * scale));
        double baseRadius = DISTORT_CIRCLE_RADIUS * scale;

        for (int layer = 0; layer < 3; layer++) {
            double layerY = cy + layer * height;
            double layerRadius = baseRadius * (1.0 - layer * 0.3);

            for (int i = 0; i < points; i++) {
                double angle = (2.0 * Math.PI * i) / points;
                double px = cx + Math.cos(angle) * layerRadius;
                double pz = cz + Math.sin(angle) * layerRadius;

                level.sendParticles(particle, px, layerY, pz, 1, 0, 0, 0, 0);
            }
        }

        if (!player.onGround()) {
            for (int layer = 1; layer <= 2; layer++) {
                double layerY = cy - layer * height;
                double layerRadius = baseRadius * (1.0 - layer * 0.3);

                for (int i = 0; i < points; i++) {
                    double angle = (2.0 * Math.PI * i) / points;
                    double px = cx + Math.cos(angle) * layerRadius;
                    double pz = cz + Math.sin(angle) * layerRadius;

                    level.sendParticles(particle, px, layerY, pz, 1, 0, 0, 0, 0);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLocation(TargetLocationEvent event) {
        Vec3 startPos  = event.getSourceEntity().position();
        Vec3 targetPos = event.getTargetLocation();

        if (!(event.getSourceEntity().level() instanceof ServerLevel level)) return;

        double rangeSq = PROJECTILE_RANGE * PROJECTILE_RANGE;

        AABB searchBox = new AABB(startPos, targetPos).inflate(PROJECTILE_RANGE);
        List<Entity> entities = level.getEntities(
                event.getSourceEntity(),
                searchBox,
                e -> e.getPersistentData().getBoolean(DOMAIN_TAG)
        );
        if (entities.isEmpty()) return;

        Vec3 pathVec    = targetPos.subtract(startPos);
        double pathLenSq = pathVec.lengthSqr();
        if (pathLenSq < 1.0E-6) return;

        Vec3 pathDir = pathVec.normalize();

        Vec3 up = new Vec3(0, 1, 0);
        Vec3 right   = pathDir.cross(up);
        if (right.lengthSqr() < 1.0E-4) {
            right = new Vec3(1, 0, 0);
        }
        right = right.normalize();
        Vec3 left = right.scale(-1);

        Vec3 deflectDir = switch (level.random.nextInt(3)) {
            case 0 -> left;
            case 1 -> right;
            default -> up;
        };

        for (Entity entity : entities) {
            if(!(entity instanceof LivingEntity livingEntity)) return;
            double entityScale = gigantificationScaleOf(livingEntity);
            double entityRangeSq = PROJECTILE_RANGE * entityScale;
            entityRangeSq *= entityRangeSq;
            if (entity.position().distanceToSqr(targetPos) <= entityRangeSq) {
                double pushDist = (5.0 + level.random.nextDouble()) * entityScale;
                if(attemptDistort(livingEntity, event.getSourceEntity())) event.setTargetLocation(entity.position().add(deflectDir.scale(pushDist)));
                return;
            }
        }

        for (Entity entity : entities) {
            if(!(entity instanceof LivingEntity livingEntity)) return;
            Vec3 point = entity.position();

            double t = point.subtract(startPos).dot(pathVec) / pathLenSq;
            t = Mth.clamp(t, 0.0, 1.0);
            Vec3 closest = startPos.add(pathVec.scale(t));

            double entityScale = gigantificationScaleOf(livingEntity);
            double entityRangeSq = PROJECTILE_RANGE * entityScale;
            entityRangeSq *= entityRangeSq;
            if (point.distanceToSqr(closest) <= entityRangeSq) {
                double pushDist = (5.0 + level.random.nextDouble()) * entityScale;
                if(attemptDistort(livingEntity, event.getSourceEntity())) event.setTargetLocation(entity.position().add(deflectDir.scale(pushDist)));
                return;
            }
        }
    }



    @SubscribeEvent
    public static void onPlayerTarget(TargetEntityEvent event) {
        if(!(event.getTargetEntity() instanceof ServerPlayer)) return;
        if(canDistort(event.getTargetEntity(), event.getTargetEntity())) event.setTargetEntity(null);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAbilityUse(AbilityUseEvent event) {
        LivingEntity entity = event.getEntity();
        if(entity.level().isClientSide()) return;
        int frenzy = entity.getPersistentData().getInt(FRENZY_CHARGES);
        if(frenzy > 0){
            entity.getPersistentData().putInt(FRENZY_CHARGES, frenzy > 1  ? frenzy - 1: 0);
            entity.getPersistentData().putString(FRENZIED_TAG, "yes");
            double chance = Math.random();
            if(chance < 0.2) {

                entity.getPersistentData().putFloat(FRENZY_OUTCOME, 0.3f);
            }
            else {
                Runnable task = getRandomTask(event, entity);
                task.run();
                entity.getPersistentData().putFloat(FRENZY_OUTCOME, -0.3f);
            }
            if(event.isCanceled()) {
                AbilityUtil.sendActionBar(entity, Component.translatableWithFallback("lotmcraft.msg.disorder_ability.your_ability_has_experienced_corruption_of", "Your ability has experienced corruption of FRENZY").withColor(0xAA77FF));
            }
        } else {

            entity.getPersistentData().remove(FRENZY_CHARGES);
            entity.getPersistentData().remove(FRENZIED_TAG);
            entity.getPersistentData().remove(FRENZY_OUTCOME);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        Entity source = event.getSource().getEntity();
        if(entity.level().isClientSide()) return;
        if(!(source instanceof LivingEntity)) return;
        if(source.getPersistentData().contains(FRENZIED_TAG)){
            float amplifier = source.getPersistentData().getFloat(FRENZY_OUTCOME);

            event.setAmount(event.getAmount()+event.getAmount()*amplifier);

            source.getPersistentData().remove(FRENZIED_TAG);
            entity.getPersistentData().remove(FRENZY_OUTCOME);
        }

    }

    public static void randomTeleport(LivingEntity entity, double radius) {
        if (!(entity.level() instanceof ServerLevel level)) return;

        Vec3 origin = entity.position();
        RandomSource rand = entity.getRandom();

        for (int attempt = 0; attempt < 20; attempt++) {
            double angle = rand.nextDouble() * Math.PI * 2.0;
            double dist  = Math.sqrt(rand.nextDouble()) * radius;
            double dx    = Math.cos(angle) * dist;
            double dz    = Math.sin(angle) * dist;

            double targetX = origin.x + dx;
            double targetZ = origin.z + dz;
            double targetY = origin.y + (rand.nextInt(7) - 3);

            BlockPos.MutableBlockPos pos = BlockPos.containing(targetX, targetY, targetZ).mutable();
            while (pos.getY() > level.getMinBuildHeight() && !level.getBlockState(pos).isAir()) {
                pos.move(0, -1, 0);
            }
            pos.move(0, 1, 0);

            if (!level.getBlockState(pos).isAir()) continue;
            if (!level.getBlockState(pos.above()).isAir()) continue;
            AABB targetBox = entity.getBoundingBox().move(
                    pos.getX() + 0.5 - entity.getX(),
                    pos.getY()      - entity.getY(),
                    pos.getZ() + 0.5 - entity.getZ()
            );
            if (!level.noCollision(entity, targetBox)) continue;

            entity.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            entity.setDeltaMovement(Vec3.ZERO);
            entity.hurtMarked = true;
            entity.fallDistance = 0;
            return;
        }
    }

    private static Runnable getRandomTask(AbilityUseEvent event, LivingEntity entity) {
        Runnable[] tasks = new Runnable[] {
                () -> {
                    event.setCanceled(true);
                    entity.setHealth(entity.getMaxHealth());
                    if (event.getEntity().level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.HEART,
                                entity.getX(), entity.getY() + 1, entity.getZ(),
                                15, 0.5, 0.5, 0.5, 0.1);
                    }
                },
                () -> {
                    entity.teleportTo(entity.getX(), 200, entity.getZ());
                    entity.setDeltaMovement(Vec3.ZERO);
                    entity.hurtMarked = true;
                    entity.fallDistance = 0;
                },
                () -> {
                    Random rand = new Random();
                    for (int i = 0; i <= 10 - (BeyonderData.getSequence(entity) + 3); i++) {
                        ItemStack fireworkStack = new ItemStack(Items.FIREWORK_ROCKET);
                        FireworkExplosion explosion = new FireworkExplosion(
                                FireworkExplosion.Shape.LARGE_BALL,
                                IntList.of(0xFF0000, 0x00FF00),
                                IntList.of(0xFFFFFF),
                                false,
                                false
                        );

                        Fireworks fireworks = new Fireworks(-2, List.of(explosion));
                        fireworkStack.set(DataComponents.FIREWORKS, fireworks);

                        double offsetX = (rand.nextDouble() - 0.5) * 6.0;
                        double offsetY = rand.nextDouble() * 3.0;
                        double offsetZ = (rand.nextDouble() - 0.5) * 6.0;

                        FireworkRocketEntity firework = new FireworkRocketEntity(
                                entity.level(),
                                entity.position().x + offsetX,
                                entity.position().y + 1 + offsetY,
                                entity.position().z + offsetZ,
                                fireworkStack
                        );
                        entity.level().addFreshEntity(firework);
                    }
                },
                () -> {
                    event.setCanceled(true);
                    Ability newAbility = LOTMCraft.abilityHandler.getRandomAbility(BeyonderData.getPathway(entity), event.getAbility().getRequirements().get(BeyonderData.getPathway(entity)), new Random(), true, new ArrayList<>(List.of(event.getAbility())));
                    newAbility.useAbility((ServerLevel) event.getEntity().level(), event.getEntity());
                    entity.getPersistentData().putString(FRENZIED_TAG, newAbility.getId());
                    },
                () -> event.getEntity().level().explode(null, entity.position().x, entity.position().y+1, entity.position().z, 3, Level.ExplosionInteraction.NONE),
                () -> {
                    if(AbilityUtil.getTargetEntity(entity, 15, 3) instanceof LivingEntity target) entity.teleportTo(target.position().x+2, target.position().y, target.position().z+3);
                    else randomTeleport(entity, 10);
                },
                () -> {
                    AABB area = entity.getBoundingBox().inflate(8.0);
                    for (LivingEntity e : event.getEntity().level().getEntitiesOfClass(LivingEntity.class, area, e -> e != entity)) {
                        Vec3 away = e.position().subtract(entity.position());
                        if (away.lengthSqr() < 0.01) continue;
                        away = away.normalize();
                        e.push(away.x * 2.0, 0.8, away.z * 2.0);
                        e.hurtMarked = true;
                    }
                    event.setCanceled(true);

                },
                () -> {
                    if (!(event.getEntity().level() instanceof ServerLevel sl)) return;
                    EntityType<?>[] pool = { EntityType.ZOMBIE, EntityType.SKELETON, EntityType.CREEPER, EntityType.WITHER_SKELETON, EntityType.PILLAGER, EntityType.PARROT, EntityType.CREEPER, EntityType.GUARDIAN, EntityType.ENDERMAN};
                    Random rand = new Random();

                    for(int i = 0; i < 5; i++){
                        EntityType<?> type = pool[new Random().nextInt(pool.length)];
                        Entity spawned = type.create(sl);
                        if (spawned != null) {
                            double offsetX = (rand.nextDouble() - 0.5) * 6.0;
                            double offsetZ = (rand.nextDouble() - 0.5) * 6.0;
                            spawned.moveTo(entity.position().x + offsetX, entity.getY(), entity.position().z + offsetZ);
                            sl.addFreshEntity(spawned);
                        }
                    }

                    event.setCanceled(true);
                },
                () -> {
                    if (!(event.getEntity().level() instanceof ServerLevel sl)) return;
                    BlockPos origin = entity.blockPosition();
                    for (int i = 0; i < 20; i++) {
                        int dx = new Random().nextInt(7) - 3;
                        int dz = new Random().nextInt(7) - 3;
                        BlockPos pos = origin.offset(dx, 0, dz);
                        if (sl.getBlockState(pos).isAir()
                                && sl.getBlockState(pos.below()).isSolid()) {
                            sl.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
                        }
                    }
                    event.setCanceled(true);
                },
                () -> {
                    if (entity instanceof ServerPlayer sp && BeyonderData.isBeyonder(sp)) {
                        float current = BeyonderData.getSpirituality(sp);
                        BeyonderData.setSpirituality(sp, current * 0.5f);
                    }
                },
                () -> {
                    if (entity instanceof ServerPlayer sp && BeyonderData.isBeyonder(sp)) {
                        float max = BeyonderData.getMaxSpirituality(sp);
                        BeyonderData.setSpirituality(sp, max);
                        event.setCanceled(true);
                    }
                }
        };

        Random random = new Random();
        int randomIndex = random.nextInt(tasks.length);
//        randomIndex = 2;

        return tasks[randomIndex];
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return -1;
    }
}
