package de.jakob.lotm.beyonders.abilities.demoness;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.minecraft.world.entity.projectile.Projectile;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.common.PetrifyStacks;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.AddEntityTagPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class PetrificationAbility extends SelectableAbility {

    private static final int GAZE_TICKS = 20 * 15;
    private static final int TOUCH_TICKS = 20 * 20;
    private static final Map<UUID, Long> GAZING = new ConcurrentHashMap<>();
    private static final Map<UUID, TouchState> TOUCHING = new ConcurrentHashMap<>();

    private record TouchState(long until, int sequence) {
    }

    public PetrificationAbility(String id) {
        super(id, 20);
        optimalDistance = 12.0f;
        autoClear = false;
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(5, 8, 12, 18));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(8000f, 3500f, 2200f, 1500f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 3));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1500;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.petrification.gaze",
                "ability.lotmcraft.petrification.touch",
                "ability.lotmcraft.petrification.area"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case 0 -> gaze(serverLevel, entity);
            case 1 -> touch(serverLevel, entity);
            case 2 -> petrifyArea(serverLevel, entity);
        }
    }

    private void gaze(ServerLevel level, LivingEntity entity) {
        long now = level.getGameTime();
        Long until = GAZING.get(entity.getUUID());
        if (until != null && until > now) {
            GAZING.remove(entity.getUUID());
            DemonessUtil.msg(entity, "ability.lotmcraft.petrification.gaze_end");
            clearArtifactScaling(entity);
            return;
        }
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        GAZING.put(entity.getUUID(), now + GAZE_TICKS);
        level.playSound(null, entity.blockPosition(), SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 1f, 0.5f);
        DemonessUtil.msg(entity, "ability.lotmcraft.petrification.gaze_start", GAZE_TICKS / 20);
        ServerScheduler.scheduleForDuration(0, 5, GAZE_TICKS, () -> {
            Long active = GAZING.get(entity.getUUID());
            if (active == null || !entity.isAlive()) return;
            Vec3 eye = entity.getEyePosition();
            Vec3 side = new Vec3(-entity.getLookAngle().z, 0, entity.getLookAngle().x).normalize().scale(0.12);
            level.sendParticles(ParticleTypes.END_ROD, eye.x + side.x, eye.y, eye.z + side.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.END_ROD, eye.x - side.x, eye.y, eye.z - side.z, 1, 0, 0, 0, 0);
            LivingEntity target = AbilityUtil.getTargetEntity(entity, 40, 1.2f, true);
            if (target != null) PetrifyStacks.add(entity, target, sequence, 0.32f);
        }, () -> {
            GAZING.remove(entity.getUUID());
            clearArtifactScaling(entity);
        }, level, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level)));
    }

    private void touch(ServerLevel level, LivingEntity entity) {
        TOUCHING.put(entity.getUUID(), new TouchState(level.getGameTime() + TOUCH_TICKS, AbilityUtil.getSeqWithArt(entity, this)));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                entity.getX(), entity.getY() + 1, entity.getZ(), 20, 0.4, 0.5, 0.4, 0.05);
        level.playSound(null, entity.blockPosition(), SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1f, 0.6f);
        DemonessUtil.msg(entity, "ability.lotmcraft.petrification.touch_start", TOUCH_TICKS / 20);
        clearArtifactScaling(entity);
    }

    private void petrifyArea(ServerLevel level, LivingEntity entity) {
        Vec3 center = entity.position();
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        double maxRadius = 10 + (3 - Math.min(3, sequence)) * 4;
        double[] radius = {1};
        level.playSound(null, entity.blockPosition(), SoundEvents.DEEPSLATE_PLACE, SoundSource.PLAYERS, 1.5f, 0.5f);

        UUID[] task = new UUID[1];
        task[0] = ServerScheduler.scheduleForDuration(0, 5, 20 * 14, () -> {
            if (InteractionHandler.isInteractionPossible(new Location(center, level), "explosion", sequence)) {
                if (task[0] != null) ServerScheduler.cancel(task[0]);
                return;
            }
            radius[0] = Math.min(maxRadius, radius[0] + 0.45);
            if (griefing) {
                for (BlockPos pos : AbilityUtil.getBlocksInCircleOutline(level, center.subtract(0, 1, 0), radius[0])) {
                    if (level.getBlockState(pos).isAir() || level.getBlockState(pos).getDestroySpeed(level, pos) < 0 || level.getBlockState(pos).hasBlockEntity()) continue;
                    level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
                }
            }
            for (int i = 0; i < 10; i++) {
                double a = level.random.nextDouble() * Math.PI * 2;
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                        center.x + Math.cos(a) * radius[0], center.y + 0.1, center.z + Math.sin(a) * radius[0], 2, 0.2, 0.05, 0.2, 0.02);
            }
            for (Entity other : AbilityUtil.getAllNearbyEntities(entity, level, center, radius[0])) {
                if (other instanceof LivingEntity living) PetrifyStacks.add(entity, living, sequence, 0.3f);
                else if (other instanceof Projectile projectile && projectile.getOwner() instanceof LivingEntity shooter
                        && AbilityUtil.isTargetSignificantlyStronger(sequence, BeyonderData.getSequence(shooter))) {
                    continue;
                }
                else if (!other.getTags().contains("petrified")) {
                    other.addTag("petrified");
                    PacketHandler.sendToAllPlayersInSameLevel(new AddEntityTagPacket("petrified", other.getId()), level);
                }
            }
        }, () -> clearArtifactScaling(entity), level, () -> AbilityUtil.getTimeInArea(entity, new Location(center, level)));
    }

    @SubscribeEvent
    public static void onMythicalGaze(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 5 != 0 || !DemonessUtil.isDemoness(player, 3) || !CharmAbility.mythical(player)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(player, 40, 1.2f, true);
        if (target != null) PetrifyStacks.add(player, target, BeyonderData.getSequence(player), 0.32f);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSwing(AttackEntityEvent event) {
        if (event.isCanceled() || !(event.getTarget() instanceof LivingEntity target)) return;
        TouchState state = TOUCHING.get(event.getEntity().getUUID());
        if (state == null) return;
        if (state.until < event.getEntity().level().getGameTime()) {
            TOUCHING.remove(event.getEntity().getUUID());
            return;
        }
        PetrifyStacks.add(event.getEntity(), target, state.sequence, 1.4f);
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity().hasEffect(ModEffects.PETRIFICATION)) event.setCanceled(true);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 30)) return -1;
        if (NPCAI.within(entity, 3)) return npcFirst(entity, 1, 0);
        return NPCAI.enemiesNear(entity, 10) >= 2 ? npcFirst(entity, 2, 0) : npcFirst(entity, 0);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return !NPCAI.targetHas(entity, ModEffects.PETRIFICATION) && super.shouldUseAbility(entity);
    }
}
