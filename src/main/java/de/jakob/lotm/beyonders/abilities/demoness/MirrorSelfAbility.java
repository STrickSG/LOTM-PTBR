package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.abyss.AbyssSeeds.MaliceSeedAbility;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.demoness.handlers.GlassScanJob;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.dimension.MirrorGateManager;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ReviveHelper;
import de.jakob.lotm.util.helper.ReviveHelper.EffectClear;
import de.jakob.lotm.util.helper.ReviveHelper.ReviveOptions;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MirrorSelfAbility extends SelectableAbility {

    //tuning
    private static final int MARK_RANGE = 30;
    private static final int NEARBY_RADIUS = 200;
    private static final int NEARBY_MARK_TICKS = 20 * 30;
    private static final int REBORN_TICKS = 20 * 30;
    private static final int CONCEALED_REBORN_TICKS = 20 * 300;
    private static final int SCATTER_HOLD_TICKS = 20 * 4;
    private static final int SEVER_REBORN_TICKS = 20 * 600;
    private static final int SEVER_CHANNEL_TICKS = 20 * 60 * 5;
    private static final int SEVER_ACTIVE_TICKS = 20 * 60 * 5;
    private static final float REBORN_HEALTH = 0.25f; // fraction of max health
    private static final double GATE_CLEARANCE = 3.0;
    private static final double MARK_REVIVE_RANGE = 30;
    private static final String OUT_OF_RANGE = "out_of_range";

    //storage keys
    private static final String KEY = "lotm_mirror_self";
    private static final String MARK = "mark";
    private static final String CONCEALED = "concealed";
    private static final String REBORN_UNTIL = "reborn_until";
    private static final String SEVER_UNTIL = "sever_until";
    private static final String SEAL_CAUSE = "mirror_self_rebirth";
    private static final int COLOR = 0xFF8F34EB;

    public MirrorSelfAbility(String id) {
        super(id, 3);
        canBeUsedWhileControlling = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        cannotBeStolen = true;
        canBeShared = false;
        canBeUsedByNPC = false;
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(5, 6, 8, 10));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(1500f, 1200f, 900f, 600f));
        isHoldable(SCATTER_HOLD_TICKS, 2);
        isHoldable(SEVER_CHANNEL_TICKS, 3);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("demoness", 3);
    }

    @Override
    protected float getSpiritualityCost() {
        return 600;
    }
    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.mirror_self.mark",
                "ability.lotmcraft.mirror_self.concealed",
                "ability.lotmcraft.mirror_self.scatter",
                "ability.lotmcraft.mirror_self.sever"
        };
    }
    public String[] getSequenceDependantAbilityNames(int sequence) {
        return switch (sequence) {
            case 2, 1, 0 -> getAllAbilityNames();
            default -> new String[]{
                    "ability.lotmcraft.mirror_self.mark",
                    "ability.lotmcraft.mirror_self.concealed",
                    "ability.lotmcraft.mirror_self.scatter",
            };
        };
    }
    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        if (selectedAbility >= 2) return;
        if (!canMarkHere(player, serverLevel)) return;
        switch (selectedAbility) {
            case 0 -> markMirror(player, serverLevel);
            case 1 -> markConcealed(player, serverLevel);
        }
    }
    private static boolean canMarkHere(ServerPlayer player, ServerLevel level) {
        if (level.dimension().equals(ModDimensions.MIRROR_WORLD_DIMENSION_KEY)) {
            msg(player, "ability.lotmcraft.mirror_self.not_in_mirror_world");
            return false;
        }
        if (!level.dimension().equals(Level.OVERWORLD)) {
            msg(player, "ability.lotmcraft.mirror_self.overworld_only");
            return false;
        }
        return true;
    }
    // Casting
    private void markMirror(ServerPlayer player, ServerLevel level) {
        Mirror target = findLookedAtMirror(player, level);
        if (target == null) {
            msg(player, "ability.lotmcraft.mirror_self.no_mirror");
            return;
        }
        setMark(player, level.getServer(), target, 0L);
    }
    private void markConcealed(ServerPlayer player, ServerLevel level) {
        Mirror target = findLookedAtMirror(player, level);
        if (target == null) {
            msg(player, "ability.lotmcraft.mirror_self.no_mirror");
            return;
        }
        List<Mirror> list = readConcealed(player);
        if (list.contains(target)) {
            msg(player, "ability.lotmcraft.mirror_self.concealed_exists");
            return;
        }
        if (list.size() >= concealedLimit(BeyonderData.getSequence(player))) {
            msg(player, "ability.lotmcraft.mirror_self.concealed_limit");
            return;
        }
        list.add(target);
        writeConcealed(player, list);
        msg(player, "ability.lotmcraft.mirror_self.concealed_marked");
    }

    private static int concealedLimit(int sequence) {
        if (sequence >= 3) return 2;
        if (sequence == 2) return 5;
        return 8;
    }
    private void markScatter(ServerPlayer player, ServerLevel level) {
        MinecraftServer server = level.getServer();
        msg(player, "ability.lotmcraft.mirror_self.scanning");
        new GlassScanJob(level, player.position(), NEARBY_RADIUS, MirrorSelfAbility::isMirrorBlock, found -> {
            if (!player.isAlive()) return;
            if (found == null) {
                msg(player, "ability.lotmcraft.mirror_self.no_mirror");
                return;
            }
            setMark(player, server, new Mirror(level.dimension(), found), level.getGameTime() + NEARBY_MARK_TICKS);
        }).start();
    }
    @Override
    public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (subIndex != 3 || !(entity instanceof ServerPlayer player)) return;
        if (BeyonderData.getSequence(player) != 2) return;
        if (ticks >= SEVER_CHANNEL_TICKS && !isSeverActive(player, level.getGameTime())) {
            activateSever(player, level);
        }
    }
    @Override
    public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (!(entity instanceof ServerPlayer player)) return;
        switch (subIndex) {
            case 2 -> {
                if (ticks < SCATTER_HOLD_TICKS) return;
                if (canMarkHere(player, level)) markScatter(player, level);
            }
            case 3 -> {
                if (BeyonderData.getSequence(player) != 2) return;
                if (ticks >= SEVER_CHANNEL_TICKS && !isSeverActive(player, level.getGameTime())) activateSever(player, level);
            }
        }
    }
    private static void activateSever(ServerPlayer player, ServerLevel level) {
        dataForWrite(player).putLong(SEVER_UNTIL, level.getGameTime() + SEVER_ACTIVE_TICKS);
        msg(player, "ability.lotmcraft.mirror_self.sever_started");
    }
    // Death / revive

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(player.level() instanceof ServerLevel level)) return;
        if (!hasMirrorSelf(player) || !player.getPersistentData().contains(KEY)) return;
        DamageSource source = event.getSource();
        if (source.is(ModDamageTypes.MIND) || source.is(ModDamageTypes.LOOSING_CONTROL)) return;
        MinecraftServer server = level.getServer();
        long now = level.getGameTime();
        // Still reborn-in-progress: a second death is final
        if (data(player).getLong(REBORN_UNTIL) > now) return;
        // Malice Seed always kills and takes every mirror with it
        if (MaliceSeedAbility.isSeedDamage(player)) {
            clearAll(player, server);
            msg(player, "ability.lotmcraft.mirror_self.seed_kill");
            return;
        }
        boolean sever = isSeverActive(player, now);
        boolean countered = ReviveHelper.isBlocked(player, ReviveOptions.create()); // Absolute Death / Solace
        // 1) Mirror Self mark -> Mirror World (cannot survive counters)
        if (!countered) {
            Mirror mark = readValidMark(player, server, now);
            ServerLevel mirrorWorld = server.getLevel(ModDimensions.MIRROR_WORLD_DIMENSION_KEY);
            if (mark != null && mirrorWorld != null) {
                final BlockPos mwPos = MirrorGateManager.getCoordinatesInMirrorWorld(mark.pos(), mirrorWorld);
                Vec3 away = Vec3.directionFromRotation(0, player.getYRot()).scale(GATE_CLEARANCE);
                Vec3 spawn = groundPos(mirrorWorld, mwPos.getCenter().add(away.x, 0, away.z));
                boolean ok = ReviveHelper.tryRevive(event, baseOptions()
                        .teleportTo(mirrorWorld, spawn)
                        .onRevive(e -> {
                            clearMark(player, server);
                            beginRebirth(player, now, REBORN_TICKS);
                            ServerScheduler.scheduleDelayed(20, () -> MirrorGateManager.createMirrorGate(mirrorWorld, mwPos, server.overworld(), mark.pos()));
                        }));
                if (ok) return;
            }
        }
        // 2) Concealed Resurrection (only Sever a Connection beats counters)
        if (countered && !sever) return;
        Mirror concealed = closestValidConcealed(player, server);
        if (concealed == null) return;
        ServerLevel destLevel = server.getLevel(concealed.dim());
        if (destLevel == null) return;
        int ticks = sever ? SEVER_REBORN_TICKS : CONCEALED_REBORN_TICKS;
        ReviveHelper.tryRevive(event, baseOptions()
                // the counter check was already done above, so the helper must not block it again
                .blockedByAbsoluteDeath(false)
                .blockedBySolace(false)
                .teleportTo(destLevel, groundPos(destLevel, concealed.standPos()))
                .onRevive(e -> {
                    removeConcealed(player, concealed);
                    beginRebirth(player, now, ticks);
                }));
    }
    private static ReviveOptions baseOptions() {
        return ReviveOptions.create().dropItems(false).health(REBORN_HEALTH).clearEffects(EffectClear.HARMFUL);
    }
    private static void beginRebirth(ServerPlayer player, long now, int ticks) {
        dataForWrite(player).putLong(REBORN_UNTIL, now + ticks);
        player.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT).disableAbilityUsageForTime(SEAL_CAUSE, ticks, player);
        holdInPlace(player.serverLevel(), player, ticks, true);
        player.getData(ModAttachments.REGEN_DISABLER).disableFor(ticks / 20);
        msg(player, "ability.lotmcraft.mirror_self.reborn_start");
    }
    private static void holdInPlace(ServerLevel serverLevel, ServerPlayer player, int duration, boolean slowEffect) {
        ServerScheduler.scheduleForDuration(0, 1, duration, () -> {
            if (!player.isAlive()) return;
            double fall = Math.min(0, player.getDeltaMovement().y);
            player.setDeltaMovement(0, fall, 0);
            player.hurtMarked = true;
            if (slowEffect) player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 10, false, false, false));
            float cap = player.getMaxHealth() * REBORN_HEALTH;
            if (player.getHealth() > cap) player.setHealth(cap);
        }, null, serverLevel, () -> AbilityUtil.getTimeInArea(player, new Location(player.position(), serverLevel)));
    }
    private static void finishRebirth(ServerPlayer player) {
        data(player).remove(REBORN_UNTIL);
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.removeEffect(MobEffects.JUMP);
        var regen = player.getData(ModAttachments.REGEN_DISABLER);
        regen.setDisabled(false);
        regen.setDisabledFor(0);
        msg(player, "ability.lotmcraft.mirror_self.reborn_done");
    }
    private static Vec3 groundPos(ServerLevel level, Vec3 pos) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(pos.x, pos.y, pos.z);
        int min = level.getMinBuildHeight();
        int max = level.getMaxBuildHeight() - 2;
        int guard = 0;
        while (p.getY() < max && guard++ < 16 && (!level.getBlockState(p).getCollisionShape(level, p).isEmpty() || !level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty())) p.move(0, 1, 0);
        while (p.getY() > min && level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()) p.move(0, -1, 0);
        if (p.getY() <= min) return pos;
        return new Vec3(pos.x, p.getY(), pos.z);
    }
    private static boolean inReviveRange(ServerPlayer p, Mirror m, long expires) {
        if (expires > 0) return true; // shift mark is exempt
        if (!p.level().dimension().equals(m.dim())) return false;
        return m.pos().distToCenterSqr(p.position()) <= MARK_REVIVE_RANGE * MARK_REVIVE_RANGE;
    }
    // Per-second upkeep
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (!player.getPersistentData().contains(KEY)) return;
        ServerLevel level = player.serverLevel();
        MinecraftServer server = level.getServer();
        long now = level.getGameTime();
        CompoundTag d = data(player);
        long until = d.getLong(REBORN_UNTIL);
        if (until > 0 && now >= until) finishRebirth(player);
        if (d.contains(MARK)) {
            CompoundTag mark = d.getCompound(MARK);
            long expires = mark.getLong("expires");
            Mirror m = Mirror.fromTag(mark);
            if (expires > 0 && now >= expires) {
                clearMark(player, server);
                msg(player, "ability.lotmcraft.mirror_self.mark_expired");
            } else if (m.loaded(server) && !m.valid(server)) {
                clearMark(player, server);
                msg(player, "ability.lotmcraft.mirror_self.mark_destroyed");
            } else if (expires == 0) {
                boolean out = !inReviveRange(player, m, expires);
                if (out != d.getBoolean(OUT_OF_RANGE)) {
                    d.putBoolean(OUT_OF_RANGE, out);
                    msg(player, out ? "ability.lotmcraft.mirror_self.mark_out_of_range" : "ability.lotmcraft.mirror_self.mark_in_range");
                }
            }
        }
        List<Mirror> list = readConcealed(player);
        if (list.removeIf(m -> m.loaded(server) && !m.valid(server))) {
            writeConcealed(player, list);
            msg(player, "ability.lotmcraft.mirror_self.concealed_destroyed");
        }
    }

    // Public hooks for other abilities
    public static boolean onMentorStrike(LivingEntity target) {
        if (!(target instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel l)) return false;
        if (!p.getPersistentData().contains(KEY)) return false;
        CompoundTag d = data(p);
        boolean hit = d.contains(MARK);
        clearMark(p, l.getServer());
        if (!isSeverActive(p, l.getGameTime()) && d.contains(CONCEALED)) {
            d.remove(CONCEALED);
            hit = true;
        }
        if (hit) msg(p, "ability.lotmcraft.mirror_self.mentor");
        return hit;
    }

    public static Optional<GlobalPos> getDiscoverableMirror(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer p) || !p.getPersistentData().contains(KEY)) return Optional.empty();
        CompoundTag d = data(p);
        if (!d.contains(MARK)) return Optional.empty();
        Mirror m = Mirror.fromTag(d.getCompound(MARK));
        return Optional.of(GlobalPos.of(m.dim(), m.pos()));
    }
    public static List<BlockPos> getVisibleMarks(ServerPlayer viewer, int radius) {
        List<BlockPos> out = new ArrayList<>();
        int viewerSeq = BeyonderData.getSequence(viewer);
        for (ServerPlayer p : viewer.server.getPlayerList().getPlayers()) {
            if (viewerSeq > BeyonderData.getSequence(p)) continue;
            getDiscoverableMirror(p).ifPresent(g -> {
                if (!g.dimension().equals(viewer.level().dimension())) return;
                if (g.pos().distSqr(viewer.blockPosition()) > (double) radius * radius) return;
                out.add(g.pos());
            });
        }
        return out;
    }

    // Mark storage
    private static void setMark(ServerPlayer player, MinecraftServer server, Mirror m, long expires) {
        clearMark(player, server); // a new mark replaces the old one
        CompoundTag tag = m.toTag();
        tag.putLong("expires", expires);
        dataForWrite(player).put(MARK, tag);
        msg(player, "ability.lotmcraft.mirror_self.marked");
    }
    private static void clearMark(ServerPlayer player, MinecraftServer ignoredServer) {
        CompoundTag d = data(player);
        if (d.contains(MARK)) d.remove(MARK);
    }
    private static void clearAll(ServerPlayer player, MinecraftServer server) {
        clearMark(player, server);
        data(player).remove(CONCEALED);
    }
    private static Mirror readValidMark(ServerPlayer player, MinecraftServer server, long now) {
        CompoundTag d = data(player);
        if (!d.contains(MARK)) return null;
        CompoundTag mark = d.getCompound(MARK);
        long expires = mark.getLong("expires");
        Mirror m = Mirror.fromTag(mark);
        if ((expires > 0 && now >= expires) || !m.valid(server)) {
            clearMark(player, server);
            return null;
        }
        if (!inReviveRange(player, m, expires)) {
            msg(player, "ability.lotmcraft.mirror_self.mark_out_of_range");
            return null; // falls through to the concealed path
        }
        return m;
    }
    private static List<Mirror> readConcealed(ServerPlayer player) {
        List<Mirror> out = new ArrayList<>();
        ListTag list = data(player).getList(CONCEALED, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) out.add(Mirror.fromTag(list.getCompound(i)));
        return out;
    }
    private static void writeConcealed(ServerPlayer player, List<Mirror> mirrors) {
        ListTag list = new ListTag();
        for (Mirror m : mirrors) list.add(m.toTag());
        dataForWrite(player).put(CONCEALED, list);
    }
    private static Mirror closestValidConcealed(ServerPlayer player, MinecraftServer server) {
        List<Mirror> list = readConcealed(player);
        boolean changed = list.removeIf(m -> !m.valid(server));
        if (changed) writeConcealed(player, list);
        Mirror best = null;
        double bestDist = Double.MAX_VALUE;
        for (Mirror m : list) {
            if (!m.dim().equals(Level.OVERWORLD)) continue;
            double dist = m.pos().distToCenterSqr(player.position());
            if (dist < bestDist) {
                bestDist = dist;
                best = m;
            }
        }
        return best;
    }
    private static void removeConcealed(ServerPlayer player, Mirror used) {
        List<Mirror> list = readConcealed(player);
        list.remove(used);
        writeConcealed(player, list);
    }
    private static CompoundTag data(ServerPlayer p) {return p.getPersistentData().getCompound(KEY);}
    private static CompoundTag dataForWrite(ServerPlayer p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(KEY, Tag.TAG_COMPOUND)) root.put(KEY, new CompoundTag());
        return root.getCompound(KEY);
    }
    private static boolean isSeverActive(ServerPlayer p, long now) {return now < data(p).getLong(SEVER_UNTIL);}
    private static boolean hasMirrorSelf(ServerPlayer p) {return "demoness".equals(BeyonderData.getPathway(p)) && BeyonderData.getSequence(p) <= 3;}
    private static void msg(LivingEntity e, String key) {AbilityUtil.sendActionBar(e, Component.translatable(key).withColor(COLOR));}
    // Mirror detection
    public static boolean isMirrorBlock(BlockState state) {return state.is(Tags.Blocks.GLASS_BLOCKS) || state.is(Tags.Blocks.GLASS_PANES) || state.is(BlockTags.ICE);}
    private static Mirror findLookedAtMirror(ServerPlayer p, ServerLevel level) {
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getLookAngle().scale(MirrorSelfAbility.MARK_RANGE));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        if (hit.getType() == HitResult.Type.BLOCK && isMirrorBlock(level.getBlockState(hit.getBlockPos()))) return new Mirror(level.dimension(), hit.getBlockPos());
        return null;
    }
    private record Mirror(ResourceKey<Level> dim, BlockPos pos) {
        CompoundTag toTag() {
            CompoundTag t = new CompoundTag();
            t.putString("dim", dim.location().toString());
            t.putInt("x", pos.getX());
            t.putInt("y", pos.getY());
            t.putInt("z", pos.getZ());
            return t;
        }
        static Mirror fromTag(CompoundTag t) {return new Mirror(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim"))), new BlockPos(t.getInt("x"), t.getInt("y"), t.getInt("z")));}
        Vec3 standPos() {return pos.above().getBottomCenter();}
        boolean loaded(MinecraftServer server) {
            ServerLevel level = server.getLevel(dim);
            return level != null && level.hasChunkAt(pos);
        }
        boolean valid(MinecraftServer server) {
            ServerLevel level = server.getLevel(dim);
            return level != null && isMirrorBlock(level.getBlockState(pos));
        }
    }

}