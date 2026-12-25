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
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MercuryRebootAbility extends ToggleAbility {
    private static final String SEAL = "mercury_reboot";
    private static final Map<UUID, Long> reincarnated = new HashMap<>();
    private static final Map<UUID, Long> cooling = new HashMap<>();
    private static final Map<UUID, Set<String>> sealed = new HashMap<>();
    private static final Set<UUID> armed = new HashSet<>();

    public MercuryRebootAbility(String id) {
        super(id);
        canBeShared = false;
        canBeUsedByNPC = false;
        canBeShared = false;
        cannotBeStolen = true;
        canBeReplicated = false;
        canBeCopied = false;
        canBeImitated = false;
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
        armed.add(entity.getUUID());
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        armed.remove(entity.getUUID());
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel server)) return;
        if (!(LOTMCraft.abilityHandler.getById("mercury_reboot_ability") instanceof MercuryRebootAbility ability)) return;
        if (!armed.contains(player.getUUID()) || !ability.isActiveForEntity(player)) return;
        if (player.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT).isSpecificAbilityDisabled(ability.getId())) return;
        long now = server.getGameTime();
        if (now < cooling.getOrDefault(player.getUUID(), 0L)) return;
        armed.remove(player.getUUID());
        event.setCanceled(true);
        flee(player);
        player.setHealth(Math.max(1f, player.getMaxHealth() / 10f));
        player.getData(ModAttachments.SANITY_COMPONENT).setSanityAndSync(1f, player);
        player.removeEffect(ModEffects.LOOSING_CONTROL);
        player.addEffect(new MobEffectInstance(ModEffects.CONCEALMENT, 20 * 60 * 3, 8, false, false, true));
        AbilityUtil.setTargetLuck(player, player, 0);
        reincarnated.put(player.getUUID(), now);
        int minutes = BeyonderData.getSequence(player) <= 0 ? 30 : 20;
        cooling.put(player.getUUID(), now + 20L * 60 * minutes);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.mercury_reboot.fled").withColor(0xFFc0f6fc));
        if (player.level() instanceof ServerLevel current) ability.cancel(current, player);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide || player.tickCount % 20 != 0) return;
        advance(player);
    }

    public static void lift(ServerPlayer player) {
        sealed.remove(player.getUUID());
        reincarnated.remove(player.getUUID());
    }

    private static void advance(ServerPlayer player) {
        Long start = reincarnated.get(player.getUUID());
        if (start == null) return;
        int steps = (int) ((player.serverLevel().getGameTime() - start) / (20L * 60 * 10));
        int ceiling = 3 - steps;
        DisabledAbilitiesComponent component = player.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT);
        Set<String> current = sealed.computeIfAbsent(player.getUUID(), key -> new HashSet<>());
        if (ceiling <= BeyonderData.getSequence(player)) {
            for (String id : current) component.enableSpecificAbility(id, SEAL);
            sealed.remove(player.getUUID());
            reincarnated.remove(player.getUUID());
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
        if (current.contains("mercury_reboot_ability")
                && LOTMCraft.abilityHandler.getById("mercury_reboot_ability") instanceof MercuryRebootAbility reboot
                && reboot.isActiveForEntity(player)) {
            reboot.cancel(player.serverLevel(), player);
        }
    }

    private static boolean flee(ServerPlayer player) {
        ServerLevel level = player.server.getLevel(Level.OVERWORLD);
        if (level == null) return false;
        var border = level.getWorldBorder();
        double minX = border.getMinX() + 1;
        double maxX = border.getMaxX() - 1;
        double minZ = border.getMinZ() + 1;
        double maxZ = border.getMaxZ() - 1;
        if (maxX <= minX || maxZ <= minZ) return false;
        var random = level.random;
        int floor = level.getMinBuildHeight() + 2;
        for (int attempt = 0; attempt < 48; attempt++) {
            int x = Mth.floor(Mth.lerp(random.nextDouble(), minX, maxX));
            int z = Mth.floor(Mth.lerp(random.nextDouble(), minZ, maxZ));
            level.getChunk(x >> 4, z >> 4);
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            for (int y = top; y >= floor; y--) {
                BlockPos feet = new BlockPos(x, y, z);
                if (!level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()) continue;
                if (level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty()) continue;
                double px = feet.getX() + 0.5;
                double py = feet.getY();
                double pz = feet.getZ() + 0.5;
                player.getInventory().dropAll();
                player.fallDistance = 0;
                if (player.serverLevel() != level) {
                    player.teleportTo(level, px, py, pz, Set.of(), player.getYRot(), player.getXRot());
                }
                player.connection.teleport(px, py, pz, player.getYRot(), player.getXRot());
                return true;
            }
        }
        return false;
    }
}
