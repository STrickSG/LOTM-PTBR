package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class RevelationOfFateAbility extends ToggleAbility {
    private static final String MARK = "lotm_revelation";
    private static final DustParticleOptions MERCURY = new DustParticleOptions(new Vector3f(0.75f, 0.8f, 0.84f), 1.2f);
    private static final Map<UUID, Set<BlockPos>> blocks = new HashMap<>();
    private static final Map<UUID, Long> nextScan = new HashMap<>();
    private static final Map<UUID, Long> nextNotice = new HashMap<>();

    public RevelationOfFateAbility(String id) {
        super(id);
        canBeShared = false;
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeUsedByNPC = false;
        cannotBeStolen = true;
        canBeReplicated = false;
        canBeShared = false;
        canBeImitated = false;
        canBeUsedInArtifact = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 300;
    }

    public static void woven(ServerPlayer target) {
        if (!(target.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        Ability ability = LOTMCraft.abilityHandler.getById("revelation_of_fate_ability");
        if (!(ability instanceof RevelationOfFateAbility revelation)) return;
        if (FateAbility.fateHidden(target)) return;
        for (ServerPlayer player : level.players()) {
            if (player.distanceTo(target) > 48 || !revelation.isActiveForEntity(player)) continue;
            if (now < nextNotice.getOrDefault(player.getUUID(), 0L)) continue;
            nextNotice.put(player.getUUID(), now + 100);
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.revelation_of_fate.woven").withColor(0xFFc0f6fc));
        }
    }

    @Override
    public void start(Level level, LivingEntity entity) {
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        blocks.remove(entity.getUUID());
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer player)) return;
        long now = server.getGameTime();
        Set<BlockPos> marked = blocks.computeIfAbsent(player.getUUID(), id -> new HashSet<>());
        BlockPos feet = player.blockPosition();
        if (marked.remove(feet) || marked.remove(feet.below())) reward(player, 40, 20);
        if (player.tickCount % 40 == 0) refresh(server, player, marked);
        for (BlockPos pos : marked) {
            server.sendParticles(MERCURY, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 6, 0.25, 0.05, 0.25, 0);
        }
        if (now >= nextScan.getOrDefault(player.getUUID(), 0L)) {
            nextScan.put(player.getUUID(), now + 20 * 60 * 10);
            sense(server, player);
        }
        if (player.tickCount % 40 == 0) highlightMobs(server, player);
    }

    private static void refresh(ServerLevel level, ServerPlayer player, Set<BlockPos> marked) {
        marked.clear();
        Vec3 look = player.getLookAngle();
        Vec3 eye = player.getEyePosition();
        for (int i = 2; i <= 12; i += 2) {
            BlockPos pos = BlockPos.containing(eye.add(look.scale(i)));
            BlockPos ground = surface(level, pos);
            if (ground != null) marked.add(ground);
            if (marked.size() >= 8) break;
        }
    }

    private static BlockPos surface(ServerLevel level, BlockPos pos) {
        if (solid(level, pos)) return pos;
        for (int down = 1; down <= 6; down++) {
            BlockPos below = pos.below(down);
            if (solid(level, below)) return below;
        }
        return null;
    }

    private static boolean solid(ServerLevel level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static void highlightMobs(ServerLevel level, ServerPlayer player) {
        int count = 0;
        for (LivingEntity other : AbilityUtil.getNearbyEntities(player, level, player.position(), 24)) {
            if (other instanceof Player || count >= 4) continue;
            other.getPersistentData().putUUID(MARK, player.getUUID());
            other.addEffect(new MobEffectInstance(MobEffects.GLOWING, 50, 0, false, false, false));
            count++;
        }
    }

    private static void sense(ServerLevel level, ServerPlayer player) {
        int sequence = BeyonderData.getSequence(player);
        for (LivingEntity other : AbilityUtil.getNearbyEntities(player, level, player.position(), 500)) {
            if (!BeyonderData.isBeyonder(other) || FateAbility.fateHidden(other)) continue;
            int otherSequence = BeyonderData.getSequence(other);
            if (Math.abs(otherSequence - sequence) <= 2) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.revelation_of_fate.near")
.withColor(0xFFc0f6fc));
                return;
            }
        }
    }

    private static void reward(ServerPlayer player, int luck, int invulnerable) {
        AbilityUtil.addTargetLuck(player, player, luck);
        player.invulnerableTime = Math.max(player.invulnerableTime, invulnerable);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.revelation_of_fate.luck", luck).withColor(0xFFc0f6fc));
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        CompoundTag tag = dead.getPersistentData();
        if (!tag.hasUUID(MARK)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (!player.getUUID().equals(tag.getUUID(MARK))) return;
        Ability ability = LOTMCraft.abilityHandler.getById("revelation_of_fate_ability");
        if (!(ability instanceof RevelationOfFateAbility revelation) || !revelation.isActiveForEntity(player)) return;
        reward(player, 80, 40);
    }
}
