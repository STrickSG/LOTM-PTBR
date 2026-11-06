package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.DisabledAbilitiesComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MercuryRebootAbility extends ToggleAbility {
    private static final String SEAL = "mercury_reboot";
    private static final Map<UUID, Long> slipped = new HashMap<>();
    private static final Map<UUID, Long> cooling = new HashMap<>();
    private static final Map<UUID, Set<String>> sealed = new HashMap<>();

    public MercuryRebootAbility(String id) {
        super(id);
        canBeShared = false;
        canBeUsedByNPC = false;
        tickRate = 20;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected boolean shouldConsumeSpirituality(LivingEntity entity) {
        return false;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.mercury_reboot.armed").withColor(0xFFc0f6fc));
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel server)) return;
        long now = server.getGameTime();
        if (player.getHealth() >= player.getMaxHealth() / 10f) return;
        if (now < cooling.getOrDefault(player.getUUID(), 0L)) return;
        if (!flee(player)) return;
        player.getData(ModAttachments.SANITY_COMPONENT).setSanityAndSync(1f, player);
        player.removeEffect(ModEffects.LOOSING_CONTROL);
        player.addEffect(new MobEffectInstance(ModEffects.CONCEALMENT, 20 * 60 * 3, 8, false, false, true));
        slipped.put(player.getUUID(), now);
        int minutes = BeyonderData.getSequence(player) <= 0 ? 30 : 20;
        cooling.put(player.getUUID(), now + 20L * 60 * minutes);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.mercury_reboot.fled").withColor(0xFFc0f6fc));
        cancel(server, player);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide || player.tickCount % 20 != 0) return;
        advance(player);
    }

    public static void lift(ServerPlayer player) {
        sealed.remove(player.getUUID());
        slipped.remove(player.getUUID());
    }

    private static void advance(ServerPlayer player) {
        Long start = slipped.get(player.getUUID());
        if (start == null) return;
        int steps = (int) ((player.serverLevel().getGameTime() - start) / (20L * 60 * 10));
        int ceiling = 3 - steps;
        DisabledAbilitiesComponent component = player.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT);
        Set<String> current = sealed.computeIfAbsent(player.getUUID(), key -> new HashSet<>());
        if (ceiling <= BeyonderData.getSequence(player)) {
            for (String id : current) component.enableSpecificAbility(id, SEAL);
            sealed.remove(player.getUUID());
            slipped.remove(player.getUUID());
            return;
        }
        Set<String> desired = new HashSet<>();
        for (Ability ability : LOTMCraft.abilityHandler.getAllAbilitiesForEntity(player)) {
            if (ability.lowestSequenceUsable() < ceiling) desired.add(ability.getId());
        }
        for (String id : new HashSet<>(current)) {
            if (desired.contains(id)) continue;
            component.enableSpecificAbility(id, SEAL);
            current.remove(id);
        }
        for (String id : desired) {
            if (!current.add(id)) continue;
            component.disableSpecificAbility(id, SEAL);
        }
    }

    private static boolean flee(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        for (int attempt = 0; attempt < 32; attempt++) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2;
            int x = (int) Math.round(player.getX() + Math.cos(angle) * 1000);
            int z = (int) Math.round(player.getZ() + Math.sin(angle) * 1000);
            BlockPos spot = landing(level, x, z);
            if (spot == null) continue;
            player.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
            player.resetFallDistance();
            return true;
        }
        return false;
    }

    private static BlockPos landing(ServerLevel level, int x, int z) {
        if (!level.getWorldBorder().isWithinBounds(new BlockPos(x, 64, z))) return null;
        level.getChunk(x >> 4, z >> 4);
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        int floor = level.getMinBuildHeight() + 1;
        for (int y = top; y >= floor && top - y < 6; y--) {
            BlockPos feet = new BlockPos(x, y, z);
            BlockState ground = level.getBlockState(feet.below());
            if (!ground.blocksMotion() || ground.is(Blocks.LAVA) || ground.is(Blocks.MAGMA_BLOCK) || ground.is(Blocks.CACTUS) || !ground.getFluidState().isEmpty()) continue;
            if (!space(level, feet) || !space(level, feet.above())) continue;
            return feet;
        }
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        BlockPos above = new BlockPos(x, surface, z);
        if (space(level, above) && space(level, above.above())) return above;
        return null;
    }

    private static boolean space(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || (state.canBeReplaced() && state.getFluidState().isEmpty());
    }
}
