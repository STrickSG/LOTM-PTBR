package de.jakob.lotm.beyonders.abilities.abyss.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.BlockExpiryData;
import de.jakob.lotm.beyonders.abilities.abyss.AbyssSeeds.ColdBloodedSeedAbility;
import de.jakob.lotm.beyonders.abilities.abyss.AbyssSeeds.DefilingSeedAbility;
import de.jakob.lotm.beyonders.abilities.abyss.AbyssSeeds.MaliceSeedAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.dimension.abyss.Flith.ModFilth;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class HeartOfTheAbyssAbility extends PassiveAbility {

    private static final String ID = "heart_of_the_abyss_ability";
    private static final double AURA_RADIUS = 5;
    private static final float AURA_PULSE_CHANCE = 0.15f;   // per second, per nearby entity (then the seed's own infection roll applies)
    private static final double GAZE_RANGE = 24;
    private static final double GAZE_DOT = 0.985;           // how directly they must look at you
    private static final int GAZE_TICKS_REQUIRED = 20 * 20;      // one second of staring
    private static final int FILTH_RADIUS = 4;
    private static final int FILTH_DEPTH = 1;   // how far below the feet it looks for the surface
    private static final int FILTH_LAYERS = 1;  // how many liquid blocks deep get solidified
    private static final int FILTH_SOLID_TICKS = 20 * 3;

    private enum SeedType {MALICE, DEFILING, COLDBLOODED}
    private static final Map<UUID, Integer> gazeTicks = new ConcurrentHashMap<>();

    private static final int MIN_NAME_MATCH = 5;
    private static final String ABYSS_WORD = "abyss";

    public HeartOfTheAbyssAbility(String id) {super(id);}
    @Override
    public Map<String, Integer> getRequirements() {return new HashMap<>(Map.of("abyss", 0));}

    private static boolean hasHeart(LivingEntity e) {
        PassiveAbility ability = PassiveAbilityHandler.getById(ID);
        return ability != null && ability.shouldApplyTo(e);
    }

    // Tick
    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (entity.tickCount % 5 == 0 && !isInFilth(serverLevel, entity)) solidifyFilth(serverLevel, entity);
        if (entity.tickCount % 10 == 0) gaze(serverLevel, entity);
        if (entity.tickCount % 20 == 0) aura(serverLevel, entity);
    }

    // 1. Seeds
    /**
     * Plants one of the three seed types. Defiling and coldblooded aren't added yet, so for now it's always malice.
     */
    private static void infect(ServerLevel level, LivingEntity carrier, LivingEntity target) {
        if (AllyUtil.areAllies(carrier, target)) return;
        List<SeedType> types = new ArrayList<>(List.of(SeedType.values()));
        Collections.shuffle(types);
        for (SeedType type : types) if (plant(type, level, carrier, target)) return;
    }
    private static boolean plant(SeedType type, ServerLevel level, LivingEntity carrier, LivingEntity target) {
        return switch (type) {
            case MALICE -> MaliceSeedAbility.plantFromPassive(level, carrier, target);
            case DEFILING -> DefilingSeedAbility.plantFromPassive(level, carrier, target);
            case COLDBLOODED -> ColdBloodedSeedAbility.plantFromPassive(level, carrier, target);
        };
    }
    /** Anyone near you. */
    private static void aura(ServerLevel level, LivingEntity carrier) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, carrier.getBoundingBox().inflate(AURA_RADIUS),
                x -> x != carrier && x.isAlive() && x.distanceTo(carrier) <= AURA_RADIUS)) {
            if (level.random.nextFloat() < AURA_PULSE_CHANCE) infect(level, carrier, e);
        }
    }
    /** Gaze: a player who stares at you for a 10 sec is guaranteed to be infected. */
    private static void gaze(ServerLevel level, LivingEntity carrier) {
        for (Player p : level.getEntitiesOfClass(Player.class, carrier.getBoundingBox().inflate(GAZE_RANGE), x -> x != carrier && x.isAlive() && !x.isSpectator())) {
            Vec3 toCarrier = carrier.getEyePosition().subtract(p.getEyePosition()).normalize();
            boolean staring = p.getLookAngle().dot(toCarrier) > GAZE_DOT && p.hasLineOfSight(carrier);
            if (!staring) {gazeTicks.remove(p.getUUID()); continue;}
            int t = gazeTicks.merge(p.getUUID(), 10, Integer::sum);
            if (t >= GAZE_TICKS_REQUIRED) {
                gazeTicks.remove(p.getUUID());
                infect(level, carrier, p);
            }
        }
    }
    @SubscribeEvent(receiveCanceled = true)
    public static void onTouchedByHit(LivingIncomingDamageEvent event) {
        LivingEntity carrier = event.getEntity();
        if (!(carrier.level() instanceof ServerLevel level)) return;
        DamageSource source = event.getSource();
        if (!(source.getDirectEntity() instanceof LivingEntity attacker) || source.getDirectEntity() != source.getEntity()) return; // melee only, not projectiles
        if (!hasHeart(carrier)) return;
        infect(level, carrier, attacker);
    }
    @SubscribeEvent
    public static void onTouchedByInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof LivingEntity carrier) || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (!hasHeart(carrier)) return;
        infect(player.serverLevel(), carrier, player);
    }
    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer speaker = event.getPlayer();
        String message = event.getRawText().toLowerCase(Locale.ROOT);
        boolean saidAbyss = message.contains(ABYSS_WORD);
        speaker.server.execute(() -> {
            for (ServerPlayer carrier : speaker.server.getPlayerList().getPlayers()) {
                if (carrier == speaker || !hasHeart(carrier)) continue;
                boolean named = saidAbyss;
                if (!named) for (String name : trueNames(carrier)) if (mentions(message, name)) {named = true; break;}
                if (named) infect(speaker.serverLevel(), carrier, speaker);
            }
        });
    }
    private static boolean mentions(String message, String name) {
        String n = name.toLowerCase(Locale.ROOT).trim();
        if (n.isEmpty()) return false;
        if (n.length() <= MIN_NAME_MATCH) return message.contains(n); // short names must match in full
        for (int i = 0; i + MIN_NAME_MATCH <= n.length(); i++) {
            if (message.contains(n.substring(i, i + MIN_NAME_MATCH))) return true;
        }
        return false;
    }
    private static List<String> trueNames(ServerPlayer carrier) {
        return List.of(carrier.getName().getString());
    }

    // 2. Corruption immunity(wait for corruption)
    public static boolean isImmuneToCorruption(LivingEntity e) {return hasHeart(e);}
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onCorruptionDamage(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(ModDamageTypes.CORRUPTION)) return;
        if (isImmuneToCorruption(event.getEntity())) event.setCanceled(true);
    }
    // 3. Liquid filth turns solid underfoot, like frost walker
    private static void solidifyFilth(ServerLevel level, LivingEntity entity) {
        BlockPos c = entity.blockPosition();
        BlockExpiryData expiry = BlockExpiryData.get(level);
        Block filthBlock = ModBlocks.BLOCK_OF_FILTH.get();
        BlockState filth = filthBlock.defaultBlockState();
        for (int dx = -FILTH_RADIUS; dx <= FILTH_RADIUS; dx++) {
            for (int dz = -FILTH_RADIUS; dz <= FILTH_RADIUS; dz++) {
                if (dx * dx + dz * dz > FILTH_RADIUS * FILTH_RADIUS) continue;
                int solid = 0;
                for (int dy = 0; dy >= -(FILTH_DEPTH + FILTH_LAYERS) && solid < FILTH_LAYERS; dy--) {
                    BlockPos p = c.offset(dx, dy, dz);
                    if (expiry.extend(level, p, FILTH_SOLID_TICKS, HeartOfTheAbyssAbility::isFilthLiquidState)) {solid++; continue;}
                    BlockState state = level.getBlockState(p);
                    if (!isFilthLiquid(level, p)) {
                        if (state.isAir()) continue;   // still above the surface
                        break;
                    }
                    BlockState above = level.getBlockState(p.above());
                    if (!above.isAir() && !above.is(filthBlock)) break;
                    if (level.setBlock(p, filth, Block.UPDATE_ALL)) {
                        expiry.schedule(level, p.immutable(), FILTH_SOLID_TICKS, state);
                        solid++;
                    }
                }
            }
        }
    }
    private static boolean isFilthLiquid(ServerLevel level, BlockPos p) {
        FluidState fluid = level.getBlockState(p).getFluidState();
        return fluid.getFluidType() == ModFilth.LIQUID_FILTH_TYPE.get();
    }
    private static boolean isInFilth(ServerLevel level, LivingEntity entity) {
        double[] heights = {0.05, entity.getBbHeight() * 0.5, entity.getBbHeight() - 0.05};
        for (double h : heights) {
            BlockPos p = BlockPos.containing(entity.getX(), entity.getY() + h, entity.getZ());
            if (isFilthLiquid(level, p) || level.getBlockState(p).is(ModBlocks.BLOCK_OF_FILTH.get())) return true;
        }
        return false;
    }
    private static boolean isFilthLiquidState(BlockState original) {
        return original.getFluidState().getFluidType() == ModFilth.LIQUID_FILTH_TYPE.get();
    }
}