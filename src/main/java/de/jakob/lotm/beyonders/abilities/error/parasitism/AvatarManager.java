package de.jakob.lotm.beyonders.abilities.error.parasitism;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.FlameDevil.BloodlineFilthFlameSpiritAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.error.handler.DeceitHandler;
import de.jakob.lotm.beyonders.abilities.error.handler.ErrorUtil;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.beyonders.abilities.moon.symbolism.MoonSymbolism;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.custom.ParasiteAvatarEntity;
import de.jakob.lotm.entity.custom.ParasiteWormEntity;
import de.jakob.lotm.entity.custom.ability_entities.ControlBodyDouble;
import de.jakob.lotm.entity.goals.AbilityUseGoal;
import de.jakob.lotm.entity.goals.parasite.AvatarGuardGoal;
import de.jakob.lotm.entity.goals.parasite.AvatarMovementGoal;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityBarHelper;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.shapeShifting.ShapeShiftingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class AvatarManager {

    private static final Random RANDOM = new Random();
    private static final int COLOR = ParasiteManager.COLOR;
    private static final int WARN = ParasiteManager.WARN_COLOR;

    private AvatarManager() {
    }

    static AvatarRegistry registry(MinecraftServer server) {
        return AvatarRegistry.get(server);
    }

    private static void tell(@Nullable ServerPlayer player, String key, int color, Object... args) {
        if (player != null) ParasiteManager.bar(player, key, color, args);
    }

    public static List<Integer> characteristicOptions(Player player) {
        List<Integer> options = new ArrayList<>();
        if (!BeyonderData.isBeyonder(player)) return options;
        int seq = BeyonderData.getSequence(player);
        for (int s = Math.max(1, seq); s <= 9; s++) {
            if (BeyonderData.getCharStack(player, s) > 0) options.add(s);
        }
        return options;
    }

    static String pathwayAtSequence(LivingEntity entity, int sequence) {
        String[] history = BeyonderData.getPathwayHistory(entity);
        if (history != null && sequence >= 0 && sequence < history.length && history[sequence] != null && !history[sequence].isEmpty()) {
            return history[sequence];
        }
        return BeyonderData.getPathway(entity);
    }

    public static void refund(MinecraftServer server, UUID owner, String pathway, int sequence) {
        if (ParasiteState.NONE.equals(pathway) || sequence < 1 || sequence > 9) return;
        ServerPlayer player = server.getPlayerList().getPlayer(owner);
        if (player == null) {
            registry(server).addRefund(owner, new AvatarRegistry.Refund(pathway, sequence));
            return;
        }
        give(player, pathway, sequence);
    }

    private static void give(ServerPlayer player, String pathway, int sequence) {
        if (BeyonderData.isBeyonder(player) && sequence >= BeyonderData.getSequence(player)
                && pathway.equals(pathwayAtSequence(player, sequence))) {
            BeyonderData.setCharStack(player, BeyonderData.getCharStack(player, sequence) + 1, sequence, true);
            return;
        }
        BeyonderCharacteristicItem item = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(pathway, sequence);
        if (item != null) ErrorUtil.giveOrDrop(player, new ItemStack(item));
    }

    public static void applyRefunds(ServerPlayer player) {
        for (AvatarRegistry.Refund refund : registry(player.server).takeRefunds(player.getUUID())) {
            give(player, refund.pathway(), refund.sequence());
        }
    }

    static void dropCharacteristic(ServerLevel level, Vec3 pos, String pathway, int sequence) {
        if (ParasiteState.NONE.equals(pathway) || sequence < 1 || sequence > 9) return;
        BeyonderCharacteristicItem item = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(pathway, sequence);
        if (item == null) return;
        ItemEntity drop = new ItemEntity(level, pos.x, pos.y + 0.5, pos.z, new ItemStack(item));
        drop.setDefaultPickUpDelay();
        level.addFreshEntity(drop);
    }

    public static boolean splitWorm(ServerPlayer player, LivingEntity target, int seq) {
        if (!BeyonderData.isBeyonder(player) || !ParasiteRules.avatarsUnlocked(player, seq)) {
            tell(player, "ability.lotmcraft.parasitism.not_digested", WARN);
            return false;
        }
        if (registry(player.server).count(player.getUUID()) >= ParasiteRules.maxAvatars(seq)) {
            tell(player, "ability.lotmcraft.parasitism.avatar_limit", WARN, ParasiteRules.maxAvatars(seq));
            return false;
        }
        switch (ParasiteRules.check(player, target)) {
            case NONE -> {
            }
            case ALREADY_HOST -> {
                tell(player, "ability.lotmcraft.parasitism.occupied", WARN);
                return false;
            }
            case IMMUNE -> {
                tell(player, "ability.lotmcraft.parasitism.immune", WARN);
                return false;
            }
            default -> {
                tell(player, "ability.lotmcraft.parasitism.invalid_target", WARN);
                return false;
            }
        }
        if (BloodlineFilthFlameSpiritAbility.shieldSpirit(seq, player, target)) {
            tell(player, "ability.lotmcraft.parasitism.burned", WARN);
            return false;
        }
        ParasiteState state = ParasiteManager.state(player);
        String charPathway = ParasiteState.NONE;
        int charSeq = ParasiteState.NO_SEQ;
        if (state.wormCharSeq >= 1) {
            if (!characteristicOptions(player).contains(state.wormCharSeq)) {
                state.wormCharSeq = -1;
                ParasiteManager.sync(player);
                tell(player, "ability.lotmcraft.parasitism.no_characteristic", WARN);
                return false;
            }
            charSeq = state.wormCharSeq;
            charPathway = pathwayAtSequence(player, charSeq);
            BeyonderData.setCharStack(player, BeyonderData.getCharStack(player, charSeq) - 1, charSeq, true);
            if (!characteristicOptions(player).contains(charSeq)) {
                state.wormCharSeq = -1;
                ParasiteManager.sync(player);
            }
        }

        ParasiteWormEntity worm = new ParasiteWormEntity(ModEntities.PARASITE_WORM.get(), player.serverLevel());
        worm.setup(player, target, charPathway, charSeq, seq <= 2);
        player.serverLevel().addFreshEntity(worm);
        player.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSync(-0.01f, player);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SILVERFISH_AMBIENT, SoundSource.PLAYERS, 0.8f, 0.6f);
        return true;
    }

    public static void onWormArrived(ParasiteWormEntity worm, UUID ownerId, LivingEntity target) {
        MinecraftServer server = worm.getServer();
        if (server == null) return;
        ServerPlayer owner = server.getPlayerList().getPlayer(ownerId);
        String charPathway = worm.charPathway();
        int charSeq = worm.charSeq();
        if (owner == null || !owner.isAlive()) {
            refund(server, ownerId, charPathway, charSeq);
            return;
        }

        int seq = BeyonderData.getSequence(owner);
        boolean silent = worm.isSilent();
        if (ParasiteRules.check(owner, target) != ParasiteRules.Refusal.NONE
                || registry(server).count(ownerId) >= ParasiteRules.maxAvatars(seq)) {
            refund(server, ownerId, charPathway, charSeq);
            tell(owner, "ability.lotmcraft.parasitism.worm_lost", WARN);
            return;
        }

        if (RANDOM.nextFloat() >= ParasiteRules.entryChance(seq, ParasiteRules.sequenceOf(target), true)) {
            refund(server, ownerId, charPathway, charSeq);
            if (!silent) ParasiteManager.alertTarget(target, owner);
            tell(owner, "ability.lotmcraft.parasitism.worm_resisted", WARN, target.getDisplayName());
            return;
        }
        if (BloodlineFilthFlameSpiritAbility.shieldSpirit(seq, owner, target)) {
            refund(server, ownerId, charPathway, charSeq);
            tell(owner, "ability.lotmcraft.parasitism.burned", WARN);
            return;
        }

        UUID id = UUID.randomUUID();
        ParasiteHostData data = target.getData(ModAttachments.PARASITE_HOST);
        data.clear();
        data.owner = ownerId;
        data.avatarId = id;
        data.stage = ParasiteStage.INITIAL;
        data.parasiteSeq = seq;
        data.charPathway = charPathway;
        data.charSeq = charSeq;

        AvatarRegistry.Record record = new AvatarRegistry.Record();
        record.id = id;
        record.hostId = target.getUUID();
        record.charPathway = charPathway;
        record.charSeq = charSeq;
        record.name = target.getName().getString();
        record.typeKey = target instanceof Player ? "player" : EntityType.getKey(target.getType()).toString();
        updatePosition(record, target);
        registry(server).put(ownerId, record);

        if (target instanceof Mob mob) mob.setPersistenceRequired();
        if (!silent) ParasiteManager.alertTarget(target, owner);
        tell(owner, "ability.lotmcraft.parasitism.worm_entered", COLOR, target.getDisplayName(),
                registry(server).count(ownerId), ParasiteRules.maxAvatars(seq));
    }

    private static void updatePosition(AvatarRegistry.Record record, Entity entity) {
        record.x = entity.getX();
        record.y = entity.getY();
        record.z = entity.getZ();
        record.dim = entity.level().dimension().location().toString();
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity host) || host.level().isClientSide) return;
        if (!host.hasData(ModAttachments.PARASITE_HOST)) return;
        ParasiteHostData data = host.getData(ModAttachments.PARASITE_HOST);
        if (!data.isActive()) {
            host.removeData(ModAttachments.PARASITE_HOST);
            return;
        }
        if (data.isMainBody()) {
            if (host.tickCount % 40 == 0) ParasiteManager.validateMainHost(host, data);
            return;
        }

        if (data.stage == ParasiteStage.DEEP && !data.goalsInstalled && host instanceof Mob mob) installGoals(mob, data);
        if (host.tickCount % 20 != 0) return;

        MinecraftServer server = host.getServer();
        if (server == null) return;
        AvatarRegistry registry = registry(server);
        AvatarRegistry.Record record = registry.get(data.owner, data.avatarId);
        if (record == null || !host.getUUID().equals(record.hostId)) {
            collapseStale(host, data);
            return;
        }
        updatePosition(record, host);
        registry.setDirty();
        ServerPlayer owner = server.getPlayerList().getPlayer(data.owner);

        switch (data.stage) {
            case INITIAL -> {
                record.progress = 0;
                if (record.pendingDeepen) startTakeover(host, data, record, owner);
            }
            case TRANSFORMING -> {
                data.transformTicks = data.transformTicks - (owner != null && MoonSymbolism.crimsonAt(owner) ? 25 : 20);
                record.progress = 1f - Math.max(0, data.transformTicks) / (float) ParasiteRules.TRANSFORM_TICKS;
                int result = ParasiteManager.takeoverSecond(host, data.parasiteSeq, data.transformTicks);
                if (result == 1 || result == 3) {
                    killWorm(host, data, true, false);
                    tell(owner, result == 1 ? "ability.lotmcraft.parasitism.avatar_expelled" : "ability.lotmcraft.parasitism.avatar_fought_off", WARN, record.name);
                } else if (result == 2) {
                    killWorm(host, data, false, true);
                    tell(owner, "ability.lotmcraft.parasitism.avatar_destroyed", WARN, record.name);
                } else if (data.transformTicks <= 0) {
                    completeTakeover(host, data, record, owner);
                }
            }
            case DEEP -> {
                record.progress = 1;
                data.movement = record.movement;
                data.stance = record.stance;
                data.anchor = record.moveTarget;
                if (record.movement == ParasiteStage.Movement.MOVE_TO && record.moveTarget != null
                        && host.blockPosition().closerThan(record.moveTarget, 2.5)) {
                    record.movement = ParasiteStage.Movement.STAY;
                    data.movement = ParasiteStage.Movement.STAY;
                }
                if (host.getHealth() < host.getMaxHealth()) host.heal(host.getMaxHealth() * 0.005f);
            }
        }
    }

    private static void startTakeover(LivingEntity host, ParasiteHostData data, AvatarRegistry.Record record, @Nullable ServerPlayer owner) {
        record.pendingDeepen = false;
        data.stage = ParasiteStage.TRANSFORMING;
        data.transformTicks = ParasiteRules.TRANSFORM_TICKS;
        record.stage = ParasiteStage.TRANSFORMING;
        ParasiteManager.notifyTakeoverStart(host);
        tell(owner, "ability.lotmcraft.parasitism.avatar_deepening", COLOR, record.name);
    }

    private static void completeTakeover(LivingEntity host, ParasiteHostData data, AvatarRegistry.Record record, @Nullable ServerPlayer owner) {
        if (!(host.level() instanceof ServerLevel level)) return;
        boolean beyonder = BeyonderData.isBeyonder(host);
        data.hostPathway = beyonder ? BeyonderData.getPathway(host) : ParasiteState.NONE;
        data.hostSeq = beyonder ? BeyonderData.getSequence(host) : ParasiteState.NO_SEQ;
        data.stage = ParasiteStage.DEEP;
        data.transformTicks = 0;

        LivingEntity body = host;
        if (host instanceof Player hostPlayer) {
            ParasiteHostData carried = new ParasiteHostData();
            carried.copyFrom(data);
            ParasiteAvatarEntity avatar = ParasiteAvatarEntity.imitate(level, hostPlayer);
            if (!ParasiteManager.consumeHost(hostPlayer, owner != null ? owner : hostPlayer)) {
                registry(level.getServer()).remove(carried.owner, carried.avatarId);
                refund(level.getServer(), carried.owner, carried.charPathway, carried.charSeq);
                tell(owner, "ability.lotmcraft.parasitism.avatar_host_survived", WARN, record.name);
                return;
            }
            level.addFreshEntity(avatar);
            avatar.getData(ModAttachments.PARASITE_HOST).copyFrom(carried);
            body = avatar;
            record.hostId = avatar.getUUID();
            record.typeKey = EntityType.getKey(avatar.getType()).toString();
        } else if (host instanceof Mob mob) {
            mob.setPersistenceRequired();
            mob.setTarget(null);
            installGoals(mob, data);
        }

        applyBeyonderIdentity(body, data);
        body.setHealth(body.getMaxHealth());
        body.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);

        record.stage = ParasiteStage.DEEP;
        record.progress = 1;
        record.hostPathway = data.hostPathway;
        record.hostSeq = data.hostSeq;
        record.movement = ParasiteStage.Movement.FOLLOW;
        record.stance = ParasiteStage.Stance.DEFENSIVE;
        record.moveTarget = null;
        updatePosition(record, body);
        registry(level.getServer()).setDirty();

        level.playSound(null, body.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 0.5f, 1.6f);
        tell(owner, "ability.lotmcraft.parasitism.avatar_consumed", COLOR, record.name);
    }

    private static void applyBeyonderIdentity(LivingEntity body, ParasiteHostData data) {
        boolean hasChar = !ParasiteState.NONE.equals(data.charPathway) && data.charSeq <= 9;
        boolean hasHost = !ParasiteState.NONE.equals(data.hostPathway) && data.hostSeq <= 9;
        if (hasChar && !(body instanceof BeyonderNPCEntity) && (!hasHost || data.charSeq < data.hostSeq)) {
            BeyonderData.setBeyonder(body, data.charPathway, data.charSeq);
        } else if (hasHost && (body instanceof ParasiteAvatarEntity || !BeyonderData.isBeyonder(body))) {
            BeyonderData.setBeyonder(body, data.hostPathway, data.hostSeq);
        }
    }

    private static void killWorm(LivingEntity host, ParasiteHostData data, boolean refund, boolean dropAtHost) {
        MinecraftServer server = host.getServer();
        if (server == null) return;
        registry(server).remove(data.owner, data.avatarId);
        if (refund) refund(server, data.owner, data.charPathway, data.charSeq);
        else if (dropAtHost && host.level() instanceof ServerLevel level) dropCharacteristic(level, host.position(), data.charPathway, data.charSeq);
        host.removeData(ModAttachments.PARASITE_HOST);
        host.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        DeceitHandler.onParasiteReleased(host);
    }

    private static void collapseStale(LivingEntity host, ParasiteHostData data) {
        if (data.stage == ParasiteStage.DEEP) {
            // the body was only alive because of the worm: it dies for real and leaves everything behind
            ParasiteManager.killBody(host, null);
        } else {
            host.removeData(ModAttachments.PARASITE_HOST);
            host.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        }
    }

    private static void dropBodyItems(LivingEntity body, ParasiteHostData data) {
        if (!(body.level() instanceof ServerLevel level)) return;
        for (ItemStack stack : data.storage) {
            if (!stack.isEmpty()) Containers.dropItemStack(level, body.getX(), body.getY() + 0.5, body.getZ(), stack.copy());
        }
        data.storage.replaceAll(stack -> ItemStack.EMPTY);
    }

    static void onAvatarBodyDied(ServerLevel level, LivingEntity entity, ParasiteHostData data) {
        AvatarRegistry.Record record = registry(level.getServer()).remove(data.owner, data.avatarId);
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(data.owner);
        if (record != null) {
            // a recalled worm already went home with its characteristic; only a killed one drops it
            dropCharacteristic(level, entity.position(), data.charPathway, data.charSeq);
            tell(owner, data.stage == ParasiteStage.DEEP ? "ability.lotmcraft.parasitism.avatar_slain" : "ability.lotmcraft.parasitism.avatar_host_died",
                    WARN, record.name);
        }
        if (data.stage == ParasiteStage.DEEP) dropOwnCharacteristic(level, entity, data.hostPathway, data.hostSeq);
        dropBodyItems(entity, data);
        entity.removeData(ModAttachments.PARASITE_HOST);
    }

    static void dropOwnCharacteristic(ServerLevel level, LivingEntity body, String pathway, int sequence) {
        if (body instanceof Player || body instanceof BeyonderNPCEntity || body instanceof ParasiteAvatarEntity) return;
        dropCharacteristic(level, body.position(), pathway, sequence);
    }

    public static void installGoals(Mob mob, ParasiteHostData data) {
        mob.targetSelector.removeAllGoals(goal -> true);
        mob.goalSelector.removeAllGoals(goal -> goal instanceof AvatarMovementGoal);
        mob.goalSelector.addGoal(0, new AvatarMovementGoal(mob));
        mob.targetSelector.addGoal(0, new AvatarGuardGoal(mob));
        boolean hasAbilityGoal = mob.goalSelector.getAvailableGoals().stream().anyMatch(w -> w.getGoal() instanceof AbilityUseGoal);
        if (!hasAbilityGoal && BeyonderData.isBeyonder(mob)) mob.goalSelector.addGoal(3, new AbilityUseGoal(mob));
        if (mob.getTarget() != null && isFriendly(data.owner, mob.getTarget())) mob.setTarget(null);
        data.goalsInstalled = true;
    }

    public static boolean isFriendly(@Nullable UUID owner, @Nullable LivingEntity entity) {
        if (owner == null || entity == null) return false;
        if (owner.equals(entity.getUUID())) return true;
        if (entity instanceof ControlBodyDouble bodyDouble && owner.equals(bodyDouble.getOwnerUUID())) return true;
        ParasiteHostData data = ParasiteApi.hostData(entity);
        if (data != null && owner.equals(data.owner)) return true;
        // ask the owner's side first so no ally data gets created on every mob an avatar looks at
        MinecraftServer server = entity.getServer();
        ServerPlayer ownerPlayer = server == null ? null : server.getPlayerList().getPlayer(owner);
        if (ownerPlayer != null) return AllyUtil.areAllies(ownerPlayer, entity);
        return entity.hasData(ModAttachments.ALLY_COMPONENT) && AllyUtil.isAlly(entity, owner);
    }

    @Nullable
    public static ServerPlayer ownerOf(LivingEntity body) {
        ParasiteHostData data = ParasiteApi.hostData(body);
        if (data == null || body.getServer() == null) return null;
        return body.getServer().getPlayerList().getPlayer(data.owner);
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        ParasiteHostData data = ParasiteApi.hostData(event.getEntity());
        if (data == null || !data.isDeepAvatar()) return;
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target == null) return;
        if (data.stance == ParasiteStage.Stance.PASSIVE || isFriendly(data.owner, target)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof Mob mob)) return;
        ParasiteHostData data = ParasiteApi.hostData(mob);
        if (data != null && data.isDeepAvatar()) data.goalsInstalled = false; // reinstalled on the next tick
    }

    @SubscribeEvent
    public static void onConversion(LivingConversionEvent.Post event) {
        LivingEntity from = event.getEntity();
        ParasiteHostData data = ParasiteApi.hostData(from);
        if (data == null) return;
        LivingEntity to = event.getOutcome();
        ParasiteHostData moved = to.getData(ModAttachments.PARASITE_HOST);
        moved.copyFrom(data);
        from.removeData(ModAttachments.PARASITE_HOST);
        MinecraftServer server = to.getServer();
        if (server == null) return;
        if (moved.isAvatar()) {
            AvatarRegistry.Record record = registry(server).get(moved.owner, moved.avatarId);
            if (record != null) {
                record.hostId = to.getUUID();
                registry(server).setDirty();
            }
        } else {
            ServerPlayer owner = server.getPlayerList().getPlayer(moved.owner);
            if (owner != null) {
                ParasiteManager.state(owner).hostId = to.getUUID();
                ParasiteManager.sync(owner);
            }
        }
        if (to instanceof Mob mob) mob.setPersistenceRequired();
    }


    @Nullable
    static LivingEntity findBody(MinecraftServer server, AvatarRegistry.Record record) {
        return ParasiteManager.findLiving(server, ParasiteManager.levelByName(server, record.dim), record.hostId);
    }

    public static void deepen(ServerPlayer owner, UUID id) {
        AvatarRegistry.Record record = registry(owner.server).get(owner.getUUID(), id);
        if (record == null) return;
        if (record.stage != ParasiteStage.INITIAL) {
            tell(owner, "ability.lotmcraft.parasitism.already_deepening", WARN);
            return;
        }
        LivingEntity host = findBody(owner.server, record);
        ParasiteHostData data = host == null ? null : ParasiteApi.hostData(host);
        if (data != null && id.equals(data.avatarId)) {
            startTakeover(host, data, record, owner);
        } else {
            record.pendingDeepen = true;
            registry(owner.server).setDirty();
            tell(owner, "ability.lotmcraft.parasitism.avatar_deepen_queued", COLOR, record.name);
        }
    }

    public static void setMovement(ServerPlayer owner, UUID id, ParasiteStage.Movement movement, @Nullable BlockPos target) {
        AvatarRegistry.Record record = registry(owner.server).get(owner.getUUID(), id);
        if (record == null || record.stage != ParasiteStage.DEEP) return;
        record.movement = movement;
        if (movement == ParasiteStage.Movement.STAY) {
            LivingEntity body = findBody(owner.server, record);
            record.moveTarget = body != null ? body.blockPosition() : BlockPos.containing(record.x, record.y, record.z);
        } else if (movement == ParasiteStage.Movement.MOVE_TO) {
            record.moveTarget = target;
        } else {
            record.moveTarget = null;
        }
        registry(owner.server).setDirty();
        LivingEntity body = findBody(owner.server, record);
        ParasiteHostData data = body == null ? null : ParasiteApi.hostData(body);
        if (data != null) {
            data.movement = record.movement;
            data.anchor = record.moveTarget;
        }
    }

    public static void setStance(ServerPlayer owner, UUID id, ParasiteStage.Stance stance) {
        AvatarRegistry.Record record = registry(owner.server).get(owner.getUUID(), id);
        if (record == null || record.stage != ParasiteStage.DEEP) return;
        record.stance = stance;
        registry(owner.server).setDirty();
        LivingEntity body = findBody(owner.server, record);
        ParasiteHostData data = body == null ? null : ParasiteApi.hostData(body);
        if (data != null) {
            data.stance = stance;
            if (stance == ParasiteStage.Stance.PASSIVE && body instanceof Mob mob) mob.setTarget(null);
        }
    }

    public static void recall(ServerPlayer owner, UUID id) {
        ParasiteState state = ParasiteManager.state(owner);
        AvatarRegistry.Record record = registry(owner.server).get(owner.getUUID(), id);
        if (record == null) return;
        if (id.equals(state.controlling)) {
            tell(owner, "ability.lotmcraft.parasitism.return_first", WARN);
            return;
        }
        if (id.equals(state.spectating)) endSpectate(owner, false);

        LivingEntity body = findBody(owner.server, record);
        ParasiteHostData data = body == null ? null : ParasiteApi.hostData(body);
        registry(owner.server).remove(owner.getUUID(), id);
        if (body != null && data != null && id.equals(data.avatarId)) {
            if (data.stage == ParasiteStage.DEEP) {
                if (body.level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.SQUID_INK, body.getX(), body.getY() + 1, body.getZ(), 20, 0.3, 0.6, 0.3, 0.02);
                }
                ParasiteManager.killBody(body, owner);
            } else {
                body.removeData(ModAttachments.PARASITE_HOST);
                body.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                DeceitHandler.onParasiteReleased(body);
            }
        }
        refund(owner.server, owner.getUUID(), record.charPathway, record.charSeq);
        tell(owner, "ability.lotmcraft.parasitism.avatar_recalled", COLOR, record.name);
    }

    public static void locate(ServerPlayer owner, UUID id) {
        AvatarRegistry.Record record = registry(owner.server).get(owner.getUUID(), id);
        if (record == null) return;
        Component where = Component.translatable("ability.lotmcraft.parasitism.locate", record.name, record.dim,
                (int) Math.floor(record.x), (int) Math.floor(record.y), (int) Math.floor(record.z));
        AbilityUtil.sendActionBar(owner, where.copy().withColor(COLOR));
    }

    public static void spectate(ServerPlayer player, UUID id) {
        ParasiteState state = ParasiteManager.state(player);
        AvatarRegistry.Record record = registry(player.server).get(player.getUUID(), id);
        if (record == null) return;
        if (state.isHidden()) {
            tell(player, "ability.lotmcraft.parasitism.leave_host_first", WARN);
            return;
        }
        if (ControllingUtils.isControlling(player)) {
            if (!state.isControlling()) {
                tell(player, "ability.lotmcraft.parasitism.busy_self", WARN);
                return;
            }
            ControllingUtils.cancel(player, 0, true, false);
            state.clearControl();
            ParasiteAbilityAccess.refresh(player);
        }

        LivingEntity body = findBody(player.server, record);
        if (body == null && "player".equals(record.typeKey)) {
            // the host is an offline player, there is nothing to look through
            tell(player, "ability.lotmcraft.parasitism.avatar_unreachable", WARN);
            return;
        }
        ServerLevel targetLevel = body != null && body.level() instanceof ServerLevel bodyLevel
                ? bodyLevel : ParasiteManager.levelByName(player.server, record.dim);
        if (targetLevel == null) {
            tell(player, "ability.lotmcraft.parasitism.avatar_unreachable", WARN);
            return;
        }

        if (!state.isSpectating()) {
            ServerLevel level = player.serverLevel();
            ToggleAbility.cleanUp(level, player);
            player.stopRiding();
            ControlBodyDouble bodyDouble = ControlBodyDouble.create(level, player, false);
            level.addFreshEntity(bodyDouble);
            AllyUtil.makeAllies(player, bodyDouble, false);
            state.bodyDoubleId = bodyDouble.getUUID();
            state.retX = player.getX();
            state.retY = player.getY();
            state.retZ = player.getZ();
            state.retYaw = player.getYRot();
            state.retPitch = player.getXRot();
            state.retDim = level.dimension().location().toString();
            state.retGameMode = player.gameMode.getGameModeForPlayer().getId();
            player.setGameMode(GameType.SPECTATOR);
        }
        state.spectating = id;
        state.spectateSearchTicks = 0;

        Vec3 pos = body != null ? body.position() : new Vec3(record.x, record.y, record.z);
        player.teleportTo(targetLevel, pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
        if (body != null) player.setCamera(body);
        tell(player, "ability.lotmcraft.parasitism.spectating", COLOR, record.name);
        ParasiteManager.sync(player);
    }

    @Nullable
    private static ControlBodyDouble findBodyDouble(ServerPlayer player, ParasiteState state) {
        if (state.bodyDoubleId == null) return null;
        ServerLevel level = ParasiteManager.levelByName(player.server, state.retDim);
        if (level != null && level.getEntity(state.bodyDoubleId) instanceof ControlBodyDouble bodyDouble && bodyDouble.isAlive()) return bodyDouble;
        return null;
    }

    public static void endSpectate(ServerPlayer player, boolean lost) {
        ParasiteState state = ParasiteManager.state(player);
        if (!state.isSpectating()) return;
        ControlBodyDouble bodyDouble = findBodyDouble(player, state);
        ServerLevel level;
        Vec3 pos;
        float yaw = state.retYaw;
        float pitch = state.retPitch;
        if (bodyDouble != null && bodyDouble.level() instanceof ServerLevel doubleLevel) {
            level = doubleLevel;
            pos = bodyDouble.position();
            yaw = bodyDouble.getYRot();
        } else {
            ServerLevel remembered = ParasiteManager.levelByName(player.server, state.retDim);
            level = remembered != null ? remembered : player.serverLevel();
            pos = new Vec3(state.retX, state.retY, state.retZ);
        }
        GameType mode = ParasiteManager.restoreMode(state.retGameMode);
        state.clearSpectate();

        player.setCamera(player);
        player.setGameMode(mode);
        player.teleportTo(level, pos.x, pos.y, pos.z, yaw, pitch);
        player.fallDistance = 0;
        if (bodyDouble != null) {
            AllyUtil.removeAllies(player, bodyDouble, false);
            bodyDouble.discard();
        }
        if (lost) tell(player, "ability.lotmcraft.parasitism.avatar_lost_sight", WARN);
        ParasiteManager.sync(player);
    }

    static void tickSpectate(ServerPlayer player, ParasiteState state) {
        AvatarRegistry.Record record = registry(player.server).get(player.getUUID(), state.spectating);
        if (record == null || (player.tickCount % 20 == 0 && findBodyDouble(player, state) == null)) {
            endSpectate(player, true);
            return;
        }
        LivingEntity body = ParasiteManager.findLiving(player.server, player.serverLevel(), record.hostId);
        if (body == null || !body.isAlive()) {
            if (++state.spectateSearchTicks > 100) endSpectate(player, true);
            return;
        }
        state.spectateSearchTicks = 0;
        if (body.level() != player.level() && body.level() instanceof ServerLevel bodyLevel) {
            player.teleportTo(bodyLevel, body.getX(), body.getY(), body.getZ(), player.getYRot(), player.getXRot());
        }
        if (!player.isSpectator()) player.setGameMode(GameType.SPECTATOR);
        if (player.getCamera() != body) player.setCamera(body);

        if (state.controlAfterSpectate) {
            state.controlAfterSpectate = false;
            UUID id = state.spectating;
            endSpectate(player, false);
            control(player, id);
        }
    }

    @Nullable
    static LivingEntity hiddenListener(ServerPlayer player, ParasiteState state) {
        AvatarRegistry.Record record = registry(player.server).get(player.getUUID(), state.spectating);
        if (record == null || record.stage == ParasiteStage.DEEP) return null;
        return ParasiteManager.findLiving(player.server, player.serverLevel(), record.hostId);
    }

    @SubscribeEvent
    public static void onBodyDoubleHurt(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ControlBodyDouble bodyDouble) || bodyDouble.getOwnerUUID() == null) return;
        MinecraftServer server = bodyDouble.getServer();
        if (server == null) return;
        ServerPlayer owner = server.getPlayerList().getPlayer(bodyDouble.getOwnerUUID());
        if (owner == null) return;
        ParasiteState state = ParasiteManager.state(owner);
        if (!state.isSpectating() || !bodyDouble.getUUID().equals(state.bodyDoubleId)) return;
        event.setCanceled(true);
        float amount = event.getAmount();
        var source = event.getSource();
        endSpectate(owner, false);
        tell(owner, "ability.lotmcraft.parasitism.body_attacked", WARN);
        owner.hurt(source, amount);
    }

    public static void control(ServerPlayer player, UUID id) {
        ParasiteState state = ParasiteManager.state(player);
        AvatarRegistry.Record record = registry(player.server).get(player.getUUID(), id);
        if (record == null) return;
        if (record.stage != ParasiteStage.DEEP) {
            tell(player, "ability.lotmcraft.parasitism.avatar_not_deep", WARN);
            return;
        }
        if (state.isHidden()) {
            tell(player, "ability.lotmcraft.parasitism.leave_host_first", WARN);
            return;
        }
        if (id.equals(state.controlling)) return;
        if (ControllingUtils.isControlling(player) && !state.isControlling()) {
            tell(player, "ability.lotmcraft.parasitism.busy_self", WARN);
            return;
        }

        LivingEntity body = findBody(player.server, record);
        if (body == null) {
            spectate(player, id);
            if (state.isSpectating()) state.controlAfterSpectate = true;
            return;
        }
        if (state.isSpectating()) endSpectate(player, false);
        if (body.level() != player.level()) {
            tell(player, "ability.lotmcraft.parasitism.other_dimension", WARN);
            return;
        }
        if (state.isControlling()) {
            ControllingUtils.cancel(player, 0, true, false);
            state.clearControl();
        }
        ParasiteHostData data = ParasiteApi.hostData(body);
        if (data == null || !id.equals(data.avatarId)) return;

        body.getData(ModAttachments.ABILITY_WHEEL_COMPONENT).copyFrom(player.getData(ModAttachments.ABILITY_WHEEL_COMPONENT));
        AbilityBarHelper.setAbilities(body, new ArrayList<>(player.getData(ModAttachments.ABILITY_BAR_COMPONENT).getAbilities()));

        state.controlling = id;
        state.ctrlCharPathway = data.charPathway;
        state.ctrlCharSeq = data.charSeq;
        state.ctrlHostPathway = data.hostPathway;
        state.ctrlHostSeq = data.hostSeq;
        if (!ControllingUtils.startControlling(player, body, true, true)) {
            state.clearControl();
            ParasiteAbilityAccess.refresh(player);
            tell(player, "ability.lotmcraft.parasitism.control_failed", WARN);
            ParasiteManager.sync(player);
            return;
        }
        if (body instanceof ParasiteAvatarEntity avatar && avatar.skinId() != null) {
            ShapeShiftingUtil.shapeShift(player, "player:" + avatar.skinName() + ":" + avatar.skinId(), false);
        }
        ParasiteAbilityAccess.refresh(player);
        tell(player, "ability.lotmcraft.parasitism.controlling", COLOR, record.name);
        ParasiteManager.sync(player);
    }

    static void tickControl(ServerPlayer player, ParasiteState state) {
        if (!ControllingUtils.isControlling(player)) {
            state.clearControl();
            state.vesselShapeApplied = false;
            ParasiteAbilityAccess.refresh(player);
            ParasiteManager.sync(player);
            return;
        }
        if (player.tickCount % 20 == 0) {
            AvatarRegistry.Record record = registry(player.server).get(player.getUUID(), state.controlling);
            if (record == null) {
                ControllingUtils.cancel(player, 0, true, false);
                return;
            }
            updatePosition(record, player);
            registry(player.server).setDirty();
        }
    }

    public static boolean isControllingAvatar(Player player) {
        return ParasiteManager.state(player).isControlling();
    }

    public static void returnToBody(ServerPlayer player) {
        ParasiteState state = ParasiteManager.state(player);
        if (state.isSpectating()) {
            endSpectate(player, false);
            return;
        }
        if (state.isControlling()) {
            if (ControllingUtils.isControlling(player)) ControllingUtils.cancel(player, 0, true, false);
            state.clearControl();
            state.vesselShapeApplied = false;
            ParasiteAbilityAccess.refresh(player);
            ParasiteManager.sync(player);
            return;
        }
        tell(player, "ability.lotmcraft.parasitism.already_in_body", WARN);
    }

    static void onOwnerLogout(ServerPlayer player, ParasiteState state) {
        if (state.isSpectating()) endSpectate(player, false);
        if (state.isControlling()) {
            if (ControllingUtils.isControlling(player)) ControllingUtils.cancel(player, 0, true, false);
            state.clearControl();
        }
    }

    static void pruneLost(ServerPlayer owner) {
        AvatarRegistry registry = registry(owner.server);
        ParasiteState state = ParasiteManager.state(owner);
        for (AvatarRegistry.Record record : registry.of(owner.getUUID())) {
            if (record.id.equals(state.controlling) || "player".equals(record.typeKey)) continue;
            if (findBody(owner.server, record) != null) continue;
            ServerLevel level = ParasiteManager.levelByName(owner.server, record.dim);
            if (level == null) continue;
            // only when the whole neighbourhood is loaded, a body that just walked over a chunk border is not lost
            ChunkPos center = new ChunkPos(BlockPos.containing(record.x, record.y, record.z));
            boolean loaded = true;
            for (int dx = -1; dx <= 1 && loaded; dx++) {
                for (int dz = -1; dz <= 1 && loaded; dz++) {
                    loaded = level.areEntitiesLoaded(ChunkPos.asLong(center.x + dx, center.z + dz));
                }
            }
            if (!loaded) continue;
            registry.remove(owner.getUUID(), record.id);
            refund(owner.server, owner.getUUID(), record.charPathway, record.charSeq);
            tell(owner, "ability.lotmcraft.parasitism.avatar_vanished", WARN, record.name);
        }
    }
    //Corruption: turns one of the player's extra characteristics into an avatar. Friendly for Error, a hostile double otherwise.
    public static void spawnCorruptionAvatar(ServerPlayer player, int charSeq, boolean friendly) {
        if (!characteristicOptions(player).contains(charSeq)) return;
        ServerLevel level = player.serverLevel();
        String pathway = pathwayAtSequence(player, charSeq);
        int seq = BeyonderData.getSequence(player);

        if (friendly) {
            if (registry(player.server).count(player.getUUID()) >= ParasiteRules.maxAvatars(seq)) return;
            LivingEntity host = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(24),
                            e -> e instanceof Mob && e != player && ParasiteRules.check(player, e) == ParasiteRules.Refusal.NONE && !AllyUtil.areAllies(player, e))
                    .stream().min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
            if (host == null) return;
            BeyonderData.setCharStack(player, BeyonderData.getCharStack(player, charSeq) - 1, charSeq, true);
            ParasiteWormEntity worm = new ParasiteWormEntity(ModEntities.PARASITE_WORM.get(), level);
            worm.setup(player, host, pathway, charSeq, true);
            level.addFreshEntity(worm);
            tell(player, "ability.lotmcraft.parasitism.corruption_friendly", COLOR);
            return;
        }
        BeyonderData.setCharStack(player, BeyonderData.getCharStack(player, charSeq) - 1, charSeq, true);
        ParasiteAvatarEntity rogue = ParasiteAvatarEntity.imitate(level, player);
        Vec3 spot = ParasiteManager.safeSpot(level, player.position().add(player.getLookAngle().scale(-3)));
        rogue.setPos(spot.x, spot.y, spot.z);
        level.addFreshEntity(rogue);
        BeyonderData.setBeyonder(rogue, pathway, charSeq);
        rogue.setHealth(rogue.getMaxHealth());
        rogue.setTarget(player);
        tell(player, "ability.lotmcraft.parasitism.corruption_hostile", WARN);
    }
}
