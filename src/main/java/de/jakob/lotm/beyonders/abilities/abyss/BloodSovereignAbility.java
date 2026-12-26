package de.jakob.lotm.beyonders.abilities.abyss;

import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.BloodBladeEntity;
import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.BloodChainEntity;
import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.BloodSpikeEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.FxHandler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.combat.TargetLock;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class BloodSovereignAbility extends SelectableAbility {

    private static final DustParticleOptions BLOOD_RED = new DustParticleOptions(new Vector3f(0.72f, 0.00f, 0.05f), 3.0f);
    private static final DustParticleOptions BLOOD_DARK = new DustParticleOptions(new Vector3f(0.28f, 0.00f, 0.02f), 1.5f);
    private static final DustParticleOptions CORRODE_YELLOW = new DustParticleOptions(new Vector3f(0.88f, 0.72f, 0.0f), 1.8f);
    private static final DustParticleOptions CORRODE_DARK = new DustParticleOptions(new Vector3f(0.50f, 0.35f, 0.0f), 1.2f);

    // Blood Spike
    private static final float SPIKE_COST = 150f;
    private static final float SPIKE_DAMAGE = 36f;
    private static final int SPIKE_RANGE = 40;
    private static final int DOMAIN_SPIKE_LIMIT = 20;
    private static final float DOMAIN_SPIKE_DAMAGE = 30f;

    // Bloody Chains
    private static final float CHAINS_COST = 200f;
    private static final double TETHER_RADIUS = 10;
    private static final int TETHER_TICKS = 20 * 20;
    private static final int SEAL_TICKS = 20 * 5;

    private static final float SURGE_COST = 300f;
    private static final float CORROSION_COST = 250f;
    private static final float SURGE_DOMAIN_RANGE_MULT = 1.5f;

    private record Bind(UUID target, UUID caster, ServerLevel level, long end, boolean seal, List<UUID> chains) {}

    private static final Set<UUID> corrodedEntities = new HashSet<>();
    private static final List<Bind> BINDS = new CopyOnWriteArrayList<>();

    public BloodSovereignAbility(String id) {
        super(id, 12f, "blood", "corruption");
        optimalDistance = 8.0f;
        canBeUsedInArtifact = false;
        canBeImitated = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(9, 10, 12));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(1200f, 710f, 500f));

        baseDamage = 53.3f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("abyss", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 500;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.blood_sovereign.surge",
                "ability.lotmcraft.blood_sovereign.corrosion",
                "ability.lotmcraft.blood_sovereign.spike",
                "ability.lotmcraft.blood_sovereign.chains"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case 0 -> castBloodSurge(serverLevel, entity);
            case 1 -> castBloodCorrosion(serverLevel, entity);
            case 2 -> castBloodSpike(serverLevel, entity);
            case 3 -> castBloodyChains(serverLevel, entity);
        }
    }

    //Surge

    private void castBloodSurge(ServerLevel level, LivingEntity entity) {
        boolean inDomain = BloodDomainAbility.domainOf(entity) != null;
        if (!spendBlood(entity, SURGE_COST)) return;   // before the dispel, so the domain discount applies

        Vec3 center = entity.position().add(0, 1, 0);
        double range = 25 * multiplier(entity) * BloodDomainAbility.rangeBoost(entity)
                * (inDomain ? SURGE_DOMAIN_RANGE_MULT : 1.0);
        float damage = baseDamage * BloodDomainAbility.damageBoost(entity);
        int seq = AbilityUtil.getSeqWithArt(entity, this);

        // the surge consumes the domain (range and damage were already captured above)
        if (inDomain) BloodDomainAbility.dispel(entity.getUUID());

        level.playSound(null, BlockPos.containing(center),
                SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 3.0f, 0.50f);
        level.playSound(null, BlockPos.containing(center),
                SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 2.5f, 0.40f);
        ServerScheduler.scheduleDelayed(4, () ->
                level.playSound(null, BlockPos.containing(center),
                        SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 3.0f, 0.55f), level);

        FxHandler.play(level, "blood_surge", center, range / 25.0);

        ServerScheduler.scheduleDelayed(12, () -> {
            AbilityUtil.getNearbyEntities(entity, level, entity.position(), range)
                    .stream()
                    .filter(t -> AbilityUtil.mayDamage(entity, t))
                    .forEach(t -> {
                        if (AbilityUtil.isTargetSignificantlyStronger(seq, BeyonderData.getSequence(t)))
                            return;

                        t.hurt(ModDamageTypes.source(level, ModDamageTypes.CORROSION, entity),
                                damage);

                        Vec3 tp = t.position().add(0, 1, 0);
                        for (int yy = 0; yy < 7; yy++) {
                            Vec3 col = tp.add(0, yy * 0.8, 0);
                            level.sendParticles(BLOOD_RED,  col.x, col.y, col.z, 5, 0.3, 0.1, 0.3, 0.0);
                            level.sendParticles(BLOOD_DARK, col.x, col.y, col.z, 3, 0.2, 0.08, 0.2, 0.0);
                        }
                        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                                tp.x, tp.y + 5, tp.z, 20, 1.0, 0.4, 1.0, 0.06);
                        level.playSound(null, t.getX(), t.getY(), t.getZ(),
                                SoundEvents.ARMOR_EQUIP_GENERIC, t.getSoundSource(), 1.2f, 0.4f);

                        t.addEffect(new MobEffectInstance(MobEffects.POISON,    20 * 8, 4, false, false));
                        t.addEffect(new MobEffectInstance(MobEffects.WITHER,    20 * 6, 2, false, false));
                        t.addEffect(new MobEffectInstance(MobEffects.DARKNESS,  20 * 5, 3, false, false));
                        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 4, 3, false, false));

                        if (t.hasData(de.jakob.lotm.attachments.ModAttachments.SANITY_COMPONENT)) {
                            t.getData(de.jakob.lotm.attachments.ModAttachments.SANITY_COMPONENT)
                                    .decreaseSanityWithSequenceDifference(
                                            0.30f * multiplier(entity), t,
                                            seq, BeyonderData.getSequence(t));
                        }
                    });
        }, level);
    }

    //Corrosion

    private void castBloodCorrosion(ServerLevel level, LivingEntity entity) {
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        BloodDomainAbility.Domain domain = BloodDomainAbility.domainOf(entity);
        List<LivingEntity> targets;
        if (domain != null) {
            targets = AbilityUtil.getNearbyEntities(entity, level, domain.center(), BloodDomainAbility.RADIUS)
                    .stream()
                    .filter(domain::contains)
                    .filter(t -> t != entity && AbilityUtil.mayDamage(entity, t))
                    .filter(t -> !corrodedEntities.contains(t.getUUID()))
                    .toList();
        } else {
            LivingEntity t = AbilityUtil.getTargetEntity(entity, 30, 2.0f);
            targets = (t != null && !corrodedEntities.contains(t.getUUID())) ? List.of(t) : List.of();
        }
        if (targets.isEmpty()) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.blood_sovereign.no_target").withColor(0xFFa3070c));
            return;
        }
        if (!spendBlood(entity, CORROSION_COST)) return;
        for (LivingEntity target : targets) applyCorrosion(level, entity, target, seq);
    }

    private void applyCorrosion(ServerLevel level, LivingEntity entity, LivingEntity target, int seq) {
        corrodedEntities.add(target.getUUID());
        level.playSound(null, BlockPos.containing(target.position()), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 2.0f, 0.6f);
        level.playSound(null, BlockPos.containing(target.position()), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 1.5f, 1.2f);
        ParticleUtil.spawnSphereParticles(level, BLOOD_RED,      target.position().add(0, 1, 0), 2.5, 120);
        ParticleUtil.spawnSphereParticles(level, CORRODE_YELLOW, target.position().add(0, 1, 0), 2.0,  80);
        ParticleUtil.spawnParticles(level, ParticleTypes.DAMAGE_INDICATOR, target.position().add(0, 1, 0), 30, 0.6, 0.10);
        float damage = baseDamage / 12;
        AtomicInteger pulseCount = new AtomicInteger(0);
        final double[] helixAngleOffset = {0.0};
        ServerScheduler.scheduleForDuration(0, 4, 20 * 20, () -> {
                    if (!target.isAlive()) {
                        corrodedEntities.remove(target.getUUID());
                        return;
                    }
                    double elapsed = pulseCount.get() * 4.0 / 20.0;
                    double radius = Math.max(0.5, 2.5 - elapsed * 0.2);
                    helixAngleOffset[0] += 0.35;

                    Vec3 base = target.position();
                    for (int i = 0; i < 20; i++) {
                        double t = (double) i / 20;
                        double angle = helixAngleOffset[0] + t * 4 * Math.PI;
                        double y = base.y + t * 2.2;
                        double x = base.x + radius * Math.cos(angle);
                        double z = base.z + radius * Math.sin(angle);
                        level.sendParticles(BLOOD_RED, x, y, z, 1, 0.03, 0.03, 0.03, 0.0);
                        if (i % 3 == 0)
                            level.sendParticles(CORRODE_YELLOW, x, y, z, 1, 0.02, 0.02, 0.02, 0.0);
                    }
                    for (int i = 0; i < 12; i++) {
                        double t = (double) i / 12;
                        double angle = helixAngleOffset[0] + Math.PI + t * 4 * Math.PI;
                        double y = base.y + t * 2.2;
                        double x = base.x + radius * Math.cos(angle);
                        double z = base.z + radius * Math.sin(angle);
                        level.sendParticles(CORRODE_DARK, x, y, z, 1, 0.02, 0.02, 0.02, 0.0);
                    }

                    if (pulseCount.get() % 10 == 0) {
                        int stage = pulseCount.get() / 10;
                        float escalating = damage * (1 + stage * 0.3f);

                        if (!AbilityUtil.isTargetSignificantlyStronger(seq, BeyonderData.getSequence(target))) {
                            target.hurt(ModDamageTypes.source(level, ModDamageTypes.CORROSION, entity),
                                    escalating);
                        }
                        target.addEffect(new MobEffectInstance(MobEffects.POISON,  20 * 3, 2 + stage / 2, false, false));
                        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 3, 2 + stage / 2, false, false));

                        double burstR = 1.5 + stage * 0.5;
                        ParticleUtil.spawnSphereParticles(level, BLOOD_RED,      target.position().add(0, 1, 0), burstR, 60 + stage * 30);
                        ParticleUtil.spawnSphereParticles(level, CORRODE_YELLOW, target.position().add(0, 1, 0), burstR * 0.7, 40 + stage * 20);

                        for (int sh = 0; sh < 8 + stage * 6; sh++) {
                            Vec3 shDir = new Vec3(
                                    random.nextDouble() - 0.5,
                                    random.nextDouble() * 0.8,
                                    random.nextDouble() - 0.5).normalize().scale(0.35 + stage * 0.08);
                            Vec3 shPos = target.position().add(0, 1, 0);
                            level.sendParticles(BLOOD_DARK, shPos.x, shPos.y, shPos.z,
                                    1, shDir.x, shDir.y, shDir.z, 0.0);
                        }
                        level.playSound(null, BlockPos.containing(target.position()),
                                SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS,
                                1.0f + stage * 0.2f, 0.6f - stage * 0.07f);
                        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                                target.getX(), target.getY() + 1, target.getZ(),
                                12 + stage * 8, 0.8, 0.5, 0.8, 0.06);
                    }

                    pulseCount.incrementAndGet();

                }, () -> corrodedEntities.remove(target.getUUID()),
                level, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level)));
    }

    //Blood Spike

    private void castBloodSpike(ServerLevel level, LivingEntity entity) {
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        BloodDomainAbility.Domain domain = BloodDomainAbility.domainOf(entity);
        if (domain != null) domainSpikes(level, entity, domain, seq);
        else singleSpike(level, entity, seq);
    }

    private void singleSpike(ServerLevel level, LivingEntity entity, int seq) {
        if (!spendBlood(entity, SPIKE_COST)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, SPIKE_RANGE, 1.5f);
        Vec3 from = entity.getEyePosition().add(0, -0.3, 0);
        Vec3 to;
        if (target != null) {
            to = target.position().add(0, target.getBbHeight() / 2, 0);
        } else {
            // No target: stop the spike at the first block in the way
            Vec3 end = entity.getEyePosition().add(entity.getLookAngle().scale(SPIKE_RANGE));
            HitResult hit = level.clip(new ClipContext(entity.getEyePosition(), end,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
            to = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
        }
        // Spawn and launch the visual spike
        BloodSpikeEntity spike = new BloodSpikeEntity(ModEntities.BLOOD_SPIKE.get(), level);
        spike.setPos(from.x, from.y, from.z);   // must come before launch()
        spike.launch(to);
        level.addFreshEntity(spike);
        level.playSound(null, BlockPos.containing(from), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 2f, 0.5f);
        // Damage lands when the spike does (same tick the entity plays its impact)
        if (target != null && canHit(entity, target, seq)) {
            int delay = spike.getFlightTicks();
            final Vec3 impact = to;
            TargetLock.drop(entity, target, ServerScheduler.scheduleDelayed(delay, () -> {
                if (!target.isAlive()) return;
                target.hurt(ModDamageTypes.source(level, ModDamageTypes.CORROSION, entity), SPIKE_DAMAGE);
                level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, impact.x, impact.y, impact.z, 10, 0.4, 0.3, 0.4, 0.05);
            }, level));
        }
    }
    private void domainSpikes(ServerLevel level, LivingEntity entity, BloodDomainAbility.Domain domain, int seq) {
        List<LivingEntity> targets = AbilityUtil.getNearbyEntities(entity, level, domain.center(), BloodDomainAbility.RADIUS)
                .stream()
                .filter(domain::contains)
                .filter(t -> canHit(entity, t, seq))
                .limit(DOMAIN_SPIKE_LIMIT)
                .toList();
        if (targets.isEmpty()) {
            return;
        }
        if (!spendBlood(entity, SPIKE_COST)) return;
        float damage = DOMAIN_SPIKE_DAMAGE * BloodDomainAbility.DAMAGE_BOOST;
        for (int i = 0; i < DOMAIN_SPIKE_LIMIT; i++) {
            // Random position within the domain radius.
            double angle = level.random.nextDouble() * Math.PI * 2;
            double radius = Math.sqrt(level.random.nextDouble()) * BloodDomainAbility.RADIUS;
            double x = domain.center().x + Math.cos(angle) * radius;
            double z = domain.center().z + Math.sin(angle) * radius;
            // Find the ground.
            BlockPos ground = BlockPos.containing(x, domain.center().y, z);
            while (level.isEmptyBlock(ground) && ground.getY() > level.getMinBuildHeight()) {
                ground = ground.below();
            }
            Vec3 base = Vec3.atBottomCenterOf(ground.above());
            // Telegraph ring.
            for (int j = 0; j < 20; j++) {
                double a = j / 20.0 * Math.PI * 2;
                level.sendParticles(BLOOD_RED,
                        base.x + Math.cos(a), base.y + 0.1,
                        base.z + Math.sin(a), 1, 0, 0, 0, 0);
            }
            ServerScheduler.scheduleDelayed(10, () -> {
                // Blade bursts from the ground, leaning away from the caster
                BloodBladeEntity blade = new BloodBladeEntity(ModEntities.BLOOD_BLADE.get(), level);
                blade.setPos(base.x, base.y, base.z);
                float yaw = (float) (Mth.atan2(-(base.x - entity.getX()), base.z - entity.getZ()) * Mth.RAD_TO_DEG);
                blade.setYRot(yaw);
                level.addFreshEntity(blade);
                level.playSound(null, BlockPos.containing(base), SoundEvents.POINTED_DRIPSTONE_LAND, SoundSource.PLAYERS, 2f, 0.5f);
                // Damage nearby enemies (unchanged)
                AABB damageArea = new AABB(base, base).inflate(1.5, 2.0, 1.5);
                for (LivingEntity target : level.getEntitiesOfClass(
                        LivingEntity.class, damageArea,
                        t -> t.isAlive() && t != entity && canHit(entity, t, seq))) {
                    target.hurt(ModDamageTypes.source(level, ModDamageTypes.CORROSION, entity), damage);
                    target.setDeltaMovement(target.getDeltaMovement().add(0, 0.6, 0));
                    target.hurtMarked = true;
                }
            }, level);
        }
    }


    //Bloody Chains

    private void castBloodyChains(ServerLevel level, LivingEntity entity) {
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        BloodDomainAbility.Domain domain = BloodDomainAbility.domainOf(entity);
        boolean seal = domain != null;
        List<LivingEntity> targets;

        if (seal) {
            targets = AbilityUtil.getNearbyEntities(entity, level, domain.center(), BloodDomainAbility.RADIUS)
                    .stream().filter(domain::contains).filter(t -> canHit(entity, t, seq)).toList();
        } else {
            LivingEntity t = AbilityUtil.getTargetEntity(entity, 30, 2.0f);
            targets = (t != null && canHit(entity, t, seq)) ? List.of(t) : List.of();
        }
        if (targets.isEmpty()) {
            AbilityUtil.sendActionBar(entity,
                    Component.translatable("ability.lotmcraft.blood_sovereign.no_target")
                            .withColor(0xFFa3070c));
            return;
        }
        if (!spendBlood(entity, CHAINS_COST)) return;

        long end = level.getGameTime() + (seal ? SEAL_TICKS : TETHER_TICKS);
        for (LivingEntity t : targets) {
            // replace any existing bind (and its visual chains) on this target
            BINDS.stream().filter(b -> b.target().equals(t.getUUID())).toList().forEach(BloodSovereignAbility::endBind);
            List<UUID> chains = seal ? spawnDomainChains(level, domain, t) : List.of(spawnTetherChain(level, entity, t));
            Bind bind = new Bind(t.getUUID(), entity.getUUID(), level, end, seal, chains);
            BINDS.add(bind);
            TargetLock.hold(entity, t, () -> BINDS.contains(bind), () -> endBind(bind));
            level.playSound(null, BlockPos.containing(t.position()),
                    SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 2f, 0.5f);
        }
    }
    private static UUID spawnTetherChain(ServerLevel level, LivingEntity caster, LivingEntity target) {
        BloodChainEntity chain = new BloodChainEntity(ModEntities.BLOOD_CHAIN.get(), level);
        chain.setPos(caster.getX(), caster.getY(), caster.getZ());   // before bind()
        chain.bind(caster, target);
        level.addFreshEntity(chain);
        return chain.getUUID();
    }
    private static List<UUID> spawnDomainChains(ServerLevel level, BloodDomainAbility.Domain domain, LivingEntity target) {
        float[] fracs = {0.2f, 0.5f, 0.8f};
        List<UUID> ids = new ArrayList<>();
        for (int i = 0; i < fracs.length; i++) {
            double ang = level.random.nextDouble() * Math.PI * 2;
            double dist = 3 + level.random.nextDouble() * 3;
            double ax = target.getX() + Math.cos(ang) * dist;
            double az = target.getZ() + Math.sin(ang) * dist;
            // keep the anchor inside the domain
            double dx = ax - domain.center().x, dz = az - domain.center().z;
            double d = Math.hypot(dx, dz), max = BloodDomainAbility.RADIUS - 0.5;
            if (d > max) {
                ax = domain.center().x + dx / d * max;
                az = domain.center().z + dz / d * max;
            }
            BlockPos ground = BlockPos.containing(ax, target.getY() + 1, az);
            while (level.isEmptyBlock(ground) && ground.getY() > level.getMinBuildHeight()) {
                ground = ground.below();
            }
            Vec3 anchor = new Vec3(ax, ground.getY() + 1, az);
            BloodChainEntity chain = new BloodChainEntity(ModEntities.BLOOD_CHAIN.get(), level);
            chain.setPos(anchor.x, anchor.y, anchor.z);
            chain.bindGrounded(anchor, target, fracs[i], i == fracs.length - 1);  // last one plays the sound
            level.addFreshEntity(chain);
            ids.add(chain.getUUID());
        }
        return ids;
    }

    private static void endBind(Bind b) {
        BINDS.remove(b);
        for (UUID id : b.chains()) {
            if (b.level().getEntity(id) instanceof BloodChainEntity chain) chain.release();
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (BINDS.isEmpty()) return;
        for (Bind b : BINDS) {
            ServerLevel level = b.level();
            long now = level.getGameTime();
            Entity te = level.getEntity(b.target());
            Entity ce = level.getEntity(b.caster());
            if (!(te instanceof LivingEntity t) || !t.isAlive() || ce == null || !ce.isAlive() || now >= b.end()) {
                endBind(b);
                continue;
            }
            if (b.seal()) sealMovement(t);
            else tether(t, ce);
        }
    }
    private static void sealMovement(LivingEntity t) {
        Vec3 m = t.getDeltaMovement();
        t.setDeltaMovement(0, Math.min(0, m.y), 0);
        t.hurtMarked = true;
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 7, false, false));
    }
    private static void tether(LivingEntity t, Entity caster) {
        Vec3 toCaster = caster.position().subtract(t.position());
        double dist = toCaster.length();
        if (dist <= TETHER_RADIUS) return;
        double pull = Math.min(2.0, 0.4 + (dist - TETHER_RADIUS) * 0.35);
        t.setDeltaMovement(toCaster.normalize().scale(pull));
        t.hurtMarked = true;
        t.fallDistance = 0;
    }

    private static void chainParticles(ServerLevel level, LivingEntity t, Entity caster, boolean seal) {
        if (seal) {
            for (int y = 0; y < 8; y++) {
                level.sendParticles(BLOOD_DARK, t.getX(), t.getY() + y * 0.25, t.getZ(), 2, 0.3, 0.02, 0.3, 0);
            }
            return;
        }
        Vec3 a = caster.position().add(0, caster.getBbHeight() * 0.6, 0);
        Vec3 b = t.position().add(0, t.getBbHeight() * 0.6, 0);
        int steps = (int) Math.max(2, a.distanceTo(b) * 2);
        for (int i = 0; i <= steps; i++) {
            Vec3 p = a.lerp(b, i / (double) steps);
            level.sendParticles(i % 2 == 0 ? BLOOD_DARK : BLOOD_RED, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
        }
    }

    private static boolean canHit(LivingEntity caster, LivingEntity t, int seq) {
        return AbilityUtil.mayDamage(caster, t)
                && !AbilityUtil.isTargetSignificantlyStronger(seq, BeyonderData.getSequence(t));
    }
    private static boolean spendBlood(LivingEntity entity, float baseCost) {
        return !(entity instanceof ServerPlayer player) || BloodDomainAbility.spend(player, baseCost);
    }
    @SubscribeEvent
    public static void onTargetDeath(LivingDeathEvent event) {
        corrodedEntities.remove(event.getEntity().getUUID());
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!(level instanceof ServerLevel serverLevel) || !NPCAI.hasTarget(entity)) return -1;
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        List<LivingEntity> nearby = AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), 10)
                .stream()
                .filter(t -> AbilityUtil.mayDamage(entity, t))
                .toList();
        if (nearby.stream().allMatch(t -> AbilityUtil.isTargetSignificantlyStronger(seq, BeyonderData.getSequence(t)))) {
            return NPCAI.attack(entity, 30) ? npcFirst(entity, 1) : -1;
        }
        return nearby.size() > 1 ? npcFirst(entity, 0, 1) : npcFirst(entity, 1, 0);
    }
}