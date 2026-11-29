package de.jakob.lotm.beyonders.abilities.demoness;

import java.util.concurrent.ConcurrentHashMap;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.beyonders.abilities.demoness.common.CharmStacks;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.abyss.AbyssSeeds.MaliceSeedAbility;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.handlers.GlassScanJob;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorClones;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorPersonas;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorRoom;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorWorld;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ReviveHelper;
import de.jakob.lotm.util.helper.ReviveHelper.EffectClear;
import de.jakob.lotm.util.helper.ReviveHelper.ReviveOptions;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MirrorSelfAbility extends SelectableAbility {

    private static final int MARK_RANGE = 32;
    private static final int NEARBY_RADIUS = 200;
    private static final int NEARBY_MARK_TICKS = 20 * 30;
    private static final int REBORN_TICKS = 20 * 10;
    private static final int CONCEALED_REBORN_TICKS = 20 * 20;
    private static final int TRUE_DEATH_REBORN_TICKS = 20 * 120;
    private static final float REBORN_HEALTH = 0.25f;
    private static final float MIN_DIGESTION = 0.2f;

    private static final String KEY = "lotm_mirror_self";
    private static final String MARKS = "marks";
    private static final String CONCEALED = "concealed";
    private static final String REBORN_UNTIL = "reborn_until";
    private static final String ITEM_TAG = "lotm_mirror_self_item";
    private static final String SEAL_CAUSE = "mirror_self_rebirth";

    public MirrorSelfAbility(String id) {
        super(id, 3);
        canBeUsedWhileControlling = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        cannotBeStolen = true;
        canBeShared = false;
        canBeUsedByNPC = false;
        hasOptimalDistance = false;
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(5, 6, 8, 10));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(1500f, 1200f, 900f, 600f));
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
                "ability.lotmcraft.mirror_self.sever",
                "ability.lotmcraft.mirror_self.summon"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        if (selectedAbility == 3) {
            summon(player, serverLevel);
            return;
        }
        if (MirrorWorld.isMirrorWorld(serverLevel) && selectedAbility != 2) {
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.not_in_mirror_world");
            return;
        }
        switch (selectedAbility) {
            case 0 -> {
                if (player.isShiftKeyDown()) markNearby(player, serverLevel);
                else markMirror(player, serverLevel);
            }
            case 1 -> markConcealed(player, serverLevel);
            case 2 -> sever(player, serverLevel);
        }
    }

    private record Mark(ResourceKey<Level> dim, BlockPos pos, long expires, @Nullable UUID item) {
        CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putString("dim", dim.location().toString());
            tag.putLong("pos", pos.asLong());
            tag.putLong("expires", expires);
            if (item != null) tag.putUUID("item", item);
            return tag;
        }

        static Mark fromTag(CompoundTag tag) {
            return new Mark(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("dim"))),
                    BlockPos.of(tag.getLong("pos")), tag.getLong("expires"), tag.hasUUID("item") ? tag.getUUID("item") : null);
        }

        boolean isItem() {
            return item != null;
        }

        boolean blockValid(MinecraftServer server) {
            ServerLevel level = server.getLevel(dim);
            return level != null && DemonessUtil.isMirrorBlock(level.getBlockState(pos));
        }

        boolean loaded(MinecraftServer server) {
            ServerLevel level = server.getLevel(dim);
            return level != null && level.isLoaded(pos);
        }
    }

    private static int markLimit(int sequence) {
        return switch (sequence) {
            case 3 -> 2;
            case 2 -> 5;
            case 1 -> 5;
            default -> 6;
        };
    }

    private static final Map<UUID, UUID> SUMMONED = new ConcurrentHashMap<>();

    private static BeyonderNPCEntity summoned(ServerPlayer player) {
        UUID id = SUMMONED.get(player.getUUID());
        if (id == null) return null;
        for (ServerLevel level : player.server.getAllLevels()) {
            if (level.getEntity(id) instanceof BeyonderNPCEntity npc && npc.isAlive()) return npc;
        }
        SUMMONED.remove(player.getUUID());
        return null;
    }

    private void summon(ServerPlayer player, ServerLevel level) {
        BeyonderNPCEntity current = summoned(player);
        if (player.isShiftKeyDown()) {
            if (current != null) {
                SUMMONED.remove(player.getUUID());
                MirrorClones.dismiss(current);
                DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.summon_dismissed");
            }
            return;
        }
        if (!MirrorWorld.isMirrorWorld(level)) {
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.summon_outside");
            return;
        }
        int sequence = AbilityUtil.getSeqWithArt(player, this);
        if (current != null) {
            for (int i = 0; i < 2; i++) {
                BeyonderNPCEntity copy = MirrorClones.reflection(level, player, "demoness", Math.max(4, sequence + 1), false);
                copy.moveTo(current.getX() + level.random.nextGaussian(), current.getY(), current.getZ() + level.random.nextGaussian(), current.getYRot(), 0);
                copy.setPuppetWarrior(true);
                copy.setMaxLifetimeIfPuppet(20 * 15);
                if (level.addFreshEntity(copy)) {
                    AllyUtil.makeAllies(player, copy, false);
                    MirrorClones.shine(copy);
                }
            }
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.summon_duplicated");
            return;
        }
        long permanent = readMarks(player).stream().filter(m -> m.expires == 0).count();
        if (permanent >= markLimit(sequence)) {
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.mark_limit");
            return;
        }
        BeyonderNPCEntity self = MirrorClones.reflection(level, player, "demoness", sequence, false);
        Vec3 spot = player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(2));
        self.moveTo(spot.x, player.getY(), spot.z, player.getYRot(), 0);
        if (!level.addFreshEntity(self)) return;
        AllyUtil.makeAllies(player, self, false);
        MirrorClones.shine(self);
        MirrorClones.shatter(level, spot.add(0, 1, 0), 0.6f);
        SUMMONED.put(player.getUUID(), self.getUUID());
        DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.summoned");
    }

    @SubscribeEvent
    public static void onMirrorRescue(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0 || CharmStacks.stacks(player) <= 0) return;
        BeyonderNPCEntity self = summoned(player);
        if (self == null || self.level() != player.level() || self.distanceTo(player) > 16) return;
        CharmStacks.clear(player);
        CharmAbility.getCharmed().remove(player.getUUID());
        DemonessUtil.msg(player, DemonessUtil.CHARM_COLOR, "ability.lotmcraft.mirror_self.charm_cancelled");
    }

    private void markMirror(ServerPlayer player, ServerLevel level) {
        List<Mark> marks = readMarks(player);
        long permanent = marks.stream().filter(m -> m.expires == 0).count() + (summoned(player) != null ? 1 : 0);
        if (permanent >= markLimit(AbilityUtil.getSeqWithArt(player, this))) {
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.mark_limit");
            return;
        }
        ItemStack offhand = player.getItemInHand(InteractionHand.OFF_HAND);
        if (offhand.is(ModItems.MIRROR.get())) {
            UUID id = UUID.randomUUID();
            CustomData.update(DataComponents.CUSTOM_DATA, offhand, tag -> {
                tag.putUUID(ITEM_TAG, id);
                tag.putUUID("owner", player.getUUID());
            });
            offhand.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            marks.add(new Mark(level.dimension(), player.blockPosition(), 0, id));
            writeMarks(player, marks);
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 1.4f);
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.item_marked");
            return;
        }
        BlockPos mirror = DemonessUtil.lookedAtMirror(player, MARK_RANGE);
        if (mirror == null) {
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.no_mirror");
            return;
        }
        if (marks.stream().anyMatch(m -> !m.isItem() && m.pos.equals(mirror) && m.dim.equals(level.dimension()))) {
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.already_marked");
            return;
        }
        addBlockMark(player, level, marks, new Mark(level.dimension(), mirror, 0, null));
        DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.marked");
    }

    private void markNearby(ServerPlayer player, ServerLevel level) {
        DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.scanning");
        new GlassScanJob(level, player.position(), NEARBY_RADIUS, DemonessUtil::isMirrorBlock, found -> {
            if (!player.isAlive()) return;
            if (found == null) {
                DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.no_mirror");
                return;
            }
            List<Mark> marks = readMarks(player);
            marks.removeIf(m -> m.expires > 0);
            addBlockMark(player, level, marks, new Mark(level.dimension(), found, level.getGameTime() + NEARBY_MARK_TICKS, null));
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.nearby_marked", found.getX(), found.getY(), found.getZ());
        }).start();
    }

    private static void addBlockMark(ServerPlayer player, ServerLevel level, List<Mark> marks, Mark mark) {
        marks.add(mark);
        writeMarks(player, marks);
        MirrorRoom room = MirrorWorld.roomForMirror(level, mark.pos);
        MirrorPersonas.spawn(player, level.dimension(), mark.pos, room);
        level.playSound(null, mark.pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.3f);
        level.sendParticles(player, net.minecraft.core.particles.ParticleTypes.END_ROD, true,
                mark.pos.getX() + 0.5, mark.pos.getY() + 0.5, mark.pos.getZ() + 0.5, 16, 0.3, 0.3, 0.3, 0.02);
    }

    private void markConcealed(ServerPlayer player, ServerLevel level) {
        if (readConcealed(player) != null) {
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.concealed_exists");
            return;
        }
        BlockPos mirror = DemonessUtil.lookedAtMirror(player, MARK_RANGE);
        if (mirror == null) {
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.no_mirror");
            return;
        }
        float digestion = BeyonderData.getDigestionProgress(player);
        if (digestion < MIN_DIGESTION) {
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.concealed_digestion");
            return;
        }
        BeyonderData.setDigestionProgress(player, 0);
        dataForWrite(player).put(CONCEALED, new Mark(level.dimension(), mirror, 0, null).toTag());
        MirrorWorld.roomForMirror(level, mirror);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.6f, 0.5f);
        DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.concealed_marked");
    }

    private void sever(ServerPlayer player, ServerLevel level) {
        List<Mark> marks = readMarks(player);
        MinecraftServer server = level.getServer();
        if (player.isShiftKeyDown()) {
            marks.forEach(m -> removePersona(server, player, m));
            writeMarks(player, new ArrayList<>());
            data(player).remove(CONCEALED);
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.severed_all");
            level.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1f, 0.6f);
            return;
        }
        BlockPos looked = DemonessUtil.lookedAtMirror(player, MARK_RANGE);
        Mark target = looked == null ? null : marks.stream().filter(m -> !m.isItem() && m.pos.equals(looked) && m.dim.equals(level.dimension())).findFirst().orElse(null);
        if (target == null && player.getItemInHand(InteractionHand.OFF_HAND).is(ModItems.MIRROR.get())) {
            UUID item = markedItemId(player.getItemInHand(InteractionHand.OFF_HAND));
            target = marks.stream().filter(m -> m.isItem() && m.item.equals(item)).findFirst().orElse(null);
        }
        if (target == null) {
            Mark concealed = readConcealed(player);
            if (looked != null && concealed != null && concealed.pos.equals(looked)) {
                data(player).remove(CONCEALED);
                DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.severed");
                return;
            }
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.nothing_to_sever");
            return;
        }
        marks.remove(target);
        writeMarks(player, marks);
        removePersona(server, player, target);
        level.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1f, 0.8f);
        DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.severed");
    }

    private static void removePersona(MinecraftServer server, ServerPlayer player, Mark mark) {
        if (!mark.isItem()) MirrorPersonas.remove(server, player.getUUID(), mark.dim, mark.pos);
    }

    @Nullable
    private static UUID markedItemId(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag tag = data.copyTag();
        return tag.hasUUID(ITEM_TAG) ? tag.getUUID(ITEM_TAG) : null;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return;
        if (!DemonessUtil.isDemoness(player, 3) || !player.getPersistentData().contains(KEY)) return;
        DamageSource source = event.getSource();
        if (source.is(ModDamageTypes.MIND) || source.is(ModDamageTypes.LOOSING_CONTROL)) return;
        MinecraftServer server = level.getServer();
        long now = level.getGameTime();
        if (data(player).getLong(REBORN_UNTIL) > now) return;
        if (MaliceSeedAbility.isSeedDamage(player)) {
            clearAll(player);
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.seed_kill");
            return;
        }
        boolean trueDeath = ReviveHelper.isBlocked(player, ReviveOptions.create());

        if (!trueDeath) {
            for (Mark mark : candidates(player, server, now)) {
                Revival revival = locate(server, player, mark);
                if (revival == null) continue;
                List<Mark> marks = readMarks(player);
                marks.remove(mark);
                writeMarks(player, marks);
                removePersona(server, player, mark);
                if (rebirth(event, player, revival, REBORN_TICKS, now)) return;
            }
        }

        Mark concealed = readConcealed(player);
        if (concealed == null) return;
        ServerLevel real = server.getLevel(concealed.dim);
        if (real == null) return;
        data(player).remove(CONCEALED);
        Revival revival = new Revival(MirrorWorld.roomForMirror(real, concealed.pos), concealed.pos);
        rebirth(event, player, revival, trueDeath ? TRUE_DEATH_REBORN_TICKS : CONCEALED_REBORN_TICKS, now);
    }

    private record Revival(MirrorRoom room, BlockPos realPos) {
    }

    private static List<Mark> candidates(ServerPlayer player, MinecraftServer server, long now) {
        List<Mark> marks = readMarks(player);
        boolean changed = marks.removeIf(m -> (m.expires > 0 && now >= m.expires) || (!m.isItem() && !m.blockValid(server)));
        if (changed) writeMarks(player, marks);
        List<Mark> sorted = new ArrayList<>(marks);
        sorted.sort((a, b) -> Double.compare(distance(player, a), distance(player, b)));
        return sorted;
    }

    private static double distance(ServerPlayer player, Mark mark) {
        return mark.dim.equals(player.level().dimension()) ? mark.pos.distSqr(player.blockPosition()) : Double.MAX_VALUE / 2;
    }

    @Nullable
    private static Revival locate(MinecraftServer server, ServerPlayer player, Mark mark) {
        if (!mark.isItem()) {
            ServerLevel real = server.getLevel(mark.dim);
            return real == null ? null : new Revival(MirrorWorld.roomForMirror(real, mark.pos), mark.pos);
        }
        for (ServerPlayer holder : server.getPlayerList().getPlayers()) {
            if (holder == player) continue;
            for (ItemStack stack : holder.getInventory().items) {
                if (mark.item.equals(markedItemId(stack))) {
                    return new Revival(MirrorWorld.virtualRoom(holder.serverLevel(), holder.blockPosition()), holder.blockPosition());
                }
            }
        }
        for (ServerLevel level : server.getAllLevels()) {
            if (MirrorWorld.isMirrorWorld(level)) continue;
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof ItemEntity item && mark.item.equals(markedItemId(item.getItem()))) {
                    return new Revival(MirrorWorld.virtualRoom(level, item.blockPosition()), item.blockPosition());
                }
            }
        }
        return null;
    }

    private static boolean rebirth(LivingDeathEvent event, ServerPlayer player, Revival revival, int ticks, long now) {
        ServerLevel mirrorLevel = MirrorWorld.level(player.server);
        if (mirrorLevel == null) return false;
        MirrorRoom room = revival.room;
        Vec3 provisional = room.built ? MirrorWorld.standNear(mirrorLevel, room.toRoom(revival.realPos), room.origin) : Vec3.atCenterOf(room.origin);
        boolean revived = ReviveHelper.tryRevive(event, ReviveOptions.create().dropItems(false).health(REBORN_HEALTH)
                .clearEffects(EffectClear.HARMFUL)
                .blockedByAbsoluteDeath(false)
                .blockedBySolace(false)
                .teleportTo(mirrorLevel, provisional)
                .onRevive(e -> {
                    beginRebirth(player, now, ticks);
                    MirrorClones.shatter(mirrorLevel, provisional.add(0, 1, 0), 1f);
                    if (!room.built) {
                        player.setNoGravity(true);
                        MirrorWorld.whenBuilt(player.server, room, built -> {
                            player.setNoGravity(false);
                            Vec3 spot = MirrorWorld.standNear(mirrorLevel, built.toRoom(revival.realPos), built.origin);
                            if (player.level() == mirrorLevel) player.teleportTo(spot.x, spot.y, spot.z);
                        });
                    }
                }));
        return revived;
    }

    private static void beginRebirth(ServerPlayer player, long now, int ticks) {
        dataForWrite(player).putLong(REBORN_UNTIL, now + ticks);
        player.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT).disableAbilityUsageForTime(SEAL_CAUSE, ticks, player);
        player.getData(ModAttachments.REGEN_DISABLER).disableFor(ticks / 20);
        ServerLevel level = player.serverLevel();
        ServerScheduler.scheduleForDuration(0, 1, ticks, () -> {
            if (!player.isAlive()) return;
            player.setDeltaMovement(0, Math.min(0, player.getDeltaMovement().y), 0);
            player.hurtMarked = true;
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 10, false, false, false));
            float cap = player.getMaxHealth() * REBORN_HEALTH;
            if (player.getHealth() > cap) player.setHealth(cap);
        }, null, level, () -> AbilityUtil.getTimeInArea(player, new Location(player.position(), level)));
        DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.reborn_start", ticks / 20);
    }

    private static void finishRebirth(ServerPlayer player) {
        data(player).remove(REBORN_UNTIL);
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        var regen = player.getData(ModAttachments.REGEN_DISABLER);
        regen.setDisabled(false);
        regen.setDisabledFor(0);
        DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.reborn_done");
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (!player.getPersistentData().contains(KEY)) return;
        MinecraftServer server = player.server;
        long now = player.serverLevel().getGameTime();
        CompoundTag d = data(player);
        long until = d.getLong(REBORN_UNTIL);
        if (until > 0 && now >= until) finishRebirth(player);

        List<Mark> marks = readMarks(player);
        List<Mark> lost = new ArrayList<>();
        for (Mark mark : marks) {
            if (mark.expires > 0 && now >= mark.expires) lost.add(mark);
            else if (!mark.isItem() && mark.loaded(server) && !mark.blockValid(server)) lost.add(mark);
        }
        if (!lost.isEmpty()) {
            marks.removeAll(lost);
            writeMarks(player, marks);
            lost.forEach(m -> removePersona(server, player, m));
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.mark_lost", lost.size());
        }
        Mark concealed = readConcealed(player);
        if (concealed != null && concealed.loaded(server) && !concealed.blockValid(server)) {
            d.remove(CONCEALED);
            DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.concealed_destroyed");
        }
    }

    public static boolean onMentorStrike(LivingEntity target) {
        if (!(target instanceof ServerPlayer player) || !player.getPersistentData().contains(KEY)) return false;
        boolean hit = !readMarks(player).isEmpty() || readConcealed(player) != null;
        clearAll(player);
        if (hit) DemonessUtil.msg(player, "ability.lotmcraft.mirror_self.mentor");
        return hit;
    }

    public static Optional<GlobalPos> getDiscoverableMirror(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || !player.getPersistentData().contains(KEY)) return Optional.empty();
        return readMarks(player).stream().filter(m -> !m.isItem()).findFirst().map(m -> GlobalPos.of(m.dim, m.pos));
    }

    public static List<BlockPos> getVisibleMarks(ServerPlayer viewer, int radius) {
        List<BlockPos> out = new ArrayList<>();
        int viewerSeq = BeyonderData.getSequence(viewer);
        for (ServerPlayer player : viewer.server.getPlayerList().getPlayers()) {
            if (viewerSeq > BeyonderData.getSequence(player) || !player.getPersistentData().contains(KEY)) continue;
            for (Mark mark : readMarks(player)) {
                if (mark.isItem() || !mark.dim.equals(viewer.level().dimension())) continue;
                if (mark.pos.distSqr(viewer.blockPosition()) <= (double) radius * radius) out.add(mark.pos);
            }
        }
        return out;
    }

    public static List<GlobalPos> personaMirrors(ServerPlayer player) {
        List<GlobalPos> out = new ArrayList<>();
        readMarks(player).stream().filter(m -> !m.isItem()).sorted((a, b) -> Long.compare(a.expires, b.expires))
                .forEach(m -> out.add(GlobalPos.of(m.dim, m.pos)));
        return out;
    }

    public static boolean isMarked(ServerPlayer player, String dimension, long pos) {
        for (Mark mark : readMarks(player)) {
            if (!mark.isItem() && mark.pos.asLong() == pos && mark.dim.location().toString().equals(dimension)) return true;
        }
        return false;
    }

    private static List<Mark> readMarks(ServerPlayer player) {
        List<Mark> out = new ArrayList<>();
        ListTag list = data(player).getList(MARKS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) out.add(Mark.fromTag(list.getCompound(i)));
        return out;
    }

    private static void writeMarks(ServerPlayer player, List<Mark> marks) {
        ListTag list = new ListTag();
        for (Mark mark : marks) list.add(mark.toTag());
        dataForWrite(player).put(MARKS, list);
    }

    @Nullable
    private static Mark readConcealed(ServerPlayer player) {
        CompoundTag d = data(player);
        return d.contains(CONCEALED, Tag.TAG_COMPOUND) ? Mark.fromTag(d.getCompound(CONCEALED)) : null;
    }

    private static void clearAll(ServerPlayer player) {
        readMarks(player).forEach(m -> removePersona(player.server, player, m));
        CompoundTag d = data(player);
        d.remove(MARKS);
        d.remove(CONCEALED);
    }

    private static CompoundTag data(ServerPlayer player) {
        return player.getPersistentData().getCompound(KEY);
    }

    private static CompoundTag dataForWrite(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(KEY, Tag.TAG_COMPOUND)) root.put(KEY, new CompoundTag());
        return root.getCompound(KEY);
    }
}
