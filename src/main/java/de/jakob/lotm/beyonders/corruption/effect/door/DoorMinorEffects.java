package de.jakob.lotm.beyonders.corruption.effect.door;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

//doors become excited in your presence. Trapdoors and regular doors regularly and rapidly open and close before returning to their default state, randomly producing loud annoying sounds.
// You can take small amounts of damage from being in a door when this happens.
public class DoorMinorEffects implements CorruptionEffectProvider {

    private static final int RADIUS = 8;
    private static final int MAX_BLOCKS = 24;
    private static final int BURST_TICKS = 20 * 6;
    private static final int TOGGLE_EVERY = 4;
    private static final int MIN_GAP = 20 * 30;
    private static final int MAX_GAP = 20 * 90;
    private static final float DOOR_DAMAGE = 1.0f;

    private static final SoundEvent[] NOISES = {
            SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundEvents.ANVIL_LAND, SoundEvents.VILLAGER_NO,
            SoundEvents.BELL_BLOCK, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR
    };
    private static final class Burst {
        final ServerLevel level;
        final long endsAt;
        final Map<BlockPos, Boolean> originals = new LinkedHashMap<>();
        long nextToggle;
        long nextHurt;
        Burst(ServerLevel level, long endsAt) { this.level = level; this.endsAt = endsAt; }
    }

    private static final Map<UUID, Burst> BURSTS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> NEXT_BURST = new ConcurrentHashMap<>();

    @Override public String getPathway() { return "door"; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        UUID id = player.getUUID();
        long now = player.level().getGameTime();
        Burst burst = BURSTS.get(id);
        if (burst != null) { runBurst(player, burst, now); return; }
        Long next = NEXT_BURST.get(id);
        if (next == null) { NEXT_BURST.put(id, now + gap(player)); return; }
        if (now < next) return;
        Burst fresh = scan(player, now);
        if (fresh.originals.isEmpty()) { NEXT_BURST.put(id, now + 20 * 10); return; }
        BURSTS.put(id, fresh);
    }
    private static Burst scan(ServerPlayer player, long now) {
        ServerLevel level = player.serverLevel();
        Burst b = new Burst(level, now + BURST_TICKS);
        BlockPos c = player.blockPosition();
        for (int dx = -RADIUS; dx <= RADIUS && b.originals.size() < MAX_BLOCKS; dx++)
            for (int dz = -RADIUS; dz <= RADIUS && b.originals.size() < MAX_BLOCKS; dz++)
                for (int dy = -3; dy <= 3 && b.originals.size() < MAX_BLOCKS; dy++) {
                    BlockPos p = c.offset(dx, dy, dz);
                    if (!level.isLoaded(p)) continue;
                    BlockState s = level.getBlockState(p);
                    if (s.getBlock() instanceof DoorBlock && s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
                        b.originals.put(p, s.getValue(DoorBlock.OPEN));
                    } else if (s.getBlock() instanceof TrapDoorBlock) {
                        b.originals.put(p, s.getValue(TrapDoorBlock.OPEN));
                    }
                }
        return b;
    }
    private static void runBurst(ServerPlayer player, Burst b, long now) {
        UUID id = player.getUUID();
        if (now >= b.endsAt) {
            restore(b);
            BURSTS.remove(id);
            NEXT_BURST.put(id, now + gap(player));
            return;
        }
        if (now < b.nextToggle) return;
        b.nextToggle = now + TOGGLE_EVERY;

        for (BlockPos p : b.originals.keySet()) {
            if (!b.level.isLoaded(p)) continue;
            BlockState s = b.level.getBlockState(p);
            if (isDoorLike(s)) setOpen(b.level, p, s, !isOpen(s));
        }
        if (player.getRandom().nextInt(3) == 0) {
            BlockPos at = b.originals.keySet().stream().skip(player.getRandom().nextInt(b.originals.size())).findFirst().orElse(player.blockPosition());
            b.level.playSound(null, at, NOISES[player.getRandom().nextInt(NOISES.length)], SoundSource.BLOCKS, 2.0f, 0.6f + player.getRandom().nextFloat() * 0.8f);
        }
        if (now >= b.nextHurt && inDoor(player, b)) {
            b.nextHurt = now + 20;
            player.hurt(player.damageSources().generic(), DOOR_DAMAGE);
        }
    }

    private static boolean inDoor(ServerPlayer player, Burst b) {
        BlockPos feet = player.blockPosition();
        for (BlockPos bp : new BlockPos[]{feet, feet.above()}) {
            if (b.originals.containsKey(bp) || b.originals.containsKey(bp.below())) return true;
        }
        return false;
    }
    private static void restore(Burst b) {
        b.originals.forEach((pos, original) -> {
            if (!b.level.isLoaded(pos)) return;
            BlockState s = b.level.getBlockState(pos);
            if (isDoorLike(s) && isOpen(s) != original) setOpen(b.level, pos, s, original);
        });
    }
    private static boolean isDoorLike(BlockState s) { return s.getBlock() instanceof DoorBlock || s.getBlock() instanceof TrapDoorBlock; }
    private static boolean isOpen(BlockState s) {
        if (s.getBlock() instanceof DoorBlock) return s.getValue(DoorBlock.OPEN);
        if (s.getBlock() instanceof TrapDoorBlock) return s.getValue(TrapDoorBlock.OPEN);
        return false;
    }

    private static void setOpen(ServerLevel level, BlockPos pos, BlockState s, boolean open) {
        if (s.getBlock() instanceof DoorBlock door) {
            door.setOpen(null, level, s, pos, open);
        } else if (s.getBlock() instanceof TrapDoorBlock) {
            level.setBlock(pos, s.setValue(TrapDoorBlock.OPEN, open), 2);
            level.playSound(null, pos, open ? SoundEvents.WOODEN_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.0f, 1.0f);
        }
    }

    private static long gap(ServerPlayer player) { return MIN_GAP + player.getRandom().nextInt(MAX_GAP - MIN_GAP + 1); }

    @Override
    public void reset(ServerPlayer player) {
        Burst b = BURSTS.remove(player.getUUID());
        if (b != null) restore(b);
        NEXT_BURST.remove(player.getUUID());
    }
}
