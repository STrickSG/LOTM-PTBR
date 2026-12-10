package de.jakob.lotm.beyonders.abilities.abyss.AbyssSeeds;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class DefilingSeedAbility extends SelectableAbility {

    public enum Desire {FEAR, ANGER, DESPAIR}

    private static final int RED = 0xFFa3070c;
    private static final float MIN_SANITY_TO_INFECT = 0.7f;   // casters weaker than seq 4 need this much sanity on the target
    private static final int NO_SANITY_RULE_SEQUENCE = 4;
    // Growth, 0 to 1. At 1 the seed sprouts
    private static final float BASE_GROWTH_PER_SEC = 1f / (20 * 60);          // slow growth for every desire, 20 minutes alone
    private static final float FEAR_GROWTH_PER_SEC = 1f / (60 * 2);                // standing right next to the caster: 60 seconds
    private static final double FEAR_RANGE = 10;
    private static final float ANGER_GROWTH_PER_HIT = 0.04f;
    private static final float DESPAIR_GROWTH_PER_ABILITY = 0.08f;
    // Sprouted effect lengths in ticks
    private static final int FEAR_TICKS = 20 * 15;
    private static final int ANGER_TICKS = 20 * 10;
    private static final int DESPAIR_TICKS = 20 * 5;
    private static final float DESPAIR_GIVE_UP_AT = 0.6f;     // after this fraction of the duration they can't use abilities at all
    private static final float EARLY_MIN_FACTOR = 0.25f;      // early detonation lasts growth * 0.75, at least this much
    // Sprouting damage
    private static final float SPROUT_HEALTH_FRACTION = 0.2f;
    private static final float SPROUT_SANITY_LOSS = 0.15f;
    private static final double MOVE_SPEED = 0.65;
    private static final String DESPAIR_LOCK_ID = "defiling_despair";
    private static final DustParticleOptions DEFILE_DUST = new DustParticleOptions(new Vector3f(0.2f, 0f, 0f), 2.5f);
    private static final Set<UUID> sprouted = ConcurrentHashMap.newKeySet();   // identities with a sprouted seed
    private static long tickCounter = 0;
    private static final Set<UUID> angerIgnoring = ConcurrentHashMap.newKeySet();
    public DefilingSeedAbility(String id) {
        super(id, 60f, "corruption");
        optimalDistance = 12.0f;
        canBeCopied = true;
        canBeReplicated = true;
        canBeUsedInArtifact = true;
        cannotBeStolen = false;
        canBeShared = false;
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(30,40,40,50,60,60));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(900f,800f,800f,700f,600f, 600f));

    }
    @Override
    public Map<String, Integer> getRequirements() {return new HashMap<>(Map.of("abyss", 5));}
    @Override
    public float getSpiritualityCost() {return 600;}
    @Override
    protected String[] getAllAbilityNames() {return new String[]{"ability.lotmcraft.defiling_seed.plant", "ability.lotmcraft.defiling_seed.detonate"};}
    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (index) {
            case 0 -> cast(serverLevel, entity);
            case 1 -> detonate(serverLevel, entity);
        }
    }
    // Planting (same checks and infection chance as the malice seed)
    private void cast(ServerLevel level, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 25, 2.5f);
        if (target == null || target == entity) {bar(entity, "ability.lotmcraft.malice_seed.no_target"); return;}
        if (BeyonderData.isBeyonder(target) && "sun".equals(BeyonderData.getPathway(target)) && BeyonderData.getSequence(target) <= 4) {bar(entity, "ability.lotmcraft.malice_seed.sun"); return;}
        if (AbilityUtil.isTargetSignificantlyStronger(entity, target)) {
            entity.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, 20 * 5, 3));
            entity.hurt(ModDamageTypes.source(level, ModDamageTypes.DEGENERATION, entity), 10);
            bar(entity, "ability.lotmcraft.malice_seed.backlash");
            return;
        }
        int casterSeq = AbilityUtil.getSeqWithArt(entity, this);
        if (casterSeq > NO_SANITY_RULE_SEQUENCE && target.getData(ModAttachments.SANITY_COMPONENT).getSanity() > MIN_SANITY_TO_INFECT) {
            bar(entity, "ability.lotmcraft.defiling_seed.too_stable");
            return;
        }
        if (!plant(level, entity, target, casterSeq)) bar(entity, "ability.lotmcraft.malice_seed.no_purchase");
    }
    public static boolean plantFromPassive(ServerLevel level, LivingEntity caster, LivingEntity target) {
        if (target == caster || !target.isAlive()) return false;
        if (BeyonderData.isBeyonder(target) && "sun".equals(BeyonderData.getPathway(target)) && BeyonderData.getSequence(target) <= 4) return false;
        int casterSeq = BeyonderData.getSequence(caster);
        if (casterSeq > NO_SANITY_RULE_SEQUENCE && target.getData(ModAttachments.SANITY_COMPONENT).getSanity() < MIN_SANITY_TO_INFECT) return false;
        return plant(level, caster, target, casterSeq);
    }
    private static boolean plant(ServerLevel level, LivingEntity caster, LivingEntity target, int casterSeq) {
        int targetSeq = BeyonderData.isBeyonder(target) ? BeyonderData.getSequence(target) : 10;
        if (level.random.nextFloat() >= MaliceSeedAbility.getInfectionChance(casterSeq, targetSeq, target)) return false;
        MinecraftServer server = level.getServer();
        UUID identity = MaliceSeedAbility.getMaliceIdentity(target);
        if (identity.equals(MaliceSeedAbility.getMaliceIdentity(caster))) return false;
        DefilingSeedData data = DefilingSeedData.get(server);
        CompoundTag seeds = data.getSeeds(identity);
        String casterKey = caster.getUUID().toString();
        if (seeds.contains(casterKey)) return false;
        CompoundTag seed = new CompoundTag();
        seed.putInt("casterSeq", casterSeq);
        seed.putInt("desire", level.random.nextInt(Desire.values().length));   // one of the three, picked at random
        seed.putFloat("growth", 0f);
        seed.putBoolean("sprouted", false);
        seeds.put(casterKey, seed);
        data.setSeeds(identity, seeds);
        ParticleUtil.spawnParticles(level, DEFILE_DUST, target.getEyePosition(), 40, 1.5, 0);
        level.playSound(null, BlockPos.containing(caster.position()), SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1f, 1f);
        return true;
    }

    //detonation
    private void detonate(ServerLevel level, LivingEntity trigger) {
        if (!BeyonderData.isBeyonder(trigger) || !"abyss".equals(BeyonderData.getPathway(trigger))) {bar(trigger, "ability.lotmcraft.malice_seed.no_target"); return;}
        LivingEntity target = AbilityUtil.getTargetEntity(trigger, 25, 2.5f);
        if (target == null) {bar(trigger, "ability.lotmcraft.malice_seed.no_target"); return;}
        MinecraftServer server = level.getServer();
        UUID identity = MaliceSeedAbility.getMaliceIdentity(target);
        DefilingSeedData data = DefilingSeedData.get(server);
        CompoundTag seeds = data.getSeeds(identity);
        boolean any = false;
        for (String key : new ArrayList<>(seeds.getAllKeys())) {
            CompoundTag seed = seeds.getCompound(key);
            if (seed.getBoolean("sprouted")) continue;
            float growth = seed.getFloat("growth");
            float factor = growth >= 1f ? 1f : Math.max(EARLY_MIN_FACTOR, growth * 0.75f);   // early triggers are shorter
            sprout(server, identity, target, seed, factor, trigger);
            seeds.put(key, seed);
            any = true;
        }
        if (!any) {bar(trigger, "ability.lotmcraft.malice_seed.no_target"); return;}
        data.setSeeds(identity, seeds);
    }
    // Sprouting
    private static void sprout(MinecraftServer server, UUID identity, LivingEntity host, CompoundTag seed, float durationFactor, LivingEntity trigger) {
        long now = server.overworld().getGameTime();
        Desire desire = Desire.values()[Mth.clamp(seed.getInt("desire"), 0, 2)];
        int base = switch (desire) {case FEAR -> FEAR_TICKS; case ANGER -> ANGER_TICKS; case DESPAIR -> DESPAIR_TICKS;};
        float growth = Math.min(1f, seed.getFloat("growth"));
        float power = power(seed.getInt("casterSeq"), host);
        seed.putBoolean("sprouted", true);
        seed.putLong("startAt", now);
        seed.putLong("endAt", now + (long) (base * durationFactor * power));
        seed.putString("triggerKey", trigger.getUUID().toString());
        sprouted.add(identity);
        if (host.level() instanceof ServerLevel level) {
            host.hurt(ModDamageTypes.source(level, ModDamageTypes.DEGENERATION, trigger), host.getMaxHealth() * SPROUT_HEALTH_FRACTION * growth * power);
            ParticleUtil.spawnParticles(level, DEFILE_DUST, host.getEyePosition(), 60, 1.5, 0);
            ParticleUtil.spawnParticles(level, ParticleTypes.SOUL, host.getEyePosition(), 20, .6, .05);
            level.playSound(null, host.blockPosition(), SoundEvents.WARDEN_TENDRIL_CLICKS, SoundSource.PLAYERS, 1.5f, 0.5f);
        }
        host.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSync(-SPROUT_SANITY_LOSS * growth * power, host);
    }
    // Tick
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        tickCounter++;
        MinecraftServer server = event.getServer();
        if (tickCounter % 2 == 0 && !sprouted.isEmpty()) tickSprouted(server);
        if (tickCounter % 10 == 0) tickGrowth(server);
    }
    private static void tickGrowth(MinecraftServer server) {
        DefilingSeedData data = DefilingSeedData.get(server);
        server.overworld().getGameTime();
        for (UUID identity : data.identities()) {
            LivingEntity host = find(server, identity);
            if (host == null || !host.isAlive() || !(host.level() instanceof ServerLevel level)) continue;
            CompoundTag seeds = data.getSeeds(identity);
            Location loc = new Location(host.position(), level);
            boolean changed = false;
            for (String key : new ArrayList<>(seeds.getAllKeys())) {
                CompoundTag seed = seeds.getCompound(key);
                if (InteractionHandler.isInteractionPossible(loc, "purification", seed.getInt("casterSeq"))) {
                    endSeed(host, seed);
                    seeds.remove(key);
                    changed = true;
                    continue;
                }
                if (seed.getBoolean("sprouted")) continue;
                float gain = BASE_GROWTH_PER_SEC * 0.5f;   // this runs every half second
                if (seed.getInt("desire") == Desire.FEAR.ordinal()) {
                    LivingEntity caster = find(server, parse(key));
                    if (caster != null && caster.level() == host.level()) {
                        double dist = caster.distanceTo(host);
                        if (dist < FEAR_RANGE) gain += FEAR_GROWTH_PER_SEC * 0.5f * (float) (1.0 - dist / FEAR_RANGE);
                    }
                }
                addGrowth(host, seed, gain);
                seeds.put(key, seed);
                changed = true;
            }
            if (changed) data.setSeeds(identity, seeds);
        }
        showGrowth(server, data);
    }
    private static float power(int casterSeq, LivingEntity host) {
        int hostSeq = BeyonderData.isBeyonder(host) ? BeyonderData.getSequence(host) : 10;
        return Mth.clamp(1f + 0.25f * (hostSeq - casterSeq), 0.25f, 1.5f);
    }
    private static void addGrowth(LivingEntity host, CompoundTag seed, float gain) {
        if (seed.getFloat("growth") >= 1f) return;
        gain *= power(seed.getInt("casterSeq"), host);
        seed.putFloat("growth", Math.min(1f, seed.getFloat("growth") + gain));
    }
    private static void showGrowth(MinecraftServer server, DefilingSeedData data) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!BeyonderData.isBeyonder(p) || !"abyss".equals(BeyonderData.getPathway(p))) continue;
            LivingEntity looked = AbilityUtil.getTargetEntity(p, 25, 2.5f);
            if (looked == null || !canObserverSeeSeed(p, looked)) continue;
            CompoundTag seeds = data.getSeeds(MaliceSeedAbility.getMaliceIdentity(looked));
            for (String key : seeds.getAllKeys()) {
                CompoundTag seed = seeds.getCompound(key);
                String name = Desire.values()[Mth.clamp(seed.getInt("desire"), 0, 2)].name();
                String state = seed.getBoolean("sprouted") ? "sprouted" : seed.getFloat("growth") >= 1f ? "READY" : Math.round(seed.getFloat("growth") * 100) + "%";
                AbilityUtil.sendActionBar(p, Component.translatableWithFallback("lotmcraft.msg.defiling_seed_ability.defiling_seed_s_s", "Defiling Seed (%s): %s", String.valueOf(name), String.valueOf(state)).withColor(RED));
                break;
            }
        }
    }
    private static void tickSprouted(MinecraftServer server) {
        DefilingSeedData data = DefilingSeedData.get(server);
        long now = server.overworld().getGameTime();
        for (UUID identity : new ArrayList<>(sprouted)) {
            LivingEntity host = find(server, identity);
            CompoundTag seeds = data.getSeeds(identity);
            if (host == null || !host.isAlive()) {
                angerIgnoring.remove(identity);
                AbilityUtil.ignoreAllies.remove(identity);
                if (seeds.isEmpty()) sprouted.remove(identity);
                continue;
            }
            boolean any = false, changed = false, angry = false;
            for (String key : new ArrayList<>(seeds.getAllKeys())) {
                CompoundTag seed = seeds.getCompound(key);
                if (!seed.getBoolean("sprouted")) continue;
                if (now >= seed.getLong("endAt")) {
                    endSeed(host, seed);
                    seeds.remove(key);
                    changed = true;
                    continue;
                }
                any = true;
                LivingEntity caster = find(server, parse(seed.getString("triggerKey")));
                Desire desire = Desire.values()[Mth.clamp(seed.getInt("desire"), 0, 2)];
                switch (desire) {
                    case FEAR -> steer(host, caster, true);
                    case ANGER -> {
                        angry = true;
                        steer(host, caster, false);
                        if (caster != null) forceHostile(host, caster);
                    }
                    case DESPAIR -> {if (despair(host, caster, seed, now)) {seeds.put(key, seed);changed = true;}}
                }
            }
            setAngry(host, angry);
            if (changed) data.setSeeds(identity, seeds);
            if (!any) sprouted.remove(identity);
        }
    }
    private static void steer(LivingEntity host, LivingEntity caster, boolean away) {
        if (caster == null || caster.level() != host.level()) return;
        Vec3 toCaster = caster.position().subtract(host.position());
        Vec3 dir = away ? toCaster.scale(-1) : toCaster;
        dir = new Vec3(dir.x, 0, dir.z);
        if (dir.lengthSqr() < 0.01) return;
        dir = dir.normalize();
        if (host instanceof ServerPlayer p) {
            // Lock camera toward movement direction
            float yaw = (float) (Mth.atan2(dir.z, dir.x) * (180.0 / Math.PI)) - 90f;
            p.setYRot(yaw);
            p.setYHeadRot(yaw);
            p.setYBodyRot(yaw);
            // Apply movement
            Vec3 dm = p.getDeltaMovement();
            p.setDeltaMovement(dir.x * MOVE_SPEED, dm.y, dir.z * MOVE_SPEED);
            p.hurtMarked = true;

        } else if (host instanceof Mob mob) {
            Vec3 goal = host.position().add(dir.scale(8));
            mob.getNavigation().moveTo(goal.x, goal.y, goal.z, 1.3);
        }
    }
    private static boolean despair(LivingEntity host, LivingEntity caster, CompoundTag seed, long now) {
        long start = seed.getLong("startAt"), end = seed.getLong("endAt");
        float progress = (float) (now - start) / Math.max(1, end - start);
        if (progress < DESPAIR_GIVE_UP_AT || seed.getBoolean("gaveUp")) return false;
        seed.putBoolean("gaveUp", true);
        AbilityUtil.sealAllTargetAbilities(caster != null ? caster : host, host, DESPAIR_LOCK_ID, (int) (end - now));
        return true;
    }
    private static void endSeed(LivingEntity host, CompoundTag seed) {
        if (seed.getBoolean("gaveUp") && BeyonderData.isBeyonder(host)) {
            host.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT).enableAbilityUsage(DESPAIR_LOCK_ID);
            if (seed.getInt("desire") == Desire.ANGER.ordinal()) setAngry(host, false);
        }
    }
    // Growth from hits (anger) and casts (despair)
    @SubscribeEvent(priority = EventPriority.LOW, receiveCanceled = true)
    public static void onHit(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof LivingEntity attacker) || event.getSource().getDirectEntity() != event.getSource().getEntity()) return;
        growBy(attacker, Desire.ANGER, ANGER_GROWTH_PER_HIT);
    }
    @SubscribeEvent
    public static void onAbilityUsed(AbilityUsedEvent event) {growBy(event.getEntity(), Desire.DESPAIR, DESPAIR_GROWTH_PER_ABILITY);}
    private static void growBy(LivingEntity host, Desire desire, float amount) {
        if (host == null || !(host.level() instanceof ServerLevel level)) return;
        MinecraftServer server = level.getServer();
        UUID identity = MaliceSeedAbility.getMaliceIdentity(host);
        if (identity == null) return;
        DefilingSeedData data = DefilingSeedData.get(server);
        CompoundTag seeds = data.getSeeds(identity);
        if (seeds == null || seeds.isEmpty()) return;
        boolean changed = false;
        for (String key : new ArrayList<>(seeds.getAllKeys())) {
            CompoundTag seed = seeds.getCompound(key);
            if (seed.getBoolean("sprouted")) continue;
            if (seed.getInt("desire") != desire.ordinal()) continue;
            addGrowth(host, seed, amount);
            seeds.put(key, seed);
            changed = true;
        }
        if (changed) data.setSeeds(identity, seeds);
    }
    private static void setAngry(LivingEntity host, boolean angry) {
        UUID id = host.getUUID();
        if (angry) {
            AbilityUtil.ignoreAllies.put(id, true);   // true = not cleared after each skill use
            angerIgnoring.add(id);
        }
        else if (angerIgnoring.remove(id)) {AbilityUtil.ignoreAllies.remove(id);}
    }
    // Purification
    @SubscribeEvent
    public static void onPurificationUsed(AbilityUsedEvent event) {
        ArrayList<String> flags = event.getInteractionFlags();
        if (flags == null || !flags.contains("purification")) return;
        LivingEntity purifier = event.getEntity();
        if (!(purifier.level() instanceof ServerLevel level)) return;
        MinecraftServer server = level.getServer();
        int purifierSeq = BeyonderData.isBeyonder(purifier) ? BeyonderData.getSequence(purifier) : 10;
        int leniency = BeyonderData.isBeyonder(purifier) && MaliceSeedAbility.PURIFICATION_PATHWAYS.contains(BeyonderData.getPathway(purifier)) ? 1 : 0;
        DefilingSeedData data = DefilingSeedData.get(server);
        Set<UUID> processed = new HashSet<>();
        for (LivingEntity host : level.getEntitiesOfClass(LivingEntity.class, purifier.getBoundingBox().inflate(event.getInteractionRadius()))) {
            UUID identity = MaliceSeedAbility.getMaliceIdentity(host);
            if (!processed.add(identity)) continue;
            CompoundTag seeds = data.getSeeds(identity);
            if (seeds.isEmpty()) continue;
            for (String key : new ArrayList<>(seeds.getAllKeys())) {
                CompoundTag seed = seeds.getCompound(key);
                int diff = purifierSeq - seed.getInt("casterSeq");
                if (diff <= leniency) {endSeed(host, seed); seeds.remove(key);}
                else if (diff == leniency + 1 && !seed.getBoolean("sprouted")) {seed.putFloat("growth", seed.getFloat("growth") * 0.5f); seeds.put(key, seed);}
            }
            data.setSeeds(identity, seeds);
        }
    }
    // Outline hook, called from MaliceSeedAbility.canObserverSeeSeed
    public static boolean canObserverSeeSeed(LivingEntity observer, LivingEntity host) {
        MinecraftServer server = host.getServer();
        if (server == null || observer == host || host.hasEffect(ModEffects.CONCEALMENT)) return false;
        CompoundTag seeds = DefilingSeedData.get(server).getSeeds(MaliceSeedAbility.getMaliceIdentity(host));
        if (seeds.isEmpty()) return false;
        boolean isBeyonder = BeyonderData.isBeyonder(observer);
        int observerSeq = isBeyonder ? BeyonderData.getSequence(observer) : 10;
        int leniency = isBeyonder && MaliceSeedAbility.SEED_SIGHT_PATHWAYS.contains(BeyonderData.getPathway(observer)) ? 1 : 0;
        for (String key : seeds.getAllKeys()) if (observerSeq <= seeds.getCompound(key).getInt("casterSeq") + leniency) return true;
        return false;
    }
    // Lifecycle and helpers
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        sprouted.clear();
        DefilingSeedData data = DefilingSeedData.get(event.getServer());
        for (UUID identity : data.identities()) {
            CompoundTag seeds = data.getSeeds(identity);
            for (String key : seeds.getAllKeys()) if (seeds.getCompound(key).getBoolean("sprouted")) sprouted.add(identity);
        }
    }
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {sprouted.clear(); tickCounter = 0;}
    private static UUID parse(String key) {try {return UUID.fromString(key);} catch (IllegalArgumentException e) {return null;}}
    private static void bar(LivingEntity e, String key) {AbilityUtil.sendActionBar(e, Component.translatable(key).withColor(RED));}
    private static LivingEntity find(MinecraftServer server, UUID uuid) {
        if (uuid == null) return null;
        for (ServerLevel l : server.getAllLevels()) if (l.getEntity(uuid) instanceof LivingEntity living) return living;
        return null;
    }
    private static void forceHostile(LivingEntity host, LivingEntity target) {
        if (host instanceof BeyonderNPCEntity npc) {
            if (!npc.isHostile()) npc.setHostile(true);
            npc.setTarget(target);
        } else if (host instanceof Mob m && m.getTarget() != target) m.setTarget(target);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 25)) return -1;
        return NPCAI.chance(entity, 0.65f) ? npcFirst(entity, 0) : npcFirst(entity, 1, 0);
    }
}