package de.jakob.lotm.beyonders.abilities.darkness.passives;

import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.beyonders.abilities.death.passives.AbsoluteDeathAbility;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.justiciar.LawAbility;
import de.jakob.lotm.beyonders.abilities.sun.justice.JusticeEnforcement;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.ReviveHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class DarknessRevivalAbility extends PassiveAbility {
    private static final DustParticleOptions dust = new DustParticleOptions(new Vector3f(20 / 255f, 0 / 255f, 40 / 255f), 2f);

    public DarknessRevivalAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("darkness", 1));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @SubscribeEvent
    public static void onDarknessDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !"darkness".equals(BeyonderData.getPathway(entity)) || BeyonderData.getSequence(entity) > 1) return;
        boolean dark = event.getSource().is(ModDamageTypes.DARKNESS) || event.getSource().is(ModDamageTypes.FORSAKEN_DARKNESS)
                || (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != entity && "darkness".equals(BeyonderData.getPathway(attacker)));
        if (dark) event.setAmount(event.getAmount() * 0.5f);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSeq0Damage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel serverLevel)) return;
        //if (LawAbility.SOLACE_KILLED.contains(entity.getUUID())) return; // I am super unsure about it
        if (JusticeEnforcement.inHalo(entity)) return;
        if (!"darkness".equals(BeyonderData.getPathway(entity)) || BeyonderData.getSequence(entity) != 0) return;
        var pos = entity.blockPosition();
        int block = serverLevel.getBrightness(LightLayer.BLOCK, pos);
        int sky = serverLevel.getBrightness(LightLayer.SKY, pos);
        if (serverLevel.isDay() && sky >= 7) return;
        if (block >= 7) return;
        float health = entity.getHealth();
        if (health - event.getAmount() >= 2) return;
        float allowed = health - 2;
        if (allowed <= 0f) {
            event.setCanceled(true);
            event.setAmount(0);
            if (health < 2) entity.setHealth(2);
            return;
        }
        event.setAmount(allowed);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();

        if (!(entity.level() instanceof ServerLevel serverLevel)) return;
        if (JusticeEnforcement.inHalo(entity)) return;

        boolean seq1 = "darkness".equals(BeyonderData.getPathway(entity)) && BeyonderData.getSequence(entity) == 1;
        // Sequence 1 revival
        if (seq1) {
            var sanity = entity.getData(ModAttachments.SANITY_COMPONENT);
            sanity.increaseSanityAndSync(-5f, entity);
            if (sanity.getSanity() < 0.10f) return;
            rise(serverLevel, entity, entity.getMaxHealth() / 2);
            return;
        }
        // Other sequences: require the passive ability.
        PassiveAbility revival = PassiveAbilityHandler.getById("darkness_revival_ability");
        if (revival == null || !revival.shouldApplyTo(entity)) return;
        rise(serverLevel, entity, entity.getMaxHealth());
    }

    private static boolean darkHere(ServerLevel level, LivingEntity entity) {
        BlockPos feet = entity.blockPosition();
        return level.getMaxLocalRawBrightness(feet) < 7 && level.getMaxLocalRawBrightness(feet.above()) < 7;
    }

    private static void rise(ServerLevel level, LivingEntity entity, float health) {
        boolean stay = BeyonderData.getSequence(entity) <= 1 && "darkness".equals(BeyonderData.getPathway(entity)) && darkHere(level, entity);
        BlockPos spot = stay ? null : darkSpot(level);
        ReviveHelper.ReviveOptions options = ReviveHelper.ReviveOptions.create()
                .blockedByAbsoluteDeath(true)
                .blockedBySolace(true)
                .health(health / entity.getMaxHealth())
                .resetFall(true)
                .onRevive(revived -> {ParticleUtil.spawnParticles(level, dust, revived.position().add(0, revived.getEyeHeight() / 2, 0), 40, .5, revived.getEyeHeight() / 2, .5, 0.1);});
        if (spot != null) options.teleportTo(level, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        ReviveHelper.revive(entity, options);
    }
    private static BlockPos darkSpot(ServerLevel level) {
        var border = level.getWorldBorder();
        double minX = border.getMinX() + 1;
        double maxX = border.getMaxX() - 1;
        double minZ = border.getMinZ() + 1;
        double maxZ = border.getMaxZ() - 1;
        if (maxX <= minX || maxZ <= minZ) return null;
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
                if (level.getMaxLocalRawBrightness(feet) >= 7) continue;
                return feet;
            }
        }
        return null;
    }
}
