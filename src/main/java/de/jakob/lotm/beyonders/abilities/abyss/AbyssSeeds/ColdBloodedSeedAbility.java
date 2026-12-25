package de.jakob.lotm.beyonders.abilities.abyss.AbyssSeeds;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.abyss.DivineKingdomAbyssAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class ColdBloodedSeedAbility extends Ability {
    private static final int IMMUNE_ABYSS_SEQUENCE = 8;
    private static final int SCAN_INTERVAL_TICKS = 20;
    private static final int KILLS_PLAYERS = 1;
    private static final int KILLS_BEYONDER_NPCS = 5;
    private static final int KILLS_PEACEFUL_MOBS = 25;
    private static final float DEPRAVITY_SANITY_DAMAGE = 0.20f;
    private static final int RED = 0xFFa3070c;
    private static final DustParticleOptions COLD_DUST = new DustParticleOptions(new Vector3f(0.1f, 0f, 0.25f), 2f);
    private static int scanCounter = 0;
    public ColdBloodedSeedAbility(String id) {
        super(id, 3);
        optimalDistance = 12.0f;
        canBeCopied = false;
        canBeReplicated = true;
        canBeUsedInArtifact = true;
        cannotBeStolen = true;
        canBeShared = false;
        hasDynamicCooldown = true;
        canBeImitated = false;
        dynamicCooldown = new LinkedList<>(List.of(60,80,100));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2250f,2000f, 1750f));
    }
    @Override
    public Map<String, Integer> getRequirements() {return new HashMap<>(Map.of("abyss", 2));}
    @Override
    protected float getSpiritualityCost() {return 1750;}
    // Planting (same checks and infection chance as the malice seed)
    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 25, 2.5f);
        if (target == null || target == entity) {bar(entity, "ability.lotmcraft.malice_seed.no_target"); return;}
        if (BeyonderData.isBeyonder(target) && "sun".equals(BeyonderData.getPathway(target)) && BeyonderData.getSequence(target) <= 4) {bar(entity, "ability.lotmcraft.malice_seed.sun"); return;}
        if (isAlreadyColdBlooded(target)) {bar(entity, "ability.lotmcraft.malice_seed.no_target"); return;}
        if (AbilityUtil.isTargetSignificantlyStronger(entity, target)) {
            entity.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, 20 * 5, 3));
            entity.hurt(entity.damageSources().generic(), 10);
            bar(entity, "ability.lotmcraft.malice_seed.backlash");
            return;
        }
        int casterSeq = AbilityUtil.getSeqWithArt(entity, this);
        if (!plant(serverLevel, entity, target, casterSeq)) bar(entity, "ability.lotmcraft.malice_seed.no_purchase");
    }
    public static boolean plantFromPassive(ServerLevel level, LivingEntity caster, LivingEntity target) {
        if (target == caster || !target.isAlive()) return false;
        if (BeyonderData.isBeyonder(target) && "sun".equals(BeyonderData.getPathway(target)) && BeyonderData.getSequence(target) <= 4) return false;
        if (isAlreadyColdBlooded(target)) return false;
        return plant(level, caster, target, BeyonderData.getSequence(caster));
    }
    private static boolean plant(ServerLevel level, LivingEntity caster, LivingEntity target, int casterSeq) {
        int targetSeq = BeyonderData.isBeyonder(target) ? BeyonderData.getSequence(target) : 10;
        if (level.random.nextFloat() >= MaliceSeedAbility.getInfectionChance(casterSeq, targetSeq, target)) return false;
        MinecraftServer server = level.getServer();
        UUID identity = MaliceSeedAbility.getMaliceIdentity(target);
        if (identity.equals(MaliceSeedAbility.getMaliceIdentity(caster))) return false;
        ColdBloodedSeedData data = ColdBloodedSeedData.get(server);
        CompoundTag seeds = data.getSeeds(identity);
        String casterKey = caster.getUUID().toString();
        if (seeds.contains(casterKey)) return false;   // one per caster per target
        CompoundTag seed = new CompoundTag();
        seed.putInt("casterSeq", casterSeq);
        seed.putInt("players", 0);
        seed.putInt("npcs", 0);
        seed.putInt("mobs", 0);
        seeds.put(casterKey, seed);
        data.setSeeds(identity, seeds);
        ParticleUtil.spawnParticles(level, COLD_DUST, target.getEyePosition(), 40, .75, 0);
        return true;
    }
    private static void bar(LivingEntity e, String key) {AbilityUtil.sendActionBar(e, Component.translatable(key).withColor(RED));}
    // Sanity cap
    private static float sanityCap(int casterSeq, int targetSeq) {
        return Math.clamp((100f - (15f - 5f * (casterSeq - targetSeq))) / 100f, 0f, 1f);
    }
    // Tick: expiry, purification, sanity cap
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (++scanCounter < SCAN_INTERVAL_TICKS) return;
        scanCounter = 0;
        MinecraftServer server = event.getServer();
        ColdBloodedSeedData data = ColdBloodedSeedData.get(server);
        for (UUID identity : data.identities()) {
            LivingEntity host = find(server, identity);
            if (host == null || !host.isAlive() || !(host.level() instanceof ServerLevel level)) continue;
            if (isAlreadyColdBlooded(host)) {data.setSeeds(identity, new CompoundTag()); continue;}
            CompoundTag seeds = data.getSeeds(identity);
            Location loc = new Location(host.position(), level);
            boolean changed = false;
            int targetSeq = BeyonderData.isBeyonder(host) ? BeyonderData.getSequence(host) : 10;
            float cap = 1f;
            for (String key : new ArrayList<>(seeds.getAllKeys())) {
                CompoundTag seed = seeds.getCompound(key);
                int casterSeq = seed.getInt("casterSeq");
                if (InteractionHandler.isInteractionPossible(loc, "purification", casterSeq)) {
                    seeds.remove(key);
                    changed = true;
                    continue;
                }
                cap = Math.min(cap, sanityCap(casterSeq, targetSeq));
            }
            if (changed) data.setSeeds(identity, seeds);
            if (seeds.isEmpty()) continue;
            SanityComponent sanity = host.getData(ModAttachments.SANITY_COMPONENT);
            if (sanity.getSanity() > cap) sanity.setSanityAndSync(cap, host);
        }
    }

    // Kills
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onKill(LivingDeathEvent event) {
        if (event.isCanceled()) return;
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity killer) || killer == victim) return;
        MinecraftServer server = level.getServer();
        UUID identity = MaliceSeedAbility.getMaliceIdentity(killer);
        ColdBloodedSeedData data = ColdBloodedSeedData.get(server);
        CompoundTag seeds = data.getSeeds(identity);
        if (seeds.isEmpty()) return;
        String counter;
        if (victim instanceof ServerPlayer) counter = "players";
        else if (victim instanceof BeyonderNPCEntity || BeyonderData.isBeyonder(victim)) counter = "npcs";
        else if (victim instanceof Mob && !(victim instanceof Enemy)) counter = "mobs";
        else return;
        boolean depraved = false;
        for (String key : seeds.getAllKeys()) {
            CompoundTag seed = seeds.getCompound(key);
            seed.putInt(counter, seed.getInt(counter) + 1);
            if (seed.getInt("players") >= KILLS_PLAYERS || seed.getInt("npcs") >= KILLS_BEYONDER_NPCS || seed.getInt("mobs") >= KILLS_PEACEFUL_MOBS) depraved = true;
        }
        if (!depraved) {data.setSeeds(identity, seeds); return;}
        // Fell into depravity: the seed is spent, sanity takes a hit, and they are cast into the abyss
        data.setSeeds(identity, new CompoundTag());
        LivingEntity host = find(server, identity);
        if (host == null || !host.isAlive()) return;
        host.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSync(-DEPRAVITY_SANITY_DAMAGE, host);
        if (!host.level().dimension().equals(ModDimensions.ABYSS_DIMENSION_KEY)) DivineKingdomAbyssAbility.sendToAbyss(server, host);
        if (host instanceof ServerPlayer p) AbilityUtil.sendActionBar(p, Component.translatable("ability.lotmcraft.cold_blooded_seed.depraved").withColor(RED));
    }
    @SubscribeEvent
    public static void onHostDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        MinecraftServer server = level.getServer();
        UUID identity = MaliceSeedAbility.getMaliceIdentity(victim);
        ColdBloodedSeedData data = ColdBloodedSeedData.get(server);
        CompoundTag seeds = data.getSeeds(identity);
        if (seeds.isEmpty()) return;
        data.setSeeds(identity, new CompoundTag());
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
        ColdBloodedSeedData data = ColdBloodedSeedData.get(server);
        Set<UUID> processed = new HashSet<>();
        for (LivingEntity host : level.getEntitiesOfClass(LivingEntity.class, purifier.getBoundingBox().inflate(event.getInteractionRadius()))) {
            UUID identity = MaliceSeedAbility.getMaliceIdentity(host);
            if (!processed.add(identity)) continue;
            CompoundTag seeds = data.getSeeds(identity);
            if (seeds.isEmpty()) continue;
            for (String key : new ArrayList<>(seeds.getAllKeys())) {
                int diff = purifierSeq - seeds.getCompound(key).getInt("casterSeq");
                if (diff <= leniency) seeds.remove(key);
            }
            data.setSeeds(identity, seeds);
        }
    }
    // Outline hook, called from MaliceSeedAbility.canObserverSeeSeed
    public static boolean canObserverSeeSeed(LivingEntity observer, LivingEntity host) {
        MinecraftServer server = host.getServer();
        if (server == null || observer == host || host.hasEffect(ModEffects.CONCEALMENT)) return false;
        CompoundTag seeds = ColdBloodedSeedData.get(server).getSeeds(MaliceSeedAbility.getMaliceIdentity(host));
        if (seeds.isEmpty()) return false;
        boolean isBeyonder = BeyonderData.isBeyonder(observer);
        int observerSeq = isBeyonder ? BeyonderData.getSequence(observer) : 10;
        int leniency = isBeyonder && MaliceSeedAbility.SEED_SIGHT_PATHWAYS.contains(BeyonderData.getPathway(observer)) ? 1 : 0;
        for (String key : seeds.getAllKeys()) if (observerSeq <= seeds.getCompound(key).getInt("casterSeq") + leniency) return true;
        return false;
    }
    public static boolean hasSeed(LivingEntity host) {
        MinecraftServer server = host.getServer();
        return server != null && !ColdBloodedSeedData.get(server).getSeeds(MaliceSeedAbility.getMaliceIdentity(host)).isEmpty();
    }
    private static LivingEntity find(MinecraftServer server, UUID uuid) {
        for (ServerLevel l : server.getAllLevels()) if (l.getEntity(uuid) instanceof LivingEntity living) return living;
        return null;
    }
    public static boolean isAlreadyColdBlooded(LivingEntity e) {
        return BeyonderData.isBeyonder(e) && "abyss".equals(BeyonderData.getPathway(e)) && BeyonderData.getSequence(e) <= IMMUNE_ABYSS_SEQUENCE;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 25);
    }
}
